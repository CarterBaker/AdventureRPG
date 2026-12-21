package editor.runtime;

import application.bootstrap.renderpipeline.RenderSetting;
import editor.bootstrap.filemenupipeline.filemenu.FileMenuTableStruct;
import editor.bootstrap.filemenupipeline.util.FileMenuAction;
import editor.runtime.characterview.panel.CharacterViewTemplateStruct;
import engine.input.Buttons;
import engine.root.EngineSetting;

public class EditorSetting {

    /*
     * Editor-only constants — chrome menus, the window frame, cursors, input
     * keys, menu entry point indices, layout persistence, tool tabs, the File
     * and Edit menus with every tool's actions in them, the name, export and
     * settings dialogs, console commands and the command drag between windows,
     * the Dev window's time units, editor shortcuts, the info pipeline's
     * schemas, hierarchy keys, and status text, the item editor's library and
     * status text, the image editing framework's history, files and brush
     * stamping, the brush presets and the shared tools with their canvases and
     * brush sizes, the biome planner's grid, the world map's status text and
     * overlay toggles, the world editor's palette and status text, the
     * character viewport shared by the character, animation and animation tree
     * editors, those editors' files, steps and status text, the character
     * editor's mesh and weight tools, and the recorder's files, sampling,
     * export, video containers and status text.
     */

    // Cursors
    public static final String CURSOR_RESIZE_H = "menus/CursorStretchIconHorizontal";
    public static final String CURSOR_RESIZE_V = "menus/CursorStretchIconVertical";

    // Window Icon — the sprite every editor OS window shows on the taskbar and in the window switcher
    public static final String WINDOW_ICON = "menus/Sword";

    // Resize
    public static final float RESIZE_EDGE_TOLERANCE = 8f;

    // maximize or restore it, and a maximized window dragged this far restores under the cursor
    public static final float FRAME_RESIZE_BORDER = 4f;
    public static final float FRAME_RESIZE_CORNER = 12f;
    public static final long FRAME_DOUBLE_PRESS_MILLIS = 400L;
    public static final float FRAME_RESTORE_DISTANCE = 6f;

    // Frame — the edges a gesture holds, as bits; a move holds all four
    public static final int FRAME_EDGE_NONE = 0;
    public static final int FRAME_EDGE_LEFT = 1;
    public static final int FRAME_EDGE_RIGHT = 2;
    public static final int FRAME_EDGE_TOP = 4;
    public static final int FRAME_EDGE_BOTTOM = 8;
    public static final int FRAME_EDGES_X = FRAME_EDGE_LEFT | FRAME_EDGE_RIGHT;
    public static final int FRAME_EDGES_Y = FRAME_EDGE_TOP | FRAME_EDGE_BOTTOM;
    public static final int FRAME_EDGES_ALL = FRAME_EDGES_X | FRAME_EDGES_Y;

    // of the work area, indexed by the edges' bits, null where nothing snaps
    public static final float FRAME_SNAP_REACH = 8f;
    public static final float FRAME_SNAP_CORNER = 64f;
    public static final int FRAME_SNAP_MAXIMIZE = FRAME_EDGE_TOP;
    public static final float[][] FRAME_SNAP_AREAS = {
            null,
            { 0f, 0f, 0.5f, 1f },
            { 0.5f, 0f, 1f, 1f },
            null,
            null,
            { 0f, 0f, 0.5f, 0.5f },
            { 0.5f, 0f, 1f, 0.5f },
            null,
            null,
            { 0f, 0.5f, 0.5f, 1f },
            { 0.5f, 0.5f, 1f, 1f },
            null,
            null,
            null,
            null,
            null };

    // Frame — the cursor shown for each set of held edges, indexed by its bits
    public static final int[] FRAME_EDGE_CURSORS = {
            EngineSetting.CURSOR_DEFAULT,
            EngineSetting.CURSOR_RESIZE_H,
            EngineSetting.CURSOR_RESIZE_H,
            EngineSetting.CURSOR_DEFAULT,
            EngineSetting.CURSOR_RESIZE_V,
            EngineSetting.CURSOR_RESIZE_NWSE,
            EngineSetting.CURSOR_RESIZE_NESW,
            EngineSetting.CURSOR_DEFAULT,
            EngineSetting.CURSOR_RESIZE_V,
            EngineSetting.CURSOR_RESIZE_NESW,
            EngineSetting.CURSOR_RESIZE_NWSE,
            EngineSetting.CURSOR_DEFAULT,
            EngineSetting.CURSOR_DEFAULT,
            EngineSetting.CURSOR_DEFAULT,
            EngineSetting.CURSOR_DEFAULT,
            EngineSetting.CURSOR_DEFAULT };

    // Menus
    public static final String MENU_EDITOR_BASE = "editor/EditorWindow/Base";
    public static final String MENU_EDITOR_SECONDARY = "editor/EditorWindow/Secondary";
    public static final String MENU_EDITOR_TOOLBAR = "editor/EditorWindow/Toolbar";
    public static final String MENU_EDITOR_TITLE_BAR = "editor/EditorWindow/TitleBar";

    // and the divider before Layouts, as wide as the room left allows within its bounds
    public static final String MENU_BAR_ELEMENT = "toolbar";
    public static final String[] MENU_BAR_MENU_ELEMENTS = {
            "tools_menu",
            "assets_menu",
            "mesh_menu",
            "animations_menu",
            "materials_menu",
            "world_menu",
            "media_menu",
            "dialogue_menu",
            "debug_menu" };
    public static final String MENU_BAR_END_DIVIDER_ELEMENT = "menus_divider";
    public static final float MENU_BAR_LEFT_PIXELS = 114f;
    public static final float MENU_BAR_RIGHT_EDGE_PIXELS = 240f;
    public static final float MENU_BAR_DIVIDER_WIDTH_PIXELS = 12f;
    public static final float MENU_BAR_SEARCH_GAP_PIXELS = 12f;
    public static final float MENU_BAR_SEARCH_MIN_WIDTH_PIXELS = 160f;
    public static final float MENU_BAR_SEARCH_MAX_WIDTH_PIXELS = 320f;
    public static final float MENU_BAR_RIGHT_RESERVE_PIXELS = MENU_BAR_RIGHT_EDGE_PIXELS
            + MENU_BAR_DIVIDER_WIDTH_PIXELS
            + 2f * MENU_BAR_SEARCH_GAP_PIXELS
            + MENU_BAR_SEARCH_MIN_WIDTH_PIXELS;
    public static final float MENU_BAR_MENU_WIDTH_PIXELS = 100f;
    public static final float MENU_BAR_MENU_MIN_WIDTH_PIXELS = 72f;
    public static final float MENU_BAR_ROW_PIXELS = 32f;
    public static final String MENU_BAR_DOCK_ELEMENT = "dock_canvas";
    public static final float MENU_BAR_DOCK_INSET_X_PIXELS = 8f;
    public static final float MENU_BAR_DOCK_INSET_Y_PIXELS = 60f;
    public static final String MENU_EDITOR_NAME_DIALOG = "editor/EditorWindow/NameDialog";

    // its rows, both typed through SearchFieldStruct
    public static final int SEARCH_QUERY_MAX_LENGTH = 48;
    public static final String SEARCH_CARET = "|";
    public static final String SEARCH_EDITOR_PLACEHOLDER = "Search the editor";
    public static final String SEARCH_SETTINGS_PLACEHOLDER = "Search settings";
    public static final String SEARCH_SECTION_SUFFIX = "_header";
    public static final String SEARCH_PATH_SEPARATOR = " / ";
    public static final int SEARCH_RESULTS_MAX = 10;
    public static final float SEARCH_RESULT_ROW_PIXELS = 28f;
    public static final float SEARCH_RESULTS_PADDING_PIXELS = 14f;
    public static final float SEARCH_RESULTS_MIN_WIDTH_PIXELS = 320f;
    public static final int ENTRY_SEARCH_RESULTS = 4;
    public static final String MENU_EDITOR_SEARCH_RESULTS_PANEL = "editor/EditorWindow/search_results_panel";
    public static final String MENU_EDITOR_SEARCH_RESULT_TEMPLATE = "editor/EditorWindow/search_result_template";
    public static final String ELEMENT_SEARCH_MENU = "search_menu";
    public static final String ELEMENT_SEARCH_LABEL = "search_label";
    public static final String ELEMENT_SEARCH_RESULTS_CONTENT = "search_results_content";
    public static final String ELEMENT_SEARCH_RESULTS_LIST = "search_results_list";
    public static final String ELEMENT_SEARCH_RESULT_LABEL = "search_result_label";
    public static final String ELEMENT_SEARCH_RESULT_PATH = "search_result_path";
    public static final String ELEMENT_SETTINGS_SEARCH = "settings_dialog_search";
    public static final String ELEMENT_SETTINGS_SEARCH_LABEL = "settings_dialog_search_label";
    public static final String SETTINGS_STATUS_SEARCH_NONE = "No setting matches the search.";
    public static final String SETTINGS_STATUS_SEARCH_COUNT = " settings match the search.";
    public static final String MENU_EDITOR_EXPORT_DIALOG = "editor/EditorWindow/ExportDialog";
    public static final String MENU_EDITOR_LAYOUT_ITEM_TEMPLATE = "editor/EditorWindow/layout_item_template";
    public static final String MENU_EDITOR_SETTINGS_DIALOG = "editor/EditorWindow/SettingsDialog";
    public static final String MENU_EDITOR_SETTINGS_TAB_GROUP = "editor/EditorWindow/settings_tab_group";
    public static final String MENU_EDITOR_SETTINGS_TAB = "editor/EditorWindow/settings_tab";
    public static final String MENU_EDITOR_SETTINGS_SECTION_HEADER = "editor/EditorWindow/settings_section_header";
    public static final String MENU_EDITOR_SETTINGS_NOTE = "editor/EditorWindow/settings_note";
    public static final String MENU_EDITOR_SETTINGS_OPTION_ROW = "editor/EditorWindow/settings_option_row";
    public static final String MENU_EDITOR_SETTINGS_SLIDER_ROW = "editor/EditorWindow/settings_slider_row";
    public static final String MENU_EDITOR_SETTINGS_CHANNEL_ROW = "editor/EditorWindow/settings_channel_row";
    public static final String MENU_EDITOR_SETTINGS_BINDING_ROW = "editor/EditorWindow/settings_binding_row";
    public static final String MENU_EDITOR_SETTINGS_SHORTCUT_ROW = "editor/EditorWindow/settings_shortcut_row";
    public static final String MENU_EDITOR_SETTINGS_COLOR_ROW = "editor/EditorWindow/settings_color_row";
    public static final String MENU_EDITOR_SETTINGS_ACTION_ROW = "editor/EditorWindow/settings_action_row";

    // Elements
    public static final String ELEMENT_LAYOUT_ITEM_LOAD = "layout_item_load";
    public static final String ELEMENT_LAYOUT_ITEM_SAVE = "layout_item_save";
    public static final String ELEMENT_LAYOUT_ITEM_DELETE = "layout_item_delete";
    public static final String ELEMENT_LAYOUT_ITEM_LABEL = "layout_item_label";
    public static final String ELEMENT_SETTINGS_TAB_GROUP_LABEL = "settings_tab_group_label";
    public static final String ELEMENT_SETTINGS_TAB_LABEL = "settings_tab_label";
    public static final String ELEMENT_SETTINGS_TAB_MARKER = "settings_tab_marker";
    public static final String ELEMENT_SETTINGS_ROW_LABEL = "settings_row_label";
    public static final String ELEMENT_SETTINGS_ROW_VALUE = "settings_row_value";
    public static final String ELEMENT_SETTINGS_SECTION_HEADER = "settings_section_header";
    public static final String ELEMENT_SETTINGS_ROW_PREVIOUS = "settings_row_previous";
    public static final String ELEMENT_SETTINGS_ROW_NEXT = "settings_row_next";
    public static final String ELEMENT_SETTINGS_SLIDER_TRACK = "settings_slider_track";
    public static final String ELEMENT_SETTINGS_SLIDER_KNOB = "settings_slider_knob";
    public static final String ELEMENT_SETTINGS_SLIDER_VALUE = "settings_slider_value";
    public static final String ELEMENT_SETTINGS_COLOR_SWATCH = "settings_color_swatch";

    // Keys
    public static final int KEY_BACKSPACE = 259;
    public static final int KEY_TAB = 258;
    public static final int KEY_UP = 265;
    public static final int KEY_DOWN = 264;
    public static final int KEY_ENTER = 257;
    public static final int KEY_ENTER_NUMPAD = 335;
    public static final int KEY_ESCAPE = 256;
    public static final int KEY_PAGE_UP = 266;
    public static final int KEY_PAGE_DOWN = 267;

    // Entry point indices
    public static final int ENTRY_LAYOUTS_LIST = 0;
    public static final int ENTRY_LAYOUTS_PANEL = 5;

    // separator and the panel's insets), so the dropdown is always as tall as the layouts it lists
    public static final float LAYOUTS_ROW_PIXELS = 28f;
    public static final float LAYOUTS_DROPDOWN_WIDTH_PIXELS = 240f;
    public static final float LAYOUTS_DROPDOWN_BASE_PIXELS = 51f;
    public static final int ENTRY_FILE_MENU_LIST = 1;
    public static final int ENTRY_EDIT_MENU_LIST = 2;
    public static final int ENTRY_TOOLS_MENU_LIST = 3;

    // serve as the menu opens
    public static final String ELEMENT_TOOLS_MENU_PROPERTIES = "open_properties_label";
    public static final String ELEMENT_TOOLS_MENU_LAYERS = "open_layers_label";
    public static final String ELEMENT_TOOLS_MENU_TOOLS = "open_tools_label";
    public static final String ELEMENT_TOOLS_MENU_BRUSHES = "open_brushes_label";
    public static final String ELEMENT_TOOLS_MENU_STAMPS = "open_stamps_label";
    public static final String ELEMENT_TOOLS_MENU_PALETTE = "open_palette_label";
    public static final int ENTRY_NAME_DIALOG_LABEL = 0;
    public static final int ENTRY_NAME_DIALOG_TITLE = 1;
    public static final int ENTRY_EXPORT_DIALOG_TITLE = 0;
    public static final int ENTRY_EXPORT_DIALOG_FILE = 1;
    public static final int ENTRY_EXPORT_DIALOG_FILL = 2;
    public static final int ENTRY_EXPORT_DIALOG_FRAMES = 3;
    public static final int ENTRY_EXPORT_DIALOG_TIME = 4;
    public static final int ENTRY_EXPORT_DIALOG_MESSAGE = 5;
    public static final int ENTRY_EXPORT_DIALOG_BUTTON = 6;
    public static final int ENTRY_SETTINGS_DIALOG_TABS = 0;
    public static final int ENTRY_SETTINGS_DIALOG_OPTIONS = 1;
    public static final int ENTRY_SETTINGS_DIALOG_STATUS = 2;

    // by FileMenuAction's order
    public static final String ELEMENT_FILE_MENU_TARGET = "file_target_label";
    public static final String ELEMENT_EDIT_MENU_TARGET = "edit_target_label";

    // File Menu — each tool's actions, the methods its own keys and buttons run
    public static final FileMenuTableStruct FILE_MENU_CHARACTER = new FileMenuTableStruct(
            "editor.runtime.menueventsmanager.menus.CharacterEditorBranch")
            .with(FileMenuAction.NEW, "newModel")
            .with(FileMenuAction.OPEN, "openModel")
            .with(FileMenuAction.DUPLICATE, "copyCharacter")
            .with(FileMenuAction.SAVE, "saveCharacter")
            .with(FileMenuAction.REVERT, "revertCharacter")
            .with(FileMenuAction.DELETE, "deleteCharacter")
            .with(FileMenuAction.UNDO, "undo")
            .with(FileMenuAction.REDO, "redo")
            .with(FileMenuAction.IMPORT, "importModel")
            .with(FileMenuAction.EXPORT, "exportModel");
    public static final FileMenuTableStruct FILE_MENU_HAIR = new FileMenuTableStruct(
            "editor.runtime.menueventsmanager.menus.CharacterEditorBranch")
            .with(FileMenuAction.NEW, "newHair")
            .with(FileMenuAction.OPEN, "openHair")
            .with(FileMenuAction.SAVE, "saveHair")
            .with(FileMenuAction.REVERT, "revertHair")
            .with(FileMenuAction.UNDO, "undoHair")
            .with(FileMenuAction.REDO, "redoHair")
            .with(FileMenuAction.IMPORT, "importHair")
            .with(FileMenuAction.EXPORT, "exportHair");
    public static final FileMenuTableStruct FILE_MENU_ANIMATION = new FileMenuTableStruct(
            "editor.runtime.menueventsmanager.menus.AnimationEditorBranch")
            .with(FileMenuAction.NEW, "newClip")
            .with(FileMenuAction.SAVE, "saveClip")
            .with(FileMenuAction.REVERT, "revertClip")
            .with(FileMenuAction.DELETE, "deleteClip")
            .with(FileMenuAction.UNDO, "undo")
            .with(FileMenuAction.REDO, "redo");
    public static final FileMenuTableStruct FILE_MENU_ANIMATION_TREE = new FileMenuTableStruct(
            "editor.runtime.menueventsmanager.menus.AnimationTreeEditorBranch")
            .with(FileMenuAction.NEW, "newTree")
            .with(FileMenuAction.SAVE, "saveTree")
            .with(FileMenuAction.REVERT, "revertTree")
            .with(FileMenuAction.DELETE, "deleteTree");
    public static final FileMenuTableStruct FILE_MENU_WORLD = new FileMenuTableStruct(
            "editor.runtime.menueventsmanager.menus.WorldEditorBranch")
            .with(FileMenuAction.SAVE, "saveImage")
            .with(FileMenuAction.REVERT, "reloadImage")
            .with(FileMenuAction.UNDO, "undo")
            .with(FileMenuAction.REDO, "redo");
    public static final FileMenuTableStruct FILE_MENU_IMAGE_EDITOR = new FileMenuTableStruct(
            "editor.runtime.menueventsmanager.menus.ImageEditorBranch")
            .with(FileMenuAction.NEW, "newImage")
            .with(FileMenuAction.OPEN, "openImage")
            .with(FileMenuAction.DUPLICATE, "copyImage")
            .with(FileMenuAction.SAVE, "saveImage")
            .with(FileMenuAction.SAVE_ALL, "saveAllImages")
            .with(FileMenuAction.REVERT, "revertImage")
            .with(FileMenuAction.DELETE, "deleteImage")
            .with(FileMenuAction.UNDO, "undo")
            .with(FileMenuAction.REDO, "redo")
            .with(FileMenuAction.IMPORT, "importImage")
            .with(FileMenuAction.EXPORT, "exportImage");
    public static final FileMenuTableStruct FILE_MENU_ITEM = new FileMenuTableStruct(
            "editor.runtime.menueventsmanager.menus.ItemEditorBranch")
            .with(FileMenuAction.NEW, "newItem")
            .with(FileMenuAction.OPEN, "openItem")
            .with(FileMenuAction.SAVE, "saveItem")
            .with(FileMenuAction.REVERT, "reloadItem")
            .with(FileMenuAction.DELETE, "deleteItem")
            .with(FileMenuAction.IMPORT, "importItem")
            .with(FileMenuAction.EXPORT, "exportItem");
    public static final FileMenuTableStruct FILE_MENU_MATERIALS = new FileMenuTableStruct(
            "editor.runtime.menueventsmanager.menus.MaterialsBranch")
            .with(FileMenuAction.NEW, "newMaterial")
            .with(FileMenuAction.OPEN, "openMaterial")
            .with(FileMenuAction.SAVE, "saveMaterial")
            .with(FileMenuAction.REVERT, "revertMaterial")
            .with(FileMenuAction.DELETE, "deleteMaterial")
            .with(FileMenuAction.UNDO, "undoMaterial")
            .with(FileMenuAction.REDO, "redoMaterial")
            .with(FileMenuAction.IMPORT, "importMaterial")
            .with(FileMenuAction.EXPORT, "exportMaterial");
    public static final FileMenuTableStruct FILE_MENU_INFO = new FileMenuTableStruct(
            "editor.runtime.menueventsmanager.menus.InfoPanelBranch")
            .with(FileMenuAction.NEW, "newEntry")
            .with(FileMenuAction.DUPLICATE, "copySelection")
            .with(FileMenuAction.SAVE, "save")
            .with(FileMenuAction.SAVE_ALL, "saveAll")
            .with(FileMenuAction.REVERT, "revert")
            .with(FileMenuAction.DELETE, "deleteSelection");
    public static final FileMenuTableStruct FILE_MENU_RECORDER = new FileMenuTableStruct(
            "editor.runtime.menueventsmanager.menus.RecorderBranch")
            .with(FileMenuAction.NEW, "newRecording")
            .with(FileMenuAction.DUPLICATE, "duplicateRecording")
            .with(FileMenuAction.SAVE, "saveRecording")
            .with(FileMenuAction.DELETE, "deleteRecording")
            .with(FileMenuAction.UNDO, "undo")
            .with(FileMenuAction.REDO, "redo")
            .with(FileMenuAction.EXPORT, "exportMedia");
    public static final FileMenuTableStruct FILE_MENU_TREES = new FileMenuTableStruct(
            "editor.runtime.menueventsmanager.menus.TreeViewerBranch")
            .with(FileMenuAction.NEW, "newTree")
            .with(FileMenuAction.DUPLICATE, "duplicateTree")
            .with(FileMenuAction.SAVE, "save")
            .with(FileMenuAction.REVERT, "revert");
    public static final FileMenuTableStruct FILE_MENU_ARCHITECTURES = new FileMenuTableStruct(
            "editor.runtime.menueventsmanager.menus.ArchitectureBuilderBranch")
            .with(FileMenuAction.NEW, "newArchitecture")
            .with(FileMenuAction.DUPLICATE, "duplicateArchitecture")
            .with(FileMenuAction.SAVE, "save")
            .with(FileMenuAction.REVERT, "revert");
    public static final FileMenuTableStruct FILE_MENU_SHIP_STYLES = new FileMenuTableStruct(
            "editor.runtime.menueventsmanager.menus.StyleBuilderBranch")
            .with(FileMenuAction.NEW, "newStyle")
            .with(FileMenuAction.DUPLICATE, "duplicateStyle")
            .with(FileMenuAction.SAVE, "save")
            .with(FileMenuAction.REVERT, "revert");
    public static final FileMenuTableStruct FILE_MENU_CONSTRUCTS = new FileMenuTableStruct(
            "editor.runtime.menueventsmanager.menus.ConstructEditorBranch")
            .with(FileMenuAction.NEW, "newConstruct")
            .with(FileMenuAction.DUPLICATE, "duplicateConstruct")
            .with(FileMenuAction.SAVE, "save")
            .with(FileMenuAction.REVERT, "revert")
            .with(FileMenuAction.UNDO, "undo")
            .with(FileMenuAction.REDO, "redo");
    public static final FileMenuTableStruct FILE_MENU_DIALOGUE_TRAINER = new FileMenuTableStruct(
            "editor.runtime.menueventsmanager.menus.DialogueTrainerBranch")
            .with(FileMenuAction.SAVE, "save");
    public static final FileMenuTableStruct FILE_MENU_CONNECTIONS = new FileMenuTableStruct(
            "editor.runtime.menueventsmanager.menus.ConstructEditorBranch")
            .with(FileMenuAction.SAVE, "saveConnections")
            .with(FileMenuAction.REVERT, "revertConnections");
    public static final FileMenuTableStruct FILE_MENU_LAYOUTS = new FileMenuTableStruct(
            "editor.runtime.menueventsmanager.menus.LayoutPlannerBranch")
            .with(FileMenuAction.NEW, "newLayout")
            .with(FileMenuAction.DUPLICATE, "duplicateLayout")
            .with(FileMenuAction.SAVE, "save")
            .with(FileMenuAction.REVERT, "revert");
    public static final FileMenuTableStruct FILE_MENU_BIOME_PLANNER = new FileMenuTableStruct(
            "editor.runtime.menueventsmanager.menus.BiomePlannerBranch")
            .with(FileMenuAction.NEW, "newBiome")
            .with(FileMenuAction.DUPLICATE, "duplicateBiome")
            .with(FileMenuAction.DELETE, "deleteBiome");
    public static final FileMenuTableStruct FILE_MENU_SHIPWRIGHT = new FileMenuTableStruct(
            "application.bootstrap.menupipeline.menueventsmanager.menus.shipwright.ShipwrightBranch")
            .with(FileMenuAction.NEW, "newShip")
            .with(FileMenuAction.SAVE, "saveShip")
            .with(FileMenuAction.UNDO, "undo")
            .with(FileMenuAction.REDO, "redo");
    public static final FileMenuTableStruct FILE_MENU_STRUCTURE_TABLE = new FileMenuTableStruct(
            "application.bootstrap.menupipeline.menueventsmanager.menus.structuretable.StructureTableBranch")
            .with(FileMenuAction.NEW, "newStructure")
            .with(FileMenuAction.OPEN, "openStructureList")
            .with(FileMenuAction.SAVE, "saveStructure")
            .with(FileMenuAction.UNDO, "undo")
            .with(FileMenuAction.REDO, "redo");
    public static final FileMenuTableStruct FILE_MENU_SHIP_DESIGNS = new FileMenuTableStruct(
            "application.bootstrap.menupipeline.menueventsmanager.menus.shipdesign.ShipDesignBranch")
            .with(FileMenuAction.NEW, "newDesign")
            .with(FileMenuAction.OPEN, "openDesignList")
            .with(FileMenuAction.SAVE, "saveDesign")
            .with(FileMenuAction.DELETE, "deleteDesign")
            .with(FileMenuAction.UNDO, "undo")
            .with(FileMenuAction.REDO, "redo");

    // Name Dialog
    public static final int NAME_INPUT_MAX_LENGTH = 32;
    public static final int TEXT_INPUT_MAX_LENGTH = 256;
    public static final String DIALOG_TITLE_CREATE_LAYOUT = "New Layout";
    public static final String DIALOG_TITLE_NEW_ITEM = "New Item";
    public static final String DIALOG_TITLE_RENAME_PART = "Rename Part";
    public static final String DIALOG_TITLE_NEW_ENTRY = "New";
    public static final String DIALOG_TITLE_NEW_KEY = "New Key";
    public static final String DIALOG_TITLE_DUPLICATE_KEY = "Duplicate As";
    public static final String DIALOG_TITLE_EDIT_PREFIX = "Edit ";
    public static final String DIALOG_TITLE_DELETE_PREFIX = "Type ";
    public static final String DIALOG_TITLE_DELETE_SUFFIX = " to delete it";
    public static final String DIALOG_TITLE_SAVE_OVER_PREFIX = "Save over ";
    public static final String DIALOG_TITLE_SAVE_OVER_SUFFIX = "?";
    public static final String DIALOG_TITLE_COPY_PREFIX = "Copy ";
    public static final String DIALOG_TITLE_COPY_SUFFIX = " as";
    public static final String DIALOG_TITLE_EDIT_VALUE = "Edit Value";
    public static final String DIALOG_TITLE_NEW_IMAGE = "Name the New Image";
    public static final String DIALOG_TITLE_NEW_MATERIAL = "Name the New Material";
    public static final String DIALOG_TITLE_NEW_CLIP = "New Clip";
    public static final String DIALOG_TITLE_NEW_TREE = "New Animation Tree";
    public static final String DIALOG_TITLE_NEW_LAYER = "New Layer";
    public static final String DIALOG_TITLE_RENAME_LAYER = "Rename Layer";
    public static final String DIALOG_TITLE_NEW_NODE = "New Node";
    public static final String DIALOG_TITLE_RENAME_NODE = "Rename Node";
    public static final String DIALOG_TITLE_NEW_RECORDING = "New media file: type its name";
    public static final String DIALOG_TITLE_DUPLICATE_RECORDING = "Copy media file as";
    public static final String DIALOG_TITLE_RENAME_TAKE = "Rename Take";
    public static final String DIALOG_TITLE_NEST_SELECTION = "Nest Selection As";
    public static final String DIALOG_TITLE_KEY_VALUE = "Key Value";
    public static final String DIALOG_TITLE_SOUND_VOLUME = "Sound Volume (%)";
    public static final String DIALOG_TITLE_LANE_NAME = "Lane Name (empty for its number)";
    public static final String DIALOG_TITLE_SOUND_PITCH = "Sound Pitch (%)";
    public static final String DIALOG_TITLE_SOUND_LENGTH = "Sound Length (seconds)";
    public static final String DIALOG_TITLE_TRANSITION_LENGTH = "Transition Length (seconds)";
    public static final String DIALOG_TITLE_PLACEMENT_X = "Placement X";
    public static final String DIALOG_TITLE_PLACEMENT_Z = "Placement Z";
    public static final String DIALOG_TITLE_CAMERA_NAME = "Camera Name";
    public static final String DIALOG_TITLE_CAMERA_HEIGHT = "Camera Height";
    public static final String DIALOG_TITLE_CAMERA_YAW = "Camera Yaw";
    public static final String DIALOG_TITLE_CAMERA_PITCH = "Camera Pitch";

    // time left is estimated once a few frames have been made
    public static final int EXPORT_DIALOG_FILL_STEPS = 200;
    public static final long EXPORT_DIALOG_REFRESH_NANOS = 250_000_000L;
    public static final int EXPORT_DIALOG_ESTIMATE_FRAMES = 3;
    public static final long EXPORT_DIALOG_TIME_UNSET = -1L;
    public static final int EXPORT_DIALOG_SECONDS_PER_MINUTE = 60;
    public static final int EXPORT_DIALOG_SECONDS_PER_HOUR = 3600;
    public static final String EXPORT_DIALOG_TITLE_EXPORTING = "Exporting video";
    public static final String EXPORT_DIALOG_TITLE_EXPORTED = "Video exported";
    public static final String EXPORT_DIALOG_TITLE_FAILED = "Export failed";
    public static final String EXPORT_DIALOG_TITLE_CANCELLED = "Export cancelled";
    public static final String EXPORT_DIALOG_TITLE_REFUSED = "Could not export";
    public static final String EXPORT_DIALOG_BUTTON_CANCEL = "Cancel";
    public static final String EXPORT_DIALOG_BUTTON_CLOSE = "OK";
    public static final String EXPORT_DIALOG_TEXT_PREPARING = "Loading the world around the camera";
    public static final String EXPORT_DIALOG_TEXT_ESTIMATING = "estimating";
    public static final String EXPORT_DIALOG_TEXT_EMPTY = "";
    public static final String EXPORT_DIALOG_TEXT_WAIT = "The editor is held until the video is finished";
    public static final String EXPORT_DIALOG_TEXT_SAVED_IN = "Saved in ";
    public static final String EXPORT_DIALOG_FORMAT_FILE = "%s   %d x %d   %d fps   %s";
    public static final String EXPORT_DIALOG_FORMAT_FRAMES = "Frame %d of %d   %d%%";
    public static final String EXPORT_DIALOG_FORMAT_FRAMES_DONE = "%d frames";
    public static final String EXPORT_DIALOG_FORMAT_TIME = "Elapsed %s   Remaining %s";
    public static final String EXPORT_DIALOG_FORMAT_TOOK = "Took %s";
    public static final String EXPORT_DIALOG_FORMAT_MINUTES = "%d:%02d";
    public static final String EXPORT_DIALOG_FORMAT_HOURS = "%d:%02d:%02d";

    // Settings Dialog — pages, sections and notes
    public static final String SETTINGS_GROUP_EDITOR = "Editor";
    public static final String SETTINGS_GROUP_PREVIEW = "Preview";
    public static final String SETTINGS_TAB_GENERAL = "General";
    public static final String SETTINGS_TAB_SHORTCUTS = "Shortcuts";
    public static final String SETTINGS_TAB_COLORS = "Color Scheme";
    public static final String SETTINGS_TAB_GRAPHICS = "Graphics";
    public static final String SETTINGS_TAB_EFFECTS = "Effects";
    public static final String SETTINGS_TAB_GAMEPLAY = "Gameplay";
    public static final String SETTINGS_TAB_CONTROLS = "Controls";
    public static final String SETTINGS_SECTION_PREVIEW_WORLD = "Preview World";
    public static final String SETTINGS_SECTION_SURFACES = "Surfaces";
    public static final String SETTINGS_SECTION_CONTROLS = "Controls";
    public static final String SETTINGS_SECTION_TEXT = "Text";
    public static final String SETTINGS_SECTION_FRAME = "Window Frame";
    public static final String SETTINGS_NOTE_WINDOW = "Sets the editor's own window";
    public static final String SETTINGS_NOTE_SAVED = "Every setting is saved to EditorSettings when this dialog closes";
    public static final String SETTINGS_NOTE_PREVIEW = "Applies to every Preview tab";
    public static final String SETTINGS_NOTE_WORLD_APPLY = "World changes apply when this dialog closes";
    public static final String SETTINGS_NOTE_CONTROLS = "Click an action, then press its new key or button";
    public static final String SETTINGS_NOTE_SHORTCUTS =
            "Click a shortcut, then press its new keys; it saves to its tool's file";
    public static final String SETTINGS_NOTE_COLORS = "Click a color to edit it; the editor follows as you change it";

    // Settings Dialog — the active tab and a row waiting for keys are tinted with the accent
    public static final float SETTINGS_TAB_ACTIVE_ALPHA = 0.32f;
    public static final float SETTINGS_CAPTURE_ALPHA = 0.45f;

    // Sliders — every slider in the editor sets its value at one of this many steps along its track
    public static final int SLIDER_STEPS = 200;

    // Settings Dialog — status text
    public static final String SETTINGS_STATUS_NONE = "";
    public static final String SETTINGS_STATUS_CAPTURE_BINDING = "Press a key or mouse button, or Escape to cancel";
    public static final String SETTINGS_STATUS_CAPTURE_PRESSED = "Press the new keys, or Escape to cancel";
    public static final String SETTINGS_STATUS_CAPTURE_HELD =
            "Press a key, or press and let go of modifiers, or Escape to cancel";
    public static final String SETTINGS_STATUS_CONTROLS_RESET = "Controls reset to their defaults";
    public static final String SETTINGS_STATUS_COLORS_RESET = "Color scheme reset to its defaults";
    public static final String SETTINGS_STATUS_COLOR_RESET_SUFFIX = " reset to its default";

    // Settings Dialog — shortcuts
    public static final String SETTINGS_SHORTCUT_CAPTURE_PROMPT = "Press keys";
    public static final String SETTINGS_SHORTCUT_HELD_SUFFIX = " (hold)";
    public static final String SETTINGS_SHORTCUT_FORMAT_SAVED = "%s is now %s";
    public static final String SETTINGS_SHORTCUT_FORMAT_CLASH = "%s is already %s in this tool";
    public static final String SETTINGS_SHORTCUT_FORMAT_UNSAVED =
            "%s has unsaved edits; save or revert it in the Info Panel first";
    public static final String SETTINGS_SHORTCUT_FORMAT_MISSING = "%s is no longer in %s; reopen the editor to load it";
    public static final String SETTINGS_SHORTCUT_REFUSED_PREFIX = "Not saved: ";

    // Settings Dialog — color scheme
    public static final String SETTINGS_COLOR_BACKGROUND = "Background";
    public static final String SETTINGS_COLOR_PANEL = "Panel";
    public static final String SETTINGS_COLOR_HEADER = "Header";
    public static final String SETTINGS_COLOR_OUTLINE = "Outline";
    public static final String SETTINGS_COLOR_SHADOW = "Shadow";
    public static final String SETTINGS_COLOR_CONTROL = "Control";
    public static final String SETTINGS_COLOR_CONTROL_HOVER = "Control Hover";
    public static final String SETTINGS_COLOR_ACCENT = "Accent";
    public static final String SETTINGS_COLOR_ACCENT_HOVER = "Accent Hover";
    public static final String SETTINGS_COLOR_DANGER = "Danger";
    public static final String SETTINGS_COLOR_TEXT = "Text";
    public static final String SETTINGS_COLOR_TEXT_MUTED = "Muted Text";
    public static final String SETTINGS_COLOR_TEXT_ON_ACCENT = "Text on Accent";
    public static final String SETTINGS_COLOR_FRAME = "Title Bar";
    public static final String SETTINGS_COLOR_FRAME_OUTLINE = "Window Border";
    public static final String SETTINGS_COLOR_WINDOW_ACTIVE = "Active Window";
    public static final String SETTINGS_COLOR_WINDOW_HOVER = "Hovered Window";
    public static final String[] SETTINGS_COLOR_CHANNEL_LABELS = { "Red", "Green", "Blue", "Alpha" };
    public static final String SETTINGS_ACTION_ENTER_HEX = "Enter Hex Value";
    public static final String SETTINGS_ACTION_RESET_COLOR = "Reset to Default";
    public static final String SETTINGS_ACTION_RESET_COLORS = "Reset Color Scheme";
    public static final String SETTINGS_DIALOG_TITLE_HEX_PREFIX = "Hex Value of ";
    public static final String SETTINGS_FORMAT_HEX = "#%02X%02X%02X%02X";
    public static final String SETTINGS_HEX_PREFIX = "#";
    public static final int SETTINGS_HEX_DIGITS_PER_CHANNEL = 2;
    public static final int SETTINGS_HEX_RADIX = 16;

    // Tabs
    public static final String SHIPWRIGHT_LAYER_TITLE = "Decks";
    public static final String SHIPWRIGHT_PALETTE_ROW_ENTRY = "entry:";
    public static final int SHIPWRIGHT_PALETTE_REVISION_SPAN = 4096;
    public static final String STRUCTURE_TABLE_LAYER_TITLE = "Storeys";

    // Hint Bar
    public static final String HINT_BAR_CONTEXT_OPEN = "(";
    public static final int HINT_BAR_ENTRY_LABEL = 0;

    // Commands
    public static final String COMMAND_MESSAGE_NO_ACTION = " has no action for command: ";

    // Commands — Camera
    public static final String COMMAND_FLY = "fly";
    public static final String COMMAND_MESSAGE_FREE_CAMERA_ON = ": free flying";
    public static final String COMMAND_MESSAGE_FREE_CAMERA_OFF = ": back on foot";

    // Commands — Items
    public static final String COMMAND_GIVE = "give";
    public static final String COMMAND_MESSAGE_ITEM_UNKNOWN = ": no item is named ";
    public static final String COMMAND_MESSAGE_ITEM_GIVEN = ": given ";
    public static final String COMMAND_MESSAGE_ITEM_NO_ROOM = ": no room in the backpack or hands for ";
    public static final String COMMAND_MESSAGE_ITEM_NO_CHARACTER = ": free flying, so there is no character to give ";

    // Commands — Vehicles
    public static final String COMMAND_SPAWN_VEHICLE = "spawnvehicle";
    public static final String COMMAND_REMOVE_VEHICLE = "removevehicle";
    public static final String COMMAND_MESSAGE_VEHICLE_UNKNOWN = ": no vehicle is named ";
    public static final String COMMAND_MESSAGE_VEHICLE_SPAWNED = ": spawned ";
    public static final String COMMAND_MESSAGE_VEHICLE_REMOVED = ": removed ";
    public static final String COMMAND_MESSAGE_VEHICLE_NONE_NEAR = ": no vehicle lies near enough to remove";
    public static final String COMMAND_MESSAGE_VEHICLE_NO_CHARACTER = ": free flying, so there is no character"
            + " to spawn beside: ";
    public static final float DEV_VEHICLE_REMOVE_REACH = 24f;

    // Commands — Teleport
    public static final String COMMAND_TELEPORT = "teleport";
    public static final String COMMAND_MESSAGE_TELEPORT_INVALID = ": a chunk coordinate must be a whole number, not ";
    public static final String COMMAND_MESSAGE_TELEPORT_NO_PLAYER = ": no player to move";
    public static final String COMMAND_MESSAGE_TELEPORT_MOVED = ": moved to chunk ";
    public static final String COMMAND_MESSAGE_TELEPORT_SEPARATOR = ", ";

    // Commands — Time
    public static final String COMMAND_TIME = "time";
    public static final String COMMAND_DAWN = "dawn";
    public static final String COMMAND_NOON = "noon";
    public static final String COMMAND_DUSK = "dusk";
    public static final String COMMAND_MIDNIGHT = "midnight";
    public static final double COMMAND_TIME_RAW_MIDNIGHT = 0.0;
    public static final String COMMAND_MESSAGE_TIME_UNKNOWN_UNIT = ": no time unit is named ";
    public static final String COMMAND_MESSAGE_TIME_UNIT_HINT = ", use one of: ";
    public static final String COMMAND_MESSAGE_TIME_UNAVAILABLE = ": this world's calendar has no ";
    public static final String COMMAND_MESSAGE_TIME_INVALID = ": time moves by a whole number, such as 3 or -3, not ";
    public static final String COMMAND_MESSAGE_TIME_BEFORE_CALENDAR = ": cannot move the clock before the first day"
            + " of the calendar's starting age";
    public static final String COMMAND_MESSAGE_TIME_AFTER_CALENDAR =
            ": cannot move the clock past the last day of age ";
    public static final String COMMAND_MESSAGE_TIME_MOVED = ": the clock now reads ";

    // value is written
    public static final String DEV_INFO_PROPERTIES_TITLE = "Preview";
    public static final CharacterViewTemplateStruct DEV_INFO_ROW_TEMPLATES = new CharacterViewTemplateStruct(
            "editor/DevInfo/dev_info_header_row",
            null,
            null,
            null,
            "editor/DevInfo/dev_info_text_row",
            null,
            null,
            null,
            "dev_info_row_label",
            "dev_info_row_value",
            null,
            null,
            null,
            null,
            null,
            null,
            null,
            null);
    public static final float DEV_INFO_REFRESH_SECONDS = 0.25f;
    public static final String DEV_INFO_HEADER_POSITION = "Position";
    public static final String DEV_INFO_HEADER_PLACE = "Place";
    public static final String DEV_INFO_HEADER_TIME = "Time";
    public static final String DEV_INFO_HEADER_SKY = "Sky";
    public static final String DEV_INFO_HEADER_WEATHER = "Weather";
    public static final String DEV_INFO_HEADER_RESIDENT = "Resident Faced";
    public static final String DEV_INFO_ROW_WORLD = "World";
    public static final String DEV_INFO_ROW_CHUNK = "Chunk";
    public static final String DEV_INFO_ROW_CANONICAL_CHUNK = "Canonical Chunk";
    public static final String DEV_INFO_ROW_IN_CHUNK = "In Chunk";
    public static final String DEV_INFO_ROW_POSITION = "Position";
    public static final String DEV_INFO_ROW_BIOME = "Biome";
    public static final String DEV_INFO_ROW_LATITUDE = "Latitude";
    public static final String DEV_INFO_ROW_NORTH_HEADING = "North Heading";
    public static final String DEV_INFO_ROW_CLOCK = "Clock";
    public static final String DEV_INFO_ROW_LOCAL_TIME = "Local Solar Time";
    public static final String DEV_INFO_ROW_DAY_LENGTH = "Day Length";
    public static final String DEV_INFO_ROW_YEAR = "Year";
    public static final String DEV_INFO_ROW_ALTITUDE = "Altitude";
    public static final String DEV_INFO_ROW_AIR_ABOVE = "Air Above";
    public static final String DEV_INFO_ROW_HORIZON_DIP = "Horizon Dip";
    public static final String DEV_INFO_ROW_SUN_ELEVATION = "Sun Elevation";
    public static final String DEV_INFO_ROW_SUN_FLATTENING = "Sun Flattening";
    public static final String DEV_INFO_ROW_SUN_DECLINATION = "Sun Declination";
    public static final String DEV_INFO_ROW_SUN_DISTANCE = "Sun Distance";
    public static final String DEV_INFO_ROW_MOON_ELEVATION = "Moon Elevation";
    public static final String DEV_INFO_ROW_MOON_LIT = "Moon Lit";
    public static final String DEV_INFO_ROW_MOON_SIZE = "Moon Size";
    public static final String DEV_INFO_ROW_WEATHER = "Weather";
    public static final String DEV_INFO_ROW_TEMPERATURE = "Temperature";
    public static final String DEV_INFO_ROW_WIND = "Wind Speed";
    public static final String DEV_INFO_ROW_HUMIDITY = "Humidity";
    public static final String DEV_INFO_ROW_CLOUDS = "Cloud Cover";
    public static final String DEV_INFO_ROW_PRECIPITATION = "Precipitation";
    public static final String DEV_INFO_ROW_RESIDENT = "Resident";
    public static final String DEV_INFO_ROW_NAME = "Name";
    public static final String DEV_INFO_ROW_AGE = "Age";
    public static final String DEV_INFO_ROW_BORN = "Born";
    public static final String DEV_INFO_ROW_DIES = "Dies";
    public static final String DEV_INFO_ROW_LINE = "Line";
    public static final String DEV_INFO_LINE_CHILD = "born there";
    public static final String DEV_INFO_LINE_NEWCOMER = "came from elsewhere";
    public static final String DEV_INFO_ROW_HOUSEHOLD = "Household";
    public static final String DEV_INFO_ROW_ACTIVITY = "Doing";
    public static final String DEV_INFO_ROW_POSSESSIONS = "Household Keeps";
    public static final String[] DEV_INFO_HOUSEHOLD_ROLES = {
            "holds a spot of its own", "head of the home", "mate of the head", "elder of the home",
            "child of the home", "kin of the head", "lodges with the family", "has a room at the inn",
            "sleeps rough at the commons", "squats in an empty home", "roams the land"};
    public static final float DEV_INFO_FACED_REACH_BLOCKS = 8f;
    public static final String DEV_INFO_NO_PLAYER = "No player in this window";
    public static final String DEV_INFO_NONE = "None";
    public static final String DEV_INFO_FORMAT_PAIR = "%d, %d";
    public static final String DEV_INFO_FORMAT_TRIPLE = "%.2f, %.2f, %.2f";
    public static final String DEV_INFO_FORMAT_DECIMAL = "%.2f";
    public static final String DEV_INFO_FORMAT_SHARE = "%.4f";
    public static final String DEV_INFO_FORMAT_DEGREES = "%.2f°";
    public static final String DEV_INFO_FORMAT_PERCENT = "%.1f%%";
    public static final String DEV_INFO_FORMAT_HOURS = "%.2f h";
    public static final String DEV_INFO_FORMAT_TEMPERATURE = "%.1f°";
    public static final String DEV_INFO_FORMAT_CLOCK = "%02d:%02d";
    public static final String DEV_INFO_FORMAT_YEARS = "%d years";
    public static final String DEV_INFO_FORMAT_LINE = "tenure %d, %s";
    public static final String DEV_INFO_FORMAT_POSSESSIONS = "%d things, short of %d";

    // Dev Time — units, the groups the command console's dials sit in, and how the clock is described
    public static final String DEV_TIME_UNIT_HOUR = "hour";
    public static final String DEV_TIME_UNIT_MINUTE = "minute";
    public static final String DEV_TIME_UNIT_WEEKDAY = "weekday";
    public static final String DEV_TIME_UNIT_DAY = "day";
    public static final String DEV_TIME_UNIT_MONTH = "month";
    public static final String DEV_TIME_UNIT_SEASON = "season";
    public static final String DEV_TIME_UNIT_YEAR = "year";
    public static final String DEV_TIME_UNIT_AGE = "age";
    public static final String DEV_TIME_UNIT_MOON = "moon";
    public static final String DEV_TIME_TITLE_HOUR = "Hour";
    public static final String DEV_TIME_TITLE_MINUTE = "Minute";
    public static final String DEV_TIME_TITLE_WEEKDAY = "Weekday";
    public static final String DEV_TIME_TITLE_DAY = "Day";
    public static final String DEV_TIME_TITLE_MONTH = "Month";
    public static final String DEV_TIME_TITLE_SEASON = "Season";
    public static final String DEV_TIME_TITLE_YEAR = "Year";
    public static final String DEV_TIME_TITLE_AGE = "Age";
    public static final String DEV_TIME_TITLE_MOON = "Moon";
    public static final String DEV_TIME_GROUP_TIME_OF_DAY = "Time of Day";
    public static final String DEV_TIME_GROUP_CALENDAR = "Calendar";
    public static final String DEV_TIME_GROUP_YEARS = "Years";
    public static final String DEV_TIME_GROUP_MOON = "Moon";
    public static final int DEV_TIME_AGE_SPAN = 999;
    public static final String DEV_TIME_MINUTE_FORMAT = "%02d";
    public static final String DEV_TIME_CLOCK_SEPARATOR = ":";
    public static final String DEV_TIME_DATE_SEPARATOR = ", ";
    public static final String DEV_TIME_WORD_SEPARATOR = " ";
    public static final String DEV_TIME_YEAR_PREFIX = "year ";
    public static final String DEV_TIME_AGE_PREFIX = " of age ";
    public static final String DEV_TIME_MOON_SUFFIX = " moon";
    public static final String[] DEV_TIME_MOON_PHASES = {
            "New", "Waxing Crescent", "First Quarter", "Waxing Gibbous",
            "Full", "Waning Gibbous", "Last Quarter", "Waning Crescent" };

    // Viewports
    public static final String FBO_EDITOR_SCENE = "EditorScene";
    public static final String FBO_EDITOR_OVERLAY = "EditorOverlay";
    public static final String MESH_EDITOR_VIEWPORT_QUAD = "editor/EditorViewportQuad";
    public static final String MESH_EDITOR_OVERLAY_VAO = "editor/CharacterMeshOverlayVAO";

    // unit, the button that pans it and the uniform its mapping is handed to the shaders by
    public static final float FLAT_VIEW_FIT_SHARE = 0.85f;
    public static final float FLAT_VIEW_ZOOM_STEP = 1.15f;
    public static final float FLAT_VIEW_MIN_PIXELS_PER_UNIT = 32f;
    public static final float FLAT_VIEW_MAX_PIXELS_PER_UNIT = 65536f;
    public static final int FLAT_VIEW_BUTTON_PAN = Buttons.RIGHT;
    public static final int FLAT_VIEW_BUTTON_HAND = Buttons.LEFT;
    public static final String FLAT_VIEW_UNIFORM_UV_TO_CLIP = "u_uvToClip";

    // cards are sized and spaced in window pixels; a link and its twin running back are drawn apart by the offset
    public static final String MENU_NODE_GRAPH = "editor/NodeGraph/Graph";
    public static final int ENTRY_NODE_GRAPH_LINKS = 0;
    public static final int ENTRY_NODE_GRAPH_NODES = 1;
    public static final int ENTRY_NODE_GRAPH_STATUS = 2;
    public static final String TEMPLATE_NODE_GRAPH_CARD = "editor/NodeGraph/node_graph_card";
    public static final String TEMPLATE_NODE_GRAPH_LINE = "editor/NodeGraph/node_graph_line";
    public static final String TEMPLATE_NODE_GRAPH_LINK = "editor/NodeGraph/node_graph_link";
    public static final String TEMPLATE_NODE_GRAPH_LINK_END = "editor/NodeGraph/node_graph_link_end";
    public static final String ELEMENT_NODE_GRAPH_CARD_TITLE = "node_graph_card_title";
    public static final String ELEMENT_NODE_GRAPH_CARD_LINES = "node_graph_card_lines";
    public static final float NODE_GRAPH_CARD_WIDTH = 230f;
    public static final float NODE_GRAPH_CARD_HEADER = 28f;
    public static final float NODE_GRAPH_CARD_LINE = 16f;
    public static final float NODE_GRAPH_CARD_PADDING = 8f;
    public static final float NODE_GRAPH_COLUMN_GAP = 72f;
    public static final float NODE_GRAPH_ROW_GAP = 24f;
    public static final float NODE_GRAPH_MARGIN = 24f;
    public static final float NODE_GRAPH_LINK_PIXELS = 2f;
    public static final float NODE_GRAPH_LINK_TWIN_OFFSET = 5f;
    public static final float NODE_GRAPH_LINK_END_DEGREES = 45f;
    public static final float NODE_GRAPH_PICKED_ALPHA = 0.45f;
    public static final float NODE_GRAPH_NODE_ALPHA = 1f;

    // camera keeps its heading
    public static final int VIEW_CAMERA_BUTTON_ORBIT = Buttons.LEFT;
    public static final int VIEW_CAMERA_BUTTON_PAN = Buttons.RIGHT;
    public static final float VIEW_CAMERA_DISTANCE_DEFAULT = 2.2f;
    public static final float VIEW_CAMERA_DISTANCE_MIN = 0.15f;
    public static final float VIEW_CAMERA_SURFACE_DISTANCE_MIN = 0.0005f;
    public static final float VIEW_CAMERA_DISTANCE_MAX = 8f;
    public static final float VIEW_CAMERA_ORBIT_DEGREES_PER_PIXEL = 0.4f;
    public static final float VIEW_CAMERA_ZOOM_FACTOR = 1.08f;
    public static final float VIEW_CAMERA_NEAR_SHARE = 0.02f;
    public static final float VIEW_CAMERA_NEAR_MIN = 0.001f;
    public static final float VIEW_CAMERA_INITIAL_YAW_DEGREES = 35f;
    public static final float VIEW_CAMERA_INITIAL_PITCH_DEGREES = 18f;
    public static final float VIEW_CAMERA_VERTICAL_LEAN = 0.02f;

    // View Camera Share — the kind of view a viewport hands on to the tabs stacked with it; none keeps it its own
    public static final String VIEW_CAMERA_SHARE_NONE = "";
    public static final String VIEW_CAMERA_SHARE_CHARACTER = "character";
    public static final String VIEW_CAMERA_SHARE_WORLD = "world";
    public static final String VIEW_CAMERA_SHARE_VOXEL = "voxel";
    public static final String VIEW_CAMERA_SHARE_SHIP = "ship";
    public static final String VIEW_CAMERA_SHARE_TREE = "tree";
    public static final String VIEW_CAMERA_SHARE_MATERIAL = "material";

    // or along its opposite when the view already does
    public static final String VIEW_GIZMO_MENU = "editor/ViewGizmo/ViewGizmo";
    public static final String[] VIEW_GIZMO_AXES = { "x", "-x", "y", "-y", "z", "-z" };
    public static final float[][] VIEW_GIZMO_AXIS_VECTORS = {
            { 1f, 0f, 0f }, { -1f, 0f, 0f }, { 0f, 1f, 0f }, { 0f, -1f, 0f }, { 0f, 0f, 1f }, { 0f, 0f, -1f } };
    public static final int VIEW_GIZMO_ENTRY_BUBBLES = 0;
    public static final int VIEW_GIZMO_ENTRY_ARMS = VIEW_GIZMO_AXES.length;
    public static final float VIEW_GIZMO_RADIUS_PIXELS = 32f;
    public static final int VIEW_GIZMO_STEPS = 33;
    public static final float VIEW_GIZMO_ARM_PIXELS = 2f;
    public static final float VIEW_GIZMO_FACING_COSINE = 0.999f;

    // each part's size a share of the handle's length
    public static final float TRANSFORM_GIZMO_PIXELS = 72f;
    public static final float TRANSFORM_GIZMO_PICK_PIXELS = 8f;
    public static final float TRANSFORM_GIZMO_SHAFT_SHARE = 0.02f;
    public static final float TRANSFORM_GIZMO_HEAD_SHARE = 0.22f;
    public static final float TRANSFORM_GIZMO_HEAD_WIDTH_SHARE = 0.6f;
    public static final float TRANSFORM_GIZMO_CUBE_SHARE = 0.12f;
    public static final int TRANSFORM_GIZMO_RING_SEGMENTS = 32;
    public static final float[][] TRANSFORM_GIZMO_COLORS = {
            { 0.92f, 0.28f, 0.26f, 0.95f }, { 0.45f, 0.78f, 0.22f, 0.95f }, { 0.26f, 0.52f, 0.95f, 0.95f } };
    public static final float[] TRANSFORM_GIZMO_HOVER_COLOR = { 1f, 0.85f, 0.2f, 1f };

    // Character View — meshes, materials and draw order
    public static final String CHARACTER_VIEW_MESH_GRID = "editor/CharacterViewGrid";
    public static final String CHARACTER_VIEW_MATERIAL_CHARACTER = "editor/CharacterViewCharacterMaterial";
    public static final String CHARACTER_VIEW_MATERIAL_GRID = "editor/CharacterViewGridMaterial";
    public static final String CHARACTER_VIEW_MATERIAL_MARKER = "editor/CharacterViewMarkerMaterial";
    public static final String CHARACTER_VIEW_MATERIAL_MARKER_SELECTED = "editor/CharacterViewMarkerSelectedMaterial";
    public static final String CHARACTER_VIEW_UNIFORM_MODEL = "u_model";
    public static final int CHARACTER_VIEW_DEPTH_GRID = 0;
    public static final int CHARACTER_VIEW_DEPTH_MARKER = 0;
    public static final int CHARACTER_VIEW_DEPTH_SELECTED = 1;
    public static final int CHARACTER_VIEW_LAYER_OVERLAY = RenderSetting.LAYER_WORLD + 1;

    // Character View — markers, sizes in blocks
    public static final float CHARACTER_VIEW_JOINT_SIZE = 0.035f;
    public static final float CHARACTER_VIEW_JOINT_SELECTED_SIZE = 0.06f;
    public static final float CHARACTER_VIEW_STICK_MIN_LENGTH = 0.0001f;
    public static final float CHARACTER_VIEW_STICK_PARALLEL = 0.9f;

    // Character View — marker shapes, by the index the marker pools and bone styles name them with
    public static final int CHARACTER_VIEW_MARKER_SPHERE = 2;
    public static final String[] CHARACTER_VIEW_MARKER_MESHES = {
            "editor/CharacterViewMarker", "editor/CharacterViewBoneOctahedral", "editor/CharacterViewBoneSphere" };
    public static final float[] CHARACTER_VIEW_MARKER_COLOR = { 0.55f, 0.75f, 1.0f, 0.35f };
    public static final String CHARACTER_VIEW_UNIFORM_COLOR = "u_color";

    // Blender's armature display does: each style's widths in blocks or shares, and the named bone colours
    public static final float BONE_DISPLAY_ENVELOPE_SIZE_SHARE = 0.5f;

    // Character View — the frame, its middle a share of the model's height up and its radius reaching the feet
    public static final float CHARACTER_VIEW_FRAME_HEIGHT_SHARE = 0.55f;

    // when the row was listed
    public static final int CHARACTER_VIEW_SLIDER_STEPS = 40;

    // Character View Fold — the label in every tool's header row template that shows whether its rows are folded
    public static final String CHARACTER_VIEW_FOLD_ELEMENT = "row_fold_label";

    // Character View — panel keys, numbers and text
    public static final String CHARACTER_VIEW_KEY_SEPARATOR = ":";
    public static final int CHARACTER_VIEW_LABEL_SLACK = 4;
    public static final char CHARACTER_VIEW_RESOURCE_SEPARATOR = '/';
    public static final char CHARACTER_VIEW_WORD_SEPARATOR = ' ';
    public static final String CHARACTER_VIEW_ZERO_TEXT = "0";
    public static final String[] CHARACTER_VIEW_AXIS_NAMES = { "x", "y", "z" };
    public static final String[] CHARACTER_VIEW_AXIS_LABELS = { "X", "Y", "Z" };
    public static final String CHARACTER_VIEW_COUNT_SEPARATOR = " / ";
    public static final String CHARACTER_VIEW_NONE = "none";
    public static final String CHARACTER_VIEW_YES = "Yes";
    public static final String CHARACTER_VIEW_NO = "No";
    public static final String CHARACTER_VIEW_DIRTY_MARKER = "*";
    public static final String CHARACTER_VIEW_STATUS_SEPARATOR = "  |  ";
    public static final String CHARACTER_VIEW_MESSAGE_PREVIEW_REFUSED = "Preview not rebuilt: ";

    // Character View — docker windows: the menu each fills, its title and row entries, and the titles they show
    public static final String CHARACTER_VIEW_MENU_DOCK = "editor/CharacterDock/Dock";
    public static final int CHARACTER_VIEW_DOCK_ENTRY_TITLE = 0;
    public static final int CHARACTER_VIEW_DOCK_ENTRY_ROWS = 1;
    public static final String CHARACTER_PROPERTIES_TITLE = "Properties";
    public static final String ANIMATION_PROPERTIES_TITLE = "Key";

    // Character View — the row templates of each tool's menu its docker windows fill with
    public static final CharacterViewTemplateStruct CHARACTER_EDITOR_ROW_TEMPLATES = new CharacterViewTemplateStruct(
            "editor/CharacterEditor/character_editor_header_row",
            "editor/CharacterEditor/character_editor_item_row",
            "editor/CharacterEditor/character_editor_item_row_selected",
            "editor/CharacterEditor/character_editor_number_row",
            "editor/CharacterEditor/character_editor_text_row",
            "editor/CharacterEditor/character_editor_choice_row",
            "editor/CharacterEditor/character_editor_action_row",
            "editor/CharacterEditor/character_editor_pair_row",
            "editor/CharacterEditor/character_editor_eye_row",
            "editor/CharacterEditor/character_editor_eye_row_selected",
            "character_editor_row_label",
            "character_editor_row_value",
            "character_editor_row_value_button",
            "character_editor_row_decrease",
            "character_editor_row_increase",
            "character_editor_row_track",
            "character_editor_row_knob",
            "character_editor_row_pair_label",
            "character_editor_row_pair_value",
            "character_editor_row_pair_value_button",
            "character_editor_row_eye",
            "character_editor_row_eye_icon");
    public static final CharacterViewTemplateStruct IMAGE_EDITOR_ROW_TEMPLATES = new CharacterViewTemplateStruct(
            "editor/ImageEditor/image_editor_header_row",
            "editor/ImageEditor/image_editor_item_row",
            "editor/ImageEditor/image_editor_item_row_selected",
            "editor/ImageEditor/image_editor_number_row",
            "editor/ImageEditor/image_editor_text_row",
            "editor/ImageEditor/image_editor_choice_row",
            "editor/ImageEditor/image_editor_action_row",
            "editor/ImageEditor/image_editor_pair_row",
            "image_editor_row_label",
            "image_editor_row_value",
            "image_editor_row_value_button",
            "image_editor_row_decrease",
            "image_editor_row_increase",
            "image_editor_row_track",
            "image_editor_row_knob",
            "image_editor_row_pair_label",
            "image_editor_row_pair_value",
            "image_editor_row_pair_value_button");
    public static final CharacterViewTemplateStruct SHIPWRIGHT_PALETTE_ROW_TEMPLATES = new CharacterViewTemplateStruct(
            "editor/ShipwrightPalette/shipwright_palette_header_row",
            "editor/ShipwrightPalette/shipwright_palette_item_row",
            "editor/ShipwrightPalette/shipwright_palette_item_row_selected",
            null,
            null,
            null,
            null,
            null,
            "shipwright_palette_row_label",
            null,
            null,
            null,
            null,
            null,
            null,
            null,
            null,
            null);
    public static final CharacterViewTemplateStruct ANIMATION_EDITOR_ROW_TEMPLATES = new CharacterViewTemplateStruct(
            "editor/AnimationEditor/animation_editor_header_row",
            "editor/AnimationEditor/animation_editor_item_row",
            "editor/AnimationEditor/animation_editor_item_row_selected",
            "editor/AnimationEditor/animation_editor_number_row",
            "editor/AnimationEditor/animation_editor_text_row",
            "editor/AnimationEditor/animation_editor_choice_row",
            "editor/AnimationEditor/animation_editor_action_row",
            null,
            "animation_editor_row_label",
            "animation_editor_row_value",
            "animation_editor_row_value_button",
            "animation_editor_row_decrease",
            "animation_editor_row_increase",
            "animation_editor_row_track",
            "animation_editor_row_knob",
            null,
            null,
            null);

    // the undo history they record
    public static final int CHARACTER_VIEW_BUTTON_SELECT = Buttons.LEFT;
    public static final int CHARACTER_VIEW_BUTTON_CANCEL = Buttons.RIGHT;
    public static final int[] CHARACTER_VIEW_KEY_AXES = { 88, 89, 90 };
    public static final float CHARACTER_VIEW_PICK_RADIUS_PIXELS = 12f;
    public static final float CHARACTER_VIEW_CLICK_PICK_RADIUS_PIXELS = 75f;
    public static final float CHARACTER_VIEW_PICK_SEGMENT_PIXELS = 7f;
    public static final float CHARACTER_VIEW_SCALE_MIN_PIXELS = 4f;
    public static final float CHARACTER_VIEW_SNAP_DEGREES = 15f;
    public static final float CHARACTER_VIEW_SNAP_SCALE = 0.1f;
    public static final float CHARACTER_VIEW_GIMBAL_LIMIT = 0.99999f;
    public static final float CHARACTER_VIEW_HALF_TURN_DEGREES = 180f;
    public static final int CHARACTER_VIEW_HISTORY_MAX_STEPS = 64;

    // dialogs Import asks through and what both report
    public static final String MODEL_CONFIRM_ADD_BONES = "add";
    public static final String MODEL_DIALOG_ADD_BONES_PREFIX = "The rig lacks ";
    public static final String MODEL_DIALOG_ADD_BONES_SUFFIX = ". Type add to add them to the rig";
    public static final String MODEL_DIALOG_HANG_BONE = "The model has no skin. Type the bone it hangs from";
    public static final String MODEL_DIALOG_TEXTURE_PREFIX = "Type the texture for material ";
    public static final String MODEL_DIALOG_ZONE_PREFIX = "Type the zone (skin, eye, brow, lash, hair, cloth, mouth, "
            + "teeth) for material ";

    // across it at the u given, and its v running from 1 at the root to 0 at the tip as the strand image hangs
    public static final String CHARACTER_HAIR_DEFAULT_TEXTURE = "characters/standard/Hair";
    public static final String CHARACTER_HAIR_DIALOG_NEW = "New hair: its name";
    public static final String CHARACTER_HAIR_DIALOG_RIG = "New hair: the rig it is worn on";
    public static final String CHARACTER_HAIR_DIALOG_OPEN = "Open Hair";
    public static final String CHARACTER_HAIR_DIALOG_IMPORT = "Import Hair";
    public static final String CHARACTER_HAIR_DIALOG_FEATURE =
            "Import: the hair feature it becomes, as folder/Name (an existing one is replaced)";
    public static final String CHARACTER_HAIR_DIALOG_SPRINGS =
            "Import: lay spring chains on the long strands and weigh them on (yes or no)";
    public static final String CHARACTER_HAIR_ANSWER_YES = "yes";
    public static final String CHARACTER_HAIR_ANSWER_NO = "no";

    // Character Rig — rig fields
    public static final String CHARACTER_RIG_FIELD_BONES = "bones";
    public static final String CHARACTER_RIG_FIELD_NAME = "name";

    // colour starts white
    public static final String[] CHARACTER_PAINT_MAP_LABELS = {
            "Albedo", "Normal", "Height", "AO", "Metallic", "Roughness", "Tint" };
    public static final String[] CHARACTER_PAINT_MAP_ALIASES = {
            "albedo", "normal", "height", "ao", "metallic", "roughness", "tint" };
    public static final String[] CHARACTER_PAINT_MAP_SUFFIXES = { "A", "n", "h", "ao", "m", "rough", "tint" };
    public static final String CHARACTER_PAINT_SUFFIX_SEPARATOR = "_";
    public static final String CHARACTER_PAINT_EXTENSION_SEPARATOR = ".";

    // Character Paint — row keys, labels and messages
    public static final String CHARACTER_PAINT_HEADER_COLOR = "Colour";

    // Character Rig — status text
    public static final String CHARACTER_RIG_FIELD_STAMPS = "stamps";

    // its farthest joint, or past this share of its frame bone's largest side, and at least this far
    public static final float CHARACTER_REGION_FRAME_MARGIN = 1.35f;
    public static final float CHARACTER_REGION_FRAME_MIN_RADIUS = 0.08f;
    public static final float CHARACTER_REGION_FRAME_SIZE_SHARE = 0.5f;

    // and a bend or turn shorter than this is none
    public static final float ANIMATION_EDITOR_IK_REACH_MARGIN = 0.0005f;
    public static final float ANIMATION_EDITOR_IK_POLE_EPSILON = 0.000001f;

    // World Map
    public static final String WORLD_MAP_STATUS_X = "X ";
    public static final String WORLD_MAP_STATUS_Z = "   Z ";
    public static final String WORLD_MAP_STATUS_SEPARATOR = "   |   ";
    public static final String WORLD_MAP_STATUS_SCALE = "Blocks per pixel ";
    public static final String WORLD_MAP_STATUS_SCALE_FORMAT = "%.3g";
    public static final String WORLD_MAP_STATUS_LATITUDE = "Latitude ";
    public static final String WORLD_MAP_STATUS_LONGITUDE = "   Longitude ";
    public static final String WORLD_MAP_STATUS_DEGREES_FORMAT = "%.2f°";
    public static final String WORLD_MAP_FOLLOW_ON = "Following";
    public static final String WORLD_MAP_FOLLOW_OFF = "Follow";

    // a construct faces and a camera turned the way it looks, the placement a planner edits in its highlight
    public static final String PLACEMENT_ICON_MESH = "editor/EditorViewportQuad";
    public static final String PLACEMENT_ICON_MATERIAL = "editor/PlacementIconMaterial";
    public static final String PLACEMENT_ICON_UNIFORM_SHAPE = "u_iconShape";
    public static final String PLACEMENT_ICON_UNIFORM_FILL_COLOR = "u_fillColor";
    public static final String PLACEMENT_ICON_UNIFORM_CENTER = "u_markerCenter";
    public static final String PLACEMENT_ICON_UNIFORM_DIRECTION = "u_markerDirection";
    public static final String PLACEMENT_ICON_UNIFORM_SCALE = "u_markerScale";
    public static final float PLACEMENT_ICON_SHAPE_SETTLEMENT = 0f;
    public static final float PLACEMENT_ICON_SHAPE_CONSTRUCT = 1f;
    public static final float PLACEMENT_ICON_SHAPE_CAMERA = 2f;
    public static final float PLACEMENT_ICON_SIZE_PIXELS = 12f;
    public static final float PLACEMENT_ICON_EDITED_SIZE_PIXELS = 16f;
    public static final float[] PLACEMENT_ICON_COLOR_SETTLEMENT = { 0.95f, 0.78f, 0.32f, 1f };
    public static final float[] PLACEMENT_ICON_COLOR_CONSTRUCT = { 0.45f, 0.72f, 0.95f, 1f };
    public static final float[] PLACEMENT_ICON_COLOR_CAMERA = { 0.58f, 0.9f, 0.52f, 1f };
    public static final float[] PLACEMENT_ICON_COLOR_EDITED = { 1f, 0.42f, 0.32f, 1f };

    // Maps — the Maps tab's rows and status, shared by every window whose image carries maps
    public static final String PALETTE_HEADER_NONE = "Nothing to pick from here";

    // open dialog lists, and the titles that dialog takes
    public static final String[] WORKSPACE_FILE_PATTERNS = { "*.arpg" };
    public static final String WORKSPACE_FILE_DESCRIPTION = "AdventureRPG files (*.arpg)";
    public static final String[] WORKSPACE_MODEL_PATTERNS = { "*.arpg", "*.glb" };
    public static final String WORKSPACE_MODEL_DESCRIPTION = "Models (*.arpg) or glTF binaries (*.glb)";
    public static final String WORKSPACE_DIALOG_OPEN_IMAGE = "Open Image";
    public static final String WORKSPACE_DIALOG_OPEN_ITEM = "Open Item";
    public static final String WORKSPACE_DIALOG_OPEN_MATERIAL = "Open Material";
    public static final String WORKSPACE_MESSAGE_OUTSIDE = "Open takes a file from ";

    // its layers, sizes and backgrounds
    public static final String SHIP_DESIGN_USER_DIRECTORY = "Designs";

    // import writes to, the dialogs New, Open and Import ask through, and what they report
    public static final String CHARACTER_MODEL_DIALOG_ITEM = "Import: the item it paints (its full name)";
    public static final String CHARACTER_MODEL_DEFAULT_RIG = "HumanoidRig";
    public static final String CHARACTER_MODEL_DIALOG_NEW = "New model: its name";
    public static final String CHARACTER_MODEL_DIALOG_RIG = "New model: the rig it is built on";
    public static final String CHARACTER_MODEL_DIALOG_OPEN = "Open Model";
    public static final String CHARACTER_MODEL_DIALOG_RACE =
            "Import: the race it joins (a race on its rig, or a new name), or the item it is worn as (its full name)";
    public static final String CHARACTER_MODEL_DIALOG_WORN_GENDER =
            "Import: the gender whose body it fits (empty for every gender)";
    public static final String CHARACTER_MODEL_DIALOG_WORN_SIDE =
            "Import: the side it is worn on, left or right (empty for either)";
    public static final String CHARACTER_MODEL_DIALOG_GENDER = "Import: the gender it is the model of";
    public static final String CHARACTER_MODEL_DIALOG_ENTITY = "Import: an entity to make of the race (empty for none)";
    public static final String IMAGE_IMPORT_DIALOG_PACK = "Import: texture pack (a folder under textures)";
    public static final String IMAGE_IMPORT_DIALOG_TILE = "Import: texture name";
    public static final int IMAGE_EDITOR_SIZE_STEP = 16;
    public static final int IMAGE_EDITOR_SIZE_DEFAULT = 1024;
    public static final String[] IMAGE_EDITOR_BACKGROUND_LABELS = { "Transparent", "White", "Black", "Paint Colour" };
    public static final int IMAGE_EDITOR_BACKGROUND_DEFAULT = 1;

    // New Image Dialog — its menu, rows and entry points, the fields its rows hand back, and its text
    public static final String MENU_NEW_IMAGE_DIALOG = "editor/NewImageDialog/Dialog";
    public static final String MENU_NEW_IMAGE_HEADER_ROW = "editor/NewImageDialog/new_image_header_row";
    public static final String MENU_NEW_IMAGE_SLIDER_ROW = "editor/NewImageDialog/new_image_slider_row";
    public static final String MENU_NEW_IMAGE_OPTION_ROW = "editor/NewImageDialog/new_image_option_row";
    public static final String MENU_NEW_IMAGE_TEXT_ROW = "editor/NewImageDialog/new_image_text_row";
    public static final int ENTRY_NEW_IMAGE_TITLE = 0;
    public static final int ENTRY_NEW_IMAGE_OPTIONS = 1;
    public static final int ENTRY_NEW_IMAGE_STATUS = 2;
    public static final String ELEMENT_NEW_IMAGE_ROW_LABEL = "new_image_row_label";
    public static final String ELEMENT_NEW_IMAGE_ROW_VALUE = "new_image_row_value";
    public static final String ELEMENT_NEW_IMAGE_ROW_VALUE_BUTTON = "new_image_row_value_button";
    public static final String ELEMENT_NEW_IMAGE_ROW_PREVIOUS = "new_image_row_previous";
    public static final String ELEMENT_NEW_IMAGE_ROW_NEXT = "new_image_row_next";
    public static final String ELEMENT_NEW_IMAGE_SLIDER_TRACK = "new_image_slider_track";
    public static final String ELEMENT_NEW_IMAGE_SLIDER_KNOB = "new_image_slider_knob";
    public static final String NEW_IMAGE_FIELD_NAME = "name";
    public static final String NEW_IMAGE_FIELD_WIDTH = "width";
    public static final String NEW_IMAGE_FIELD_HEIGHT = "height";
    public static final String NEW_IMAGE_FIELD_BACKGROUND = "background";
    public static final String NEW_IMAGE_TITLE = "New Image";
    public static final String NEW_IMAGE_HINT = "The first layer is filled with the background";
    public static final String NEW_IMAGE_HEADER = "Image";
    public static final String NEW_IMAGE_LABEL_NAME = "Name";
    public static final String NEW_IMAGE_LABEL_WIDTH = "Width";
    public static final String NEW_IMAGE_LABEL_HEIGHT = "Height";
    public static final String NEW_IMAGE_LABEL_BACKGROUND = "Background";

    // Info Dialog — New, Duplicate and Delete of a content entry
    public static final String MENU_INFO_DIALOG = "editor/InfoDialog/Dialog";
    public static final String MENU_INFO_DIALOG_HEADER_ROW = "editor/InfoDialog/info_dialog_header_row";
    public static final String MENU_INFO_DIALOG_SLIDER_ROW = "editor/InfoDialog/info_dialog_slider_row";
    public static final String MENU_INFO_DIALOG_OPTION_ROW = "editor/InfoDialog/info_dialog_option_row";
    public static final String MENU_INFO_DIALOG_TEXT_ROW = "editor/InfoDialog/info_dialog_text_row";
    public static final int ENTRY_INFO_DIALOG_TITLE = 0;
    public static final int ENTRY_INFO_DIALOG_OPTIONS = 1;
    public static final int ENTRY_INFO_DIALOG_STATUS = 2;
    public static final int ENTRY_INFO_DIALOG_CONFIRM = 3;
    public static final String ELEMENT_INFO_DIALOG_ROW_LABEL = "info_dialog_row_label";
    public static final String ELEMENT_INFO_DIALOG_ROW_VALUE = "info_dialog_row_value";
    public static final String ELEMENT_INFO_DIALOG_ROW_VALUE_BUTTON = "info_dialog_row_value_button";
    public static final String ELEMENT_INFO_DIALOG_ROW_PREVIOUS = "info_dialog_row_previous";
    public static final String ELEMENT_INFO_DIALOG_ROW_NEXT = "info_dialog_row_next";
    public static final String ELEMENT_INFO_DIALOG_SLIDER_TRACK = "info_dialog_slider_track";
    public static final String ELEMENT_INFO_DIALOG_SLIDER_KNOB = "info_dialog_slider_knob";
    public static final String INFO_DIALOG_FIELD_NAME = "#name";
    public static final String INFO_DIALOG_HEADER_NAME = "Name";
    public static final String INFO_DIALOG_HEADER_FIELDS = "Fields";
    public static final String INFO_DIALOG_HEADER_USES = "Where it is named";
    public static final String INFO_DIALOG_LABEL_NAME = "Name";
    public static final String INFO_DIALOG_CONFIRM_CREATE = "Create";
    public static final String INFO_DIALOG_CONFIRM_DELETE = "Delete";
    public static final String INFO_DIALOG_READY_CREATE = "Ready to create";
    public static final String INFO_DIALOG_READY_DELETE = "Nothing else names it: ready to delete";
    public static final String INFO_DIALOG_READY_DELETE_PLAN = "Ready to delete: every use is removed or replaced";

    // face turns toward the viewer from the least shade given
    public static final int STAMP_TILES_PER_ROW = 3;
    public static final String STAMP_DETAIL_CATEGORY = "Category: ";
    public static final String STAMP_DETAIL_BONES = "Bones: ";
    public static final String STAMP_DETAIL_FACES = "Faces: ";
    public static final String STAMP_DETAIL_PLUG = "Joins a host at: ";
    public static final String STAMP_DETAIL_ROOT = "Root part: placed at the centre of a blank canvas";
    public static final String STAMP_DETAIL_SOCKETS = "Sockets: ";
    public static final String STAMP_DETAIL_NONE = "No stamp chosen";
    public static final String IMAGE_STAMP_DETAIL_EMPTY = "No pictures: put PNG files in the workspace's Stamps folder";
    public static final String IMAGE_STAMP_DETAIL_SIZE = "Picture: ";
    public static final String IMAGE_STAMP_DETAIL_BY = " x ";
    public static final String STAMP_DETAIL_SOCKET_PREFIX = "Socket: ";
    public static final String STAMP_DETAIL_SEPARATOR = ", ";

    // take their corners in the mirrored order; a joined part's names take the first number past every name taken
    public static final float CHARACTER_STAMP_LOOP_SNAP_PIXELS = 24f;
    public static final float CHARACTER_STAMP_TURN_DEGREES_PER_PIXEL = 0.5f;
    public static final String CHARACTER_STAMP_MESSAGE_BODY_ONLY = "A part joins the body in a still pose: pick the"
            + " Body or a body layer, a still pose under Pose and Preview Springs off, or press Esc to put the part"
            + " down";
    public static final String CHARACTER_STAMP_MESSAGE_ROOT = "A root part starts the body over at its centre;"
            + " click to replace the body with it (Undo brings it back)";

    // a click lays one piece however the hand shakes
    public static final float TOOL_CONSTRUCT_DRAG_THRESHOLD_PIXELS = 6f;

    // how many scale heights the air's shell stands, and the names of its four layers
    public static final String GLOBE_SPACE_MESH = "editor/EditorViewportQuad";
    public static final String GLOBE_SPACE_MATERIAL = "editor/GlobeSpaceMaterial";
    public static final String GLOBE_SPACE_UNIFORM_VIEW_RECT = "u_viewRect";
    public static final String GLOBE_SPACE_UNIFORM_CAMERA = "u_globeCamera";
    public static final String GLOBE_SPACE_UNIFORM_FORWARD = "u_globeForward";
    public static final String GLOBE_SPACE_UNIFORM_RIGHT = "u_globeRight";
    public static final String GLOBE_SPACE_UNIFORM_UP = "u_globeUp";
    public static final String GLOBE_SPACE_UNIFORM_PIXEL_ANGLE = "u_pixelAngle";
    public static final String GLOBE_SPACE_UNIFORM_SHOW_STARS = "u_showStars";
    public static final String GLOBE_SPACE_UNIFORM_SHOW_SUN = "u_showSun";
    public static final String GLOBE_SPACE_UNIFORM_SHOW_MOON = "u_showMoon";
    public static final String GLOBE_SPACE_UNIFORM_SHOW_ATMOSPHERE = "u_showAtmosphere";
    public static final String GLOBE_SPACE_UNIFORM_SIDEREAL_TURN = "u_siderealTurn";
    public static final String GLOBE_SPACE_UNIFORM_SUN_DIRECTION = "u_sunDirection";
    public static final String GLOBE_SPACE_UNIFORM_SUN_RADIUS = "u_sunRadius";
    public static final String GLOBE_SPACE_UNIFORM_MOON_CENTER = "u_moonCenter";
    public static final String GLOBE_SPACE_UNIFORM_MOON_RADIUS = "u_moonRadius";
    public static final String GLOBE_SPACE_UNIFORM_MOON_TEXTURE = "u_moonTexture";
    public static final String GLOBE_SPACE_UNIFORM_RAYLEIGH_HEIGHT = "u_rayleighHeight";
    public static final String GLOBE_SPACE_UNIFORM_MIE_HEIGHT = "u_mieHeight";
    public static final String GLOBE_SPACE_UNIFORM_ATMOSPHERE_HEIGHT = "u_atmosphereHeight";
    public static final double GLOBE_SPACE_SUN_ANGULAR_RADIUS = 0.004652;
    public static final float GLOBE_SPACE_MIE_HEIGHT_SHARE = 0.15f;
    public static final float GLOBE_SPACE_ATMOSPHERE_SCALE_HEIGHTS = 12.5f;

    // Biome Grid — the elements every planner shows the biome planner's grid cells with
    public static final String BIOME_GRID_ELEMENT_CELL_SWATCH = "biome_planner_cell_swatch";
    public static final String BIOME_GRID_ELEMENT_CELL_LABEL = "biome_planner_cell_label";

    // drawn see-through in its material's color over what is laid: a highlight, a connector's entrance and its exit
    public static final float VOXEL_PREVIEW_MIN_RADIUS_BLOCKS = 1f;
    public static final int VOXEL_PREVIEW_DEPTH = 0;
    public static final int VOXEL_PREVIEW_OVERLAY_DEPTH = 1;
    public static final int VOXEL_PREVIEW_OVERLAY_HIGHLIGHT = 0;
    public static final int VOXEL_PREVIEW_OVERLAY_ENTRANCE = 1;
    public static final int VOXEL_PREVIEW_OVERLAY_EXIT = 2;
    public static final String[] VOXEL_PREVIEW_OVERLAY_MATERIALS = {
            "editor/VoxelPreviewHighlightMaterial",
            "editor/VoxelPreviewEntranceMaterial",
            "editor/VoxelPreviewExitMaterial" };

    // blocks high unless a viewer cuts it away
    public static final String ITEM_VIEWER_MATERIAL = "editor/ShipViewerMaterial";
    public static final String ITEM_VIEWER_PAINTED_MATERIAL = "editor/ShipViewerPaintedMaterial";
    public static final String ITEM_VIEWER_UNIFORM_CUTAWAY_HEIGHT = "u_cutawayHeight";
    public static final float ITEM_VIEWER_CUTAWAY_NONE = 100000f;

    // prefixes its Palette rows carry, its Preview actions, the text of its labels and its messages
    public static final int LAYOUT_PLANNER_STEP_DOWN = -1;
    public static final int LAYOUT_PLANNER_STEP_UP = 1;

    // mesh is drawn from, and the names new parts take
    public static final String ITEM_EDITOR_DEFINITION_FILE = "EditorItems";

    // Item Workspace — the workspace folder items are kept in until imported, and the dialog Import asks through
    public static final String ITEM_IMPORT_DIALOG_DEFINITION = "Import: item file the item joins";

    // orders of a face and of a wall's back, and how a corner's position packs into one key
    public static final String ITEM_BAKE_RIG = "ItemRig";
    public static final String ITEM_BAKE_MODEL_FOLDER = "items/";

    // MaterialParameter order, and a normal map's encoding about its middle
    public static final int MATERIALS_MAP_AMBIENT_OCCLUSION = 3;

    // as the Material Viewer's texture, and how many edits Undo reaches back
    public static final String[] MATERIALS_IMAGE_PATTERNS = { "*.png" };
    public static final String MATERIALS_IMAGE_DESCRIPTION = "PNG images (*.png)";
    public static final String MATERIALS_DIALOG_CHOOSE_IMAGE = "Choose the Map's Image";

    // tab makes a frame
    public static final int MATERIALS_THUMBNAILS_PER_FRAME = 6;

    // Material Rows — the Properties tab's keys, headers and words for the material chosen
    public static final String MATERIALS_PROPERTIES_TITLE = "Material";
    public static final CharacterViewTemplateStruct MATERIALS_ROW_TEMPLATES = new CharacterViewTemplateStruct(
            "editor/Materials/material_header_row",
            "editor/Materials/material_text_row",
            "editor/Materials/material_text_row",
            "editor/Materials/material_number_row",
            "editor/Materials/material_text_row",
            "editor/Materials/material_choice_row",
            "editor/Materials/material_action_row",
            null,
            "material_row_label",
            "material_row_value",
            "material_row_value_button",
            "material_row_decrease",
            "material_row_increase",
            "material_row_track",
            "material_row_knob",
            null,
            null,
            null);

    // field's key reads as words split at this mark
    public static final int INFO_SLIDER_STEPS = 40;

    // project's assets are so it is dragged in as it lies
    public static final String RECORDER_PLAYER_DISPLAY_NAME = "Player";
    public static final float RECORDER_SOUND_JUMP_SECONDS = 0.25f;

    // shorter than this; a sound is taken hold of this near its bar

    // clip is opened by two clicks this close

    // are built from
    public static final String RECORDER_TRANSPORT_PROPERTIES_TITLE = "Music";
    public static final CharacterViewTemplateStruct RECORDER_MUSIC_ROW_TEMPLATES = new CharacterViewTemplateStruct(
            "editor/Recorder/music_header_row",
            "editor/Recorder/music_item_row",
            "editor/Recorder/music_item_row_selected",
            "editor/Recorder/music_number_row",
            "editor/Recorder/music_text_row",
            "editor/Recorder/music_choice_row",
            "editor/Recorder/music_action_row",
            null,
            "music_row_label",
            "music_row_value",
            "music_row_value_button",
            "music_row_decrease",
            "music_row_increase",
            "music_row_track",
            "music_row_knob",
            null,
            null,
            null);

    // go where it was pressed
    public static final CharacterViewTemplateStruct RECORDER_TAKE_ROW_TEMPLATES = new CharacterViewTemplateStruct(
            "editor/Recorder/music_header_row",
            "editor/Recorder/recorder_take_row",
            "editor/Recorder/recorder_take_row_selected",
            null,
            null,
            null,
            null,
            null,
            "music_row_label",
            null,
            null,
            null,
            null,
            null,
            null,
            null,
            null,
            null);

    // rendered sound

    // Recorder Music — the Properties rows of a media file's time, key, lane mix and clip, each by its key

    // selected on the curve picked, moved together by their moment and value and given one mode

    // named by its number after the prefix

    // raw file encoded to a music sound

    // ffmpeg — found on the PATH or as Delivery.bat's portable copy, run with Delivery.bat's sound settings

    // place added to the path above it, and the songs and notes clips heard at once follow from a fixed pool
    public static final long RECORDER_PATH_ROOT = 0L;
    public static final long RECORDER_PATH_RADIX = 1_000_003L;
    public static final int RECORDER_MUSIC_PLAYBACK_COUNT = 8;

    // lands on its start and on the rest its end, and the length dialog writes its seconds so

    // frame, each into its own target, and blended by this material
    public static final int RECORDER_TRANSITION_SIDES = 2;
    public static final int RECORDER_TRANSITION_SIDE_WITH = 0;
    public static final int RECORDER_TRANSITION_SIDE_WITHOUT = 1;
    public static final String RECORDER_TRANSITION_MATERIAL = "editor/RecorderTransitionMaterial";
    public static final String RECORDER_TRANSITION_UNIFORM_FROM = "u_from";
    public static final String RECORDER_TRANSITION_UNIFORM_TO = "u_to";
    public static final String RECORDER_TRANSITION_UNIFORM_MIX_PARAMS = "u_mixParams";
    public static final String RECORDER_TRANSITION_UNIFORM_SIDE_PARAMS = "u_sideParams";
    public static final String RECORDER_TRANSITION_UNIFORM_COLOR = "u_color";

    // drags land on and the ruler and graph the wheel zooms, which every Recorder tab shares
    public static final String RECORDER_MENU = "editor/Recorder/Recorder";
    public static final String RECORDER_TIMELINE_MENU = "editor/Timeline/Timeline";
    public static final String RECORDER_KEYS_MENU = "editor/Recorder/RecorderKeys";
    public static final String RECORDER_KEY_GRAPH_MENU = "editor/Recorder/RecorderKeyGraph";
    public static final String SOUND_LIBRARY_MENU = "editor/SoundLibrary/SoundLibrary";
    public static final String NOTE_LIBRARY_MENU = "editor/NoteLibrary/NoteLibrary";
    public static final String SCENE_ASSETS_MENU = "editor/SceneAssets/SceneAssets";
    public static final String DIALOGUE_TRAINER_MENU = "editor/DialogueTrainer/DialogueTrainer";
    public static final String TRANSITIONS_MENU = "editor/Transitions/Transitions";
    public static final String FILTERS_MENU = "editor/Filters/Filters";

    // its sections and rows are named by
    public static final float SCENE_ASSETS_PICK_SECONDS = 0.1f;
    public static final float SCENE_ASSETS_SCAN_SECONDS = 1f;
    public static final int SCENE_ASSETS_SCAN_COLUMNS = 32;
    public static final int SCENE_ASSETS_SCAN_ROWS = 18;
    public static final float SCENE_ASSETS_SCAN_DISTANCE = 256f;

    // back, and the words its status line, Palette, Layers and Properties rows are written with
    public static final String DIALOGUE_TRAINER_STATUS_NO_PLAYER = "The Preview has no player in a world yet";
    public static final String DIALOGUE_TRAINER_STATUS_NO_ONE = "No one at peace is near the Preview's player";
    public static final String DIALOGUE_TRAINER_STATUS_BUSY = "The Preview's player cannot talk right now";
    public static final int RECORDER_ENTRY_CLIP_LANES = 2;
    public static final int RECORDER_ENTRY_RULER = 3;
    public static final int RECORDER_ENTRY_KEY_ROWS = 1;
    public static final int RECORDER_ENTRY_KEY_STRIPS = 2;
    public static final int RECORDER_ENTRY_KEY_GRAPH = 1;
    public static final String RECORDER_ELEMENT_KEY_STRIP = "recorder_key_strip";

    // Recorder — channels

    // timeline runs on past the recording's end so there is room to lay a clip after it

    // Recorder — a lane, as drawn and as pressed: a clip's name and gestures along its upper row, its movement below
    public static final float RECORDER_LANE_PIXELS = 32f;
    public static final float RECORDER_CLIP_BAR_INSET_PIXELS = 1f;
    public static final float RECORDER_CLIP_NAME_ROW_PIXELS = 13f;

    // drag snaps, and at most how much of a short clip's length its edges take up

    // cursor, and a playhead leaving the view brings it back a share in from the left
    public static final int RECORDER_BUTTON_PAN = Buttons.RIGHT;
    public static final float RECORDER_ZOOM_STEP = 1.25f;
    public static final float RECORDER_SCROLL_SHARE = 0.1f;

    // Recorder — nodes, named after the movement state or action they show, its words parted by spaces

    // through its neighbours, and a graph of one shows at least this span of its values

    // Recorder — curves, as the Keys tab names them; a mast, sail or door is named with its number

    // from the calendar's first, and a time of day

    // takes hold of a key or a handle this near it
    public static final String RECORDER_KEY_ROW_SEPARATOR = ":";

    // a group by what it holds and a take by its place in the bin, and the words its rows and title show
    public static final String RECORDER_LAYERS_TITLE_ARMED = "Recorded by the next take";
    public static final String RECORDER_LAYERS_TITLE_PREVIEW = "Played in the Preview";

    // Recorder — key modes, as the Keys pane names them, in CurveKeyMode order

    // Recorder — sampling, in seconds; the camera, the player and the clock are sampled finer than the world
    public static final float RECORDER_SAMPLE_INTERVAL = 1f / 60f;
    public static final float RECORDER_WORLD_SAMPLE_INTERVAL = 1f / 30f;
    public static final float RECORDER_WEATHER_SAMPLE_INTERVAL = 1f / 10f;
    public static final float RECORDER_OVERLAY_SAMPLE_INTERVAL = 1f / 30f;
    public static final int RECORDER_OVERLAY_KEYFRAME_INTERVAL = 30;
    public static final float RECORDER_SAMPLE_TOLERANCE = 0.001f;
    public static final int RECORDER_LOOK_HASH_PRIME = 31;

    // Recorder — the clock; a clock moving this far past real time between samples was moved by a command

    // Recorder — the interface; while it plays, the Dev window's own is withheld from this layer up
    public static final int RECORDER_INTERFACE_LIVE_LAYER = RenderSetting.LAYER_VITALITY;

    // Recorder — sample blocks: a count, then whole columns of 4-byte floats and ints and 8-byte chunk coordinates

    // Recorder — export choices, cycled in order; the first motion blur choice is none
    public static final int RECORDER_EXPORT_SUPERSAMPLE_SCALE = 2;

    // Recorder — export rendering; a 180 degree shutter, and the frames streaming is given to settle
    public static final float RECORDER_EXPORT_SHUTTER = 0.5f;
    public static final int RECORDER_EXPORT_WARMUP_IDLE_FRAMES = 8;
    public static final int RECORDER_EXPORT_WARMUP_LIMIT = 1800;
    public static final int RECORDER_EXPORT_SETTLE_LIMIT = 120;
    public static final int RECORDER_EXPORT_FRAME_SLOTS = 2;
    public static final String RECORDER_CAPTURE_FBO = "RecorderCaptureScene";
    public static final String RECORDER_ENCODING_THREAD_NAME = "VideoEncoding";

    // Recorder — video formats

    // and each frame goes to the file as its own chunk, so one packet buffer serves every frame

    // grey with no colour; planes hold each value less 128, and the streams and files name BT.709 throughout

    // the export

    // Recorder — ProRes 422 HQ; its frame header names the colour primaries, transfer and matrix at these bytes

    // Recorder — Motion JPEG

    // Recorder — the OpenDML AVI container, its chunk names, sizes in bytes, flags and segment limit

    // Recorder — messages
    public static final String RECORDER_MESSAGE_INTERRUPTED = "The export was interrupted";
    public static final String RECORDER_MESSAGE_NO_TEMPLATE = "A recorded character's template no longer exists: ";
    public static final String RECORDER_MESSAGE_NO_ITEM = "A recorded item no longer exists: ";
    public static final String RECORDER_MESSAGE_LOOK_REFUSED = "A recorded look no longer fits its character: ";
    public static final String RECORDER_MESSAGE_NO_VEHICLE = "A recorded vehicle type no longer exists: ";
    public static final String RECORDER_MESSAGE_OVERLAY_UNREADABLE = "A recorded interface frame could not be read: ";
    public static final String RECORDER_MESSAGE_FLUSH_FAILED = "An interface frame was lost finishing a take: ";

    // Recorder — status text

    // Recorder — the held shortcuts its drags and wheel read, named in shortcuts/Timeline
    public static final String RECORDER_SHORTCUT_FREE_DRAG = "Timeline/FreeDrag";
    public static final String RECORDER_SHORTCUT_SCROLL_VIEW = "Timeline/ScrollView";
    public static final String RECORDER_SHORTCUT_ZOOM_VALUES = "Timeline/ZoomValues";
    public static final String RECORDER_SHORTCUT_EXTEND_SELECTION = "Timeline/ExtendSelection";
    public static final String RECORDER_SHORTCUT_SUBTRACT_SELECTION = "Timeline/SubtractSelection";

    // and the rows laying a transition on a clip's edge add the edge's key to theirs

    // Commands — Recorder
    public static final String COMMAND_RECORD = "record";
    public static final String COMMAND_PLAY = "play";
    public static final String COMMAND_STOP = "stop";
}
