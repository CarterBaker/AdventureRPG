package editor.bootstrap.tabpipeline.tabmanager;

import application.bootstrap.menupipeline.menumanager.ElementHitSystem;
import application.bootstrap.shaderpipeline.sprite.SpriteHandle;
import application.bootstrap.shaderpipeline.spritemanager.SpriteManager;
import application.kernel.inputpipeline.inputmanager.InputManager;
import application.kernel.windowpipeline.window.WindowInstance;
import editor.bootstrap.editormenupipeline.editormenueventsmanager.menus.EditorFrameBranch;
import editor.bootstrap.tabpipeline.TabSetting;
import engine.input.Buttons;
import engine.input.Input;
import engine.root.EngineSetting;
import engine.root.SystemPackage;

public class EditorFrameSystem extends SystemPackage {

    /*
     * Gives an editor OS window the body the OS frame would. Pressing on the
     * title bar where no control sits grabs the window, a second press there
     * soon after maximizes or restores it, and pressing along an edge or near
     * a corner resizes it from there. Every gesture moves the edges it holds
     * by what the cursor did, in screen units, until released, and an edge
     * stops where the window would shrink below its minimum. A window let go
     * of against its monitor's work area edge snaps to it: the top maximizes,
     * a side takes that half and a corner that quarter. A maximized or snapped
     * window dragged by its title bar restores under the cursor at the same
     * share of its width. The cursor takes the resize shape of the edges under
     * it, and a fullscreen window has no frame to work. As it opens the window
     * takes the editor's icon, the sword the taskbar shows beside its title.
     */

    // Internal
    private InputManager inputManager;
    private SpriteManager spriteManager;
    private ElementHitSystem elementHitSystem;
    private EditorDockSystem editorDockSystem;
    private EditorFrameBranch editorFrameBranch;

    // Gesture
    private int heldEdges;
    private boolean moved;
    private float grabX;
    private float grabY;
    private float[] grabBounds;

    // Snap
    private boolean snapped;
    private float[] unsnappedBounds;

    // Title Bar
    private long lastTitlePressMillis;

    // Cursor
    private int cursorEdges;

    // Scratch
    private float[] cursorScratch;
    private float[] boundsScratch;
    private float[] areaScratch;

    // Internal \\

    @Override
    protected void create() {

        // Gesture
        this.grabBounds = new float[EngineSetting.RECT_COMPONENT_COUNT];

        // Snap
        this.unsnappedBounds = new float[EngineSetting.RECT_COMPONENT_COUNT];

        // Scratch
        this.cursorScratch = new float[EngineSetting.VECTOR2_COMPONENT_COUNT];
        this.boundsScratch = new float[EngineSetting.RECT_COMPONENT_COUNT];
        this.areaScratch = new float[EngineSetting.RECT_COMPONENT_COUNT];
    }

    @Override
    protected void get() {

        this.inputManager = get(InputManager.class);
        this.spriteManager = get(SpriteManager.class);
        this.elementHitSystem = get(ElementHitSystem.class);
        this.editorDockSystem = get(EditorDockSystem.class);
        this.editorFrameBranch = get(EditorFrameBranch.class);
    }

    @Override
    protected void awake() {

        SpriteHandle spriteHandle = spriteManager.getSpriteHandleFromSpriteName(TabSetting.WINDOW_ICON);

        internal.windowPlatform.setWindowIcon(
                context.getWindow(),
                spriteHandle.getGpuHandle(),
                spriteHandle.getWidth(),
                spriteHandle.getHeight());
    }

    // Update \\

    @Override
    protected void update() {

        WindowInstance windowInstance = context.getWindow();
        Input rawInput = inputManager.getRawInput(windowInstance);

        internal.windowPlatform.getCursorPos(windowInstance, cursorScratch);
        internal.windowPlatform.getScreenBounds(windowInstance, boundsScratch);

        boolean framed = !internal.windowPlatform.isFullscreen(windowInstance);
        boolean hovered = framed && internal.windowPlatform.isWindowHovered(windowInstance);

        if (hovered && rawInput.isMouseClicked(Buttons.LEFT))
            press(windowInstance);

        if (heldEdges == TabSetting.FRAME_EDGES_ALL && moved && rawInput.isMouseReleased(Buttons.LEFT))
            snap(windowInstance);

        if (!framed || !rawInput.isMouseDown(Buttons.LEFT))
            this.heldEdges = TabSetting.FRAME_EDGE_NONE;

        if (heldEdges != TabSetting.FRAME_EDGE_NONE)
            drag(windowInstance);

        int hoveredEdges = hovered && !rawInput.isMouseDown(Buttons.LEFT)
                ? resolveResizeEdges(windowInstance)
                : TabSetting.FRAME_EDGE_NONE;

        showCursor(windowInstance, heldEdges != TabSetting.FRAME_EDGE_NONE ? heldEdges : hoveredEdges);
    }

    // Press \\

    private void press(WindowInstance windowInstance) {

        int edges = resolveResizeEdges(windowInstance);

        if (edges == TabSetting.FRAME_EDGE_NONE && isOverTitleBar(windowInstance))
            edges = pressTitleBar(windowInstance);

        if (edges != TabSetting.FRAME_EDGE_NONE && edges != TabSetting.FRAME_EDGES_ALL)
            this.snapped = false;

        this.heldEdges = edges;
        this.moved = false;
        this.grabX = boundsScratch[EngineSetting.RECT_X] + cursorScratch[EngineSetting.AXIS_X];
        this.grabY = boundsScratch[EngineSetting.RECT_Y] + cursorScratch[EngineSetting.AXIS_Y];
        System.arraycopy(boundsScratch, 0, grabBounds, 0, grabBounds.length);
    }

    private int pressTitleBar(WindowInstance windowInstance) {

        long now = internal.getTime();
        boolean secondPress = now - lastTitlePressMillis <= TabSetting.FRAME_DOUBLE_PRESS_MILLIS;

        this.lastTitlePressMillis = secondPress ? 0L : now;

        if (!secondPress)
            return TabSetting.FRAME_EDGES_ALL;

        editorFrameBranch.toggleMaximized(windowInstance);

        return TabSetting.FRAME_EDGE_NONE;
    }

    private boolean isOverTitleBar(WindowInstance windowInstance) {
        return inputManager.getHoverMouseY(windowInstance) >= editorDockSystem.getDockTop()
                && elementHitSystem.getHoveredMenu() == null;
    }

    // Drag \\

    private void drag(WindowInstance windowInstance) {

        float dx = boundsScratch[EngineSetting.RECT_X] + cursorScratch[EngineSetting.AXIS_X] - grabX;
        float dy = boundsScratch[EngineSetting.RECT_Y] + cursorScratch[EngineSetting.AXIS_Y] - grabY;
        boolean maximized = internal.windowPlatform.isMaximized(windowInstance);

        if (maximized || snapped) {

            if (Math.abs(dx) + Math.abs(dy) < TabSetting.FRAME_RESTORE_DISTANCE)
                return;

            restoreUnderGrab(windowInstance, maximized);
        }

        float left = grabBounds[EngineSetting.RECT_X] + heldDelta(TabSetting.FRAME_EDGE_LEFT, dx);
        float top = grabBounds[EngineSetting.RECT_Y] + heldDelta(TabSetting.FRAME_EDGE_TOP, dy);
        float right =
                grabBounds[EngineSetting.RECT_X] + grabBounds[EngineSetting.RECT_WIDTH]
                + heldDelta(TabSetting.FRAME_EDGE_RIGHT, dx);
        float bottom =
                grabBounds[EngineSetting.RECT_Y] + grabBounds[EngineSetting.RECT_HEIGHT]
                + heldDelta(TabSetting.FRAME_EDGE_BOTTOM, dy);

        if ((heldEdges & TabSetting.FRAME_EDGE_LEFT) != 0)
            left = Math.min(left, right - EngineSetting.MIN_WINDOW_DIMENSION);
        else
            right = Math.max(right, left + EngineSetting.MIN_WINDOW_DIMENSION);

        if ((heldEdges & TabSetting.FRAME_EDGE_TOP) != 0)
            top = Math.min(top, bottom - EngineSetting.MIN_WINDOW_DIMENSION);
        else
            bottom = Math.max(bottom, top + EngineSetting.MIN_WINDOW_DIMENSION);

        placeWindow(windowInstance, left, top, right - left, bottom - top);
    }

    private float heldDelta(int edge, float delta) {
        return (heldEdges & edge) != 0 ? delta : 0f;
    }

    private void restoreUnderGrab(WindowInstance windowInstance, boolean maximized) {

        float shareX = (grabX - grabBounds[EngineSetting.RECT_X]) / grabBounds[EngineSetting.RECT_WIDTH];
        float offsetY = grabY - grabBounds[EngineSetting.RECT_Y];

        if (maximized) {
            internal.windowPlatform.setMaximized(windowInstance, false);
            internal.windowPlatform.getScreenBounds(windowInstance, grabBounds);
        }
        else
            System.arraycopy(unsnappedBounds, 0, grabBounds, 0, grabBounds.length);

        this.snapped = false;
        grabBounds[EngineSetting.RECT_X] = grabX - shareX * grabBounds[EngineSetting.RECT_WIDTH];
        grabBounds[EngineSetting.RECT_Y] = grabY - offsetY;
    }

    private void placeWindow(WindowInstance windowInstance, float x, float y, float width, float height) {

        int screenX = Math.round(x);
        int screenY = Math.round(y);
        int screenWidth = Math.round(width);
        int screenHeight = Math.round(height);

        if (screenX == boundsScratch[EngineSetting.RECT_X] && screenY == boundsScratch[EngineSetting.RECT_Y]
                && screenWidth == boundsScratch[EngineSetting.RECT_WIDTH]
                && screenHeight == boundsScratch[EngineSetting.RECT_HEIGHT])
            return;

        this.moved = true;
        internal.windowPlatform.setScreenBounds(windowInstance, screenX, screenY, screenWidth, screenHeight);
    }

    // Snap \\

    private void snap(WindowInstance windowInstance) {

        float cursorX = boundsScratch[EngineSetting.RECT_X] + cursorScratch[EngineSetting.AXIS_X];
        float cursorY = boundsScratch[EngineSetting.RECT_Y] + cursorScratch[EngineSetting.AXIS_Y];

        if (!internal.windowPlatform.getWorkArea(cursorX, cursorY, areaScratch))
            return;

        int edges = resolveEdges(
                cursorX - areaScratch[EngineSetting.RECT_X],
                cursorY - areaScratch[EngineSetting.RECT_Y],
                areaScratch[EngineSetting.RECT_WIDTH],
                areaScratch[EngineSetting.RECT_HEIGHT],
                TabSetting.FRAME_SNAP_REACH,
                TabSetting.FRAME_SNAP_CORNER);

        if (edges == TabSetting.FRAME_SNAP_MAXIMIZE) {
            internal.windowPlatform.setMaximized(windowInstance, true);
            return;
        }

        float[] area = TabSetting.FRAME_SNAP_AREAS[edges];

        if (area == null)
            return;

        System.arraycopy(boundsScratch, 0, unsnappedBounds, 0, unsnappedBounds.length);
        this.snapped = true;

        placeWindow(
                windowInstance,
                areaScratch[EngineSetting.RECT_X]
                + area[TabSetting.FRAME_AREA_LEFT] * areaScratch[EngineSetting.RECT_WIDTH],
                areaScratch[EngineSetting.RECT_Y]
                + area[TabSetting.FRAME_AREA_TOP] * areaScratch[EngineSetting.RECT_HEIGHT],
                (area[TabSetting.FRAME_AREA_RIGHT] - area[TabSetting.FRAME_AREA_LEFT])
                * areaScratch[EngineSetting.RECT_WIDTH],
                (area[TabSetting.FRAME_AREA_BOTTOM] - area[TabSetting.FRAME_AREA_TOP])
                * areaScratch[EngineSetting.RECT_HEIGHT]);
    }

    // Edges \\

    private int resolveResizeEdges(WindowInstance windowInstance) {

        if (internal.windowPlatform.isMaximized(windowInstance))
            return TabSetting.FRAME_EDGE_NONE;

        return resolveEdges(
                cursorScratch[EngineSetting.AXIS_X],
                cursorScratch[EngineSetting.AXIS_Y],
                boundsScratch[EngineSetting.RECT_WIDTH],
                boundsScratch[EngineSetting.RECT_HEIGHT],
                TabSetting.FRAME_RESIZE_BORDER,
                TabSetting.FRAME_RESIZE_CORNER);
    }

    private static int resolveEdges(float x, float y, float width, float height, float reach, float cornerReach) {

        int edges = edgesWithin(x, y, width, height, reach);
        int corners = edgesWithin(x, y, width, height, cornerReach);

        if ((edges & TabSetting.FRAME_EDGES_X) != 0)
            edges |= corners & TabSetting.FRAME_EDGES_Y;

        if ((edges & TabSetting.FRAME_EDGES_Y) != 0)
            edges |= corners & TabSetting.FRAME_EDGES_X;

        return edges;
    }

    private static int edgesWithin(float x, float y, float width, float height, float reach) {
        return (x < reach ? TabSetting.FRAME_EDGE_LEFT : TabSetting.FRAME_EDGE_NONE)
                | (x >= width - reach ? TabSetting.FRAME_EDGE_RIGHT : TabSetting.FRAME_EDGE_NONE)
                | (y < reach ? TabSetting.FRAME_EDGE_TOP : TabSetting.FRAME_EDGE_NONE)
                | (y >= height - reach ? TabSetting.FRAME_EDGE_BOTTOM : TabSetting.FRAME_EDGE_NONE);
    }

    // Cursor \\

    private void showCursor(WindowInstance windowInstance, int edges) {

        if (edges == cursorEdges)
            return;

        this.cursorEdges = edges;
        internal.windowPlatform.setCursorShape(windowInstance.getNativeHandle(), TabSetting.FRAME_EDGE_CURSORS[edges]);
    }
}
