package application.bootstrap.worldpipeline.macrostreammanager;

import application.bootstrap.worldpipeline.WorldSetting;
import application.bootstrap.worldpipeline.grid.GridInstance;
import application.bootstrap.worldpipeline.macrochunk.MacroChunkInstance;
import application.bootstrap.worldpipeline.macrochunk.MacroDataSyncContainer;
import application.bootstrap.worldpipeline.world.GlobeFrameStruct;
import application.bootstrap.worldpipeline.world.WorldEditRegionStruct;
import application.bootstrap.worldpipeline.worldrendermanager.WorldRenderManager;
import application.bootstrap.worldpipeline.worldstreammanager.WorldStreamManager;
import application.kernel.threadpipeline.thread.ThreadHandle;
import engine.root.EngineSetting;
import engine.root.ManagerPackage;
import it.unimi.dsi.fastutil.longs.Long2ObjectLinkedOpenHashMap;
import it.unimi.dsi.fastutil.longs.Long2ObjectMap;
import it.unimi.dsi.fastutil.longs.LongArrayList;
import it.unimi.dsi.fastutil.longs.LongOpenHashSet;
import it.unimi.dsi.fastutil.objects.ObjectArrayList;
import it.unimi.dsi.fastutil.objects.ObjectIterator;

class MacroQueueManager extends ManagerPackage {

    /*
     * Drives the per-frame macro pipeline for every grid: re-anchor, admit,
     * assess. A macro tile is world-aligned, so walking re-places the resident
     * tiles and streams the ring's edge, and only a tile whose target moved,
     * its resolution band or its overlap with the chunk grid, is rebuilt,
     * drawing its old mesh until the new one lands. Builds are paced by the
     * MacroStreaming pool's capacity and uploads by their own budget, and a
     * macro with a build reserved is never recycled, so a pooled macro never
     * has work in flight. A removed grid releases its distant sea with it. A
     * live edit rebuilds only the tiles its region reaches, each drawing its
     * old mesh until the new one lands. On a globe a tile the chart comes to
     * lay on another face cell, or turned another way, is built again from
     * its new frame. Out in space, where the ground is hidden, a grid has no
     * ring and its tiles go a few a frame.
     */

    // Internal
    private WorldStreamManager worldStreamManager;
    private WorldRenderManager worldRenderManager;
    private ThreadHandle macroStreamingThreadHandle;

    // Branches
    private MacroRingBranch macroRingBranch;
    private MacroBuildBranch macroBuildBranch;
    private MacroRenderBranch macroRenderBranch;

    // Pool
    private ObjectArrayList<MacroChunkInstance> macroPool;
    private int macroPoolMaxOverflow;

    // Streaming
    private int maxMacroAdmissionsPerFrame;
    private int maxMacroAssessPerFrame;

    // GPU Upload Throttle
    private int macroGpuUploadBudget;
    private int gpuUploadsThisFrame;

    // Frame
    private GlobeFrameStruct globeFrameStruct;

    // Internal \\

    @Override
    protected void create() {

        // Branches
        this.macroRingBranch = create(MacroRingBranch.class);
        this.macroBuildBranch = create(MacroBuildBranch.class);
        this.macroRenderBranch = create(MacroRenderBranch.class);
        create(MacroCanopyBranch.class);
        create(MacroSettlementBranch.class);
        create(MacroTreeBranch.class);

        // Pool
        this.macroPool = new ObjectArrayList<>();
        this.macroPoolMaxOverflow = WorldSetting.MACRO_POOL_MAX_OVERFLOW;

        // Streaming
        this.maxMacroAdmissionsPerFrame = WorldSetting.MACRO_ADMISSIONS_PER_FRAME;
        this.maxMacroAssessPerFrame = WorldSetting.MACRO_ASSESS_PER_FRAME;

        // GPU Upload Throttle
        this.macroGpuUploadBudget = WorldSetting.MAX_MACRO_GPU_UPLOADS_PER_FRAME;

        // Frame
        this.globeFrameStruct = new GlobeFrameStruct();
    }

    @Override
    protected void get() {

        // Internal
        this.worldStreamManager = get(WorldStreamManager.class);
        this.worldRenderManager = get(WorldRenderManager.class);
        this.macroStreamingThreadHandle = getThreadHandleFromThreadName(WorldSetting.MACRO_STREAMING_THREAD_NAME);
    }

    @Override
    protected void update() {

        this.gpuUploadsThisFrame = 0;

        ObjectArrayList<GridInstance> grids = worldStreamManager.getGrids();
        Object[] elements = grids.elements();
        int size = grids.size();

        for (int i = 0; i < size; i++) {

            GridInstance gridInstance = (GridInstance) elements[i];

            if (gridInstance.isGroundHidden())
                gridInstance.resetMacroRing();
            else if (macroRingBranch.updateRing(gridInstance))
                placeActiveMacros(gridInstance);

            admitMacros(gridInstance);
            assessActiveMacros(gridInstance);
        }
    }

    // Grid Events \\

    void onGridRebuilt(GridInstance gridInstance) {

        flushActiveMacros(gridInstance);
        gridInstance.resetMacroRing();
    }

    void onGridRemoved(GridInstance gridInstance) {

        onGridRebuilt(gridInstance);
        worldRenderManager.disposeMacroWater(gridInstance);
    }

    // Restream \\

    void restreamRegion(GridInstance gridInstance, WorldEditRegionStruct worldEditRegionStruct) {

        ObjectIterator<Long2ObjectMap.Entry<MacroChunkInstance>> iterator = gridInstance.getActiveMacroChunks()
                .long2ObjectEntrySet()
                .fastIterator();

        while (iterator.hasNext()) {

            MacroChunkInstance macroChunkInstance = iterator.next().getValue();

            if (worldEditRegionStruct.reaches(gridInstance, macroChunkInstance.getCoordinate(),
                    EngineSetting.MACRO_CHUNK_SIZE))
                invalidateMacro(macroChunkInstance);
        }
    }

    private void invalidateMacro(MacroChunkInstance macroChunkInstance) {

        MacroDataSyncContainer macroDataSyncContainer = macroChunkInstance.getMacroDataSyncContainer();

        macroDataSyncContainer.acquireIdle();

        try {
            macroDataSyncContainer.clearGeometry();
            macroChunkInstance.invalidateBuild();
        } finally {
            macroDataSyncContainer.release();
        }
    }

    // Placement \\

    private void placeActiveMacros(GridInstance gridInstance) {

        ObjectIterator<Long2ObjectMap.Entry<MacroChunkInstance>> iterator = gridInstance.getActiveMacroChunks()
                .long2ObjectEntrySet()
                .fastIterator();

        while (iterator.hasNext())
            placeMacro(gridInstance, iterator.next().getValue());
    }

    private void placeMacro(GridInstance gridInstance, MacroChunkInstance macroChunkInstance) {

        refreshFrame(gridInstance, macroChunkInstance);
        macroRingBranch.resolveTarget(gridInstance, macroChunkInstance);
        worldRenderManager.placeMacroInstance(macroChunkInstance, gridInstance);
    }

    // Admission \\

    private void admitMacros(GridInstance gridInstance) {

        Long2ObjectLinkedOpenHashMap<MacroChunkInstance> activeMacroChunks = gridInstance.getActiveMacroChunks();
        LongArrayList macroLoadOrder = gridInstance.getMacroLoadOrder();

        int cursor = gridInstance.getMacroAdmitCursor();
        int admitted = 0;

        while (cursor < macroLoadOrder.size() && admitted < maxMacroAdmissionsPerFrame) {

            long macroCoordinate = macroLoadOrder.getLong(cursor);

            cursor++;

            if (activeMacroChunks.containsKey(macroCoordinate))
                continue;

            MacroChunkInstance macroChunkInstance = macroPool.isEmpty() ? create(MacroChunkInstance.class)
                    : macroPool.pop();

            macroChunkInstance.constructor(gridInstance.getWorldHandle(), macroCoordinate);
            placeMacro(gridInstance, macroChunkInstance);

            activeMacroChunks.put(macroCoordinate, macroChunkInstance);
            admitted++;
        }

        gridInstance.setMacroAdmitCursor(cursor);
    }

    // Assessment \\

    private void assessActiveMacros(GridInstance gridInstance) {

        Long2ObjectLinkedOpenHashMap<MacroChunkInstance> activeMacroChunks = gridInstance.getActiveMacroChunks();
        LongOpenHashSet macroCoordinates = gridInstance.getMacroCoordinates();

        if (activeMacroChunks.isEmpty())
            return;

        int assessCount = Math.min(maxMacroAssessPerFrame, activeMacroChunks.size());

        for (int assessed = 0; assessed < assessCount; assessed++) {

            long macroCoordinate = activeMacroChunks.firstLongKey();
            MacroChunkInstance macroChunkInstance = activeMacroChunks.getAndMoveToLast(macroCoordinate);

            if (!macroCoordinates.contains(macroCoordinate)) {

                if (unloadMacro(gridInstance, macroChunkInstance))
                    activeMacroChunks.remove(macroCoordinate);

                continue;
            }

            refreshFrame(gridInstance, macroChunkInstance);

            switch (determineOperation(macroChunkInstance)) {
                case BUILD -> macroBuildBranch.buildMacro(macroChunkInstance);
                case RENDER -> {
                    if (gpuUploadsThisFrame < macroGpuUploadBudget) {
                        macroRenderBranch.renderMacro(macroChunkInstance, gridInstance);
                        gpuUploadsThisFrame++;
                    }
                }
                case SKIP -> {
                }
            }
        }
    }

    private MacroQueueOperation determineOperation(MacroChunkInstance macroChunkInstance) {

        MacroDataSyncContainer macroDataSyncContainer = macroChunkInstance.getMacroDataSyncContainer();

        if (!macroDataSyncContainer.tryAcquire())
            return MacroQueueOperation.SKIP;

        try {
            if (macroDataSyncContainer.isBuilding())
                return MacroQueueOperation.SKIP;

            if (macroDataSyncContainer.isBuilt())
                return MacroQueueOperation.RENDER;

            if (macroChunkInstance.isRendered() && !macroChunkInstance.needsRebuild())
                return MacroQueueOperation.SKIP;

            if (!macroStreamingThreadHandle.hasCapacity() || !macroDataSyncContainer.beginWorkLocked())
                return MacroQueueOperation.SKIP;

            return MacroQueueOperation.BUILD;
        } finally {
            macroDataSyncContainer.release();
        }
    }

    // Frame \\

    private void refreshFrame(GridInstance gridInstance, MacroChunkInstance macroChunkInstance) {

        gridInstance.resolveFrame(macroChunkInstance.getHomeChunk(), globeFrameStruct);

        GlobeFrameStruct macroGlobeFrameStruct = macroChunkInstance.getFrame();

        if (macroGlobeFrameStruct.matches(globeFrameStruct.getCanonicalCoordinate(), globeFrameStruct.getTurns()))
            return;

        invalidateMacro(macroChunkInstance);
        macroGlobeFrameStruct.set(globeFrameStruct.getCanonicalCoordinate(), globeFrameStruct.getTurns());
    }

    // Unload \\

    private boolean unloadMacro(GridInstance gridInstance, MacroChunkInstance macroChunkInstance) {

        MacroDataSyncContainer macroDataSyncContainer = macroChunkInstance.getMacroDataSyncContainer();

        if (!macroDataSyncContainer.tryAcquire())
            return false;

        try {
            if (macroDataSyncContainer.isBuilding())
                return false;

            worldRenderManager.removeMacroInstance(macroChunkInstance, gridInstance);
            macroChunkInstance.reset();
        } finally {
            macroDataSyncContainer.release();
        }

        recycleMacro(gridInstance, macroChunkInstance);

        return true;
    }

    private void recycleMacro(GridInstance gridInstance, MacroChunkInstance macroChunkInstance) {
        if (macroPool.size() < gridInstance.getMacroLoadOrder().size() + macroPoolMaxOverflow)
            macroPool.push(macroChunkInstance);
        else
            worldRenderManager.disposeMacroInstance(macroChunkInstance);
    }

    // Flush \\

    private void flushActiveMacros(GridInstance gridInstance) {

        Long2ObjectLinkedOpenHashMap<MacroChunkInstance> activeMacroChunks = gridInstance.getActiveMacroChunks();
        ObjectIterator<Long2ObjectMap.Entry<MacroChunkInstance>> iterator = activeMacroChunks
                .long2ObjectEntrySet()
                .fastIterator();

        while (iterator.hasNext()) {

            MacroChunkInstance macroChunkInstance = iterator.next().getValue();
            MacroDataSyncContainer macroDataSyncContainer = macroChunkInstance.getMacroDataSyncContainer();

            macroDataSyncContainer.acquireIdle();

            try {
                worldRenderManager.removeMacroInstance(macroChunkInstance, gridInstance);
                macroChunkInstance.reset();
            } finally {
                macroDataSyncContainer.release();
            }

            recycleMacro(gridInstance, macroChunkInstance);
        }

        activeMacroChunks.clear();
    }
}
