package application.bootstrap.languagepipeline.language;

public enum LanguageTalkState {

    /*
     * Where a conversation with a language model stands: IDLE with nothing asked of it, THINKING while it works out
     * what a line meant, UNDERSTOOD once it has, SPEAKING while its answer is being written and SPOKEN once the answer
     * is whole.
     */

    IDLE,
    THINKING,
    UNDERSTOOD,
    SPEAKING,
    SPOKEN
}
