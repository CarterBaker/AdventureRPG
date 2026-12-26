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
import application.bootstrap.itempipeline.item.ItemInstance;
import application.bootstrap.itempipeline.itemdefinition.ItemDefinitionHandle;
import application.bootstrap.itempipeline.itemmodelmanager.ItemModelManager;
import application.bootstrap.renderpipeline.fbo.FBOInstance;
import application.bootstrap.renderpipeline.rendermanager.RenderManager;
import application.bootstrap.shaderpipeline.materialmanager.MaterialManager;
import application.bootstrap.vehiclepipeline.VehicleSetting;
import application.bootstrap.vehiclepipeline.util.VehicleSpaceUtility;
import application.bootstrap.vehiclepipeline.vehicle.VehicleCargoInstance;
import application.bootstrap.vehiclepipeline.vehicle.VehicleHandle;
import application.bootstrap.vehiclepipeline.vehicle.VehicleInstance;
import application.bootstrap.vehiclepipeline.vehicle.VehiclePartStruct;
import application.bootstrap.worldpipeline.world.WorldHandle;
import application.kernel.windowpipeline.window.WindowInstance;
import engine.root.SystemPackage;
import engine.util.mathematics.matrices.Matrix4;
import engine.util.mathematics.quaternions.Quaternion;
import it.unimi.dsi.fastutil.floats.FloatArrayList;
import it.unimi.dsi.fastutil.objects.ObjectArrayList;
import it.unimi.dsi.fastutil.shorts.ShortArrayList;

public class VehicleRenderSystem extends SystemPackage {

    /*
     * Draws every vehicle near a viewer into a window's world target. Its hull and parts draw with the vehicle
     * material, which repeats each part's texture once per block across faces merged over many blocks, and its cargo
     * with the item material worn gear uses; both write the same G-buffer and are lit like everything else. A vehicle
     * is placed relative to the viewer's chunk: its hull meshes through its own transform, each moving part through
     * that transform and its own pose, an anchor only while it is aboard, one still being built only as far as it has
     * come, and every cargo item through the vehicle's transform and its own placement on the vehicle's grid, save a
     * container standing open, which the inventory draws open where it lies. Its cloth and its anchors' cables are
     * drawn as they were last stepped, every sail and flag a sheet of quads through its points and every cable two
     * crossed ribbons along its links, written each frame into one rig mesh from a pool the frame's vehicles share, the
     * vehicle's one draw for all of it. Cloth carrying a design is written apart into a painted rig mesh of a second
     * pool, its texture coordinates running once across the cloth so the design is squashed to fit it, and drawn
     * through the vehicle material's painted twin, which filters it smooth. Every draw takes a model of its own from
     * ItemModelManager. Held vehicles are not drawn; pushVehicle() draws any one vehicle, a recording's puppets
     * included.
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
    private int[] glowTiles;

    // Rig
    private VAOHandle rigVAOHandle;
    private ObjectArrayList<MeshInstance> rigMeshes;
    private int rigCursor;
    private FloatArrayList rigVertices;
    private ShortArrayList rigIndices;

    // Painted
    private VAOHandle paintedVAOHandle;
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

    // Internal \\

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
        this.vehicleMaterialID = materialManager.getMaterialIDFromMaterialName(VehicleSetting.VEHICLE_ITEM_MATERIAL);
        this.equipmentMaterialID = materialManager.getMaterialIDFromMaterialName(
                ItemSetting.EQUIPMENT_ITEM_MATERIAL);
        this.cableTile = subVoxelManager.resolveTile(VehicleSetting.VEHICLE_CABLE_TEXTURE);
        this.glowTiles = new int[VehicleSetting.GLOW_TEXTURES.length];

        for (int i = 0; i < glowTiles.length; i++)
            glowTiles[i] = subVoxelManager.resolveTile(VehicleSetting.GLOW_TEXTURES[i]);

        // Rig
        this.rigVAOHandle = vaoManager.getVAOHandleFromVAOName(GeometrySetting.SUB_VOXEL_VAO);

        // Designs
        this.paintedVAOHandle = vaoManager.getVAOHandleFromVAOName(ItemSetting.PAINTED_ITEM_VAO);
    }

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
            FBOInstance targetFboFBOInstance,
            WindowInstance windowInstance) {

        if (vehicleManager.isHeld())
            return;

        ObjectArrayList<VehicleInstance> vehicles = vehicleManager.getVehicles();

        for (int i = 0; i < vehicles.size(); i++)
            pushVehicle(vehicles.get(i), worldHandle, viewerChunkCoordinate, targetFboFBOInstance, windowInstance);
    }

    public void pushVehicle(
            VehicleInstance vehicleInstance,
            WorldHandle worldHandle,
            long viewerChunkCoordinate,
            FBOInstance targetFboFBOInstance,
            WindowInstance windowInstance) {

        if (vehicleInstance.getWorldHandle() != worldHandle || !VehicleSpaceUtility.composeModelMatrix(
                vehicleInstance, viewerChunkCoordinate, VehicleSetting.VEHICLE_RENDER_CHUNK_RADIUS, vehicleMatrix))
            return;

        pushHull(vehicleInstance, targetFboFBOInstance, windowInstance);
        pushParts(vehicleInstance, targetFboFBOInstance, windowInstance);
        pushRig(vehicleInstance, targetFboFBOInstance, windowInstance);
        pushCargo(vehicleInstance, targetFboFBOInstance, windowInstance);
    }

    private void pushHull(
            VehicleInstance vehicleInstance,
            FBOInstance targetFboFBOInstance,
            WindowInstance windowInstance) {

        ObjectArrayList<MeshInstance> hullMeshes = vehicleInstance.getVehicleHandle().getHullMeshes();
        int left = vehicleInstance.getVehicleHandle().getDrawnIndexCount(vehicleInstance.getFittedPartCount());

        for (int i = 0; i < hullMeshes.size() && left > 0; i++) {
            pushMesh(hullMeshes.get(i), vehicleMaterialID, vehicleMatrix, targetFboFBOInstance, windowInstance)
                    .setDrawnIndexLimit(left);
            left -= hullMeshes.get(i).getIndexCount();
        }
    }

    private void pushParts(
            VehicleInstance vehicleInstance,
            FBOInstance targetFboFBOInstance,
            WindowInstance windowInstance) {

        VehicleHandle vehicleHandle = vehicleInstance.getVehicleHandle();

        for (int partIndex = 0; partIndex < vehicleHandle.getPartCount(); partIndex++) {

            VehiclePartStruct vehiclePartStruct = vehicleHandle.getPart(partIndex);

            if (vehiclePartStruct.getRole().isStatic() || vehiclePartStruct.getRole().isCloth())
                continue;

            VehicleSpaceUtility.composePartMatrix(vehicleInstance, vehiclePartStruct, turnScratch, turnMatrix,
                    partMatrix);
            drawMatrix.set(vehicleMatrix).multiply(partMatrix);

            ObjectArrayList<MeshInstance> meshes = vehiclePartStruct.getMeshes();

            for (int i = 0; i < meshes.size(); i++)
                pushMesh(meshes.get(i), vehicleMaterialID, drawMatrix, targetFboFBOInstance, windowInstance);
        }
    }

    private void pushRig(
            VehicleInstance vehicleInstance,
            FBOInstance targetFboFBOInstance,
            WindowInstance windowInstance) {

        rigVertices.clear();
        rigIndices.clear();
        paintedVertices.clear();
        paintedIndices.clear();

        vehicleMeshBranch.writeRig(vehicleInstance, cableTile, rigVertices, rigIndices, paintedVertices,
                paintedIndices);
        vehicleMeshBranch.writeGlows(vehicleManager.gatherGlows(vehicleInstance), glowTiles, rigVertices, rigIndices);

        if (!rigIndices.isEmpty())
            pushMesh(nextMesh(rigMeshes, rigCursor++, rigVAOHandle, rigVertices, rigIndices), vehicleMaterialID,
                    vehicleMatrix, targetFboFBOInstance, windowInstance);

        if (!paintedIndices.isEmpty())
            pushMesh(nextMesh(paintedMeshes, paintedCursor++, paintedVAOHandle, paintedVertices, paintedIndices),
                    vehicleMaterialID, vehicleMatrix, targetFboFBOInstance, windowInstance);
    }

    private MeshInstance nextMesh(
            ObjectArrayList<MeshInstance> pool,
            int cursor,
            VAOHandle vAOHandle,
            FloatArrayList vertices,
            ShortArrayList indices) {

        if (cursor < pool.size()) {
            meshManager.updateMesh(pool.get(cursor), vertices, indices);
            return pool.get(cursor);
        }

        MeshInstance meshInstance = meshManager.createMesh(vAOHandle, vertices, indices);

        pool.add(meshInstance);

        return meshInstance;
    }

    private void pushCargo(
            VehicleInstance vehicleInstance,
            FBOInstance targetFboFBOInstance,
            WindowInstance windowInstance) {

        ObjectArrayList<VehicleCargoInstance> cargo = vehicleInstance.getCargo();

        for (int i = 0; i < cargo.size(); i++) {

            VehicleCargoInstance itemVehicleCargoInstance = cargo.get(i);

            if (itemVehicleCargoInstance.isOpen())
                continue;

            ItemInstance itemInstance = itemVehicleCargoInstance.getItemInstance();
            ItemDefinitionHandle itemDefinitionHandle = itemInstance.getItemDefinitionHandle();

            drawMatrix.set(vehicleMatrix).multiply(vehicleCargoSystem.composeCargoMatrix(itemVehicleCargoInstance,
                    partMatrix));

            for (int mesh = 0; mesh < itemModelManager.getMeshCount(itemDefinitionHandle); mesh++) {

                ModelInstance modelInstance = itemModelManager.acquireModel(
                        itemDefinitionHandle, itemInstance.getLook(), mesh, equipmentMaterialID);

                modelInstance.getMaterial().setUniform(ItemSetting.UNIFORM_ITEM_MODEL, drawMatrix);
                renderManager.pushRenderCall(modelInstance, targetFboFBOInstance, ItemSetting.EQUIPMENT_RENDER_DEPTH,
                        windowInstance);
            }
        }
    }

    // Draw \\

    private ModelInstance pushMesh(
            MeshInstance meshInstance,
            int materialID,
            Matrix4 transform,
            FBOInstance targetFboFBOInstance,
            WindowInstance windowInstance) {

        ModelInstance modelInstance = itemModelManager.acquireModel(meshInstance.getMeshData(), materialID);

        modelInstance.getMaterial().setUniform(ItemSetting.UNIFORM_ITEM_MODEL, transform);
        renderManager.pushRenderCall(modelInstance, targetFboFBOInstance, ItemSetting.EQUIPMENT_RENDER_DEPTH,
                windowInstance);

        return modelInstance;
    }
}
