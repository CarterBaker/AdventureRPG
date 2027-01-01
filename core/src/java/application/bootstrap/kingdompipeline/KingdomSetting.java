package application.bootstrap.kingdompipeline;

public class KingdomSetting {

    /*
     * Every constant the kingdom pipeline owns: the keys of economy, government and heraldry files, what land is worth,
     * how the seats kingdoms rise from are laid over a globe, what the way from a seat costs its claim, how might rises
     * and falls, how long houses and the forms they rule in last, and how well people live.
     */

    // Economy Loader
    public static final String ECONOMY_KEY_ECONOMIES = "economies";
    public static final String ECONOMY_KEY_NAME = "name";

    // Economy Builder
    public static final String ECONOMY_KEY_DISPLAY_NAME = "display_name";
    public static final String ECONOMY_KEY_TOLD = "told";
    public static final String ECONOMY_KEY_SUITS = "suits";
    public static final String ECONOMY_KEY_SWING = "swing";
    public static final String ECONOMY_KEY_PRICES = "prices";
    public static final String ECONOMY_KEY_LAND = "land";

    // Economy Manager
    public static final float ECONOMY_STRAY = 0.35f;
    public static final long ECONOMY_SALT = 0x5E08C3A19F7D264BL;

    // Government Builder
    public static final String GOVERNMENT_KEY_GOVERNMENTS = "governments";
    public static final String GOVERNMENT_KEY_NAME = "name";
    public static final String GOVERNMENT_KEY_FREE = "free";
    public static final String GOVERNMENT_KEY_TAX_MIN = "tax_min";
    public static final String GOVERNMENT_KEY_TAX_MAX = "tax_max";
    public static final String GOVERNMENT_KEY_NAMING = "naming";
    public static final String GOVERNMENT_KEY_DISPLAY_NAME = "display_name";
    public static final String GOVERNMENT_KEY_WEIGHT = "weight";
    public static final String GOVERNMENT_KEY_RULER = "ruler";
    public static final String GOVERNMENT_KEY_VASSAL = "vassal";
    public static final String GOVERNMENT_KEY_TOLD = "told";
    public static final String GOVERNMENT_KEY_SUCCESSION = "succession";
    public static final String GOVERNMENT_KEY_MIGHT = "might";
    public static final String GOVERNMENT_KEY_EASE = "ease";
    public static final String GOVERNMENT_KEY_LEANS = "leans";
    public static final String GOVERNMENT_KEY_FINES = "fines";
    public static final float GOVERNMENT_WEIGHT_DEFAULT = 1f;

    // Government Draw
    public static final long GOVERNMENT_TAX_SALT = 0x27D4A80E6C913FB5L;

    // Heraldry Builder
    public static final String HERALDRY_KEY_METALS = "metals";
    public static final String HERALDRY_KEY_COLORS = "colors";
    public static final String HERALDRY_KEY_DIVISIONS = "divisions";
    public static final String HERALDRY_KEY_CHARGES = "charges";
    public static final String HERALDRY_KEY_NAME = "name";
    public static final String HERALDRY_KEY_WEIGHT = "weight";
    public static final String HERALDRY_KEY_COLOR = "color";
    public static final String HERALDRY_KEY_COVERS_CENTER = "covers_center";
    public static final float HERALDRY_WEIGHT_DEFAULT = 1f;

    // Heraldry Draw
    public static final float HERALDRY_METAL_FIELD_CHANCE = 0.2f;
    public static final int HERALDRY_DRAW_GROUND = 1;
    public static final int HERALDRY_DRAW_COLOR = 2;
    public static final int HERALDRY_DRAW_METAL = 3;
    public static final int HERALDRY_DRAW_DIVISION = 4;
    public static final int HERALDRY_DRAW_CHARGE = 5;

    // Kingdom Atlas
    public static final int KINGDOM_ATLAS_CAPACITY = 4;
    public static final double KINGDOM_SEAT_CELL_BLOCKS = 58000.0;
    public static final int KINGDOM_ROUGH_STEP_TEXELS = 3;
    public static final float KINGDOM_ROUGH_LEVELS = 12f;
    public static final float KINGDOM_WORTH_FLOOR = 0.25f;
    public static final double KINGDOM_LAND_STEP_BLOCKS = 2500.0;
    public static final int KINGDOM_LAND_STEPS = 3;
    public static final float KINGDOM_LAND_SHARE_FULL = 0.5f;
    public static final double KINGDOM_WOODS_DENSITY_FULL = 0.008;
    public static final long KINGDOM_WORTH_SALT = 0x52B7E91C3A6D0F84L;
    public static final int KINGDOM_SEAT_NONE = -1;

    // Kingdom Way
    public static final double KINGDOM_WAY_REACH_BLOCKS = 190000.0;
    public static final double KINGDOM_WAY_STEP_BLOCKS = 6000.0;
    public static final double KINGDOM_WAY_SEA_COST = 1.5;
    public static final double KINGDOM_WAY_ROUGH_BLOCKS = 500.0;
    public static final double KINGDOM_WAY_UNIT_BLOCKS = 85000.0;
    public static final float KINGDOM_WAY_COST_MAX = 2.4f;

    // Kingdom Wave
    public static final double WAVE_PHASE = 97.0;
    public static final double WAVE_MEAN = 0.5;

    // Kingdom Claim
    public static final double KINGDOM_MIGHT_BASE = 1.0;
    public static final double KINGDOM_MIGHT_WORTH = 0.5;
    public static final double[] KINGDOM_MIGHT_WAVE_YEARS = { 85.0, 22.5, 5.5 };
    public static final double[] KINGDOM_MIGHT_WAVE_STRENGTHS = { 1.5, 0.55, 0.12 };
    public static final long KINGDOM_MIGHT_SALT = 0x6E1D94A7C05B32F8L;
    public static final double KINGDOM_CLAIM_FREE = 0.2;
    public static final double KINGDOM_CLAIM_UNWANTED = 1.0;
    public static final double KINGDOM_CLAIM_WANTED_WORTH = 0.2;
    public static final double KINGDOM_CLAIM_OWN_GROUND = 0.55;
    public static final int KINGDOM_CLAIM_CHAIN_MAX = 8;

    // Kingdom War
    public static final int KINGDOM_THEATRES_PER_FACE = 3;
    public static final double KINGDOM_BEAT_YEARS = 3.0;
    public static final double KINGDOM_BEAT_WAR_SHARE = 0.33;
    public static final long KINGDOM_BEAT_SALT = 0x1F8A53D6E27C904BL;
    public static final long KINGDOM_BEAT_TURN_SALT = 0x74C3B80E5D192FA6L;

    // Kingdom House
    public static final long KINGDOM_PROVINCE_NONE = 0L;
    public static final double KINGDOM_HOUSE_YEARS = 120.0;
    public static final double KINGDOM_HOUSE_STRAY = 0.6;
    public static final long KINGDOM_HOUSE_SALT = 0x3B60F2C9817AE5D4L;
    public static final double KINGDOM_GOVERNMENT_CHANGE_CHANCE = 0.45;
    public static final int KINGDOM_GOVERNMENT_HOUSES_MAX = 6;
    public static final long KINGDOM_GOVERNMENT_CHANGE_SALT = 0x61AF39D8270BC4E5L;
    public static final long KINGDOM_GOVERNMENT_SALT = 0x49C2E6075D8B13FAL;
    public static final long KINGDOM_FREE_SALT = 0x2C7A49E0B6D3158FL;
    public static final long KINGDOM_NAME_SALT = 0x0D95E7143BC8A26FL;
    public static final String KINGDOM_HERALDRY = "Courtly";

    // Kingdom Life
    public static final int LIFE_TURNS_PER_YEAR = 12;
    public static final int LIFE_TURNS_KEPT = 2;
    public static final String LIFE_UNSETTLED_ECONOMY = "farming";
    public static final float LIFE_UNSETTLED_PROSPERITY = 0.5f;
    public static final float LIFE_PROSPERITY_BASE = 0.58f;
    public static final float LIFE_WORTH_MEAN = 0.3f;
    public static final float LIFE_WORTH_SHARE = 0.45f;
    public static final float LIFE_TAX_SHARE = 0.8f;
    public static final double[] LIFE_WAVE_YEARS = { 11.0, 4.5, 1.6 };
    public static final double[] LIFE_WAVE_STRENGTHS = { 0.45, 0.35, 0.15 };
    public static final int[] LIFE_WAVE_PROVINCES = { 4, 2, 1 };
    public static final long LIFE_WAVE_SALT = 0x1B96F50D3E74A82CL;
    public static final float LIFE_TAKEN_YEARS = 5f;
    public static final int LIFE_TAKEN_STEPS = 10;
    public static final float LIFE_TAKEN_LOSS = 0.35f;
}
