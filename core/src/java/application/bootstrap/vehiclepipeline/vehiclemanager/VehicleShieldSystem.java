package application.bootstrap.vehiclepipeline.vehiclemanager;

import application.bootstrap.entitypipeline.entity.EntityInstance;
import application.bootstrap.entitypipeline.playermanager.PlayerManager;
import application.bootstrap.geometrypipeline.compositebuffer.CompositeBufferInstance;
import application.bootstrap.geometrypipeline.compositebuffermanager.CompositeBufferManager;
import application.bootstrap.geometrypipeline.meshmanager.PrimitiveMeshBranch;
import application.bootstrap.renderpipeline.rendermanager.RenderManager;
import application.bootstrap.shaderpipeline.material.MaterialInstance;
import application.bootstrap.shaderpipeline.materialmanager.MaterialManager;
import application.bootstrap.vehiclepipeline.VehicleSetting;
import application.bootstrap.vehiclepipeline.util.VehicleSpaceUtility;
import application.bootstrap.vehiclepipeline.vehicle.VehicleFlightInstance;
import application.bootstrap.vehiclepipeline.vehicle.VehicleFlightStruct;
import application.bootstrap.vehiclepipeline.vehicle.VehicleInstance;
import application.bootstrap.weatherpipeline.precipitationmanager.PrecipitationSystem;
import application.bootstrap.worldpipeline.WorldSetting;
import application.bootstrap.worldpipeline.grid.GridInstance;
import application.bootstrap.worldpipeline.gridmanager.WorldSystem;
import application.bootstrap.worldpipeline.liquidmanager.WaterSystem;
import application.bootstrap.worldpipeline.util.ParticleUtility;
import application.bootstrap.worldpipeline.world.WorldHandle;
import engine.root.SystemPackage;
import engine.util.mathematics.matrices.Matrix4;
import engine.util.mathematics.vectors.Vector3;
import it.unimi.dsi.fastutil.objects.ObjectArrayList;

public class VehicleShieldSystem extends SystemPackage {

    /*
     * Shows this window the shields that were struck just now. A raised shield is never seen until something meets it;
     * then the ellipsoid that stands round the whole ship lights up about the place, brightest where it was struck and
     * thinning out over it as a ripple runs on, and is gone again within SHIELD_FLARE_SECONDS. Every blow still
     * glowing is one instance of the same ball, stretched to its ship's shield, and all are drawn as one draw into the
     * precipitation target, hidden behind the scene by its depth.
     */

    // Internal
    private PlayerManager playerManager;
    private VehicleManager vehicleManager;
    private RenderManager renderManager;
    private MaterialManager materialManager;
    private PrimitiveMeshBranch primitiveMeshBranch;
    private CompositeBufferManager compositeBufferManager;
    private WorldSystem worldSystem;
    private WaterSystem waterSystem;
    private PrecipitationSystem precipitationSystem;

    // Draw
    private CompositeBufferInstance compositeBufferInstance;
    private MaterialInstance materialInstance;
    private float[] instance;

    // Scratch
    private Matrix4 vehicleMatrix;

    // Internal \\

    @Override
    protected void create() {

        // Draw
        this.instance = new float[VehicleSetting.SHIELD_INSTANCE_FLOATS];

        // Scratch
        this.vehicleMatrix = new Matrix4();
    }

    @Override
    protected void get() {

        // Internal
        this.playerManager = get(PlayerManager.class);
        this.vehicleManager = get(VehicleManager.class);
        this.renderManager = get(RenderManager.class);
        this.materialManager = get(MaterialManager.class);
        this.primitiveMeshBranch = get(PrimitiveMeshBranch.class);
        this.compositeBufferManager = get(CompositeBufferManager.class);
        this.worldSystem = get(WorldSystem.class);
        this.waterSystem = get(WaterSystem.class);
        this.precipitationSystem = get(PrecipitationSystem.class);
    }

    @Override
    protected void awake() {

        // Draw
        this.compositeBufferInstance = create(CompositeBufferInstance.class);
        compositeBufferManager.constructor(
                compositeBufferInstance,
                primitiveMeshBranch.resolveSphere(VehicleSetting.SHIELD_MESH, WorldSetting.PARTICLE_VAO,
                        VehicleSetting.SHIELD_MESH_RINGS, VehicleSetting.SHIELD_MESH_SEGMENTS),
                VehicleSetting.SHIELD_INSTANCE_ATTR_SIZES);
        this.materialInstance = materialManager.cloneMaterial(
                materialManager.getMaterialIDFromMaterialName(VehicleSetting.SHIELD_MATERIAL));

        ParticleUtility.bindSceneDepth(
                materialInstance,
                worldSystem.getWorldFbo().getDepthTexture(),
                waterSystem.getWaterFbo().getDepthTexture());
    }

    @Override
    protected void lateUpdate() {

        int windowID = context.getWindow().getWindowID();
        GridInstance gridInstance = worldSystem.getGridInstance();

        compositeBufferInstance.clear();

        if (gridInstance == null || !playerManager.hasPlayerForWindow(windowID) || vehicleManager.isHeld()
                || waterSystem.isCameraSubmerged())
            return;

        EntityInstance playerEntityInstance = playerManager.getPlayerForWindow(windowID);

        lay(playerEntityInstance.getWorldHandle(), playerEntityInstance.getWorldPositionStruct().getChunkCoordinate());

        if (compositeBufferInstance.isEmpty())
            return;

        materialInstance.setUBO(gridInstance.getSkyColorUBO());
        ParticleUtility.draw(
                renderManager, materialInstance, compositeBufferInstance, precipitationSystem.getPrecipitationFbo(),
                context.getWindow());
    }

    @Override
    protected void dispose() {
        compositeBufferManager.dispose(compositeBufferInstance);
    }

    // Draw \\

    private void lay(WorldHandle worldHandle, long viewerChunkCoordinate) {

        ObjectArrayList<VehicleInstance> vehicles = vehicleManager.getVehicles();

        for (int i = 0; i < vehicles.size(); i++) {

            VehicleInstance vehicleInstance = vehicles.get(i);

            if (vehicleInstance.getWorldHandle() != worldHandle
                    || !vehicleInstance.getVehicleHandle().getFlight().hasShield())
                continue;

            for (int impact = 0; impact < VehicleSetting.SHIELD_IMPACTS; impact++)
                if (vehicleInstance.getFlight().getShieldImpact(impact, VehicleSetting.SHIELD_IMPACT_AGE) < 1f)
                    layImpact(vehicleInstance, viewerChunkCoordinate, impact);
        }
    }

    private void layImpact(VehicleInstance vehicleInstance, long viewerChunkCoordinate, int impact) {

        if (!VehicleSpaceUtility.composeModelMatrix(
                vehicleInstance, viewerChunkCoordinate, VehicleSetting.VEHICLE_RENDER_CHUNK_RADIUS, vehicleMatrix))
            return;

        VehicleFlightStruct vehicleFlightStruct = vehicleInstance.getVehicleHandle().getFlight();
        VehicleFlightInstance vehicleFlightInstance = vehicleInstance.getFlight();
        Vector3 middle = vehicleFlightStruct.getShieldMiddle();
        Vector3 reach = vehicleFlightStruct.getShieldReach();
        int slot = 0;

        vehicleMatrix.multiply(
                reach.x, 0, 0, middle.x,
                0, reach.y, 0, middle.y,
                0, 0, reach.z, middle.z,
                0, 0, 0, 1);

        instance[slot++] = vehicleMatrix.getM00();
        instance[slot++] = vehicleMatrix.getM01();
        instance[slot++] = vehicleMatrix.getM02();
        instance[slot++] = vehicleMatrix.getM03();
        instance[slot++] = vehicleMatrix.getM10();
        instance[slot++] = vehicleMatrix.getM11();
        instance[slot++] = vehicleMatrix.getM12();
        instance[slot++] = vehicleMatrix.getM13();
        instance[slot++] = vehicleMatrix.getM20();
        instance[slot++] = vehicleMatrix.getM21();
        instance[slot++] = vehicleMatrix.getM22();
        instance[slot++] = vehicleMatrix.getM23();

        for (int field = 0; field < VehicleSetting.SHIELD_IMPACT_FLOATS; field++)
            instance[slot++] = vehicleFlightInstance.getShieldImpact(impact, field);

        compositeBufferInstance.addInstance(instance);
    }
}
