package application.kernel.windowpipeline.window;

import application.bootstrap.geometrypipeline.vaomanager.VAOManager;
import application.bootstrap.menupipeline.menulist.MenuListHandle;
import application.bootstrap.menupipeline.menumanager.MenuManager;
import application.bootstrap.renderpipeline.render.RenderQueueHandle;
import application.bootstrap.renderpipeline.rendermanager.RenderManager;
import application.kernel.inputpipeline.inputmanager.InputManager;
import application.kernel.windowpipeline.windowmanager.WindowManager;
import engine.assets.camera.CameraInstance;
import engine.assets.camera.OrthographicCameraInstance;
import engine.root.ContextPackage;
import engine.root.EngineSetting;
import engine.root.InstancePackage;
import it.unimi.dsi.fastutil.objects.ObjectArrayList;

public class WindowInstance extends InstancePackage {

    /*
     * Runtime window wrapper. Pairs with a context and owns its render queue
     * and menu list. Logical windows (tabs) have no native handle and composite
     * onto an OS window through a target and rect. zOrder decides both draw
     * order and hit priority. dispose() is the one teardown for every OS and
     * logical window: the windows composited onto it go first, then its
     * context releases what its systems registered, then the cursor capture,
     * menus and render resources it held, before the dispose listener fires.
     * A window given a fixed render size renders at that size wherever it is
     * placed, shown fitted into its rect at its own aspect. A logical window
     * withdrawn from its OS window, or never yet placed on it, draws nothing
     * and takes no input until it is placed.
     */

    // Data
    private WindowData windowData;
    private long nativeHandle;

    // Render Queue
    private RenderQueueHandle renderQueueHandle;

    // Menu List
    private MenuListHandle menuListHandle;

    // Context
    private ContextPackage context;

    // Cameras
    private CameraInstance activeCameraInstance;
    private OrthographicCameraInstance orthographicCameraInstance;

    // Composite Routing
    private WindowInstance compositeTargetWindowInstance;
    private final ObjectArrayList<WindowInstance> children = new ObjectArrayList<>();
    private float compositeX;
    private float compositeY;
    private float compositeW;
    private float compositeH;
    private boolean compositeRect;

    // Placement
    private float placedX;
    private float placedY;
    private float placedW;
    private float placedH;
    private boolean placed;
    private int fixedRenderWidth;
    private int fixedRenderHeight;

    // Input Region
    private float inputX;
    private float inputY;
    private float inputW;
    private float inputH;
    private boolean inputRect;

    // Draw / hit-test order
    private int zOrder;

    // Screen Position
    private float screenX;
    private float screenY;

    // Capture Eligibility
    private boolean captureEligible = true;

    // Focus-Independent Input
    private boolean focusIndependent;

    // Disposal
    private Runnable disposeListener;

    // Internal
    private RenderManager renderManager;
    private VAOManager vaoManager;
    private WindowManager windowManager;
    private InputManager inputManager;
    private MenuManager menuManager;

    // Internal \\

    public void constructor(WindowData windowData) {

        this.windowData = windowData;

        this.activeCameraInstance = internal.createCamera(
                internal.settings.FOV,
                windowData.getWidth(),
                windowData.getHeight());

        this.orthographicCameraInstance = internal.createOrthographicCamera(
                windowData.getWidth(),
                windowData.getHeight());
    }

    @Override
    protected void get() {

        this.renderManager = get(RenderManager.class);
        this.vaoManager = get(VAOManager.class);
        this.windowManager = get(WindowManager.class);
        this.inputManager = get(InputManager.class);
        this.menuManager = get(MenuManager.class);
    }

    @Override
    protected void awake() {

        this.renderQueueHandle = create(RenderQueueHandle.class);
        this.renderQueueHandle.constructor();

        this.menuListHandle = create(MenuListHandle.class);
        this.menuListHandle.constructor();
    }

    // Context \\

    public ContextPackage getContext() {
        return context;
    }

    public void setContext(ContextPackage context) {
        this.context = context;
    }

    public boolean hasContext() {
        return context != null;
    }

    // Native Handle \\

    public long getNativeHandle() {
        return nativeHandle;
    }

    public void setNativeHandle(long nativeHandle) {
        this.nativeHandle = nativeHandle;
    }

    public boolean hasNativeHandle() {
        return nativeHandle != 0L;
    }

    // Composite Routing \\

    public WindowInstance getCompositeTarget() {
        return compositeTargetWindowInstance;
    }

    public void setCompositeTarget(WindowInstance compositeTargetWindowInstance) {

        if (this.compositeTargetWindowInstance != null)
            this.compositeTargetWindowInstance.children.remove(this);

        this.compositeTargetWindowInstance = compositeTargetWindowInstance;

        if (compositeTargetWindowInstance != null)
            compositeTargetWindowInstance.children.add(this);
    }

    public boolean hasCompositeTarget() {
        return compositeTargetWindowInstance != null;
    }

    public void place(float x, float y, float w, float h) {

        this.placedX = x;
        this.placedY = y;
        this.placedW = w;
        this.placedH = h;
        this.placed = true;

        if (!hasFixedRenderSize()) {
            setCompositeRect(x, y, w, h);
            resize((int) w, (int) h);
            renderManager.resizeWindowResources(this);
            return;
        }

        float scale = Math.min(w / fixedRenderWidth, h / fixedRenderHeight);
        float fittedW = fixedRenderWidth * scale;
        float fittedH = fixedRenderHeight * scale;

        setCompositeRect(x + (w - fittedW) * EngineSetting.HALF, y + (h - fittedH) * EngineSetting.HALF, fittedW, fittedH);
        resize(fixedRenderWidth, fixedRenderHeight);
        renderManager.resizeWindowResources(this);
    }

    public boolean isPlacedAt(float x, float y, float w, float h) {
        return placed && placedX == x && placedY == y && placedW == w && placedH == h;
    }

    public void withdraw() {

        this.placed = false;
        clearCompositeRect();
    }

    public boolean isWithdrawn() {
        return hasCompositeTarget() && !compositeRect;
    }

    // Fixed Render Size \\

    public void setFixedRenderSize(int width, int height) {

        this.fixedRenderWidth = width;
        this.fixedRenderHeight = height;

        if (placed)
            place(placedX, placedY, placedW, placedH);
    }

    public void clearFixedRenderSize() {
        setFixedRenderSize(0, 0);
    }

    public boolean hasFixedRenderSize() {
        return fixedRenderWidth > 0 && fixedRenderHeight > 0;
    }

    public void setCompositeRect(float x, float y, float w, float h) {

        this.compositeX = x;
        this.compositeY = y;
        this.compositeW = w;
        this.compositeH = h;
        this.compositeRect = true;
    }

    public void clearCompositeRect() {
        this.compositeRect = false;
    }

    public boolean hasCompositeRect() {
        return compositeRect;
    }

    public float getCompositeX() {
        return compositeX;
    }

    public float getCompositeY() {
        return compositeY;
    }

    public float getCompositeW() {
        return compositeW;
    }

    public float getCompositeH() {
        return compositeH;
    }

    // Input Region \\

    public void setInputRect(float x, float y, float w, float h) {

        this.inputX = x;
        this.inputY = y;
        this.inputW = w;
        this.inputH = h;
        this.inputRect = true;
    }

    public boolean acceptsInputAt(float x, float y) {

        if (inputRect)
            return x >= inputX && x < inputX + inputW && y >= inputY && y < inputY + inputH;

        return x >= compositeX && x < compositeX + compositeW && y >= compositeY && y < compositeY + compositeH;
    }

    public WindowInstance getGLWindow() {

        if (hasNativeHandle())
            return this;

        return compositeTargetWindowInstance != null ? compositeTargetWindowInstance.getGLWindow() : this;
    }

    // Screen Position — OS windows only \\

    public float getScreenX() {
        return screenX;
    }

    public float getScreenY() {
        return screenY;
    }

    public void setScreenPosition(float x, float y) {

        this.screenX = x;
        this.screenY = y;
    }

    // Z-Order \\

    public int getZOrder() {
        return zOrder;
    }

    public void setZOrder(int zOrder) {
        this.zOrder = zOrder;
    }

    // Capture Eligibility \\

    public boolean isCaptureEligible() {
        return captureEligible;
    }

    public void setCaptureEligible(boolean captureEligible) {
        this.captureEligible = captureEligible;
    }

    public boolean isFocusIndependent() {
        return focusIndependent;
    }

    public void setFocusIndependent(boolean focusIndependent) {
        this.focusIndependent = focusIndependent;
    }

    // Disposal \\

    public void setDisposeListener(Runnable listener) {
        this.disposeListener = listener;
    }

    // Cameras \\

    public CameraInstance getActiveCamera() {
        return activeCameraInstance;
    }

    public void setActiveCamera(CameraInstance activeCameraInstance) {
        this.activeCameraInstance = activeCameraInstance;
    }

    public OrthographicCameraInstance getOrthoCamera() {
        return orthographicCameraInstance;
    }

    public void setOrthoCamera(OrthographicCameraInstance orthographicCameraInstance) {
        this.orthographicCameraInstance = orthographicCameraInstance;
    }

    // Accessible \\

    public void resize(int width, int height) {

        windowData.setWidth(width);
        windowData.setHeight(height);

        if (activeCameraInstance != null)
            activeCameraInstance.updateViewport(width, height);

        if (orthographicCameraInstance != null)
            orthographicCameraInstance.updateViewport(width, height);

        if (context != null)
            context.onResize(width, height);
    }

    public void migrateRenderResources(WindowInstance previousGLWindow) {
        renderManager.migrateWindowResources(this, previousGLWindow);
    }

    public void dispose() {

        while (!children.isEmpty())
            children.top().dispose();

        if (context != null)
            internal.destroyContext(context);

        inputManager.releaseWindow(this);
        menuManager.releaseWindow(this);
        vaoManager.removeWindowVAOs(getWindowID());
        renderManager.removeWindowResources(this);

        setCompositeTarget(null);
        windowManager.removeWindow(this);

        if (disposeListener != null)
            disposeListener.run();
    }

    public WindowData getWindowData() {
        return windowData;
    }

    public RenderQueueHandle getRenderQueueHandle() {
        return hasCompositeTarget() ? compositeTargetWindowInstance.getRenderQueueHandle() : renderQueueHandle;
    }

    public MenuListHandle getMenuListHandle() {
        return menuListHandle;
    }

    public int getWindowID() {
        return windowData.getWindowID();
    }

    public int getWidth() {
        return windowData.getWidth();
    }

    public int getHeight() {
        return windowData.getHeight();
    }

    public String getTitle() {
        return windowData.getTitle();
    }
}