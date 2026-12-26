package application.bootstrap.shipwrightpipeline.shipwright;

import application.bootstrap.shipwrightpipeline.ShipwrightSetting;
import application.bootstrap.vehiclepipeline.vehicle.VehicleCategory;

public enum ShipClimb {

    /*
     * What the stairs tool sets down at the drafting table. A staircase is set at its foot and always climbs one deck
     * the way it faces; a ladder stands on two by two octants of floor and climbs to the floor over it; a boarding
     * ladder hangs down the outside of the hull from a deck's edge, rope and rungs to climb aboard from the water by. A
     * ramp is cut in the bottom of an airship or a spaceship and let down to the ground the way it faces. Each is kept
     * in the blueprint list of its own kind.
     */

    STAIR(ShipwrightSetting.SHIPWRIGHT_TEXT_STAIR, false),
    LADDER(ShipwrightSetting.SHIPWRIGHT_TEXT_LADDER, false),
    BOARDING(ShipwrightSetting.SHIPWRIGHT_TEXT_BOARDING, false),
    RAMP(ShipwrightSetting.SHIPWRIGHT_TEXT_RAMP, true);

    // Values
    public static final ShipClimb[] VALUES = values();

    // Identity
    private final String title;

    // Rules
    private final boolean flown;

    // Constructor \\

    ShipClimb(String title, boolean flown) {

        // Identity
        this.title = title;

        // Rules
        this.flown = flown;
    }

    // Accessible \\

    public String getTitle() {
        return title;
    }

    public boolean fits(VehicleCategory category) {
        return !flown || category.isFlying();
    }
}
