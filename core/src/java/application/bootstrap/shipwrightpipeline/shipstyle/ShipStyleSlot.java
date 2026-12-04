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
     * with, its as-built texture.
     */

    BOTTOM("bottom", true, EngineSetting.SHIP_TEXTURE_HULL),
    BAND("band", true, EngineSetting.SHIP_TEXTURE_HULL),
    TOPSIDES("topsides", true, EngineSetting.SHIP_TEXTURE_HULL),
    UPPERWORKS("upperworks", true, EngineSetting.SHIP_TEXTURE_HULL),
    DECKS("decks", false, EngineSetting.SHIP_TEXTURE_DECK),
    WALLS("walls", false, EngineSetting.SHIP_TEXTURE_WALL),
    RAILS("rails", false, EngineSetting.SHIP_TEXTURE_WALL),
    ROOFS("roofs", false, EngineSetting.SHIP_TEXTURE_ROOF),
    SPARS("spars", false, EngineSetting.SHIP_TEXTURE_SPAR),
    SAILS("sails", false, EngineSetting.SHIP_TEXTURE_SAIL),
    FLAG("flag", false, EngineSetting.SHIP_TEXTURE_FLAG),
    RIGGING("rigging", false, EngineSetting.SHIP_TEXTURE_ROPE),
    GLASS("glass", false, EngineSetting.SHIP_TEXTURE_GLASS),
    IRON("iron", false, EngineSetting.SHIP_TEXTURE_IRON);

    // Values
    public static final ShipStyleSlot[] VALUES = values();

    // Identity
    private final String key;

    // Hull — true for one of the bands the hull is painted in from the keel up
    private final boolean hullBand;

    // Material — the texture the slot's pieces are built with where no style paints it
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

    // The suffix the part of a hull band is named by, after the name of the part it was cut from
    public String getPartSuffix() {
        return EngineSetting.SHIP_STYLE_BAND_SUFFIXES[ordinal()];
    }
}
