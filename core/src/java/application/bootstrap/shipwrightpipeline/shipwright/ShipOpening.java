package application.bootstrap.shipwrightpipeline.shipwright;

import application.bootstrap.shipwrightpipeline.ShipwrightSetting;

public enum ShipOpening {

    /*
     * What the openings tool cuts at the drafting table. A door or a window is set on the wall, bulwark or planking it
     * is cut through and turns to face across it; a hatch lies in a deck's floor, closing the opening a stair or ladder
     * climbs through when it is set on one, or cutting one of its own; a grate or a glass floor lies fixed over an
     * opening, the glass even over the bottom deck's waist so the sea shows below; a gun platform stands on the floor
     * facing the side and cuts the lidded port a cannon set on it fires through. Each is kept in the blueprint list of
     * its own kind.
     */

    DOOR(ShipwrightSetting.SHIPWRIGHT_TEXT_DOOR),
    WINDOW(ShipwrightSetting.SHIPWRIGHT_TEXT_WINDOW),
    HATCH(ShipwrightSetting.SHIPWRIGHT_TEXT_HATCH),
    GRATE(ShipwrightSetting.SHIPWRIGHT_TEXT_GRATE),
    GLASS(ShipwrightSetting.SHIPWRIGHT_TEXT_GLASS_FLOOR),
    PLATFORM(ShipwrightSetting.SHIPWRIGHT_TEXT_GUN_PLATFORM);

    // Values
    public static final ShipOpening[] VALUES = values();

    // Identity
    private final String title;

    // Constructor \\

    ShipOpening(String title) {

        // Identity
        this.title = title;
    }

    // Accessible \\

    public String getTitle() {
        return title;
    }

    public boolean isFloor() {
        return this == HATCH || this == GRATE || this == GLASS;
    }

    public boolean isCover() {
        return this == GRATE || this == GLASS;
    }

    public boolean isTurned() {
        return isFloor() || this == PLATFORM;
    }
}
