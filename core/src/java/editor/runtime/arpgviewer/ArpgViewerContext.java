package editor.runtime.arpgviewer;

import editor.bootstrap.infopipeline.infomanager.ArpgViewerPanelSystem;
import engine.root.ContextPackage;

public class ArpgViewerContext extends ContextPackage {

    /*
     * Editor tab showing the exact decoded contents of the ARPG file selected
     * in the Hierarchy, read from disk so unsaved edits never mask what the
     * file actually holds.
     */

    // Internal \\

    @Override
    protected void create() {
        create(ArpgViewerPanelSystem.class);
    }

    @Override
    protected void awake() {
        getWindow().setCaptureEligible(false);
    }
}
