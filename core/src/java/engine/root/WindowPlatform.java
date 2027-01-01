package engine.root;

import application.kernel.windowpipeline.window.WindowInstance;
import engine.input.Input;

public interface WindowPlatform {

    /*
     * The platform contract the engine drives windows through: opening and
     * destroying windows, GL context switching, input lookup per OS window,
     * cursor, placement, display mode and vsync, whether a window is the one
     * uppermost under the cursor, and for a transparent window whether it lets
     * the cursor through to whatever lies behind it. A window that draws its
     * own frame minimizes, maximizes, closes and reads and sets its bounds in
     * screen units through the frame calls. A window's icon, shown on the
     * taskbar and in the window switcher, is read from a sprite's texture. A
     * question that must be answered before any menu can draw is asked in the
     * system's own dialog, which waits for a yes or a no.
     */

    void openWindow(WindowInstance windowInstance);

    void destroyWindow(WindowInstance windowInstance);

    boolean shouldClose(WindowInstance windowInstance);

    boolean isWindowFocused(WindowInstance windowInstance);

    boolean isWindowHovered(WindowInstance windowInstance);

    void makeContextCurrent(WindowInstance windowInstance);

    void syncInputForWindow(WindowInstance windowInstance);

    void swapBuffers(WindowInstance windowInstance);

    void restoreMainContext();

    void setCursorShape(long windowHandle, int shape);

    void syncWindowSize(WindowInstance windowInstance);

    void placeWindow(WindowInstance windowInstance, int screenX, int screenY, int width, int height);

    void moveWindow(WindowInstance windowInstance, int screenX, int screenY);

    void getScreenBounds(WindowInstance windowInstance, float[] out);

    void setScreenBounds(WindowInstance windowInstance, int screenX, int screenY, int width, int height);

    boolean getWorkArea(float screenX, float screenY, float[] out);

    boolean isMaximized(WindowInstance windowInstance);

    void setMaximized(WindowInstance windowInstance, boolean maximized);

    void minimizeWindow(WindowInstance windowInstance);

    boolean isFullscreen(WindowInstance windowInstance);

    void requestClose(WindowInstance windowInstance);

    boolean isTransparent(WindowInstance windowInstance);

    void setMousePassthrough(WindowInstance windowInstance, boolean passthrough);

    void setWindowIcon(WindowInstance windowInstance, int gpuHandle, int width, int height);

    void setFullscreen(boolean fullscreen);

    void setVsync(boolean vsync);

    boolean ask(String title, String question);

    void exit();

    Input getInputForWindow(WindowInstance windowInstance);

    float getCursorX(WindowInstance windowInstance);

    float getCursorY(WindowInstance windowInstance);

    void getCursorPos(WindowInstance windowInstance, float[] out);

    float getScreenX(WindowInstance windowInstance);

    float getScreenY(WindowInstance windowInstance);
}