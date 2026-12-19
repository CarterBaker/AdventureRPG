package application.bootstrap.geometrypipeline.subvoxelmanager;

import java.util.Arrays;

import application.bootstrap.geometrypipeline.GeometrySetting;
import application.bootstrap.geometrypipeline.subvoxel.SubVoxelGridStruct;
import application.bootstrap.geometrypipeline.subvoxel.SubVoxelQuadListStruct;
import engine.root.EngineSetting;
import engine.root.EngineUtility;
import engine.util.mathematics.extras.Coordinate2Long;
import engine.util.mathematics.extras.Coordinate3Long;
import it.unimi.dsi.fastutil.ints.IntArrayList;
import it.unimi.dsi.fastutil.longs.Long2ByteMap;
import it.unimi.dsi.fastutil.longs.LongArrayList;
import it.unimi.dsi.fastutil.longs.LongArrays;
import it.unimi.dsi.fastutil.longs.LongIterator;
import it.unimi.dsi.fastutil.objects.ObjectIterator;

class SubVoxelGridMeshUtility extends EngineUtility {

    /*
     * The one greedy mesher every sub-voxel surface is built by: item models,
     * vehicles and trees alike. It sweeps one plane of sub-voxel faces at a
     * time across every block the plane crosses, keeps only faces open to an
     * empty cell or to a see-through part other than their own, and merges
     * each part's faces greedily across the whole plane, block boundaries
     * included, so a long plank or a tall trunk is one quad end to end. A
     * block wholly one part can only show faces where it meets another block,
     * so its inner slices are skipped outright, and two such blocks that hide
     * each other show nothing between them. Walls follow on their own planes:
     * a wall faces its open side, hides where cubes bury it on both sides, and
     * takes the place of a cube face it covers. Only blocks inside the emit
     * region make faces; the blocks around it are read to decide what is
     * exposed. Quads come out in sub-voxels, free of any vertex format.
     */

    // Mesh \\

    static void mesh(
            SubVoxelGridStruct subVoxelGridStruct,
            boolean[] partOpaque,
            int minBlockX,
            int minBlockY,
            int minBlockZ,
            int maxBlockX,
            int maxBlockY,
            int maxBlockZ,
            SubVoxelMeshAsyncContainer scratch,
            SubVoxelQuadListStruct subVoxelQuadListStruct) {

        scratch.regionMin[EngineSetting.AXIS_X] = minBlockX;
        scratch.regionMin[EngineSetting.AXIS_Y] = minBlockY;
        scratch.regionMin[EngineSetting.AXIS_Z] = minBlockZ;
        scratch.regionMax[EngineSetting.AXIS_X] = maxBlockX;
        scratch.regionMax[EngineSetting.AXIS_Y] = maxBlockY;
        scratch.regionMax[EngineSetting.AXIS_Z] = maxBlockZ;
        releasePlanes(scratch);

        boolean byPlanes = !subVoxelGridStruct.hasWalls() && isAllOpaque(partOpaque);

        for (int axis = 0; axis < EngineSetting.AXIS_COUNT; axis++) {

            gatherLayers(subVoxelGridStruct, axis, scratch);

            for (int face = 0; face < GeometrySetting.SUB_VOXEL_FACE_COUNT; face++) {

                if (SubVoxelMeshUtility.getFaceNormal(face, axis) == 0)
                    continue;

                for (int i = 0; i < scratch.layerOrder.size(); i++) {

                    int layer = scratch.layerOrder.getInt(i);

                    for (int slice = 0; slice < EngineSetting.SUB_VOXEL_RESOLUTION; slice++)
                        meshPlane(subVoxelGridStruct, scratch.layer2Blocks.get(layer), face, axis, layer, slice,
                        partOpaque,
                                byPlanes, scratch, subVoxelQuadListStruct);
                }
            }

            releaseLayers(scratch);
        }

        if (subVoxelGridStruct.hasWalls())
            meshWalls(subVoxelGridStruct, scratch, subVoxelQuadListStruct);
    }

    // Layers \\

    private static void gatherLayers(
            SubVoxelGridStruct subVoxelGridStruct,
            int axis,
            SubVoxelMeshAsyncContainer scratch) {

        LongIterator blocks = subVoxelGridStruct.getBlocks().iterator();

        while (blocks.hasNext()) {

            long block = blocks.nextLong();

            scratch.blockScratch[EngineSetting.AXIS_X] = Coordinate3Long.unpackX(block);
            scratch.blockScratch[EngineSetting.AXIS_Y] = Coordinate3Long.unpackY(block);
            scratch.blockScratch[EngineSetting.AXIS_Z] = Coordinate3Long.unpackZ(block);

            if (!isInRegion(scratch.blockScratch, scratch))
                continue;

            int layer = scratch.blockScratch[axis];
            LongArrayList layerBlocks = scratch.layer2Blocks.get(layer);

            if (layerBlocks == null) {
                layerBlocks = scratch.spareBlockLists.isEmpty() ? new LongArrayList()
                        : scratch.spareBlockLists.pop();
                scratch.layer2Blocks.put(layer, layerBlocks);
                scratch.layerOrder.add(layer);
            }

            layerBlocks.add(block);
        }

        scratch.layerOrder.sort(null);
    }

    private static void releaseLayers(SubVoxelMeshAsyncContainer scratch) {

        for (LongArrayList layerBlocks : scratch.layer2Blocks.values()) {
            layerBlocks.clear();
            scratch.spareBlockLists.push(layerBlocks);
        }

        scratch.layer2Blocks.clear();
        scratch.layerOrder.clear();
    }

    private static boolean isInRegion(int[] block, SubVoxelMeshAsyncContainer scratch) {

        for (int axis = 0; axis < EngineSetting.AXIS_COUNT; axis++)
            if (block[axis] < scratch.regionMin[axis] || block[axis] > scratch.regionMax[axis])
                return false;

        return true;
    }

    // Plane \\

    private static void meshPlane(
            SubVoxelGridStruct subVoxelGridStruct,
            LongArrayList blocks,
            int face,
            int axis,
            int layer,
            int slice,
            boolean[] partOpaque,
            boolean byPlanes,
            SubVoxelMeshAsyncContainer scratch,
            SubVoxelQuadListStruct subVoxelQuadListStruct) {

        int normal = SubVoxelMeshUtility.getFaceNormal(face, axis);
        int uAxis = (axis + EngineSetting.AXIS_U_OFFSET) % EngineSetting.AXIS_COUNT;
        int vAxis = (axis + EngineSetting.AXIS_V_OFFSET) % EngineSetting.AXIS_COUNT;
        int boundarySlice = normal > 0 ? EngineSetting.SUB_VOXEL_RESOLUTION - 1 : 0;
        int[] blockScratch = scratch.blockScratch;

        for (int i = 0; i < blocks.size(); i++) {

            long block = blocks.getLong(i);

            blockScratch[EngineSetting.AXIS_X] = Coordinate3Long.unpackX(block);
            blockScratch[EngineSetting.AXIS_Y] = Coordinate3Long.unpackY(block);
            blockScratch[EngineSetting.AXIS_Z] = Coordinate3Long.unpackZ(block);

            byte[] cells = subVoxelGridStruct.getBlockCells(
                    blockScratch[EngineSetting.AXIS_X], blockScratch[EngineSetting.AXIS_Y],
                    blockScratch[EngineSetting.AXIS_Z]);
            int uniformPart = subVoxelGridStruct.getUniformPart(cells);
            byte[] facing = cells;

            if (slice != boundarySlice && uniformPart != EngineSetting.INDEX_NOT_FOUND)
                continue;

            if (slice == boundarySlice) {

                facing = subVoxelGridStruct.getBlockCells(
                        blockScratch[EngineSetting.AXIS_X] + (axis == EngineSetting.AXIS_X ? normal : 0),
                        blockScratch[EngineSetting.AXIS_Y] + (axis == EngineSetting.AXIS_Y ? normal : 0),
                        blockScratch[EngineSetting.AXIS_Z] + (axis == EngineSetting.AXIS_Z ? normal : 0));

                if (uniformPart != EngineSetting.INDEX_NOT_FOUND
                        && hides(subVoxelGridStruct.getUniformPart(facing), uniformPart, partOpaque))
                    continue;
            }

            int[] mask = acquireMask(scratch);
            boolean exposed = byPlanes
                    ? fillMaskByPlanes(subVoxelGridStruct, block, cells, uniformPart, axis, normal, slice, scratch,
                    mask)
                    : fillMask(subVoxelGridStruct, cells, facing, axis, normal, slice, partOpaque, scratch, mask);

            if (exposed) {

                long key = Coordinate2Long.pack(blockScratch[uAxis], blockScratch[vAxis]);

                scratch.planeMasks.put(key, mask);
                scratch.planeOrder.add(key);
            } else
                scratch.spareMasks.add(mask);
        }

        int plane = layer * EngineSetting.SUB_VOXEL_RESOLUTION + (normal > 0 ? slice + 1 : slice);

        mergePlane(face, plane, scratch, subVoxelQuadListStruct);
    }

    // Bit Planes \\

    private static boolean fillMaskByPlanes(
            SubVoxelGridStruct subVoxelGridStruct,
            long block,
            byte[] cells,
            int uniformPart,
            int axis,
            int normal,
            int slice,
            SubVoxelMeshAsyncContainer scratch,
            int[] mask) {

        long[] planes = resolvePlanes(block, cells, uniformPart, subVoxelGridStruct, scratch);
        int facingSlice = slice + normal;
        long[] facingPlanes = planes;

        if (facingSlice < 0 || facingSlice >= EngineSetting.SUB_VOXEL_RESOLUTION) {

            int[] blockScratch = scratch.blockScratch;
            int neighbourX = blockScratch[EngineSetting.AXIS_X] + (axis == EngineSetting.AXIS_X ? normal : 0);
            int neighbourY = blockScratch[EngineSetting.AXIS_Y] + (axis == EngineSetting.AXIS_Y ? normal : 0);
            int neighbourZ = blockScratch[EngineSetting.AXIS_Z] + (axis == EngineSetting.AXIS_Z ? normal : 0);
            byte[] neighbourCells = subVoxelGridStruct.getBlockCells(neighbourX, neighbourY, neighbourZ);

            facingPlanes = neighbourCells == null
                    ? scratch.emptyPlanes
                    : resolvePlanes(
                            Coordinate3Long.pack(neighbourX, neighbourY, neighbourZ), neighbourCells,
                            subVoxelGridStruct.getUniformPart(neighbourCells), subVoxelGridStruct, scratch);
            facingSlice = Math.floorMod(facingSlice, EngineSetting.SUB_VOXEL_RESOLUTION);
        }

        int base = (axis * EngineSetting.SUB_VOXEL_RESOLUTION + slice) * GeometrySetting.SUB_VOXEL_PLANE_WORDS;
        int facingBase = (axis * EngineSetting.SUB_VOXEL_RESOLUTION + facingSlice)
                * GeometrySetting.SUB_VOXEL_PLANE_WORDS;
        long[] exposedWords = scratch.exposedScratch;
        long any = 0L;

        for (int word = 0; word < GeometrySetting.SUB_VOXEL_PLANE_WORDS; word++) {
            exposedWords[word] = planes[base + word] & ~facingPlanes[facingBase + word];
            any |= exposedWords[word];
        }

        if (any == 0L)
            return false;

        int strideU = resolveStride((axis + EngineSetting.AXIS_U_OFFSET) % EngineSetting.AXIS_COUNT);
        int strideV = resolveStride((axis + EngineSetting.AXIS_V_OFFSET) % EngineSetting.AXIS_COUNT);
        int cellBase = slice * resolveStride(axis);

        Arrays.fill(mask, GeometrySetting.SUB_VOXEL_EMPTY_CELL);

        for (int word = 0; word < GeometrySetting.SUB_VOXEL_PLANE_WORDS; word++) {

            long bits = exposedWords[word];

            while (bits != 0L) {

                int bit = word * Long.SIZE + Long.numberOfTrailingZeros(bits);
                int a = bit % EngineSetting.SUB_VOXEL_RESOLUTION;
                int b = bit / EngineSetting.SUB_VOXEL_RESOLUTION;

                mask[bit] = cells[cellBase + b * strideV + a * strideU] & EngineSetting.UNSIGNED_BYTE_MASK;
                bits &= bits - 1L;
            }
        }

        return true;
    }

    private static long[] resolvePlanes(
            long block,
            byte[] cells,
            int uniformPart,
            SubVoxelGridStruct subVoxelGridStruct,
            SubVoxelMeshAsyncContainer scratch) {

        if (uniformPart != EngineSetting.INDEX_NOT_FOUND)
            return scratch.fullPlanes;

        long[] planes = scratch.block2Planes.get(block);

        if (planes != null)
            return planes;

        planes = scratch.sparePlanes.isEmpty() ? new long[GeometrySetting.SUB_VOXEL_BLOCK_PLANE_WORDS]
                : scratch.sparePlanes.pop();
        Arrays.fill(planes, 0L);

        int index = 0;

        for (int z = 0; z < EngineSetting.SUB_VOXEL_RESOLUTION; z++)
            for (int y = 0; y < EngineSetting.SUB_VOXEL_RESOLUTION; y++)
                for (int x = 0; x < EngineSetting.SUB_VOXEL_RESOLUTION; x++, index++) {

                    if (cells[index] == GeometrySetting.SUB_VOXEL_EMPTY_CELL)
                        continue;

                    setPlaneBit(planes, EngineSetting.AXIS_X, x, y + z * EngineSetting.SUB_VOXEL_RESOLUTION);
                    setPlaneBit(planes, EngineSetting.AXIS_Y, y, z + x * EngineSetting.SUB_VOXEL_RESOLUTION);
                    setPlaneBit(planes, EngineSetting.AXIS_Z, z, x + y * EngineSetting.SUB_VOXEL_RESOLUTION);
                }

        scratch.block2Planes.put(block, planes);

        return planes;
    }

    private static void setPlaneBit(long[] planes, int axis, int slice, int bit) {
        planes[(axis * EngineSetting.SUB_VOXEL_RESOLUTION + slice) * GeometrySetting.SUB_VOXEL_PLANE_WORDS
                + bit / Long.SIZE] |= 1L << (bit % Long.SIZE);
    }

    private static void releasePlanes(SubVoxelMeshAsyncContainer scratch) {

        for (long[] planes : scratch.block2Planes.values())
            scratch.sparePlanes.push(planes);

        scratch.block2Planes.clear();
    }

    private static boolean isAllOpaque(boolean[] partOpaque) {

        if (partOpaque == null)
            return true;

        for (int i = 0; i < partOpaque.length; i++)
            if (!partOpaque[i])
                return false;

        return true;
    }

    // Cells \\

    private static boolean fillMask(
            SubVoxelGridStruct subVoxelGridStruct,
            byte[] cells,
            byte[] facing,
            int axis,
            int normal,
            int slice,
            boolean[] partOpaque,
            SubVoxelMeshAsyncContainer scratch,
            int[] mask) {

        int uAxis = (axis + EngineSetting.AXIS_U_OFFSET) % EngineSetting.AXIS_COUNT;
        int vAxis = (axis + EngineSetting.AXIS_V_OFFSET) % EngineSetting.AXIS_COUNT;
        int strideU = resolveStride(uAxis);
        int strideV = resolveStride(vAxis);
        int base = slice * resolveStride(axis);
        int facingBase = Math.floorMod(slice + normal, EngineSetting.SUB_VOXEL_RESOLUTION) * resolveStride(axis);
        boolean walled = subVoxelGridStruct.hasWalls();
        boolean exposed = false;

        for (int b = 0; b < EngineSetting.SUB_VOXEL_RESOLUTION; b++) {

            int row = b * strideV;

            for (int a = 0; a < EngineSetting.SUB_VOXEL_RESOLUTION; a++) {

                int offset = row + a * strideU;
                int entry = cells[base + offset] & EngineSetting.UNSIGNED_BYTE_MASK;
                int maskIndex = a + b * EngineSetting.SUB_VOXEL_RESOLUTION;

                mask[maskIndex] = GeometrySetting.SUB_VOXEL_EMPTY_CELL;

                if (entry == GeometrySetting.SUB_VOXEL_EMPTY_CELL)
                    continue;

                int facingEntry = facing == null ? GeometrySetting.SUB_VOXEL_EMPTY_CELL
                        : facing[facingBase + offset] & EngineSetting.UNSIGNED_BYTE_MASK;

                if (facingEntry != GeometrySetting.SUB_VOXEL_EMPTY_CELL
                        && hides(facingEntry - 1, entry - 1, partOpaque))
                    continue;

                if (walled && isFaceWalled(subVoxelGridStruct, axis, normal, slice, a, b, scratch))
                    continue;

                mask[maskIndex] = entry;
                exposed = true;
            }
        }

        return exposed;
    }

    private static int resolveStride(int axis) {
        return axis == EngineSetting.AXIS_X ? 1 : axis == EngineSetting.AXIS_Y ? EngineSetting.SUB_VOXEL_RESOLUTION
                : EngineSetting.SUB_VOXEL_RESOLUTION * EngineSetting.SUB_VOXEL_RESOLUTION;
    }

    private static boolean isFaceWalled(
            SubVoxelGridStruct subVoxelGridStruct,
            int axis,
            int normal,
            int slice,
            int a,
            int b,
            SubVoxelMeshAsyncContainer scratch) {

        int[] cellScratch = scratch.cellScratch;
        int[] blockScratch = scratch.blockScratch;

        cellScratch[(axis + EngineSetting.AXIS_U_OFFSET) % EngineSetting.AXIS_COUNT] = a;
        cellScratch[(axis + EngineSetting.AXIS_V_OFFSET) % EngineSetting.AXIS_COUNT] = b;
        cellScratch[axis] = slice;

        return subVoxelGridStruct.hasWall(
                axis,
                toFacePlane(blockScratch, cellScratch, axis, slice, normal, EngineSetting.AXIS_X),
                toFacePlane(blockScratch, cellScratch, axis, slice, normal, EngineSetting.AXIS_Y),
                toFacePlane(blockScratch, cellScratch, axis, slice, normal, EngineSetting.AXIS_Z));
    }

    private static int toFacePlane(int[] block, int[] cell, int axis, int slice, int normal, int component) {

        int inBlock = component == axis ? slice + (normal > 0 ? 1 : 0) : cell[component];

        return block[component] * EngineSetting.SUB_VOXEL_RESOLUTION + inBlock;
    }

    private static boolean hides(int facingPart, int part, boolean[] partOpaque) {

        if (facingPart == EngineSetting.INDEX_NOT_FOUND)
            return false;

        return facingPart == part || partOpaque == null || partOpaque[facingPart];
    }

    // Merge \\

    private static void mergePlane(
            int face,
            int plane,
            SubVoxelMeshAsyncContainer scratch,
            SubVoxelQuadListStruct subVoxelQuadListStruct) {

        LongArrays.quickSort(
                scratch.planeOrder.elements(), 0, scratch.planeOrder.size(),
                SubVoxelGridMeshUtility::comparePlaneKeys);

        for (int i = 0; i < scratch.planeOrder.size(); i++)
            mergePlaneMask(scratch.planeOrder.getLong(i), face, plane, scratch, subVoxelQuadListStruct);

        releasePlane(scratch);
    }

    private static int comparePlaneKeys(long first, long second) {

        int byRow = Integer.compare(Coordinate2Long.unpackY(first), Coordinate2Long.unpackY(second));

        return byRow != 0 ? byRow : Integer.compare(Coordinate2Long.unpackX(first), Coordinate2Long.unpackX(second));
    }

    private static void mergePlaneMask(
            long key,
            int face,
            int plane,
            SubVoxelMeshAsyncContainer scratch,
            SubVoxelQuadListStruct subVoxelQuadListStruct) {

        int[] mask = scratch.planeMasks.get(key);
        int originU = Coordinate2Long.unpackX(key) * EngineSetting.SUB_VOXEL_RESOLUTION;
        int originV = Coordinate2Long.unpackY(key) * EngineSetting.SUB_VOXEL_RESOLUTION;

        for (int b = 0; b < EngineSetting.SUB_VOXEL_RESOLUTION; b++)
            for (int a = 0; a < EngineSetting.SUB_VOXEL_RESOLUTION; a++) {

                int value = mask[a + b * EngineSetting.SUB_VOXEL_RESOLUTION];

                if (value == GeometrySetting.SUB_VOXEL_EMPTY_CELL)
                    continue;

                int u = originU + a;
                int v = originV + b;
                int width = measureWidth(value, u, v, scratch);
                int height = measureHeight(value, u, v, width, scratch);

                for (int h = 0; h < height; h++)
                    for (int w = 0; w < width; w++)
                        setPlaneCell(u + w, v + h, GeometrySetting.SUB_VOXEL_EMPTY_CELL, scratch);

                subVoxelQuadListStruct.add(face, plane, u, v, width, height, value - 1);
            }
    }

    private static int measureWidth(int value, int u, int v, SubVoxelMeshAsyncContainer scratch) {

        int width = 1;

        while (getPlaneCell(u + width, v, scratch) == value)
            width++;

        return width;
    }

    private static int measureHeight(int value, int u, int v, int width, SubVoxelMeshAsyncContainer scratch) {

        int height = 1;

        while (true) {

            for (int w = 0; w < width; w++)
                if (getPlaneCell(u + w, v + height, scratch) != value)
                    return height;

            height++;
        }
    }

    private static int getPlaneCell(int u, int v, SubVoxelMeshAsyncContainer scratch) {

        int[] mask = findPlaneMask(u, v, scratch);

        return mask == null ? GeometrySetting.SUB_VOXEL_EMPTY_CELL
                : mask[Math.floorMod(u, EngineSetting.SUB_VOXEL_RESOLUTION)
                + Math.floorMod(v, EngineSetting.SUB_VOXEL_RESOLUTION) * EngineSetting.SUB_VOXEL_RESOLUTION];
    }

    private static void setPlaneCell(int u, int v, int value, SubVoxelMeshAsyncContainer scratch) {
        findPlaneMask(u, v,
                scratch)[Math.floorMod(u, EngineSetting.SUB_VOXEL_RESOLUTION)
                + Math.floorMod(v, EngineSetting.SUB_VOXEL_RESOLUTION) * EngineSetting.SUB_VOXEL_RESOLUTION] = value;
    }

    private static int[] findPlaneMask(int u, int v, SubVoxelMeshAsyncContainer scratch) {

        long key = Coordinate2Long.pack(Math.floorDiv(u, EngineSetting.SUB_VOXEL_RESOLUTION),
                Math.floorDiv(v, EngineSetting.SUB_VOXEL_RESOLUTION));

        if (key == scratch.lastMaskKey && scratch.lastMask != null)
            return scratch.lastMask;

        scratch.lastMaskKey = key;
        scratch.lastMask = scratch.planeMasks.get(key);

        return scratch.lastMask;
    }

    private static int[] acquireMask(SubVoxelMeshAsyncContainer scratch) {
        return scratch.spareMasks.isEmpty()
                ? new int[EngineSetting.SUB_VOXEL_RESOLUTION * EngineSetting.SUB_VOXEL_RESOLUTION]
                : scratch.spareMasks.pop();
    }

    private static void releasePlane(SubVoxelMeshAsyncContainer scratch) {

        for (int i = 0; i < scratch.planeOrder.size(); i++)
            scratch.spareMasks.add(scratch.planeMasks.get(scratch.planeOrder.getLong(i)));

        scratch.planeMasks.clear();
        scratch.planeOrder.clear();
        scratch.lastMask = null;
    }

    // Walls \\

    private static void meshWalls(
            SubVoxelGridStruct subVoxelGridStruct,
            SubVoxelMeshAsyncContainer scratch,
            SubVoxelQuadListStruct subVoxelQuadListStruct) {

        ObjectIterator<Long2ByteMap.Entry> walls = subVoxelGridStruct.getWalls();

        while (walls.hasNext()) {

            Long2ByteMap.Entry entry = walls.next();
            long wall = entry.getLongKey();

            scratch.cellScratch[EngineSetting.AXIS_X] = SubVoxelGridStruct.unpackWallX(wall);
            scratch.cellScratch[EngineSetting.AXIS_Y] = SubVoxelGridStruct.unpackWallY(wall);
            scratch.cellScratch[EngineSetting.AXIS_Z] = SubVoxelGridStruct.unpackWallZ(wall);

            for (int axis = 0; axis < EngineSetting.AXIS_COUNT; axis++)
                scratch.blockScratch[axis] = scratch.cellScratch[axis] / EngineSetting.SUB_VOXEL_RESOLUTION;

            if (isInRegion(scratch.blockScratch, scratch))
                gatherWall(subVoxelGridStruct, SubVoxelGridStruct.unpackWallAxis(wall),
                entry.getByteValue() & EngineSetting.UNSIGNED_BYTE_MASK, scratch);
        }

        scratch.wallPlaneOrder.sort(null);

        for (int i = 0; i < scratch.wallPlaneOrder.size(); i++)
            meshWallPlane(scratch.wallPlaneOrder.getLong(i), scratch, subVoxelQuadListStruct);

        for (IntArrayList cells : scratch.wallPlane2Cells.values()) {
            cells.clear();
            scratch.spareWallLists.push(cells);
        }

        scratch.wallPlane2Cells.clear();
        scratch.wallPlaneOrder.clear();
    }

    private static void gatherWall(
            SubVoxelGridStruct subVoxelGridStruct,
            int axis,
            int entry,
            SubVoxelMeshAsyncContainer scratch) {

        int[] cell = scratch.cellScratch;
        boolean frontOpen = !subVoxelGridStruct.isFilled(cell[EngineSetting.AXIS_X], cell[EngineSetting.AXIS_Y],
                cell[EngineSetting.AXIS_Z]);
        boolean backOpen = !subVoxelGridStruct.isFilled(
                cell[EngineSetting.AXIS_X] - (axis == EngineSetting.AXIS_X ? 1 : 0),
                cell[EngineSetting.AXIS_Y] - (axis == EngineSetting.AXIS_Y ? 1 : 0),
                cell[EngineSetting.AXIS_Z] - (axis == EngineSetting.AXIS_Z ? 1 : 0));

        if (!frontOpen && !backOpen)
            return;

        int face = SubVoxelMeshUtility.resolveFace(axis, frontOpen);
        long planeKey = Coordinate2Long.pack(face, cell[axis]);
        IntArrayList cells = scratch.wallPlane2Cells.get(planeKey);

        if (cells == null) {
            cells = scratch.spareWallLists.isEmpty() ? new IntArrayList() : scratch.spareWallLists.pop();
            scratch.wallPlane2Cells.put(planeKey, cells);
            scratch.wallPlaneOrder.add(planeKey);
        }

        cells.add(cell[(axis + EngineSetting.AXIS_U_OFFSET) % EngineSetting.AXIS_COUNT]);
        cells.add(cell[(axis + EngineSetting.AXIS_V_OFFSET) % EngineSetting.AXIS_COUNT]);
        cells.add(entry);
    }

    private static void meshWallPlane(
            long planeKey,
            SubVoxelMeshAsyncContainer scratch,
            SubVoxelQuadListStruct subVoxelQuadListStruct) {

        IntArrayList cells = scratch.wallPlane2Cells.get(planeKey);

        for (int i = 0; i < cells.size(); i += GeometrySetting.SUB_VOXEL_WALL_CELL_STRIDE) {

            int u = cells.getInt(i);
            int v = cells.getInt(i + 1);
            int entry = cells.getInt(i + GeometrySetting.SUB_VOXEL_WALL_CELL_ENTRY);
            int resolution = EngineSetting.SUB_VOXEL_RESOLUTION;
            long key = Coordinate2Long.pack(Math.floorDiv(u, resolution), Math.floorDiv(v, resolution));
            int[] mask = scratch.planeMasks.get(key);

            if (mask == null) {
                mask = acquireMask(scratch);
                Arrays.fill(mask, GeometrySetting.SUB_VOXEL_EMPTY_CELL);
                scratch.planeMasks.put(key, mask);
                scratch.planeOrder.add(key);
            }

            mask[Math.floorMod(u, resolution) + Math.floorMod(v, resolution) * resolution] = entry;
        }

        scratch.lastMask = null;
        mergePlane(Coordinate2Long.unpackX(planeKey), Coordinate2Long.unpackY(planeKey), scratch,
                subVoxelQuadListStruct);
    }
}
