package application.kernel.inputpipeline.inputmanager;

import application.bootstrap.shaderpipeline.sprite.SpriteHandle;
import application.bootstrap.shaderpipeline.sprite.SpriteInstance;
import application.kernel.inputpipeline.input.RawInputHandle;
import application.kernel.windowpipeline.window.WindowInstance;
import application.kernel.windowpipeline.windowmanager.WindowManager;
import engine.input.Binding;
import engine.input.Buttons;
import engine.input.Input;
import engine.root.EngineContext;
import engine.root.EngineSetting;
import engine.root.EngineUtility;
import engine.root.ManagerPackage;
import engine.util.mathematics.vectors.Vector2;

public class InputManager extends ManagerPackage {

    /*
     * Bridge between the input backend and the engine. Per-window queries
     * always read the Input of that window's own OS window. syncFocus() is the
     * single authority for focus and capture, and publishActiveInput() then
     * commits EngineContext.input once per frame for code that has no window in
     * hand. Capture is held only while its OS window has the OS focus, and a
     * window leaving the engine hands its capture back through
     * releaseWindow(), so the cursor is never left caught by a window the
     * user has left or that is gone; clicking back into it captures again.
     * A window hovered without the focus still reads the pointer and the
     * wheel, never a key, a button or a drag, so it can be scrolled and
     * zoomed without being made the focused one.
     */

    // Internal
    private CursorSystem cursorSystem;
    private WindowManager windowManager;

    @FunctionalInterface
    public interface InputAuthorityResolver {
        WindowInstance resolve(WindowInstance windowInstance);
    }

    // Resolver
    private InputAuthorityResolver authorityResolver;

    // Mouse
    private Vector2 mouseDelta;
    private static final Vector2 ZERO_DELTA = new Vector2(0, 0);

    // Key States
    private boolean[] keysClicked;
    private boolean[] keysHeld;
    private boolean[] keysReleased;
    private boolean[] buttonsClicked;
    private boolean[] buttonsHeld;
    private boolean[] buttonsReleased;
    private boolean[] noKeys;
    private boolean[] noButtons;

    @Override
    protected void create() {

        // Internal
        this.cursorSystem = create(CursorSystem.class);

        // Mouse
        this.mouseDelta = new Vector2();

        // Key States
        this.keysClicked = new boolean[EngineSetting.INPUT_KEY_CODE_COUNT];
        this.keysHeld = new boolean[EngineSetting.INPUT_KEY_CODE_COUNT];
        this.keysReleased = new boolean[EngineSetting.INPUT_KEY_CODE_COUNT];
        this.buttonsClicked = new boolean[EngineSetting.INPUT_MOUSE_BUTTON_COUNT];
        this.buttonsHeld = new boolean[EngineSetting.INPUT_MOUSE_BUTTON_COUNT];
        this.buttonsReleased = new boolean[EngineSetting.INPUT_MOUSE_BUTTON_COUNT];
        this.noKeys = new boolean[EngineSetting.INPUT_KEY_CODE_COUNT];
        this.noButtons = new boolean[EngineSetting.INPUT_MOUSE_BUTTON_COUNT];
    }

    @Override
    protected void get() {
        this.windowManager = get(WindowManager.class);
    }

    @Override
    protected void awake() {
        EngineUtility.assignInputManager(this);
    }

    @Override
    protected void update() {

        syncFocus();
        publishActiveInput();
    }

    // Raw Input Access \\

    public Input getRawInput(WindowInstance windowInstance) {
        return internal.windowPlatform.getInputForWindow(windowInstance.getGLWindow());
    }

    // Focus \\

    private void syncFocus() {

        releaseUnfocusedCapture();

        WindowInstance hoveredWindowInstance = windowManager.getHoveredWindow();

        if (hoveredWindowInstance == null)
            return;

        if (hoveredWindowInstance.isFocusIndependent())
            return;

        Input rawInput = getRawInput(hoveredWindowInstance);

        if (!rawInput.isMouseClicked(Buttons.LEFT) && !rawInput.isMouseClicked(Buttons.RIGHT)
                && !rawInput.isMouseClicked(Buttons.MIDDLE))
            return;

        if (hoveredWindowInstance != windowManager.getFocusedWindow()) {
            windowManager.setFocusedWindow(hoveredWindowInstance);
            onWindowFocused(hoveredWindowInstance);
            return;
        }

        if (windowManager.getCapturedWindow() == null)
            onWindowFocused(hoveredWindowInstance);
    }

    private void releaseUnfocusedCapture() {

        WindowInstance capturedWindowInstance = windowManager.getCapturedWindow();

        if (capturedWindowInstance != null
                && !internal.windowPlatform.isWindowFocused(capturedWindowInstance.getGLWindow()))
            cursorSystem.releaseCapture();
    }

    private void publishActiveInput() {

        WindowInstance activeWindowInstance = windowManager.getCapturedWindow();

        if (activeWindowInstance == null)
            activeWindowInstance = windowManager.getFocusedWindow();

        if (activeWindowInstance == null)
            activeWindowInstance = windowManager.getMainWindow();

        EngineContext.input = getRawInput(activeWindowInstance);
    }

    private void onWindowFocused(WindowInstance windowInstance) {

        if (!windowInstance.isCaptureEligible())
            return;

        if (windowManager.getCapturedWindow() != null)
            cursorSystem.releaseCapture();

        WindowInstance authorityWindowInstance = resolveInputAuthority(windowInstance);

        if (authorityWindowInstance == null || authorityWindowInstance.getMenuListHandle().isInputLocked())
            return;

        cursorSystem.capture(authorityWindowInstance);
        authorityWindowInstance.getMenuListHandle().setLockReleaseListener(
                () -> onInputLockReleased(authorityWindowInstance));
    }

    public void onInputLockReleased(WindowInstance windowInstance) {

        WindowInstance focusedWindowInstance = windowManager.getFocusedWindow();

        if (focusedWindowInstance == null)
            return;

        if (resolveInputAuthority(focusedWindowInstance) != windowInstance)
            return;

        cursorSystem.capture(windowInstance);
        windowInstance.getMenuListHandle().setLockReleaseListener(() -> onInputLockReleased(windowInstance));
    }

    private WindowInstance resolveInputAuthority(WindowInstance windowInstance) {

        if (authorityResolver != null)
            return authorityResolver.resolve(windowInstance);

        return windowInstance;
    }

    public void setAuthorityResolver(InputAuthorityResolver resolver) {
        this.authorityResolver = resolver;
    }

    public void releaseWindow(WindowInstance windowInstance) {
        cursorSystem.releaseCaptureIfOwner(windowInstance);
    }

    private boolean isHovered(WindowInstance windowInstance) {

        WindowInstance capturedWindowInstance = windowManager.getCapturedWindow();

        if (capturedWindowInstance != null)
            return windowInstance == capturedWindowInstance;

        if (windowInstance.isFocusIndependent())
            return windowInstance == windowManager.getHoveredWindow();

        return windowInstance == windowManager.getFocusedWindow();
    }

    private float localX(WindowInstance windowInstance, float screenX) {
        return windowInstance.hasCompositeRect() ? screenX - windowInstance.getCompositeX() : screenX;
    }

    private float localY(WindowInstance windowInstance, float screenY) {
        return windowInstance.hasCompositeRect() ? screenY - windowInstance.getCompositeY() : screenY;
    }

    public void writeRawInput(RawInputHandle rawInputHandle, WindowInstance windowInstance) {
        if (isHovered(windowInstance))
            writeFullInput(rawInputHandle, windowInstance);
        else if (isHoveredOnly(windowInstance))
            writeHoverInput(rawInputHandle, windowInstance);
        else
            rawInputHandle.clear();
    }

    private void writeFullInput(RawInputHandle rawInputHandle, WindowInstance windowInstance) {

        Input raw = getRawInput(windowInstance);

        for (int i = 0; i < EngineSetting.INPUT_KEY_CODE_COUNT; i++) {
            keysClicked[i] = raw.isKeyClicked(i);
            keysHeld[i] = raw.isKeyDown(i);
            keysReleased[i] = raw.isKeyReleased(i);
        }

        for (int i = 0; i < EngineSetting.INPUT_MOUSE_BUTTON_COUNT; i++) {
            buttonsClicked[i] = raw.isMouseClicked(i);
            buttonsHeld[i] = raw.isMouseDown(i);
            buttonsReleased[i] = raw.isMouseReleased(i);
        }

        rawInputHandle.write(
                keysClicked, keysHeld, keysReleased,
                buttonsClicked, buttonsHeld, buttonsReleased,
                localX(windowInstance, raw.getMouseX()),
                localY(windowInstance, raw.getMouseY()),
                raw.getDeltaX() * internal.settings.mouseSensitivity,
                raw.getDeltaY() * internal.settings.mouseSensitivity,
                raw.getScrollX(),
                raw.getScrollY());
    }

    private void writeHoverInput(RawInputHandle rawInputHandle, WindowInstance windowInstance) {

        Input raw = getRawInput(windowInstance);

        rawInputHandle.write(
                noKeys, noKeys, noKeys,
                noButtons, noButtons, noButtons,
                localX(windowInstance, raw.getMouseX()),
                localY(windowInstance, raw.getMouseY()),
                0f,
                0f,
                raw.getScrollX(),
                raw.getScrollY());
    }

    private boolean isHoveredOnly(WindowInstance windowInstance) {
        return windowManager.getCapturedWindow() == null && windowInstance == windowManager.getHoveredWindow();
    }

    public boolean bindingHeld(Binding binding, WindowInstance windowInstance) {
        return isHovered(windowInstance) && binding.isDown(getRawInput(windowInstance));
    }

    public boolean bindingClicked(Binding binding, WindowInstance windowInstance) {
        return isHovered(windowInstance) && binding.isClicked(getRawInput(windowInstance));
    }

    public float getMouseX(WindowInstance windowInstance) {
        return isHovered(windowInstance) ? localX(windowInstance, getRawInput(windowInstance).getMouseX()) : 0f;
    }

    public float getMouseY(WindowInstance windowInstance) {
        return isHovered(windowInstance) ? localY(windowInstance, getRawInput(windowInstance).getMouseY()) : 0f;
    }

    public Vector2 getMouseDelta(WindowInstance windowInstance) {

        if (!isHovered(windowInstance))
            return ZERO_DELTA;

        Input raw = getRawInput(windowInstance);

        mouseDelta.set(
                raw.getDeltaX() * internal.settings.mouseSensitivity,
                raw.getDeltaY() * internal.settings.mouseSensitivity);

        return mouseDelta;
    }

    public float getGlobalMouseX(WindowInstance windowInstance) {
        return getRawInput(windowInstance).getMouseX();
    }

    public float getGlobalMouseY(WindowInstance windowInstance) {
        return getRawInput(windowInstance).getMouseY();
    }

    public void captureCursor(boolean captured, WindowInstance windowInstance) {
        cursorSystem.captureCursor(captured && windowInstance.isCaptureEligible(), windowInstance);
    }

    public void setCursorSprite(SpriteHandle spriteHandle) {
        cursorSystem.setCursorSprite(spriteHandle);
    }

    public void setCursorSprite(SpriteInstance spriteInstance) {
        cursorSystem.setCursorSprite(spriteInstance);
    }

    public void clearCursor() {
        cursorSystem.clearCursor();
    }

    public float getHoverMouseX(WindowInstance windowInstance) {
        return localX(windowInstance, getRawInput(windowInstance).getMouseX());
    }

    public float getHoverMouseY(WindowInstance windowInstance) {
        return localY(windowInstance, getRawInput(windowInstance).getMouseY());
    }
}