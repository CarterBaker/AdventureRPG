package application.bootstrap.dialoguepipeline.dialogue;

public enum DialogueVoice {

    /*
     * How a reply is said when a language model speaks for the being, named by a reply's "voice". TOLD has the model
     * say what the reply's own line says in words that fit the talk, keeping every name and number in it. FREE has it
     * answer in the way of that line, turned to what was said to it. KNOWN has it answer out of the facts the being
     * knows of what it was asked about, the line being the one that answers best, and holds it to those facts. LINE
     * keeps the reply's own line, for a being with no breath to spare and for words that matter exactly.
     */

    TOLD,
    FREE,
    KNOWN,
    LINE
}
