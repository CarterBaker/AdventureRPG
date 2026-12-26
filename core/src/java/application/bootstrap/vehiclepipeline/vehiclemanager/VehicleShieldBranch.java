package application.bootstrap.vehiclepipeline.vehiclemanager;

import application.bootstrap.vehiclepipeline.VehicleSetting;
import application.bootstrap.vehiclepipeline.vehicle.VehicleFlightInstance;
import application.bootstrap.vehiclepipeline.vehicle.VehicleInstance;
import engine.root.BranchPackage;

class VehicleShieldBranch extends BranchPackage {

    /*
     * Raises a vehicle's shield and takes the blows for it. The shield goes up as the vehicle leaves the ground and
     * comes down once it has landed where whoever steers it can breathe. A blow drains it before it reaches the hull,
     * and it fills again while it stands; what gets through hurts the vehicle, which lifts and drives the weaker for
     * it until those aboard have it mended.
     */

    // Internal
    private VehicleFlightBranch vehicleFlightBranch;

    // Internal \\

    @Override
    protected void get() {
        this.vehicleFlightBranch = get(VehicleFlightBranch.class);
    }

    // Update \\

    void step(VehicleInstance vehicleInstance, float timeStep) {

        VehicleFlightInstance vehicleFlightInstance = vehicleInstance.getFlight();

        if (vehicleFlightInstance.getDamage() > 0f)
            vehicleFlightInstance.setDamage(Math.max(0f,
                    vehicleFlightInstance.getDamage() - timeStep / VehicleSetting.SHIELD_MEND_SECONDS));

        if (!vehicleInstance.getVehicleHandle().getFlight().hasShield())
            return;

        float raiseStep = timeStep / VehicleSetting.SHIELD_RAISE_SECONDS;

        vehicleFlightInstance.setShieldUp(vehicleFlightBranch.isAirborne(vehicleInstance)
                || !vehicleFlightInstance.isOutsideBreathable());
        vehicleFlightInstance.setShieldRaise(Math.clamp(vehicleFlightInstance.getShieldRaise()
                + (vehicleFlightInstance.isShieldUp() ? raiseStep : -raiseStep), 0f, 1f));
        vehicleFlightInstance.setShieldCharge(Math.min(1f,
                vehicleFlightInstance.getShieldCharge() + timeStep / VehicleSetting.SHIELD_CHARGE_SECONDS));
    }

    // Strike \\

    void strike(VehicleInstance vehicleInstance, float blow) {

        VehicleFlightInstance vehicleFlightInstance = vehicleInstance.getFlight();
        float held = vehicleFlightInstance.isShielded()
                ? Math.min(vehicleFlightInstance.getShieldCharge(), blow / VehicleSetting.SHIELD_STRENGTH)
                : 0f;
        float through = blow - held * VehicleSetting.SHIELD_STRENGTH;

        vehicleFlightInstance.setShieldCharge(vehicleFlightInstance.getShieldCharge() - held);

        if (through <= 0f)
            return;

        vehicleFlightInstance.setDamage(Math.min(1f, vehicleFlightInstance.getDamage()
                + through / (vehicleInstance.getVehicleHandle().getHull().getMass()
                        * VehicleSetting.HULL_STRENGTH_PER_TONNE)));
        vehicleFlightInstance.tell(VehicleSetting.NOTICE_HULL_HIT);
    }
}
