package application.bootstrap.vehiclepipeline.vehiclemanager;

import application.bootstrap.physicspipeline.raycastmanager.RaycastManager;
import application.bootstrap.physicspipeline.util.BlockCastStruct;
import application.bootstrap.vehiclepipeline.VehicleSetting;
import application.bootstrap.vehiclepipeline.vehicle.VehicleFlightInstance;
import application.bootstrap.vehiclepipeline.vehicle.VehicleInstance;
import engine.root.BranchPackage;
import engine.util.mathematics.vectors.Vector3;

class VehicleDoorBranch extends BranchPackage {

    /*
     * A vehicle's doors, hatches, lids, ramps and portcullises, and its landing gear. Once a step each door swings
     * toward open or shut, as VehicleManager last set it, at the rate one full swing takes VEHICLE_DOOR_SWING_SECONDS;
     * how far it stands open is all it keeps, and VehicleSpaceUtility poses and clears it from that. The gear is let
     * down as the vehicle sinks near the ground, stays down while it rests there and folds away once it climbs.
     */

    // Internal
    private RaycastManager raycastManager;
    private VehicleFlightBranch vehicleFlightBranch;

    // Cast
    private BlockCastStruct blockCastStruct;

    // Scratch
    private Vector3 downScratch;

    // Internal \\

    @Override
    protected void create() {

        // Cast
        this.blockCastStruct = new BlockCastStruct();

        // Scratch
        this.downScratch = new Vector3(0f, -1f, 0f);
    }

    @Override
    protected void get() {

        this.raycastManager = get(RaycastManager.class);
        this.vehicleFlightBranch = get(VehicleFlightBranch.class);
    }

    // Swing \\

    void swing(VehicleInstance vehicleInstance, float timeStep) {

        float swingStep = timeStep / VehicleSetting.VEHICLE_DOOR_SWING_SECONDS;

        for (int doorIndex = 0; doorIndex < vehicleInstance.getVehicleHandle().getDoorCount(); doorIndex++) {

            float target = vehicleInstance.isDoorOpen(doorIndex) ? 1f : 0f;
            float opening = vehicleInstance.getDoorOpening(doorIndex);

            vehicleInstance.setDoorOpening(doorIndex,
                    opening + Math.max(-swingStep, Math.min(swingStep, target - opening)));
        }
    }

    // Gear \\

    void fold(VehicleInstance vehicleInstance, float timeStep) {

        VehicleFlightInstance vehicleFlightInstance = vehicleInstance.getFlight();

        if (!vehicleInstance.getVehicleHandle().getFlight().hasFeet())
            return;

        float foldStep = timeStep / VehicleSetting.VEHICLE_GEAR_FOLD_SECONDS;

        vehicleFlightInstance.setGearDown(vehicleFlightInstance.isLanded() || isNearGround(vehicleInstance));
        vehicleFlightInstance.setGearOpening(Math.clamp(vehicleFlightInstance.getGearOpening()
                + (vehicleFlightInstance.isGearDown() ? foldStep : -foldStep), 0f, 1f));
    }

    private boolean isNearGround(VehicleInstance vehicleInstance) {

        if (vehicleFlightBranch.isHigh(vehicleInstance) || vehicleInstance.getLiftInput() > 0f)
            return false;

        raycastManager.castSolidBlock(
                vehicleInstance.getWorldPositionStruct().getChunkCoordinate(),
                vehicleInstance.getWorldPositionStruct().getPosition(),
                downScratch,
                vehicleInstance.getVehicleHandle().getHull().getCenterOfMass().y
                        + VehicleSetting.VEHICLE_GEAR_LET_DOWN_HEIGHT,
                blockCastStruct);

        return blockCastStruct.isHit();
    }
}
