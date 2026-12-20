package application.bootstrap.lootpipeline;

import engine.root.EngineSetting;

public class LootSetting {

    /*
     * Every constant the loot pipeline owns: the keys of loot tables, their defaults and the salts a draw is seeded
     * with.
     */

    // Loot Table
    public static final String LOOT_TABLE_NAME_NONE = "";
    public static final short LOOT_TABLE_NONE = EngineSetting.REGISTRY_RESERVED_ID;

    // Loot Table Builder
    public static final int DEFAULT_LOOT_COUNT = 1;
    public static final int DEFAULT_LOOT_ROLLS = 1;
    public static final float DEFAULT_LOOT_WEIGHT = 1f;
    public static final String LOOT_TABLE_KEY_ROLLS_MIN = "rolls_min";
    public static final String LOOT_TABLE_KEY_ROLLS_MAX = "rolls_max";
    public static final String LOOT_TABLE_KEY_EMPTY_WEIGHT = "empty_weight";
    public static final String LOOT_TABLE_KEY_LEVEL_MIN = "level_min";
    public static final String LOOT_TABLE_KEY_LEVEL_MAX = "level_max";
    public static final String LOOT_TABLE_KEY_GUARANTEED = "guaranteed";
    public static final String LOOT_TABLE_KEY_ENTRIES = "entries";
    public static final String LOOT_TABLE_KEY_TIER_BIAS = "tier_bias";
    public static final String LOOT_TABLE_KEY_WEIGHT = "weight";
    public static final String LOOT_TABLE_KEY_ITEM = "item";
    public static final String LOOT_TABLE_KEY_COUNT_MIN = "count_min";
    public static final String LOOT_TABLE_KEY_COUNT_MAX = "count_max";

    // Loot Table Manager
    public static final long LOOT_ROLLS_SALT = 0xB81E4D07C6A3925FL;
    public static final long LOOT_GUARANTEED_SALT = 0x5E8A1C37F0B4D962L;
    public static final long LOOT_ROLL_SALT = 0x7F35C2A9064BE1D8L;
    public static final long LOOT_LEVEL_SALT = 0x1F83D9ABFB41BD6BL;
    public static final long LOOT_COUNT_SALT = 0x2D9B6F14E8A37C05L;
    public static final long LOOT_CONTAINER_SALT = 0xC4E07A93B1D6582FL;
}
