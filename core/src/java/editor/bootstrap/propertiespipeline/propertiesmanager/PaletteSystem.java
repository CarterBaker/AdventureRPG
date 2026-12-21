package editor.bootstrap.propertiespipeline.propertiesmanager;

import application.bootstrap.menupipeline.element.DimensionValueStruct;
import application.bootstrap.menupipeline.element.DimensionVector2Struct;
import application.bootstrap.menupipeline.element.ElementInstance;
import application.bootstrap.menupipeline.menu.MenuInstance;
import application.bootstrap.menupipeline.menumanager.MenuManager;
import application.bootstrap.renderpipeline.RenderSetting;
import application.bootstrap.renderpipeline.fbomanager.FBOManager;
import application.kernel.windowpipeline.window.WindowInstance;
import editor.bootstrap.propertiespipeline.PropertiesSetting;
import editor.bootstrap.propertiespipeline.properties.PaletteProvider;
import editor.bootstrap.propertiespipeline.properties.PaletteView;
import editor.bootstrap.propertiespipeline.util.PaletteContent;
import editor.bootstrap.tabpipeline.TabSetting;
import editor.bootstrap.tabpipeline.activewindowmanager.ActiveWindowManager;
import engine.root.EngineSetting;
import engine.root.SystemPackage;

public class PaletteSystem extends SystemPackage {

    /*
     * Binds the Palette tab to a UI render target and opens its menu, then
     * hands it to the view of whatever the window worked in last that has a
     * palette offers — the colour wheel over the rows of a window that
     * paints, the list a tool picks from, the biomes it paints, or nothing to
     * pick from — the colour wheel when no such window has been worked in
     * yet. When the window or what it offers changes, the
     * outgoing view takes its parts away and the incoming one fills the tab
     * at once; otherwise a view fills it again only when what it shows moves,
     * and the title is written after each fill, naming the window shown in
     * parentheses. The rows stand below the wheel's area while a view shows
     * the wheel and fill the tab under its header otherwise.
     */

    // Internal
    private MenuManager menuManager;
    private FBOManager fboManager;
    private PropertiesManager propertiesManager;
    private ActiveWindowManager activeWindowManager;
    private ImagePaletteSystem imagePaletteSystem;
    private RowPaletteSystem rowPaletteSystem;
    private BiomePaletteSystem biomePaletteSystem;

    // Menus
    private MenuInstance menuInstance;

    // Views
    private PaletteView[] content2View;

    // Shown
    private PaletteProvider shownPaletteProvider;
    private PaletteContent shownContent;

    // Internal \\

    @Override
    protected void get() {

        this.menuManager = get(MenuManager.class);
        this.fboManager = get(FBOManager.class);
        this.propertiesManager = get(PropertiesManager.class);
        this.activeWindowManager = get(ActiveWindowManager.class);
        this.imagePaletteSystem = get(ImagePaletteSystem.class);
        this.rowPaletteSystem = get(RowPaletteSystem.class);
        this.biomePaletteSystem = get(BiomePaletteSystem.class);
    }

    @Override
    protected void awake() {

        WindowInstance windowInstance = context.getWindow();

        menuManager.setMenuTargetFbo(windowInstance, fboManager.cloneFbo(RenderSetting.FBO_UI, windowInstance));
        this.menuInstance = menuManager.openMenu(PropertiesSetting.PALETTE_MENU_PALETTE, windowInstance);

        // Views
        this.content2View = new PaletteView[PaletteContent.VALUES.length];
        content2View[PaletteContent.IMAGE.ordinal()] = imagePaletteSystem;
        content2View[PaletteContent.ROWS.ordinal()] = rowPaletteSystem;
        content2View[PaletteContent.BIOMES.ordinal()] = biomePaletteSystem;
        content2View[PaletteContent.NONE.ordinal()] = rowPaletteSystem;
    }

    // Update \\

    @Override
    protected void update() {

        PaletteProvider paletteProvider = propertiesManager.getPalette();
        PaletteContent content = paletteProvider != null ? paletteProvider.getPaletteContent() : PaletteContent.IMAGE;
        boolean switched = paletteProvider != shownPaletteProvider || content != shownContent;

        if (switched) {

            if (shownContent != null)
                content2View[shownContent.ordinal()].clear();

            this.shownPaletteProvider = paletteProvider;
            this.shownContent = content;
        }

        if (!content2View[content.ordinal()].refresh(paletteProvider, switched))
            return;

        ElementInstance elementInstance = menuInstance.getEntryPoint(PropertiesSetting.PALETTE_ENTRY_TITLE);

        if (elementInstance != null)
            elementInstance.setFontText(activeWindowManager.nameContext(
                    TabSetting.TAB_TITLE_PALETTE,
                    propertiesManager.getPaletteWindow()));
    }

    // Layout \\

    void placeRows(boolean belowWheel) {

        ElementInstance elementInstance = menuInstance.getEntryPoint(PropertiesSetting.PALETTE_ENTRY_ROWS);

        if (elementInstance == null)
            return;

        float top =
                PropertiesSetting.PALETTE_HEADER_PIXELS
                + (belowWheel ? PropertiesSetting.PALETTE_WHEEL_AREA_PIXELS : 0f);

        elementInstance.setSizeOverride(new DimensionVector2Struct(
                DimensionValueStruct.ofPercentWithOffset(
                EngineSetting.PERCENT_MAX, -PropertiesSetting.PALETTE_ROWS_INSET_PIXELS),
                DimensionValueStruct.ofPercentWithOffset(EngineSetting.PERCENT_MAX, -top)));
    }

    // Accessible \\

    public MenuInstance getMenu() {
        return menuInstance;
    }
}
