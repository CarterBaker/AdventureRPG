package editor.bootstrap.animationtreeeditorpipeline.animationtreeeditormanager;

import application.bootstrap.menupipeline.element.ElementInstance;
import application.bootstrap.menupipeline.menu.MenuInstance;
import application.bootstrap.menupipeline.menumanager.MenuManager;
import application.bootstrap.renderpipeline.RenderSetting;
import application.bootstrap.renderpipeline.fbomanager.FBOManager;
import application.kernel.windowpipeline.window.WindowInstance;
import editor.bootstrap.animationtreeeditorpipeline.AnimationTreeEditorSetting;
import engine.root.EngineSetting;
import engine.root.SystemPackage;

public class AnimationTreeEditorMenuSystem extends SystemPackage {

    /*
     * Opens the Blend Preview's status bar over the viewport and rewrites the
     * status line when the editor's revision moves. The tree is built in the
     * Blend Tree's graph and its values set in the Properties tab, never in
     * panels of its own.
     */

    // Internal
    private MenuManager menuManager;
    private FBOManager fboManager;
    private AnimationTreeEditorManager animationTreeEditorManager;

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
        this.animationTreeEditorManager = get(AnimationTreeEditorManager.class);
    }

    @Override
    protected void awake() {

        WindowInstance windowInstance = context.getWindow();

        menuManager.setMenuTargetFbo(windowInstance, fboManager.cloneFbo(RenderSetting.FBO_UI, windowInstance));
        this.menuInstance = menuManager.openMenu(AnimationTreeEditorSetting.MENU_TOOLBAR, windowInstance);
    }

    // Update \\

    @Override
    protected void update() {

        if (animationTreeEditorManager.getRevision() == shownRevision)
            return;

        shownRevision = animationTreeEditorManager.getRevision();

        ElementInstance elementInstance = menuInstance.getEntryPoint(AnimationTreeEditorSetting.ENTRY_STATUS);

        if (elementInstance != null)
            elementInstance.setFontText(animationTreeEditorManager.getStatusText());
    }
}
