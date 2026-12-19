package application.bootstrap.worldpipeline.megastreammanager;

import application.bootstrap.worldpipeline.chunk.ChunkInstance;
import application.bootstrap.worldpipeline.grid.GridInstance;
import application.bootstrap.worldpipeline.megachunk.MegaChunkInstance;
import engine.root.ManagerPackage;

public class MegaStreamManager extends ManagerPackage {

    /*
     * Internal mega chunk pipeline facade. Owned and created by
     * WorldStreamManager. All operations are per-GridInstance — each grid
     * owns its own activeMegaChunks map. The mega pool is shared internally.
     * resolveMegaForChunk touches that shared, non-thread-safe registry and
     * pool and must only ever be called from the main thread; mergeIntoMega
     * is safe from any thread since the target mega's own lock guards it.
     */

    // Internal
    private MegaQueueManager megaQueueManager;

    // Internal \\

    @Override
    protected void create() {
        this.megaQueueManager = create(MegaQueueManager.class);
    }

    // Grid Events \\

    public void onGridRebuilt(GridInstance gridInstance) {
        megaQueueManager.onGridRebuilt(gridInstance);
    }

    public void onGridRemoved(GridInstance gridInstance) {
        megaQueueManager.onGridRemoved(gridInstance);
    }

    public void onGridMoved(GridInstance gridInstance) {
        megaQueueManager.onGridMoved(gridInstance);
    }

    // Accessible \\

    public MegaChunkInstance resolveMegaForChunk(ChunkInstance chunkInstance, GridInstance gridInstance) {
        return megaQueueManager.resolveMegaForChunk(chunkInstance, gridInstance);
    }

    public void mergeIntoMega(
            ChunkInstance chunkInstance,
            MegaChunkInstance megaChunkInstance,
            long expectedMegaCoordinate) {
        megaQueueManager.mergeIntoMega(chunkInstance, megaChunkInstance, expectedMegaCoordinate);
    }

    public void invalidateMegaForChunk(long chunkCoordinate) {
        megaQueueManager.invalidateMegaForChunk(chunkCoordinate);
    }

    public void invalidateMegaTrees(long chunkCoordinate) {
        megaQueueManager.invalidateMegaTrees(chunkCoordinate);
    }
}