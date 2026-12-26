package application.bootstrap.weatherpipeline.precipitationmanager;

import application.bootstrap.shaderpipeline.ubo.UBOInstance;
import application.bootstrap.shaderpipeline.ubomanager.UBOManager;
import application.bootstrap.vehiclepipeline.vehiclemanager.VehicleRiderSystem;
import application.bootstrap.weatherpipeline.WeatherSetting;
import application.bootstrap.weatherpipeline.precipitation.PrecipitationInstance;
import application.bootstrap.weatherpipeline.snow.SnowHandle;
import application.bootstrap.weatherpipeline.snowmanager.SnowManager;
import application.bootstrap.weatherpipeline.util.SnowUtility;
import application.bootstrap.weatherpipeline.weather.WeatherInstance;
import application.bootstrap.weatherpipeline.wind.WindInstance;
import application.bootstrap.worldpipeline.grid.GridInstance;
import engine.root.SystemPackage;
import engine.util.mathematics.vectors.Vector3;

class PrecipitationBufferSystem extends SystemPackage {

    /*
     * Resolves what is falling on one grid and pushes it to that grid's PrecipitationData UBO. Intensity is the local
     * weather's blended precipitation, so rain eases in and out with the weather transition; the share that falls as
     * snow eases in as the grid's own temperature drops through the freezing of its planet's snow; the drift is that
     * grid's local wind. Around someone aboard under a filled shield or in a sealed hull nothing falls within the
     * vehicle's own reach.
     */

    // Internal
    private UBOManager uboManager;
    private SnowManager snowManager;
    private VehicleRiderSystem vehicleRiderSystem;

    // Internal \\

    @Override
    protected void get() {

        // Internal
        this.uboManager = get(UBOManager.class);
        this.snowManager = get(SnowManager.class);
        this.vehicleRiderSystem = get(VehicleRiderSystem.class);
    }

    // State \\

    void resolveState(GridInstance gridInstance) {

        WeatherInstance weatherInstance = gridInstance.getWeatherInstance();
        WindInstance windInstance = gridInstance.getWindInstance();

        float intensity = weatherInstance.isConfigured()
                ? Math.max(0f, Math.min(1f, weatherInstance.getBlendedPrecipitationIntensity()))
                : 0f;
        SnowHandle snowHandle = snowManager.findSnowHandle(gridInstance.getWorldHandle());
        float snow = snowHandle == null ? 0f
                : SnowUtility.resolveSnowShare(snowHandle, gridInstance.getTemperatureInstance().getTemperature());

        Vector3 windDirection = windInstance.getLocalWindDirection();
        float drift = windInstance.getLocalWindSpeed() * WeatherSetting.PRECIPITATION_WIND_DRIFT_SCALE;

        gridInstance.getPrecipitationInstance().setState(intensity, snow, windDirection.x * drift, windDirection.z
                * drift);
        gridInstance.getPrecipitationInstance().setShelterReach(
                vehicleRiderSystem.resolveShelterReach(gridInstance.getFocalEntity()));
    }

    // Push \\

    void pushData(GridInstance gridInstance) {

        PrecipitationInstance precipitationInstance = gridInstance.getPrecipitationInstance();
        UBOInstance uboInstance = gridInstance.getPrecipitationDataUBO();

        uboInstance.updateUniform(WeatherSetting.UNIFORM_PRECIPITATION_COLUMNS,
                precipitationInstance.getPackedColumns());
        uboInstance.updateUniform(WeatherSetting.UNIFORM_PRECIPITATION_WINDOW, precipitationInstance.getWindow());
        uboInstance.updateUniform(WeatherSetting.UNIFORM_PRECIPITATION_STATE, precipitationInstance.getState());
        uboInstance.updateUniform(WeatherSetting.UNIFORM_PRECIPITATION_SHELTER,
                precipitationInstance.getShelterReach());

        uboManager.push(uboInstance);
    }
}
