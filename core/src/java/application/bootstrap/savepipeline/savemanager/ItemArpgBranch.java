package application.bootstrap.savepipeline.savemanager;

import application.bootstrap.itempipeline.container.ContainerInstance;
import application.bootstrap.itempipeline.container.ContainerSlotStruct;
import application.bootstrap.itempipeline.item.ItemInstance;
import application.bootstrap.itempipeline.itemdefinitionmanager.ItemDefinitionManager;
import application.bootstrap.itempipeline.itemmanager.ItemManager;
import engine.root.BranchPackage;
import engine.util.arpg.ArpgArrayStruct;
import engine.util.arpg.ArpgObjectStruct;
import engine.util.arpg.ArpgUtility;

class ItemArpgBranch extends BranchPackage {

    /*
     * The one way a real item is kept in a save and made again from it, for
     * SaveManager's branches: a character's equipment and the items the
     * world's saves keep alike. An item is kept by name, with how many its
     * stack holds and, for a container, everything packed inside it and
     * where it lies, so nothing is kept by ID.
     */

    // Internal
    private ItemDefinitionManager itemDefinitionManager;
    private ItemManager itemManager;

    // Base \\

    @Override
    protected void get() {
        this.itemDefinitionManager = get(ItemDefinitionManager.class);
        this.itemManager = get(ItemManager.class);
    }

    // Build \\

    // A real item as a save keeps it: its name, how many a stack holds and, for a container, everything packed inside
    // it with where it lies
    ArpgObjectStruct buildItem(ItemInstance itemInstance) {

        ArpgObjectStruct itemArpg = new ArpgObjectStruct();
        itemArpg.addProperty("item", itemInstance.getItemDefinitionHandle().getItemName());

        if (itemInstance.getStackCount() > 1)
            itemArpg.addProperty("count", itemInstance.getStackCount());

        if (itemInstance.hasContainer())
            itemArpg.add("contents", buildContents(itemInstance.getContainerInstance()));

        return itemArpg;
    }

    private ArpgArrayStruct buildContents(ContainerInstance containerInstance) {

        ArpgArrayStruct contentsArpg = new ArpgArrayStruct();

        for (int i = 0; i < containerInstance.getSlots().size(); i++) {

            ContainerSlotStruct slot = containerInstance.getSlots().get(i);
            ArpgObjectStruct slotArpg = buildItem(slot.getItemInstance());
            slotArpg.addProperty("x", slot.getX());
            slotArpg.addProperty("y", slot.getY());
            slotArpg.addProperty("z", slot.getZ());
            slotArpg.addProperty("rotation", slot.getRotation());
            contentsArpg.add(slotArpg);
        }

        return contentsArpg;
    }

    // Restore \\

    // A real item made again as a save kept it, none when it no longer exists; anything packed inside that no longer
    // fits where it lay is packed where it fits, or left out
    ItemInstance restoreItem(ArpgObjectStruct itemArpg) {

        if (!ArpgUtility.hasString(itemArpg, "item"))
            return null;

        String itemName = itemArpg.get("item").getAsString();

        if (!itemDefinitionManager.hasItem(itemName)) {
            errorLog("Saved item '" + itemName + "' no longer exists and was left out.");
            return null;
        }

        ItemInstance itemInstance = itemManager.createItem(itemName);

        if (ArpgUtility.hasNumber(itemArpg, "count"))
            itemInstance.setStackCount(Math.clamp(
                    itemArpg.get("count").getAsInt(), 1, itemInstance.getItemDefinitionHandle().getStackSize()));

        if (itemInstance.hasContainer() && ArpgUtility.hasArray(itemArpg, "contents"))
            restoreContents(itemArpg.getAsArray("contents"), itemInstance.getContainerInstance());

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
                        slotArpg.get("x").getAsInt(),
                        slotArpg.get("y").getAsInt(),
                        slotArpg.get("z").getAsInt(),
                        slotArpg.get("rotation").getAsInt());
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
        return ArpgUtility.hasNumber(slotArpg, "x")
                && ArpgUtility.hasNumber(slotArpg, "y")
                && ArpgUtility.hasNumber(slotArpg, "z")
                && ArpgUtility.hasNumber(slotArpg, "rotation")
                && containerInstance.accepts(itemInstance)
                && containerInstance.fits(
                        itemInstance,
                        slotArpg.get("x").getAsInt(),
                        slotArpg.get("y").getAsInt(),
                        slotArpg.get("z").getAsInt(),
                        slotArpg.get("rotation").getAsInt());
    }
}
