package application.bootstrap.savepipeline.savemanager;

import application.bootstrap.itempipeline.container.ContainerInstance;
import application.bootstrap.itempipeline.container.ContainerSlotStruct;
import application.bootstrap.itempipeline.item.ItemInstance;
import application.bootstrap.itempipeline.itemdefinitionmanager.ItemDefinitionManager;
import application.bootstrap.itempipeline.itemmanager.ItemManager;
import application.bootstrap.savepipeline.SaveSetting;
import engine.root.BranchPackage;
import engine.util.arpg.ArpgArrayStruct;
import engine.util.arpg.ArpgObjectStruct;
import engine.util.arpg.ArpgUtility;

class ItemArpgBranch extends BranchPackage {

    /*
     * The one way a real item is kept in a save and made again from it, for SaveManager's branches: a character's
     * equipment and the items the world's saves keep alike. An item is kept by name, with how many its stack holds and,
     * for a container, everything packed inside it and where it lies, so nothing is kept by ID.
     */

    // Internal
    private ItemDefinitionManager itemDefinitionManager;
    private ItemManager itemManager;

    // Internal \\

    @Override
    protected void get() {

        this.itemDefinitionManager = get(ItemDefinitionManager.class);
        this.itemManager = get(ItemManager.class);
    }

    // Build \\

    ArpgObjectStruct buildItem(ItemInstance itemInstance) {

        ArpgObjectStruct itemArpg = new ArpgObjectStruct();

        itemArpg.addProperty(SaveSetting.ITEM_ARPG_KEY_ITEM, itemInstance.getItemDefinitionHandle().getItemName());

        if (itemInstance.getStackCount() > 1)
            itemArpg.addProperty(SaveSetting.ITEM_ARPG_KEY_COUNT, itemInstance.getStackCount());

        if (itemInstance.hasContainer())
            itemArpg.add(SaveSetting.ITEM_ARPG_KEY_CONTENTS, buildContents(itemInstance.getContainerInstance()));

        return itemArpg;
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

        if (itemInstance.hasContainer() && ArpgUtility.hasArray(itemArpg, SaveSetting.ITEM_ARPG_KEY_CONTENTS))
            restoreContents(itemArpg.getAsArray(SaveSetting.ITEM_ARPG_KEY_CONTENTS),
                    itemInstance.getContainerInstance());

        return itemInstance;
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
