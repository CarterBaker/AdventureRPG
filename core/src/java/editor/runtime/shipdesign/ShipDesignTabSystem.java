package editor.runtime.shipdesign;

import application.bootstrap.craftingpipeline.drafting.DraftStorage;
import application.bootstrap.menupipeline.menumanager.MenuManager;
import application.bootstrap.renderpipeline.RenderSetting;
import application.bootstrap.renderpipeline.fbomanager.FBOManager;
import application.bootstrap.shipwrightpipeline.shipdesignmanager.ShipDesignDialogSystem;
import application.bootstrap.shipwrightpipeline.shipdesignmanager.ShipDesignManager;
import application.bootstrap.shipwrightpipeline.shipdesignmanager.ShipDesignSystem;
import application.kernel.windowpipeline.window.WindowInstance;
import editor.bootstrap.filemenupipeline.util.WorkspaceUtility;
import editor.bootstrap.tabpipeline.tabmanager.TabManager;
import editor.runtime.EditorSetting;
import engine.root.SystemPackage;

public class ShipDesignTabSystem extends SystemPackage {

    /*
     * Sets the editor's easel up in its tab: the tab's menus are drawn into a
     * target of their own, the game's own designs keep their layers in the
     * workspace's Designs folder, and the easel opens at once painting the
     * game's own designs. Closing the tab over unsaved work asks first
     * through the easel's dialog, and closing the easel closes the tab.
     */

    // Internal
    private MenuManager menuManager;
    private FBOManager fboManager;
    private ShipDesignManager shipDesignManager;
    private ShipDesignSystem shipDesignSystem;
    private ShipDesignDialogSystem shipDesignDialogSystem;
    private TabManager tabManager;

    // Base \\

    @Override
    protected void get() {
        this.menuManager = get(MenuManager.class);
        this.fboManager = get(FBOManager.class);
        this.shipDesignManager = get(ShipDesignManager.class);
        this.shipDesignSystem = get(ShipDesignSystem.class);
        this.shipDesignDialogSystem = get(ShipDesignDialogSystem.class);
        this.tabManager = get(TabManager.class);
    }

    @Override
    protected void awake() {

        WindowInstance window = context.getWindow();

        menuManager.setMenuTargetFbo(window, fboManager.cloneFbo(RenderSetting.FBO_UI, window));
        shipDesignManager.setAssetLayerRoot(
                WorkspaceUtility.resolveFolder(internal.path, EditorSetting.SHIP_DESIGN_USER_DIRECTORY));
        shipDesignDialogSystem.setCloseAction(() -> tabManager.closeTabOf(window));
        tabManager.setCloseGuard(window, shipDesignDialogSystem::allowClose);
        shipDesignSystem.open(DraftStorage.ASSETS);
    }
}
