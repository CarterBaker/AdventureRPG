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
import application.bootstrap.worldpipeline.construct.ConstructHandle;
import application.bootstrap.worldpipeline.construct.ConstructPartStruct;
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
import it.unimi.dsi.fastutil.objects.ObjectArrayList;

class ConstructStormWatchBranch extends BranchPackage {

    /*
     * Keeps the settlements standing around the players as the weather has them while they are watched, for
     * ConstructManager. Once a game hour a pass runs over every lot within STORM_WATCH_REACH_BLOCKS of a player, one
     * lot a frame, finding the blocks ConstructWeatheringBranch has down now and not at the last pass, or mended since,
     * and lays them into the loaded chunks one by one, STORM_CELLS_PER_FRAME to a frame: a block brought down is taken
     * out and its piece laid at its foot, one mended is set back as it was built and its piece picked up. Nothing else
     * of the chunk is touched, so whoever lives there and whatever stands there stays. A cell a player has changed is
     * left as it is, and nothing here is saved: a chunk loaded later is stamped as the weather has it then.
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
    private ConstructWeatheringBranch constructWeatheringBranch;

    // Pass
    private long watchedHour;
    private double laidDay;
    private double day;
    private int gridIndex;
    private int layoutIndex;
    private int lotIndex;
    private GridInstance gridInstance;
    private ObjectArrayList<LayoutPlanStruct> layouts;
    private IntArrayList changedBlocks;

    // Lot
    private LayoutPlanStruct layoutPlanStruct;
    private LayoutLotStruct layoutLotStruct;
    private long anchorX;
    private long anchorZ;
    private int turns;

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
        this.layouts = new ObjectArrayList<>();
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
        this.constructWeatheringBranch = get(ConstructWeatheringBranch.class);
    }

    // Watch \\

    void watch() {

        int hoursPerDay = clockManager.getCalendarHandle().getHoursPerDay();
        long hour = (long) Math.floor(clockManager.getCalendarDay() * hoursPerDay);

        if (watchedHour == Long.MIN_VALUE) {
            this.watchedHour = hour;
            this.laidDay = (double) hour / hoursPerDay;
            this.gridIndex = EngineSetting.INDEX_NOT_FOUND;
        }

        if (hour != watchedHour)
            beginPass(hour, (double) hour / hoursPerDay);

        if (gridIndex == EngineSetting.INDEX_NOT_FOUND)
            return;

        if (changedBlocks.isEmpty())
            advancePass();

        for (int laid = 0; laid < WorldSetting.STORM_CELLS_PER_FRAME && !changedBlocks.isEmpty(); laid++)
            layBlock(changedBlocks.popInt());
    }

    private void beginPass(long hour, double hourDay) {

        this.watchedHour = hour;
        this.day = hourDay;
        this.gridIndex = 0;
        this.layoutIndex = 0;
        this.lotIndex = 0;
        this.gridInstance = null;
        layouts.clear();
        changedBlocks.clear();
    }

    private void advancePass() {

        if (gridInstance == null && !beginGrid())
            return;

        if (layoutIndex >= layouts.size()) {
            this.gridInstance = null;
            this.gridIndex++;
            return;
        }

        LayoutLotStruct[] lots = layouts.get(layoutIndex).getLots();

        if (lotIndex >= lots.length) {
            this.layoutIndex++;
            this.lotIndex = 0;
            return;
        }

        beginLot(layouts.get(layoutIndex), lots[lotIndex++]);
    }

    private boolean beginGrid() {

        ObjectArrayList<GridInstance> grids = worldStreamManager.getGrids();

        if (gridIndex >= grids.size()) {
            this.laidDay = day;
            this.gridIndex = EngineSetting.INDEX_NOT_FOUND;
            return false;
        }

        this.gridInstance = grids.get(gridIndex);
        this.layoutIndex = 0;
        this.lotIndex = 0;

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

    private void beginLot(LayoutPlanStruct layoutPlanStruct, LayoutLotStruct layoutLotStruct) {

        readHome();

        if (!layoutLotStruct.covers(surfacePointStruct.getCanonicalX(), surfacePointStruct.getCanonicalZ(),
                WorldSetting.STORM_WATCH_REACH_BLOCKS))
            return;

        this.layoutPlanStruct = layoutPlanStruct;
        this.layoutLotStruct = layoutLotStruct;

        ConstructHandle constructHandle = layoutLotStruct.getConstructHandle();
        ConstructPartStruct[] parts = constructHandle.getParts();

        collectChanged(0, constructHandle.getCertainBlockCount());

        for (int part = 0; part < parts.length; part++)
            if (ConstructPlacementUtility.isPartLaid(constructHandle, part,
                    gridInstance.getWorldHandle().getSeed(), layoutLotStruct.getAnchorX(),
                    layoutLotStruct.getAnchorZ()))
                collectChanged(parts[part].getFirstBlock(), parts[part].getEndBlock());

        if (!changedBlocks.isEmpty())
            place();
    }

    private void collectChanged(int firstBlock, int endBlock) {
        for (int block = firstBlock; block < endBlock; block++)
            if (resolveBlockID(block) != EngineSetting.REGISTRY_RESERVED_ID
                    && isBroken(block, day) != isBroken(block, laidDay))
                changedBlocks.add(block);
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

    private boolean isBroken(int block, double brokenDay) {
        return constructWeatheringBranch.isBroken(
                gridInstance.getWorldHandle(), layoutLotStruct.getAnchorX(), layoutLotStruct.getAnchorZ(), block,
                blockManager.getBlockHandleFromBlockID(resolveBlockID(block)).getDurability(), brokenDay);
    }

    private short resolveBlockID(int block) {
        return ConstructPlacementUtility.resolveBlockID(
                layoutPlanStruct.getArchitectureHandle(),
                layoutLotStruct.getConstructHandle().getBlockSlotIDs()[block],
                layoutLotStruct.getConstructHandle().getBlockIDs()[block]);
    }

    // Lay \\

    private void layBlock(int block) {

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
            return;

        int localX = (int) Math.floorMod(chartX, (long) EngineSetting.CHUNK_SIZE);
        int localZ = (int) Math.floorMod(chartZ, (long) EngineSetting.CHUNK_SIZE);
        int packedXYZ = Coordinate3Int.pack(localX, worldY % EngineSetting.CHUNK_SIZE, localZ);
        short blockID = resolveBlockID(block);
        short standingBlockID = readBlock(chunkInstance, localX, worldY, localZ);
        boolean broken = isBroken(block, day);

        if (readBlock(chunkInstance, localX, worldY + 1, localZ) != EngineSetting.REGISTRY_RESERVED_ID
                || standingBlockID != (broken ? blockID : EngineSetting.REGISTRY_RESERVED_ID)
                || saveManager.isEdited(chunkInstance, worldY / EngineSetting.CHUNK_SIZE, packedXYZ))
            return;

        if (broken) {
            blockPlacementSystem.layCell(
                    chunkInstance, worldY / EngineSetting.CHUNK_SIZE, packedXYZ, EngineSetting.REGISTRY_RESERVED_ID,
                    GeometrySetting.SUB_BLOCK_MASK_EMPTY, WorldSetting.DEFAULT_BLOCK_ORIENTATION,
                    WorldSetting.COVERAGE_NONE);
            layRubble(chunkInstance, blockID, localX, worldY, localZ);
            return;
        }

        clearRubble(chunkInstance, blockID, localX, worldY, localZ);
        blockPlacementSystem.layCell(
                chunkInstance, worldY / EngineSetting.CHUNK_SIZE, packedXYZ, blockID,
                ConstructPlacementUtility.rotateMask(
                        constructHandle.getBlockMasks()[block] & GeometrySetting.SUB_BLOCK_MASK_FULL, turns),
                ConstructPlacementUtility.rotateOrientation(constructHandle.getBlockOrientations()[block], turns),
                constructHandle.getBlockCoverages()[block]);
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

        int groundY = worldY - 1;

        while (groundY > 0
                && readBlock(chunkInstance, localX, groundY, localZ) == EngineSetting.REGISTRY_RESERVED_ID)
            groundY--;

        return Coordinate4Long.pack(
                localX * EngineSetting.SUB_VOXEL_RESOLUTION, (groundY + 1) * EngineSetting.SUB_VOXEL_RESOLUTION,
                localZ * EngineSetting.SUB_VOXEL_RESOLUTION, WorldSetting.DEFAULT_BLOCK_ORIENTATION);
    }

    private static short readBlock(ChunkInstance chunkInstance, int localX, int worldY, int localZ) {
        return chunkInstance.getSubChunk(worldY / EngineSetting.CHUNK_SIZE)
                .getBlock(localX, worldY % EngineSetting.CHUNK_SIZE, localZ);
    }
}
