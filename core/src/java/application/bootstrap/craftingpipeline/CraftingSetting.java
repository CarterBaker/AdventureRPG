package application.bootstrap.craftingpipeline;

public class CraftingSetting {

    /*
     * Every constant the crafting pipeline owns: kinds of work, recipes, workshops, requirements and discovery.
     */

    // Work Type Builder
    public static final String WORK_TYPE_KEY_WORKS = "works";
    public static final String WORK_TYPE_KEY_NAME = "name";
    public static final String WORK_TYPE_KEY_TOOL = "tool";
    public static final String WORK_TYPE_KEY_STROKES = "strokes";
    public static final String WORK_TYPE_KEY_SECONDS = "seconds";
    public static final String WORK_TYPE_KEY_EFFECT = "effect";
    public static final String WORK_TYPE_KEY_DISPLAY_NAME = "display_name";
    public static final String WORK_TYPE_KEY_HINT = "hint";
    public static final String WORK_TYPE_KEY_SKILL = "skill";
    public static final String WORK_TYPE_KEY_BURNS = "burns";
    public static final String WORK_TYPE_KEY_DRAWS = "draws";
    public static final String WORK_TYPE_DRAWS_NONE = "";
    public static final String WORK_TYPE_KEY_HEATS = "heats";
    public static final String WORK_TYPE_KEY_HOT = "hot";
    public static final String WORK_TYPE_KEY_CUE = "cue";
    public static final String WORK_TYPE_KEY_FLAKES = "flakes";
    public static final String WORK_TYPE_KEY_SPEED = "speed";
    public static final String WORK_TYPE_KEY_COLOR = "color";
    public static final String WORK_TYPE_KEY_GLOW = "glow";
    public static final String WORK_TYPE_KEY_GRAVITY = "gravity";
    public static final String WORK_TYPE_KEY_LIFE = "life";
    public static final String WORK_TYPE_KEY_STATIONS = "stations";

    // Recipe Builder
    public static final String RECIPE_KEY_MAKES = "makes";
    public static final String RECIPE_KEY_STATION = "station";
    public static final String RECIPE_KEY_DISPLAY_NAME = "display_name";
    public static final String RECIPE_KEY_SECTION = "section";
    public static final String RECIPE_KEY_LIMIT = "limit";
    public static final String RECIPE_KEY_UNLOCKS = "unlocks";
    public static final String RECIPE_KEY_ITEM = "item";
    public static final String RECIPE_KEY_COUNT = "count";
    public static final String RECIPE_KEY_TRADE = "trade";
    public static final String RECIPE_KEY_MATERIALS = "materials";
    public static final String RECIPE_KEY_KILOGRAMS = "kilograms";
    public static final String RECIPE_KEY_ORE_OF = "ore_of";
    public static final String RECIPE_KEY_SHOWN = "shown";
    public static final String RECIPE_KEY_LABEL = "label";
    public static final String RECIPE_KEY_ITEMS = "items";
    public static final String RECIPE_KEY_STEPS = "steps";
    public static final String RECIPE_KEY_SHAPES = "shapes";
    public static final String RECIPE_KEY_WORK = "work";
    public static final String RECIPE_STATION_NONE = "";
    public static final short RECIPE_ORE_NONE = 0;
    public static final short RECIPE_TRADE_NONE = 0;

    // Recipes
    public static final String RECIPE_SECTION_NONE = "";

    // Workshop Manager
    public static final String WORK_TYPE_MENDING = "mending";
    public static final String WORK_TYPE_PARTING = "parting";
    public static final float WORK_CLEAN_HEAT = 0.35f;
    public static final long WORK_CLEAN_MILLIS_MIN = 250L;
    public static final long WORK_CLEAN_MILLIS_MAX = 2500L;
    public static final float WORK_CARE_ROUGH = 0.6f;
    public static final int TRADE_LEVELS_PER_PART_TIER = 5;

    // Station Branch
    public static final String FIRE_PARTICLE = "Oxygen";
    public static final float FIRE_OXYGEN_PASCALS = 14000f;
    public static final float DRAWN_AIR_PASCALS = 100f;
    public static final float WORKSHOP_REACH_METERS = 8f;

    // Material Branch
    public static final float ORE_SHARE_MIN = 0.15f;
    public static final float MATERIAL_EPSILON = 0.001f;

    // Work Branch
    public static final String SOUND_CUE_FINISHED = "crafting/Finished";
    public static final String DEED_ITEM_CRAFTED = "item_crafted";
    public static final float MEND_SHARE = 0.5f;
    public static final float PART_SHARE = 0.5f;
    public static final float WORK_PRACTICE_PER_STROKE = 0.1f;
    public static final float CRAFT_BIAS_BASE = -0.6f;
    public static final float CRAFT_BIAS_PER_TRADE_LEVEL = 0.012f;
    public static final float CRAFT_BIAS_CARE = 0.4f;
    public static final long CRAFT_SALT = 0x6A09E667F3BCC909L;

    // Tend Branch
    public static final float WORKSHOP_SURVEY_SECONDS = 0.25f;
    public static final float WORKSHOP_STROKE_SECONDS = 0.45f;
    public static final float WORKSHOP_KINDLE_SECONDS = 1.5f;
    public static final float WORK_CARE_AUTOMATIC = 0.5f;

    // Work Instance
    public static final long WORK_TIME_NONE = Long.MIN_VALUE;
    public static final float WORK_COOLING_SECONDS = 60f;

    // Station Render System
    public static final String HEATED_ITEM_MATERIAL = "items/HeatedItemMaterial";
    public static final String UNIFORM_HEAT = "u_heat";

    // Note Branch
    public static final String NOTE_SENTENCE = ". ";
    public static final String NOTE_EMPTY = "Lay materials on it, or open it to choose what to make";
    public static final String NOTE_LAID = "Open it to choose what to make";
    public static final String NOTE_NEEDS = " needs ";
    public static final String NOTE_NEEDS_STATION = " needs a free ";
    public static final String NOTE_AND = " and ";
    public static final String NOTE_FORMAT_KILOGRAMS = "%.1f kg ";
    public static final char NOTE_SPACE = ' ';
    public static final String NOTE_SEPARATOR = ", ";
    public static final String NOTE_SECONDS = " s left";
    public static final String NOTE_NEARBY = " within reach";
    public static final String NOTE_OPEN = " (";
    public static final String NOTE_OF = " of ";
    public static final char NOTE_CLOSE = ')';
    public static final String NOTE_NO_FIRE = "There is no air here for a fire";
    public static final String NOTE_NONE_DRAWN = "The air here holds none of it";

    // Build Instance
    public static final int BUILD_STROKES_PER_COURSE = 3;

    // Build Material Loader
    public static final String BUILD_MATERIAL_PATH = "buildmaterials";

    // Build Material Builder
    public static final String BUILD_MATERIAL_KEY_SHOWN = "shown";
    public static final String BUILD_MATERIAL_KEY_FASTENING = "fastening";
    public static final String BUILD_MATERIAL_KEY_LABEL = "label";
    public static final String BUILD_MATERIAL_KEY_ORDERED = "ordered";
    public static final String BUILD_MATERIAL_KEY_MATERIAL = "material";
    public static final String BUILD_MATERIAL_FASTENING_NONE = "";
    public static final String BUILD_MATERIAL_KEY_SHARE = "share";
    public static final String BUILD_MATERIAL_KEY_COMMON = "common";
    public static final String BUILD_MATERIAL_KEY_BLOCK_KILOGRAMS = "kilograms_per_block";
    public static final String BUILD_MATERIAL_KEY_COMMON_BLOCK = "common_block";
    public static final String BUILD_MATERIAL_KEY_ITEMS = "items";
    public static final String BUILD_MATERIAL_KEY_BLOCKS = "blocks";
    public static final String BUILD_MATERIAL_TEXTURE_ANY = "";
    public static final float BUILD_MATERIAL_DENSITY_DEFAULT = 0.15f;
    public static final int BUILD_MATERIAL_COLOR_DEFAULT = 0x8A8A8AFF;
    public static final String BUILD_MATERIAL_KEY_SURFACES = "surfaces";
    public static final String BUILD_MATERIAL_KEY_TEXTURE = "texture";
    public static final String BUILD_MATERIAL_KEY_TONNES = "tonnes";
    public static final String BUILD_MATERIAL_KEY_COLOR = "color";

    // Build Work Branch
    public static final String BUILD_WORK_TYPE = "building";
    public static final int BUILD_DROP_SPREAD = 12;

    // Build Order Branch
    public static final float BUILD_ORDER_LEAST_KILOGRAMS = 0.01f;
    public static final float BUILD_ORDER_MARK_UP = 1.35f;
    public static final float BUILD_ORDER_HAULAGE = 0.4f;
    public static final double BUILD_ORDER_DAYS = 0.25;

    // Build Manager
    public static final String BUILD_TEXT_FINISHED = "Finished and ready to launch";
    public static final String BUILD_FORMAT_READY = "%s: hammer the next piece on";
    public static final String BUILD_FORMAT_LACKING = "%s: needs %.2f kg of %s, %.2f at hand";
    public static final String BUILD_FORMAT_COST = "%.2f kg ";

    // Requirements
    public static final String REQUIREMENT_FORMAT_DEED = "%s  x%d";
    public static final String REQUIREMENT_FORMAT_DISCOVERED = "Discovered %s";
    public static final String REQUIREMENT_FORMAT_DISCOVERED_COUNT = "Discovered %s  x%d";
    public static final String REQUIREMENT_FORMAT_LEVEL = "Level %d";
    public static final String REQUIREMENT_FORMAT_MORALITY_MAX = "Morality %d or less";
    public static final String REQUIREMENT_FORMAT_MORALITY_MIN = "Morality %d or more";
    public static final String REQUIREMENT_FORMAT_MORALITY_RANGE = "Morality %d to %d";
    public static final String REQUIREMENT_FORMAT_PROFESSION = "Unlocked %s";
    public static final String REQUIREMENT_FORMAT_PROFICIENCY = "%s %d";
    public static final String REQUIREMENT_SEPARATOR = ", ";
    public static final String REQUIREMENT_TEXT_PAPER = "Learned from its paper";
    public static final String REQUIREMENT_TEXT_GRANTED = "Granted in the world";
    public static final String REQUIREMENT_TEXT_OR = " or ";
    public static final float NPC_TRADE_GROWTH_PER_LEVEL = 0.05f;

    // Discovery
    public static final int DISCOVERY_DEFAULT_COUNT = 1;
    public static final String DISCOVERY_PREFIX_CONSTRUCT = "construct/";
    public static final String DISCOVERY_PREFIX_LAYOUT = "layout/";
    public static final String DISCOVERY_PREFIX_RECIPE = "recipe/";
    public static final char DISCOVERY_SEPARATOR = '/';

    // Draft Session Instance
    public static final char DRAFTING_NAME_WORD_JOINER = '-';
    public static final char DRAFTING_NAME_WORD_SEPARATOR = ' ';
    public static final String DRAFTING_STATUS_REDONE = "Redone";
    public static final String DRAFTING_STATUS_UNDONE = "Undone";
    public static final int DRAFTING_UNDO_DEPTH = 64;
    public static final String DRAFTING_STATUS_NONE = "";
    public static final String DRAFTING_PROBLEM_NONE = "";
    public static final String DRAFTING_NAME_NONE = "";
}
