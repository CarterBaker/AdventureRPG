package editor.bootstrap.tabpipeline.activewindowmanager;

import application.kernel.windowpipeline.window.WindowInstance;
import application.kernel.windowpipeline.windowmanager.WindowManager;
import editor.bootstrap.tabpipeline.TabSetting;
import editor.bootstrap.tabpipeline.tab.TabHandle;
import editor.bootstrap.tabpipeline.tabmanager.TabManager;
import engine.root.ManagerPackage;
import it.unimi.dsi.fastutil.objects.Object2ObjectOpenHashMap;
import it.unimi.dsi.fastutil.objects.ObjectArrayList;

public class ActiveWindowManager extends ManagerPackage {

    /*
     * The one owner of the editor's active window: the tab content window
     * focused last, through its own view or its tab's chrome, taken the
     * moment WindowManager hands it the focus so the press that made it
     * active acts on it in the same frame. Focusing a window no tab holds,
     * the menu bar or the bare dock among them, keeps it. Every tab's content
     * window joins the recency list as it opens and leaves it as it closes,
     * through openWindow() and closeWindow(), the one pair that owns them;
     * activating a window moves it to the front. Whatever acts on the window
     * worked in last, the File and Edit menus, the Tools tab, the Properties
     * tab, the shortcuts and the hint bar, reads it here, filtered to the
     * windows it takes through findRecent(), so none keeps a copy. A move of
     * the active window moves the revision. Whatever acts on a window other
     * than its own names it the one way, through nameContext(): its text
     * followed by the window's tab title in parentheses, so the File and Edit
     * menus and every shared tab always say what they are working on.
     */

    // Internal
    private WindowManager windowManager;
    private TabManager tabManager;

    // Windows
    private ObjectArrayList<WindowInstance> recentWindows;

    // Active
    private WindowInstance activeWindowInstance;
    private int revision;

    // Internal \\

    @Override
    protected void create() {

        // Windows
        this.recentWindows = new ObjectArrayList<>();
    }

    @Override
    protected void get() {

        this.windowManager = get(WindowManager.class);
        this.tabManager = get(TabManager.class);
        windowManager.setFocusListener(this::activate);
    }

    // Windows \\

    public void openWindow(WindowInstance windowInstance) {
        if (!recentWindows.contains(windowInstance))
            recentWindows.add(windowInstance);
    }

    public void closeWindow(WindowInstance windowInstance) {

        recentWindows.remove(windowInstance);

        if (activeWindowInstance != windowInstance)
            return;

        this.activeWindowInstance = null;
        revision++;
    }

    // Active \\

    private void activate(WindowInstance focusedWindowInstance) {

        WindowInstance windowInstance = tabManager.resolveContentWindow(focusedWindowInstance);

        if (windowInstance == activeWindowInstance || !recentWindows.contains(windowInstance))
            return;

        recentWindows.remove(windowInstance);
        recentWindows.add(0, windowInstance);
        this.activeWindowInstance = windowInstance;
        revision++;
    }

    // Accessible \\

    public WindowInstance getActiveWindow() {
        return activeWindowInstance;
    }

    public boolean isActive(WindowInstance windowInstance) {
        return windowInstance != null && windowInstance == activeWindowInstance;
    }

    public WindowInstance findRecent(Object2ObjectOpenHashMap<WindowInstance, ?> windows) {

        for (int i = 0; i < recentWindows.size(); i++)
            if (windows.containsKey(recentWindows.get(i)))
                return recentWindows.get(i);

        return null;
    }

    public WindowInstance findRecent(Class<?> firstKind, Class<?> secondKind) {

        for (int i = 0; i < recentWindows.size(); i++) {

            WindowInstance windowInstance = recentWindows.get(i);

            if (firstKind.isInstance(windowInstance.getContext()) || secondKind.isInstance(windowInstance.getContext()))
                return windowInstance;
        }

        return null;
    }

    public int getRevision() {
        return revision;
    }

    public String getWindowTitle(WindowInstance windowInstance) {

        TabHandle tabHandle = windowInstance != null ? tabManager.getTabHandleForContentWindow(windowInstance) : null;

        return tabHandle != null ? tabHandle.getBaseTitle() : null;
    }

    public String nameContext(String text, WindowInstance windowInstance) {

        String title = getWindowTitle(windowInstance);

        if (title == null || title.equals(text))
            return text;

        return text + TabSetting.CONTEXT_OPEN + title + TabSetting.CONTEXT_CLOSE;
    }
}
