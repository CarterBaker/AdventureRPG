package application.bootstrap.menupipeline.hierarchymanager;

import application.bootstrap.menupipeline.MenuSetting;
import application.bootstrap.menupipeline.element.DimensionValueStruct;
import application.bootstrap.menupipeline.element.DimensionVector2Struct;
import application.bootstrap.menupipeline.element.ElementInstance;
import application.bootstrap.menupipeline.element.MenuColorStruct;
import application.bootstrap.menupipeline.element.ThemeColor;
import application.bootstrap.menupipeline.hierarchy.HierarchyInstance;
import application.bootstrap.menupipeline.hierarchy.HierarchyNodeStruct;
import application.bootstrap.menupipeline.hierarchy.HierarchyTabProvider;
import application.bootstrap.menupipeline.menu.MenuInstance;
import application.bootstrap.menupipeline.menumanager.MenuManager;
import application.bootstrap.menupipeline.util.StripLayoutUtility;
import engine.root.BranchPackage;
import engine.root.EngineSetting;
import it.unimi.dsi.fastutil.floats.FloatArrayList;
import it.unimi.dsi.fastutil.ints.IntArrayList;
import it.unimi.dsi.fastutil.objects.ObjectArrayList;

class HierarchyLayoutBranch extends BranchPackage {

    /*
     * Lays a hierarchy panel out into its menu: ejects the old tabs and rows, then injects one tab per provider and one
     * indented row per visible node, each carrying its node key as the click argument. Each tab is as wide as its whole
     * name, the widest shrinking first as the panel narrows, then the tabs wrap onto as many rows as its width needs
     * (StripLayoutUtility). The tab bar grows to hold them up to a share of the panel and scrolls past it, so the node
     * list beneath always keeps its room. A tab or node holding a problem has its label drawn in the danger color.
     */

    // Internal
    private MenuManager menuManager;

    // Colors
    private MenuColorStruct problemMenuColorStruct;

    // Internal \\

    @Override
    protected void create() {

        // Colors
        this.problemMenuColorStruct = new MenuColorStruct(ThemeColor.DANGER, EngineSetting.COLOR_CHANNEL_MAX);
    }

    @Override
    protected void get() {
        this.menuManager = get(MenuManager.class);
    }

    // Layout \\

    void layout(
            HierarchyInstance hierarchyInstance,
            ObjectArrayList<HierarchyTabProvider> providers,
            HierarchyTabProvider activeProvider,
            float barWidth) {

        MenuInstance menuInstance = hierarchyInstance.getMenu();

        ejectAll(menuInstance, MenuSetting.HIERARCHY_ENTRY_TABS, hierarchyInstance.getTabElements());
        ejectAll(menuInstance, MenuSetting.HIERARCHY_ENTRY_ROWS, hierarchyInstance.getRowElements());

        injectTabs(hierarchyInstance, providers, barWidth);

        if (activeProvider == null)
            return;

        ObjectArrayList<HierarchyNodeStruct> roots = new ObjectArrayList<>();

        activeProvider.buildNodes(roots);
        injectRows(hierarchyInstance, roots, 0);
    }

    private void ejectAll(MenuInstance menuInstance, int entryPoint, ObjectArrayList<ElementInstance> elements) {

        for (int i = 0; i < elements.size(); i++)
            menuManager.eject(menuInstance, entryPoint, elements.get(i));

        elements.clear();
    }

    // Tabs \\

    float resolveTabBarWidth(HierarchyInstance hierarchyInstance) {
        return hierarchyInstance.getMenu().getWindow().getWidth()
                - MenuSetting.HIERARCHY_TAB_BAR_PADDED_SIDES * MenuSetting.HIERARCHY_TAB_BAR_PADDING_PIXELS;
    }

    boolean tabsBreakAt(HierarchyInstance hierarchyInstance, float barWidth) {
        return StripLayoutUtility.breaksAt(
                hierarchyInstance.getTabNarrowest(),
                hierarchyInstance.getTabRowEnds(),
                barWidth,
                MenuSetting.HIERARCHY_TAB_SPACING_PIXELS);
    }

    void resizeTabs(HierarchyInstance hierarchyInstance, float barWidth) {

        resizeTabBar(hierarchyInstance.getMenu(), Math.max(1, hierarchyInstance.getTabElements().size()));

        FloatArrayList tabWidths = hierarchyInstance.getTabWidths();
        FloatArrayList tabNarrowest = hierarchyInstance.getTabNarrowest();
        IntArrayList rowEnds = hierarchyInstance.getTabRowEnds();
        ObjectArrayList<ElementInstance> tabRows = hierarchyInstance.getTabElements();
        int rowStart = 0;

        for (int r = 0; r < tabRows.size(); r++) {

            int rowEnd = rowEnds.getInt(r);
            ObjectArrayList<ElementInstance> tabs = tabRows.get(r).getChildren();
            float cap = StripLayoutUtility.resolveRowCap(
                    tabWidths,
                    tabNarrowest,
                    rowStart,
                    rowEnd,
                    barWidth,
                    MenuSetting.HIERARCHY_TAB_SPACING_PIXELS);

            for (int j = 0; j < tabs.size(); j++)
                tabs.get(j).setSizeOverride(new DimensionVector2Struct(
                        DimensionValueStruct.ofAbsolute(StripLayoutUtility.capWidth(
                                tabWidths.getFloat(rowStart + j), tabNarrowest.getFloat(rowStart + j), cap)),
                        DimensionValueStruct.ofAbsolute(MenuSetting.HIERARCHY_TAB_ROW_HEIGHT_PIXELS)));

            rowStart = rowEnd;
        }
    }

    private void injectTabs(
            HierarchyInstance hierarchyInstance,
            ObjectArrayList<HierarchyTabProvider> providers,
            float barWidth) {

        FloatArrayList tabNarrowest = hierarchyInstance.getTabNarrowest();
        IntArrayList rowEnds = hierarchyInstance.getTabRowEnds();
        ElementInstance tabRowElementInstance = null;
        int rowStart = 0;

        hierarchyInstance.getTabWidths().clear();
        tabNarrowest.clear();
        rowEnds.clear();

        for (int i = 0; i < providers.size(); i++) {

            if (tabRowElementInstance == null)
                tabRowElementInstance = injectTabRow(hierarchyInstance);

            ElementInstance tabElementInstance = injectTab(hierarchyInstance, tabRowElementInstance, providers.get(i));

            measureTab(hierarchyInstance, tabElementInstance);

            int rowEnd = StripLayoutUtility.resolveRowEnd(
                    tabNarrowest,
                    rowStart,
                    barWidth,
                    MenuSetting.HIERARCHY_TAB_SPACING_PIXELS);

            if (rowEnd > i)
                continue;

            menuManager.eject(tabRowElementInstance, tabElementInstance);
            rowEnds.add(i);
            rowStart = i;
            tabRowElementInstance = injectTabRow(hierarchyInstance);
            injectTab(hierarchyInstance, tabRowElementInstance, providers.get(i));
        }

        rowEnds.add(providers.size());
    }

    private void measureTab(HierarchyInstance hierarchyInstance, ElementInstance tabElementInstance) {

        ElementInstance labelElementInstance =
                tabElementInstance.findChildById(MenuSetting.HIERARCHY_ELEMENT_TAB_LABEL);
        float preferred =
                labelElementInstance
                .resolveTextWidth(labelElementInstance.resolveFontSize(MenuSetting.HIERARCHY_TAB_ROW_HEIGHT_PIXELS));

        hierarchyInstance.getTabWidths().add(preferred);
        hierarchyInstance.getTabNarrowest()
                .add(Math.min(preferred, labelElementInstance.resolveTextWidth(settings.minTextSize)));
    }

    private ElementInstance injectTabRow(HierarchyInstance hierarchyInstance) {

        ElementInstance tabRowElementInstance = menuManager.inject(
                hierarchyInstance.getMenu(), MenuSetting.HIERARCHY_ENTRY_TABS,
                MenuSetting.HIERARCHY_TAB_ROW_TEMPLATE);

        hierarchyInstance.getTabElements().add(tabRowElementInstance);

        return tabRowElementInstance;
    }

    private ElementInstance injectTab(
            HierarchyInstance hierarchyInstance,
            ElementInstance tabRowElementInstance,
            HierarchyTabProvider provider) {

        String tabName = provider.getTabName();
        String template = tabName.equals(hierarchyInstance.getActiveTabName())
                ? MenuSetting.HIERARCHY_TAB_ACTIVE_TEMPLATE
                : MenuSetting.HIERARCHY_TAB_TEMPLATE;

        return menuManager.inject(
                tabRowElementInstance, template,
                element -> {
                    element.setActionArgOverride(tabName);
                    setChildText(element, MenuSetting.HIERARCHY_ELEMENT_TAB_LABEL, tabName);

                    ElementInstance labelElementInstance =
                            element.findChildById(MenuSetting.HIERARCHY_ELEMENT_TAB_LABEL);

                    if (labelElementInstance != null && provider.hasProblem())
                        labelElementInstance.setColorOverride(problemMenuColorStruct);
                });
    }

    private void resizeTabBar(MenuInstance menuInstance, int rowCount) {

        float roomHeight = menuInstance.getWindow().getHeight() * MenuSetting.HIERARCHY_TAB_BAR_SHARE_MAX;
        float stripHeight = Math.min(roomHeight, StripLayoutUtility.resolveStripHeight(
                rowCount,
                MenuSetting.HIERARCHY_TAB_ROW_HEIGHT_PIXELS,
                MenuSetting.HIERARCHY_TAB_SPACING_PIXELS));
        float barHeight = stripHeight + MenuSetting.HIERARCHY_TAB_BAR_PADDING_PIXELS;

        resizeEntry(menuInstance, MenuSetting.HIERARCHY_ENTRY_TAB_BAR, new DimensionVector2Struct(
                DimensionValueStruct.ofPercent(EngineSetting.PERCENT_MAX),
                DimensionValueStruct.ofAbsolute(barHeight)));
        resizeEntry(menuInstance, MenuSetting.HIERARCHY_ENTRY_TABS, new DimensionVector2Struct(
                DimensionValueStruct.ofPercentWithOffset(
                        EngineSetting.PERCENT_MAX,
                        -MenuSetting.HIERARCHY_TAB_BAR_PADDED_SIDES * MenuSetting.HIERARCHY_TAB_BAR_PADDING_PIXELS),
                DimensionValueStruct.ofAbsolute(stripHeight)));
        resizeEntry(menuInstance, MenuSetting.HIERARCHY_ENTRY_ROWS, new DimensionVector2Struct(
                DimensionValueStruct.ofPercentWithOffset(
                        EngineSetting.PERCENT_MAX,
                        -MenuSetting.HIERARCHY_ROWS_MARGIN_PIXELS),
                DimensionValueStruct.ofPercentWithOffset(
                        EngineSetting.PERCENT_MAX,
                        -(barHeight + MenuSetting.HIERARCHY_ROWS_MARGIN_PIXELS))));
    }

    // Rows \\

    private void injectRows(
            HierarchyInstance hierarchyInstance,
            ObjectArrayList<HierarchyNodeStruct> nodes,
            int depth) {
        for (int i = 0; i < nodes.size(); i++) {

            HierarchyNodeStruct hierarchyNodeStruct = nodes.get(i);

            injectRow(hierarchyInstance, hierarchyNodeStruct, depth);

            if (hierarchyNodeStruct.hasChildren() && hierarchyInstance.isExpanded(hierarchyNodeStruct))
                injectRows(hierarchyInstance, hierarchyNodeStruct.getChildren(), depth + 1);
        }
    }

    private void injectRow(HierarchyInstance hierarchyInstance, HierarchyNodeStruct hierarchyNodeStruct, int depth) {

        String template = hierarchyNodeStruct.isSelected()
                ? MenuSetting.HIERARCHY_ROW_SELECTED_TEMPLATE
                : MenuSetting.HIERARCHY_ROW_TEMPLATE;
        float indent = depth * MenuSetting.HIERARCHY_INDENT_PIXELS;

        ElementInstance rowElementInstance = menuManager.inject(
                hierarchyInstance.getMenu(), MenuSetting.HIERARCHY_ENTRY_ROWS, template,
                element -> {
                    element.setActionArgOverride(hierarchyNodeStruct.getNodeKey());

                    ElementInstance toggleElementInstance = element.findChildById(MenuSetting.HIERARCHY_ELEMENT_TOGGLE);

                    if (toggleElementInstance != null) {
                        toggleElementInstance.setActionArgOverride(hierarchyNodeStruct.getNodeKey());
                        toggleElementInstance.setPositionOverride(toOffset(indent));
                    }

                    ElementInstance labelElementInstance = element.findChildById(MenuSetting.HIERARCHY_ELEMENT_LABEL);

                    if (labelElementInstance != null)
                        labelElementInstance
                                .setPositionOverride(toOffset(indent + MenuSetting.HIERARCHY_TOGGLE_WIDTH_PIXELS));

                    if (labelElementInstance != null && hierarchyNodeStruct.hasProblem())
                        labelElementInstance.setColorOverride(problemMenuColorStruct);

                    setChildText(element, MenuSetting.HIERARCHY_ELEMENT_TOGGLE_LABEL,
                            resolveMarker(hierarchyInstance, hierarchyNodeStruct));
                    setChildText(element, MenuSetting.HIERARCHY_ELEMENT_LABEL, hierarchyNodeStruct.getLabel());
                });

        hierarchyInstance.getRowElements().add(rowElementInstance);
    }

    private String resolveMarker(HierarchyInstance hierarchyInstance, HierarchyNodeStruct hierarchyNodeStruct) {

        if (!hierarchyNodeStruct.hasChildren())
            return MenuSetting.HIERARCHY_LEAF_MARKER;

        return hierarchyInstance.isExpanded(hierarchyNodeStruct)
                ? MenuSetting.HIERARCHY_EXPANDED_MARKER
                : MenuSetting.HIERARCHY_COLLAPSED_MARKER;
    }

    // Utility \\

    private void resizeEntry(
            MenuInstance menuInstance,
            int entryPoint,
            DimensionVector2Struct sizeDimensionVector2Struct) {

        ElementInstance entryElementInstance = menuInstance.getEntryPoint(entryPoint);

        if (entryElementInstance != null)
            entryElementInstance.setSizeOverride(sizeDimensionVector2Struct);
    }

    private void setChildText(ElementInstance elementInstance, String childId, String text) {

        ElementInstance childElementInstance = elementInstance.findChildById(childId);

        if (childElementInstance != null)
            childElementInstance.setFontText(text);
    }

    private DimensionVector2Struct toOffset(float x) {
        return new DimensionVector2Struct(DimensionValueStruct.ofAbsolute(x), DimensionValueStruct.ofAbsolute(0f));
    }
}
