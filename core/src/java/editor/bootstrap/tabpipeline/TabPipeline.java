package editor.bootstrap.tabpipeline;

import editor.bootstrap.tabpipeline.activewindowmanager.ActiveWindowManager;
import editor.bootstrap.tabpipeline.docklayoutsystem.DockLayoutSystem;
import editor.bootstrap.tabpipeline.editormessagemanager.EditorMessageManager;
import editor.bootstrap.tabpipeline.layoutmanager.LayoutManager;
import editor.bootstrap.tabpipeline.tabdragmanager.TabDragManager;
import editor.bootstrap.tabpipeline.tabmanager.TabManager;
import engine.root.PipelinePackage;

public class TabPipeline extends PipelinePackage {

    /*
     * Registers the editor tab managers: tabs, the one active window among
     * them, the last message from its tools, dock layout, dragging and saved
     * layouts.
     */

    // Internal \\

    @Override
    protected void create() {

        create(TabManager.class);
        create(ActiveWindowManager.class);
        create(EditorMessageManager.class);
        create(TabDragManager.class);
        create(DockLayoutSystem.class);
        create(LayoutManager.class);
    }
}