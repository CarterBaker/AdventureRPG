package application.bootstrap.menupipeline;

import application.bootstrap.menupipeline.menueventsmanager.menus.charactercreator.CreatorSlider;
import engine.graphics.color.Color;
import engine.input.Binding;
import engine.settings.Settings;
import engine.util.mathematics.vectors.Vector2;

public class MenuSetting {

    /*
     * Every constant the menu pipeline owns: fonts, elements, the hierarchy, menu animation and menu drawing, and the
     * game's menus: main, load, pause, photo mode, HUD, dialogue, character creator, settings, inventory, character
     * sheet and defeat.
     */

    // Font Manager
    public static final String UNIFORM_FONT_ATLAS = "u_fontAtlas";

    // Font Loader
    public static final String FONT_ITALIC_SUFFIX = "Italic";

    // Font Builder
    public static final int FONT_RASTER_SIZE = 96;
    public static final String FONT_DEFAULT_CHARSET =
            "ABCDEFGHIJKLMNOPQRSTUVWXYZabcdefghijklmnopqrstuvwxyz0123456789 .,!?:;'\"-+*/\\()[]{}@#$%^&=<>|~`_"
            + "\u2018\u2019\u201C\u201D\u2013\u2014\u2026\u2020\u00A3\u00A7\u00B0\u00BD\u00D7\u00AB\u00BB"
            + "\u00C0\u00C2\u00C4\u00C6\u00C7\u00C8\u00C9\u00CA\u00CB\u00CE\u00CF\u00D1\u00D4\u00D6"
            + "\u00D9\u00DB\u00DC\u0152\u00DF\u00E0\u00E1\u00E2\u00E3\u00E4\u00E5\u00E6\u00E7\u00E8"
            + "\u00E9\u00EA\u00EB\u00EC\u00ED\u00EE\u00EF\u00F1\u00F2\u00F3\u00F4\u00F5\u00F6\u00F8"
            + "\u00F9\u00FA\u00FB\u00FC\u00FD\u0153";
    public static final int FONT_MIP_MAX_LEVEL = 2;
    public static final int FONT_ATLAS_GUTTER_PIXELS = 1 << (FONT_MIP_MAX_LEVEL + 1);
    public static final String FONT_DEFAULT_MATERIAL = "fonts/StandardFontMaterial";

    // Font Handle
    public static final int FONT_ITALIC_GLYPHS = 0xF0000;

    // Font Instance
    public static final String FONT_ELLIPSIS = "...";
    public static final float FONT_FLOW_SHRINK = 0.95f;
    public static final float FONT_FLOW_BASELINE_DROP = 0.28f;
    public static final char FONT_CARET = '|';
    public static final float FONT_CARET_WIDEN = 1.8f;
    public static final float CARET_BLINK_SECONDS = 0.5f;
    public static final int CARET_BLINK_PHASES = 2;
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

    // Typeset Utility
    public static final float TYPESET_LINE_SPACING = 1.3f;
    public static final float TYPESET_LETTER_SPACING_RATIO = 0.01f;
    public static final char TYPESET_MARK_ITALIC = '_';
    public static final char TYPESET_MARK_HEADING = '#';
    public static final char TYPESET_MARK_CENTER = '^';
    public static final char TYPESET_MARK_SPEAKER = '@';
    public static final char TYPESET_MARK_INDENT = '\t';
    public static final char TYPESET_BREAK_DASH = '\u2014';
    public static final char TYPESET_BREAK_HYPHEN = '-';
    public static final float TYPESET_HEADING_SCALE = 1.45f;
    public static final int TYPESET_HEADING_ROWS = 4;
    public static final int TYPESET_SPEAKER_ROWS = 2;
    public static final float TYPESET_PARAGRAPH_INDENT_RATIO = 1.1f;
    public static final float TYPESET_VERSE_INDENT_RATIO = 1.1f;
    public static final float TYPESET_TURNOVER_INDENT_RATIO = 1.6f;

    // Element System
    public static final String FONT_DEFAULT_NAME = "MontserratAlternates";

    // Element Instance
    public static final float FONT_FIT_PADDING_X_PIXELS = 6f;
    public static final float FONT_FIT_PADDED_SIDES = 2f;
    public static final float FONT_FIT_SLACK = 0.01f;

    // Menu Color Struct
    public static final float MENU_THEME_ALPHA_DEFAULT = 1.0f;

    // Element Hit System
    public static final float DROPDOWN_COLLAPSE_TOLERANCE = 12f;
    public static final float MENU_SCROLL_PIXELS = 48f;

    // Menu Render System
    public static final int MAX_MASK_DEPTH = 8;
    public static final Color SPRITE_DEFAULT_COLOR = new Color(1.0f, 1.0f, 1.0f, 1.0f);
    public static final String UNIFORM_TRANSFORM = "u_transform";
    public static final String FONT_TEXT_NONE = "";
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
    public static final String MENU_KEY_LINES = "lines";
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
    public static final float HIERARCHY_TAB_BAR_SHARE_MAX = 0.4f;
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

    // Position Steps Struct
    public static final int POSITION_STEPS = 1000;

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

    // Load Menu
    public static final String MENU_MAIN = "MainMenu/Main";
    public static final String MENU_LOAD = "MainMenu/Load";
    public static final String MENU_LOAD_CHARACTER_SLOT = "MainMenu/character_slot";
    public static final String MENU_LOAD_EMPTY_NOTICE = "MainMenu/character_list_empty";
    public static final String ELEMENT_CHARACTER_SLOT_LABEL = "character_label";
    public static final int ENTRY_CHARACTER_LIST = 0;

    // Pause Menu
    public static final String MENU_PAUSE = "PauseMenu/Pause";
    public static final String MENU_QUIT_WARNING = "PauseMenu/QuitWarning";
    public static final int ENTRY_QUIT_WARNING_WORDS = 0;

    // Photo Mode
    public static final String MENU_PHOTO_MODE = "PhotoMode/PhotoMode";
    public static final String MENU_PHOTO_ROW = "PhotoMode/photo_row";
    public static final String MENU_PHOTO_FLY_HINT = "PhotoMode/PhotoFlyHint";
    public static final int ENTRY_PHOTO_FLY_HINT = 0;
    public static final String PHOTO_FORMAT_FLY_HINT =
            "Flying: move and look to frame the shot    %s: panel    %s: take a photo    %s: leave";
    public static final int ENTRY_PHOTO_ROWS = 0;
    public static final int ENTRY_PHOTO_HINT = 1;
    public static final String PHOTO_FORMAT_HINT = "%s or Fly Camera: move the camera    %s: photo    %s: leave";
    public static final String PHOTO_OPTION_FILTER = "Filter";
    public static final String PHOTO_OPTION_POSE = "Pose";
    public static final String PHOTO_OPTION_HIDE_PLAYER = "Hide Player";
    public static final String PHOTO_OPTION_FIELD_OF_VIEW = "Field of View";
    public static final String PHOTO_OPTION_EXPOSURE = "Exposure";
    public static final String PHOTO_OPTION_CONTRAST = "Contrast";
    public static final String PHOTO_OPTION_SATURATION = "Saturation";
    public static final String PHOTO_OPTION_VIGNETTE = "Vignette";
    public static final String PHOTO_OPTION_GRAIN = "Grain";
    public static final String PHOTO_VALUE_NO_POSE = "As Caught";
    public static final String PHOTO_POSE_WORD_SPLIT = "(?<=[a-z])(?=[A-Z])";
    public static final String PHOTO_POSE_WORD_SPACE = " ";

    // HUD
    public static final String MENU_HUD_CROSSHAIR = "HUD/Crosshair";
    public static final String MENU_HUD_ACTIVATE = "HUD/Activate";
    public static final int ENTRY_HUD_ACTIVATE_KEY = 0;
    public static final String MENU_HUD_NOTE = "HUD/Note";
    public static final int ENTRY_HUD_NOTE = 0;
    public static final String HUD_PRICE_SEPARATOR = ", ";
    public static final float HUD_NEWS_SECONDS = 8f;
    public static final String HUD_QUEST_FORMAT = "New quest opportunity. Press %s to write it in your journal.";
    public static final String HUD_QUEST_NO_JOURNAL =
            "New quest opportunity. You have no journal to write it in, so remember it well.";
    public static final String HUD_REMAINS_SEARCH_FORMAT = "%s to search, %s to drag";
    public static final String HUD_REMAINS_RELEASE_FORMAT = "%s to let go";
    public static final String HUD_LAND_CLAIMED = "This ground is yours. Whoever rules here keeps your rent.";
    public static final String HUD_RECIPE_LEARNED = "You know how to make this.";
    public static final String HUD_RECIPE_FORMAT = "%s: learn how to make this.";
    public static final String HUD_SERVING_FORMAT = "%s: %s it. %s + %s: set it down.";
    public static final String HUD_BOOK_FORMAT = "%s. %s: read it. %s + %s: set it down.";
    public static final String HUD_SCOOP_FORMAT = "%s: fill it, facing water.";
    public static final String HUD_BLUEPRINT_COPIED = "This design is on your drafting table.";
    public static final String HUD_BLUEPRINT_FORMAT = "%s: copy this design for your drafting table.";

    // Place Title
    public static final float PLACE_TITLE_SECONDS = 6f;
    public static final float PLACE_TITLE_LOOK_SECONDS = 0.5f;
    public static final float PLACE_TITLE_ENTER_SECONDS = 1.5f;
    public static final String PLACE_TITLE_NONE = "";
    public static final float PLACE_TITLE_FORGET_SECONDS = 480f;
    public static final int PLACE_TITLE_SEEN_CAPACITY = 32;
    public static final String MENU_HUD_PLACE = "HUD/Place";
    public static final int ENTRY_HUD_PLACE_NAME = 0;
    public static final int ENTRY_HUD_PLACE_AROUND = 1;
    public static final int ENTRY_HUD_PLACE_KINGDOM = 2;

    // Dialogue
    public static final String MENU_DIALOGUE = "Dialogue/Talk";
    public static final int ENTRY_DIALOGUE_SAID_NAME = 0;
    public static final int ENTRY_DIALOGUE_SAID = 1;
    public static final int ENTRY_DIALOGUE_HEARD_NAME = 2;
    public static final int ENTRY_DIALOGUE_HEARD = 3;
    public static final float DIALOGUE_END_SECONDS = 2f;
    public static final String DIALOGUE_PLAYER_NAME = "You";
    public static final String DIALOGUE_PLAYER_SAID = "You said";
    public static final float DIALOGUE_REACH_BLOCKS = 3.5f;
    public static final int DIALOGUE_TYPED_MAX_LENGTH = 160;
    public static final String DIALOGUE_THINKING = "...";
    public static final String DIALOGUE_PROMPT = "Type what you want to say, then press Enter.";
    public static final Color DIALOGUE_PROMPT_COLOR = new Color(0.55f, 0.45f, 0.33f, 1f);

    // Dialogue Quick Replies
    public static final int ENTRY_DIALOGUE_REPLIES = 4;
    public static final int ENTRY_DIALOGUE_FLIP_LABEL = 6;
    public static final String MENU_DIALOGUE_REPLY_ROW = "Dialogue/reply_row";
    public static final String ELEMENT_DIALOGUE_REPLY_LABEL = "reply_label";
    public static final int DIALOGUE_REPLY_ROWS = 3;
    public static final String DIALOGUE_FLIP_TO_REPLIES = "Quick Replies";
    public static final String DIALOGUE_FLIP_TO_TYPING = "Type Instead";
    public static final Color DIALOGUE_REPLY_MARKED_COLOR = new Color(0.463f, 0.086f, 0.071f, 1f);

    // Shop
    public static final String MENU_SHOP = "ShopMenu/Shop";
    public static final String MENU_SHOP_GOOD_ROW = "ShopMenu/good_row";
    public static final String MENU_SHOP_EMPTY_NOTICE = "ShopMenu/shop_list_empty";
    public static final int ENTRY_SHOP_LIST = 0;
    public static final int ENTRY_SHOP_TITLE = 1;
    public static final int ENTRY_SHOP_PURSE = 2;
    public static final String ELEMENT_SHOP_GOOD_NAME = "good_name";
    public static final String ELEMENT_SHOP_GOOD_PRICE = "good_price";
    public static final String SHOP_PURSE_PREFIX = "You carry ";
    public static final String SHOP_STACK_PREFIX = " x";
    public static final Color SHOP_DEAR_COLOR = new Color(0.55f, 0.5f, 0.45f, 1f);

    // Notebook
    public static final String NOTEBOOK_TITLE = "Journal";
    public static final String NOTEBOOK_TEXT_EMPTY = "Nothing is written in it yet.";
    public static final String NOTEBOOK_HEADING_FORMAT = "#%s\n\n%s\n";
    public static final String NOTEBOOK_OUTCOME_FORMAT = "\n_%s_\n";
    public static final String NOTEBOOK_TEXT_MET = "It is done. They have yet to hear of it.";
    public static final String NOTEBOOK_TEXT_LATE = "Too late. Somebody else saw to it.";
    public static final String NOTEBOOK_SEPARATOR = ", ";
    public static final String NOTEBOOK_TEXT_TODAY = "today";
    public static final String NOTEBOOK_TEXT_YESTERDAY = "yesterday";
    public static final String NOTEBOOK_TEXT_DAYS_AGO = " days ago";
    public static final String NOTEBOOK_TEXT_DONE = ". Seen to.";

    // Book
    public static final String MENU_BOOK = "BookMenu/Book";
    public static final String MENU_BOOK_CONTENTS_TITLE = "BookMenu/book_contents_title";
    public static final String MENU_BOOK_CONTENTS_ROW = "BookMenu/book_contents_row";
    public static final String ELEMENT_BOOK_CONTENTS_ROW_LABEL = "book_contents_row_label";
    public static final String ELEMENT_BOOK_TEXT = "book_text";
    public static final String ELEMENT_BOOK_FOOTER = "book_footer";
    public static final int ENTRY_BOOK_SPREAD = 0;
    public static final int ENTRY_BOOK_LEFT = 1;
    public static final int ENTRY_BOOK_RIGHT = 2;
    public static final int ENTRY_BOOK_FRONT = 3;
    public static final int ENTRY_BOOK_BACK = 4;
    public static final int ENTRY_BOOK_RIGHT_CONTENTS = 5;
    public static final int ENTRY_BOOK_FRONT_CONTENTS = 6;
    public static final int BOOK_PAGE_FACES = 4;
    public static final int BOOK_SPREAD_PAGES = 2;
    public static final int BOOK_LINES_MIN = 12;
    public static final int BOOK_LINES_MAX = 28;
    public static final String BOOK_PROGRESS_FORMAT = "Page %d of %d, %d%% of the book";
    public static final String MENU_BOOK_CONTENTS_LINE = "BookMenu/book_contents_line";
    public static final String BOOK_COVER_UNIFORM = "u_cover";
    public static final String BOOK_LOOK_UNIFORM = "u_book";
    public static final String BOOK_SHEETS_UNIFORM = "u_sheets";
    public static final String BOOK_TURN_UNIFORM = "u_turn";
    public static final float BOOK_SPREAD_ASPECT = 1.5385f;
    public static final float BOOK_PAGE_WIDTH = 0.47f;
    public static final float BOOK_PAGE_HEIGHT = 0.94f;
    public static final float BOOK_LEAF_LIFT = 0.07f;
    public static final float BOOK_LEAF_BEND = 1.7f;
    public static final float BOOK_LEAF_BEND_LEAST = 0.01f;
    public static final float BOOK_TURN_SECONDS = 0.65f;
    public static final int BOOK_AGE_SALT = 1;
    public static final int BOOK_TINT_SALT = 2;

    // Character Creator Menus
    public static final String MENU_CREATOR = "CharacterCreator/Creator";
    public static final String MENU_CREATOR_TAB = "CharacterCreator/creator_tab";
    public static final String MENU_CREATOR_SECTION_HEADER = "CharacterCreator/section_header";
    public static final String MENU_CREATOR_FEATURE_ROW = "CharacterCreator/feature_row";
    public static final String MENU_CREATOR_STYLE_ROW = "CharacterCreator/style_row";
    public static final String MENU_CREATOR_VARIANT_ROW = "CharacterCreator/variant_row";
    public static final String MENU_CREATOR_SWATCH_ROW = "CharacterCreator/swatch_row";
    public static final String MENU_CREATOR_SWATCH = "CharacterCreator/swatch";
    public static final String MENU_CREATOR_SLIDER_ROW = "CharacterCreator/slider_row";
    public static final String MENU_CREATOR_ATTRIBUTE_ROW = "CharacterCreator/attribute_row";
    public static final String MENU_CREATOR_PROFESSION_ROW = "CharacterCreator/profession_row";
    public static final String MENU_CREATOR_GENDER_ROW = "CharacterCreator/gender_row";
    public static final String MENU_CREATOR_RACE_ROW = "CharacterCreator/race_row";
    public static final String MENU_CREATOR_ORIGIN_ROW = "CharacterCreator/origin_row";
    public static final String MENU_CREATOR_DETAIL_LINE = "CharacterCreator/detail_line";
    public static final String MENU_CREATOR_STAT_ROW = "CharacterCreator/stat_row";

    // Character Creator Entry Points
    public static final int ENTRY_CREATOR_TABS = 0;
    public static final int ENTRY_CREATOR_OPTIONS = 1;
    public static final int ENTRY_CREATOR_STATS = 2;
    public static final int ENTRY_CREATOR_NAME = 3;
    public static final int ENTRY_CREATOR_STATUS = 4;

    // Character Creator Elements
    public static final String ELEMENT_CREATOR_TAB_LABEL = "tab_label";
    public static final String ELEMENT_CREATOR_ROW_LABEL = "row_label";
    public static final String ELEMENT_CREATOR_ROW_VALUE = "row_value";
    public static final String ELEMENT_CREATOR_ROW_PREVIOUS = "row_previous";
    public static final String ELEMENT_CREATOR_ROW_NEXT = "row_next";
    public static final String ELEMENT_CREATOR_SWATCH_RING = "swatch_ring";
    public static final String ELEMENT_CREATOR_SLIDER_TRACK = "slider_track";
    public static final String ELEMENT_CREATOR_SLIDER_KNOB = "slider_knob";
    public static final String ELEMENT_CREATOR_SLIDER_LABEL = "slider_label";
    public static final String ELEMENT_CREATOR_SLIDER_VALUE = "slider_value";
    public static final String ELEMENT_CREATOR_STAT_NAME = "stat_name";
    public static final String ELEMENT_CREATOR_STAT_VALUE = "stat_value";

    // Character Creator Tabs
    public static final String CREATOR_TAB_BACKGROUND = "Background";
    public static final String CREATOR_TAB_ATTRIBUTES = "Attributes";

    // Character Creator Sections
    public static final String CREATOR_SECTION_BEING = "Who You Are";
    public static final String CREATOR_ROW_GENDER = "Gender";
    public static final String CREATOR_ROW_RACE = "Race";
    public static final String CREATOR_SECTION_ORIGIN = "Where You Come From";
    public static final int CREATOR_ORIGIN_DAYLIGHT_TRIES = 12;
    public static final String CREATOR_ORIGIN_DETAIL = "Land of your people. You begin in its capital";
    public static final String CREATOR_SECTION_PROFESSION = "Your Work";
    public static final String CREATOR_FORMAT_POINTS = "Points to spend: %d  -  at most %d in each";
    public static final String CREATOR_FORMAT_STAT_BONUS = "%s  %+.0f%%";
    public static final String CREATOR_FORMAT_TRADE_LEARNING = "Learns %s  x%.2f";
    public static final String CREATOR_FORMAT_STARTING_TRADE = "Starts with %s  %.0f";
    public static final String CREATOR_FEATURE_NONE = "None";
    public static final String CREATOR_VARIANT_SUFFIX = " Style";
    public static final String CREATOR_FEATURE_PATH_SEPARATOR = "/";
    public static final String CREATOR_WORD_BOUNDARY_PATTERN = "(?<=[a-z])(?=[A-Z])";
    public static final String CREATOR_WORD_SEPARATOR = " ";
    public static final int CREATOR_SWATCHES_PER_ROW = 6;
    public static final String CREATOR_ARGUMENT_SEPARATOR = ":";
    public static final float CREATOR_COLOR_MATCH_EPSILON = 0.002f;

    // Character Creator Sliders
    public static final String CREATOR_SLIDER_HEIGHT = "Height";
    public static final String CREATOR_SLIDER_BUILD = "Weight";
    public static final String CREATOR_SLIDER_HEAD_WIDTH = "Width";
    public static final String CREATOR_SLIDER_HEAD_HEIGHT = "Length";
    public static final String CREATOR_SLIDER_HEAD_DEPTH = "Depth";
    public static final String CREATOR_FORMAT_HEIGHT = "%.2f m";
    public static final String CREATOR_FORMAT_WEIGHT = "%.0f kg";
    public static final String CREATOR_FORMAT_PERCENT = "%.0f%%";
    public static final String CREATOR_FORMAT_DEGREES = "%.0f°";
    public static final float CREATOR_HUE_DEGREES = 360f;
    public static final String CREATOR_SLIDER_HUE = "Hue";
    public static final String CREATOR_SLIDER_SATURATION = "Saturation";
    public static final String CREATOR_SLIDER_BRIGHTNESS = "Brightness";
    public static final float CREATOR_HEAD_PROPORTION_MIN = 0.85f;
    public static final float CREATOR_HEAD_PROPORTION_MAX = 1.15f;

    // Character Creator
    public static final String CREATOR_SHAPE_NAME_SEPARATOR = "_";
    public static final CreatorSlider[] CREATOR_COLOR_SLIDERS = {
            CreatorSlider.COLOR_HUE, CreatorSlider.COLOR_SATURATION, CreatorSlider.COLOR_BRIGHTNESS };
    public static final float CREATOR_PERCENT_SCALE = 100f;

    // Character Creator Name
    public static final int CREATOR_NAME_MAX_LENGTH = 24;
    public static final String CREATOR_STATUS_NAME_EMPTY = "Give your character a name";
    public static final String CREATOR_STATUS_NAME_TAKEN = "That name is already taken";

    // Character Creator Preview
    public static final float CREATOR_ROTATE_DEGREES_PER_PIXEL = 0.6f;
    public static final float CREATOR_TILT_DEGREES_PER_PIXEL = 0.3f;

    // Character Creator Colors
    public static final Color CREATOR_TAB_ACTIVE_COLOR = new Color(1f, 1f, 1f, 1f);
    public static final Color CREATOR_TAB_ACTIVE_LABEL_COLOR = new Color(0.463f, 0.086f, 0.071f, 1f);
    public static final Color CREATOR_SWATCH_SELECTED_COLOR = new Color(1f, 0.84f, 0.42f, 1f);
    public static final Color CREATOR_SWATCH_UNSELECTED_COLOR = new Color(1f, 1f, 1f, 0f);

    // Settings Menus
    public static final String MENU_SETTINGS = "Settings/Settings";
    public static final String MENU_SETTINGS_TAB = "Settings/settings_tab";
    public static final String MENU_SETTINGS_SECTION_HEADER = "Settings/section_header";
    public static final String MENU_SETTINGS_OPTION_ROW = "Settings/option_row";
    public static final String MENU_SETTINGS_SLIDER_ROW = "Settings/slider_row";
    public static final String MENU_SETTINGS_BINDING_ROW = "Settings/binding_row";
    public static final String MENU_SETTINGS_ACTION_ROW = "Settings/action_row";
    public static final String MENU_SETTINGS_NOTE = "Settings/settings_note";
    public static final String MENU_SETTINGS_PLACEHOLDER = "Settings/placeholder_note";
    public static final String MENU_SETTINGS_REPLY_HEADER = "Settings/reply_header";
    public static final String MENU_SETTINGS_REPLY_ROW = "Settings/reply_row";
    public static final String MENU_SETTINGS_REPLY_ADD = "Settings/reply_add";
    public static final String MENU_SETTINGS_REPLY_RESTORE = "Settings/reply_restore";

    // Settings Entry Points
    public static final int ENTRY_SETTINGS_TABS = 0;
    public static final int ENTRY_SETTINGS_OPTIONS = 1;

    // Settings Elements
    public static final String ELEMENT_SETTINGS_TAB_LABEL = "tab_label";
    public static final String ELEMENT_SETTINGS_ROW_LABEL = "row_label";
    public static final String ELEMENT_SETTINGS_ROW_VALUE = "row_value";
    public static final String ELEMENT_SETTINGS_ROW_PREVIOUS = "row_previous";
    public static final String ELEMENT_SETTINGS_ROW_NEXT = "row_next";
    public static final String ELEMENT_SETTINGS_SLIDER_TRACK = "slider_track";
    public static final String ELEMENT_SETTINGS_SLIDER_KNOB = "slider_knob";
    public static final String ELEMENT_SETTINGS_SLIDER_LABEL = "slider_label";
    public static final String ELEMENT_SETTINGS_SLIDER_VALUE = "slider_value";
    public static final String ELEMENT_SETTINGS_BINDING_LABEL = "binding_label";
    public static final String ELEMENT_SETTINGS_BINDING_VALUE = "binding_value";
    public static final String ELEMENT_SETTINGS_ACTION_LABEL = "action_label";
    public static final String ELEMENT_SETTINGS_PLACEHOLDER_TITLE = "placeholder_title";
    public static final String ELEMENT_SETTINGS_PLACEHOLDER_SUBTITLE = "placeholder_subtitle";
    public static final String ELEMENT_SETTINGS_PLACEHOLDER_TEXT = "placeholder_text";
    public static final String ELEMENT_SETTINGS_REPLY_HEADER_LABEL = "reply_header_label";
    public static final String ELEMENT_SETTINGS_REPLY_WORDS = "reply_words";
    public static final String ELEMENT_SETTINGS_REPLY_WORDS_LABEL = "reply_words_label";
    public static final String ELEMENT_SETTINGS_REPLY_TURN = "reply_turn";
    public static final String ELEMENT_SETTINGS_REPLY_TURN_LABEL = "reply_turn_label";
    public static final String ELEMENT_SETTINGS_REPLY_ACTION_LABEL = "reply_action_label";

    // Settings Tabs
    public static final String SETTINGS_TAB_DISPLAY = "Display";
    public static final String SETTINGS_TAB_GRAPHICS = "Graphics";
    public static final String SETTINGS_TAB_MAIN_MENU = "Main Menu";
    public static final String SETTINGS_TAB_CONTROLS = "Controls";
    public static final String SETTINGS_TAB_AUDIO = "Audio";
    public static final String SETTINGS_TAB_GAMEPLAY = "Gameplay";
    public static final String SETTINGS_TAB_TALK = "Talk";
    public static final String SETTINGS_TAB_ACCESSIBILITY = "Accessibility";
    public static final String SETTINGS_PLACEHOLDER_ACCESSIBILITY = "Text size and color options will be set here.";
    public static final String SETTINGS_PLACEHOLDER_COMING_SOON = "Coming soon";
    public static final String SETTINGS_PLACEHOLDER_GAME_WINDOW_ONLY = "Game window only";
    public static final String SETTINGS_PLACEHOLDER_DISPLAY_UNAVAILABLE = "Display settings change in the game window.";
    public static final String SETTINGS_PLACEHOLDER_GAME_ONLY = "In the game";
    public static final String SETTINGS_PLACEHOLDER_TALK_UNAVAILABLE = "Quick replies are set in the game's Settings.";

    // Settings Sections
    public static final String SETTINGS_SECTION_WINDOW = "Window";
    public static final String SETTINGS_SECTION_INTERFACE = "Interface";
    public static final String SETTINGS_SECTION_VIEW = "View";
    public static final String SETTINGS_SECTION_WORLD = "World";
    public static final String SETTINGS_SECTION_MENU_WORLD = "World Behind the Menu";
    public static final String SETTINGS_SECTION_MOUSE = "Mouse";
    public static final String SETTINGS_SECTION_VOLUME = "Volume";
    public static final String SETTINGS_SECTION_MOVEMENT = "Movement";
    public static final String SETTINGS_SECTION_ACTIONS = "Actions";
    public static final String SETTINGS_SECTION_MUSIC = "Music";
    public static final String SETTINGS_SECTION_OUTLINES = "Outlines";
    public static final String SETTINGS_SECTION_DEPTH_OF_FIELD = "Depth of Field";
    public static final String SETTINGS_SECTION_IMAGE = "Image";
    public static final String SETTINGS_SECTION_COLOR = "Color";
    public static final String SETTINGS_SECTION_LENS = "Lens";
    public static final String SETTINGS_SECTION_CAMERA = "Camera";
    public static final String SETTINGS_SECTION_TALK = "Talk";
    public static final String SETTINGS_SECTION_READING = "Reading";
    public static final String SETTINGS_SECTION_QUICK_REPLIES = "Quick Replies";
    public static final String SETTINGS_NOTE_WORLD_APPLY = "World changes apply when you leave Settings";
    public static final String SETTINGS_NOTE_MACRO_TERRAIN = "Distant terrain fills the view beyond Distance";
    public static final String SETTINGS_NOTE_MENU_WORLD = "Only the main menu's world, never play's";
    public static final String SETTINGS_NOTE_AUTO_FOCUS = "Focus follows whatever you look at";
    public static final String SETTINGS_NOTE_THIRD_PERSON_FOCUS = "Your character always stays sharp in third person";
    public static final String SETTINGS_NOTE_HEAD_BOB = "Head bob follows your stride in first person";
    public static final String SETTINGS_NOTE_QUICK_REPLIES = "Lines the talk board offers in place of typing";
    public static final String SETTINGS_NOTE_QUICK_REPLY_WORDS = "Click a line to rewrite it; clear it to restore it";

    // Settings Options
    public static final String SETTINGS_OPTION_FULLSCREEN = "Fullscreen";
    public static final String SETTINGS_OPTION_VSYNC = "VSync";
    public static final String SETTINGS_OPTION_FIELD_OF_VIEW = "Field of View";
    public static final String SETTINGS_OPTION_RENDER_DISTANCE = "Distance";
    public static final String SETTINGS_OPTION_TERRAIN_DETAIL = "Detail";
    public static final String SETTINGS_OPTION_TREE_DETAIL = "Tree Detail";
    public static final String SETTINGS_OPTION_TREE_MODEL_DISTANCE = "Tree Model Distance";
    public static final String SETTINGS_OPTION_TREE_SHARED_LEVEL = "Shared Tree LOD";
    public static final String SETTINGS_OPTION_CHARACTER_DETAIL = "Character Detail";
    public static final String SETTINGS_OPTION_MACRO_TERRAIN = "Distant Terrain";
    public static final String SETTINGS_OPTION_CHUNK_STREAMING = "Chunks";
    public static final String SETTINGS_OPTION_OUTLINES = "Outlines";
    public static final String SETTINGS_OPTION_OUTLINE_THICKNESS = "Thickness";
    public static final String SETTINGS_OPTION_MIN_TEXT_SIZE = "Minimum Text Size";
    public static final String SETTINGS_OPTION_ANTI_ALIASING = "Anti-Aliasing";
    public static final String SETTINGS_OPTION_TEXTURE_QUALITY = "Texture Quality";
    public static final String SETTINGS_OPTION_TEXTURE_ANISOTROPY = "Anisotropic Filtering";
    public static final String SETTINGS_OPTION_DEPTH_OF_FIELD = "Depth of Field";
    public static final String SETTINGS_OPTION_DEPTH_OF_FIELD_THIRD_PERSON = "Third Person";
    public static final String SETTINGS_OPTION_BLOOM = "Bloom";
    public static final String SETTINGS_OPTION_CAMERA_SHAKE = "Camera Shake";
    public static final String SETTINGS_OPTION_HEAD_BOB = "Head Bob";
    public static final String SETTINGS_SLIDER_MOUSE_SENSITIVITY = "Sensitivity";
    public static final String SETTINGS_SLIDER_OUTLINE_STRENGTH = "Strength";
    public static final String SETTINGS_SLIDER_DEPTH_OF_FIELD_STRENGTH = "Strength";
    public static final String SETTINGS_SLIDER_DEPTH_OF_FIELD_BLUR = "Blur Size";
    public static final String SETTINGS_SLIDER_DEPTH_OF_FIELD_THIRD_PERSON_STRENGTH = "Third Person Strength";
    public static final String SETTINGS_SLIDER_BLOOM_INTENSITY = "Bloom Intensity";
    public static final String SETTINGS_SLIDER_BRIGHTNESS = "Brightness";
    public static final String SETTINGS_SLIDER_CONTRAST = "Contrast";
    public static final String SETTINGS_SLIDER_SATURATION = "Saturation";
    public static final String SETTINGS_SLIDER_VIGNETTE = "Vignette";
    public static final String SETTINGS_SLIDER_CHROMATIC_ABERRATION = "Chromatic Aberration";
    public static final String SETTINGS_SLIDER_FILM_GRAIN = "Film Grain";
    public static final String SETTINGS_SLIDER_CAMERA_SHAKE_INTENSITY = "Shake Intensity";
    public static final String SETTINGS_SLIDER_MASTER_VOLUME = "Master";
    public static final String SETTINGS_SLIDER_MUSIC_VOLUME = "Music";
    public static final String SETTINGS_SLIDER_EFFECT_VOLUME = "Effects";
    public static final String SETTINGS_SLIDER_AMBIENT_VOLUME = "Ambience";
    public static final String SETTINGS_SLIDER_INTERFACE_VOLUME = "Interface";
    public static final String SETTINGS_SLIDER_VOICE_VOLUME = "Voices";
    public static final String SETTINGS_VALUE_ON = "On";
    public static final String SETTINGS_VALUE_OFF = "Off";
    public static final String SETTINGS_FORMAT_BLOCKS = "%d blocks";
    public static final String SETTINGS_FORMAT_CHUNKS = "%d chunks";
    public static final String SETTINGS_FORMAT_LEVEL = "Level %d";
    public static final String SETTINGS_FORMAT_FIELD_OF_VIEW = "%.0f";
    public static final String SETTINGS_FORMAT_SENSITIVITY = "%.2f";
    public static final String SETTINGS_FORMAT_PIXELS = "%d px";
    public static final String SETTINGS_FORMAT_ANISOTROPY = "%dx";
    public static final String[] SETTINGS_TEXTURE_QUALITY_VALUES = { "Low", "Medium", "High" };
    public static final String SETTINGS_FORMAT_PERCENT = "%.0f%%";
    public static final int SETTINGS_OUTLINE_THICKNESS_STEP = 1;
    public static final int SETTINGS_MIN_TEXT_SIZE_STEP = 1;
    public static final int SETTINGS_RENDER_DISTANCE_STEP = 8;
    public static final int SETTINGS_RENDER_DISTANCE_PER_RADIUS = 2;
    public static final int SETTINGS_TERRAIN_DETAIL_STEP = 8;
    public static final int SETTINGS_TREE_DETAIL_STEP = 1;
    public static final int SETTINGS_TREE_MODEL_DISTANCE_STEP = 250;
    public static final int SETTINGS_TREE_SHARED_LEVEL_STEP = 1;
    public static final int SETTINGS_CHARACTER_DETAIL_STEP = 2;
    public static final float SETTINGS_FIELD_OF_VIEW_STEP = 5f;
    public static final float SETTINGS_SLIDER_PERCENT_SCALE = 100f;

    // Settings Bindings
    public static final String SETTINGS_BINDING_MOVE_FORWARD = "Move Forward";
    public static final String SETTINGS_BINDING_MOVE_BACK = "Move Back";
    public static final String SETTINGS_BINDING_MOVE_LEFT = "Move Left";
    public static final String SETTINGS_BINDING_MOVE_RIGHT = "Move Right";
    public static final String SETTINGS_BINDING_JUMP = "Jump";
    public static final String SETTINGS_BINDING_WALK = "Walk";
    public static final String SETTINGS_BINDING_SPRINT = "Sprint / Aim";
    public static final String SETTINGS_BINDING_ACTIVATE = "Activate / Place";
    public static final String SETTINGS_BINDING_DRAG = "Drag Body";
    public static final String SETTINGS_BINDING_BLOCK = "Block";
    public static final String SETTINGS_BINDING_INVENTORY = "Inventory";
    public static final String SETTINGS_BINDING_NOTEBOOK = "Journal";
    public static final String SETTINGS_BINDING_SCREENSHOT = "Screenshot";
    public static final String SETTINGS_BINDING_PHOTO_PANEL = "Photo Mode Panel";
    public static final String SETTINGS_BINDING_ROTATE_ITEM = "Rotate Item";
    public static final String SETTINGS_BINDING_TURN_LEFT = "Turn Left";
    public static final String SETTINGS_BINDING_TURN_RIGHT = "Turn Right";
    public static final String SETTINGS_BINDING_CYCLE_PREVIOUS = "Previous Option";
    public static final String SETTINGS_BINDING_CYCLE_NEXT = "Next Option";
    public static final String SETTINGS_BINDING_LEVEL_UP = "Level Up";
    public static final String SETTINGS_BINDING_LEVEL_DOWN = "Level Down";
    public static final String SETTINGS_BINDING_PLAY_INSTRUMENT = "Play Instrument";
    public static final String SETTINGS_BINDING_SONGBOOK = "Songbook";
    public static final String SETTINGS_BINDING_LEAVE_INSTRUMENT = "Leave";
    public static final String SETTINGS_BINDING_NOTE_C = "Note C";
    public static final String SETTINGS_BINDING_NOTE_C_SHARP = "Note C#";
    public static final String SETTINGS_BINDING_NOTE_D = "Note D";
    public static final String SETTINGS_BINDING_NOTE_D_SHARP = "Note D#";
    public static final String SETTINGS_BINDING_NOTE_E = "Note E";
    public static final String SETTINGS_BINDING_NOTE_F = "Note F";
    public static final String SETTINGS_BINDING_NOTE_F_SHARP = "Note F#";
    public static final String SETTINGS_BINDING_NOTE_G = "Note G";
    public static final String SETTINGS_BINDING_NOTE_G_SHARP = "Note G#";
    public static final String SETTINGS_BINDING_NOTE_A = "Note A";
    public static final String SETTINGS_BINDING_NOTE_A_SHARP = "Note A#";
    public static final String SETTINGS_BINDING_NOTE_B = "Note B";
    public static final String SETTINGS_BINDING_NOTE_HIGH_C = "Note High C";
    public static final String SETTINGS_BINDING_OCTAVE_DOWN = "Octave Down";
    public static final String SETTINGS_BINDING_OCTAVE_UP = "Octave Up";
    public static final String SETTINGS_BINDING_SOFTER = "Softer";
    public static final String SETTINGS_BINDING_LOUDER = "Louder";
    public static final String SETTINGS_BINDING_CAPTURE_PROMPT = "Press a key";
    public static final String SETTINGS_ACTION_RESET_BINDINGS = "Reset Controls";
    public static final String SETTINGS_BINDING_TALK_UP = "Reply Up";
    public static final String SETTINGS_BINDING_TALK_DOWN = "Reply Down";
    public static final String SETTINGS_BINDING_TALK_LEFT = "Reply Left";
    public static final String SETTINGS_BINDING_TALK_RIGHT = "Reply Right";
    public static final String SETTINGS_BINDING_TALK_SAY = "Say Reply";
    public static final String SETTINGS_BINDING_PAGE_BACK = "Previous Page";
    public static final String SETTINGS_BINDING_PAGE_FORWARD = "Next Page";

    // Settings Quick Replies
    public static final String SETTINGS_ACTION_ADD_REPLY = "Add a Line";
    public static final String SETTINGS_ACTION_RESTORE_REPLIES = "Restore Every Line";
    public static final String SETTINGS_FORMAT_REPLY_HEADER = "%s  %s (%d)";
    public static final String SETTINGS_REPLY_FOLD_OPEN = "-";
    public static final String SETTINGS_REPLY_FOLD_SHUT = "+";
    public static final String SETTINGS_REPLY_OPENING = "Opening a Talk";
    public static final String SETTINGS_REPLY_ANY = "Any Time";
    public static final String SETTINGS_FORMAT_REPLY_AFTER = "After: %s";
    public static final String SETTINGS_REPLY_DESCRIPTION_STOP = ".";
    public static final Color SETTINGS_REPLY_OFF_COLOR = new Color(0.24f, 0.15f, 0.08f, 0.4f);
    public static final Color SETTINGS_REPLY_WRITING_COLOR = new Color(0.463f, 0.086f, 0.071f, 1f);

    // Settings Binding Scopes
    public static final int SETTINGS_SCOPE_WORLD = 1;
    public static final int SETTINGS_SCOPE_MUSIC = 1 << 1;
    public static final int SETTINGS_SCOPE_TALK = 1 << 2;
    public static final int SETTINGS_SCOPE_READING = 1 << 3;

    // Settings Colors
    public static final Color SETTINGS_TAB_ACTIVE_COLOR = new Color(1f, 1f, 1f, 1f);
    public static final Color SETTINGS_TAB_ACTIVE_LABEL_COLOR = new Color(0.463f, 0.086f, 0.071f, 1f);
    public static final Color SETTINGS_BINDING_CAPTURE_COLOR = new Color(1f, 0.84f, 0.42f, 1f);

    // Inventory Menus
    public static final String MENU_INVENTORY_SCENE = "Inventory/Scene";
    public static final String MENU_INVENTORY_EQUIPMENT = "Inventory/Equipment";
    public static final String MENU_INVENTORY_BAG = "Inventory/Bag";
    public static final String MENU_INVENTORY_BAG_LIST = "Inventory/BagList";
    public static final String MENU_INVENTORY_CHEST = "Inventory/Chest";
    public static final String MENU_INVENTORY_CHEST_LIST = "Inventory/ChestList";
    public static final String MENU_INVENTORY_STATION = "Inventory/Station";
    public static final String MENU_INVENTORY_EQUIPMENT_SLOT = "Inventory/equipment_slot";
    public static final String MENU_INVENTORY_RING_SLOT = "Inventory/ring_slot";
    public static final String MENU_INVENTORY_LIST_HEADER = "Inventory/list_header";
    public static final String MENU_INVENTORY_LIST_ROW = "Inventory/list_row";
    public static final String MENU_INVENTORY_LIST_EMPTY = "Inventory/list_empty";
    public static final String MENU_INVENTORY_STAT_HEADER = "Inventory/stat_header";
    public static final String MENU_INVENTORY_STAT_ROW = "Inventory/stat_row";
    public static final String MENU_INVENTORY_DETAIL_TITLE = "Inventory/detail_title";
    public static final String MENU_INVENTORY_DETAIL_LINE = "Inventory/detail_line";
    public static final String MENU_INVENTORY_DETAIL_TEXT = "Inventory/detail_text";

    // Inventory Entry Points
    public static final int ENTRY_INVENTORY_BACKPACK_SLOT = 0;
    public static final int ENTRY_INVENTORY_SLOT_COLUMN_A = 1;
    public static final int ENTRY_INVENTORY_SLOT_COLUMN_B = 2;
    public static final int ENTRY_INVENTORY_RING_ROW_A = 3;
    public static final int ENTRY_INVENTORY_STATS = 4;
    public static final int ENTRY_INVENTORY_DETAILS = 5;
    public static final int ENTRY_INVENTORY_PREVIEW = 6;
    public static final int ENTRY_INVENTORY_CLOSE_HINT = 7;
    public static final int ENTRY_INVENTORY_RING_ROW_B = 8;
    public static final int ENTRY_CONTAINER_TITLE = 0;
    public static final int ENTRY_CONTAINER_WEIGHT = 1;
    public static final int ENTRY_CONTAINER_TOGGLE_LABEL = 2;
    public static final int ENTRY_STATION_NOTE = 2;
    public static final int ENTRY_CONTAINER_HINT = 3;
    public static final int ENTRY_CONTAINER_AREA = 4;
    public static final int ENTRY_LIST_TITLE = 0;
    public static final int ENTRY_LIST_WEIGHT = 1;
    public static final int ENTRY_LIST_ROWS = 2;
    public static final int ENTRY_LIST_TOGGLE_LABEL = 3;

    // Inventory Elements
    public static final String ELEMENT_INVENTORY_SLOT_LABEL = "slot_label";
    public static final String ELEMENT_INVENTORY_SLOT_EYE = "slot_eye";
    public static final String ELEMENT_INVENTORY_EYE_OPEN = "eye_open";
    public static final String ELEMENT_INVENTORY_EYE_CLOSED = "eye_closed";
    public static final String ELEMENT_INVENTORY_ROW_NAME = "row_name";
    public static final String ELEMENT_INVENTORY_ROW_WEIGHT = "row_weight";
    public static final String ELEMENT_INVENTORY_STAT_NAME = "stat_name";
    public static final String ELEMENT_INVENTORY_STAT_VALUE = "stat_value";

    // Inventory Slot Titles

    // Inventory Text
    public static final String INVENTORY_ARGUMENT_SEPARATOR = ":";
    public static final String INVENTORY_FORMAT_WEIGHT = "%.1f kg";
    public static final String INVENTORY_FORMAT_STACK_NAME = "%s  x%d";
    public static final String INVENTORY_FORMAT_HOLDING = "Holding %.1f kg";
    public static final String INVENTORY_FORMAT_LOAD = "%.1f / %.0f kg";
    public static final String INVENTORY_FORMAT_ITEM_STAT = "%s  %s";
    public static final String INVENTORY_FORMAT_ITEM_BONUS = "%s  %s  (rolled)";
    public static final String INVENTORY_FORMAT_ITEM_TIER = "%s tier";
    public static final String INVENTORY_FORMAT_ITEM_LEVEL = "Level %d";
    public static final String INVENTORY_FORMAT_ITEM_LEVEL_LOCKED = "Level %d  -  wield at level %d";
    public static final String INVENTORY_FORMAT_ITEM_CONDITION = "Condition %.0f%%  -  %s";
    public static final String INVENTORY_FORMAT_ITEM_SKILL = "Trains %s";
    public static final String INVENTORY_FORMAT_ITEM_KIND = "%s  -  %s";
    public static final String INVENTORY_FORMAT_ITEM_SPACE = "Holds %d x %d x %d";
    public static final String INVENTORY_FORMAT_ITEM_WEIGHT = "Weight %.2f kg  -  size %d x %d x %d";
    public static final String INVENTORY_FORMAT_ITEM_STACK = "Stack %d / %d";
    public static final String INVENTORY_FORMAT_ITEM_TOOL = "%s  -  tier %d";
    public static final String INVENTORY_FORMAT_ITEM_HEALTH = "Gives back %.0f%% health over %.0f seconds";
    public static final String INVENTORY_FORMAT_ITEM_LENDS = "%s  %s  for %.0f minutes";
    public static final String INVENTORY_FORMAT_ITEM_MAKEUP = "Made of %s";
    public static final String INVENTORY_FORMAT_ITEM_ATOMS = "Atoms: %s";
    public static final String INVENTORY_FORMAT_ITEM_PURE = "%s (%s)";
    public static final int INVENTORY_ITEM_SHARES_LISTED = 3;
    public static final String INVENTORY_ITEM_SHARE_SEPARATOR = ", ";
    public static final String INVENTORY_FORMAT_ITEM_SHARE = "%.0f%% %s";
    public static final String INVENTORY_TEXT_NONE = "";
    public static final String INVENTORY_FORMAT_CLOSE_HINT = "%s or %s to close";
    public static final String INVENTORY_FORMAT_CHEST_HINT = "Drag beside it to tilt and turn it  -  scroll to zoom"
            + "  -  %s, %s or %s to close";
    public static final String INVENTORY_FORMAT_VIEW_HINT = "Drag items to move them  -  %s turns a held item"
            + "  -  drag beside the bag to tilt and turn it  -  scroll to zoom";
    public static final String INVENTORY_TEXT_NO_SELECTION = "Point at an item to see it.";
    public static final String INVENTORY_TEXT_SHOW_LIST = "Show List";
    public static final String INVENTORY_TEXT_HIDE_LIST = "Hide List";
    public static final String INVENTORY_STAT_SECTION_CHARACTER = "Character";
    public static final String INVENTORY_STAT_SECTION_ATTRIBUTES = "Attributes";
    public static final String INVENTORY_STAT_SECTION_COMBAT = "Stats";
    public static final String INVENTORY_STAT_LEVEL = "Level";
    public static final String INVENTORY_STAT_EXPERIENCE = "Experience";
    public static final String INVENTORY_STAT_PROFESSION = "Profession";
    public static final String INVENTORY_STAT_UNSPENT = "Points to Spend";
    public static final String INVENTORY_STAT_SECTION_LOAD = "Load";
    public static final String INVENTORY_STAT_CARRIED = "Carried";
    public static final String INVENTORY_STAT_ITEMS_WORN = "Items Worn";

    // Workshop Menus
    public static final String MENU_WORKSHOP = "Workshop/Workshop";
    public static final String MENU_WORKSHOP_TAB = "Workshop/workshop_tab";
    public static final String MENU_WORKSHOP_RECIPE_ROW = "Workshop/recipe_row";
    public static final String MENU_WORKSHOP_ITEM_ROW = "Workshop/item_row";
    public static final String MENU_WORKSHOP_NOTICE = "Workshop/workshop_notice";
    public static final String MENU_WORKSHOP_TITLE_ROW = "Workshop/title_row";
    public static final String MENU_WORKSHOP_MATERIAL_ROW = "Workshop/material_row";
    public static final String MENU_WORKSHOP_STEP_ROW = "Workshop/step_row";
    public static final String MENU_WORKSHOP_COUNT_ROW = "Workshop/count_row";
    public static final String MENU_WORKSHOP_LOOK_ROW = "Workshop/look_row";

    // Workshop Entry Points
    public static final int ENTRY_WORKSHOP_TABS = 0;
    public static final int ENTRY_WORKSHOP_LIST = 1;
    public static final int ENTRY_WORKSHOP_DETAILS = 2;
    public static final int ENTRY_WORKSHOP_MAIN_BUTTON = 3;
    public static final int ENTRY_WORKSHOP_MAIN_LABEL = 4;
    public static final int ENTRY_WORKSHOP_HAND_BUTTON = 5;
    public static final int ENTRY_WORKSHOP_HAND_LABEL = 6;

    // Workshop Elements
    public static final String ELEMENT_WORKSHOP_TAB_LABEL = "tab_label";
    public static final String ELEMENT_WORKSHOP_ROW_ICON = "row_icon";
    public static final String ELEMENT_WORKSHOP_ROW_NAME = "row_name";
    public static final String ELEMENT_WORKSHOP_ROW_STATE = "row_state";
    public static final String ELEMENT_WORKSHOP_ROW_LOWER = "row_lower";
    public static final String ELEMENT_WORKSHOP_ROW_RAISE = "row_raise";

    // Workshop Values
    public static final float WORKSHOP_REFRESH_SECONDS = 0.25f;
    public static final long WORKSHOP_SIGNATURE_PRIME = 1_000_003L;
    public static final float WORKSHOP_RUB_DISTANCE = 0.05f;
    public static final float WORKSHOP_RUB_SECONDS = 0.28f;
    public static final String WORKSHOP_LOOK_BACK = "-";

    // Workshop Colors
    public static final Color WORKSHOP_TAB_ACTIVE_COLOR = new Color(1f, 1f, 1f, 1f);
    public static final Color WORKSHOP_TAB_ACTIVE_LABEL_COLOR = new Color(0.463f, 0.086f, 0.071f, 1f);
    public static final Color WORKSHOP_IDLE_COLOR = new Color(0.5f, 0.5f, 0.5f, 0.8f);
    public static final Color WORKSHOP_CHOSEN_COLOR = new Color(1f, 0.86f, 0.55f, 1f);
    public static final Color WORKSHOP_LACKING_ROW_COLOR = new Color(0.62f, 0.62f, 0.62f, 1f);
    public static final Color WORKSHOP_LACKING_COLOR = new Color(1f, 0.45f, 0.36f, 1f);

    // Workshop Text
    public static final String WORKSHOP_TAB_MAKE = "Make";
    public static final String WORKSHOP_TAB_MEND = "Repair";
    public static final String WORKSHOP_TAB_PART = "Take Apart";
    public static final String WORKSHOP_ACTION_MAKE = "Make";
    public static final String WORKSHOP_ACTION_MEND = "Repair";
    public static final String WORKSHOP_ACTION_PART = "Take Apart";
    public static final String WORKSHOP_ACTION_STOP = "Stop";
    public static final String WORKSHOP_ACTION_BY_HAND = "By Hand";
    public static final String WORKSHOP_ACTION_FOR_ME = "Do It for Me";
    public static final String WORKSHOP_HEADER_READY = "Ready to Make";
    public static final String WORKSHOP_HEADER_LACKING = "Something Missing";
    public static final String WORKSHOP_HEADER_LOCKED = "Not Learned Yet";
    public static final String WORKSHOP_HEADER_NOTHING_WORN = "Nothing here is worn.";
    public static final String WORKSHOP_HEADER_NOTHING_TO_PART = "Nothing here to take apart.";
    public static final String WORKSHOP_TEXT_READY = "Ready";
    public static final String WORKSHOP_TEXT_CHOOSE = "Pick something from the list.";
    public static final String WORKSHOP_TEXT_HINT = "Drag materials onto it, then drag the tool across them";
    public static final String WORKSHOP_FORMAT_TIMES = "x%d";
    public static final String WORKSHOP_FORMAT_NEEDS = "Needs %s";
    public static final String WORKSHOP_FORMAT_CONDITION = "%.0f%%";
    public static final String WORKSHOP_FORMAT_BACK = "%d back";
    public static final String WORKSHOP_FORMAT_KILOGRAMS = "%.1f of %.1f kg";
    public static final String WORKSHOP_FORMAT_COUNT = "%d of %d";
    public static final String WORKSHOP_FORMAT_TOOL_STEP = "%d. %s at the %s with the %s";
    public static final String WORKSHOP_FORMAT_STEP = "%d. %s at the %s";

    // Shipyard Branch
    public static final String MENU_BUILD_YARD = "BuildYard/BuildYard";
    public static final int ENTRY_BUILD_YARD_TITLE = 0;
    public static final int ENTRY_BUILD_YARD_LIST = 1;
    public static final String MENU_BUILD_YARD_STAGE_ROW = "BuildYard/stage_row";
    public static final String BUILD_YARD_FORMAT_STAGE = "%d of %d";
    public static final String BUILD_YARD_TEXT_NEEDED = "Still Needed";
    public static final String BUILD_YARD_TEXT_AT_HAND = "At Hand";
    public static final String MENU_BUILD_YARD_MATERIAL_ROW = "BuildYard/material_row";
    public static final int ENTRY_BUILD_YARD_MAIN_LABEL = 2;
    public static final String BUILD_YARD_ACTION_LAUNCH = "Launch";
    public static final String BUILD_YARD_ACTION_ADD = "Add Materials";
    public static final int ENTRY_BUILD_YARD_NOTE = 3;
    public static final int ENTRY_BUILD_YARD_ORDER_LABEL = 4;
    public static final int ENTRY_BUILD_YARD_DOWN_LABEL = 5;
    public static final String BUILD_YARD_ACTION_CLEAR = "Clear the Ground";
    public static final String BUILD_YARD_ACTION_DOWN = "Take Down";
    public static final String BUILD_YARD_TEXT_ORDERED = "On Its Way";
    public static final String BUILD_YARD_TEXT_SUPPLIED = "Nothing to Order";
    public static final String BUILD_YARD_ACTION_ORDER = "Order for ";
    public static final String BUILD_YARD_TEXT_POOR = "Not Enough Coin";
    public static final float BUILD_YARD_POOR_SECONDS = 1.5f;

    // Character Sheet Menus
    public static final String MENU_CHARACTER = "Character/Sheet";
    public static final String MENU_CHARACTER_TAB = "Character/sheet_tab";
    public static final String MENU_CHARACTER_SECTION_HEADER = "Character/section_header";
    public static final String MENU_CHARACTER_SUMMARY_ROW = "Character/summary_row";
    public static final String MENU_CHARACTER_VALUE_ROW = "Character/value_row";
    public static final String MENU_CHARACTER_ATTRIBUTE_ROW = "Character/attribute_row";
    public static final String MENU_CHARACTER_PROFESSION_ROW = "Character/profession_row";

    // Character Sheet Entry Points
    public static final int ENTRY_CHARACTER_TABS = 0;
    public static final int ENTRY_CHARACTER_OPTIONS = 1;
    public static final int ENTRY_CHARACTER_SUMMARY = 2;
    public static final int ENTRY_CHARACTER_NOTICE = 3;

    // Character Sheet Elements
    public static final String ELEMENT_CHARACTER_TAB_LABEL = "tab_label";
    public static final String ELEMENT_CHARACTER_ROW_NAME = "row_name";
    public static final String ELEMENT_CHARACTER_ROW_VALUE = "row_value";
    public static final String ELEMENT_CHARACTER_ROW_NOTE = "row_note";
    public static final String ELEMENT_CHARACTER_ROW_LOWER = "row_lower";
    public static final String ELEMENT_CHARACTER_ROW_RAISE = "row_raise";

    // Character Sheet Text
    public static final String CHARACTER_TAB_ATTRIBUTES = "Attributes";
    public static final String CHARACTER_TAB_TRADES = "Trades";
    public static final String CHARACTER_TAB_SKILLS = "Skills";
    public static final String CHARACTER_TAB_PROFESSION = "Profession";
    public static final String CHARACTER_SECTION_STATS = "Stats";
    public static final String CHARACTER_SECTION_SKILLS = "Skills";
    public static final String CHARACTER_SUMMARY_LEVEL = "Level";
    public static final String CHARACTER_SUMMARY_EXPERIENCE = "Experience";
    public static final String CHARACTER_SUMMARY_PROFESSION = "Profession";
    public static final String CHARACTER_SUMMARY_GENDER = "Gender";
    public static final String CHARACTER_SUMMARY_MORALITY = "Morality";
    public static final String CHARACTER_SUMMARY_POINTS = "Points to Spend";
    public static final String CHARACTER_PROFESSION_ACTIVE = "Active";
    public static final String CHARACTER_PROFESSION_UNLOCKED = "Unlocked";
    public static final String CHARACTER_PROFESSION_LOCKED = "Locked";
    public static final String CHARACTER_FORMAT_POINTS = "Points to spend: %d  -  staged: %d";
    public static final String CHARACTER_FORMAT_STAGED = "%d  +%d";
    public static final String CHARACTER_FORMAT_PREVIEW = "%s  >  %s";
    public static final String CHARACTER_FORMAT_PEAK = "peak %s";
    public static final String CHARACTER_FORMAT_EFFECTIVE = "with trades %s";
    public static final String CHARACTER_FORMAT_WAY = "Way %d";
    public static final String CHARACTER_FORMAT_SWITCHED = "You are now a %s.";
    public static final String CHARACTER_TEXT_YES = "Yes";
    public static final String CHARACTER_TEXT_NO = "No";
    public static final String CHARACTER_TEXT_NONE = "";
    public static final String CHARACTER_TEXT_CLASS = "Class";
    public static final String CHARACTER_TEXT_NOTHING_STAGED = "Stage points with + first.";
    public static final String CHARACTER_TEXT_CONFIRM_WARNING = "Spent points are for good. Confirm again to spend.";
    public static final String CHARACTER_TEXT_CONFIRMED = "Points spent.";

    // Character Sheet Colors
    public static final Color CHARACTER_TAB_ACTIVE_COLOR = new Color(1f, 1f, 1f, 1f);
    public static final Color CHARACTER_TAB_ACTIVE_LABEL_COLOR = new Color(0.463f, 0.086f, 0.071f, 1f);
    public static final Color CHARACTER_INEPT_COLOR = new Color(0.62f, 0.12f, 0.08f, 1f);
    public static final Color CHARACTER_MET_COLOR = new Color(0.18f, 0.42f, 0.14f, 1f);

    // Progression Text
    public static final float[] PROGRESSION_CONDITION_THRESHOLDS = { 0.9f, 0.6f, 0.3f };
    public static final String[] PROGRESSION_CONDITION_WORDS = { "New", "Used", "Worn", "Old" };
    public static final String PROGRESSION_FORMAT_DECIMAL = "%.2f";
    public static final String PROGRESSION_FORMAT_EXPERIENCE = "%.0f / %.0f";
    public static final String PROGRESSION_FORMAT_PERCENT = "%.1f%%";
    public static final String PROGRESSION_FORMAT_WHOLE = "%.0f";
    public static final float[] PROGRESSION_MORALITY_THRESHOLDS = { -0.6f, -0.3f, -0.1f, 0.1f, 0.3f, 0.6f };
    public static final String[] PROGRESSION_MORALITY_WORDS = {
            "Villainous", "Wicked", "Dishonest", "Neutral", "Decent", "Virtuous", "Saintly" };
    public static final String PROGRESSION_TEXT_NO_PROFESSION = "None";

    // Defeat Branch
    public static final String SOUND_CUE_DEFEAT_MENU = "vitality/Defeat";

    // Inventory Drag Branch
    public static final String SOUND_CUE_EQUIP = "items/Equip";
    public static final String SOUND_CUE_STOW = "items/Stow";
}
