package application.bootstrap.weatherpipeline.temperature;

import application.bootstrap.weatherpipeline.WeatherSetting;
import engine.root.InstancePackage;

public class TemperatureInstance extends InstancePackage {

    /*
     * One grid's air temperature, resolved each frame from its local weather:
     * at sea level in a biome of no warmth of its own, and where its focal
     * entity stands, eased so crossing into another biome never jumps. The
     * place's reads color the sky, choose rain or snow and ride along with
     * the wind; the sea level's is what any other place is measured from.
     */

    // Temperature
    private float seaLevelTemperature;
    private float placeOffset;
    private boolean placed;

    // Constructor \\

    public void constructor() {

        this.seaLevelTemperature = WeatherSetting.DEFAULT_BASE_TEMPERATURE;
        this.placeOffset = 0f;
        this.placed = false;
    }

    // Accessible \\

    public void setTemperature(float seaLevelTemperature, float placeOffset, float share) {

        this.seaLevelTemperature = seaLevelTemperature;
        this.placeOffset += (placeOffset - this.placeOffset) * (placed ? share : 1f);
        this.placed = true;
    }

    public float getSeaLevelTemperature() {
        return seaLevelTemperature;
    }

    public float getTemperature() {
        return seaLevelTemperature + placeOffset;
    }
}