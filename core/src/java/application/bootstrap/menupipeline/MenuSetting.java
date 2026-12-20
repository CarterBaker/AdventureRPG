package application.bootstrap.menupipeline;

import engine.graphics.color.Color;

public class MenuSetting {

    /*
     * Every constant the menu pipeline owns: fonts, elements, the hierarchy, menu animation and menu drawing.
     */

    // Font Manager
    public static final String UNIFORM_FONT_ATLAS = "u_fontAtlas";

    // Font Builder
    public static final int FONT_RASTER_SIZE = 24;
    public static final String FONT_DEFAULT_CHARSET =
            "ABCDEFGHIJKLMNOPQRSTUVWXYZabcdefghijklmnopqrstuvwxyz0123456789 .,!?:;'\"-+*/\\()[]{}@#$%^&=<>|~`_";
    public static final String FONT_DEFAULT_MATERIAL = "fonts/StandardFontMaterial";

    // Font Instance
    public static final String FONT_ELLIPSIS = "...";
    public static final float FONT_LETTER_SPACING_RATIO = 0.05f;
    public static final float FONT_SPACE_ADVANCE_RATIO = 0.25f;
    public static final int FONT_GLYPH_X = 0;
    public static final int FONT_GLYPH_Y = 1;
    public static final int FONT_GLYPH_WIDTH = 2;
    public static final int FONT_GLYPH_HEIGHT = 3;
    public static final int FONT_GLYPH_U = 4;
    public static final int FONT_GLYPH_V = 5;
    public static final int FONT_GLYPH_U_SPAN = 6;
    public static final int FONT_GLYPH_V_SPAN = 7;

    // Element System
    public static final String FONT_DEFAULT_NAME = "MontserratAlternates";

    // Element Instance
    public static final float FONT_FIT_PADDING_X_PIXELS = 6f;
    public static final float FONT_FIT_PADDED_SIDES = 2f;

    // Menu Color Struct
    public static final float MENU_THEME_ALPHA_DEFAULT = 1.0f;

    // Element Hit System
    public static final float DROPDOWN_COLLAPSE_TOLERANCE = 12f;
    public static final float MENU_SCROLL_PIXELS = 48f;

    // Menu Render System
    public static final int MAX_MASK_DEPTH = 8;
    public static final Color SPRITE_DEFAULT_COLOR = new Color(1.0f, 1.0f, 1.0f, 1.0f);
    public static final String UNIFORM_TRANSFORM = "u_transform";
    public static final Color FONT_DEFAULT_COLOR = new Color(1.0f, 0.0f, 0.0f, 1.0f);
    public static final float FONT_FIT_PADDING_Y_PIXELS = 2f;

    // Font Render System
    public static final String FONT_DEFAULT_MESH = "fonts/FontMesh";
    public static final int FONT_FLOATS_PER_INSTANCE = 8;
    public static final int[] FONT_INSTANCE_ATTRIBUTE_SIZES = { 2, 2, 4 };

    // Menu Builder
    public static final String FONT_DEFAULT_SIZE_PERCENT = "50%";
    public static final String MENU_PATH_SEPARATOR = "/";
    public static final int MENU_CALLBACK_CLASS = 0;
    public static final int MENU_CALLBACK_METHOD = 1;
    public static final int MENU_CALLBACK_ARGUMENT = 2;

    // Dimension Value Struct
    public static final String ELEMENT_SIZE_FIT = "fit";
    public static final String MENU_DIMENSION_PIXEL_SUFFIX = "px";
    public static final String DIMENSION_VALUE_KEY_P = "p";
    public static final String MENU_DIMENSION_CALC_OPEN = "calc(";
    public static final String MENU_DIMENSION_CALC_CLOSE = ")";
    public static final String MENU_DIMENSION_PERCENT_SUFFIX = "%";

    // Menu File Parser Utility
    public static final String ELEMENT_DEFAULT_POSITION = "0%";
    public static final String ELEMENT_DEFAULT_SIZE = "100%";
    public static final String ELEMENT_DEFAULT_MIN_SIZE = "0%";
    public static final String ELEMENT_DEFAULT_MAX_SIZE = "100%";
    public static final String MENU_KEY_MENUS = "menus";
    public static final String MENU_KEY_ID = "id";
    public static final String MENU_KEY_LOCK_INPUT = "lock_input";
    public static final String MENU_KEY_RAYCAST_INPUT = "raycast_input";
    public static final String MENU_KEY_ENTRY_POINTS = "entry_points";
    public static final String MENU_KEY_OPEN_CUE = "open_cue";
    public static final String MENU_KEY_CLOSE_CUE = "close_cue";
    public static final String MENU_KEY_CLICK_CUE = "click_cue";
    public static final String MENU_KEY_ELEMENTS = "elements";
    public static final String MENU_KEY_TYPE = "type";
    public static final String MENU_KEY_CANVAS_AREA = "canvas_area";
    public static final String MENU_KEY_REF = "ref";
    public static final String MENU_KEY_USE = "use";
    public static final String MENU_KEY_FONT_SIZE = "font_size";
    public static final String MENU_KEY_FONT = "font";
    public static final String MENU_KEY_SPRITE = "sprite";
    public static final String MENU_KEY_TEXT = "text";
    public static final String MENU_KEY_MATERIAL = "material";
    public static final String MENU_KEY_MASK = "mask";
    public static final String MENU_KEY_STACK = "stack";
    public static final String MENU_KEY_SPACING = "spacing";
    public static final String MENU_KEY_ALIGN = "align";
    public static final String MENU_KEY_START_EXPANDED = "start_expanded";
    public static final String MENU_KEY_ON_HOVER_ENTER = "on_hover_enter";
    public static final String MENU_KEY_ON_HOVER = "on_hover";
    public static final String MENU_KEY_ON_HOVER_EXIT = "on_hover_exit";
    public static final String MENU_KEY_CLICK_STATE = "click_state";
    public static final String MENU_KEY_ON_CLICK = "on_click";
    public static final String MENU_KEY_ON_DRAG = "on_drag";
    public static final String MENU_KEY_CLASS = "class";
    public static final String MENU_KEY_METHOD = "method";
    public static final String MENU_KEY_ARG = "arg";
    public static final String MENU_KEY_TEXTURE = "texture";
    public static final String MENU_KEY_BUTTON = "button";
    public static final String MENU_KEY_LABEL = "label";
    public static final String MENU_KEY_CONTAINER = "container";
    public static final String MENU_KEY_TOOLBAR = "toolbar";
    public static final String MENU_KEY_COLOR = "color";
    public static final String MENU_KEY_HOVER_COLOR = "hover_color";
    public static final String MENU_KEY_PARENT_HOVER_COLOR = "parent_hover_color";
    public static final String MENU_KEY_THEME = "theme";
    public static final String MENU_KEY_ALPHA = "alpha";
    public static final String MENU_KEY_ANIMATION = "animation";
    public static final String MENU_KEY_KEYFRAMES = "keyframes";
    public static final String MENU_KEY_DELAY = "delay";
    public static final String MENU_KEY_LOOP = "loop";
    public static final String MENU_KEY_REPEAT_DELAY = "repeat_delay";
    public static final String MENU_KEY_OFFSET = "offset";
    public static final String MENU_KEY_SCALE = "scale";
    public static final String MENU_KEY_X = "x";
    public static final String MENU_KEY_Y = "y";
    public static final String MENU_KEY_TIME = "time";
    public static final String MENU_KEY_EASE = "ease";
    public static final String MENU_KEY_ROTATION = "rotation";
    public static final String MENU_KEY_ANCHOR = "anchor";
    public static final String MENU_KEY_PIVOT = "pivot";
    public static final String MENU_KEY_POSITION = "position";
    public static final String MENU_KEY_SIZE = "size";
    public static final String MENU_KEY_MIN_SIZE = "min_size";
    public static final String MENU_KEY_MAX_SIZE = "max_size";
    public static final String MENU_KEY_ASPECT = "aspect";
    public static final String MENU_KEY_LEFT = "left";
    public static final String MENU_KEY_TOP = "top";
    public static final float MENU_ANCHOR_CENTRE = 0.5f;

    // Menu Instance
    public static final float MENU_ANIMATION_MAX_STEP_SECONDS = 0.1f;

    // Hierarchy Manager
    public static final String MENU_HIERARCHY = "util/Hierarchy/Hierarchy";

    // Hierarchy Layout Branch
    public static final int HIERARCHY_ENTRY_TABS = 0;
    public static final int HIERARCHY_ENTRY_ROWS = 1;
    public static final float HIERARCHY_TAB_BAR_PADDING_PIXELS = 4f;
    public static final float HIERARCHY_TAB_SPACING_PIXELS = 2f;
    public static final float HIERARCHY_TAB_ROW_HEIGHT_PIXELS = 26f;
    public static final String HIERARCHY_ELEMENT_TAB_LABEL = "hierarchy_tab_label";
    public static final String HIERARCHY_TAB_ROW_TEMPLATE = "util/Hierarchy/hierarchy_tab_row";
    public static final String HIERARCHY_TAB_ACTIVE_TEMPLATE = "util/Hierarchy/hierarchy_tab_active";
    public static final String HIERARCHY_TAB_TEMPLATE = "util/Hierarchy/hierarchy_tab";
    public static final int HIERARCHY_ENTRY_TAB_BAR = 2;
    public static final float HIERARCHY_ROWS_MARGIN_PIXELS = 8f;
    public static final String HIERARCHY_ROW_SELECTED_TEMPLATE = "util/Hierarchy/hierarchy_row_selected";
    public static final String HIERARCHY_ROW_TEMPLATE = "util/Hierarchy/hierarchy_row";
    public static final float HIERARCHY_INDENT_PIXELS = 14f;
    public static final String HIERARCHY_ELEMENT_TOGGLE = "hierarchy_toggle";
    public static final String HIERARCHY_ELEMENT_LABEL = "hierarchy_label";
    public static final float HIERARCHY_TOGGLE_WIDTH_PIXELS = 16f;
    public static final String HIERARCHY_ELEMENT_TOGGLE_LABEL = "hierarchy_toggle_label";
    public static final String HIERARCHY_LEAF_MARKER = "";
    public static final String HIERARCHY_EXPANDED_MARKER = "-";
    public static final String HIERARCHY_COLLAPSED_MARKER = "+";
    public static final float HIERARCHY_TAB_BAR_PADDED_SIDES = 2f;

    // Strip Layout Utility
    public static final int STRIP_CAP_SEARCH_STEPS = 24;

    // Menu Ease
    public static final float MENU_EASE_BACK_OVERSHOOT = 1.70158f;
    public static final String MENU_EASE_KEY_LINEAR = "linear";
    public static final String MENU_EASE_KEY_IN = "in";
    public static final String MENU_EASE_KEY_OUT = "out";
    public static final String MENU_EASE_KEY_IN_OUT = "in_out";
    public static final String MENU_EASE_KEY_BACK_OUT = "back_out";

    // Dimension Vector2 Struct
    public static final String DIMENSION_VECTOR2_KEY_X = "x";
    public static final String DIMENSION_VECTOR2_KEY_Y = "y";

    // Stack Direction
    public static final String STACK_DIRECTION_KEY_VERTICAL = "vertical";
    public static final String STACK_DIRECTION_KEY_HORIZONTAL = "horizontal";

    // Text Align
    public static final String TEXT_ALIGN_KEY_LEFT = "left";
    public static final String TEXT_ALIGN_KEY_RIGHT = "right";

    // Theme Color
    public static final String THEME_COLOR_KEY_BACKGROUND = "background";
    public static final String THEME_COLOR_KEY_PANEL = "panel";
    public static final String THEME_COLOR_KEY_HEADER = "header";
    public static final String THEME_COLOR_KEY_CONTROL = "control";
    public static final String THEME_COLOR_KEY_CONTROL_HOVER = "control_hover";
    public static final String THEME_COLOR_KEY_ACCENT = "accent";
    public static final String THEME_COLOR_KEY_ACCENT_HOVER = "accent_hover";
    public static final String THEME_COLOR_KEY_OUTLINE = "outline";
    public static final String THEME_COLOR_KEY_SHADOW = "shadow";
    public static final String THEME_COLOR_KEY_TEXT = "text";
    public static final String THEME_COLOR_KEY_TEXT_MUTED = "text_muted";
    public static final String THEME_COLOR_KEY_TEXT_ON_ACCENT = "text_on_accent";
    public static final String THEME_COLOR_KEY_DANGER = "danger";
    public static final String THEME_COLOR_KEY_FRAME = "frame";
    public static final String THEME_COLOR_KEY_FRAME_OUTLINE = "frame_outline";
    public static final String THEME_COLOR_KEY_WINDOW_ACTIVE = "window_active";
    public static final String THEME_COLOR_KEY_WINDOW_HOVER = "window_hover";
}
