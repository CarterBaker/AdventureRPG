package application.bootstrap.entitypipeline.remainsmanager;

import application.bootstrap.combatpipeline.projectilemanager.ProjectileManager;
import application.bootstrap.entitypipeline.EntitySetting;
import application.bootstrap.entitypipeline.inventory.EquipmentBoxStruct;
import application.bootstrap.entitypipeline.inventory.InventoryHandle;
import application.bootstrap.entitypipeline.race.BodyPartStruct;
import application.bootstrap.entitypipeline.remains.RemainsInstance;
import application.bootstrap.itempipeline.container.ContainerInstance;
import application.bootstrap.itempipeline.container.ContainerSlotStruct;
import application.bootstrap.itempipeline.item.ItemInstance;
import engine.root.BranchPackage;
import it.unimi.dsi.fastutil.objects.ObjectArrayList;

class RemainsContentBranch extends BranchPackage {

    /*
     * What is on the dead. fill() puts everything a body wears and carries in its vessel, still worn while it lies
     * there, whatever it held in its hands and whatever the vessel has no room for falling loose beside it. refresh()
     * undresses it of each thing taken out of the vessel. divide() gives a piece that has come off what was worn on it,
     * and leaves both sides the torn rest of anything that lay across the cut, which is only ever seen, never taken.
     */

    // Internal
    private ProjectileManager projectileManager;
    private RemainsBodyBranch remainsBodyBranch;

    // Scratch
    private ObjectArrayList<ItemInstance> looseItems;

    // Internal \\

    @Override
    protected void create() {

        // Scratch
        this.looseItems = new ObjectArrayList<>(EntitySetting.REMAINS_LOOSE_CAPACITY);
    }

    @Override
    protected void get() {

        // Internal
        this.projectileManager = get(ProjectileManager.class);
        this.remainsBodyBranch = get(RemainsBodyBranch.class);
    }

    // Fill \\

    void fill(RemainsInstance remainsInstance, ObjectArrayList<ItemInstance> loot) {

        InventoryHandle inventoryHandle = remainsInstance.getFigure().getInventoryHandle();
        ContainerInstance containerInstance = remainsInstance.getVessel().getContainerInstance();

        for (EquipmentBoxStruct equipmentBoxStruct : inventoryHandle.getEquipmentBoxes()) {

            if (!inventoryHandle.hasItem(equipmentBoxStruct))
                continue;

            if (equipmentBoxStruct.isHand()
                    || containerInstance.autoPlace(inventoryHandle.getItem(equipmentBoxStruct)) == null)
                looseItems.add(inventoryHandle.unequip(equipmentBoxStruct));
        }

        for (int i = 0; i < loot.size(); i++)
            if (containerInstance.autoPlace(loot.get(i)) == null)
                looseItems.add(loot.get(i));

        dropLoose(remainsInstance);
        dress(remainsInstance);
    }

    private void dropLoose(RemainsInstance remainsInstance) {

        for (int i = 0; i < looseItems.size(); i++)
            projectileManager.dropAround(remainsInstance.getFigure(), looseItems.get(i), i, looseItems.size());

        looseItems.clear();
    }

    private void dress(RemainsInstance remainsInstance) {

        if (remainsInstance.getFigure().hasAppearance())
            remainsInstance.getFigure().getAppearanceHandle().wear(
                    remainsInstance.getFigure().getInventoryHandle());

        remainsInstance.markContentShown();
        remainsBodyBranch.pose(remainsInstance);
    }

    // Refresh \\

    void refresh(RemainsInstance remainsInstance) {

        InventoryHandle inventoryHandle = remainsInstance.getFigure().getInventoryHandle();
        ContainerInstance containerInstance = remainsInstance.getVessel().getContainerInstance();

        for (EquipmentBoxStruct equipmentBoxStruct : inventoryHandle.getEquipmentBoxes())
            if (inventoryHandle.hasItem(equipmentBoxStruct)
                    && isWornOn(remainsInstance, equipmentBoxStruct)
                    && containerInstance.findSlot(inventoryHandle.getItem(equipmentBoxStruct)) == null)
                inventoryHandle.unequip(equipmentBoxStruct);

        dress(remainsInstance);
    }

    private static boolean isWornOn(RemainsInstance remainsInstance, EquipmentBoxStruct equipmentBoxStruct) {

        BodyPartStruct[] bodyParts = remainsInstance.getBodyParts();

        for (int i = 0; i < bodyParts.length; i++)
            if (remainsInstance.hasPart(i))
                for (int boxIndex : bodyParts[i].getEquipmentBoxIndexes())
                    if (boxIndex == equipmentBoxStruct.getBoxIndex())
                        return true;

        return false;
    }

    // Divide \\

    void divide(RemainsInstance remainsInstance, RemainsInstance pieceRemainsInstance) {

        InventoryHandle inventoryHandle = remainsInstance.getFigure().getInventoryHandle();
        InventoryHandle pieceInventoryHandle = pieceRemainsInstance.getFigure().getInventoryHandle();

        for (EquipmentBoxStruct equipmentBoxStruct : inventoryHandle.getEquipmentBoxes()) {

            if (!inventoryHandle.hasItem(equipmentBoxStruct))
                continue;

            ItemInstance itemInstance = inventoryHandle.getItem(equipmentBoxStruct);

            pieceInventoryHandle.restore(equipmentBoxStruct, itemInstance);

            if (isWornOn(pieceRemainsInstance, equipmentBoxStruct))
                carryOver(remainsInstance, pieceRemainsInstance, itemInstance);
        }

        dropLoose(pieceRemainsInstance);
        refresh(pieceRemainsInstance);
        refresh(remainsInstance);
    }

    private void carryOver(
            RemainsInstance remainsInstance,
            RemainsInstance pieceRemainsInstance,
            ItemInstance itemInstance) {

        ContainerInstance containerInstance = remainsInstance.getVessel().getContainerInstance();
        ContainerSlotStruct containerSlotStruct = containerInstance.findSlot(itemInstance);

        if (containerSlotStruct == null)
            return;

        containerInstance.remove(containerSlotStruct);

        if (pieceRemainsInstance.getVessel().getContainerInstance().autoPlace(itemInstance) == null)
            looseItems.add(itemInstance);
    }
}
