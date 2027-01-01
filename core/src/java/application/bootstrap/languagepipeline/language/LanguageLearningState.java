package application.bootstrap.languagepipeline.language;

public enum LanguageLearningState {

    /*
     * Where a language model's learning stands: LEARNING while talks are gone through, LEARNED once what it learned is
     * in use, STOPPED when it was called off and nothing changed.
     */

    LEARNING,
    LEARNED,
    STOPPED
}
