package application.bootstrap.shipwrightpipeline.shipwright;

import application.bootstrap.shipwrightpipeline.ShipwrightSetting;

public enum ShipDrive {

    /*
     * What drives a ship besides its sails, each set down at the drafting
     * table and run from the console: an inboard motor, an engine on the
     * bottom deck turning a screw under the stern, for a hull of any size; an
     * outboard motor, a small propeller hung over the side of an open deck on
     * a shaft down past the waterline; a fan, a great airscrew on a pylon
     * standing on an open deck, for an air ship; the envelope, the one gas bag
     * a ship carries, moored over its top deck by tethers to its edge; and the
     * star drive, the one caged core that bears a ship's whole weight and
     * flies it from planet to planet, standing on any open floor. Each covers
     * its octants of the deck it is set on. Every drive is listed among the
     * furniture tool's items, after the helm, the capstan and the console.
     */

    INBOARD(ShipwrightSetting.SHIPWRIGHT_TEXT_INBOARD, ShipwrightSetting.SHIP_FITTING_OCTANTS, false, false),
    OUTBOARD(ShipwrightSetting.SHIPWRIGHT_TEXT_OUTBOARD, 1, true, false),
    FAN(ShipwrightSetting.SHIPWRIGHT_TEXT_FAN, ShipwrightSetting.SHIP_FITTING_OCTANTS, false, false),
    ENVELOPE(ShipwrightSetting.SHIPWRIGHT_TEXT_ENVELOPE, ShipwrightSetting.SHIP_FITTING_OCTANTS, false, true),
    STAR(ShipwrightSetting.SHIPWRIGHT_TEXT_STAR, ShipwrightSetting.SHIP_FITTING_OCTANTS, false, true);

    // Values
    public static final ShipDrive[] VALUES = values();

    // Identity
    private final String title;

    // Size
    private final int size;

    // Rules
    private final boolean outboard;
    private final boolean single;

    // Constructor \\

    ShipDrive(String title, int size, boolean outboard, boolean single) {

        // Identity
        this.title = title;

        // Footprint
        this.size = size;

        // Rules
        this.outboard = outboard;
        this.single = single;
    }

    // Lookup \\

    public static ShipDrive ofItem(int item) {

        int index = item - ShipwrightSetting.SHIPWRIGHT_ITEM_DRIVES;

        return index >= 0 && index < VALUES.length ? VALUES[index] : null;
    }

    // Accessible \\

    public String getTitle() {
        return title;
    }

    public int getSize() {
        return size;
    }

    public boolean isOutboard() {
        return outboard;
    }

    public int toItem() {
        return ShipwrightSetting.SHIPWRIGHT_ITEM_DRIVES + ordinal();
    }
}
