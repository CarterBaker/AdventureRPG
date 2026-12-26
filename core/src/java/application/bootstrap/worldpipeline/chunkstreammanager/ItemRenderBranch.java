package application.bootstrap.worldpipeline.chunkstreammanager;

import application.bootstrap.worldpipeline.chunk.ChunkData;
import application.bootstrap.worldpipeline.chunk.ChunkDataSyncContainer;
import application.bootstrap.worldpipeline.chunk.ChunkInstance;
import application.bootstrap.worldpipeline.worlditemmanager.WorldItemPlacementSystem;
import engine.root.BranchPackage;

public class ItemRenderBranch extends BranchPackage {

    /*
     * Main thread — always tryAcquire, never async. Pushes the chunk's built
     * item instances to the composite renderer. Fires only
     * once ItemStandBranch has stood them in the world. Sets
     * ITEM_RENDER_DATA on success.
     */

    // Internal
    private WorldItemPlacementSystem worldItemPlacementSystem;

    // Settings
    private int itemRenderDataIndex;

    // Internal \\

    @Override
    protected void get() {

        // Internal
        this.worldItemPlacementSystem = get(WorldItemPlacementSystem.class);

        // Settings
        this.itemRenderDataIndex = ChunkData.ITEM_RENDER_DATA.index;
    }

    // Item Render \\

    public void renderItems(ChunkInstance chunkInstance) {

        ChunkDataSyncContainer chunkDataSyncContainer = chunkInstance.getChunkDataSyncContainer();

        if (!chunkDataSyncContainer.tryAcquire())
            return;

        try {
            worldItemPlacementSystem.pushChunkToRenderer(
                    chunkInstance, chunkInstance.getCoordinate());
            chunkDataSyncContainer.getData()[itemRenderDataIndex] = true;
        } finally {
            chunkDataSyncContainer.release();
        }
    }
}