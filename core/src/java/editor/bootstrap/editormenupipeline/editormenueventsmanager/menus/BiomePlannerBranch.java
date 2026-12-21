package editor.bootstrap.editormenupipeline.editormenueventsmanager.menus;

import application.kernel.windowpipeline.window.WindowInstance;
import editor.bootstrap.biomeplannerpipeline.biomeplannermanager.BiomePlannerManager;
import editor.bootstrap.tabpipeline.tabmanager.TabManager;
import engine.root.BranchPackage;

public class BiomePlannerBranch extends BranchPackage {

    /*
     * Menu event handlers for the Biome Planner, whose File menu actions the
     * Biome Viewer shares. Cells carry their index in the grid. New,
     * Duplicate and Delete first open the chosen biome in the Hierarchy, so
     * the Info Panel's own actions make, copy or delete the biome through the
     * Info dialog; Open Viewer opens a Biome Viewer beside the planner.
     */

    // Internal
    private BiomePlannerManager biomePlannerManager;
    private InfoPanelBranch infoPanelBranch;
    private TabManager tabManager;

    // Internal \\

    @Override
    protected void get() {

        this.biomePlannerManager = get(BiomePlannerManager.class);
        this.infoPanelBranch = get(InfoPanelBranch.class);
        this.tabManager = get(TabManager.class);
    }

    // Grid \\

    public void paintCell(String cell) {
        biomePlannerManager.paintCell(Integer.parseInt(cell));
    }

    public void resetGrid() {
        biomePlannerManager.resetGrid();
    }

    // Biomes \\

    public void newBiome(WindowInstance windowInstance) {
        if (biomePlannerManager.focusCentre())
            infoPanelBranch.newEntry(windowInstance);
    }

    public void duplicateBiome(WindowInstance windowInstance) {
        if (biomePlannerManager.focusCentre())
            infoPanelBranch.copySelection(windowInstance);
    }

    public void deleteBiome(WindowInstance windowInstance) {
        if (biomePlannerManager.focusCentre())
            infoPanelBranch.deleteSelection(windowInstance);
    }

    // Viewer \\

    public void openViewer(WindowInstance windowInstance) {
        tabManager.openBiomeViewer(windowInstance.getGLWindow());
    }
}
