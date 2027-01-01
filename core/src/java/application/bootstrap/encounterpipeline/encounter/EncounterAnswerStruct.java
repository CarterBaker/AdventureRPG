package application.bootstrap.encounterpipeline.encounter;

import application.bootstrap.dialoguepipeline.dialogue.DialogueStandingStruct;
import engine.root.EngineSetting;
import engine.root.StructPackage;

public class EncounterAnswerStruct extends StructPackage {

    /*
     * One thing the player may answer a being with in an encounter: how it is said and the being's reply to it, as the
     * talk holds them, what must be so for it to stand open, what it brings about, whether the talk ends on it, and the
     * encounter it leads into, if any.
     */

    // Identity
    private final String answerName;
    private final DialogueStandingStruct dialogueStandingStruct;

    // Choice
    private final EncounterFactStruct[] facts;

    // Outcome
    private final EncounterEffectStruct[] effects;
    private final boolean ending;
    private final boolean staying;
    private final String nextEncounterName;

    // Link
    private short nextEncounterID;

    // Constructor \\

    public EncounterAnswerStruct(
            String answerName,
            DialogueStandingStruct dialogueStandingStruct,
            EncounterFactStruct[] facts,
            EncounterEffectStruct[] effects,
            boolean ending,
            boolean staying,
            String nextEncounterName) {

        // Identity
        this.answerName = answerName;
        this.dialogueStandingStruct = dialogueStandingStruct;

        // Choice
        this.facts = facts;

        // Outcome
        this.effects = effects;
        this.ending = ending;
        this.staying = staying;
        this.nextEncounterName = nextEncounterName;
    }

    // Management \\

    public void link(short nextEncounterID) {
        this.nextEncounterID = nextEncounterID;
    }

    // Accessible \\

    public String getAnswerName() {
        return answerName;
    }

    public DialogueStandingStruct getStanding() {
        return dialogueStandingStruct;
    }

    public EncounterFactStruct[] getFacts() {
        return facts;
    }

    public EncounterEffectStruct[] getEffects() {
        return effects;
    }

    public boolean isEnding() {
        return ending;
    }

    public boolean isStaying() {
        return staying;
    }

    public boolean isLeading() {
        return !nextEncounterName.isEmpty();
    }

    public String getNextEncounterName() {
        return nextEncounterName;
    }

    public short getNextEncounterID() {
        return isLeading() ? nextEncounterID : EngineSetting.REGISTRY_RESERVED_ID;
    }
}
