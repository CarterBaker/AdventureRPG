package application.kernel.inputpipeline.inputmanager;

import application.bootstrap.shaderpipeline.sprite.SpriteData;
import application.bootstrap.shaderpipeline.sprite.SpriteHandle;
import application.bootstrap.shaderpipeline.sprite.SpriteInstance;
import application.kernel.windowpipeline.window.WindowInstance;
import application.kernel.windowpipeline.windowmanager.WindowManager;
import engine.root.EngineContext;
import engine.root.SystemPackage;

public class CursorSystem extends SystemPackage {

    /*
     * Owns cursor capture and cursor shape. Capture is driven only by
     * InputManager, which decides when it is granted or released. Shape is
     * either the OS default or a sprite; Lwjgl3Input reads back and caches the
     * sprite's cursor per GPU handle.
     */

    // Internal
    private WindowManager windowManager;

    // Internal \\

    @Override
    protected void get() {
        this.windowManager = get(WindowManager.class);
    }

    // Capture — package-private, driven by InputManager \\

    void capture(WindowInstance windowInstance) {

        windowManager.captureLockWindow(windowInstance);
        internal.windowPlatform.getInputForWindow(windowInstance.getGLWindow()).setCursorCatched(true);
    }

    void releaseCapture() {

        WindowInstance previouslyCapturedWindowInstance = windowManager.getCapturedWindow();

        windowManager.releaseCaptureLock();

        if (previouslyCapturedWindowInstance != null)
            internal.windowPlatform.getInputForWindow(previouslyCapturedWindowInstance.getGLWindow()).setCursorCatched(
            false);
    }

    void releaseCaptureIfOwner(WindowInstance windowInstance) {
        if (windowManager.getCapturedWindow() == windowInstance)
            releaseCapture();
    }

    void captureCursor(boolean captured, WindowInstance windowInstance) {
        if (captured)
            capture(windowInstance);
        else
            releaseCaptureIfOwner(windowInstance);
    }

    // Sprite cursor — public \\

    public void setCursorSprite(SpriteHandle spriteHandle) {
        applySpriteData(spriteHandle.getSpriteData());
    }

    public void setCursorSprite(SpriteInstance spriteInstance) {
        applySpriteData(spriteInstance.getSpriteData());
    }

    public void clearCursor() {
        EngineContext.input.clearCursor();
    }

    // Implementation \\

    private void applySpriteData(SpriteData spriteData) {
        EngineContext.input.setCursorFromSprite(
                spriteData.getGpuHandle(), spriteData.getWidth(), spriteData.getHeight());
    }
}