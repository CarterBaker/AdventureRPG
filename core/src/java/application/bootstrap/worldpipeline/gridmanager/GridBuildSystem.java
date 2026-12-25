package application.bootstrap.worldpipeline.gridmanager;

import java.util.Arrays;

import application.bootstrap.calendarpipeline.clockmanager.ClockManager;
import application.bootstrap.entitypipeline.entity.EntityInstance;
import application.bootstrap.oceanpipeline.OceanSetting;
import application.bootstrap.oceanpipeline.exposuremanager.ExposureManager;
import application.bootstrap.oceanpipeline.turbulencemanager.TurbulenceManager;
import application.bootstrap.oceanpipeline.wavemanager.WaveManager;
import application.bootstrap.renderpipeline.fbo.FBOInstance;
import application.bootstrap.shaderpipeline.ShaderSetting;
import application.bootstrap.shaderpipeline.texturemanager.TextureManager;
import application.bootstrap.shaderpipeline.ubo.UBOHandle;
import application.bootstrap.shaderpipeline.ubo.UBOInstance;
import application.bootstrap.shaderpipeline.ubomanager.UBOManager;
import application.bootstrap.weatherpipeline.WeatherSetting;
import application.bootstrap.weatherpipeline.precipitationmanager.PrecipitationManager;
import application.bootstrap.weatherpipeline.snowmanager.SnowManager;
import application.bootstrap.weatherpipeline.weatherpatternmanager.WeatherPatternManager;
import application.bootstrap.weatherpipeline.windmanager.WindManager;
import application.bootstrap.worldpipeline.WorldSetting;
import application.bootstrap.worldpipeline.grid.GridInstance;
import application.bootstrap.worldpipeline.grid.GridRangeStruct;
import application.bootstrap.worldpipeline.gridslot.GridSlotDetailLevel;
import application.bootstrap.worldpipeline.gridslot.GridSlotHandle;
import application.kernel.windowpipeline.window.WindowInstance;
import engine.root.EngineSetting;
import engine.root.SystemPackage;
import engine.util.mathematics.extras.Coordinate2Long;
import engine.util.mathematics.vectors.Vector2;
import it.unimi.dsi.fastutil.longs.Long2ObjectOpenHashMap;
import it.unimi.dsi.fastutil.longs.LongArrayList;
import it.unimi.dsi.fastutil.longs.LongIterator;
import it.unimi.dsi.fastutil.longs.LongOpenHashSet;

class GridBuildSystem extends SystemPackage {

    /*
     * Constructs a GridInstance and all GridSlotHandles for a given focal
     * entity, window and range, including each window's own cloned clock,
     * weather, wind, precipitation, ocean turbulence, lighting and render
     * settings UBO instances. Rebuilding re-lays an existing grid's slots for
     * the range it follows in place and releases the slot UBOs it replaces,
     * leaving the grid's per-window state untouched. The slots form a disc of
     * the range's render distance, so a range of zero lays none.
     */

    // Internal
    private UBOManager uboManager;
    private TextureManager textureManager;
    private ClockManager clockManager;
    private WeatherPatternManager weatherPatternManager;
    private WindManager windManager;
    private PrecipitationManager precipitationManager;
    private SnowManager snowManager;
    private TurbulenceManager turbulenceManager;
    private ExposureManager exposureManager;
    private WaveManager waveManager;

    // Config
    private int chunkSize;
    private int megaChunkSize;
    private int chunkPoolMaxOverflow;

    // Base UBO Handles
    private UBOHandle timeBaseUBOHandle;
    private UBOHandle sunLightBaseUBOHandle;
    private UBOHandle moonLightBaseUBOHandle;
    private UBOHandle skyColorBaseUBOHandle;
    private UBOHandle celestialBaseUBOHandle;
    private UBOHandle spaceBaseUBOHandle;
    private UBOHandle weatherMapBaseUBOHandle;
    private UBOHandle windBaseUBOHandle;
    private UBOHandle precipitationBaseUBOHandle;
    private UBOHandle snowBaseUBOHandle;
    private UBOHandle oceanBaseUBOHandle;
    private UBOHandle settingsBaseUBOHandle;

    // Internal \\

    @Override
    protected void create() {

        this.chunkSize = EngineSetting.CHUNK_SIZE;
        this.megaChunkSize = EngineSetting.MEGA_CHUNK_SIZE;
        this.chunkPoolMaxOverflow = WorldSetting.CHUNK_POOL_MAX_OVERFLOW;
    }

    @Override
    protected void get() {

        this.uboManager = get(UBOManager.class);
        this.textureManager = get(TextureManager.class);
        this.clockManager = get(ClockManager.class);
        this.weatherPatternManager = get(WeatherPatternManager.class);
        this.windManager = get(WindManager.class);
        this.precipitationManager = get(PrecipitationManager.class);
        this.snowManager = get(SnowManager.class);
        this.turbulenceManager = get(TurbulenceManager.class);
        this.exposureManager = get(ExposureManager.class);
        this.waveManager = get(WaveManager.class);
    }

    @Override
    protected void awake() {

        this.timeBaseUBOHandle = uboManager.getUBOHandleFromUBOName(WorldSetting.UBO_TIME_DATA_NAME);
        this.sunLightBaseUBOHandle = uboManager.getUBOHandleFromUBOName(WorldSetting.SUN_LIGHT_UBO);
        this.moonLightBaseUBOHandle = uboManager.getUBOHandleFromUBOName(WorldSetting.MOON_LIGHT_UBO);
        this.skyColorBaseUBOHandle = uboManager.getUBOHandleFromUBOName(WorldSetting.SKY_COLOR_UBO);
        this.celestialBaseUBOHandle = uboManager.getUBOHandleFromUBOName(WorldSetting.CELESTIAL_DATA_UBO);
        this.spaceBaseUBOHandle = uboManager.getUBOHandleFromUBOName(WorldSetting.SPACE_DATA_UBO);
        this.weatherMapBaseUBOHandle = uboManager.getUBOHandleFromUBOName(WeatherSetting.WEATHER_MAP_UBO);
        this.windBaseUBOHandle = uboManager.getUBOHandleFromUBOName(WeatherSetting.WIND_DATA_UBO);
        this.precipitationBaseUBOHandle = uboManager.getUBOHandleFromUBOName(WeatherSetting.PRECIPITATION_DATA_UBO);
        this.snowBaseUBOHandle = uboManager.getUBOHandleFromUBOName(WeatherSetting.SNOW_DATA_UBO);
        this.oceanBaseUBOHandle = uboManager.getUBOHandleFromUBOName(OceanSetting.OCEAN_DATA_UBO);
        this.settingsBaseUBOHandle = uboManager.getUBOHandleFromUBOName(EngineSetting.SETTINGS_UBO);
    }

    // Build \\

    GridInstance buildGrid(
            EntityInstance focalEntityInstance,
            WindowInstance windowInstance,
            FBOInstance renderTargetFBOInstance,
            GridRangeStruct gridRangeStruct) {

        int renderDistance = gridRangeStruct.getRenderDistance();
        float radius = calculateRadius(renderDistance);
        float radiusSquared = radius * radius;

        long[] loadOrder = assignLoadOrder(renderDistance);
        LongOpenHashSet gridCoordinates = collectGridCoordinates(loadOrder);

        int totalSlots = loadOrder.length;
        int maxChunks = totalSlots + chunkPoolMaxOverflow;

        GridInstance gridInstance = create(GridInstance.class);

        Long2ObjectOpenHashMap<GridSlotHandle> gridSlots = createGridSlotHandles(
                gridCoordinates,
                gridInstance);

        populateCoveredSlots(gridSlots);

        int immediateSlotCount = countImmediateSlots(loadOrder, gridSlots);
        int prioritySlotCount = countPrioritySlots(loadOrder, gridSlots);

        gridInstance.constructor(
                focalEntityInstance,
                windowInstance,
                renderTargetFBOInstance,
                totalSlots,
                loadOrder,
                immediateSlotCount,
                prioritySlotCount,
                gridCoordinates,
                gridSlots,
                radiusSquared,
                gridRangeStruct,
                uboManager.createUBOInstance(settingsBaseUBOHandle),
                maxChunks,
                clockManager.createClockInstance(),
                uboManager.createUBOInstance(timeBaseUBOHandle),
                uboManager.createUBOInstance(sunLightBaseUBOHandle),
                uboManager.createUBOInstance(moonLightBaseUBOHandle),
                uboManager.createUBOInstance(skyColorBaseUBOHandle),
                uboManager.createUBOInstance(celestialBaseUBOHandle),
                uboManager.createUBOInstance(spaceBaseUBOHandle),
                uboManager.createUBOInstance(weatherMapBaseUBOHandle),
                weatherPatternManager.createLocalWeatherInstance(),
                weatherPatternManager.createTemperatureInstance(),
                windManager.createWindInstance(),
                uboManager.createUBOInstance(windBaseUBOHandle),
                precipitationManager.createPrecipitationInstance(),
                uboManager.createUBOInstance(precipitationBaseUBOHandle),
                snowManager.createSnowInstance(),
                uboManager.createUBOInstance(snowBaseUBOHandle),
                turbulenceManager.createTurbulenceInstance(),
                exposureManager.createExposureInstance(),
                waveManager.createWaveInstance(),
                uboManager.createUBOInstance(oceanBaseUBOHandle));

        pushRenderSettings(gridInstance);

        return gridInstance;
    }

    // Rebuild \\

    void rebuildGrid(GridInstance gridInstance) {

        releaseSlotUBOs(gridInstance);

        int renderDistance = gridInstance.getRange().getRenderDistance();
        float radius = calculateRadius(renderDistance);
        long[] loadOrder = assignLoadOrder(renderDistance);
        LongOpenHashSet gridCoordinates = collectGridCoordinates(loadOrder);

        Long2ObjectOpenHashMap<GridSlotHandle> gridSlots = createGridSlotHandles(
                gridCoordinates,
                gridInstance);

        populateCoveredSlots(gridSlots);

        gridInstance.rebuildSlots(
                loadOrder.length,
                loadOrder,
                countImmediateSlots(loadOrder, gridSlots),
                countPrioritySlots(loadOrder, gridSlots),
                gridCoordinates,
                gridSlots,
                radius * radius);

        pushRenderSettings(gridInstance);
    }

    private void releaseSlotUBOs(GridInstance gridInstance) {
        for (GridSlotHandle gridSlotHandle : gridInstance.getGridSlots().values())
            uboManager.destroyInstance(gridSlotHandle.getSlotUBO());
    }

    // Render Settings \\

    void pushRenderSettings(GridInstance gridInstance) {

        UBOInstance settingsUBOInstance = gridInstance.getSettingsDataUBO();

        settingsUBOInstance.updateUniform(WorldSetting.UNIFORM_RENDER_DISTANCE,
                (float) gridInstance.getRenderDistance());
        settingsUBOInstance.updateUniform(WorldSetting.UNIFORM_DETAIL_RADIUS, (float) settings.detailRadius);
        settingsUBOInstance.updateUniform(ShaderSetting.UNIFORM_TEXTURE_ANISOTROPY,
                textureManager.getTextureAnisotropy());
        uboManager.push(settingsUBOInstance);
    }

    // Radius \\

    private float calculateRadius(int renderDistance) {
        return renderDistance * EngineSetting.HALF;
    }

    // Load Order \\

    private long[] assignLoadOrder(int renderDistance) {

        int half = renderDistance / EngineSetting.RADIUS_SIDES;
        float radius = calculateRadius(renderDistance);
        float radiusSquared = radius * radius;

        LongArrayList coordinates = new LongArrayList();
        long[] sortScratch = new long[renderDistance * renderDistance];
        int count = 0;

        for (int x = -half; x < half; x++) {
            for (int y = -half; y < half; y++) {

                int distanceSq = x * x + y * y;

                if (distanceSq > radiusSquared)
                    continue;

                coordinates.add(Coordinate2Long.pack(x, y));
                sortScratch[count] = Coordinate2Long.pack(distanceSq, count);
                count++;
            }
        }

        Arrays.sort(sortScratch, 0, count);

        long[] sorted = new long[count];

        for (int i = 0; i < count; i++) {
            int coordIndex = Coordinate2Long.unpackY(sortScratch[i]);

            sorted[i] = coordinates.getLong(coordIndex);
        }

        return sorted;
    }

    private LongOpenHashSet collectGridCoordinates(long[] loadOrder) {

        LongOpenHashSet gridCoordinates = new LongOpenHashSet();

        for (long coord : loadOrder)
            gridCoordinates.add(coord);

        return gridCoordinates;
    }

    // Grid Slot Handles \\

    private Long2ObjectOpenHashMap<GridSlotHandle> createGridSlotHandles(
            LongOpenHashSet gridCoordinates,
            GridInstance gridInstance) {

        Long2ObjectOpenHashMap<GridSlotHandle> gridSlots = new Long2ObjectOpenHashMap<>();

        UBOHandle baseUBOHandle = uboManager.getUBOHandleFromUBOName(WorldSetting.GRID_COORDINATE_UBO);

        LongIterator it = gridCoordinates.iterator();

        while (it.hasNext()) {

            long gridCoordinate = it.nextLong();

            UBOInstance slotUBOInstance = uboManager.createUBOInstance(baseUBOHandle);

            int chunkX = Coordinate2Long.unpackX(gridCoordinate);
            int chunkY = Coordinate2Long.unpackY(gridCoordinate);

            int gridX = chunkX * chunkSize;
            int gridY = chunkY * chunkSize;

            float absoluteChunkDistance = (float) Math.sqrt(chunkX * chunkX + chunkY * chunkY);
            GridSlotDetailLevel gridSlotDetailLevel =
                    GridSlotDetailLevel.getDetailLevelForDistance(absoluteChunkDistance);

            float chunkDistanceFromCenter = chunkX * chunkX + chunkY * chunkY;
            float chunkAngleFromCenter = (float) Math.atan2(chunkY, chunkX);

            float halfMega = megaChunkSize * EngineSetting.HALF;
            float mcx = chunkX + halfMega;
            float mcy = chunkY + halfMega;
            float megaDistanceFromCenter = mcx * mcx + mcy * mcy;
            float megaAngleFromCenter = (float) Math.atan2(mcy, mcx);

            slotUBOInstance.updateUniform(WorldSetting.UNIFORM_GRID_POSITION, new Vector2(gridX, gridY));
            slotUBOInstance.updateUniform(WorldSetting.UNIFORM_DISTANCE_FROM_CENTER, chunkDistanceFromCenter);
            uboManager.push(slotUBOInstance);

            gridSlots.putIfAbsent(
                    gridCoordinate,
                    createGridSlotHandle(
                            gridCoordinate,
                            slotUBOInstance,
                            chunkDistanceFromCenter,
                            chunkAngleFromCenter,
                            megaDistanceFromCenter,
                            megaAngleFromCenter,
                            gridSlotDetailLevel,
                            gridInstance));
        }

        return gridSlots;
    }

    private GridSlotHandle createGridSlotHandle(
            long gridCoordinate,
            UBOInstance slotUBOInstance,
            float chunkDistanceFromCenter,
            float chunkAngleFromCenter,
            float megaDistanceFromCenter,
            float megaAngleFromCenter,
            GridSlotDetailLevel gridSlotDetailLevel,
            GridInstance gridInstance) {

        GridSlotHandle gridSlotHandle = create(GridSlotHandle.class);

        gridSlotHandle.constructor(
                gridCoordinate,
                slotUBOInstance,
                chunkDistanceFromCenter,
                chunkAngleFromCenter,
                megaDistanceFromCenter,
                megaAngleFromCenter,
                gridSlotDetailLevel,
                gridInstance);

        return gridSlotHandle;
    }

    // Covered Slots \\

    private void populateCoveredSlots(Long2ObjectOpenHashMap<GridSlotHandle> gridSlots) {
        for (Long2ObjectOpenHashMap.Entry<GridSlotHandle> entry : gridSlots.long2ObjectEntrySet()) {

            long gridCoordinate = entry.getLongKey();
            GridSlotHandle gridSlotHandle = entry.getValue();

            int originX = Coordinate2Long.unpackX(gridCoordinate);
            int originY = Coordinate2Long.unpackY(gridCoordinate);

            for (int x = 0; x < megaChunkSize; x++) {
                for (int y = 0; y < megaChunkSize; y++) {

                    long coveredCoordinate = Coordinate2Long.pack(originX + x, originY + y);
                    GridSlotHandle coveredGridSlotHandle = gridSlots.get(coveredCoordinate);

                    if (coveredGridSlotHandle != null)
                        gridSlotHandle.getCoveredSlots().add(coveredGridSlotHandle);
                }
            }
        }
    }

    // Immediate Range \\

    private int countImmediateSlots(long[] loadOrder, Long2ObjectOpenHashMap<GridSlotHandle> gridSlots) {

        int count = 0;

        while (count < loadOrder.length
                && gridSlots.get(loadOrder[count]).getDetailLevel() == GridSlotDetailLevel.IMMEDIATE)
            count++;

        return count;
    }

    // Priority Range \\

    private int countPrioritySlots(long[] loadOrder, Long2ObjectOpenHashMap<GridSlotHandle> gridSlots) {

        int count = 0;

        while (count < loadOrder.length && gridSlots.get(loadOrder[count]).getDetailLevel().prioritized)
            count++;

        return count;
    }
}
