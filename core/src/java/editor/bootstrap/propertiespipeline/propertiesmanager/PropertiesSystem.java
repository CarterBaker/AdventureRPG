package editor.bootstrap.propertiespipeline.propertiesmanager;

import application.bootstrap.menupipeline.element.ElementInstance;
import application.bootstrap.menupipeline.element.MenuColorStruct;
import application.bootstrap.menupipeline.element.ThemeColor;
import application.bootstrap.menupipeline.menu.MenuInstance;
import application.bootstrap.menupipeline.menumanager.MenuManager;
import application.bootstrap.renderpipeline.RenderSetting;
import application.bootstrap.renderpipeline.fbomanager.FBOManager;
import application.kernel.windowpipeline.window.WindowInstance;
import editor.bootstrap.infopipeline.infomanager.InfoManager;
import editor.bootstrap.propertiespipeline.PropertiesSetting;
import editor.bootstrap.propertiespipeline.properties.PropertiesProvider;
import editor.bootstrap.propertiespipeline.properties.PropertiesView;
import editor.bootstrap.propertiespipeline.util.PropertiesContent;
import editor.bootstrap.tabpipeline.activewindowmanager.ActiveWindowManager;
import engine.root.EngineSetting;
import engine.root.SystemPackage;

public class PropertiesSystem extends SystemPackage {

    /*
     * Binds the Properties tab to a UI render target and opens its menu, then
     * hands its rows to the view of whatever the window worked in last
     * shows — its rows or the content entry selected in the Hierarchy — the
     * Info entry when no window has been
     * worked in yet. When the window or what it shows changes, the outgoing view takes
     * its rows away and the incoming one fills them at once; otherwise a view
     * fills them again only when what it shows moves, and the title is
     * written after each fill, naming the window shown in parentheses. The toolbar and status line always work on the
     * entry selected in the Hierarchy, the status drawn in the danger color
     * while it reports a problem.
     */

    // Internal
    private MenuManager menuManager;
    private FBOManager fboManager;
    private InfoManager infoManager;
    private PropertiesManager propertiesManager;
    private ActiveWindowManager activeWindowManager;
    private RowPropertiesSystem rowPropertiesSystem;
    private InfoPropertiesSystem infoPropertiesSystem;

    // Menus
    private MenuInstance menuInstance;

    // Colors
    private MenuColorStruct menuColorStruct;

    // Views
    private PropertiesView[] content2View;

    // Shown
    private PropertiesProvider shownPropertiesProvider;
    private PropertiesContent shownContent;
    private int shownStatusRevision;

    // Internal \\

    @Override
    protected void create() {

        // Colors
        this.menuColorStruct = new MenuColorStruct(ThemeColor.DANGER, EngineSetting.COLOR_CHANNEL_MAX);

        // Shown
        this.shownStatusRevision = EngineSetting.INDEX_NOT_FOUND;
    }

    @Override
    protected void get() {

        this.menuManager = get(MenuManager.class);
        this.fboManager = get(FBOManager.class);
        this.infoManager = get(InfoManager.class);
        this.propertiesManager = get(PropertiesManager.class);
        this.activeWindowManager = get(ActiveWindowManager.class);
        this.rowPropertiesSystem = get(RowPropertiesSystem.class);
        this.infoPropertiesSystem = get(InfoPropertiesSystem.class);
    }

    @Override
    protected void awake() {

        WindowInstance windowInstance = context.getWindow();

        menuManager.setMenuTargetFbo(windowInstance, fboManager.cloneFbo(RenderSetting.FBO_UI, windowInstance));
        this.menuInstance = menuManager.openMenu(PropertiesSetting.MENU_PROPERTIES, windowInstance);

        // Views
        this.content2View = new PropertiesView[PropertiesContent.VALUES.length];
        content2View[PropertiesContent.ROWS.ordinal()] = rowPropertiesSystem;
        content2View[PropertiesContent.INFO.ordinal()] = infoPropertiesSystem;
    }

    // Update \\

    @Override
    protected void update() {

        PropertiesProvider propertiesProvider = propertiesManager.getProvider();
        PropertiesContent content =
                propertiesProvider != null ? propertiesProvider.getPropertiesContent() : PropertiesContent.INFO;
        boolean switched = propertiesProvider != shownPropertiesProvider || content != shownContent;

        if (switched) {

            if (shownContent != null)
                content2View[shownContent.ordinal()].clear();

            this.shownPropertiesProvider = propertiesProvider;
            this.shownContent = content;
        }

        PropertiesView view = content2View[content.ordinal()];

        if (view.refresh(propertiesProvider, switched))
            setEntryText(PropertiesSetting.ENTRY_TITLE, activeWindowManager.nameContext(
                    view.getTitle(propertiesProvider),
                    propertiesManager.getProviderWindow()));

        refreshStatus();
    }

    private void refreshStatus() {

        if (infoManager.getRevision() == shownStatusRevision)
            return;

        this.shownStatusRevision = infoManager.getRevision();

        ElementInstance elementInstance = menuInstance.getEntryPoint(PropertiesSetting.ENTRY_STATUS);

        if (elementInstance == null)
            return;

        elementInstance.setFontText(infoManager.getStatusText());
        elementInstance.setColorOverride(infoManager.hasStatusProblem() ? menuColorStruct : null);
    }

    private void setEntryText(int entryPoint, String text) {

        ElementInstance elementInstance = menuInstance.getEntryPoint(entryPoint);

        if (elementInstance != null)
            elementInstance.setFontText(text);
    }

    // Accessible \\

    public MenuInstance getMenu() {
        return menuInstance;
    }
}
