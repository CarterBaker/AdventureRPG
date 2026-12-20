package editor.bootstrap.infopipeline;

public class InfoSetting {

    /*
     * Every constant the info pipeline owns: schemas, drafts, deletes, the hierarchy, values, references and problems.
     */

    // Info Manager
    public static final String INFO_REFUSAL_NONE = "";
    public static final String HIERARCHY_FOLDER_KEY_PREFIX = "folder:";
    public static final String HIERARCHY_FILE_KEY_PREFIX = "file:";
    public static final String HIERARCHY_ENTRY_KEY_PREFIX = "entry:";
    public static final String HIERARCHY_KEY_SEPARATOR = "|";
    public static final String INFO_MESSAGE_CREATED = "Created ";
    public static final String INFO_FOLDER_SEPARATOR = "/";
    public static final String INFO_MESSAGE_DELETED = "Deleted ";
    public static final String INFO_MESSAGE_NOTHING_TO_SAVE = "Nothing to save";
    public static final String INFO_MESSAGE_SAVED = "Saved ";
    public static final String INFO_MESSAGE_SAVED_ALL = "Saved every changed file";
    public static final String INFO_MESSAGE_SAVED_OF = " of ";
    public static final String INFO_MESSAGE_SAVED_SUFFIX = " changed files  |  ";
    public static final String INFO_MESSAGE_REVERTED = "Reverted ";
    public static final String INFO_MESSAGE_DUPLICATED = "Duplicated ";
    public static final String INFO_MESSAGE_FIXED_LENGTH = "This list has a fixed length";
    public static final String INFO_MESSAGE_REQUIRED = "Required fields cannot be removed";
    public static final String INFO_PATH_SEPARATOR = "|";
    public static final String INFO_ISSUE_SEPARATOR = ": ";
    public static final String INFO_ISSUE_PATH_SEPARATOR = ".";
    public static final String INFO_TITLE_SEPARATOR = "  >  ";
    public static final String INFO_DIRTY_MARKER = "*";
    public static final String INFO_STATUS_FOLDER_SELECTED = "New creates its file inside this folder.";
    public static final String INFO_STATUS_NO_SELECTION = "Select an entry in the Hierarchy, or pick a tab and New.";
    public static final String INFO_STATUS_PROBLEM = " problem  |  ";
    public static final String INFO_STATUS_PROBLEMS = " problems  |  ";
    public static final String INFO_STATUS_IGNORED = " key the game ignores  |  ";
    public static final String INFO_STATUS_IGNORED_PLURAL = " keys the game ignores  |  ";
    public static final String INFO_STATUS_FILE_SELECTED = "Select an entry in this file, or press New to add one.";

    // Info Edit Branch
    public static final double INFO_FLOAT_STEP = 0.01;
    public static final double INFO_FLOAT_SCALE = 1000.0;

    // Info Row Branch
    public static final String INFO_VALUE_NONE = "(none)";
    public static final String INFO_INDEX_OPEN = "[";
    public static final String INFO_INDEX_CLOSE = "]";
    public static final String[] INFO_SUMMARY_FIELDS = { "name", "block", "clip", "time" };
    public static final String INFO_SUMMARY_SEPARATOR = "  ";
    public static final String INFO_GROUP_ARRAY_OPEN = "  [";
    public static final String INFO_GROUP_ARRAY_CLOSE = "]";
    public static final String INFO_GROUP_MAP_OPEN = "  {";
    public static final String INFO_GROUP_MAP_CLOSE = "}";
    public static final String INFO_GROUP_OBJECT_SUFFIX = "  { }";
    public static final int INFO_VALUE_PREVIEW_LENGTH = 48;
    public static final String INFO_VALUE_ELLIPSIS = "...";

    // Info Reference Branch
    public static final String INFO_REFERENCE_SEPARATOR = "/";
    public static final String INFO_VALUE_KEY_STRING = "s:";
    public static final String INFO_VALUE_KEY_OTHER = "v:";
    public static final String INFO_TILE_ALIAS_SEPARATOR = "_";

    // Info Validation Branch
    public static final String INFO_PROBLEM_UNKNOWN_KEY = "Ignored by the game; kept as it is: ";
    public static final String INFO_PROBLEM_NO_ENTRIES = "Holds no list of entries under ";
    public static final String INFO_PROBLEM_ENTRY_NOT_OBJECT = "Holds a value that is not an entry at index ";
    public static final String INFO_PROBLEM_ENTRY_UNNAMED = "Holds an entry without a name at index ";
    public static final String INFO_PROBLEM_NAME_IN_FILE = "Another entry in this file has this name";
    public static final String INFO_PROBLEM_NAME_IN_SCHEMA = "Another entry has this name in ";
    public static final String INFO_PROBLEM_REQUIRED_NAME = "The game cannot start without an entry named ";
    public static final String INFO_PROBLEM_UNIQUE = "Another entry already uses this value";
    public static final String INFO_PROBLEM_TYPE = "Must be of type ";
    public static final String INFO_PROBLEM_CONFLICT = "Cannot be set together with ";
    public static final String INFO_PROBLEM_MISSING = "Required: the game cannot load this entry without it";
    public static final String INFO_PROBLEM_UNKNOWN_FIELD = "Ignored by the game; kept as it is";
    public static final String INFO_PROBLEM_MIN_COUNT_PREFIX = "Must hold at least ";
    public static final String INFO_PROBLEM_LENGTH_SUFFIX = " values";
    public static final String INFO_PROBLEM_MAX_COUNT_PREFIX = "Must hold at most ";
    public static final String INFO_PROBLEM_LENGTH_PREFIX = "Must hold exactly ";
    public static final String INFO_PROBLEM_RECORD_PREFIX = "Must hold whole records of ";
    public static final String INFO_PROBLEM_RECORD_SLOTS = " values: ";
    public static final String INFO_PROBLEM_LIST_SEPARATOR = ", ";
    public static final String INFO_PROBLEM_SLOT_SEPARATOR = ": ";
    public static final String INFO_PROBLEM_SPAN = "Runs past ";
    public static final String INFO_PROBLEM_ASCENDING_FIRST = "The first must be ";
    public static final String INFO_PROBLEM_ASCENDING = "Must be above the one before";
    public static final String INFO_PROBLEM_DISTINCT = "Repeats a value an earlier element already holds";
    public static final String INFO_PROBLEM_WHOLE_NUMBER = "Must be a whole number";
    public static final String INFO_PROBLEM_ONE_OF = "Must be one of: ";
    public static final String INFO_PROBLEM_INDEX_PREFIX = "Must index this entry's ";
    public static final String INFO_PROBLEM_INDEX_COUNT = ", which hold ";
    public static final String INFO_PROBLEM_BELOW_FIELD = "Must not be below ";
    public static final String INFO_PROBLEM_ENUM = "Must be one of: ";
    public static final String INFO_PROBLEM_LOOP = "Reaches itself: ";
    public static final String INFO_PROBLEM_LOOP_SEPARATOR = " > ";
    public static final String INFO_PROBLEM_NAMES_NOTHING = "Names nothing: choose one of ";
    public static final String INFO_PROBLEM_QUOTE = "'";
    public static final String INFO_PROBLEM_NOT_IN = "' is not in ";
    public static final String INFO_PROBLEM_NO_FILE = "' is not a file in ";
    public static final String INFO_PROBLEM_NOT_LOCAL = "' is not one of this entry's ";
    public static final String INFO_PROBLEM_MUST_BE = "Must be ";
    public static final String INFO_PROBLEM_BOUND_FROM = "from ";
    public static final String INFO_PROBLEM_BOUND_TO = " to ";
    public static final String INFO_PROBLEM_BOUND_ABOVE = "above ";
    public static final String INFO_PROBLEM_BOUND_AT_LEAST = "at least ";
    public static final String INFO_PROBLEM_BOUND_BELOW = "below ";
    public static final String INFO_PROBLEM_BOUND_AT_MOST = "at most ";
    public static final String INFO_PROBLEM_BOUND_AND = " and ";
    public static final int INFO_LOCAL_STEP_SEGMENTS = 2;

    // Info Integrity Branch
    public static final String INFO_REFUSAL_PREFIX = "Not saved: ";
    public static final String INFO_REFUSAL_NAMES = " names '";
    public static final String INFO_REFUSAL_IN = "' in ";
    public static final String INFO_REFUSAL_NOT_SAVED = ", which is not saved yet; save it first or use Save All";
    public static final String INFO_REFUSAL_TAKES = " would take away '";
    public static final String INFO_REFUSAL_STILL_NAMED = "', which is still named by ";
    public static final String INFO_REFUSAL_DELETE_PREFIX = "Not deleted: '";
    public static final String INFO_REFUSAL_REQUIRED = "', which the game cannot start without";
    public static final String INFO_REFUSAL_HAS = " has ";
    public static final String INFO_REFUSAL_AT = " at ";

    // Info Draft Branch
    public static final String INFO_DRAFT_PROBLEM_NO_NAME = "Type a name for it";
    public static final String INFO_DRAFT_PROBLEM_INVALID_NAME = "That name cannot be a file's name";
    public static final String INFO_DRAFT_PROBLEM_TAKEN = " is already taken";
    public static final String INFO_DRAFT_PROBLEM_UNIQUE = " is already used by another entry";
    public static final String INFO_DRAFT_TITLE_COPY = "Duplicate ";
    public static final String INFO_DRAFT_TITLE_NEW = "New in ";

    // Info Delete Branch
    public static final int INFO_DELETE_CHOICE_REMOVE = -1;
    public static final String INFO_DELETE_REMOVE = "Remove it";
    public static final String INFO_DELETE_NO_REPLACEMENT = "Nothing can replace it";
    public static final String INFO_DELETE_REPLACE = "Replace with ";
    public static final String INFO_DELETE_PROBLEM_NO_REPLACEMENT = "Nothing can replace it in ";
    public static final String INFO_DELETE_TITLE = "Delete ";

    // Info Schema Loader
    public static final String INFO_SCHEMA_PATH = "schemas";

    // Info Schema Builder
    public static final String INFO_REFERENCE_FORM_PATH = "path";
    public static final String INFO_REFERENCE_FORM_NAME = "name";
    public static final String INFO_LOCAL_SEPARATOR = ".";
    public static final String INFO_LOCAL_ANY_ELEMENT = "[]";
    public static final String INFO_LOCAL_MAP_KEYS = "{}";
    public static final String INFO_LOCAL_SAME_ELEMENT = "[.]";
    public static final String INFO_LOCAL_SAME_KEY = "{.}";
    public static final String INFO_SCHEMA_KEY_TAB = "tab";
    public static final String INFO_SCHEMA_KEY_ORDER = "order";
    public static final String INFO_SCHEMA_KEY_DIRECTORY = "directory";
    public static final String INFO_SCHEMA_KEY_ENTRIES = "entries";
    public static final String INFO_SCHEMA_KEY_NAME_FIELD = "name_field";
    public static final String INFO_SCHEMA_KEY_DEFAULT_FILE = "default_file";
    public static final String INFO_SCHEMA_KEY_REQUIRED_NAMES = "required_names";
    public static final String INFO_SCHEMA_KEY_FIXED_ENTRIES = "fixed_entries";
    public static final String INFO_SCHEMA_KEY_FIELDS = "fields";
    public static final String INFO_SCHEMA_KEY_REFERENCE_FORM = "reference_form";
    public static final String INFO_SCHEMA_KEY_KEY = "key";
    public static final String INFO_SCHEMA_KEY_TYPE = "type";
    public static final String INFO_SCHEMA_KEY_REQUIRED = "required";
    public static final String INFO_SCHEMA_KEY_UNIQUE = "unique";
    public static final String INFO_SCHEMA_KEY_DISTINCT = "distinct";
    public static final String INFO_SCHEMA_KEY_ELEMENT = "element";
    public static final String INFO_SCHEMA_KEY_LENGTH = "length";
    public static final String INFO_SCHEMA_KEY_VALUES = "values";
    public static final String INFO_SCHEMA_KEY_DEFAULT = "default";
    public static final String INFO_SCHEMA_KEY_BELOW = "below";
    public static final String INFO_SCHEMA_KEY_ABOVE = "above";
    public static final String INFO_SCHEMA_KEY_MIN = "min";
    public static final String INFO_SCHEMA_KEY_MAX = "max";
    public static final String INFO_SCHEMA_KEY_AT_LEAST_FIELD = "at_least_field";
    public static final String INFO_SCHEMA_KEY_ONE_OF = "one_of";
    public static final String INFO_SCHEMA_KEY_INDEX_INTO = "index_into";
    public static final String INFO_SCHEMA_KEY_ASCENDING_FROM = "ascending_from";
    public static final String INFO_SCHEMA_KEY_MIN_COUNT = "min_count";
    public static final String INFO_SCHEMA_KEY_MAX_COUNT = "max_count";
    public static final String INFO_SCHEMA_KEY_RECORD = "record";
    public static final String INFO_SCHEMA_KEY_ACYCLIC = "acyclic";
    public static final String INFO_SCHEMA_KEY_REQUIRED_UNLESS = "required_unless";
    public static final String INFO_SCHEMA_KEY_CONFLICTS_WITH = "conflicts_with";
    public static final String INFO_SCHEMA_KEY_REQUIRED_WHEN = "required_when";
    public static final String INFO_SCHEMA_KEY_SLOTS = "slots";
    public static final String INFO_SCHEMA_KEY_SPAN = "span";
    public static final String INFO_SCHEMA_KEY_START = "start";
    public static final String INFO_SCHEMA_KEY_WITHIN = "within";
    public static final String INFO_SCHEMA_KEY_REFERENCE = "reference";
    public static final String INFO_SCHEMA_KEY_RESOURCE = "resource";
    public static final String INFO_SCHEMA_KEY_LOCAL = "local";
    public static final String INFO_SCHEMA_KEY_ALLOW = "allow";
    public static final String INFO_SCHEMA_KEY_KEY_REFERENCE = "key_reference";
    public static final String INFO_SCHEMA_KEY_BY = "by";
    public static final String INFO_SCHEMA_KEY_SCHEMAS = "schemas";
    public static final String INFO_SCHEMA_KEY_NAMING = "naming";

    // Schemas
    public static final String INFO_SCHEMA_BIOMES = "Biomes";
    public static final String INFO_SCHEMA_ITEMS = "Items";
    public static final String INFO_SCHEMA_TREES = "Trees";
    public static final String INFO_SCHEMA_ENTITIES = "Entities";
    public static final String INFO_SCHEMA_RACES = "Races";
    public static final String INFO_SCHEMA_FEATURES = "Features";
    public static final String INFO_SCHEMA_GENDERS = "Genders";
    public static final String INFO_SCHEMA_MATERIALS = "Materials";
    public static final String INFO_SCHEMA_ANIMATIONS = "Animations";
    public static final String INFO_SCHEMA_ANIMATION_TREES = "AnimationTrees";
    public static final String INFO_SCHEMA_RIGS = "Rigs";
    public static final String INFO_SCHEMA_BONE_CONTROLS = "BoneControls";
    public static final String INFO_SCHEMA_WORLDS = "Worlds";
    public static final String INFO_SCHEMA_SHIP_STYLES = "ShipStyles";
    public static final String INFO_SCHEMA_VEHICLES = "Vehicles";
    public static final String INFO_SCHEMA_SHORTCUTS = "Shortcuts";
    public static final String INFO_SCHEMA_LAYOUTS = "Layouts";
    public static final String INFO_SCHEMA_CONSTRUCTS = "Constructs";
    public static final String INFO_SCHEMA_BRUSHES = "Brushes";
    public static final String INFO_SCHEMA_STAMPS = "Stamps";
    public static final String INFO_SCHEMA_TRANSITIONS = "Transitions";
    public static final String INFO_SCHEMA_SOUNDS = "Sounds";
    public static final String INFO_SCHEMA_INSTRUMENTS = "Instruments";
    public static final String INFO_SCHEMA_NOTE_SETS = "NoteSets";
    public static final String INFO_SCHEMA_BLOCKS = "Blocks";
    public static final String INFO_SCHEMA_SHADERS = "Shaders";
    public static final String INFO_SCHEMA_ARCHITECTURES = "Architectures";
    public static final String INFO_SCHEMA_COVERINGS = "Coverings";
    public static final String INFO_SCHEMA_CONTENTS = "Contents";
    public static final String INFO_SCHEMA_FURNISHINGS = "Furnishings";
    public static final String INFO_SCHEMA_NPCS = "Npcs";
    public static final String INFO_SCHEMA_LOOT_TABLES = "LootTables";

    // Item Fields
    public static final String INFO_ITEM_MESH_FIELD = "mesh";
    public static final String INFO_ITEM_EQUIP_FIELD = "equip";
    public static final String INFO_ITEM_WORN_MESH_FIELD = "mesh";
    public static final String INFO_ITEM_WORN_GENDER_FIELD = "gender";
    public static final String INFO_ITEM_WORN_SIDE_FIELD = "side";
    public static final String INFO_ITEM_WORN_SIDE_NONE = "";

    // Words
    public static final char INFO_KEY_WORD_SEPARATOR = '_';
    public static final char INFO_LABEL_WORD_SEPARATOR = ' ';
}
