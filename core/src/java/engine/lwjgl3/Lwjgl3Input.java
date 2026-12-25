package engine.lwjgl3;

import java.nio.ByteBuffer;
import java.nio.IntBuffer;

import engine.input.Input;
import engine.input.InputListener;
import engine.root.EngineSetting;
import it.unimi.dsi.fastutil.ints.Int2LongOpenHashMap;
import it.unimi.dsi.fastutil.ints.IntOpenHashSet;
import it.unimi.dsi.fastutil.objects.ObjectArrayList;
import org.lwjgl.BufferUtils;
import org.lwjgl.glfw.GLFW;
import org.lwjgl.glfw.GLFWImage;
import org.lwjgl.opengl.GL11;
import org.lwjgl.system.MemoryStack;

class Lwjgl3Input implements Input {

    /*
     * Collects GLFW events and forwards them to registered listeners. Tracks
     * clicked, held and released keys and buttons and accumulates scroll,
     * clearing the latches in endFrame(). A key let go counts as held until the
     * frame that saw it ends, so a chord struck within one slow frame still
     * finds its modifiers down. Sprite cursors are read back once and
     * cached per GPU handle.
     */

    // Internal
    private final long window;
    private final ObjectArrayList<InputListener> listeners;

    // Key State
    private final IntOpenHashSet heldKeys;
    private final IntOpenHashSet clickedKeys;
    private final IntOpenHashSet releasedKeys;
    private final IntOpenHashSet repeatedKeys;
    private final IntOpenHashSet endingKeys;

    // Mouse State
    private final IntOpenHashSet heldButtons;
    private final IntOpenHashSet clickedButtons;
    private final IntOpenHashSet releasedButtons;

    // Cursor State
    private double cursorX;
    private double cursorY;
    private float deltaX;
    private float deltaY;
    private boolean firstCursor;
    private long cursorDefault;
    private long cursorResizeH;
    private long cursorResizeV;
    private long cursorResizeNWSE;
    private long cursorResizeNESW;

    // Scroll State
    private float scrollX;
    private float scrollY;

    // Sprite Cursor Cache
    private final Int2LongOpenHashMap spriteCursorCache;

    Lwjgl3Input(long window) {

        // Internal
        this.listeners = new ObjectArrayList<>();

        // Key State
        this.heldKeys = new IntOpenHashSet();
        this.clickedKeys = new IntOpenHashSet();
        this.releasedKeys = new IntOpenHashSet();
        this.repeatedKeys = new IntOpenHashSet();
        this.endingKeys = new IntOpenHashSet();

        // Mouse State
        this.heldButtons = new IntOpenHashSet();
        this.clickedButtons = new IntOpenHashSet();
        this.releasedButtons = new IntOpenHashSet();

        // Cursor State
        this.firstCursor = true;

        // Sprite Cursor Cache
        this.spriteCursorCache = new Int2LongOpenHashMap();

        this.window = window;
        this.spriteCursorCache.defaultReturnValue(0L);
    }

    // Internal \\

    void onCursor(double x, double y) {

        double yUp = toYUp(y);

        if (firstCursor) {
            cursorX = x;
            cursorY = yUp;
            firstCursor = false;
        }

        deltaX += (float) (x - cursorX);
        deltaY += (float) (cursorY - yUp);
        cursorX = x;
        cursorY = yUp;

        for (int i = 0; i < listeners.size(); i++)
            listeners.get(i).onMouseMoved((int) x, (int) yUp);
    }

    private double toYUp(double yDown) {
        try (MemoryStack stack = MemoryStack.stackPush()) {
            IntBuffer height = stack.mallocInt(1);

            GLFW.glfwGetWindowSize(window, null, height);
            return height.get(0) - yDown;
        }
    }

    void onMouseButton(int button, int action) {

        if (action == GLFW.GLFW_PRESS) {
            heldButtons.add(button);
            clickedButtons.add(button);

            for (int i = 0; i < listeners.size(); i++)
                listeners.get(i).onMouseDown(button, (int) cursorX, (int) cursorY);
        }

        if (action == GLFW.GLFW_RELEASE) {
            heldButtons.remove(button);
            releasedButtons.add(button);

            for (int i = 0; i < listeners.size(); i++)
                listeners.get(i).onMouseUp(button, (int) cursorX, (int) cursorY);
        }
    }

    void onScroll(double dx, double dy) {

        scrollX += (float) dx;
        scrollY += (float) dy;

        for (int i = 0; i < listeners.size(); i++)
            listeners.get(i).onScroll((float) dx, (float) dy);
    }

    void onKey(int key, int action) {

        if (action == GLFW.GLFW_PRESS) {
            heldKeys.add(key);
            endingKeys.remove(key);
            clickedKeys.add(key);
            repeatedKeys.add(key);

            for (int i = 0; i < listeners.size(); i++)
                listeners.get(i).onKeyDown(key);
        }

        if (action == GLFW.GLFW_REPEAT)
            repeatedKeys.add(key);

        if (action == GLFW.GLFW_RELEASE) {
            endingKeys.add(key);
            releasedKeys.add(key);

            for (int i = 0; i < listeners.size(); i++)
                listeners.get(i).onKeyUp(key);
        }
    }

    void onChar(int codepoint) {
        for (int i = 0; i < listeners.size(); i++)
            listeners.get(i).onChar((char) codepoint);
    }

    void endFrame() {

        if (!endingKeys.isEmpty()) {
            heldKeys.removeAll(endingKeys);
            endingKeys.clear();
        }

        deltaX = 0;
        deltaY = 0;
        scrollX = 0;
        scrollY = 0;
        clickedKeys.clear();
        releasedKeys.clear();
        repeatedKeys.clear();
        clickedButtons.clear();
        releasedButtons.clear();
    }

    public void initCursors() {

        this.cursorDefault = GLFW.glfwCreateStandardCursor(GLFW.GLFW_ARROW_CURSOR);
        this.cursorResizeH = GLFW.glfwCreateStandardCursor(GLFW.GLFW_HRESIZE_CURSOR);
        this.cursorResizeV = GLFW.glfwCreateStandardCursor(GLFW.GLFW_VRESIZE_CURSOR);
        this.cursorResizeNWSE = GLFW.glfwCreateStandardCursor(GLFW.GLFW_RESIZE_NWSE_CURSOR);
        this.cursorResizeNESW = GLFW.glfwCreateStandardCursor(GLFW.GLFW_RESIZE_NESW_CURSOR);
    }

    public void setCursorShape(long windowHandle, int shape) {

        long cursor = switch (shape) {
            case EngineSetting.CURSOR_RESIZE_H -> cursorResizeH;
            case EngineSetting.CURSOR_RESIZE_V -> cursorResizeV;
            case EngineSetting.CURSOR_RESIZE_NWSE -> cursorResizeNWSE;
            case EngineSetting.CURSOR_RESIZE_NESW -> cursorResizeNESW;
            default -> cursorDefault;
        };

        GLFW.glfwSetCursor(windowHandle, cursor);
    }

    public void destroyCursors() {

        destroyCursor(cursorDefault);
        destroyCursor(cursorResizeH);
        destroyCursor(cursorResizeV);
        destroyCursor(cursorResizeNWSE);
        destroyCursor(cursorResizeNESW);

        for (long cursor : spriteCursorCache.values())
            destroyCursor(cursor);

        spriteCursorCache.clear();
    }

    private void destroyCursor(long cursor) {
        if (cursor != 0L)
            GLFW.glfwDestroyCursor(cursor);
    }

    // Input \\

    @Override
    public void addListener(InputListener listener) {
        listeners.add(listener);
    }

    @Override
    public void removeListener(InputListener listener) {
        listeners.remove(listener);
    }

    @Override
    public boolean isKeyClicked(int key) {
        return clickedKeys.contains(key);
    }

    @Override
    public boolean isKeyDown(int key) {
        return heldKeys.contains(key);
    }

    @Override
    public boolean isKeyRepeated(int key) {
        return repeatedKeys.contains(key);
    }

    @Override
    public boolean isKeyReleased(int key) {
        return releasedKeys.contains(key);
    }

    @Override
    public boolean isMouseClicked(int button) {
        return clickedButtons.contains(button);
    }

    @Override
    public boolean isMouseDown(int button) {
        return heldButtons.contains(button);
    }

    @Override
    public boolean isMouseReleased(int button) {
        return releasedButtons.contains(button);
    }

    @Override
    public float getMouseX() {
        return (float) cursorX;
    }

    @Override
    public float getMouseY() {
        return (float) cursorY;
    }

    @Override
    public float getDeltaX() {
        return deltaX;
    }

    @Override
    public float getDeltaY() {
        return deltaY;
    }

    @Override
    public float getScrollX() {
        return scrollX;
    }

    @Override
    public float getScrollY() {
        return scrollY;
    }

    @Override
    public void setCursorCatched(boolean captured) {
        GLFW.glfwSetInputMode(
                window,
                GLFW.GLFW_CURSOR,
                captured ? GLFW.GLFW_CURSOR_DISABLED : GLFW.GLFW_CURSOR_NORMAL);
    }

    @Override
    public void setCursorFromSprite(int gpuHandle, int width, int height) {

        long cursor = spriteCursorCache.get(gpuHandle);

        if (cursor == 0L) {
            ByteBuffer pixels = BufferUtils.createByteBuffer(width * height * EngineSetting.BYTES_PER_PIXEL_RGBA);

            GL11.glBindTexture(GL11.GL_TEXTURE_2D, gpuHandle);
            GL11.glGetTexImage(GL11.GL_TEXTURE_2D, 0, GL11.GL_RGBA, GL11.GL_UNSIGNED_BYTE, pixels);
            GL11.glBindTexture(GL11.GL_TEXTURE_2D, 0);

            GLFWImage image = GLFWImage.malloc();

            image.set(width, height, pixels);
            cursor = GLFW.glfwCreateCursor(image, 0, 0);
            image.free();

            spriteCursorCache.put(gpuHandle, cursor);
        }

        GLFW.glfwSetCursor(window, cursor);
    }

    @Override
    public void clearCursor() {
        GLFW.glfwSetCursor(window, 0L);
    }

    void refreshCursor(double x, double yDown) {

        cursorX = x;
        cursorY = toYUp(yDown);
    }
}