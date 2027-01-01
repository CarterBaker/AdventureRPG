package editor.runtime.languagetrainer;

import editor.bootstrap.languagetrainerpipeline.languagetrainermanager.LanguageTrainerPanelSystem;
import engine.root.ContextPackage;

public class LanguageTrainerContext extends ContextPackage {

    /*
     * Editor tab, the Dialogue menu's, that trains the language model people talk with. Its header holds Train, Stop
     * and Forget beside how far the training is; below them the talks from the Dialogue Trainer it will be taught. All
     * state lives in LanguageTrainerManager; this tab only shows it.
     */

    // Internal \\

    @Override
    protected void create() {
        create(LanguageTrainerPanelSystem.class);
    }

    @Override
    protected void awake() {
        getWindow().setCaptureEligible(false);
    }
}
