package application.bootstrap.encounterpipeline.factmanager;

import application.bootstrap.encounterpipeline.EncounterSetting;
import application.bootstrap.encounterpipeline.encounter.EncounterTurnStruct;
import application.bootstrap.entitypipeline.npcmanager.NpcManager;
import application.bootstrap.lawpipeline.lawmanager.LawManager;

class LawFactBranch extends FactBranch {

    /*
     * Facts of what the being has heard the player did: whether it is charged with anything, how much it is fined,
     * whether it is banished, and whether it was wronged itself.
     */

    // Internal
    private LawManager lawManager;
    private NpcManager npcManager;

    // Internal \\

    @Override
    protected void get() {

        // Internal
        this.lawManager = get(LawManager.class);
        this.npcManager = get(NpcManager.class);

        super.get();
    }

    // Declare \\

    @Override
    protected void declare() {

        declare(EncounterSetting.FACT_CHARGED, this::readCharged);
        declare(EncounterSetting.FACT_FINE, this::readFine);
        declare(EncounterSetting.FACT_BANISHED, this::readBanished);
        declare(EncounterSetting.FACT_WRONGED, this::readWronged);
    }

    // Read \\

    private float readCharged(EncounterTurnStruct encounterTurnStruct, int reference) {
        return toFact(lawManager.isCharged(encounterTurnStruct.getPlayer(), encounterTurnStruct.getBeing()));
    }

    private float readFine(EncounterTurnStruct encounterTurnStruct, int reference) {
        return lawManager.isCharged(encounterTurnStruct.getPlayer(), encounterTurnStruct.getBeing())
                ? lawManager.getFine(encounterTurnStruct.getPlayer(), encounterTurnStruct.getBeing()) : 0f;
    }

    private float readBanished(EncounterTurnStruct encounterTurnStruct, int reference) {
        return toFact(lawManager.isBanished(encounterTurnStruct.getPlayer(), encounterTurnStruct.getBeing()));
    }

    private float readWronged(EncounterTurnStruct encounterTurnStruct, int reference) {
        return toFact(lawManager.isWrongedBy(
                encounterTurnStruct.getPlayer(), encounterTurnStruct.getBeing(),
                npcManager.getResidents().getHomeIdentity(encounterTurnStruct.getResident())));
    }
}
