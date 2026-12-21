package editor.bootstrap.editormenupipeline.editormenueventsmanager.menus;

import application.kernel.windowpipeline.window.WindowInstance;
import editor.runtime.worldmap.WorldMapContext;
import engine.root.BranchPackage;

public class WorldMapBranch extends BranchPackage {

    /*
     * Menu event handlers for the world map tab. Each action targets the map
     * paired with the window its button was clicked in.
     */

    // View Operations \\

    public void toggleFollow(WindowInstance windowInstance) {
        if (windowInstance.getContext() instanceof WorldMapContext worldMapContext)
            worldMapContext.toggleFollow();
    }
}
