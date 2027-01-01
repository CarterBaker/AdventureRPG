package application.bootstrap.encounterpipeline.factmanager;

import application.bootstrap.encounterpipeline.EncounterSetting;
import application.bootstrap.encounterpipeline.encounter.EncounterTurnStruct;
import application.bootstrap.itempipeline.item.ItemInstance;
import application.bootstrap.itempipeline.itemdefinitionmanager.ItemDefinitionManager;
import application.bootstrap.lawpipeline.lawmanager.LawManager;
import application.bootstrap.shoppipeline.shopmanager.ShopManager;
import it.unimi.dsi.fastutil.objects.ObjectArrayList;

class PurseFactBranch extends FactBranch {

    /*
     * Facts of what the player has about it: its money, what it carries of one thing, and whether any of it was
     * stolen from the being or from anybody the being has heard of.
     */

    // Internal
    private ShopManager shopManager;
    private LawManager lawManager;
    private ItemDefinitionManager itemDefinitionManager;

    // Scratch
    private ObjectArrayList<ItemInstance> carriedScratch;

    // Internal \\

    @Override
    protected void create() {

        // Scratch
        this.carriedScratch = new ObjectArrayList<>();
    }

    @Override
    protected void get() {

        // Internal
        this.shopManager = get(ShopManager.class);
        this.lawManager = get(LawManager.class);
        this.itemDefinitionManager = get(ItemDefinitionManager.class);

        super.get();
    }

    // Declare \\

    @Override
    protected void declare() {

        declare(EncounterSetting.FACT_MONEY, this::readMoney);
        declare(EncounterSetting.FACT_CARRIES, this::readCarries, itemDefinitionManager::getItemIDFromItemName);
        declare(EncounterSetting.FACT_STOLEN_GOODS, this::readStolenGoods);
    }

    // Read \\

    private float readMoney(EncounterTurnStruct encounterTurnStruct, int reference) {
        return shopManager.countMoney(encounterTurnStruct.getPlayer());
    }

    private float readCarries(EncounterTurnStruct encounterTurnStruct, int reference) {

        int count = 0;

        shopManager.collectCarried(encounterTurnStruct.getPlayer(), carriedScratch);

        for (int i = 0; i < carriedScratch.size(); i++)
            if (carriedScratch.get(i).getItemDefinitionHandle().getItemID() == reference)
                count += carriedScratch.get(i).getStackCount();

        return count;
    }

    private float readStolenGoods(EncounterTurnStruct encounterTurnStruct, int reference) {

        int count = 0;

        shopManager.collectCarried(encounterTurnStruct.getPlayer(), carriedScratch);

        for (int i = 0; i < carriedScratch.size(); i++)
            if (lawManager.isMissed(carriedScratch.get(i), encounterTurnStruct.getBeing()))
                count++;

        return count;
    }
}
