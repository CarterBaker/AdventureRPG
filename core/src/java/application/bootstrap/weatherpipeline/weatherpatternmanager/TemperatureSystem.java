package application.bootstrap.weatherpipeline.weatherpatternmanager;

import application.bootstrap.calendarpipeline.clockmanager.ClockManager;
import application.bootstrap.weatherpipeline.WeatherSetting;
import application.bootstrap.weatherpipeline.seasonmanager.SeasonManager;
import application.bootstrap.weatherpipeline.weather.WeatherInstance;
import engine.root.EngineSetting;
import engine.root.SystemPackage;

class TemperatureSystem extends SystemPackage {

    /*
     * Computes ambient temperature from the season-blended base and variance, a
     * diurnal curve, a slow shared drift and a seeded daily swing, cooled by
     * precipitation and offset by local weather, then scaled by the calendar's
     * star. Driven by the world clock, so it carries on between sessions.
     */

    // Internal
    private ClockManager clockManager;
    private SeasonManager seasonManager;

    // Drift
    private double driftSeconds;

    // Daily
    private float dailySwing;

    // Star
    private float starTemperatureScale;

    // Internal \\

    @Override
    protected void get() {

        this.clockManager = get(ClockManager.class);
        this.seasonManager = get(SeasonManager.class);
    }

    void advanceClock() {

        this.driftSeconds = clockManager.getClockHandle().getWorldSecondsElapsed();
        this.dailySwing = clockManager.getDailyRandom(WeatherSetting.TEMPERATURE_DAILY_STREAM);
        this.starTemperatureScale = clockManager.getCalendarHandle().getStarTemperatureScale();
    }

    // Temperature \\

    float computeTemperature(WeatherInstance weatherInstance, double visualTimeOfDay) {

        float baseTemperature = seasonManager.getBlendedBaseTemperature();
        float temperatureVariance = seasonManager.getBlendedTemperatureVariance();

        float diurnalOffset = computeDiurnalOffset(visualTimeOfDay) * temperatureVariance;
        float driftOffset = (float) Math.sin(driftSeconds * WeatherSetting.TEMPERATURE_DRIFT_FREQUENCY)
                * EngineSetting.HALF * temperatureVariance;
        float dailyOffset = dailySwing * WeatherSetting.TEMPERATURE_DAILY_VARIANCE_SCALE * temperatureVariance;

        float precipitationIntensity = weatherInstance != null ? weatherInstance.getBlendedPrecipitationIntensity()
                : 0f;
        float temperatureModifier = weatherInstance != null ? weatherInstance.getBlendedTemperatureModifier() : 0f;

        float precipitationCooling = precipitationIntensity * WeatherSetting.TEMPERATURE_PRECIPITATION_COOLING;

        float temperature = baseTemperature + diurnalOffset + driftOffset + dailyOffset
                - precipitationCooling + temperatureModifier;

        return applyStar(temperature);
    }

    private float computeDiurnalOffset(double visualTimeOfDay) {

        double angle = (visualTimeOfDay - WeatherSetting.TEMPERATURE_DIURNAL_PEAK_TIME)
                * EngineSetting.FULL_TURN_RADIANS_DOUBLE;

        return (float) Math.cos(angle);
    }

    // Star \\

    private float applyStar(float temperature) {

        float kelvin = temperature + WeatherSetting.TEMPERATURE_KELVIN_OFFSET;

        return kelvin * starTemperatureScale - WeatherSetting.TEMPERATURE_KELVIN_OFFSET;
    }
}
