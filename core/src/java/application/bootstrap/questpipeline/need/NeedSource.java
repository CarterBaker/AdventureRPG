package application.bootstrap.questpipeline.need;

import application.bootstrap.dialoguepipeline.dialogue.DialogueMatter;

public enum NeedSource {

    /*
     * Where a need of somebody's comes from, and so what is worked out for it: ROBBED by an outlaw who roams nearby and
     * carries what was taken, MENACED by one who lives, LACKING a thing its household should keep and does not have,
     * CRAVING a thing of its own fancy, or with a MESSAGE for somebody in another home. Each names the matter a talk
     * knows it by.
     */

    ROBBED(DialogueMatter.ROBBED),
    MENACED(DialogueMatter.MENACED),
    LACKING(DialogueMatter.LACKING),
    CRAVING(DialogueMatter.CRAVING),
    MESSAGE(DialogueMatter.MESSAGE);

    // Internal
    private final DialogueMatter matter;

    // Constructor \\

    NeedSource(DialogueMatter matter) {
        this.matter = matter;
    }

    // Accessible \\

    public DialogueMatter getMatter() {
        return matter;
    }

    public boolean isAboutOutlaw() {
        return this == ROBBED || this == MENACED;
    }

    public boolean drawsThing() {
        return this == ROBBED || this == CRAVING || this == MESSAGE;
    }
}
