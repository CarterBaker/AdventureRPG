package editor.bootstrap.layoutplannerpipeline;

import editor.bootstrap.charactereditorpipeline.charactereditor.CharacterViewTemplateStruct;
import editor.bootstrap.filemenupipeline.filemenu.FileMenuTableStruct;
import editor.bootstrap.filemenupipeline.util.FileMenuAction;

public class LayoutPlannerSetting {

    /*
     * Every constant the layout planner pipeline owns, the window it runs in included:
     * its manager and branches first, then its runtime context.
     */

    // Layout Planner Manager
    public static final String LAYOUT_PLANNER_MESSAGE_NONE = "Select a layout first";
    public static final String LAYOUT_PLANNER_MESSAGE_ROAD_REFUSED = "Edit not applied live — ";
    public static final String LAYOUT_PLANNER_MESSAGE_ROAD_LIVE = "Rebuilt live: ";
    public static final String LAYOUT_PLANNER_LABEL_SEPARATOR = "  ·  ";
    public static final int LAYOUT_PLANNER_SUMMARY_PARAMETERS = 2;
    public static final String LAYOUT_PLANNER_VALUE_SEPARATOR = " / ";
    public static final String LAYOUT_PLANNER_PALETTE_LAYOUTS = "Layouts";
    public static final String LAYOUT_PLANNER_ROW_LAYOUT = "layout:";
    public static final String LAYOUT_PLANNER_PALETTE_ARCHITECTURES = "Built In";
    public static final String LAYOUT_PLANNER_ROW_ARCHITECTURE = "architecture:";
    public static final String LAYOUT_PLANNER_LABEL_BY_BIOME = "As The Ground Picks";
    public static final String LAYOUT_PLANNER_FIELDS_SUFFIX = " Fields";
    public static final String LAYOUT_PLANNER_KEY_ROAD_KIND = "road_kind";
    public static final String LAYOUT_PLANNER_LABEL_ROAD_KIND = "Road";
    public static final String LAYOUT_PLANNER_MESSAGE_SET = "Set ";
    public static final String LAYOUT_PLANNER_ROLE_KEY_PREFIX = "ROLE_";
    public static final String LAYOUT_PLANNER_LABEL_NO_ROLE = "None";
    public static final String LAYOUT_PLANNER_KEY_NEXT_LAYOUT = "layout_next_layout";
    public static final String LAYOUT_PLANNER_KEY_NEXT_SITE = "layout_next_site";
    public static final String LAYOUT_PLANNER_MESSAGE_SAVED = "Saved ";
    public static final String LAYOUT_PLANNER_MESSAGE_SAVE_FAILED = "Could not save ";
    public static final String LAYOUT_PLANNER_MESSAGE_REVERTED = "Reverted ";

    // Layout Planner Parameter
    public static final float LAYOUT_PLANNER_MAX_WEIGHT = 20f;
    public static final float LAYOUT_PLANNER_MAX_REACH_BLOCKS = 448f;
    public static final float LAYOUT_PLANNER_DEFAULT_RADIUS_BLOCKS = 90f;
    public static final float LAYOUT_PLANNER_MAX_HEIGHT_BLOCKS = 2048f;
    public static final float LAYOUT_PLANNER_MAX_SLOPE_BLOCKS = 64f;
    public static final float LAYOUT_PLANNER_MAX_SPOKES = 12f;
    public static final float LAYOUT_PLANNER_MAX_STREET_BLOCKS = 256f;
    public static final float LAYOUT_PLANNER_MAX_BRANCHES = 8f;
    public static final float LAYOUT_PLANNER_MAX_ROAD_WIDTH_BLOCKS = 12f;
    public static final float LAYOUT_PLANNER_DEFAULT_ROAD_WIDTH_BLOCKS = 4f;
    public static final float LAYOUT_PLANNER_MAX_ROAD_CLEARANCE_BLOCKS = 16f;
    public static final float LAYOUT_PLANNER_MAX_SETBACK_BLOCKS = 8f;
    public static final float LAYOUT_PLANNER_MAX_LOTS = 200f;
    public static final float LAYOUT_PLANNER_MAX_OVERPASSES = 8f;
    public static final float LAYOUT_PLANNER_MAX_TOWER_SPACING_BLOCKS = 128f;
    public static final float LAYOUT_PLANNER_MAX_OUTPOSTS = 8f;
    public static final float LAYOUT_PLANNER_MAX_PIECES = 64f;

    // Layout Planner Role
    public static final String LAYOUT_PLANNER_LABEL_CENTER = "Center";
    public static final String LAYOUT_PLANNER_LABEL_FILL = "Fill";
    public static final String LAYOUT_PLANNER_LABEL_START = "Start";
    public static final String LAYOUT_PLANNER_LABEL_PIECES = "Pieces";
    public static final String LAYOUT_PLANNER_LABEL_END = "End";
    public static final String LAYOUT_PLANNER_LABEL_CAP = "Cap";

    // Planning
    public static final int PLAN_REST_FRAMES = 12;

    // Shown
    public static final int MARGIN_BLOCKS = 2;

    // Menus
    public static final String MENU_VIEWER = "editor/LayoutPlanner/Viewer";
    public static final int ENTRY_STATUS = 0;

    // Rows
    public static final String TEMPLATE_HEADER_ROW = "editor/LayoutPlanner/layout_planner_header_row";
    public static final String TEMPLATE_ITEM_ROW = "editor/LayoutPlanner/layout_planner_item_row";
    public static final String TEMPLATE_ITEM_ROW_SELECTED = "editor/LayoutPlanner/layout_planner_item_row_selected";
    public static final String TEMPLATE_NUMBER_ROW = "editor/LayoutPlanner/layout_planner_number_row";
    public static final String TEMPLATE_CHOICE_ROW = "editor/LayoutPlanner/layout_planner_choice_row";
    public static final String ELEMENT_ROW_LABEL = "layout_planner_row_label";
    public static final String ELEMENT_ROW_VALUE = "layout_planner_row_value";
    public static final String ELEMENT_ROW_VALUE_BUTTON = "layout_planner_row_value_button";
    public static final String ELEMENT_ROW_DECREASE = "layout_planner_row_decrease";
    public static final String ELEMENT_ROW_INCREASE = "layout_planner_row_increase";
    public static final String ELEMENT_ROW_TRACK = "layout_planner_row_track";
    public static final String ELEMENT_ROW_KNOB = "layout_planner_row_knob";
    public static final CharacterViewTemplateStruct ROW_TEMPLATES = new CharacterViewTemplateStruct(
            TEMPLATE_HEADER_ROW,
            TEMPLATE_ITEM_ROW,
            TEMPLATE_ITEM_ROW_SELECTED,
            TEMPLATE_NUMBER_ROW,
            null,
            TEMPLATE_CHOICE_ROW,
            null,
            null,
            ELEMENT_ROW_LABEL,
            ELEMENT_ROW_VALUE,
            ELEMENT_ROW_VALUE_BUTTON,
            ELEMENT_ROW_DECREASE,
            ELEMENT_ROW_INCREASE,
            ELEMENT_ROW_TRACK,
            ELEMENT_ROW_KNOB,
            null,
            null,
            null);

    // Layers and Properties
    public static final String LAYER_TITLE = "Layout Planner";
    public static final String PROPERTIES_TITLE = "Layout Planner";

    // Text
    public static final String STATUS_PREFIX = "Layout Planner  |  ";
    public static final String STATUS_NONE = "No layout chosen — pick one in the Palette tab or the Hierarchy";
    public static final String STATUS_NO_WORLD = "No world is open to plan the preview on";
    public static final String STATUS_SEPARATOR = "  ·  ";
    public static final String STATUS_VARIANT = "Variant ";
    public static final String STATUS_BUILDINGS = " buildings";
    public static final String STATUS_ROADS = " roads";

    // Layout Planner Context
    public static final FileMenuTableStruct FILE_MENU_LAYOUTS = new FileMenuTableStruct(
            "editor.bootstrap.editormenupipeline.editormenueventsmanager.menus.LayoutPlannerBranch")
            .with(FileMenuAction.NEW, "newLayout")
            .with(FileMenuAction.DUPLICATE, "duplicateLayout")
            .with(FileMenuAction.SAVE, "save")
            .with(FileMenuAction.REVERT, "revert");
}
