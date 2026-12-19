package application.bootstrap.worldpipeline.megastreammanager;

import application.bootstrap.worldpipeline.chunk.ChunkData;
import application.bootstrap.worldpipeline.chunk.ChunkDataSyncContainer;
import application.bootstrap.worldpipeline.chunk.ChunkInstance;
import application.bootstrap.worldpipeline.megachunk.MegaChunkInstance;
import application.bootstrap.worldpipeline.megachunk.MegaDataSyncContainer;
import application.bootstrap.worldpipeline.worldrendermanager.WorldRenderManager;
import engine.root.BranchPackage;
import it.unimi.dsi.fastutil.objects.ObjectArrayList;

public class MegaDumpBranch extends BranchPackage {

    /*
     * Fires when a mega's slot becomes IMMEDIATE and its chunks render
     * individually. Removes the mega from the GPU, resets it, and clears
     * BATCH_DATA on every covered chunk so each can rejoin a mega once the slot
     * returns to NEAR.
     */

    // Internal
    private WorldRenderManager systemWorldRenderManager;

    // Settings
    private int chunkBatchDataIndex;

    // Internal \\

    @Override
    protected void get() {

        // Internal
        this.systemWorldRenderManager = get(WorldRenderManager.class);

        // Settings
        this.chunkBatchDataIndex = ChunkData.BATCH_DATA.index;
    }

    // Dump \\

    public void dumpMega(
            MegaChunkInstance megaChunkInstance,
            MegaDataSyncContainer megaDataSyncContainer,
            long megaCoord) {

        if (!megaDataSyncContainer.tryAcquire())
            return;

        try {
            systemWorldRenderManager.removeMegaInstance(megaCoord);
            clearChunkBatchFlags(megaChunkInstance);
            megaChunkInstance.reset();
        } finally {
            megaDataSyncContainer.release();
        }
    }

    private void clearChunkBatchFlags(MegaChunkInstance megaChunkInstance) {

        ObjectArrayList<ChunkInstance> list = megaChunkInstance.getBatchedChunkList();
        Object[] elements = list.elements();
        int size = list.size();

        for (int i = 0; i < size; i++) {

            ChunkInstance chunkInstance = (ChunkInstance) elements[i];
            ChunkDataSyncContainer chunkDataSyncContainer = chunkInstance.getChunkDataSyncContainer();

            chunkDataSyncContainer.acquire();

            try {
                chunkDataSyncContainer.getData()[chunkBatchDataIndex] = false;
            } finally {
                chunkDataSyncContainer.release();
            }
        }
    }
}