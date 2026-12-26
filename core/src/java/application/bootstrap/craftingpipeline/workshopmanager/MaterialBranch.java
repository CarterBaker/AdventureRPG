package application.bootstrap.craftingpipeline.workshopmanager;

import application.bootstrap.craftingpipeline.CraftingSetting;
import application.bootstrap.craftingpipeline.recipe.RecipeHandle;
import application.bootstrap.craftingpipeline.recipe.RecipeMaterialStruct;
import application.bootstrap.craftingpipeline.work.WorkInstance;
import application.bootstrap.craftingpipeline.workshop.MaterialSourceStruct;
import application.bootstrap.craftingpipeline.workshop.StationStruct;
import application.bootstrap.entitypipeline.entity.EntityInstance;
import application.bootstrap.entitypipeline.inventory.EquipmentBoxStruct;
import application.bootstrap.entitypipeline.inventory.InventoryHandle;
import application.bootstrap.itempipeline.container.ContainerInstance;
import application.bootstrap.itempipeline.container.ContainerSlotStruct;
import application.bootstrap.itempipeline.item.ItemInstance;
import application.bootstrap.itempipeline.itemdefinition.ItemDefinitionHandle;
import application.bootstrap.itempipeline.itemdefinition.ItemStation;
import application.bootstrap.itempipeline.itemmanager.ItemManager;
import application.bootstrap.itempipeline.util.ItemRegistryUtility;
import application.bootstrap.savepipeline.savemanager.SaveManager;
import application.bootstrap.universepipeline.substancemanager.SubstanceManager;
import application.bootstrap.vehiclepipeline.vehicle.VehicleCargoInstance;
import application.bootstrap.vehiclepipeline.vehicle.VehicleInstance;
import application.bootstrap.vehiclepipeline.vehiclemanager.VehicleCargoSystem;
import application.bootstrap.vehiclepipeline.vehiclemanager.VehicleManager;
import application.bootstrap.worldpipeline.chunk.ChunkInstance;
import application.bootstrap.worldpipeline.util.WorldWrapUtility;
import application.bootstrap.worldpipeline.worlditem.WorldItemInstance;
import application.bootstrap.worldpipeline.worlditem.WorldItemOrigin;
import application.bootstrap.worldpipeline.worlditemmanager.WorldItemPlacementSystem;
import application.bootstrap.worldpipeline.worldstreammanager.WorldStreamManager;
import engine.root.BranchPackage;
import engine.root.EngineSetting;
import engine.util.mathematics.extras.Coordinate2Long;
import engine.util.mathematics.extras.TransformUtility;
import engine.util.mathematics.matrices.Matrix4;
import engine.util.mathematics.vectors.Vector3;
import it.unimi.dsi.fastutil.ints.Int2FloatOpenHashMap;
import it.unimi.dsi.fastutil.objects.ObjectArrayList;

class MaterialBranch extends BranchPackage {

    /*
     * What is at hand to a being at a station, for WorkshopManager, in the order it is used up: what lies on the
     * station, then the things set down on the ground and on the decks within reach of it, then the being's own chests
     * standing there and whatever lies done on the other stations, then its pack and its hands. Nothing that belongs
     * to somebody else is ever at hand: neither goods unpaid for, nor the furnishings and chests of a household.
     * survey() looks once and everything else reads what it saw, so a whole list of recipes is weighed against one
     * look. A material an ore stands for counts by the weight of its atom, and an ore too poor in it does not count.
     */

    // Internal
    private WorldStreamManager worldStreamManager;
    private WorldItemPlacementSystem worldItemPlacementSystem;
    private VehicleManager vehicleManager;
    private VehicleCargoSystem vehicleCargoSystem;
    private SubstanceManager substanceManager;
    private SaveManager saveManager;
    private ItemManager itemManager;
    private StationBranch stationBranch;

    // Sources
    private ObjectArrayList<MaterialSourceStruct> sources;
    private ObjectArrayList<MaterialSourceStruct> sourcePool;
    private int laidCount;

    // Scratch
    private Matrix4 transformScratch;
    private Vector3 pointScratch;

    // Internal \\

    @Override
    protected void create() {

        // Sources
        this.sources = new ObjectArrayList<>();
        this.sourcePool = new ObjectArrayList<>();

        // Scratch
        this.transformScratch = new Matrix4();
        this.pointScratch = new Vector3();
    }

    @Override
    protected void get() {

        // Internal
        this.worldStreamManager = get(WorldStreamManager.class);
        this.worldItemPlacementSystem = get(WorldItemPlacementSystem.class);
        this.vehicleManager = get(VehicleManager.class);
        this.vehicleCargoSystem = get(VehicleCargoSystem.class);
        this.substanceManager = get(SubstanceManager.class);
        this.saveManager = get(SaveManager.class);
        this.itemManager = get(ItemManager.class);
        this.stationBranch = get(StationBranch.class);
    }

    // Survey \\

    void survey(EntityInstance entityInstance, StationStruct stationStruct) {

        clear();

        ItemInstance stationItemInstance = stationBranch.findItem(stationStruct);

        if (stationItemInstance != null)
            addContents(stationItemInstance.getContainerInstance(), stationStruct.getWorldItem(),
                    stationItemInstance.getWork());

        this.laidCount = sources.size();

        surveyGround(entityInstance, stationStruct, false);
        surveyDecks(entityInstance, stationStruct, false);
        surveyGround(entityInstance, stationStruct, true);
        surveyDecks(entityInstance, stationStruct, true);

        InventoryHandle inventoryHandle = entityInstance.getInventoryHandle();

        if (inventoryHandle.hasBackpack())
            addContents(inventoryHandle.getBackpackContainer(), null, null);

        addHand(inventoryHandle, inventoryHandle.getMainHandBox());
        addHand(inventoryHandle, inventoryHandle.getOffHandBox());
    }

    void clear() {

        for (int i = 0; i < sources.size(); i++)
            sources.get(i).clear();

        sourcePool.addAll(sources);
        sources.clear();
        this.laidCount = 0;
    }

    private void surveyGround(EntityInstance entityInstance, StationStruct stationStruct, boolean chests) {

        long chunkCoordinate = entityInstance.getWorldPositionStruct().getChunkCoordinate();

        for (int offsetZ = -1; offsetZ <= 1; offsetZ++)
            for (int offsetX = -1; offsetX <= 1; offsetX++) {

                ChunkInstance chunkInstance = worldStreamManager.getChunkInstance(WorldWrapUtility.wrapAroundWorld(
                        entityInstance.getWorldHandle(), Coordinate2Long.add(chunkCoordinate, offsetX, offsetZ)));

                if (chunkInstance != null)
                    surveyChunk(chunkInstance, offsetX, offsetZ, stationStruct, chests);
            }
    }

    private void surveyChunk(
            ChunkInstance chunkInstance,
            int offsetX,
            int offsetZ,
            StationStruct stationStruct,
            boolean chests) {

        ObjectArrayList<WorldItemInstance> worldItems = chunkInstance.getWorldItemInstancePaletteHandle().getItems();

        for (int i = 0; i < worldItems.size(); i++) {

            WorldItemInstance worldItemInstance = worldItems.get(i);

            if (worldItemInstance.getItemDefinitionHandle().getStation() == ItemStation.WORKSHOP) {

                if (chests && worldItemInstance != stationStruct.getWorldItem()
                        && (worldItemInstance.hasItemInstance() || worldItemInstance.getKept() != null)
                        && isNear(worldItemInstance, offsetX, offsetZ, stationStruct))
                    addStation(worldItemPlacementSystem.resolveItemInstance(worldItemInstance), worldItemInstance);

                continue;
            }

            if (worldItemInstance.getOrigin() != WorldItemOrigin.PLACED
                    || worldItemInstance.getItemDefinitionHandle().isContainer() != chests
                    || worldItemInstance.getItemDefinitionHandle().isStation()
                    || !isNear(worldItemInstance, offsetX, offsetZ, stationStruct))
                continue;

            ItemInstance itemInstance = worldItemPlacementSystem.resolveItemInstance(worldItemInstance);

            if (itemInstance.isUnpaid())
                continue;

            if (chests)
                addContents(itemInstance.getContainerInstance(), worldItemInstance, null);
            else
                takeSource().setOnGround(itemInstance, worldItemInstance);
        }
    }

    private boolean isNear(
            WorldItemInstance worldItemInstance,
            int offsetX,
            int offsetZ,
            StationStruct stationStruct) {

        float scale = EngineSetting.HALF / EngineSetting.SUB_VOXEL_RESOLUTION;

        pointScratch.set(
                offsetX * EngineSetting.CHUNK_SIZE
                        + (worldItemInstance.getMinX() + worldItemInstance.getMaxX()) * scale,
                (worldItemInstance.getMinY() + worldItemInstance.getMaxY()) * scale,
                offsetZ * EngineSetting.CHUNK_SIZE
                        + (worldItemInstance.getMinZ() + worldItemInstance.getMaxZ()) * scale);

        return isPointNear(stationStruct);
    }

    private boolean isPointNear(StationStruct stationStruct) {
        return StationBranch.measureSquared(pointScratch, stationStruct.getTop())
                <= CraftingSetting.WORKSHOP_REACH_METERS * CraftingSetting.WORKSHOP_REACH_METERS;
    }

    private void surveyDecks(EntityInstance entityInstance, StationStruct stationStruct, boolean chests) {

        ObjectArrayList<VehicleInstance> vehicles = vehicleManager.getVehicles();

        for (int i = 0; i < vehicles.size(); i++)
            if (vehicles.get(i).getWorldHandle() == entityInstance.getWorldHandle())
                surveyDeck(entityInstance, vehicles.get(i), stationStruct, chests);
    }

    private void surveyDeck(
            EntityInstance entityInstance,
            VehicleInstance vehicleInstance,
            StationStruct stationStruct,
            boolean chests) {

        ObjectArrayList<VehicleCargoInstance> cargo = vehicleInstance.getCargo();
        long chunkCoordinate = entityInstance.getWorldPositionStruct().getChunkCoordinate();

        for (int i = 0; i < cargo.size(); i++) {

            ItemInstance itemInstance = cargo.get(i).getItemInstance();

            if (itemInstance.hasContainer() != chests || cargo.get(i) == stationStruct.getCargo()
                    || !itemInstance.hasContainer() && itemInstance.getItemDefinitionHandle().isStation()
                    || itemInstance.isUnpaid()
                    || !vehicleCargoSystem.composeTransform(vehicleInstance, cargo.get(i), chunkCoordinate,
                            transformScratch))
                continue;

            TransformUtility.transformPoint(
                    transformScratch, EngineSetting.HALF, EngineSetting.HALF, EngineSetting.HALF, pointScratch);

            if (!isPointNear(stationStruct))
                continue;

            if (chests)
                addStation(itemInstance, null);
            else
                takeSource().setAboard(vehicleInstance, cargo.get(i));
        }
    }

    private void addStation(ItemInstance itemInstance, WorldItemInstance worldItemInstance) {
        if (itemInstance.getWork() == null || !itemInstance.getWork().isBegun())
            addContents(itemInstance.getContainerInstance(), worldItemInstance, null);
    }

    private void addContents(
            ContainerInstance containerInstance,
            WorldItemInstance worldItemInstance,
            WorkInstance workInstance) {

        ObjectArrayList<ContainerSlotStruct> slots = containerInstance.getSlots();

        for (int i = 0; i < slots.size(); i++) {

            ItemInstance itemInstance = slots.get(i).getItemInstance();

            if (itemInstance.isUnpaid() || workInstance != null && workInstance.getPiece() == itemInstance)
                continue;

            if (itemInstance.hasContainer())
                addContents(itemInstance.getContainerInstance(), worldItemInstance, itemInstance.getWork());

            takeSource().setInContainer(itemInstance, containerInstance, worldItemInstance);
        }
    }

    private void addHand(InventoryHandle inventoryHandle, EquipmentBoxStruct equipmentBoxStruct) {

        ItemInstance itemInstance = equipmentBoxStruct == null ? null : inventoryHandle.getItem(equipmentBoxStruct);

        if (itemInstance != null && !itemInstance.isUnpaid())
            takeSource().setInHand(itemInstance, equipmentBoxStruct);
    }

    private MaterialSourceStruct takeSource() {

        MaterialSourceStruct materialSourceStruct =
                sourcePool.isEmpty() ? new MaterialSourceStruct() : sourcePool.pop();

        sources.add(materialSourceStruct);

        return materialSourceStruct;
    }

    // Worth \\

    float resolveWorth(RecipeMaterialStruct recipeMaterialStruct, ItemInstance itemInstance) {

        if (itemInstance.hasContainer() && !itemInstance.getContainerInstance().isEmpty())
            return 0f;

        ItemDefinitionHandle itemDefinitionHandle = itemInstance.getItemDefinitionHandle();
        Int2FloatOpenHashMap itemID2Worth = recipeMaterialStruct.getWorths();

        if (!itemID2Worth.containsKey(itemDefinitionHandle.getItemID()))
            itemID2Worth.put(
                    itemDefinitionHandle.getItemID(), measureWorth(recipeMaterialStruct, itemDefinitionHandle));

        return itemID2Worth.get(itemDefinitionHandle.getItemID());
    }

    private float measureWorth(RecipeMaterialStruct recipeMaterialStruct, ItemDefinitionHandle itemDefinitionHandle) {

        if (recipeMaterialStruct.getOreAtomID() != CraftingSetting.RECIPE_ORE_NONE)
            return measureOre(recipeMaterialStruct, itemDefinitionHandle);

        for (String itemName : recipeMaterialStruct.getItemNames())
            if (itemDefinitionHandle.getItemName().equals(itemName)
                    || ItemRegistryUtility.toDefinitionName(itemDefinitionHandle.getItemName()).equals(itemName))
                return recipeMaterialStruct.isWeighed() ? itemDefinitionHandle.getWeight() : 1f;

        return 0f;
    }

    private float measureOre(RecipeMaterialStruct recipeMaterialStruct, ItemDefinitionHandle itemDefinitionHandle) {

        if (!ItemRegistryUtility.isContentPieceName(itemDefinitionHandle.getItemName()))
            return 0f;

        float share = substanceManager.resolveAtoms(itemDefinitionHandle.getMakeup())
                .find(recipeMaterialStruct.getOreAtomID(), 0f);

        return share < CraftingSetting.ORE_SHARE_MIN ? 0f : share * itemDefinitionHandle.getWeight();
    }

    // Count \\

    float count(RecipeMaterialStruct recipeMaterialStruct, boolean laid) {

        float total = 0f;
        int end = laid ? laidCount : sources.size();

        for (int i = 0; i < end; i++)
            total += resolveWorth(recipeMaterialStruct, sources.get(i).getItemInstance())
                    * sources.get(i).getItemInstance().getStackCount();

        return total;
    }

    int countBatches(RecipeHandle recipeHandle, int wanted) {

        int batches = Math.min(wanted, recipeHandle.getBatchLimit());

        for (RecipeMaterialStruct recipeMaterialStruct : recipeHandle.getMaterials())
            batches = Math.min(batches, (int) ((count(recipeMaterialStruct, false) + CraftingSetting.MATERIAL_EPSILON)
                    / recipeMaterialStruct.getAmount()));

        return batches;
    }

    ItemInstance getSource(int index) {
        return sources.get(index).getItemInstance();
    }

    int getSourceCount() {
        return sources.size();
    }

    int getLaidCount() {
        return laidCount;
    }

    ItemInstance findTool(short toolTypeID) {

        for (int i = sources.size() - 1; i >= 0; i--)
            if (sources.get(i).getItemInstance().getItemDefinitionHandle().getToolTypeID() == toolTypeID)
                return sources.get(i).getItemInstance();

        return null;
    }

    int resolvePartCount(RecipeMaterialStruct recipeMaterialStruct) {

        float amount = recipeMaterialStruct.getAmount() * CraftingSetting.PART_SHARE;

        return (int) (recipeMaterialStruct.isWeighed()
                ? amount / recipeMaterialStruct.getShownItem().getWeight()
                : amount);
    }

    // Take \\

    void take(
            EntityInstance entityInstance,
            RecipeMaterialStruct recipeMaterialStruct,
            float amount,
            ObjectArrayList<ItemInstance> out) {

        float left = amount;

        for (int i = 0; i < sources.size() && left > CraftingSetting.MATERIAL_EPSILON; i++) {

            ItemInstance itemInstance = sources.get(i).getItemInstance();
            float worth = itemInstance.isSpent() ? 0f : resolveWorth(recipeMaterialStruct, itemInstance);

            if (worth <= 0f)
                continue;

            int count = Math.min(itemInstance.getStackCount(),
                    (int) Math.ceil((left - CraftingSetting.MATERIAL_EPSILON) / worth));

            out.add(takeFrom(entityInstance, sources.get(i), count));
            left -= count * worth;
        }
    }

    boolean takeItem(EntityInstance entityInstance, ItemInstance itemInstance) {

        for (int i = 0; i < sources.size(); i++)
            if (sources.get(i).getItemInstance() == itemInstance) {
                takeFrom(entityInstance, sources.get(i), itemInstance.getStackCount());
                return true;
            }

        return false;
    }

    private ItemInstance takeFrom(
            EntityInstance entityInstance,
            MaterialSourceStruct materialSourceStruct,
            int count) {

        ItemInstance itemInstance = materialSourceStruct.getItemInstance();

        if (count < itemInstance.getStackCount()) {

            ItemInstance splitItemInstance = itemManager.splitStack(itemInstance, count);

            recordTouched(entityInstance, materialSourceStruct);
            return splitItemInstance;
        }

        ContainerInstance containerInstance = materialSourceStruct.getContainerInstance();

        if (containerInstance != null)
            containerInstance.remove(containerInstance.findSlot(itemInstance));
        else if (materialSourceStruct.getEquipmentBox() != null)
            entityInstance.getInventoryHandle().unequip(materialSourceStruct.getEquipmentBox());
        else if (materialSourceStruct.getCargo() != null)
            materialSourceStruct.getVehicle().getCargo().remove(materialSourceStruct.getCargo());
        else
            pickUp(materialSourceStruct.getWorldItem());

        recordTouched(entityInstance, materialSourceStruct);
        sources.remove(materialSourceStruct);
        materialSourceStruct.clear();
        sourcePool.add(materialSourceStruct);

        return itemInstance;
    }

    private void pickUp(WorldItemInstance worldItemInstance) {

        worldItemPlacementSystem.removeItem(
                worldStreamManager.getChunkInstance(worldItemInstance.getChunkCoordinate()), worldItemInstance);
        saveManager.recordItemTaken(worldItemInstance);
    }

    private void recordTouched(EntityInstance entityInstance, MaterialSourceStruct materialSourceStruct) {

        entityInstance.getInventoryHandle().markChanged();

        if (materialSourceStruct.getContainerInstance() == null)
            return;

        materialSourceStruct.getContainerInstance().markChanged();

        if (materialSourceStruct.getWorldItem() != null)
            saveManager.recordItemOpened(materialSourceStruct.getWorldItem());
    }
}
