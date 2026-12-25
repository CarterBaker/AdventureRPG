package editor.bootstrap.layoutplannerpipeline.layoutplannermanager;

import application.bootstrap.menupipeline.element.ElementInstance;
import application.bootstrap.menupipeline.menu.MenuInstance;
import application.bootstrap.menupipeline.menumanager.MenuManager;
import application.bootstrap.renderpipeline.RenderSetting;
import application.bootstrap.renderpipeline.fbomanager.FBOManager;
import application.kernel.windowpipeline.window.WindowInstance;
import editor.bootstrap.layoutplannerpipeline.LayoutPlannerSetting;
import editor.bootstrap.worldeditorpipeline.worldeditormanager.WorldEditorManager;
import engine.root.EngineSetting;
import engine.root.SystemPackage;

public class LayoutPlannerMenuSystem extends SystemPackage {

    /*
     * Opens the Layout Planner's menu over the viewport: the status line
     * names the layout designed, the variant planned, how many buildings
     * and roads the plan lays, then the last message, or why nothing is
     * shown, rewritten only when the design or its plan moves. The axis gizmo
     * is every viewport's own (ViewGizmoSystem).
     */

    // Internal
    private MenuManager menuManager;
    private FBOManager fboManager;
    private WorldEditorManager worldEditorManager;
    private LayoutPlannerManager layoutPlannerManager;
    private LayoutPlannerViewSystem layoutPlannerViewSystem;

    // Menus
    private MenuInstance menuInstance;

    // Status
    private int shownRevision;
    private int shownPlanRevision;

    // Internal \\

    @Override
    protected void create() {

        // Status
        this.shownRevision = EngineSetting.INDEX_NOT_FOUND;
        this.shownPlanRevision = EngineSetting.INDEX_NOT_FOUND;
    }

    @Override
    protected void get() {

        this.menuManager = get(MenuManager.class);
        this.fboManager = get(FBOManager.class);
        this.worldEditorManager = get(WorldEditorManager.class);
        this.layoutPlannerManager = get(LayoutPlannerManager.class);
        this.layoutPlannerViewSystem = get(LayoutPlannerViewSystem.class);
    }

    @Override
    protected void awake() {

        WindowInstance windowInstance = context.getWindow();

        menuManager.setMenuTargetFbo(windowInstance, fboManager.cloneFbo(RenderSetting.FBO_UI, windowInstance));
        this.menuInstance = menuManager.openMenu(LayoutPlannerSetting.MENU_VIEWER, windowInstance);
    }

    // Update \\

    @Override
    protected void update() {

        int revision = layoutPlannerManager.getRevision();
        int planRevision = layoutPlannerViewSystem.getRevision();

        if (revision == shownRevision && planRevision == shownPlanRevision)
            return;

        this.shownRevision = revision;
        this.shownPlanRevision = planRevision;

        ElementInstance elementInstance = menuInstance.getEntryPoint(LayoutPlannerSetting.ENTRY_STATUS);

        if (elementInstance != null)
            elementInstance.setFontText(LayoutPlannerSetting.STATUS_PREFIX + describe());
    }

    private String describe() {

        String layoutName = layoutPlannerManager.getLayoutName();

        if (layoutName == null)
            return LayoutPlannerSetting.STATUS_NONE;

        if (worldEditorManager.getOpenWorldHandle() == null)
            return LayoutPlannerSetting.STATUS_NO_WORLD;

        String message = layoutPlannerManager.getStatusMessage();

        return layoutName + LayoutPlannerSetting.STATUS_SEPARATOR
                + LayoutPlannerSetting.STATUS_VARIANT + layoutPlannerManager.getLayout()
                + LayoutPlannerSetting.STATUS_SEPARATOR
                + layoutPlannerViewSystem.getLotCount() + LayoutPlannerSetting.STATUS_BUILDINGS
                + LayoutPlannerSetting.STATUS_SEPARATOR
                + layoutPlannerViewSystem.getRoadCount() + LayoutPlannerSetting.STATUS_ROADS
                + (message.isEmpty() ? "" : LayoutPlannerSetting.STATUS_SEPARATOR + message);
    }
}
