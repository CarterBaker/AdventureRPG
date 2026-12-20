package editor.bootstrap.tabpipeline.layoutmanager;

import java.io.File;

import application.kernel.windowpipeline.window.WindowInstance;
import application.kernel.windowpipeline.windowmanager.WindowManager;
import editor.bootstrap.tabpipeline.TabSetting;
import editor.bootstrap.tabpipeline.docklayoutsystem.DockLayoutSystem;
import editor.bootstrap.tabpipeline.docknode.DockNodeStruct;
import editor.bootstrap.tabpipeline.tab.TabHandle;
import editor.bootstrap.tabpipeline.tabmanager.TabManager;
import engine.root.BranchPackage;
import engine.util.arpg.ArpgArrayStruct;
import engine.util.arpg.ArpgObjectStruct;
import engine.util.arpg.ArpgUtility;
import it.unimi.dsi.fastutil.objects.Object2ObjectMap;
import it.unimi.dsi.fastutil.objects.ObjectArrayList;

public class LayoutSaveBranch extends BranchPackage {

    /*
     * Captures the editor's current arrangement as an ARPG layout and writes it to
     * disk. Every open tab is listed once by id, every OS window records its
     * dock tree with each leaf listing its stack by those ids and naming the
     * one shown, and secondary windows also record their screen position and
     * size. The file is written whole or not at all, and a write that fails
     * is logged and leaves the file on disk as it was.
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

    boolean save(File layoutFile) {

        ArpgObjectStruct layoutArpg = new ArpgObjectStruct();

        layoutArpg.add(TabSetting.LAYOUT_KEY_TABS, buildTabs());
        layoutArpg.add(TabSetting.LAYOUT_KEY_WINDOWS, buildWindows());

        return ArpgUtility.tryWriteObject(layoutFile, layoutArpg);
    }

    // Build \\

    private ArpgArrayStruct buildTabs() {

        ArpgArrayStruct tabsArpg = new ArpgArrayStruct();
        ObjectArrayList<TabHandle> openTabs = tabManager.getOpenTabs();

        for (int i = 0; i < openTabs.size(); i++) {

            TabHandle tabHandle = openTabs.get(i);
            ArpgObjectStruct tabArpg = new ArpgObjectStruct();

            tabArpg.addProperty(TabSetting.LAYOUT_KEY_ID, tabHandle.getTabID());
            tabArpg.addProperty(TabSetting.LAYOUT_KEY_BASE_TITLE, tabHandle.getTabData().getBaseTitle());
            tabArpg.addProperty(TabSetting.LAYOUT_KEY_CONTENT_CLASS, tabHandle.getContentContextClass().getName());
            tabsArpg.add(tabArpg);
        }

        return tabsArpg;
    }

    private ArpgArrayStruct buildWindows() {

        ArpgArrayStruct windowsArpg = new ArpgArrayStruct();

        for (Object2ObjectMap.Entry<WindowInstance, DockNodeStruct> entry : dockLayoutSystem.getRoots()
                .object2ObjectEntrySet()) {

            if (entry.getValue() == null)
                continue;

            windowsArpg.add(buildWindow(entry.getKey(), entry.getValue()));
        }

        return windowsArpg;
    }

    private ArpgObjectStruct buildWindow(WindowInstance osWindowInstance, DockNodeStruct rootDockNodeStruct) {

        ArpgObjectStruct windowArpg = new ArpgObjectStruct();
        boolean isMain = osWindowInstance == windowManager.getMainWindow();

        windowArpg.addProperty(TabSetting.LAYOUT_KEY_IS_MAIN, isMain);

        if (!isMain) {
            windowArpg.addProperty(TabSetting.LAYOUT_KEY_SCREEN_X, (int) osWindowInstance.getScreenX());
            windowArpg.addProperty(TabSetting.LAYOUT_KEY_SCREEN_Y, (int) osWindowInstance.getScreenY());
            windowArpg.addProperty(TabSetting.LAYOUT_KEY_WIDTH, osWindowInstance.getWidth());
            windowArpg.addProperty(TabSetting.LAYOUT_KEY_HEIGHT, osWindowInstance.getHeight());
        }

        windowArpg.add(TabSetting.LAYOUT_KEY_NODE, buildNode(rootDockNodeStruct));

        return windowArpg;
    }

    private ArpgObjectStruct buildNode(DockNodeStruct dockNodeStruct) {

        ArpgObjectStruct nodeArpg = new ArpgObjectStruct();

        nodeArpg.addProperty(TabSetting.LAYOUT_KEY_SPLIT, dockNodeStruct.isSplit());

        if (!dockNodeStruct.isSplit()) {
            nodeArpg.addProperty(TabSetting.LAYOUT_KEY_TAB, dockNodeStruct.getActiveTab().getTabID());
            nodeArpg.add(TabSetting.LAYOUT_KEY_TABS, buildStack(dockNodeStruct.getTabs()));
            return nodeArpg;
        }

        nodeArpg.addProperty(TabSetting.LAYOUT_KEY_SPLIT_HORIZONTAL, dockNodeStruct.isSplitHorizontal());
        nodeArpg.addProperty(TabSetting.LAYOUT_KEY_RATIO, dockNodeStruct.getRatio());
        nodeArpg.add(TabSetting.LAYOUT_KEY_FIRST, buildNode(dockNodeStruct.getFirst()));
        nodeArpg.add(TabSetting.LAYOUT_KEY_SECOND, buildNode(dockNodeStruct.getSecond()));

        return nodeArpg;
    }

    private ArpgArrayStruct buildStack(ObjectArrayList<TabHandle> tabs) {

        ArpgArrayStruct stackArpg = new ArpgArrayStruct();

        for (int i = 0; i < tabs.size(); i++)
            stackArpg.add(tabs.get(i).getTabID());

        return stackArpg;
    }
}
