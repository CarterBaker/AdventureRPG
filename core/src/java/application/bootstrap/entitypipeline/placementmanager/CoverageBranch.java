package application.bootstrap.entitypipeline.placementmanager;

import application.bootstrap.entitypipeline.entity.EntityInstance;
import application.bootstrap.entitypipeline.inventory.EquipmentSlot;
import application.bootstrap.entitypipeline.inventory.InventoryHandle;
import application.bootstrap.itempipeline.itemdefinition.ItemDefinitionHandle;
import application.bootstrap.physicspipeline.util.BlockCastStruct;
import application.bootstrap.worldpipeline.WorldSetting;
import application.bootstrap.worldpipeline.blockmanager.BlockPlacementSystem;
import application.bootstrap.worldpipeline.covering.CoveringHandle;
import application.bootstrap.worldpipeline.coveringmanager.CoveringManager;
import application.bootstrap.worldpipeline.util.CoverageUtility;
import engine.root.BranchPackage;

class CoverageBranch extends BranchPackage {

    /*
     * Tends coverings for PlacementManager. A sower in the main hand lays its
     * covering over the block it is used on when the block hosts it and is
     * bare, or grows the same covering already there, by the levels it
     * nurtures; an item that only nurtures, a moisture pouch, grows whatever
     * already covers the block. Either takes one of the held item, but only
     * once the coverage has changed, so a fully grown cell costs nothing. A
     * whole block broken under a fully grown covering yields the covering's
     * drop, which resolveDrop() names. Every coverage edit goes through
     * BlockPlacementSystem.
     */

    // Internal
    private BlockPlacementSystem blockPlacementSystem;
    private CoveringManager coveringManager;

    // Internal \\

    @Override
    protected void get() {

        // Internal
        this.blockPlacementSystem = get(BlockPlacementSystem.class);
        this.coveringManager = get(CoveringManager.class);
    }

    // Tend \\

    boolean tryTend(EntityInstance entityInstance, BlockCastStruct blockCastStruct) {

        InventoryHandle inventoryHandle = entityInstance.getInventoryHandle();
        ItemDefinitionHandle itemDefinitionHandle = inventoryHandle.getMainHand().getItemDefinitionHandle();
        short coverage = blockPlacementSystem.getCoverage(blockCastStruct);
        short tended = itemDefinitionHandle.isSower()
                ? resolveSown(itemDefinitionHandle, blockCastStruct, coverage)
                : resolveNurtured(itemDefinitionHandle, coverage);

        if (tended == coverage || !blockPlacementSystem.editCoverage(blockCastStruct, tended))
            return false;

        inventoryHandle.takeOne(EquipmentSlot.MAIN_HAND);

        return true;
    }

    private short resolveSown(
            ItemDefinitionHandle itemDefinitionHandle,
            BlockCastStruct blockCastStruct,
            short coverage) {

        CoveringHandle coveringHandle =
                coveringManager.getCoveringHandleFromCoveringName(itemDefinitionHandle.getSowsCoveringName());

        if (!coveringHandle.canHost(blockCastStruct.getBlock().getBlockID()))
            return coverage;

        if (CoverageUtility.isCovered(coverage)
                && CoverageUtility.getCoveringID(coverage) != coveringHandle.getCoveringID())
            return coverage;

        return CoverageUtility.pack(
                coveringHandle.getCoveringID(), CoverageUtility.getLevel(coverage)
                + itemDefinitionHandle.getNurtureLevels());
    }

    private short resolveNurtured(ItemDefinitionHandle itemDefinitionHandle, short coverage) {

        if (!CoverageUtility.isCovered(coverage))
            return coverage;

        return CoverageUtility.addLevels(coverage, itemDefinitionHandle.getNurtureLevels());
    }

    // Drop \\

    String resolveDrop(BlockCastStruct blockCastStruct) {

        short coverage = blockPlacementSystem.getCoverage(blockCastStruct);
        CoveringHandle coveringHandle = coveringManager.getCoveringHandleFromCoverage(coverage);

        if (coveringHandle == null || !coveringHandle.hasDrop() || !CoverageUtility.isFull(coverage))
            return WorldSetting.COVERING_DROP_NONE;

        return coveringHandle.getDropItemName();
    }
}
