package editor.bootstrap.filemenupipeline.filemenumanager;

import application.bootstrap.menupipeline.menumanager.ElementHitSystem;
import application.kernel.windowpipeline.window.WindowInstance;
import editor.bootstrap.filemenupipeline.FileMenuSetting;
import editor.bootstrap.filemenupipeline.filemenu.FileMenuProvider;
import editor.bootstrap.filemenupipeline.filemenu.FileMenuTableStruct;
import editor.bootstrap.filemenupipeline.util.FileMenuAction;
import editor.bootstrap.tabpipeline.activewindowmanager.ActiveWindowManager;
import engine.root.ManagerPackage;
import it.unimi.dsi.fastutil.objects.Object2ObjectOpenHashMap;

public class FileMenuManager extends ManagerPackage {

    /*
     * Resolves which window the editor's File and Edit menus act on: the tool
     * ActiveWindowManager names worked in last among those that take file
     * actions, so activating one that takes none, the Properties tab among
     * them, keeps the target and a menu item always reaches the tool worked
     * in. Each action runs the
     * method the tool's table names on the tool's own window, through the
     * route its shortcuts take, inside its crash boundary. Every tool opens
     * itself here for as long as it lives, through openWindow() and
     * closeWindow(), the one pair that owns them; its table's methods are
     * resolved as it opens, so a bad one fails there.
     */

    // Internal
    private ActiveWindowManager activeWindowManager;
    private ElementHitSystem elementHitSystem;

    // Windows
    private Object2ObjectOpenHashMap<WindowInstance, FileMenuProvider> window2Provider;

    // Internal \\

    @Override
    protected void create() {

        // Windows
        this.window2Provider = new Object2ObjectOpenHashMap<>();
    }

    @Override
    protected void get() {

        this.activeWindowManager = get(ActiveWindowManager.class);
        this.elementHitSystem = get(ElementHitSystem.class);
    }

    // Windows \\

    public void openWindow(WindowInstance windowInstance, FileMenuProvider provider) {

        FileMenuTableStruct fileMenuTableStruct = provider.getFileMenuTable();

        for (FileMenuAction action : FileMenuAction.VALUES)
            if (fileMenuTableStruct.takes(action))
                elementHitSystem
                        .verifyAction(fileMenuTableStruct.getActionClass(), fileMenuTableStruct.getMethod(action));

        window2Provider.put(windowInstance, provider);
    }

    public void closeWindow(WindowInstance windowInstance) {
        window2Provider.remove(windowInstance);
    }

    // Actions \\

    public void run(FileMenuAction action) {

        if (!takes(action))
            return;

        WindowInstance targetWindowInstance = getTargetWindow();
        FileMenuTableStruct fileMenuTableStruct = window2Provider.get(targetWindowInstance).getFileMenuTable();

        elementHitSystem.executeAction(
                fileMenuTableStruct.getActionClass(),
                fileMenuTableStruct.getMethod(action),
                fileMenuTableStruct.getArg(action),
                targetWindowInstance);
    }

    public WindowInstance getTargetWindow() {
        return activeWindowManager.findRecent(window2Provider);
    }

    // Accessible \\

    public boolean takes(FileMenuAction action) {

        WindowInstance targetWindowInstance = getTargetWindow();

        return targetWindowInstance != null
                && window2Provider.get(targetWindowInstance).getFileMenuTable().takes(action);
    }

    public String getTargetTitle() {

        String title = activeWindowManager.getWindowTitle(getTargetWindow());

        return title != null ? title : FileMenuSetting.FILE_MENU_NO_TARGET;
    }

    public String nameItem(FileMenuAction action) {

        String name = FileMenuSetting.FILE_MENU_NAMES[action.ordinal()];

        return takes(action) ? activeWindowManager.nameContext(name, getTargetWindow()) : name;
    }
}
