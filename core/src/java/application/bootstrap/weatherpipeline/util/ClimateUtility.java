package application.bootstrap.weatherpipeline.util;

import application.bootstrap.weatherpipeline.WeatherSetting;
import application.bootstrap.worldpipeline.world.WorldHandle;
import engine.root.EngineUtility;

public class ClimateUtility extends EngineUtility {

    /*
     * How the air cools with height: by the same degrees for every scale
     * height of the planet's own air, so a mountain on a small world freezes
     * as a mountain does and the air of every planet cools as its own thins.
     * Below sea level it stays as it is at the shore.
     */

    // Lapse \\

    public static float resolveLapse(WorldHandle worldHandle, float altitude) {
        return Math.max(0f, altitude) * WeatherSetting.TEMPERATURE_LAPSE_PER_SCALE_HEIGHT
                / worldHandle.getAtmosphere().getScaleHeight();
    }
}
