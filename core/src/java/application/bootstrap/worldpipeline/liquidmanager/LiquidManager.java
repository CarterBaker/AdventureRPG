package application.bootstrap.worldpipeline.liquidmanager;

import application.bootstrap.geometrypipeline.dynamicgeometrymanager.DynamicGeometryType;
import application.bootstrap.worldpipeline.WorldSetting;
import application.bootstrap.worldpipeline.blockmanager.BlockManager;
import application.bootstrap.worldpipeline.chunk.ChunkData;
import application.bootstrap.worldpipeline.chunk.ChunkDataSyncContainer;
import application.bootstrap.worldpipeline.chunk.ChunkInstance;
import application.bootstrap.worldpipeline.subchunk.SubChunkInstance;
import application.bootstrap.worldpipeline.util.ChunkCoordinateUtility;
import application.bootstrap.worldpipeline.worldstreammanager.WorldStreamManager;
import engine.root.EngineSetting;
import engine.root.ManagerPackage;
import engine.util.mathematics.extras.Direction3Vector;
import it.unimi.dsi.fastutil.ints.IntArrayList;
import it.unimi.dsi.fastutil.longs.LongArrayList;
import it.unimi.dsi.fastutil.objects.ObjectArrayList;

public class LiquidManager extends ManagerPackage {

    /*
     * Owns the liquid simulation. A chunk tick runs flow() on each subchunk,
     * claims any neighbor chunk it reaches under that chunk's lock, and
     * rebuilds what changed. writeLiquid() and clearLiquid() wake the cells
     * that can now move, deferring wakes that cannot claim their chunk; tidal
     * writes re-level the ocean without waking anything.
     */

    // Internal
    private BlockManager blockManager;
    private WorldStreamManager worldStreamManager;

    // Branches
    private LiquidFlowBranch liquidFlowBranch;
    private LiquidTideBranch liquidTideBranch;

    // Settings
    private int worldHeight;

    // Block IDs
    private short airBlockID;

    // Chunk Tick
    private ChunkInstance tickChunkInstance;
    private ObjectArrayList<ChunkInstance> claimedChunks;
    private ObjectArrayList<ChunkInstance> touchedChunks;
    private IntArrayList touchedSubChunkY;

    // Deferred Wakes
    private ObjectArrayList<ChunkInstance> deferredWakeChunks;
    private LongArrayList deferredWakeChunkCoordinates;
    private IntArrayList deferredWakeSubChunkY;
    private IntArrayList deferredWakePackedXYZ;

    // Scratch
    private LiquidCellStruct editLiquidCellStruct;
    private LiquidCellStruct wakeLiquidCellStruct;

    // Internal \\

    @Override
    protected void create() {

        // Branches
        this.liquidFlowBranch = create(LiquidFlowBranch.class);
        create(LiquidBasinBranch.class);
        this.liquidTideBranch = create(LiquidTideBranch.class);

        // Settings
        this.worldHeight = EngineSetting.WORLD_HEIGHT;

        // Chunk Tick
        this.claimedChunks = new ObjectArrayList<>();
        this.touchedChunks = new ObjectArrayList<>();
        this.touchedSubChunkY = new IntArrayList();

        // Deferred Wakes
        this.deferredWakeChunks = new ObjectArrayList<>();
        this.deferredWakeChunkCoordinates = new LongArrayList();
        this.deferredWakeSubChunkY = new IntArrayList();
        this.deferredWakePackedXYZ = new IntArrayList();

        // Scratch
        this.editLiquidCellStruct = new LiquidCellStruct();
        this.wakeLiquidCellStruct = new LiquidCellStruct();
    }

    @Override
    protected void get() {

        // Internal
        this.blockManager = get(BlockManager.class);
        this.worldStreamManager = get(WorldStreamManager.class);
    }

    @Override
    protected void awake() {
        this.airBlockID = (short) blockManager.getBlockIDFromBlockName(WorldSetting.AIR_BLOCK_NAME);
    }

    // Chunk Tick \\

    public void beginChunkTick(ChunkInstance chunkInstance) {

        if (tickChunkInstance != null)
            throwException("A liquid chunk tick was opened while another was still open — "
                    + "every beginChunkTick() must be closed by endChunkTick() first.");

        this.tickChunkInstance = chunkInstance;
        claimedChunks.clear();
        touchedChunks.clear();
        touchedSubChunkY.clear();
    }

    public void flow(ChunkInstance chunkInstance, SubChunkInstance subChunkInstance) {

        if (chunkInstance != tickChunkInstance)
            throwException("Liquid flow ran on a chunk outside the open chunk tick.");

        liquidFlowBranch.flow(chunkInstance, subChunkInstance);
    }

    public boolean tide(ChunkInstance chunkInstance, int surfaceLevels) {

        if (chunkInstance != tickChunkInstance)
            throwException("The tide ran on a chunk outside the open chunk tick.");

        return liquidTideBranch.applyTide(chunkInstance, surfaceLevels);
    }

    public void endChunkTick() {

        for (int i = 0; i < claimedChunks.size(); i++)
            claimedChunks.get(i).getChunkDataSyncContainer().release();

        claimedChunks.clear();
        tickChunkInstance = null;
    }

    // Claims \\

    boolean claimChunk(ChunkInstance chunkInstance) {

        if (tickChunkInstance == null)
            return false;

        if (chunkInstance == tickChunkInstance || claimedChunks.contains(chunkInstance))
            return true;

        ChunkDataSyncContainer chunkDataSyncContainer = chunkInstance.getChunkDataSyncContainer();

        if (!chunkDataSyncContainer.tryAcquire())
            return false;

        if (!chunkDataSyncContainer.getData()[ChunkData.GENERATION_DATA.index]) {
            chunkDataSyncContainer.release();
            return false;
        }

        claimedChunks.add(chunkInstance);

        return true;
    }

    // Touched \\

    void markTouched(ChunkInstance chunkInstance, SubChunkInstance subChunkInstance) {

        int subChunkY = (int) subChunkInstance.getCoordinate();

        for (int i = 0; i < touchedChunks.size(); i++)
            if (touchedChunks.get(i) == chunkInstance && touchedSubChunkY.getInt(i) == subChunkY)
                return;

        touchedChunks.add(chunkInstance);
        touchedSubChunkY.add(subChunkY);
    }

    // Neighbor Resolution \\

    boolean resolveNeighbor(
            LiquidCellStruct fromLiquidCellStruct,
            Direction3Vector direction3Vector,
            LiquidCellStruct outLiquidCellStruct) {

        ChunkInstance chunkInstance = fromLiquidCellStruct.getChunkInstance();
        SubChunkInstance subChunkInstance = fromLiquidCellStruct.getSubChunkInstance();
        int packedXYZ = fromLiquidCellStruct.getPackedXYZ();
        int neighborPackedXYZ = ChunkCoordinateUtility.getNeighborAndWrap(packedXYZ, direction3Vector);

        if (!ChunkCoordinateUtility.isAtEdge(packedXYZ, direction3Vector)) {
            outLiquidCellStruct.set(chunkInstance, subChunkInstance, neighborPackedXYZ);
            return true;
        }

        int subChunkY = (int) subChunkInstance.getCoordinate();

        if (direction3Vector == Direction3Vector.UP || direction3Vector == Direction3Vector.DOWN) {

            int neighborSubChunkY = subChunkY + direction3Vector.y;

            if (neighborSubChunkY < 0 || neighborSubChunkY >= worldHeight)
                return false;

            outLiquidCellStruct.set(chunkInstance, chunkInstance.getSubChunk(neighborSubChunkY), neighborPackedXYZ);
            return true;
        }

        ChunkInstance neighborChunkInstance =
                chunkInstance.getChunkNeighbors().getNeighborChunk(direction3Vector.to2D().index);

        if (neighborChunkInstance == null)
            return false;

        outLiquidCellStruct.set(neighborChunkInstance, neighborChunkInstance.getSubChunk(subChunkY), neighborPackedXYZ);

        return true;
    }

    // Cell Queries \\

    boolean isLiquid(short blockID) {
        return blockManager.getGeometryFromBlockID(blockID) == DynamicGeometryType.LIQUID;
    }

    short getBlock(LiquidCellStruct liquidCellStruct) {
        return liquidCellStruct.getSubChunkInstance().getBlock(liquidCellStruct.getPackedXYZ());
    }

    int getLevel(LiquidCellStruct liquidCellStruct) {
        return liquidCellStruct.getSubChunkInstance().getLiquidLevel(liquidCellStruct.getPackedXYZ());
    }

    boolean isPermanent(LiquidCellStruct liquidCellStruct) {
        return liquidCellStruct.getSubChunkInstance().isLiquidPermanent(liquidCellStruct.getPackedXYZ());
    }

    int getFillableLevel(LiquidCellStruct liquidCellStruct, short liquidBlockID) {

        short blockID = getBlock(liquidCellStruct);

        if (blockID == airBlockID)
            return WorldSetting.LIQUID_LEVEL_EMPTY;

        if (blockID == liquidBlockID)
            return getLevel(liquidCellStruct);

        return WorldSetting.LIQUID_LEVEL_BLOCKED;
    }

    // Cell Writes \\

    void writeLiquid(LiquidCellStruct liquidCellStruct, short liquidBlockID, int level) {

        if (level <= WorldSetting.LIQUID_LEVEL_EMPTY) {
            clearLiquid(liquidCellStruct);
            return;
        }

        SubChunkInstance subChunkInstance = liquidCellStruct.getSubChunkInstance();
        int packedXYZ = liquidCellStruct.getPackedXYZ();

        if (subChunkInstance.getBlock(packedXYZ) != liquidBlockID)
            subChunkInstance.setBlock(packedXYZ, liquidBlockID);

        subChunkInstance.setLiquidLevel(packedXYZ, (short) level);
        subChunkInstance.activateLiquid(packedXYZ);

        commitChange(liquidCellStruct);
    }

    void clearLiquid(LiquidCellStruct liquidCellStruct) {

        liquidCellStruct.getSubChunkInstance().setBlock(liquidCellStruct.getPackedXYZ(), airBlockID);
        commitChange(liquidCellStruct);
    }

    void setPermanent(LiquidCellStruct liquidCellStruct, boolean permanent) {
        liquidCellStruct.getSubChunkInstance().setLiquidPermanent(liquidCellStruct.getPackedXYZ(), permanent);
    }

    void deactivate(LiquidCellStruct liquidCellStruct) {
        liquidCellStruct.getSubChunkInstance().deactivateLiquid(liquidCellStruct.getPackedXYZ());
    }

    void writeTidalLiquid(
            ChunkInstance chunkInstance,
            SubChunkInstance subChunkInstance,
            int packedXYZ,
            short liquidBlockID,
            short level) {

        subChunkInstance.writeTidalLiquid(packedXYZ, liquidBlockID, level);
        markTouched(chunkInstance, subChunkInstance);
    }

    void clearTidalLiquid(ChunkInstance chunkInstance, SubChunkInstance subChunkInstance, int packedXYZ) {

        subChunkInstance.setBlock(packedXYZ, airBlockID);
        markTouched(chunkInstance, subChunkInstance);
    }

    private void commitChange(LiquidCellStruct liquidCellStruct) {

        markTouched(liquidCellStruct.getChunkInstance(), liquidCellStruct.getSubChunkInstance());
        wakeNeighbors(liquidCellStruct);
    }

    // Wake \\

    public void wakeLiquid(ChunkInstance chunkInstance, int subChunkY, int packedXYZ) {

        SubChunkInstance subChunkInstance = chunkInstance.getSubChunk(subChunkY);

        editLiquidCellStruct.set(chunkInstance, subChunkInstance, packedXYZ);
        subChunkInstance.activateLiquid(packedXYZ);
        wakeNeighbors(editLiquidCellStruct);
    }

    private void wakeNeighbors(LiquidCellStruct liquidCellStruct) {
        for (int d = 0; d < Direction3Vector.UP_AND_LATERAL.length; d++) {

            if (!resolveNeighbor(liquidCellStruct, Direction3Vector.UP_AND_LATERAL[d], wakeLiquidCellStruct))
                continue;

            if (!isLiquid(getBlock(wakeLiquidCellStruct)))
                continue;

            if (wakeLiquidCellStruct.getChunkInstance() == liquidCellStruct.getChunkInstance()
                    || claimChunk(wakeLiquidCellStruct.getChunkInstance()))
                wakeLiquidCellStruct.getSubChunkInstance().activateLiquid(wakeLiquidCellStruct.getPackedXYZ());
            else
                deferWake(wakeLiquidCellStruct);
        }
    }

    private void deferWake(LiquidCellStruct liquidCellStruct) {

        ChunkInstance chunkInstance = liquidCellStruct.getChunkInstance();
        int subChunkY = (int) liquidCellStruct.getSubChunkInstance().getCoordinate();

        deferredWakeChunks.add(chunkInstance);
        deferredWakeChunkCoordinates.add(chunkInstance.getCoordinate());
        deferredWakeSubChunkY.add(subChunkY);
        deferredWakePackedXYZ.add(liquidCellStruct.getPackedXYZ());
    }

    public void retryDeferredWakes() {

        int kept = 0;

        for (int i = 0; i < deferredWakeChunks.size(); i++) {

            ChunkInstance chunkInstance = deferredWakeChunks.get(i);
            long chunkCoordinate = deferredWakeChunkCoordinates.getLong(i);

            if (worldStreamManager.getChunkInstance(chunkCoordinate) != chunkInstance)
                continue;

            ChunkDataSyncContainer chunkDataSyncContainer = chunkInstance.getChunkDataSyncContainer();

            if (!chunkDataSyncContainer.tryAcquire()) {
                deferredWakeChunks.set(kept, chunkInstance);
                deferredWakeChunkCoordinates.set(kept, chunkCoordinate);
                deferredWakeSubChunkY.set(kept, deferredWakeSubChunkY.getInt(i));
                deferredWakePackedXYZ.set(kept, deferredWakePackedXYZ.getInt(i));
                kept++;
                continue;
            }

            try {
                chunkInstance.getSubChunk(deferredWakeSubChunkY.getInt(i))
                        .activateLiquid(deferredWakePackedXYZ.getInt(i));
            } finally {
                chunkDataSyncContainer.release();
            }
        }

        deferredWakeChunks.size(kept);
        deferredWakeChunkCoordinates.size(kept);
        deferredWakeSubChunkY.size(kept);
        deferredWakePackedXYZ.size(kept);
    }

    // Accessible \\

    public ObjectArrayList<ChunkInstance> getTouchedChunks() {
        return touchedChunks;
    }

    public IntArrayList getTouchedSubChunkY() {
        return touchedSubChunkY;
    }
}
