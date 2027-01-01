package application.bootstrap.encounterpipeline.factmanager;

import application.bootstrap.encounterpipeline.EncounterSetting;
import application.bootstrap.encounterpipeline.encounter.EncounterTurnStruct;
import application.bootstrap.entitypipeline.entity.EntityInstance;
import application.bootstrap.entitypipeline.inventory.EquipmentBoxStruct;
import application.bootstrap.entitypipeline.inventory.InventoryHandle;
import application.bootstrap.itempipeline.itemdefinitionmanager.ItemDefinitionManager;
import application.bootstrap.progressionpipeline.deedmanager.DeedManager;
import application.bootstrap.progressionpipeline.professionmanager.ProfessionManager;
import application.bootstrap.progressionpipeline.progressionmanager.ProgressionManager;
import application.bootstrap.progressionpipeline.trademanager.TradeManager;

class PlayerFactBranch extends FactBranch {

    /*
     * Facts of the player an encounter is with: how strong, good and well it is, what it has made of itself, what it
     * has done and found, and what it wears and holds.
     */

    // Internal
    private ProgressionManager progressionManager;
    private ProfessionManager professionManager;
    private DeedManager deedManager;
    private TradeManager tradeManager;
    private ItemDefinitionManager itemDefinitionManager;

    // Internal \\

    @Override
    protected void get() {

        // Internal
        this.progressionManager = get(ProgressionManager.class);
        this.professionManager = get(ProfessionManager.class);
        this.deedManager = get(DeedManager.class);
        this.tradeManager = get(TradeManager.class);
        this.itemDefinitionManager = get(ItemDefinitionManager.class);

        super.get();
    }

    // Declare \\

    @Override
    protected void declare() {

        declare(EncounterSetting.FACT_PLAYER_LEVEL, this::readPlayerLevel);
        declare(EncounterSetting.FACT_LEVEL_LEAD, this::readLevelLead);
        declare(EncounterSetting.FACT_PLAYER_HEALTH, this::readPlayerHealth);
        declare(EncounterSetting.FACT_PLAYER_MORALITY, this::readPlayerMorality);
        declare(EncounterSetting.FACT_PLAYER_PROFESSION, this::readPlayerProfession,
                professionManager::getProfessionIDFromProfessionName);
        declare(EncounterSetting.FACT_PLAYER_WAS, this::readPlayerWas,
                professionManager::getProfessionIDFromProfessionName);
        declare(EncounterSetting.FACT_TRADE_SKILL, this::readTradeSkill, tradeManager::getTradeIDFromTradeName);
        declare(EncounterSetting.FACT_DEEDS, this::readDeeds, deedManager::getDeedIDFromDeedName);
        declare(EncounterSetting.FACT_WEARS, this::readWears, itemDefinitionManager::getItemIDFromItemName);
        declare(EncounterSetting.FACT_HOLDS, this::readHolds, itemDefinitionManager::getItemIDFromItemName);
        declare(EncounterSetting.FACT_WORN_WORTH, this::readWornWorth);
    }

    // Read \\

    private float readPlayerLevel(EncounterTurnStruct encounterTurnStruct, int reference) {
        return encounterTurnStruct.getPlayer().getLevel();
    }

    private float readLevelLead(EncounterTurnStruct encounterTurnStruct, int reference) {
        return encounterTurnStruct.getPlayer().getLevel() - encounterTurnStruct.getBeing().getLevel();
    }

    private float readPlayerHealth(EncounterTurnStruct encounterTurnStruct, int reference) {
        return encounterTurnStruct.getPlayer().getStatisticsHandle().getHealth();
    }

    private float readPlayerMorality(EncounterTurnStruct encounterTurnStruct, int reference) {
        return progressionManager.getMoralityShade(encounterTurnStruct.getPlayer());
    }

    private float readPlayerProfession(EncounterTurnStruct encounterTurnStruct, int reference) {
        return toFact(encounterTurnStruct.getPlayer().getCareerHandle().getActiveProfessionID() == reference);
    }

    private float readPlayerWas(EncounterTurnStruct encounterTurnStruct, int reference) {
        return toFact(encounterTurnStruct.getPlayer().getCareerHandle().isUnlocked((short) reference));
    }

    private float readTradeSkill(EncounterTurnStruct encounterTurnStruct, int reference) {
        return encounterTurnStruct.getPlayer().getProficiencyHandle().getTrade((short) reference).getValue()
                / tradeManager.getTradeHandleFromTradeID((short) reference).getMax();
    }

    private float readDeeds(EncounterTurnStruct encounterTurnStruct, int reference) {
        return encounterTurnStruct.getPlayer().getConductHandle().getDeedCount((short) reference);
    }

    private float readWears(EncounterTurnStruct encounterTurnStruct, int reference) {
        return toFact(wears(encounterTurnStruct.getPlayer(), reference));
    }

    private float readHolds(EncounterTurnStruct encounterTurnStruct, int reference) {

        InventoryHandle inventoryHandle = encounterTurnStruct.getPlayer().getInventoryHandle();

        return toFact(inventoryHandle.hasMainHand()
                && inventoryHandle.getMainHand().getItemDefinitionHandle().getItemID() == reference);
    }

    private float readWornWorth(EncounterTurnStruct encounterTurnStruct, int reference) {

        InventoryHandle inventoryHandle = encounterTurnStruct.getPlayer().getInventoryHandle();
        float worth = 0f;

        for (EquipmentBoxStruct equipmentBoxStruct : inventoryHandle.getEquipmentBoxes())
            if (!equipmentBoxStruct.isHand() && inventoryHandle.hasItem(equipmentBoxStruct))
                worth += inventoryHandle.getItem(equipmentBoxStruct).getItemDefinitionHandle().getValue();

        return worth;
    }

    private static boolean wears(EntityInstance entityInstance, int itemID) {

        InventoryHandle inventoryHandle = entityInstance.getInventoryHandle();

        for (EquipmentBoxStruct equipmentBoxStruct : inventoryHandle.getEquipmentBoxes())
            if (!equipmentBoxStruct.isHand() && inventoryHandle.hasItem(equipmentBoxStruct)
                    && inventoryHandle.getItem(equipmentBoxStruct).getItemDefinitionHandle().getItemID() == itemID)
                return true;

        return false;
    }
}
