package editor.bootstrap.tabpipeline;

import engine.root.EngineSetting;

public class TabSetting {

    /*
     * Every constant the tab pipeline owns: tab titles, the tab strip, dragging tabs, docks and saved layouts, then the
     * frame, toolbar and hint bar systems every editor window creates.
     */

    // Tab Manager
    public static final String TAB_TITLE_PREVIEW = "Preview";
    public static final String TAB_TITLE_HIERARCHY = "Hierarchy";
    public static final String TAB_TITLE_PROPERTIES = "Properties";
    public static final String TAB_TITLE_LAYERS = "Layers";
    public static final String TAB_TITLE_PALETTE = "Palette";
    public static final String TAB_TITLE_IMAGE_EDITOR = "Image Editor";
    public static final String TAB_TITLE_ITEM_EDITOR = "Item Editor";
    public static final String TAB_TITLE_CHARACTER_APPEARANCE = "Appearance";
    public static final String TAB_TITLE_CHARACTER_EQUIPMENT = "Equipment";
    public static final String TAB_TITLE_CHARACTER_MESH = "Mesh";
    public static final String TAB_TITLE_CHARACTER_TOPOLOGY = "Topology";
    public static final String TAB_TITLE_CHARACTER_SCULPT = "Sculpt";
    public static final String TAB_TITLE_CHARACTER_WEIGHTS = "Weights";
    public static final String TAB_TITLE_CHARACTER_PAINT = "Paint";
    public static final String TAB_TITLE_CHARACTER_RIG = "Rig";
    public static final String TAB_TITLE_CHARACTER_UV = "UV";
    public static final String TAB_TITLE_CHARACTER_HAIR = "Hair";
    public static final String TAB_TITLE_MATERIALS = "Materials";
    public static final String TAB_TITLE_MATERIAL_VIEWER = "Material Viewer";
    public static final String TAB_TITLE_UV_EDITOR = "UV Editor";
    public static final String TAB_TITLE_ANIMATION_EDITOR = "Pose Editor";
    public static final String TAB_TITLE_ANIMATION_TREE_GRAPH = "Blend Tree";
    public static final String TAB_TITLE_ANIMATION_TREE_EDITOR = "Blend Preview";
    public static final String TAB_TITLE_SHIPWRIGHT = "Shipwright";
    public static final String TAB_TITLE_SHIP_DESIGNS = "Designs";
    public static final String TAB_TITLE_STYLE_BUILDER = "Style Builder";
    public static final String TAB_TITLE_SHIP_VIEWER = "Ship Viewer";
    public static final String TAB_TITLE_WORLD_MAP = "World Map";
    public static final String TAB_TITLE_WORLD_EDITOR = "World Editor";
    public static final String TAB_TITLE_SETTLEMENT_PLANNER = "Settlement Planner";
    public static final String TAB_TITLE_CAMERA_PLANNER = "Camera Planner";
    public static final String TAB_TITLE_TOOLS = "Tools";
    public static final String TAB_TITLE_BRUSHES = "Brushes";
    public static final String TAB_TITLE_STAMPS = "Stamps";
    public static final String TAB_TITLE_BIOME_PLANNER = "Biome Planner";
    public static final String TAB_TITLE_BIOME_VIEWER = "Biome Viewer";
    public static final String TAB_TITLE_TREE_PLANNER = "Tree Planner";
    public static final String TAB_TITLE_ARCHITECTURE_BUILDER = "Architecture Builder";
    public static final String TAB_TITLE_CONSTRUCT_EDITOR = "Construct Editor";
    public static final String TAB_TITLE_CONNECTIONS = "Connections";
    public static final String TAB_TITLE_STRUCTURE_TABLE = "Structure Table";
    public static final String TAB_TITLE_LAYOUT_PLANNER = "Layout Planner";
    public static final String TAB_TITLE_TREE_VIEWER = "Tree Viewer";
    public static final String TAB_TITLE_CONSOLE = "Console";
    public static final String TAB_TITLE_COMMAND_CONSOLE = "Command Console";
    public static final String TAB_TITLE_PROFILER = "Profiler";
    public static final String TAB_TITLE_ARPG_VIEWER = "ARPG Viewer";
    public static final String TAB_TITLE_RECORDER = "Recorder";
    public static final String TAB_TITLE_TIMELINE = "Timeline";
    public static final String TAB_TITLE_RECORDER_KEYS = "Keys";
    public static final String TAB_TITLE_RECORDER_KEY_GRAPH = "Keys Graph";
    public static final String TAB_TITLE_SOUND_LIBRARY = "Sound Library";
    public static final String TAB_TITLE_SCENE_ASSETS = "Scene Assets";
    public static final String TAB_TITLE_DIALOGUE_TRAINER = "Dialogue Trainer";
    public static final String TAB_TITLE_LANGUAGE_TRAINER = "Language Trainer";
    public static final String TAB_TITLE_LORE_EDITOR = "Lore";
    public static final String TAB_TITLE_NOTE_LIBRARY = "Note Library";
    public static final String TAB_TITLE_TRANSITIONS = "Transitions";
    public static final String TAB_TITLE_FILTERS = "Filters";

    // Dock Node Struct
    public static final float RATIO_DEFAULT = 0.5f;

    // Tab Context
    public static final float TAB_STRIP_ACTIVE_ALPHA = 0.32f;
    public static final float TAB_HEADER_ACTIVE_ALPHA = 0.24f;
    public static final float TAB_HEADER_HOVER_ALPHA = 0.10f;
    public static final String MENU_TAB_SHELL = "editor/TabFrame/TabFrame";
    public static final String ELEMENT_TAB_TOOLBAR = "tab_toolbar";
    public static final String ELEMENT_TAB_OUTLINE = "tab_outline";
    public static final String ELEMENT_TAB_CANVAS = "tab_canvas";
    public static final float TAB_STRIP_SPACING_PIXELS = 2f;
    public static final int TAB_ENTRY_STRIP = 0;
    public static final String MENU_TAB_STRIP_ROW = "editor/TabFrame/tab_strip_row";
    public static final float TAB_STRIP_ROW_HEIGHT_PIXELS = 26f;
    public static final float TAB_HEADER_PADDING_PIXELS = 4f;
    public static final float TAB_HEADER_MARGIN_PIXELS = 4f;
    public static final float TAB_CANVAS_MARGIN_PIXELS = 8f;
    public static final float TAB_CANVAS_GAP_PIXELS = 6f;
    public static final String ELEMENT_TAB_STRIP_LABEL = "tab_strip_label";
    public static final float TAB_STRIP_ENTRY_CHROME_PIXELS = 42f;
    public static final float TAB_STRIP_MARGIN_PIXELS = 12f;
    public static final String MENU_TAB_STRIP_ENTRY = "editor/TabFrame/tab_strip_entry";
    public static final String ELEMENT_TAB_STRIP_CLOSE = "tab_strip_close";
    public static final String ELEMENT_TAB_STRIP_ACCENT = "tab_strip_accent";

    // Active Window Manager
    public static final String CONTEXT_OPEN = " (";
    public static final String CONTEXT_CLOSE = ")";

    // Tab Drag Manager
    public static final float TAB_DRAG_THRESHOLD = 6f;
    public static final int TAB_DRAG_PREVIEW_W = 256;
    public static final int TAB_DRAG_PREVIEW_H = 144;
    public static final String MENU_TAB_GHOST = "editor/TabFrame/TabGhost";
    public static final float TAB_DRAG_EDGE_FRACTION = 0.25f;

    // Dock Layout System
    public static final float DIVIDER_HIT_TOLERANCE = 6f;
    public static final float RATIO_MIN = 0.1f;
    public static final float RATIO_MAX = 0.9f;
    public static final float DOCK_PANEL_MIN_SIZE = 96f;

    // Layout Manager
    public static final String LAYOUT_SESSION_NAME = "LastSession";
    public static final int LAYOUT_NAME_MAX_LENGTH = 32;

    // Layout Restore Branch
    public static final String LAYOUT_KEY_TABS = "tabs";
    public static final String LAYOUT_KEY_WINDOWS = "windows";
    public static final String LAYOUT_KEY_SPLIT = "split";
    public static final String LAYOUT_KEY_FIRST = "first";
    public static final String LAYOUT_KEY_SECOND = "second";
    public static final String LAYOUT_KEY_SPLIT_HORIZONTAL = "splitHorizontal";
    public static final String LAYOUT_KEY_RATIO = "ratio";
    public static final String LAYOUT_KEY_TAB = "tab";
    public static final String LAYOUT_KEY_NODE = "node";
    public static final String LAYOUT_KEY_IS_MAIN = "isMain";
    public static final String LAYOUT_KEY_SCREEN_X = "screenX";
    public static final String LAYOUT_KEY_SCREEN_Y = "screenY";
    public static final String LAYOUT_KEY_WIDTH = "width";
    public static final String LAYOUT_KEY_HEIGHT = "height";
    public static final String LAYOUT_KEY_ID = "id";
    public static final String LAYOUT_KEY_BASE_TITLE = "baseTitle";
    public static final String LAYOUT_KEY_CONTENT_CLASS = "contentClass";

    // Editor Frame System
    public static final String WINDOW_ICON = "menus/Sword";
    public static final float FRAME_RESIZE_BORDER = 4f;
    public static final float FRAME_RESIZE_CORNER = 12f;
    public static final long FRAME_DOUBLE_PRESS_MILLIS = 400L;
    public static final float FRAME_RESTORE_DISTANCE = 6f;
    public static final int FRAME_EDGE_NONE = 0;
    public static final int FRAME_EDGE_LEFT = 1;
    public static final int FRAME_EDGE_RIGHT = 2;
    public static final int FRAME_EDGE_TOP = 4;
    public static final int FRAME_EDGE_BOTTOM = 8;
    public static final int FRAME_EDGES_X = FRAME_EDGE_LEFT | FRAME_EDGE_RIGHT;
    public static final int FRAME_EDGES_Y = FRAME_EDGE_TOP | FRAME_EDGE_BOTTOM;
    public static final int FRAME_EDGES_ALL = FRAME_EDGES_X | FRAME_EDGES_Y;
    public static final float FRAME_SNAP_REACH = 8f;
    public static final float FRAME_SNAP_CORNER = 64f;
    public static final int FRAME_SNAP_MAXIMIZE = FRAME_EDGE_TOP;
    public static final int FRAME_AREA_LEFT = 0;
    public static final int FRAME_AREA_TOP = 1;
    public static final int FRAME_AREA_RIGHT = 2;
    public static final int FRAME_AREA_BOTTOM = 3;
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

    // Editor Toolbar System
    public static final String MENU_BAR_ELEMENT = "toolbar";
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
    public static final float MENU_BAR_MENU_CHROME_PIXELS = 24f;
    public static final float MENU_BAR_BUTTON_PIXELS = 24f;
    public static final float MENU_BAR_ROW_PIXELS = 32f;
    public static final String MENU_BAR_DOCK_ELEMENT = "dock_canvas";
    public static final float MENU_BAR_DOCK_INSET_X_PIXELS = 8f;
    public static final float MENU_BAR_DOCK_INSET_Y_PIXELS = 60f;

    // Editor Hint Bar System
    public static final String HINT_BAR_CONTEXT_OPEN = "(";
    public static final int HINT_BAR_ENTRY_LABEL = 0;
    public static final float HINT_BAR_MESSAGE_SECONDS = 6f;
}
