package application.bootstrap.worldpipeline.chunkstreammanager;

import application.bootstrap.worldpipeline.chunk.ChunkData;
import application.bootstrap.worldpipeline.chunk.ChunkDataSyncContainer;
import application.bootstrap.worldpipeline.chunk.ChunkInstance;
import application.bootstrap.worldpipeline.worldrendermanager.WorldRenderManager;
import engine.root.BranchPackage;

public class RenderBranch extends BranchPackage {

    /*
     * Main thread — registers the chunk with the render system once its merged
     * geometry is ready. Sets RENDER_DATA on success.
     */

    // Internal
    private WorldRenderManager systemWorldRenderManager;

    // Settings
    private int renderIndex;

    // Internal \\

    @Override
    protected void get() {

        // Internal
        this.systemWorldRenderManager = get(WorldRenderManager.class);

        // Settings
        this.renderIndex = ChunkData.RENDER_DATA.index;
    }

    // Render \\

    public void renderChunk(ChunkInstance chunkInstance) {

        ChunkDataSyncContainer chunkDataSyncContainer = chunkInstance.getChunkDataSyncContainer();

        if (!chunkDataSyncContainer.tryAcquire())
            return;

        try {
            chunkDataSyncContainer.getData()[renderIndex] = systemWorldRenderManager.addChunkInstance(chunkInstance);
        } finally {
            chunkDataSyncContainer.release();
        }
    }
}