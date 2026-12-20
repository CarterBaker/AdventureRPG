package application.bootstrap.vehiclepipeline.vehiclemanager;

import application.bootstrap.geometrypipeline.GeometrySetting;
import application.bootstrap.geometrypipeline.mesh.MeshInstance;
import application.bootstrap.geometrypipeline.meshmanager.MeshManager;
import application.bootstrap.geometrypipeline.model.ModelInstance;
import application.bootstrap.geometrypipeline.subvoxelmanager.SubVoxelManager;
import application.bootstrap.geometrypipeline.subvoxelmanager.VehicleMeshBranch;
import application.bootstrap.geometrypipeline.vao.VAOHandle;
import application.bootstrap.geometrypipeline.vaomanager.VAOManager;
import application.bootstrap.itempipeline.ItemSetting;
import application.bootstrap.itempipeline.itemdefinition.ItemDefinitionHandle;
import application.bootstrap.itempipeline.itemmodelmanager.ItemModelManager;
import application.bootstrap.renderpipeline.fbo.FBOInstance;
import application.bootstrap.renderpipeline.rendermanager.RenderManager;
import application.bootstrap.shaderpipeline.materialmanager.MaterialManager;
import application.bootstrap.vehiclepipeline.util.VehicleSpaceUtility;
import application.bootstrap.vehiclepipeline.vehicle.VehicleCargoInstance;
import application.bootstrap.vehiclepipeline.vehicle.VehicleHandle;
import application.bootstrap.vehiclepipeline.vehicle.VehicleInstance;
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
    private VehicleMeshBranch vehicleMeshBranch;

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

    // Designs — painted rig meshes for cloth carrying a design, pooled the same way
    private VAOHandle paintedVAO;
    private ObjectArrayList<MeshInstance> paintedMeshes;
    private int paintedCursor;
    private FloatArrayList paintedVertices;
    private ShortArrayList paintedIndices;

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

        // Designs
        this.paintedMeshes = new ObjectArrayList<>();
        this.paintedVertices = new FloatArrayList();
        this.paintedIndices = new ShortArrayList();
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
        this.vehicleMeshBranch = get(VehicleMeshBranch.class);
    }

    @Override
    protected void awake() {

        // Material
        this.vehicleMaterialID = materialManager.getMaterialIDFromMaterialName(EngineSetting.VEHICLE_ITEM_MATERIAL);
        this.equipmentMaterialID = materialManager.getMaterialIDFromMaterialName(
                ItemSetting.EQUIPMENT_ITEM_MATERIAL);
        this.cableTile = subVoxelManager.resolveTile(EngineSetting.VEHICLE_CABLE_TEXTURE);

        // Rig
        this.rigVAO = vaoManager.getVAOHandleFromVAOName(GeometrySetting.SUB_VOXEL_VAO);

        // Designs
        this.paintedVAO = vaoManager.getVAOHandleFromVAOName(ItemSetting.PAINTED_ITEM_VAO);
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

        vehicleMeshBranch.writeRig(vehicle, cableTile, rigVertices, rigIndices, paintedVertices, paintedIndices);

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

            model.getMaterial().setUniform(ItemSetting.UNIFORM_ITEM_MODEL, drawMatrix);
            renderManager.pushRenderCall(model, targetFbo, ItemSetting.EQUIPMENT_RENDER_DEPTH, window);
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

        model.getMaterial().setUniform(ItemSetting.UNIFORM_ITEM_MODEL, transform);
        renderManager.pushRenderCall(model, targetFbo, ItemSetting.EQUIPMENT_RENDER_DEPTH, window);
    }
}
