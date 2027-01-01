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
    public static final float WORLD_MEMORY_GIVEN_KEPT_YEARS = 20f;

    // Stale Save Branch
    public static final String STALE_SAVE_TITLE = "Old saves";
    public static final String STALE_SAVE_QUESTION =
            "The saves on this computer were made by another version of the game or in another universe, and this one"
                    + " cannot load them.\n\nDelete them and carry on? Every character, every change made to the world"
                    + " and everything drawn by players (ships, buildings and designs) goes with them.\n\nNo closes and"
                    + " leaves the saves as they are.";

    // Universe Save Branch
    public static final long EPOCH_NONE = Long.MIN_VALUE;
    public static final int SAVE_FORMAT = 5;
    public static final String UNIVERSE_SAVE_KEY_FORMAT = "format";
    public static final String UNIVERSE_SAVE_KEY_EPOCH = "epoch";
    public static final String UNIVERSE_SAVE_KEY_UNIVERSE = "universe";
    public static final String UNIVERSE_SAVE_KEY_WORLD_SEED = "world_seed";
    public static final String UNIVERSE_SAVE_KEY_PERSONALITY_SEED = "personality_seed";
    public static final String UNIVERSE_SAVE_KEY_BLOODLINE_SEED = "bloodline_seed";

    // World Memory Instance
    public static final double WORLD_MEMORY_NEVER_FALLEN = Double.POSITIVE_INFINITY;
    public static final double WORLD_MEMORY_NEVER_TAKEN = Double.POSITIVE_INFINITY;
    public static final double WORLD_MEMORY_NEVER_GIVEN = Double.NEGATIVE_INFINITY;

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
    public static final String ITEM_ARPG_KEY_OWNER = "owner";
    public static final String ITEM_ARPG_KEY_STOLEN = "stolen";
    public static final String ITEM_ARPG_KEY_CRAFTED = "crafted";
    public static final String ITEM_ARPG_KEY_CONTENTS = "contents";
    public static final String ITEM_ARPG_KEY_WORK = "work";
    public static final String ITEM_ARPG_KEY_JOURNAL = "journal";
    public static final String WORK_ARPG_KEY_RECIPE = "recipe";
    public static final String WORK_ARPG_KEY_KIND = "kind";
    public static final String WORK_ARPG_KEY_BATCHES = "batches";
    public static final String WORK_ARPG_KEY_AUTOMATIC = "automatic";
    public static final String WORK_ARPG_KEY_PIECE = "piece";
    public static final String WORK_ARPG_KEY_STEP = "step";
    public static final String WORK_ARPG_KEY_STROKES = "strokes";
    public static final String WORK_ARPG_KEY_HEATING_STROKES = "heating_strokes";
    public static final String WORK_ARPG_KEY_CARE = "care";
    public static final String WORK_ARPG_KEY_REHEATING = "reheating";
    public static final String WORK_ARPG_KEY_STARTED = "started";
    public static final String WORK_ARPG_KEY_HEATED = "heated";
    public static final String WORK_ARPG_KEY_SPENT = "spent";
    public static final String WORK_RECIPE_NONE = "";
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
    public static final String PROGRESSION_ARPG_KEY_GRANTED = "granted";
    public static final String PROGRESSION_ARPG_KEY_HONORS = "honors";
    public static final String PROGRESSION_ARPG_KEY_ATTRIBUTES = "attributes";
    public static final String PROGRESSION_ARPG_KEY_TRADES = "trades";
    public static final String PROGRESSION_ARPG_KEY_SKILLS = "skills";
    public static final String PROGRESSION_ARPG_KEY_DEEDS = "deeds";
    public static final String PROGRESSION_ARPG_KEY_VALUE = "value";
    public static final String PROGRESSION_ARPG_KEY_PEAK = "peak";
    public static final String PROGRESSION_ARPG_KEY_USED = "used";
    public static final String PROGRESSION_ARPG_KEY_SETTLED = "settled";

    // Notebook Arpg Branch
    public static final String NOTEBOOK_ARPG_KEY_NEED = "need";
    public static final String NOTEBOOK_ARPG_KEY_KEY = "key";
    public static final String NOTEBOOK_ARPG_KEY_WORLD = "world";
    public static final String NOTEBOOK_ARPG_KEY_STATE = "state";
    public static final String NOTEBOOK_ARPG_KEY_ASKER = "asker";
    public static final String NOTEBOOK_ARPG_KEY_SUBJECT = "subject";
    public static final String NOTEBOOK_ARPG_KEY_CALLED = "called";
    public static final String NOTEBOOK_ARPG_KEY_ITEM = "item";
    public static final String NOTEBOOK_ARPG_KEY_FURNISHING = "furnishing";
    public static final String NOTEBOOK_ARPG_KEY_PAY = "pay";
    public static final String NOTEBOOK_ARPG_KEY_SAID = "said";
    public static final String NOTEBOOK_ARPG_KEY_SAID_DAY = "said_day";
    public static final String NOTEBOOK_ARPG_KEY_DUE_DAY = "due_day";
    public static final String NOTEBOOK_ARPG_KEY_JOURNAL = "journal";
    public static final String NOTEBOOK_ARPG_KEY_IDENTITY = "identity";
    public static final String NOTEBOOK_ARPG_KEY_HOME = "home";
    public static final String NOTEBOOK_ARPG_KEY_NAME = "name";
    public static final String NOTEBOOK_ARPG_KEY_TITLE = "title";
    public static final String NOTEBOOK_ARPG_KEY_X = "x";
    public static final String NOTEBOOK_ARPG_KEY_Z = "z";

    // Bookmark Arpg Branch
    public static final String BOOKMARK_ARPG_KEY_BOOK = "book";
    public static final String BOOKMARK_ARPG_KEY_SECTION = "section";
    public static final String BOOKMARK_ARPG_KEY_CHARACTER = "character";

    // Player Restore Branch
    public static final String PLAYER_SAVE_KEY_LOCATION = "location";
    public static final String PLAYER_SAVE_KEY_CHARACTER = "character";
    public static final String PLAYER_SAVE_KEY_PROGRESSION = "progression";
    public static final String PLAYER_SAVE_KEY_CHUNK = "chunk";
    public static final String PLAYER_SAVE_KEY_X = "x";
    public static final String PLAYER_SAVE_KEY_Z = "z";
    public static final String PLAYER_SAVE_KEY_POSITION = "position";
    public static final String PLAYER_SAVE_KEY_DISCOVERIES = "discoveries";
    public static final String PLAYER_SAVE_KEY_SERVINGS = "servings";
    public static final String PLAYER_SAVE_KEY_SERVED = "served";
    public static final String PLAYER_SAVE_KEY_AGE = "age";
    public static final String PLAYER_SAVE_KEY_NOTEBOOK = "notebook";
    public static final String PLAYER_SAVE_KEY_BOOKMARKS = "bookmarks";
    public static final String PLAYER_SAVE_KEY_KNOWN_NAMES = "known_names";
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
    public static final String WORLD_MEMORY_KEY_GIVEN = "given";
    public static final String WORLD_MEMORY_KEY_MATERIALS = "materials";
    public static final String WORLD_MEMORY_KEY_REMAINS = "remains";
    public static final String WORLD_MEMORY_KEY_VEHICLES = "vehicles";
    public static final String WORLD_MEMORY_KEY_CRIMES = "crimes";
    public static final String WORLD_MEMORY_KEY_CRIME = "crime";
    public static final String WORLD_MEMORY_KEY_X = "x";
    public static final String WORLD_MEMORY_KEY_Z = "z";
    public static final String WORLD_MEMORY_KEY_WORTH = "worth";
    public static final String WORLD_MEMORY_KEY_CERTAIN = "certain";
    public static final String WORLD_MEMORY_KEY_BANISHED = "banished";
    public static final String WORLD_MEMORY_KEY_OUTFIT = "outfit";
    public static final String WORLD_MEMORY_KEY_ENCOUNTERS = "encounters";
    public static final String WORLD_MEMORY_KEY_RENOWNS = "renowns";
    public static final String WORLD_MEMORY_KEY_BOUNTIES = "bounties";
    public static final String WORLD_MEMORY_KEY_HOLDINGS = "holdings";
    public static final String WORLD_MEMORY_KEY_LAND = "land";
    public static final String WORLD_MEMORY_KEY_REACH = "reach";
    public static final String WORLD_MEMORY_KEY_PRICE = "price";
    public static final String WORLD_MEMORY_KEY_IDENTITY = "identity";
    public static final String WORLD_MEMORY_KEY_DAY = "day";
    public static final String WORLD_MEMORY_KEY_REGARDS = "regards";
    public static final String WORLD_MEMORY_KEY_CALLED = "called";
    public static final String WORLD_MEMORY_KEY_OF = "of";
    public static final String WORLD_MEMORY_KEY_REGARD = "regard";
    public static final String WORLD_MEMORY_KEY_NAME = "name";
    public static final String WORLD_MEMORY_KEY_REPLACED = "replaced";
    public static final String WORLD_MEMORY_KEY_TILLS = "tills";
    public static final String WORLD_MEMORY_KEY_CHANGE = "change";
    public static final String WORLD_MEMORY_KEY_UNTIL = "until";
    public static final String WORLD_MEMORY_KEY_SETTLEMENT = "settlement";

    // Encounter Arpg Branch
    public static final String ENCOUNTER_RECORD_KEY_ENCOUNTER = "encounter";
    public static final String ENCOUNTER_RECORD_KEY_BEING = "being";
    public static final String ENCOUNTER_RECORD_KEY_PLAYER = "player";
    public static final String ENCOUNTER_RECORD_KEY_DAY = "day";
    public static final String ENCOUNTER_RECORD_KEY_ANSWER = "answer";

    // Repute Arpg Branch
    public static final String REPUTE_KEY_PLAYER = "player";
    public static final String REPUTE_KEY_X = "x";
    public static final String REPUTE_KEY_Z = "z";
    public static final String REPUTE_KEY_DAY = "day";
    public static final String REPUTE_KEY_RENOWN = "renown";
    public static final String REPUTE_KEY_OUTLAW = "outlaw";
    public static final String REPUTE_KEY_SILVER = "silver";

    // Remains Arpg Branch
    public static final String REMAINS_BOX_NONE = "";
    public static final String REMAINS_KEY_CHUNK_X = "chunk_x";
    public static final String REMAINS_KEY_CHUNK_Z = "chunk_z";
    public static final String REMAINS_KEY_CLEAR_DAY = "clear_day";
    public static final String REMAINS_KEY_IDENTITY = "identity";
    public static final String REMAINS_KEY_KILLER = "killer";
    public static final String REMAINS_KEY_LAWFUL = "lawful";
    public static final String REMAINS_KEY_DIVISIBLE = "divisible";
    public static final String REMAINS_KEY_DAY = "day";
    public static final String REMAINS_KEY_LEVEL = "level";
    public static final String REMAINS_KEY_HEALTH = "health";
    public static final String REMAINS_KEY_FOUND = "found";
    public static final String REMAINS_KEY_TEMPLATE = "template";
    public static final String REMAINS_KEY_LOOK = "look";
    public static final String REMAINS_KEY_VESSEL = "vessel";
    public static final String REMAINS_KEY_WORN = "worn";
    public static final String REMAINS_KEY_PARTS = "parts";
    public static final String REMAINS_KEY_NAME = "name";
    public static final String REMAINS_KEY_WOUND = "wound";
    public static final String REMAINS_KEY_X = "x";
    public static final String REMAINS_KEY_Y = "y";
    public static final String REMAINS_KEY_Z = "z";
    public static final String REMAINS_KEY_TURN_W = "turn_w";
    public static final String REMAINS_KEY_TURN_X = "turn_x";
    public static final String REMAINS_KEY_TURN_Y = "turn_y";
    public static final String REMAINS_KEY_TURN_Z = "turn_z";

    // Placement Save Branch
    public static final String PLACEMENT_KEY_BUILD = "build";

    // Build Arpg Branch
    public static final String BUILD_KEY_FITTED = "fitted";
    public static final String BUILD_KEY_STORED = "stored";
    public static final String BUILD_KEY_ORDERED = "ordered";
    public static final String BUILD_KEY_DELIVERY_DAY = "delivery_day";
    public static final String BUILD_KEY_ITEM = "item";
    public static final String BUILD_KEY_COUNT = "count";

    // Vehicle Arpg Branch
    public static final String VEHICLE_KEY_NAME = "name";
    public static final String VEHICLE_KEY_DRAWING = "drawing";
    public static final String VEHICLE_KEY_CHUNK_X = "chunk_x";
    public static final String VEHICLE_KEY_CHUNK_Z = "chunk_z";
    public static final String VEHICLE_KEY_X = "x";
    public static final String VEHICLE_KEY_Y = "y";
    public static final String VEHICLE_KEY_Z = "z";
    public static final String VEHICLE_KEY_TURN_W = "turn_w";
    public static final String VEHICLE_KEY_TURN_X = "turn_x";
    public static final String VEHICLE_KEY_TURN_Y = "turn_y";
    public static final String VEHICLE_KEY_TURN_Z = "turn_z";
    public static final String VEHICLE_KEY_CARGO = "cargo";
    public static final String VEHICLE_KEY_ITEM = "item";
    public static final String VEHICLE_KEY_ORIENTATION = "orientation";
    public static final String VEHICLE_KEY_OPEN = "open";
    public static final String VEHICLE_KEY_YARD = "yard";
    public static final String VEHICLE_KEY_POSTS = "posts";
    public static final String VEHICLE_KEY_STORE = "store";
    public static final String VEHICLE_KEY_ANCHORED = "anchored";
    public static final String VEHICLE_KEY_SAILS = "sails";
    public static final String VEHICLE_KEY_DOORS = "doors";
    public static final String VEHICLE_KEY_FLOOD = "flood";
    public static final String VEHICLE_KEY_THROTTLE = "throttle";
    public static final String VEHICLE_KEY_INFLATION = "inflation";
    public static final String VEHICLE_KEY_LANDED = "landed";
    public static final String VEHICLE_KEY_GEAR_DOWN = "gear_down";
    public static final String VEHICLE_KEY_GEAR_OPENING = "gear_opening";
    public static final String VEHICLE_KEY_SHIELD_UP = "shield_up";
    public static final String VEHICLE_KEY_SHIELD_CHARGE = "shield_charge";
    public static final String VEHICLE_KEY_DAMAGE = "damage";
}
