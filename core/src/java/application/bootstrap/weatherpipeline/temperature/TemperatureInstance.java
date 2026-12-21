package application.bootstrap.weatherpipeline.temperature;

import application.bootstrap.weatherpipeline.WeatherSetting;
import engine.root.InstancePackage;

public class TemperatureInstance extends InstancePackage {

    /*
     * One grid's own current ambient temperature, resolved each frame from
     * that grid's local weather. Owned directly by GridInstance and read
     * by SkyColorSystem to bias that same grid's sky/cloud colors, and by
     * WindManager to push alongside wind into that grid's own WindData
     * UBO (see WeatherSetting.UNIFORM_TEMPERATURE) for future GPU-side use.
     */

    // Temperature
    private float temperature;

    // Constructor \\

    public void constructor() {
        this.temperature = WeatherSetting.DEFAULT_BASE_TEMPERATURE;
    }

    // Accessible \\

    public void setTemperature(float temperature) {
        this.temperature = temperature;
    }

    public float getTemperature() {
        return temperature;
    }
}