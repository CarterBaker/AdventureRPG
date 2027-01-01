package application.bootstrap.encounterpipeline.encounter;

import application.bootstrap.progressionpipeline.util.ValueMapStruct;
import engine.root.DataPackage;

public class EncounterData extends DataPackage {

    /*
     * Immutable encounter loaded from ARPG: one thing that can come up between a person and a player. It carries how it
     * begins and whom it may come of, how often a being is minded to, drawn for a stretch of days, how long it rests
     * and is remembered once it has come up, what it is worth when several could, whether it waits for nothing else
     * that came up lately, the traits that make it likelier, and everything that must be so; how the being goes about
     * it; and what it opens with, what may be answered, and what comes of being ignored. The seed is the stable number
     * of its name, which every draw of it starts from. Owned by EncounterHandle for the engine lifetime.
     */

    // Identity
    private final String encounterName;
    private final short encounterID;
    private final long seed;

    // Chance
    private final EncounterBegin encounterBegin;
    private final EncounterWhoStruct encounterWhoStruct;
    private final float chance;
    private final float days;
    private final float restDays;
    private final float rememberedDays;
    private final float rank;
    private final boolean urgent;
    private final ValueMapStruct leansValueMapStruct;
    private final EncounterFactStruct[] facts;

    // Meeting
    private final float reachBlocks;
    private final boolean approaching;
    private final float patienceSeconds;

    // Outcome
    private final short openingReplyID;
    private final EncounterEffectStruct[] openingEffects;
    private final EncounterAnswerStruct[] answers;
    private final EncounterEffectStruct[] ignoredEffects;

    // Constructor \\

    public EncounterData(
            String encounterName,
            short encounterID,
            long seed,
            EncounterBegin encounterBegin,
            EncounterWhoStruct encounterWhoStruct,
            float chance,
            float days,
            float restDays,
            float rememberedDays,
            float rank,
            boolean urgent,
            ValueMapStruct leansValueMapStruct,
            EncounterFactStruct[] facts,
            float reachBlocks,
            boolean approaching,
            float patienceSeconds,
            short openingReplyID,
            EncounterEffectStruct[] openingEffects,
            EncounterAnswerStruct[] answers,
            EncounterEffectStruct[] ignoredEffects) {

        // Identity
        this.encounterName = encounterName;
        this.encounterID = encounterID;
        this.seed = seed;

        // Chance
        this.encounterBegin = encounterBegin;
        this.encounterWhoStruct = encounterWhoStruct;
        this.chance = chance;
        this.days = days;
        this.restDays = restDays;
        this.rememberedDays = rememberedDays;
        this.rank = rank;
        this.urgent = urgent;
        this.leansValueMapStruct = leansValueMapStruct;
        this.facts = facts;

        // Meeting
        this.reachBlocks = reachBlocks;
        this.approaching = approaching;
        this.patienceSeconds = patienceSeconds;

        // Outcome
        this.openingReplyID = openingReplyID;
        this.openingEffects = openingEffects;
        this.answers = answers;
        this.ignoredEffects = ignoredEffects;
    }

    // Accessible \\

    public String getEncounterName() {
        return encounterName;
    }

    public short getEncounterID() {
        return encounterID;
    }

    public long getSeed() {
        return seed;
    }

    public EncounterBegin getBegin() {
        return encounterBegin;
    }

    public EncounterWhoStruct getWho() {
        return encounterWhoStruct;
    }

    public float getChance() {
        return chance;
    }

    public float getDays() {
        return days;
    }

    public float getRestDays() {
        return restDays;
    }

    public float getRememberedDays() {
        return rememberedDays;
    }

    public float getRank() {
        return rank;
    }

    public boolean isUrgent() {
        return urgent;
    }

    public ValueMapStruct getLeans() {
        return leansValueMapStruct;
    }

    public EncounterFactStruct[] getFacts() {
        return facts;
    }

    public float getReachBlocks() {
        return reachBlocks;
    }

    public boolean isApproaching() {
        return approaching;
    }

    public float getPatienceSeconds() {
        return patienceSeconds;
    }

    public short getOpeningReplyID() {
        return openingReplyID;
    }

    public EncounterEffectStruct[] getOpeningEffects() {
        return openingEffects;
    }

    public EncounterAnswerStruct[] getAnswers() {
        return answers;
    }

    public EncounterEffectStruct[] getIgnoredEffects() {
        return ignoredEffects;
    }
}
