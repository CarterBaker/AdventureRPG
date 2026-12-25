package application.bootstrap.weatherpipeline.weatherpatternmanager;

import application.bootstrap.calendarpipeline.clockmanager.ClockManager;
import application.bootstrap.weatherpipeline.WeatherSetting;
import application.bootstrap.weatherpipeline.temperature.TemperatureInstance;
import application.bootstrap.weatherpipeline.util.WeatherFlowUtility;
import application.bootstrap.weatherpipeline.weather.WeatherHandle;
import application.bootstrap.weatherpipeline.weather.WeatherInstance;
import application.bootstrap.weatherpipeline.weather.WeatherWindowStruct;
import application.bootstrap.weatherpipeline.weathermanager.WeatherManager;
import application.bootstrap.worldpipeline.grid.GridInstance;
import application.bootstrap.worldpipeline.world.GlobeFrameStruct;
import application.bootstrap.worldpipeline.world.WorldHandle;
import application.bootstrap.worldpipeline.world.WorldPositionStruct;
import application.bootstrap.worldpipeline.worldmanager.WorldManager;
import application.bootstrap.worldpipeline.worldstreammanager.WorldStreamManager;
import engine.root.EngineSetting;
import engine.root.ManagerPackage;
import engine.util.mathematics.extras.Coordinate2Long;
import engine.util.mathematics.vectors.Vector2;
import it.unimi.dsi.fastutil.longs.Long2ObjectOpenHashMap;
import it.unimi.dsi.fastutil.objects.ObjectArrayList;

public class WeatherPatternManager extends ManagerPackage {

    /*
     * Owns the live weather pattern. The weather image, divided into cells
     * fixed in noise space, slides across the world with WeatherManager's flow.
     * Each grid reads a window of cells above it, cells are pooled as windows
     * reach them and cross-fade when their biome changes, and each grid keeps a
     * local WeatherInstance following the cell overhead. The weather over any
     * point of noise space can also be sampled, from its live cell or resolved
     * exactly as that cell would be, so a map shows what every player sees.
     * A globe has no wrap of its own, so its pattern repeats over a square
     * as wide as its strip, far wider than any window, laid over the chart
     * of the grid reading it: a cell's weather is the biome's where that
     * chart lays the copy of the cell nearest the grid, on the cube. The
     * weather over a column on any other day is worked out the same way, the
     * flow carried back to that day (sampleWeatherAt), so a storm seen is the
     * storm the world remembers. resolveTemperatureAt() is the air's own
     * temperature at a place, out of the sun: the grid's at sea level, warmed
     * or cooled by the place's biome and height.
     */

    // Internal
    private WeatherManager weatherManager;
    private ClockManager clockManager;
    private WorldManager worldManager;
    private WorldStreamManager worldStreamManager;
    private TemperatureSystem temperatureSystem;

    // Map Geometry
    private WorldHandle mapWorldHandle;
    private int mapResolution;
    private double cellSizeChunks;
    private double cellSizeBlocks;
    private double worldWidthBlocks;
    private double worldHeightBlocks;
    private int worldCellCountX;
    private int worldCellCountZ;
    private double shapePeriodBlocks;

    // Cells
    private Long2ObjectOpenHashMap<WeatherInstance> cellKey2WeatherInstance;
    private ObjectArrayList<WeatherInstance> activeCells;
    private ObjectArrayList<WeatherInstance> freeCells;
    private int resolveCursor;
    private long frameIndex;

    // Scratch
    private WeatherWindowStruct scratchWeatherWindowStruct;
    private GlobeFrameStruct globeFrameStruct;

    // Internal \\

    @Override
    protected void create() {

        // Map Geometry
        this.mapResolution = WeatherSetting.WEATHER_MAP_RESOLUTION;

        // Cells
        int retainedSpan = mapResolution + WeatherSetting.WEATHER_MAP_RETAIN_MARGIN_CELLS * EngineSetting.RADIUS_SIDES;
        int initialCapacity = retainedSpan * retainedSpan;

        this.cellKey2WeatherInstance = new Long2ObjectOpenHashMap<>(initialCapacity);
        this.activeCells = new ObjectArrayList<>(initialCapacity);
        this.freeCells = new ObjectArrayList<>(initialCapacity);

        for (int i = 0; i < initialCapacity; i++)
            freeCells.add(create(WeatherInstance.class));

        this.temperatureSystem = create(TemperatureSystem.class);
        create(WeatherMapBufferSystem.class);

        // Scratch
        this.scratchWeatherWindowStruct = new WeatherWindowStruct();
        this.globeFrameStruct = new GlobeFrameStruct();
    }

    @Override
    protected void get() {

        this.weatherManager = get(WeatherManager.class);
        this.clockManager = get(ClockManager.class);
        this.worldManager = get(WorldManager.class);
        this.worldStreamManager = get(WorldStreamManager.class);
    }

    @Override
    protected void update() {

        if (!weatherManager.hasActiveWeatherPool())
            return;

        float deltaTime = internal.getDeltaTime();

        frameIndex++;

        resolveMapGeometry();

        ObjectArrayList<GridInstance> grids = worldStreamManager.getGrids();
        Object[] elements = grids.elements();
        int gridCount = grids.size();

        for (int i = 0; i < gridCount; i++)
            retainWindow((GridInstance) elements[i]);

        releaseCells();
        refreshCells();
        advanceCellTransitions(deltaTime);
        advanceLocalWeather(grids, deltaTime);
    }

    // Management \\

    private WeatherInstance acquireCell(long cellKey, int cellX, int cellZ) {

        WeatherInstance weatherInstance = freeCells.isEmpty()
                ? create(WeatherInstance.class)
                : freeCells.remove(freeCells.size() - 1);

        float noisePercentile = sampleCellPercentile(cellX, cellZ);

        weatherInstance.assignCell(cellKey, cellX, cellZ, noisePercentile);
        weatherInstance.constructor(resolveCellWeather(cellX, cellZ, noisePercentile));

        cellKey2WeatherInstance.put(cellKey, weatherInstance);
        activeCells.add(weatherInstance);

        return weatherInstance;
    }

    private void releaseCells() {
        for (int i = activeCells.size() - 1; i >= 0; i--) {

            WeatherInstance weatherInstance = activeCells.get(i);

            if (weatherInstance.getRetainedFrame() == frameIndex)
                continue;

            int last = activeCells.size() - 1;

            activeCells.set(i, activeCells.get(last));
            activeCells.remove(last);

            cellKey2WeatherInstance.remove(weatherInstance.getCellKey());
            freeCells.add(weatherInstance);
        }
    }

    private void releaseAllCells() {

        freeCells.addAll(activeCells);
        activeCells.clear();
        cellKey2WeatherInstance.clear();
    }

    // Map Geometry \\

    private void resolveMapGeometry() {

        WorldHandle worldHandle = worldManager.getActiveWorld();

        if (worldHandle == mapWorldHandle)
            return;

        releaseAllCells();

        int periodBlocks = EngineSetting.WORLD_PERIOD_CHUNKS * EngineSetting.CHUNK_SIZE;
        int periodCountX = Math.max(1, worldHandle.getWorldScale().x / periodBlocks);
        int periodCountZ = worldHandle.isGlobe()
                ? periodCountX
                : Math.max(1, worldHandle.getWorldScale().y / periodBlocks);
        int cellPeriods = resolveLargestDivisor(
                greatestCommonDivisor(periodCountX, periodCountZ), WeatherSetting.WEATHER_CELL_SIZE_PERIODS);

        this.mapWorldHandle = worldHandle;
        this.worldWidthBlocks = worldHandle.getWorldScale().x;
        this.worldHeightBlocks = (double) periodCountZ * periodBlocks;
        this.cellSizeChunks = (double) cellPeriods * EngineSetting.WORLD_PERIOD_CHUNKS;
        this.cellSizeBlocks = cellSizeChunks * EngineSetting.CHUNK_SIZE;
        this.worldCellCountX = periodCountX / cellPeriods;
        this.worldCellCountZ = periodCountZ / cellPeriods;
        this.shapePeriodBlocks = cellSizeBlocks * resolveLargestDivisor(
                greatestCommonDivisor(worldCellCountX, worldCellCountZ),
                WeatherSetting.WEATHER_MAP_SHAPE_PERIOD_MAX_CELLS);
    }

    private int resolveLargestDivisor(int value, int maximum) {

        for (int divisor = Math.min(value, maximum); divisor > 1; divisor--)
            if (value % divisor == 0)
                return divisor;

        return 1;
    }

    private int greatestCommonDivisor(int a, int b) {

        while (b != 0) {
            int remainder = a % b;

            a = b;
            b = remainder;
        }

        return a;
    }

    // Window \\

    public void resolveWindow(GridInstance gridInstance, WeatherWindowStruct weatherWindowStruct) {

        long referenceCoordinate = gridInstance.getActiveChunkCoordinate();

        double noiseXBlocks = wrap(
                (double) Coordinate2Long.unpackX(referenceCoordinate) * EngineSetting.CHUNK_SIZE
                        - weatherManager.getFlowOffsetXBlocks(),
                worldWidthBlocks);
        double noiseZBlocks = wrap(
                (double) Coordinate2Long.unpackY(referenceCoordinate) * EngineSetting.CHUNK_SIZE
                        - weatherManager.getFlowOffsetZBlocks(),
                worldHeightBlocks);

        int originCellX = (int) Math.floor(noiseXBlocks / cellSizeBlocks)
                - mapResolution / EngineSetting.HALVES_PER_WHOLE;
        int originCellZ = (int) Math.floor(noiseZBlocks / cellSizeBlocks)
                - mapResolution / EngineSetting.HALVES_PER_WHOLE;

        weatherWindowStruct.set(
                originCellX,
                originCellZ,
                (float) (noiseXBlocks - originCellX * cellSizeBlocks),
                (float) (noiseZBlocks - originCellZ * cellSizeBlocks));
    }

    public void resolveShapeOrigin(GridInstance gridInstance, float driftSpeedScale, Vector2 out) {

        long referenceCoordinate = gridInstance.getActiveChunkCoordinate();

        double shapeXBlocks = (double) Coordinate2Long.unpackX(referenceCoordinate) * EngineSetting.CHUNK_SIZE
                - weatherManager.getFlowOffsetXBlocks() * driftSpeedScale;
        double shapeZBlocks = (double) Coordinate2Long.unpackY(referenceCoordinate) * EngineSetting.CHUNK_SIZE
                - weatherManager.getFlowOffsetZBlocks() * driftSpeedScale;

        out.set((float) wrap(shapeXBlocks, shapePeriodBlocks), (float) wrap(shapeZBlocks, shapePeriodBlocks));
    }

    private void retainWindow(GridInstance gridInstance) {

        resolveWindow(gridInstance, scratchWeatherWindowStruct);

        int margin = WeatherSetting.WEATHER_MAP_RETAIN_MARGIN_CELLS;

        for (int z = -margin; z < mapResolution + margin; z++) {
            for (int x = -margin; x < mapResolution + margin; x++) {

                int cellX = Math.floorMod(scratchWeatherWindowStruct.getOriginCellX() + x, worldCellCountX);
                int cellZ = Math.floorMod(scratchWeatherWindowStruct.getOriginCellZ() + z, worldCellCountZ);
                long cellKey = Coordinate2Long.pack(cellX, cellZ);

                WeatherInstance weatherInstance = cellKey2WeatherInstance.get(cellKey);

                if (weatherInstance == null)
                    weatherInstance = acquireCell(cellKey, cellX, cellZ);

                weatherInstance.retain(frameIndex);
            }
        }
    }

    // Update \\

    private void refreshCells() {

        int size = activeCells.size();

        if (size == 0)
            return;

        int count = Math.min(WeatherSetting.WEATHER_CELL_RESOLVES_PER_FRAME, size);

        for (int i = 0; i < count; i++) {

            resolveCursor = (resolveCursor + 1) % size;

            WeatherInstance weatherInstance = activeCells.get(resolveCursor);
            WeatherHandle weatherHandle = resolveCellWeather(weatherInstance.getCellX(), weatherInstance.getCellZ(),
                    weatherInstance.getNoisePercentile());

            if (weatherHandle != weatherInstance.getWeatherHandle())
                weatherInstance.beginWeatherTransition(weatherHandle);
        }
    }

    private float sampleCellPercentile(int cellX, int cellZ) {
        return weatherManager.sampleNoisePercentile((cellX + EngineSetting.CELL_CENTER_OFFSET_DOUBLE) * cellSizeChunks,
                (cellZ + EngineSetting.CELL_CENTER_OFFSET_DOUBLE) * cellSizeChunks);
    }

    private WeatherHandle resolveCellWeather(int cellX, int cellZ, float noisePercentile) {

        double worldXBlocks = wrap(
                (cellX + EngineSetting.CELL_CENTER_OFFSET_DOUBLE) * cellSizeBlocks
                + weatherManager.getFlowOffsetXBlocks(), worldWidthBlocks);
        double worldZBlocks = wrap(
                (cellZ + EngineSetting.CELL_CENTER_OFFSET_DOUBLE) * cellSizeBlocks
                + weatherManager.getFlowOffsetZBlocks(), worldHeightBlocks);

        long worldChunkCoordinate = Coordinate2Long.pack(
                (int) Math.floor(worldXBlocks / EngineSetting.CHUNK_SIZE),
                (int) Math.floor(worldZBlocks / EngineSetting.CHUNK_SIZE));

        return weatherManager.resolveWeather(resolveGlobeChunk(worldChunkCoordinate), noisePercentile);
    }

    private long resolveGlobeChunk(long patternChunk) {

        if (!mapWorldHandle.isGlobe())
            return patternChunk;

        GridInstance gridInstance = findMapGrid();

        if (gridInstance == null)
            return patternChunk;

        long reference = gridInstance.getActiveChunkCoordinate();
        int periodXChunks = (int) (worldWidthBlocks / EngineSetting.CHUNK_SIZE);
        int periodZChunks = (int) (worldHeightBlocks / EngineSetting.CHUNK_SIZE);

        gridInstance.resolveFrame(
                Coordinate2Long.pack(
                        nearestCopy(Coordinate2Long.unpackX(patternChunk), Coordinate2Long.unpackX(reference),
                                periodXChunks),
                        nearestCopy(Coordinate2Long.unpackY(patternChunk), Coordinate2Long.unpackY(reference),
                                periodZChunks)),
                globeFrameStruct);

        return globeFrameStruct.getCanonicalCoordinate();
    }

    private GridInstance findMapGrid() {

        ObjectArrayList<GridInstance> grids = worldStreamManager.getGrids();
        Object[] elements = grids.elements();
        int size = grids.size();

        for (int i = 0; i < size; i++) {

            GridInstance gridInstance = (GridInstance) elements[i];

            if (gridInstance.getWorldHandle() == mapWorldHandle)
                return gridInstance;
        }

        return null;
    }

    private void advanceCellTransitions(float deltaTime) {

        Object[] elements = activeCells.elements();
        int size = activeCells.size();

        for (int i = 0; i < size; i++)
            ((WeatherInstance) elements[i]).advanceWeatherTransition(deltaTime);
    }

    // Local Weather \\

    private void advanceLocalWeather(ObjectArrayList<GridInstance> grids, float deltaTime) {

        temperatureSystem.advanceClock();

        Object[] elements = grids.elements();
        int count = grids.size();
        int centerIndex = mapResolution / EngineSetting.HALVES_PER_WHOLE;

        for (int i = 0; i < count; i++) {

            GridInstance gridInstance = (GridInstance) elements[i];
            WeatherInstance weatherInstance = gridInstance.getWeatherInstance();

            resolveWindow(gridInstance, scratchWeatherWindowStruct);

            WeatherHandle weatherHandle = getCell(scratchWeatherWindowStruct, centerIndex,
                    centerIndex).getWeatherHandle();

            if (!weatherInstance.isConfigured())
                weatherInstance.constructor(weatherHandle);
            else {
                weatherInstance.advanceWeatherTransition(deltaTime);

                if (weatherHandle != weatherInstance.getWeatherHandle())
                    weatherInstance.beginWeatherTransition(weatherHandle);
            }

            double visualTimeOfDay = gridInstance.getClockInstance().getVisualTimeOfDay();

            temperatureSystem.applyPlace(
                    gridInstance, temperatureSystem.computeTemperature(weatherInstance, visualTimeOfDay), deltaTime);
        }
    }

    // Sampling \\

    public WeatherHandle sampleNoiseWeather(double noiseXBlocks, double noiseZBlocks) {

        int cellX = Math.floorMod((int) Math.floor(noiseXBlocks / cellSizeBlocks), worldCellCountX);
        int cellZ = Math.floorMod((int) Math.floor(noiseZBlocks / cellSizeBlocks), worldCellCountZ);
        WeatherInstance weatherInstance = cellKey2WeatherInstance.get(Coordinate2Long.pack(cellX, cellZ));

        if (weatherInstance != null)
            return weatherInstance.getWeatherHandle();

        return resolveCellWeather(cellX, cellZ, sampleCellPercentile(cellX, cellZ));
    }

    public WeatherHandle sampleWeatherAt(double worldXBlocks, double worldZBlocks, double calendarDay) {

        double flowSeconds = clockManager.resolveGameSecondsAt(calendarDay);
        double offsetXBlocks = WeatherFlowUtility.resolveOffsetXBlocks(mapWorldHandle, flowSeconds);
        double offsetZBlocks = WeatherFlowUtility.resolveOffsetZBlocks(mapWorldHandle, flowSeconds);
        int cellX = Math.floorMod((int) Math.floor((worldXBlocks - offsetXBlocks) / cellSizeBlocks), worldCellCountX);
        int cellZ = Math.floorMod((int) Math.floor((worldZBlocks - offsetZBlocks) / cellSizeBlocks), worldCellCountZ);
        double cellWorldX = wrap((cellX + EngineSetting.CELL_CENTER_OFFSET_DOUBLE) * cellSizeBlocks + offsetXBlocks,
                worldWidthBlocks);
        double cellWorldZ = wrap((cellZ + EngineSetting.CELL_CENTER_OFFSET_DOUBLE) * cellSizeBlocks + offsetZBlocks,
                worldHeightBlocks);

        return weatherManager.resolveWeatherInSeason(
                Coordinate2Long.pack(
                        (int) Math.floor(cellWorldX / EngineSetting.CHUNK_SIZE),
                        (int) Math.floor(cellWorldZ / EngineSetting.CHUNK_SIZE)),
                sampleCellPercentile(cellX, cellZ),
                clockManager.getSeasonOfDay((long) Math.floor(calendarDay)));
    }

    public float samplePercentileAt(double worldXBlocks, double worldZBlocks, double calendarDay) {

        double flowSeconds = clockManager.resolveGameSecondsAt(calendarDay);
        double noiseX = worldXBlocks - WeatherFlowUtility.resolveOffsetXBlocks(mapWorldHandle, flowSeconds);
        double noiseZ = worldZBlocks - WeatherFlowUtility.resolveOffsetZBlocks(mapWorldHandle, flowSeconds);

        return sampleCellPercentile(
                Math.floorMod((int) Math.floor(noiseX / cellSizeBlocks), worldCellCountX),
                Math.floorMod((int) Math.floor(noiseZ / cellSizeBlocks), worldCellCountZ));
    }

    // Temperature \\

    public float resolveTemperatureAt(GridInstance gridInstance, WorldPositionStruct worldPositionStruct) {
        return gridInstance.getTemperatureInstance().getSeaLevelTemperature()
                + temperatureSystem.resolvePlaceOffset(gridInstance, worldPositionStruct);
    }

    public void sampleClimate(
            double yearProgress,
            int index,
            float[] baseTemperatures,
            float[] temperatureVariances) {
        temperatureSystem.sampleClimate(yearProgress, index, baseTemperatures, temperatureVariances);
    }

    public float resolveMeanTemperatureAt(
            GridInstance gridInstance,
            WorldPositionStruct worldPositionStruct,
            double calendarDay) {
        return temperatureSystem.resolveMeanTemperature(calendarDay)
                + temperatureSystem.resolvePlaceOffset(gridInstance, worldPositionStruct);
    }

    // Grid Factory \\

    public WeatherInstance createLocalWeatherInstance() {
        return create(WeatherInstance.class);
    }

    public TemperatureInstance createTemperatureInstance() {
        TemperatureInstance temperatureInstance = create(TemperatureInstance.class);
        temperatureInstance.constructor();
        return temperatureInstance;
    }

    // Utility \\

    private int nearestCopy(int value, int reference, int period) {
        return reference + Math.floorMod(value - reference + period / 2, period) - period / 2;
    }

    private double wrap(double value, double period) {

        double wrapped = value % period;

        return wrapped < 0.0 ? wrapped + period : wrapped;
    }

    // Accessible \\

    public WeatherInstance getCell(WeatherWindowStruct weatherWindowStruct, int windowX, int windowZ) {

        int cellX = Math.floorMod(weatherWindowStruct.getOriginCellX() + windowX, worldCellCountX);
        int cellZ = Math.floorMod(weatherWindowStruct.getOriginCellZ() + windowZ, worldCellCountZ);

        return cellKey2WeatherInstance.get(Coordinate2Long.pack(cellX, cellZ));
    }

    public boolean hasActiveMap() {
        return mapWorldHandle != null;
    }

    public WorldHandle getMapWorld() {
        return mapWorldHandle;
    }

    public int getMapResolution() {
        return mapResolution;
    }

    public float getCellSizeBlocks() {
        return (float) cellSizeBlocks;
    }

    public float getShapePeriodBlocks() {
        return (float) shapePeriodBlocks;
    }
}
