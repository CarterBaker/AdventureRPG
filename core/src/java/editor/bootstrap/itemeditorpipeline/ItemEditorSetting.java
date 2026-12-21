package editor.bootstrap.itemeditorpipeline;

import editor.bootstrap.filemenupipeline.filemenu.FileMenuTableStruct;
import editor.bootstrap.filemenupipeline.util.FileMenuAction;
import engine.input.Buttons;

public class ItemEditorSetting {

    /*
     * Every constant the item editor pipeline owns, the window it runs in included:
     * its manager and branches first, then its runtime context.
     */

    // Item Editor Manager
    public static final String ITEM_EDITOR_MESSAGE_NO_MESH = "This item names no mesh: set its mesh in the Info Panel";
    public static final String ITEM_EDITOR_MESSAGE_NEW_MESH = "No mesh file yet: save to create it";
    public static final String ITEM_EDITOR_MESSAGE_NOT_WRITTEN = "Could not write ";
    public static final String ITEM_EDITOR_MESSAGE_CREATED = "Created ";
    public static final String ITEM_EDITOR_MESSAGE_NOT_READ = "Could not read ";
    public static final String ITEM_EDITOR_MESSAGE_IMPORT_WORKSPACE =
            "Import brings a workspace item into the game: this item is the game's already";
    public static final String ITEM_EDITOR_MESSAGE_EMPTY = "Nothing to save: the item has no cubes or walls";
    public static final String ITEM_EDITOR_MESSAGE_IMPORTED = "Imported ";
    public static final String ITEM_BAKE_PACK = "items/baked";
    public static final String ITEM_EDITOR_MESSAGE_EXPORTED =
            "Baked for the mesh tools, open in the Mesh menu's tabs: ";
    public static final String ITEM_EDITOR_MESSAGE_SAVED = "Saved ";
    public static final String ITEM_EDITOR_MESSAGE_NOT_SAVED = "Not saved yet: nothing to reload";
    public static final String ITEM_EDITOR_MESSAGE_RELOADED = "Reloaded ";
    public static final String ITEM_EDITOR_MESSAGE_DELETED = "Deleted ";
    public static final String ITEM_EDITOR_MESSAGE_NOT_DELETED = "Could not delete ";
    public static final String ITEM_EDITOR_DEFAULT_PART_NAME = "Body";
    public static final String ITEM_EDITOR_TEXTURE_SEPARATOR = "  :  ";
    public static final String ITEM_EDITOR_KEY_PAINT = "item_editor_paint";
    public static final String ITEM_EDITOR_MESSAGE_DROP_MISSED = "Drop the material on a part of the item";
    public static final String ITEM_EDITOR_STATUS_NO_ITEM =
            "No item open. Pick one in the Hierarchy, or New or Open one.";
    public static final String ITEM_EDITOR_STATUS_SEPARATOR = "  |  ";
    public static final String ITEM_EDITOR_DIRTY_MARKER = "*";

    // Item Workspace Branch
    public static final String ITEM_WORKSPACE_DIRECTORY = "Items";
    public static final String ITEM_EDITOR_MESH_DIRECTORY = "items";

    // Item Edit Branch
    public static final String ITEM_EDITOR_MESSAGE_MESH_LIMIT = "Edit refused: the item would pass the vertex limit";
    public static final String ITEM_EDITOR_MESSAGE_PART_LIMIT = "An item cannot hold any more parts";
    public static final String ITEM_EDITOR_PART_NAME_PREFIX = "Part ";
    public static final String ITEM_EDITOR_MESSAGE_LAST_PART = "An item needs at least one part";
    public static final String ITEM_EDITOR_MESSAGE_RENAMED = "Renamed part to ";
    public static final String ITEM_EDITOR_MESSAGE_MATERIAL = "Coloured ";
    public static final String ITEM_EDITOR_MATERIAL_TO = " with ";

    // Item Brush Branch
    public static final float TOOL_ITEM_DRAG_THRESHOLD = 2f;
    public static final float ITEM_EDITOR_STROKE_PARALLEL_EPSILON = 1e-4f;
    public static final float ITEM_EDITOR_CELL_MIDDLE = 0.5f;
    public static final long ITEM_EDITOR_DENSITY_SEED = 0x1A2B3C4DL;
    public static final long ITEM_EDITOR_DENSITY_SALT = 0x5E6F7081L;

    // Item Bake Branch
    public static final int ITEM_BAKE_TEXELS_PER_CELL = 4;
    public static final String ITEM_EDITOR_MESSAGE_BAKE_TOO_LARGE =
            "Too many faces to bake into the largest atlas: merge or remove some";
    public static final int[] ITEM_BAKE_ATLAS_SIZES = { 128, 256, 512 };
    public static final int ITEM_BAKE_PADDING = 2;
    public static final String ITEM_BAKE_ROOT_BONE = "root";
    public static final int[] ITEM_BAKE_BACK_CORNERS = { 0, 3, 2, 1 };
    public static final int[] ITEM_BAKE_FRONT_CORNERS = { 0, 1, 2, 3 };
    public static final int[] ITEM_BAKE_FACE_U_SIGN = { 1, -1, -1, 1, 1, 1 };
    public static final int[] ITEM_BAKE_FACE_U_AXIS = { 0, 2, 0, 2, 0, 0 };
    public static final int[] ITEM_BAKE_FACE_V_SIGN = { 1, 1, 1, 1, 1, -1 };
    public static final int[] ITEM_BAKE_FACE_V_AXIS = { 1, 1, 1, 1, 2, 2 };
    public static final int ITEM_BAKE_KEY_SHIFT_X = 42;
    public static final int ITEM_BAKE_KEY_SHIFT_Y = 21;

    // Meshes
    public static final String MESH_GRID = "editor/ItemEditorGrid";
    public static final String MESH_CURSOR = "editor/ItemEditorCursor";

    // Materials
    public static final String MATERIAL_MODEL = "editor/ItemEditorModelMaterial";
    public static final String MATERIAL_GRID = "editor/ItemEditorGridMaterial";
    public static final String MATERIAL_CURSOR_PLACE = "editor/ItemEditorCursorPlaceMaterial";
    public static final String MATERIAL_CURSOR_ERASE = "editor/ItemEditorCursorEraseMaterial";
    public static final String MATERIAL_CURSOR_PAINT = "editor/ItemEditorCursorPaintMaterial";
    public static final String MATERIAL_STAMP_BUILD = "editor/ItemEditorStampBuildMaterial";
    public static final String MATERIAL_STAMP_DIG = "editor/ItemEditorStampDigMaterial";

    // Uniforms
    public static final String UNIFORM_RESOLUTION = "u_resolution";
    public static final String UNIFORM_EXTENT = "u_extent";
    public static final String UNIFORM_CURSOR_CELL = "u_cursorCell";
    public static final String UNIFORM_CURSOR_SIZE = "u_cursorSize";

    // Render Order
    public static final int DEPTH_MODEL = 0;
    public static final int DEPTH_GRID = 1;
    public static final int DEPTH_CURSOR = 2;

    // Stamp
    public static final String STAMP_PART_NAME = "Stamp";
    public static final int STAMP_KEY_REVISION = 0;
    public static final int STAMP_KEY_TOOL = 1;
    public static final int STAMP_KEY_OPTIONS = 2;
    public static final int STAMP_KEY_BRUSH = 3;
    public static final int STAMP_KEY_PART = 4;
    public static final int STAMP_KEY_HIT = 5;
    public static final int STAMP_KEY_TARGET_X = 6;
    public static final int STAMP_KEY_TARGET_Y = 7;
    public static final int STAMP_KEY_TARGET_Z = 8;
    public static final int STAMP_KEY_PLACE_X = 9;
    public static final int STAMP_KEY_PLACE_Y = 10;
    public static final int STAMP_KEY_PLACE_Z = 11;
    public static final int STAMP_KEY_LENGTH = STAMP_KEY_PLACE_Z + 1;
    public static final int STAMP_KEY_TOOL_MODES = 2;
    public static final int STAMP_KEY_HIT_TARGET = 1;
    public static final int STAMP_KEY_HIT_WALL = 2;
    public static final int STAMP_KEY_HIT_PLACEMENT = 4;

    // Mouse
    public static final int BUTTON_APPLY = Buttons.LEFT;

    // Shortcuts
    public static final String SHORTCUT_INVERT_STROKE = "ItemEditor/InvertStroke";

    // Menus
    public static final String MENU_TOOLBAR = "editor/ItemEditor/Toolbar";
    public static final int ENTRY_STATUS = 0;

    // Item Editor Context
    public static final FileMenuTableStruct FILE_MENU_ITEM = new FileMenuTableStruct(
            "editor.bootstrap.editormenupipeline.editormenueventsmanager.menus.ItemEditorBranch")
            .with(FileMenuAction.NEW, "newItem")
            .with(FileMenuAction.OPEN, "openItem")
            .with(FileMenuAction.SAVE, "saveItem")
            .with(FileMenuAction.REVERT, "reloadItem")
            .with(FileMenuAction.DELETE, "deleteItem")
            .with(FileMenuAction.IMPORT, "importItem")
            .with(FileMenuAction.EXPORT, "exportItem");

    // Character Rig Branch
    public static final String ITEM_BAKE_RIG = "ItemRig";

    // Character Editor Manager
    public static final String ITEM_BAKE_MODEL_FOLDER = "items/";
}
