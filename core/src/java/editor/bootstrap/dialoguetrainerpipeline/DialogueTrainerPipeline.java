package editor.bootstrap.dialoguetrainerpipeline;

import editor.bootstrap.dialoguetrainerpipeline.dialoguetrainermanager.DialogueTrainerManager;
import engine.root.PipelinePackage;

public class DialogueTrainerPipeline extends PipelinePackage {

    /*
     * Registers the Dialogue Trainer's shared state, so the trainer tab, the
     * shared tabs it fills and the Preview holding the talk all see the same
     * trained talk.
     */

    // Internal \\

    @Override
    protected void create() {
        create(DialogueTrainerManager.class);
    }
}
