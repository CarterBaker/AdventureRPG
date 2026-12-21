package editor.bootstrap.biomeplannerpipeline;

import editor.bootstrap.filemenupipeline.filemenu.FileMenuTableStruct;
import editor.bootstrap.filemenupipeline.util.FileMenuAction;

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

    // Biome Planner Context
    public static final FileMenuTableStruct FILE_MENU_BIOME_PLANNER = new FileMenuTableStruct(
            "editor.bootstrap.editormenupipeline.editormenueventsmanager.menus.BiomePlannerBranch")
            .with(FileMenuAction.NEW, "newBiome")
            .with(FileMenuAction.DUPLICATE, "duplicateBiome")
            .with(FileMenuAction.DELETE, "deleteBiome");

    // Biome Grid Utility
    public static final String BIOME_GRID_ELEMENT_CELL_SWATCH = "biome_planner_cell_swatch";
    public static final String BIOME_GRID_ELEMENT_CELL_LABEL = "biome_planner_cell_label";

    // Biome Viewer Menu System
    public static final String BIOME_VIEWER_MENU_STATUS = "editor/BiomeViewer/Status";
    public static final int BIOME_VIEWER_ENTRY_STATUS = 0;
    public static final String BIOME_VIEWER_STATUS_PREFIX = "Biome Viewer  |  ";

    // Biome Viewer Pause System
    public static final String BIOME_VIEWER_MENU_PAUSED = "editor/BiomeViewer/Paused";

    // Biome Viewer Minimap System
    public static final String BIOME_VIEWER_MENU_MINIMAP = "editor/BiomeViewer/Minimap";
    public static final String BIOME_VIEWER_TEMPLATE_MINIMAP_COLUMN = "editor/BiomeViewer/biome_viewer_minimap_column";
    public static final String BIOME_VIEWER_TEMPLATE_MINIMAP_ROW = "editor/BiomeViewer/biome_viewer_minimap_row";
    public static final int BIOME_VIEWER_ENTRY_MINIMAP_NET = 0;
    public static final int BIOME_VIEWER_ENTRY_MINIMAP_CARRIER = 1;
    public static final String BIOME_VIEWER_ELEMENT_MINIMAP_DOT = "biome_viewer_minimap_dot";
    public static final int BIOME_VIEWER_MINIMAP_STEPS = 96;
    public static final float BIOME_VIEWER_MINIMAP_PERCENT = 100f;
}
