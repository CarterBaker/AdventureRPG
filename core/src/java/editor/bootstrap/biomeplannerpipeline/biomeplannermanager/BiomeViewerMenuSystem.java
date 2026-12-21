package editor.bootstrap.biomeplannerpipeline.biomeplannermanager;

import application.bootstrap.menupipeline.element.ElementInstance;
import application.bootstrap.menupipeline.menu.MenuInstance;
import application.bootstrap.menupipeline.menumanager.MenuManager;
import editor.bootstrap.biomeplannerpipeline.BiomePlannerSetting;
import engine.root.EngineSetting;
import engine.root.SystemPackage;

public class BiomeViewerMenuSystem extends SystemPackage {

    /*
     * Opens the Biome Viewer's status line over the world, naming the biome
     * at the centre of the planner's grid and the planner's last message,
     * rewritten only when the planner changes.
     */

    // Internal
    private MenuManager menuManager;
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
        this.biomePlannerManager = get(BiomePlannerManager.class);
    }

    @Override
    protected void awake() {
        this.menuInstance = menuManager.openMenu(BiomePlannerSetting.BIOME_VIEWER_MENU_STATUS, context.getWindow());
    }

    // Update \\

    @Override
    protected void update() {

        if (biomePlannerManager.getRevision() == shownRevision)
            return;

        shownRevision = biomePlannerManager.getRevision();

        ElementInstance elementInstance = menuInstance.getEntryPoint(BiomePlannerSetting.BIOME_VIEWER_ENTRY_STATUS);

        if (elementInstance != null)
            elementInstance.setFontText(
            BiomePlannerSetting.BIOME_VIEWER_STATUS_PREFIX + biomePlannerManager.getStatusText());
    }
}
