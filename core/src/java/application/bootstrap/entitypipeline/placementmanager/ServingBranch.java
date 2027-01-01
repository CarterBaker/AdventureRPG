package application.bootstrap.entitypipeline.placementmanager;

import application.bootstrap.combatpipeline.projectilemanager.ProjectileManager;
import application.bootstrap.entitypipeline.entity.EntityInstance;
import application.bootstrap.itempipeline.item.ItemInstance;
import application.bootstrap.itempipeline.itemdefinition.ItemDefinitionHandle;
import application.bootstrap.itempipeline.itemdefinitionmanager.ItemDefinitionManager;
import application.bootstrap.itempipeline.itemmanager.ItemManager;
import application.bootstrap.physicspipeline.PhysicsSetting;
import application.bootstrap.physicspipeline.raycastmanager.RaycastManager;
import application.bootstrap.physicspipeline.util.BlockCastStruct;
import application.bootstrap.progressionpipeline.progressionmanager.ProgressionManager;
import application.bootstrap.soundpipeline.SoundSetting;
import application.bootstrap.soundpipeline.soundcuemanager.SoundCueManager;
import engine.root.BranchPackage;
import engine.util.mathematics.vectors.Vector3;

class ServingBranch extends BranchPackage {

    /*
     * Eating, drinking and filling for PlacementManager. A serving in the main hand is had where it is used, which uses
     * one of it up, and what it leaves behind goes to whoever had it; an item that scoops is filled at the block it
     * takes up. Someone holding the walk key means to set a serving down instead, so isServed() is false for them and
     * it is placed as any item is.
     */

    // Internal
    private RaycastManager raycastManager;
    private ItemManager itemManager;
    private ItemDefinitionManager itemDefinitionManager;
    private ProgressionManager progressionManager;
    private ProjectileManager projectileManager;
    private SoundCueManager soundCueManager;

    // Cues
    private int scoopedCueID;

    // Scratch
    private BlockCastStruct blockCastStruct;

    // Internal \\

    @Override
    protected void create() {

        // Scratch
        this.blockCastStruct = new BlockCastStruct();
    }

    @Override
    protected void get() {

        // Internal
        this.raycastManager = get(RaycastManager.class);
        this.itemManager = get(ItemManager.class);
        this.itemDefinitionManager = get(ItemDefinitionManager.class);
        this.progressionManager = get(ProgressionManager.class);
        this.projectileManager = get(ProjectileManager.class);
        this.soundCueManager = get(SoundCueManager.class);
    }

    @Override
    protected void awake() {

        // Cues
        this.scoopedCueID = soundCueManager.getCueIDFromCueName(SoundSetting.SOUND_CUE_SCOOPED);
    }

    // Use \\

    boolean use(EntityInstance entityInstance, Vector3 origin, Vector3 direction) {
        return isServed(entityInstance) && serve(entityInstance) || scoop(entityInstance, origin, direction);
    }

    boolean isServed(EntityInstance entityInstance) {

        ItemInstance itemInstance = entityInstance.getInventoryHandle().getMainHand();

        return itemInstance != null && !itemInstance.isUnpaid() && itemInstance.getItemDefinitionHandle().isServing()
                && !entityInstance.getEntityInputHandle().isWalk();
    }

    private boolean serve(EntityInstance entityInstance) {

        ItemDefinitionHandle itemDefinitionHandle =
                entityInstance.getInventoryHandle().getMainHand().getItemDefinitionHandle();

        if (!progressionManager.consume(entityInstance, itemDefinitionHandle))
            return false;

        entityInstance.getInventoryHandle().takeOneFromMainHand();
        soundCueManager.playCueAt(itemDefinitionHandle.getServing().getCueID(), entityInstance.getWorldHandle(),
                entityInstance.getWorldPositionStruct());

        if (itemDefinitionHandle.hasLeavings())
            handOver(entityInstance, itemDefinitionHandle.getLeavingsItemName());

        return true;
    }

    private boolean scoop(EntityInstance entityInstance, Vector3 origin, Vector3 direction) {

        ItemInstance itemInstance = entityInstance.getInventoryHandle().getMainHand();

        if (itemInstance == null || !itemInstance.getItemDefinitionHandle().isScoop())
            return false;

        ItemDefinitionHandle itemDefinitionHandle = itemInstance.getItemDefinitionHandle();

        raycastManager.castBlock(
                entityInstance.getWorldPositionStruct().getChunkCoordinate(), origin, direction,
                entityInstance.getStatisticsHandle().getReach() * PhysicsSetting.REACH_SCALE, blockCastStruct);

        if (!blockCastStruct.isHit()
                || !blockCastStruct.getBlock().getBlockName().equals(itemDefinitionHandle.getScoopsBlockName()))
            return false;

        entityInstance.getInventoryHandle().takeOneFromMainHand();
        soundCueManager.playCueAt(
                scoopedCueID, entityInstance.getWorldHandle(), entityInstance.getWorldPositionStruct());
        handOver(entityInstance, itemDefinitionHandle.getScoopedItemName());

        return true;
    }

    private void handOver(EntityInstance entityInstance, String itemName) {

        ItemInstance itemInstance =
                itemManager.createItem(itemDefinitionManager.getItemHandleFromItemName(itemName));

        if (!entityInstance.getInventoryHandle().give(itemInstance))
            projectileManager.dropAround(entityInstance, itemInstance, 0, 1);
    }
}
