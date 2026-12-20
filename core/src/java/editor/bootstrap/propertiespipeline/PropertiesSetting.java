package editor.bootstrap.propertiespipeline;

public class PropertiesSetting {

    /*
     * Every constant the properties pipeline owns.
     */

    // Planner Field Utility
    public static final String PLANNER_VALUE_FORMAT = "%.2f";
    public static final int PLANNER_VALUE_PRECISION = 10000;

    // Menus
    public static final String MENU_PROPERTIES = "editor/Properties/Properties";
    public static final String TEMPLATE_VALUE_ROW = "editor/Properties/info_value_row";
    public static final String TEMPLATE_NUMBER_ROW = "editor/Properties/info_number_row";
    public static final String TEMPLATE_CHOICE_ROW = "editor/Properties/info_choice_row";
    public static final String TEMPLATE_GROUP_ROW = "editor/Properties/info_group_row";
    public static final String TEMPLATE_MISSING_ROW = "editor/Properties/info_missing_row";

    // Entry Points
    public static final int ENTRY_ROWS = 0;
    public static final int ENTRY_TITLE = 1;
    public static final int ENTRY_STATUS = 2;

    // Elements
    public static final String ELEMENT_KEY_LABEL = "info_key_label";
    public static final String ELEMENT_TOGGLE_LABEL = "info_toggle_label";
    public static final String ELEMENT_VALUE_BUTTON = "info_value_button";
    public static final String ELEMENT_VALUE_LABEL = "info_value_label";
    public static final String ELEMENT_ADD_BUTTON = "info_add_button";
    public static final String ELEMENT_DUPLICATE_BUTTON = "info_duplicate_button";
    public static final String ELEMENT_DECREASE_BUTTON = "info_decrease_button";
    public static final String ELEMENT_INCREASE_BUTTON = "info_increase_button";
    public static final String ELEMENT_TRACK = "info_track";
    public static final String ELEMENT_KNOB = "info_knob";
    public static final String ELEMENT_REMOVE_BUTTON = "info_remove_button";

    // Layout
    public static final float ROW_OFFSET_PIXELS = 4f;
    public static final float INDENT_PIXELS = 14f;
    public static final float TOGGLE_WIDTH_PIXELS = 16f;
}
