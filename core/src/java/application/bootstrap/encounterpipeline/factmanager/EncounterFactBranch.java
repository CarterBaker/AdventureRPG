package application.bootstrap.encounterpipeline.factmanager;

import application.bootstrap.encounterpipeline.EncounterSetting;
import application.bootstrap.encounterpipeline.encounter.EncounterTurnStruct;
import application.bootstrap.encounterpipeline.encountermanager.EncounterManager;
import application.bootstrap.entitypipeline.npcmanager.NpcManager;

class EncounterFactBranch extends FactBranch {

    /*
     * Facts of what came up between the two before, as the world remembers it: how many days ago an encounter was,
     * never being less than none, whether the player gave it a certain answer, whether it gave that one to whoever the
     * being is married to, and how often it gave anybody that answer.
     */

    // Internal
    private EncounterManager encounterManager;
    private NpcManager npcManager;

    // Internal \\

    @Override
    protected void get() {

        // Internal
        this.encounterManager = get(EncounterManager.class);
        this.npcManager = get(NpcManager.class);

        super.get();
    }

    // Declare \\

    @Override
    protected void declare() {

        declare(EncounterSetting.FACT_DAYS_SINCE, this::readDaysSince,
                encounterManager::getEncounterIDFromEncounterName);
        declare(EncounterSetting.FACT_ANSWERED, this::readAnswered, encounterManager::getAnswerReference);
        declare(EncounterSetting.FACT_ANSWERED_MATE, this::readAnsweredMate, encounterManager::getAnswerReference);
        declare(EncounterSetting.FACT_ANSWERED_OTHERS, this::readAnsweredOthers, encounterManager::getAnswerReference);
    }

    // Read \\

    private float readDaysSince(EncounterTurnStruct encounterTurnStruct, int reference) {
        return (float) encounterManager.getDaysSince(
                encounterTurnStruct.getBeing(), encounterTurnStruct.getPlayerIdentity(), (short) reference);
    }

    private float readAnswered(EncounterTurnStruct encounterTurnStruct, int reference) {
        return toFact(encounterManager.isAnswered(
                encounterTurnStruct.getBeing().getWorldHandle(), encounterTurnStruct.getBeingIdentity(),
                encounterTurnStruct.getPlayerIdentity(), reference));
    }

    private float readAnsweredMate(EncounterTurnStruct encounterTurnStruct, int reference) {
        return toFact(encounterManager.isAnswered(
                encounterTurnStruct.getBeing().getWorldHandle(),
                npcManager.getResidents().getMateIdentity(encounterTurnStruct.getResident()),
                encounterTurnStruct.getPlayerIdentity(), reference));
    }

    private float readAnsweredOthers(EncounterTurnStruct encounterTurnStruct, int reference) {
        return encounterManager.countAnswered(
                encounterTurnStruct.getBeing().getWorldHandle(), encounterTurnStruct.getPlayerIdentity(), reference);
    }
}
