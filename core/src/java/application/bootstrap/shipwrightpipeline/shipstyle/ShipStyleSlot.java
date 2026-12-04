package application.bootstrap.shipwrightpipeline.shipstyle;

import engine.root.EngineSetting;

public enum ShipStyleSlot {

    /*
     * The pieces of a ship a style dresses, each a layer of the ship painted
     * with one material: the hull in four bands from the keel up — its
     * bottom under the waterline, the band along the waterline, the
     * topsides up to the main deck and the upperworks above it — then the
     * decks, the walls, the rails, the roofs, the spars, the sails, the flag,
     * the rigging, the glass and the ironwork. Each is named in a style's
     * file by its key; a slot left empty keeps the material the ship is built
     * with.
     */

    BOTTOM("bottom", true),
    BAND("band", true),
    TOPSIDES("topsides", true),
    UPPERWORKS("upperworks", true),
    DECKS("decks", false),
    WALLS("walls", false),
    RAILS("rails", false),
    ROOFS("roofs", false),
    SPARS("spars", false),
    SAILS("sails", false),
    FLAG("flag", false),
    RIGGING("rigging", false),
    GLASS("glass", false),
    IRON("iron", false);

    // Values
    public static final ShipStyleSlot[] VALUES = values();

    // Identity
    private final String key;

    // Hull — true for one of the bands the hull is painted in from the keel up
    private final boolean hullBand;

    // Constructor \\

    ShipStyleSlot(String key, boolean hullBand) {

        // Identity
        this.key = key;

        // Hull
        this.hullBand = hullBand;
    }

    // Accessible \\

    public String getKey() {
        return key;
    }

    public boolean isHullBand() {
        return hullBand;
    }

    // The suffix the part of a hull band is named by, after the name of the part it was cut from
    public String getPartSuffix() {
        return EngineSetting.SHIP_STYLE_BAND_SUFFIXES[ordinal()];
    }
}
