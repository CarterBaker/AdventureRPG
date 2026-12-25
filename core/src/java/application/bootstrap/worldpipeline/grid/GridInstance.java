package application.bootstrap.worldpipeline.grid;

import application.bootstrap.calendarpipeline.clock.ClockInstance;
import application.bootstrap.entitypipeline.entity.EntityInstance;
import application.bootstrap.oceanpipeline.exposure.ExposureInstance;
import application.bootstrap.oceanpipeline.turbulence.TurbulenceInstance;
import application.bootstrap.oceanpipeline.wave.WaveInstance;
import application.bootstrap.renderpipeline.fbo.FBOInstance;
import application.bootstrap.shaderpipeline.ubo.UBOInstance;
import application.bootstrap.universepipeline.space.SpaceFrameStruct;
import application.bootstrap.weatherpipeline.precipitation.PrecipitationInstance;
import application.bootstrap.weatherpipeline.snow.SnowInstance;
import application.bootstrap.weatherpipeline.temperature.TemperatureInstance;
import application.bootstrap.weatherpipeline.weather.WeatherInstance;
import application.bootstrap.weatherpipeline.wind.WindInstance;
import application.bootstrap.worldpipeline.chunk.ChunkInstance;
import application.bootstrap.worldpipeline.gridslot.GridSlotHandle;
import application.bootstrap.worldpipeline.macrochunk.MacroChunkInstance;
import application.bootstrap.worldpipeline.macrochunk.MacroWaterInstance;
import application.bootstrap.worldpipeline.megachunk.MegaChunkInstance;
import application.bootstrap.worldpipeline.util.GlobeUtility;
import application.bootstrap.worldpipeline.util.WorldWrapUtility;
import application.bootstrap.worldpipeline.world.GlobeChartStruct;
import application.bootstrap.worldpipeline.world.GlobeFrameStruct;
import application.bootstrap.worldpipeline.world.WorldHandle;
import application.bootstrap.worldpipeline.worldrendermanager.RenderType;
import application.kernel.windowpipeline.window.WindowInstance;
import engine.root.EngineSetting;
import engine.root.InstancePackage;
import engine.util.mathematics.extras.Coordinate2Long;
import it.unimi.dsi.fastutil.longs.Long2ObjectLinkedOpenHashMap;
import it.unimi.dsi.fastutil.longs.Long2ObjectOpenHashMap;
import it.unimi.dsi.fastutil.longs.LongArrayList;
import it.unimi.dsi.fastutil.longs.LongLinkedOpenHashSet;
import it.unimi.dsi.fastutil.longs.LongOpenHashSet;
import it.unimi.dsi.fastutil.objects.ObjectArrayList;

public class GridInstance extends InstancePackage {

    /*
     * The streaming grid around one window's focal entity. Owns load order,
     * slots, active chunks, megas and macros, pending requests, render queues,
     * the macro ring anchored to the active chunk, its distant water plane,
     * and the window's own location state and UBO instances. rebuildSlots()
     * swaps the layout in place so holders stay valid. Each render queue
     * rebuild is diffed against the last one, and every chunk and mega whose
     * representation changed is promoted to the front of its assessment order
     * so the switch lands within frames instead of waiting out a full
     * streaming pass. The leading prioritized slots of the load order are the
     * ground the streams sweep nearest first every frame, and every move
     * restarts the slot scan from the nearest slot. The grid follows a
     * GridRangeStruct and keeps a copy of the range it was last laid for,
     * which everything measuring the grid's reach reads, along with its own
     * render settings UBO carrying that reach to the shaders. On a globe the
     * grid's chunk coordinates are cells of its own flat chart of the cube,
     * re-anchored at the active chunk each time it changes, and every chunk
     * resolves its frame, the face cell it stands on and the turns into that
     * face's axes, through the chart; a torus grid's coordinates are the
     * world's own.
     */

    // Focal
    private EntityInstance focalEntityInstance;

    // Window
    private WindowInstance windowInstance;
    private FBOInstance renderTargetFBOInstance;
    private WaterTargetStruct waterTargetStruct;

    // Grid
    private int totalSlots;
    private long[] loadOrder;
    private int immediateSlotCount;
    private int prioritySlotCount;
    private LongOpenHashSet gridCoordinates;
    private Long2ObjectOpenHashMap<GridSlotHandle> gridSlots;
    private float radiusSquared;

    // Range
    private GridRangeStruct gridRangeStruct;
    private GridRangeStruct layoutGridRangeStruct;

    // Render Settings UBO
    private UBOInstance settingsUBOInstance;

    // Active State
    private long activeChunkCoordinate;

    // Globe Chart
    private GlobeChartStruct globeChartStruct;
    private GlobeFrameStruct activeGlobeFrameStruct;
    private boolean chartRestart;
    private boolean framesStale;

    // Location Time
    private ClockInstance clockInstance;

    // Location Lighting UBOs
    private UBOInstance timeUBOInstance;
    private UBOInstance sunLightUBOInstance;
    private UBOInstance moonLightUBOInstance;
    private UBOInstance skyColorUBOInstance;
    private UBOInstance celestialUBOInstance;
    private UBOInstance spaceUBOInstance;
    private SpaceFrameStruct spaceFrameStruct;
    private boolean groundHidden;

    // Weather Map
    private UBOInstance weatherMapUBOInstance;

    // Weather / Temperature
    private WeatherInstance weatherInstance;
    private TemperatureInstance temperatureInstance;

    // Wind
    private WindInstance windInstance;
    private UBOInstance windUBOInstance;

    // Precipitation
    private PrecipitationInstance precipitationInstance;
    private UBOInstance precipitationUBOInstance;

    // Snow
    private SnowInstance snowInstance;
    private UBOInstance snowUBOInstance;

    // Ocean
    private TurbulenceInstance turbulenceInstance;
    private ExposureInstance exposureInstance;
    private WaveInstance waveInstance;
    private UBOInstance oceanUBOInstance;

    // Chunk State
    private Long2ObjectLinkedOpenHashMap<ChunkInstance> activeChunks;
    private Long2ObjectLinkedOpenHashMap<MegaChunkInstance> activeMegaChunks;
    private LongLinkedOpenHashSet loadRequests;
    private LongLinkedOpenHashSet unloadRequests;

    // Macro State
    private Long2ObjectLinkedOpenHashMap<MacroChunkInstance> activeMacroChunks;
    private LongArrayList macroLoadOrder;
    private LongOpenHashSet macroCoordinates;
    private long macroAnchorCoordinate;
    private int macroAdmitCursor;
    private float macroTreeModelBlocks;

    // Macro Water
    private MacroWaterInstance macroWaterInstance;

    // Render Queues
    private Long2ObjectLinkedOpenHashMap<GridSlotHandle> chunkRenderQueue;
    private Long2ObjectLinkedOpenHashMap<GridSlotHandle> megaRenderQueue;
    private Long2ObjectLinkedOpenHashMap<GridSlotHandle> previousChunkRenderQueue;
    private Long2ObjectLinkedOpenHashMap<GridSlotHandle> previousMegaRenderQueue;

    // Settings
    private int batchedChunks;

    // Scan cursor
    private int scanCursor;

    // Constructor \\

    public void constructor(
            EntityInstance focalEntityInstance,
            WindowInstance windowInstance,
            FBOInstance renderTargetFBOInstance,
            int totalSlots,
            long[] loadOrder,
            int immediateSlotCount,
            int prioritySlotCount,
            LongOpenHashSet gridCoordinates,
            Long2ObjectOpenHashMap<GridSlotHandle> gridSlots,
            float radiusSquared,
            GridRangeStruct gridRangeStruct,
            UBOInstance settingsUBOInstance,
            int maxChunks,
            ClockInstance clockInstance,
            UBOInstance timeUBOInstance,
            UBOInstance sunLightUBOInstance,
            UBOInstance moonLightUBOInstance,
            UBOInstance skyColorUBOInstance,
            UBOInstance celestialUBOInstance,
            UBOInstance spaceUBOInstance,
            UBOInstance weatherMapUBOInstance,
            WeatherInstance weatherInstance,
            TemperatureInstance temperatureInstance,
            WindInstance windInstance,
            UBOInstance windUBOInstance,
            PrecipitationInstance precipitationInstance,
            UBOInstance precipitationUBOInstance,
            SnowInstance snowInstance,
            UBOInstance snowUBOInstance,
            TurbulenceInstance turbulenceInstance,
            ExposureInstance exposureInstance,
            WaveInstance waveInstance,
            UBOInstance oceanUBOInstance) {

        // Focal
        this.focalEntityInstance = focalEntityInstance;

        // Window
        this.windowInstance = windowInstance;
        this.renderTargetFBOInstance = renderTargetFBOInstance;
        this.waterTargetStruct = null;

        // Grid
        assignSlots(
                totalSlots,
                loadOrder,
                immediateSlotCount,
                prioritySlotCount,
                gridCoordinates,
                gridSlots,
                radiusSquared);

        // Range
        this.gridRangeStruct = gridRangeStruct;
        this.layoutGridRangeStruct = new GridRangeStruct();
        layoutGridRangeStruct.copy(gridRangeStruct);

        // Render Settings UBO
        this.settingsUBOInstance = settingsUBOInstance;

        // Active State
        this.activeChunkCoordinate = Coordinate2Long.pack(-1, -1);

        // Globe Chart
        this.globeChartStruct = new GlobeChartStruct();
        this.activeGlobeFrameStruct = new GlobeFrameStruct();

        // Location Time
        this.clockInstance = clockInstance;

        // Location Lighting UBOs
        this.timeUBOInstance = timeUBOInstance;
        this.sunLightUBOInstance = sunLightUBOInstance;
        this.moonLightUBOInstance = moonLightUBOInstance;
        this.skyColorUBOInstance = skyColorUBOInstance;
        this.celestialUBOInstance = celestialUBOInstance;
        this.spaceUBOInstance = spaceUBOInstance;
        this.spaceFrameStruct = new SpaceFrameStruct();

        // Weather Map
        this.weatherMapUBOInstance = weatherMapUBOInstance;

        // Weather / Temperature
        this.weatherInstance = weatherInstance;
        this.temperatureInstance = temperatureInstance;

        // Wind
        this.windInstance = windInstance;
        this.windUBOInstance = windUBOInstance;

        // Precipitation
        this.precipitationInstance = precipitationInstance;
        this.precipitationUBOInstance = precipitationUBOInstance;

        // Snow
        this.snowInstance = snowInstance;
        this.snowUBOInstance = snowUBOInstance;

        // Ocean
        this.turbulenceInstance = turbulenceInstance;
        this.exposureInstance = exposureInstance;
        this.waveInstance = waveInstance;
        this.oceanUBOInstance = oceanUBOInstance;

        // Chunk State
        this.activeChunks = new Long2ObjectLinkedOpenHashMap<>(maxChunks);
        this.activeMegaChunks = new Long2ObjectLinkedOpenHashMap<>();
        this.loadRequests = new LongLinkedOpenHashSet();
        this.unloadRequests = new LongLinkedOpenHashSet();

        // Macro State
        this.activeMacroChunks = new Long2ObjectLinkedOpenHashMap<>();
        this.macroLoadOrder = new LongArrayList();
        this.macroCoordinates = new LongOpenHashSet();
        resetMacroRing();

        // Render Queues
        this.chunkRenderQueue = new Long2ObjectLinkedOpenHashMap<>();
        this.megaRenderQueue = new Long2ObjectLinkedOpenHashMap<>();
        this.previousChunkRenderQueue = new Long2ObjectLinkedOpenHashMap<>();
        this.previousMegaRenderQueue = new Long2ObjectLinkedOpenHashMap<>();

        // Settings
        this.batchedChunks = EngineSetting.MEGA_CHUNK_SIZE * EngineSetting.MEGA_CHUNK_SIZE;

        restartScan();
    }

    // Slots \\

    public void rebuildSlots(
            int totalSlots,
            long[] loadOrder,
            int immediateSlotCount,
            int prioritySlotCount,
            LongOpenHashSet gridCoordinates,
            Long2ObjectOpenHashMap<GridSlotHandle> gridSlots,
            float radiusSquared) {

        assignSlots(
                totalSlots,
                loadOrder,
                immediateSlotCount,
                prioritySlotCount,
                gridCoordinates,
                gridSlots,
                radiusSquared);
        layoutGridRangeStruct.copy(gridRangeStruct);
        restartScan();
        rebuildRenderQueue();
    }

    private void assignSlots(
            int totalSlots,
            long[] loadOrder,
            int immediateSlotCount,
            int prioritySlotCount,
            LongOpenHashSet gridCoordinates,
            Long2ObjectOpenHashMap<GridSlotHandle> gridSlots,
            float radiusSquared) {

        this.totalSlots = totalSlots;
        this.loadOrder = loadOrder;
        this.immediateSlotCount = immediateSlotCount;
        this.prioritySlotCount = prioritySlotCount;
        this.gridCoordinates = gridCoordinates;
        this.gridSlots = gridSlots;
        this.radiusSquared = radiusSquared;
    }

    // Render Queue \\

    private void rebuildRenderQueue() {

        swapRenderQueues();

        for (int i = 0; i < totalSlots; i++) {

            long gridCoordinate = loadOrder[i];
            GridSlotHandle gridSlotHandle = gridSlots.get(gridCoordinate);
            long chunkCoordinate = getChunkCoordinateForSlot(gridCoordinate);

            queueChunk(gridSlotHandle, chunkCoordinate);

            if (gridSlotHandle.getDetailLevel().renderType == RenderType.BATCHED)
                queueMega(gridSlotHandle, chunkCoordinate);
        }

        promoteChangedRepresentations();
    }

    private void swapRenderQueues() {

        Long2ObjectLinkedOpenHashMap<GridSlotHandle> chunkQueue = previousChunkRenderQueue;
        Long2ObjectLinkedOpenHashMap<GridSlotHandle> megaQueue = previousMegaRenderQueue;

        this.previousChunkRenderQueue = chunkRenderQueue;
        this.previousMegaRenderQueue = megaRenderQueue;
        this.chunkRenderQueue = chunkQueue;
        this.megaRenderQueue = megaQueue;

        chunkRenderQueue.clear();
        megaRenderQueue.clear();
    }

    private void queueChunk(GridSlotHandle gridSlotHandle, long chunkCoordinate) {

        long megaCoordinate = Coordinate2Long.toMegaChunkCoordinate(chunkCoordinate);

        if (megaRenderQueue.containsKey(megaCoordinate))
            return;

        chunkRenderQueue.put(chunkCoordinate, gridSlotHandle);
    }

    private void queueMega(GridSlotHandle gridSlotHandle, long chunkCoordinate) {

        long megaCoordinate = Coordinate2Long.toMegaChunkCoordinate(chunkCoordinate);

        if (chunkCoordinate != megaCoordinate)
            return;

        ObjectArrayList<GridSlotHandle> coveredSlots = gridSlotHandle.getCoveredSlots();

        if (coveredSlots.size() != batchedChunks)
            return;

        for (int i = 0; i < coveredSlots.size(); i++)
            if (coveredSlots.get(i).getDetailLevel().renderType != RenderType.BATCHED)
                return;

        megaRenderQueue.put(megaCoordinate, gridSlotHandle);

        for (int i = 0; i < coveredSlots.size(); i++) {
            long coveredChunk = getChunkCoordinateForSlot(coveredSlots.get(i).getGridCoordinate());

            chunkRenderQueue.remove(coveredChunk);
        }
    }

    // Promotion \\

    private void promoteChangedRepresentations() {
        for (int i = totalSlots - 1; i >= 0; i--) {

            long chunkCoordinate = getChunkCoordinateForSlot(loadOrder[i]);

            if (chunkRenderQueue.containsKey(chunkCoordinate)
                    && !previousChunkRenderQueue.containsKey(chunkCoordinate))
                promoteChunk(chunkCoordinate);

            if (megaRenderQueue.containsKey(chunkCoordinate)
                    && !previousMegaRenderQueue.containsKey(chunkCoordinate))
                promoteMegaBlock(megaRenderQueue.get(chunkCoordinate), chunkCoordinate);
        }
    }

    private void promoteMegaBlock(GridSlotHandle megaGridSlotHandle, long megaCoordinate) {

        ObjectArrayList<GridSlotHandle> coveredSlots = megaGridSlotHandle.getCoveredSlots();

        for (int i = 0; i < coveredSlots.size(); i++)
            promoteChunk(getChunkCoordinateForSlot(coveredSlots.get(i).getGridCoordinate()));

        promoteMega(megaCoordinate);
    }

    public void promoteChunk(long chunkCoordinate) {
        activeChunks.getAndMoveToFirst(chunkCoordinate);
    }

    public void promoteMega(long megaCoordinate) {
        activeMegaChunks.getAndMoveToFirst(megaCoordinate);
    }

    // Active State \\

    public boolean updateActiveChunkCoordinate() {

        long entityChunkCoordinate = focalEntityInstance
                .getWorldPositionStruct()
                .getChunkCoordinate();

        if (activeChunkCoordinate == entityChunkCoordinate)
            return false;

        activeChunkCoordinate = entityChunkCoordinate;
        anchorChart();
        rebuildRenderQueue();

        return true;
    }

    public long getActiveChunkCoordinate() {
        return activeChunkCoordinate;
    }

    // Globe Chart \\

    private void anchorChart() {

        WorldHandle worldHandle = getWorldHandle();

        if (!worldHandle.isGlobe()) {
            activeGlobeFrameStruct.set(activeChunkCoordinate, 0);
            return;
        }

        boolean restart = isChartStale();

        if (restart)
            activeGlobeFrameStruct.set(activeChunkCoordinate, 0);
        else
            resolveFrame(activeChunkCoordinate, activeGlobeFrameStruct);

        globeChartStruct.anchor(
                worldHandle.getWorldID(),
                activeChunkCoordinate,
                activeGlobeFrameStruct.getCanonicalCoordinate(),
                activeGlobeFrameStruct.getTurns());

        chartRestart = false;
        framesStale |= restart;
    }

    public void restartChart() {

        this.chartRestart = true;
        this.activeChunkCoordinate = Coordinate2Long.pack(-1, -1);
    }

    public boolean takeStaleFrames() {

        boolean stale = framesStale || isChartNearCorner();

        framesStale = false;

        return stale;
    }

    // Any thread
    public void resolveFrame(long chunkCoordinate, GlobeFrameStruct outGlobeFrameStruct) {

        if (!getWorldHandle().isGlobe() || isChartStale()) {
            outGlobeFrameStruct.set(chunkCoordinate, 0);
            return;
        }

        GlobeUtility.resolveChartCell(
                GlobeUtility.getFaceChunks(getWorldHandle()),
                globeChartStruct,
                chunkCoordinate,
                outGlobeFrameStruct);
    }

    private boolean isChartStale() {
        return chartRestart
                || !globeChartStruct.isAnchored()
                || globeChartStruct.getWorldID() != getWorldHandle().getWorldID();
    }

    public boolean isChartNearCorner() {

        if (!getWorldHandle().isGlobe())
            return false;

        return GlobeUtility.isNearCorner(
                GlobeUtility.getFaceChunks(getWorldHandle()),
                activeGlobeFrameStruct.getCanonicalCoordinate(),
                (int) Math.ceil(Math.sqrt(radiusSquared)) + 1);
    }

    public long getActiveCanonicalCoordinate() {
        return activeGlobeFrameStruct.getCanonicalCoordinate();
    }

    // Macro Ring \\

    public void resetMacroRing() {

        macroLoadOrder.clear();
        macroCoordinates.clear();
        this.macroAnchorCoordinate = Coordinate2Long.pack(-1, -1);
        this.macroAdmitCursor = 0;
    }

    public void anchorMacroRing(long anchorCoordinate) {

        this.macroAnchorCoordinate = anchorCoordinate;
        this.macroAdmitCursor = 0;
        this.macroTreeModelBlocks = getTreeModelBlocks();
    }

    public boolean takeMacroTreeModelChange() {

        float treeModelBlocks = getTreeModelBlocks();

        if (treeModelBlocks == macroTreeModelBlocks)
            return false;

        this.macroTreeModelBlocks = treeModelBlocks;

        return true;
    }

    public long getMacroAnchorCoordinate() {
        return macroAnchorCoordinate;
    }

    public int getMacroAdmitCursor() {
        return macroAdmitCursor;
    }

    public void setMacroAdmitCursor(int macroAdmitCursor) {
        this.macroAdmitCursor = macroAdmitCursor;
    }

    // Scan Iteration \\

    public void restartScan() {
        this.scanCursor = 0;
    }

    public GridSlotHandle getNextScanSlot() {

        if (scanCursor >= totalSlots)
            scanCursor = 0;

        long gridCoordinate = loadOrder[scanCursor];

        scanCursor++;

        return gridSlots.get(gridCoordinate);
    }

    // Computed Slot Lookups \\

    public long getChunkCoordinateForSlot(long gridCoordinate) {

        long raw = Coordinate2Long.add(activeChunkCoordinate, gridCoordinate);

        return WorldWrapUtility.wrapAroundWorld(getWorldHandle(), raw);
    }

    public GridSlotHandle getGridSlotForChunk(long chunkCoordinate) {

        long gridCoordinate = WorldWrapUtility.unwrapToGridCoordinate(
                getWorldHandle(),
                activeChunkCoordinate,
                chunkCoordinate);

        return gridSlots.get(gridCoordinate);
    }

    // Accessible \\

    public EntityInstance getFocalEntity() {
        return focalEntityInstance;
    }

    public WindowInstance getWindowInstance() {
        return windowInstance;
    }

    public FBOInstance getRenderTargetFbo() {
        return renderTargetFBOInstance;
    }

    public WaterTargetStruct getWaterTarget() {
        return waterTargetStruct;
    }

    public void setWaterTarget(WaterTargetStruct waterTargetStruct) {
        this.waterTargetStruct = waterTargetStruct;
    }

    public WorldHandle getWorldHandle() {
        return focalEntityInstance.getWorldHandle();
    }

    public int getTotalSlots() {
        return totalSlots;
    }

    public long[] getLoadOrder() {
        return loadOrder;
    }

    public int getImmediateSlotCount() {
        return immediateSlotCount;
    }

    public int getPrioritySlotCount() {
        return prioritySlotCount;
    }

    public long getGridCoordinate(int i) {
        return loadOrder[i];
    }

    public GridSlotHandle getGridSlot(long gridCoordinate) {
        return gridSlots.get(gridCoordinate);
    }

    public Long2ObjectOpenHashMap<GridSlotHandle> getGridSlots() {
        return gridSlots;
    }

    public GridRangeStruct getRange() {
        return gridRangeStruct;
    }

    public void setRange(GridRangeStruct gridRangeStruct) {
        this.gridRangeStruct = gridRangeStruct;
    }

    public boolean isLaidFor(GridRangeStruct gridRangeStruct) {
        return layoutGridRangeStruct.matchesLayout(gridRangeStruct);
    }

    public int getRenderDistance() {
        return layoutGridRangeStruct.getRenderDistance();
    }

    public int getRenderHalf() {
        return layoutGridRangeStruct.getRenderHalf();
    }

    public float getRenderRadius() {
        return layoutGridRangeStruct.getRenderRadius();
    }

    public float getMacroReachBlocks() {
        return layoutGridRangeStruct.getMacroReachBlocks();
    }

    public int getTreeDetailDistance() {
        return gridRangeStruct.getTreeDetailDistance();
    }

    public int getTreeSharedLevel() {
        return gridRangeStruct.getTreeSharedLevel();
    }

    public float getTreeModelBlocks() {
        return gridRangeStruct.getTreeModelBlocks();
    }

    public UBOInstance getSettingsDataUBO() {
        return settingsUBOInstance;
    }

    public ClockInstance getClockInstance() {
        return clockInstance;
    }

    public UBOInstance getTimeDataUBO() {
        return timeUBOInstance;
    }

    public UBOInstance getSunLightUBO() {
        return sunLightUBOInstance;
    }

    public UBOInstance getMoonLightUBO() {
        return moonLightUBOInstance;
    }

    public UBOInstance getSkyColorUBO() {
        return skyColorUBOInstance;
    }

    public UBOInstance getCelestialDataUBO() {
        return celestialUBOInstance;
    }

    public UBOInstance getSpaceDataUBO() {
        return spaceUBOInstance;
    }

    public SpaceFrameStruct getSpaceFrame() {
        return spaceFrameStruct;
    }

    public boolean isGroundHidden() {
        return groundHidden;
    }

    public void setGroundHidden(boolean groundHidden) {
        this.groundHidden = groundHidden;
    }

    public UBOInstance getWeatherMapUBO() {
        return weatherMapUBOInstance;
    }

    public WeatherInstance getWeatherInstance() {
        return weatherInstance;
    }

    public TemperatureInstance getTemperatureInstance() {
        return temperatureInstance;
    }

    public WindInstance getWindInstance() {
        return windInstance;
    }

    public UBOInstance getWindDataUBO() {
        return windUBOInstance;
    }

    public PrecipitationInstance getPrecipitationInstance() {
        return precipitationInstance;
    }

    public UBOInstance getPrecipitationDataUBO() {
        return precipitationUBOInstance;
    }

    public SnowInstance getSnowInstance() {
        return snowInstance;
    }

    public UBOInstance getSnowDataUBO() {
        return snowUBOInstance;
    }

    public TurbulenceInstance getTurbulenceInstance() {
        return turbulenceInstance;
    }

    public ExposureInstance getExposureInstance() {
        return exposureInstance;
    }

    public WaveInstance getWaveInstance() {
        return waveInstance;
    }

    public UBOInstance getOceanDataUBO() {
        return oceanUBOInstance;
    }

    public Long2ObjectLinkedOpenHashMap<ChunkInstance> getActiveChunks() {
        return activeChunks;
    }

    public Long2ObjectLinkedOpenHashMap<MegaChunkInstance> getActiveMegaChunks() {
        return activeMegaChunks;
    }

    public Long2ObjectLinkedOpenHashMap<MacroChunkInstance> getActiveMacroChunks() {
        return activeMacroChunks;
    }

    public MacroWaterInstance getMacroWaterInstance() {
        return macroWaterInstance;
    }

    public void setMacroWaterInstance(MacroWaterInstance macroWaterInstance) {
        this.macroWaterInstance = macroWaterInstance;
    }

    public LongArrayList getMacroLoadOrder() {
        return macroLoadOrder;
    }

    public LongOpenHashSet getMacroCoordinates() {
        return macroCoordinates;
    }

    public LongLinkedOpenHashSet getLoadRequests() {
        return loadRequests;
    }

    public LongLinkedOpenHashSet getUnloadRequests() {
        return unloadRequests;
    }

    public Long2ObjectLinkedOpenHashMap<GridSlotHandle> getChunkRenderQueue() {
        return chunkRenderQueue;
    }

    public Long2ObjectLinkedOpenHashMap<GridSlotHandle> getMegaRenderQueue() {
        return megaRenderQueue;
    }
}
