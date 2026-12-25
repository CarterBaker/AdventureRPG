package editor.bootstrap.tabpipeline.tabmanager;

import application.bootstrap.menupipeline.element.DimensionValueStruct;
import application.bootstrap.menupipeline.element.DimensionVector2Struct;
import application.bootstrap.menupipeline.element.ElementInstance;
import application.bootstrap.menupipeline.menu.MenuInstance;
import application.bootstrap.menupipeline.menumanager.ElementHitSystem;
import application.bootstrap.menupipeline.menumanager.MenuManager;
import application.bootstrap.menupipeline.util.StripLayoutUtility;
import application.kernel.windowpipeline.window.WindowInstance;
import application.kernel.windowpipeline.windowmanager.WindowManager;
import editor.bootstrap.editormenupipeline.editormenueventsmanager.menus.search.EditorSearchBranch;
import editor.bootstrap.tabpipeline.TabSetting;
import editor.runtime.EditorSetting;
import engine.root.EngineSetting;
import engine.root.SystemPackage;
import it.unimi.dsi.fastutil.floats.FloatArrayList;
import it.unimi.dsi.fastutil.objects.ObjectArrayList;

public class EditorToolbarSystem extends SystemPackage {

    /*
     * Owns the toolbar along the top of an editor window, which doubles as the
     * window's title bar: the context picks its menu through openToolbar(), so
     * the main window's carries the editor's menus and a secondary window's
     * only its title, and both carry the frame's controls and border. The
     * toolbar lives in its own logical window so its dropdowns and the border
     * composite above tabs. Each frame it is kept sized to the OS window,
     * re-raised whenever anything has been brought up over it, and given an
     * input rect: the strip above the dock canvas while idle, so it never
     * covers the tabs hover and focus resolve against, and the whole window
     * while one of its dropdowns is hovered open or the search lists its
     * results below it. Only input changes — the
     * toolbar is never resized for it, so its FBO and layout stay stable. The
     * main window's menus are laid out as every tab strip is
     * (StripLayoutUtility), again only when the window's width moves: each at
     * its preferred width while the bar has room, all shrinking together as it
     * narrows, then wrapping onto more rows, the bar growing and the dock
     * shrinking beneath it, so no menu is ever hidden. A divider closes the
     * menus' first row, and the search is centred in the room between it and
     * the divider before Layouts.
     */

    // Internal
    private WindowManager windowManager;
    private MenuManager menuManager;
    private ElementHitSystem elementHitSystem;
    private EditorDockSystem editorDockSystem;
    private EditorSearchBranch editorSearchBranch;

    // Menus
    private MenuInstance menuInstance;

    // Menu Bar
    private ObjectArrayList<ElementInstance> barMenus;
    private FloatArrayList preferredWidths;
    private FloatArrayList narrowestWidths;
    private ElementInstance elementInstance;
    private ElementInstance searchElementInstance;
    private ElementInstance barElementInstance;
    private ElementInstance dockElementInstance;
    private int shownWidth;

    // Internal \\

    @Override
    protected void create() {

        // Menu Bar
        this.barMenus = new ObjectArrayList<>();
        this.preferredWidths = new FloatArrayList();
        this.narrowestWidths = new FloatArrayList();
    }

    @Override
    protected void get() {

        this.windowManager = get(WindowManager.class);
        this.menuManager = get(MenuManager.class);
        this.elementHitSystem = get(ElementHitSystem.class);
        this.editorDockSystem = get(EditorDockSystem.class);
        this.editorSearchBranch = get(EditorSearchBranch.class);
    }

    @Override
    protected void dispose() {
        menuManager.closeMenuWindow(menuInstance);
    }

    // Management \\

    public void openToolbar(String menuName) {

        this.menuInstance = menuManager.openMenuWindow(menuName, context.getWindow());
        this.barElementInstance = findElement(menuInstance, TabSetting.MENU_BAR_ELEMENT);
        this.elementInstance = findElement(menuInstance, TabSetting.MENU_BAR_END_DIVIDER_ELEMENT);
        this.searchElementInstance = findElement(menuInstance, EditorSetting.ELEMENT_SEARCH_MENU);
        this.dockElementInstance = findElement(editorDockSystem.getBaseMenu(), TabSetting.MENU_BAR_DOCK_ELEMENT);

        for (String menuElement : EditorSetting.MENU_BAR_MENU_ELEMENTS) {

            ElementInstance elementInstance = findElement(menuInstance, menuElement);

            if (elementInstance != null)
                barMenus.add(elementInstance);
        }
    }

    // Update \\

    @Override
    protected void update() {

        WindowInstance windowInstance = context.getWindow();
        WindowInstance toolbarWindowInstance = menuInstance.getWindow();
        int w = windowInstance.getWidth();
        int h = windowInstance.getHeight();

        if (w > 0 && h > 0 && (w != toolbarWindowInstance.getWidth() || h != toolbarWindowInstance.getHeight()))
            toolbarWindowInstance.place(0, 0, w, h);

        if (w > 0 && w != shownWidth && !barMenus.isEmpty())
            layoutMenuBar(w);

        float inputTop = elementHitSystem.getHoveredMenu() == menuInstance
                || editorSearchBranch.isShowingResults(menuInstance)
                ? 0f
                : editorDockSystem.getDockTop();

        toolbarWindowInstance.setInputRect(0, inputTop, w, h - inputTop);

        if (!windowManager.isFrontmost(toolbarWindowInstance))
            windowManager.bringToFront(toolbarWindowInstance);
    }

    // Menu Bar \\

    private void layoutMenuBar(int width) {

        this.shownWidth = width;

        float available = width - TabSetting.MENU_BAR_LEFT_PIXELS - TabSetting.MENU_BAR_RIGHT_RESERVE_PIXELS;
        float row = TabSetting.MENU_BAR_ROW_PIXELS;
        float menusEnd = TabSetting.MENU_BAR_LEFT_PIXELS;
        int rowCount = 0;

        measureMenus();

        for (int start = 0; start < barMenus.size(); rowCount++) {

            int end = StripLayoutUtility.resolveRowEnd(narrowestWidths, start, available, 0f);

            menusEnd = Math.max(menusEnd, placeMenuRow(start, end, rowCount, available));
            start = end;
        }

        float extra = (rowCount - 1) * row;
        float searchStart = menusEnd + TabSetting.MENU_BAR_DIVIDER_WIDTH_PIXELS;
        float searchRoom = width - TabSetting.MENU_BAR_RIGHT_EDGE_PIXELS - searchStart;
        float searchWidth = Math.clamp(
                searchRoom - EngineSetting.RADIUS_SIDES * TabSetting.MENU_BAR_SEARCH_GAP_PIXELS,
                TabSetting.MENU_BAR_SEARCH_MIN_WIDTH_PIXELS,
                TabSetting.MENU_BAR_SEARCH_MAX_WIDTH_PIXELS);

        placeOnFirstRow(elementInstance, menusEnd, TabSetting.MENU_BAR_DIVIDER_WIDTH_PIXELS);
        placeOnFirstRow(
                searchElementInstance, searchStart + (searchRoom - searchWidth) * EngineSetting.HALF, searchWidth);

        if (barElementInstance != null)
            barElementInstance.setSizeOverride(new DimensionVector2Struct(
                    DimensionValueStruct.ofPercent(EngineSetting.PERCENT_MAX),
                    DimensionValueStruct.ofAbsolute(row + extra)));

        if (dockElementInstance != null)
            dockElementInstance.setSizeOverride(new DimensionVector2Struct(
                    DimensionValueStruct.ofPercentWithOffset(
                            EngineSetting.PERCENT_MAX,
                            -TabSetting.MENU_BAR_DOCK_INSET_X_PIXELS),
                    DimensionValueStruct.ofPercentWithOffset(
                            EngineSetting.PERCENT_MAX,
                            -TabSetting.MENU_BAR_DOCK_INSET_Y_PIXELS - extra)));
    }

    private void measureMenus() {

        preferredWidths.clear();
        narrowestWidths.clear();

        for (int i = 0; i < barMenus.size(); i++) {

            ElementInstance labelElementInstance = findLabel(barMenus.get(i));
            float preferred = labelElementInstance.resolveTextWidth(
                    labelElementInstance.resolveFontSize(TabSetting.MENU_BAR_BUTTON_PIXELS));
            float narrowest = labelElementInstance.resolveTextWidth(settings.minTextSize);

            preferredWidths.add(preferred + TabSetting.MENU_BAR_MENU_CHROME_PIXELS);
            narrowestWidths.add(Math.min(preferred, narrowest) + TabSetting.MENU_BAR_MENU_CHROME_PIXELS);
        }
    }

    private float placeMenuRow(int start, int end, int rowIndex, float available) {

        float cap = StripLayoutUtility.resolveRowCap(preferredWidths, narrowestWidths, start, end, available, 0f);
        float x = TabSetting.MENU_BAR_LEFT_PIXELS;

        for (int i = start; i < end; i++) {

            ElementInstance elementInstance = barMenus.get(i);
            float menuWidth =
                    StripLayoutUtility.capWidth(preferredWidths.getFloat(i), narrowestWidths.getFloat(i), cap);

            elementInstance.setPositionOverride(new DimensionVector2Struct(
                    DimensionValueStruct.ofAbsolute(x),
                    DimensionValueStruct.ofAbsolute(-rowIndex * TabSetting.MENU_BAR_ROW_PIXELS)));
            elementInstance.setSizeOverride(new DimensionVector2Struct(
                    DimensionValueStruct.ofAbsolute(menuWidth),
                    DimensionValueStruct.ofAbsolute(TabSetting.MENU_BAR_ROW_PIXELS)));
            x += menuWidth;
        }

        return x;
    }

    private void placeOnFirstRow(ElementInstance elementInstance, float x, float width) {

        if (elementInstance == null)
            return;

        elementInstance.setPositionOverride(new DimensionVector2Struct(
                DimensionValueStruct.ofAbsolute(x),
                DimensionValueStruct.ofAbsolute(0f)));
        elementInstance.setSizeOverride(new DimensionVector2Struct(
                DimensionValueStruct.ofAbsolute(width),
                DimensionValueStruct.ofAbsolute(TabSetting.MENU_BAR_ROW_PIXELS)));
    }

    // Utility \\

    private ElementInstance findLabel(ElementInstance elementInstance) {

        if (elementInstance.getFontInstance() != null)
            return elementInstance;

        ObjectArrayList<ElementInstance> children = elementInstance.getChildren();

        for (int i = 0; children != null && i < children.size(); i++) {

            ElementInstance labelElementInstance = findLabel(children.get(i));

            if (labelElementInstance != null)
                return labelElementInstance;
        }

        return null;
    }

    private ElementInstance findElement(MenuInstance menuInstance, String id) {

        if (menuInstance == null)
            return null;

        ObjectArrayList<ElementInstance> elements = menuInstance.getElements();

        for (int i = 0; i < elements.size(); i++) {

            ElementInstance elementInstance = elements.get(i);

            if (elementInstance.getElementData().getId().equals(id))
                return elementInstance;

            ElementInstance foundElementInstance = elementInstance.findChildById(id);

            if (foundElementInstance != null)
                return foundElementInstance;
        }

        return null;
    }
}
