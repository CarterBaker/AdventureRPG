package application.bootstrap.weatherpipeline.precipitationmanager;

import application.bootstrap.shaderpipeline.ubo.UBOInstance;
import application.bootstrap.shaderpipeline.ubomanager.UBOManager;
import application.bootstrap.weatherpipeline.WeatherSetting;
import application.bootstrap.weatherpipeline.precipitation.PrecipitationInstance;
import application.bootstrap.weatherpipeline.weather.WeatherInstance;
import application.bootstrap.weatherpipeline.wind.WindInstance;
import application.bootstrap.worldpipeline.grid.GridInstance;
import engine.root.SystemPackage;
import engine.util.mathematics.curves.CurveUtility;
import engine.util.mathematics.vectors.Vector3;

class PrecipitationBufferSystem extends SystemPackage {

    /*
     * Resolves what is falling on one grid and pushes it to that grid's
     * PrecipitationData UBO. Intensity is the local weather's blended
     * precipitation, so rain eases in and out with the weather transition;
     * the share that falls as snow eases in as the grid's own temperature
     * drops through freezing; the drift is that grid's local wind.
     */

    // Internal
    private UBOManager uboManager;

    // Internal \\

    @Override
    protected void get() {
        this.uboManager = get(UBOManager.class);
    }

    // State \\

    void resolveState(GridInstance gridInstance) {

        WeatherInstance weatherInstance = gridInstance.getWeatherInstance();
        WindInstance windInstance = gridInstance.getWindInstance();

        float intensity = weatherInstance.isConfigured()
                ? Math.max(0f, Math.min(1f, weatherInstance.getBlendedPrecipitationIntensity()))
                : 0f;
        float snow = resolveSnowShare(gridInstance.getTemperatureInstance().getTemperature());

        Vector3 windDirection = windInstance.getLocalWindDirection();
        float drift = windInstance.getLocalWindSpeed() * WeatherSetting.PRECIPITATION_WIND_DRIFT_SCALE;

        gridInstance.getPrecipitationInstance().setState(intensity, snow, windDirection.x * drift, windDirection.z
                * drift);
    }

    private float resolveSnowShare(float temperature) {

        float low = WeatherSetting.PRECIPITATION_SNOW_TEMPERATURE - WeatherSetting.PRECIPITATION_SNOW_BLEND_RANGE;
        float high = WeatherSetting.PRECIPITATION_SNOW_TEMPERATURE + WeatherSetting.PRECIPITATION_SNOW_BLEND_RANGE;

        return 1f - CurveUtility.smoothstep(low, high, temperature);
    }

    // Push \\

    void pushData(GridInstance gridInstance) {

        PrecipitationInstance precipitationInstance = gridInstance.getPrecipitationInstance();
        UBOInstance uboInstance = gridInstance.getPrecipitationDataUBO();

        uboInstance.updateUniform(WeatherSetting.UNIFORM_PRECIPITATION_COLUMNS,
                precipitationInstance.getPackedColumns());
        uboInstance.updateUniform(WeatherSetting.UNIFORM_PRECIPITATION_WINDOW, precipitationInstance.getWindow());
        uboInstance.updateUniform(WeatherSetting.UNIFORM_PRECIPITATION_STATE, precipitationInstance.getState());

        uboManager.push(uboInstance);
    }
}
