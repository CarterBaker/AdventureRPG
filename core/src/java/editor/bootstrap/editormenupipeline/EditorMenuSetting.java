package editor.bootstrap.editormenupipeline;

import engine.input.Buttons;

public class EditorMenuSetting {

    /*
     * Every constant the editor menu pipeline owns: the menus, entry points, elements, keys and text each editor menu
     * branch reads, labelled by branch in the order EditorMenuEventsManager creates them, the search field first.
     */

    // Search Field Struct
    public static final int SEARCH_QUERY_MAX_LENGTH = 48;
    public static final String SEARCH_CARET = "|";

    // Editor Settings Branch
    public static final String SEARCH_SETTINGS_PLACEHOLDER = "Search settings";
    public static final String ELEMENT_SETTINGS_SEARCH = "settings_dialog_search";
    public static final String ELEMENT_SETTINGS_SEARCH_LABEL = "settings_dialog_search_label";
    public static final String SETTINGS_STATUS_SEARCH_NONE = "No setting matches the search.";
    public static final String SETTINGS_STATUS_SEARCH_COUNT = " settings match the search.";
    public static final String MENU_EDITOR_SETTINGS_DIALOG = "editor/EditorWindow/SettingsDialog";
    public static final String MENU_EDITOR_SETTINGS_TAB_GROUP = "editor/EditorWindow/settings_tab_group";
    public static final String MENU_EDITOR_SETTINGS_TAB = "editor/EditorWindow/settings_tab";
    public static final String MENU_EDITOR_SETTINGS_SECTION_HEADER = "editor/EditorWindow/settings_section_header";
    public static final String MENU_EDITOR_SETTINGS_NOTE = "editor/EditorWindow/settings_note";
    public static final String MENU_EDITOR_SETTINGS_ACTION_ROW = "editor/EditorWindow/settings_action_row";
    public static final String ELEMENT_SETTINGS_TAB_GROUP_LABEL = "settings_tab_group_label";
    public static final String ELEMENT_SETTINGS_TAB_LABEL = "settings_tab_label";
    public static final String ELEMENT_SETTINGS_TAB_MARKER = "settings_tab_marker";
    public static final String ELEMENT_SETTINGS_ROW_LABEL = "settings_row_label";
    public static final String ELEMENT_SETTINGS_ROW_VALUE = "settings_row_value";
    public static final String ELEMENT_SETTINGS_SECTION_HEADER = "settings_section_header";
    public static final String ELEMENT_SETTINGS_SLIDER_KNOB = "settings_slider_knob";
    public static final int ENTRY_SETTINGS_DIALOG_TABS = 0;
    public static final int ENTRY_SETTINGS_DIALOG_OPTIONS = 1;
    public static final int ENTRY_SETTINGS_DIALOG_STATUS = 2;
    public static final float SETTINGS_TAB_ACTIVE_ALPHA = 0.32f;
    public static final String SETTINGS_STATUS_NONE = "";

    // Editor Settings Tab
    public static final String SETTINGS_GROUP_EDITOR = "Editor";
    public static final String SETTINGS_GROUP_PREVIEW = "Preview";
    public static final String SETTINGS_TAB_GENERAL = "General";
    public static final String SETTINGS_TAB_SHORTCUTS = "Shortcuts";
    public static final String SETTINGS_TAB_COLORS = "Color Scheme";
    public static final String SETTINGS_TAB_GRAPHICS = "Graphics";
    public static final String SETTINGS_TAB_EFFECTS = "Effects";
    public static final String SETTINGS_TAB_GAMEPLAY = "Gameplay";
    public static final String SETTINGS_TAB_CONTROLS = "Controls";

    // Editor Settings Color
    public static final String SETTINGS_SECTION_SURFACES = "Surfaces";
    public static final String SETTINGS_SECTION_CONTROLS = "Controls";
    public static final String SETTINGS_SECTION_TEXT = "Text";
    public static final String SETTINGS_SECTION_FRAME = "Window Frame";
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

    // Editor Settings Option Branch
    public static final String MENU_EDITOR_SETTINGS_OPTION_ROW = "editor/EditorWindow/settings_option_row";
    public static final String MENU_EDITOR_SETTINGS_SLIDER_ROW = "editor/EditorWindow/settings_slider_row";
    public static final String MENU_EDITOR_SETTINGS_BINDING_ROW = "editor/EditorWindow/settings_binding_row";
    public static final String ELEMENT_SETTINGS_ROW_PREVIOUS = "settings_row_previous";
    public static final String ELEMENT_SETTINGS_ROW_NEXT = "settings_row_next";
    public static final String SETTINGS_SECTION_PREVIEW_WORLD = "Preview World";
    public static final String SETTINGS_NOTE_WINDOW = "Sets the editor's own window";
    public static final String SETTINGS_NOTE_SAVED = "Every setting is saved to EditorSettings when this dialog closes";
    public static final String SETTINGS_NOTE_PREVIEW = "Applies to every Preview tab";
    public static final String SETTINGS_NOTE_WORLD_APPLY = "World changes apply when this dialog closes";
    public static final String SETTINGS_NOTE_CONTROLS = "Click an action, then press its new key or button";
    public static final float SETTINGS_CAPTURE_ALPHA = 0.45f;
    public static final String SETTINGS_STATUS_CAPTURE_BINDING = "Press a key or mouse button, or Escape to cancel";
    public static final String SETTINGS_STATUS_CONTROLS_RESET = "Controls reset to their defaults";

    // Editor Settings Shortcut Branch
    public static final String MENU_EDITOR_SETTINGS_SHORTCUT_ROW = "editor/EditorWindow/settings_shortcut_row";
    public static final String SETTINGS_NOTE_SHORTCUTS =
            "Click a shortcut, then press its new keys; it saves to its tool's file";
    public static final String SETTINGS_STATUS_CAPTURE_PRESSED = "Press the new keys, or Escape to cancel";
    public static final String SETTINGS_STATUS_CAPTURE_HELD =
            "Press a key, or press and let go of modifiers, or Escape to cancel";
    public static final String SETTINGS_SHORTCUT_CAPTURE_PROMPT = "Press keys";
    public static final String SETTINGS_SHORTCUT_HELD_SUFFIX = " (hold)";
    public static final String SETTINGS_SHORTCUT_FORMAT_SAVED = "%s is now %s";
    public static final String SETTINGS_SHORTCUT_FORMAT_CLASH = "%s is already %s in this tool";
    public static final String SETTINGS_SHORTCUT_FORMAT_UNSAVED =
            "%s has unsaved edits; save or revert it in the Info Panel first";
    public static final String SETTINGS_SHORTCUT_FORMAT_MISSING = "%s is no longer in %s; reopen the editor to load it";
    public static final String SETTINGS_SHORTCUT_REFUSED_PREFIX = "Not saved: ";

    // Editor Settings Color Branch
    public static final String MENU_EDITOR_SETTINGS_CHANNEL_ROW = "editor/EditorWindow/settings_channel_row";
    public static final String MENU_EDITOR_SETTINGS_COLOR_ROW = "editor/EditorWindow/settings_color_row";
    public static final String ELEMENT_SETTINGS_SLIDER_TRACK = "settings_slider_track";
    public static final String ELEMENT_SETTINGS_SLIDER_VALUE = "settings_slider_value";
    public static final String ELEMENT_SETTINGS_COLOR_SWATCH = "settings_color_swatch";
    public static final String SETTINGS_NOTE_COLORS = "Click a color to edit it; the editor follows as you change it";
    public static final String SETTINGS_STATUS_COLORS_RESET = "Color scheme reset to its defaults";
    public static final String SETTINGS_STATUS_COLOR_RESET_SUFFIX = " reset to its default";
    public static final String[] SETTINGS_COLOR_CHANNEL_LABELS = { "Red", "Green", "Blue", "Alpha" };
    public static final String SETTINGS_ACTION_ENTER_HEX = "Enter Hex Value";
    public static final String SETTINGS_ACTION_RESET_COLOR = "Reset to Default";
    public static final String SETTINGS_ACTION_RESET_COLORS = "Reset Color Scheme";
    public static final String SETTINGS_DIALOG_TITLE_HEX_PREFIX = "Hex Value of ";
    public static final String SETTINGS_FORMAT_HEX = "#%02X%02X%02X%02X";
    public static final String SETTINGS_HEX_PREFIX = "#";
    public static final int SETTINGS_HEX_DIGITS_PER_CHANNEL = 2;
    public static final int SETTINGS_HEX_RADIX = 16;

    // Name Dialog Branch
    public static final String MENU_EDITOR_NAME_DIALOG = "editor/EditorWindow/NameDialog";
    public static final int ENTRY_NAME_DIALOG_LABEL = 0;
    public static final int ENTRY_NAME_DIALOG_TITLE = 1;
    public static final int TEXT_INPUT_MAX_LENGTH = 256;

    // Export Dialog Branch
    public static final String MENU_EDITOR_EXPORT_DIALOG = "editor/EditorWindow/ExportDialog";
    public static final int ENTRY_EXPORT_DIALOG_TITLE = 0;
    public static final int ENTRY_EXPORT_DIALOG_FILE = 1;
    public static final int ENTRY_EXPORT_DIALOG_FILL = 2;
    public static final int ENTRY_EXPORT_DIALOG_FRAMES = 3;
    public static final int ENTRY_EXPORT_DIALOG_TIME = 4;
    public static final int ENTRY_EXPORT_DIALOG_MESSAGE = 5;
    public static final int ENTRY_EXPORT_DIALOG_BUTTON = 6;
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

    // New Image Dialog Branch
    public static final int IMAGE_EDITOR_SIZE_STEP = 16;
    public static final int IMAGE_EDITOR_SIZE_DEFAULT = 1024;
    public static final String[] IMAGE_EDITOR_BACKGROUND_LABELS = { "Transparent", "White", "Black", "Paint Colour" };
    public static final int IMAGE_EDITOR_BACKGROUND_DEFAULT = 1;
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

    // Info Dialog Branch
    public static final String DIALOG_TITLE_EDIT_PREFIX = "Edit ";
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

    // Editor Branch
    public static final String MENU_EDITOR_LAYOUT_ITEM_TEMPLATE = "editor/EditorWindow/layout_item_template";
    public static final String ELEMENT_LAYOUT_ITEM_LOAD = "layout_item_load";
    public static final String ELEMENT_LAYOUT_ITEM_SAVE = "layout_item_save";
    public static final String ELEMENT_LAYOUT_ITEM_DELETE = "layout_item_delete";
    public static final String ELEMENT_LAYOUT_ITEM_LABEL = "layout_item_label";
    public static final int ENTRY_LAYOUTS_LIST = 0;
    public static final int ENTRY_LAYOUTS_PANEL = 5;
    public static final float LAYOUTS_ROW_PIXELS = 28f;
    public static final float LAYOUTS_DROPDOWN_WIDTH_PIXELS = 240f;
    public static final float LAYOUTS_DROPDOWN_BASE_PIXELS = 51f;
    public static final int ENTRY_TOOLS_MENU_LIST = 3;
    public static final String ELEMENT_TOOLS_MENU_PROPERTIES = "open_properties_label";
    public static final String ELEMENT_TOOLS_MENU_LAYERS = "open_layers_label";
    public static final String ELEMENT_TOOLS_MENU_TOOLS = "open_tools_label";
    public static final String ELEMENT_TOOLS_MENU_BRUSHES = "open_brushes_label";
    public static final String ELEMENT_TOOLS_MENU_STAMPS = "open_stamps_label";
    public static final String ELEMENT_TOOLS_MENU_PALETTE = "open_palette_label";
    public static final String DIALOG_TITLE_CREATE_LAYOUT = "New Layout";
    public static final String DIALOG_TITLE_SAVE_OVER_PREFIX = "Save over ";
    public static final String DIALOG_TITLE_SAVE_OVER_SUFFIX = "?";

    // Editor Search Branch
    public static final String SEARCH_EDITOR_PLACEHOLDER = "Search the editor";
    public static final String SEARCH_SECTION_SUFFIX = "_header";
    public static final String SEARCH_PATH_SEPARATOR = " / ";
    public static final int SEARCH_RESULTS_MAX = 10;
    public static final int SEARCH_RANK_OPENS = 0;
    public static final int SEARCH_RANK_LABEL = 1;
    public static final int SEARCH_RANK_PATH = 2;
    public static final float SEARCH_RESULT_ROW_PIXELS = 28f;
    public static final float SEARCH_RESULTS_PADDING_PIXELS = 14f;
    public static final float SEARCH_RESULTS_MIN_WIDTH_PIXELS = 320f;
    public static final int ENTRY_SEARCH_RESULTS = 4;
    public static final String MENU_EDITOR_SEARCH_RESULTS_PANEL = "editor/EditorWindow/search_results_panel";
    public static final String MENU_EDITOR_SEARCH_RESULT_TEMPLATE = "editor/EditorWindow/search_result_template";
    public static final String ELEMENT_SEARCH_LABEL = "search_label";
    public static final String ELEMENT_SEARCH_RESULTS_CONTENT = "search_results_content";
    public static final String ELEMENT_SEARCH_RESULTS_LIST = "search_results_list";
    public static final String ELEMENT_SEARCH_RESULT_LABEL = "search_result_label";
    public static final String ELEMENT_SEARCH_RESULT_PATH = "search_result_path";

    // File Menu Branch
    public static final int ENTRY_FILE_MENU_LIST = 1;
    public static final int ENTRY_EDIT_MENU_LIST = 2;
    public static final String ELEMENT_FILE_MENU_TARGET = "file_target_label";
    public static final String ELEMENT_EDIT_MENU_TARGET = "edit_target_label";

    // Tab Branch
    public static final String CURSOR_RESIZE_H = "menus/CursorStretchIconHorizontal";
    public static final String CURSOR_RESIZE_V = "menus/CursorStretchIconVertical";
    public static final float RESIZE_EDGE_TOLERANCE = 8f;

    // Item Editor Branch
    public static final String DIALOG_TITLE_NEW_ITEM = "New Item";
    public static final String DIALOG_TITLE_RENAME_PART = "Rename Part";
    public static final String WORKSPACE_DIALOG_OPEN_ITEM = "Open Item";
    public static final String ITEM_EDITOR_DEFINITION_FILE = "EditorItems";
    public static final String ITEM_IMPORT_DIALOG_DEFINITION = "Import: item file the item joins";

    // Info Panel Branch
    public static final String DIALOG_TITLE_NEW_ENTRY = "New";
    public static final String DIALOG_TITLE_NEW_KEY = "New Key";
    public static final String DIALOG_TITLE_DUPLICATE_KEY = "Duplicate As";

    // Camera Planner Branch
    public static final String DIALOG_TITLE_PLACEMENT_X = "Placement X";
    public static final String DIALOG_TITLE_PLACEMENT_Z = "Placement Z";
    public static final String DIALOG_TITLE_CAMERA_NAME = "Camera Name";
    public static final String DIALOG_TITLE_CAMERA_HEIGHT = "Camera Height";
    public static final String DIALOG_TITLE_CAMERA_YAW = "Camera Yaw";
    public static final String DIALOG_TITLE_CAMERA_PITCH = "Camera Pitch";

    // Layout Planner Branch
    public static final int LAYOUT_PLANNER_STEP_DOWN = -1;
    public static final int LAYOUT_PLANNER_STEP_UP = 1;

    // Character Editor Branch
    public static final String DIALOG_TITLE_COPY_PREFIX = "Copy ";
    public static final String DIALOG_TITLE_COPY_SUFFIX = " as";
    public static final String MODEL_CONFIRM_ADD_BONES = "add";
    public static final String MODEL_DIALOG_ADD_BONES_PREFIX = "The rig lacks ";
    public static final String MODEL_DIALOG_ADD_BONES_SUFFIX = ". Type add to add them to the rig";
    public static final String MODEL_DIALOG_HANG_BONE = "The model has no skin. Type the bone it hangs from";
    public static final String MODEL_DIALOG_TEXTURE_PREFIX = "Type the texture for material ";
    public static final String MODEL_DIALOG_ZONE_PREFIX = "Type the zone (skin, eye, brow, lash, hair, cloth, mouth, "
            + "teeth) for material ";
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
    public static final String[] WORKSPACE_FILE_PATTERNS = { "*.arpg" };
    public static final String WORKSPACE_FILE_DESCRIPTION = "AdventureRPG files (*.arpg)";
    public static final String[] WORKSPACE_MODEL_PATTERNS = { "*.arpg", "*.glb" };
    public static final String WORKSPACE_MODEL_DESCRIPTION = "Models (*.arpg) or glTF binaries (*.glb)";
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

    // Image Editor Branch
    public static final String DIALOG_TITLE_NEW_IMAGE = "Name the New Image";
    public static final String WORKSPACE_DIALOG_OPEN_IMAGE = "Open Image";
    public static final String IMAGE_IMPORT_DIALOG_PACK = "Import: texture pack (a folder under textures)";
    public static final String IMAGE_IMPORT_DIALOG_TILE = "Import: texture name";

    // Animation Editor Branch
    public static final String DIALOG_TITLE_DELETE_PREFIX = "Type ";
    public static final String DIALOG_TITLE_DELETE_SUFFIX = " to delete it";
    public static final String DIALOG_TITLE_EDIT_VALUE = "Edit Value";
    public static final String DIALOG_TITLE_NEW_CLIP = "New Clip";

    // Animation Tree Editor Branch
    public static final String DIALOG_TITLE_NEW_TREE = "New Animation Tree";
    public static final String DIALOG_TITLE_NEW_LAYER = "New Layer";
    public static final String DIALOG_TITLE_RENAME_LAYER = "Rename Layer";
    public static final String DIALOG_TITLE_NEW_NODE = "New Node";
    public static final String DIALOG_TITLE_RENAME_NODE = "Rename Node";

    // Recorder Branch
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
    public static final float RECORDER_CLIP_NAME_ROW_PIXELS = 13f;
    public static final int RECORDER_BUTTON_PAN = Buttons.RIGHT;
    public static final float RECORDER_ZOOM_STEP = 1.25f;
    public static final float RECORDER_SCROLL_SHARE = 0.1f;
    public static final String RECORDER_SHORTCUT_FREE_DRAG = "Timeline/FreeDrag";
    public static final String RECORDER_SHORTCUT_SCROLL_VIEW = "Timeline/ScrollView";
    public static final String RECORDER_SHORTCUT_ZOOM_VALUES = "Timeline/ZoomValues";
    public static final String RECORDER_SHORTCUT_EXTEND_SELECTION = "Timeline/ExtendSelection";
    public static final String RECORDER_SHORTCUT_SUBTRACT_SELECTION = "Timeline/SubtractSelection";

    // Materials Branch
    public static final String DIALOG_TITLE_NEW_MATERIAL = "Name the New Material";
    public static final String WORKSPACE_DIALOG_OPEN_MATERIAL = "Open Material";
    public static final String[] MATERIALS_IMAGE_PATTERNS = { "*.png" };
    public static final String MATERIALS_IMAGE_DESCRIPTION = "PNG images (*.png)";
    public static final String MATERIALS_DIALOG_CHOOSE_IMAGE = "Choose the Map's Image";

    // View Camera Branch
    public static final float VIEW_CAMERA_TURN_DEGREES = 15f;
}
