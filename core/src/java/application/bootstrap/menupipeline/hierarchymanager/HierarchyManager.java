package application.bootstrap.menupipeline.hierarchymanager;

import application.bootstrap.menupipeline.MenuSetting;
import application.bootstrap.menupipeline.hierarchy.HierarchyInstance;
import application.bootstrap.menupipeline.hierarchy.HierarchyTabProvider;
import application.bootstrap.menupipeline.menu.MenuInstance;
import application.bootstrap.menupipeline.menumanager.MenuManager;
import application.kernel.windowpipeline.window.WindowInstance;
import engine.root.EngineSetting;
import engine.root.ManagerPackage;
import it.unimi.dsi.fastutil.objects.Object2ObjectLinkedOpenHashMap;
import it.unimi.dsi.fastutil.objects.ObjectArrayList;

public class HierarchyManager extends ManagerPackage {

    /*
     * Owns the hierarchy UI. Providers register once and become a tab on every panel, and hear when a panel switches to
     * them. openHierarchy() and closeHierarchy() are the one pair for panels, and each frame any panel whose tab,
     * expansion, revision, or tabs per row moved is laid out again.
     */

    // Internal
    private MenuManager menuManager;
    private HierarchyLayoutBranch hierarchyLayoutBranch;

    // Palette
    private Object2ObjectLinkedOpenHashMap<String, HierarchyTabProvider> tabName2HierarchyTabProvider;

    // Active
    private ObjectArrayList<HierarchyInstance> openHierarchies;

    // Internal \\

    @Override
    protected void create() {

        // Internal
        this.hierarchyLayoutBranch = create(HierarchyLayoutBranch.class);
        create(HierarchyBranch.class);

        // Palette
        this.tabName2HierarchyTabProvider = new Object2ObjectLinkedOpenHashMap<>();

        // Active
        this.openHierarchies = new ObjectArrayList<>();
    }

    @Override
    protected void get() {
        this.menuManager = get(MenuManager.class);
    }

    // Management \\

    public void registerTabProvider(HierarchyTabProvider provider) {

        String tabName = provider.getTabName();

        if (tabName2HierarchyTabProvider.containsKey(tabName))
            throwException("Hierarchy tab '" + tabName + "' is already registered.");

        tabName2HierarchyTabProvider.put(tabName, provider);
    }

    public void showTab(String tabName) {

        if (!tabName2HierarchyTabProvider.containsKey(tabName))
            return;

        for (int i = 0; i < openHierarchies.size(); i++)
            if (!tabName.equals(openHierarchies.get(i).getActiveTabName()))
                openHierarchies.get(i).setActiveTabName(tabName);
    }

    public HierarchyInstance openHierarchy(WindowInstance windowInstance) {

        MenuInstance menuInstance = menuManager.openMenu(MenuSetting.MENU_HIERARCHY, windowInstance);

        HierarchyInstance hierarchyInstance = create(HierarchyInstance.class);

        hierarchyInstance.constructor(menuInstance);
        openHierarchies.add(hierarchyInstance);

        return hierarchyInstance;
    }

    public void closeHierarchy(HierarchyInstance hierarchyInstance) {

        if (hierarchyInstance == null || !openHierarchies.remove(hierarchyInstance))
            return;

        menuManager.closeMenu(hierarchyInstance.getMenu());
    }

    // Update \\

    @Override
    protected void update() {
        for (int i = 0; i < openHierarchies.size(); i++)
            layoutIfNeeded(openHierarchies.get(i));
    }

    private void layoutIfNeeded(HierarchyInstance hierarchyInstance) {

        HierarchyTabProvider activeProvider = resolveActiveProvider(hierarchyInstance);
        int revision = activeProvider != null ? activeProvider.getRevision() : EngineSetting.INDEX_NOT_FOUND;
        float barWidth = hierarchyLayoutBranch.resolveTabBarWidth(hierarchyInstance);

        if (hierarchyInstance.needsLayout(revision)
                || !hierarchyLayoutBranch.tabsBreakAt(hierarchyInstance, barWidth)) {
            hierarchyLayoutBranch.layout(
                    hierarchyInstance,
                    new ObjectArrayList<>(tabName2HierarchyTabProvider.values()),
                    activeProvider,
                    barWidth);
            hierarchyInstance.markLaidOut(revision);
            hierarchyInstance.markTabsResized(EngineSetting.INDEX_NOT_FOUND);
        }

        if (!hierarchyInstance.needsTabResize(barWidth))
            return;

        hierarchyLayoutBranch.resizeTabs(hierarchyInstance, barWidth);
        hierarchyInstance.markTabsResized(barWidth);
    }

    // Events \\

    void selectTab(MenuInstance menuInstance, String tabName) {

        HierarchyInstance hierarchyInstance = getHierarchyForMenu(menuInstance);
        HierarchyTabProvider provider = tabName2HierarchyTabProvider.get(tabName);

        if (hierarchyInstance == null || provider == null)
            return;

        hierarchyInstance.setActiveTabName(tabName);
        provider.selectTab();
    }

    void selectNode(MenuInstance menuInstance, String nodeKey) {

        HierarchyInstance hierarchyInstance = getHierarchyForMenu(menuInstance);

        if (hierarchyInstance == null)
            return;

        HierarchyTabProvider activeProvider = resolveActiveProvider(hierarchyInstance);

        if (activeProvider != null)
            activeProvider.selectNode(nodeKey);
    }

    void toggleNode(MenuInstance menuInstance, String nodeKey) {

        HierarchyInstance hierarchyInstance = getHierarchyForMenu(menuInstance);

        if (hierarchyInstance != null)
            hierarchyInstance.toggleExpanded(nodeKey);
    }

    // Utility \\

    private HierarchyInstance getHierarchyForMenu(MenuInstance menuInstance) {

        for (int i = 0; i < openHierarchies.size(); i++)
            if (openHierarchies.get(i).getMenu() == menuInstance)
                return openHierarchies.get(i);

        return null;
    }

    private HierarchyTabProvider resolveActiveProvider(HierarchyInstance hierarchyInstance) {

        HierarchyTabProvider provider = hierarchyInstance.getActiveTabName() != null
                ? tabName2HierarchyTabProvider.get(hierarchyInstance.getActiveTabName())
                : null;

        if (provider != null || tabName2HierarchyTabProvider.isEmpty())
            return provider;

        provider = tabName2HierarchyTabProvider.values().iterator().next();
        hierarchyInstance.setActiveTabName(provider.getTabName());

        return provider;
    }
}
