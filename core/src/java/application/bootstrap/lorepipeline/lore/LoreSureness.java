package application.bootstrap.lorepipeline.lore;

import application.bootstrap.dialoguepipeline.dialogue.DialogueMatter;

public enum LoreSureness {

    /*
     * How somebody knows what they were asked about, from the least to the most: not at all, from talk going round,
     * half remembered, or for certain. Each is brought to the talk as a matter of its own, which picks how it is told.
     */

    NONE(DialogueMatter.UNTAUGHT),
    HEARSAY(DialogueMatter.HEARSAY),
    HALF(DialogueMatter.HALF_KNOWN),
    SURE(DialogueMatter.KNOWS);

    // Values
    public static final LoreSureness[] VALUES = values();

    // Matter
    private final DialogueMatter dialogueMatter;

    // Constructor \\

    LoreSureness(DialogueMatter dialogueMatter) {
        this.dialogueMatter = dialogueMatter;
    }

    // Accessible \\

    public DialogueMatter getDialogueMatter() {
        return dialogueMatter;
    }
}
