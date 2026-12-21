package editor.bootstrap.biomeplannerpipeline.biomeplannermanager;

import application.bootstrap.menupipeline.element.ElementInstance;
import application.bootstrap.menupipeline.menu.MenuInstance;
import application.bootstrap.menupipeline.menumanager.MenuManager;
import application.bootstrap.renderpipeline.RenderSetting;
import application.bootstrap.renderpipeline.fbomanager.FBOManager;
import application.kernel.windowpipeline.window.WindowInstance;
import editor.bootstrap.biomeplannerpipeline.BiomePlannerSetting;
import editor.bootstrap.biomeplannerpipeline.util.BiomeGridUtility;
import editor.bootstrap.worldeditorpipeline.worldeditormanager.WorldEditorManager;
import engine.root.EngineSetting;
import engine.root.SystemPackage;

public class BiomePlannerMenuSystem extends SystemPackage {

    /*
     * Opens the Biome Planner menu. Every grid cell shows the biome it stands
     * for in its color and by name, marked as the centre or as following it,
     * and the status line names the centre and the planner's last message.
     * Cells and status are rewritten only when the planner changes.
     */

    // Internal
    private MenuManager menuManager;
    private FBOManager fboManager;
    private WorldEditorManager worldEditorManager;
    private BiomePlannerManager biomePlannerManager;

    // Menus
    private MenuInstance menuInstance;

    // Status
    private int shownRevision;

    // Internal \\

    @Override
    protected void create() {
        this.shownRevision = EngineSetting.INDEX_NOT_FOUND;
    }

    @Override
    protected void get() {

        this.menuManager = get(MenuManager.class);
        this.fboManager = get(FBOManager.class);
        this.worldEditorManager = get(WorldEditorManager.class);
        this.biomePlannerManager = get(BiomePlannerManager.class);
    }

    @Override
    protected void awake() {

        WindowInstance windowInstance = context.getWindow();

        menuManager.setMenuTargetFbo(windowInstance, fboManager.cloneFbo(RenderSetting.FBO_UI, windowInstance));
        this.menuInstance = menuManager.openMenu(BiomePlannerSetting.MENU_PLANNER, windowInstance);
    }

    // Update \\

    @Override
    protected void update() {

        if (biomePlannerManager.getRevision() == shownRevision)
            return;

        this.shownRevision = biomePlannerManager.getRevision();
        refreshCells();
        refreshStatus();
    }

    // Cells \\

    private void refreshCells() {
        for (int cell = 0; cell < biomePlannerManager.getCellCount(); cell++)
            BiomeGridUtility.refreshCell(
                    menuInstance.getEntryPoint(BiomePlannerSetting.ENTRY_FIRST_CELL + cell), cell, describeCell(cell),
                    biomePlannerManager, worldEditorManager);
    }

    private String describeCell(int cell) {

        if (cell == biomePlannerManager.getCentreCell())
            return BiomePlannerSetting.CELL_CENTRE_SUFFIX;

        return biomePlannerManager.isCellPainted(cell) ? "" : BiomePlannerSetting.CELL_FOLLOWING_SUFFIX;
    }

    // Status \\

    private void refreshStatus() {

        ElementInstance elementInstance = menuInstance.getEntryPoint(BiomePlannerSetting.ENTRY_STATUS);

        if (elementInstance != null)
            elementInstance.setFontText(biomePlannerManager.getStatusText());
    }
}
