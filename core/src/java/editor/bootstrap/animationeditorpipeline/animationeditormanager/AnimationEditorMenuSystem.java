package editor.bootstrap.animationeditorpipeline.animationeditormanager;

import application.bootstrap.menupipeline.element.ElementInstance;
import application.bootstrap.menupipeline.menu.MenuInstance;
import application.bootstrap.menupipeline.menumanager.MenuManager;
import application.bootstrap.renderpipeline.RenderSetting;
import application.bootstrap.renderpipeline.fbomanager.FBOManager;
import application.kernel.windowpipeline.window.WindowInstance;
import editor.bootstrap.animationeditorpipeline.AnimationEditorSetting;
import engine.root.EngineSetting;
import engine.root.SystemPackage;

public class AnimationEditorMenuSystem extends SystemPackage {

    /*
     * Opens the Animation Editor toolbar and its status bar over the
     * viewport, and rewrites the status line when the editor's revision
     * moves. The editor's timeline is the Timeline docker window, and its
     * clip, bones and values the Properties tab.
     */

    // Internal
    private MenuManager menuManager;
    private FBOManager fboManager;
    private AnimationEditorManager animationEditorManager;

    // Menus
    private MenuInstance menuInstance;

    // Status
    private int shownRevision;

    // Internal \\

    @Override
    protected void create() {

        // Status
        this.shownRevision = EngineSetting.INDEX_NOT_FOUND;
    }

    @Override
    protected void get() {

        this.menuManager = get(MenuManager.class);
        this.fboManager = get(FBOManager.class);
        this.animationEditorManager = get(AnimationEditorManager.class);
    }

    @Override
    protected void awake() {

        WindowInstance windowInstance = context.getWindow();

        menuManager.setMenuTargetFbo(windowInstance, fboManager.cloneFbo(RenderSetting.FBO_UI, windowInstance));
        this.menuInstance = menuManager.openMenu(AnimationEditorSetting.MENU_TOOLBAR, windowInstance);
    }

    // Update \\

    @Override
    protected void update() {

        if (animationEditorManager.getRevision() == shownRevision)
            return;

        shownRevision = animationEditorManager.getRevision();

        ElementInstance elementInstance = menuInstance.getEntryPoint(AnimationEditorSetting.ENTRY_STATUS);

        if (elementInstance != null)
            elementInstance.setFontText(animationEditorManager.getStatusText());
    }
}
