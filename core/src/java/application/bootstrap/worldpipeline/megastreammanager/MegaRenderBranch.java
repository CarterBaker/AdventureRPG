package application.bootstrap.worldpipeline.megastreammanager;

import application.bootstrap.worldpipeline.chunk.ChunkData;
import application.bootstrap.worldpipeline.chunk.ChunkDataSyncContainer;
import application.bootstrap.worldpipeline.chunk.ChunkInstance;
import application.bootstrap.worldpipeline.megachunk.MegaChunkInstance;
import application.bootstrap.worldpipeline.megachunk.MegaData;
import application.bootstrap.worldpipeline.megachunk.MegaDataSyncContainer;
import application.bootstrap.worldpipeline.worldrendermanager.WorldRenderManager;
import engine.root.BranchPackage;
import it.unimi.dsi.fastutil.objects.ObjectArrayList;

public class MegaRenderBranch extends BranchPackage {

    /*
     * Uploads merged mega geometry and releases the CPU copy's storage, then
     * sets BATCH_DATA on every batched chunk under the mega lock, blocking on
     * each chunk's lock so none is missed. The batched list is only read while
     * the mega lock is held.
     */

    // Internal
    private WorldRenderManager systemWorldRenderManager;

    // Settings
    private int renderDataIndex;
    private int chunkBatchDataIndex;

    // Internal \\

    @Override
    protected void get() {

        // Internal
        this.systemWorldRenderManager = get(WorldRenderManager.class);

        // Settings
        this.renderDataIndex = MegaData.RENDER_DATA.index;
        this.chunkBatchDataIndex = ChunkData.BATCH_DATA.index;
    }

    // Render \\

    public void renderMega(MegaChunkInstance megaChunkInstance, MegaDataSyncContainer megaDataSyncContainer) {

        if (!megaDataSyncContainer.tryAcquire())
            return;

        try {
            if (!systemWorldRenderManager.addMegaInstance(megaChunkInstance))
                return;

            megaChunkInstance.getQuadPacketInstance().release();
            megaDataSyncContainer.getData()[renderDataIndex] = true;

            markBatchedChunksRendered(megaChunkInstance);
        } finally {
            megaDataSyncContainer.release();
        }
    }

    private void markBatchedChunksRendered(MegaChunkInstance megaChunkInstance) {

        ObjectArrayList<ChunkInstance> list = megaChunkInstance.getBatchedChunkList();
        Object[] elements = list.elements();
        int size = list.size();

        for (int i = 0; i < size; i++) {

            ChunkInstance chunkInstance = (ChunkInstance) elements[i];
            ChunkDataSyncContainer chunkDataSyncContainer = chunkInstance.getChunkDataSyncContainer();

            chunkDataSyncContainer.acquire();

            try {
                chunkDataSyncContainer.getData()[chunkBatchDataIndex] = true;
            } finally {
                chunkDataSyncContainer.release();
            }
        }
    }
}