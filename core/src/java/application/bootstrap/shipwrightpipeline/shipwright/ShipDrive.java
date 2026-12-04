package application.bootstrap.shipwrightpipeline.shipwright;

import engine.root.EngineSetting;

public enum ShipDrive {

    /*
     * What drives a ship besides its sails, each set down at the drafting
     * table and run from the console: an inboard motor, an engine on the
     * bottom deck turning a screw under the stern, for a hull of any size; an
     * outboard motor, a small propeller hung over the side of an open deck on
     * a shaft down past the waterline; a fan, a great airscrew on a pylon
     * standing on an open deck, for an air ship; and the envelope, the one gas
     * bag a ship carries, moored over its top deck by tethers to its edge.
     * Each covers its octants of the deck it is set on; the envelope is one
     * to a ship. Every drive is listed among the furniture tool's items, after
     * the helm, the capstan and the console.
     */

    INBOARD(EngineSetting.SHIPWRIGHT_TEXT_INBOARD, EngineSetting.SHIP_FITTING_OCTANTS, false, false),
    OUTBOARD(EngineSetting.SHIPWRIGHT_TEXT_OUTBOARD, 1, true, false),
    FAN(EngineSetting.SHIPWRIGHT_TEXT_FAN, EngineSetting.SHIP_FITTING_OCTANTS, false, false),
    ENVELOPE(EngineSetting.SHIPWRIGHT_TEXT_ENVELOPE, EngineSetting.SHIP_FITTING_OCTANTS, false, true);

    // Values
    public static final ShipDrive[] VALUES = values();

    // Identity
    private final String title;

    // Footprint — octants square on the deck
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

    // The drive a furniture item stands for, null for any item that is not a drive
    public static ShipDrive ofItem(int item) {

        int index = item - EngineSetting.SHIPWRIGHT_ITEM_DRIVES;

        return index >= 0 && index < VALUES.length ? VALUES[index] : null;
    }

    // Accessible \\

    public String getTitle() {
        return title;
    }

    public int getSize() {
        return size;
    }

    // True for a drive hung over a deck's edge, facing outboard
    public boolean isOutboard() {
        return outboard;
    }

    // True for a drive a ship carries only one of
    public boolean isSingle() {
        return single;
    }

    // The furniture item the drive is listed as
    public int toItem() {
        return EngineSetting.SHIPWRIGHT_ITEM_DRIVES + ordinal();
    }
}
