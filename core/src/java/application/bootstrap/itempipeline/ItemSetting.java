package application.bootstrap.itempipeline;

import application.bootstrap.vehiclepipeline.VehicleSetting;
import engine.root.EngineSetting;

public class ItemSetting {

    /*
     * Every constant the item pipeline owns: the item definition and tool type keys, equipment, painted and worn items,
     * item actions, block pieces, categories, containers and the item rotation buffer.
     */

    // Tool Type Loader
    public static final String TOOL_TYPE_LOADER_KEY_TOOLS = "tools";
    public static final String TOOL_TYPE_LOADER_KEY_NAME = "name";

    // Tool Type Builder
    public static final String TOOL_TYPE_KEY_TOOLS = "tools";
    public static final String TOOL_TYPE_KEY_NAME = "name";
    public static final String TOOL_TYPE_KEY_MODEL = "model";
    public static final String TOOL_TYPE_KEY_SOURCE = "source";

    // Item Definition Builder
    public static final String ITEM_DEFINITION_KEY_ITEMS = "items";
    public static final String ITEM_DEFINITION_KEY_NAME = "name";
    public static final String ITEM_DEFINITION_KEY_DISPLAY_NAME = "display_name";
    public static final String ITEM_DEFINITION_KEY_DESCRIPTION = "description";
    public static final String ITEM_DEFINITION_KEY_CATEGORY = "category";
    public static final String ITEM_DEFINITION_KEY_WEIGHT = "weight";
    public static final String ITEM_DEFINITION_KEY_TWO_HANDED = "two_handed";
    public static final String ITEM_DEFINITION_KEY_SOLID = "solid";
    public static final String ITEM_DEFINITION_KEY_EQUIP = "equip";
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
    public static final String ITEM_INSTRUMENT_NONE = "";

    // Worn Model Branch
    public static final String WORN_MODEL_KEY_MESH = "mesh";
    public static final String WORN_MODEL_KEY_SIDE = "side";
    public static final String WORN_MODEL_KEY_HIDES_FEATURES = "hides_features";
    public static final String WORN_MODEL_KEY_GENDER = "gender";
    public static final String WORN_MODEL_KEY_MATERIAL = "material";
    public static final String WORN_MODEL_KEY_HIDES = "hides";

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
            { INVENTORY_ITEM_MATERIAL, "items/InventoryPaintedItemMaterial" } };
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
    public static final float BLOCK_PIECE_WEIGHT = 0.1f;

    // Item Categories
    public static final String ITEM_CATEGORY_TITLE_ARMOR = "Armor";
    public static final String ITEM_CATEGORY_TITLE_CLOTHING = "Clothing";
    public static final String ITEM_CATEGORY_TITLE_CONSUMABLE = "Consumables";
    public static final String ITEM_CATEGORY_TITLE_CONTAINER = "Containers";
    public static final String ITEM_CATEGORY_TITLE_FURNITURE = "Furniture";
    public static final String ITEM_CATEGORY_TITLE_JEWELRY = "Jewelry";
    public static final String ITEM_CATEGORY_TITLE_MATERIAL = "Materials";
    public static final String ITEM_CATEGORY_TITLE_MISC = "Miscellaneous";
    public static final String ITEM_CATEGORY_TITLE_TOOL = "Tools";
    public static final String ITEM_CATEGORY_TITLE_WEAPON = "Weapons";

    // Container
    public static final int CONTAINER_MAX_CELLS = 65536;
    public static final float CONTAINER_RAY_EPSILON = 1e-4f;
    public static final String CONTAINER_TEXTURE_NONE = "";

    // Rendering Pipeline
    public static final int DEFAULT_BLOCK_DIRECTION = 4;

    // Item Rotation Buffer
    public static final String ITEM_ROTATION_DATA_UBO = "ItemRotationData";
    public static final String UNIFORM_ROTATIONS = "u_rotations";
}
