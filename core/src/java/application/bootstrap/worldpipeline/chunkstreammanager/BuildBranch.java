package application.bootstrap.worldpipeline.chunkstreammanager;

import application.bootstrap.geometrypipeline.dynamicgeometrymanager.DynamicGeometryAsyncContainer;
import application.bootstrap.geometrypipeline.dynamicgeometrymanager.DynamicGeometryManager;
import application.bootstrap.worldpipeline.WorldSetting;
import application.bootstrap.worldpipeline.chunk.ChunkData;
import application.bootstrap.worldpipeline.chunk.ChunkDataSyncContainer;
import application.bootstrap.worldpipeline.chunk.ChunkInstance;
import application.bootstrap.worldpipeline.chunk.ChunkLockBatchPoolStruct;
import application.bootstrap.worldpipeline.chunk.ChunkLockBatchStruct;
import application.bootstrap.worldpipeline.chunk.ChunkLockResult;
import application.kernel.threadpipeline.thread.ThreadHandle;
import engine.root.BranchPackage;
import engine.root.EngineSetting;
import engine.util.mathematics.extras.Direction2Vector;

public class BuildBranch extends BranchPackage {

    /*
     * Async — builds per-subchunk geometry on the WorldStreaming thread. A
     * build reads into all eight neighbors, so it holds this chunk's lock and
     * every neighbor's, taken together through a ChunkLockBatchStruct. A busy
     * lock abandons the attempt for this pass; a stale or ungenerated
     * neighbor also clears NEIGHBOR_DATA so the chunk is reassessed.
     */

    // Internal
    private ThreadHandle threadHandle;
    private DynamicGeometryManager dynamicGeometryManager;
    private DynamicGeometryAsyncContainer dynamicGeometryAsyncContainer;

    // Settings
    private int neighborDataIndex;
    private int generationDataIndex;
    private int buildDataIndex;

    // Lock Batches
    private ChunkLockBatchPoolStruct chunkLockBatchPoolStruct;

    // Internal \\

    @Override
    protected void create() {
        this.chunkLockBatchPoolStruct = new ChunkLockBatchPoolStruct(Direction2Vector.LENGTH + 1);
    }

    @Override
    protected void get() {

        // Internal
        this.threadHandle = getThreadHandleFromThreadName(EngineSetting.WORLD_STREAMING_THREAD_NAME);
        this.dynamicGeometryManager = get(DynamicGeometryManager.class);
        this.dynamicGeometryAsyncContainer = dynamicGeometryManager.getDynamicGeometryAsyncInstance();

        // Settings
        this.neighborDataIndex = ChunkData.NEIGHBOR_DATA.index;
        this.generationDataIndex = ChunkData.GENERATION_DATA.index;
        this.buildDataIndex = ChunkData.BUILD_DATA.index;
    }

    // Build \\

    public void buildChunk(ChunkInstance chunkInstance) {

        ChunkDataSyncContainer ownChunkDataSyncContainer = chunkInstance.getChunkDataSyncContainer();
        ChunkLockBatchStruct chunkLockBatchStruct = chunkLockBatchPoolStruct.acquire();

        if (!chunkLockBatchStruct.addNeighborhood(chunkInstance)) {
            chunkLockBatchPoolStruct.release(chunkLockBatchStruct);
            ownChunkDataSyncContainer.setData(ChunkData.NEIGHBOR_DATA, false);
            ownChunkDataSyncContainer.endWork(WorldSetting.CHUNK_WORK_BUILD);
            return;
        }

        executeAsync(threadHandle, () -> runLockedBuild(chunkInstance, chunkLockBatchStruct));
    }

    // Locked Build \\

    private void runLockedBuild(ChunkInstance chunkInstance, ChunkLockBatchStruct chunkLockBatchStruct) {

        DynamicGeometryAsyncContainer threadDynamicGeometryAsyncContainer = dynamicGeometryAsyncContainer.getInstance();
        ChunkDataSyncContainer ownChunkDataSyncContainer = chunkInstance.getChunkDataSyncContainer();
        ChunkLockResult result = ChunkLockResult.BUSY;

        try {
            result = chunkLockBatchStruct.tryLockAll(generationDataIndex);

            if (result == ChunkLockResult.ACQUIRED
                    && dynamicGeometryManager.build(threadDynamicGeometryAsyncContainer, chunkInstance))
                ownChunkDataSyncContainer.getData()[buildDataIndex] = true;
        } finally {

            if (result == ChunkLockResult.STALE)
                ownChunkDataSyncContainer.getData()[neighborDataIndex] = false;

            chunkLockBatchStruct.unlockAll();
            ownChunkDataSyncContainer.endWork(WorldSetting.CHUNK_WORK_BUILD);
            threadDynamicGeometryAsyncContainer.reset();
            chunkLockBatchPoolStruct.release(chunkLockBatchStruct);
        }
    }
}
