package application.bootstrap.worldpipeline.constructmanager;

import application.bootstrap.calendarpipeline.clockmanager.ClockManager;
import application.bootstrap.geometrypipeline.GeometrySetting;
import application.bootstrap.itempipeline.itemdefinition.ItemDefinitionHandle;
import application.bootstrap.itempipeline.itemdefinitionmanager.ItemDefinitionManager;
import application.bootstrap.lootpipeline.LootSetting;
import application.bootstrap.savepipeline.savemanager.SaveManager;
import application.bootstrap.worldpipeline.WorldSetting;
import application.bootstrap.worldpipeline.blockmanager.BlockManager;
import application.bootstrap.worldpipeline.blockmanager.BlockPlacementSystem;
import application.bootstrap.worldpipeline.chunk.ChunkData;
import application.bootstrap.worldpipeline.chunk.ChunkInstance;
import application.bootstrap.worldpipeline.construct.ConstructDamageStruct;
import application.bootstrap.worldpipeline.construct.ConstructHandle;
import application.bootstrap.worldpipeline.grid.GridInstance;
import application.bootstrap.worldpipeline.layout.LayoutLotStruct;
import application.bootstrap.worldpipeline.layout.LayoutPlanStruct;
import application.bootstrap.worldpipeline.settlementmanager.SettlementManager;
import application.bootstrap.worldpipeline.util.ConstructPlacementUtility;
import application.bootstrap.worldpipeline.util.WorldWrapUtility;
import application.bootstrap.worldpipeline.world.FrameTransformStruct;
import application.bootstrap.worldpipeline.world.GlobeFrameStruct;
import application.bootstrap.worldpipeline.world.SurfacePointStruct;
import application.bootstrap.worldpipeline.world.WorldHandle;
import application.bootstrap.worldpipeline.worlditem.WorldItemInstance;
import application.bootstrap.worldpipeline.worlditem.WorldItemOrigin;
import application.bootstrap.worldpipeline.worlditem.WorldItemPlacementStruct;
import application.bootstrap.worldpipeline.worlditemmanager.WorldItemPlacementSystem;
import application.bootstrap.worldpipeline.worldstreammanager.WorldStreamManager;
import engine.root.BranchPackage;
import engine.root.EngineSetting;
import engine.util.mathematics.extras.Coordinate2Long;
import engine.util.mathematics.extras.Coordinate3Int;
import engine.util.mathematics.extras.Coordinate4Long;
import it.unimi.dsi.fastutil.ints.IntArrayList;
import it.unimi.dsi.fastutil.longs.Long2DoubleOpenHashMap;
import it.unimi.dsi.fastutil.objects.ObjectArrayList;

class ConstructStormWatchBranch extends BranchPackage {

    /*
     * Keeps the settlements standing around the players as the weather, the years and the people mending them have
     * them while they are watched, for ConstructManager. Pass after pass, each STORM_WATCH_SECONDS after the last
     * began at the soonest, goes over every lot within STORM_WATCH_REACH_BLOCKS of a player, one lot a frame, and
     * lays whatever ConstructWeatheringBranch has changed on it since the pass before, STORM_CELLS_PER_FRAME cells to a
     * frame: a block brought down is taken out and its piece laid at its foot, a piece picked up is taken away, and a
     * block mended is set back as it was built. Once a game hour, and the first time a lot is seen, every block of it
     * open to the sky is held against the record instead, so a chunk that stood loaded out of reach catches up.
     * Nothing else of the chunk is touched, so whoever lives there and whatever stands there stays. A cell a player
     * has changed is left as it is, and nothing here is saved: a chunk loaded later is stamped as it is then. The piece
     * of every block is built here, on the main thread, before a chunk stamped on another can want one for its rubble.
     */

    // Internal
    private ClockManager clockManager;
    private BlockManager blockManager;
    private BlockPlacementSystem blockPlacementSystem;
    private ItemDefinitionManager itemDefinitionManager;
    private SaveManager saveManager;
    private SettlementManager settlementManager;
    private WorldItemPlacementSystem worldItemPlacementSystem;
    private WorldStreamManager worldStreamManager;
    private ConstructManager constructManager;
    private short airBlockID;

    // Pass
    private long watchedHour;
    private float passSeconds;
    private int gridIndex;
    private int layoutIndex;
    private int lotIndex;
    private GridInstance gridInstance;
    private WorldHandle laidWorldHandle;
    private ObjectArrayList<LayoutPlanStruct> layouts;
    private Long2DoubleOpenHashMap lotKey2LaidDay;

    // Lot
    private LayoutPlanStruct layoutPlanStruct;
    private LayoutLotStruct layoutLotStruct;
    private long anchorX;
    private long anchorZ;
    private int turns;
    private double day;
    private ConstructDamageStruct constructDamageStruct;
    private IntArrayList changedBlocks;

    // Scratch
    private GlobeFrameStruct globeFrameStruct;
    private SurfacePointStruct surfacePointStruct;
    private FrameTransformStruct frameTransformStruct;
    private WorldItemPlacementStruct worldItemPlacementStruct;

    // Internal \\

    @Override
    protected void create() {

        // Pass
        this.watchedHour = Long.MIN_VALUE;
        this.gridIndex = EngineSetting.INDEX_NOT_FOUND;
        this.layouts = new ObjectArrayList<>();
        this.lotKey2LaidDay = new Long2DoubleOpenHashMap();
        lotKey2LaidDay.defaultReturnValue(Double.NEGATIVE_INFINITY);

        // Lot
        this.changedBlocks = new IntArrayList();

        // Scratch
        this.globeFrameStruct = new GlobeFrameStruct();
        this.surfacePointStruct = new SurfacePointStruct();
        this.frameTransformStruct = new FrameTransformStruct();
        this.worldItemPlacementStruct = new WorldItemPlacementStruct();
    }

    @Override
    protected void get() {

        // Internal
        this.clockManager = get(ClockManager.class);
        this.blockManager = get(BlockManager.class);
        this.blockPlacementSystem = get(BlockPlacementSystem.class);
        this.itemDefinitionManager = get(ItemDefinitionManager.class);
        this.saveManager = get(SaveManager.class);
        this.settlementManager = get(SettlementManager.class);
        this.worldItemPlacementSystem = get(WorldItemPlacementSystem.class);
        this.worldStreamManager = get(WorldStreamManager.class);
        this.constructManager = get(ConstructManager.class);
    }

    @Override
    protected void awake() {
        this.airBlockID = (short) blockManager.getBlockIDFromBlockName(WorldSetting.AIR_BLOCK_NAME);
    }

    // Watch \\

    void watch() {

        itemDefinitionManager.preparePieces();
        this.passSeconds += internal.getDeltaTime();

        if (changedBlocks.isEmpty())
            advancePass();

        int laid = 0;

        while (laid < WorldSetting.STORM_CELLS_PER_FRAME && !changedBlocks.isEmpty())
            if (layBlock(changedBlocks.popInt()))
                laid++;
    }

    private void advancePass() {

        if (gridIndex == EngineSetting.INDEX_NOT_FOUND && !beginPass())
            return;

        if (gridInstance == null && !beginGrid())
            return;

        readHome();

        for (; layoutIndex < layouts.size(); layoutIndex++, lotIndex = 0) {

            LayoutLotStruct[] lots = layouts.get(layoutIndex).getLots();

            while (lotIndex < lots.length)
                if (beginLot(layouts.get(layoutIndex), lots[lotIndex++]))
                    return;
        }

        this.gridInstance = null;
        this.gridIndex++;
    }

    private boolean beginPass() {

        if (passSeconds < WorldSetting.STORM_WATCH_SECONDS)
            return false;

        long hour = (long) Math.floor(
                clockManager.getCalendarDay() * clockManager.getCalendarHandle().getHoursPerDay());

        if (hour != watchedHour)
            lotKey2LaidDay.clear();

        this.watchedHour = hour;
        this.passSeconds = 0f;
        this.gridIndex = 0;
        this.gridInstance = null;

        return true;
    }

    private boolean beginGrid() {

        ObjectArrayList<GridInstance> grids = worldStreamManager.getGrids();

        layouts.clear();

        if (gridIndex >= grids.size()) {
            this.gridIndex = EngineSetting.INDEX_NOT_FOUND;
            return false;
        }

        this.gridInstance = grids.get(gridIndex);
        this.layoutIndex = 0;
        this.lotIndex = 0;

        if (gridInstance.getWorldHandle() != laidWorldHandle)
            lotKey2LaidDay.clear();

        this.laidWorldHandle = gridInstance.getWorldHandle();

        double reach = WorldSetting.STORM_WATCH_REACH_BLOCKS;

        readHome();
        settlementManager.collectLayouts(
                gridInstance.getWorldHandle(), surfacePointStruct.getCanonicalX() - reach,
                surfacePointStruct.getCanonicalZ() - reach, surfacePointStruct.getCanonicalX() + reach,
                surfacePointStruct.getCanonicalZ() + reach, layouts);

        return true;
    }

    private void readHome() {

        long chunkCoordinate = gridInstance.getActiveChunkCoordinate();

        gridInstance.resolveFrame(chunkCoordinate, globeFrameStruct);
        surfacePointStruct.setHome(
                gridInstance.getWorldHandle(), chunkCoordinate, globeFrameStruct.getCanonicalCoordinate(),
                globeFrameStruct.getTurns());
        surfacePointStruct.resolve(toCenter(Coordinate2Long.unpackX(chunkCoordinate)),
                toCenter(Coordinate2Long.unpackY(chunkCoordinate)));
    }

    private static double toCenter(int chunk) {
        return (chunk + EngineSetting.CELL_CENTER_OFFSET_DOUBLE) * EngineSetting.CHUNK_SIZE;
    }

    // Lot \\

    private boolean beginLot(LayoutPlanStruct layoutPlanStruct, LayoutLotStruct layoutLotStruct) {

        if (!layoutLotStruct.covers(surfacePointStruct.getCanonicalX(), surfacePointStruct.getCanonicalZ(),
                WorldSetting.STORM_WATCH_REACH_BLOCKS))
            return false;

        ConstructDamageStruct constructDamageStruct = constructManager.resolveDamage(
                gridInstance.getWorldHandle(), layoutPlanStruct, layoutLotStruct);

        if (constructDamageStruct == null)
            return false;

        this.layoutPlanStruct = layoutPlanStruct;
        this.layoutLotStruct = layoutLotStruct;
        this.constructDamageStruct = constructDamageStruct;
        this.day = clockManager.getCalendarDay();

        double laidDay = lotKey2LaidDay.put(
                Coordinate2Long.pack((int) layoutLotStruct.getAnchorX(), (int) layoutLotStruct.getAnchorZ()), day);

        if (laidDay == Double.NEGATIVE_INFINITY)
            changedBlocks.addElements(0, layoutLotStruct.getConstructHandle().getExposedBlocks());
        else
            collectChanged(laidDay);

        if (!changedBlocks.isEmpty())
            place();

        return true;
    }

    private void collectChanged(double laidDay) {
        for (int entry = 0; entry < constructDamageStruct.getCount(); entry++)
            if (constructDamageStruct.isDown(entry, day) != constructDamageStruct.isDown(entry, laidDay)
                    || constructDamageStruct.isLittered(entry, day)
                            != constructDamageStruct.isLittered(entry, laidDay))
                changedBlocks.add(constructDamageStruct.getBlock(entry));
    }

    private void place() {

        double centerX = layoutLotStruct.getAnchorX() + WorldSetting.BLOCK_CENTER_OFFSET;
        double centerZ = layoutLotStruct.getAnchorZ() + WorldSetting.BLOCK_CENTER_OFFSET;
        long chunkCoordinate = gridInstance.getActiveChunkCoordinate();

        frameTransformStruct.setChartToFrame(
                surfacePointStruct, toCenter(Coordinate2Long.unpackX(chunkCoordinate)),
                toCenter(Coordinate2Long.unpackY(chunkCoordinate)), layoutPlanStruct.getReferenceX(),
                layoutPlanStruct.getReferenceZ());

        this.anchorX = (long) Math.floor(frameTransformStruct.unmapX(centerX, centerZ));
        this.anchorZ = (long) Math.floor(frameTransformStruct.unmapZ(centerX, centerZ));
        this.turns = layoutLotStruct.getQuarterTurns() + frameTransformStruct.getTurns();
    }

    // Lay \\

    private boolean layBlock(int block) {

        WorldHandle worldHandle = gridInstance.getWorldHandle();
        ConstructHandle constructHandle = layoutLotStruct.getConstructHandle();
        int offsetX = constructHandle.getBlockOffsetX()[block];
        int offsetZ = constructHandle.getBlockOffsetZ()[block];
        long chartX = anchorX + ConstructPlacementUtility.rotateX(offsetX, offsetZ, turns);
        long chartZ = anchorZ + ConstructPlacementUtility.rotateZ(offsetX, offsetZ, turns);
        int worldY = layoutLotStruct.getAnchorY() + constructHandle.getBlockOffsetY()[block];
        ChunkInstance chunkInstance = worldStreamManager.getChunkInstance(WorldWrapUtility.wrapAroundWorld(
                worldHandle, Coordinate2Long.pack(
                        (int) Math.floorDiv(chartX, (long) EngineSetting.CHUNK_SIZE),
                        (int) Math.floorDiv(chartZ, (long) EngineSetting.CHUNK_SIZE))));

        if (chunkInstance == null || worldY < 1 || worldY + 1 >= EngineSetting.WORLD_HEIGHT_BLOCKS
                || !chunkInstance.getChunkDataSyncContainer().hasData(ChunkData.ITEM_STAND_DATA))
            return false;

        int localX = (int) Math.floorMod(chartX, (long) EngineSetting.CHUNK_SIZE);
        int localZ = (int) Math.floorMod(chartZ, (long) EngineSetting.CHUNK_SIZE);
        int subChunkY = worldY / EngineSetting.CHUNK_SIZE;
        int packedXYZ = Coordinate3Int.pack(localX, worldY % EngineSetting.CHUNK_SIZE, localZ);
        short blockID = ConstructPlacementUtility.resolveBlockID(
                layoutPlanStruct.getArchitectureHandle(), constructHandle.getBlockSlotIDs()[block],
                constructHandle.getBlockIDs()[block]);
        boolean down = constructDamageStruct.isBlockDown(block, day);
        boolean littered = constructDamageStruct.isBlockLittered(block, day);
        boolean standing = !isAir(chunkInstance, localX, worldY, localZ);

        if (standing != down && (standing || littered) || !isAir(chunkInstance, localX, worldY + 1, localZ)
                || standing && chunkInstance.getSubChunk(subChunkY).getBlock(packedXYZ) != blockID
                || saveManager.isEdited(chunkInstance, subChunkY, packedXYZ))
            return false;

        if (!littered)
            clearRubble(chunkInstance, blockID, localX, worldY, localZ);

        if (standing != down)
            return false;

        if (down)
            blockPlacementSystem.layCell(
                    chunkInstance, subChunkY, packedXYZ, airBlockID,
                    GeometrySetting.SUB_BLOCK_MASK_EMPTY, WorldSetting.DEFAULT_BLOCK_ORIENTATION,
                    WorldSetting.COVERAGE_NONE);
        else
            blockPlacementSystem.layCell(
                    chunkInstance, subChunkY, packedXYZ, blockID,
                    ConstructPlacementUtility.rotateMask(
                            constructHandle.getBlockMasks()[block] & GeometrySetting.SUB_BLOCK_MASK_FULL, turns),
                    ConstructPlacementUtility.rotateOrientation(
                            constructHandle.getBlockOrientations()[block], turns),
                    constructHandle.getBlockCoverages()[block]);

        if (littered)
            layRubble(chunkInstance, blockID, localX, worldY, localZ);

        return true;
    }

    // Rubble \\

    private void layRubble(ChunkInstance chunkInstance, short blockID, int localX, int worldY, int localZ) {

        if (!blockManager.getBlockHandleFromBlockID(blockID).hasPiece())
            return;

        worldItemPlacementStruct.set(
                chunkInstance.getCoordinate(), resolveRest(chunkInstance, localX, worldY, localZ));
        worldItemPlacementSystem.placeFurniture(
                worldItemPlacementStruct, itemDefinitionManager.getBlockPieceHandle(blockID),
                LootSetting.LOOT_TABLE_NONE);
    }

    private void clearRubble(ChunkInstance chunkInstance, short blockID, int localX, int worldY, int localZ) {

        if (!blockManager.getBlockHandleFromBlockID(blockID).hasPiece())
            return;

        long rest = resolveRest(chunkInstance, localX, worldY, localZ);
        ItemDefinitionHandle itemDefinitionHandle = itemDefinitionManager.getBlockPieceHandle(blockID);
        ObjectArrayList<WorldItemInstance> items = chunkInstance.getWorldItemInstancePaletteHandle().getItems();

        for (int i = 0; i < items.size(); i++) {

            WorldItemInstance worldItemInstance = items.get(i);

            if (worldItemInstance.getPackedPosition() != rest
                    || worldItemInstance.getOrigin() == WorldItemOrigin.PLACED
                    || worldItemInstance.getItemDefinitionHandle() != itemDefinitionHandle)
                continue;

            worldItemPlacementSystem.removeItem(chunkInstance, worldItemInstance);
            return;
        }
    }

    private long resolveRest(ChunkInstance chunkInstance, int localX, int worldY, int localZ) {

        int restY = worldY;

        while (restY > 1 && isAir(chunkInstance, localX, restY - 1, localZ))
            restY--;

        return Coordinate4Long.pack(
                localX * EngineSetting.SUB_VOXEL_RESOLUTION, restY * EngineSetting.SUB_VOXEL_RESOLUTION,
                localZ * EngineSetting.SUB_VOXEL_RESOLUTION, WorldSetting.DEFAULT_BLOCK_ORIENTATION);
    }

    private static boolean isAir(ChunkInstance chunkInstance, int localX, int worldY, int localZ) {
        return chunkInstance.getSubChunk(worldY / EngineSetting.CHUNK_SIZE).isAir(
                Coordinate3Int.pack(localX, worldY % EngineSetting.CHUNK_SIZE, localZ));
    }
}
