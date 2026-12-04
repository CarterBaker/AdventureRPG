package application.bootstrap.vehiclepipeline.vehiclemanager;

import application.bootstrap.geometrypipeline.mesh.MeshInstance;
import application.bootstrap.geometrypipeline.meshmanager.MeshManager;
import application.bootstrap.geometrypipeline.model.ModelInstance;
import application.bootstrap.geometrypipeline.subvoxelmanager.SubVoxelManager;
import application.bootstrap.geometrypipeline.vao.VAOHandle;
import application.bootstrap.geometrypipeline.vaomanager.VAOManager;
import application.bootstrap.itempipeline.itemdefinition.ItemDefinitionHandle;
import application.bootstrap.itempipeline.itemmodelmanager.ItemModelManager;
import application.bootstrap.renderpipeline.fbo.FBOInstance;
import application.bootstrap.renderpipeline.rendermanager.RenderManager;
import application.bootstrap.shaderpipeline.materialmanager.MaterialManager;
import application.bootstrap.vehiclepipeline.util.VehicleSpaceUtility;
import application.bootstrap.vehiclepipeline.vehicle.VehicleCargoInstance;
import application.bootstrap.vehiclepipeline.vehicle.VehicleHandle;
import application.bootstrap.vehiclepipeline.vehicle.VehicleInstance;
import application.bootstrap.vehiclepipeline.vehicle.VehiclePartRole;
import application.bootstrap.vehiclepipeline.vehicle.VehiclePartStruct;
import application.bootstrap.worldpipeline.world.WorldHandle;
import application.kernel.windowpipeline.window.WindowInstance;
import engine.root.EngineSetting;
import engine.root.SystemPackage;
import engine.util.mathematics.matrices.Matrix4;
import engine.util.mathematics.quaternions.Quaternion;
import it.unimi.dsi.fastutil.floats.FloatArrayList;
import it.unimi.dsi.fastutil.objects.ObjectArrayList;
import it.unimi.dsi.fastutil.shorts.ShortArrayList;

public class VehicleRenderSystem extends SystemPackage {

    /*
     * Draws every vehicle near a viewer into a window's world target. Its hull
     * and parts draw with the vehicle material, which repeats each part's
     * texture once per block across faces merged over many blocks, and its
     * cargo with the item material worn gear uses; both write the same
     * G-buffer and are lit like everything else. A vehicle is placed relative
     * to the viewer's chunk: its hull meshes through its own transform, each
     * moving part through that transform and its own pose, an anchor only
     * while it is aboard, and every cargo item through the vehicle's transform
     * and its own placement on the vehicle's grid, save a container standing
     * open, which the inventory draws open where it lies. Its cloth and its
     * anchors' cables are drawn as they were last stepped, every sail and
     * flag a sheet of quads through its points and every cable two crossed
     * ribbons along its links, written each frame into one rig mesh from a
     * pool the frame's vehicles share, the vehicle's one draw for all of it.
     * Cloth carrying a design is written apart into a painted rig mesh of a
     * second pool, its texture coordinates running once across the cloth so
     * the design is squashed to fit it, and drawn through the vehicle
     * material's painted twin, which filters it smooth. Every draw takes a model of its own from ItemModelManager. Held
     * vehicles are not drawn; pushVehicle() draws any one vehicle, a
     * recording's puppets included.
     */

    // Internal
    private RenderManager renderManager;
    private MaterialManager materialManager;
    private ItemModelManager itemModelManager;
    private VehicleManager vehicleManager;
    private VehicleCargoSystem vehicleCargoSystem;
    private SubVoxelManager subVoxelManager;
    private MeshManager meshManager;
    private VAOManager vaoManager;

    // Material
    private int vehicleMaterialID;
    private int equipmentMaterialID;
    private int cableTile;

    // Rig — meshes written afresh each frame, one to each vehicle drawn, and the next one free
    private VAOHandle rigVAO;
    private ObjectArrayList<MeshInstance> rigMeshes;
    private int rigCursor;
    private FloatArrayList rigVertices;
    private ShortArrayList rigIndices;
    private float[] cornerScratch;

    // Designs — painted rig meshes for cloth carrying a design, pooled the same way
    private VAOHandle paintedVAO;
    private ObjectArrayList<MeshInstance> paintedMeshes;
    private int paintedCursor;
    private FloatArrayList paintedVertices;
    private ShortArrayList paintedIndices;
    private float[] normalScratch;

    // Scratch
    private Matrix4 vehicleMatrix;
    private Matrix4 partMatrix;
    private Matrix4 turnMatrix;
    private Matrix4 drawMatrix;
    private Quaternion turnScratch;

    // Base \\

    @Override
    protected void create() {

        // Scratch
        this.vehicleMatrix = new Matrix4();
        this.partMatrix = new Matrix4();
        this.turnMatrix = new Matrix4();
        this.drawMatrix = new Matrix4();
        this.turnScratch = new Quaternion();

        // Rig
        this.rigMeshes = new ObjectArrayList<>();
        this.rigVertices = new FloatArrayList();
        this.rigIndices = new ShortArrayList();
        this.cornerScratch = new float[EngineSetting.QUAD_VERTEX_COUNT * EngineSetting.AXIS_COUNT];

        // Designs
        this.paintedMeshes = new ObjectArrayList<>();
        this.paintedVertices = new FloatArrayList();
        this.paintedIndices = new ShortArrayList();
        this.normalScratch = new float[EngineSetting.AXIS_COUNT];
    }

    @Override
    protected void get() {
        this.renderManager = get(RenderManager.class);
        this.materialManager = get(MaterialManager.class);
        this.itemModelManager = get(ItemModelManager.class);
        this.vehicleManager = get(VehicleManager.class);
        this.vehicleCargoSystem = get(VehicleCargoSystem.class);
        this.subVoxelManager = get(SubVoxelManager.class);
        this.meshManager = get(MeshManager.class);
        this.vaoManager = get(VAOManager.class);
    }

    @Override
    protected void awake() {

        // Material
        this.vehicleMaterialID = materialManager.getMaterialIDFromMaterialName(EngineSetting.VEHICLE_ITEM_MATERIAL);
        this.equipmentMaterialID = materialManager.getMaterialIDFromMaterialName(
                EngineSetting.EQUIPMENT_ITEM_MATERIAL);
        this.cableTile = subVoxelManager.resolveTile(EngineSetting.VEHICLE_CABLE_TEXTURE);

        // Rig
        this.rigVAO = vaoManager.getVAOHandleFromVAOName(EngineSetting.SUB_VOXEL_VAO);

        // Designs
        this.paintedVAO = vaoManager.getVAOHandleFromVAOName(EngineSetting.PAINTED_ITEM_VAO);
    }

    // Every rig mesh free again for the frame's vehicles
    @Override
    protected void render() {
        rigCursor = 0;
        paintedCursor = 0;
    }

    @Override
    protected void dispose() {

        for (int i = 0; i < rigMeshes.size(); i++)
            meshManager.removeMesh(rigMeshes.get(i));

        for (int i = 0; i < paintedMeshes.size(); i++)
            meshManager.removeMesh(paintedMeshes.get(i));

        rigMeshes.clear();
        paintedMeshes.clear();
    }

    // Render \\

    public void pushVehicles(
            WorldHandle worldHandle,
            long viewerChunkCoordinate,
            FBOInstance targetFbo,
            WindowInstance window) {

        if (vehicleManager.isHeld())
            return;

        ObjectArrayList<VehicleInstance> vehicles = vehicleManager.getVehicles();

        for (int i = 0; i < vehicles.size(); i++)
            pushVehicle(vehicles.get(i), worldHandle, viewerChunkCoordinate, targetFbo, window);
    }

    // The vehicle, when it floats in the viewer's world near enough to be seen
    public void pushVehicle(
            VehicleInstance vehicle,
            WorldHandle worldHandle,
            long viewerChunkCoordinate,
            FBOInstance targetFbo,
            WindowInstance window) {

        if (vehicle.getWorldHandle() != worldHandle || !VehicleSpaceUtility.composeModelMatrix(
                vehicle, viewerChunkCoordinate, EngineSetting.VEHICLE_RENDER_CHUNK_RADIUS, vehicleMatrix))
            return;

        pushHull(vehicle, targetFbo, window);
        pushParts(vehicle, targetFbo, window);
        pushRig(vehicle, targetFbo, window);
        pushCargo(vehicle, targetFbo, window);
    }

    private void pushHull(VehicleInstance vehicle, FBOInstance targetFbo, WindowInstance window) {

        ObjectArrayList<MeshInstance> hullMeshes = vehicle.getVehicleHandle().getHullMeshes();

        for (int i = 0; i < hullMeshes.size(); i++)
            pushMesh(hullMeshes.get(i), vehicleMaterialID, vehicleMatrix, targetFbo, window);
    }

    private void pushParts(VehicleInstance vehicle, FBOInstance targetFbo, WindowInstance window) {

        VehicleHandle vehicleHandle = vehicle.getVehicleHandle();

        for (int partIndex = 0; partIndex < vehicleHandle.getPartCount(); partIndex++) {

            VehiclePartStruct part = vehicleHandle.getPart(partIndex);

            if (part.getRole().isStatic() || part.getRole().isCloth())
                continue;

            VehicleSpaceUtility.composePartMatrix(vehicle, part, turnScratch, turnMatrix, partMatrix);
            drawMatrix.set(vehicleMatrix).multiply(partMatrix);

            ObjectArrayList<MeshInstance> meshes = part.getMeshes();

            for (int i = 0; i < meshes.size(); i++)
                pushMesh(meshes.get(i), vehicleMaterialID, drawMatrix, targetFbo, window);
        }
    }

    // Every piece of cloth and every cable out written into the next rig mesh, and every piece carrying a design
    // into the next painted one, each drawn through the vehicle's transform, nothing drawn where there is nothing
    private void pushRig(VehicleInstance vehicle, FBOInstance targetFbo, WindowInstance window) {

        rigVertices.clear();
        rigIndices.clear();
        paintedVertices.clear();
        paintedIndices.clear();

        writeCloth(vehicle);
        writeCables(vehicle);

        if (!rigIndices.isEmpty())
            pushMesh(nextMesh(rigMeshes, rigCursor++, rigVAO, rigVertices, rigIndices), vehicleMaterialID,
                    vehicleMatrix, targetFbo, window);

        if (!paintedIndices.isEmpty())
            pushMesh(nextMesh(paintedMeshes, paintedCursor++, paintedVAO, paintedVertices, paintedIndices),
                    vehicleMaterialID, vehicleMatrix, targetFbo, window);
    }

    // The mesh of a pool at a cursor holding what was written, made the first time the pool reaches that far
    private MeshInstance nextMesh(
            ObjectArrayList<MeshInstance> pool,
            int cursor,
            VAOHandle vao,
            FloatArrayList vertices,
            ShortArrayList indices) {

        if (cursor < pool.size()) {
            meshManager.updateMesh(pool.get(cursor), vertices, indices);
            return pool.get(cursor);
        }

        MeshInstance mesh = meshManager.createMesh(vao, vertices, indices);
        pool.add(mesh);

        return mesh;
    }

    // Every piece of cloth as quads through its points, front and back
    private void writeCloth(VehicleInstance vehicle) {

        VehicleHandle vehicleHandle = vehicle.getVehicleHandle();
        float[] points = vehicle.getClothPoints();

        for (int clothIndex = 0; clothIndex < vehicleHandle.getClothCount(); clothIndex++) {

            VehiclePartStruct part = vehicleHandle.getCloth(clothIndex);
            int tile = vehicleHandle.getClothTile(clothIndex);
            int designTile = vehicleHandle.getClothDesignTile(clothIndex);
            boolean sail = part.getRole() == VehiclePartRole.SAIL;
            int axis = sail ? EngineSetting.AXIS_X : EngineSetting.AXIS_Z;

            for (int row = 0; row + 1 < EngineSetting.VEHICLE_CLOTH_ROWS; row++)
                for (int column = 0; column + 1 < EngineSetting.VEHICLE_CLOTH_COLUMNS; column++) {

                    copyCorner(points, VehicleClothBranch.toBase(clothIndex, column, row), 0);
                    copyCorner(points, VehicleClothBranch.toBase(clothIndex, column, row + 1), 1);
                    copyCorner(points, VehicleClothBranch.toBase(clothIndex, column + 1, row + 1), 2);
                    copyCorner(points, VehicleClothBranch.toBase(clothIndex, column + 1, row), 3);

                    if (designTile != 0)
                        writeDesignSheet(sail, column, row, designTile);
                    else
                        writeSheet(axis, tile);
                }
        }
    }

    // Every cable with any length out as two ribbons crossed along each link, one spread along the length and one
    // across it, front and back
    private void writeCables(VehicleInstance vehicle) {

        float[] points = vehicle.getCablePoints();
        float half = EngineSetting.VEHICLE_CABLE_HALF_WIDTH;

        for (int anchorIndex = 0; anchorIndex < vehicle.getVehicleHandle().getAnchorCount(); anchorIndex++) {

            if (vehicle.getAnchorPayout(anchorIndex) <= 0f)
                continue;

            for (int link = 0; link + 1 < EngineSetting.VEHICLE_CABLE_POINTS; link++) {

                int from = (anchorIndex * EngineSetting.VEHICLE_CABLE_POINTS + link) * EngineSetting.AXIS_COUNT;
                int to = from + EngineSetting.AXIS_COUNT;

                writeRibbon(points, from, to, half, 0f, EngineSetting.AXIS_Z);
                writeRibbon(points, from, to, 0f, half, EngineSetting.AXIS_X);
            }
        }
    }

    // One ribbon between two points of a cable, spread either side of its line along the length or across it
    private void writeRibbon(float[] points, int from, int to, float spreadX, float spreadZ, int axis) {

        setCorner(0, points[from] - spreadX, points[from + 1], points[from + 2] - spreadZ);
        setCorner(1, points[to] - spreadX, points[to + 1], points[to + 2] - spreadZ);
        setCorner(2, points[to] + spreadX, points[to + 1], points[to + 2] + spreadZ);
        setCorner(3, points[from] + spreadX, points[from + 1], points[from + 2] + spreadZ);
        writeSheet(axis, cableTile);
    }

    // The quad in the corner scratch written front and back, read by the shader as facing along an axis either way;
    // nothing once the rig mesh is full
    private void writeSheet(int axis, int tile) {

        int sideVertices = EngineSetting.QUAD_VERTEX_COUNT * EngineSetting.VEHICLE_QUAD_SIDES;

        if (rigVertices.size() / EngineSetting.SUB_VOXEL_VERTEX_STRIDE + sideVertices > EngineSetting.MESH_VERT_LIMIT)
            return;

        subVoxelManager.emitQuad(subVoxelManager.resolveFace(axis, true), cornerScratch, tile, rigVertices,
                rigIndices);
        reverseCorners();
        subVoxelManager.emitQuad(subVoxelManager.resolveFace(axis, false), cornerScratch, tile, rigVertices,
                rigIndices);
    }

    // The quad in the corner scratch written front and back in the painted layout, the design laid once across the
    // whole cloth: a sail's across its yard and down from its head, a flag's out from its pole and down it, the top
    // of the design at the head or the top of the pole; nothing once the painted mesh is full
    private void writeDesignSheet(boolean sail, int column, int row, int tile) {

        int sideVertices = EngineSetting.QUAD_VERTEX_COUNT * EngineSetting.VEHICLE_QUAD_SIDES;

        if (paintedVertices.size() / EngineSetting.PAINTED_ITEM_VERTEX_STRIDE + sideVertices
                > EngineSetting.MESH_VERT_LIMIT)
            return;

        resolveSheetNormal();

        for (int side = 0; side < EngineSetting.VEHICLE_QUAD_SIDES; side++) {

            float facing = side == 0 ? 1f : -1f;
            int base = paintedVertices.size() / EngineSetting.PAINTED_ITEM_VERTEX_STRIDE;

            writeDesignCorner(0, sail, column, row, facing, tile);
            writeDesignCorner(1, sail, column, row + 1, facing, tile);
            writeDesignCorner(2, sail, column + 1, row + 1, facing, tile);
            writeDesignCorner(3, sail, column + 1, row, facing, tile);

            int second = side == 0 ? 1 : 3;
            int fourth = side == 0 ? 3 : 1;

            paintedIndices.add((short) base);
            paintedIndices.add((short) (base + second));
            paintedIndices.add((short) (base + 2));
            paintedIndices.add((short) (base + 2));
            paintedIndices.add((short) (base + fourth));
            paintedIndices.add((short) base);
        }
    }

    // One corner of a design sheet: its position, the sheet's normal turned to the side written, where it lies on the
    // design and the design's tile
    private void writeDesignCorner(int corner, boolean sail, int column, int row, float facing, int tile) {

        int base = corner * EngineSetting.AXIS_COUNT;
        float across = (float) column / (EngineSetting.VEHICLE_CLOTH_COLUMNS - 1);
        float down = (float) row / (EngineSetting.VEHICLE_CLOTH_ROWS - 1);

        paintedVertices.add(cornerScratch[base]);
        paintedVertices.add(cornerScratch[base + 1]);
        paintedVertices.add(cornerScratch[base + 2]);
        paintedVertices.add(normalScratch[0] * facing);
        paintedVertices.add(normalScratch[1] * facing);
        paintedVertices.add(normalScratch[2] * facing);
        paintedVertices.add(sail ? across : down);
        paintedVertices.add(sail ? 1f - down : 1f - across);
        paintedVertices.add(tile);
    }

    // The unit normal of the quad in the corner scratch, across its two diagonals
    private void resolveSheetNormal() {

        int third = EngineSetting.AXIS_COUNT * 2;
        int fourth = EngineSetting.AXIS_COUNT * 3;
        float ax = cornerScratch[third] - cornerScratch[0];
        float ay = cornerScratch[third + 1] - cornerScratch[1];
        float az = cornerScratch[third + 2] - cornerScratch[2];
        float bx = cornerScratch[fourth] - cornerScratch[EngineSetting.AXIS_COUNT];
        float by = cornerScratch[fourth + 1] - cornerScratch[EngineSetting.AXIS_COUNT + 1];
        float bz = cornerScratch[fourth + 2] - cornerScratch[EngineSetting.AXIS_COUNT + 2];
        float nx = ay * bz - az * by;
        float ny = az * bx - ax * bz;
        float nz = ax * by - ay * bx;
        float length = (float) Math.sqrt(nx * nx + ny * ny + nz * nz);
        float scale = length > 0f ? 1f / length : 0f;

        normalScratch[0] = nx * scale;
        normalScratch[1] = ny * scale;
        normalScratch[2] = nz * scale;
    }

    private void copyCorner(float[] points, int base, int corner) {
        setCorner(corner, points[base], points[base + 1], points[base + 2]);
    }

    private void setCorner(int corner, float x, float y, float z) {

        int base = corner * EngineSetting.AXIS_COUNT;

        cornerScratch[base] = x;
        cornerScratch[base + 1] = y;
        cornerScratch[base + 2] = z;
    }

    // The corner scratch wound the other way, its first and third corners kept and its second and fourth swapped
    private void reverseCorners() {

        int second = EngineSetting.AXIS_COUNT;
        int fourth = EngineSetting.AXIS_COUNT * 3;

        for (int axis = 0; axis < EngineSetting.AXIS_COUNT; axis++) {

            float swap = cornerScratch[second + axis];

            cornerScratch[second + axis] = cornerScratch[fourth + axis];
            cornerScratch[fourth + axis] = swap;
        }
    }

    // Every closed cargo item placed by the vehicle's transform and its own corner and turn on the vehicle's grid
    private void pushCargo(VehicleInstance vehicle, FBOInstance targetFbo, WindowInstance window) {

        ObjectArrayList<VehicleCargoInstance> cargo = vehicle.getCargo();

        for (int i = 0; i < cargo.size(); i++) {

            VehicleCargoInstance item = cargo.get(i);

            if (item.isOpen())
                continue;

            ItemDefinitionHandle definition = item.getItemInstance().getItemDefinitionHandle();

            drawMatrix.set(vehicleMatrix).multiply(vehicleCargoSystem.composeCargoMatrix(item, partMatrix));

            ModelInstance model = itemModelManager.acquireModel(definition.getMeshHandle(), equipmentMaterialID);

            model.getMaterial().setUniform(EngineSetting.UNIFORM_ITEM_MODEL, drawMatrix);
            renderManager.pushRenderCall(model, targetFbo, EngineSetting.EQUIPMENT_RENDER_DEPTH, window);
        }
    }

    // Draw \\

    private void pushMesh(
            MeshInstance mesh,
            int materialID,
            Matrix4 transform,
            FBOInstance targetFbo,
            WindowInstance window) {

        ModelInstance model = itemModelManager.acquireModel(mesh.getMeshData(), materialID);

        model.getMaterial().setUniform(EngineSetting.UNIFORM_ITEM_MODEL, transform);
        renderManager.pushRenderCall(model, targetFbo, EngineSetting.EQUIPMENT_RENDER_DEPTH, window);
    }
}
