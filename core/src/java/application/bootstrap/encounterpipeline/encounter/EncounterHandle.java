package application.bootstrap.encounterpipeline.encounter;

import application.bootstrap.progressionpipeline.util.ValueMapStruct;
import engine.root.EngineSetting;
import engine.root.HandlePackage;

public class EncounterHandle extends HandlePackage {

    /*
     * Persistent reference to a loaded encounter. Registered and owned by EncounterManager. Delegates all accessors
     * through EncounterData.
     */

    // Internal
    private EncounterData encounterData;

    // Constructor \\

    public void constructor(EncounterData encounterData) {

        // Internal
        this.encounterData = encounterData;
    }

    // Accessible \\

    public boolean isOpening() {
        return encounterData.getOpeningReplyID() != EngineSetting.REGISTRY_RESERVED_ID;
    }

    public String getEncounterName() {
        return encounterData.getEncounterName();
    }

    public short getEncounterID() {
        return encounterData.getEncounterID();
    }

    public long getSeed() {
        return encounterData.getSeed();
    }

    public EncounterBegin getBegin() {
        return encounterData.getBegin();
    }

    public EncounterWhoStruct getWho() {
        return encounterData.getWho();
    }

    public float getChance() {
        return encounterData.getChance();
    }

    public float getDays() {
        return encounterData.getDays();
    }

    public float getRestDays() {
        return encounterData.getRestDays();
    }

    public float getRememberedDays() {
        return encounterData.getRememberedDays();
    }

    public float getRank() {
        return encounterData.getRank();
    }

    public boolean isUrgent() {
        return encounterData.isUrgent();
    }

    public ValueMapStruct getLeans() {
        return encounterData.getLeans();
    }

    public EncounterFactStruct[] getFacts() {
        return encounterData.getFacts();
    }

    public float getReachBlocks() {
        return encounterData.getReachBlocks();
    }

    public boolean isApproaching() {
        return encounterData.isApproaching();
    }

    public float getPatienceSeconds() {
        return encounterData.getPatienceSeconds();
    }

    public short getOpeningReplyID() {
        return encounterData.getOpeningReplyID();
    }

    public EncounterEffectStruct[] getOpeningEffects() {
        return encounterData.getOpeningEffects();
    }

    public EncounterAnswerStruct[] getAnswers() {
        return encounterData.getAnswers();
    }

    public EncounterEffectStruct[] getIgnoredEffects() {
        return encounterData.getIgnoredEffects();
    }
}
