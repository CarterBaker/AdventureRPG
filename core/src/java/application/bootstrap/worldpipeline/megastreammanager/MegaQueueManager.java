package application.bootstrap.worldpipeline.megastreammanager;

import application.bootstrap.worldpipeline.WorldSetting;
import application.bootstrap.worldpipeline.chunk.ChunkData;
import application.bootstrap.worldpipeline.chunk.ChunkDataSyncContainer;
import application.bootstrap.worldpipeline.chunk.ChunkInstance;
import application.bootstrap.worldpipeline.chunkstreammanager.ChunkStreamManager;
import application.bootstrap.worldpipeline.grid.GridInstance;
import application.bootstrap.worldpipeline.gridslot.GridSlotDetailLevel;
import application.bootstrap.worldpipeline.gridslot.GridSlotHandle;
import application.bootstrap.worldpipeline.megachunk.MegaChunkInstance;
import application.bootstrap.worldpipeline.megachunk.MegaData;
import application.bootstrap.worldpipeline.megachunk.MegaDataSyncContainer;
import application.bootstrap.worldpipeline.megachunk.MegaDataUtility;
import application.bootstrap.worldpipeline.worldrendermanager.WorldRenderManager;
import application.bootstrap.worldpipeline.worldstreammanager.WorldStreamManager;
import application.kernel.threadpipeline.thread.ThreadHandle;
import engine.root.EngineSetting;
import engine.root.ManagerPackage;
import engine.util.mathematics.extras.Coordinate2Long;
import it.unimi.dsi.fastutil.longs.Long2ObjectLinkedOpenHashMap;
import it.unimi.dsi.fastutil.longs.LongArrayList;
import it.unimi.dsi.fastutil.objects.ObjectArrayList;

class MegaQueueManager extends ManagerPackage {

    /*
     * Drives the per-frame mega chunk pipeline for every grid with its own GPU
     * upload budget. Mega resolution and the shared pool are main-thread only;
     * merges run on workers under the mega's lock. Invalidating a mega before
     * its chunk is pooled blocks on that lock so no stale reference survives.
     * A mega is never dumped while it still stands in for chunks awaiting their
     * own upload, and an upload the budget turns away keeps its place at the
     * front of the round robin for the next frame. The moment a grid moves,
     * every mega it left behind is unloaded rather than waiting its turn, so
     * travel never keeps a mega the grid no longer reaches. A mega's tree
     * stand-ins are built and uploaded as a layer of their own once its
     * terrain is on the GPU, and invalidateMegaTrees() rebuilds only them; a
     * mega whose distance now calls for its trees at another detail builds
     * them again the same way, the old ones drawn until the new ones land.
     */

    // Internal
    private WorldRenderManager worldRenderManager;
    private WorldStreamManager worldStreamManager;
    private ChunkStreamManager chunkStreamManager;
    private ThreadHandle worldStreamingThreadHandle;

    // Branches
    private MegaMergeBranch megaMergeBranch;
    private MegaAssessBranch megaAssessBranch;
    private MegaRenderBranch megaRenderBranch;
    private MegaDumpBranch megaDumpBranch;
    private MegaTreeBuildBranch megaTreeBuildBranch;
    private MegaTreeRenderBranch megaTreeRenderBranch;

    // Pool
    private ObjectArrayList<MegaChunkInstance> megaPool;

    // Settings
    private int megaPoolMaxOverflow;
    private int megaChunkSize;
    private int megaScale;
    private int megaAssessPerFrame;

    // GPU Upload Throttle
    private int megaGpuUploadBudget;
    private int gpuUploadsThisFrame;
    private LongArrayList deferredUploads;

    // Internal \\

    @Override
    protected void create() {

        // Branches
        this.megaMergeBranch = create(MegaMergeBranch.class);
        this.megaAssessBranch = create(MegaAssessBranch.class);
        this.megaRenderBranch = create(MegaRenderBranch.class);
        this.megaDumpBranch = create(MegaDumpBranch.class);
        this.megaTreeBuildBranch = create(MegaTreeBuildBranch.class);
        this.megaTreeRenderBranch = create(MegaTreeRenderBranch.class);

        // Pool
        this.megaPool = new ObjectArrayList<>();

        // Settings
        this.megaPoolMaxOverflow = WorldSetting.MEGA_POOL_MAX_OVERFLOW;
        this.megaChunkSize = EngineSetting.MEGA_CHUNK_SIZE;
        this.megaScale = megaChunkSize * megaChunkSize;
        this.megaAssessPerFrame = WorldSetting.MEGA_ASSESS_PER_FRAME;

        // GPU Upload Throttle
        this.megaGpuUploadBudget = WorldSetting.MAX_MEGA_GPU_UPLOADS_PER_FRAME;
        this.deferredUploads = new LongArrayList();
    }

    @Override
    protected void get() {

        // Internal
        this.worldRenderManager = get(WorldRenderManager.class);
        this.worldStreamManager = get(WorldStreamManager.class);
        this.chunkStreamManager = get(ChunkStreamManager.class);
        this.worldStreamingThreadHandle = getThreadHandleFromThreadName(EngineSetting.WORLD_STREAMING_THREAD_NAME);
    }

    @Override
    protected void update() {

        this.gpuUploadsThisFrame = 0;

        ObjectArrayList<GridInstance> grids = worldStreamManager.getGrids();
        Object[] elements = grids.elements();
        int size = grids.size();

        for (int i = 0; i < size; i++)
            assessActiveMegas((GridInstance) elements[i]);
    }

    // Grid Events \\

    void onGridRebuilt(GridInstance gridInstance) {
        flushActiveMegas(gridInstance);
    }

    void onGridRemoved(GridInstance gridInstance) {
        flushActiveMegas(gridInstance);
    }

    void onGridMoved(GridInstance gridInstance) {

        int megaMax = computeMegaMax(gridInstance);
        var iterator = gridInstance.getActiveMegaChunks().long2ObjectEntrySet().iterator();

        while (iterator.hasNext()) {

            var entry = iterator.next();
            long megaCoord = entry.getLongKey();

            if (gridInstance.getGridSlotForChunk(megaCoord) == null && unloadMega(entry.getValue(), megaCoord, megaMax))
                iterator.remove();
        }
    }

    // Mega Max \\

    private int computeMegaMax(GridInstance gridInstance) {
        return (gridInstance.getTotalSlots() / megaScale) + megaPoolMaxOverflow;
    }

    // Flush \\

    private void flushActiveMegas(GridInstance gridInstance) {

        Long2ObjectLinkedOpenHashMap<MegaChunkInstance> activeMegaChunks = gridInstance.getActiveMegaChunks();
        int megaMax = computeMegaMax(gridInstance);

        var iterator = activeMegaChunks.long2ObjectEntrySet().iterator();

        while (iterator.hasNext()) {

            var entry = iterator.next();
            long megaCoord = entry.getLongKey();
            MegaChunkInstance megaChunkInstance = entry.getValue();

            iterator.remove();

            MegaDataSyncContainer megaDataSyncContainer = megaChunkInstance.getMegaDataSyncContainer();

            if (!megaDataSyncContainer.tryAcquire()) {
                activeMegaChunks.put(megaCoord, megaChunkInstance);
                continue;
            }

            try {
                worldRenderManager.removeMegaInstance(megaCoord);
                megaChunkInstance.reset();
            } finally {
                megaDataSyncContainer.release();
            }

            if (megaPool.size() < megaMax)
                megaPool.push(megaChunkInstance);
            else
                megaChunkInstance.dispose();
        }
    }

    // Batching \\

    MegaChunkInstance resolveMegaForChunk(ChunkInstance chunkInstance, GridInstance gridInstance) {

        Long2ObjectLinkedOpenHashMap<MegaChunkInstance> activeMegaChunks = gridInstance.getActiveMegaChunks();
        int megaMax = computeMegaMax(gridInstance);

        long megaCoord = Coordinate2Long.toMegaChunkCoordinate(chunkInstance.getCoordinate());
        MegaChunkInstance megaChunkInstance = activeMegaChunks.get(megaCoord);

        if (megaChunkInstance != null)
            return megaChunkInstance;

        megaChunkInstance = createMega(megaCoord, gridInstance, megaMax, activeMegaChunks);

        if (megaChunkInstance == null)
            return null;

        activeMegaChunks.put(megaCoord, megaChunkInstance);

        return megaChunkInstance;
    }

    void mergeIntoMega(ChunkInstance chunkInstance, MegaChunkInstance megaChunkInstance, long expectedMegaCoordinate) {
        megaMergeBranch.mergeChunkIntoMega(chunkInstance, megaChunkInstance, expectedMegaCoordinate);
    }

    private MegaChunkInstance createMega(
            long megaCoord,
            GridInstance gridInstance,
            int megaMax,
            Long2ObjectLinkedOpenHashMap<MegaChunkInstance> activeMegaChunks) {

        if (!megaPool.isEmpty()) {

            MegaChunkInstance pooledMegaChunkInstance = megaPool.top();
            MegaDataSyncContainer megaDataSyncContainer = pooledMegaChunkInstance.getMegaDataSyncContainer();

            if (!megaDataSyncContainer.tryAcquire())
                return null;

            try {
                megaPool.pop();
                return configureMega(pooledMegaChunkInstance, megaCoord, gridInstance);
            } finally {
                megaDataSyncContainer.release();
            }
        }

        if (activeMegaChunks.size() >= megaMax)
            return null;

        return configureMega(create(MegaChunkInstance.class), megaCoord, gridInstance);
    }

    private MegaChunkInstance configureMega(
            MegaChunkInstance megaChunkInstance,
            long megaCoord,
            GridInstance gridInstance) {

        megaChunkInstance.constructor(
                worldRenderManager,
                gridInstance.getWorldHandle(),
                megaCoord,
                chunkStreamManager.getChunkVAO(),
                megaScale);

        return megaChunkInstance;
    }

    // Assessment \\

    private void assessActiveMegas(GridInstance gridInstance) {

        Long2ObjectLinkedOpenHashMap<MegaChunkInstance> activeMegaChunks = gridInstance.getActiveMegaChunks();

        if (activeMegaChunks.isEmpty())
            return;

        int megaMax = computeMegaMax(gridInstance);
        int assessCount = Math.min(megaAssessPerFrame, activeMegaChunks.size());

        deferredUploads.clear();

        for (int assessed = 0; assessed < assessCount; assessed++) {

            long megaCoord = activeMegaChunks.firstLongKey();
            MegaChunkInstance megaChunkInstance = activeMegaChunks.getAndMoveToLast(megaCoord);
            MegaDataSyncContainer megaDataSyncContainer = megaChunkInstance.getMegaDataSyncContainer();
            GridSlotHandle gridSlotHandle = gridInstance.getGridSlotForChunk(megaCoord);

            if (gridSlotHandle == null) {

                if (unloadMega(megaChunkInstance, megaCoord, megaMax))
                    activeMegaChunks.remove(megaCoord);

                continue;
            }

            MegaQueueOperation megaQueueOperation = determineOperation(gridInstance, megaChunkInstance, megaCoord,
                    megaDataSyncContainer, gridSlotHandle);

            switch (megaQueueOperation) {
                case ASSESS -> megaAssessBranch.assessMega(megaChunkInstance);
                case RENDER -> {
                    if (gpuUploadsThisFrame < megaGpuUploadBudget) {
                        megaRenderBranch.renderMega(megaChunkInstance, megaDataSyncContainer);
                        gpuUploadsThisFrame++;
                    } else
                        deferredUploads.add(megaCoord);
                }
                case TREE_BUILD -> megaTreeBuildBranch.buildTrees(megaChunkInstance);
                case TREE_RENDER -> {
                    if (gpuUploadsThisFrame < megaGpuUploadBudget) {
                        megaTreeRenderBranch.renderTrees(megaChunkInstance, megaDataSyncContainer);
                        gpuUploadsThisFrame++;
                    } else
                        deferredUploads.add(megaCoord);
                }
                case DUMP -> megaDumpBranch.dumpMega(megaChunkInstance, megaDataSyncContainer, megaCoord);
                case SKIP -> {
                }
            }
        }

        for (int i = deferredUploads.size() - 1; i >= 0; i--)
            gridInstance.promoteMega(deferredUploads.getLong(i));
    }

    private MegaQueueOperation determineOperation(
            GridInstance gridInstance,
            MegaChunkInstance megaChunkInstance,
            long megaCoord,
            MegaDataSyncContainer megaDataSyncContainer,
            GridSlotHandle gridSlotHandle) {

        if (!megaDataSyncContainer.tryAcquire())
            return MegaQueueOperation.SKIP;

        try {
            GridSlotDetailLevel gridSlotDetailLevel = gridSlotHandle.getDetailLevel();

            MegaData toDumpMegaData = MegaDataUtility.nextToDump(megaDataSyncContainer.getData(), gridSlotDetailLevel);

            if (toDumpMegaData != null)
                return worldRenderManager.isMegaStandingIn(gridInstance, megaCoord)
                        ? MegaQueueOperation.SKIP
                        : MegaQueueOperation.DUMP;

            MegaData toLoadMegaData = MegaDataUtility.nextToLoad(megaDataSyncContainer.getData(), gridSlotDetailLevel);

            if (toLoadMegaData == null)
                return MegaQueueOperation.SKIP;

            MegaQueueOperation megaQueueOperation = toOperation(toLoadMegaData);

            if (megaQueueOperation == MegaQueueOperation.TREE_BUILD
                    && (!worldStreamingThreadHandle.hasCapacity()
                            || !megaDataSyncContainer.beginWorkLocked(WorldSetting.MEGA_WORK_TREE)))
                return MegaQueueOperation.SKIP;

            return megaQueueOperation;
        } finally {
            megaDataSyncContainer.release();
        }
    }

    private MegaQueueOperation toOperation(MegaData stageMegaData) {
        return switch (stageMegaData) {
            case BATCH_DATA -> MegaQueueOperation.ASSESS;
            case RENDER_DATA -> MegaQueueOperation.RENDER;
            case TREE_DATA -> MegaQueueOperation.TREE_BUILD;
            case TREE_RENDER_DATA -> MegaQueueOperation.TREE_RENDER;
            default -> MegaQueueOperation.SKIP;
        };
    }

    // Unload \\

    private boolean unloadMega(MegaChunkInstance megaChunkInstance, long megaCoord, int megaMax) {

        MegaDataSyncContainer megaDataSyncContainer = megaChunkInstance.getMegaDataSyncContainer();

        if (!megaDataSyncContainer.tryAcquire())
            return false;

        try {
            worldRenderManager.removeMegaInstance(megaCoord);
            megaChunkInstance.reset();
        } finally {
            megaDataSyncContainer.release();
        }

        if (megaPool.size() < megaMax)
            megaPool.push(megaChunkInstance);
        else
            megaChunkInstance.dispose();

        return true;
    }

    // Invalidation \\

    void invalidateMegaForChunk(long chunkCoordinate) {

        long megaCoord = Coordinate2Long.toMegaChunkCoordinate(chunkCoordinate);

        ObjectArrayList<GridInstance> grids = worldStreamManager.getGrids();
        Object[] elements = grids.elements();
        int size = grids.size();

        for (int i = 0; i < size; i++) {

            GridInstance gridInstance = (GridInstance) elements[i];
            MegaChunkInstance megaChunkInstance = gridInstance.getActiveMegaChunks().get(megaCoord);

            if (megaChunkInstance == null)
                continue;

            MegaDataSyncContainer megaDataSyncContainer = megaChunkInstance.getMegaDataSyncContainer();

            megaDataSyncContainer.acquire();

            try {
                worldRenderManager.removeMegaInstance(megaCoord);
                clearChunkBatchFlags(megaChunkInstance);
                megaChunkInstance.reset();
            } finally {
                megaDataSyncContainer.release();
            }
        }
    }

    void invalidateMegaTrees(long chunkCoordinate) {

        long megaCoord = Coordinate2Long.toMegaChunkCoordinate(chunkCoordinate);

        ObjectArrayList<GridInstance> grids = worldStreamManager.getGrids();
        Object[] elements = grids.elements();
        int size = grids.size();

        for (int i = 0; i < size; i++) {

            MegaChunkInstance megaChunkInstance = ((GridInstance) elements[i]).getActiveMegaChunks().get(megaCoord);

            if (megaChunkInstance == null)
                continue;

            MegaDataSyncContainer megaDataSyncContainer = megaChunkInstance.getMegaDataSyncContainer();

            megaDataSyncContainer.acquire();

            try {
                MegaDataUtility.cascadeClear(MegaData.TREE_DATA, megaDataSyncContainer.getData());
            } finally {
                megaDataSyncContainer.release();
            }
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
                chunkDataSyncContainer.getData()[ChunkData.BATCH_DATA.index] = false;
            } finally {
                chunkDataSyncContainer.release();
            }
        }
    }
}