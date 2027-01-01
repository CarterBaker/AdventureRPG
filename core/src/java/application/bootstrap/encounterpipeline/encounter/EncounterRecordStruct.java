package application.bootstrap.encounterpipeline.encounter;

import engine.root.StructPackage;

public class EncounterRecordStruct extends StructPackage {

    /*
     * One encounter that came up, as the world's saves keep it: which it was, of whom and with which player, on which
     * day, and what the player answered, or nothing when it never did. It is all a being has to remember it by, and is
     * dropped once the encounter is remembered no longer.
     */

    // Identity
    private final String encounterName;
    private final long beingIdentity;
    private final long playerIdentity;

    // Outcome
    private final double day;
    private final String answerName;

    // Constructor \\

    public EncounterRecordStruct(
            String encounterName,
            long beingIdentity,
            long playerIdentity,
            double day,
            String answerName) {

        // Identity
        this.encounterName = encounterName;
        this.beingIdentity = beingIdentity;
        this.playerIdentity = playerIdentity;

        // Outcome
        this.day = day;
        this.answerName = answerName;
    }

    // Accessible \\

    public String getEncounterName() {
        return encounterName;
    }

    public long getBeingIdentity() {
        return beingIdentity;
    }

    public long getPlayerIdentity() {
        return playerIdentity;
    }

    public double getDay() {
        return day;
    }

    public String getAnswerName() {
        return answerName;
    }
}
