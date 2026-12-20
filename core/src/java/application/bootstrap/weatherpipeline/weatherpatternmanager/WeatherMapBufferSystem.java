package application.bootstrap.weatherpipeline.weatherpatternmanager;

import java.util.Arrays;

import application.bootstrap.shaderpipeline.ubo.UBOInstance;
import application.bootstrap.shaderpipeline.ubomanager.UBOManager;
import application.bootstrap.weatherpipeline.WeatherSetting;
import application.bootstrap.weatherpipeline.cloud.CloudHandle;
import application.bootstrap.weatherpipeline.util.WeatherScaleUtility;
import application.bootstrap.weatherpipeline.weather.WeatherHandle;
import application.bootstrap.weatherpipeline.weather.WeatherInstance;
import application.bootstrap.weatherpipeline.weather.WeatherWindowStruct;
import application.bootstrap.worldpipeline.WorldSetting;
import application.bootstrap.worldpipeline.grid.GridInstance;
import application.bootstrap.worldpipeline.worldstreammanager.WorldStreamManager;
import engine.root.EngineSetting;
import engine.root.SystemPackage;
import engine.util.mathematics.vectors.Vector2;
import engine.util.mathematics.vectors.Vector4;
import engine.util.mathematics.vectors.Vector4Int;
import it.unimi.dsi.fastutil.objects.ObjectArrayList;

class WeatherMapBufferSystem extends SystemPackage {

    /*
     * Packs each grid's weather window into its WeatherMapData UBO in
     * LATE_UPDATE. Cloud archetypes in the window become altitude-ordered
     * layers with their settings in world blocks, the share of rain each
     * layer carries packed four layers to a vec4, and every cell packs
     * per-layer coverage and density into one ivec4.
     */

    // Internal
    private WeatherPatternManager weatherPatternManager;
    private UBOManager uboManager;
    private WorldStreamManager worldStreamManager;

    // Cells
    private Vector4Int[] cells;

    // Layers
    private int layerCount;
    private CloudHandle[] layerHandles;
    private int[] cloudTypeIndex2LayerSlot;
    private Vector4[] layerColor;
    private Vector4[] layerShape;
    private Vector4[] layerNoise;
    private Vector4[] layerSurface;
    private Vector4[] layerPrecipitation;

    // Scratch
    private WeatherWindowStruct weatherWindowStruct;
    private Vector2 shapeOriginScratch;
    private Vector4 mapOrigin;
    private Vector2 dome;
    private float[] cellCoverage;
    private float[] cellDensityWeighted;
    private float[] cellDensityWeight;
    private float[] slotPrecipitation;

    // Internal \\

    @Override
    protected void create() {

        int maxLayers = WeatherSetting.WEATHER_MAP_MAX_LAYERS;

        // Cells
        this.cells = new Vector4Int[WeatherSetting.WEATHER_MAP_CELL_COUNT];

        for (int i = 0; i < cells.length; i++)
            cells[i] = new Vector4Int();

        // Layers
        this.layerHandles = new CloudHandle[WeatherSetting.MAX_CLOUD_TYPES];
        this.cloudTypeIndex2LayerSlot = new int[WeatherSetting.MAX_CLOUD_TYPES];
        this.layerColor = allocate(maxLayers);
        this.layerShape = allocate(maxLayers);
        this.layerNoise = allocate(maxLayers);
        this.layerSurface = allocate(maxLayers);
        this.layerPrecipitation = allocate(WeatherSetting.WEATHER_MAP_PRECIPITATION_VECTORS);

        // Scratch
        this.cellCoverage = new float[maxLayers];
        this.cellDensityWeighted = new float[maxLayers];
        this.cellDensityWeight = new float[maxLayers];
        this.slotPrecipitation = new float[maxLayers];

        // Scratch
        this.weatherWindowStruct = new WeatherWindowStruct();
        this.shapeOriginScratch = new Vector2();
        this.mapOrigin = new Vector4();
        this.dome = new Vector2();
    }

    @Override
    protected void get() {

        this.weatherPatternManager = get(WeatherPatternManager.class);
        this.uboManager = get(UBOManager.class);
        this.worldStreamManager = get(WorldStreamManager.class);
    }

    // Update \\

    @Override
    protected void lateUpdate() {

        if (!weatherPatternManager.hasActiveMap())
            return;

        ObjectArrayList<GridInstance> grids = worldStreamManager.getGrids();
        Object[] elements = grids.elements();
        int size = grids.size();

        for (int i = 0; i < size; i++)
            writeGrid((GridInstance) elements[i]);
    }

    private void writeGrid(GridInstance gridInstance) {

        weatherPatternManager.resolveWindow(gridInstance, weatherWindowStruct);

        resolveLayers();
        writeLayerTable(gridInstance);
        writeCells();

        mapOrigin.set(
                weatherWindowStruct.getMapOriginXBlocks(),
                weatherWindowStruct.getMapOriginZBlocks(),
                weatherPatternManager.getCellSizeBlocks(),
                weatherPatternManager.getShapePeriodBlocks());

        dome.set(WorldSetting.MACRO_RENDER_DISTANCE_BLOCKS, WorldSetting.TERRAIN_SEA_LEVEL_BLOCKS);

        UBOInstance uboInstance = gridInstance.getWeatherMapUBO();

        uboInstance.updateUniform(WeatherSetting.UNIFORM_WEATHER_CELLS, cells);
        uboInstance.updateUniform(WeatherSetting.UNIFORM_WEATHER_LAYER_COLOR, layerColor);
        uboInstance.updateUniform(WeatherSetting.UNIFORM_WEATHER_LAYER_SHAPE, layerShape);
        uboInstance.updateUniform(WeatherSetting.UNIFORM_WEATHER_LAYER_NOISE, layerNoise);
        uboInstance.updateUniform(WeatherSetting.UNIFORM_WEATHER_LAYER_SURFACE, layerSurface);
        uboInstance.updateUniform(WeatherSetting.UNIFORM_WEATHER_LAYER_PRECIPITATION, layerPrecipitation);
        uboInstance.updateUniform(WeatherSetting.UNIFORM_WEATHER_MAP_ORIGIN, mapOrigin);
        uboInstance.updateUniform(WeatherSetting.UNIFORM_WEATHER_DOME, dome);
        uboInstance.updateUniform(WeatherSetting.UNIFORM_WEATHER_LAYER_COUNT, layerCount);

        uboManager.push(uboInstance);
    }

    // Layers \\

    private void resolveLayers() {

        Arrays.fill(layerHandles, null);
        Arrays.fill(cloudTypeIndex2LayerSlot, -1);

        int resolution = weatherPatternManager.getMapResolution();

        for (int z = 0; z < resolution; z++) {
            for (int x = 0; x < resolution; x++) {

                WeatherInstance weatherInstance = weatherPatternManager.getCell(weatherWindowStruct, x, z);

                if (weatherInstance == null)
                    continue;

                collectCloudTypes(weatherInstance.getPreviousWeatherHandle());
                collectCloudTypes(weatherInstance.getWeatherHandle());
            }
        }

        layerCount = 0;

        for (int i = 0; i < layerHandles.length; i++)
            if (layerHandles[i] != null)
                layerHandles[layerCount++] = layerHandles[i];

        Arrays.fill(layerHandles, layerCount, layerHandles.length, null);
        sortLayersByAltitude();

        layerCount = Math.min(layerCount, WeatherSetting.WEATHER_MAP_MAX_LAYERS);

        for (int slot = 0; slot < layerCount; slot++)
            cloudTypeIndex2LayerSlot[layerHandles[slot].getCloudTypeIndex()] = slot;
    }

    private void collectCloudTypes(WeatherHandle weatherHandle) {

        int cloudCount = weatherHandle.getCloudCount();

        for (int i = 0; i < cloudCount; i++) {
            CloudHandle cloudHandle = weatherHandle.getCloudHandle(i);

            layerHandles[cloudHandle.getCloudTypeIndex()] = cloudHandle;
        }
    }

    private void sortLayersByAltitude() {
        for (int i = 1; i < layerCount; i++) {

            CloudHandle cloudHandle = layerHandles[i];
            int j = i - 1;

            while (j >= 0 && layerHandles[j].getBaseAltitudeKm() > cloudHandle.getBaseAltitudeKm()) {
                layerHandles[j + 1] = layerHandles[j];
                j--;
            }

            layerHandles[j + 1] = cloudHandle;
        }
    }

    private void writeLayerTable(GridInstance gridInstance) {

        float shapePeriodBlocks = weatherPatternManager.getShapePeriodBlocks();

        for (int slot = 0; slot < layerCount; slot++) {

            CloudHandle cloudHandle = layerHandles[slot];
            float scaleBlocks = WeatherScaleUtility.cloudKilometersToBlocks(cloudHandle.getScaleKm());

            weatherPatternManager.resolveShapeOrigin(gridInstance, cloudHandle.getDriftSpeedScale(),
                    shapeOriginScratch);

            layerColor[slot].set(
                    cloudHandle.getCloudColor().x,
                    cloudHandle.getCloudColor().y,
                    cloudHandle.getCloudColor().z,
                    cloudHandle.getSaturation());

            layerShape[slot].set(
                    WorldSetting.TERRAIN_SEA_LEVEL_BLOCKS
                            + WeatherScaleUtility.cloudAltitudeToBlocks(cloudHandle.getBaseAltitudeKm()),
                    WeatherScaleUtility.cloudKilometersToBlocks(cloudHandle.getVerticalThicknessKm()),
                    cloudHandle.getDensity(),
                    cloudHandle.getFullness());

            layerNoise[slot].set(
                    resolveLatticeCount(shapePeriodBlocks, scaleBlocks * cloudHandle.getElongation()),
                    resolveLatticeCount(shapePeriodBlocks, scaleBlocks),
                    Math.max(1f,
                    Math.round(WeatherSetting.CLOUD_DETAIL_FREQUENCY_RATIO * cloudHandle.getDensityNoiseScale())),
                    cloudHandle.getNoiseWarpStrength());

            layerSurface[slot].set(
                    shapeOriginScratch.x,
                    shapeOriginScratch.y,
                    cloudHandle.getCoverageBias(),
                    cloudHandle.getSilhouetteSoftness());
        }

        writeLayerPrecipitation();
    }

    private void writeLayerPrecipitation() {

        Arrays.fill(slotPrecipitation, 0f);

        for (int slot = 0; slot < layerCount; slot++)
            slotPrecipitation[slot] = layerHandles[slot].getPrecipitation();

        for (int i = 0; i < layerPrecipitation.length; i++) {

            int first = i * WeatherSetting.WEATHER_MAP_LAYERS_PER_COMPONENT;

            layerPrecipitation[i].set(
                    slotPrecipitation[first],
                    slotPrecipitation[first + EngineSetting.AXIS_Y],
                    slotPrecipitation[first + EngineSetting.AXIS_Z],
                    slotPrecipitation[first + EngineSetting.AXIS_W]);
        }
    }

    private float resolveLatticeCount(float shapePeriodBlocks, float featureSizeBlocks) {
        return Math.max(1f, Math.round(shapePeriodBlocks / Math.max(featureSizeBlocks, 1f)));
    }

    // Cells \\

    private void writeCells() {

        int resolution = weatherPatternManager.getMapResolution();

        for (int z = 0; z < resolution; z++) {
            for (int x = 0; x < resolution; x++) {

                WeatherInstance weatherInstance = weatherPatternManager.getCell(weatherWindowStruct, x, z);
                Vector4Int packed = cells[z * resolution + x];

                if (weatherInstance == null || layerCount == 0) {
                    packed.set(0, 0, 0, 0);
                    continue;
                }

                resolveCellLayers(weatherInstance);

                packed.set(
                        packCoverage(0),
                        packCoverage(WeatherSetting.WEATHER_MAP_LAYERS_PER_COMPONENT),
                        packDensity(0),
                        packDensity(WeatherSetting.WEATHER_MAP_LAYERS_PER_COMPONENT));
            }
        }
    }

    private void resolveCellLayers(WeatherInstance weatherInstance) {

        Arrays.fill(cellCoverage, 0f);
        Arrays.fill(cellDensityWeighted, 0f);
        Arrays.fill(cellDensityWeight, 0f);

        WeatherHandle previousWeatherHandle = weatherInstance.getPreviousWeatherHandle();
        WeatherHandle currentWeatherHandle = weatherInstance.getWeatherHandle();
        float transitionT = weatherInstance.getEasedTransitionT();

        if (previousWeatherHandle == currentWeatherHandle || transitionT >= 1f) {
            accumulateWeather(currentWeatherHandle, 1f);
            return;
        }

        accumulateWeather(previousWeatherHandle, 1f - transitionT);
        accumulateWeather(currentWeatherHandle, transitionT);
    }

    private void accumulateWeather(WeatherHandle weatherHandle, float weight) {

        int cloudCount = weatherHandle.getCloudCount();

        for (int i = 0; i < cloudCount; i++) {

            int slot = cloudTypeIndex2LayerSlot[weatherHandle.getCloudHandle(i).getCloudTypeIndex()];

            if (slot < 0)
                continue;

            cellCoverage[slot] += weatherHandle.getCloudCoverage(i) * weight;
            cellDensityWeighted[slot] += weatherHandle.getCloudDensityScale(i) * weight;
            cellDensityWeight[slot] += weight;
        }
    }

    // Packing \\

    private int packCoverage(int firstSlot) {

        int packed = 0;

        for (int i = 0; i < WeatherSetting.WEATHER_MAP_LAYERS_PER_COMPONENT; i++)
            packed |= toByte(cellCoverage[firstSlot + i]) << (i * Byte.SIZE);

        return packed;
    }

    private int packDensity(int firstSlot) {

        int packed = 0;

        for (int i = 0; i < WeatherSetting.WEATHER_MAP_LAYERS_PER_COMPONENT; i++) {

            int slot = firstSlot + i;
            float density = cellDensityWeight[slot] > 0f
                    ? cellDensityWeighted[slot] / cellDensityWeight[slot]
                    : 0f;

            packed |= toByte(density / WeatherSetting.WEATHER_MAP_DENSITY_SCALE_MAX) << (i * Byte.SIZE);
        }

        return packed;
    }

    private int toByte(float unit) {
        return Math.round(Math.max(0f, Math.min(1f, unit)) * WeatherSetting.WEATHER_MAP_CHANNEL_MAX);
    }

    // Utility \\

    private static Vector4[] allocate(int size) {

        Vector4[] array = new Vector4[size];

        for (int i = 0; i < size; i++)
            array[i] = new Vector4();

        return array;
    }
}
