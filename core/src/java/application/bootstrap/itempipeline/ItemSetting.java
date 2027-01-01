package application.bootstrap.itempipeline;

import application.bootstrap.entitypipeline.EntitySetting;
import application.bootstrap.vehiclepipeline.VehicleSetting;
import engine.graphics.color.Color;
import engine.root.EngineSetting;
import engine.util.mathematics.vectors.Vector4;

public class ItemSetting {

    /*
     * Every constant the item pipeline owns: the item definition and tool type keys, equipment, painted and worn items,
     * item actions, block pieces, categories, containers, the item rotation buffer and the inventory's view, render,
     * frames and colours.
     */

    // Tool Type Loader
    public static final String TOOL_TYPE_LOADER_KEY_TOOLS = "tools";
    public static final String TOOL_TYPE_LOADER_KEY_NAME = "name";

    // Tool Type Builder
    public static final String TOOL_TYPE_KEY_TOOLS = "tools";
    public static final String TOOL_TYPE_KEY_NAME = "name";
    public static final String TOOL_TYPE_KEY_MODEL = "model";
    public static final String TOOL_TYPE_KEY_SOURCE = "source";

    // Item Category Builder
    public static final String ITEM_CATEGORY_KEY_CATEGORIES = "item_categories";
    public static final String ITEM_CATEGORY_KEY_NAME = "name";
    public static final String ITEM_CATEGORY_KEY_DISPLAY_NAME = "display_name";

    // Body Slot Builder
    public static final String BODY_SLOT_KEY_SLOTS = "body_slots";
    public static final String BODY_SLOT_KEY_SLOT = "slot";
    public static final String BODY_SLOT_KEY_LABEL = "label";
    public static final int BODY_SLOT_MIN = 1;
    public static final int BODY_SLOT_MAX = Long.SIZE;

    // Fit Builder
    public static final String FIT_KEY_FITS = "fits";
    public static final String FIT_KEY_NAME = "name";
    public static final String FIT_KEY_DISPLAY_NAME = "display_name";
    public static final String FIT_KEY_WORN = "worn";
    public static final String FIT_KEY_GEAR = "gear";
    public static final String FIT_KEY_OPTIONS = "options";
    public static final String FIT_KEY_SLOTS = "slots";
    public static final String FIT_KEY_HIDES = "hides";

    // Item Pattern Handle
    public static final int ITEM_LOOK_CHOICE_BITS = 6;
    public static final int ITEM_LOOK_CHOICE_MAX = Long.SIZE / ITEM_LOOK_CHOICE_BITS;
    public static final int ITEM_LOOK_OPTION_MAX = 1 << ITEM_LOOK_CHOICE_BITS;
    public static final long ITEM_LOOK_OPTION_MASK = ITEM_LOOK_OPTION_MAX - 1;
    public static final long ITEM_LOOK_MASK_UNREAD = -1L;
    public static final long ITEM_LOOK_DEFAULT = 0L;
    public static final long ITEM_LOOK_SALT = 0x3C6EF372FE94F82BL;

    // Item Pattern Builder
    public static final String ITEM_PATTERN_KEY_PARTS = "parts";
    public static final String ITEM_PATTERN_KEY_MESH = "mesh";
    public static final String ITEM_PATTERN_KEY_FINISHES = "finishes";
    public static final String ITEM_PATTERN_KEY_GRIP = "grip";
    public static final String ITEM_PATTERN_KEY_X = "x";
    public static final String ITEM_PATTERN_KEY_Y = "y";
    public static final String ITEM_PATTERN_KEY_Z = "z";
    public static final String ITEM_PATTERN_KEY_TURN = "turn";
    public static final String ITEM_PATTERN_KEY_TEXTURE = "texture";
    public static final String ITEM_PATTERN_KEY_NAME = "name";
    public static final String ITEM_PATTERN_KEY_SHOWS = "shows";
    public static final String ITEM_PATTERN_KEY_ARMS = "arms";
    public static final String ITEM_PATTERN_KEY_PORTRAYS = "portrays";
    public static final String ITEM_PATTERN_KEY_FEATURE = "feature";
    public static final String ITEM_PATTERN_KEY_OPTIONS = "options";
    public static final String ITEM_PATTERN_KEY_WEIGHT = "weight";
    public static final String ITEM_PATTERN_KEY_TIER = "tier";
    public static final String ITEM_PATTERN_KEY_LAST_TIER = "last_tier";
    public static final String ITEM_PATTERN_SHOWN_NONE = "";
    public static final String ITEM_PATTERN_TIER_ANY = "";
    public static final float ITEM_PATTERN_WEIGHT_DEFAULT = 1f;

    // Item Pattern Mesh Branch
    public static final String ITEM_PATTERN_MESH_SEPARATOR = ":";

    // Item Definition Builder
    public static final String ITEM_DEFINITION_KEY_ITEMS = "items";
    public static final String ITEM_DEFINITION_KEY_NAME = "name";
    public static final String ITEM_DEFINITION_KEY_DISPLAY_NAME = "display_name";
    public static final String ITEM_DEFINITION_KEY_DESCRIPTION = "description";
    public static final String ITEM_DEFINITION_KEY_CATEGORY = "category";
    public static final String ITEM_DEFINITION_KEY_WEIGHT = "weight";
    public static final String ITEM_DEFINITION_KEY_SOLID = "solid";
    public static final String ITEM_DEFINITION_KEY_SHATTERS_INTO = "shatters_into";
    public static final String ITEM_SHATTERS_NONE = "";
    public static final String ITEM_DEFINITION_KEY_FIT = "fit";
    public static final String ITEM_DEFINITION_KEY_STATS = "stats";
    public static final String ITEM_DEFINITION_KEY_PLANTS = "plants";
    public static final String ITEM_DEFINITION_KEY_STATION = "station";
    public static final String ITEM_DEFINITION_KEY_MATERIAL = "material";
    public static final String ITEM_DEFINITION_KEY_PICK_UP_AS = "pick_up_as";
    public static final String ITEM_DEFINITION_KEY_SKILL = "skill";
    public static final String ITEM_DEFINITION_KEY_SOWS = "sows";
    public static final String ITEM_DEFINITION_KEY_NURTURES = "nurtures";
    public static final String ITEM_DEFINITION_KEY_TOOL = "tool";
    public static final String ITEM_DEFINITION_KEY_TOOL_TIER = "tool_tier";
    public static final String ITEM_DEFINITION_KEY_WEAPON = "weapon";
    public static final String ITEM_DEFINITION_KEY_INSTRUMENT = "instrument";
    public static final String ITEM_DEFINITION_KEY_STACK = "stack";
    public static final String ITEM_DEFINITION_KEY_MESH = "mesh";
    public static final String ITEM_DEFINITION_KEY_PATTERN = "pattern";
    public static final String ITEM_DEFINITION_KEY_SPACE = "space";
    public static final String ITEM_DEFINITION_KEY_OFFSET = "offset";
    public static final String ITEM_DEFINITION_KEY_CONTAINER = "container";
    public static final String ITEM_DEFINITION_KEY_TEXTURE = "texture";
    public static final String ITEM_DEFINITION_KEY_X = "x";
    public static final String ITEM_DEFINITION_KEY_Y = "y";
    public static final String ITEM_DEFINITION_KEY_Z = "z";
    public static final String ITEM_DEFINITION_KEY_LID = "lid";
    public static final String ITEM_DEFINITION_KEY_CLEARANCE = "clearance";
    public static final String ITEM_DEFINITION_KEY_ACTIONS = "actions";
    public static final String ITEM_DEFINITION_KEY_TRIGGER = "trigger";
    public static final String ITEM_DEFINITION_KEY_WITH = "with";
    public static final String ITEM_DEFINITION_KEY_CONSUMES = "consumes";
    public static final String ITEM_DEFINITION_KEY_PARTS = "parts";
    public static final String ITEM_DEFINITION_KEY_BECOMES = "becomes";
    public static final String ITEM_DEFINITION_KEY_CUE = "cue";
    public static final String ITEM_DEFINITION_KEY_FIRE = "fire";
    public static final String ITEM_DEFINITION_KEY_AIM = "aim";
    public static final String ITEM_DEFINITION_KEY_ITEM = "item";
    public static final String ITEM_DEFINITION_KEY_MUZZLE = "muzzle";
    public static final String ITEM_DEFINITION_KEY_SPEED = "speed";
    public static final String ITEM_DEFINITION_KEY_VALUE = "value";
    public static final String ITEM_DEFINITION_KEY_COIN = "coin";
    public static final String ITEM_DEFINITION_KEY_SURFACES = "surfaces";
    public static final String ITEM_DEFINITION_KEY_SURFACE_KIND = "kind";
    public static final String ITEM_DEFINITION_KEY_SURFACE_GOODS = "goods";
    public static final String ITEM_DEFINITION_KEY_SPINE = "spine";
    public static final String ITEM_DEFINITION_KEY_BLUEPRINT = "blueprint";
    public static final String ITEM_DEFINITION_KEY_LIBRARY = "library";
    public static final String ITEM_DEFINITION_KEY_SOURCE = "source";
    public static final String ITEM_DEFINITION_KEY_CLAIM_BLOCKS = "claim_blocks";
    public static final String ITEM_DEFINITION_KEY_TEACHES = "teaches";
    public static final String ITEM_TEACHES_NONE = "";
    public static final String ITEM_DEFINITION_KEY_CONCEALS = "conceals";
    public static final float ITEM_CONCEALS_NONE = 0f;
    public static final int ITEM_CLAIM_NONE = 0;
    public static final String ITEM_DEFINITION_KEY_BOOK = "book";
    public static final String ITEM_DEFINITION_KEY_JOURNAL = "journal";
    public static final String ITEM_DEFINITION_KEY_COVER = "cover";
    public static final int ITEM_COVER_CHANNELS = 3;
    public static final long ITEM_JOURNAL_NONE = 0L;
    public static final String ITEM_DEFINITION_KEY_SERVING = "serving";
    public static final String ITEM_SERVING_KEY_KIND = "kind";
    public static final String ITEM_SERVING_KEY_VERB = "verb";
    public static final String ITEM_SERVING_KEY_HEALTH = "health";
    public static final String ITEM_SERVING_KEY_SECONDS = "seconds";
    public static final String ITEM_SERVING_KEY_LASTS = "lasts";
    public static final String ITEM_DEFINITION_KEY_LEAVES = "leaves";
    public static final String ITEM_LEAVES_NONE = "";
    public static final String ITEM_DEFINITION_KEY_SCOOPS = "scoops";
    public static final String ITEM_SCOOPS_NONE = "";
    public static final String ITEM_DEFINITION_KEY_SCOOPED = "scooped";
    public static final String ITEM_SCOOPED_NONE = "";
    public static final float ITEM_VALUE_NONE = 0f;
    public static final String ITEM_COIN_NONE = "";
    public static final String ITEM_SURFACE_KIND_BOARD = "board";
    public static final String ITEM_INSTRUMENT_NONE = "";

    // Worn Model Branch
    public static final String WORN_MODEL_KEY_MESH = "mesh";
    public static final String WORN_MODEL_KEY_SIDE = "side";
    public static final String WORN_MODEL_KEY_GENDER = "gender";
    public static final String WORN_MODEL_KEY_MATERIAL = "material";
    public static final String WORN_MODEL_KEY_HIDES = "hides";
    public static final String WORN_MODEL_KEY_FEATURE_SWAPS = "feature_swaps";
    public static final String FEATURE_SWAP_KEY_SLOT = "slot";
    public static final String FEATURE_SWAP_KEY_SWAPS = "swaps";
    public static final String FEATURE_SWAP_KEY_FROM = "from";
    public static final String FEATURE_SWAP_KEY_TO = "to";
    public static final String FEATURE_SWAP_KEY_OTHERWISE = "otherwise";
    public static final String FEATURE_SWAP_NONE = "";

    // Item Registry Utility
    public static final String ITEM_REGISTRY_PATH_SEPARATOR = "/";

    // Equipment
    public static final String EQUIPMENT_ITEM_MATERIAL = "items/EquipmentItemMaterial";
    public static final int EQUIPMENT_RENDER_DEPTH = 0;
    public static final String UNIFORM_ITEM_MODEL = "u_model";

    // Item
    public static final String DEFAULT_ITEM_MATERIAL = "items/StandardItemMaterial";
    public static final int ITEM_CLEARANCE_GRID_SPAN = 3;
    public static final String ITEM_DESCRIPTION_NONE = "";
    public static final String ITEM_DISPLAY_NAME_NONE = "";
    public static final String ITEM_NAME_WORD_BOUNDARY_PATTERN = "(?<=[a-z])(?=[A-Z])";
    public static final String ITEM_NAME_WORD_SEPARATOR = " ";
    public static final int ITEM_PLACEMENT_PUSH_LIMIT = EngineSetting.SUB_VOXEL_RESOLUTION;
    public static final float ITEM_RAY_EPSILON = 1e-4f;
    public static final int ITEM_ROTATION_COUNT = 4;
    public static final int DEFAULT_ITEM_STACK_SIZE = 1;
    public static final String ITEM_MESH_NONE = "";
    public static final String ITEM_PATTERN_NONE = "";
    public static final String INVENTORY_ITEM_MATERIAL = "items/InventoryItemMaterial";

    // Painted Items
    public static final String ITEM_PAINTED_FIELD = "painted";
    public static final String ITEM_PAINTED_MESH_PREFIX = "painted/";
    public static final String PAINTED_ITEM_VAO = "util/vao/PaintedItemVAO";
    public static final int PAINTED_ITEM_VERTEX_STRIDE = 9;
    public static final String[][] ITEM_PAINTED_MATERIAL_TWINS = {
            { DEFAULT_ITEM_MATERIAL, "items/StandardPaintedItemMaterial" },
            { EQUIPMENT_ITEM_MATERIAL, "items/EquipmentPaintedItemMaterial" },
            { VehicleSetting.VEHICLE_ITEM_MATERIAL, "items/VehiclePaintedItemMaterial" },
            { INVENTORY_ITEM_MATERIAL, "items/InventoryPaintedItemMaterial" },
            { EntitySetting.PLACEMENT_PREVIEW_GHOST_VALID_MATERIAL,
                    EntitySetting.PLACEMENT_PREVIEW_GHOST_VALID_MATERIAL },
            { EntitySetting.PLACEMENT_PREVIEW_GHOST_REFUSED_MATERIAL,
                    EntitySetting.PLACEMENT_PREVIEW_GHOST_REFUSED_MATERIAL } };
    public static final String ITEM_TOOL_NONE = "";
    public static final int MAX_ITEM_STACK_SIZE = 512;

    // Worn Items
    public static final String ITEM_WORN_FIELD = "worn";
    public static final String ITEM_WORN_GENDER_NONE = "";
    public static final short ITEM_WORN_GENDER_ANY = EngineSetting.INDEX_NOT_FOUND;
    public static final String ITEM_WORN_MATERIAL_BODY = "";
    public static final int ITEM_WORN_GENDER_FIT = 2;
    public static final int ITEM_WORN_SIDE_FIT = 1;

    // Item Actions
    public static final String ITEM_ACTION_FIRE_NONE = "";
    public static final String ITEM_ACTION_HELD_ANY = "";
    public static final String ITEM_PICK_UP_AS_SELF = "";
    public static final String ITEM_PLANTS_NONE = "";
    public static final int ITEM_NURTURES_NONE = 0;
    public static final String ITEM_SOWS_NONE = "";

    // Tools
    public static final int DEFAULT_TOOL_TIER = 0;
    public static final short TOOL_NONE = 0;

    // Block Pieces
    public static final String BLOCK_ITEM_TEXTURE_NONE = "";
    public static final String BLOCK_PIECE_DESCRIPTION = "A piece of a block, ready to build with.";
    public static final String BLOCK_PIECE_NAME_PREFIX = "block:";
    public static final short BLOCK_PIECE_NONE = -1;
    public static final String BLOCK_PIECE_PART_NAME = "Piece";
    public static final int BLOCK_PIECE_SIZE = 2;
    public static final int BLOCK_PIECE_STACK_SIZE = MAX_ITEM_STACK_SIZE;
    public static final float BLOCK_PIECE_VOLUME_LITERS = 0.037f;
    public static final float CONTENT_PIECE_VOLUME_LITERS = 0.15f;
    public static final float BLOCK_PIECE_VALUE = 0.05f;

    // Item Categories
    public static final String ITEM_CATEGORY_DEFAULT = "misc";
    public static final String ITEM_CATEGORY_FURNITURE = "furniture";
    public static final String ITEM_CATEGORY_MATERIAL = "material";

    // Container
    public static final int CONTAINER_MAX_CELLS = 81920;
    public static final float CONTAINER_RAY_EPSILON = 1e-4f;
    public static final String CONTAINER_TEXTURE_NONE = "";

    // Rendering Pipeline
    public static final int DEFAULT_BLOCK_DIRECTION = 4;

    // Item Rotation Buffer
    public static final String ITEM_ROTATION_DATA_UBO = "ItemRotationData";
    public static final String UNIFORM_ROTATIONS = "u_rotations";

    // Inventory View
    public static final float INVENTORY_VIEW_DEFAULT_YAW_DEGREES = 0f;
    public static final float INVENTORY_VIEW_TURN_DEGREES_PER_PIXEL = 0.5f;
    public static final float INVENTORY_VIEW_PITCH_DEFAULT_DEGREES = 62f;
    public static final float INVENTORY_VIEW_PITCH_MIN_DEGREES = 30f;
    public static final float INVENTORY_VIEW_PITCH_MAX_DEGREES = 89f;
    public static final float INVENTORY_VIEW_FOV_DEGREES = 30f;
    public static final float INVENTORY_VIEW_FILL = 1.15f;
    public static final float INVENTORY_VIEW_DEPTH_MARGIN = 1.5f;
    public static final float INVENTORY_VIEW_NEAR_MIN = 0.01f;
    public static final float INVENTORY_VIEW_ZOOM_MIN = 1f;
    public static final float INVENTORY_VIEW_ZOOM_MAX = 2f;
    public static final float INVENTORY_VIEW_ZOOM_STEP = 1.15f;
    public static final float INVENTORY_ICON_FILL = 0.74f;
    public static final float INVENTORY_ICON_PITCH_DEGREES = 22f;
    public static final float INVENTORY_ICON_YAW_DEGREES = -34f;
    public static final float INVENTORY_HELD_ICON_SIZE = 72f;
    public static final float INVENTORY_DEPTH_RANGE = 8192f;
    public static final float INVENTORY_PREVIEW_FILL = 0.84f;
    public static final float INVENTORY_ROTATE_DEGREES_PER_PIXEL = 0.6f;
    public static final float INVENTORY_PREVIEW_ZOOM_MIN = 1f;
    public static final float INVENTORY_PREVIEW_ZOOM_MAX = 3.5f;
    public static final float INVENTORY_PREVIEW_ZOOM_STEP = 1.15f;
    public static final float INVENTORY_PREVIEW_PAN_PER_PIXEL = 0.0025f;
    public static final int INVENTORY_DRAW_DEPTH = 0;
    public static final int INVENTORY_BOX_ROW_LENGTH = 5;

    // Inventory Render
    public static final String UNIFORM_INVENTORY_PROJECTION = "u_projection";
    public static final String UNIFORM_INVENTORY_MODEL = "u_model";
    public static final String UNIFORM_INVENTORY_TINT = "u_tint";

    // Inventory Frames
    public static final float INVENTORY_FRAME_DEPTH_SHARE = 0.98f;
    public static final float INVENTORY_FRAME_TIME_PERIOD = 1000f;
    public static final String MATERIAL_INVENTORY_FRAME = "items/TierFrameMaterial";
    public static final String MESH_INVENTORY_FRAME = "util/BlitMesh";
    public static final String UNIFORM_FRAME_COLOR = "u_frameColor";
    public static final String UNIFORM_FRAME_EFFECTS = "u_frameEffects";
    public static final String UNIFORM_FRAME_MOTION = "u_frameMotion";

    // Inventory Colors
    public static final Color INVENTORY_EYE_SHOWN_COLOR = new Color(1f, 1f, 1f, 1f);
    public static final Color INVENTORY_EYE_HIDDEN_COLOR = new Color(1f, 1f, 1f, 0f);
    public static final Color INVENTORY_LOCKED_COLOR = new Color(1f, 0.45f, 0.36f, 1f);
    public static final Vector4 INVENTORY_TINT_NONE = new Vector4(1f, 1f, 1f, 0f);
    public static final Vector4 INVENTORY_TINT_HIDDEN = new Vector4(0.35f, 0.35f, 0.35f, 0.55f);
    public static final Vector4 INVENTORY_TINT_VALID = new Vector4(0.45f, 1f, 0.5f, 0.45f);
    public static final Vector4 INVENTORY_TINT_INVALID = new Vector4(1f, 0.35f, 0.3f, 0.55f);
    public static final float INVENTORY_HEAT_RED = 1f;
    public static final float INVENTORY_HEAT_GREEN = 0.5f;
    public static final float INVENTORY_HEAT_BLUE = 0.12f;
    public static final float INVENTORY_HEAT_SHARE = 0.9f;
}
