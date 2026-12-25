package application.bootstrap.worldpipeline.worldtickmanager;

import application.bootstrap.calendarpipeline.clockmanager.ClockManager;
import application.bootstrap.geometrypipeline.GeometrySetting;
import application.bootstrap.lightingpipeline.naturallightmanager.SunWarmthSystem;
import application.bootstrap.physicspipeline.util.SubBlockSampleUtility;
import application.bootstrap.savepipeline.savemanager.SaveManager;
import application.bootstrap.weatherpipeline.weatherpatternmanager.WeatherPatternManager;
import application.bootstrap.worldpipeline.WorldSetting;
import application.bootstrap.worldpipeline.block.BlockHandle;
import application.bootstrap.worldpipeline.blockmanager.BlockManager;
import application.bootstrap.worldpipeline.blockmanager.BlockPlacementSystem;
import application.bootstrap.worldpipeline.chunk.ChunkData;
import application.bootstrap.worldpipeline.chunk.ChunkDataSyncContainer;
import application.bootstrap.worldpipeline.chunk.ChunkInstance;
import application.bootstrap.worldpipeline.grid.GridInstance;
import application.bootstrap.worldpipeline.subchunk.SubChunkInstance;
import application.bootstrap.worldpipeline.util.BiomeFieldUtility;
import application.bootstrap.worldpipeline.util.ChunkCoordinateUtility;
import application.bootstrap.worldpipeline.util.SubBlockUtility;
import application.bootstrap.worldpipeline.world.TickQuadrant;
import application.bootstrap.worldpipeline.world.WorldPositionStruct;
import application.bootstrap.worldpipeline.worldstreammanager.WorldStreamManager;
import engine.root.BranchPackage;
import engine.root.EngineSetting;
import engine.util.mathematics.extras.Coordinate3Int;
import engine.util.mathematics.extras.Direction3Vector;
import engine.util.mathematics.vectors.Vector3;
import it.unimi.dsi.fastutil.longs.Long2ObjectLinkedOpenHashMap;
import it.unimi.dsi.fastutil.objects.ObjectArrayList;

class MeltTickBranch extends BranchPackage {

    /*
     * Melts the blocks that melt, an eighth at a time from the top, by the
     * warmth of the air where they stand and of the sun that reaches them, so
     * one in the shade outlasts one in the open. Chunks near each grid's focal
     * entity are visited in quadrant cycles, only subchunks holding such a
     * block are read, and each visit reads one part in several of their cells,
     * so a castle of snow costs no more than a lump. A cell melts for the time
     * since its part was last read or since it was last changed, whichever is
     * later, so one nobody was near melts as it is met again, for what the
     * climate held over the days between. Every change is recorded as an edit,
     * and a tick stops at its share of them, leaving the rest their time.
     */

    // Internal
    private WorldStreamManager worldStreamManager;
    private BlockManager blockManager;
    private BlockPlacementSystem blockPlacementSystem;
    private WeatherPatternManager weatherPatternManager;
    private SunWarmthSystem sunWarmthSystem;
    private ClockManager clockManager;
    private SaveManager saveManager;
    private SubChunkRebuildBranch subChunkRebuildBranch;

    // State
    private int frameCounter;
    private int visit;
    private int edits;
    private double today;

    // Scratch
    private WorldPositionStruct worldPositionStruct;

    // Internal \\

    @Override
    protected void create() {

        // State
        this.frameCounter = WorldSetting.MELT_TICK_PHASE_FRAMES;

        // Scratch
        this.worldPositionStruct = new WorldPositionStruct();
    }

    @Override
    protected void get() {

        // Internal
        this.worldStreamManager = get(WorldStreamManager.class);
        this.blockManager = get(BlockManager.class);
        this.blockPlacementSystem = get(BlockPlacementSystem.class);
        this.weatherPatternManager = get(WeatherPatternManager.class);
        this.sunWarmthSystem = get(SunWarmthSystem.class);
        this.clockManager = get(ClockManager.class);
        this.saveManager = get(SaveManager.class);
        this.subChunkRebuildBranch = get(SubChunkRebuildBranch.class);
    }

    // Schedule \\

    boolean advance() {

        frameCounter++;

        if (frameCounter < WorldSetting.MELT_TICK_INTERVAL_FRAMES)
            return false;

        frameCounter = 0;

        return true;
    }

    // Tick \\

    void tick() {

        TickQuadrant tickQuadrant = TickQuadrant.VALUES[visit % TickQuadrant.VALUES.length];
        int phase = visit / TickQuadrant.VALUES.length;
        ObjectArrayList<GridInstance> gridInstances = worldStreamManager.getGrids();

        this.visit = (visit + 1) % (TickQuadrant.VALUES.length * WorldSetting.MELT_PHASES);
        this.edits = 0;
        this.today = clockManager.getCalendarDay();

        for (int i = 0; i < gridInstances.size(); i++)
            tickGrid(gridInstances.get(i), tickQuadrant, phase);
    }

    private void tickGrid(GridInstance gridInstance, TickQuadrant tickQuadrant, int phase) {

        long[] loadOrder = gridInstance.getLoadOrder();
        int immediateSlotCount = gridInstance.getImmediateSlotCount();
        Long2ObjectLinkedOpenHashMap<ChunkInstance> activeChunks = gridInstance.getActiveChunks();

        for (int i = 0; i < immediateSlotCount && edits < WorldSetting.MELT_EDITS_PER_TICK; i++) {

            long chunkCoordinate = gridInstance.getChunkCoordinateForSlot(loadOrder[i]);

            if (TickQuadrant.fromChunkCoordinate(chunkCoordinate) != tickQuadrant)
                continue;

            ChunkInstance chunkInstance = activeChunks.get(chunkCoordinate);

            if (chunkInstance != null)
                tickChunk(gridInstance, chunkInstance, phase);
        }
    }

    private void tickChunk(GridInstance gridInstance, ChunkInstance chunkInstance, int phase) {

        ChunkDataSyncContainer chunkDataSyncContainer = chunkInstance.getChunkDataSyncContainer();

        if (!chunkDataSyncContainer.tryAcquire())
            return;

        try {

            if (!chunkDataSyncContainer.getData()[ChunkData.GENERATION_DATA.index])
                return;

            SubChunkInstance[] subChunkInstances = chunkInstance.getSubChunks();

            for (int subChunkY = 0; subChunkY < subChunkInstances.length; subChunkY++)
                if (subChunkInstances[subChunkY].isMelting())
                    tickSubChunk(gridInstance, chunkInstance, subChunkY, phase);
        } finally {
            chunkDataSyncContainer.release();
        }
    }

    private void tickSubChunk(GridInstance gridInstance, ChunkInstance chunkInstance, int subChunkY, int phase) {

        SubChunkInstance subChunkInstance = chunkInstance.getSubChunk(subChunkY);
        double lastDay = subChunkInstance.getMeltDay(phase);

        for (int index = phase; index < WorldSetting.CHUNK_BLOCK_COUNT; index += WorldSetting.MELT_PHASES) {

            if (edits >= WorldSetting.MELT_EDITS_PER_TICK)
                return;

            int packedXYZ = ChunkCoordinateUtility.getBlockCoordinate(index);
            BlockHandle blockHandle =
                    blockManager.getBlockHandleFromBlockID(subChunkInstance.getBlock(packedXYZ));

            if (blockHandle.melts())
                tickCell(gridInstance, chunkInstance, subChunkY, packedXYZ, blockHandle, lastDay);
        }

        subChunkInstance.setMeltDay(phase, today);
    }

    // Cell \\

    private void tickCell(
            GridInstance gridInstance,
            ChunkInstance chunkInstance,
            int subChunkY,
            int packedXYZ,
            BlockHandle blockHandle,
            double lastDay) {

        double days = today - Math.max(
                lastDay, saveManager.getEditDay(chunkInstance, subChunkY, packedXYZ));

        if (days <= 0.0 || !isBare(chunkInstance, subChunkY, packedXYZ))
            return;

        Vector3 position = worldPositionStruct.getPosition();

        worldPositionStruct.setChunkCoordinate(chunkInstance.getCoordinate());
        position.set(
                Coordinate3Int.unpackX(packedXYZ) + EngineSetting.CELL_CENTER_OFFSET,
                subChunkY * EngineSetting.CHUNK_SIZE + Coordinate3Int.unpackY(packedXYZ) + 1f
                + EngineSetting.SUB_VOXEL_SIZE,
                Coordinate3Int.unpackZ(packedXYZ) + EngineSetting.CELL_CENTER_OFFSET);

        double degreeDays = days > WorldSetting.MELT_AWAY_DAYS
                ? resolveAwayDegreeDays(gridInstance, blockHandle, days)
                : resolveDegreeDays(gridInstance, blockHandle, days);
        double melted = degreeDays * blockHandle.getMeltRate();
        int octants = (int) Math.min(GeometrySetting.SUB_BLOCK_OCTANT_COUNT, melted
                + BiomeFieldUtility.hash01(BiomeFieldUtility.hashCell(
                chunkInstance.getCoordinate() ^ WorldSetting.MELT_SALT, packedXYZ + subChunkY,
                (int) Double.doubleToLongBits(today))));

        if (octants > 0)
            melt(chunkInstance, subChunkY, packedXYZ, octants);
    }

    private boolean isBare(ChunkInstance chunkInstance, int subChunkY, int packedXYZ) {

        if (chunkInstance.getSubChunk(subChunkY).getSubBlockMask(packedXYZ) != GeometrySetting.SUB_BLOCK_MASK_FULL)
            return true;

        int subX = Coordinate3Int.unpackX(packedXYZ) * EngineSetting.SUB_BLOCK_DIVISIONS;
        int subY = (subChunkY * EngineSetting.CHUNK_SIZE + Coordinate3Int.unpackY(packedXYZ))
                * EngineSetting.SUB_BLOCK_DIVISIONS;
        int subZ = Coordinate3Int.unpackZ(packedXYZ) * EngineSetting.SUB_BLOCK_DIVISIONS;

        for (Direction3Vector direction3Vector : Direction3Vector.VALUES)
            if (!SubBlockSampleUtility.isSolid(
                    worldStreamManager, blockManager, chunkInstance.getCoordinate(),
                    subX + toFront(direction3Vector.x),
                    subY + toFront(direction3Vector.y),
                    subZ + toFront(direction3Vector.z)))
                return true;

        return false;
    }

    private int toFront(int step) {
        return step > 0 ? EngineSetting.SUB_BLOCK_DIVISIONS : step;
    }

    // Warmth \\

    private double resolveDegreeDays(GridInstance gridInstance, BlockHandle blockHandle, double days) {

        float temperature = weatherPatternManager.resolveTemperatureAt(gridInstance, worldPositionStruct)
                + sunWarmthSystem.resolveWarmth(
                gridInstance, worldPositionStruct.getChunkCoordinate(), worldPositionStruct.getPosition());

        return Math.max(0f, temperature - blockHandle.getMeltTemperature()) * days;
    }

    private double resolveAwayDegreeDays(GridInstance gridInstance, BlockHandle blockHandle, double days) {

        double degreeDays = 0.0;
        double sampleDays = days / WorldSetting.MELT_AWAY_SAMPLES;
        float warmth = sunWarmthSystem.resolveMeanWarmth(gridInstance.getWorldHandle());

        for (int i = 0; i < WorldSetting.MELT_AWAY_SAMPLES; i++)
            degreeDays += Math.max(0f, weatherPatternManager.resolveMeanTemperatureAt(
                    gridInstance, worldPositionStruct, today - (i + EngineSetting.HALF) * sampleDays)
                    + warmth - blockHandle.getMeltTemperature()) * sampleDays;

        return degreeDays;
    }

    // Melt \\

    private void melt(ChunkInstance chunkInstance, int subChunkY, int packedXYZ, int octants) {

        int mask = chunkInstance.getSubChunk(subChunkY).getSubBlockMask(packedXYZ);

        for (int i = 0; i < octants && mask != GeometrySetting.SUB_BLOCK_MASK_EMPTY; i++)
            mask &= ~SubBlockUtility.getOctantBit(findTopOctant(mask, packedXYZ + i));

        blockPlacementSystem.meltCell(chunkInstance, subChunkY, packedXYZ, mask);
        queueRebuilds(chunkInstance, subChunkY, packedXYZ);
        edits++;
    }

    private int findTopOctant(int mask, int turn) {

        int layerMask = mask & SubBlockUtility.layerMask(1);
        int layer = layerMask == GeometrySetting.SUB_BLOCK_MASK_EMPTY ? mask : layerMask;
        int octant = turn % GeometrySetting.SUB_BLOCK_OCTANT_COUNT;

        while (!SubBlockUtility.hasOctant(layer, octant))
            octant = (octant + 1) % GeometrySetting.SUB_BLOCK_OCTANT_COUNT;

        return octant;
    }

    private void queueRebuilds(ChunkInstance chunkInstance, int subChunkY, int packedXYZ) {

        long subChunkBits = SubChunkRebuildBranch.toSubChunkBit(subChunkY);

        if (ChunkCoordinateUtility.isAtEdge(packedXYZ, Direction3Vector.DOWN) && subChunkY > 0)
            subChunkBits |= SubChunkRebuildBranch.toSubChunkBit(subChunkY - 1);

        if (ChunkCoordinateUtility.isAtEdge(packedXYZ, Direction3Vector.UP)
                && subChunkY < EngineSetting.WORLD_HEIGHT - 1)
            subChunkBits |= SubChunkRebuildBranch.toSubChunkBit(subChunkY + 1);

        subChunkRebuildBranch.queueRebuild(chunkInstance, subChunkBits);

        for (Direction3Vector direction3Vector : Direction3Vector.LATERAL) {

            if (!ChunkCoordinateUtility.isAtEdge(packedXYZ, direction3Vector))
                continue;

            ChunkInstance neighbourChunkInstance =
                    chunkInstance.getChunkNeighbors().getNeighborChunk(direction3Vector.to2D().index);

            if (neighbourChunkInstance != null)
                subChunkRebuildBranch.queueRebuild(neighbourChunkInstance, subChunkBits);
        }
    }
}
