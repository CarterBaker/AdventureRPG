package editor.bootstrap.propertiespipeline;

import editor.bootstrap.charactereditorpipeline.charactereditor.CharacterViewTemplateStruct;

public class PropertiesSetting {

    /*
     * Every constant the properties pipeline owns, labelled by class in the order the pipeline creates and runs them:
     * the Properties tab, sliders, then the Palette context and the palette systems it creates, the colour wheel last.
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

    // Property Row Source
    public static final CharacterViewTemplateStruct PROPERTY_ROW_TEMPLATES = new CharacterViewTemplateStruct(
            "editor/PropertyRows/property_header_row",
            "editor/PropertyRows/property_item_row",
            "editor/PropertyRows/property_item_row_selected",
            "editor/PropertyRows/property_number_row",
            "editor/PropertyRows/property_text_row",
            "editor/PropertyRows/property_choice_row",
            null,
            null,
            "property_row_label",
            "property_row_value",
            "property_row_value_button",
            "property_row_decrease",
            "property_row_increase",
            "property_row_track",
            "property_row_knob",
            null,
            null,
            null);

    // Slider Utility
    public static final int SLIDER_STEPS = 200;
    public static final float SLIDER_REST_FRACTION = 0.5f;

    // Palette Context
    public static final String CHARACTER_PAINT_HEADER_COLOR = "Colour";

    // Row Palette System
    public static final String PALETTE_HEADER_NONE = "Nothing to pick from here";

    // Palette System
    public static final String PALETTE_MENU_PALETTE = "editor/Palette/Palette";
    public static final int PALETTE_ENTRY_TITLE = 0;
    public static final float PALETTE_HEADER_PIXELS = 32f;
    public static final float PALETTE_WHEEL_AREA_PIXELS = 236f;
    public static final float PALETTE_ROWS_INSET_PIXELS = 8f;

    // Image Palette System
    public static final int PALETTE_ENTRY_WHEEL = 1;
    public static final String PALETTE_TEMPLATE_WHEEL = "editor/Palette/palette_wheel";

    // Biome Palette System
    public static final int PALETTE_ENTRY_ROWS = 2;
    public static final String PALETTE_TEMPLATE_BIOME_GRID_ROW = "editor/Palette/biome_grid_row";
    public static final String PALETTE_TEMPLATE_BIOME_CELL = "editor/Palette/biome_cell";
    public static final String PALETTE_TEMPLATE_BIOME_CELL_SELECTED = "editor/Palette/biome_cell_selected";
    public static final String PALETTE_ELEMENT_BIOME_SWATCH = "biome_swatch";
    public static final String PALETTE_ELEMENT_BIOME_LABEL = "biome_label";
    public static final float PALETTE_BIOME_CELL_MIN_WIDTH_PIXELS = 92f;
    public static final float PALETTE_BIOME_CELL_MAX_WIDTH_PIXELS = 150f;
    public static final float PALETTE_BIOME_CELL_HEIGHT_PIXELS = 46f;
    public static final float PALETTE_BIOME_CELL_SPACING_PIXELS = 2f;

    // Color Wheel System
    public static final int PALETTE_WHEEL_SIZE = 256;
    public static final float PALETTE_WHEEL_RING_OUTER = 0.99f;
    public static final float PALETTE_WHEEL_RING_INNER = 0.82f;
    public static final float PALETTE_WHEEL_TRIANGLE_RADIUS = 0.78f;
    public static final float PALETTE_WHEEL_EDGE_SOFTNESS = 1f;
    public static final int PALETTE_WHEEL_CORNER_COUNT = 3;
    public static final int PALETTE_WHEEL_CORNER_HUE = 0;
    public static final int PALETTE_WHEEL_CORNER_WHITE = 1;
    public static final int PALETTE_WHEEL_CORNER_BLACK = 2;
    public static final float PALETTE_WHEEL_TRIANGLE_HEIGHT_SHARE = 1.5f;
    public static final float PALETTE_WHEEL_MARKER_RADIUS = 6f;
    public static final float PALETTE_WHEEL_MARKER_WIDTH = 1.5f;
    public static final float PALETTE_WHEEL_MARKER_DARK_ABOVE = 0.6f;
    public static final float PALETTE_WHEEL_MARKER_DARK_SATURATION = 0.5f;
    public static final int PALETTE_PART_NONE = 0;
    public static final int PALETTE_PART_RING = 1;
    public static final int PALETTE_PART_TRIANGLE = 2;
    public static final float PALETTE_WHEEL_WHITE_TURN = 1f / 3f;
    public static final float PALETTE_WHEEL_BLACK_TURN = 2f / 3f;
}
