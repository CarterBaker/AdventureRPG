package application.bootstrap.worldpipeline.chunkstreammanager;

import application.bootstrap.entitypipeline.npcmanager.NpcManager;
import application.bootstrap.entitypipeline.remainsmanager.RemainsManager;
import application.bootstrap.savepipeline.savemanager.SaveManager;
import application.bootstrap.worldpipeline.WorldSetting;
import application.bootstrap.worldpipeline.blockmanager.BlockManager;
import application.bootstrap.worldpipeline.chunk.ChunkData;
import application.bootstrap.worldpipeline.chunk.ChunkDataSyncContainer;
import application.bootstrap.worldpipeline.chunk.ChunkDataUtility;
import application.bootstrap.worldpipeline.chunk.ChunkInstance;
import application.bootstrap.worldpipeline.grid.GridInstance;
import application.bootstrap.worldpipeline.gridslot.GridSlotDetailLevel;
import application.bootstrap.worldpipeline.gridslot.GridSlotHandle;
import application.bootstrap.worldpipeline.treemanager.TreeManager;
import application.bootstrap.worldpipeline.world.GlobeFrameStruct;
import application.bootstrap.worldpipeline.world.WorldEditRegionStruct;
import application.bootstrap.worldpipeline.worlditemmanager.WorldItemPlacementSystem;
import application.bootstrap.worldpipeline.worldrendermanager.RenderType;
import application.bootstrap.worldpipeline.worldrendermanager.WorldRenderManager;
import application.bootstrap.worldpipeline.worldstreammanager.WorldStreamManager;
import application.kernel.threadpipeline.thread.ThreadHandle;
import engine.root.EngineSetting;
import engine.root.ManagerPackage;
import engine.util.mathematics.extras.Coordinate2Long;
import engine.util.queue.QueueInstance;
import engine.util.queue.QueueItemHandle;
import it.unimi.dsi.fastutil.ints.Int2ObjectOpenHashMap;
import it.unimi.dsi.fastutil.longs.Long2ObjectLinkedOpenHashMap;
import it.unimi.dsi.fastutil.longs.LongArrayList;
import it.unimi.dsi.fastutil.longs.LongLinkedOpenHashSet;
import it.unimi.dsi.fastutil.objects.ObjectArrayList;

class ChunkQueueManager extends ManagerPackage {

    /*
     * Drives the per-frame chunk queue for every grid: scan, load, assess.
     * Each frame first sweeps the grid's prioritized slots nearest first, so
     * the ground around the player claims the pool and the upload budget
     * before any farther chunk, and the round robin then walks only the chunks
     * beyond it. Admission and dispatch are both paced by the WorldStreaming
     * pool's capacity and per-frame budgets, and GPU uploads by their own
     * budget, so streaming never outruns the pipeline or stalls a frame. An
     * upload the budget turns away keeps its place at the front of the round
     * robin, so a ready chunk reaches the GPU next frame instead of a full
     * pass later. Pooled chunks are reused only under their own lock, and
     * unloading a chunk invalidates any mega it fed. A live edit restreams
     * only the grid's chunks its region reaches, nearest first, and leaves
     * every other chunk standing. Every chunk leaves through clearChunk(),
     * which takes back all it handed the renderers, its world items included,
     * and sends the NPCs living in it out of the world with them. The moment a
     * grid moves, every chunk it left behind is queued to unload, its pending
     * loads are dropped and the scan starts over from the nearest slot, so
     * loads queue nearest first; unloads drain on their own budget, a chunk
     * with an async task still reserved waiting for it, and no fresh chunk is
     * made while the grid already holds more than it streams, so travelling
     * far and fast never holds more than the grid around the player. A removed
     * grid keeps draining until its last chunk is pooled. Out in space, where
     * the ground is hidden, a grid loads nothing and lets go of what it holds
     * on the same budget, so coming down on another planet has nothing left to
     * clear. A chunk's trees are a layer of their own: refreshTrees() redraws
     * them alone, at once for a change the player made and through the stream
     * for one the world made, never touching the chunk's terrain or its
     * neighbors.
     */

    // Internal
    private BlockManager blockManager;
    private TreeManager treeManager;
    private WorldStreamManager worldStreamManager;
    private ChunkStreamManager chunkStreamManager;
    private WorldRenderManager worldRenderManager;
    private WorldItemPlacementSystem worldItemPlacementSystem;
    private NpcManager npcManager;
    private RemainsManager remainsManager;
    private SaveManager saveManager;
    private ThreadHandle worldStreamingThreadHandle;

    // Branches
    private GenerationBranch generationBranch;
    private AssessmentBranch assessmentBranch;
    private BuildBranch buildBranch;
    private MergeBranch mergeBranch;
    private ItemLoadBranch itemLoadBranch;
    private ItemStandBranch itemStandBranch;
    private ItemRenderBranch itemRenderBranch;
    private TreeBuildBranch treeBuildBranch;
    private TreeRenderBranch treeRenderBranch;
    private BatchBranch batchBranch;
    private RenderBranch renderBranch;
    private DumpBranch dumpBranch;

    // Block IDs
    private short airBlockId;

    // Queue
    private QueueInstance chunkQueueInstance;
    private Int2ObjectOpenHashMap<ChunkQueueItem> id2QueueItem;

    // Retired
    private ObjectArrayList<GridInstance> retiredGrids;

    // Pool
    private ObjectArrayList<ChunkInstance> chunkPool;
    private int chunkPoolMaxOverflow;

    // Frame
    private GlobeFrameStruct globeFrameStruct;

    // Streaming
    private int maxChunkStreamPerBatch;
    private int maxChunkUnloadsPerFrame;

    // Settings
    private int itemStandDataIndex;
    private int itemRenderDataIndex;
    private int treeDataIndex;
    private int treeRenderDataIndex;

    // Admission Backpressure
    private int maxChunkAdmissionsPerFrame;
    private int maxQueuedLoadRequests;

    // GPU Upload Throttle
    private int chunkGpuUploadBudget;
    private int gpuUploadsThisFrame;
    private LongArrayList deferredUploads;

    // Internal \\

    @Override
    protected void create() {

        // Branches
        this.generationBranch = create(GenerationBranch.class);
        this.assessmentBranch = create(AssessmentBranch.class);
        this.buildBranch = create(BuildBranch.class);
        this.mergeBranch = create(MergeBranch.class);
        this.itemLoadBranch = create(ItemLoadBranch.class);
        this.itemStandBranch = create(ItemStandBranch.class);
        this.itemRenderBranch = create(ItemRenderBranch.class);
        this.treeBuildBranch = create(TreeBuildBranch.class);
        this.treeRenderBranch = create(TreeRenderBranch.class);
        this.batchBranch = create(BatchBranch.class);
        this.renderBranch = create(RenderBranch.class);
        this.dumpBranch = create(DumpBranch.class);

        // Queue
        this.chunkQueueInstance = create(QueueInstance.class);
        this.chunkQueueInstance.constructor(WorldSetting.MAX_CHUNK_STREAM_PER_FRAME,
                WorldSetting.MAX_CHUNK_STREAM_PER_BATCH);
        this.id2QueueItem = new Int2ObjectOpenHashMap<>();

        for (ChunkQueueItem item : ChunkQueueItem.VALUES) {
            QueueItemHandle queueItemHandle = chunkQueueInstance.addQueueItem(item.name());

            id2QueueItem.put(queueItemHandle.getQueueItemID(), item);
        }

        // Retired
        this.retiredGrids = new ObjectArrayList<>();

        // Pool
        this.chunkPool = new ObjectArrayList<>();
        this.chunkPoolMaxOverflow = WorldSetting.CHUNK_POOL_MAX_OVERFLOW;
        this.globeFrameStruct = new GlobeFrameStruct();

        // Streaming
        this.maxChunkStreamPerBatch = WorldSetting.MAX_CHUNK_STREAM_PER_BATCH;
        this.maxChunkUnloadsPerFrame = WorldSetting.MAX_CHUNK_UNLOADS_PER_FRAME;

        // Settings
        this.itemStandDataIndex = ChunkData.ITEM_STAND_DATA.index;
        this.itemRenderDataIndex = ChunkData.ITEM_RENDER_DATA.index;
        this.treeDataIndex = ChunkData.TREE_DATA.index;
        this.treeRenderDataIndex = ChunkData.TREE_RENDER_DATA.index;

        // Admission Backpressure
        this.maxChunkAdmissionsPerFrame = WorldSetting.MAX_CHUNK_STREAM_PER_FRAME;
        this.maxQueuedLoadRequests = WorldSetting.MAX_CHUNK_STREAM_PER_QUEUE;

        // GPU Upload Throttle
        this.chunkGpuUploadBudget = WorldSetting.MAX_CHUNK_GPU_UPLOADS_PER_FRAME;
        this.deferredUploads = new LongArrayList();
    }

    @Override
    protected void get() {

        // Internal
        this.blockManager = get(BlockManager.class);
        this.treeManager = get(TreeManager.class);
        this.worldStreamManager = get(WorldStreamManager.class);
        this.chunkStreamManager = get(ChunkStreamManager.class);
        this.worldRenderManager = get(WorldRenderManager.class);
        this.worldItemPlacementSystem = get(WorldItemPlacementSystem.class);
        this.npcManager = get(NpcManager.class);
        this.remainsManager = get(RemainsManager.class);
        this.saveManager = get(SaveManager.class);
        this.worldStreamingThreadHandle = getThreadHandleFromThreadName(EngineSetting.WORLD_STREAMING_THREAD_NAME);
    }

    @Override
    protected void awake() {
        this.airBlockId = (short) blockManager.getBlockIDFromBlockName(WorldSetting.AIR_BLOCK_NAME);
    }

    @Override
    protected void update() {

        this.gpuUploadsThisFrame = 0;
        drainRetiredGrids();
        sweepPriorityChunks();
        executeQueue();
    }

    // Load \\

    private void loadQueue(GridInstance gridInstance) {

        if (!worldStreamingThreadHandle.hasCapacity())
            return;

        LongLinkedOpenHashSet loadRequests = gridInstance.getLoadRequests();
        Long2ObjectLinkedOpenHashMap<ChunkInstance> activeChunks = gridInstance.getActiveChunks();

        var iterator = loadRequests.iterator();
        int loaded = 0;

        while (iterator.hasNext() && loaded < maxChunkAdmissionsPerFrame) {

            long chunkCoordinate = iterator.nextLong();

            if (chunkPool.isEmpty()) {

                if (activeChunks.size() >= gridInstance.getTotalSlots() + chunkPoolMaxOverflow)
                    break;

                iterator.remove();

                ChunkInstance freshChunkInstance = create(ChunkInstance.class);

                gridInstance.resolveFrame(chunkCoordinate, globeFrameStruct);
                freshChunkInstance.constructor(
                        worldRenderManager,
                        gridInstance.getWorldHandle(),
                        chunkCoordinate,
                        globeFrameStruct.getCanonicalCoordinate(),
                        globeFrameStruct.getTurns(),
                        chunkStreamManager.getChunkVAO(),
                        airBlockId,
                        blockManager,
                        treeManager,
                        activeChunks);

                activeChunks.put(chunkCoordinate, freshChunkInstance);
                loaded++;
                continue;
            }

            ChunkInstance pooledChunkInstance = chunkPool.top();
            ChunkDataSyncContainer chunkDataSyncContainer = pooledChunkInstance.getChunkDataSyncContainer();

            if (!chunkDataSyncContainer.tryAcquire())
                break;

            try {
                chunkPool.pop();
                iterator.remove();

                gridInstance.resolveFrame(chunkCoordinate, globeFrameStruct);
                pooledChunkInstance.constructor(
                        worldRenderManager,
                        gridInstance.getWorldHandle(),
                        chunkCoordinate,
                        globeFrameStruct.getCanonicalCoordinate(),
                        globeFrameStruct.getTurns(),
                        chunkStreamManager.getChunkVAO(),
                        airBlockId,
                        blockManager,
                        treeManager,
                        activeChunks);
            } finally {
                chunkDataSyncContainer.release();
            }

            activeChunks.put(chunkCoordinate, pooledChunkInstance);
            loaded++;
        }
    }

    // Grid Events \\

    void onGridRebuilt(GridInstance gridInstance) {

        gridInstance.getLoadRequests().clear();
        gridInstance.getUnloadRequests().clear();
        flushActiveChunks(gridInstance);
    }

    void onGridRemoved(GridInstance gridInstance) {

        onGridRebuilt(gridInstance);

        if (!gridInstance.getActiveChunks().isEmpty())
            retiredGrids.add(gridInstance);
    }

    void onGridMoved(GridInstance gridInstance) {

        LongLinkedOpenHashSet unloadRequests = gridInstance.getUnloadRequests();
        boolean checkFrames = gridInstance.takeStaleFrames();
        var activeIterator = gridInstance.getActiveChunks().long2ObjectEntrySet().fastIterator();

        while (activeIterator.hasNext()) {

            var entry = activeIterator.next();
            long chunkCoordinate = entry.getLongKey();

            if (gridInstance.getGridSlotForChunk(chunkCoordinate) == null) {
                unloadRequests.add(chunkCoordinate);
                continue;
            }

            if (!checkFrames)
                continue;

            gridInstance.resolveFrame(chunkCoordinate, globeFrameStruct);

            GlobeFrameStruct loadedGlobeFrameStruct = entry.getValue().getFrame();

            if (!loadedGlobeFrameStruct.matches(globeFrameStruct.getCanonicalCoordinate(), globeFrameStruct.getTurns()))
                unloadRequests.add(chunkCoordinate);
        }

        gridInstance.getLoadRequests().clear();
        gridInstance.restartScan();
    }

    // Restream \\

    void restreamRegion(GridInstance gridInstance, WorldEditRegionStruct worldEditRegionStruct) {

        Long2ObjectLinkedOpenHashMap<ChunkInstance> activeChunks = gridInstance.getActiveChunks();
        LongLinkedOpenHashSet loadRequests = gridInstance.getLoadRequests();
        LongLinkedOpenHashSet unloadRequests = gridInstance.getUnloadRequests();

        for (int i = gridInstance.getTotalSlots() - 1; i >= 0; i--) {

            long chunkCoordinate = gridInstance.getChunkCoordinateForSlot(gridInstance.getGridCoordinate(i));

            if (!worldEditRegionStruct.reaches(gridInstance, chunkCoordinate, 1))
                continue;

            ChunkInstance chunkInstance = activeChunks.get(chunkCoordinate);

            if (chunkInstance == null)
                continue;

            if (!unloadChunk(gridInstance, chunkCoordinate, chunkInstance)) {
                unloadRequests.add(chunkCoordinate);
                continue;
            }

            activeChunks.remove(chunkCoordinate);
            unloadRequests.remove(chunkCoordinate);
            loadRequests.addAndMoveToFirst(chunkCoordinate);
        }
    }

    // Queue Execution \\

    private void executeQueue() {
        while (true) {

            QueueItemHandle nextQueueItemHandle = chunkQueueInstance.getNextQueueItem();

            if (nextQueueItemHandle == null)
                break;

            ChunkQueueItem queueItem = id2QueueItem.get(nextQueueItemHandle.getQueueItemID());

            ObjectArrayList<GridInstance> grids = worldStreamManager.getGrids();
            Object[] elements = grids.elements();
            int size = grids.size();

            switch (queueItem) {
                case SCAN_GRID_SLOTS -> {
                    for (int i = 0; i < size; i++)
                        scanGridSlots((GridInstance) elements[i]);
                }
                case LOAD -> {
                    for (int i = 0; i < size; i++)
                        loadQueue((GridInstance) elements[i]);
                }
                case ASSESS_ACTIVE_CHUNKS -> {
                    for (int i = 0; i < size; i++)
                        assessActiveChunks((GridInstance) elements[i]);
                }
            }
        }
    }

    // Grid Scan \\

    private void scanGridSlots(GridInstance gridInstance) {

        Long2ObjectLinkedOpenHashMap<ChunkInstance> activeChunks = gridInstance.getActiveChunks();
        LongLinkedOpenHashSet loadRequests = gridInstance.getLoadRequests();

        if (gridInstance.isGroundHidden()) {
            loadRequests.clear();
            return;
        }

        if (loadRequests.size() >= maxQueuedLoadRequests)
            return;

        int scanCount = Math.min(WorldSetting.GRID_SLOTS_SCAN_PER_FRAME, gridInstance.getTotalSlots());

        for (int i = 0; i < scanCount; i++) {
            GridSlotHandle gridSlotHandle = gridInstance.getNextScanSlot();
            long chunkCoordinate = gridSlotHandle.getChunkCoordinate();

            if (!activeChunks.containsKey(chunkCoordinate))
                loadRequests.add(chunkCoordinate);
        }
    }

    // Priority Sweep \\

    private void sweepPriorityChunks() {

        ObjectArrayList<GridInstance> grids = worldStreamManager.getGrids();
        Object[] elements = grids.elements();
        int size = grids.size();

        for (int i = 0; i < size; i++)
            sweepPriorityChunks((GridInstance) elements[i]);
    }

    private void sweepPriorityChunks(GridInstance gridInstance) {

        Long2ObjectLinkedOpenHashMap<ChunkInstance> activeChunks = gridInstance.getActiveChunks();
        LongLinkedOpenHashSet unloadRequests = gridInstance.getUnloadRequests();
        int prioritySlotCount = gridInstance.getPrioritySlotCount();

        for (int i = 0; i < prioritySlotCount; i++) {

            long gridCoordinate = gridInstance.getGridCoordinate(i);
            long chunkCoordinate = gridInstance.getChunkCoordinateForSlot(gridCoordinate);
            ChunkInstance chunkInstance = activeChunks.get(chunkCoordinate);

            if (chunkInstance == null || unloadRequests.contains(chunkCoordinate))
                continue;

            executeOperation(gridInstance, chunkCoordinate, chunkInstance, gridInstance.getGridSlot(gridCoordinate));
        }
    }

    // Assessment \\

    private void assessActiveChunks(GridInstance gridInstance) {

        Long2ObjectLinkedOpenHashMap<ChunkInstance> activeChunks = gridInstance.getActiveChunks();

        unloadRequestedChunks(gridInstance);

        if (activeChunks.isEmpty())
            return;

        int assessCount = Math.min(maxChunkStreamPerBatch, activeChunks.size());

        deferredUploads.clear();

        for (int assessed = 0; assessed < assessCount; assessed++) {

            long chunkCoordinate = activeChunks.firstLongKey();
            ChunkInstance chunkInstance = activeChunks.getAndMoveToLast(chunkCoordinate);

            if (gridInstance.getUnloadRequests().contains(chunkCoordinate))
                continue;

            GridSlotHandle gridSlotHandle = gridInstance.getGridSlotForChunk(chunkCoordinate);

            if (gridSlotHandle == null || gridInstance.isGroundHidden()) {
                gridInstance.getUnloadRequests().add(chunkCoordinate);
                continue;
            }

            if (gridSlotHandle.getDetailLevel().prioritized)
                continue;

            executeOperation(gridInstance, chunkCoordinate, chunkInstance, gridSlotHandle);
        }

        for (int i = deferredUploads.size() - 1; i >= 0; i--)
            gridInstance.promoteChunk(deferredUploads.getLong(i));
    }

    private void executeOperation(
            GridInstance gridInstance,
            long chunkCoordinate,
            ChunkInstance chunkInstance,
            GridSlotHandle gridSlotHandle) {
        switch (determineQueueOperation(gridInstance, chunkInstance, gridSlotHandle)) {
            case LOAD -> generationBranch.getNewChunk(chunkInstance);
            case ASSESSMENT -> assessmentBranch.assessChunk(chunkInstance);
            case BUILD -> buildBranch.buildChunk(chunkInstance);
            case MERGE -> mergeBranch.mergeChunk(chunkInstance);
            case ITEM_LOAD -> itemLoadBranch.loadItems(chunkInstance);
            case ITEM_STAND -> itemStandBranch.standItems(chunkInstance);
            case ITEM_RENDER -> itemRenderBranch.renderItems(chunkInstance);
            case TREE_BUILD -> treeBuildBranch.buildTrees(chunkInstance);
            case TREE_RENDER -> {
                if (gpuUploadsThisFrame < chunkGpuUploadBudget) {
                    treeRenderBranch.renderTrees(chunkInstance);
                    gpuUploadsThisFrame++;
                } else
                    deferredUploads.add(chunkCoordinate);
            }
            case BATCH -> batchBranch.batchChunk(chunkInstance, gridInstance);
            case RENDER -> {
                if (gpuUploadsThisFrame < chunkGpuUploadBudget) {
                    renderBranch.renderChunk(chunkInstance);
                    gpuUploadsThisFrame++;
                } else
                    deferredUploads.add(chunkCoordinate);
            }
            case DUMP -> dumpBranch.dumpChunkData(gridInstance, chunkInstance, gridSlotHandle);
            case SKIP -> {
            }
        }
    }

    // Unload \\

    private void drainRetiredGrids() {
        for (int i = retiredGrids.size() - 1; i >= 0; i--) {

            GridInstance gridInstance = retiredGrids.get(i);

            unloadRequestedChunks(gridInstance);

            if (gridInstance.getActiveChunks().isEmpty())
                retiredGrids.remove(i);
        }
    }

    private void unloadRequestedChunks(GridInstance gridInstance) {

        Long2ObjectLinkedOpenHashMap<ChunkInstance> activeChunks = gridInstance.getActiveChunks();
        var iterator = gridInstance.getUnloadRequests().iterator();
        int attempted = 0;

        while (iterator.hasNext() && attempted < maxChunkUnloadsPerFrame) {

            long chunkCoordinate = iterator.nextLong();
            ChunkInstance chunkInstance = activeChunks.get(chunkCoordinate);

            if (chunkInstance == null) {
                iterator.remove();
                continue;
            }

            attempted++;

            if (!unloadChunk(gridInstance, chunkCoordinate, chunkInstance))
                continue;

            iterator.remove();
            activeChunks.remove(chunkCoordinate);
        }
    }

    private boolean unloadChunk(GridInstance gridInstance, long chunkCoordinate, ChunkInstance chunkInstance) {

        ChunkDataSyncContainer chunkDataSyncContainer = chunkInstance.getChunkDataSyncContainer();

        if (!chunkDataSyncContainer.tryAcquire())
            return false;

        try {

            if (chunkDataSyncContainer.hasWorkLocked())
                return false;

            clearChunk(chunkCoordinate, chunkInstance);
        } finally {
            chunkDataSyncContainer.release();
        }

        worldStreamManager.invalidateMegaForChunk(chunkCoordinate);
        recycleChunk(gridInstance, chunkInstance);

        return true;
    }

    private void clearChunk(long chunkCoordinate, ChunkInstance chunkInstance) {

        boolean[] data = chunkInstance.getChunkDataSyncContainer().getData();

        if (data[itemStandDataIndex]) {
            npcManager.despawnResidents(chunkCoordinate);
            remainsManager.foldRemains(chunkInstance);
            saveManager.foldVehicles(chunkInstance);
        }

        if (data[itemRenderDataIndex])
            worldItemPlacementSystem.pullChunkFromRenderer(chunkCoordinate);

        worldRenderManager.removeChunkInstance(chunkCoordinate);
        worldRenderManager.removeChunkTrees(chunkCoordinate);
        chunkInstance.reset();
    }

    private void recycleChunk(GridInstance gridInstance, ChunkInstance chunkInstance) {
        if (chunkPool.size() < gridInstance.getTotalSlots() + chunkPoolMaxOverflow)
            chunkPool.push(chunkInstance);
        else
            chunkInstance.dispose();
    }

    // Flush \\

    private void flushActiveChunks(GridInstance gridInstance) {

        LongLinkedOpenHashSet unloadRequests = gridInstance.getUnloadRequests();
        var iterator = gridInstance.getActiveChunks().long2ObjectEntrySet().iterator();

        while (iterator.hasNext()) {

            var entry = iterator.next();
            long chunkCoordinate = entry.getLongKey();

            if (unloadChunk(gridInstance, chunkCoordinate, entry.getValue()))
                iterator.remove();
            else
                unloadRequests.add(chunkCoordinate);
        }
    }

    // Operation \\

    private QueueOperation determineQueueOperation(
            GridInstance gridInstance,
            ChunkInstance chunkInstance,
            GridSlotHandle gridSlotHandle) {

        ChunkDataSyncContainer chunkDataSyncContainer = chunkInstance.getChunkDataSyncContainer();

        if (!chunkDataSyncContainer.tryAcquire())
            return QueueOperation.SKIP;

        try {
            GridSlotDetailLevel gridSlotDetailLevel = gridSlotHandle.getDetailLevel();

            long chunkCoordinate = chunkInstance.getCoordinate();
            boolean coveredByMega = !gridInstance.getChunkRenderQueue().containsKey(chunkCoordinate);
            boolean needsIndividualRender = !coveredByMega
                    || !worldRenderManager.isMegaRendered(Coordinate2Long.toMegaChunkCoordinate(chunkCoordinate));

            boolean partOfMegaBlock = coveredByMega && gridSlotDetailLevel.renderType == RenderType.BATCHED;

            boolean treesDrawnIndividually = !coveredByMega
                    || (chunkDataSyncContainer.getData()[treeRenderDataIndex]
                            && !worldRenderManager.isMegaTreesDrawn(
                                    Coordinate2Long.toMegaChunkCoordinate(chunkCoordinate)));

            ChunkData toDumpChunkData = ChunkDataUtility.nextToDump(
                    chunkDataSyncContainer.getData(), gridSlotDetailLevel, needsIndividualRender,
                    treesDrawnIndividually,
                    partOfMegaBlock);

            if (toDumpChunkData != null)
                return QueueOperation.DUMP;

            ChunkData toLoadChunkData = ChunkDataUtility.nextToLoad(
                    chunkDataSyncContainer.getData(), gridSlotDetailLevel, needsIndividualRender,
                    treesDrawnIndividually,
                    partOfMegaBlock);

            if (toLoadChunkData != null) {

                QueueOperation queueOperation = toOperation(toLoadChunkData);

                if (isAsyncOperation(queueOperation) && !worldStreamingThreadHandle.hasCapacity())
                    return QueueOperation.SKIP;

                if (!reserveAsyncWork(chunkDataSyncContainer, queueOperation))
                    return QueueOperation.SKIP;

                return queueOperation;
            }

            return QueueOperation.SKIP;
        } finally {
            chunkDataSyncContainer.release();
        }
    }

    private boolean isAsyncOperation(QueueOperation queueOperation) {
        return queueOperation == QueueOperation.LOAD
                || queueOperation == QueueOperation.BUILD
                || queueOperation == QueueOperation.MERGE
                || queueOperation == QueueOperation.ITEM_LOAD
                || queueOperation == QueueOperation.TREE_BUILD
                || queueOperation == QueueOperation.BATCH;
    }

    private QueueOperation toOperation(ChunkData stageChunkData) {
        return switch (stageChunkData) {
            case LOAD_DATA -> QueueOperation.LOAD;
            case ESSENTIAL_DATA -> QueueOperation.LOAD;
            case GENERATION_DATA -> QueueOperation.LOAD;
            case NEIGHBOR_DATA -> QueueOperation.ASSESSMENT;
            case BUILD_DATA -> QueueOperation.BUILD;
            case MERGE_DATA -> QueueOperation.MERGE;
            case RENDER_DATA -> QueueOperation.RENDER;
            case BATCH_DATA -> QueueOperation.BATCH;
            case ITEM_DATA -> QueueOperation.ITEM_LOAD;
            case ITEM_STAND_DATA -> QueueOperation.ITEM_STAND;
            case ITEM_RENDER_DATA -> QueueOperation.ITEM_RENDER;
            case TREE_DATA -> QueueOperation.TREE_BUILD;
            case TREE_RENDER_DATA -> QueueOperation.TREE_RENDER;
            default -> QueueOperation.SKIP;
        };
    }

    private boolean reserveAsyncWork(
            ChunkDataSyncContainer chunkDataSyncContainer,
            QueueOperation queueOperation) {
        return switch (queueOperation) {
            case LOAD -> chunkDataSyncContainer.beginWorkLocked(WorldSetting.CHUNK_WORK_LOAD);
            case BUILD -> chunkDataSyncContainer.beginWorkLocked(WorldSetting.CHUNK_WORK_BUILD);
            case MERGE -> chunkDataSyncContainer.beginWorkLocked(WorldSetting.CHUNK_WORK_MERGE);
            case ITEM_LOAD -> chunkDataSyncContainer.beginWorkLocked(WorldSetting.CHUNK_WORK_ITEM_LOAD);
            case TREE_BUILD -> chunkDataSyncContainer.beginWorkLocked(WorldSetting.CHUNK_WORK_TREE);
            case BATCH -> chunkDataSyncContainer.beginWorkLocked(WorldSetting.CHUNK_WORK_BATCH);
            default -> true;
        };
    }

    // Trees \\

    void refreshTrees(ChunkInstance chunkInstance, boolean immediate) {

        ChunkDataSyncContainer chunkDataSyncContainer = chunkInstance.getChunkDataSyncContainer();

        chunkDataSyncContainer.acquire();

        try {
            boolean[] data = chunkDataSyncContainer.getData();

            if (!data[treeDataIndex])
                return;

            if (!immediate || !treeBuildBranch.buildLocked(chunkInstance)) {
                ChunkDataUtility.cascadeClear(ChunkData.TREE_DATA, data);
                return;
            }

            if (data[treeRenderDataIndex])
                data[treeRenderDataIndex] = treeRenderBranch.uploadLocked(chunkInstance);
        } finally {
            chunkDataSyncContainer.release();
        }
    }

    // Invalidation \\

    void invalidateChunkBatch(ChunkInstance chunkInstance) {

        ChunkDataSyncContainer chunkDataSyncContainer = chunkInstance.getChunkDataSyncContainer();

        if (!chunkDataSyncContainer.tryAcquire())
            return;

        try {
            chunkDataSyncContainer.getData()[ChunkData.BATCH_DATA.index] = false;
        } finally {
            chunkDataSyncContainer.release();
        }
    }
}
