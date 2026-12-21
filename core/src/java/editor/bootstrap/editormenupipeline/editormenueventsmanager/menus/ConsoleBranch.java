package editor.bootstrap.editormenupipeline.editormenueventsmanager.menus;

import application.kernel.windowpipeline.window.WindowInstance;
import editor.runtime.console.ConsoleContext;
import engine.root.BranchPackage;

public class ConsoleBranch extends BranchPackage {

    /*
     * Menu event handlers for the console tab. Each action targets the
     * console paired with the window its button was clicked in.
     */

    // Console Operations \\

    public void clear(WindowInstance windowInstance) {
        if (windowInstance.getContext() instanceof ConsoleContext consoleContext)
            consoleContext.clear();
    }
}
