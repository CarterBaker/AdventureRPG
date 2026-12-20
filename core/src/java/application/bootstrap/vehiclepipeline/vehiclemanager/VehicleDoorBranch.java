package application.bootstrap.vehiclepipeline.vehiclemanager;

import application.bootstrap.vehiclepipeline.VehicleSetting;
import application.bootstrap.vehiclepipeline.vehicle.VehicleInstance;
import engine.root.BranchPackage;

class VehicleDoorBranch extends BranchPackage {

    /*
     * A vehicle's doors, hatches, lids and portcullises. Once a step each one swings toward open or shut, as
     * VehicleManager last set it, at the rate one full swing takes VEHICLE_DOOR_SWING_SECONDS; how far it stands open
     * is all it keeps, and VehicleSpaceUtility poses and clears it from that.
     */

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
}
