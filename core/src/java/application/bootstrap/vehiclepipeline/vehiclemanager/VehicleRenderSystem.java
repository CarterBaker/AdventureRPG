package application.bootstrap.vehiclepipeline.vehiclemanager;

import application.bootstrap.geometrypipeline.mesh.MeshInstance;
import application.bootstrap.geometrypipeline.meshmanager.MeshManager;
import application.bootstrap.geometrypipeline.model.ModelInstance;
import application.bootstrap.geometrypipeline.subvoxelmanager.SubVoxelManager;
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
     * Every draw takes a model of its own from ItemModelManager. Held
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

    // Material
    private int vehicleMaterialID;
    private int equipmentMaterialID;
    private int cableTile;

    // Rig — meshes written afresh each frame, one to each vehicle drawn, and the next one free
    private ObjectArrayList<MeshInstance> rigMeshes;
    private int rigCursor;
    private FloatArrayList rigVertices;
    private ShortArrayList rigIndices;
    private float[] cornerScratch;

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
    }

    @Override
    protected void awake() {

        // Material
        this.vehicleMaterialID = materialManager.getMaterialIDFromMaterialName(EngineSetting.VEHICLE_ITEM_MATERIAL);
        this.equipmentMaterialID = materialManager.getMaterialIDFromMaterialName(
                EngineSetting.EQUIPMENT_ITEM_MATERIAL);
        this.cableTile = subVoxelManager.resolveTile(EngineSetting.VEHICLE_CABLE_TEXTURE);
    }

    // Every rig mesh free again for the frame's vehicles
    @Override
    protected void render() {
        rigCursor = 0;
    }

    @Override
    protected void dispose() {

        for (int i = 0; i < rigMeshes.size(); i++)
            meshManager.removeMesh(rigMeshes.get(i));

        rigMeshes.clear();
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

    // Every piece of cloth and every cable out written into the next rig mesh and drawn through the vehicle's
    // transform, nothing drawn when it has neither
    private void pushRig(VehicleInstance vehicle, FBOInstance targetFbo, WindowInstance window) {

        rigVertices.clear();
        rigIndices.clear();

        writeCloth(vehicle);
        writeCables(vehicle);

        if (rigIndices.isEmpty())
            return;

        MeshInstance mesh;

        if (rigCursor == rigMeshes.size()) {
            mesh = subVoxelManager.createMesh(rigVertices, rigIndices);
            rigMeshes.add(mesh);
        } else {
            mesh = rigMeshes.get(rigCursor);
            meshManager.updateMesh(mesh, rigVertices, rigIndices);
        }

        rigCursor++;
        pushMesh(mesh, vehicleMaterialID, vehicleMatrix, targetFbo, window);
    }

    // Every piece of cloth as quads through its points, front and back
    private void writeCloth(VehicleInstance vehicle) {

        VehicleHandle vehicleHandle = vehicle.getVehicleHandle();
        float[] points = vehicle.getClothPoints();

        for (int clothIndex = 0; clothIndex < vehicleHandle.getClothCount(); clothIndex++) {

            VehiclePartStruct part = vehicleHandle.getCloth(clothIndex);
            int tile = vehicleHandle.getClothTile(clothIndex);
            int axis = part.getRole() == VehiclePartRole.SAIL ? EngineSetting.AXIS_X : EngineSetting.AXIS_Z;

            for (int row = 0; row + 1 < EngineSetting.VEHICLE_CLOTH_ROWS; row++)
                for (int column = 0; column + 1 < EngineSetting.VEHICLE_CLOTH_COLUMNS; column++) {

                    copyCorner(points, VehicleClothBranch.toBase(clothIndex, column, row), 0);
                    copyCorner(points, VehicleClothBranch.toBase(clothIndex, column, row + 1), 1);
                    copyCorner(points, VehicleClothBranch.toBase(clothIndex, column + 1, row + 1), 2);
                    copyCorner(points, VehicleClothBranch.toBase(clothIndex, column + 1, row), 3);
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
