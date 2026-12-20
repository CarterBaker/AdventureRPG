package application.bootstrap.vehiclepipeline.vehiclemanager;

import application.bootstrap.entitypipeline.entity.EntityInputHandle;
import application.bootstrap.entitypipeline.entity.EntityInstance;
import application.bootstrap.physicspipeline.PhysicsSetting;
import application.bootstrap.physicspipeline.raycastmanager.RaycastManager;
import application.bootstrap.physicspipeline.util.BlockCastStruct;
import application.bootstrap.vehiclepipeline.VehicleSetting;
import application.bootstrap.vehiclepipeline.util.VehicleSpaceUtility;
import application.bootstrap.vehiclepipeline.vehicle.VehicleCastStruct;
import application.bootstrap.vehiclepipeline.vehicle.VehicleInstance;
import application.bootstrap.vehiclepipeline.vehicle.VehiclePartRole;
import application.bootstrap.vehiclepipeline.vehicle.VehiclePartStruct;
import application.bootstrap.worldpipeline.world.WorldPositionStruct;
import engine.root.EngineSetting;
import engine.root.SystemPackage;
import engine.util.mathematics.vectors.Vector3;

public class VehicleControlSystem extends SystemPackage {

    /*
     * An entity's hands on a vehicle's controls. findControl() decides which control an entity faces within its reach,
     * with no block standing in front of it, a fitting of a control answering for it, and activate() works it: the helm
     * is taken or left, every sail of a yard is set or taken in together, the anchor dropped or weighed, and a door
     * opened or shut. While an entity holds a helm, activate() lets it go wherever the entity looks, and steer() is its
     * turn at the wheel or console: its sideways input turns the wheel, its forward and back input opens and closes the
     * motors' throttle, jump lets gas into the envelope and sprint lets it out, and it stands fast, the rudder
     * answering only while the anchors are up and the vehicle is driven; it lets go once it moves off the helm or
     * starts to swim.
     */

    // Internal
    private VehicleManager vehicleManager;
    private VehicleCastSystem vehicleCastSystem;
    private RaycastManager raycastManager;

    // Cast
    private VehicleCastStruct vehicleCastStruct;
    private BlockCastStruct blockCastStruct;

    // Scratch
    private Vector3 offsetScratch;

    // Internal \\

    @Override
    protected void create() {

        // Cast
        this.vehicleCastStruct = new VehicleCastStruct();
        this.blockCastStruct = new BlockCastStruct();

        // Scratch
        this.offsetScratch = new Vector3();
    }

    @Override
    protected void get() {

        this.vehicleManager = get(VehicleManager.class);
        this.vehicleCastSystem = get(VehicleCastSystem.class);
        this.raycastManager = get(RaycastManager.class);
    }

    // Steer \\

    public void steer(EntityInstance entityInstance) {

        VehicleInstance vehicleInstance = vehicleManager.findHelmFor(entityInstance);

        if (vehicleInstance == null)
            return;

        if (!isAtHelm(entityInstance, vehicleInstance)) {
            vehicleManager.releaseHelm(entityInstance);
            return;
        }

        EntityInputHandle entityInputHandle = entityInstance.getEntityInputHandle();

        vehicleInstance.setWheelInput(entityInputHandle.getHorizontalX());
        vehicleInstance.setThrottleInput(entityInputHandle.getHorizontalZ());
        vehicleInstance.setLiftInput((entityInputHandle.isJump() ? 1f : 0f) - (entityInputHandle.isSprint() ? 1f : 0f));
        entityInputHandle.setForward(false);
        entityInputHandle.setBack(false);
        entityInputHandle.setLeft(false);
        entityInputHandle.setRight(false);
        entityInputHandle.setJump(false);
        entityInputHandle.setSprint(false);
    }

    private boolean isAtHelm(EntityInstance entityInstance, VehicleInstance vehicleInstance) {

        if (entityInstance.getEntityStateHandle().isSwimming() || !vehicleInstance.getVehicleHandle().hasHelm())
            return false;

        WorldPositionStruct worldPositionStruct = entityInstance.getWorldPositionStruct();
        Vector3 position = worldPositionStruct.getPosition();
        Vector3 size = entityInstance.getSize();
        Vector3 pivot = vehicleInstance.getVehicleHandle().getHelm().getPivot();

        VehicleSpaceUtility.toModel(
                vehicleInstance,
                worldPositionStruct.getChunkCoordinate(),
                position.x + size.x * EngineSetting.HALF,
                position.y + size.y * EngineSetting.HALF,
                position.z + size.z * EngineSetting.HALF,
                offsetScratch);

        float reach = entityInstance.getStatisticsHandle().getReach() * PhysicsSetting.REACH_SCALE
                + VehicleSetting.VEHICLE_HELM_SLACK;

        return offsetScratch.subtract(pivot).lengthSquared() <= reach * reach;
    }

    // Activate \\

    public boolean activate(EntityInstance entityInstance, Vector3 origin, Vector3 direction) {

        if (vehicleManager.findHelmFor(entityInstance) != null) {
            vehicleManager.releaseHelm(entityInstance);
            return true;
        }

        if (!findControl(entityInstance, origin, direction))
            return false;

        VehicleInstance vehicleInstance = vehicleCastStruct.getVehicleInstance();
        int controlIndex =
                vehicleInstance.getVehicleHandle().getPart(vehicleCastStruct.getPartIndex()).getControlIndex();
        VehiclePartStruct vehiclePartStruct = vehicleInstance.getVehicleHandle().getPart(controlIndex);

        switch (vehiclePartStruct.getRole().getControl()) {
            case STEER -> vehicleManager.takeHelm(vehicleInstance, entityInstance);
            case HOIST -> vehicleManager.toggleYard(vehicleInstance, resolveYard(vehiclePartStruct, controlIndex));
            case MOOR -> vehicleManager.toggleAnchor(vehicleInstance);
            case OPEN -> vehicleManager.toggleDoor(vehicleInstance, vehiclePartStruct.getDoorIndex());
            default -> {
                return false;
            }
        }

        return true;
    }

    private int resolveYard(VehiclePartStruct vehiclePartStruct, int partIndex) {
        return vehiclePartStruct.getRole() == VehiclePartRole.SAIL ? vehiclePartStruct.getYardIndex() : partIndex;
    }

    // Find \\

    public boolean findControl(EntityInstance entityInstance, Vector3 origin, Vector3 direction) {

        WorldPositionStruct worldPositionStruct = entityInstance.getWorldPositionStruct();
        float reach = entityInstance.getStatisticsHandle().getReach() * PhysicsSetting.REACH_SCALE;

        raycastManager.castBlock(worldPositionStruct.getChunkCoordinate(), origin, direction, reach, blockCastStruct);

        vehicleCastSystem.cast(
                entityInstance.getWorldHandle(),
                worldPositionStruct.getChunkCoordinate(),
                origin,
                direction,
                blockCastStruct.isHit() ? blockCastStruct.getDistance() : reach,
                true,
                vehicleCastStruct);

        if (!vehicleCastStruct.isPartHit())
            return false;

        VehiclePartStruct vehiclePartStruct =
                vehicleCastStruct.getVehicleInstance().getVehicleHandle().getPart(vehicleCastStruct.getPartIndex());

        return vehiclePartStruct.getControlIndex() != EngineSetting.INDEX_NOT_FOUND;
    }

    public boolean isSteering(EntityInstance entityInstance) {
        return vehicleManager.findHelmFor(entityInstance) != null;
    }
}
