package editor.runtime.stylebuilder.menu;

import application.bootstrap.menupipeline.element.ElementInstance;
import application.bootstrap.menupipeline.menu.MenuInstance;
import application.bootstrap.menupipeline.menumanager.MenuManager;
import application.bootstrap.renderpipeline.RenderSetting;
import application.bootstrap.renderpipeline.fbomanager.FBOManager;
import application.bootstrap.shipwrightpipeline.ShipwrightSetting;
import application.kernel.windowpipeline.window.WindowInstance;
import editor.bootstrap.stylebuilderpipeline.StyleBuilderSetting;
import editor.bootstrap.stylebuilderpipeline.stylebuildermanager.StyleBuilderManager;
import engine.root.EngineSetting;
import engine.root.SystemPackage;

public class StyleBuilderMenuSystem extends SystemPackage {

    /*
     * Opens the Style Builder's menu over the viewport: the status line names
     * the style worked on, the slot picked with what paints it and how many
     * different materials the style paints, warned of past
     * SHIP_STYLE_MATERIAL_WARNING, then the last file action's message, or
     * why nothing is shown, rewritten only when the builder's revision moves.
     * The axis gizmo is every viewport's own (ViewGizmoSystem).
     */

    // Internal
    private MenuManager menuManager;
    private FBOManager fboManager;
    private StyleBuilderManager styleBuilderManager;

    // Menus
    private MenuInstance viewerMenu;

    // Status
    private int shownRevision;
    private StringBuilder text;

    // Base \\

    @Override
    protected void create() {

        // Status
        this.shownRevision = EngineSetting.INDEX_NOT_FOUND;
        this.text = new StringBuilder();
    }

    @Override
    protected void get() {
        this.menuManager = get(MenuManager.class);
        this.fboManager = get(FBOManager.class);
        this.styleBuilderManager = get(StyleBuilderManager.class);
    }

    @Override
    protected void awake() {

        WindowInstance window = context.getWindow();

        menuManager.setMenuTargetFbo(window, fboManager.cloneFbo(RenderSetting.FBO_UI, window));
        this.viewerMenu = menuManager.openMenu(StyleBuilderSetting.MENU_VIEWER, window);
    }

    // Update \\

    @Override
    protected void update() {

        int revision = styleBuilderManager.getRevision();

        if (revision == shownRevision)
            return;

        this.shownRevision = revision;

        ElementInstance label = viewerMenu.getEntryPoint(StyleBuilderSetting.ENTRY_STATUS);

        if (label != null)
            label.setFontText(describe());
    }

    // The style, the layer picked and the materials it paints, then the last message, or why no style is shown
    private String describe() {

        text.setLength(0);
        text.append(StyleBuilderSetting.STATUS_PREFIX);

        String styleName = styleBuilderManager.getStyleName();

        if (styleName == null)
            return text.append(StyleBuilderSetting.STATUS_NONE).toString();

        int materials = styleBuilderManager.countMaterials();
        String message = styleBuilderManager.getStatusMessage();

        text.append(styleName).append(StyleBuilderSetting.STATUS_SEPARATOR)
                .append(styleBuilderManager.describeLayer()).append(StyleBuilderSetting.STATUS_SEPARATOR)
                .append(materials).append(StyleBuilderSetting.STATUS_MATERIALS);

        if (materials > ShipwrightSetting.SHIP_STYLE_MATERIAL_WARNING)
            text.append(StyleBuilderSetting.STATUS_TOO_MANY);

        if (!message.isEmpty())
            text.append(StyleBuilderSetting.STATUS_SEPARATOR).append(message);

        return text.toString();
    }
}
