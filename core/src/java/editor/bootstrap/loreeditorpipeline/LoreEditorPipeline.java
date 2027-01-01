package editor.bootstrap.loreeditorpipeline;

import editor.bootstrap.loreeditorpipeline.loreeditormanager.LoreEditorManager;
import engine.root.PipelinePackage;

public class LoreEditorPipeline extends PipelinePackage {

    /*
     * Registers the lore editor pipeline: the written lore every Lore tab lists, and its edits reaching the game as
     * they are made.
     */

    // Internal \\

    @Override
    protected void create() {
        create(LoreEditorManager.class);
    }
}
