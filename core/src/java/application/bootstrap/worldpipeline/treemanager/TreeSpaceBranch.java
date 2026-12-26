package application.bootstrap.worldpipeline.treemanager;

import application.bootstrap.geometrypipeline.dynamicgeometrymanager.util.TreeRasterUtility;
import application.bootstrap.geometrypipeline.subvoxel.SubVoxelGridStruct;
import application.bootstrap.worldpipeline.WorldSetting;
import application.bootstrap.worldpipeline.chunk.ChunkInstance;
import application.bootstrap.worldpipeline.tree.TreeCastStruct;
import application.bootstrap.worldpipeline.tree.TreeInstance;
import application.bootstrap.worldpipeline.tree.TreeNodeStruct;
import application.bootstrap.worldpipeline.tree.TreeShapeStruct;
import application.bootstrap.worldpipeline.util.TreeNodeBoxUtility;
import application.bootstrap.worldpipeline.util.WorldWrapUtility;
import application.bootstrap.worldpipeline.world.WorldHandle;
import application.bootstrap.worldpipeline.worldstreammanager.WorldStreamManager;
import engine.root.BranchPackage;
import engine.root.EngineSetting;
import engine.util.mathematics.extras.Coordinate2Long;
import engine.util.mathematics.vectors.Vector3;
import it.unimi.dsi.fastutil.floats.FloatArrayList;
import it.unimi.dsi.fastutil.objects.ObjectArrayList;

class TreeSpaceBranch extends BranchPackage {

    /*
     * Main thread — where trees stand for everything that touches them, in a
     * chunk's frame: blocks from that chunk's corner across, the world's own
     * height up. The trees near a place are the ones the chunks around it
     * hold, each visited once however many of those chunks hold it. A ray
     * meets wood exactly as it is drawn, notches and all, by laying the wood
     * the ray could reach onto a small grid and walking it sub-voxel by
     * sub-voxel, and meets a leaf cluster at the ellipsoid it is drawn
     * around. A box moving through the world meets wood as the boxes its
     * nodes are made of, so an entity stands on a limb and walks into a trunk
     * but never into leaves.
     */

    // Internal
    private WorldStreamManager worldStreamManager;

    // Settings
    private int chunkSize;
    private int resolution;

    // Scratch
    private SubVoxelGridStruct subVoxelGridStruct;
    private ObjectArrayList<TreeInstance> nearby;
    private int[] boxes;
    private int[] cell;
    private int[] step;
    private float[] tMax;
    private float[] tDelta;
    private float[] rayOrigin;
    private float[] rayDirection;
    private int queryStamp;

    // Internal \\

    @Override
    protected void create() {

        // Settings
        this.chunkSize = EngineSetting.CHUNK_SIZE;
        this.resolution = EngineSetting.SUB_VOXEL_RESOLUTION;

        // Scratch
        this.subVoxelGridStruct = new SubVoxelGridStruct();
        this.nearby = new ObjectArrayList<>();
        this.boxes = new int[WorldSetting.TREE_NODE_MAX_BOXES * EngineSetting.BOX_INT_STRIDE];
        this.cell = new int[EngineSetting.AXIS_COUNT];
        this.step = new int[EngineSetting.AXIS_COUNT];
        this.tMax = new float[EngineSetting.AXIS_COUNT];
        this.tDelta = new float[EngineSetting.AXIS_COUNT];
        this.rayOrigin = new float[EngineSetting.AXIS_COUNT];
        this.rayDirection = new float[EngineSetting.AXIS_COUNT];
    }

    @Override
    protected void get() {
        this.worldStreamManager = get(WorldStreamManager.class);
    }

    // Nearby \\

    private void gatherTrees(
            WorldHandle worldHandle,
            long chunkCoordinate,
            float minX,
            float minZ,
            float maxX,
            float maxZ) {

        nearby.clear();
        queryStamp++;

        int baseX = Coordinate2Long.unpackX(chunkCoordinate);
        int baseZ = Coordinate2Long.unpackY(chunkCoordinate);
        int firstX = Math.floorDiv((int) Math.floor(minX), chunkSize);
        int firstZ = Math.floorDiv((int) Math.floor(minZ), chunkSize);
        int lastX = Math.floorDiv((int) Math.floor(maxX), chunkSize);
        int lastZ = Math.floorDiv((int) Math.floor(maxZ), chunkSize);

        for (int offsetZ = firstZ; offsetZ <= lastZ; offsetZ++)
            for (int offsetX = firstX; offsetX <= lastX; offsetX++) {

                ChunkInstance chunkInstance = worldStreamManager.getChunkInstance(WorldWrapUtility.wrapAroundWorld(
                        worldHandle, Coordinate2Long.pack(baseX + offsetX, baseZ + offsetZ)));

                if (chunkInstance == null || chunkInstance.getWorldHandle() != worldHandle)
                    continue;

                TreeInstance[] trees = chunkInstance.getTreePaletteHandle().getTrees();

                for (int i = 0; i < trees.length; i++)
                    if (trees[i].visit(queryStamp))
                        nearby.add(trees[i]);
            }
    }

    private int resolveRootBlockX(WorldHandle worldHandle, long chunkCoordinate, TreeInstance treeInstance) {
        return (int) WorldWrapUtility.wrappedBlockDeltaX(
                worldHandle, treeInstance.getAnchorX(), (long) Coordinate2Long.unpackX(chunkCoordinate) * chunkSize);
    }

    private int resolveRootBlockZ(WorldHandle worldHandle, long chunkCoordinate, TreeInstance treeInstance) {
        return (int) WorldWrapUtility.wrappedBlockDeltaZ(
                worldHandle, treeInstance.getAnchorZ(), (long) Coordinate2Long.unpackY(chunkCoordinate) * chunkSize);
    }

    // Cast \\

    void cast(
            WorldHandle worldHandle,
            long chunkCoordinate,
            Vector3 origin,
            Vector3 direction,
            float maxDistance,
            TreeCastStruct treeCastStruct) {

        treeCastStruct.clear();

        float endX = origin.x + direction.x * maxDistance;
        float endY = origin.y + direction.y * maxDistance;
        float endZ = origin.z + direction.z * maxDistance;
        float minX = Math.min(origin.x, endX);
        float minY = Math.min(origin.y, endY);
        float minZ = Math.min(origin.z, endZ);
        float maxX = Math.max(origin.x, endX);
        float maxY = Math.max(origin.y, endY);
        float maxZ = Math.max(origin.z, endZ);

        gatherTrees(worldHandle, chunkCoordinate, minX, minZ, maxX, maxZ);

        for (int i = 0; i < nearby.size(); i++) {

            TreeInstance treeInstance = nearby.get(i);
            TreeShapeStruct treeShapeStruct = treeInstance.getShape();
            int rootBlockX = resolveRootBlockX(worldHandle, chunkCoordinate, treeInstance);
            int rootBlockZ = resolveRootBlockZ(worldHandle, chunkCoordinate, treeInstance);
            float rootX = rootBlockX + WorldSetting.TREE_ROOT_CENTER_BLOCKS;
            float rootY = treeInstance.getBaseY();
            float rootZ = rootBlockZ + WorldSetting.TREE_ROOT_CENTER_BLOCKS;

            if (treeShapeStruct.isEmpty()
                    || rootX + treeShapeStruct.getMaxX() < minX || rootX + treeShapeStruct.getMinX() > maxX
                    || rootY + treeShapeStruct.getMaxY() < minY || rootY + treeShapeStruct.getMinY() > maxY
                    || rootZ + treeShapeStruct.getMaxZ() < minZ || rootZ + treeShapeStruct.getMinZ() > maxZ)
                continue;

            castLeaves(
                    treeInstance, treeShapeStruct, rootX, rootY, rootZ, origin, direction, maxDistance, treeCastStruct);
            castWood(treeInstance, treeShapeStruct, rootBlockX, treeInstance.getBaseY(), rootBlockZ,
                    (int) Math.floor(minX) - 1, (int) Math.floor(minY) - 1, (int) Math.floor(minZ) - 1,
                    (int) Math.floor(maxX) + WorldSetting.TREE_SPACE_REGION_END_PAD_BLOCKS,
                    (int) Math.floor(maxY) + WorldSetting.TREE_SPACE_REGION_END_PAD_BLOCKS,
                    (int) Math.floor(maxZ) + WorldSetting.TREE_SPACE_REGION_END_PAD_BLOCKS,
                    origin, direction, maxDistance, treeCastStruct);
        }

        if (treeCastStruct.isHit())
            treeCastStruct.setPoint(
                    origin.x + direction.x * treeCastStruct.getDistance(),
                    origin.y + direction.y * treeCastStruct.getDistance(),
                    origin.z + direction.z * treeCastStruct.getDistance());
    }

    private void castLeaves(
            TreeInstance treeInstance,
            TreeShapeStruct treeShapeStruct,
            float rootX,
            float rootY,
            float rootZ,
            Vector3 origin,
            Vector3 direction,
            float maxDistance,
            TreeCastStruct treeCastStruct) {
        for (int leaf = 0; leaf < treeShapeStruct.getLeafCount(); leaf++) {

            float radiusH = treeShapeStruct.getLeafRadiusH(leaf) * WorldSetting.TREE_LEAF_CAST_SHARE;
            float radiusV = treeShapeStruct.getLeafRadiusV(leaf) * WorldSetting.TREE_LEAF_CAST_SHARE;
            float originX = (origin.x - rootX - treeShapeStruct.getLeafX(leaf)) / radiusH;
            float originY = (origin.y - rootY - treeShapeStruct.getLeafY(leaf)) / radiusV;
            float originZ = (origin.z - rootZ - treeShapeStruct.getLeafZ(leaf)) / radiusH;
            float stepX = direction.x / radiusH;
            float stepY = direction.y / radiusV;
            float stepZ = direction.z / radiusH;
            float a = stepX * stepX + stepY * stepY + stepZ * stepZ;
            float b = originX * stepX + originY * stepY + originZ * stepZ;
            float c = originX * originX + originY * originY + originZ * originZ - 1f;
            float discriminant = b * b - a * c;

            if (c <= 0f || discriminant < 0f)
                continue;

            float distance = (-b - (float) Math.sqrt(discriminant)) / a;

            if (distance > 0f && distance <= maxDistance && distance < treeCastStruct.getDistance())
                treeCastStruct.setLeaf(treeInstance, distance, leaf);
        }
    }

    private void castWood(
            TreeInstance treeInstance,
            TreeShapeStruct treeShapeStruct,
            int rootBlockX,
            int rootBlockY,
            int rootBlockZ,
            int regionMinX,
            int regionMinY,
            int regionMinZ,
            int regionMaxX,
            int regionMaxY,
            int regionMaxZ,
            Vector3 origin,
            Vector3 direction,
            float maxDistance,
            TreeCastStruct treeCastStruct) {

        TreeNodeStruct treeNodeStruct = treeShapeStruct.getNodes();

        if (treeNodeStruct.isEmpty())
            return;

        int sizeX = (regionMaxX - regionMinX) * resolution;
        int sizeY = (regionMaxY - regionMinY) * resolution;
        int sizeZ = (regionMaxZ - regionMinZ) * resolution;
        int gridRootX = rootBlockX - regionMinX;
        int gridRootY = rootBlockY - regionMinY;
        int gridRootZ = rootBlockZ - regionMinZ;

        subVoxelGridStruct.clear();
        TreeRasterUtility.rasterize(
                treeShapeStruct, gridRootX, gridRootY, gridRootZ, 0, 0, 0, sizeX, sizeY, sizeZ, 0, subVoxelGridStruct);

        if (subVoxelGridStruct.isEmpty())
            return;

        rayOrigin[0] = (origin.x - regionMinX) * resolution;
        rayOrigin[1] = (origin.y - regionMinY) * resolution;
        rayOrigin[EngineSetting.AXIS_Z] = (origin.z - regionMinZ) * resolution;
        rayDirection[0] = direction.x;
        rayDirection[1] = direction.y;
        rayDirection[EngineSetting.AXIS_Z] = direction.z;

        float limit = Math.min(maxDistance, treeCastStruct.getDistance()) * resolution;
        int faceAxis = walk(sizeX, sizeY, sizeZ, limit);

        if (faceAxis == EngineSetting.INDEX_NOT_FOUND)
            return;

        float distance = Math.max(0f, tMax[faceAxis] - tDelta[faceAxis]) / resolution;
        int cellX = cell[0] - gridRootX * resolution;
        int cellY = cell[1] - gridRootY * resolution;
        int cellZ = cell[EngineSetting.AXIS_Z] - gridRootZ * resolution;

        treeCastStruct.setWood(treeInstance, distance, cellX, cellY, cellZ, faceAxis, step[faceAxis] < 0,
                treeNodeStruct.findNode(
                        Math.floorDiv(cellX, resolution),
                        Math.floorDiv(cellY, resolution),
                        Math.floorDiv(cellZ, resolution)));
    }

    private int walk(int sizeX, int sizeY, int sizeZ, float limit) {

        int[] size = { sizeX, sizeY, sizeZ };

        for (int axis = 0; axis < EngineSetting.AXIS_COUNT; axis++) {

            cell[axis] = (int) Math.floor(rayOrigin[axis]);
            step[axis] = rayDirection[axis] > 0f ? 1 : -1;

            float speed = Math.abs(rayDirection[axis]);

            tDelta[axis] = speed > 0f ? 1f / speed : Float.MAX_VALUE;
            tMax[axis] = speed > 0f
                    ? (rayDirection[axis] > 0f ? cell[axis] + 1 - rayOrigin[axis] : rayOrigin[axis] - cell[axis])
                            / speed
                    : Float.MAX_VALUE;
        }

        while (true) {

            int axis = tMax[EngineSetting.AXIS_X] <= tMax[EngineSetting.AXIS_Y]
                    && tMax[EngineSetting.AXIS_X] <= tMax[EngineSetting.AXIS_Z]
                            ? EngineSetting.AXIS_X
                            : tMax[EngineSetting.AXIS_Y] <= tMax[EngineSetting.AXIS_Z] ? EngineSetting.AXIS_Y
                            : EngineSetting.AXIS_Z;

            if (tMax[axis] > limit)
                return EngineSetting.INDEX_NOT_FOUND;

            cell[axis] += step[axis];
            tMax[axis] += tDelta[axis];

            if (cell[axis] < 0 && step[axis] < 0 || cell[axis] >= size[axis] && step[axis] > 0)
                return EngineSetting.INDEX_NOT_FOUND;

            if (cell[EngineSetting.AXIS_X] >= 0 && cell[EngineSetting.AXIS_Y] >= 0 && cell[EngineSetting.AXIS_Z] >= 0
                    && cell[EngineSetting.AXIS_X] < sizeX && cell[EngineSetting.AXIS_Y] < sizeY
                    && cell[EngineSetting.AXIS_Z] < sizeZ
                    && subVoxelGridStruct.isFilled(cell[EngineSetting.AXIS_X], cell[EngineSetting.AXIS_Y],
                    cell[EngineSetting.AXIS_Z]))
                return axis;
        }
    }

    // Collision \\

    void collectWoodBoxes(
            WorldHandle worldHandle,
            long chunkCoordinate,
            float minX,
            float minY,
            float minZ,
            float maxX,
            float maxY,
            float maxZ,
            FloatArrayList out) {

        gatherTrees(worldHandle, chunkCoordinate, minX, minZ, maxX, maxZ);

        for (int i = 0; i < nearby.size(); i++) {

            TreeInstance treeInstance = nearby.get(i);
            TreeNodeStruct treeNodeStruct = treeInstance.getShape().getNodes();

            if (treeNodeStruct.isEmpty())
                continue;

            int rootBlockX = resolveRootBlockX(worldHandle, chunkCoordinate, treeInstance);
            int rootBlockY = treeInstance.getBaseY();
            int rootBlockZ = resolveRootBlockZ(worldHandle, chunkCoordinate, treeInstance);
            int spill = Math.max(0,
                    treeNodeStruct.getMaxRadius() - resolution / EngineSetting.HALVES_PER_WHOLE + resolution
                    - 1) / resolution;
            int firstX = (int) Math.floor(minX) - rootBlockX - spill;
            int firstY = (int) Math.floor(minY) - rootBlockY - spill;
            int firstZ = (int) Math.floor(minZ) - rootBlockZ - spill;
            int lastX = (int) Math.floor(maxX) - rootBlockX + spill;
            int lastY = (int) Math.floor(maxY) - rootBlockY + spill;
            int lastZ = (int) Math.floor(maxZ) - rootBlockZ + spill;

            if ((long) (lastX - firstX + 1) * (lastY - firstY + 1) * (lastZ - firstZ + 1) > treeNodeStruct.getCount()) {

                for (int node = 0; node < treeNodeStruct.getCount(); node++)
                    if (treeNodeStruct.getX(node) >= firstX && treeNodeStruct.getX(node) <= lastX
                            && treeNodeStruct.getY(node) >= firstY && treeNodeStruct.getY(node) <= lastY
                            && treeNodeStruct.getZ(node) >= firstZ && treeNodeStruct.getZ(node) <= lastZ)
                        addNodeBoxes(treeNodeStruct, node, rootBlockX + treeNodeStruct.getX(node),
                                rootBlockY + treeNodeStruct.getY(node), rootBlockZ + treeNodeStruct.getZ(node),
                                minX, minY, minZ, maxX, maxY, maxZ, out);

                continue;
            }

            for (int blockY = firstY; blockY <= lastY; blockY++)
                for (int blockZ = firstZ; blockZ <= lastZ; blockZ++)
                    for (int blockX = firstX; blockX <= lastX; blockX++) {

                        int node = treeNodeStruct.findNode(blockX, blockY, blockZ);

                        if (node != EngineSetting.INDEX_NOT_FOUND)
                            addNodeBoxes(treeNodeStruct, node, rootBlockX + blockX, rootBlockY + blockY,
                                    rootBlockZ + blockZ, minX, minY, minZ, maxX, maxY, maxZ, out);
                    }
        }
    }

    private void addNodeBoxes(
            TreeNodeStruct treeNodeStruct,
            int node,
            int blockX,
            int blockY,
            int blockZ,
            float minX,
            float minY,
            float minZ,
            float maxX,
            float maxY,
            float maxZ,
            FloatArrayList out) {

        int count = TreeNodeBoxUtility.resolveBoxes(treeNodeStruct, node, 0, boxes);
        float scale = 1f / resolution;

        for (int box = 0; box < count; box++) {

            int base = box * EngineSetting.BOX_INT_STRIDE;
            float boxMinX = blockX + boxes[base + EngineSetting.BOX_MIN_X] * scale;
            float boxMinY = blockY + boxes[base + EngineSetting.BOX_MIN_Y] * scale;
            float boxMinZ = blockZ + boxes[base + EngineSetting.BOX_MIN_Z] * scale;
            float boxMaxX = blockX + boxes[base + EngineSetting.BOX_MAX_X] * scale;
            float boxMaxY = blockY + boxes[base + EngineSetting.BOX_MAX_Y] * scale;
            float boxMaxZ = blockZ + boxes[base + EngineSetting.BOX_MAX_Z] * scale;

            if (boxMaxX <= minX || boxMinX >= maxX || boxMaxY <= minY || boxMinY >= maxY
                    || boxMaxZ <= minZ || boxMinZ >= maxZ)
                continue;

            out.add(boxMinX);
            out.add(boxMinY);
            out.add(boxMinZ);
            out.add(boxMaxX);
            out.add(boxMaxY);
            out.add(boxMaxZ);
        }
    }
}
