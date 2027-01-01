package application.bootstrap.encounterpipeline.factmanager;

import application.bootstrap.calendarpipeline.clockmanager.ClockManager;
import application.bootstrap.dialoguepipeline.dialogue.DialogueMatter;
import application.bootstrap.encounterpipeline.EncounterSetting;
import application.bootstrap.encounterpipeline.encounter.EncounterTurnStruct;
import application.bootstrap.entitypipeline.entity.EntityInstance;
import application.bootstrap.entitypipeline.npcmanager.NpcManager;
import application.bootstrap.worldpipeline.WorldSetting;
import application.bootstrap.worldpipeline.settlementmanager.SettlementManager;
import application.bootstrap.worldpipeline.util.WorldPositionUtility;
import engine.util.arpg.ArpgUtility;

class MomentFactBranch extends FactBranch {

    /*
     * Facts of the moment and the place: the hour, whether they stand in a settlement, how many others are near, and
     * every matter a talk knows to stand between the two, from the weather to a debt.
     */

    // Internal
    private ClockManager clockManager;
    private NpcManager npcManager;
    private SettlementManager settlementManager;

    // Internal \\

    @Override
    protected void get() {

        // Internal
        this.clockManager = get(ClockManager.class);
        this.npcManager = get(NpcManager.class);
        this.settlementManager = get(SettlementManager.class);

        super.get();
    }

    // Declare \\

    @Override
    protected void declare() {

        declare(EncounterSetting.FACT_HOUR, this::readHour);
        declare(EncounterSetting.FACT_MATTER, this::readMatter, matterName -> ArpgUtility.toEnum(matterName,
                DialogueMatter.class).ordinal());
        declare(EncounterSetting.FACT_IN_SETTLEMENT, this::readInSettlement);
        declare(EncounterSetting.FACT_OTHERS_NEAR, this::readOthersNear);
    }

    // Read \\

    private float readHour(EncounterTurnStruct encounterTurnStruct, int reference) {
        return (float) (clockManager.computeLocalTimeOfDay(
                encounterTurnStruct.getBeing().getWorldHandle(),
                encounterTurnStruct.getBeing().getWorldPositionStruct().getChunkCoordinate())
                * EncounterSetting.FACT_DAY_HOURS);
    }

    private float readMatter(EncounterTurnStruct encounterTurnStruct, int reference) {
        return toFact((encounterTurnStruct.getExchange().getMatters().getMask() & 1L << reference) != 0L);
    }

    private float readInSettlement(EncounterTurnStruct encounterTurnStruct, int reference) {

        EntityInstance entityInstance = encounterTurnStruct.getBeing();

        return toFact(settlementManager.findSettlement(
                entityInstance.getWorldHandle(),
                WorldPositionUtility.resolveWorldX(entityInstance.getWorldPositionStruct()),
                entityInstance.getWorldPositionStruct().getPosition().y,
                WorldPositionUtility.resolveWorldZ(entityInstance.getWorldPositionStruct()))
                != WorldSetting.SETTLEMENT_CELL_NONE);
    }

    private float readOthersNear(EncounterTurnStruct encounterTurnStruct, int reference) {
        return npcManager.countNear(encounterTurnStruct.getBeing(), EncounterSetting.FACT_NEAR_BLOCKS);
    }
}
