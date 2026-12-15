package application.kernel.windowpipeline.windowmanager;

import application.kernel.windowpipeline.window.WindowData;
import application.kernel.windowpipeline.window.WindowInstance;
import engine.input.Input;
import engine.root.ContextPackage;
import engine.root.EngineUtility;
import engine.root.ManagerPackage;
import it.unimi.dsi.fastutil.objects.ObjectArrayList;

public class WindowManager extends ManagerPackage {

    /*
     * Owns every engine window and rebuilds the hovered window list each frame,
     * sorted by zOrder then area, locating logical windows through their OS
     * window's own input. An OS window is hovered only while the platform
     * reports it uppermost under the cursor, so OS windows stacked over one
     * another never share it. Focus changes only through setFocusedWindow(),
     * which tells the focus listener, when one is set, of every window that
     * takes the focus.
     */

    @FunctionalInterface
    public interface FocusListener {
        void onWindowFocused(WindowInstance window);
    }

    private ObjectArrayList<WindowInstance> windows;
    private final ObjectArrayList<WindowInstance> hoveredWindows = new ObjectArrayList<>();
    private WindowInstance mainWindowInstance;
    private WindowInstance focusedWindowInstance;
    private WindowInstance renderWindowInstance;
    private WindowInstance contextWindowInstance;
    private WindowInstance capturedWindowInstance;
    private FocusListener focusListener;

    private int nextWindowID;
    private int nextZOrder = 1;

    private final float[] cursorPosScratch = new float[2];

    @Override
    protected void create() {

        this.windows = new ObjectArrayList<>();
        this.nextWindowID = 1;
    }

    @Override
    protected void awake() {
        EngineUtility.assignWindowManager(this);
    }

    @Override
    protected void update() {

        syncHoveredWindows();

        for (int i = windows.size() - 1; i >= 0; i--) {

            WindowInstance windowInstance = windows.get(i);

            if (!internal.windowPlatform.shouldClose(windowInstance))
                continue;

            destroyOsWindow(windowInstance);
            i = Math.min(i, windows.size());
        }
    }

    @Override
    protected void dispose() {

        ObjectArrayList<WindowInstance> snapshot = new ObjectArrayList<>(windows);

        for (int i = snapshot.size() - 1; i >= 0; i--)
            destroyOsWindow(snapshot.get(i));
    }

    private void syncHoveredWindows() {

        hoveredWindows.clear();

        if (capturedWindowInstance != null) {
            hoveredWindows.add(capturedWindowInstance);
            internal.windowPlatform.syncInputForWindow(capturedWindowInstance.getGLWindow());
            return;
        }

        for (int i = 0; i < windows.size(); i++) {

            WindowInstance windowInstance = windows.get(i);

            if (!windowInstance.hasNativeHandle())
                continue;

            internal.windowPlatform.getCursorPos(windowInstance, cursorPosScratch);
            internal.windowPlatform.syncInputForWindow(windowInstance);

            float lx = cursorPosScratch[0];
            float ly = cursorPosScratch[1];

            if (lx < 0 || lx >= windowInstance.getWidth() || ly < 0 || ly >= windowInstance.getHeight())
                continue;

            if (!internal.windowPlatform.isWindowHovered(windowInstance))
                continue;

            hoveredWindows.add(windowInstance);

            Input windowInput = internal.windowPlatform.getInputForWindow(windowInstance);
            float mx = windowInput.getMouseX();
            float my = windowInput.getMouseY();

            for (int j = 0; j < windows.size(); j++) {
                WindowInstance logicalWindowInstance = windows.get(j);

                if (logicalWindowInstance.hasNativeHandle())
                    continue;

                if (!logicalWindowInstance.hasCompositeRect())
                    continue;

                if (logicalWindowInstance.getCompositeTarget() != windowInstance)
                    continue;

                if (logicalWindowInstance.acceptsInputAt(mx, my))
                    hoveredWindows.add(logicalWindowInstance);
            }
        }

        hoveredWindows.sort((a, b) -> {
            int zCmp = b.getZOrder() - a.getZOrder();

            if (zCmp != 0)
                return zCmp;

            return Long.compare(effectiveArea(a), effectiveArea(b));
        });
    }

    private long effectiveArea(WindowInstance w) {
        return w.hasNativeHandle()
                ? (long) w.getWidth() * w.getHeight()
                : (long) w.getCompositeW() * (long) w.getCompositeH();
    }

    // Registration \\

    public void registerMainWindow(WindowInstance window) {

        verifyWindowRegistration(window, true);
        this.mainWindowInstance = window;
        this.focusedWindowInstance = window;
        registerWindow(window);
    }

    public void registerDetachedWindow(WindowInstance window) {

        verifyWindowRegistration(window, false);
        registerWindow(window);
    }

    public <T extends ContextPackage> WindowInstance openWindow(String title, Class<T> contextClass) {

        WindowData windowData = new WindowData(issueWindowID(), mainWindowInstance.getWidth(), mainWindowInstance.getHeight(), title);
        WindowInstance windowInstance = create(WindowInstance.class);

        windowInstance.constructor(windowData);
        registerDetachedWindow(windowInstance);
        internal.createContext(contextClass, windowInstance);

        return windowInstance;
    }

    public WindowInstance createLogicalWindow(String title, WindowInstance compositeTarget) {

        if (compositeTarget == null)
            throwException("Cannot create logical window without a composite target.");

        WindowData windowData = new WindowData(
                issueWindowID(),
                compositeTarget.getWidth(),
                compositeTarget.getHeight(),
                title,
                false);
        WindowInstance windowInstance = create(WindowInstance.class);

        windowInstance.constructor(windowData);
        windowInstance.setCompositeTarget(compositeTarget);
        registerDetachedWindow(windowInstance);

        return windowInstance;
    }

    private void registerWindow(WindowInstance window) {

        windows.add(window);

        if (window.getWindowData().shouldCreateOSWindow())
            internal.windowPlatform.openWindow(window);
    }

    public void removeWindow(WindowInstance window) {

        windows.remove(window);
        hoveredWindows.remove(window);

        if (focusedWindowInstance == window)
            focusedWindowInstance = null;
    }

    // Identity \\

    public int issueWindowID() {
        return nextWindowID++;
    }

    // Z-Order \\

    public void bringToFront(WindowInstance window) {
        window.setZOrder(nextZOrder++);
    }

    public boolean isFrontmost(WindowInstance window) {

        WindowInstance glWindowInstance = window.getGLWindow();

        for (int i = 0; i < windows.size(); i++) {
            WindowInstance otherWindowInstance = windows.get(i);

            if (otherWindowInstance.getGLWindow() == glWindowInstance && otherWindowInstance.getZOrder() > window.getZOrder())
                return false;
        }

        return true;
    }

    // Render / context frame tracking \\

    public void beginRenderWindow(WindowInstance window) {
        this.renderWindowInstance = window;
    }

    public void endRenderWindow() {
        this.renderWindowInstance = null;
    }

    public void beginContextWindow(WindowInstance window) {
        this.contextWindowInstance = window;
    }

    public void endContextWindow() {
        this.contextWindowInstance = null;
    }

    public WindowInstance enterGLContext(WindowInstance window) {

        WindowInstance previousWindowInstance = contextWindowInstance;

        internal.windowPlatform.makeContextCurrent(window.getGLWindow());

        return previousWindowInstance;
    }

    public void exitGLContext(WindowInstance previous) {
        if (previous != null)
            internal.windowPlatform.makeContextCurrent(previous.getGLWindow());
        else
            internal.windowPlatform.restoreMainContext();
    }

    // Capture \\

    public void captureLockWindow(WindowInstance window) {
        this.capturedWindowInstance = window;
    }

    public void releaseCaptureLock() {
        this.capturedWindowInstance = null;
    }

    // Accessors \\

    public WindowInstance getMainWindow() {
        return mainWindowInstance;
    }

    public WindowInstance getFocusedWindow() {
        return focusedWindowInstance;
    }

    public WindowInstance getRenderWindow() {
        return renderWindowInstance;
    }

    public WindowInstance getContextWindow() {
        return contextWindowInstance;
    }

    public WindowInstance getCapturedWindow() {
        return capturedWindowInstance;
    }

    public void setFocusedWindow(WindowInstance window) {

        if (focusedWindowInstance == window)
            return;

        this.focusedWindowInstance = window;

        if (focusListener != null && window != null)
            focusListener.onWindowFocused(window);
    }

    public void setFocusListener(FocusListener listener) {
        this.focusListener = listener;
    }

    public WindowInstance getHoveredWindow() {
        return hoveredWindows.isEmpty() ? null : hoveredWindows.get(0);
    }

    public ObjectArrayList<WindowInstance> getHoveredWindows() {
        return hoveredWindows;
    }

    public ObjectArrayList<WindowInstance> getWindows() {
        return windows;
    }

    public boolean hasMainWindow() {
        return mainWindowInstance != null;
    }

    public void reparentWindow(WindowInstance window, WindowInstance newParent) {

        WindowInstance previousGLWindowInstance = window.getGLWindow();

        window.setCompositeTarget(newParent);
        window.migrateRenderResources(previousGLWindowInstance);
    }

    public void placeOsWindow(WindowInstance window, int screenX, int screenY, int width, int height) {

        if (window == null || !window.hasNativeHandle())
            throwException("Cannot place a window that has no OS window.");

        internal.windowPlatform.placeWindow(window, screenX, screenY, width, height);
    }

    // Validation \\

    private void verifyWindowRegistration(WindowInstance window, boolean isMain) {

        if (window == null)
            throwException("Cannot register null window.");

        int id = window.getWindowID();

        if (isMain && id != 0)
            throwException("Main window must use window ID 0. Received: " + id);

        if (!isMain && id == 0)
            throwException("Detached windows must not use window ID 0.");

        if (hasWindowID(id))
            throwException("Window ID already registered: " + id);
    }

    private boolean hasWindowID(int id) {

        for (int i = 0; i < windows.size(); i++)
            if (windows.get(i).getWindowID() == id)
                return true;

        return false;
    }

    public void destroyOsWindow(WindowInstance window) {

        if (window == null || window == mainWindowInstance || !window.hasNativeHandle())
            return;

        internal.windowPlatform.makeContextCurrent(window);
        window.dispose();
        internal.windowPlatform.destroyWindow(window);
        internal.windowPlatform.restoreMainContext();
    }
}