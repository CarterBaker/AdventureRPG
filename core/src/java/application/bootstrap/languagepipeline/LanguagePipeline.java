package application.bootstrap.languagepipeline;

import application.bootstrap.languagepipeline.languagemanager.LanguageManager;
import engine.root.PipelinePackage;

public class LanguagePipeline extends PipelinePackage {

    /*
     * Registers the language pipeline: LanguageManager, which owns the language models and runs every conversation held
     * with one. The pipeline is created ahead of the dialogue pipeline, whose beings listen and speak through it.
     */

    // Internal \\

    @Override
    protected void create() {
        create(LanguageManager.class);
    }
}
