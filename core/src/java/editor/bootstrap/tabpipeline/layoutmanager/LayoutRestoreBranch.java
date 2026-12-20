package editor.bootstrap.tabpipeline.layoutmanager;

import application.kernel.windowpipeline.window.WindowInstance;
import application.kernel.windowpipeline.windowmanager.WindowManager;
import editor.bootstrap.tabpipeline.TabSetting;
import editor.bootstrap.tabpipeline.docklayoutsystem.DockLayoutSystem;
import editor.bootstrap.tabpipeline.docknode.DockNodeStruct;
import editor.bootstrap.tabpipeline.tab.TabHandle;
import editor.bootstrap.tabpipeline.tabmanager.TabManager;
import engine.root.BranchPackage;
import engine.root.ContextPackage;
import engine.util.arpg.ArpgArrayStruct;
import engine.util.arpg.ArpgElementStruct;
import engine.util.arpg.ArpgObjectStruct;
import engine.util.arpg.ArpgUtility;
import it.unimi.dsi.fastutil.ints.Int2ObjectOpenHashMap;
import it.unimi.dsi.fastutil.ints.IntOpenHashSet;

public class LayoutRestoreBranch extends BranchPackage {

    /*
     * Rebuilds a saved layout. The whole file is validated before anything
     * closes, so a malformed layout leaves the editor untouched: every tab id
     * is declared once, every stacked id once across all windows, and at most
     * one window is the main one. Every tab and
     * secondary window then closes, each saved window reopens at its saved
     * bounds with its tabs opened directly on it, and its dock tree is rebuilt
     * from their ids, each leaf restacked in order and showing the tab it
     * showed. A leaf saved before stacks holds just its one tab. A tab whose
     * content class no longer exists is skipped, and a leaf left with none
     * collapses the split above it through DockLayoutSystem.
     */

    // Internal
    private TabManager tabManager;
    private DockLayoutSystem dockLayoutSystem;
    private WindowManager windowManager;

    // Internal \\

    @Override
    protected void get() {

        this.tabManager = get(TabManager.class);
        this.dockLayoutSystem = get(DockLayoutSystem.class);
        this.windowManager = get(WindowManager.class);
    }

    // Management \\

    boolean restore(ArpgObjectStruct layoutArpg) {

        if (!isLayoutValid(layoutArpg))
            return false;

        Int2ObjectOpenHashMap<ArpgObjectStruct> tabId2TabArpg =
                mapTabs(ArpgUtility.validateArray(layoutArpg, TabSetting.LAYOUT_KEY_TABS));
        ArpgArrayStruct windowsArpg = ArpgUtility.validateArray(layoutArpg, TabSetting.LAYOUT_KEY_WINDOWS);

        tabManager.beginBatch();

        try {

            tabManager.closeAll();
            tabManager.resetCounters();

            for (int i = 0; i < windowsArpg.size(); i++)
                restoreWindow(windowsArpg.get(i).getAsObject(), tabId2TabArpg);
        } finally {
            tabManager.endBatch();
        }

        return true;
    }

    // Build \\

    private DockNodeStruct buildNode(ArpgObjectStruct nodeArpg, Int2ObjectOpenHashMap<TabHandle> tabId2TabHandle) {

        if (!ArpgUtility.validateBoolean(nodeArpg, TabSetting.LAYOUT_KEY_SPLIT))
            return buildLeaf(nodeArpg, tabId2TabHandle);

        return dockLayoutSystem.createSplit(
                buildNode(ArpgUtility.validateObject(nodeArpg, TabSetting.LAYOUT_KEY_FIRST), tabId2TabHandle),
                buildNode(ArpgUtility.validateObject(nodeArpg, TabSetting.LAYOUT_KEY_SECOND), tabId2TabHandle),
                ArpgUtility.validateBoolean(nodeArpg, TabSetting.LAYOUT_KEY_SPLIT_HORIZONTAL),
                ArpgUtility.validateFloat(nodeArpg, TabSetting.LAYOUT_KEY_RATIO));
    }

    private DockNodeStruct buildLeaf(ArpgObjectStruct nodeArpg, Int2ObjectOpenHashMap<TabHandle> tabId2TabHandle) {

        ArpgArrayStruct stackArpg = readStack(nodeArpg);
        DockNodeStruct leafDockNodeStruct = new DockNodeStruct();

        for (int i = 0; i < stackArpg.size(); i++) {

            TabHandle tabHandle = tabId2TabHandle.get(stackArpg.get(i).getAsInt());

            if (tabHandle != null)
                dockLayoutSystem.stackTab(leafDockNodeStruct, tabHandle);
        }

        if (leafDockNodeStruct.getTabs().isEmpty())
            return null;

        TabHandle activeTabHandle = tabId2TabHandle.get(ArpgUtility.validateInt(nodeArpg, TabSetting.LAYOUT_KEY_TAB));

        if (activeTabHandle != null && leafDockNodeStruct.getTabs().contains(activeTabHandle))
            dockLayoutSystem.activateTab(leafDockNodeStruct, activeTabHandle);

        return leafDockNodeStruct;
    }

    private ArpgArrayStruct readStack(ArpgObjectStruct nodeArpg) {

        if (nodeArpg.has(TabSetting.LAYOUT_KEY_TABS))
            return ArpgUtility.validateArray(nodeArpg, TabSetting.LAYOUT_KEY_TABS);

        ArpgArrayStruct stackArpg = new ArpgArrayStruct();

        stackArpg.add(ArpgUtility.validateInt(nodeArpg, TabSetting.LAYOUT_KEY_TAB));

        return stackArpg;
    }

    // Window \\

    private void restoreWindow(ArpgObjectStruct windowArpg, Int2ObjectOpenHashMap<ArpgObjectStruct> tabId2TabArpg) {

        WindowInstance osWindowInstance = openWindow(windowArpg);
        ArpgObjectStruct nodeArpg = ArpgUtility.validateObject(windowArpg, TabSetting.LAYOUT_KEY_NODE);
        Int2ObjectOpenHashMap<TabHandle> tabId2TabHandle = new Int2ObjectOpenHashMap<>();

        openTabs(nodeArpg, tabId2TabArpg, osWindowInstance, tabId2TabHandle);
        dockLayoutSystem.restoreRoot(osWindowInstance, buildNode(nodeArpg, tabId2TabHandle));
        tabManager.closeOsWindowIfEmpty(osWindowInstance);
    }

    private WindowInstance openWindow(ArpgObjectStruct windowArpg) {

        if (ArpgUtility.validateBoolean(windowArpg, TabSetting.LAYOUT_KEY_IS_MAIN))
            return windowManager.getMainWindow();

        WindowInstance osWindowInstance = tabManager.openSecondaryOsWindow();

        windowManager.placeOsWindow(
                osWindowInstance,
                ArpgUtility.validateInt(windowArpg, TabSetting.LAYOUT_KEY_SCREEN_X),
                ArpgUtility.validateInt(windowArpg, TabSetting.LAYOUT_KEY_SCREEN_Y),
                ArpgUtility.validateInt(windowArpg, TabSetting.LAYOUT_KEY_WIDTH),
                ArpgUtility.validateInt(windowArpg, TabSetting.LAYOUT_KEY_HEIGHT));

        return osWindowInstance;
    }

    // Tabs \\

    private Int2ObjectOpenHashMap<ArpgObjectStruct> mapTabs(ArpgArrayStruct tabsArpg) {

        Int2ObjectOpenHashMap<ArpgObjectStruct> tabId2TabArpg = new Int2ObjectOpenHashMap<>();

        for (int i = 0; i < tabsArpg.size(); i++) {
            ArpgObjectStruct tabArpg = tabsArpg.get(i).getAsObject();

            tabId2TabArpg.put(ArpgUtility.validateInt(tabArpg, TabSetting.LAYOUT_KEY_ID), tabArpg);
        }

        return tabId2TabArpg;
    }

    private void openTabs(
            ArpgObjectStruct nodeArpg,
            Int2ObjectOpenHashMap<ArpgObjectStruct> tabId2TabArpg,
            WindowInstance osWindowInstance,
            Int2ObjectOpenHashMap<TabHandle> tabId2TabHandle) {

        if (ArpgUtility.validateBoolean(nodeArpg, TabSetting.LAYOUT_KEY_SPLIT)) {
            openTabs(ArpgUtility.validateObject(nodeArpg, TabSetting.LAYOUT_KEY_FIRST), tabId2TabArpg, osWindowInstance,
                    tabId2TabHandle);
            openTabs(ArpgUtility.validateObject(nodeArpg, TabSetting.LAYOUT_KEY_SECOND), tabId2TabArpg,
                    osWindowInstance, tabId2TabHandle);
            return;
        }

        ArpgArrayStruct stackArpg = readStack(nodeArpg);

        for (int i = 0; i < stackArpg.size(); i++)
            openStackedTab(stackArpg.get(i).getAsInt(), tabId2TabArpg, osWindowInstance, tabId2TabHandle);
    }

    private void openStackedTab(
            int tabId,
            Int2ObjectOpenHashMap<ArpgObjectStruct> tabId2TabArpg,
            WindowInstance osWindowInstance,
            Int2ObjectOpenHashMap<TabHandle> tabId2TabHandle) {

        ArpgObjectStruct tabArpg = tabId2TabArpg.get(tabId);

        if (tabArpg == null)
            return;

        TabHandle tabHandle = openTab(tabArpg, osWindowInstance);

        if (tabHandle != null)
            tabId2TabHandle.put(tabId, tabHandle);
    }

    private TabHandle openTab(ArpgObjectStruct tabArpg, WindowInstance osWindowInstance) {

        String baseTitle = ArpgUtility.validateString(tabArpg, TabSetting.LAYOUT_KEY_BASE_TITLE);
        String contentClassName = ArpgUtility.validateString(tabArpg, TabSetting.LAYOUT_KEY_CONTENT_CLASS);
        Class<? extends ContextPackage> contentClass = resolveContentClass(contentClassName);

        if (contentClass == null) {
            errorLog("Layout restore skipped tab '" + baseTitle + "': '" + contentClassName
                    + "' is not a tab's context class.");
            return null;
        }

        return tabManager.openTab(contentClass, osWindowInstance);
    }

    private Class<? extends ContextPackage> resolveContentClass(String contentClassName) {
        try {
            Class<?> contentClass = Class.forName(contentClassName);
            return ContextPackage.class.isAssignableFrom(contentClass)
                    && tabManager.isTabClass(contentClass.asSubclass(ContextPackage.class))
                    ? contentClass.asSubclass(ContextPackage.class)
                    : null;
        } catch (ClassNotFoundException e) {
            return null;
        }
    }

    // Validation \\

    private boolean isLayoutValid(ArpgObjectStruct layoutArpg) {

        if (!ArpgUtility.hasArray(layoutArpg, TabSetting.LAYOUT_KEY_TABS)
                || !ArpgUtility.hasArray(layoutArpg, TabSetting.LAYOUT_KEY_WINDOWS))
            return false;

        IntOpenHashSet tabIds = new IntOpenHashSet();

        for (ArpgElementStruct tabElement : layoutArpg.getAsArray(TabSetting.LAYOUT_KEY_TABS))
            if (!tabElement.isObject() || !isTabValid(tabElement.getAsObject(), tabIds))
                return false;

        IntOpenHashSet stackedTabIds = new IntOpenHashSet();
        boolean hasMain = false;

        for (ArpgElementStruct windowElement : layoutArpg.getAsArray(TabSetting.LAYOUT_KEY_WINDOWS)) {

            if (!windowElement.isObject() || !isWindowValid(windowElement.getAsObject(), stackedTabIds))
                return false;

            boolean isMain = windowElement.getAsObject().get(TabSetting.LAYOUT_KEY_IS_MAIN).getAsBoolean();

            if (isMain && hasMain)
                return false;

            hasMain |= isMain;
        }

        return true;
    }

    private boolean isTabValid(ArpgObjectStruct tabArpg, IntOpenHashSet tabIds) {
        return isWholeNumber(tabArpg, TabSetting.LAYOUT_KEY_ID)
                && ArpgUtility.hasString(tabArpg, TabSetting.LAYOUT_KEY_BASE_TITLE)
                && ArpgUtility.hasString(tabArpg, TabSetting.LAYOUT_KEY_CONTENT_CLASS)
                && tabIds.add(tabArpg.get(TabSetting.LAYOUT_KEY_ID).getAsInt());
    }

    private boolean isWindowValid(ArpgObjectStruct windowArpg, IntOpenHashSet stackedTabIds) {

        if (!ArpgUtility.hasBoolean(windowArpg, TabSetting.LAYOUT_KEY_IS_MAIN)
                || !ArpgUtility.hasObject(windowArpg, TabSetting.LAYOUT_KEY_NODE))
            return false;

        boolean hasBounds = windowArpg.get(TabSetting.LAYOUT_KEY_IS_MAIN).getAsBoolean()
                || (isWholeNumber(windowArpg, TabSetting.LAYOUT_KEY_SCREEN_X)
                        && isWholeNumber(windowArpg, TabSetting.LAYOUT_KEY_SCREEN_Y)
                        && isWholeNumber(windowArpg, TabSetting.LAYOUT_KEY_WIDTH)
                        && isWholeNumber(windowArpg, TabSetting.LAYOUT_KEY_HEIGHT));

        return hasBounds && isNodeValid(windowArpg.getAsObject(TabSetting.LAYOUT_KEY_NODE), stackedTabIds);
    }

    private boolean isNodeValid(ArpgObjectStruct nodeArpg, IntOpenHashSet stackedTabIds) {

        if (!ArpgUtility.hasBoolean(nodeArpg, TabSetting.LAYOUT_KEY_SPLIT))
            return false;

        if (!nodeArpg.get(TabSetting.LAYOUT_KEY_SPLIT).getAsBoolean())
            return isWholeNumber(nodeArpg, TabSetting.LAYOUT_KEY_TAB) && isStackValid(nodeArpg, stackedTabIds);

        return ArpgUtility.hasBoolean(nodeArpg, TabSetting.LAYOUT_KEY_SPLIT_HORIZONTAL)
                && ArpgUtility.hasNumber(nodeArpg, TabSetting.LAYOUT_KEY_RATIO)
                && ArpgUtility.hasObject(nodeArpg, TabSetting.LAYOUT_KEY_FIRST)
                && ArpgUtility.hasObject(nodeArpg, TabSetting.LAYOUT_KEY_SECOND)
                && isNodeValid(nodeArpg.getAsObject(TabSetting.LAYOUT_KEY_FIRST), stackedTabIds)
                && isNodeValid(nodeArpg.getAsObject(TabSetting.LAYOUT_KEY_SECOND), stackedTabIds);
    }

    private boolean isStackValid(ArpgObjectStruct nodeArpg, IntOpenHashSet stackedTabIds) {

        int tabId = nodeArpg.get(TabSetting.LAYOUT_KEY_TAB).getAsInt();

        if (!nodeArpg.has(TabSetting.LAYOUT_KEY_TABS))
            return stackedTabIds.add(tabId);

        if (!ArpgUtility.hasArray(nodeArpg, TabSetting.LAYOUT_KEY_TABS))
            return false;

        boolean holdsTab = false;

        for (ArpgElementStruct tabElement : nodeArpg.getAsArray(TabSetting.LAYOUT_KEY_TABS)) {

            if (!tabElement.isValue() || !tabElement.getAsValue().isInteger())
                return false;

            if (!stackedTabIds.add(tabElement.getAsInt()))
                return false;

            holdsTab |= tabElement.getAsInt() == tabId;
        }

        return holdsTab;
    }

    private boolean isWholeNumber(ArpgObjectStruct arpg, String key) {
        return ArpgUtility.hasNumber(arpg, key) && arpg.get(key).getAsValue().isInteger();
    }
}
