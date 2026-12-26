package application.bootstrap.weatherpipeline.windmanager;

import application.bootstrap.calendarpipeline.clock.ClockInstance;
import application.bootstrap.calendarpipeline.clockmanager.ClockManager;
import application.bootstrap.weatherpipeline.WeatherSetting;
import application.bootstrap.weatherpipeline.season.SeasonHandle;
import application.bootstrap.weatherpipeline.seasonmanager.SeasonManager;
import application.bootstrap.weatherpipeline.weather.WeatherInstance;
import application.bootstrap.weatherpipeline.wind.WindInstance;
import engine.root.BranchPackage;
import engine.root.EngineSetting;

class LocalWindBranch extends BranchPackage {

    /*
     * Recomputes one grid's local wind every frame. Direction is the way the
     * air over the grid blows, round the highs and lows and along the wind
     * belts, with a shared gust wobble. Speed is the season's base speed
     * varied by a two-layer gust oscillation, shaped by that grid's own
     * diurnal curve, then scaled by how hard that air blows and by the grid's
     * own current weather.
     */

    // Internal
    private ClockManager clockManager;
    private SeasonManager seasonManager;

    // Season
    private String lastSeasonName;
    private SeasonHandle seasonHandle;

    // Elapsed
    private float elapsedTime;

    @Override
    protected void get() {

        this.clockManager = get(ClockManager.class);
        this.seasonManager = get(SeasonManager.class);
    }

    // Time \\

    void advanceTime(float deltaTime) {

        elapsedTime += deltaTime;
        resolveActiveSeason();
    }

    float getElapsedTime() {
        return elapsedTime;
    }

    void setElapsedTime(float elapsedTime) {
        this.elapsedTime = elapsedTime;
    }

    private void resolveActiveSeason() {

        String currentSeasonName = clockManager.getClockHandle().getCurrentSeason();

        if (currentSeasonName == null || currentSeasonName.equals(lastSeasonName))
            return;

        lastSeasonName = currentSeasonName;
        seasonHandle = seasonManager.getSeasonHandleFromSeasonName(currentSeasonName);
    }

    // Local Wind \\

    void updateLocalWind(WindInstance windInstance, WeatherInstance weatherInstance, ClockInstance clockInstance) {

        float baseWindSpeed = WeatherSetting.WIND_GLOBAL_SPEED;
        float windVariance = 0f;

        if (seasonHandle != null) {
            baseWindSpeed = seasonHandle.getBaseWindSpeed();
            windVariance = seasonHandle.getWindVariance();
        }

        boolean weatherResolved = weatherInstance != null && weatherInstance.isConfigured();

        float weatherTurbulence = weatherResolved
                ? weatherInstance.getBlendedWindTurbulenceScale()
                : WeatherSetting.DEFAULT_WEATHER_WIND_TURBULENCE_SCALE;

        float weatherSpeedScale = weatherResolved
                ? weatherInstance.getBlendedWindSpeedScale()
                : WeatherSetting.DEFAULT_WEATHER_WIND_SPEED_SCALE;

        updateDirection(windInstance, weatherTurbulence);
        updateSpeed(windInstance, baseWindSpeed, windVariance, weatherTurbulence, weatherSpeedScale, clockInstance);
    }

    private void updateDirection(WindInstance windInstance, float weatherTurbulence) {

        float airAngle = (float) Math.atan2(windInstance.getAirZ(), windInstance.getAirX());
        float gustWobbleRadians = (float) Math.toRadians(
                Math.sin(elapsedTime * WeatherSetting.WIND_GUST_DIRECTION_FREQUENCY)
                        * WeatherSetting.WIND_GUST_DIRECTION_WOBBLE_DEGREES * weatherTurbulence);
        float localAngle = airAngle + gustWobbleRadians;

        windInstance.setLocalWindDirection(
                (float) Math.cos(localAngle),
                0.0f,
                (float) Math.sin(localAngle));
    }

    private void updateSpeed(
            WindInstance windInstance,
            float baseWindSpeed,
            float windVariance,
            float weatherTurbulence,
            float weatherSpeedScale,
            ClockInstance clockInstance) {

        float speedGust = (float) (Math.sin(elapsedTime * WeatherSetting.WIND_GUST_SPEED_FREQUENCY)
                * WeatherSetting.WIND_GUST_PRIMARY_WEIGHT
                + Math.sin(elapsedTime * WeatherSetting.WIND_GUST_SPEED_FREQUENCY_SECONDARY
                        + WeatherSetting.WIND_GUST_SECONDARY_PHASE) * WeatherSetting.WIND_GUST_SECONDARY_WEIGHT)
                * weatherTurbulence;

        float seasonalSpeed = baseWindSpeed + speedGust * windVariance;

        float diurnalFactor = 1f + computeDiurnalFactor(clockInstance) * WeatherSetting.WIND_DIURNAL_STRENGTH;

        float speedBeforeWeather = Math.max(
                WeatherSetting.WIND_MIN_SPEED_FLOOR,
                seasonalSpeed * diurnalFactor);

        float airSpeedScale = Math.clamp(
                (float) Math.sqrt(windInstance.getAir().getWindSpeed()), WeatherSetting.WIND_AIR_SCALE_MIN,
                WeatherSetting.WIND_AIR_SCALE_MAX);

        windInstance.setLocalWindSpeed(speedBeforeWeather * airSpeedScale * weatherSpeedScale);
    }

    private float computeDiurnalFactor(ClockInstance clockInstance) {

        double visualTimeOfDay = clockInstance.getVisualTimeOfDay();
        double angle = (visualTimeOfDay - WeatherSetting.WIND_DIURNAL_PEAK_TIME)
                * EngineSetting.FULL_TURN_RADIANS_DOUBLE;

        return (float) Math.cos(angle);
    }
}