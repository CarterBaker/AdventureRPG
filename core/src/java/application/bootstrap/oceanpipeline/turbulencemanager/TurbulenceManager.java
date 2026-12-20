package application.bootstrap.oceanpipeline.turbulencemanager;

import java.util.Arrays;

import application.bootstrap.oceanpipeline.OceanSetting;
import application.bootstrap.oceanpipeline.turbulence.TurbulenceInstance;
import application.bootstrap.weatherpipeline.WeatherSetting;
import application.bootstrap.weatherpipeline.weather.WeatherInstance;
import application.bootstrap.weatherpipeline.weather.WeatherWindowStruct;
import application.bootstrap.weatherpipeline.weatherpatternmanager.WeatherPatternManager;
import application.bootstrap.worldpipeline.grid.GridInstance;
import application.bootstrap.worldpipeline.util.WorldWrapUtility;
import application.bootstrap.worldpipeline.worldstreammanager.WorldStreamManager;
import engine.root.EngineSetting;
import engine.root.ManagerPackage;
import engine.util.mathematics.curves.CurveUtility;
import engine.util.mathematics.extras.Coordinate2Long;
import engine.util.mathematics.extras.NoiseUtility;
import it.unimi.dsi.fastutil.objects.ObjectArrayList;

public class TurbulenceManager extends ManagerPackage {

    /*
     * Owns ocean turbulence, the weather term of the sea state, and the ocean
     * clock every wave and gust runs on. Each frame rebuilds every grid's
     * TurbulenceInstance from its local weather plus nearby differing weather
     * cells, so an approaching storm roughens the sea ahead of it and a storm
     * to the west raises giant waves only on the western water. Grids resolve
     * in LATE_UPDATE, once FIXED_UPDATE has settled their reference chunk,
     * since every cell position is relative to it.
     */

    // Internal
    private WeatherPatternManager weatherPatternManager;
    private WorldStreamManager worldStreamManager;

    // Time
    private double elapsedSeconds;

    // Scratch
    private final WeatherWindowStruct weatherWindowStruct = new WeatherWindowStruct();
    private long[] sortScratch;
    private float[] cellStrengthScratch;

    // Internal \\

    @Override
    protected void create() {

        // Time
        this.elapsedSeconds = 0.0;

        // Scratch
        int mapCellCount = WeatherSetting.WEATHER_MAP_RESOLUTION * WeatherSetting.WEATHER_MAP_RESOLUTION;

        this.sortScratch = new long[mapCellCount];
        this.cellStrengthScratch = new float[mapCellCount];
    }

    @Override
    protected void get() {

        // Internal
        this.weatherPatternManager = get(WeatherPatternManager.class);
        this.worldStreamManager = get(WorldStreamManager.class);
    }

    // On-Demand \\

    public float sampleTurbulence(GridInstance gridInstance, double worldBlockX, double worldBlockZ) {
        return gridInstance.getTurbulenceInstance().sampleStrength(
                toRelativeX(gridInstance, worldBlockX),
                toRelativeZ(gridInstance, worldBlockZ));
    }

    public float toRelativeX(GridInstance gridInstance, double worldBlockX) {

        double originX = (double) Coordinate2Long.unpackX(gridInstance.getActiveChunkCoordinate())
                * EngineSetting.CHUNK_SIZE;

        return (float) WorldWrapUtility.wrappedBlockDeltaX(gridInstance.getWorldHandle(), worldBlockX, originX);
    }

    public float toRelativeZ(GridInstance gridInstance, double worldBlockZ) {

        double originZ = (double) Coordinate2Long.unpackY(gridInstance.getActiveChunkCoordinate())
                * EngineSetting.CHUNK_SIZE;

        return (float) WorldWrapUtility.wrappedBlockDeltaZ(gridInstance.getWorldHandle(), worldBlockZ, originZ);
    }

    // Update \\

    @Override
    protected void update() {
        elapsedSeconds += internal.getDeltaTime();
    }

    @Override
    protected void lateUpdate() {

        ObjectArrayList<GridInstance> grids = worldStreamManager.getGrids();
        Object[] elements = grids.elements();
        int size = grids.size();

        for (int i = 0; i < size; i++)
            resolveGrid((GridInstance) elements[i]);
    }

    private void resolveGrid(GridInstance gridInstance) {

        TurbulenceInstance turbulenceInstance = gridInstance.getTurbulenceInstance();
        WeatherInstance localWeatherInstance = gridInstance.getWeatherInstance();

        float ambientStrength = localWeatherInstance.isConfigured()
                ? computeStrength(localWeatherInstance, WeatherSetting.WEATHER_LOCAL_KEY_SEED)
                : 0f;
        float ambientWeatherStrength = localWeatherInstance.isConfigured()
                ? computeWeatherStrength(localWeatherInstance)
                : 0f;

        turbulenceInstance.beginField(ambientStrength);

        resolveCells(turbulenceInstance, gridInstance, ambientWeatherStrength);
    }

    // Cells \\

    private void resolveCells(
            TurbulenceInstance turbulenceInstance,
            GridInstance gridInstance,
            float ambientWeatherStrength) {

        if (!weatherPatternManager.hasActiveMap())
            return;

        weatherPatternManager.resolveWindow(gridInstance, weatherWindowStruct);

        int resolution = weatherPatternManager.getMapResolution();
        float cellSizeBlocks = weatherPatternManager.getCellSizeBlocks();
        float rangeBlocks = OceanSetting.OCEAN_TURBULENCE_WEATHER_RANGE_CELLS * cellSizeBlocks;
        int candidateCount = 0;

        for (int z = 0; z < resolution; z++) {
            for (int x = 0; x < resolution; x++) {

                WeatherInstance cellWeatherInstance = weatherPatternManager.getCell(weatherWindowStruct, x, z);

                if (cellWeatherInstance == null)
                    continue;

                float centerX = (x + EngineSetting.CELL_CENTER_OFFSET) * cellSizeBlocks
                        - weatherWindowStruct.getMapOriginXBlocks();
                float centerZ = (z + EngineSetting.CELL_CENTER_OFFSET) * cellSizeBlocks
                        - weatherWindowStruct.getMapOriginZBlocks();
                float distanceBlocks = (float) Math.sqrt(centerX * centerX + centerZ * centerZ);

                if (distanceBlocks >= rangeBlocks)
                    continue;

                if (Math.abs(computeWeatherStrength(cellWeatherInstance) - ambientWeatherStrength)
                        <= OceanSetting.OCEAN_TURBULENCE_STRENGTH_EPSILON)
                    continue;

                int index = z * resolution + x;

                cellStrengthScratch[index] = computeStrength(cellWeatherInstance, cellWeatherInstance.getCellKey());
                sortScratch[candidateCount++] = Coordinate2Long.pack(Float.floatToRawIntBits(distanceBlocks), index);
            }
        }

        Arrays.sort(sortScratch, 0, candidateCount);

        float radiusBlocks = cellSizeBlocks * OceanSetting.OCEAN_TURBULENCE_WEATHER_CELL_RADIUS_RATIO;

        for (int i = 0; i < candidateCount; i++) {

            int index = Coordinate2Long.unpackY(sortScratch[i]);
            float distanceBlocks = Float.intBitsToFloat(Coordinate2Long.unpackX(sortScratch[i]));
            int x = index % resolution;
            int z = index / resolution;

            boolean added = turbulenceInstance.addCell(
                    (x + EngineSetting.CELL_CENTER_OFFSET) * cellSizeBlocks - weatherWindowStruct.getMapOriginXBlocks(),
                    (z + EngineSetting.CELL_CENTER_OFFSET) * cellSizeBlocks - weatherWindowStruct.getMapOriginZBlocks(),
                    radiusBlocks,
                    OceanSetting.OCEAN_TURBULENCE_CELL_WEIGHT * resolveRangeFade(distanceBlocks, rangeBlocks),
                    cellStrengthScratch[index]);

            if (!added)
                return;
        }
    }

    private float resolveRangeFade(float distanceBlocks, float rangeBlocks) {

        float fadeStart = rangeBlocks * OceanSetting.OCEAN_TURBULENCE_WEATHER_FADE_START_RATIO;
        float t = Math.max(0f, Math.min(1f, (distanceBlocks - fadeStart) / Math.max(rangeBlocks - fadeStart, 1f)));

        return 1f - CurveUtility.smoothstep(t);
    }

    private float computeStrength(WeatherInstance weatherInstance, long gustKey) {

        float gust = NoiseUtility.noise2(
                OceanSetting.OCEAN_TURBULENCE_SEED ^ gustKey,
                elapsedSeconds * OceanSetting.OCEAN_TURBULENCE_GUST_FREQUENCY,
                0.0);

        float strength = computeWeatherStrength(weatherInstance)
                * (1f + gust * OceanSetting.OCEAN_TURBULENCE_GUST_VARIANCE);

        return Math.max(0f, Math.min(OceanSetting.OCEAN_TURBULENCE_MAX_STRENGTH, strength));
    }

    private float computeWeatherStrength(WeatherInstance weatherInstance) {

        float windStrength = weatherInstance.getBlendedWindSpeedScale()
                * weatherInstance.getBlendedWindTurbulenceScale()
                * OceanSetting.OCEAN_TURBULENCE_WIND_WEIGHT;
        float rainStrength = weatherInstance.getBlendedPrecipitationIntensity()
                * OceanSetting.OCEAN_TURBULENCE_PRECIPITATION_WEIGHT;

        return windStrength + rainStrength;
    }

    // Grid Factory \\

    public TurbulenceInstance createTurbulenceInstance() {

        TurbulenceInstance turbulenceInstance = create(TurbulenceInstance.class);

        turbulenceInstance.constructor();

        return turbulenceInstance;
    }

    // Accessible \\

    public double getElapsedSeconds() {
        return elapsedSeconds;
    }
}
