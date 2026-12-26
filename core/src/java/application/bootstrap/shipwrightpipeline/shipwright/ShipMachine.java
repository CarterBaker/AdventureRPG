package application.bootstrap.shipwrightpipeline.shipwright;

import application.bootstrap.shipwrightpipeline.ShipwrightSetting;
import application.bootstrap.shipwrightpipeline.util.ShipCellUtility;

public enum ShipMachine {

    /*
     * Every machine a ship carries besides its masts, each set down at the drafting table and run from the console, and
     * each making the ship able to do what it does, whatever ship it is: an inboard motor, an engine on the bottom deck
     * turning a screw under the stern; an outboard motor, a small propeller hung over the side of an open deck; a fan,
     * a great airscrew on a pylon standing on an open deck; the envelope, the one gas bag a ship without masts hangs
     * from; a thruster, an engine whose nozzle comes out through the stern and which can bear the ship's whole weight;
     * the one gravity drive that gives everyone aboard their weight in space; the one life support that fills the
     * shield with air; the one shield round the whole ship; landing gear folded into the bottom deck; the one
     * navigation table; and a laser turret on an open deck. Each covers its octants of the deck it is set on, so many
     * across and so many along the way it faces. Every machine is listed among the furniture tool's items, after the
     * helm, the capstan and the console.
     */

    INBOARD(ShipwrightSetting.SHIPWRIGHT_TEXT_INBOARD, ShipwrightSetting.SHIP_FITTING_OCTANTS,
            ShipwrightSetting.SHIP_FITTING_OCTANTS, false),
    OUTBOARD(ShipwrightSetting.SHIPWRIGHT_TEXT_OUTBOARD, 1, 1, false),
    FAN(ShipwrightSetting.SHIPWRIGHT_TEXT_FAN, ShipwrightSetting.SHIP_FITTING_OCTANTS,
            ShipwrightSetting.SHIP_FITTING_OCTANTS, false),
    ENVELOPE(ShipwrightSetting.SHIPWRIGHT_TEXT_ENVELOPE, ShipwrightSetting.SHIP_FITTING_OCTANTS,
            ShipwrightSetting.SHIP_FITTING_OCTANTS, true),
    THRUSTER(ShipwrightSetting.SHIPWRIGHT_TEXT_THRUSTER, ShipwrightSetting.SHIP_FITTING_OCTANTS,
            ShipwrightSetting.SHIP_FITTING_OCTANTS, false),
    GRAVITY(ShipwrightSetting.SHIPWRIGHT_TEXT_GRAVITY, ShipwrightSetting.SHIP_FITTING_OCTANTS,
            ShipwrightSetting.SHIP_FITTING_OCTANTS, true),
    LIFE_SUPPORT(ShipwrightSetting.SHIPWRIGHT_TEXT_LIFE_SUPPORT, ShipwrightSetting.SHIP_FITTING_OCTANTS,
            ShipwrightSetting.SHIP_FITTING_OCTANTS, true),
    SHIELD(ShipwrightSetting.SHIPWRIGHT_TEXT_SHIELD, ShipwrightSetting.SHIP_FITTING_OCTANTS,
            ShipwrightSetting.SHIP_FITTING_OCTANTS, true),
    GEAR(ShipwrightSetting.SHIPWRIGHT_TEXT_GEAR, ShipwrightSetting.SHIP_GEAR_ACROSS_OCTANTS,
            ShipwrightSetting.SHIP_GEAR_LENGTH_OCTANTS, false),
    NAVIGATION(ShipwrightSetting.SHIPWRIGHT_TEXT_NAVIGATION, ShipwrightSetting.SHIP_NAVIGATION_OCTANTS,
            ShipwrightSetting.SHIP_NAVIGATION_OCTANTS, true),
    LASER(ShipwrightSetting.SHIPWRIGHT_TEXT_LASER, ShipwrightSetting.SHIP_FITTING_OCTANTS,
            ShipwrightSetting.SHIP_FITTING_OCTANTS, false);

    // Values
    public static final ShipMachine[] VALUES = values();

    // Identity
    private final String title;

    // Size
    private final int across;
    private final int length;

    // Rules
    private final boolean single;

    // Constructor \\

    ShipMachine(String title, int across, int length, boolean single) {

        // Identity
        this.title = title;

        // Size
        this.across = across;
        this.length = length;

        // Rules
        this.single = single;
    }

    // Lookup \\

    public static ShipMachine ofItem(int item) {

        int index = item - ShipwrightSetting.SHIPWRIGHT_ITEM_MACHINES;

        return index >= 0 && index < VALUES.length ? VALUES[index] : null;
    }

    // Accessible \\

    public String getTitle() {
        return title;
    }

    public int getSpanX(int spin) {
        return ShipCellUtility.stepX(spin) == 0 ? across : length;
    }

    public int getSpanZ(int spin) {
        return ShipCellUtility.stepZ(spin) == 0 ? across : length;
    }

    public boolean isOutboard() {
        return this == OUTBOARD;
    }

    public boolean isSingle() {
        return single;
    }

    public int toItem() {
        return ShipwrightSetting.SHIPWRIGHT_ITEM_MACHINES + ordinal();
    }
}
