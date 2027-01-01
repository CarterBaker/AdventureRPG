package application.bootstrap.dialoguepipeline.dialogue;

import engine.root.StructPackage;

public class DialogueMatterStruct extends StructPackage {

    /*
     * The business standing between the two in a talk as it is this turn, written afresh before every turn by whatever
     * knows of it: which matters hold, as a mask, and the words each value of them is said with. The dialogue pipeline
     * only reads it, so it knows nothing of shops or of what else two beings may have to settle.
     */

    // Matters
    private long mask;

    // Words
    private final StringBuilder[] words;

    // Constructor \\

    public DialogueMatterStruct() {

        // Words
        this.words = new StringBuilder[DialogueValue.VALUES.length];

        for (int i = 0; i < words.length; i++)
            words[i] = new StringBuilder();
    }

    // Management \\

    public void clear() {

        this.mask = 0;

        for (int i = 0; i < words.length; i++)
            words[i].setLength(0);
    }

    public void add(DialogueMatter matter) {
        this.mask |= matter.toMask();
    }

    public void replace(long clearedMask, long addedMask) {
        this.mask = mask & ~clearedMask | addedMask;
    }

    public StringBuilder beginWords(DialogueValue value) {

        words[value.ordinal()].setLength(0);

        return words[value.ordinal()];
    }

    // Accessible \\

    public long getMask() {
        return mask;
    }

    public StringBuilder getWords(DialogueValue value) {
        return words[value.ordinal()];
    }
}
