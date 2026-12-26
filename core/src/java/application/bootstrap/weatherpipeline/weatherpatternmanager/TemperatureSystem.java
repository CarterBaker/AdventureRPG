package application.bootstrap.weatherpipeline.weatherpatternmanager;

import application.bootstrap.calendarpipeline.clock.ClockHandle;
import application.bootstrap.calendarpipeline.clockmanager.ClockManager;
import application.bootstrap.weatherpipeline.WeatherSetting;
import application.bootstrap.weatherpipeline.seasonmanager.SeasonManager;
import application.bootstrap.weatherpipeline.util.ClimateUtility;
import application.bootstrap.weatherpipeline.weather.WeatherInstance;
import application.bootstrap.worldpipeline.WorldSetting;
import application.bootstrap.worldpipeline.biome.BiomeHandle;
import application.bootstrap.worldpipeline.biomemanager.BiomeManager;
import application.bootstrap.worldpipeline.grid.GridInstance;
import application.bootstrap.worldpipeline.world.WorldHandle;
import application.bootstrap.worldpipeline.world.WorldPositionStruct;
import application.bootstrap.worldpipeline.worldstreammanager.WorldStreamManager;
import engine.root.EngineSetting;
import engine.root.SystemPackage;

class TemperatureSystem extends SystemPackage {

    /*
     * Computes each grid's ambient temperature at sea level from the season-
     * blended base and variance, a diurnal curve, the warm or cold air the
     * storms draw over it and a seeded daily swing, cooled by precipitation and offset by local weather,
     * then scaled by the calendar's star, and eases the grid toward the warmth
     * of the place its focal entity stands in. Driven by the world clock, so
     * it carries on between sessions.
     */

    // Internal
    private ClockManager clockManager;
    private SeasonManager seasonManager;
    private BiomeManager biomeManager;
    private WorldStreamManager worldStreamManager;

    // Daily
    private float dailySwing;

    // Star
    private float starTemperatureScale;

    // Scratch
    private float[] sampledBaseTemperatures;
    private float[] sampledTemperatureVariances;

    // Internal \\

    @Override
    protected void create() {

        // Scratch
        this.sampledBaseTemperatures = new float[1];
        this.sampledTemperatureVariances = new float[1];
    }

    @Override
    protected void get() {

        this.clockManager = get(ClockManager.class);
        this.seasonManager = get(SeasonManager.class);
        this.biomeManager = get(BiomeManager.class);
        this.worldStreamManager = get(WorldStreamManager.class);
    }

    void advanceClock() {

        this.dailySwing = clockManager.getDailyRandom(WeatherSetting.TEMPERATURE_DAILY_STREAM);
        this.starTemperatureScale = clockManager.getClockHandle().getStarTemperatureScale();
    }

    // Temperature \\

    float computeTemperature(WeatherInstance weatherInstance, float airWarmth, double visualTimeOfDay) {

        float baseTemperature = seasonManager.getBlendedBaseTemperature();
        float temperatureVariance = seasonManager.getBlendedTemperatureVariance();

        float diurnalOffset = computeDiurnalOffset(visualTimeOfDay) * temperatureVariance;
        float dailyOffset = dailySwing * WeatherSetting.TEMPERATURE_DAILY_VARIANCE_SCALE * temperatureVariance;

        float precipitationIntensity = weatherInstance != null ? weatherInstance.getBlendedPrecipitationIntensity()
                : 0f;
        float temperatureModifier = weatherInstance != null ? weatherInstance.getBlendedTemperatureModifier() : 0f;

        float precipitationCooling = precipitationIntensity * WeatherSetting.TEMPERATURE_PRECIPITATION_COOLING;

        float temperature = baseTemperature + diurnalOffset + airWarmth + dailyOffset
                - precipitationCooling + temperatureModifier;

        return applyStar(temperature);
    }

    void sampleClimate(double yearProgress, int index, float[] baseTemperatures, float[] temperatureVariances) {

        seasonManager.sampleClimate(yearProgress, index, baseTemperatures, temperatureVariances);
        baseTemperatures[index] = applyStar(baseTemperatures[index]);
        temperatureVariances[index] *= starTemperatureScale;
    }

    float resolveMeanTemperature(double calendarDay) {

        int daysPerYear = clockManager.getDaysPerYear();

        sampleClimate(
                (calendarDay - Math.floor(calendarDay / daysPerYear) * daysPerYear) / daysPerYear, 0,
                sampledBaseTemperatures, sampledTemperatureVariances);

        return sampledBaseTemperatures[0];
    }

    float resolveSeaLevelTemperature(WorldHandle worldHandle) {

        ClockHandle clockHandle = clockManager.resolveSkyClock(worldHandle);

        return scaleByStar(
                seasonManager.resolveBaseTemperature(
                        clockHandle.getSeasonCycle(), clockHandle.getVisualYearProgress()),
                clockHandle.getStarTemperatureScale());
    }

    private float computeDiurnalOffset(double visualTimeOfDay) {

        double angle = (visualTimeOfDay - WeatherSetting.TEMPERATURE_DIURNAL_PEAK_TIME)
                * EngineSetting.FULL_TURN_RADIANS_DOUBLE;

        return (float) Math.cos(angle);
    }

    // Star \\

    private float applyStar(float temperature) {
        return scaleByStar(temperature, starTemperatureScale);
    }

    private float scaleByStar(float temperature, float temperatureScale) {
        return (temperature + WeatherSetting.TEMPERATURE_KELVIN_OFFSET) * temperatureScale
                - WeatherSetting.TEMPERATURE_KELVIN_OFFSET;
    }

    // Place \\

    void applyPlace(GridInstance gridInstance, float seaLevelTemperature, float deltaTime) {

        WorldPositionStruct worldPositionStruct = gridInstance.getFocalEntity().getWorldPositionStruct();

        gridInstance.getTemperatureInstance().setTemperature(
                seaLevelTemperature,
                resolvePlaceOffset(gridInstance, worldPositionStruct),
                1f - (float) Math.exp(-WeatherSetting.TEMPERATURE_PLACE_EASE_RATE * deltaTime));
    }

    float resolvePlaceOffset(GridInstance gridInstance, WorldPositionStruct worldPositionStruct) {

        WorldHandle worldHandle = gridInstance.getWorldHandle();
        BiomeHandle biomeHandle = biomeManager.getBiome(
                worldHandle, worldStreamManager.toCanonicalChunk(worldPositionStruct.getChunkCoordinate()));

        return biomeHandle.getTemperature() - ClimateUtility.resolveLapse(
                worldHandle, worldPositionStruct.getPosition().y - WorldSetting.TERRAIN_SEA_LEVEL_BLOCKS);
    }
}
