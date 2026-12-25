package editor.bootstrap.settlementplannerpipeline;

public class SettlementPlannerSetting {

    /*
     * Every constant the settlement planner pipeline owns, the window it runs in included:
     * its manager and branches first, then its runtime context.
     */

    // Settlement Planner Manager
    public static final int SETTLEMENT_PLANNER_LAYOUT_DEFAULT = 1;
    public static final String SETTLEMENT_PLANNER_MESSAGE_UNBUILDABLE = "No architecture builds ";
    public static final String SETTLEMENT_PLANNER_MESSAGE_NO_ARCHITECTURE = "A construct has no architecture to choose";
    public static final String SETTLEMENT_PLANNER_MESSAGE_NO_LAYOUT = "Only a settlement has layouts";
    public static final String SETTLEMENT_PLANNER_MESSAGE_NO_TURN = "A settlement is not turned; choose another layout";
    public static final String SETTLEMENT_PLANNER_MESSAGE_RELEASED = "No longer editing a placement";
    public static final String SETTLEMENT_PLANNER_MESSAGE_UNKNOWN = "The planner has nothing named ";
    public static final String SETTLEMENT_PLANNER_MESSAGE_EDITING = "Editing ";
    public static final String SETTLEMENT_PLANNER_MESSAGE_NOTHING_EDITED =
            "Select a placement in the World Editor first";
    public static final String SETTLEMENT_PLANNER_MESSAGE_MOVED = "Moved";
    public static final String SETTLEMENT_PLANNER_MESSAGE_REMOVED = "Removed ";
    public static final String SETTLEMENT_PLANNER_MESSAGE_NOT_APPLIED = "Nothing buildable is chosen";
    public static final String SETTLEMENT_PLANNER_STATUS_SEPARATOR = "  |  ";
    public static final String SETTLEMENT_PLANNER_STATUS_NOTHING = "Nothing to design";
    public static final String SETTLEMENT_PLANNER_STATUS_TURNS = "Turns ";
    public static final String SETTLEMENT_PLANNER_STATUS_NO_ARCHITECTURE = "No architecture";
    public static final String SETTLEMENT_PLANNER_STATUS_CELL_LAYOUT = "Cell layout";
    public static final String SETTLEMENT_PLANNER_STATUS_LAYOUT = "Layout ";
    public static final String SETTLEMENT_PLANNER_STATUS_COLUMN_X = "  X ";
    public static final String SETTLEMENT_PLANNER_STATUS_Z = "  Z ";
    public static final String SETTLEMENT_PLANNER_STATUS_PLANNING = "Planning...";
    public static final String SETTLEMENT_PLANNER_STATUS_BUILDINGS = "Buildings ";
    public static final String SETTLEMENT_PLANNER_STATUS_ROADS = ", roads ";
    public static final String SETTLEMENT_PLANNER_STATUS_WALLED = ", walled";
    public static final String SETTLEMENT_PLANNER_ACTION_PREVIOUS = "settlement_previous";
    public static final String SETTLEMENT_PLANNER_ACTION_NEXT = "settlement_next";
    public static final String SETTLEMENT_PLANNER_ACTION_RANDOM_LAYOUT = "settlement_random_layout";
    public static final String SETTLEMENT_PLANNER_ACTION_TURN = "settlement_turn";
    public static final String SETTLEMENT_PLANNER_ACTION_EDIT_TYPE = "settlement_edit_type";
    public static final String SETTLEMENT_PLANNER_ACTION_DESELECT = "settlement_deselect";
    public static final String SETTLEMENT_PLANNER_ACTION_REMOVE = "settlement_remove";

    // Settlement Planner Row Branch
    public static final String SETTLEMENT_PLANNER_ROWS_TITLE = "Placement";
    public static final String SETTLEMENT_PLANNER_ROWS_TITLE_NEXT = "Next Placement";
    public static final String SETTLEMENT_PLANNER_KEY_ENTRY = "entry";
    public static final String SETTLEMENT_PLANNER_LABEL_ENTRY = "Kind";
    public static final String SETTLEMENT_PLANNER_KEY_ARCHITECTURE = "architecture";
    public static final String SETTLEMENT_PLANNER_LABEL_ARCHITECTURE = "Architecture";
    public static final String SETTLEMENT_PLANNER_KEY_LAYOUT = "layout";
    public static final String SETTLEMENT_PLANNER_LABEL_LAYOUT = "Layout";
    public static final String SETTLEMENT_PLANNER_KEY_TURN = "turn";
    public static final String SETTLEMENT_PLANNER_LABEL_TURN = "Quarter Turns";
    public static final String SETTLEMENT_PLANNER_KEY_X = "x";
    public static final String SETTLEMENT_PLANNER_LABEL_X = "X (m)";
    public static final String SETTLEMENT_PLANNER_KEY_Z = "z";
    public static final String SETTLEMENT_PLANNER_LABEL_Z = "Z (m)";
    public static final String SETTLEMENT_PLANNER_KEY_PLAN = "plan";

    // Settlement Catalogue Branch
    public static final String SETTLEMENT_PLANNER_ARCHITECTURE_BIOME = "Biome's choice";

    // Settlement Live Branch
    public static final String SETTLEMENT_PLANNER_MESSAGE_TYPE_REFUSED = "Settlement not applied: ";
    public static final String SETTLEMENT_PLANNER_MESSAGE_TYPE_LIVE = "Settlement live: ";

    // Menus
    public static final String MENU_TOOLBAR = "editor/SettlementPlanner/Toolbar";
    public static final String TEMPLATE_ENTRY_ROW = "editor/SettlementPlanner/settlement_planner_entry_row";
    public static final String TEMPLATE_ENTRY_ROW_SELECTED =
            "editor/SettlementPlanner/settlement_planner_entry_row_selected";
    public static final String TEMPLATE_ARCHITECTURE_ROW =
            "editor/SettlementPlanner/settlement_planner_architecture_row";
    public static final String TEMPLATE_ARCHITECTURE_ROW_SELECTED =
            "editor/SettlementPlanner/settlement_planner_architecture_row_selected";
    public static final String TEMPLATE_PLACED_ROW = "editor/SettlementPlanner/settlement_planner_placed_row";
    public static final String TEMPLATE_PLACED_ROW_SELECTED =
            "editor/SettlementPlanner/settlement_planner_placed_row_selected";
    public static final int ENTRY_STATUS = 0;
    public static final int ENTRY_ENTRIES = 1;
    public static final int ENTRY_ARCHITECTURES = 2;
    public static final int ENTRY_PLACED = 3;

    // Elements
    public static final String ELEMENT_ENTRY_LABEL = "settlement_planner_entry_label";
    public static final String ELEMENT_ENTRY_SWATCH = "settlement_planner_entry_swatch";
    public static final String ELEMENT_ARCHITECTURE_LABEL = "settlement_planner_architecture_label";
    public static final String ELEMENT_PLACED_LABEL = "settlement_planner_placed_label";
    public static final String ELEMENT_PLACED_SWATCH = "settlement_planner_placed_swatch";
}
