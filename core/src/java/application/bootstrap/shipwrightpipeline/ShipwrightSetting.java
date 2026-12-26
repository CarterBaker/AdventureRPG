package application.bootstrap.shipwrightpipeline;

import application.bootstrap.imagepipeline.ImageSetting;
import application.bootstrap.weatherpipeline.WeatherSetting;
import engine.graphics.color.Color;
import engine.root.EngineSetting;

public class ShipwrightSetting {

    /*
     * Every constant the shipwright pipeline owns: ship styles and designs, the easel, the drafting table's sheet,
     * cells, hull, rig, fittings, drives, compile, survey, draft and catalogue, and the text and menus the table and
     * easel show.
     */

    // Ship Material Loader
    public static final String SHIP_MATERIAL_PATH = "shipmaterials";

    // Ship Material Builder
    public static final String SHIP_MATERIAL_KEY_SHOWN = "shown";
    public static final String SHIP_MATERIAL_KEY_FASTENING = "fastening";
    public static final String SHIP_MATERIAL_KEY_LABEL = "label";
    public static final String SHIP_MATERIAL_KEY_ORDERED = "ordered";
    public static final String SHIP_MATERIAL_KEY_MATERIAL = "material";
    public static final String SHIP_MATERIAL_FASTENING_NONE = "";
    public static final String SHIP_MATERIAL_KEY_SHARE = "share";
    public static final String SHIP_MATERIAL_KEY_COMMON = "common";
    public static final String SHIP_MATERIAL_KEY_ITEMS = "items";
    public static final String SHIP_MATERIAL_TEXTURE_ANY = "";
    public static final float SHIP_MATERIAL_DENSITY_DEFAULT = 0.15f;
    public static final int SHIP_MATERIAL_COLOR_DEFAULT = 0x8A8A8AFF;
    public static final String SHIP_MATERIAL_KEY_SURFACES = "surfaces";
    public static final String SHIP_MATERIAL_KEY_TEXTURE = "texture";
    public static final String SHIP_MATERIAL_KEY_TONNES = "tonnes";
    public static final String SHIP_MATERIAL_KEY_COLOR = "color";

    // Ship Style Manager
    public static final int SHIP_STYLE_MATERIAL_WARNING = 8;

    // Ship Style Arpg Utility
    public static final String SHIP_STYLE_AS_BUILT = "";
    public static final int SHIP_STYLE_BAND_HEIGHT = 1;
    public static final int SHIP_STYLE_BAND_MAX_HEIGHT = 8;
    public static final String SHIP_STYLE_KEY_DISPLAY_NAME = "display_name";
    public static final String SHIP_STYLE_KEY_BAND_HEIGHT = "band_height";

    // Ship Style Loader
    public static final String SHIP_STYLE_PATH = "shipstyles";

    // Ship Design Manager
    public static final String SHIP_DESIGN_PACK = "designs";
    public static final String SHIP_DESIGN_SAVED_PACK = "saved";
    public static final int SHIP_DESIGN_SIZE = 128;
    public static final int SHIP_DESIGN_GROUND = 0xFFFFFFFF;
    public static final String SHIP_DESIGN_UNNAMED = "Untitled";
    public static final String SHIP_NAME_NONE = "";
    public static final String SHIP_DESIGN_STATUS_NEW = "A new design, a white ground on its one layer";
    public static final String SHIP_DESIGN_STATUS_UNREADABLE = "Could not read ";
    public static final String SHIP_DESIGN_STATUS_OPENED = "Opened ";
    public static final String SHIP_DESIGN_DOCUMENT_PREFIX = "ship_design/";
    public static final String SHIP_DESIGN_STATUS_NOT_SAVED = "Not saved: ";
    public static final String SHIP_DESIGN_STATUS_NO_NAME = "name the design first";
    public static final String SHIP_DESIGN_STATUS_NOT_WRITTEN = "the design could not be written";
    public static final String SHIP_DESIGN_STATUS_SAVED = "Saved; it goes on sails and flags at the drafting table: ";
    public static final String SHIP_DESIGN_STATUS_NOT_DELETED = "The design could not be deleted";
    public static final String SHIP_DESIGN_STATUS_DELETED = "Deleted ";
    public static final int[] SHIP_DESIGN_PALETTE = {
            0x000000, 0x000040, 0x000080, 0x0000BF, 0x0000FF, 0x004000, 0x004040, 0x004080,
            0x0040BF, 0x0040FF, 0x008000, 0x008040, 0x008080, 0x0080BF, 0x0080FF, 0x00BF00,
            0x00BF40, 0x00BF80, 0x00BFBF, 0x00BFFF, 0x00FF00, 0x00FF40, 0x00FF80, 0x00FFBF,
            0x00FFFF, 0x400000, 0x400040, 0x400080, 0x4000BF, 0x4000FF, 0x404000, 0x404040,
            0x404080, 0x4040BF, 0x4040FF, 0x408000, 0x408040, 0x408080, 0x4080BF, 0x4080FF,
            0x40BF00, 0x40BF40, 0x40BF80, 0x40BFBF, 0x40BFFF, 0x40FF00, 0x40FF40, 0x40FF80,
            0x40FFBF, 0x40FFFF, 0x800000, 0x800040, 0x800080, 0x8000BF, 0x8000FF, 0x804000,
            0x804040, 0x804080, 0x8040BF, 0x8040FF, 0x808000, 0x808040, 0x808080, 0x8080BF,
            0x8080FF, 0x80BF00, 0x80BF40, 0x80BF80, 0x80BFBF, 0x80BFFF, 0x80FF00, 0x80FF40,
            0x80FF80, 0x80FFBF, 0x80FFFF, 0xBF0000, 0xBF0040, 0xBF0080, 0xBF00BF, 0xBF00FF,
            0xBF4000, 0xBF4040, 0xBF4080, 0xBF40BF, 0xBF40FF, 0xBF8000, 0xBF8040, 0xBF8080,
            0xBF80BF, 0xBF80FF, 0xBFBF00, 0xBFBF40, 0xBFBF80, 0xBFBFBF, 0xBFBFFF, 0xBFFF00,
            0xBFFF40, 0xBFFF80, 0xBFFFBF, 0xBFFFFF, 0xFF0000, 0xFF0040, 0xFF0080, 0xFF00BF,
            0xFF00FF, 0xFF4000, 0xFF4040, 0xFF4080, 0xFF40BF, 0xFF40FF, 0xFF8000, 0xFF8040,
            0xFF8080, 0xFF80BF, 0xFF80FF, 0xFFBF00, 0xFFBF40, 0xFFBF80, 0xFFBFBF, 0xFFBFFF,
            0xFFFF00, 0xFFFF40, 0xFFFF80, 0xFFFFBF, 0xFFFFFF, 0x202020, 0x606060, 0xDFDFDF };
    public static final int SHIP_DESIGN_BRUSH_SIZE_MIN = 0;
    public static final int SHIP_DESIGN_BRUSH_SIZE_MAX = 24;
    public static final String SHIP_DESIGN_STATUS_LAYER_ADDED = "Layer added: ";
    public static final String SHIP_DESIGN_STATUS_LAYER_FULL = "A design holds at most " + ImageSetting.IMAGE_MAX_LAYERS
            + " layers";
    public static final String SHIP_DESIGN_STATUS_LAYER_REMOVED = "Layer deleted: ";
    public static final String SHIP_DESIGN_STATUS_LAYER_LAST = "A design keeps at least one layer";

    // Ship Design Session Instance
    public static final int SHIP_DESIGN_BRUSH_SIZE_DEFAULT = 2;
    public static final String SHIP_PROBLEM_NONE = "";

    // Ship Design Tool
    public static final String SHIP_DESIGN_TOOL_BRUSH = "Brush";
    public static final String SHIP_DESIGN_TOOL_ERASE = "Erase";
    public static final String SHIP_DESIGN_TOOL_FILL = "Fill";
    public static final String SHIP_DESIGN_TOOL_PICK = "Pick";

    // Ship Design Library Branch
    public static final String SHIP_DESIGN_PICTURE_SEPARATOR = "_";
    public static final String SHIP_DESIGN_PICTURE_ALIAS = "A";
    public static final String IMAGE_FILE_EXTENSION = "." + ImageSetting.IMAGE_FORMAT;
    public static final String SHIP_DESIGN_BAKE_DIRECTORY = "Baked";

    // Ship Design Paint Branch
    public static final float SHIP_DESIGN_BRUSH_STRENGTH = 1f;

    // Shipwright Manager
    public static final String SOUND_CUE_SHIP_LAUNCH = "ships/Launch";
    public static final String SHIPWRIGHT_FURNISHING_FOLDER = "";
    public static final String SHIPWRIGHT_TEXT_OTHER_FURNITURE = "Other";
    public static final int SHIP_TRIANGLE_LIMIT = 24000;
    public static final String SHIPWRIGHT_REFUSAL_TRIANGLES = "Too detailed: over the triangle limit of ";
    public static final String VEHICLE_SAVED_PREFIX = "saved/";
    public static final float SHIPWRIGHT_SURVEY_DELAY = 0.35f;
    public static final String SHIPWRIGHT_STATUS_NEW = "New ship";
    public static final String SHIPWRIGHT_STATUS_UNREADABLE = "Could not read ";
    public static final String SHIPWRIGHT_STATUS_OPENED = "Opened ";
    public static final String SHIPWRIGHT_STATUS_NOT_SAVED = "Not saved: ";
    public static final String SHIPWRIGHT_STATUS_SAVED = "Saved to ";
    public static final String SHIPWRIGHT_REFUSAL_NAME = "Name the ship before saving";
    public static final String SHIPWRIGHT_REFUSAL_NAME_TAKEN = "A ship of that name is already kept";
    public static final String SHIPWRIGHT_REFUSAL_HELM = "Set a helm or a console down before saving";
    public static final String SHIPWRIGHT_REFUSAL_CONSOLE =
            "Motors, fans, an envelope, thrusters and the like are run from a console";
    public static final String SHIPWRIGHT_REFUSAL_CAPSTAN = "Set a capstan down before saving";
    public static final String SHIPWRIGHT_REFUSAL_LIFT =
            "She cannot lift her own weight: add thrusters or an envelope";
    public static final String SHIPWRIGHT_REFUSAL_LAUNCH = "Save the ship before launching it";
    public static final String SHIPWRIGHT_STATUS_KEEL = "Keel laid for ";
    public static final String SHIPWRIGHT_SECTION_MASTS = "Masts";
    public static final String SHIPWRIGHT_SECTION_DESIGNS = "Designs";
    public static final String SHIPWRIGHT_SECTION_STYLES = "Styles";
    public static final int SHIPWRIGHT_ITEM_MACHINES = 3;
    public static final int SHIPWRIGHT_ITEM_FURNISHINGS = SHIPWRIGHT_ITEM_MACHINES + 11;
    public static final String SHIPWRIGHT_TEXT_UNKNOWN_ITEM = "Unknown furniture";
    public static final int SHIPWRIGHT_ITEM_HELM = 0;
    public static final String SHIPWRIGHT_TEXT_HELM = "Helm";
    public static final int SHIPWRIGHT_ITEM_CAPSTAN = 1;
    public static final String SHIPWRIGHT_TEXT_CAPSTAN = "Capstan";
    public static final int SHIPWRIGHT_ITEM_CONSOLE = 2;
    public static final String SHIPWRIGHT_TEXT_CONSOLE = "Console";
    public static final String SHIP_DOOR_FURNISHING = "ship/Door";
    public static final int SHIPWRIGHT_OPTION_ONE_SIDE = 1;
    public static final String SHIPWRIGHT_UNLOCK_ONE_SIDE = "one_side";
    public static final String SHIPWRIGHT_UNLOCK_MIRRORED = "mirrored";
    public static final String SHIPWRIGHT_UNLOCK_DESIGN = "design";
    public static final String SHIPWRIGHT_UNLOCK_AS_BUILT = "as_built";
    public static final String SHIPWRIGHT_UNLOCK_MAST = "mast";
    public static final String SHIPWRIGHT_UNLOCK_PREFIX = "shipwright/";
    public static final String SHIPWRIGHT_UNLOCK_HELM = "helm";
    public static final String SHIPWRIGHT_UNLOCK_CAPSTAN = "capstan";
    public static final String SHIPWRIGHT_UNLOCK_CONSOLE = "console";
    public static final String SHIPWRIGHT_TEXT_PLAIN_CLOTH = "Plain cloth";
    public static final String SHIPWRIGHT_TEXT_AS_BUILT = "As built";

    // Ship Blueprint Struct
    public static final int SHIP_SIDE_COUNT = 2;
    public static final int SHIP_MAX_DECKS = 10;
    public static final int SHIP_SHEET_LENGTH = 120;
    public static final int SHIP_CELL_NONE = -1;
    public static final int SHIP_SIDE_STARBOARD = 0;
    public static final int SHIP_SIDE_PORT = 1;
    public static final int SHIP_SHEET_HALF_BREADTH = 16;
    public static final int SHIP_SHEET_BREADTH = SHIP_SHEET_HALF_BREADTH * 2;
    public static final int SHIP_DECK_NONE = -1;
    public static final int SHIP_MAST_OCTANTS = 2;
    public static final int SHIP_MAX_MASTS = 5;
    public static final int SHIP_MAST_SPACING_OCTANTS = 6;

    // Ship Climb
    public static final String SHIPWRIGHT_TEXT_STAIR = "Staircase";
    public static final String SHIPWRIGHT_TEXT_LADDER = "Ladder";
    public static final String SHIPWRIGHT_TEXT_BOARDING = "Boarding ladder";
    public static final String SHIPWRIGHT_TEXT_RAMP = "Ramp";

    // Ship Design Target
    public static final String SHIPWRIGHT_TEXT_ON_SAILS = " on the sails";
    public static final String SHIP_DESIGN_KEY_SAILS = "sail_design";
    public static final String SHIPWRIGHT_TEXT_ON_FLAG = " on the flag";
    public static final String SHIP_DESIGN_KEY_FLAG = "flag_design";

    // Ship Machine
    public static final String SHIPWRIGHT_TEXT_INBOARD = "Inboard motor";
    public static final int SHIP_FITTING_OCTANTS = 2;
    public static final String SHIPWRIGHT_TEXT_OUTBOARD = "Outboard motor";
    public static final String SHIPWRIGHT_TEXT_FAN = "Fan";
    public static final String SHIPWRIGHT_TEXT_ENVELOPE = "Envelope";
    public static final String SHIPWRIGHT_TEXT_THRUSTER = "Thruster";
    public static final String SHIPWRIGHT_TEXT_GRAVITY = "Gravity drive";
    public static final String SHIPWRIGHT_TEXT_LIFE_SUPPORT = "Life support";
    public static final String SHIPWRIGHT_TEXT_SHIELD = "Shield generator";
    public static final String SHIPWRIGHT_TEXT_GEAR = "Landing gear";
    public static final int SHIP_GEAR_ACROSS_OCTANTS = 2;
    public static final int SHIP_GEAR_LENGTH_OCTANTS = 4;
    public static final String SHIPWRIGHT_TEXT_NAVIGATION = "Navigation table";
    public static final int SHIP_NAVIGATION_OCTANTS = 3;
    public static final String SHIPWRIGHT_TEXT_LASER = "Laser turret";

    // Ship Layout Struct
    public static final int SHIP_DECK_HEIGHT = 5;
    public static final int SHIP_LEVEL_NONE = -1;
    public static final int SHIP_BULWARK_HEIGHT = 2;
    public static final int SHIP_FITTING_BOX_STRIDE = EngineSetting.BOX_INT_STRIDE + 1;

    // Ship Octant Grid Struct
    public static final int SHIP_OCTANT_SUB_VOXELS = EngineSetting.SUB_VOXEL_RESOLUTION
            / EngineSetting.SUB_BLOCK_DIVISIONS;

    // Ship Opening
    public static final String SHIPWRIGHT_TEXT_DOOR = "Door";
    public static final String SHIPWRIGHT_TEXT_WINDOW = "Window";
    public static final String SHIPWRIGHT_TEXT_HATCH = "Hatch";
    public static final String SHIPWRIGHT_TEXT_GRATE = "Grate";
    public static final String SHIPWRIGHT_TEXT_GLASS_FLOOR = "Glass floor";
    public static final String SHIPWRIGHT_TEXT_GUN_PLATFORM = "Gun platform";

    // Ship Wall
    public static final String SHIPWRIGHT_TEXT_FULL_WALL = "Full walls";
    public static final String SHIPWRIGHT_TEXT_HALF_WALL = "Half walls";
    public static final int SHIP_HALF_WALL_HEIGHT = 2;
    public static final String SHIPWRIGHT_TEXT_RAILING = "Railing";
    public static final int SHIP_RAILING_HEIGHT = 2;
    public static final String SHIPWRIGHT_TEXT_LIP = "Lip";

    // Shipwright Session Instance
    public static final int SHIPWRIGHT_SHEET_TEXELS_X = 512;
    public static final int SHIPWRIGHT_SHEET_TEXELS_Y = 128;
    public static final int SHIPWRIGHT_SIDE_TEXELS_X = 512;
    public static final int SHIPWRIGHT_SIDE_TEXELS_Y = 384;
    public static final int SHIPWRIGHT_TOP_TEXELS_X = 512;
    public static final int SHIPWRIGHT_TOP_TEXELS_Y = 128;
    public static final int SHIPWRIGHT_OPTION_MIRRORED = 0;
    public static final int SHIP_AFT_MARGIN = 4;

    // Shipwright Tab
    public static final String SHIPWRIGHT_TAB_HULL = "Hull";
    public static final String SHIPWRIGHT_SECTION_HULL = "Hull";
    public static final String SHIPWRIGHT_TAB_FITTINGS = "Fittings";
    public static final String SHIPWRIGHT_SECTION_WALLS = "Walls";
    public static final String SHIPWRIGHT_SECTION_OPENINGS = "Doors & Windows";
    public static final String SHIPWRIGHT_SECTION_FLOORS = "Floors";
    public static final String SHIPWRIGHT_SECTION_GUNS = "Gunnery";
    public static final String SHIPWRIGHT_TEXT_FITTINGS = "Helm, Console & Capstan";
    public static final String SHIPWRIGHT_SECTION_DRIVES = "Drives";
    public static final String SHIPWRIGHT_SECTION_SPACE = "Space & Flight";
    public static final String SHIPWRIGHT_SECTION_CLIMBS = "Stairs, Ladders & Ramps";
    public static final String SHIPWRIGHT_TAB_STYLES = "Styles";
    public static final String SHIPWRIGHT_TAB_MASTS = "Masts";
    public static final String SHIPWRIGHT_TAB_FURNITURE = "Furniture";

    // Shipwright Tool
    public static final String SHIPWRIGHT_TOOL_DECK = "Deck";
    public static final String SHIPWRIGHT_TEXT_PORCH = "Porch";
    public static final String SHIPWRIGHT_TOOL_WAIST = "Waist";
    public static final String SHIPWRIGHT_TEXT_SIDE_WAIST = "Side waist";
    public static final String SHIPWRIGHT_TOOL_ROOF = "Roof";
    public static final String SHIPWRIGHT_TEXT_SIDE_ROOF = "Side roof";
    public static final String SHIPWRIGHT_TOOL_WALLS = "Walls";
    public static final String SHIPWRIGHT_TOOL_OPENINGS = "Openings";
    public static final String SHIPWRIGHT_TOOL_STAIRS = "Stairs, Ladders & Ramps";
    public static final String SHIPWRIGHT_TOOL_STYLES = "Styles";
    public static final String SHIPWRIGHT_TOOL_MASTS = "Masts";
    public static final String SHIPWRIGHT_TOOL_FURNITURE = "Furniture";

    // Shipwright Hull Branch
    public static final int SHIP_LOFT_MAX_OCTANTS = 8;
    public static final int SHIP_TUMBLEHOME_OCTANTS = 2;
    public static final String SHIPWRIGHT_PROBLEM_WAIST_FLOOR = "The waist must be cut through open floor";
    public static final int SHIP_WAIST_RAIL_HEIGHT = 2;
    public static final int SHIP_DECKHOUSE_HEIGHT = 4;
    public static final String SHIPWRIGHT_PROBLEM_WALL_SIDE = "The side is a full wall already";
    public static final String SHIPWRIGHT_PROBLEM_WALL_FLOOR = "A wall stands on open floor or in the deck's side";
    public static final String SHIPWRIGHT_PROBLEM_RAILING_WATER =
            "A railing, half wall or lip in the side must stand above the waterline";
    public static final int SHIP_OPENING_REACH = 3;
    public static final int SHIP_STAIR_WIDTH = 2;
    public static final int SHIP_STAIR_HEADROOM = 2;
    public static final String SHIPWRIGHT_PROBLEM_STAIRS_FLOOR = "A stair must stand on open floor";
    public static final String SHIPWRIGHT_PROBLEM_STAIRS_HULL = "A stair runs into the hull";
    public static final String SHIPWRIGHT_PROBLEM_STAIRS_BLOCKED = "A stair runs into something already built";
    public static final String SHIPWRIGHT_PROBLEM_STAIRS_NO_FLOOR =
            "A stair climbs one deck: no floor a deck up to land on";
    public static final int SHIP_HATCH_OCTANTS = 2;
    public static final int SHIP_LADDER_HANDHOLD = 2;
    public static final String SHIPWRIGHT_PROBLEM_LADDER_FLOOR = "A ladder must stand on open floor";
    public static final String SHIPWRIGHT_PROBLEM_LADDER_BLOCKED = "A ladder runs into the hull or a wall";
    public static final String SHIPWRIGHT_PROBLEM_LADDER_NO_FLOOR = "A ladder has no floor above it to climb to";
    public static final int SHIP_STAIR_MAX_RISE = 12;
    public static final String SHIPWRIGHT_PROBLEM_BOARDING_EDGE = "A boarding ladder hangs from an open deck's edge";
    public static final int SHIP_HULL_LADDER_MIN_RISE = 2;
    public static final int SHIP_RAMP_LENGTH_OCTANTS = 6;
    public static final int SHIP_RAMP_WIDTH_OCTANTS = 4;
    public static final String SHIPWRIGHT_PROBLEM_RAMP_FLOOR = "A ramp is cut in the open floor of the bottom deck";
    public static final String SHIPWRIGHT_PROBLEM_HATCH_BOTTOM = "A hatch cannot lie in the bottom deck";
    public static final String SHIPWRIGHT_PROBLEM_HATCH_FLOOR = "A hatch must lie in open floor over open room below";
    public static final int SHIP_GRATE_MAX_OCTANTS = 64;
    public static final int SHIP_HATCH_MAX_OCTANTS = 16;
    public static final String SHIPWRIGHT_PROBLEM_GRATE_OPENING = "A grate must lie over an opening in a deck's floor";
    public static final int SHIP_RAILING_POST_SUB_VOXELS = 2;
    public static final int SHIP_RAILING_CAP_SUB_VOXELS = 2;
    public static final int SHIP_RAILING_CAP_WIDTH_SUB_VOXELS = 4;
    public static final int SHIP_PANE_SUB_VOXELS = 2;
    public static final int SHIP_ROOF_RIDGE_HEIGHT = 1 + SHIP_HALF_WALL_HEIGHT;
    public static final String SHIPWRIGHT_PROBLEM_ROOF_COVERED = "A roof is laid over open floor with no deck above";

    // Ship Cell Utility
    public static final int SHIP_CELL_LEVEL_SHIFT = 20;
    public static final int SHIP_CELL_X_SHIFT = 10;
    public static final int SHIP_CELL_Z_SHIFT = 2;
    public static final int SHIP_CELL_SPIN_MASK = 0x3;
    public static final int SHIP_CELL_LEVEL_MASK = 0xFF;
    public static final int SHIP_CELL_X_MASK = 0x3FF;
    public static final int SHIP_CELL_Z_MASK = 0xFF;
    public static final int SHIP_SIDES = 2;

    // Ship Piece
    public static final String SHIP_PART_HULL = "Hull";
    public static final String SHIP_TEXTURE_HULL = "items/standard/Oak";
    public static final String SHIP_PART_BOTTOM = "Bottom";
    public static final String SHIP_TEXTURE_DECK = "items/standard/OakPlanks";
    public static final String SHIP_PART_WEATHER_DECK = "WeatherDeck";
    public static final String SHIP_PART_BULWARK = "Bulwark";
    public static final String SHIP_PART_DECKS = "Decks";
    public static final String SHIP_PART_WALLS = "Walls";
    public static final String SHIP_PART_STAIRS = "Stairs";
    public static final String SHIP_PART_RAILS = "Rails";
    public static final String SHIP_PART_LIPS = "Lips";
    public static final int SHIP_LIP_SUB_VOXELS = 1;
    public static final String SHIP_PART_GUN_PLATFORMS = "GunPlatforms";
    public static final String SHIP_TEXTURE_WALL = "items/standard/OakHeartwood";
    public static final int SHIP_GUN_PLATFORM_SUB_VOXELS = 2;
    public static final String SHIP_PART_GLASS = "Glass";
    public static final String SHIP_TEXTURE_GLASS = "items/standard/ShipGlass";

    // Shipwright Rig Branch
    public static final int SHIP_BOWSPRIT_MIN_LENGTH = 8;
    public static final int SHIP_BOWSPRIT_MAX_LENGTH = 40;
    public static final float SHIP_BOWSPRIT_LENGTH_SHARE = 0.2f;
    public static final int SHIP_BOWSPRIT_MIN_HULL_LENGTH = 24;
    public static final int SHIP_BOWSPRIT_INBOARD = 4;
    public static final String SHIP_PART_BOWSPRIT = "Bowsprit";
    public static final String SHIP_TEXTURE_SPAR = "items/standard/PineHeartwood";
    public static final int SHIP_BOWSPRIT_RUN = 3;
    public static final int SHIP_BOWSPRIT_DEPTH = 2;
    public static final String SHIP_PART_TOPS = "Tops";
    public static final String SHIP_PART_STAYS = "Stays";
    public static final String SHIP_TEXTURE_ROPE = "items/standard/Rope";
    public static final String SHIP_PART_CHANNELS = "Channels";
    public static final String SHIPWRIGHT_PROBLEM_MAST_NO_HULL = "A mast stands where there is no hull";
    public static final String SHIPWRIGHT_PROBLEM_MAST_BLOCKED = "A mast stands in a stair or a wall";
    public static final int SHIP_MAST_MIN_HEIGHT = 18;
    public static final int SHIP_RAFT_MAST_HEIGHT = SHIP_MAST_MIN_HEIGHT;
    public static final float SHIP_SAIL_SPAN_SHARE = 1f;
    public static final int SHIP_RAFT_SAIL_HALF_SPAN = 24;
    public static final String[] SHIP_SAIL_TIER_NAMES = { "Course", "Topsail", "Topgallant", "Royal" };
    public static final String SHIP_PART_YARD_SUFFIX = "Yard";
    public static final int SHIP_SAIL_TIER_PITCH = 10;
    public static final int SHIP_SAIL_MIN_HALF_SPAN = 16;
    public static final float SHIP_SAIL_TAPER = 0.8f;
    public static final int SHIP_YARD_OVERHANG = 4;
    public static final String SHIP_TEXTURE_SAIL = "items/standard/Canvas";
    public static final int SHIP_SAIL_OFFSET = 4;
    public static final int SHIP_CROWS_NEST_REACH = 2;
    public static final int SHIP_CROWS_NEST_RAIL = 8;
    public static final int SHIP_SHROUD_HALF_SPAN = 12;
    public static final String SHIP_PART_SHROUDS_SUFFIX = "Shrouds";
    public static final String SHIP_TEXTURE_RATLINES = "items/standard/Ratlines";
    public static final int SHIP_MAST_HEAD = 3;
    public static final int SHIP_CHANNEL_REACH_SUB_VOXELS = 4;
    public static final float SHIP_SHROUD_CURVE = 2f;
    public static final int SHIP_CHANNEL_THICKNESS_SUB_VOXELS = 2;
    public static final String SHIP_PART_MAST_LADDER_SUFFIX = "Ladder";
    public static final String SHIP_TEXTURE_RUNGS = "items/standard/Rungs";
    public static final String SHIP_PART_MAST_LADDER_RAILS_SUFFIX = "LadderRails";
    public static final int SHIP_STAY_FOOT = 2;
    public static final int SHIP_FLAG_STAFF_SUB_VOXELS = 2;
    public static final int SHIP_FLAG_STAFF_OCTANTS = 4;
    public static final String SHIP_PART_FLAG_STAFF = "FlagStaff";
    public static final String SHIP_PART_FLAG = "Flag";
    public static final String SHIP_TEXTURE_FLAG = "items/standard/Canvas";
    public static final int SHIP_FLAG_LENGTH_SUB_VOXELS = 32;
    public static final int SHIP_FLAG_HEIGHT_SUB_VOXELS = 20;
    public static final float SHIP_MAST_HEIGHT_SHARE = 0.8f;
    public static final float SHIP_MAST_BEAM_SHARE = 1.8f;
    public static final float SHIP_MAST_END_TAPER = 0.45f;
    public static final int SHIP_MAST_MAX_HEIGHT = 128;
    public static final int SHIP_CROWS_NEST_TIERS = 3;
    public static final int SHIP_SAIL_CLEARANCE = 5;
    public static final int SHIP_CROWS_NEST_GAP = 2;
    public static final String SHIP_MAST_NAME_SINGLE = "Mainmast";
    public static final String[] SHIP_MAST_NAMES = { "Foremast", "Mainmast", "Mizzenmast", "Jiggermast" };
    public static final String SHIP_MAST_NAME_PREFIX = "Mast";

    // Ship Rope Utility
    public static final int SHIP_ROPE_HALF_WIDTH = 1;

    // Shipwright Fitting Branch
    public static final String SHIPWRIGHT_PROBLEM_OPENING_WALL = "A door or window must face a wall or the side";
    public static final String SHIPWRIGHT_PROBLEM_OPENING_HEIGHT = "A door is taller than the room it opens from";
    public static final int SHIP_WINDOW_SILL = 2;
    public static final int SHIP_WINDOW_HEIGHT = 2;
    public static final int SHIP_GUN_PORT_SILL = 2;
    public static final int SHIP_GUN_PORT_HEIGHT = 2;
    public static final String SHIP_CANNON_FURNISHING = "ship/Cannon";
    public static final String SHIPWRIGHT_PROBLEM_FURNISHING_UNKNOWN = "No furnishing is named ";
    public static final String SHIPWRIGHT_PROBLEM_PLATFORM_FLOOR = "A gun platform must stand on open floor";
    public static final String SHIPWRIGHT_PROBLEM_PLATFORM_SHARED = "Gun platforms stand too close to cut a port each";
    public static final String SHIPWRIGHT_PROBLEM_PLATFORM_PORT = "A gun platform must face the planking of the side";
    public static final String SHIPWRIGHT_PROBLEM_CANNON_PLATFORM = "A cannon must stand on a gun platform";
    public static final String SHIPWRIGHT_PROBLEM_CANNON_MOUNTED = "A cannon already stands on that gun platform";
    public static final float SHIP_HATCH_OPEN_DEGREES = 110f;
    public static final int SHIP_LID_THICKNESS_SUB_VOXELS = 3;
    public static final String SHIP_PART_HATCH = "Hatch";
    public static final int SHIP_LID_SLAT_SUB_VOXELS = 2;
    public static final int SHIP_LID_GAP_SUB_VOXELS = 1;
    public static final String SHIP_PART_GRATE = "Grate";
    public static final int SHIP_GRATE_SLAT_SUB_VOXELS = 1;
    public static final int SHIP_GRATE_GAP_SUB_VOXELS = 3;
    public static final int SHIP_GLASS_FLOOR_BAR_SUB_VOXELS = 2;
    public static final int SHIP_GLASS_FLOOR_PANE_OCTANTS = 2;
    public static final String SHIP_PART_GLASS_FLOOR = "GlassFloor";
    public static final String SHIP_PART_GLASS_FLOOR_FRAME = "GlassFloorFrame";
    public static final String SHIP_TEXTURE_IRON = "items/standard/Iron";
    public static final int SHIP_LID_RECESS_SUB_VOXELS = 1;
    public static final int SHIP_FITTING_SPIN = EngineSetting.BOX_INT_STRIDE;
    public static final float SHIP_PORT_OPEN_DEGREES = 80f;
    public static final String SHIP_PART_PORT_LININGS = "PortLinings";
    public static final String SHIP_PART_PORT_LID = "PortLid";
    public static final int SHIP_PORT_LINING_SUB_VOXELS = 1;
    public static final int SHIP_PORT_LINING_FACES = 4;
    public static final int SHIP_LID_FRAME_SUB_VOXELS = 2;
    public static final int SHIP_LID_BATTEN_SUB_VOXELS = 2;
    public static final int SHIP_LID_BATTEN_COUNT = 2;
    public static final String SHIP_PART_LADDERS = "Ladders";
    public static final String SHIP_PART_LADDER_RAILS = "LadderRails";
    public static final int SHIP_LADDER_RAIL_SUB_VOXELS = 2;
    public static final int SHIP_LADDER_INSET_SUB_VOXELS = 1;
    public static final int SHIP_HULL_LADDER_RECESS_SUB_VOXELS = 3;
    public static final int SHIP_HULL_LADDER_RUNG_SUB_VOXELS = 2;
    public static final String SHIP_PART_HULL_LADDER_BACKS = "HullLadderBacks";
    public static final String SHIP_PART_HULL_LADDERS = "HullLadders";
    public static final String SHIP_PART_BOARDING_LADDERS = "BoardingLadders";
    public static final String SHIP_PART_BOARDING_ROPES = "BoardingRopes";
    public static final String SHIP_PART_BOARDING_STEPS = "BoardingSteps";
    public static final int SHIP_BOARDING_STEP_SUB_VOXELS = 4;
    public static final int SHIP_BOARDING_OUTBOARD_SUB_VOXELS = 1;
    public static final String SHIP_PART_ROOFS = "Roofs";
    public static final String SHIP_TEXTURE_ROOF = "items/standard/Shingle";
    public static final int SHIP_ROOF_LAID = -1;
    public static final int SHIP_ROOF_CELL_STRIDE = 3;
    public static final int SHIP_ROOF_THICKNESS_SUB_VOXELS = 2;
    public static final String SHIP_PART_PORTHOLES = "Portholes";
    public static final int SHIP_PORTHOLE_FRAME_SUB_VOXELS = 1;
    public static final int SHIP_PORTHOLE_FILLET_SUB_VOXELS = 2;
    public static final int SHIP_MAX_ANCHORS = 4;
    public static final float SHIP_ANCHOR_LENGTH_PER_ANCHOR = 12f;
    public static final float SHIP_ANCHOR_SETBACK_SHARE = 0.15f;
    public static final int SHIP_ANCHOR_ARM_SUB_VOXELS = 6;
    public static final int SHIP_ANCHOR_FLUKE_SUB_VOXELS = 4;
    public static final int SHIP_ANCHOR_OUTBOARD_SUB_VOXELS = 4;
    public static final int SHIP_ANCHOR_SHANK_SUB_VOXELS = 16;
    public static final String SHIP_PART_ANCHOR = "Anchor";
    public static final String SHIPWRIGHT_PROBLEM_HELM_FLOOR = "The helm must stand on open floor";
    public static final int SHIP_WHEEL_RADIUS = 9;
    public static final int SHIP_WHEEL_HANDLE_REACH = 12;
    public static final int SHIP_WHEEL_HEIGHT = 16;
    public static final int SHIP_WHEEL_THICKNESS = 2;
    public static final String SHIP_PART_WHEEL_STAND = "WheelStand";
    public static final String SHIP_PART_WHEEL = "Wheel";
    public static final String SHIPWRIGHT_PROBLEM_CAPSTAN_FLOOR = "The capstan must stand on open floor";
    public static final int SHIP_CAPSTAN_DRUM_HEIGHT = 12;
    public static final int SHIP_CAPSTAN_BAR_REACH = 14;
    public static final String SHIP_PART_CAPSTAN = "Capstan";
    public static final String SHIP_PART_RUDDER = "Rudder";
    public static final int SHIP_RUDDER_DEPTH = 2;
    public static final int SHIP_RUDDER_HALF_THICKNESS = 3;
    public static final String SHIPWRIGHT_PROBLEM_FURNITURE_FLOOR = "Furniture must stand on open floor";
    public static final int SHIP_DOOR_FACING_TURN = 1;
    public static final String SHIPWRIGHT_PROBLEM_CARGO_FIT = "No room to stand ";
    public static final int SHIPWRIGHT_CARGO_CLAIM_PART = 0;
    public static final float[] SHIP_HINGE_SWING_SIGNS = { -1f, 1f, 1f, -1f };
    public static final int[] SHIP_HINGE_LONG_SIDE_SPINS = { 1, 0, 3, 2 };
    public static final int SHIP_PORT_LINING_LEVEL_FACES = 2;
    public static final int SHIP_BOARDING_RUNGS_PER_OCTANT = 2;
    public static final int SHIP_ROOF_CELL_FIELD_Z = 2;
    public static final int SHIP_BOW_ANCHORS = 2;
    public static final int SHIP_ANCHOR_ARM_THICKNESS_SUB_VOXELS = 2;
    public static final int SHIP_ANCHOR_STOCK_SUB_VOXELS = 2;
    public static final int SHIP_WHEEL_STAND_SUB_VOXELS = 2;
    public static final int SHIP_WHEEL_RIM_CORNER_SUB_VOXELS = 3;
    public static final int SHIP_CAPSTAN_DRUM_INSET_SUB_VOXELS = 3;
    public static final int SHIP_CAPSTAN_CAP_SUB_VOXELS = 2;

    // Shipwright Drive Branch
    public static final String SHIPWRIGHT_PROBLEM_ONE_PREFIX = "A ship carries only one: ";
    public static final String SHIPWRIGHT_PROBLEM_INBOARD_FLOOR = "An inboard motor stands on the bottom deck";
    public static final int SHIP_MAX_SCREWS = 3;
    public static final String SHIPWRIGHT_PROBLEM_SCREW_ROOM = "No room for another screw under the stern";
    public static final String SHIPWRIGHT_PROBLEM_OUTBOARD_EDGE = "An outboard motor hangs over an open deck's edge";
    public static final String SHIPWRIGHT_PROBLEM_FAN_FLOOR = "A fan stands on open floor under the open sky";
    public static final String SHIPWRIGHT_PROBLEM_ENVELOPE_DECK = "The envelope moors on the top deck's open floor";
    public static final String SHIPWRIGHT_PROBLEM_CONSOLE_FLOOR = "The console must stand on open floor";
    public static final int SHIP_CONSOLE_HEIGHT = 14;
    public static final int SHIP_CONSOLE_DESK_SUB_VOXELS = 4;
    public static final String SHIP_PART_CONSOLE = "Console";
    public static final String SHIP_PART_ENGINES = "Engines";
    public static final String SHIP_PART_OUTBOARD_MOUNTS = "OutboardMounts";
    public static final String SHIP_PART_FAN_PYLONS = "FanPylons";
    public static final int SHIP_SCREW_RADIUS_SUB_VOXELS = 7;
    public static final int SHIP_MOTOR_BLADE_SUB_VOXELS = 2;
    public static final String SHIP_PART_SCREW = "Screw";
    public static final int SHIP_SCREW_SPACING = 3;
    public static final int SHIP_ENGINE_OCTANTS = 2;
    public static final int SHIP_OUTBOARD_SHAFT_SUB_VOXELS = 2;
    public static final int SHIP_OUTBOARD_RADIUS_SUB_VOXELS = 7;
    public static final String SHIP_PART_OUTBOARD = "Outboard";
    public static final int SHIP_OUTBOARD_HEAD_SUB_VOXELS = 6;
    public static final String SHIP_PART_FAN = "Fan";
    public static final int SHIP_FAN_HUB_SUB_VOXELS = 4;
    public static final int SHIP_FAN_PYLON_OCTANTS = 6;
    public static final int SHIP_FAN_RADIUS_SUB_VOXELS = 28;
    public static final float SHIP_ENVELOPE_LENGTH_SHARE = 0.85f;
    public static final float SHIP_ENVELOPE_BEAM_SHARE = 1.2f;
    public static final float SHIP_ENVELOPE_MAX_RADIUS_SHARE = 0.2f;
    public static final int SHIP_ENVELOPE_CLEARANCE = 4;
    public static final String SHIP_PART_MOORING = "EnvelopeMooring";
    public static final String SHIP_PART_TETHERS = "Tethers";
    public static final int SHIP_ENVELOPE_MIN_TETHER_PAIRS = 2;
    public static final int SHIP_ENVELOPE_TETHER_SPACING = 24;
    public static final float SHIP_ENVELOPE_BELLY_SHARE = 0.7f;
    public static final String SHIP_PART_ENVELOPE = "Envelope";
    public static final int SHIP_CONSOLE_PEDESTAL_HALF_SUB_VOXELS = 2;
    public static final int SHIP_CONSOLE_PEDESTAL_INSET_SUB_VOXELS = 2;
    public static final int SHIP_CONSOLE_DESK_HALF_DEPTH_SUB_VOXELS = 3;
    public static final int SHIP_SCREW_HUB_CLEARANCE_BLADES = 2;
    public static final int SHIP_ENGINE_HEAD_SUB_VOXELS = 2;
    public static final int SHIP_ENGINE_HEAD_INSET_SUB_VOXELS = 3;
    public static final int SHIP_OUTBOARD_SHAFT_CLEARANCE_SHAFTS = 2;
    public static final int SHIP_FAN_BASE_SUB_VOXELS = 2;
    public static final int SHIP_MOORING_POST_TOP_OCTANTS = 2;

    // Shipwright Space Branch
    public static final String SHIPWRIGHT_PROBLEM_MACHINE_FLOOR = " stands on open floor";
    public static final String SHIPWRIGHT_PROBLEM_NOZZLE_ROOM = "Another thruster's nozzle already comes out there";
    public static final String SHIPWRIGHT_PROBLEM_GEAR_FLOOR =
            "Landing gear folds into the open floor of the bottom deck";
    public static final String SHIPWRIGHT_PROBLEM_LASER_FLOOR =
            "A laser turret stands on open floor under the open sky";
    public static final String SHIP_TEXTURE_ALUMINIUM = "items/standard/Aluminium";
    public static final String SHIP_TEXTURE_PLASTIC = "items/standard/WhitePlastic";
    public static final String SHIP_TEXTURE_GLOW = "items/standard/EnergyGlow";
    public static final String SHIP_PART_THRUSTER_ENGINE = "ThrusterEngine";
    public static final String SHIP_PART_THRUSTER = "Thruster";
    public static final int SHIP_NOZZLE_RINGS = 3;
    public static final int SHIP_NOZZLE_RING_SUB_VOXELS = 8;
    public static final int SHIP_NOZZLE_THROAT_HALF_SUB_VOXELS = 4;
    public static final int SHIP_NOZZLE_FLARE_SUB_VOXELS = 2;
    public static final int SHIP_NOZZLE_WALL_SUB_VOXELS = 2;
    public static final int SHIP_NOZZLE_HEIGHT_OCTANTS = 2;
    public static final int SHIP_DUCT_HALF_SUB_VOXELS = 3;
    public static final String SHIP_PART_GRAVITY_CAGE = "GravityDriveCage";
    public static final String SHIP_PART_GRAVITY_DRIVE = "GravityDrive";
    public static final int SHIP_GRAVITY_HEIGHT_SUB_VOXELS = 20;
    public static final int SHIP_GRAVITY_PLATE_SUB_VOXELS = 2;
    public static final int SHIP_GRAVITY_CORE_INSET_SUB_VOXELS = 4;
    public static final String SHIP_PART_LIFE_SUPPORT_CABINET = "LifeSupportCabinet";
    public static final String SHIP_PART_LIFE_SUPPORT = "LifeSupport";
    public static final int SHIP_LIFE_CABINET_HEIGHT_SUB_VOXELS = 14;
    public static final int SHIP_LIFE_TANK_HEIGHT_SUB_VOXELS = 18;
    public static final int SHIP_LIFE_TANK_INSET_SUB_VOXELS = 2;
    public static final int SHIP_LIFE_TANK_GAP_SUB_VOXELS = 1;
    public static final String SHIP_PART_SHIELD_COILS = "ShieldCoils";
    public static final String SHIP_PART_SHIELD = "ShieldGenerator";
    public static final int SHIP_SHIELD_BASE_SUB_VOXELS = 3;
    public static final int SHIP_SHIELD_COLUMN_HALF_SUB_VOXELS = 2;
    public static final int SHIP_SHIELD_HEIGHT_SUB_VOXELS = 20;
    public static final int SHIP_SHIELD_COIL_COUNT = 3;
    public static final int SHIP_SHIELD_COIL_PITCH_SUB_VOXELS = 5;
    public static final int SHIP_SHIELD_COIL_HALF_SUB_VOXELS = 5;
    public static final String SHIP_PART_GEAR_HOUSING = "LandingGearHousing";
    public static final String SHIP_PART_GEAR = "LandingGear";
    public static final int SHIP_GEAR_HOUSING_SUB_VOXELS = 4;
    public static final int SHIP_GEAR_HOUSING_INSET_SUB_VOXELS = 2;
    public static final int SHIP_GEAR_PIVOT_SUB_VOXELS = 4;
    public static final int SHIP_GEAR_REACH_SUB_VOXELS = 24;
    public static final int SHIP_GEAR_LEG_HALF_SUB_VOXELS = 2;
    public static final int SHIP_GEAR_FOOT_SUB_VOXELS = 2;
    public static final int SHIP_GEAR_FOOT_HALF_HEIGHT_SUB_VOXELS = 3;
    public static final int SHIP_GEAR_FOOT_HALF_WIDTH_SUB_VOXELS = 6;
    public static final float SHIP_GEAR_FOLD_DEGREES = 90f;
    public static final String SHIP_PART_NAVIGATION_PEDESTAL = "NavigationPedestal";
    public static final String SHIP_PART_NAVIGATION_LAMP = "NavigationLamp";
    public static final String SHIP_PART_NAVIGATION = "NavigationTable";
    public static final int SHIP_NAVIGATION_PEDESTAL_HALF_SUB_VOXELS = 4;
    public static final int SHIP_NAVIGATION_HEIGHT_SUB_VOXELS = 12;
    public static final int SHIP_NAVIGATION_TOP_SUB_VOXELS = 3;
    public static final int SHIP_NAVIGATION_LAMP_HALF_SUB_VOXELS = 8;
    public static final String SHIP_PART_LASER_MOUNT = "LaserMount";
    public static final String SHIP_PART_LASER = "Laser";
    public static final int SHIP_LASER_BASE_INSET_SUB_VOXELS = 1;
    public static final int SHIP_LASER_BASE_SUB_VOXELS = 3;
    public static final int SHIP_LASER_POST_HALF_SUB_VOXELS = 3;
    public static final int SHIP_LASER_PIVOT_SUB_VOXELS = 14;
    public static final int SHIP_LASER_HEAD_HALF_SUB_VOXELS = 5;
    public static final int SHIP_LASER_HEAD_HALF_HEIGHT_SUB_VOXELS = 3;
    public static final int SHIP_LASER_BARREL_SUB_VOXELS = 14;
    public static final int SHIP_LASER_BARREL_OFFSET_SUB_VOXELS = 3;
    public static final String SHIP_PART_RAMP = "Ramp";
    public static final int SHIP_RAMP_THICKNESS_SUB_VOXELS = 4;
    public static final float SHIP_RAMP_OPEN_DEGREES = 30f;

    // Shipwright Style Branch
    public static final int SHIP_STYLE_HULL_BANDS = 4;
    public static final int SHIP_BAND_BOUND_BOTTOM = 0;
    public static final int SHIP_BAND_BOUND_WATERLINE = 1;
    public static final int SHIP_BAND_BOUND_BAND_TOP = 2;
    public static final int SHIP_BAND_BOUND_DECK = 3;
    public static final int SHIP_BAND_BOUND_TOP = 4;

    // Ship Style Slot
    public static final String[] SHIP_STYLE_BAND_SUFFIXES = {
            "Bottom", "Band", "Topsides", "Upperworks", "", "", "", "", "", "", "", "", "", "" };

    // Ship Weight Utility
    public static final float SHIP_ENVELOPE_SKIN_MASS = 0.002f;

    // Shipwright Compile Branch
    public static final String SHIPWRIGHT_PROBLEM_NO_HULL = "Draw the bottom deck first";
    public static final int SHIP_HEADROOM = 6;
    public static final String SHIPWRIGHT_TEXT_DECK = "Deck ";
    public static final String SHIPWRIGHT_PROBLEM_DECK_EMPTY = " is empty: draw it or remove it";
    public static final String SHIPWRIGHT_PROBLEM_DECK_FLOATING = " has a piece not resting on the deck below it";
    public static final float SHIP_DRAFT_SHARE = 0.45f;
    public static final float SHIP_DRAFT_BEAM_SHARE = 0.4f;
    public static final String SHIPWRIGHT_PROBLEM_SINKS = "Too heavy: the sea would come over her side";
    public static final String SHIPWRIGHT_PROBLEM_OPENING_SUBMERGED = "A door or window lies under the waterline";
    public static final float SHIP_BALLAST_DENSITY = 2.6f;
    public static final float SHIP_MIN_WATERLINE_LENGTH = 3f;
    public static final String SHIPWRIGHT_PROBLEM_TOO_SHORT = "Too short to sail: draw her longer";
    public static final float SHIP_MIN_LENGTH_BEAM_RATIO = 2f;
    public static final String SHIPWRIGHT_PROBLEM_TOO_ROUND = "Too round to sail: make her twice as long as broad";
    public static final float SHIP_MAX_ENTRY_DEGREES = 60f;
    public static final String SHIPWRIGHT_PROBLEM_TOO_BLUNT = "Her bow is too blunt to cut the water";
    public static final float DEFAULT_VEHICLE_SWAY_DRAG = 0.1f;
    public static final float DEFAULT_VEHICLE_HEAVE_DRAG = 0.4f;
    public static final float DEFAULT_VEHICLE_FLOOD_RATE = 0.06f;
    public static final float DEFAULT_VEHICLE_PUMP_RATE = 0.002f;
    public static final float DEFAULT_VEHICLE_SAIL_FORCE = 20f;
    public static final float DEFAULT_VEHICLE_BRACE_LIMIT_DEGREES = 50f;
    public static final float DEFAULT_VEHICLE_BRACE_RATE_DEGREES = 8f;
    public static final float DEFAULT_VEHICLE_HOIST_SECONDS = 6f;
    public static final float DEFAULT_VEHICLE_RUDDER_LIMIT_DEGREES = 35f;
    public static final float DEFAULT_VEHICLE_RUDDER_RATE_DEGREES = 15f;
    public static final float DEFAULT_VEHICLE_RUDDER_FORCE = 3f;
    public static final float DEFAULT_VEHICLE_MOTOR_FORCE = 40f;
    public static final float DEFAULT_VEHICLE_ENVELOPE_LIFT = 0.25f;
    public static final float DEFAULT_VEHICLE_ANCHOR_HOLD = 0.6f;
    public static final float DEFAULT_VEHICLE_ANCHOR_REACH = 48f;

    // Shipwright Survey Branch
    public static final float SHIPWRIGHT_BREEZE_WIND = WeatherSetting.DEFAULT_SEASON_BASE_WIND_SPEED;
    public static final float SHIPWRIGHT_GALE_WIND = WeatherSetting.DEFAULT_SEASON_BASE_WIND_SPEED * 2.5f;
    public static final float SHIPWRIGHT_STABILITY_STEP_DEGREES = 5f;
    public static final float SHIPWRIGHT_STABILITY_MAX_DEGREES = 90f;

    // Shipwright Draft Branch
    public static final int SHIPWRIGHT_INK_SCALE = 4;
    public static final int SHIPWRIGHT_INK_SHELL = 0x2A2018FF;
    public static final int SHIPWRIGHT_INK_FLOOR = 0xC8A876C0;
    public static final int SHIPWRIGHT_INK_BELOW = 0x1F3A6850;
    public static final int SHIPWRIGHT_INK_ABOVE = 0x8A2B2040;
    public static final int SHIPWRIGHT_INK_WAIST = 0x3B2A1EA0;
    public static final int SHIPWRIGHT_INK_ROOF = 0x5B6170C0;
    public static final int SHIPWRIGHT_INK_WALL = 0x6B4426FF;
    public static final int SHIPWRIGHT_INK_HALF_WALL = 0xA07A50FF;
    public static final int SHIPWRIGHT_INK_RAILING = 0x7A5230FF;
    public static final int SHIPWRIGHT_INK_LIP = 0x9C7A56FF;
    public static final int SHIPWRIGHT_INK_HATCH = 0x8C6A3EFF;
    public static final int SHIPWRIGHT_INK_GRATE = 0x6B5233FF;
    public static final int SHIPWRIGHT_INK_GLASS_FLOOR = 0x7FC8E8FF;
    public static final int SHIPWRIGHT_INK_STAIRS = 0x3E7A3AFF;
    public static final int SHIPWRIGHT_INK_RAIL = 0x4A3020FF;
    public static final int SHIPWRIGHT_INK_PLATFORM = 0x5E4630FF;
    public static final int SHIPWRIGHT_INK_WELL = 0x2A201850;
    public static final int SHIPWRIGHT_INK_PICKED_MAST = 0xE0B030FF;
    public static final int SHIPWRIGHT_INK_MAST = 0x101010FF;
    public static final int SHIPWRIGHT_GAUGE_X = 1;
    public static final int SHIPWRIGHT_GAUGE_WIDTH = 2;
    public static final int SHIPWRIGHT_GAUGE_MARGIN = 2;
    public static final int SHIPWRIGHT_INK_GAUGE_FRAME = 0x2A2018FF;
    public static final int SHIPWRIGHT_INK_GAUGE_EMPTY = 0xE8DCC0C0;
    public static final int SHIPWRIGHT_INK_GAUGE_WATER = 0x2E6EA8FF;
    public static final int SHIPWRIGHT_INK_HIGHLIGHT = 0xFF7A1AFF;
    public static final int SHIPWRIGHT_INK_GHOST = 0x52B8F0A0;
    public static final int SHIPWRIGHT_INK_GHOST_BLOCKED = 0xD03030A0;
    public static final int SHIPWRIGHT_INK_BOARDING = 0xA8823EFF;
    public static final int SHIPWRIGHT_INK_LADDER = 0x5A8A3AFF;
    public static final int SHIPWRIGHT_INK_WINDOW = 0x7FC8E8FF;
    public static final int SHIPWRIGHT_INK_PANE = 0xEAF6FFFF;
    public static final int SHIPWRIGHT_INK_OUTLINE = 0x2A1A10C0;
    public static final int SHIPWRIGHT_INK_FACING = 0xF2C230FF;
    public static final int SHIPWRIGHT_INK_DOOR = 0xB0302AFF;
    public static final int SHIPWRIGHT_INK_FITTING = 0xD07A1EFF;
    public static final int SHIPWRIGHT_INK_ENVELOPE = 0xB8C4CCFF;
    public static final int SHIPWRIGHT_INK_MACHINE = 0x3A5A7AFF;
    public static final int SHIPWRIGHT_INK_CANNON = 0x454A52FF;
    public static final int SHIPWRIGHT_INK_FURNITURE = 0x7A4C9AFF;
    public static final int SHIPWRIGHT_INK_STAIR_LOW = 0x8CCB72FF;
    public static final int SHIPWRIGHT_INK_STAIR_HIGH = 0x2E5E2AFF;
    public static final int SHIPWRIGHT_INK_TREAD = 0x1E3A1AFF;
    public static final int SHIPWRIGHT_INK_RUNG = 0x2E3A1EFF;
    public static final int SHIPWRIGHT_INK_GRATING = 0x4A3220FF;
    public static final int SHIPWRIGHT_INK_HINGE = 0x1A1008FF;
    public static final int SHIPWRIGHT_VIEW_SUB_VOXELS = 4;
    public static final int SHIPWRIGHT_COLOR_SEA = 0x4F86B060;
    public static final int SHIPWRIGHT_COLOR_CARGO = 0x7A4C9AFF;
    public static final int SHIPWRIGHT_COLOR_WATERLINE = 0x2E7BC8FF;
    public static final float SHIPWRIGHT_SAIL_PLAN_SHARE = 0.7f;
    public static final int SHIPWRIGHT_COLOR_SAIL_PLAN = 0xC4B48CB0;
    public static final float SHIPWRIGHT_VIEW_SHADE_FAR = 0.55f;
    public static final int SHIPWRIGHT_GAUGE_FRAME_TEXELS = 2;
    public static final int SHIPWRIGHT_INK_RUNG_PITCH = 2;
    public static final int SHIPWRIGHT_INK_GRATING_PITCH = 2;

    // Shipwright Library Branch
    public static final String SHIPWRIGHT_STATUS_SAVE_FAILED = "The ship could not be written";

    // Ship Blueprint Arpg Utility
    public static final int SHIP_PLACE_FIELDS = 2;
    public static final String[] SHIP_MACHINE_KEYS = { "inboard_motors", "outboard_motors", "fans", "envelopes",
            "thrusters", "gravity_drives", "life_supports", "shields", "landing_gear", "navigation_tables", "lasers" };
    public static final String SHIP_BLUEPRINT_KEY_STYLE = "style";
    public static final String SHIP_BLUEPRINT_KEY_DECKS = "decks";
    public static final String SHIP_BLUEPRINT_KEY_OUTLINE = "outline";
    public static final String SHIP_BLUEPRINT_KEY_START = "start";
    public static final String SHIP_BLUEPRINT_KEY_PORT_OUTLINE = "port_outline";
    public static final String SHIP_BLUEPRINT_KEY_WAISTS = "waists";
    public static final String SHIP_BLUEPRINT_KEY_ROOFS = "roofs";
    public static final String SHIP_BLUEPRINT_KEY_WALLS = "walls";
    public static final String SHIP_BLUEPRINT_KEY_HALF_WALLS = "half_walls";
    public static final String SHIP_BLUEPRINT_KEY_RAILINGS = "railings";
    public static final String SHIP_BLUEPRINT_KEY_LIPS = "lips";
    public static final String SHIP_BLUEPRINT_KEY_DOORS = "doors";
    public static final String SHIP_BLUEPRINT_KEY_WINDOWS = "windows";
    public static final String SHIP_BLUEPRINT_KEY_HATCHES = "hatches";
    public static final String SHIP_BLUEPRINT_KEY_GRATES = "grates";
    public static final String SHIP_BLUEPRINT_KEY_GLASS_FLOORS = "glass_floors";
    public static final String SHIP_BLUEPRINT_KEY_GUN_PLATFORMS = "gun_platforms";
    public static final String SHIP_BLUEPRINT_KEY_STAIRS = "stairs";
    public static final String SHIP_BLUEPRINT_KEY_LADDERS = "ladders";
    public static final String SHIP_BLUEPRINT_KEY_BOARDING_LADDERS = "boarding_ladders";
    public static final String SHIP_BLUEPRINT_KEY_RAMPS = "ramps";
    public static final String SHIP_BLUEPRINT_KEY_FURNITURE = "furniture";
    public static final String SHIP_BLUEPRINT_KEY_CELL = "cell";
    public static final String SHIP_BLUEPRINT_KEY_HELM = "helm";
    public static final String SHIP_BLUEPRINT_KEY_CONSOLE = "console";
    public static final String SHIP_BLUEPRINT_KEY_CAPSTAN = "capstan";
    public static final String SHIP_BLUEPRINT_KEY_X = "x";
    public static final String SHIP_BLUEPRINT_KEY_MASTS = "masts";
    public static final String SHIP_BLUEPRINT_KEY_FURNISHING = "furnishing";
    public static final String SHIP_BLUEPRINT_KEY_DISPLAY_NAME = "display_name";
    public static final int SHIP_PLACE_FIELD_SPIN = 2;
    public static final int SHIP_CELL_FIELD_Z = 2;

    // Shipwright Edit Branch
    public static final String SOUND_CUE_SHIPWRIGHT_PLACE = "shipwright/Place";
    public static final String SOUND_CUE_SHIPWRIGHT_REFUSED = "shipwright/Refused";
    public static final String SHIPWRIGHT_PROBLEM_OFF_DECK = "Set it down on this deck";
    public static final String SHIPWRIGHT_STATUS_REMOVED = "Took away ";
    public static final String SHIPWRIGHT_STATUS_PICKED_UP = "Picked up, set it down anywhere: ";
    public static final String SHIPWRIGHT_PROBLEM_MAST_ROOM = "A mast needs the hull under it, clear of the others";
    public static final String SHIPWRIGHT_PROBLEM_OCCUPIED = "Something already stands there";
    public static final String SHIPWRIGHT_PROBLEM_ONE_HELM = "A ship is steered from a helm or a console, not both";
    public static final String SHIPWRIGHT_PROBLEM_MAST_ENVELOPE =
            "She hangs from an envelope: take it down before stepping a mast";
    public static final String SHIPWRIGHT_PROBLEM_RAMP_LIFT =
            "A ramp needs a ship that flies: fit thrusters or an envelope first";
    public static final String SHIPWRIGHT_PROBLEM_ENVELOPE_MAST =
            "She carries masts: take them down before fitting an envelope";
    public static final String SHIPWRIGHT_PROBLEM_LOCKED = "Locked: needs ";
    public static final String SHIPWRIGHT_REFUSAL_DECKS_FULL = "No more decks can be laid";
    public static final String SHIPWRIGHT_REFUSAL_LAST_DECK = "A ship needs at least one deck";
    public static final String SHIPWRIGHT_STATUS_STYLED = "Dressed in ";
    public static final String SHIPWRIGHT_STATUS_DESIGNED = "Laid ";

    // Shipwright Preview Branch
    public static final int SHIPWRIGHT_PREVIEW_SPAN_OCTANTS = 4;
    public static final int SHIPWRIGHT_PREVIEW_MAST_OCTANTS = 12;
    public static final int SHIPWRIGHT_PREVIEW_ORIGIN_SUB_VOXELS = 16;
    public static final int[] SHIPWRIGHT_PREVIEW_BAND_SUB_VOXELS = { 8, 3, 10, 7 };
    public static final int SHIPWRIGHT_PREVIEW_PLATFORM_TOP = 2;
    public static final int SHIPWRIGHT_PREVIEW_STAIR_TOP_OFFSET = 2;
    public static final int SHIPWRIGHT_PREVIEW_ENGINE_SETBACK_OCTANTS = 2;
    public static final int SHIPWRIGHT_PREVIEW_OUTBOARD_DECK_LENGTH_OCTANTS = 3;
    public static final int SHIPWRIGHT_PREVIEW_OUTBOARD_DECK_OCTANTS = 2;
    public static final int SHIPWRIGHT_PREVIEW_ENVELOPE_RADIUS_DIVISOR = 4;
    public static final int SHIPWRIGHT_PREVIEW_TETHER_Z_BIT = 2;
    public static final int SHIPWRIGHT_PREVIEW_STYLE_DECK_SUB_VOXELS = 2;
    public static final int SHIPWRIGHT_PREVIEW_STYLE_SPAR_HALF_SUB_VOXELS = 2;
    public static final int SHIPWRIGHT_PREVIEW_STYLE_SPAR_DIVISOR = 4;
    public static final int SHIPWRIGHT_PREVIEW_STYLE_SAIL_FOOT_DIVISOR = 3;
    public static final int SHIPWRIGHT_PREVIEW_STYLE_SAIL_HEAD_SUB_VOXELS = 4;

    // Save Library
    public static final String SHIP_DESIGN_SAVE_DIRECTORY = "Designs";

    // Ship Design Dialog System
    public static final String SHIP_DESIGN_MENU_DESIGNS = "Easel/Designs";
    public static final String SHIP_DESIGN_TEXT_NONE_KEPT = "No designs kept yet";
    public static final int SHIP_DESIGN_ENTRY_DESIGN_LIST = 0;
    public static final String SHIP_DESIGN_TEMPLATE_DESIGN_ROW = "Easel/easel_design_row";
    public static final String SHIP_DESIGN_ELEMENT_DESIGN_ROW_LABEL = "easel_design_row_label";
    public static final String SHIP_DESIGN_MENU_CONFIRM = "Easel/Confirm";
    public static final String SHIP_DESIGN_NAME_UNNAMED = "Unnamed design - click to name";
    public static final String SHIP_DESIGN_TEXT_UNSAVED_CHANGES = " has unsaved changes. Save it first?";
    public static final String SHIP_DESIGN_MENU_NOTICE = "Easel/Notice";
    public static final int SHIPWRIGHT_ENTRY_DIALOG_MESSAGE = 0;

    // Ship Design Render System
    public static final String SHIPWRIGHT_MESH_QUAD = "shipwright/ShipwrightQuad";
    public static final String SHIPWRIGHT_FBO = "ShipwrightScene";
    public static final float SHIPWRIGHT_MODE_TABLE = 0f;
    public static final float SHIPWRIGHT_MODE_CANVAS = 3f;
    public static final String SHIPWRIGHT_MATERIAL_PAPER = "shipwright/ShipwrightPaperMaterial";
    public static final String SHIPWRIGHT_UNIFORM_MODE = "u_mode";
    public static final int SHIPWRIGHT_LAYER = 9;
    public static final String SHIPWRIGHT_UNIFORM_VIEW_RECT = "u_viewRect";
    public static final int SHIPWRIGHT_DEPTH_TABLE = 0;
    public static final int SHIP_DESIGN_ENTRY_CANVAS = 0;
    public static final String SHIPWRIGHT_UNIFORM_INK_TEXTURE = "u_inkTexture";
    public static final String SHIPWRIGHT_UNIFORM_CONTENT_RECT = "u_contentRect";
    public static final String SHIPWRIGHT_UNIFORM_INK_RECT = "u_inkRect";
    public static final String SHIPWRIGHT_UNIFORM_CELLS = "u_cells";
    public static final String SHIPWRIGHT_UNIFORM_CURSOR = "u_cursor";
    public static final int SHIPWRIGHT_DEPTH_PAPER = 1;

    // Ship Design System
    public static final Color SHIPWRIGHT_PICKED_TOOL_COLOR = new Color(1f, 0.78f, 0.38f, 1f);
    public static final String SHIP_DESIGN_MENU_EASEL = "Easel/Easel";
    public static final int SHIP_DESIGN_SWATCHES_PER_ROW = 16;
    public static final int SHIP_DESIGN_ENTRY_SWATCHES = 5;
    public static final String SHIP_DESIGN_TEMPLATE_SWATCH_ROW = "Easel/easel_swatch_row";
    public static final String SHIP_DESIGN_TEMPLATE_SWATCH = "Easel/easel_swatch";
    public static final int SHIP_NAME_MAX_LENGTH = 24;
    public static final float SHIPWRIGHT_CURSOR_REPEAT_INTERVAL = 0.05f;
    public static final float SHIPWRIGHT_CURSOR_REPEAT_DELAY = 0.3f;
    public static final int SHIP_DESIGN_ENTRY_NAME = 1;
    public static final int SHIP_DESIGN_ENTRY_STATUS = 2;
    public static final int SHIP_DESIGN_ENTRY_HINT = 3;
    public static final String SHIP_DESIGN_TEXT_HINT =
            "Left paints with the tool, right erases; Q/F turns the brush, Page Up/Down sizes it";
    public static final int SHIP_DESIGN_ENTRY_INSPECT = 4;
    public static final int SHIP_DESIGN_ENTRY_COLOR = 8;
    public static final String SHIPWRIGHT_NAME_CARET = "|";
    public static final String SHIPWRIGHT_NAME_DIRTY = " *";
    public static final String SHIPWRIGHT_TEXT_SEPARATOR = "  |  ";
    public static final String SHIP_DESIGN_TEXT_TEXEL = "Texel ";
    public static final String SHIPWRIGHT_TEXT_COMMA = ", ";
    public static final String SHIP_DESIGN_TEXT_COLOR = "Colour ";
    public static final String SHIP_DESIGN_TEXT_BRUSH = "Brush ";
    public static final int SHIP_DESIGN_ENTRY_TOOLS = 7;
    public static final int SHIP_DESIGN_ENTRY_LAYERS = 6;
    public static final String SHIP_DESIGN_TEXT_LAYER_HIDDEN = " (hidden)";
    public static final String SHIP_DESIGN_TEMPLATE_LAYER_ROW = "Easel/easel_layer_row";
    public static final String SHIP_DESIGN_ELEMENT_LAYER_EYE = "easel_layer_row_eye";
    public static final String SHIP_DESIGN_ELEMENT_LAYER_PICK = "easel_layer_row_pick";
    public static final String SHIP_DESIGN_ELEMENT_LAYER_LABEL = "easel_layer_row_label";

    // Shipwright Catalogue System
    public static final int SHIPWRIGHT_ENTRY_CATALOGUE = 14;
    public static final int SHIPWRIGHT_CATALOGUE_COLUMNS = 8;
    public static final String SHIPWRIGHT_TEMPLATE_CATALOGUE_ROW = "Shipwright/shipwright_catalogue_row";
    public static final String SHIPWRIGHT_TEMPLATE_CATALOGUE_HEADING = "Shipwright/shipwright_catalogue_heading";
    public static final String SHIPWRIGHT_ELEMENT_CATALOGUE_HEADING_LABEL = "shipwright_catalogue_heading_label";
    public static final String SHIPWRIGHT_TEMPLATE_CATALOGUE_TEXT = "Shipwright/shipwright_catalogue_text";
    public static final String SHIPWRIGHT_TEMPLATE_CATALOGUE_ITEM = "Shipwright/shipwright_catalogue_item";
    public static final String SHIPWRIGHT_ELEMENT_CATALOGUE_LABEL = "shipwright_catalogue_item_label";
    public static final String SHIPWRIGHT_ELEMENT_CATALOGUE_ICON = "shipwright_catalogue_item_icon";

    // Shipwright Dialog System
    public static final String SHIPWRIGHT_MENU_SHIPS = "Shipwright/Ships";
    public static final String SHIPWRIGHT_STATUS_NONE_KEPT = "No ships are kept here yet";
    public static final int SHIPWRIGHT_ENTRY_SHIP_LIST = 0;
    public static final String SHIPWRIGHT_TEMPLATE_SHIP_ROW = "Shipwright/shipwright_ship_row";
    public static final String SHIPWRIGHT_ELEMENT_SHIP_ROW_LABEL = "shipwright_ship_row_label";
    public static final String SHIPWRIGHT_MENU_DESIGN = "Shipwright/Design";
    public static final String SHIPWRIGHT_TEXT_LAY = "Lay ";
    public static final String SHIPWRIGHT_TEXT_ON_CLOTH = " on the sails or the flag?";
    public static final String SHIPWRIGHT_MENU_CONFIRM = "Shipwright/Confirm";
    public static final String SHIPWRIGHT_NAME_UNNAMED_SHIP = "This ship";
    public static final String SHIPWRIGHT_TEXT_UNSAVED_CHANGES = " has unsaved changes. Save them before going on?";
    public static final String SHIPWRIGHT_MENU_NOTICE = "Shipwright/Notice";

    // Shipwright Render System
    public static final float SHIPWRIGHT_MODE_SHEET = 1f;
    public static final float SHIPWRIGHT_MODE_CARD = 2f;
    public static final int SHIPWRIGHT_ENTRY_SIDE = 1;
    public static final int SHIPWRIGHT_ENTRY_TOP = 2;
    public static final int SHIPWRIGHT_ENTRY_SHEET = 0;
    public static final String SHIPWRIGHT_UNIFORM_MIRROR = "u_mirror";
    public static final float SHIPWRIGHT_CARD_MARGIN = 0.06f;
    public static final float SHIPWRIGHT_ICON_ZOOM = 1.3f;
    public static final int SHIPWRIGHT_DEPTH_ICON = 0;

    // Shipwright System
    public static final String SHIPWRIGHT_MENU_TABLE = "Shipwright/Table";
    public static final String SHIPWRIGHT_MENU_LEAVE = "Shipwright/Leave";
    public static final int SHIPWRIGHT_ENTRY_NAME = 3;
    public static final int SHIPWRIGHT_ENTRY_STATUS = 4;
    public static final int SHIPWRIGHT_ENTRY_TOOL = 5;
    public static final int SHIPWRIGHT_ENTRY_DECK = 6;
    public static final int SHIPWRIGHT_ENTRY_INSPECT = 7;
    public static final int SHIPWRIGHT_ENTRY_CATALOGUE_TITLE = 15;
    public static final String SHIPWRIGHT_NAME_UNNAMED = "Unnamed ship - click to name";
    public static final String[] SHIPWRIGHT_HINTS = {
            "Decks, waists and roofs both sides or one; glass floors the bottom waist, take it up for a diving bay",
            "What you fit is what she can do: motors and fans push, an envelope or thrusters lift, thrusters "
                    + "reach space",
            "Pick a style to dress the whole ship, or a design for its sails or its flag",
            "Step a mast on the centre line; its height, sails and rigging follow from the hull",
            "Pick an item below and set it down; a cannon stands on a gun platform set in Fittings" };
    public static final String SHIPWRIGHT_TEXT_OF = " of ";
    public static final String SHIPWRIGHT_TEXT_UNDER_WATER = "  (under water)";
    public static final String SHIPWRIGHT_TEXT_ABOVE_WATER = "  (above water)";
    public static final String SHIPWRIGHT_TEXT_DASH = "  -  ";
    public static final String SHIPWRIGHT_TEXT_LEFT_CLICK = " / left click";
    public static final String SHIPWRIGHT_TEXT_PICKS_UP = " picks it up";
    public static final String SHIPWRIGHT_TEXT_RIGHT_CLICK = " / right click";
    public static final String SHIPWRIGHT_TEXT_TAKES_AWAY = " takes it away";
    public static final String SHIPWRIGHT_TEXT_PAINTS = " paints";
    public static final String SHIPWRIGHT_TEXT_ERASES = " erases";
    public static final String SHIPWRIGHT_TEXT_GOES_ON_CLOTH = ": goes on the sails or the flag";
    public static final String SHIPWRIGHT_TEXT_DRESSES = ": dresses the whole ship";
    public static final String SHIPWRIGHT_TEXT_NOTHING_IN_HAND = "Pick something from the catalogue";
    public static final String SHIPWRIGHT_TEXT_NEW_MAST = "New mast";
    public static final String SHIPWRIGHT_TEXT_SETS_DOWN = " sets it down";
    public static final String[] SHIPWRIGHT_FACINGS = { "facing forward", "facing starboard", "facing aft",
            "facing port" };
    public static final String SHIPWRIGHT_TEXT_BLOCKS = " blocks";
    public static final String SHIPWRIGHT_TEXT_SAILS = " sails";
    public static final String SHIPWRIGHT_TEXT_NEST = "crow's nest";
    public static final String SHIPWRIGHT_TEXT_NO_MASTS = "no masts yet: set one on the centre line";
    public static final String SHIPWRIGHT_TEXT_NO_CATALOGUE = "nothing to choose: draw straight onto the sheet";
    public static final String SHIPWRIGHT_TEXT_TO_CHOOSE = " to choose";
    public static final String SHIPWRIGHT_TEXT_SLASH = " / ";
    public static final String SHIPWRIGHT_TEXT_CHOOSES = " choose";
    public static final String SHIPWRIGHT_TEXT_TURNS = " turn";
    public static final int SHIPWRIGHT_ENTRY_TABS = 16;
    public static final int SHIPWRIGHT_ENTRY_WATER = 8;
    public static final String SHIPWRIGHT_TEXT_NOT_AFLOAT = "Not afloat";
    public static final int SHIPWRIGHT_ENTRY_BUOYANCY = 9;
    public static final String SHIPWRIGHT_FORMAT_WEIGHT = "Weighs %.0f t";
    public static final int SHIPWRIGHT_ENTRY_STABILITY = 10;
    public static final int SHIPWRIGHT_ENTRY_SPEED = 11;
    public static final String SHIPWRIGHT_FORMAT_WATER = "Waterline %.1f up, %.1f to spare";
    public static final String SHIPWRIGHT_FORMAT_BUOYANCY = "%.0f t, %.0f t ballast; floats %.0f%% more";
    public static final String SHIPWRIGHT_FORMAT_SPEED = "Top speed %.1f in a breeze, %.1f in a gale";
    public static final String SHIPWRIGHT_FORMAT_LIFT = "Lifts %.0f t, weighs %.0f t";
    public static final String SHIPWRIGHT_FORMAT_GROUNDED = "Too heavy to fly: lifts %.0f t, weighs %.0f t";
    public static final String SHIPWRIGHT_FORMAT_LIFT_SHARES = "Gas lifts %.0f t, thrusters %.0f t";
    public static final String SHIPWRIGHT_TEXT_SPACE_THRUST = "Space: needs thrusters that lift her alone";
    public static final String SHIPWRIGHT_TEXT_SPACE_AIR = "Space: close the hull, or add shield and air";
    public static final String SHIPWRIGHT_TEXT_SPACE_SEALED = "Space: ready, her hull is closed";
    public static final String SHIPWRIGHT_TEXT_SPACE_SHIELDED = "Space: ready under her shield";
    public static final String SHIPWRIGHT_FORMAT_LEGS = "Lands on %d legs";
    public static final String SHIPWRIGHT_TEXT_RAMP_LEGS = "Her ramp needs landing gear to open";
    public static final String SHIPWRIGHT_TEXT_NO_LEGS = "No landing gear: she lands on her belly";
    public static final int SHIPWRIGHT_ENTRY_SIZE = 12;
    public static final String SHIPWRIGHT_FORMAT_SIZE = "%s, %.1f x %.1f blocks, %d decks, %d sails";
    public static final int SHIPWRIGHT_ENTRY_TRIANGLES = 13;
    public static final String SHIPWRIGHT_FORMAT_TRIANGLES = "Triangles %d of %d";
    public static final String SHIPWRIGHT_TEXT_CAPSIZES = "Capsizes! Too tall or too narrow";
    public static final float SHIPWRIGHT_TENDER_DEGREES = 30f;
    public static final String SHIPWRIGHT_FORMAT_TENDER = "Tender: rights herself only to %.0f deg";
    public static final String SHIPWRIGHT_FORMAT_STABLE = "Stable: rights herself to %.0f deg";

    // Yard Instance
    public static final int SHIPYARD_STROKES_PER_COURSE = 3;

    // Shipyard Loader
    public static final String SHIPYARD_PATH = "shipyards";

    // Shipyard Builder
    public static final String SHIPYARD_KEY_STAGES = "stages";
    public static final String SHIPYARD_KEY_CATEGORY = "category";
    public static final String SHIPYARD_KEY_TITLE = "title";
    public static final String SHIPYARD_KEY_FRAME = "frame";
    public static final String SHIPYARD_KEY_WIDTH = "width_meters";
    public static final float SHIPYARD_BONE_WIDTH = 0.4f;
    public static final String SHIPYARD_KEY_SPACING = "spacing_meters";
    public static final float SHIPYARD_BONE_SPACING = 2.75f;
    public static final String SHIPYARD_KEY_TEXTURE = "texture";
    public static final String SHIPYARD_KEY_PARTS = "parts";

    // Shipyard Plan Branch
    public static final int SHIPYARD_RAISE_BLOCKS = 6;
    public static final String SHIPYARD_VEHICLE_PREFIX = "yard/";
    public static final float SHIPYARD_KILOGRAMS_PER_TONNE = 1000f;
    public static final float SHIPYARD_COST_SHARE = 120f;
    public static final int SHIPYARD_CUT_LENGTH_SUB_VOXELS = 64;
    public static final int SHIPYARD_CUT_LAYER_SUB_VOXELS = 8;
    public static final int SHIPYARD_CUT_BOXES = 6;
    public static final float SHIPYARD_ROPE_KILOGRAMS = 0.05f;
    public static final float SHIPYARD_COURSES_WANTED = 100f;
    public static final float SHIPYARD_LOAD_KILOGRAMS_MIN = 2f;
    public static final float SHIPYARD_LOAD_KILOGRAMS_MAX = 40f;
    public static final String SHIPYARD_CRADLE_TEXTURE = SHIP_TEXTURE_HULL;
    public static final int SHIPYARD_SORT_PIECE_MASK = 0xFFFF;
    public static final int SHIPYARD_SORT_ROLE_SHIFT = 16;
    public static final int SHIPYARD_SORT_TEXTURE_SHIFT = 21;
    public static final int SHIPYARD_SORT_TEXTURE_MASK = 0x3FF;
    public static final int SHIPYARD_SORT_LAYER_SHIFT = 31;
    public static final int SHIPYARD_SORT_STAGE_SHIFT = 47;
    public static final String SHIPYARD_COURSE_NAME = "course";
    public static final int YARD_POST_INT_STRIDE = 4;
    public static final int YARD_POST_BOTTOM = 2;
    public static final int YARD_POST_TOP = 3;
    public static final int YARD_CAP_THICKNESS = 4;
    public static final int YARD_POST_HALF_WIDTH = 4;
    public static final int YARD_CAP_HALF_LENGTH = 12;

    // Shipyard Berth Branch
    public static final int YARD_POST_SPACING = 48;
    public static final float[] YARD_POST_ROWS = { 0.2f, 0.5f, 0.8f };
    public static final String SHIPYARD_REFUSAL_GROUND = "There is no firm ground here to build her on";
    public static final String SHIPYARD_REFUSAL_TAKEN = "Another vessel is in the way";
    public static final float SHIPYARD_SLOPE_METERS_MAX = 5f;
    public static final float SHIPYARD_SLOPE_METERS = 1.5f;
    public static final float SHIPYARD_SLOPE_SHARE = 0.08f;
    public static final String SHIPYARD_REFUSAL_UNEVEN = "The ground is too uneven here to build her on";
    public static final float SHIPYARD_CLEARANCE_METERS = 0.5f;
    public static final float SHIPYARD_GROUND_ABOVE_METERS = 6f;
    public static final float SHIPYARD_GROUND_BELOW_METERS = 24f;
    public static final int SHIPYARD_WATER_TURNS = 4;
    public static final int SHIPYARD_WATER_RINGS = 17;
    public static final int SHIPYARD_WATER_SPOKES = 16;
    public static final float SHIPYARD_WATER_RING_METERS = 5f;
    public static final int SHIPYARD_WATER_SAMPLES = 4;

    // Shipyard Work Branch
    public static final String WORK_TYPE_SHIPBUILDING = "shipbuilding";
    public static final int SHIPYARD_DROP_SPREAD = 12;

    // Shipyard Order Branch
    public static final float SHIPYARD_ORDER_LEAST_KILOGRAMS = 0.01f;
    public static final float SHIPYARD_ORDER_MARK_UP = 1.35f;
    public static final float SHIPYARD_ORDER_HAULAGE = 0.4f;
    public static final double SHIPYARD_ORDER_DAYS = 0.25;

    // Shipyard Manager
    public static final String SHIPYARD_REFUSAL_WATER = "Lay her keel nearer to deep water";
    public static final String SHIPYARD_FORMAT_FINISHED = "Finished and ready to launch";
    public static final String SHIPYARD_FORMAT_READY = "%s: hammer the next piece on";
    public static final String SHIPYARD_FORMAT_LACKING = "%s: needs %.1f kg of %s, %.1f at hand";
}
