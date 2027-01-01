package application.bootstrap.entitypipeline.placementmanager;

import application.bootstrap.bookpipeline.bookmanager.BookManager;
import application.bootstrap.combatpipeline.combat.BlowOutcome;
import application.bootstrap.combatpipeline.combat.BlowStruct;
import application.bootstrap.combatpipeline.combatmanager.CombatManager;
import application.bootstrap.craftingpipeline.craftingmanager.CraftingManager;
import application.bootstrap.craftingpipeline.workshop.StationStruct;
import application.bootstrap.craftingpipeline.workshopmanager.WorkshopManager;
import application.bootstrap.entitypipeline.EntitySetting;
import application.bootstrap.entitypipeline.entity.EntityAction;
import application.bootstrap.entitypipeline.entity.EntityInstance;
import application.bootstrap.entitypipeline.inventory.InventoryHandle;
import application.bootstrap.entitypipeline.npcmanager.NpcManager;
import application.bootstrap.entitypipeline.placement.PlacementPreviewStruct;
import application.bootstrap.entitypipeline.remains.RemainsCastStruct;
import application.bootstrap.entitypipeline.remains.RemainsInstance;
import application.bootstrap.entitypipeline.remainsmanager.RemainsManager;
import application.bootstrap.itempipeline.item.ItemInstance;
import application.bootstrap.itempipeline.itemdefinition.ItemActionTrigger;
import application.bootstrap.itempipeline.itemdefinition.ItemDefinitionHandle;
import application.bootstrap.itempipeline.itemdefinition.ItemStation;
import application.bootstrap.physicspipeline.PhysicsSetting;
import application.bootstrap.physicspipeline.raycastmanager.RaycastManager;
import application.bootstrap.physicspipeline.util.BlockCastStruct;
import application.bootstrap.progressionpipeline.ProgressionSetting;
import application.bootstrap.progressionpipeline.progressionmanager.ProgressionManager;
import application.bootstrap.vehiclepipeline.vehiclemanager.VehicleCargoSystem;
import application.bootstrap.worldpipeline.tree.TreeHandle;
import application.bootstrap.worldpipeline.treemanager.TreeManager;
import application.bootstrap.worldpipeline.world.WorldPositionStruct;
import application.bootstrap.worldpipeline.worlditem.WorldItemCastStruct;
import application.bootstrap.worldpipeline.worlditem.WorldItemInstance;
import application.bootstrap.worldpipeline.worlditemmanager.WorldItemPlacementSystem;
import application.bootstrap.worldpipeline.worlditemmanager.WorldItemSpaceSystem;
import engine.root.EngineSetting;
import engine.root.ManagerPackage;
import engine.util.mathematics.extras.Coordinate2Long;
import engine.util.mathematics.extras.Direction3Vector;
import engine.util.mathematics.vectors.Vector3;

public class PlacementManager extends ManagerPackage {

    /*
     * Entity-agnostic placement manager. Owns the raycast result, placement cooldown, and routes to BlockBranch or
     * ItemBranch based on the action. Player passes mouse input. Enemies pass AI input. Same code path either way.
     * Activating a blueprint in hand first copies its design for the drafting table, once, and sets the paper down like
     * anything else after that. A world item in reach and nearer than any block takes the action first: an action the
     * item carries for the trigger, the held item and the spot struck is worked through ItemActionBranch before
     * anything else, as a door is swung or a cannon loaded and fired; otherwise the primary action picks it up, and the
     * activate action sets the held item against the face it was hit on, so items stack into piles — containers
     * included, unless activating the item opens something in the runtime, never here: a container that can open, or a
     * station such as a drafting table. Otherwise the primary action is left to CombatManager, where whatever is held
     * attacks as a weapon from the side the entity's input asks for, and every blow that meets a block, swung or
     * thrown, lands back here through strikeBlock(); the activate action places the held item — a block piece as a
     * sub-block, a seed into the ground as a tree of its species, a sower or nurturer onto the block as the covering it
     * tends, anything else as a world item; a planting or tending that takes trains the skill of the item used up doing
     * it. A vehicle's deck or cargo nearer than anything in the world takes the action instead, through
     * VehicleCargoSystem, by the same rules: cargo's own actions come first, then the primary action picks cargo up,
     * and the activate action sets the held item down aboard, unless it is a block piece or activating the cargo opens
     * it in the runtime. Food or drink in hand is had, and a flask filled at water, through ServingBranch, where
     * activating meets nothing else, and bare hands gather what grows in a tall covering through CoverageBranch. A
     * workshop station takes what is held before anything else: one its tool works is left to CombatManager's blow,
     * bare hands take back what lies on it, and layOnStation() lays a material in hand on it; only an empty one is
     * picked up. findTargetStation() is the one place that decides which station is aimed at. findTargetVehicle() is
     * the one place that decides whether a vehicle stands in front. Nothing happens here while the entity is caught up
     * in a fight — attacking, reeling, aiming or guarding all belong to CombatManager. findTargetItem() is the one
     * place that decides which world item an entity is aiming at, and where on it, a thing laid on a station being its
     * station, and findTargetRemains() which of the dead, which nothing is placed on or picked up through.
     * previewPlacement() resolves what the actions would do without doing it, through the very rules they run, for the
     * green, red and black preview over the world.
     */

    // Internal
    private RaycastManager raycastManager;
    private WorldItemSpaceSystem worldItemSpaceSystem;
    private WorldItemPlacementSystem worldItemPlacementSystem;
    private CombatManager combatManager;
    private VehicleCargoSystem vehicleCargoSystem;
    private TreeManager treeManager;
    private ProgressionManager progressionManager;
    private CraftingManager craftingManager;
    private NpcManager npcManager;
    private RemainsManager remainsManager;
    private WorkshopManager workshopManager;
    private BookManager bookManager;

    // Branches
    private BlockBranch blockBranch;
    private SnowBranch snowBranch;
    private CoverageBranch coverageBranch;
    private ItemBranch itemBranch;
    private ItemActionBranch itemActionBranch;
    private ServingBranch servingBranch;

    // Settings
    private float placementInterval;

    // State
    private float timeSinceLastPlacement;
    private BlockCastStruct blockCastStruct;
    private WorldItemCastStruct worldItemCastStruct;
    private RemainsCastStruct remainsCastStruct;
    private StationStruct stationStruct;

    // Internal \\

    @Override
    protected void create() {

        // Branches
        this.blockBranch = create(BlockBranch.class);
        this.snowBranch = create(SnowBranch.class);
        this.coverageBranch = create(CoverageBranch.class);
        this.itemBranch = create(ItemBranch.class);
        this.itemActionBranch = create(ItemActionBranch.class);
        this.servingBranch = create(ServingBranch.class);
        create(PlacementPreviewRenderSystem.class);

        // Settings
        this.placementInterval = EntitySetting.BLOCK_PLACEMENT_INTERVAL;

        // State
        this.blockCastStruct = new BlockCastStruct();
        this.worldItemCastStruct = new WorldItemCastStruct();
        this.remainsCastStruct = new RemainsCastStruct();
        this.stationStruct = new StationStruct();
        this.timeSinceLastPlacement = placementInterval;
    }

    @Override
    protected void get() {

        // Internal
        this.raycastManager = get(RaycastManager.class);
        this.worldItemSpaceSystem = get(WorldItemSpaceSystem.class);
        this.worldItemPlacementSystem = get(WorldItemPlacementSystem.class);
        this.combatManager = get(CombatManager.class);
        this.vehicleCargoSystem = get(VehicleCargoSystem.class);
        this.treeManager = get(TreeManager.class);
        this.progressionManager = get(ProgressionManager.class);
        this.craftingManager = get(CraftingManager.class);
        this.npcManager = get(NpcManager.class);
        this.remainsManager = get(RemainsManager.class);
        this.workshopManager = get(WorkshopManager.class);
        this.bookManager = get(BookManager.class);
    }

    // Update \\

    public void update(
            EntityInstance entityInstance,
            Vector3 origin,
            Vector3 direction,
            boolean primaryAction,
            boolean activateAction) {

        timeSinceLastPlacement += internal.getDeltaTime();

        if (!(primaryAction || activateAction) || combatManager.isEngaged(entityInstance))
            return;

        if (timeSinceLastPlacement < placementInterval)
            return;

        if (activateAction && usePaper(entityInstance)) {
            timeSinceLastPlacement = 0;
            combatManager.gesture(entityInstance, EntityAction.PLACE);
            return;
        }

        if (findTargetStation(entityInstance, origin, direction, stationStruct)
                && handleStation(entityInstance, primaryAction))
            return;

        WorldItemInstance worldItemInstance = findTargetItem(entityInstance, origin, direction);

        if (activateAction && isReadable(entityInstance)
                && !isActedOn(entityInstance, origin, direction, worldItemInstance)) {
            timeSinceLastPlacement = 0;
            bookManager.open(
                    entityInstance.getConductHandle().getIdentity(),
                    entityInstance.getInventoryHandle().getMainHand().getItemDefinitionHandle().getBookID());
            return;
        }

        if (activateAction && !isActedOn(entityInstance, origin, direction, worldItemInstance)
                && servingBranch.use(entityInstance, origin, direction)) {
            timeSinceLastPlacement = 0;
            combatManager.gesture(entityInstance, EntityAction.PLACE);
            return;
        }

        if (castVehicleBefore(entityInstance, origin, direction, worldItemInstance)) {
            handleVehicleAction(entityInstance, direction, primaryAction, activateAction);
            return;
        }

        if (castRemainsBefore(entityInstance, origin, direction, worldItemInstance))
            return;

        if (worldItemInstance != null) {

            if (itemActionBranch.actOnItem(entityInstance, resolveTrigger(primaryAction), worldItemInstance,
                    worldItemCastStruct)) {
                timeSinceLastPlacement = 0;
                combatManager.gesture(entityInstance, EntityAction.PLACE);
                return;
            }

            if (primaryAction && itemBranch.pickUp(entityInstance, worldItemInstance)) {
                timeSinceLastPlacement = 0;
                combatManager.gesture(entityInstance, EntityAction.PICK_UP);
                return;
            }

            if (activateAction && handlePlaceOnItem(entityInstance, direction, worldItemInstance)) {
                timeSinceLastPlacement = 0;
                combatManager.gesture(entityInstance, EntityAction.PLACE);
            }

            return;
        }

        if (!castFrom(entityInstance, origin, direction))
            return;

        if (primaryAction) {

            if (snowBranch.tryGather(entityInstance, blockCastStruct)) {
                timeSinceLastPlacement = placementInterval - EntitySetting.SNOW_GATHER_INTERVAL;
                combatManager.gesture(entityInstance, EntityAction.PICK_UP);
            } else if (coverageBranch.tryGather(entityInstance, blockCastStruct)) {
                timeSinceLastPlacement = placementInterval - EntitySetting.COVERAGE_GATHER_INTERVAL;
                combatManager.gesture(entityInstance, EntityAction.PICK_UP);
            }

            return;
        }

        if (handlePlaceAction(entityInstance, direction, blockCastStruct)) {
            timeSinceLastPlacement = 0;
            combatManager.gesture(entityInstance, EntityAction.PLACE);
        }
    }

    private boolean usePaper(EntityInstance entityInstance) {

        ItemInstance itemInstance = entityInstance.getInventoryHandle().getMainHand();

        if (itemInstance == null || itemInstance.isUnpaid())
            return false;

        if (itemInstance.getItemDefinitionHandle().isBlueprint())
            return craftingManager.copyBlueprint(itemInstance.getItemDefinitionHandle().getBlueprint());

        if (itemInstance.getItemDefinitionHandle().isRecipePaper())
            return workshopManager.learn(
                    entityInstance, itemInstance.getItemDefinitionHandle().getTaughtRecipeName());

        return itemInstance.getItemDefinitionHandle().isLandDeed()
                && npcManager.claimLand(entityInstance, itemInstance);
    }

    private boolean isReadable(EntityInstance entityInstance) {

        ItemInstance itemInstance = entityInstance.getInventoryHandle().getMainHand();

        return itemInstance != null && !itemInstance.isUnpaid() && itemInstance.getItemDefinitionHandle().isBook()
                && !entityInstance.getEntityInputHandle().isWalk();
    }

    private boolean isActedOn(
            EntityInstance entityInstance,
            Vector3 origin,
            Vector3 direction,
            WorldItemInstance worldItemInstance) {
        return worldItemInstance != null && (worldItemInstance.getItemDefinitionHandle().hasActions()
                        || worldItemPlacementSystem.opensInRuntime(worldItemInstance))
                || castVehicleBefore(entityInstance, origin, direction, worldItemInstance)
                        && vehicleCargoSystem.isCargoHit() && vehicleCargoSystem.castCargoOpensInRuntime()
                || combatManager.findTarget(
                        entityInstance, entityInstance.getWorldPositionStruct().getChunkCoordinate(), origin,
                        direction, entityInstance.getStatisticsHandle().getReach() * PhysicsSetting.REACH_SCALE)
                        != null;
    }

    // Station \\

    private boolean handleStation(EntityInstance entityInstance, boolean primaryAction) {

        ItemInstance itemInstance = entityInstance.getInventoryHandle().getMainHand();

        if (!primaryAction || workshopManager.takesStroke(stationStruct, itemInstance))
            return true;

        if (!workshopManager.isLaden(stationStruct))
            return false;

        workshopManager.takeBack(entityInstance, stationStruct);
        gestureAt(entityInstance, EntityAction.PICK_UP);

        return true;
    }

    public boolean layOnStation(EntityInstance entityInstance, StationStruct stationStruct) {

        if (!workshopManager.lay(entityInstance, stationStruct))
            return false;

        gestureAt(entityInstance, EntityAction.PLACE);

        return true;
    }

    private void gestureAt(EntityInstance entityInstance, EntityAction action) {

        timeSinceLastPlacement = 0;
        combatManager.gesture(entityInstance, action);
    }

    public boolean findTargetStation(
            EntityInstance entityInstance,
            Vector3 origin,
            Vector3 direction,
            StationStruct stationStruct) {

        WorldItemInstance worldItemInstance = findTargetItem(entityInstance, origin, direction);

        if (castVehicleBefore(entityInstance, origin, direction, worldItemInstance)) {

            if (!vehicleCargoSystem.isCargoHit() || vehicleCargoSystem.getCastCargo().getItemInstance()
                    .getItemDefinitionHandle().getStation() != ItemStation.WORKSHOP)
                return false;

            stationStruct.setCargo(vehicleCargoSystem.getCastVehicle(), vehicleCargoSystem.getCastCargo());
            return workshopManager.place(entityInstance, stationStruct);
        }

        if (worldItemInstance == null
                || worldItemInstance.getItemDefinitionHandle().getStation() != ItemStation.WORKSHOP)
            return false;

        stationStruct.setWorldItem(worldItemInstance);

        return workshopManager.place(entityInstance, stationStruct);
    }

    // Strike \\

    public BlowOutcome strikeBlock(BlowStruct blowStruct, BlockCastStruct blockCastStruct) {

        if (!blockCastStruct.isHit()) {
            blockBranch.resetBreakTarget();
            return BlowOutcome.TURNED;
        }

        if (snowBranch.tryDig(blowStruct, blockCastStruct)) {
            blockBranch.resetBreakTarget();
            return BlowOutcome.BROKEN;
        }

        return blockBranch.tryBreak(blowStruct, blockCastStruct);
    }

    public boolean castBlock(
            EntityInstance entityInstance,
            Vector3 origin,
            Vector3 direction,
            BlockCastStruct blockCastStruct) {
        return castFrom(entityInstance, origin, direction, blockCastStruct);
    }

    public float findBlockDistance(EntityInstance entityInstance, Vector3 origin, Vector3 direction) {
        return castFrom(entityInstance, origin, direction) ? blockCastStruct.getDistance() : Float.MAX_VALUE;
    }

    // Preview \\

    public void previewPlacement(
            EntityInstance entityInstance,
            Vector3 origin,
            Vector3 direction,
            PlacementPreviewStruct placementPreviewStruct) {

        placementPreviewStruct.clear();

        ItemInstance itemInstance = entityInstance.getInventoryHandle().getMainHand();

        if (itemInstance == null || combatManager.isEngaged(entityInstance) || servingBranch.isServed(entityInstance))
            return;

        ItemDefinitionHandle itemDefinitionHandle = itemInstance.getItemDefinitionHandle();
        WorldItemInstance worldItemInstance = findTargetItem(entityInstance, origin, direction);

        if (castVehicleBefore(entityInstance, origin, direction, worldItemInstance))
            return;

        if (worldItemInstance != null) {

            if (isSetDown(itemDefinitionHandle) && !worldItemPlacementSystem.opensInRuntime(worldItemInstance))
                itemBranch.previewOnItem(entityInstance, direction, worldItemCastStruct, placementPreviewStruct);

            return;
        }

        if (!blockCastStruct.isHit())
            return;

        if (itemDefinitionHandle.isBlockPiece())
            blockBranch.previewPiece(itemDefinitionHandle, blockCastStruct, placementPreviewStruct);
        else if (itemDefinitionHandle.isTool())
            blockBranch.previewBreak(entityInstance, itemInstance, blockCastStruct, placementPreviewStruct);
        else if (isSetDown(itemDefinitionHandle))
            itemBranch.previewOnBlock(entityInstance, direction, blockCastStruct, placementPreviewStruct);
    }

    private boolean isSetDown(ItemDefinitionHandle itemDefinitionHandle) {
        return !itemDefinitionHandle.isBlockPiece() && !itemDefinitionHandle.isSeed() && !itemDefinitionHandle.isSower()
                && !itemDefinitionHandle.isNurturer() && !itemDefinitionHandle.isGear()
                && !itemDefinitionHandle.isTool();
    }

    // Raycast \\

    public WorldItemInstance findTargetItem(EntityInstance entityInstance, Vector3 origin, Vector3 direction) {

        float maxDistance = castFrom(entityInstance, origin, direction)
                ? blockCastStruct.getDistance()
                : entityInstance.getStatisticsHandle().getReach() * PhysicsSetting.REACH_SCALE;

        worldItemSpaceSystem.cast(
                entityInstance.getWorldHandle(),
                entityInstance.getWorldPositionStruct().getChunkCoordinate(),
                origin,
                direction,
                maxDistance,
                worldItemCastStruct);
        workshopManager.castLaid(entityInstance, origin, direction, maxDistance, worldItemCastStruct);

        return worldItemCastStruct.isHit() ? worldItemCastStruct.getWorldItemInstance() : null;
    }

    public boolean findTargetVehicle(EntityInstance entityInstance, Vector3 origin, Vector3 direction) {
        return castVehicleBefore(entityInstance, origin, direction, findTargetItem(entityInstance, origin, direction));
    }

    public RemainsInstance findTargetRemains(EntityInstance entityInstance, Vector3 origin, Vector3 direction) {
        return castRemainsBefore(entityInstance, origin, direction, findTargetItem(entityInstance, origin, direction))
                ? remainsCastStruct.getRemains()
                : null;
    }

    private boolean castRemainsBefore(
            EntityInstance entityInstance,
            Vector3 origin,
            Vector3 direction,
            WorldItemInstance worldItemInstance) {
        return remainsManager.cast(entityInstance, origin, direction,
                resolveWorldDistance(entityInstance, worldItemInstance), remainsCastStruct);
    }

    private boolean castVehicleBefore(
            EntityInstance entityInstance,
            Vector3 origin,
            Vector3 direction,
            WorldItemInstance worldItemInstance) {
        return vehicleCargoSystem.cast(entityInstance, origin, direction,
                resolveWorldDistance(entityInstance, worldItemInstance));
    }

    private float resolveWorldDistance(EntityInstance entityInstance, WorldItemInstance worldItemInstance) {

        if (worldItemInstance != null)
            return worldItemCastStruct.getDistance();

        return blockCastStruct.isHit()
                ? blockCastStruct.getDistance()
                : entityInstance.getStatisticsHandle().getReach() * PhysicsSetting.REACH_SCALE;
    }

    private boolean castFrom(EntityInstance entityInstance, Vector3 origin, Vector3 direction) {
        return castFrom(entityInstance, origin, direction, blockCastStruct);
    }

    private boolean castFrom(
            EntityInstance entityInstance,
            Vector3 origin,
            Vector3 direction,
            BlockCastStruct blockCastStruct) {

        WorldPositionStruct worldPositionStruct = entityInstance.getWorldPositionStruct();

        raycastManager.castBlock(
                worldPositionStruct.getChunkCoordinate(),
                origin,
                direction,
                entityInstance.getStatisticsHandle().getReach() * PhysicsSetting.REACH_SCALE,
                blockCastStruct);

        return blockCastStruct.isHit();
    }

    // Routing \\

    private boolean handlePlaceAction(
            EntityInstance entityInstance,
            Vector3 direction,
            BlockCastStruct blockCastStruct) {

        ItemInstance itemInstance = entityInstance.getInventoryHandle().getMainHand();

        if (itemInstance == null)
            return false;

        if (itemInstance.getItemDefinitionHandle().isBlockPiece())
            return blockBranch.tryPlacePiece(entityInstance, direction, blockCastStruct);

        short skillID = itemInstance.getItemDefinitionHandle().getSkillID();

        if (itemInstance.getItemDefinitionHandle().isSeed())
            return practiced(entityInstance, skillID, plantSeed(entityInstance, blockCastStruct));

        if (itemInstance.getItemDefinitionHandle().isSower() || itemInstance.getItemDefinitionHandle().isNurturer())
            return practiced(entityInstance, skillID, coverageBranch.tryTend(entityInstance, blockCastStruct));

        return itemBranch.place(entityInstance, direction, blockCastStruct);
    }

    private boolean practiced(EntityInstance entityInstance, short skillID, boolean done) {

        if (done)
            progressionManager.practiceSkill(entityInstance, skillID, ProgressionSetting.SKILL_PRACTICE_PER_WORK);

        return done;
    }

    private boolean plantSeed(EntityInstance entityInstance, BlockCastStruct blockCastStruct) {

        if (blockCastStruct.getHitFace() != Direction3Vector.UP)
            return false;

        long chunkCoordinate = blockCastStruct.getChunkCoordinate();
        long anchorX = (long) Coordinate2Long.unpackX(chunkCoordinate) * EngineSetting.CHUNK_SIZE
                + blockCastStruct.getBlockX();
        long anchorZ = (long) Coordinate2Long.unpackY(chunkCoordinate) * EngineSetting.CHUNK_SIZE
                + blockCastStruct.getBlockZ();
        int baseY = blockCastStruct.getSubChunkY() * EngineSetting.CHUNK_SIZE + blockCastStruct.getBlockY() + 1;
        InventoryHandle inventoryHandle = entityInstance.getInventoryHandle();
        TreeHandle treeHandle = treeManager.getTreeHandleFromTreeName(
                inventoryHandle.getMainHand().getItemDefinitionHandle().getPlantsTreeName());

        if (!treeManager.plant(treeHandle, entityInstance.getWorldHandle(), anchorX, anchorZ, baseY))
            return false;

        inventoryHandle.takeOneFromMainHand();

        return true;
    }

    private void handleVehicleAction(
            EntityInstance entityInstance,
            Vector3 direction,
            boolean primaryAction,
            boolean activateAction) {

        if (itemActionBranch.actOnCargo(entityInstance, resolveTrigger(primaryAction))) {
            timeSinceLastPlacement = 0;
            combatManager.gesture(entityInstance, EntityAction.PLACE);
            return;
        }

        if (primaryAction && !vehicleCargoSystem.isCargoHit())
            return;

        if (primaryAction && vehicleCargoSystem.pickUp(entityInstance)) {
            timeSinceLastPlacement = 0;
            combatManager.gesture(entityInstance, EntityAction.PICK_UP);
            return;
        }

        if (activateAction && !vehicleCargoSystem.castCargoOpensInRuntime()
                && vehicleCargoSystem.place(entityInstance, direction)) {
            timeSinceLastPlacement = 0;
            combatManager.gesture(entityInstance, EntityAction.PLACE);
        }
    }

    private ItemActionTrigger resolveTrigger(boolean primaryAction) {
        return primaryAction ? ItemActionTrigger.STRIKE : ItemActionTrigger.USE;
    }

    private boolean handlePlaceOnItem(
            EntityInstance entityInstance,
            Vector3 direction,
            WorldItemInstance worldItemInstance) {

        ItemInstance itemInstance = entityInstance.getInventoryHandle().getMainHand();

        if (itemInstance == null
                || itemInstance.getItemDefinitionHandle().isBlockPiece()
                || worldItemPlacementSystem.opensInRuntime(worldItemInstance))
            return false;

        return itemBranch.placeOnItem(entityInstance, direction, worldItemCastStruct);
    }
}