package editor.bootstrap.constructeditorpipeline;

import editor.bootstrap.charactereditorpipeline.charactereditor.CharacterViewTemplateStruct;
import editor.bootstrap.filemenupipeline.filemenu.FileMenuTableStruct;
import editor.bootstrap.filemenupipeline.util.FileMenuAction;
import engine.input.Buttons;
import engine.util.mathematics.extras.Direction3Vector;

public class ConstructEditorSetting {

    /*
     * Every constant the construct editor pipeline owns, the window it runs in included:
     * its manager and branches first, then its runtime context.
     */

    // Construct Editor Manager
    public static final String CONSTRUCT_EDITOR_MESSAGE_NONE = "Select a construct first";
    public static final char CONSTRUCT_EDITOR_LAYER_SEPARATOR = ':';
    public static final String CONSTRUCT_EDITOR_MESSAGE_LAST_LAYER = "A construct keeps at least one layer";
    public static final String CONSTRUCT_EDITOR_LAYER_NAME = "Layer";
    public static final String CONSTRUCT_EDITOR_PALETTE_CONSTRUCTS = "Constructs";
    public static final String CONSTRUCT_EDITOR_ROW_CONSTRUCT = "construct:";
    public static final String CONSTRUCT_EDITOR_ROW_COVERING = "covering:";
    public static final String CONSTRUCT_EDITOR_ROW_CONTENT = "content:";
    public static final String CONSTRUCT_EDITOR_ROW_NPC = "npc:";
    public static final String CONSTRUCT_EDITOR_LABEL_NONE = "None";
    public static final String CONSTRUCT_EDITOR_ROW_FURNISHING = "furnishing:";
    public static final String CONSTRUCT_EDITOR_PALETTE_LOOT = "Loot";
    public static final String CONSTRUCT_EDITOR_ROW_LOOT = "loot:";
    public static final String CONSTRUCT_EDITOR_PALETTE_FILLING = "Filled with";
    public static final String CONSTRUCT_EDITOR_ROW_FILLING = "filling:";
    public static final String CONSTRUCT_EDITOR_PALETTE_TURN = "Turn";
    public static final String CONSTRUCT_EDITOR_ROW_TURN = "turn:";
    public static final String[] CONSTRUCT_EDITOR_TURN_LABELS = { "As Placed", "Quarter Turn", "Half Turn",
            "Three Quarter Turn" };
    public static final String CONSTRUCT_EDITOR_PALETTE_ARCHITECTURES = "Built In";
    public static final String CONSTRUCT_EDITOR_ROW_ARCHITECTURE = "architecture:";
    public static final String CONSTRUCT_EDITOR_LABEL_AS_AUTHORED = "As Authored";
    public static final String CONSTRUCT_EDITOR_PALETTE_SLOTS = " Slots";
    public static final String CONSTRUCT_EDITOR_ROW_SLOT = "slot:";
    public static final String CONSTRUCT_EDITOR_LABEL_SEPARATOR = "  ·  ";
    public static final String CONSTRUCT_EDITOR_PALETTE_ENTRIES = "This Construct";
    public static final String CONSTRUCT_EDITOR_ROW_ENTRY = "entry:";
    public static final String CONSTRUCT_EDITOR_PALETTE_BLOCKS = "Blocks";
    public static final String CONSTRUCT_EDITOR_ROW_BLOCK = "block:";
    public static final int TOOL_PIECE_PARTIAL = 1;
    public static final String CONSTRUCT_EDITOR_MESSAGE_HIDDEN = "The layer picked is hidden — show it to work on it";
    public static final String CONSTRUCT_EDITOR_MESSAGE_NO_CHOICE = "Choose what to place in the Palette tab first";
    public static final String CONSTRUCT_EDITOR_MESSAGE_NOT_PARTIAL =
            "Only a whole-cube block is laid as a partial block — choose another, or lay it as a Full Block";
    public static final String CONSTRUCT_EDITOR_MESSAGE_REFUSED = "The game would not allow that here";
    public static final int CONSTRUCT_EDITOR_HISTORY_STEPS = 64;
    public static final String CONSTRUCT_EDITOR_MESSAGE_UNDONE = "Undone";
    public static final String CONSTRUCT_EDITOR_MESSAGE_REDONE = "Redone";
    public static final String CONSTRUCT_EDITOR_MESSAGE_TOO_MANY =
            "Too many different blocks for one palette — not written";
    public static final String CONSTRUCT_EDITOR_MESSAGE_SAVED = "Saved ";
    public static final String CONSTRUCT_EDITOR_MESSAGE_SAVE_FAILED = "Could not save ";
    public static final String CONSTRUCT_EDITOR_MESSAGE_REVERTED = "Reverted ";
    public static final String CONSTRUCT_EDITOR_SPAWN_MARKER_TEXTURE = "items/standard/Crimson";

    // Construct Document Branch
    public static final String CONSTRUCT_EDITOR_FIRST_LAYER_NAME = "Ground";
    public static final String CONSTRUCT_EDITOR_PALETTE_KEYS =
            "ABCDEFGHIJKLMNOPQRSTUVWXYZabcdefghijklmnopqrstuvwxyz0123456789.#*+=-!?$%&@^~:;,|/<>()[]{}";

    // Connections Manager
    public static final String CONNECTIONS_MESSAGE_NO_PIECE = "Pick a piece in the Layers tab first";
    public static final String CONNECTIONS_MESSAGE_NO_FREE_EXIT = "No free exit takes ";
    public static final String CONNECTIONS_MESSAGE_NOT_EXIT = "Only an exit takes a piece";
    public static final String CONNECTIONS_MESSAGE_IN_USE = "That exit already holds a piece";
    public static final String CONNECTIONS_MESSAGE_JOINED = "Joined ";
    public static final String CONNECTIONS_MESSAGE_NO_OTHER_JOIN = "No other entrance joins there";
    public static final String CONNECTIONS_MESSAGE_LOOSE = "Pieces whose connectors no longer join were taken away";
    public static final String CONNECTIONS_FIELD_NAME = "name";
    public static final String CONNECTIONS_MESSAGE_REMOVED = "Removed ";
    public static final String CONNECTIONS_NAME_SEPARATOR = "_";
    public static final String CONNECTIONS_FIELD_ROLE = "role";
    public static final String CONNECTIONS_FIELD_SOCKET = "socket";
    public static final String CONNECTIONS_FIELD_OFFSET = "offset";
    public static final String CONNECTIONS_FIELD_FACING = "facing";
    public static final String CONNECTIONS_MESSAGE_ADDED = "Added ";
    public static final String CONNECTIONS_FIELD_CONNECTORS = "connectors";
    public static final String CONNECTIONS_KEY_ADD_ENTRANCE = "connections_add_entrance";
    public static final String CONNECTIONS_KEY_ADD_EXIT = "connections_add_exit";
    public static final String CONNECTIONS_KEY_NEXT_JOIN = "connections_next_join";
    public static final String CONNECTIONS_PALETTE_PIECES = "Pieces";
    public static final String CONNECTIONS_LABEL_CONNECTS = "  ·  connects";
    public static final String CONNECTIONS_ROW_PIECE = "piece:";
    public static final String CONNECTIONS_MESSAGE_SAVED = "Saved ";
    public static final String CONNECTIONS_MESSAGE_SAVE_FAILED = "Could not save ";
    public static final String CONNECTIONS_MESSAGE_REVERTED = "Reverted ";
    public static final String CONNECTIONS_LAYER_PIECE = "piece:";
    public static final String CONNECTIONS_LAYER_CONNECTOR = "connector:";
    public static final char CONNECTIONS_LAYER_SEPARATOR = ':';
    public static final String CONNECTIONS_LABEL_SEPARATOR = "  ·  ";
    public static final int CONNECTIONS_DEGREES_PER_TURN = 90;
    public static final String CONNECTIONS_LABEL_TURNS = "°";
    public static final String CONNECTIONS_LABEL_EXIT = "Exit ";
    public static final String CONNECTIONS_LABEL_ENTRANCE = "Entrance ";

    // Construct Editor Layer
    public static final String CONSTRUCT_EDITOR_LAYER_BLOCKS = "Blocks";
    public static final String CONSTRUCT_EDITOR_LAYER_COVERAGE = "Coverage";
    public static final String CONSTRUCT_EDITOR_LAYER_CONTENTS = "Contents";
    public static final String CONSTRUCT_EDITOR_LAYER_FURNITURE = "Furniture";
    public static final String CONSTRUCT_EDITOR_LAYER_ENTITIES = "Entities";

    // Input
    public static final int BUTTON_APPLY = Buttons.LEFT;

    // Shortcuts
    public static final String SHORTCUT_INVERT_STROKE = "ConstructEditor/InvertStroke";

    // Cast
    public static final int CAST_MAX_STEPS = 512;
    public static final Direction3Vector[] CONSTRUCT_EDITOR_ENTERED_FACES = {
            Direction3Vector.WEST, Direction3Vector.EAST,
            Direction3Vector.DOWN, Direction3Vector.UP,
            Direction3Vector.SOUTH, Direction3Vector.NORTH };

    // Shown
    public static final int SPAWN_MARKER_WIDTH_SUB_VOXELS = 4;

    // Menus
    public static final String MENU_VIEWER = "editor/ConstructEditor/Viewer";
    public static final String MENU_CONNECTIONS = "editor/ConstructEditor/Connections";
    public static final int ENTRY_STATUS = 0;

    // Rows
    public static final String TEMPLATE_HEADER_ROW = "editor/ConstructEditor/construct_editor_header_row";
    public static final String TEMPLATE_ITEM_ROW = "editor/ConstructEditor/construct_editor_item_row";
    public static final String TEMPLATE_ITEM_ROW_SELECTED =
            "editor/ConstructEditor/construct_editor_item_row_selected";
    public static final String ELEMENT_ROW_LABEL = "construct_editor_row_label";
    public static final CharacterViewTemplateStruct ROW_TEMPLATES = new CharacterViewTemplateStruct(
            TEMPLATE_HEADER_ROW,
            TEMPLATE_ITEM_ROW,
            TEMPLATE_ITEM_ROW_SELECTED,
            null,
            null,
            null,
            null,
            null,
            ELEMENT_ROW_LABEL,
            null,
            null,
            null,
            null,
            null,
            null,
            null,
            null,
            null);

    // Layers
    public static final String LAYER_TITLE = "Construct Editor";

    // Text
    public static final String STATUS_PREFIX = "Construct Editor  |  ";
    public static final String STATUS_NONE = "No construct chosen — pick one in the Palette tab or the Hierarchy";
    public static final String STATUS_SEPARATOR = "  ·  ";
    public static final String STATUS_BLOCKS = " blocks";
    public static final String STATUS_LAYER_SEPARATOR = " / ";
    public static final String STATUS_AS_AUTHORED = "as authored";
    public static final String STATUS_BUILT_IN = "built in ";

    // Connections Rows
    public static final String TEMPLATE_CONNECTIONS_ITEM_ROW = "editor/ConstructEditor/connections_item_row";
    public static final String TEMPLATE_CONNECTIONS_ITEM_ROW_SELECTED =
            "editor/ConstructEditor/connections_item_row_selected";
    public static final CharacterViewTemplateStruct CONNECTIONS_ROW_TEMPLATES = new CharacterViewTemplateStruct(
            TEMPLATE_HEADER_ROW,
            TEMPLATE_CONNECTIONS_ITEM_ROW,
            TEMPLATE_CONNECTIONS_ITEM_ROW_SELECTED,
            null,
            null,
            null,
            null,
            null,
            ELEMENT_ROW_LABEL,
            null,
            null,
            null,
            null,
            null,
            null,
            null,
            null,
            null);

    // Connections Layers
    public static final String CONNECTIONS_LAYER_TITLE = "Connections";

    // Connections Text
    public static final String CONNECTIONS_STATUS_PREFIX = "Connections  |  ";
    public static final String CONNECTIONS_STATUS_NONE =
            "No pieces — click or drag a partial construct from the Palette tab";
    public static final String CONNECTIONS_STATUS_PIECES = " pieces";

    // Construct Editor Context
    public static final FileMenuTableStruct FILE_MENU_CONSTRUCTS = new FileMenuTableStruct(
            "editor.bootstrap.editormenupipeline.editormenueventsmanager.menus.ConstructEditorBranch")
            .with(FileMenuAction.NEW, "newConstruct")
            .with(FileMenuAction.DUPLICATE, "duplicateConstruct")
            .with(FileMenuAction.SAVE, "save")
            .with(FileMenuAction.REVERT, "revert")
            .with(FileMenuAction.UNDO, "undo")
            .with(FileMenuAction.REDO, "redo");

    // Connections Context
    public static final FileMenuTableStruct FILE_MENU_CONNECTIONS = new FileMenuTableStruct(
            "editor.bootstrap.editormenupipeline.editormenueventsmanager.menus.ConstructEditorBranch")
            .with(FileMenuAction.SAVE, "saveConnections")
            .with(FileMenuAction.REVERT, "revertConnections");

    // Structure Table Context
    public static final FileMenuTableStruct FILE_MENU_STRUCTURE_TABLE = new FileMenuTableStruct(
            "application.bootstrap.menupipeline.menueventsmanager.menus.structuretable.StructureTableBranch")
            .with(FileMenuAction.NEW, "newStructure")
            .with(FileMenuAction.OPEN, "openStructureList")
            .with(FileMenuAction.SAVE, "saveStructure")
            .with(FileMenuAction.UNDO, "undo")
            .with(FileMenuAction.REDO, "redo");
    public static final String STRUCTURE_TABLE_LAYER_TITLE = "Storeys";

    // Construct Editor Tool System
    public static final float TOOL_CONSTRUCT_DRAG_THRESHOLD_PIXELS = 6f;

    // Voxel Preview System
    public static final float VOXEL_PREVIEW_MIN_RADIUS_BLOCKS = 1f;

    // Voxel Preview Render System
    public static final int VOXEL_PREVIEW_DEPTH = 0;
    public static final int VOXEL_PREVIEW_OVERLAY_DEPTH = 1;
    public static final String[] VOXEL_PREVIEW_OVERLAY_MATERIALS = {
            "editor/VoxelPreviewHighlightMaterial",
            "editor/VoxelPreviewEntranceMaterial",
            "editor/VoxelPreviewExitMaterial" };

    // Connections View System
    public static final int VOXEL_PREVIEW_OVERLAY_HIGHLIGHT = 0;
    public static final int VOXEL_PREVIEW_OVERLAY_ENTRANCE = 1;
    public static final int VOXEL_PREVIEW_OVERLAY_EXIT = 2;
}
