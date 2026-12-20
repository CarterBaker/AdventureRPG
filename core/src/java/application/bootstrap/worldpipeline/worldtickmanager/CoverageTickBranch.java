package application.bootstrap.worldpipeline.worldtickmanager;

import application.bootstrap.geometrypipeline.dynamicgeometrymanager.DynamicGeometryType;
import application.bootstrap.worldpipeline.WorldSetting;
import application.bootstrap.worldpipeline.blockmanager.BlockManager;
import application.bootstrap.worldpipeline.chunk.ChunkData;
import application.bootstrap.worldpipeline.chunk.ChunkDataSyncContainer;
import application.bootstrap.worldpipeline.chunk.ChunkInstance;
import application.bootstrap.worldpipeline.covering.CoveringHandle;
import application.bootstrap.worldpipeline.coveringmanager.CoveringManager;
import application.bootstrap.worldpipeline.grid.GridInstance;
import application.bootstrap.worldpipeline.subchunk.SubChunkInstance;
import application.bootstrap.worldpipeline.util.BiomeFieldUtility;
import application.bootstrap.worldpipeline.util.ChunkCoordinateUtility;
import application.bootstrap.worldpipeline.util.CoverageUtility;
import application.bootstrap.worldpipeline.util.SubBlockUtility;
import application.bootstrap.worldpipeline.world.TickQuadrant;
import application.bootstrap.worldpipeline.worldstreammanager.WorldStreamManager;
import engine.root.BranchPackage;
import engine.root.EngineSetting;
import engine.util.mathematics.extras.Coordinate3Int;
import engine.util.mathematics.extras.Direction3Vector;
import it.unimi.dsi.fastutil.longs.Long2ObjectLinkedOpenHashMap;
import it.unimi.dsi.fastutil.objects.ObjectArrayList;

public class CoverageTickBranch extends BranchPackage {

    /*
     * Grows the coverings of each grid's IMMEDIATE range in quadrant cycles,
     * visiting only subchunks that hold coverage and drawing a fixed number
     * of their cells each firing, so growth costs the same however much
     * ground is covered. A drawn cell whose block can no longer host its
     * covering goes bare, one that needs an open top and has a block over it
     * recedes a level, and one that needs moisture and finds no liquid near
     * it, a level above or below included, within its own chunk stands still.
     * Otherwise it may grow a level, and once it reaches its spread level it
     * may seed a bare host beside it, a level up or down included, at the
     * first level. A seed crossing into a neighbouring chunk only lands when
     * that chunk's lock is free. Every chunk ticks under its own lock. A
     * change only marks its subchunk for a rebuild when the cell has a face
     * the mesher could draw the covering on, since a cell boxed in by whole
     * blocks draws nothing either way. Marked subchunks are queued on
     * SubChunkRebuildBranch, which rebuilds them within its own budget, so a
     * tick never stalls a frame however much ground it grows.
     */

    // Internal
    private WorldStreamManager worldStreamManager;
    private BlockManager blockManager;
    private CoveringManager coveringManager;
    private SubChunkRebuildBranch subChunkRebuildBranch;

    // Settings
    private int intervalFrames;
    private int samplesPerSubChunk;
    private int chunkSize;
    private int worldHeight;
    private int generationDataIndex;

    // State
    private int frameCounter;
    private int quadrantCursor;
    private long passCount;

    // Scratch
    private boolean[] touchedSubChunks;
    private boolean[] touchedNeighborSubChunks;

    // Internal \\

    @Override
    protected void create() {

        // Settings
        this.intervalFrames = WorldSetting.COVERAGE_TICK_INTERVAL_FRAMES;
        this.samplesPerSubChunk = WorldSetting.COVERAGE_TICK_SAMPLES_PER_SUBCHUNK;
        this.chunkSize = EngineSetting.CHUNK_SIZE;
        this.worldHeight = EngineSetting.WORLD_HEIGHT;
        this.generationDataIndex = ChunkData.GENERATION_DATA.index;

        // State
        this.frameCounter = WorldSetting.COVERAGE_TICK_PHASE_FRAMES;
        this.quadrantCursor = 0;
        this.passCount = 0L;

        // Scratch
        this.touchedSubChunks = new boolean[worldHeight];
        this.touchedNeighborSubChunks = new boolean[worldHeight];
    }

    @Override
    protected void get() {

        // Internal
        this.worldStreamManager = get(WorldStreamManager.class);
        this.blockManager = get(BlockManager.class);
        this.coveringManager = get(CoveringManager.class);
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

        TickQuadrant quadrant = TickQuadrant.VALUES[quadrantCursor];

        quadrantCursor = (quadrantCursor + 1) % TickQuadrant.VALUES.length;
        passCount++;

        ObjectArrayList<GridInstance> grids = worldStreamManager.getGrids();
        Object[] elements = grids.elements();
        int size = grids.size();

        for (int i = 0; i < size; i++)
            tickGrid((GridInstance) elements[i], quadrant);
    }

    private void tickGrid(GridInstance gridInstance, TickQuadrant quadrant) {

        long[] loadOrder = gridInstance.getLoadOrder();
        int immediateSlotCount = gridInstance.getImmediateSlotCount();
        Long2ObjectLinkedOpenHashMap<ChunkInstance> activeChunks = gridInstance.getActiveChunks();

        for (int i = 0; i < immediateSlotCount; i++) {

            long chunkCoordinate = gridInstance.getChunkCoordinateForSlot(loadOrder[i]);

            if (TickQuadrant.fromChunkCoordinate(chunkCoordinate) != quadrant)
                continue;

            ChunkInstance chunkInstance = activeChunks.get(chunkCoordinate);

            if (chunkInstance != null)
                tickChunk(chunkInstance);
        }
    }

    private void tickChunk(ChunkInstance chunkInstance) {

        ChunkDataSyncContainer chunkDataSyncContainer = chunkInstance.getChunkDataSyncContainer();

        if (!chunkDataSyncContainer.tryAcquire())
            return;

        try {

            if (!chunkDataSyncContainer.getData()[generationDataIndex])
                return;

            SubChunkInstance[] subChunks = chunkInstance.getSubChunks();

            for (int subChunkY = 0; subChunkY < subChunks.length; subChunkY++)
                if (subChunks[subChunkY].hasCoverage())
                    tickSubChunk(chunkInstance, subChunkY);
        } finally {
            chunkDataSyncContainer.release();
        }

        queueTouched(chunkInstance, touchedSubChunks);
    }

    private void tickSubChunk(ChunkInstance chunkInstance, int subChunkY) {

        SubChunkInstance subChunkInstance = chunkInstance.getSubChunk(subChunkY);
        int chunkSalt = (int) (chunkInstance.getCoordinate() ^ (chunkInstance.getCoordinate() >>> Integer.SIZE));

        for (int sample = 0; sample < samplesPerSubChunk; sample++) {

            int index = rollIndex(
                    WorldSetting.COVERAGE_SAMPLE_SALT,
                    sample,
                    chunkSalt + subChunkY,
                    WorldSetting.CHUNK_BLOCK_COUNT);
            int packedXYZ = ChunkCoordinateUtility.getBlockCoordinate(index);
            short coverage = subChunkInstance.getCoverage(packedXYZ);

            if (CoverageUtility.isCovered(coverage))
                tickCell(chunkInstance, subChunkY, packedXYZ, coverage, chunkSalt);
        }
    }

    // Cell \\

    private void tickCell(ChunkInstance chunkInstance, int subChunkY, int packedXYZ, short coverage, int chunkSalt) {

        SubChunkInstance subChunkInstance = chunkInstance.getSubChunk(subChunkY);
        CoveringHandle coveringHandle = coveringManager.getCoveringHandleFromCoverage(coverage);
        int worldY = subChunkY * chunkSize + Coordinate3Int.unpackY(packedXYZ);
        int localX = Coordinate3Int.unpackX(packedXYZ);
        int localZ = Coordinate3Int.unpackZ(packedXYZ);
        int cellIndex = ChunkCoordinateUtility.getIndex(packedXYZ);
        int cellSalt = chunkSalt + worldY;

        if (!coveringHandle.canHost(subChunkInstance.getBlock(packedXYZ))) {
            writeCoverage(chunkInstance, subChunkY, packedXYZ, WorldSetting.COVERAGE_NONE, coveringHandle,
                    touchedSubChunks);
            return;
        }

        if (coveringHandle.requiresOpenTop() && isSmothered(chunkInstance, localX, worldY, localZ)) {
            writeCoverage(
                    chunkInstance, subChunkY, packedXYZ, CoverageUtility.addLevels(coverage, -1), coveringHandle,
                    touchedSubChunks);
            return;
        }

        if (coveringHandle.requiresMoisture()
                && !hasMoisture(chunkInstance, localX, worldY, localZ, coveringHandle.getMoistureRadius()))
            return;

        if (!CoverageUtility.isFull(coverage)
                && roll(WorldSetting.COVERAGE_GROWTH_SALT, cellIndex, cellSalt) < coveringHandle.getGrowthChance())
            writeCoverage(
                    chunkInstance, subChunkY, packedXYZ, CoverageUtility.addLevels(coverage, 1), coveringHandle,
                    touchedSubChunks);

        if (CoverageUtility.getLevel(coverage) >= coveringHandle.getSpreadLevel()
                && roll(WorldSetting.COVERAGE_SPREAD_SALT, cellIndex, cellSalt) < coveringHandle.getSpreadChance())
            spread(chunkInstance, packedXYZ, worldY, coveringHandle, cellIndex, cellSalt);
    }

    private boolean isSmothered(ChunkInstance chunkInstance, int localX, int worldY, int localZ) {

        if (worldY + 1 >= worldHeight * chunkSize)
            return false;

        return blockManager.getGeometryFromBlockID(readBlock(chunkInstance, localX, worldY + 1, localZ))
                != DynamicGeometryType.NONE;
    }

    private boolean hasMoisture(ChunkInstance chunkInstance, int localX, int worldY, int localZ, int radius) {

        int minX = Math.max(localX - radius, 0);
        int maxX = Math.min(localX + radius, chunkSize - 1);
        int minZ = Math.max(localZ - radius, 0);
        int maxZ = Math.min(localZ + radius, chunkSize - 1);

        for (int y = Math.max(worldY - 1, 0); y <= Math.min(worldY + 1, worldHeight * chunkSize - 1); y++)
            for (int z = minZ; z <= maxZ; z++)
                for (int x = minX; x <= maxX; x++)
                    if (blockManager.getGeometryFromBlockID(readBlock(chunkInstance, x, y, z))
                            == DynamicGeometryType.LIQUID)
                        return true;

        return false;
    }

    // Spread \\

    private void spread(
            ChunkInstance chunkInstance,
            int packedXYZ,
            int worldY,
            CoveringHandle coveringHandle,
            int cellIndex,
            int cellSalt) {

        int reach = WorldSetting.COVERAGE_SPREAD_REACH_Y;
        Direction3Vector direction3Vector = Direction3Vector.LATERAL[rollIndex(
                WorldSetting.COVERAGE_SPREAD_DIRECTION_SALT,
                cellIndex,
                cellSalt,
                Direction3Vector.LATERAL.length)];
        int targetY = worldY
                + rollIndex(WorldSetting.COVERAGE_SPREAD_HEIGHT_SALT, cellIndex, cellSalt,
                        reach * EngineSetting.RADIUS_SIDES + 1)
                - reach;

        if (targetY < 0 || targetY >= worldHeight * chunkSize)
            return;

        int lateralXYZ = ChunkCoordinateUtility.getNeighborAndWrap(packedXYZ, direction3Vector);
        short seed = CoverageUtility.pack(coveringHandle.getCoveringID(), 1);

        if (!ChunkCoordinateUtility.isAtEdge(packedXYZ, direction3Vector)) {
            seedCell(chunkInstance, lateralXYZ, targetY, coveringHandle, seed, touchedSubChunks);
            return;
        }

        ChunkInstance neighborChunkInstance =
                chunkInstance.getChunkNeighbors().getNeighborChunk(direction3Vector.to2D().index);

        if (neighborChunkInstance != null)
            seedNeighbor(neighborChunkInstance, lateralXYZ, targetY, coveringHandle, seed);
    }

    private void seedNeighbor(
            ChunkInstance neighborChunkInstance,
            int lateralXYZ,
            int targetY,
            CoveringHandle coveringHandle,
            short seed) {

        ChunkDataSyncContainer chunkDataSyncContainer = neighborChunkInstance.getChunkDataSyncContainer();

        if (!chunkDataSyncContainer.tryAcquire())
            return;

        try {

            if (!chunkDataSyncContainer.getData()[generationDataIndex])
                return;

            seedCell(neighborChunkInstance, lateralXYZ, targetY, coveringHandle, seed, touchedNeighborSubChunks);
        } finally {
            chunkDataSyncContainer.release();
        }

        queueTouched(neighborChunkInstance, touchedNeighborSubChunks);
    }

    private void seedCell(
            ChunkInstance chunkInstance,
            int lateralXYZ,
            int targetY,
            CoveringHandle coveringHandle,
            short seed,
            boolean[] touched) {

        int subChunkY = targetY / chunkSize;
        int localX = Coordinate3Int.unpackX(lateralXYZ);
        int localZ = Coordinate3Int.unpackZ(lateralXYZ);
        int targetXYZ = Coordinate3Int.pack(localX, targetY % chunkSize, localZ);
        SubChunkInstance subChunkInstance = chunkInstance.getSubChunk(subChunkY);

        if (CoverageUtility.isCovered(subChunkInstance.getCoverage(targetXYZ))
                || !coveringHandle.canHost(subChunkInstance.getBlock(targetXYZ)))
            return;

        if (coveringHandle.requiresOpenTop() && isSmothered(chunkInstance, localX, targetY, localZ))
            return;

        writeCoverage(chunkInstance, subChunkY, targetXYZ, seed, coveringHandle, touched);
    }

    // Write \\

    private void writeCoverage(
            ChunkInstance chunkInstance,
            int subChunkY,
            int packedXYZ,
            short coverage,
            CoveringHandle coveringHandle,
            boolean[] touched) {

        chunkInstance.getSubChunk(subChunkY).setCoverage(packedXYZ, coverage);

        if (showsCoverage(chunkInstance, subChunkY, packedXYZ, coveringHandle))
            touched[subChunkY] = true;
    }

    // Visibility \\

    private boolean showsCoverage(
            ChunkInstance chunkInstance,
            int subChunkY,
            int packedXYZ,
            CoveringHandle coveringHandle) {

        int localX = Coordinate3Int.unpackX(packedXYZ);
        int localZ = Coordinate3Int.unpackZ(packedXYZ);
        int worldY = subChunkY * chunkSize + Coordinate3Int.unpackY(packedXYZ);

        if (!isWholeFull(chunkInstance, localX, worldY, localZ))
            return true;

        if (worldY + 1 < worldHeight * chunkSize && !isWholeFull(chunkInstance, localX, worldY + 1, localZ))
            return true;

        if (!coveringHandle.hasSide())
            return false;

        for (Direction3Vector direction3Vector : Direction3Vector.LATERAL) {

            if (ChunkCoordinateUtility.isAtEdge(packedXYZ, direction3Vector))
                return true;

            int lateralXYZ = ChunkCoordinateUtility.getNeighborAndWrap(packedXYZ, direction3Vector);

            if (!isWholeFull(chunkInstance, Coordinate3Int.unpackX(lateralXYZ), worldY,
                    Coordinate3Int.unpackZ(lateralXYZ)))
                return true;
        }

        return false;
    }

    private boolean isWholeFull(ChunkInstance chunkInstance, int localX, int worldY, int localZ) {

        SubChunkInstance subChunkInstance = chunkInstance.getSubChunk(worldY / chunkSize);
        int packedXYZ = Coordinate3Int.pack(localX, worldY % chunkSize, localZ);

        return blockManager.getGeometryFromBlockID(subChunkInstance.getBlock(packedXYZ)) == DynamicGeometryType.FULL
                && !SubBlockUtility.isSubdivided(subChunkInstance.getSubBlockMask(packedXYZ));
    }

    // Rebuild \\

    private void queueTouched(ChunkInstance chunkInstance, boolean[] touched) {

        long pending = 0L;

        for (int subChunkY = 0; subChunkY < worldHeight; subChunkY++) {

            if (!touched[subChunkY])
                continue;

            touched[subChunkY] = false;
            pending |= SubChunkRebuildBranch.toSubChunkBit(subChunkY);
        }

        if (pending != 0L)
            subChunkRebuildBranch.queueRebuild(chunkInstance, pending);
    }

    // Utility \\

    private float roll(long salt, int a, int b) {
        return BiomeFieldUtility.hash01(BiomeFieldUtility.hashCell(passCount ^ salt, a, b));
    }

    private int rollIndex(long salt, int a, int b, int count) {
        return Math.min((int) (roll(salt, a, b) * count), count - 1);
    }

    private short readBlock(ChunkInstance chunkInstance, int localX, int worldY, int localZ) {
        return chunkInstance.getSubChunk(worldY / chunkSize)
                .getBlock(Coordinate3Int.pack(localX, worldY % chunkSize, localZ));
    }
}
