package editor.bootstrap.biomeplannerpipeline;

public class BiomePlannerSetting {

    /*
     * Every constant the biome planner pipeline owns, the window it runs in included:
     * its manager and branches first, then its runtime context.
     */

    // Biome Planner Manager
    public static final int BIOME_PLANNER_GRID_SIDE = 3;
    public static final String BIOME_PLANNER_MESSAGE_CENTRE = "The centre is always the selected biome";
    public static final String BIOME_PLANNER_MESSAGE_PAINTED = "Painted ";
    public static final String BIOME_PLANNER_MESSAGE_RESET = "Every cell follows the centre";
    public static final int BIOME_PLANNER_EMPTY_COLOR = 0x000000FF;
    public static final String BIOME_PLANNER_STATUS_CENTRE = "Centre: ";

    // Biome World Branch
    public static final int BIOME_PLANNER_CELL_PIXELS = 4;
    public static final String BIOME_PLANNER_WORLD_NAME = "EditorBiomePlanner";

    // Menus
    public static final String MENU_PLANNER = "editor/BiomePlanner/Planner";
    public static final int ENTRY_FIRST_CELL = 0;
    public static final int ENTRY_STATUS = 9;

    // Text
    public static final String CELL_CENTRE_SUFFIX = "  (centre)";
    public static final String CELL_FOLLOWING_SUFFIX = "  (follows)";
}
