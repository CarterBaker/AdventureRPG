package editor.bootstrap.languagetrainerpipeline;

import editor.bootstrap.languagetrainerpipeline.languagetrainermanager.LanguageTrainerManager;
import editor.bootstrap.languagetrainerpipeline.talkmanager.TalkManager;
import engine.root.PipelinePackage;

public class LanguageTrainerPipeline extends PipelinePackage {

    /*
     * Registers what trains the language model in the editor: TalkManager, which reads the talks it is made from, and
     * LanguageTrainerManager, which teaches it those and the talks held in the Dialogue Trainer.
     */

    // Internal \\

    @Override
    protected void create() {

        create(TalkManager.class);
        create(LanguageTrainerManager.class);
    }
}
