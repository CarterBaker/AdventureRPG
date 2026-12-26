package application.bootstrap.shipwrightpipeline.shipyardmanager;

import application.bootstrap.combatpipeline.projectilemanager.ProjectileManager;
import application.bootstrap.craftingpipeline.CraftingSetting;
import application.bootstrap.craftingpipeline.workshop.StationStruct;
import application.bootstrap.craftingpipeline.workshopmanager.WorkshopManager;
import application.bootstrap.craftingpipeline.worktype.WorkTypeHandle;
import application.bootstrap.craftingpipeline.worktypemanager.WorkTypeManager;
import application.bootstrap.entitypipeline.entity.EntityInstance;
import application.bootstrap.itempipeline.item.ItemInstance;
import application.bootstrap.itempipeline.itemdefinition.ItemDefinitionHandle;
import application.bootstrap.itempipeline.itemmanager.ItemManager;
import application.bootstrap.shipwrightpipeline.ShipwrightSetting;
import application.bootstrap.shipwrightpipeline.shipmaterial.ShipMaterialHandle;
import application.bootstrap.shipwrightpipeline.shipmaterialmanager.ShipMaterialManager;
import application.bootstrap.shipwrightpipeline.shipyard.YardInstance;
import application.bootstrap.vehiclepipeline.util.VehicleSpaceUtility;
import application.bootstrap.vehiclepipeline.vehicle.VehicleInstance;
import application.bootstrap.vehiclepipeline.vehicle.VehiclePartStruct;
import engine.root.BranchPackage;
import engine.root.EngineSetting;
import engine.util.mathematics.vectors.Vector3;
import it.unimi.dsi.fastutil.objects.ObjectArrayList;
import it.unimi.dsi.fastutil.objects.Reference2IntOpenHashMap;

class ShipyardWorkBranch extends BranchPackage {

    /*
     * The building itself, for ShipyardManager, one way by hand and from the menu. A stroke needs a hammer and what
     * the next piece takes, first from what is already in the yard, then from what lies anywhere about it or is
     * carried, taken by whole items with the rest kept in the yard; the last stroke of a piece fits it. Taking down
     * goes back piece by piece the same way, and what a bare yard still holds is handed back when it is cleared.
     */

    // Internal
    private WorkshopManager workshopManager;
    private WorkTypeManager workTypeManager;
    private ShipMaterialManager shipMaterialManager;
    private ItemManager itemManager;
    private ProjectileManager projectileManager;

    // Work
    private WorkTypeHandle workTypeHandle;

    // Scratch
    private StationStruct stationStruct;
    private Vector3 offsetScratch;
    private ObjectArrayList<ItemInstance> takenItems;

    // Internal \\

    @Override
    protected void create() {

        // Scratch
        this.stationStruct = new StationStruct();
        this.offsetScratch = new Vector3();
        this.takenItems = new ObjectArrayList<>();
    }

    @Override
    protected void get() {

        // Internal
        this.workshopManager = get(WorkshopManager.class);
        this.workTypeManager = get(WorkTypeManager.class);
        this.shipMaterialManager = get(ShipMaterialManager.class);
        this.itemManager = get(ItemManager.class);
        this.projectileManager = get(ProjectileManager.class);
    }

    @Override
    protected void awake() {

        // Work
        this.workTypeHandle =
                workTypeManager.getWorkTypeHandleFromWorkTypeName(ShipwrightSetting.WORK_TYPE_SHIPBUILDING);
    }

    // Survey \\

    void survey(EntityInstance entityInstance, YardInstance yardInstance) {

        VehicleInstance vehicleInstance = yardInstance.getVehicle();

        toLocal(entityInstance, vehicleInstance);
        stationStruct.setSpot(offsetScratch, vehicleInstance.getVehicleHandle().getBoundingRadius()
                + CraftingSetting.WORKSHOP_REACH_METERS);
        workshopManager.survey(entityInstance, stationStruct);
    }

    private void toLocal(EntityInstance entityInstance, VehicleInstance vehicleInstance) {

        Vector3 position = entityInstance.getWorldPositionStruct().getPosition();

        VehicleSpaceUtility.toOffset(vehicleInstance, entityInstance.getWorldPositionStruct().getChunkCoordinate(),
                position.x, position.y, position.z, offsetScratch);
        offsetScratch.set(position.x - offsetScratch.x, position.y - offsetScratch.y, position.z - offsetScratch.z);
    }

    // Stock \\

    float resolveStock(YardInstance yardInstance, ShipMaterialHandle shipMaterialHandle) {

        float kilograms = 0f;

        for (Reference2IntOpenHashMap.Entry<ItemDefinitionHandle> entry
                : yardInstance.getStoredItems().reference2IntEntrySet())
            if (shipMaterialHandle.isMadeOf(entry.getKey()))
                kilograms += entry.getKey().getWeight() * entry.getIntValue();

        return kilograms - yardInstance.resolveUsed(shipMaterialHandle);
    }

    float resolveAtHand(YardInstance yardInstance, ShipMaterialHandle shipMaterialHandle) {
        return resolveStock(yardInstance, shipMaterialHandle)
                + workshopManager.count(shipMaterialHandle.getRecipeMaterial());
    }

    ShipMaterialHandle findShortage(YardInstance yardInstance) {

        for (short materialID = 1; materialID <= shipMaterialManager.getMaterialCount(); materialID++) {

            ShipMaterialHandle shipMaterialHandle = shipMaterialManager.getMaterialHandleFromMaterialID(materialID);
            float need = yardInstance.resolveNeed(shipMaterialHandle, yardInstance.getFittedCount());

            if (need > 0f && resolveAtHand(yardInstance, shipMaterialHandle) + CraftingSetting.MATERIAL_EPSILON < need)
                return shipMaterialHandle;
        }

        return null;
    }

    private void supply(EntityInstance entityInstance, YardInstance yardInstance) {

        takenItems.clear();

        for (short materialID = 1; materialID <= shipMaterialManager.getMaterialCount(); materialID++) {

            ShipMaterialHandle shipMaterialHandle = shipMaterialManager.getMaterialHandleFromMaterialID(materialID);
            float missing = yardInstance.resolveNeed(shipMaterialHandle, yardInstance.getFittedCount())
                    - resolveStock(yardInstance, shipMaterialHandle);

            if (missing > CraftingSetting.MATERIAL_EPSILON)
                workshopManager.take(entityInstance, shipMaterialHandle.getRecipeMaterial(), missing, takenItems);
        }

        for (int i = 0; i < takenItems.size(); i++)
            yardInstance.getStoredItems().addTo(
                    takenItems.get(i).getItemDefinitionHandle(), takenItems.get(i).getStackCount());

        takenItems.clear();
    }

    // Strike \\

    boolean takesStroke(ItemInstance itemInstance) {
        return itemInstance != null
                && itemInstance.getItemDefinitionHandle().getToolTypeID() == workTypeHandle.getToolTypeID();
    }

    boolean strike(EntityInstance entityInstance, YardInstance yardInstance, ItemInstance toolItemInstance) {

        if (yardInstance.isFinished())
            return false;

        survey(entityInstance, yardInstance);

        ItemInstance hammerItemInstance = toolItemInstance != null
                ? toolItemInstance
                : workshopManager.findTool(workTypeHandle);

        if (hammerItemInstance == null || findShortage(yardInstance) != null)
            return false;

        work(entityInstance, yardInstance, yardInstance.getFittedCount(), hammerItemInstance);

        if (!yardInstance.strike())
            return true;

        supply(entityInstance, yardInstance);
        yardInstance.getVehicle().setFittedPartCount(yardInstance.getFittedCount() + 1);

        return true;
    }

    private void work(
            EntityInstance entityInstance,
            YardInstance yardInstance,
            int course,
            ItemInstance hammerItemInstance) {

        VehicleInstance vehicleInstance = yardInstance.getVehicle();
        VehiclePartStruct courseVehiclePartStruct = vehicleInstance.getVehicleHandle().getPart(course);
        float scale = EngineSetting.HALF / EngineSetting.SUB_VOXEL_RESOLUTION;

        toLocal(entityInstance, vehicleInstance);

        float x = offsetScratch.x;
        float y = offsetScratch.y;
        float z = offsetScratch.z;

        VehicleSpaceUtility.modelToOffset(
                vehicleInstance,
                (courseVehiclePartStruct.getMinX() + courseVehiclePartStruct.getMaxX()) * scale,
                (courseVehiclePartStruct.getMinY() + courseVehiclePartStruct.getMaxY()) * scale,
                (courseVehiclePartStruct.getMinZ() + courseVehiclePartStruct.getMaxZ()) * scale,
                offsetScratch);
        stationStruct.getTop().set(x + offsetScratch.x, y + offsetScratch.y, z + offsetScratch.z);
        workshopManager.work(entityInstance, stationStruct, workTypeHandle, hammerItemInstance);
    }

    boolean takeDown(EntityInstance entityInstance, YardInstance yardInstance) {

        if (yardInstance.isBare())
            return false;

        survey(entityInstance, yardInstance);

        ItemInstance hammerItemInstance = workshopManager.findTool(workTypeHandle);

        if (hammerItemInstance == null)
            return false;

        work(entityInstance, yardInstance, yardInstance.getFittedCount() - 1, hammerItemInstance);

        if (yardInstance.strike())
            yardInstance.getVehicle().setFittedPartCount(yardInstance.getFittedCount() - 1);

        return true;
    }

    // Empty \\

    void handBack(EntityInstance entityInstance, YardInstance yardInstance) {

        for (Reference2IntOpenHashMap.Entry<ItemDefinitionHandle> entry
                : yardInstance.getStoredItems().reference2IntEntrySet()) {

            int spare = Math.min(entry.getIntValue(), resolveSpare(yardInstance, entry.getKey()));

            entry.setValue(entry.getIntValue() - spare);

            while (spare > 0) {

                ItemInstance itemInstance = itemManager.createItem(entry.getKey());
                int count = Math.min(spare, entry.getKey().getStackSize());

                itemInstance.setStackCount(count);
                projectileManager.dropAround(entityInstance, itemInstance, spare,
                        ShipwrightSetting.SHIPYARD_DROP_SPREAD);
                spare -= count;
            }
        }

        yardInstance.getStoredItems().clear();
    }

    private int resolveSpare(YardInstance yardInstance, ItemDefinitionHandle itemDefinitionHandle) {

        for (short materialID = 1; materialID <= shipMaterialManager.getMaterialCount(); materialID++) {

            ShipMaterialHandle shipMaterialHandle = shipMaterialManager.getMaterialHandleFromMaterialID(materialID);

            if (shipMaterialHandle.isMadeOf(itemDefinitionHandle))
                return (int) ((resolveStock(yardInstance, shipMaterialHandle) + CraftingSetting.MATERIAL_EPSILON)
                        / itemDefinitionHandle.getWeight());
        }

        return 0;
    }
}
