package application.bootstrap.reputepipeline.reputemanager;

import application.bootstrap.entitypipeline.entity.EntityInstance;
import application.bootstrap.entitypipeline.inventory.EquipmentBoxStruct;
import application.bootstrap.entitypipeline.inventory.InventoryHandle;
import application.bootstrap.itempipeline.itemdefinition.ItemDefinitionHandle;
import application.bootstrap.reputepipeline.ReputeSetting;
import application.bootstrap.reputepipeline.guise.GuiseHandle;
import application.bootstrap.reputepipeline.guisemanager.GuiseManager;
import engine.root.BranchPackage;
import engine.root.EngineSetting;
import engine.util.registry.RegistryUtility;

class ReputeLookBranch extends BranchPackage {

    /*
     * What can be told of somebody by looking, for ReputeManager: how much of the face the things it wears hide, the
     * outfit a hidden face is known by instead, which is the same for the same clothes whoever wears them, and the
     * guise those clothes put it in.
     */

    // Internal
    private GuiseManager guiseManager;

    // Internal \\

    @Override
    protected void get() {
        this.guiseManager = get(GuiseManager.class);
    }

    // Cover \\

    float getConcealment(EntityInstance entityInstance) {

        InventoryHandle inventoryHandle = entityInstance.getInventoryHandle();
        float shown = 1f;

        for (EquipmentBoxStruct equipmentBoxStruct : inventoryHandle.getEquipmentBoxes())
            if (isWorn(inventoryHandle, equipmentBoxStruct))
                shown *= 1f - inventoryHandle.getItem(equipmentBoxStruct).getItemDefinitionHandle().getConcealment();

        return 1f - shown;
    }

    boolean isCovered(EntityInstance entityInstance) {
        return getConcealment(entityInstance) >= ReputeSetting.LOOK_COVERED_MIN;
    }

    long resolveOutfit(EntityInstance entityInstance) {

        if (!isCovered(entityInstance))
            return ReputeSetting.LOOK_OUTFIT_NONE;

        InventoryHandle inventoryHandle = entityInstance.getInventoryHandle();
        long outfit = ReputeSetting.LOOK_OUTFIT_SEED;

        for (EquipmentBoxStruct equipmentBoxStruct : inventoryHandle.getEquipmentBoxes()) {

            if (!isWorn(inventoryHandle, equipmentBoxStruct))
                continue;

            ItemDefinitionHandle itemDefinitionHandle =
                    inventoryHandle.getItem(equipmentBoxStruct).getItemDefinitionHandle();

            if (itemDefinitionHandle.getConcealment() > 0f)
                outfit = (outfit ^ RegistryUtility.toNameSeed(itemDefinitionHandle.getItemName()))
                        * EngineSetting.FNV64_PRIME;
        }

        return outfit;
    }

    private static boolean isWorn(InventoryHandle inventoryHandle, EquipmentBoxStruct equipmentBoxStruct) {
        return !equipmentBoxStruct.isHand() && inventoryHandle.hasItem(equipmentBoxStruct)
                && inventoryHandle.isShown(equipmentBoxStruct);
    }

    // Guise \\

    GuiseHandle findGuise(EntityInstance entityInstance) {

        InventoryHandle inventoryHandle = entityInstance.getInventoryHandle();

        for (short guiseID = EngineSetting.REGISTRY_RESERVED_ID + 1; guiseID < guiseManager.getGuiseIDCount();
                guiseID++) {

            GuiseHandle guiseHandle = guiseManager.getGuiseHandleFromGuiseID(guiseID);

            for (EquipmentBoxStruct equipmentBoxStruct : inventoryHandle.getEquipmentBoxes())
                if (isWorn(inventoryHandle, equipmentBoxStruct) && guiseHandle.isSpokenForBy(
                        inventoryHandle.getItem(equipmentBoxStruct).getItemDefinitionHandle().getItemID()))
                    return guiseHandle;
        }

        return null;
    }
}
