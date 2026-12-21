package editor.bootstrap.tabpipeline.tab;

import application.bootstrap.menupipeline.MenuSetting;
import application.bootstrap.menupipeline.element.DimensionValueStruct;
import application.bootstrap.menupipeline.element.DimensionVector2Struct;
import application.bootstrap.menupipeline.element.ElementInstance;
import application.bootstrap.menupipeline.element.MenuColorStruct;
import application.bootstrap.menupipeline.element.ThemeColor;
import application.bootstrap.menupipeline.menu.MenuInstance;
import application.bootstrap.menupipeline.menumanager.MenuManager;
import application.bootstrap.menupipeline.util.StripLayoutUtility;
import application.bootstrap.renderpipeline.RenderSetting;
import application.bootstrap.renderpipeline.fbomanager.FBOManager;
import application.kernel.inputpipeline.inputmanager.InputManager;
import application.kernel.windowpipeline.window.WindowInstance;
import application.kernel.windowpipeline.windowmanager.WindowManager;
import editor.bootstrap.tabpipeline.TabSetting;
import editor.bootstrap.tabpipeline.activewindowmanager.ActiveWindowManager;
import editor.bootstrap.tabpipeline.docklayoutsystem.DockLayoutSystem;
import editor.bootstrap.tabpipeline.docknode.DockNodeStruct;
import editor.bootstrap.tabpipeline.tabmanager.TabManager;
import engine.root.ContextPackage;
import engine.root.EngineSetting;
import it.unimi.dsi.fastutil.floats.FloatArrayList;
import it.unimi.dsi.fastutil.ints.IntArrayList;
import it.unimi.dsi.fastutil.objects.ObjectArrayList;

public class TabContext extends ContextPackage {

    /*
     * One editor tab: a chrome window with its menu, plus the content context
     * living in its canvas. Placement, content sync, reparenting, z-ordering
     * and the tab strip all go through here. The tab a stack shows is placed
     * on its leaf with a strip listing the whole stack, rebuilt only when the
     * stack changes or its width breaks the rows elsewhere; each entry is as
     * wide as its whole title, the widest shrinking first as the tab narrows,
     * then the entries wrap onto more rows (StripLayoutUtility), the header
     * growing to hold them and the canvas shrinking beneath it, so every
     * entry stays readable. Every other
     * tab in the stack is withdrawn with its content.
     * The chrome's header is tinted and its border drawn in the active
     * window's color while its content is the active window, and its header
     * tinted more faintly in the hovered window's while the pointer is over
     * it, set only when that changes. dispose() is the single teardown path
     * however the tab closes.
     */

    // Internal
    private MenuManager menuManager;
    private FBOManager fboManager;
    private WindowManager windowManager;
    private InputManager inputManager;
    private DockLayoutSystem dockLayoutSystem;
    private TabManager tabManager;
    private ActiveWindowManager activeWindowManager;

    // Chrome
    private MenuInstance chromeMenuInstance;
    private ElementInstance headerElementInstance;
    private ElementInstance outlineElementInstance;
    private ElementInstance canvasElementInstance;

    // Highlight
    private MenuColorStruct activeHeaderMenuColorStruct;
    private MenuColorStruct hoverHeaderMenuColorStruct;
    private MenuColorStruct activeOutlineMenuColorStruct;
    private MenuColorStruct shownHeaderMenuColorStruct;
    private MenuColorStruct shownOutlineMenuColorStruct;

    // Content
    private ContextPackage contentContext;

    // Identity
    private TabHandle ownerTabHandle;

    // Strip
    private ObjectArrayList<TabHandle> stripTabs;
    private ObjectArrayList<TabHandle> loneStrip;
    private ObjectArrayList<ElementInstance> stripEntries;
    private FloatArrayList stripWidths;
    private FloatArrayList stripNarrowest;
    private IntArrayList shownRowEnds;
    private MenuColorStruct activeStripMenuColorStruct;
    private MenuColorStruct activeStripAccentMenuColorStruct;
    private float shownStripWidth;
    private int shownRowCount;

    // Internal \\

    @Override
    protected void create() {

        // Strip
        this.stripTabs = new ObjectArrayList<>();
        this.loneStrip = new ObjectArrayList<>(1);
        this.stripEntries = new ObjectArrayList<>();
        this.stripWidths = new FloatArrayList();
        this.stripNarrowest = new FloatArrayList();
        this.shownRowEnds = new IntArrayList();
        this.shownStripWidth = EngineSetting.INDEX_NOT_FOUND;
        this.shownRowCount = EngineSetting.INDEX_NOT_FOUND;
        this.activeStripMenuColorStruct = new MenuColorStruct(ThemeColor.ACCENT, TabSetting.TAB_STRIP_ACTIVE_ALPHA);
        this.activeStripAccentMenuColorStruct =
                new MenuColorStruct(ThemeColor.ACCENT, MenuSetting.MENU_THEME_ALPHA_DEFAULT);

        // Highlight
        this.activeHeaderMenuColorStruct =
                new MenuColorStruct(ThemeColor.WINDOW_ACTIVE, TabSetting.TAB_HEADER_ACTIVE_ALPHA);
        this.hoverHeaderMenuColorStruct =
                new MenuColorStruct(ThemeColor.WINDOW_HOVER, TabSetting.TAB_HEADER_HOVER_ALPHA);
        this.activeOutlineMenuColorStruct =
                new MenuColorStruct(ThemeColor.WINDOW_ACTIVE, MenuSetting.MENU_THEME_ALPHA_DEFAULT);
    }

    @Override
    protected void get() {

        menuManager = get(MenuManager.class);
        fboManager = get(FBOManager.class);
        windowManager = get(WindowManager.class);
        inputManager = get(InputManager.class);
        dockLayoutSystem = get(DockLayoutSystem.class);
        tabManager = get(TabManager.class);
        activeWindowManager = get(ActiveWindowManager.class);
    }

    @Override
    protected void awake() {

        menuManager.setMenuTargetFbo(getWindow(), fboManager.cloneFbo(RenderSetting.FBO_UI, getWindow()));
        chromeMenuInstance = menuManager.openMenu(TabSetting.MENU_TAB_SHELL, getWindow());
        headerElementInstance = findChromeElement(TabSetting.ELEMENT_TAB_TOOLBAR);
        outlineElementInstance = findChromeElement(TabSetting.ELEMENT_TAB_OUTLINE);
        canvasElementInstance = findChromeElement(TabSetting.ELEMENT_TAB_CANVAS);
    }

    @Override
    protected void update() {

        float stripWidth = resolveStripWidth();

        if (stripWidth != shownStripWidth)
            fitStrip(stripWidth);

        if (contentContext == null)
            return;

        WindowInstance contentWindowInstance = contentContext.getWindow();
        WindowInstance hoveredWindowInstance = windowManager.getHoveredWindow();
        boolean active = activeWindowManager.isActive(contentWindowInstance);
        boolean hover =
                hoveredWindowInstance != null
                && tabManager.resolveContentWindow(hoveredWindowInstance) == contentWindowInstance;

        showHighlight(
                active ? activeHeaderMenuColorStruct : hover ? hoverHeaderMenuColorStruct : null,
                active ? activeOutlineMenuColorStruct : null);
    }

    @Override
    protected void dispose() {

        WindowInstance osWindowInstance = getWindow().getGLWindow();

        dockLayoutSystem.removeTab(osWindowInstance, ownerTabHandle);

        if (contentContext != null) {
            contentContext.getWindow().getMenuListHandle().setLockReleaseListener(null);
            contentContext.getWindow().dispose();
        }

        tabManager.deregisterTab(ownerTabHandle);
    }

    // Management \\

    public void linkContent(ContextPackage contentContext) {

        this.contentContext = contentContext;

        contentContext.getWindow().getMenuListHandle().setLockReleaseListener(
                () -> inputManager.onInputLockReleased(contentContext.getWindow()));
    }

    public void setOwnerHandle(TabHandle tabHandle) {

        this.ownerTabHandle = tabHandle;
        loneStrip.add(tabHandle);
        showStrip(loneStrip);
    }

    public void bringToFront() {

        if (contentContext == null)
            throwException("bringToFront() called before linkContent() — chrome and content must be paired first.");

        windowManager.bringToFront(getWindow());
        windowManager.bringToFront(contentContext.getWindow());
    }

    public void dockIn(DockNodeStruct leafDockNodeStruct) {

        if (leafDockNodeStruct.getActiveTab() != ownerTabHandle) {
            withdraw();
            return;
        }

        placeAt(leafDockNodeStruct.getX(), leafDockNodeStruct.getY(), leafDockNodeStruct.getW(),
                leafDockNodeStruct.getH());
        showStrip(leafDockNodeStruct.getTabs());
    }

    public void undock() {
        showStrip(loneStrip);
    }

    public void placeAt(float x, float y, float w, float h) {

        if (w <= 0 || h <= 0)
            return;

        getWindow().place(x, y, w, h);
    }

    public void syncContent() {

        if (contentContext == null || chromeMenuInstance == null || chromeMenuInstance.getCanvas() == null)
            return;

        WindowInstance tabWindowInstance = getWindow();

        if (!tabWindowInstance.hasCompositeRect())
            return;

        float cw = chromeMenuInstance.getCanvas().getW();
        float ch = chromeMenuInstance.getCanvas().getH();

        if (cw <= 0 || ch <= 0)
            return;

        float cx = tabWindowInstance.getCompositeX() + chromeMenuInstance.getCanvas().getX();
        float cy = tabWindowInstance.getCompositeY() + chromeMenuInstance.getCanvas().getY();

        WindowInstance contentWindowInstance = contentContext.getWindow();

        if (contentWindowInstance.isPlacedAt(cx, cy, cw, ch))
            return;

        contentWindowInstance.place(cx, cy, cw, ch);
    }

    public void moveTo(WindowInstance targetOsWindowInstance) {

        windowManager.reparentWindow(getWindow(), targetOsWindowInstance);
        windowManager.reparentWindow(contentContext.getWindow(), targetOsWindowInstance);
    }

    // Utility \\

    private void showHighlight(MenuColorStruct headerMenuColorStruct, MenuColorStruct outlineMenuColorStruct) {

        if (headerMenuColorStruct == shownHeaderMenuColorStruct
                && outlineMenuColorStruct == shownOutlineMenuColorStruct)
            return;

        this.shownHeaderMenuColorStruct = headerMenuColorStruct;
        this.shownOutlineMenuColorStruct = outlineMenuColorStruct;
        headerElementInstance.setColorOverride(headerMenuColorStruct);
        outlineElementInstance.setColorOverride(outlineMenuColorStruct);
    }

    private ElementInstance findChromeElement(String elementID) {

        for (int i = 0; i < chromeMenuInstance.getElements().size(); i++) {

            ElementInstance elementInstance = chromeMenuInstance.getElements().get(i);

            if (elementInstance.getElementData().getId().equals(elementID))
                return elementInstance;
        }

        return throwException("Tab chrome menu has no element '" + elementID + "'.");
    }

    private void withdraw() {

        WindowInstance contentWindowInstance = contentContext.getWindow();

        getWindow().withdraw();
        contentWindowInstance.withdraw();
        inputManager.releaseWindow(contentWindowInstance);
    }

    private void showStrip(ObjectArrayList<TabHandle> tabs) {

        if (stripTabs.equals(tabs))
            return;

        stripTabs.clear();
        stripTabs.addAll(tabs);
        layoutStrip(resolveStripWidth());
    }

    private void fitStrip(float stripWidth) {

        boolean sameRows = StripLayoutUtility.breaksAt(
                stripNarrowest,
                shownRowEnds,
                stripWidth,
                TabSetting.TAB_STRIP_SPACING_PIXELS);

        if (sameRows)
            resizeStrip(stripWidth);
        else
            layoutStrip(stripWidth);
    }

    private void layoutStrip(float stripWidth) {

        ElementInstance rowElementInstance = null;
        int rowStart = 0;

        menuManager.ejectAll(chromeMenuInstance, TabSetting.TAB_ENTRY_STRIP);
        stripEntries.clear();
        stripWidths.clear();
        stripNarrowest.clear();
        shownRowEnds.clear();

        for (int i = 0; i < stripTabs.size(); i++) {

            if (rowElementInstance == null)
                rowElementInstance =
                        menuManager
                        .inject(chromeMenuInstance, TabSetting.TAB_ENTRY_STRIP, TabSetting.MENU_TAB_STRIP_ROW);

            ElementInstance entryElementInstance = injectStripEntry(rowElementInstance, stripTabs.get(i));

            measureEntry(entryElementInstance);

            if (resolveRowEnd(rowStart, stripWidth) <= i) {

                menuManager.eject(rowElementInstance, entryElementInstance);
                shownRowEnds.add(i);
                rowStart = i;
                rowElementInstance =
                        menuManager
                        .inject(chromeMenuInstance, TabSetting.TAB_ENTRY_STRIP, TabSetting.MENU_TAB_STRIP_ROW);
                entryElementInstance = injectStripEntry(rowElementInstance, stripTabs.get(i));
            }

            stripEntries.add(entryElementInstance);
        }

        shownRowEnds.add(stripTabs.size());
        resizeHeader(shownRowEnds.size());
        resizeStrip(stripWidth);
    }

    private void resizeStrip(float stripWidth) {

        int rowStart = 0;

        for (int r = 0; r < shownRowEnds.size(); r++) {

            int rowEnd = shownRowEnds.getInt(r);
            float cap = StripLayoutUtility.resolveRowCap(
                    stripWidths,
                    stripNarrowest,
                    rowStart,
                    rowEnd,
                    stripWidth,
                    TabSetting.TAB_STRIP_SPACING_PIXELS);

            for (int i = rowStart; i < rowEnd; i++)
                stripEntries.get(i).setSizeOverride(new DimensionVector2Struct(
                        DimensionValueStruct.ofAbsolute(StripLayoutUtility.capWidth(
                                stripWidths.getFloat(i), stripNarrowest.getFloat(i), cap)),
                        DimensionValueStruct.ofPercent(EngineSetting.PERCENT_MAX)));

            rowStart = rowEnd;
        }

        this.shownStripWidth = stripWidth;
    }

    private void resizeHeader(int rowCount) {

        if (rowCount == shownRowCount)
            return;

        float headerHeight = StripLayoutUtility.resolveStripHeight(
                rowCount,
                TabSetting.TAB_STRIP_ROW_HEIGHT_PIXELS,
                TabSetting.TAB_STRIP_SPACING_PIXELS) + TabSetting.TAB_HEADER_PADDING_PIXELS;

        headerElementInstance.setSizeOverride(new DimensionVector2Struct(
                DimensionValueStruct.ofPercentWithOffset(
                        EngineSetting.PERCENT_MAX, -TabSetting.TAB_HEADER_MARGIN_PIXELS),
                DimensionValueStruct.ofAbsolute(headerHeight)));
        canvasElementInstance.setSizeOverride(new DimensionVector2Struct(
                DimensionValueStruct.ofPercentWithOffset(
                        EngineSetting.PERCENT_MAX, -TabSetting.TAB_CANVAS_MARGIN_PIXELS),
                DimensionValueStruct.ofPercentWithOffset(
                        EngineSetting.PERCENT_MAX, -(headerHeight + TabSetting.TAB_CANVAS_GAP_PIXELS))));
        this.shownRowCount = rowCount;
    }

    private int resolveRowEnd(int rowStart, float stripWidth) {
        return StripLayoutUtility.resolveRowEnd(
                stripNarrowest,
                rowStart,
                stripWidth,
                TabSetting.TAB_STRIP_SPACING_PIXELS);
    }

    private void measureEntry(ElementInstance entryElementInstance) {

        ElementInstance labelElementInstance = entryElementInstance.findChildById(TabSetting.ELEMENT_TAB_STRIP_LABEL);
        float preferred =
                labelElementInstance
                .resolveTextWidth(labelElementInstance.resolveFontSize(TabSetting.TAB_STRIP_ROW_HEIGHT_PIXELS))
                + TabSetting.TAB_STRIP_ENTRY_CHROME_PIXELS;
        float narrowest =
                labelElementInstance.resolveTextWidth(settings.minTextSize) + TabSetting.TAB_STRIP_ENTRY_CHROME_PIXELS;

        stripWidths.add(preferred);
        stripNarrowest.add(Math.min(preferred, narrowest));
    }

    private float resolveStripWidth() {
        return getWindow().getWidth() - TabSetting.TAB_STRIP_MARGIN_PIXELS;
    }

    private ElementInstance injectStripEntry(ElementInstance rowElementInstance, TabHandle tabHandle) {
        return menuManager.inject(
                rowElementInstance, TabSetting.MENU_TAB_STRIP_ENTRY,
                entry -> {
                    entry.setOnDragArgOverride(tabHandle.getTabTitle());
                    entry.findChildById(TabSetting.ELEMENT_TAB_STRIP_LABEL).setFontText(tabHandle.getBaseTitle());
                    entry.findChildById(TabSetting.ELEMENT_TAB_STRIP_CLOSE)
                            .setActionArgOverride(tabHandle.getTabTitle());

                    if (tabHandle != ownerTabHandle)
                        return;

                    entry.setColorOverride(activeStripMenuColorStruct);
                    entry.findChildById(TabSetting.ELEMENT_TAB_STRIP_ACCENT)
                            .setColorOverride(activeStripAccentMenuColorStruct);
                });
    }

    // Accessible \\

    public ContextPackage getContentContext() {
        return contentContext;
    }
}
