package editor.bootstrap.constructeditorpipeline.constructeditormanager;

import application.bootstrap.menupipeline.element.ElementInstance;
import application.bootstrap.menupipeline.menu.MenuInstance;
import application.bootstrap.menupipeline.menumanager.MenuManager;
import application.bootstrap.renderpipeline.RenderSetting;
import application.bootstrap.renderpipeline.fbomanager.FBOManager;
import application.kernel.windowpipeline.window.WindowInstance;
import editor.bootstrap.constructeditorpipeline.ConstructEditorSetting;
import engine.root.EngineSetting;
import engine.root.SystemPackage;

public class ConstructEditorMenuSystem extends SystemPackage {

    /*
     * Opens the Construct Editor's menu over the viewport: the status line
     * names the construct painted, how many blocks it lays, the layer and job
     * picked and the architecture it is shown built in, then the last message, or
     * why nothing is shown, rewritten only when the editor's revision moves.
     * The axis gizmo is every viewport's own (ViewGizmoSystem).
     */

    // Internal
    private MenuManager menuManager;
    private FBOManager fboManager;
    private ConstructEditorManager constructEditorManager;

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
        this.constructEditorManager = get(ConstructEditorManager.class);
    }

    @Override
    protected void awake() {

        WindowInstance windowInstance = context.getWindow();

        menuManager.setMenuTargetFbo(windowInstance, fboManager.cloneFbo(RenderSetting.FBO_UI, windowInstance));
        this.menuInstance = menuManager.openMenu(ConstructEditorSetting.MENU_VIEWER, windowInstance);
    }

    // Update \\

    @Override
    protected void update() {

        int revision = constructEditorManager.getRevision();

        if (revision == shownRevision)
            return;

        this.shownRevision = revision;

        ElementInstance elementInstance = menuInstance.getEntryPoint(ConstructEditorSetting.ENTRY_STATUS);

        if (elementInstance != null)
            elementInstance.setFontText(ConstructEditorSetting.STATUS_PREFIX + describe());
    }

    private String describe() {

        String constructName = constructEditorManager.getConstructName();

        if (constructName == null)
            return ConstructEditorSetting.STATUS_NONE;

        String architectureName = constructEditorManager.getArchitectureName();
        String message = constructEditorManager.getStatusMessage();

        return constructName + ConstructEditorSetting.STATUS_SEPARATOR
                + constructEditorManager.getCellCount() + ConstructEditorSetting.STATUS_BLOCKS
                + ConstructEditorSetting.STATUS_SEPARATOR + constructEditorManager.getLayerName()
                + ConstructEditorSetting.STATUS_LAYER_SEPARATOR + constructEditorManager.getLayer().label
                + ConstructEditorSetting.STATUS_SEPARATOR
                + (architectureName.isEmpty()
                        ? ConstructEditorSetting.STATUS_AS_AUTHORED
                        : ConstructEditorSetting.STATUS_BUILT_IN + architectureName)
                + (message.isEmpty() ? "" : ConstructEditorSetting.STATUS_SEPARATOR + message);
    }
}
