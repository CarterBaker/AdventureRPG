package application.bootstrap.menupipeline.menumanager;

import application.bootstrap.renderpipeline.RenderSetting;
import application.bootstrap.renderpipeline.fbomanager.FBOManager;
import engine.root.SystemPackage;

public class MenuSystem extends SystemPackage {

    /*
     * Binds the UI render target at runtime startup so menus composite into
     * the correct FBO regardless of window context. Opening the main menu is
     * MainMenuSystem's job, so contexts without one still render menus.
     */

    // Internal
    private MenuManager menuManager;
    private FBOManager fboManager;

    // Internal \\

    @Override
    protected void get() {

        // Internal
        this.menuManager = get(MenuManager.class);
        this.fboManager = get(FBOManager.class);
    }

    @Override
    protected void awake() {
        menuManager.setMenuTargetFbo(
                context.getWindow(), fboManager.cloneFbo(RenderSetting.FBO_UI, context.getWindow()));
    }
}
