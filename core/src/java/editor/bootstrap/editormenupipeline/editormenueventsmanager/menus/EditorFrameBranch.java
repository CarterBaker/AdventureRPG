package editor.bootstrap.editormenupipeline.editormenueventsmanager.menus;

import application.kernel.windowpipeline.window.WindowInstance;
import engine.root.BranchPackage;

public class EditorFrameBranch extends BranchPackage {

    /*
     * Menu event handlers for the frame every editor window draws in place of
     * the OS one: minimize, maximize or restore, and close, each acting on the
     * OS window the pressed control sits in. Closing takes the OS close
     * button's own path, so the main window still saves its placement on the
     * way out.
     */

    // Frame \\

    public void minimize(WindowInstance windowInstance) {
        internal.windowPlatform.minimizeWindow(windowInstance.getGLWindow());
    }

    public void toggleMaximized(WindowInstance windowInstance) {

        WindowInstance osWindowInstance = windowInstance.getGLWindow();

        internal.windowPlatform.setMaximized(osWindowInstance, !internal.windowPlatform.isMaximized(osWindowInstance));
    }

    public void close(WindowInstance windowInstance) {
        internal.windowPlatform.requestClose(windowInstance.getGLWindow());
    }
}
