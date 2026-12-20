package application.bootstrap.worldpipeline.awaylifemanager;

import application.bootstrap.entitypipeline.entity.EntityInstance;
import application.bootstrap.entitypipeline.playermanager.PlayerManager;
import application.bootstrap.itempipeline.item.ItemInstance;
import application.bootstrap.savepipeline.savemanager.SaveManager;
import application.bootstrap.worldpipeline.WorldSetting;
import application.bootstrap.worldpipeline.awaylife.AwayLifeRecordInstance;
import application.bootstrap.worldpipeline.construct.ConstructHandle;
import application.bootstrap.worldpipeline.constructmanager.ConstructManager;
import application.bootstrap.worldpipeline.util.ConstructPlacementUtility;
import application.bootstrap.worldpipeline.util.WorldWrapUtility;
import application.bootstrap.worldpipeline.world.WorldHandle;
import application.bootstrap.worldpipeline.world.WorldPlacementStruct;
import application.bootstrap.worldpipeline.worlditem.WorldItemPlacementStruct;
import application.bootstrap.worldpipeline.worlditemmanager.WorldItemPlacementSystem;
import application.bootstrap.worldpipeline.worlditemmanager.WorldItemSpaceSystem;
import application.bootstrap.worldpipeline.worldstreammanager.WorldStreamManager;
import application.kernel.windowpipeline.windowmanager.WindowManager;
import engine.root.BranchPackage;
import engine.root.EngineSetting;
import engine.util.mathematics.extras.Coordinate2Long;
import it.unimi.dsi.fastutil.objects.ObjectArrayList;

class AwayLifeSetDownBranch extends BranchPackage {

    /*
     * What a character set down while away, stood where it set it down, for
     * AwayLifeManager: once every chunk the structure it was set down at
     * reaches has its items in the world, each thing stands on the first of
     * the structure's floor cells that takes it, counting from the one past
     * where the character is found, as a player sets things down, so the
     * world's saves keep it until it is picked back up. A thing the structure
     * has no room for is handed back to the character.
     */

    // Internal
    private SaveManager saveManager;
    private WindowManager windowManager;
    private PlayerManager playerManager;
    private ConstructManager constructManager;
    private WorldStreamManager worldStreamManager;
    private WorldItemSpaceSystem worldItemSpaceSystem;
    private WorldItemPlacementSystem worldItemPlacementSystem;

    // Scratch
    private WorldItemPlacementStruct worldItemPlacementStruct;

    // Internal \\

    @Override
    protected void create() {

        // Scratch
        this.worldItemPlacementStruct = new WorldItemPlacementStruct();
    }

    @Override
    protected void get() {

        this.saveManager = get(SaveManager.class);
        this.windowManager = get(WindowManager.class);
        this.playerManager = get(PlayerManager.class);
        this.constructManager = get(ConstructManager.class);
        this.worldStreamManager = get(WorldStreamManager.class);
        this.worldItemSpaceSystem = get(WorldItemSpaceSystem.class);
        this.worldItemPlacementSystem = get(WorldItemPlacementSystem.class);
    }

    // Set Down \\

    void stand() {

        AwayLifeRecordInstance awayLifeRecordInstance = saveManager.getActiveAwayLife();

        if (!awayLifeRecordInstance.hasSetDown())
            return;

        EntityInstance entityInstance = playerManager.getPlayerForWindow(windowManager.getMainWindow().getWindowID());

        if (entityInstance == null)
            return;

        WorldHandle worldHandle = entityInstance.getWorldHandle();
        WorldPlacementStruct worldPlacementStruct = awayLifeRecordInstance.getSetDownAt();
        ConstructHandle constructHandle =
                constructManager.getConstructHandleFromConstructName(worldPlacementStruct.getName());
        long chunkX = Math.floorDiv(worldPlacementStruct.getWorldX(), EngineSetting.CHUNK_SIZE);
        long chunkZ = Math.floorDiv(worldPlacementStruct.getWorldZ(), EngineSetting.CHUNK_SIZE);
        long frameChunk = WorldWrapUtility.wrapAroundWorld(
                worldHandle, Coordinate2Long.pack((int) chunkX, (int) chunkZ));
        int originX = (int) (worldPlacementStruct.getWorldX() - chunkX * EngineSetting.CHUNK_SIZE);
        int originZ = (int) (worldPlacementStruct.getWorldZ() - chunkZ * EngineSetting.CHUNK_SIZE);
        int turns = worldPlacementStruct.getQuarterTurns();

        if (worldStreamManager.getChunkInstance(frameChunk) == null || !worldItemSpaceSystem.isRegionLoaded(
                worldHandle,
                frameChunk,
                originX + ConstructPlacementUtility.resolveTurnedMinX(constructHandle, turns),
                worldPlacementStruct.getAnchorY(),
                originZ + ConstructPlacementUtility.resolveTurnedMinZ(constructHandle, turns),
                originX + ConstructPlacementUtility.resolveTurnedMaxX(constructHandle, turns) + 1,
                worldPlacementStruct.getAnchorY() + 1,
                originZ + ConstructPlacementUtility.resolveTurnedMaxZ(constructHandle, turns) + 1))
            return;

        ObjectArrayList<ItemInstance> things = awayLifeRecordInstance.getSetDown();

        for (int i = 0; i < things.size(); i++) {

            ItemInstance itemInstance = things.get(i);

            if (findFloor(worldHandle, frameChunk, constructHandle, worldPlacementStruct, originX, originZ,
                    itemInstance))
                saveManager.recordItemPlaced(worldItemPlacementSystem.placeItem(worldItemPlacementStruct,
                itemInstance));
            else
                entityInstance.getInventoryHandle().give(itemInstance);
        }

        awayLifeRecordInstance.clearSetDown();
    }

    private boolean findFloor(
            WorldHandle worldHandle,
            long frameChunk,
            ConstructHandle constructHandle,
            WorldPlacementStruct worldPlacementStruct,
            int originX,
            int originZ,
            ItemInstance itemInstance) {

        int count = constructHandle.getFloorCellCount();
        int resolution = EngineSetting.SUB_VOXEL_RESOLUTION;
        int turns = worldPlacementStruct.getQuarterTurns();

        for (int tried = 1; tried <= count; tried++) {

            int cell = tried % count;
            int cellX = constructHandle.getFloorCellX(cell);
            int cellZ = constructHandle.getFloorCellZ(cell);

            if (worldItemSpaceSystem.fitsAt(
                    worldHandle,
                    frameChunk,
                    itemInstance.getItemDefinitionHandle(),
                    WorldSetting.DEFAULT_BLOCK_ORIENTATION,
                    (originX + ConstructPlacementUtility.rotateX(cellX, cellZ, turns)) * resolution,
                    (worldPlacementStruct.getAnchorY() + constructHandle.getFloorCellY(cell)) * resolution,
                    (originZ + ConstructPlacementUtility.rotateZ(cellX, cellZ, turns)) * resolution,
                    worldItemPlacementStruct))
                return true;
        }

        return false;
    }
}
