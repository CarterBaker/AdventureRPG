package editor.bootstrap.shipviewerpipeline.shipviewermanager;

import application.bootstrap.craftingpipeline.drafting.DraftStorage;
import application.bootstrap.menupipeline.menumanager.MenuManager;
import application.bootstrap.renderpipeline.RenderSetting;
import application.bootstrap.renderpipeline.fbomanager.FBOManager;
import application.bootstrap.shipwrightpipeline.shipdesignmanager.ShipDesignDialogSystem;
import application.bootstrap.shipwrightpipeline.shipdesignmanager.ShipDesignManager;
import application.bootstrap.shipwrightpipeline.shipdesignmanager.ShipDesignSystem;
import application.kernel.windowpipeline.window.WindowInstance;
import editor.bootstrap.filemenupipeline.util.WorkspaceUtility;
import editor.bootstrap.shipviewerpipeline.ShipViewerSetting;
import editor.bootstrap.tabpipeline.tabmanager.TabManager;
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

    // Internal \\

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

        WindowInstance windowInstance = context.getWindow();

        menuManager.setMenuTargetFbo(windowInstance, fboManager.cloneFbo(RenderSetting.FBO_UI, windowInstance));
        shipDesignManager.setAssetLayerRoot(
                WorkspaceUtility.resolveFolder(internal.path, ShipViewerSetting.SHIP_DESIGN_USER_DIRECTORY));
        shipDesignDialogSystem.setCloseAction(() -> tabManager.closeTabOf(windowInstance));
        tabManager.setCloseGuard(windowInstance, shipDesignDialogSystem::allowClose);
        shipDesignSystem.open(DraftStorage.ASSETS);
    }
}
