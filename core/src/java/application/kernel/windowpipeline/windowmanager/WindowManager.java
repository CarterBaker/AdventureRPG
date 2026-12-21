package application.kernel.windowpipeline.windowmanager;

import application.kernel.windowpipeline.window.WindowData;
import application.kernel.windowpipeline.window.WindowInstance;
import engine.input.Input;
import engine.root.ContextPackage;
import engine.root.EngineSetting;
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
        void onWindowFocused(WindowInstance windowInstance);
    }

    // Window
    private ObjectArrayList<WindowInstance> windows;
    private ObjectArrayList<WindowInstance> hoveredWindows;
    private WindowInstance mainWindowInstance;
    private WindowInstance focusedWindowInstance;
    private WindowInstance renderWindowInstance;
    private WindowInstance contextWindowInstance;
    private WindowInstance capturedWindowInstance;
    private FocusListener focusListener;
    private int nextWindowID;
    private int nextZOrder;

    // Scratch
    private float[] cursorPosScratch;

    @Override
    protected void create() {

        // Values
        this.hoveredWindows = new ObjectArrayList<>();
        this.nextZOrder = 1;
        this.cursorPosScratch = new float[EngineSetting.VECTOR2_COMPONENT_COUNT];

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

    private long effectiveArea(WindowInstance windowInstance) {
        return windowInstance.hasNativeHandle()
                ? (long) windowInstance.getWidth() * windowInstance.getHeight()
                : (long) windowInstance.getCompositeW() * (long) windowInstance.getCompositeH();
    }

    // Registration \\

    public void registerMainWindow(WindowInstance windowInstance) {

        verifyWindowRegistration(windowInstance, true);
        this.mainWindowInstance = windowInstance;
        this.focusedWindowInstance = windowInstance;
        registerWindow(windowInstance);
    }

    public void registerDetachedWindow(WindowInstance windowInstance) {

        verifyWindowRegistration(windowInstance, false);
        registerWindow(windowInstance);
    }

    public <T extends ContextPackage> WindowInstance openWindow(String title, Class<T> contextClass) {

        WindowData windowData =
                new WindowData(issueWindowID(), mainWindowInstance.getWidth(), mainWindowInstance.getHeight(), title);
        WindowInstance windowInstance = create(WindowInstance.class);

        windowInstance.constructor(windowData);
        registerDetachedWindow(windowInstance);
        internal.createContext(contextClass, windowInstance);

        return windowInstance;
    }

    public WindowInstance createLogicalWindow(String title, WindowInstance compositeTargetWindowInstance) {

        if (compositeTargetWindowInstance == null)
            throwException("Cannot create logical window without a composite target.");

        WindowData windowData = new WindowData(
                issueWindowID(),
                compositeTargetWindowInstance.getWidth(),
                compositeTargetWindowInstance.getHeight(),
                title,
                false);
        WindowInstance windowInstance = create(WindowInstance.class);

        windowInstance.constructor(windowData);
        windowInstance.setCompositeTarget(compositeTargetWindowInstance);
        registerDetachedWindow(windowInstance);

        return windowInstance;
    }

    private void registerWindow(WindowInstance windowInstance) {

        windows.add(windowInstance);

        if (windowInstance.getWindowData().shouldCreateOSWindow())
            internal.windowPlatform.openWindow(windowInstance);
    }

    public void removeWindow(WindowInstance windowInstance) {

        windows.remove(windowInstance);
        hoveredWindows.remove(windowInstance);

        if (focusedWindowInstance == windowInstance)
            focusedWindowInstance = null;
    }

    // Identity \\

    public int issueWindowID() {
        return nextWindowID++;
    }

    // Z-Order \\

    public void bringToFront(WindowInstance windowInstance) {
        windowInstance.setZOrder(nextZOrder++);
    }

    public boolean isFrontmost(WindowInstance windowInstance) {

        WindowInstance glWindowInstance = windowInstance.getGLWindow();

        for (int i = 0; i < windows.size(); i++) {
            WindowInstance otherWindowInstance = windows.get(i);

            if (otherWindowInstance.getGLWindow() == glWindowInstance
                    && otherWindowInstance.getZOrder() > windowInstance.getZOrder())
                return false;
        }

        return true;
    }

    // Render / context frame tracking \\

    public void beginRenderWindow(WindowInstance windowInstance) {
        this.renderWindowInstance = windowInstance;
    }

    public void endRenderWindow() {
        this.renderWindowInstance = null;
    }

    public void beginContextWindow(WindowInstance windowInstance) {
        this.contextWindowInstance = windowInstance;
    }

    public void endContextWindow() {
        this.contextWindowInstance = null;
    }

    public WindowInstance enterGLContext(WindowInstance windowInstance) {

        WindowInstance previousWindowInstance = contextWindowInstance;

        internal.windowPlatform.makeContextCurrent(windowInstance.getGLWindow());

        return previousWindowInstance;
    }

    public void exitGLContext(WindowInstance windowInstance) {
        if (windowInstance != null)
            internal.windowPlatform.makeContextCurrent(windowInstance.getGLWindow());
        else
            internal.windowPlatform.restoreMainContext();
    }

    // Capture \\

    public void captureLockWindow(WindowInstance windowInstance) {
        this.capturedWindowInstance = windowInstance;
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

    public void setFocusedWindow(WindowInstance windowInstance) {

        if (focusedWindowInstance == windowInstance)
            return;

        this.focusedWindowInstance = windowInstance;

        if (focusListener != null && windowInstance != null)
            focusListener.onWindowFocused(windowInstance);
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

    public void reparentWindow(WindowInstance windowWindowInstance, WindowInstance newParentWindowInstance) {

        WindowInstance previousGLWindowInstance = windowWindowInstance.getGLWindow();

        windowWindowInstance.setCompositeTarget(newParentWindowInstance);
        windowWindowInstance.migrateRenderResources(previousGLWindowInstance);
    }

    public void placeOsWindow(WindowInstance windowInstance, int screenX, int screenY, int width, int height) {

        if (windowInstance == null || !windowInstance.hasNativeHandle())
            throwException("Cannot place a window that has no OS window.");

        internal.windowPlatform.placeWindow(windowInstance, screenX, screenY, width, height);
    }

    // Validation \\

    private void verifyWindowRegistration(WindowInstance windowInstance, boolean isMain) {

        if (windowInstance == null)
            throwException("Cannot register null window.");

        int id = windowInstance.getWindowID();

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

    public void destroyOsWindow(WindowInstance windowInstance) {

        if (windowInstance == null || windowInstance == mainWindowInstance || !windowInstance.hasNativeHandle())
            return;

        internal.windowPlatform.makeContextCurrent(windowInstance);
        windowInstance.dispose();
        internal.windowPlatform.destroyWindow(windowInstance);
        internal.windowPlatform.restoreMainContext();
    }
}