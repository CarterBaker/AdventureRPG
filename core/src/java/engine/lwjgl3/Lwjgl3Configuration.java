package engine.lwjgl3;

import java.util.function.BooleanSupplier;

import engine.graphics.display.DisplayModeStruct;
import engine.root.EngineSetting;
import org.lwjgl.glfw.GLFW;
import org.lwjgl.glfw.GLFWVidMode;

public class Lwjgl3Configuration {

    /*
     * Boot-time configuration for the LWJGL3 application. Consumed once during
     * Lwjgl3Application construction — never read again at runtime. The
     * windowed size and position are kept even when starting fullscreen, so
     * leaving fullscreen at runtime restores the saved windowed placement.
     * The frame flags shape the main window only: a borderless, fixed-size
     * window with a transparent framebuffer shows the desktop wherever the
     * engine draws nothing, and a locked display mode keeps that frame
     * whatever the fullscreen setting is changed to. A hidden main window is
     * created and never shown, for a tool that needs a GL context and no
     * screen.
     */

    // Identity
    String title;

    // Dimensions
    int width;
    int height;
    private int fullscreenWidth;
    private int fullscreenHeight;

    // Display
    private int glMajor;
    private int glMinor;
    private boolean fullscreen;
    private boolean maximized;
    private boolean vsync;

    // Frame
    private boolean visible;
    private boolean decorated;
    private boolean resizable;
    private boolean transparentFramebuffer;
    private boolean displayModeLocked;

    // Position
    private int windowX;
    private int windowY;

    // Callback
    private BooleanSupplier closeCallback;

    // Constructor \\

    public Lwjgl3Configuration() {

        // Identity
        this.title = EngineSetting.WINDOW_TITLE;

        // Dimensions
        this.width = EngineSetting.SETTINGS_DEFAULT_WINDOW_WIDTH;
        this.height = EngineSetting.SETTINGS_DEFAULT_WINDOW_HEIGHT;

        // Display
        this.glMajor = EngineSetting.OPENGL_VERSION_MAJOR;
        this.glMinor = EngineSetting.OPENGL_VERSION_MINOR;
        this.vsync = true;

        // Frame
        this.visible = true;
        this.decorated = true;
        this.resizable = true;

        // Position
        this.windowX = EngineSetting.WINDOW_POSITION_UNSET;
        this.windowY = EngineSetting.WINDOW_POSITION_UNSET;
    }

    // Accessible \\

    public static DisplayModeStruct getDisplayMode() {

        long monitor = GLFW.glfwGetPrimaryMonitor();
        GLFWVidMode mode = monitor != 0L ? GLFW.glfwGetVideoMode(monitor) : null;

        if (mode != null)
            return new DisplayModeStruct(mode.width(), mode.height(), mode.refreshRate());

        return new DisplayModeStruct(
                EngineSetting.WINDOW_FALLBACK_DISPLAY_WIDTH,
                EngineSetting.WINDOW_FALLBACK_DISPLAY_HEIGHT,
                EngineSetting.WINDOW_FALLBACK_REFRESH_RATE);
    }

    public void setTitle(String title) {
        this.title = title;
    }

    public void setWindowedMode(int width, int height) {

        this.width = width;
        this.height = height;
    }

    public void setFullscreenMode(DisplayModeStruct displayModeStruct) {

        this.fullscreen = true;
        this.fullscreenWidth = displayModeStruct.getWidth();
        this.fullscreenHeight = displayModeStruct.getHeight();
    }

    public void setMaximized(boolean maximized) {
        this.maximized = maximized;
    }

    public void useVsync(boolean vsync) {
        this.vsync = vsync;
    }

    public void setVisible(boolean visible) {
        this.visible = visible;
    }

    public void setDecorated(boolean decorated) {
        this.decorated = decorated;
    }

    public void setResizable(boolean resizable) {
        this.resizable = resizable;
    }

    public void setTransparentFramebuffer(boolean transparentFramebuffer) {
        this.transparentFramebuffer = transparentFramebuffer;
    }

    public void setDisplayModeLocked(boolean displayModeLocked) {
        this.displayModeLocked = displayModeLocked;
    }

    public void setWindowPosition(int x, int y) {

        this.windowX = x;
        this.windowY = y;
    }

    public void setCloseCallback(BooleanSupplier closeCallback) {
        this.closeCallback = closeCallback;
    }

    public int getGlMajor() {
        return glMajor;
    }

    public int getGlMinor() {
        return glMinor;
    }

    public boolean isFullscreen() {
        return fullscreen;
    }

    public int getFullscreenWidth() {
        return fullscreenWidth;
    }

    public int getFullscreenHeight() {
        return fullscreenHeight;
    }

    public boolean isMaximized() {
        return maximized;
    }

    public boolean isVsync() {
        return vsync;
    }

    public boolean isVisible() {
        return visible;
    }

    public boolean isDecorated() {
        return decorated;
    }

    public boolean isResizable() {
        return resizable;
    }

    public boolean isTransparentFramebuffer() {
        return transparentFramebuffer;
    }

    public boolean isDisplayModeLocked() {
        return displayModeLocked;
    }

    public int getWindowX() {
        return windowX;
    }

    public int getWindowY() {
        return windowY;
    }

    public BooleanSupplier getCloseCallback() {
        return closeCallback;
    }
}