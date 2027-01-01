package editor.bootstrap.editormenupipeline.editormenueventsmanager.menus;

import editor.bootstrap.languagetrainerpipeline.languagetrainermanager.LanguageTrainerManager;
import engine.root.BranchPackage;

public class LanguageTrainerBranch extends BranchPackage {

    /*
     * Menu event handlers for the Language Trainer: Train has the language model learn, Stop calls that off and Forget
     * puts the model back as it came.
     */

    // Internal
    private LanguageTrainerManager languageTrainerManager;

    // Internal \\

    @Override
    protected void get() {
        this.languageTrainerManager = get(LanguageTrainerManager.class);
    }

    // Training \\

    public void train() {
        languageTrainerManager.train();
    }

    public void stop() {
        languageTrainerManager.stop();
    }

    public void forget() {
        languageTrainerManager.forget();
    }
}
