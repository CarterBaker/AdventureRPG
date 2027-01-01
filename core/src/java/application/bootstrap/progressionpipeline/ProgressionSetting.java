package application.bootstrap.progressionpipeline;

public class ProgressionSetting {

    /*
     * Every constant the progression pipeline owns: the content keys of genders, stats, attributes, tiers, damage
     * types, skills, deeds, trades and professions, levels and experience, power, proficiency, conduct, gear and
     * vitality and the vitality pass.
     */

    // Gender Loader
    public static final String GENDER_LOADER_KEY_GENDERS = "genders";
    public static final String GENDER_LOADER_KEY_NAME = "name";

    // Gender Builder
    public static final String GENDER_KEY_GENDERS = "genders";
    public static final String GENDER_KEY_NAME = "name";
    public static final String GENDER_KEY_DISPLAY_NAME = "display_name";

    // Stat Loader
    public static final String STAT_LOADER_KEY_STATS = "stats";
    public static final String STAT_LOADER_KEY_NAME = "name";

    // Stat Builder
    public static final String STAT_KEY_STATS = "stats";
    public static final String STAT_KEY_NAME = "name";
    public static final String STAT_KEY_MIN = "min";
    public static final String STAT_KEY_MAX = "max";
    public static final String STAT_KEY_BONUS_WEIGHT = "bonus_weight";
    public static final String STAT_KEY_ATTRIBUTES = "attributes";
    public static final String STAT_KEY_DISPLAY_NAME = "display_name";
    public static final String STAT_KEY_DESCRIPTION = "description";
    public static final String STAT_KEY_FORMAT = "format";
    public static final String STAT_KEY_SHOWN = "shown";
    public static final String STAT_KEY_SCALED = "scaled";
    public static final String STAT_KEY_BASE = "base";
    public static final String STAT_KEY_BONUS_VALUE = "bonus_value";

    // Tier Loader
    public static final String TIER_LOADER_KEY_TIERS = "tiers";
    public static final String TIER_LOADER_KEY_NAME = "name";

    // Tier Builder
    public static final String TIER_KEY_TIERS = "tiers";
    public static final String TIER_KEY_NAME = "name";
    public static final String TIER_KEY_MULTIPLIER = "multiplier";
    public static final String TIER_KEY_BONUSES = "bonuses";
    public static final String TIER_KEY_WEIGHT = "weight";
    public static final String TIER_KEY_FRAME = "frame";
    public static final String TIER_KEY_DISPLAY_NAME = "display_name";
    public static final String TIER_KEY_GLOW = "glow";
    public static final String TIER_KEY_PULSE = "pulse";
    public static final String TIER_KEY_SWEEP = "sweep";
    public static final String TIER_KEY_MOTES = "motes";
    public static final String TIER_KEY_SHEEN = "sheen";
    public static final String TIER_KEY_COLOR = "color";

    // Attribute Loader
    public static final String ATTRIBUTE_LOADER_KEY_ATTRIBUTES = "attributes";
    public static final String ATTRIBUTE_LOADER_KEY_NAME = "name";

    // Attribute Builder
    public static final String ATTRIBUTE_KEY_ATTRIBUTES = "attributes";
    public static final String ATTRIBUTE_KEY_NAME = "name";
    public static final String ATTRIBUTE_KEY_DISPLAY_NAME = "display_name";
    public static final String ATTRIBUTE_KEY_ABBREVIATION = "abbreviation";
    public static final String ATTRIBUTE_KEY_DESCRIPTION = "description";

    // Trade Loader
    public static final String TRADE_LOADER_KEY_TRADES = "trades";
    public static final String TRADE_LOADER_KEY_NAME = "name";

    // Trade Builder
    public static final String TRADE_KEY_TRADES = "trades";
    public static final String TRADE_KEY_NAME = "name";
    public static final String TRADE_KEY_MIN = "min";
    public static final String TRADE_KEY_MAX = "max";
    public static final String TRADE_KEY_LEARN_RATE = "learn_rate";
    public static final String TRADE_KEY_DISPLAY_NAME = "display_name";
    public static final String TRADE_KEY_DESCRIPTION = "description";
    public static final String TRADE_KEY_GROUP = "group";
    public static final String TRADE_KEY_DECAYS = "decays";
    public static final String TRADE_KEY_STATS = "stats";

    // Deed Loader
    public static final String DEED_LOADER_KEY_DEEDS = "deeds";
    public static final String DEED_LOADER_KEY_NAME = "name";

    // Deed Builder
    public static final String DEED_KEY_DEEDS = "deeds";
    public static final String DEED_KEY_NAME = "name";
    public static final String DEED_KEY_EXPERIENCE = "experience";
    public static final String DEED_KEY_DISPLAY_NAME = "display_name";
    public static final String DEED_KEY_DESCRIPTION = "description";
    public static final String DEED_KEY_MORALITY = "morality";
    public static final String DEED_KEY_TRADES = "trades";
    public static final String DEED_KEY_RENOWN = "renown";
    public static final String DEED_KEY_COUNTED = "counted";

    // Social Class Builder
    public static final String SOCIAL_CLASS_KEY_CLASSES = "classes";
    public static final String SOCIAL_CLASS_KEY_NAME = "name";
    public static final String SOCIAL_CLASS_KEY_CALLED = "called";
    public static final String SOCIAL_CLASS_KEY_DISPLAY_NAME = "display_name";
    public static final String SOCIAL_CLASS_KEY_STANDING = "standing";
    public static final String SOCIAL_CLASS_KEY_DEEDS = "deeds";
    public static final String SOCIAL_CLASS_KEY_REGARDS = "regards";
    public static final String SOCIAL_CLASS_KEY_DRESSES = "dresses";
    public static final String SOCIAL_CLASS_KEY_GEAR = "gear";
    public static final String SOCIAL_CLASS_KEY_MEANS_MIN = "means_min";

    // Profession Loader
    public static final String PROFESSION_LOADER_KEY_PROFESSIONS = "professions";
    public static final String PROFESSION_LOADER_KEY_NAME = "name";

    // Profession Builder
    public static final String PROFESSION_KEY_PROFESSIONS = "professions";
    public static final String PROFESSION_KEY_NAME = "name";
    public static final String PROFESSION_KEY_STARTING = "starting";
    public static final String PROFESSION_KEY_TITLES = "titles";
    public static final String PROFESSION_KEY_CLASS = "class";
    public static final String PROFESSION_KEY_DISPLAY_NAME = "display_name";
    public static final String PROFESSION_KEY_DESCRIPTION = "description";
    public static final String PROFESSION_KEY_STATS = "stats";
    public static final String PROFESSION_KEY_LEARNING = "learning";
    public static final String PROFESSION_KEY_TRADES = "trades";
    public static final String PROFESSION_KEY_ATTRIBUTES = "attributes";

    // Damage Type Loader
    public static final String DAMAGE_TYPE_LOADER_KEY_DAMAGE_TYPES = "damage_types";
    public static final String DAMAGE_TYPE_LOADER_KEY_NAME = "name";

    // Damage Type Builder
    public static final String DAMAGE_TYPE_KEY_DAMAGE_TYPES = "damage_types";
    public static final String DAMAGE_TYPE_KEY_NAME = "name";
    public static final String DAMAGE_TYPE_KEY_DISPLAY_NAME = "display_name";
    public static final String DAMAGE_TYPE_KEY_ARMOR = "armor";
    public static final String DAMAGE_TYPE_KEY_GUARD = "guard";
    public static final String DAMAGE_TYPE_KEY_BLEEDS = "bleeds";
    public static final String DAMAGE_TYPE_KEY_SEVERS = "severs";
    public static final float DAMAGE_TYPE_SEVERS_NONE = 0f;

    // Skill Loader
    public static final String SKILL_LOADER_KEY_SKILLS = "skills";
    public static final String SKILL_LOADER_KEY_NAME = "name";

    // Skill Builder
    public static final String SKILL_KEY_SKILLS = "skills";
    public static final String SKILL_KEY_NAME = "name";
    public static final String SKILL_KEY_MIN = "min";
    public static final String SKILL_KEY_MAX = "max";
    public static final String SKILL_KEY_LEARN_RATE = "learn_rate";
    public static final String SKILL_KEY_DISPLAY_NAME = "display_name";
    public static final String SKILL_KEY_DESCRIPTION = "description";
    public static final String SKILL_KEY_DECAYS = "decays";
    public static final String SKILL_KEY_TRADES = "trades";
    public static final String SKILL_KEY_STATS = "stats";

    // Progression Arpg Utility
    public static final String PROGRESSION_ARPG_KEY_REQUIREMENTS = "requirements";
    public static final String PROGRESSION_ARPG_KEY_ALL = "all";
    public static final String PROGRESSION_ARPG_KEY_KIND = "kind";
    public static final String PROGRESSION_ARPG_KEY_MIN = "min";
    public static final String PROGRESSION_ARPG_KEY_MAX = "max";
    public static final String PROGRESSION_ARPG_KEY_COUNT = "count";
    public static final String PROGRESSION_ARPG_KEY_NAME = "name";

    // Progression Text
    public static final String PROGRESSION_TEXT_NONE = "";

    // Stats
    public static final String STAT_ARMOR = "armor";
    public static final String STAT_AIR_SUPPLY = "air_supply";
    public static final String STAT_SEALING = "sealing";
    public static final String STAT_WARMTH = "warmth";
    public static final String STAT_COOLING = "cooling";
    public static final String STAT_ATTACK_SPEED = "attack_speed";
    public static final String STAT_CARRY_CAPACITY = "carry_capacity";
    public static final String STAT_CRIT_CHANCE = "crit_chance";
    public static final String STAT_DAMAGE = "damage";
    public static final float STAT_DEFAULT_BASE = 0f;
    public static final float STAT_DEFAULT_BONUS_VALUE = 0f;
    public static final float STAT_DEFAULT_BONUS_WEIGHT = 0f;
    public static final float STAT_DEFAULT_MAX = Float.MAX_VALUE;
    public static final float STAT_DEFAULT_MIN = -Float.MAX_VALUE;
    public static final String STAT_HEALTH = "health";
    public static final String STAT_HEALTH_REGEN = "health_regen";
    public static final String STAT_LEARNING = "learning";
    public static final String STAT_LUCK = "luck";
    public static final String STAT_MOVE_SPEED = "move_speed";
    public static final String STAT_PERSUASION = "persuasion";
    public static final String STAT_POISE = "poise";
    public static final String STAT_RETENTION = "retention";
    public static final String STAT_THROW_POWER = "throw_power";
    public static final String STAT_WORK_POWER = "work_power";

    // Levels & Experience
    public static final double EXPERIENCE_PER_KILL_LEVEL = 10.0;
    public static final double KILLS_ADDED_PER_LEVEL = 1.0;
    public static final double KILLS_FOR_FIRST_LEVEL = 10.0;
    public static final int LEVEL_NONE = 0;
    public static final int LEVEL_START = 1;
    public static final int LEVEL_WINDOW_BASE = 2;
    public static final float LEVEL_WINDOW_PER_LEVEL = 0.1f;

    // Attributes
    public static final int ATTRIBUTE_CREATION_MAX = 5;
    public static final int ATTRIBUTE_CREATION_POINTS = 9;
    public static final int ATTRIBUTE_POINTS_PER_LEVEL = 1;
    public static final int ATTRIBUTE_START = 1;

    // Power
    public static final String POWER_NEGATIVE_SIGN = "-";
    public static final double POWER_GROWTH_PER_LEVEL = 1.05;
    public static final double POWER_LOG10_GROWTH_PER_LEVEL = Math.log10(POWER_GROWTH_PER_LEVEL);
    public static final double POWER_LN_GROWTH_PER_LEVEL = Math.log(POWER_GROWTH_PER_LEVEL);
    public static final double POWER_LOG_BASE = 10.0;
    public static final int POWER_LEVEL_GAP_MAX = 1500;
    public static final String POWER_SCIENTIFIC_FORMAT = "%.2fe%d";
    public static final String POWER_SUFFIX_FORMAT = "%.1f%s";
    public static final int POWER_SUFFIX_GROUP_LOG10 = 3;
    public static final double POWER_SUFFIX_START_LOG10 = 4.0;
    public static final String[] POWER_SUFFIXES = { "", "K", "M", "B", "T" };

    // Proficiency
    public static final double PROFICIENCY_DECAY_GRACE_SECONDS = 172800.0;
    public static final double PROFICIENCY_DECAY_PER_DAY = 1.0;
    public static final double PROFICIENCY_DECAY_SOFTNESS = 40.0;
    public static final double PROFICIENCY_EFFORT_SQUARE_DIVISOR = 2.0;
    public static final float PROFICIENCY_DEFAULT_LEARN_RATE = 1f;
    public static final float PROFICIENCY_DEFAULT_MAX = 100f;
    public static final float PROFICIENCY_DEFAULT_MIN = -100f;
    public static final float PROFICIENCY_LEARN_SOFTNESS = 50f;
    public static final float PROFICIENCY_MEMORY_FLOOR = 0.25f;
    public static final float PROFICIENCY_RELEARN_BOOST = 3f;
    public static final float PROFICIENCY_RETENTION_MIN = 0.1f;
    public static final double PROFICIENCY_SECONDS_PER_DAY = 86400.0;
    public static final int PROFICIENCY_SETTLE_BEINGS_PER_FRAME = 4;

    // Skills
    public static final String ITEM_SKILL_NONE = "";
    public static final short SKILL_NONE = 0;
    public static final float SKILL_PRACTICE_PER_GUARD = 0.2f;
    public static final float SKILL_PRACTICE_PER_STRIKE = 0.2f;
    public static final float SKILL_PRACTICE_PER_THROW = 0.2f;
    public static final float SKILL_PRACTICE_PER_WORK = 0.1f;
    public static final float SKILL_TRADE_CARRY = 0.25f;
    public static final String SKILL_FORAGING = "foraging";
    public static final String SKILL_THROWN = "thrown";
    public static final String SKILL_UNARMED = "unarmed";

    // Conduct
    public static final float AFFINITY_MAX = 100f;
    public static final float AFFINITY_MORALITY_SWAY = 10f;
    public static final float AFFINITY_PER_WOUND = 20f;
    public static final String DEED_KILL = "kill";
    public static final String DEED_SKILL_ADVANCE = "skill_advance";
    public static final String DEED_ITEM_BOUGHT = "item_bought";
    public static final String DEED_ITEM_SOLD = "item_sold";
    public static final String DEED_CRAFTED_ITEM_SOLD = "crafted_item_sold";
    public static final String DEED_HAGGLED = "haggled";
    public static final String DEED_QUEST_COMPLETE = "quest_complete";
    public static final String DEED_FAVOR_EARNED = "favor_earned";
    public static final String DEED_CHARITY = "charity";
    public static final String DEED_LAW_BROKEN = "law_broken";
    public static final String DEED_THEFT = "theft";
    public static final String DEED_SLIPPED_BY = "slipped_by";
    public static final String DEED_BANISHED = "banished";
    public static final String DEED_VILLAGE_RAIDED = "village_raided";
    public static final String DEED_CONTRABAND_SOLD = "contraband_sold";
    public static final String DEED_SHOP_BOUGHT = "shop_bought";
    public static final String DEED_LAND_BOUGHT = "land_bought";
    public static final String DEED_TRADE_ADVANCE = "trade_advance";
    public static final String DEED_TRADE_PRACTICE = "trade_practice";
    public static final long IDENTITY_LINEAGE_SALT = 0x3956C25BF348B538L;
    public static final long IDENTITY_NAME_SALT = 0x3C6EF372FE94F82BL;
    public static final long IDENTITY_NONE = 0L;
    public static final long IDENTITY_SPAWN_SALT = 0xA54FF53A5F1D36F1L;
    public static final long IDENTITY_HOME_SALT = 0xC6E00BF33DA88FC2L;
    public static final long IDENTITY_LINE_SALT = 0x4CC5D4BECB3E42B6L;
    public static final long IDENTITY_MEMBER_SALT = 0xD5A79147930AA725L;
    public static final long IDENTITY_POSSESSION_SALT = 0x06CA6351E003826FL;
    public static final long IDENTITY_ROAM_SALT = 0x14292967_0A0E6E70L;
    public static final float KILL_MORALITY_SHARE = 0.05f;
    public static final float MORALITY_MAX = 1000f;

    // Professions
    public static final int PROFESSION_DEFAULT_DEED_COUNT = 1;

    // Gear Tiers
    public static final int TIER_COLOR_CHANNEL_COUNT = 3;
    public static final int TIER_DEFAULT_BONUS_COUNT = 0;
    public static final float TIER_DEFAULT_MULTIPLIER = 1f;
    public static final float TIER_DEFAULT_WEIGHT = 1f;
    public static final float TIER_LUCK_TILT = 1f;
    public static final short TIER_NONE = 0;
    public static final long TIER_ROLL_SALT = 0x6A09E667F3BCC908L;

    // Gear
    public static final float ARMOR_WEAR_PER_WOUND = 0.05f;
    public static final float CONDITION_FLOOR = 0.5f;
    public static final float CONDITION_NEW = 1f;
    public static final float CONDITION_WORN_OUT = 0f;
    public static final short[] GEAR_BONUS_IDS_NONE = new short[0];
    public static final float GEAR_BONUS_ROLL_MIN = 0.5f;
    public static final long GEAR_BONUS_SALT = 0xBB67AE8584CAA73BL;
    public static final long GEAR_BONUS_VALUE_SALT = 0x510E527FADE682D1L;
    public static final float[] GEAR_BONUS_VALUES_NONE = new float[0];
    public static final long GEAR_FORGE_SALT = 0x9B05688C2B3E6C1FL;
    public static final float TOOL_WEAR_PER_WORK = 0.0005f;
    public static final float WEAPON_WEAR_PER_STRIKE = 0.001f;

    // Vitality
    public static final float BLEED_FADE_PER_SECOND = 0.04f;
    public static final float BLEED_HEAL_SHARE = 1.5f;
    public static final float BLEED_PER_WOUND = 2.5f;
    public static final float REGENERATION_DELAY_SECONDS = 5f;
    public static final float VITALITY_FULL = 1f;

    // Progression Sound Branch
    public static final String SOUND_CUE_LEVEL_UP = "progression/LevelUp";
    public static final String SOUND_CUE_SKILL = "progression/Skill";
    public static final String SOUND_CUE_PROFESSION = "progression/Profession";

    // Thermal System
    public static final String UNIFORM_THERMAL = "u_thermal";
    public static final String UNIFORM_FROST_TEXTURE = "u_frostTexture";
    public static final String UNIFORM_FLAME_TEXTURE = "u_flameTexture";
    public static final String UNIFORM_THERMAL_FLAKE_TEXTURE = "u_snowflakeTexture";
    public static final String UNIFORM_SWEAT_TEXTURE = "u_sweatTexture";
    public static final String SPRITE_FROST = "thermal/Frost";
    public static final String SPRITE_FLAME_NOISE = "thermal/FlameNoise";
    public static final String SPRITE_SNOWFLAKE = "thermal/Snowflake";
    public static final String SPRITE_SWEAT_DROP = "thermal/SweatDrop";
    public static final float THERMAL_TIME_PERIOD = 1000f;
    public static final float THERMAL_VISIBLE_THRESHOLD = 0.005f;
    public static final float THERMAL_COLD_START = 0.3f;
    public static final float THERMAL_COLD_FULL = 1.1f;
    public static final float THERMAL_SWEAT_START = 0.15f;
    public static final float THERMAL_SWEAT_FULL = 0.8f;
    public static final float THERMAL_HEAT_START = 0.5f;
    public static final float THERMAL_HEAT_FULL = 1.1f;
    public static final float THERMAL_EASE_RATE = 1.5f;

    // Vitality System
    public static final String UNIFORM_VITALITY = "u_vitality";
    public static final String UNIFORM_VITALITY_GLOW_COLOR = "u_glowColor";
    public static final float VITALITY_BLEED_RATE = 3f;
    public static final float VITALITY_BREATH_DARKNESS_MAX = 0.6f;
    public static final float VITALITY_BREATH_DARKNESS_START = 0.35f;
    public static final float VITALITY_DARKNESS_EASE = 1.25f;
    public static final float VITALITY_DARKNESS_RATE = 4f;
    public static final float VITALITY_DARKNESS_START = 0.7f;
    public static final float VITALITY_GLOW_SECONDS = 2.2f;
    public static final float VITALITY_TIME_PERIOD = 1000f;
    public static final float VITALITY_VISIBLE_THRESHOLD = 0.005f;
    public static final String SOUND_CUE_HEARTBEAT = "vitality/Heartbeat";
}
