package editor.bootstrap.infopipeline.infomanager;

import application.bootstrap.menupipeline.hierarchy.HierarchyInstance;
import application.bootstrap.menupipeline.hierarchymanager.HierarchyManager;
import application.bootstrap.menupipeline.menumanager.MenuManager;
import application.bootstrap.renderpipeline.RenderSetting;
import application.bootstrap.renderpipeline.fbomanager.FBOManager;
import application.kernel.windowpipeline.window.WindowInstance;
import engine.root.SystemPackage;

public class HierarchyPanelSystem extends SystemPackage {

    /*
     * Binds this window to a UI render target and hosts a hierarchy panel for
     * the context's lifetime.
     */

    // Internal
    private MenuManager menuManager;
    private FBOManager fboManager;
    private HierarchyManager hierarchyManager;

    // Panel
    private HierarchyInstance hierarchyInstance;

    // Internal \\

    @Override
    protected void get() {

        this.menuManager = get(MenuManager.class);
        this.fboManager = get(FBOManager.class);
        this.hierarchyManager = get(HierarchyManager.class);
    }

    @Override
    protected void awake() {

        WindowInstance windowInstance = context.getWindow();

        menuManager.setMenuTargetFbo(windowInstance, fboManager.cloneFbo(RenderSetting.FBO_UI, windowInstance));
        this.hierarchyInstance = hierarchyManager.openHierarchy(windowInstance);
    }

    @Override
    protected void dispose() {
        hierarchyManager.closeHierarchy(hierarchyInstance);
    }
}
