package application.bootstrap.worldpipeline.worldstreammanager;

import application.bootstrap.entitypipeline.entity.EntityInstance;
import application.bootstrap.entitypipeline.playermanager.PlayerManager;
import application.bootstrap.renderpipeline.fbo.FBOInstance;
import application.bootstrap.settingspipeline.settingssystem.SettingsSystem;
import application.bootstrap.weatherpipeline.snowmanager.SnowManager;
import application.bootstrap.worldpipeline.WorldSetting;
import application.bootstrap.worldpipeline.biomemanager.BiomeManager;
import application.bootstrap.worldpipeline.chunk.ChunkInstance;
import application.bootstrap.worldpipeline.chunkstreammanager.ChunkStreamManager;
import application.bootstrap.worldpipeline.grid.GridInstance;
import application.bootstrap.worldpipeline.grid.GridRangeStruct;
import application.bootstrap.worldpipeline.gridmanager.GridManager;
import application.bootstrap.worldpipeline.macrostreammanager.MacroStreamManager;
import application.bootstrap.worldpipeline.megastreammanager.MegaStreamManager;
import application.bootstrap.worldpipeline.world.WorldEditRegionStruct;
import application.bootstrap.worldpipeline.world.WorldHandle;
import application.kernel.windowpipeline.window.WindowInstance;
import engine.root.ManagerPackage;
import it.unimi.dsi.fastutil.objects.ObjectArrayList;

public class WorldStreamManager extends ManagerPackage {

    /*
     * Single public entry point for world streaming. Owns the grid registry
     * and grid lifecycle, one grid per window, and drives coordinate tracking
     * each frame. Each grid streams as far as the range it follows;
     * applyRange() points a grid at another range, and the frame
     * SettingsSystem's range revision moves every grid catches up with its
     * range edited in place, either re-laying a grid only when its layout no
     * longer matches. Chunks, megas and the distant macro terrain beyond the
     * grid each stream through their own manager. A rebuild re-lays a grid's
     * slots in place, and the frame a grid wraps around the player raises
     * wrappingPlayer so WorldTickManager holds off; that same frame the chunk
     * and mega streams let go of everything the grid left behind. Live world
     * and biome edits gather into one region and, once quiet for a moment,
     * restream in place only the chunks and macro tiles that region reaches,
     * so a preview or Dev window far from the brush never streams again, one
     * near it keeps every chunk the edit cannot change, and a player whose
     * own chunk regenerated is set down again on the new ground. The restream
     * frame raises wrappingPlayer as a wrap does. A tree that changes is
     * redrawn alone, in the chunks that draw it and in the mega standing in
     * for them, never the ground under it.
     */

    // Internal
    private GridManager gridManager;
    private BiomeManager biomeManager;
    private PlayerManager playerManager;
    private ChunkStreamManager chunkStreamManager;
    private MegaStreamManager megaStreamManager;
    private MacroStreamManager macroStreamManager;
    private SettingsSystem settingsSystem;
    private SnowManager snowManager;

    // Grids
    private ObjectArrayList<GridInstance> grids;

    // Tick Coordination
    private boolean wrappingPlayer;

    // Range
    private int appliedRangeRevision;

    // Live Rebuild
    private int rebuiltBiomeRevision;
    private WorldEditRegionStruct liveRebuildWorldEditRegionStruct;
    private float liveRebuildCountdown;

    // Internal \\

    @Override
    protected void create() {

        this.grids = new ObjectArrayList<>();
        this.liveRebuildWorldEditRegionStruct = new WorldEditRegionStruct();
        this.chunkStreamManager = create(ChunkStreamManager.class);
        this.megaStreamManager = create(MegaStreamManager.class);
        this.macroStreamManager = create(MacroStreamManager.class);
    }

    @Override
    protected void get() {

        this.gridManager = get(GridManager.class);
        this.biomeManager = get(BiomeManager.class);
        this.playerManager = get(PlayerManager.class);
        this.settingsSystem = get(SettingsSystem.class);
        this.snowManager = get(SnowManager.class);
    }

    @Override
    protected void update() {

        followRangeRevision();

        Object[] elements = grids.elements();
        int size = grids.size();
        boolean rebuilt = false;

        for (int i = 0; i < size; i++) {

            GridInstance gridInstance = (GridInstance) elements[i];

            if (!gridInstance.updateActiveChunkCoordinate())
                continue;

            chunkStreamManager.onGridMoved(gridInstance);
            megaStreamManager.onGridMoved(gridInstance);
            rebuilt = true;
        }

        if (advanceLiveRebuild())
            rebuilt = true;

        this.wrappingPlayer = rebuilt;
    }

    // Live Rebuild \\

    public void requestLiveRebuild(
            WorldHandle editedWorldHandle,
            int minPixelX,
            int minPixelZ,
            int maxPixelX,
            int maxPixelZ) {

        if (grids.isEmpty())
            return;

        liveRebuildWorldEditRegionStruct.includePixels(editedWorldHandle, minPixelX, minPixelZ, maxPixelX, maxPixelZ);
        this.liveRebuildCountdown = WorldSetting.WORLD_LIVE_REBUILD_DELAY_SECONDS;
    }

    private void requestBiomeRebuild() {

        if (grids.isEmpty())
            return;

        liveRebuildWorldEditRegionStruct.includeEverything();
        this.liveRebuildCountdown = WorldSetting.WORLD_LIVE_REBUILD_DELAY_SECONDS;
    }

    private boolean advanceLiveRebuild() {

        int biomeRevision = biomeManager.getRevision();

        if (biomeRevision != rebuiltBiomeRevision) {
            this.rebuiltBiomeRevision = biomeRevision;
            requestBiomeRebuild();
        }

        if (liveRebuildWorldEditRegionStruct.isEmpty())
            return false;

        liveRebuildCountdown -= internal.getDeltaTime();

        if (liveRebuildCountdown > 0f)
            return false;

        for (int i = 0; i < grids.size(); i++)
            restreamRegion(grids.get(i), liveRebuildWorldEditRegionStruct);

        liveRebuildWorldEditRegionStruct.clear();

        return true;
    }

    private void restreamRegion(GridInstance gridInstance, WorldEditRegionStruct worldEditRegionStruct) {

        chunkStreamManager.restreamRegion(gridInstance, worldEditRegionStruct);
        macroStreamManager.restreamRegion(gridInstance, worldEditRegionStruct);

        if (!worldEditRegionStruct.reaches(gridInstance, gridInstance.getActiveChunkCoordinate(), 1))
            return;

        int windowID = gridInstance.getWindowInstance().getWindowID();

        if (playerManager.hasPlayerForWindow(windowID))
            playerManager.verifyPlayerPositionForWindow(windowID);
    }

    // Grid Lifecycle \\

    public GridInstance createGrid(
            EntityInstance focalEntityInstance,
            WindowInstance windowInstance,
            FBOInstance renderTargetFBOInstance,
            GridRangeStruct gridRangeStruct) {

        GridInstance gridInstance =
                gridManager.buildGrid(focalEntityInstance, windowInstance, renderTargetFBOInstance, gridRangeStruct);

        grids.add(gridInstance);

        return gridInstance;
    }

    public void removeGrid(GridInstance gridInstance) {

        grids.remove(gridInstance);
        chunkStreamManager.onGridRemoved(gridInstance);
        megaStreamManager.onGridRemoved(gridInstance);
        macroStreamManager.onGridRemoved(gridInstance);
        snowManager.closeSnowInstance(gridInstance.getSnowInstance());
    }

    private void rebuildGrid(GridInstance gridInstance) {

        releaseStreams(gridInstance);
        gridManager.rebuildGrid(gridInstance);
    }

    private void releaseStreams(GridInstance gridInstance) {

        chunkStreamManager.onGridRebuilt(gridInstance);
        megaStreamManager.onGridRebuilt(gridInstance);
        macroStreamManager.onGridRebuilt(gridInstance);
    }

    public void restreamFor(EntityInstance entityInstance) {

        GridInstance gridInstance = getGridForFocal(entityInstance);

        if (gridInstance == null)
            return;

        releaseStreams(gridInstance);
        gridInstance.restartChart();
    }

    // Range \\

    public void applyRange(GridInstance gridInstance, GridRangeStruct gridRangeStruct) {

        gridInstance.setRange(gridRangeStruct);
        refreshRange(gridInstance);
    }

    private void followRangeRevision() {

        int rangeRevision = settingsSystem.getRangeRevision();

        if (rangeRevision == appliedRangeRevision)
            return;

        this.appliedRangeRevision = rangeRevision;

        for (int i = 0; i < grids.size(); i++)
            refreshRange(grids.get(i));
    }

    private void refreshRange(GridInstance gridInstance) {

        if (!gridInstance.isLaidFor(gridInstance.getRange()))
            rebuildGrid(gridInstance);

        gridManager.pushRenderSettings(gridInstance);
    }

    // Trees \\

    public void refreshChunkTrees(ChunkInstance chunkInstance, boolean immediate) {
        chunkStreamManager.refreshTrees(chunkInstance, immediate);
    }

    public void refreshMegaTrees(long chunkCoordinate) {
        megaStreamManager.invalidateMegaTrees(chunkCoordinate);
    }

    // Tick Coordination \\

    public boolean isWrappingPlayer() {
        return wrappingPlayer;
    }

    // Utility \\

    public void invalidateChunkBatch(long chunkCoordinate) {
        chunkStreamManager.invalidateChunkBatch(chunkCoordinate);
    }

    public void invalidateMegaForChunk(long chunkCoordinate) {
        megaStreamManager.invalidateMegaForChunk(chunkCoordinate);
    }

    // Accessible \\

    public ObjectArrayList<GridInstance> getGrids() {
        return grids;
    }

    public boolean hasGrids() {
        return !grids.isEmpty();
    }

    public ChunkInstance getChunkInstance(long chunkCoordinate) {

        Object[] elements = grids.elements();
        int size = grids.size();

        for (int i = 0; i < size; i++) {
            ChunkInstance chunkInstance = ((GridInstance) elements[i]).getActiveChunks().get(chunkCoordinate);

            if (chunkInstance != null)
                return chunkInstance;
        }

        return null;
    }

    public long toCanonicalChunk(long chunkCoordinate) {

        ChunkInstance chunkInstance = getChunkInstance(chunkCoordinate);

        return chunkInstance != null ? chunkInstance.getCanonicalCoordinate() : chunkCoordinate;
    }

    // The grid following an entity
    public GridInstance getGridForFocal(EntityInstance entityInstance) {

        Object[] elements = grids.elements();
        int size = grids.size();

        for (int i = 0; i < size; i++) {

            GridInstance gridInstance = (GridInstance) elements[i];

            if (gridInstance.getFocalEntity() == entityInstance)
                return gridInstance;
        }

        return null;
    }

    public void restartChartFor(EntityInstance entityInstance) {

        GridInstance gridInstance = getGridForFocal(entityInstance);

        if (gridInstance != null)
            gridInstance.restartChart();
    }

    public GridInstance getGridForChunk(long chunkCoordinate) {

        Object[] elements = grids.elements();
        int size = grids.size();

        for (int i = 0; i < size; i++) {

            GridInstance gridInstance = (GridInstance) elements[i];

            if (gridInstance.getGridSlotForChunk(chunkCoordinate) != null)
                return gridInstance;
        }

        return null;
    }

    public WorldHandle getActiveWorldHandle() {

        if (grids.isEmpty())
            return null;

        return grids.get(0).getWorldHandle();
    }
}
