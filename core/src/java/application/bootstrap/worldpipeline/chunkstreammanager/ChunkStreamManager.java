package application.bootstrap.worldpipeline.chunkstreammanager;

import application.bootstrap.geometrypipeline.vao.VAOHandle;
import application.bootstrap.geometrypipeline.vaomanager.VAOManager;
import application.bootstrap.worldpipeline.WorldSetting;
import application.bootstrap.worldpipeline.chunk.ChunkInstance;
import application.bootstrap.worldpipeline.grid.GridInstance;
import application.bootstrap.worldpipeline.world.WorldEditRegionStruct;
import application.bootstrap.worldpipeline.worldstreammanager.WorldStreamManager;
import engine.root.ManagerPackage;
import it.unimi.dsi.fastutil.objects.ObjectArrayList;

public class ChunkStreamManager extends ManagerPackage {

    /*
     * Internal chunk streaming implementation. Owned and created by
     * WorldStreamManager. All queue logic is delegated to ChunkQueueManager.
     * Coordinate tracking and render queue rebuilds are owned by each GridInstance
     * and driven by WorldStreamManager.update().
     */

    // Internal
    private VAOManager vaoManager;
    private WorldStreamManager worldStreamManager;
    private ChunkQueueManager chunkQueueManager;

    // State
    private VAOHandle chunkVAOHandle;

    // Internal \\

    @Override
    protected void create() {
        this.chunkQueueManager = create(ChunkQueueManager.class);
    }

    @Override
    protected void get() {

        this.vaoManager = get(VAOManager.class);
        this.worldStreamManager = get(WorldStreamManager.class);
    }

    @Override
    protected void start() {
        this.chunkVAOHandle = vaoManager.getVAOHandleFromVAOName(WorldSetting.CHUNK_VAO);
    }

    // Grid Events \\

    public void onGridRebuilt(GridInstance gridInstance) {
        chunkQueueManager.onGridRebuilt(gridInstance);
    }

    public void onGridRemoved(GridInstance gridInstance) {
        chunkQueueManager.onGridRemoved(gridInstance);
    }

    public void onGridMoved(GridInstance gridInstance) {
        chunkQueueManager.onGridMoved(gridInstance);
    }

    public void restreamRegion(GridInstance gridInstance, WorldEditRegionStruct worldEditRegionStruct) {
        chunkQueueManager.restreamRegion(gridInstance, worldEditRegionStruct);
    }

    // Trees \\

    public void refreshTrees(ChunkInstance chunkInstance, boolean immediate) {
        chunkQueueManager.refreshTrees(chunkInstance, immediate);
    }

    // Utility \\

    public void invalidateChunkBatch(long chunkCoordinate) {

        ObjectArrayList<GridInstance> grids = worldStreamManager.getGrids();
        Object[] elements = grids.elements();
        int size = grids.size();

        for (int i = 0; i < size; i++) {
            GridInstance gridInstance = (GridInstance) elements[i];
            ChunkInstance chunkInstance = gridInstance.getActiveChunks().get(chunkCoordinate);

            if (chunkInstance != null) {
                chunkQueueManager.invalidateChunkBatch(chunkInstance);
                return;
            }
        }
    }

    // Accessible \\

    public VAOHandle getChunkVAO() {
        return chunkVAOHandle;
    }
}