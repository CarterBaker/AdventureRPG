package application.bootstrap.encounterpipeline.effectmanager;

import application.bootstrap.encounterpipeline.EncounterSetting;
import application.bootstrap.encounterpipeline.encounter.EncounterTurnStruct;
import application.bootstrap.entitypipeline.entity.EntityInstance;
import application.bootstrap.itempipeline.item.ItemInstance;
import application.bootstrap.itempipeline.itemdefinition.ItemDefinitionHandle;
import application.bootstrap.itempipeline.itemdefinitionmanager.ItemDefinitionManager;
import application.bootstrap.itempipeline.itemmanager.ItemManager;
import application.bootstrap.shoppipeline.shopmanager.ShopManager;
import it.unimi.dsi.fastutil.objects.ObjectArrayList;

class PurseEffectBranch extends EffectBranch {

    /*
     * Effects on what the player has about it: money given or taken, never more than it has, and things handed over,
     * set down beside it when it cannot hold them.
     */

    // Internal
    private ShopManager shopManager;
    private ItemDefinitionManager itemDefinitionManager;
    private ItemManager itemManager;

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
        this.itemDefinitionManager = get(ItemDefinitionManager.class);
        this.itemManager = get(ItemManager.class);

        super.get();
    }

    // Declare \\

    @Override
    protected void declare() {

        declare(EncounterSetting.EFFECT_PAY_PLAYER, this::doPayPlayer);
        declare(EncounterSetting.EFFECT_TAKE_MONEY, this::doTakeMoney);
        declare(EncounterSetting.EFFECT_TAKE_MONEY_SHARE, this::doTakeMoneyShare);
        declare(EncounterSetting.EFFECT_GIVE_ITEM, this::doGiveItem, itemDefinitionManager::getItemIDFromItemName);
        declare(EncounterSetting.EFFECT_TAKE_ITEM, this::doTakeItem, itemDefinitionManager::getItemIDFromItemName);
        declare(EncounterSetting.EFFECT_SEIZE, this::doSeize);
    }

    // Act \\

    private void doPayPlayer(EncounterTurnStruct encounterTurnStruct, int reference, float amount) {
        shopManager.giveMoney(encounterTurnStruct.getPlayer(), Math.round(amount));
    }

    private void doTakeMoney(EncounterTurnStruct encounterTurnStruct, int reference, float amount) {
        shopManager.payMoney(
                encounterTurnStruct.getPlayer(),
                Math.min(Math.round(amount), shopManager.countMoney(encounterTurnStruct.getPlayer())));
    }

    private void doTakeMoneyShare(EncounterTurnStruct encounterTurnStruct, int reference, float amount) {
        shopManager.payMoney(
                encounterTurnStruct.getPlayer(),
                Math.round(amount * shopManager.countMoney(encounterTurnStruct.getPlayer())));
    }

    private void doGiveItem(EncounterTurnStruct encounterTurnStruct, int reference, float amount) {

        ItemDefinitionHandle itemDefinitionHandle = itemDefinitionManager.getItemHandleFromItemID(reference);

        for (int i = 0; i < amount; i++)
            shopManager.hand(encounterTurnStruct.getPlayer(), itemManager.createItem(itemDefinitionHandle));
    }

    private void doTakeItem(EncounterTurnStruct encounterTurnStruct, int reference, float amount) {
        for (int taken = 0; taken < amount; taken++)
            if (!takeOne(encounterTurnStruct.getPlayer(), reference))
                return;
    }

    private void doSeize(EncounterTurnStruct encounterTurnStruct, int reference, float amount) {

        shopManager.collectCarried(encounterTurnStruct.getPlayer(), carriedScratch);

        for (int i = 0; i < carriedScratch.size(); i++)
            if (carriedScratch.get(i).isStolen())
                shopManager.takeCarried(encounterTurnStruct.getPlayer(), carriedScratch.get(i));
    }

    private boolean takeOne(EntityInstance entityInstance, int itemID) {

        shopManager.collectCarried(entityInstance, carriedScratch);

        for (int i = 0; i < carriedScratch.size(); i++)
            if (carriedScratch.get(i).getItemDefinitionHandle().getItemID() == itemID) {
                shopManager.takeCarried(entityInstance, carriedScratch.get(i));
                return true;
            }

        return false;
    }
}
