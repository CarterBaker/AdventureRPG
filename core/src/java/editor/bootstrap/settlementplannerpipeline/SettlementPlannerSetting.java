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
    public static final String SETTLEMENT_PLANNER_STATUS_NOTHING_EDITED =
            "Nothing selected: drag a catalogue row onto the World Editor, or select there";
    public static final String SETTLEMENT_PLANNER_STATUS_COLUMN_X = "  X ";
    public static final String SETTLEMENT_PLANNER_STATUS_Z = "  Z ";
    public static final String SETTLEMENT_PLANNER_STATUS_PLANNING = "Planning...";
    public static final String SETTLEMENT_PLANNER_STATUS_BUILDINGS = "Buildings ";
    public static final String SETTLEMENT_PLANNER_STATUS_ROADS = ", roads ";
    public static final String SETTLEMENT_PLANNER_STATUS_WALLED = ", walled";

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
    public static final int ENTRY_DESIGN = 3;
    public static final int ENTRY_PLACED = 4;
    public static final int ENTRY_EDITED = 5;

    // Elements
    public static final String ELEMENT_ENTRY_LABEL = "settlement_planner_entry_label";
    public static final String ELEMENT_ENTRY_SWATCH = "settlement_planner_entry_swatch";
    public static final String ELEMENT_ARCHITECTURE_LABEL = "settlement_planner_architecture_label";
    public static final String ELEMENT_PLACED_LABEL = "settlement_planner_placed_label";
    public static final String ELEMENT_PLACED_SWATCH = "settlement_planner_placed_swatch";
}
