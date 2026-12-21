package application.bootstrap.shipwrightpipeline.shipstyle;

import application.bootstrap.shipwrightpipeline.ShipwrightSetting;

public enum ShipStyleSlot {

    /*
     * The pieces of a ship a style dresses, each a layer of the ship painted with one material: the hull in four bands
     * from the keel up — its bottom under the waterline, the band along the waterline, the topsides up to the main deck
     * and the upperworks above it — then the decks, the walls, the rails, the roofs, the spars, the sails, the flag,
     * the rigging, the glass and the ironwork. Each is named in a style's file by its key; a slot left empty keeps the
     * material the ship is built with, its as-built texture.
     */

    BOTTOM("bottom", true, ShipwrightSetting.SHIP_TEXTURE_HULL),
    BAND("band", true, ShipwrightSetting.SHIP_TEXTURE_HULL),
    TOPSIDES("topsides", true, ShipwrightSetting.SHIP_TEXTURE_HULL),
    UPPERWORKS("upperworks", true, ShipwrightSetting.SHIP_TEXTURE_HULL),
    DECKS("decks", false, ShipwrightSetting.SHIP_TEXTURE_DECK),
    WALLS("walls", false, ShipwrightSetting.SHIP_TEXTURE_WALL),
    RAILS("rails", false, ShipwrightSetting.SHIP_TEXTURE_WALL),
    ROOFS("roofs", false, ShipwrightSetting.SHIP_TEXTURE_ROOF),
    SPARS("spars", false, ShipwrightSetting.SHIP_TEXTURE_SPAR),
    SAILS("sails", false, ShipwrightSetting.SHIP_TEXTURE_SAIL),
    FLAG("flag", false, ShipwrightSetting.SHIP_TEXTURE_FLAG),
    RIGGING("rigging", false, ShipwrightSetting.SHIP_TEXTURE_ROPE),
    GLASS("glass", false, ShipwrightSetting.SHIP_TEXTURE_GLASS),
    IRON("iron", false, ShipwrightSetting.SHIP_TEXTURE_IRON);

    // Values
    public static final ShipStyleSlot[] VALUES = values();

    // Identity
    private final String key;

    // Hull
    private final boolean hullBand;

    // As
    private final String asBuiltTexture;

    // Constructor \\

    ShipStyleSlot(String key, boolean hullBand, String asBuiltTexture) {

        // Identity
        this.key = key;

        // Hull
        this.hullBand = hullBand;

        // Material
        this.asBuiltTexture = asBuiltTexture;
    }

    // Accessible \\

    public String getKey() {
        return key;
    }

    public boolean isHullBand() {
        return hullBand;
    }

    public String getAsBuiltTexture() {
        return asBuiltTexture;
    }

    public String getPartSuffix() {
        return ShipwrightSetting.SHIP_STYLE_BAND_SUFFIXES[ordinal()];
    }
}
