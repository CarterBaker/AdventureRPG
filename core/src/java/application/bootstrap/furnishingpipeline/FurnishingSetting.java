package application.bootstrap.furnishingpipeline;

import engine.root.EngineSetting;

public class FurnishingSetting {

    /*
     * Every constant the furnishing pipeline owns: the keys of furnishing tables, of fillings and of a
     * furnished place, and the rolls a filling is laid out by.
     */

    // Furnishing Builder
    public static final String FURNISHING_KEY_ITEMS = "items";
    public static final String FURNISHING_KEY_ITEM = "item";
    public static final String FURNISHING_KEY_WEIGHT = "weight";

    // Furnishing Arpg
    public static final String FURNISHING_KEY_CORNER = "corner";
    public static final String FURNISHING_KEY_FURNISHING = "furnishing";
    public static final String FURNISHING_KEY_SPIN = "spin";
    public static final String FURNISHING_KEY_CHANCE = "chance";
    public static final String FURNISHING_KEY_LOOT = "loot";
    public static final String FURNISHING_KEY_FILLING = "filling";

    // Filling Manager
    public static final String FILLING_NAME_NONE = "";
    public static final short FILLING_NONE = EngineSetting.REGISTRY_RESERVED_ID;

    // Filling Builder
    public static final String FILLING_KEY_LINES = "lines";
    public static final String FILLING_KEY_ROWS = "rows";
    public static final String FILLING_KEY_GAP = "gap";
    public static final String FILLING_KEY_MIN = "min";
    public static final String FILLING_KEY_MAX = "max";
    public static final String FILLING_KEY_RENEWS_DAYS = "renews_days";
    public static final String FILLING_KEY_SURFACE = "surface";
    public static final String FILLING_SURFACE_ANY = "";
    public static final String FILLING_KEY_ARRANGEMENT = "arrangement";
    public static final String FILLING_KEY_TURNED = "turned";

    // Filling Layout
    public static final int FILLING_ROLL_PHASE = 0;
    public static final int FILLING_ROLL_CHANCE = 1;
    public static final int FILLING_ROLL_COUNT = 2;
    public static final int FILLING_ROLL_SIDE = 3;
    public static final int FILLING_ROLL_LENGTH = 4;
    public static final int FILLING_ROLL_DEPTH = 5;
    public static final int FILLING_ROLL_ITEM = 6;
    public static final int FILLING_ROLL_TURN = 7;
    public static final int FILLING_SCATTER_TRIES = 8;
    public static final int FILLING_CLAIM_STRIDE = 4;
    public static final int FILLING_CLAIM_END_LENGTH = 2;
    public static final int FILLING_CLAIM_END_DEPTH = 3;
}
