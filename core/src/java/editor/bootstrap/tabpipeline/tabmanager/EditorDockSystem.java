package editor.bootstrap.tabpipeline.tabmanager;

import application.bootstrap.menupipeline.canvas.CanvasInstance;
import application.bootstrap.menupipeline.menu.MenuInstance;
import application.bootstrap.menupipeline.menumanager.MenuManager;
import application.bootstrap.renderpipeline.RenderSetting;
import application.bootstrap.renderpipeline.fbomanager.FBOManager;
import application.kernel.windowpipeline.window.WindowInstance;
import engine.root.SystemPackage;

public class EditorDockSystem extends SystemPackage {

    /*
     * Owns the base menu of the editor OS window its context is paired with —
     * background and dock canvas — and publishes the measured dock canvas to
     * TabManager every frame. Every editor window runs this same system; the
     * context picks the base menu through openBaseMenu(), so the main window's
     * dock leaves room for its toolbar and a secondary window's dock fills the
     * whole window.
     */

    // Internal
    private MenuManager menuManager;
    private FBOManager fboManager;
    private TabManager tabManager;

    // Menus
    private MenuInstance menuInstance;

    // Internal \\

    @Override
    protected void get() {

        this.menuManager = get(MenuManager.class);
        this.fboManager = get(FBOManager.class);
        this.tabManager = get(TabManager.class);
    }

    // Management \\

    public void openBaseMenu(String menuName) {

        WindowInstance windowInstance = context.getWindow();

        menuManager.setMenuTargetFbo(windowInstance, fboManager.cloneFbo(RenderSetting.FBO_UI, windowInstance));
        this.menuInstance = menuManager.openMenu(menuName, windowInstance);
    }

    // Update \\

    @Override
    protected void update() {

        CanvasInstance canvasInstance = menuInstance.getCanvas();

        if (canvasInstance == null)
            return;

        tabManager.setDockRect(
                context.getWindow(), canvasInstance.getX(), canvasInstance.getY(), canvasInstance.getW(),
                canvasInstance.getH());
    }

    // Accessible \\

    public MenuInstance getBaseMenu() {
        return menuInstance;
    }

    public float getDockTop() {

        CanvasInstance canvasInstance = menuInstance.getCanvas();

        return canvasInstance != null ? canvasInstance.getY() + canvasInstance.getH() : 0f;
    }
}
