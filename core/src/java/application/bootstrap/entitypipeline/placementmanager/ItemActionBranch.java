package application.bootstrap.entitypipeline.placementmanager;

import application.bootstrap.combatpipeline.projectilemanager.ProjectileManager;
import application.bootstrap.entitypipeline.entity.EntityInstance;
import application.bootstrap.entitypipeline.inventory.EquipmentSlot;
import application.bootstrap.entitypipeline.inventory.InventoryHandle;
import application.bootstrap.itempipeline.ItemSetting;
import application.bootstrap.itempipeline.item.ItemInstance;
import application.bootstrap.itempipeline.itemdefinition.ItemActionStruct;
import application.bootstrap.itempipeline.itemdefinition.ItemActionTrigger;
import application.bootstrap.itempipeline.itemdefinition.ItemDefinitionHandle;
import application.bootstrap.itempipeline.itemdefinitionmanager.ItemDefinitionManager;
import application.bootstrap.itempipeline.itemmanager.ItemManager;
import application.bootstrap.itempipeline.itemrotationmanager.ItemRotationBufferSystem;
import application.bootstrap.savepipeline.savemanager.SaveManager;
import application.bootstrap.soundpipeline.soundcuemanager.SoundCueManager;
import application.bootstrap.vehiclepipeline.vehicle.VehicleCargoInstance;
import application.bootstrap.vehiclepipeline.vehicle.VehicleInstance;
import application.bootstrap.vehiclepipeline.vehiclemanager.VehicleCargoSystem;
import application.bootstrap.worldpipeline.worlditem.WorldItemCastStruct;
import application.bootstrap.worldpipeline.worlditem.WorldItemInstance;
import application.bootstrap.worldpipeline.worlditemmanager.WorldItemPlacementSystem;
import engine.root.BranchPackage;
import engine.root.EngineSetting;
import engine.util.mathematics.extras.Coordinate4Long;
import engine.util.mathematics.extras.Direction3Vector;
import engine.util.mathematics.extras.TransformUtility;
import engine.util.mathematics.matrices.Matrix4;
import engine.util.mathematics.quaternions.Quaternion;
import engine.util.mathematics.vectors.Vector3;

class ItemActionBranch extends BranchPackage {

    /*
     * Works the actions items carry for PlacementManager, on an item standing
     * in the world or aboard a vehicle alike. The action answers the trigger,
     * the item in the main hand and the cell of the item's model grid the ray
     * struck; it turns the item into the one it names in the same place, and
     * only once that one fits there. Then it uses up one of the held item if
     * it consumes it, and fires its item from the muzzle, turned and carried
     * with the item it is fired from, through ProjectileManager — the same
     * flight a thrown item takes.
     */

    // Internal
    private ItemDefinitionManager itemDefinitionManager;
    private ItemManager itemManager;
    private ItemRotationBufferSystem itemRotationBufferSystem;
    private WorldItemPlacementSystem worldItemPlacementSystem;
    private VehicleCargoSystem vehicleCargoSystem;
    private ProjectileManager projectileManager;
    private SoundCueManager soundCueManager;
    private SaveManager saveManager;

    // Scratch
    private Matrix4 transformScratch;
    private Vector3 muzzleScratch;
    private Vector3 velocityScratch;
    private Vector3 spinAxisScratch;
    private Quaternion orientationScratch;

    // Internal \\

    @Override
    protected void create() {

        // Scratch
        this.transformScratch = new Matrix4();
        this.muzzleScratch = new Vector3();
        this.velocityScratch = new Vector3();
        this.spinAxisScratch = new Vector3(1f, 0f, 0f);
        this.orientationScratch = new Quaternion();
    }

    @Override
    protected void get() {

        // Internal
        this.itemDefinitionManager = get(ItemDefinitionManager.class);
        this.itemManager = get(ItemManager.class);
        this.itemRotationBufferSystem = get(ItemRotationBufferSystem.class);
        this.worldItemPlacementSystem = get(WorldItemPlacementSystem.class);
        this.vehicleCargoSystem = get(VehicleCargoSystem.class);
        this.projectileManager = get(ProjectileManager.class);
        this.soundCueManager = get(SoundCueManager.class);
        this.saveManager = get(SaveManager.class);
    }

    // World \\

    boolean actOnItem(
            EntityInstance entityInstance,
            ItemActionTrigger trigger,
            WorldItemInstance targetWorldItemInstance,
            WorldItemCastStruct worldItemCastStruct) {

        Direction3Vector face = worldItemCastStruct.getHitFace();
        long packed = targetWorldItemInstance.getPackedPosition();
        int orientation = Coordinate4Long.unpackW(packed);
        int x = worldItemCastStruct.getAnchorX() - face.x - Coordinate4Long.unpackX(packed);
        int y = worldItemCastStruct.getAnchorY() - face.y - Coordinate4Long.unpackY(packed);
        int z = worldItemCastStruct.getAnchorZ() - face.z - Coordinate4Long.unpackZ(packed);

        ItemActionStruct itemActionStruct = findAction(
                entityInstance,
                targetWorldItemInstance.getItemDefinitionHandle(),
                trigger,
                itemRotationBufferSystem.unrotateCell(orientation, EngineSetting.AXIS_X, x, y, z),
                itemRotationBufferSystem.unrotateCell(orientation, EngineSetting.AXIS_Y, x, y, z),
                itemRotationBufferSystem.unrotateCell(orientation, EngineSetting.AXIS_Z, x, y, z));

        if (itemActionStruct == null)
            return false;

        WorldItemInstance replacedWorldItemInstance = worldItemPlacementSystem.replaceItem(
                targetWorldItemInstance,
                itemDefinitionManager.getItemHandleFromItemName(itemActionStruct.getBecomesItemName()));

        if (replacedWorldItemInstance == null)
            return false;

        saveManager.recordItemTaken(targetWorldItemInstance);
        saveManager.recordItemPlaced(replacedWorldItemInstance);
        consumeHeld(entityInstance, itemActionStruct);
        playCue(entityInstance, itemActionStruct);

        if (itemActionStruct.fires() && worldItemPlacementSystem.composeTransform(
                replacedWorldItemInstance, entityInstance.getWorldHandle(),
                replacedWorldItemInstance.getChunkCoordinate(), transformScratch))
            fire(entityInstance, itemActionStruct, replacedWorldItemInstance.getChunkCoordinate(), null);

        return true;
    }

    // Cargo \\

    boolean actOnCargo(EntityInstance entityInstance, ItemActionTrigger trigger) {

        if (!vehicleCargoSystem.isCargoHit())
            return false;

        VehicleInstance vehicleInstance = vehicleCargoSystem.getCastVehicle();
        VehicleCargoInstance targetVehicleCargoInstance = vehicleCargoSystem.getCastCargo();
        ItemActionStruct itemActionStruct = findAction(
                entityInstance,
                targetVehicleCargoInstance.getItemInstance().getItemDefinitionHandle(),
                trigger,
                vehicleCargoSystem.getCastGridCell(EngineSetting.AXIS_X),
                vehicleCargoSystem.getCastGridCell(EngineSetting.AXIS_Y),
                vehicleCargoSystem.getCastGridCell(EngineSetting.AXIS_Z));

        if (itemActionStruct == null)
            return false;

        VehicleCargoInstance replacedVehicleCargoInstance = vehicleCargoSystem.replaceCargo(
                vehicleInstance, targetVehicleCargoInstance,
                itemDefinitionManager.getItemHandleFromItemName(itemActionStruct.getBecomesItemName()));

        if (replacedVehicleCargoInstance == null)
            return false;

        consumeHeld(entityInstance, itemActionStruct);
        playCue(entityInstance, itemActionStruct);

        long frameChunk = entityInstance.getWorldPositionStruct().getChunkCoordinate();

        if (itemActionStruct.fires()
                && vehicleCargoSystem.composeTransform(vehicleInstance, replacedVehicleCargoInstance, frameChunk,
                transformScratch))
            fire(entityInstance, itemActionStruct, frameChunk, vehicleInstance.getVelocity());

        return true;
    }

    // Action \\

    private ItemActionStruct findAction(
            EntityInstance entityInstance,
            ItemDefinitionHandle itemDefinitionHandle,
            ItemActionTrigger trigger,
            int gridX,
            int gridY,
            int gridZ) {

        if (!itemDefinitionHandle.hasActions())
            return null;

        ItemInstance itemInstance = entityInstance.getInventoryHandle().getMainHand();
        String heldName = itemInstance != null
                ? itemInstance.getItemDefinitionHandle().getItemName()
                : ItemSetting.ITEM_ACTION_HELD_ANY;

        return itemDefinitionHandle.findAction(trigger, heldName, gridX, gridY, gridZ);
    }

    private void consumeHeld(EntityInstance entityInstance, ItemActionStruct itemActionStruct) {

        InventoryHandle inventoryHandle = entityInstance.getInventoryHandle();

        if (itemActionStruct.isConsumingHeld())
            inventoryHandle.takeOne(EquipmentSlot.MAIN_HAND);
    }

    private void playCue(EntityInstance entityInstance, ItemActionStruct itemActionStruct) {
        if (itemActionStruct.hasCue())
            soundCueManager.playCueAt(itemActionStruct.getCueID(), entityInstance.getWorldHandle(),
                    entityInstance.getWorldPositionStruct());
    }

    // Fire \\

    private void fire(
            EntityInstance entityInstance,
            ItemActionStruct itemActionStruct,
            long frameChunk,
            Vector3 carrierVelocity) {

        float resolution = EngineSetting.SUB_VOXEL_RESOLUTION;
        Vector3 muzzle = itemActionStruct.getMuzzle();
        Vector3 aim = itemActionStruct.getAim();
        float x = muzzle.x / resolution;
        float y = muzzle.y / resolution;
        float z = muzzle.z / resolution;
        float speed = itemActionStruct.getFireSpeed();

        TransformUtility.transformPoint(transformScratch, x, y, z, muzzleScratch);
        TransformUtility.transformDirection(transformScratch, aim.x, aim.y, aim.z, velocityScratch).multiply(speed);

        if (carrierVelocity != null)
            velocityScratch.add(carrierVelocity.x, carrierVelocity.y, carrierVelocity.z);

        projectileManager.launch(
                entityInstance,
                itemManager.createItem(itemActionStruct.getFireItemName()),
                frameChunk,
                muzzleScratch,
                velocityScratch,
                spinAxisScratch,
                0f,
                orientationScratch);
    }
}
