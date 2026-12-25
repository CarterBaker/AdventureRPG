package application.bootstrap.savepipeline;

public class SaveSetting {

    /*
     * Every constant the save pipeline owns: chunk edits and world memory.
     */

    // Save Manager
    public static final float WORLD_MEMORY_REGARD_FORGOTTEN = 1f;
    public static final float WORLD_MEMORY_REGARD_HALF_LIFE_YEARS = 0.5f;
    public static final float WORLD_MEMORY_REGARD_KNOWN_SCALE = 6f;
    public static final float WORLD_MEMORY_NAME_KEPT_YEARS = 2f;

    // Universe Save Branch
    public static final long EPOCH_NONE = Long.MIN_VALUE;
    public static final String UNIVERSE_SAVE_KEY_EPOCH = "epoch";

    // World Memory Instance
    public static final double WORLD_MEMORY_NEVER_FALLEN = Double.POSITIVE_INFINITY;
    public static final double WORLD_MEMORY_NEVER_TAKEN = Double.POSITIVE_INFINITY;

    // Chunk Edit Branch
    public static final int CHUNK_EDIT_REGION_CHUNKS = 16;
    public static final String CHUNK_EDIT_REGION_SEPARATOR = "_";
    public static final String CHUNK_EDIT_KEY_BLOCKS = "blocks";
    public static final String CHUNK_EDIT_KEY_COVERINGS = "coverings";
    public static final String CHUNK_EDIT_KEY_CHUNKS = "chunks";
    public static final String CHUNK_EDIT_KEY_X = "x";
    public static final String CHUNK_EDIT_KEY_Z = "z";
    public static final String CHUNK_EDIT_KEY_CELLS = "cells";
    public static final String CHUNK_EDIT_KEY_MASKS = "masks";
    public static final String CHUNK_EDIT_KEY_ORIENTATIONS = "orientations";
    public static final String CHUNK_EDIT_KEY_LEVELS = "levels";
    public static final String CHUNK_EDIT_KEY_HOURS = "hours";
    public static final int CHUNK_EDIT_HOURS_PER_DAY = 24;

    // Item Arpg Branch
    public static final String ITEM_ARPG_KEY_ITEM = "item";
    public static final String ITEM_ARPG_KEY_COUNT = "count";
    public static final String ITEM_ARPG_KEY_CONTENTS = "contents";
    public static final String ITEM_ARPG_KEY_LOOK = "look";
    public static final String ITEM_ARPG_KEY_LEVEL = "level";
    public static final String ITEM_ARPG_KEY_TIER = "tier";
    public static final String ITEM_ARPG_KEY_CONDITION = "condition";
    public static final String ITEM_ARPG_KEY_BONUSES = "bonuses";
    public static final String ITEM_ARPG_KEY_X = "x";
    public static final String ITEM_ARPG_KEY_Y = "y";
    public static final String ITEM_ARPG_KEY_Z = "z";
    public static final String ITEM_ARPG_KEY_ROTATION = "rotation";

    // Progression Arpg Branch
    public static final String PROGRESSION_ARPG_KEY_LEVEL = "level";
    public static final String PROGRESSION_ARPG_KEY_PROGRESS = "progress";
    public static final String PROGRESSION_ARPG_KEY_UNSPENT_POINTS = "unspent_points";
    public static final String PROGRESSION_ARPG_KEY_MORALITY = "morality";
    public static final String PROGRESSION_ARPG_KEY_PROFESSION = "profession";
    public static final String PROGRESSION_ARPG_KEY_PROFESSIONS = "professions";
    public static final String PROGRESSION_ARPG_KEY_ATTRIBUTES = "attributes";
    public static final String PROGRESSION_ARPG_KEY_TRADES = "trades";
    public static final String PROGRESSION_ARPG_KEY_SKILLS = "skills";
    public static final String PROGRESSION_ARPG_KEY_DEEDS = "deeds";
    public static final String PROGRESSION_ARPG_KEY_VALUE = "value";
    public static final String PROGRESSION_ARPG_KEY_PEAK = "peak";
    public static final String PROGRESSION_ARPG_KEY_USED = "used";
    public static final String PROGRESSION_ARPG_KEY_SETTLED = "settled";

    // Player Restore Branch
    public static final String PLAYER_SAVE_KEY_LOCATION = "location";
    public static final String PLAYER_SAVE_KEY_CHARACTER = "character";
    public static final String PLAYER_SAVE_KEY_PROGRESSION = "progression";
    public static final String PLAYER_SAVE_KEY_CHUNK = "chunk";
    public static final String PLAYER_SAVE_KEY_X = "x";
    public static final String PLAYER_SAVE_KEY_Z = "z";
    public static final String PLAYER_SAVE_KEY_POSITION = "position";
    public static final String PLAYER_SAVE_KEY_DISCOVERIES = "discoveries";
    public static final String PLAYER_SAVE_KEY_AWAY = "away";
    public static final String PLAYER_SAVE_KEY_SEEN_DAY = "seen_day";
    public static final String PLAYER_SAVE_KEY_BEGAN_DAY = "began_day";
    public static final String PLAYER_SAVE_KEY_DAYS_LIVED = "days_lived";
    public static final String PLAYER_SAVE_KEY_STAGES = "stages";
    public static final String PLAYER_SAVE_KEY_SET_DOWN = "set_down";
    public static final String PLAYER_SAVE_KEY_ITEMS = "items";
    public static final String PLAYER_SAVE_KEY_GENDER = "gender";
    public static final String PLAYER_SAVE_KEY_SIZE = "size";
    public static final String PLAYER_SAVE_KEY_WEIGHT = "weight";
    public static final String PLAYER_SAVE_KEY_APPEARANCE = "appearance";
    public static final String PLAYER_SAVE_KEY_HEAD_PROPORTION = "head_proportion";
    public static final String PLAYER_SAVE_KEY_COLORS = "colors";
    public static final String PLAYER_SAVE_KEY_DETAILS = "details";
    public static final String PLAYER_SAVE_KEY_SHAPES = "shapes";
    public static final String PLAYER_SAVE_KEY_R = "r";
    public static final String PLAYER_SAVE_KEY_G = "g";
    public static final String PLAYER_SAVE_KEY_B = "b";
    public static final String PLAYER_SAVE_KEY_FEATURES = "features";
    public static final String PLAYER_SAVE_KEY_OVERLAY_STYLES = "overlay_styles";
    public static final String PLAYER_SAVE_KEY_FEATURE_VARIANTS = "feature_variants";
    public static final String PLAYER_SAVE_KEY_INVENTORY = "inventory";
    public static final String PLAYER_SAVE_KEY_EQUIPMENT = "equipment";
    public static final String PLAYER_SAVE_KEY_HIDDEN = "hidden";
    public static final String PLAYER_SAVE_KEY_WORLD = "world";
    public static final String PLAYER_SAVE_KEY_RACE = "race";
    public static final String PLAYER_SAVE_KEY_Y = "y";

    // World Memory Branch
    public static final String WORLD_MEMORY_KEY_BEINGS = "beings";
    public static final String WORLD_MEMORY_KEY_FALLEN = "fallen";
    public static final String WORLD_MEMORY_KEY_TAKEN = "taken";
    public static final String WORLD_MEMORY_KEY_MATERIALS = "materials";
    public static final String WORLD_MEMORY_KEY_IDENTITY = "identity";
    public static final String WORLD_MEMORY_KEY_DAY = "day";
    public static final String WORLD_MEMORY_KEY_REGARDS = "regards";
    public static final String WORLD_MEMORY_KEY_CALLED = "called";
    public static final String WORLD_MEMORY_KEY_OF = "of";
    public static final String WORLD_MEMORY_KEY_REGARD = "regard";
    public static final String WORLD_MEMORY_KEY_NAME = "name";
    public static final String WORLD_MEMORY_KEY_REPLACED = "replaced";
    public static final String WORLD_MEMORY_KEY_SETTLEMENT = "settlement";
}
