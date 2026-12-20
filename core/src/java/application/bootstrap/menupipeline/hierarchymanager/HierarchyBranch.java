package application.bootstrap.menupipeline.hierarchymanager;

import application.bootstrap.menupipeline.menu.MenuInstance;
import engine.root.BranchPackage;

public class HierarchyBranch extends BranchPackage {

    /*
     * Menu event handlers for hierarchy panels. The clicked menu identifies the panel and the argument is the tab name
     * or node key.
     */

    // Internal
    private HierarchyManager hierarchyManager;

    // Internal \\

    @Override
    protected void get() {
        this.hierarchyManager = get(HierarchyManager.class);
    }

    // Events \\

    public void selectTab(String tabName, MenuInstance menuInstance) {
        hierarchyManager.selectTab(menuInstance, tabName);
    }

    public void selectNode(String nodeKey, MenuInstance menuInstance) {
        hierarchyManager.selectNode(menuInstance, nodeKey);
    }

    public void toggleNode(String nodeKey, MenuInstance menuInstance) {
        hierarchyManager.toggleNode(menuInstance, nodeKey);
    }
}
