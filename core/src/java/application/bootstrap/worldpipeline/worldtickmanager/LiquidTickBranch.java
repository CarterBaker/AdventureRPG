package application.bootstrap.worldpipeline.worldtickmanager;

import application.bootstrap.oceanpipeline.OceanSetting;
import application.bootstrap.oceanpipeline.tidemanager.TideManager;
import application.bootstrap.worldpipeline.WorldSetting;
import application.bootstrap.worldpipeline.block.BlockHandle;
import application.bootstrap.worldpipeline.blockmanager.BlockManager;
import application.bootstrap.worldpipeline.chunk.ChunkData;
import application.bootstrap.worldpipeline.chunk.ChunkDataSyncContainer;
import application.bootstrap.worldpipeline.chunk.ChunkInstance;
import application.bootstrap.worldpipeline.grid.GridInstance;
import application.bootstrap.worldpipeline.gridslot.GridSlotHandle;
import application.bootstrap.worldpipeline.liquidmanager.LiquidManager;
import application.bootstrap.worldpipeline.subchunk.SubChunkInstance;
import application.bootstrap.worldpipeline.world.TickQuadrant;
import application.bootstrap.worldpipeline.worldstreammanager.WorldStreamManager;
import engine.root.BranchPackage;
import engine.root.EngineSetting;
import it.unimi.dsi.fastutil.ints.IntArrayList;
import it.unimi.dsi.fastutil.longs.Long2ObjectLinkedOpenHashMap;
import it.unimi.dsi.fastutil.objects.ObjectArrayList;
import it.unimi.dsi.fastutil.shorts.ShortIterator;
import it.unimi.dsi.fastutil.shorts.ShortOpenHashSet;

public class LiquidTickBranch extends BranchPackage {

    /*
     * Schedules liquid flow over each grid's IMMEDIATE range in quadrant
     * cycles, visiting only subchunks with active liquid. Each chunk ticks
     * under its own lock. Each firing also re-levels nearby ocean chunks whose
     * water lags the live tide. Touched subchunks are queued on
     * SubChunkRebuildBranch rather than rebuilt in the tick: flowing water
     * ahead of the queue, since the player watches it move, and the tide
     * behind it, so a tide sweeping many chunks never stalls a frame.
     */

    // Internal
    private WorldStreamManager worldStreamManager;
    private BlockManager blockManager;
    private LiquidManager liquidManager;
    private TideManager tideManager;
    private SubChunkRebuildBranch subChunkRebuildBranch;

    // Settings
    private int intervalFrames;
    private float tideRangeSquared;

    // State
    private int frameCounter;
    private int quadrantCursor;
    private long[] lastQuadrantTickMillis;

    // Internal \\

    @Override
    protected void create() {

        // Settings
        this.intervalFrames = WorldSetting.LIQUID_TICK_INTERVAL_FRAMES;
        this.tideRangeSquared = OceanSetting.OCEAN_TIDE_RANGE_CHUNKS * OceanSetting.OCEAN_TIDE_RANGE_CHUNKS;

        // State
        this.frameCounter = WorldSetting.LIQUID_TICK_PHASE_FRAMES;
        this.quadrantCursor = 0;
        this.lastQuadrantTickMillis = new long[TickQuadrant.VALUES.length];
    }

    @Override
    protected void get() {

        // Internal
        this.worldStreamManager = get(WorldStreamManager.class);
        this.blockManager = get(BlockManager.class);
        this.liquidManager = get(LiquidManager.class);
        this.tideManager = get(TideManager.class);
        this.subChunkRebuildBranch = get(SubChunkRebuildBranch.class);
    }

    // Schedule \\

    public boolean advance() {

        frameCounter++;

        if (frameCounter < intervalFrames)
            return false;

        frameCounter = 0;

        return true;
    }

    // Tick \\

    public void tick() {

        liquidManager.retryDeferredWakes();
        tickTide();

        TickQuadrant quadrant = TickQuadrant.VALUES[quadrantCursor];

        quadrantCursor = (quadrantCursor + 1) % TickQuadrant.VALUES.length;

        long now = internal.getTime();
        long lastTick = lastQuadrantTickMillis[quadrant.ordinal()];

        lastQuadrantTickMillis[quadrant.ordinal()] = now;

        if (lastTick == 0L)
            return;

        float delta = (now - lastTick) / EngineSetting.MILLIS_PER_SECOND_FLOAT;

        ObjectArrayList<GridInstance> grids = worldStreamManager.getGrids();
        Object[] elements = grids.elements();
        int size = grids.size();

        for (int i = 0; i < size; i++)
            tickGrid((GridInstance) elements[i], delta, quadrant);
    }

    private void tickGrid(GridInstance gridInstance, float delta, TickQuadrant quadrant) {

        long[] loadOrder = gridInstance.getLoadOrder();
        int immediateSlotCount = gridInstance.getImmediateSlotCount();
        Long2ObjectLinkedOpenHashMap<ChunkInstance> activeChunks = gridInstance.getActiveChunks();

        for (int i = 0; i < immediateSlotCount; i++) {

            long chunkCoordinate = gridInstance.getChunkCoordinateForSlot(loadOrder[i]);

            if (TickQuadrant.fromChunkCoordinate(chunkCoordinate) != quadrant)
                continue;

            ChunkInstance chunkInstance = activeChunks.get(chunkCoordinate);

            if (chunkInstance != null)
                tickChunk(chunkInstance, delta);
        }
    }

    private void tickChunk(ChunkInstance chunkInstance, float delta) {

        ChunkDataSyncContainer chunkDataSyncContainer = chunkInstance.getChunkDataSyncContainer();

        if (!chunkDataSyncContainer.tryAcquire())
            return;

        liquidManager.beginChunkTick(chunkInstance);

        try {
            SubChunkInstance[] subChunks = chunkInstance.getSubChunks();

            for (int i = 0; i < subChunks.length; i++)
                tickSubChunk(chunkInstance, subChunks[i], delta);

            queueTouched(true);
        } finally {
            liquidManager.endChunkTick();
            chunkDataSyncContainer.release();
        }
    }

    private void tickSubChunk(ChunkInstance chunkInstance, SubChunkInstance subChunkInstance, float delta) {

        if (!subChunkInstance.hasActiveLiquid())
            return;

        subChunkInstance.addLiquidFlowTime(delta);

        if (subChunkInstance.getLiquidFlowAccumulator() < resolveFlowInterval(subChunkInstance))
            return;

        subChunkInstance.resetLiquidFlowAccumulator();
        liquidManager.flow(chunkInstance, subChunkInstance);
    }

    // Tide \\

    private void tickTide() {

        int surfaceLevels = tideManager.getSurfaceLevels();
        int budget = OceanSetting.OCEAN_TIDE_CHUNKS_PER_TICK;

        ObjectArrayList<GridInstance> grids = worldStreamManager.getGrids();
        Object[] elements = grids.elements();
        int size = grids.size();

        for (int i = 0; i < size && budget > 0; i++)
            budget = tideGrid((GridInstance) elements[i], surfaceLevels, budget);
    }

    private int tideGrid(GridInstance gridInstance, int surfaceLevels, int budget) {

        long[] loadOrder = gridInstance.getLoadOrder();
        int totalSlots = gridInstance.getTotalSlots();
        Long2ObjectLinkedOpenHashMap<ChunkInstance> activeChunks = gridInstance.getActiveChunks();

        for (int i = 0; i < totalSlots && budget > 0; i++) {

            GridSlotHandle gridSlotHandle = gridInstance.getGridSlot(loadOrder[i]);

            if (gridSlotHandle.getChunkDistanceFromCenter() > tideRangeSquared)
                break;

            ChunkInstance chunkInstance = activeChunks.get(gridInstance.getChunkCoordinateForSlot(loadOrder[i]));

            if (chunkInstance != null && chunkInstance.getTideSurfaceLevels() != surfaceLevels
                    && tideChunk(chunkInstance, surfaceLevels))
                budget--;
        }

        return budget;
    }

    private boolean tideChunk(ChunkInstance chunkInstance, int surfaceLevels) {

        ChunkDataSyncContainer chunkDataSyncContainer = chunkInstance.getChunkDataSyncContainer();

        if (!chunkDataSyncContainer.tryAcquire())
            return false;

        boolean tidal = false;

        liquidManager.beginChunkTick(chunkInstance);

        try {
            if (chunkDataSyncContainer.getData()[ChunkData.GENERATION_DATA.index]
                    && chunkInstance.getTideSurfaceLevels() != surfaceLevels) {
                tidal = liquidManager.tide(chunkInstance, surfaceLevels);
                queueTouched(false);
            }
        } finally {
            liquidManager.endChunkTick();
            chunkDataSyncContainer.release();
        }

        return tidal;
    }

    // Rebuild \\

    private void queueTouched(boolean urgent) {

        ObjectArrayList<ChunkInstance> touchedChunks = liquidManager.getTouchedChunks();
        IntArrayList touchedSubChunkY = liquidManager.getTouchedSubChunkY();

        for (int i = 0; i < touchedChunks.size(); i++) {

            long subChunkBit = SubChunkRebuildBranch.toSubChunkBit(touchedSubChunkY.getInt(i));

            if (urgent)
                subChunkRebuildBranch.queueUrgentRebuild(touchedChunks.get(i), subChunkBit);
            else
                subChunkRebuildBranch.queueRebuild(touchedChunks.get(i), subChunkBit);
        }
    }

    private float resolveFlowInterval(SubChunkInstance subChunkInstance) {

        ShortOpenHashSet liquidBlockIDs = subChunkInstance.getContainedLiquidBlockIDs();
        float fastestInterval = Float.MAX_VALUE;

        ShortIterator iterator = liquidBlockIDs.iterator();

        while (iterator.hasNext()) {

            BlockHandle blockHandle = blockManager.getBlockHandleFromBlockID(iterator.nextShort());

            float interval = Math.max(
                    WorldSetting.LIQUID_FLOW_INTERVAL_MIN_SECONDS,
                    Math.min(
                            WorldSetting.LIQUID_FLOW_INTERVAL_MAX_SECONDS,
                            blockHandle.getViscosity() * WorldSetting.LIQUID_VISCOSITY_TO_FLOW_SECONDS));

            if (interval < fastestInterval)
                fastestInterval = interval;
        }

        return fastestInterval;
    }
}