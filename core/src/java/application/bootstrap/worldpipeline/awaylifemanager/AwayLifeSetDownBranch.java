package application.bootstrap.worldpipeline.awaylifemanager;

import application.bootstrap.entitypipeline.entity.EntityInstance;
import application.bootstrap.entitypipeline.playermanager.PlayerManager;
import application.bootstrap.itempipeline.item.ItemInstance;
import application.bootstrap.savepipeline.savemanager.SaveManager;
import application.bootstrap.worldpipeline.WorldSetting;
import application.bootstrap.worldpipeline.awaylife.AwayLifeRecordStruct;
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

    // Scratch — main thread only
    private WorldItemPlacementStruct placement;

    // Base \\

    @Override
    protected void create() {

        // Scratch
        this.placement = new WorldItemPlacementStruct();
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

    // Every thing the playing character set down while away stood at its structure, once the structure is in the
    // world
    void stand() {

        AwayLifeRecordStruct record = saveManager.getActiveAwayLife();

        if (!record.hasSetDown())
            return;

        EntityInstance player = playerManager.getPlayerForWindow(windowManager.getMainWindow().getWindowID());

        if (player == null)
            return;

        WorldHandle worldHandle = player.getWorldHandle();
        WorldPlacementStruct at = record.getSetDownAt();
        ConstructHandle construct = constructManager.getConstructHandleFromConstructName(at.getName());
        long chunkX = Math.floorDiv(at.getWorldX(), EngineSetting.CHUNK_SIZE);
        long chunkZ = Math.floorDiv(at.getWorldZ(), EngineSetting.CHUNK_SIZE);
        long frameChunk = WorldWrapUtility.wrapAroundWorld(
                worldHandle, Coordinate2Long.pack((int) chunkX, (int) chunkZ));
        int originX = (int) (at.getWorldX() - chunkX * EngineSetting.CHUNK_SIZE);
        int originZ = (int) (at.getWorldZ() - chunkZ * EngineSetting.CHUNK_SIZE);
        int turns = at.getQuarterTurns();

        if (worldStreamManager.getChunkInstance(frameChunk) == null || !worldItemSpaceSystem.isRegionLoaded(
                worldHandle,
                frameChunk,
                originX + ConstructPlacementUtility.resolveTurnedMinX(construct, turns),
                at.getAnchorY(),
                originZ + ConstructPlacementUtility.resolveTurnedMinZ(construct, turns),
                originX + ConstructPlacementUtility.resolveTurnedMaxX(construct, turns) + 1,
                at.getAnchorY() + 1,
                originZ + ConstructPlacementUtility.resolveTurnedMaxZ(construct, turns) + 1))
            return;

        ObjectArrayList<ItemInstance> things = record.getSetDown();

        for (int i = 0; i < things.size(); i++) {

            ItemInstance thing = things.get(i);

            if (findFloor(worldHandle, frameChunk, construct, at, originX, originZ, thing))
                saveManager.recordItemPlaced(worldItemPlacementSystem.placeItem(placement, thing));
            else
                player.getInventoryHandle().give(thing);
        }

        record.clearSetDown();
    }

    // True, the spot written to the placement, when a floor cell of the structure takes the thing, counting from the
    // one past where the character is found and coming round to that one last
    private boolean findFloor(
            WorldHandle worldHandle,
            long frameChunk,
            ConstructHandle construct,
            WorldPlacementStruct at,
            int originX,
            int originZ,
            ItemInstance thing) {

        int count = construct.getFloorCellCount();
        int resolution = EngineSetting.SUB_VOXEL_RESOLUTION;
        int turns = at.getQuarterTurns();

        for (int tried = 1; tried <= count; tried++) {

            int cell = tried % count;
            int cellX = construct.getFloorCellX(cell);
            int cellZ = construct.getFloorCellZ(cell);

            if (worldItemSpaceSystem.fitsAt(
                    worldHandle,
                    frameChunk,
                    thing.getItemDefinitionHandle(),
                    WorldSetting.DEFAULT_BLOCK_ORIENTATION,
                    (originX + ConstructPlacementUtility.rotateX(cellX, cellZ, turns)) * resolution,
                    (at.getAnchorY() + construct.getFloorCellY(cell)) * resolution,
                    (originZ + ConstructPlacementUtility.rotateZ(cellX, cellZ, turns)) * resolution,
                    placement))
                return true;
        }

        return false;
    }
}
