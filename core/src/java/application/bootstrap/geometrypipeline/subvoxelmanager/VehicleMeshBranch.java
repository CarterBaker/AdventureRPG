package application.bootstrap.geometrypipeline.subvoxelmanager;

import application.bootstrap.geometrypipeline.GeometrySetting;
import application.bootstrap.geometrypipeline.mesh.MeshInstance;
import application.bootstrap.geometrypipeline.subvoxel.SubVoxelGridStruct;
import application.bootstrap.geometrypipeline.subvoxel.SubVoxelQuadListStruct;
import application.bootstrap.itempipeline.ItemSetting;
import application.bootstrap.renderpipeline.RenderSetting;
import application.bootstrap.vehiclepipeline.VehicleSetting;
import application.bootstrap.vehiclepipeline.vehicle.VehicleHandle;
import application.bootstrap.vehiclepipeline.vehicle.VehicleInstance;
import application.bootstrap.vehiclepipeline.vehicle.VehiclePartRole;
import application.bootstrap.vehiclepipeline.vehicle.VehiclePartStruct;
import application.bootstrap.vehiclepipeline.vehiclemanager.VehicleClothBranch;
import engine.root.BranchPackage;
import engine.root.EngineSetting;
import engine.util.mathematics.extras.NormalUtility;
import it.unimi.dsi.fastutil.floats.FloatArrayList;
import it.unimi.dsi.fastutil.objects.ObjectArrayList;
import it.unimi.dsi.fastutil.shorts.ShortArrayList;

public class VehicleMeshBranch extends BranchPackage {

    /*
     * Meshes vehicles. A vehicle's parts fill their boxes into a sub-voxel grid in data order, a later part taking a
     * cell from an earlier one: the solid parts make the grid riders and cargo collide with, the parts that never
     * move are meshed together into the hull meshes and each moving part is meshed alone, all through
     * SubVoxelManager's one greedy mesher, so a long plank is one quad end to end. Rope and netting are flat quads
     * laid beside them, each written from both sides. A vehicle being built is meshed once in the order its courses are
     * fitted, every course closed on all sides, with where each one's indices end, so drawing only the first of them
     * shows it as far as it has come. Every frame the cloth and the anchor cables are written as
     * sheets of quads through their stepped points, every cable two crossed ribbons along each link; every beam, flame
     * and line of light a vehicle glows with is two crossed ribbons too, and every point of light an orb; cloth
     * carrying a design goes into the painted layout with the design laid once across the whole cloth. A mesh is cut
     * before it passes the mesh vertex limit, and the triangles a set of parts draws are counted through the same
     * mesher without building a mesh, so a design is measured exactly as it will be drawn. Hull and part meshing run
     * on the main thread.
     */

    // Internal
    private SubVoxelManager subVoxelManager;

    // Quads
    private FloatArrayList quadVertices;
    private ShortArrayList quadIndices;
    private float[] corners;

    // Mesh
    private SubVoxelGridStruct meshSubVoxelGridStruct;

    // Count
    private SubVoxelGridStruct countSubVoxelGridStruct;
    private SubVoxelQuadListStruct countSubVoxelQuadListStruct;

    // Rig
    private float[] sheetNormal;

    // Internal \\

    @Override
    protected void create() {

        // Quads
        this.quadVertices = new FloatArrayList();
        this.quadIndices = new ShortArrayList();
        this.corners = new float[RenderSetting.QUAD_VERTEX_COUNT * EngineSetting.AXIS_COUNT];

        // Mesh
        this.meshSubVoxelGridStruct = new SubVoxelGridStruct();

        // Count
        this.countSubVoxelGridStruct = new SubVoxelGridStruct();
        this.countSubVoxelQuadListStruct = new SubVoxelQuadListStruct();

        // Rig
        this.sheetNormal = new float[EngineSetting.AXIS_COUNT];
    }

    @Override
    protected void get() {
        this.subVoxelManager = get(SubVoxelManager.class);
    }

    // Grid \\

    public SubVoxelGridStruct buildSolidGrid(ObjectArrayList<VehiclePartStruct> vehiclePartStructs) {

        SubVoxelGridStruct subVoxelGridStruct = new SubVoxelGridStruct();

        for (int partIndex = 0; partIndex < vehiclePartStructs.size(); partIndex++)
            if (vehiclePartStructs.get(partIndex).getRole().isSolid())
                rasterize(subVoxelGridStruct, vehiclePartStructs.get(partIndex), partIndex);

        return subVoxelGridStruct;
    }

    private void rasterize(SubVoxelGridStruct subVoxelGridStruct, VehiclePartStruct vehiclePartStruct, int partIndex) {
        for (int box = 0; box < vehiclePartStruct.getBoxCount(); box++)
            subVoxelGridStruct.fillBox(
                    vehiclePartStruct.getBoxBound(box, EngineSetting.BOX_MIN_X),
                    vehiclePartStruct.getBoxBound(box, EngineSetting.BOX_MIN_Y),
                    vehiclePartStruct.getBoxBound(box, EngineSetting.BOX_MIN_Z),
                    vehiclePartStruct.getBoxBound(box, EngineSetting.BOX_MAX_X),
                    vehiclePartStruct.getBoxBound(box, EngineSetting.BOX_MAX_Y),
                    vehiclePartStruct.getBoxBound(box, EngineSetting.BOX_MAX_Z),
                    partIndex,
                    false);
    }

    // Mesh \\

    public ObjectArrayList<MeshInstance> buildHullMeshes(ObjectArrayList<VehiclePartStruct> vehiclePartStructs) {

        int[] partTiles = resolvePartTiles(vehiclePartStructs);

        meshSubVoxelGridStruct.clear();

        for (int partIndex = 0; partIndex < vehiclePartStructs.size(); partIndex++)
            if (vehiclePartStructs.get(partIndex).getRole().isStatic())
                rasterize(meshSubVoxelGridStruct, vehiclePartStructs.get(partIndex), partIndex);

        ObjectArrayList<MeshInstance> meshInstances = subVoxelManager.createGridMeshes(
                meshSubVoxelGridStruct, partTiles);

        quadVertices.clear();
        quadIndices.clear();

        for (int partIndex = 0; partIndex < vehiclePartStructs.size(); partIndex++)
            if (vehiclePartStructs.get(partIndex).getRole().isStatic())
                emitPartQuads(vehiclePartStructs.get(partIndex), partTiles[partIndex], meshInstances);

        flushQuads(meshInstances);

        return meshInstances;
    }

    public void buildPartMeshes(ObjectArrayList<VehiclePartStruct> vehiclePartStructs) {

        int[] partTiles = resolvePartTiles(vehiclePartStructs);

        for (int partIndex = 0; partIndex < vehiclePartStructs.size(); partIndex++) {

            VehiclePartStruct vehiclePartStruct = vehiclePartStructs.get(partIndex);

            if (vehiclePartStruct.getRole().isStatic())
                continue;

            meshSubVoxelGridStruct.clear();
            rasterize(meshSubVoxelGridStruct, vehiclePartStruct, partIndex);

            ObjectArrayList<MeshInstance> meshInstances = subVoxelManager.createGridMeshes(
                    meshSubVoxelGridStruct, partTiles);

            quadVertices.clear();
            quadIndices.clear();
            emitPartQuads(vehiclePartStruct, partTiles[partIndex], meshInstances);
            flushQuads(meshInstances);

            for (int i = 0; i < meshInstances.size(); i++)
                vehiclePartStruct.addMesh(meshInstances.get(i));
        }
    }

    public ObjectArrayList<MeshInstance> buildCourseMeshes(
            ObjectArrayList<VehiclePartStruct> courses,
            SubVoxelGridStruct subVoxelGridStruct,
            int[] courseIndexEnds) {

        ObjectArrayList<MeshInstance> meshInstances = new ObjectArrayList<>();
        int[] courseTiles = resolvePartTiles(courses);
        SubVoxelQuadListStruct courseSubVoxelQuadListStruct = new SubVoxelQuadListStruct();

        subVoxelManager.meshGrid(subVoxelGridStruct, new boolean[courses.size()], countSubVoxelQuadListStruct);
        countSubVoxelQuadListStruct.sortByPart(courses.size(), courseIndexEnds, courseSubVoxelQuadListStruct);
        quadVertices.clear();
        quadIndices.clear();

        int drawnQuads = 0;
        int firstQuad = 0;

        for (int course = 0; course < courses.size(); course++) {

            int lastQuad = courseIndexEnds[course];

            emitGridQuads(courseSubVoxelQuadListStruct, firstQuad, lastQuad, courseTiles, meshInstances);
            emitPartQuads(courses.get(course), courseTiles[course], meshInstances);
            drawnQuads += lastQuad - firstQuad
                    + courses.get(course).getQuadCount() * GeometrySetting.VEHICLE_QUAD_SIDES;
            courseIndexEnds[course] = drawnQuads * RenderSetting.QUAD_INDEX_COUNT;
            firstQuad = lastQuad;
        }

        flushQuads(meshInstances);

        return meshInstances;
    }

    private void emitGridQuads(
            SubVoxelQuadListStruct subVoxelQuadListStruct,
            int firstQuad,
            int lastQuad,
            int[] partTiles,
            ObjectArrayList<MeshInstance> meshInstances) {

        int quadsPerMesh = GeometrySetting.MESH_VERT_LIMIT / RenderSetting.QUAD_VERTEX_COUNT;
        int first = firstQuad;

        while (first < lastQuad) {

            int held = quadIndices.size() / RenderSetting.QUAD_INDEX_COUNT;
            int last = Math.min(lastQuad, first + quadsPerMesh - held);

            subVoxelManager.emitQuads(
                    subVoxelQuadListStruct, first, last, partTiles, quadVertices, quadIndices);
            first = last;

            if (quadIndices.size() / RenderSetting.QUAD_INDEX_COUNT == quadsPerMesh)
                flushQuads(meshInstances);
        }
    }

    private void emitPartQuads(
            VehiclePartStruct vehiclePartStruct,
            int tile,
            ObjectArrayList<MeshInstance> meshInstances) {

        int sideVertices = RenderSetting.QUAD_VERTEX_COUNT * GeometrySetting.VEHICLE_QUAD_SIDES;

        for (int quad = 0; quad < vehiclePartStruct.getQuadCount(); quad++) {

            if (quadVertices.size() / GeometrySetting.SUB_VOXEL_VERTEX_STRIDE + sideVertices
                    > GeometrySetting.MESH_VERT_LIMIT)
                flushQuads(meshInstances);

            int face = vehiclePartStruct.getQuadFace(quad);
            int axis = subVoxelManager.getFaceAxis(face);
            int back = subVoxelManager.resolveFace(axis, subVoxelManager.getFaceNormal(face, axis) < 0);

            writePartCorners(vehiclePartStruct, quad, false);
            subVoxelManager.emitQuad(face, corners, tile, quadVertices, quadIndices);
            writePartCorners(vehiclePartStruct, quad, true);
            subVoxelManager.emitQuad(back, corners, tile, quadVertices, quadIndices);
        }
    }

    private void writePartCorners(VehiclePartStruct vehiclePartStruct, int quad, boolean reversed) {

        float scale = 1f / EngineSetting.SUB_VOXEL_RESOLUTION;

        for (int corner = 0; corner < RenderSetting.QUAD_VERTEX_COUNT; corner++) {

            int source = reversed ? RenderSetting.QUAD_VERTEX_COUNT - 1 - corner : corner;

            for (int axis = 0; axis < EngineSetting.AXIS_COUNT; axis++)
                corners[corner * EngineSetting.AXIS_COUNT + axis] =
                        vehiclePartStruct.getQuadCorner(quad, source, axis) * scale;
        }
    }

    private void flushQuads(ObjectArrayList<MeshInstance> meshInstances) {

        if (quadIndices.isEmpty())
            return;

        meshInstances.add(subVoxelManager.createMesh(quadVertices, quadIndices));
        quadVertices.clear();
        quadIndices.clear();
    }

    // Rig \\

    public void writeRig(
            VehicleInstance vehicleInstance,
            int cableTile,
            FloatArrayList rigVertices,
            ShortArrayList rigIndices,
            FloatArrayList paintedVertices,
            ShortArrayList paintedIndices) {

        writeCloth(vehicleInstance, rigVertices, rigIndices, paintedVertices, paintedIndices);
        writeCables(vehicleInstance, cableTile, rigVertices, rigIndices);
    }

    private void writeCloth(
            VehicleInstance vehicleInstance,
            FloatArrayList rigVertices,
            ShortArrayList rigIndices,
            FloatArrayList paintedVertices,
            ShortArrayList paintedIndices) {

        VehicleHandle vehicleHandle = vehicleInstance.getVehicleHandle();
        float[] points = vehicleInstance.getClothPoints();

        for (int clothIndex = 0; clothIndex < vehicleHandle.getClothCount(); clothIndex++) {

            VehiclePartStruct vehiclePartStruct = vehicleHandle.getCloth(clothIndex);
            int tile = vehicleHandle.getClothTile(clothIndex);
            int designTile = vehicleHandle.getClothDesignTile(clothIndex);
            boolean sail = vehiclePartStruct.getRole() == VehiclePartRole.SAIL;
            int axis = sail ? EngineSetting.AXIS_X : EngineSetting.AXIS_Z;

            for (int row = 0; row + 1 < VehicleSetting.VEHICLE_CLOTH_ROWS; row++)
                for (int column = 0; column + 1 < VehicleSetting.VEHICLE_CLOTH_COLUMNS; column++) {

                    copyCorner(points, VehicleClothBranch.toBase(clothIndex, column, row), 0);
                    copyCorner(points, VehicleClothBranch.toBase(clothIndex, column, row + 1), 1);
                    copyCorner(points, VehicleClothBranch.toBase(clothIndex, column + 1, row + 1),
                            GeometrySetting.QUAD_CORNER_THIRD);
                    copyCorner(points, VehicleClothBranch.toBase(clothIndex, column + 1, row),
                            GeometrySetting.QUAD_CORNER_FOURTH);

                    if (designTile != 0)
                        writeDesignSheet(sail, column, row, designTile, paintedVertices, paintedIndices);
                    else
                        writeSheet(axis, tile, rigVertices, rigIndices);
                }
        }
    }

    private void writeCables(
            VehicleInstance vehicleInstance,
            int cableTile,
            FloatArrayList rigVertices,
            ShortArrayList rigIndices) {

        float[] points = vehicleInstance.getCablePoints();
        float half = GeometrySetting.VEHICLE_CABLE_HALF_WIDTH;

        for (int anchorIndex = 0; anchorIndex < vehicleInstance.getVehicleHandle().getAnchorCount(); anchorIndex++) {

            if (vehicleInstance.getAnchorPayout(anchorIndex) <= 0f)
                continue;

            for (int link = 0; link + 1 < VehicleSetting.VEHICLE_CABLE_POINTS; link++) {

                int from = (anchorIndex * VehicleSetting.VEHICLE_CABLE_POINTS + link) * EngineSetting.AXIS_COUNT;
                int to = from + EngineSetting.AXIS_COUNT;

                writeRibbon(points, from, to, half, 0f, EngineSetting.AXIS_Z, cableTile, rigVertices, rigIndices);
                writeRibbon(points, from, to, 0f, half, EngineSetting.AXIS_X, cableTile, rigVertices, rigIndices);
            }
        }
    }

    public void writeGlows(
            FloatArrayList glows,
            int[] glowTiles,
            FloatArrayList rigVertices,
            ShortArrayList rigIndices) {

        float[] glow = glows.elements();

        for (int base = 0; base < glows.size(); base += VehicleSetting.GLOW_FLOATS) {

            float half = glow[base + VehicleSetting.GLOW_HALF_WIDTH];
            int tile = glowTiles[(int) glow[base + VehicleSetting.GLOW_KIND]];
            float acrossX = glow[base + VehicleSetting.GLOW_TO + EngineSetting.AXIS_Z]
                    - glow[base + EngineSetting.AXIS_Z];
            float acrossZ = glow[base] - glow[base + VehicleSetting.GLOW_TO];
            float across = (float) Math.sqrt(acrossX * acrossX + acrossZ * acrossZ);
            float rise = Math.abs(glow[base + VehicleSetting.GLOW_TO + EngineSetting.AXIS_Y]
                    - glow[base + EngineSetting.AXIS_Y]);

            if (across + rise <= 0f) {
                writeOrb(glow, base, half, tile, rigVertices, rigIndices);
                continue;
            }

            if (across > 0f)
                writeRibbon(glow, base, base + VehicleSetting.GLOW_TO, acrossX / across * half,
                        acrossZ / across * half, EngineSetting.AXIS_Y, tile, rigVertices, rigIndices);
            else
                writeRibbon(glow, base, base + VehicleSetting.GLOW_TO, half, 0f, EngineSetting.AXIS_Z, tile,
                        rigVertices, rigIndices);

            writeUprightRibbon(glow, base, half, tile, rigVertices, rigIndices);
        }
    }

    private void writeUprightRibbon(
            float[] glow,
            int base,
            float half,
            int tile,
            FloatArrayList rigVertices,
            ShortArrayList rigIndices) {

        int to = base + VehicleSetting.GLOW_TO;

        setCorner(0, glow[base], glow[base + EngineSetting.AXIS_Y] - half, glow[base + EngineSetting.AXIS_Z]);
        setCorner(1, glow[to], glow[to + EngineSetting.AXIS_Y] - half, glow[to + EngineSetting.AXIS_Z]);
        setCorner(GeometrySetting.QUAD_CORNER_THIRD, glow[to], glow[to + EngineSetting.AXIS_Y] + half,
                glow[to + EngineSetting.AXIS_Z]);
        setCorner(GeometrySetting.QUAD_CORNER_FOURTH, glow[base], glow[base + EngineSetting.AXIS_Y] + half,
                glow[base + EngineSetting.AXIS_Z]);
        writeSheet(EngineSetting.AXIS_Z, tile, rigVertices, rigIndices);
    }

    private void writeOrb(
            float[] glow,
            int base,
            float half,
            int tile,
            FloatArrayList rigVertices,
            ShortArrayList rigIndices) {

        float waist = half * VehicleSetting.GLOW_ORB_WAIST;

        for (int axis = 0; axis < EngineSetting.AXIS_COUNT; axis++)
            writeBlock(glow, base, axis == EngineSetting.AXIS_X ? half : waist,
                    axis == EngineSetting.AXIS_Y ? half : waist, axis == EngineSetting.AXIS_Z ? half : waist, tile,
                    rigVertices, rigIndices);
    }

    private void writeBlock(
            float[] glow,
            int base,
            float halfX,
            float halfY,
            float halfZ,
            int tile,
            FloatArrayList rigVertices,
            ShortArrayList rigIndices) {

        float x = glow[base];
        float y = glow[base + EngineSetting.AXIS_Y];
        float z = glow[base + EngineSetting.AXIS_Z];

        for (int side = -1; side <= 1; side += EngineSetting.SIGNS_PER_AXIS) {

            setCorner(0, x + side * halfX, y - halfY, z - halfZ);
            setCorner(1, x + side * halfX, y + halfY, z - halfZ);
            setCorner(GeometrySetting.QUAD_CORNER_THIRD, x + side * halfX, y + halfY, z + halfZ);
            setCorner(GeometrySetting.QUAD_CORNER_FOURTH, x + side * halfX, y - halfY, z + halfZ);
            writeSheet(EngineSetting.AXIS_X, tile, rigVertices, rigIndices);

            setCorner(0, x - halfX, y + side * halfY, z - halfZ);
            setCorner(1, x + halfX, y + side * halfY, z - halfZ);
            setCorner(GeometrySetting.QUAD_CORNER_THIRD, x + halfX, y + side * halfY, z + halfZ);
            setCorner(GeometrySetting.QUAD_CORNER_FOURTH, x - halfX, y + side * halfY, z + halfZ);
            writeSheet(EngineSetting.AXIS_Y, tile, rigVertices, rigIndices);

            setCorner(0, x - halfX, y - halfY, z + side * halfZ);
            setCorner(1, x + halfX, y - halfY, z + side * halfZ);
            setCorner(GeometrySetting.QUAD_CORNER_THIRD, x + halfX, y + halfY, z + side * halfZ);
            setCorner(GeometrySetting.QUAD_CORNER_FOURTH, x - halfX, y + halfY, z + side * halfZ);
            writeSheet(EngineSetting.AXIS_Z, tile, rigVertices, rigIndices);
        }
    }

    private void writeRibbon(
            float[] points,
            int from,
            int to,
            float spreadX,
            float spreadZ,
            int axis,
            int tile,
            FloatArrayList rigVertices,
            ShortArrayList rigIndices) {

        int fromY = from + EngineSetting.AXIS_Y;
        int fromZ = from + EngineSetting.AXIS_Z;
        int toY = to + EngineSetting.AXIS_Y;
        int toZ = to + EngineSetting.AXIS_Z;

        setCorner(0, points[from] - spreadX, points[fromY], points[fromZ] - spreadZ);
        setCorner(1, points[to] - spreadX, points[toY], points[toZ] - spreadZ);
        setCorner(GeometrySetting.QUAD_CORNER_THIRD, points[to] + spreadX, points[toY], points[toZ] + spreadZ);
        setCorner(GeometrySetting.QUAD_CORNER_FOURTH, points[from] + spreadX, points[fromY], points[fromZ] + spreadZ);
        writeSheet(axis, tile, rigVertices, rigIndices);
    }

    private void writeSheet(int axis, int tile, FloatArrayList rigVertices, ShortArrayList rigIndices) {

        int sideVertices = RenderSetting.QUAD_VERTEX_COUNT * GeometrySetting.VEHICLE_QUAD_SIDES;

        if (rigVertices.size() / GeometrySetting.SUB_VOXEL_VERTEX_STRIDE
                + sideVertices > GeometrySetting.MESH_VERT_LIMIT)
            return;

        subVoxelManager.emitQuad(subVoxelManager.resolveFace(axis, true), corners, tile, rigVertices, rigIndices);
        reverseCorners();
        subVoxelManager.emitQuad(subVoxelManager.resolveFace(axis, false), corners, tile, rigVertices, rigIndices);
    }

    private void writeDesignSheet(
            boolean sail,
            int column,
            int row,
            int tile,
            FloatArrayList paintedVertices,
            ShortArrayList paintedIndices) {

        int sideVertices = RenderSetting.QUAD_VERTEX_COUNT * GeometrySetting.VEHICLE_QUAD_SIDES;

        if (paintedVertices.size() / ItemSetting.PAINTED_ITEM_VERTEX_STRIDE + sideVertices
                > GeometrySetting.MESH_VERT_LIMIT)
            return;

        NormalUtility.resolveQuadNormal(corners, sheetNormal);

        for (int side = 0; side < GeometrySetting.VEHICLE_QUAD_SIDES; side++) {

            boolean front = side == 0;
            float facing = front ? 1f : -1f;
            int[] indexCorners = front ? GeometrySetting.QUAD_INDEX_CORNERS
                    : GeometrySetting.QUAD_INDEX_CORNERS_REVERSED;
            int base = paintedVertices.size() / ItemSetting.PAINTED_ITEM_VERTEX_STRIDE;

            writeDesignCorner(0, sail, column, row, facing, tile, paintedVertices);
            writeDesignCorner(1, sail, column, row + 1, facing, tile, paintedVertices);
            writeDesignCorner(GeometrySetting.QUAD_CORNER_THIRD, sail, column + 1, row + 1, facing, tile,
                    paintedVertices);
            writeDesignCorner(GeometrySetting.QUAD_CORNER_FOURTH, sail, column + 1, row, facing, tile,
                    paintedVertices);

            for (int i = 0; i < indexCorners.length; i++)
                paintedIndices.add((short) (base + indexCorners[i]));
        }
    }

    private void writeDesignCorner(
            int corner,
            boolean sail,
            int column,
            int row,
            float facing,
            int tile,
            FloatArrayList paintedVertices) {

        int base = corner * EngineSetting.AXIS_COUNT;
        float across = (float) column / (VehicleSetting.VEHICLE_CLOTH_COLUMNS - 1);
        float down = (float) row / (VehicleSetting.VEHICLE_CLOTH_ROWS - 1);

        paintedVertices.add(corners[base]);
        paintedVertices.add(corners[base + EngineSetting.AXIS_Y]);
        paintedVertices.add(corners[base + EngineSetting.AXIS_Z]);
        paintedVertices.add(sheetNormal[EngineSetting.AXIS_X] * facing);
        paintedVertices.add(sheetNormal[EngineSetting.AXIS_Y] * facing);
        paintedVertices.add(sheetNormal[EngineSetting.AXIS_Z] * facing);
        paintedVertices.add(sail ? across : down);
        paintedVertices.add(sail ? 1f - down : 1f - across);
        paintedVertices.add(tile);
    }

    private void copyCorner(float[] points, int base, int corner) {
        setCorner(corner, points[base], points[base + EngineSetting.AXIS_Y], points[base + EngineSetting.AXIS_Z]);
    }

    private void setCorner(int corner, float x, float y, float z) {

        int base = corner * EngineSetting.AXIS_COUNT;

        corners[base] = x;
        corners[base + EngineSetting.AXIS_Y] = y;
        corners[base + EngineSetting.AXIS_Z] = z;
    }

    private void reverseCorners() {

        int second = EngineSetting.AXIS_COUNT;
        int fourth = GeometrySetting.QUAD_CORNER_FOURTH * EngineSetting.AXIS_COUNT;

        for (int axis = 0; axis < EngineSetting.AXIS_COUNT; axis++) {

            float swap = corners[second + axis];

            corners[second + axis] = corners[fourth + axis];
            corners[fourth + axis] = swap;
        }
    }

    // Count \\

    public int countTriangles(ObjectArrayList<VehiclePartStruct> vehiclePartStructs) {

        countSubVoxelGridStruct.clear();

        for (int partIndex = 0; partIndex < vehiclePartStructs.size(); partIndex++)
            if (vehiclePartStructs.get(partIndex).getRole().isStatic())
                rasterize(countSubVoxelGridStruct, vehiclePartStructs.get(partIndex), partIndex);

        subVoxelManager.meshGrid(countSubVoxelGridStruct, null, countSubVoxelQuadListStruct);

        int quads = countSubVoxelQuadListStruct.size();

        for (int partIndex = 0; partIndex < vehiclePartStructs.size(); partIndex++) {

            if (vehiclePartStructs.get(partIndex).getRole().isStatic())
                continue;

            countSubVoxelGridStruct.clear();
            rasterize(countSubVoxelGridStruct, vehiclePartStructs.get(partIndex), partIndex);
            subVoxelManager.meshGrid(countSubVoxelGridStruct, null, countSubVoxelQuadListStruct);
            quads += countSubVoxelQuadListStruct.size();
        }

        countSubVoxelGridStruct.clear();

        for (int partIndex = 0; partIndex < vehiclePartStructs.size(); partIndex++)
            quads += vehiclePartStructs.get(partIndex).getQuadCount() * GeometrySetting.VEHICLE_QUAD_SIDES;

        return quads * GeometrySetting.QUAD_TRIANGLE_COUNT;
    }

    // Utility \\

    private int[] resolvePartTiles(ObjectArrayList<VehiclePartStruct> vehiclePartStructs) {

        int[] partTiles = new int[vehiclePartStructs.size()];

        for (int partIndex = 0; partIndex < vehiclePartStructs.size(); partIndex++)
            partTiles[partIndex] = subVoxelManager.resolveTile(vehiclePartStructs.get(partIndex).getTextureName());

        return partTiles;
    }
}
