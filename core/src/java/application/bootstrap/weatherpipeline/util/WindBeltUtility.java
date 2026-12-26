package application.bootstrap.weatherpipeline.util;

import application.bootstrap.weatherpipeline.WeatherSetting;
import application.bootstrap.worldpipeline.world.WorldHandle;
import engine.root.EngineSetting;
import engine.root.EngineUtility;

public final class WindBeltUtility extends EngineUtility {

    /*
     * How a planet's air turns over. Warm air rises along the thermal equator
     * and sinks again part of the way to the pole, and the spin breaks that
     * into belts, more of them the bigger the planet and the faster it turns:
     * a planet the size of ours has three to a hemisphere, the trade winds,
     * the westerlies and the polar easterlies, and a giant a dozen thin
     * bands. A place's belt position counts belts from the thermal equator,
     * negative to its south. Air rises where that count is even and sinks
     * where it is odd; the wind along the ground runs from the sinking air to
     * the rising and is bent aside, westward in the first belt and turn about
     * after it. The thermal equator follows the sun over the year.
     */

    // Belts \\

    public static int resolveBeltCount(WorldHandle worldHandle, double circumferenceBlocks) {

        double turning = Math.abs(worldHandle.getRotationSpeed()) * circumferenceBlocks
                / WeatherSetting.CLIMATE_REFERENCE_CIRCUMFERENCE_BLOCKS;

        return Math.clamp(
                Math.round(WeatherSetting.CLIMATE_REFERENCE_BELTS * Math.sqrt(turning)), 1,
                WeatherSetting.CLIMATE_BELTS_MAX);
    }

    public static double resolveShift(double declination) {
        return Math.clamp(
                declination * WeatherSetting.CLIMATE_SHIFT_SHARE, -WeatherSetting.CLIMATE_SHIFT_MAX_RADIANS,
                WeatherSetting.CLIMATE_SHIFT_MAX_RADIANS);
    }

    public static double resolvePosition(int beltCount, double beltShift, double latitude) {
        return (latitude - beltShift * Math.cos(latitude)) * beltCount / EngineSetting.QUARTER_TURN_RADIANS_DOUBLE;
    }

    public static double resolveLatitude(int beltCount, double beltShift, double position) {

        double latitude = position * EngineSetting.QUARTER_TURN_RADIANS_DOUBLE / beltCount;

        return latitude + beltShift * Math.cos(latitude);
    }

    // Air \\

    public static double resolveLift(double position) {
        return Math.cos(position * Math.PI);
    }

    public static double resolveEastward(double position) {
        return -Math.sin(Math.abs(position) * Math.PI);
    }

    public static double resolveNorthward(double position) {
        return resolveEastward(position) * Math.signum(position) * WeatherSetting.CLIMATE_CROSS_WIND_SHARE;
    }
}
