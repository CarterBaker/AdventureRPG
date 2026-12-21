package editor.bootstrap.editormenupipeline;

import editor.bootstrap.editormenupipeline.editormenueventsmanager.EditorMenuEventsManager;
import engine.root.PipelinePackage;

public class EditorMenuPipeline extends PipelinePackage {

    /*
     * Registers the editor's menu callbacks: the one set of branches the toolbar, every tab's chrome and every tool
     * route their menu events to, created after every other editor pipeline so each branch can fetch what it acts on.
     */

    // Internal \\

    @Override
    protected void create() {
        create(EditorMenuEventsManager.class);
    }
}
