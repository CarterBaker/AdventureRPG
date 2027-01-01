package engine.lwjgl3;

import java.nio.ByteBuffer;
import java.nio.DoubleBuffer;
import java.nio.IntBuffer;

import application.kernel.windowpipeline.window.WindowInstance;
import engine.input.Input;
import engine.root.EngineContext;
import engine.root.EngineSetting;
import engine.root.WindowPlatform;
import it.unimi.dsi.fastutil.ints.Int2LongMap;
import it.unimi.dsi.fastutil.ints.Int2LongOpenHashMap;
import it.unimi.dsi.fastutil.ints.Int2ObjectOpenHashMap;
import it.unimi.dsi.fastutil.longs.Long2IntOpenHashMap;
import org.lwjgl.BufferUtils;
import org.lwjgl.PointerBuffer;
import org.lwjgl.glfw.GLFW;
import org.lwjgl.glfw.GLFWImage;
import org.lwjgl.opengl.GL11;
import org.lwjgl.opengl.GL;
import org.lwjgl.opengl.GLCapabilities;
import org.lwjgl.util.tinyfd.TinyFileDialogs;

public class Lwjgl3WindowPlatform implements WindowPlatform {

    /*
     * Implements the WindowPlatform contract on GLFW for every window alike. GL
     * context binding is kept apart from input: only syncInputForWindow()
     * touches EngineContext.input. Display mode acts on the main window; vsync
     * is reapplied to every OS window. Hover is the OS's own answer, so a
     * window covered by another never claims the cursor. Transparency is read
     * from the window itself, and mouse passthrough hands the cursor to
     * whatever lies behind. Frame calls act on the window's OS state, and a
     * close asked for in code goes through the application exactly as the OS
     * close button does. A window's icon is read back from the sprite's
     * texture once, as a sprite cursor is. A question is asked in the system's
     * own dialog, with no the answer Enter gives; the main window belongs to
     * it meanwhile, so a fullscreen one is kept from minimizing as it loses
     * the focus, which would hide the dialog with it.
     */

    // Application
    private Lwjgl3Application application;

    // Window Registry
    private final Int2LongOpenHashMap windowID2Handle;
    private final Int2ObjectOpenHashMap<GLCapabilities> windowID2Capabilities;
    private final Long2IntOpenHashMap handle2WindowID;

    // Scratch
    private final DoubleBuffer cursorScratchX;
    private final DoubleBuffer cursorScratchY;
    private final IntBuffer posScratchX;
    private final IntBuffer posScratchY;
    private final IntBuffer sizeScratchW;
    private final IntBuffer sizeScratchH;
    private final IntBuffer framebufferScratchW;
    private final IntBuffer framebufferScratchH;

    public Lwjgl3WindowPlatform() {

        // Window Registry
        this.windowID2Handle = new Int2LongOpenHashMap();
        this.windowID2Capabilities = new Int2ObjectOpenHashMap<>();
        this.handle2WindowID = new Long2IntOpenHashMap();

        // Scratch
        this.cursorScratchX = BufferUtils.createDoubleBuffer(1);
        this.cursorScratchY = BufferUtils.createDoubleBuffer(1);
        this.posScratchX = BufferUtils.createIntBuffer(1);
        this.posScratchY = BufferUtils.createIntBuffer(1);
        this.sizeScratchW = BufferUtils.createIntBuffer(1);
        this.sizeScratchH = BufferUtils.createIntBuffer(1);
        this.framebufferScratchW = BufferUtils.createIntBuffer(1);
        this.framebufferScratchH = BufferUtils.createIntBuffer(1);

        windowID2Handle.defaultReturnValue(0L);
        handle2WindowID.defaultReturnValue(EngineSetting.WINDOW_ID_UNKNOWN);
    }

    public void setApplication(Lwjgl3Application application) {
        this.application = application;
    }

    // Window \\

    @Override
    public void openWindow(WindowInstance windowInstance) {

        int windowID = windowInstance.getWindowID();
        long handle = resolveOrCreateHandle(windowInstance);

        windowID2Handle.put(windowID, handle);
        handle2WindowID.put(handle, windowID);
        windowInstance.setNativeHandle(handle);

        primeWindowContext(windowID, handle);
        GLFW.glfwShowWindow(handle);

        syncWindowSize(windowInstance);
        syncScreenPosition(windowInstance);

        GLFW.glfwSetWindowPosCallback(handle, (h, x, y) -> {
            windowInstance.setScreenPosition(x, y);
            application.onWindowMoved(h);
        });
    }

    @Override
    public void destroyWindow(WindowInstance windowInstance) {

        long handle = windowID2Handle.remove(windowInstance.getWindowID());

        if (handle == 0L)
            return;

        handle2WindowID.remove(handle);
        application.removeSecondaryWindow(handle);
        GLFW.glfwDestroyWindow(handle);
        windowID2Capabilities.remove(windowInstance.getWindowID());
        windowInstance.setNativeHandle(0L);
    }

    @Override
    public boolean shouldClose(WindowInstance windowInstance) {

        if (!windowInstance.hasNativeHandle())
            return false;

        return GLFW.glfwWindowShouldClose(windowInstance.getNativeHandle());
    }

    @Override
    public boolean isWindowFocused(WindowInstance windowInstance) {

        if (!windowInstance.hasNativeHandle())
            return false;

        return GLFW.glfwGetWindowAttrib(windowInstance.getNativeHandle(), GLFW.GLFW_FOCUSED) == GLFW.GLFW_TRUE;
    }

    @Override
    public boolean isWindowHovered(WindowInstance windowInstance) {

        if (!windowInstance.hasNativeHandle())
            return false;

        long handle = windowInstance.getNativeHandle();

        return GLFW.glfwGetWindowAttrib(handle, GLFW.GLFW_HOVERED) == GLFW.GLFW_TRUE
                || GLFW.glfwGetWindowAttrib(handle, GLFW.GLFW_MOUSE_PASSTHROUGH) == GLFW.GLFW_TRUE;
    }

    @Override
    public void makeContextCurrent(WindowInstance windowInstance) {

        if (!windowInstance.hasNativeHandle())
            return;

        bindContext(windowInstance.getWindowID(), windowInstance.getNativeHandle());
    }

    @Override
    public void syncInputForWindow(WindowInstance windowInstance) {

        if (!windowInstance.hasNativeHandle())
            return;

        cursorScratchX.clear();
        cursorScratchY.clear();
        GLFW.glfwGetCursorPos(windowInstance.getNativeHandle(), cursorScratchX, cursorScratchY);

        Lwjgl3Input windowInput = application.getLwjglInputForHandle(windowInstance.getNativeHandle());

        if (windowInput != null)
            windowInput.refreshCursor(cursorScratchX.get(0), cursorScratchY.get(0));
    }

    @Override
    public Input getInputForWindow(WindowInstance windowInstance) {

        if (!windowInstance.hasNativeHandle())
            return null;

        return application.getInputForHandle(windowInstance.getNativeHandle());
    }

    @Override
    public void swapBuffers(WindowInstance windowInstance) {

        if (!windowInstance.hasNativeHandle())
            return;

        GLFW.glfwSwapBuffers(windowInstance.getNativeHandle());
    }

    @Override
    public void restoreMainContext() {

        if (!(EngineContext.display instanceof Lwjgl3Display display))
            return;

        bindContext(EngineSetting.MAIN_WINDOW_ID, display.getMainHandle());
    }

    @Override
    public void setCursorShape(long windowHandle, int shape) {

        Lwjgl3Input windowInput = application.getLwjglInputForHandle(windowHandle);

        if (windowInput == null)
            return;

        windowInput.setCursorShape(windowHandle, shape);
    }

    @Override
    public void exit() {

        long mainHandle = windowID2Handle.get(EngineSetting.MAIN_WINDOW_ID);

        if (mainHandle != 0L)
            GLFW.glfwSetWindowShouldClose(mainHandle, true);
    }

    @Override
    public void syncWindowSize(WindowInstance windowInstance) {

        if (!windowInstance.hasNativeHandle())
            return;

        IntBuffer w = BufferUtils.createIntBuffer(1);
        IntBuffer h = BufferUtils.createIntBuffer(1);

        GLFW.glfwGetFramebufferSize(windowInstance.getNativeHandle(), w, h);

        int width = w.get(0);
        int height = h.get(0);

        if (width > 0 && height > 0)
            windowInstance.resize(width, height);
    }

    // Placement \\

    @Override
    public void placeWindow(WindowInstance windowInstance, int screenX, int screenY, int width, int height) {

        if (!windowInstance.hasNativeHandle() || width <= 0 || height <= 0)
            return;

        long handle = windowInstance.getNativeHandle();

        sizeScratchW.clear();
        sizeScratchH.clear();
        framebufferScratchW.clear();
        framebufferScratchH.clear();
        GLFW.glfwGetWindowSize(handle, sizeScratchW, sizeScratchH);
        GLFW.glfwGetFramebufferSize(handle, framebufferScratchW, framebufferScratchH);

        int screenWidth = toScreenUnits(width, sizeScratchW.get(0), framebufferScratchW.get(0));
        int screenHeight = toScreenUnits(height, sizeScratchH.get(0), framebufferScratchH.get(0));

        GLFW.glfwSetWindowSize(handle, screenWidth, screenHeight);

        if (isOnAnyMonitor(screenX, screenY, screenWidth, screenHeight))
            GLFW.glfwSetWindowPos(handle, screenX, screenY);

        syncWindowSize(windowInstance);
        syncScreenPosition(windowInstance);
    }

    @Override
    public void moveWindow(WindowInstance windowInstance, int screenX, int screenY) {

        if (!windowInstance.hasNativeHandle())
            return;

        GLFW.glfwSetWindowPos(windowInstance.getNativeHandle(), screenX, screenY);
        syncScreenPosition(windowInstance);
    }

    // Frame \\

    @Override
    public void getScreenBounds(WindowInstance windowInstance, float[] out) {

        if (!windowInstance.hasNativeHandle()) {
            out[EngineSetting.RECT_X] = 0f;
            out[EngineSetting.RECT_Y] = 0f;
            out[EngineSetting.RECT_WIDTH] = 0f;
            out[EngineSetting.RECT_HEIGHT] = 0f;
            return;
        }

        posScratchX.clear();
        posScratchY.clear();
        sizeScratchW.clear();
        sizeScratchH.clear();
        GLFW.glfwGetWindowPos(windowInstance.getNativeHandle(), posScratchX, posScratchY);
        GLFW.glfwGetWindowSize(windowInstance.getNativeHandle(), sizeScratchW, sizeScratchH);
        out[EngineSetting.RECT_X] = posScratchX.get(0);
        out[EngineSetting.RECT_Y] = posScratchY.get(0);
        out[EngineSetting.RECT_WIDTH] = sizeScratchW.get(0);
        out[EngineSetting.RECT_HEIGHT] = sizeScratchH.get(0);
    }

    @Override
    public void setScreenBounds(WindowInstance windowInstance, int screenX, int screenY, int width, int height) {

        if (!windowInstance.hasNativeHandle() || width <= 0 || height <= 0)
            return;

        GLFW.glfwSetWindowMonitor(
                windowInstance.getNativeHandle(),
                0L,
                screenX,
                screenY,
                width,
                height,
                GLFW.GLFW_DONT_CARE);
        syncScreenPosition(windowInstance);
    }

    @Override
    public boolean getWorkArea(float screenX, float screenY, float[] out) {

        PointerBuffer monitors = GLFW.glfwGetMonitors();

        if (monitors == null)
            return false;

        for (int i = 0; i < monitors.limit(); i++) {

            posScratchX.clear();
            posScratchY.clear();
            sizeScratchW.clear();
            sizeScratchH.clear();
            GLFW.glfwGetMonitorWorkarea(monitors.get(i), posScratchX, posScratchY, sizeScratchW, sizeScratchH);

            int areaX = posScratchX.get(0);
            int areaY = posScratchY.get(0);
            int areaWidth = sizeScratchW.get(0);
            int areaHeight = sizeScratchH.get(0);

            if (screenX < areaX || screenX >= areaX + areaWidth || screenY < areaY || screenY >= areaY + areaHeight)
                continue;

            out[EngineSetting.RECT_X] = areaX;
            out[EngineSetting.RECT_Y] = areaY;
            out[EngineSetting.RECT_WIDTH] = areaWidth;
            out[EngineSetting.RECT_HEIGHT] = areaHeight;
            return true;
        }

        return false;
    }

    @Override
    public boolean isMaximized(WindowInstance windowInstance) {
        return windowInstance.hasNativeHandle()
                && GLFW.glfwGetWindowAttrib(windowInstance.getNativeHandle(), GLFW.GLFW_MAXIMIZED) == GLFW.GLFW_TRUE;
    }

    @Override
    public void setMaximized(WindowInstance windowInstance, boolean maximized) {

        if (!windowInstance.hasNativeHandle())
            return;

        if (maximized)
            GLFW.glfwMaximizeWindow(windowInstance.getNativeHandle());
        else
            GLFW.glfwRestoreWindow(windowInstance.getNativeHandle());
    }

    @Override
    public void minimizeWindow(WindowInstance windowInstance) {

        if (!windowInstance.hasNativeHandle())
            return;

        GLFW.glfwIconifyWindow(windowInstance.getNativeHandle());
    }

    @Override
    public boolean isFullscreen(WindowInstance windowInstance) {
        return windowInstance.hasNativeHandle() && GLFW.glfwGetWindowMonitor(windowInstance.getNativeHandle()) != 0L;
    }

    @Override
    public void requestClose(WindowInstance windowInstance) {

        if (!windowInstance.hasNativeHandle())
            return;

        application.requestClose(windowInstance.getNativeHandle());
    }

    // Transparency \\

    @Override
    public boolean isTransparent(WindowInstance windowInstance) {
        return windowInstance.hasNativeHandle()
                && GLFW.glfwGetWindowAttrib(windowInstance.getNativeHandle(), GLFW.GLFW_TRANSPARENT_FRAMEBUFFER)
                        == GLFW.GLFW_TRUE;
    }

    @Override
    public void setMousePassthrough(WindowInstance windowInstance, boolean passthrough) {

        if (!windowInstance.hasNativeHandle())
            return;

        GLFW.glfwSetWindowAttrib(
                windowInstance.getNativeHandle(),
                GLFW.GLFW_MOUSE_PASSTHROUGH,
                passthrough ? GLFW.GLFW_TRUE : GLFW.GLFW_FALSE);
    }

    // Icon \\

    @Override
    public void setWindowIcon(WindowInstance windowInstance, int gpuHandle, int width, int height) {

        if (!windowInstance.hasNativeHandle())
            return;

        ByteBuffer pixels = BufferUtils.createByteBuffer(width * height * EngineSetting.COLOR_CHANNEL_COUNT);

        GL11.glBindTexture(GL11.GL_TEXTURE_2D, gpuHandle);
        GL11.glGetTexImage(GL11.GL_TEXTURE_2D, 0, GL11.GL_RGBA, GL11.GL_UNSIGNED_BYTE, pixels);
        GL11.glBindTexture(GL11.GL_TEXTURE_2D, 0);

        GLFWImage.Buffer images = GLFWImage.malloc(1);

        images.get(0).set(width, height, pixels);
        GLFW.glfwSetWindowIcon(windowInstance.getNativeHandle(), images);
        images.free();
    }

    // Display Mode \\

    @Override
    public void setFullscreen(boolean fullscreen) {
        application.setFullscreen(fullscreen);
    }

    @Override
    public void setVsync(boolean vsync) {

        application.setSwapInterval(vsync ? 1 : 0);

        long previousContext = GLFW.glfwGetCurrentContext();
        GLCapabilities previousCapabilities = GL.getCapabilities();

        for (Int2LongMap.Entry entry : windowID2Handle.int2LongEntrySet()) {
            bindContext(entry.getIntKey(), entry.getLongValue());
            GLFW.glfwSwapInterval(application.getSwapInterval());
        }

        restoreContext(previousContext, previousCapabilities);
    }

    // Question \\

    @Override
    public boolean ask(String title, String question) {

        long mainHandle = windowID2Handle.get(EngineSetting.MAIN_WINDOW_ID);

        GLFW.glfwSetWindowAttrib(mainHandle, GLFW.GLFW_AUTO_ICONIFY, GLFW.GLFW_FALSE);

        boolean agreed = TinyFileDialogs.tinyfd_messageBox(
                title, question, EngineSetting.DIALOG_TYPE_YES_NO, EngineSetting.DIALOG_ICON_WARNING, false);

        GLFW.glfwSetWindowAttrib(mainHandle, GLFW.GLFW_AUTO_ICONIFY, GLFW.GLFW_TRUE);

        return agreed;
    }

    // Cursor Position \\

    @Override
    public float getCursorX(WindowInstance windowInstance) {

        if (!windowInstance.hasNativeHandle())
            return 0f;

        cursorScratchX.clear();
        cursorScratchY.clear();
        GLFW.glfwGetCursorPos(windowInstance.getNativeHandle(), cursorScratchX, cursorScratchY);

        return (float) cursorScratchX.get(0);
    }

    @Override
    public float getCursorY(WindowInstance windowInstance) {

        if (!windowInstance.hasNativeHandle())
            return 0f;

        cursorScratchX.clear();
        cursorScratchY.clear();
        GLFW.glfwGetCursorPos(windowInstance.getNativeHandle(), cursorScratchX, cursorScratchY);

        return (float) cursorScratchY.get(0);
    }

    @Override
    public void getCursorPos(WindowInstance windowInstance, float[] out) {

        if (!windowInstance.hasNativeHandle()) {
            out[EngineSetting.RECT_X] = 0f;
            out[EngineSetting.RECT_Y] = 0f;
            return;
        }

        cursorScratchX.clear();
        cursorScratchY.clear();
        GLFW.glfwGetCursorPos(windowInstance.getNativeHandle(), cursorScratchX, cursorScratchY);
        out[EngineSetting.RECT_X] = (float) cursorScratchX.get(0);
        out[EngineSetting.RECT_Y] = (float) cursorScratchY.get(0);
    }

    // Screen Position \\

    @Override
    public float getScreenX(WindowInstance windowInstance) {

        if (!windowInstance.hasNativeHandle())
            return 0f;

        posScratchX.clear();
        posScratchY.clear();
        GLFW.glfwGetWindowPos(windowInstance.getNativeHandle(), posScratchX, posScratchY);

        return posScratchX.get(0);
    }

    @Override
    public float getScreenY(WindowInstance windowInstance) {

        if (!windowInstance.hasNativeHandle())
            return 0f;

        posScratchX.clear();
        posScratchY.clear();
        GLFW.glfwGetWindowPos(windowInstance.getNativeHandle(), posScratchX, posScratchY);

        return posScratchY.get(0);
    }

    // Utility \\

    private void syncScreenPosition(WindowInstance windowInstance) {

        if (!windowInstance.hasNativeHandle())
            return;

        posScratchX.clear();
        posScratchY.clear();
        GLFW.glfwGetWindowPos(windowInstance.getNativeHandle(), posScratchX, posScratchY);
        windowInstance.setScreenPosition(posScratchX.get(0), posScratchY.get(0));
    }

    private int toScreenUnits(int framebufferPixels, int windowSize, int framebufferSize) {

        if (windowSize <= 0 || framebufferSize <= 0)
            return framebufferPixels;

        return Math.max(1, Math.round(framebufferPixels * (float) windowSize / framebufferSize));
    }

    private boolean isOnAnyMonitor(int screenX, int screenY, int width, int height) {

        PointerBuffer monitors = GLFW.glfwGetMonitors();

        if (monitors == null)
            return false;

        for (int i = 0; i < monitors.limit(); i++) {

            posScratchX.clear();
            posScratchY.clear();
            sizeScratchW.clear();
            sizeScratchH.clear();
            GLFW.glfwGetMonitorWorkarea(monitors.get(i), posScratchX, posScratchY, sizeScratchW, sizeScratchH);

            int monitorX = posScratchX.get(0);
            int monitorY = posScratchY.get(0);

            if (screenX < monitorX + sizeScratchW.get(0)
                    && screenX + width > monitorX
                    && screenY < monitorY + sizeScratchH.get(0)
                    && screenY + height > monitorY)
                return true;
        }

        return false;
    }

    private long resolveOrCreateHandle(WindowInstance windowInstance) {

        long handle = windowID2Handle.get(windowInstance.getWindowID());

        if (handle != 0L)
            return handle;

        if (windowInstance.getWindowID() == EngineSetting.MAIN_WINDOW_ID
                && EngineContext.display instanceof Lwjgl3Display display)
            return display.getMainHandle();

        return application.newWindow(windowInstance.getTitle(), windowInstance.getWidth(), windowInstance.getHeight());
    }

    private void primeWindowContext(int windowID, long windowHandle) {

        long previousContext = GLFW.glfwGetCurrentContext();
        GLCapabilities previousCapabilities = GL.getCapabilities();

        bindContext(windowID, windowHandle);
        GLFW.glfwSwapInterval(application.getSwapInterval());

        if (previousContext != windowHandle)
            restoreContext(previousContext, previousCapabilities);
    }

    private void restoreContext(long windowHandle, GLCapabilities previousCapabilities) {

        if (windowHandle == 0L) {
            GLFW.glfwMakeContextCurrent(0L);
            GL.setCapabilities(null);
            return;
        }

        int windowID = handle2WindowID.get(windowHandle);

        if (windowID == EngineSetting.WINDOW_ID_UNKNOWN) {
            GLFW.glfwMakeContextCurrent(windowHandle);
            GL.setCapabilities(previousCapabilities);
            return;
        }

        bindContext(windowID, windowHandle);
    }

    private void bindContext(int windowID, long windowHandle) {

        GLFW.glfwMakeContextCurrent(windowHandle);
        ensureCapabilitiesForCurrentContext(windowID);
    }

    private void ensureCapabilitiesForCurrentContext(int windowID) {

        GLCapabilities caps = windowID2Capabilities.get(windowID);

        if (caps == null) {
            caps = GL.createCapabilities();
            windowID2Capabilities.put(windowID, caps);
        }

        GL.setCapabilities(caps);
    }

}