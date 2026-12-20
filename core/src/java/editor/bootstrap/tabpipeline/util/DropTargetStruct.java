package editor.bootstrap.tabpipeline.util;

import application.kernel.windowpipeline.window.WindowInstance;
import editor.bootstrap.tabpipeline.docknode.DockNodeStruct;
import engine.root.StructPackage;

public class DropTargetStruct extends StructPackage {

    /*
     * Resolved drop destination for the current drag frame. Holds the OS window
     * the cursor is over, the BSP leaf under the cursor, and which quadrant of
     * that leaf the cursor occupies. Null leaf (and zone) means the cursor is
     * over an OS window but outside every leaf — the drop docks into that
     * window's largest leaf, or becomes its first tab. No target at all means
     * the cursor is outside every OS window — the drop opens a new one.
     */

    // Target
    private WindowInstance windowInstance;
    private DockNodeStruct dockNodeStruct;
    private DropZone zone;

    // Internal \\

    public DropTargetStruct(WindowInstance windowInstance, DockNodeStruct dockNodeStruct, DropZone zone) {

        // Target
        this.windowInstance = windowInstance;
        this.dockNodeStruct = dockNodeStruct;
        this.zone = zone;
    }

    // Accessible \\

    public WindowInstance getWindow() {
        return windowInstance;
    }

    public DockNodeStruct getLeaf() {
        return dockNodeStruct;
    }

    public DropZone getZone() {
        return zone;
    }

    public boolean matches(DropTargetStruct otherDropTargetStruct) {

        if (otherDropTargetStruct == null)
            return false;

        return windowInstance == otherDropTargetStruct.windowInstance
                && dockNodeStruct == otherDropTargetStruct.dockNodeStruct
                && zone == otherDropTargetStruct.zone;
    }
}