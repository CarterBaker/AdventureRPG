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

    private CursorSystem cursorSystem;
    private WindowManager windowManager;

    @FunctionalInterface
    public interface InputAuthorityResolver {
        WindowInstance resolve(WindowInstance focused);
    }

    private InputAuthorityResolver authorityResolver;

    private Vector2 mouseDelta;
    private static final Vector2 ZERO_DELTA = new Vector2(0, 0);

    private final boolean[] kc = new boolean[512];
    private final boolean[] kh = new boolean[512];
    private final boolean[] kr = new boolean[512];
    private final boolean[] bc = new boolean[8];
    private final boolean[] bh = new boolean[8];
    private final boolean[] br = new boolean[8];
    private final boolean[] noKeys = new boolean[512];
    private final boolean[] noButtons = new boolean[8];

    @Override
    protected void create() {

        this.cursorSystem = create(CursorSystem.class);
        this.mouseDelta = new Vector2();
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

    public Input getRawInput(WindowInstance window) {
        return internal.windowPlatform.getInputForWindow(window.getGLWindow());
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

        if (!rawInput.isMouseClicked(Buttons.LEFT) && !rawInput.isMouseClicked(Buttons.RIGHT))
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

        if (capturedWindowInstance != null && !internal.windowPlatform.isWindowFocused(capturedWindowInstance.getGLWindow()))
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

    private void onWindowFocused(WindowInstance window) {

        if (!window.isCaptureEligible())
            return;

        if (windowManager.getCapturedWindow() != null)
            cursorSystem.releaseCapture();

        WindowInstance authorityWindowInstance = resolveInputAuthority(window);

        if (authorityWindowInstance == null || authorityWindowInstance.getMenuListHandle().isInputLocked())
            return;

        cursorSystem.capture(authorityWindowInstance);
        authorityWindowInstance.getMenuListHandle().setLockReleaseListener(() -> onInputLockReleased(authorityWindowInstance));
    }

    public void onInputLockReleased(WindowInstance authority) {

        WindowInstance focusedWindowInstance = windowManager.getFocusedWindow();

        if (focusedWindowInstance == null)
            return;

        if (resolveInputAuthority(focusedWindowInstance) != authority)
            return;

        cursorSystem.capture(authority);
        authority.getMenuListHandle().setLockReleaseListener(() -> onInputLockReleased(authority));
    }

    private WindowInstance resolveInputAuthority(WindowInstance window) {

        if (authorityResolver != null)
            return authorityResolver.resolve(window);

        return window;
    }

    public void setAuthorityResolver(InputAuthorityResolver resolver) {
        this.authorityResolver = resolver;
    }

    public void releaseWindow(WindowInstance window) {
        cursorSystem.releaseCaptureIfOwner(window);
    }

    private boolean isHovered(WindowInstance window) {

        WindowInstance capturedWindowInstance = windowManager.getCapturedWindow();

        if (capturedWindowInstance != null)
            return window == capturedWindowInstance;

        if (window.isFocusIndependent())
            return window == windowManager.getHoveredWindow();

        return window == windowManager.getFocusedWindow();
    }

    private float localX(WindowInstance window, float screenX) {
        return window.hasCompositeRect() ? screenX - window.getCompositeX() : screenX;
    }

    private float localY(WindowInstance window, float screenY) {
        return window.hasCompositeRect() ? screenY - window.getCompositeY() : screenY;
    }

    public void writeRawInput(RawInputHandle handle, WindowInstance window) {
        if (isHovered(window))
            writeFullInput(handle, window);
        else if (isHoveredOnly(window))
            writeHoverInput(handle, window);
        else
            handle.clear();
    }

    private void writeFullInput(RawInputHandle handle, WindowInstance window) {

        Input raw = getRawInput(window);

        for (int i = 0; i < EngineSetting.INPUT_KEY_CODE_COUNT; i++) {
            kc[i] = raw.isKeyClicked(i);
            kh[i] = raw.isKeyDown(i);
            kr[i] = raw.isKeyReleased(i);
        }

        for (int i = 0; i < EngineSetting.INPUT_MOUSE_BUTTON_COUNT; i++) {
            bc[i] = raw.isMouseClicked(i);
            bh[i] = raw.isMouseDown(i);
            br[i] = raw.isMouseReleased(i);
        }

        handle.write(
                kc, kh, kr,
                bc, bh, br,
                localX(window, raw.getMouseX()),
                localY(window, raw.getMouseY()),
                raw.getDeltaX() * internal.settings.mouseSensitivity,
                raw.getDeltaY() * internal.settings.mouseSensitivity,
                raw.getScrollX(),
                raw.getScrollY());
    }

    private void writeHoverInput(RawInputHandle handle, WindowInstance window) {

        Input raw = getRawInput(window);

        handle.write(
                noKeys, noKeys, noKeys,
                noButtons, noButtons, noButtons,
                localX(window, raw.getMouseX()),
                localY(window, raw.getMouseY()),
                0f,
                0f,
                raw.getScrollX(),
                raw.getScrollY());
    }

    private boolean isHoveredOnly(WindowInstance window) {
        return windowManager.getCapturedWindow() == null && window == windowManager.getHoveredWindow();
    }

    public boolean bindingHeld(Binding binding, WindowInstance window) {
        return isHovered(window) && binding.isDown(getRawInput(window));
    }

    public boolean bindingClicked(Binding binding, WindowInstance window) {
        return isHovered(window) && binding.isClicked(getRawInput(window));
    }

    public boolean bindingReleased(Binding binding, WindowInstance window) {
        return isHovered(window) && binding.isReleased(getRawInput(window));
    }

    public float getMouseX(WindowInstance window) {
        return isHovered(window) ? localX(window, getRawInput(window).getMouseX()) : 0f;
    }

    public float getMouseY(WindowInstance window) {
        return isHovered(window) ? localY(window, getRawInput(window).getMouseY()) : 0f;
    }

    public Vector2 getMouseDelta(WindowInstance window) {

        if (!isHovered(window))
            return ZERO_DELTA;

        Input raw = getRawInput(window);

        mouseDelta.set(
                raw.getDeltaX() * internal.settings.mouseSensitivity,
                raw.getDeltaY() * internal.settings.mouseSensitivity);

        return mouseDelta;
    }

    public float getGlobalMouseX(WindowInstance window) {
        return getRawInput(window).getMouseX();
    }

    public float getGlobalMouseY(WindowInstance window) {
        return getRawInput(window).getMouseY();
    }

    public float getCursorXForWindow(WindowInstance osWindow) {
        return internal.windowPlatform.getCursorX(osWindow);
    }

    public float getCursorYForWindow(WindowInstance osWindow) {
        return internal.windowPlatform.getCursorY(osWindow);
    }

    public void captureCursor(boolean captured, WindowInstance window) {
        cursorSystem.captureCursor(captured && window.isCaptureEligible(), window);
    }

    public void setCursorSprite(SpriteHandle handle) {
        cursorSystem.setCursorSprite(handle);
    }

    public void setCursorSprite(SpriteInstance instance) {
        cursorSystem.setCursorSprite(instance);
    }

    public void clearCursor() {
        cursorSystem.clearCursor();
    }

    public float getHoverMouseX(WindowInstance window) {
        return localX(window, getRawInput(window).getMouseX());
    }

    public float getHoverMouseY(WindowInstance window) {
        return localY(window, getRawInput(window).getMouseY());
    }
}