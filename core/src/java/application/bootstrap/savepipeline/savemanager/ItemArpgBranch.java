package application.bootstrap.savepipeline.savemanager;

import java.util.Arrays;

import application.bootstrap.itempipeline.ItemSetting;
import application.bootstrap.itempipeline.container.ContainerInstance;
import application.bootstrap.itempipeline.container.ContainerSlotStruct;
import application.bootstrap.itempipeline.item.ItemInstance;
import application.bootstrap.itempipeline.itemdefinition.ItemDefinitionHandle;
import application.bootstrap.itempipeline.itemdefinitionmanager.ItemDefinitionManager;
import application.bootstrap.itempipeline.itemmanager.ItemManager;
import application.bootstrap.itempipeline.itempattern.ItemPatternHandle;
import application.bootstrap.progressionpipeline.ProgressionSetting;
import application.bootstrap.progressionpipeline.statmanager.StatManager;
import application.bootstrap.progressionpipeline.tiermanager.TierManager;
import application.bootstrap.savepipeline.SaveSetting;
import engine.root.BranchPackage;
import engine.root.EngineSetting;
import engine.util.arpg.ArpgArrayStruct;
import engine.util.arpg.ArpgObjectStruct;
import engine.util.arpg.ArpgUtility;

class ItemArpgBranch extends BranchPackage {

    /*
     * The one way a real item is kept in a save and made again from it, for SaveManager's branches: a character's
     * equipment and the items the world's saves keep alike. An item is kept by name, with how many its stack holds,
     * whose it still is while it is not paid for, the level, tier, condition and bonuses of a piece of gear, the parts
     * and finishes of its look by theirs, one since taken out of its pattern falling back to the first, and, for a
     * container, everything packed inside it and where it lies, so nothing is kept by ID. Whatever is as it is on a new
     * item is left out, and a tier or stat the game no longer has is dropped.
     */

    // Internal
    private ItemDefinitionManager itemDefinitionManager;
    private ItemManager itemManager;
    private TierManager tierManager;
    private StatManager statManager;

    // Internal \\

    @Override
    protected void get() {

        this.itemDefinitionManager = get(ItemDefinitionManager.class);
        this.itemManager = get(ItemManager.class);
        this.tierManager = get(TierManager.class);
        this.statManager = get(StatManager.class);
    }

    // Build \\

    ArpgObjectStruct buildItem(ItemInstance itemInstance) {

        ArpgObjectStruct itemArpg = new ArpgObjectStruct();

        itemArpg.addProperty(SaveSetting.ITEM_ARPG_KEY_ITEM, itemInstance.getItemDefinitionHandle().getItemName());

        if (itemInstance.getStackCount() > 1)
            itemArpg.addProperty(SaveSetting.ITEM_ARPG_KEY_COUNT, itemInstance.getStackCount());

        if (itemInstance.isOwned())
            itemArpg.addProperty(SaveSetting.ITEM_ARPG_KEY_OWNER, itemInstance.getOwnerIdentity());

        if (itemInstance.isStolen())
            itemArpg.addProperty(SaveSetting.ITEM_ARPG_KEY_STOLEN, true);

        if (itemInstance.getItemDefinitionHandle().isGear())
            writeGear(itemArpg, itemInstance);

        if (itemInstance.getLook() != ItemSetting.ITEM_LOOK_DEFAULT)
            itemArpg.add(SaveSetting.ITEM_ARPG_KEY_LOOK, buildLook(
                    itemInstance.getItemDefinitionHandle().getItemPatternHandle(), itemInstance.getLook()));

        if (itemInstance.hasContainer())
            itemArpg.add(SaveSetting.ITEM_ARPG_KEY_CONTENTS, buildContents(itemInstance.getContainerInstance()));

        return itemArpg;
    }

    private void writeGear(ArpgObjectStruct itemArpg, ItemInstance itemInstance) {

        if (itemInstance.getLevel() != ProgressionSetting.LEVEL_START)
            itemArpg.addProperty(SaveSetting.ITEM_ARPG_KEY_LEVEL, itemInstance.getLevel());

        if (itemInstance.getTierID() != ProgressionSetting.TIER_NONE)
            itemArpg.addProperty(SaveSetting.ITEM_ARPG_KEY_TIER,
                    tierManager.getTierHandleFromTierID(itemInstance.getTierID()).getTierName());

        if (itemInstance.getCondition() != ProgressionSetting.CONDITION_NEW)
            itemArpg.addProperty(SaveSetting.ITEM_ARPG_KEY_CONDITION, itemInstance.getCondition());

        if (itemInstance.getBonusCount() > 0)
            itemArpg.add(SaveSetting.ITEM_ARPG_KEY_BONUSES, buildBonuses(itemInstance));
    }

    private ArpgObjectStruct buildBonuses(ItemInstance itemInstance) {

        ArpgObjectStruct bonusesArpg = new ArpgObjectStruct();

        for (int i = 0; i < itemInstance.getBonusCount(); i++)
            bonusesArpg.addProperty(
                    statManager.getStatHandleFromStatID(itemInstance.getBonusStatID(i)).getStatName(),
                    itemInstance.getBonusValue(i));

        return bonusesArpg;
    }

    private ArpgObjectStruct buildLook(ItemPatternHandle itemPatternHandle, long look) {

        ArpgObjectStruct lookArpg = new ArpgObjectStruct();

        for (int choice = 0; choice < itemPatternHandle.getChoiceCount(); choice++)
            lookArpg.addProperty(itemPatternHandle.getChoice(choice).getChoiceName(),
                    itemPatternHandle.getOption(look, choice).getResourceName());

        return lookArpg;
    }

    private ArpgArrayStruct buildContents(ContainerInstance containerInstance) {

        ArpgArrayStruct contentsArpg = new ArpgArrayStruct();

        for (int i = 0; i < containerInstance.getSlots().size(); i++) {

            ContainerSlotStruct containerSlotStruct = containerInstance.getSlots().get(i);
            ArpgObjectStruct slotArpg = buildItem(containerSlotStruct.getItemInstance());

            slotArpg.addProperty(SaveSetting.ITEM_ARPG_KEY_X, containerSlotStruct.getX());
            slotArpg.addProperty(SaveSetting.ITEM_ARPG_KEY_Y, containerSlotStruct.getY());
            slotArpg.addProperty(SaveSetting.ITEM_ARPG_KEY_Z, containerSlotStruct.getZ());
            slotArpg.addProperty(SaveSetting.ITEM_ARPG_KEY_ROTATION, containerSlotStruct.getRotation());
            contentsArpg.add(slotArpg);
        }

        return contentsArpg;
    }

    // Restore \\

    ItemInstance restoreItem(ArpgObjectStruct itemArpg) {

        if (!ArpgUtility.hasString(itemArpg, SaveSetting.ITEM_ARPG_KEY_ITEM))
            return null;

        String itemName = itemArpg.get(SaveSetting.ITEM_ARPG_KEY_ITEM).getAsString();

        if (!itemDefinitionManager.hasItem(itemName)) {
            errorLog("Saved item '" + itemName + "' no longer exists and was left out.");
            return null;
        }

        ItemInstance itemInstance = itemManager.createItem(itemName);

        if (ArpgUtility.hasNumber(itemArpg, SaveSetting.ITEM_ARPG_KEY_COUNT))
            itemInstance.setStackCount(Math.clamp(
                    itemArpg.get(SaveSetting.ITEM_ARPG_KEY_COUNT).getAsInt(), 1,
                    itemInstance.getItemDefinitionHandle().getStackSize()));

        if (ArpgUtility.hasNumber(itemArpg, SaveSetting.ITEM_ARPG_KEY_OWNER))
            itemInstance.setOwnerIdentity(itemArpg.get(SaveSetting.ITEM_ARPG_KEY_OWNER).getAsLong());

        itemInstance.setStolen(ArpgUtility.getBoolean(itemArpg, SaveSetting.ITEM_ARPG_KEY_STOLEN, false));

        itemInstance.setLook(restoreLook(itemArpg, itemInstance.getItemDefinitionHandle()));

        if (itemInstance.getItemDefinitionHandle().isGear())
            restoreGear(itemArpg, itemInstance);

        if (itemInstance.hasContainer() && ArpgUtility.hasArray(itemArpg, SaveSetting.ITEM_ARPG_KEY_CONTENTS))
            restoreContents(itemArpg.getAsArray(SaveSetting.ITEM_ARPG_KEY_CONTENTS),
                    itemInstance.getContainerInstance());

        return itemInstance;
    }

    private void restoreGear(ArpgObjectStruct itemArpg, ItemInstance itemInstance) {

        ArpgObjectStruct bonusesArpg = ArpgUtility.hasObject(itemArpg, SaveSetting.ITEM_ARPG_KEY_BONUSES)
                ? itemArpg.getAsObject(SaveSetting.ITEM_ARPG_KEY_BONUSES)
                : new ArpgObjectStruct();
        short[] bonusStatIDs = new short[bonusesArpg.size()];
        float[] bonusValues = new float[bonusesArpg.size()];
        int count = 0;

        for (String statName : bonusesArpg.keySet()) {

            if (!statManager.hasStat(statName) || !ArpgUtility.hasNumber(bonusesArpg, statName))
                continue;

            bonusStatIDs[count] = statManager.getStatIDFromStatName(statName);
            bonusValues[count] = bonusesArpg.get(statName).getAsFloat();
            count++;
        }

        itemInstance.forge(
                Math.max(ProgressionSetting.LEVEL_START, ArpgUtility.getInt(
                        itemArpg, SaveSetting.ITEM_ARPG_KEY_LEVEL, ProgressionSetting.LEVEL_START)),
                resolveTier(itemArpg),
                itemInstance.getLook(),
                count == 0 ? ProgressionSetting.GEAR_BONUS_IDS_NONE : Arrays.copyOf(bonusStatIDs, count),
                count == 0 ? ProgressionSetting.GEAR_BONUS_VALUES_NONE : Arrays.copyOf(bonusValues, count));
        itemInstance.setCondition(ArpgUtility.getFloat(
                itemArpg, SaveSetting.ITEM_ARPG_KEY_CONDITION, ProgressionSetting.CONDITION_NEW));
    }

    private short resolveTier(ArpgObjectStruct itemArpg) {

        if (!ArpgUtility.hasString(itemArpg, SaveSetting.ITEM_ARPG_KEY_TIER))
            return ProgressionSetting.TIER_NONE;

        String tierName = itemArpg.get(SaveSetting.ITEM_ARPG_KEY_TIER).getAsString();

        return tierManager.hasTier(tierName)
                ? tierManager.getTierIDFromTierName(tierName)
                : ProgressionSetting.TIER_NONE;
    }

    long restoreLook(ArpgObjectStruct itemArpg, ItemDefinitionHandle itemDefinitionHandle) {

        long look = ItemSetting.ITEM_LOOK_DEFAULT;

        if (!itemDefinitionHandle.hasItemPattern()
                || !ArpgUtility.hasObject(itemArpg, SaveSetting.ITEM_ARPG_KEY_LOOK))
            return look;

        ItemPatternHandle itemPatternHandle = itemDefinitionHandle.getItemPatternHandle();
        ArpgObjectStruct lookArpg = itemArpg.getAsObject(SaveSetting.ITEM_ARPG_KEY_LOOK);

        for (int choice = 0; choice < itemPatternHandle.getChoiceCount(); choice++) {

            String choiceName = itemPatternHandle.getChoice(choice).getChoiceName();

            if (!ArpgUtility.hasString(lookArpg, choiceName))
                continue;

            int option = itemPatternHandle.getChoice(choice).findOption(lookArpg.get(choiceName).getAsString());

            if (option != EngineSetting.INDEX_NOT_FOUND)
                look = itemPatternHandle.withOption(look, choice, option);
        }

        return look;
    }

    private void restoreContents(ArpgArrayStruct contentsArpg, ContainerInstance containerInstance) {
        for (int i = 0; i < contentsArpg.size(); i++) {

            if (!contentsArpg.get(i).isObject())
                continue;

            ArpgObjectStruct slotArpg = contentsArpg.get(i).getAsObject();
            ItemInstance itemInstance = restoreItem(slotArpg);

            if (itemInstance == null)
                continue;

            if (isPlacementValid(slotArpg, itemInstance, containerInstance)) {
                containerInstance.place(
                        itemInstance,
                        slotArpg.get(SaveSetting.ITEM_ARPG_KEY_X).getAsInt(),
                        slotArpg.get(SaveSetting.ITEM_ARPG_KEY_Y).getAsInt(),
                        slotArpg.get(SaveSetting.ITEM_ARPG_KEY_Z).getAsInt(),
                        slotArpg.get(SaveSetting.ITEM_ARPG_KEY_ROTATION).getAsInt());
                continue;
            }

            if (containerInstance.autoPlace(itemInstance) == null)
                errorLog("Saved item '" + itemInstance.getItemDefinitionHandle().getItemName()
                        + "' no longer fits its container and was left out.");
        }
    }

    private boolean isPlacementValid(
            ArpgObjectStruct slotArpg,
            ItemInstance itemInstance,
            ContainerInstance containerInstance) {
        return ArpgUtility.hasNumber(slotArpg, SaveSetting.ITEM_ARPG_KEY_X)
                && ArpgUtility.hasNumber(slotArpg, SaveSetting.ITEM_ARPG_KEY_Y)
                && ArpgUtility.hasNumber(slotArpg, SaveSetting.ITEM_ARPG_KEY_Z)
                && ArpgUtility.hasNumber(slotArpg, SaveSetting.ITEM_ARPG_KEY_ROTATION)
                && containerInstance.accepts(itemInstance)
                && containerInstance.fits(
                        itemInstance,
                        slotArpg.get(SaveSetting.ITEM_ARPG_KEY_X).getAsInt(),
                        slotArpg.get(SaveSetting.ITEM_ARPG_KEY_Y).getAsInt(),
                        slotArpg.get(SaveSetting.ITEM_ARPG_KEY_Z).getAsInt(),
                        slotArpg.get(SaveSetting.ITEM_ARPG_KEY_ROTATION).getAsInt());
    }
}
