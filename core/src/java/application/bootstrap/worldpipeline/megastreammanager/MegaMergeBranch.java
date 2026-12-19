package application.bootstrap.worldpipeline.megastreammanager;

import application.bootstrap.worldpipeline.chunk.ChunkInstance;
import application.bootstrap.worldpipeline.chunk.ChunkLockBatchPoolStruct;
import application.bootstrap.worldpipeline.chunk.ChunkLockBatchStruct;
import application.bootstrap.worldpipeline.chunk.ChunkLockResult;
import application.bootstrap.worldpipeline.megachunk.MegaChunkInstance;
import application.bootstrap.worldpipeline.megachunk.MegaData;
import application.bootstrap.worldpipeline.megachunk.MegaDataSyncContainer;
import engine.root.BranchPackage;
import engine.root.EngineSetting;
import it.unimi.dsi.fastutil.objects.ObjectArrayList;

public class MegaMergeBranch extends BranchPackage {

    /*
     * Merges a chunk's geometry into its parent mega. A first contribution is
     * appended under the caller's lock; a repeat contribution rebuilds the
     * whole mega from every member, taking all their locks first through a
     * ChunkLockBatchStruct. A busy lock aborts the re-merge until a later pass.
     */

    // Settings
    private int renderDataIndex;

    // Lock Batches
    private ChunkLockBatchPoolStruct chunkLockBatchPoolStruct;

    // Internal \\

    @Override
    protected void create() {
        this.chunkLockBatchPoolStruct = new ChunkLockBatchPoolStruct(
                EngineSetting.MEGA_CHUNK_SIZE * EngineSetting.MEGA_CHUNK_SIZE);
    }

    @Override
    protected void get() {
        this.renderDataIndex = MegaData.RENDER_DATA.index;
    }

    // Merge \\

    public void mergeChunkIntoMega(
            ChunkInstance chunkInstance,
            MegaChunkInstance megaChunkInstance,
            long expectedMegaCoordinate) {

        MegaDataSyncContainer megaDataSyncContainer = megaChunkInstance.getMegaDataSyncContainer();

        if (!megaDataSyncContainer.tryAcquire())
            return;

        try {
            if (megaChunkInstance.getCoordinate() != expectedMegaCoordinate)
                return;

            if (!megaChunkInstance.needsMerge(chunkInstance))
                return;

            if (!mergeLocked(chunkInstance, megaChunkInstance))
                return;

            megaDataSyncContainer.getData()[renderDataIndex] = false;

            if (megaChunkInstance.isReadyToRender())
                megaChunkInstance.finalizeGeometry();
        } finally {
            megaDataSyncContainer.release();
        }
    }

    // Locked Merge \\

    private boolean mergeLocked(ChunkInstance chunkInstance, MegaChunkInstance megaChunkInstance) {

        if (!megaChunkInstance.isRegistered(chunkInstance.getCoordinate()))
            return megaChunkInstance.batchAndMergeSingle(chunkInstance);

        ChunkLockBatchStruct chunkLockBatchStruct = chunkLockBatchPoolStruct.acquire();

        try {
            collectOtherChunks(chunkInstance, megaChunkInstance.getBatchedChunkList(), chunkLockBatchStruct);

            if (chunkLockBatchStruct.tryLockAll() != ChunkLockResult.ACQUIRED)
                return false;

            megaChunkInstance.batchAndMergeAll(chunkInstance);
            return true;
        } finally {
            chunkLockBatchStruct.unlockAll();
            chunkLockBatchPoolStruct.release(chunkLockBatchStruct);
        }
    }

    private void collectOtherChunks(
            ChunkInstance triggeringChunkInstance,
            ObjectArrayList<ChunkInstance> batchedChunks,
            ChunkLockBatchStruct chunkLockBatchStruct) {

        long ownCoordinate = triggeringChunkInstance.getCoordinate();

        for (int i = 0; i < batchedChunks.size(); i++) {

            ChunkInstance candidateChunkInstance = batchedChunks.get(i);

            if (candidateChunkInstance.getCoordinate() == ownCoordinate)
                continue;

            if (chunkLockBatchStruct.isFull())
                throwException("Mega re-merge found more member chunks than the mega's own scale allows — "
                        + "the batch registry has drifted out of sync with MEGA_CHUNK_SIZE.");

            chunkLockBatchStruct.add(candidateChunkInstance);
        }
    }
}
