package application.bootstrap.weatherpipeline.util;

import application.bootstrap.weatherpipeline.WeatherSetting;
import application.bootstrap.worldpipeline.world.WorldHandle;
import engine.root.EngineSetting;
import engine.root.EngineUtility;

public class WeatherFlowUtility extends EngineUtility {

    /*
     * Where the weather image stands at any moment, a closed-form function
     * of the world's time in game seconds: carried along at the world's
     * prevailing speed and swung across it by a two-wave meander. The live
     * flow and every look back at the weather of another day read it here, so
     * the storm a player saw is the storm worked out afterwards.
     */

    // Flow \\

    public static double resolveOffsetXBlocks(WorldHandle worldHandle, double flowSeconds) {
        return resolvePrevailingSpeed(worldHandle) * flowSeconds;
    }

    public static double resolveOffsetZBlocks(WorldHandle worldHandle, double flowSeconds) {

        double lateralSpeed = Math.abs(resolvePrevailingSpeed(worldHandle))
                * Math.tan(Math.toRadians(WeatherSetting.WEATHER_FLOW_MEANDER_ANGLE_DEGREES));
        double primaryOmega = EngineSetting.FULL_TURN_RADIANS_DOUBLE
                / WeatherSetting.WEATHER_FLOW_MEANDER_PERIOD_SECONDS;
        double secondaryOmega = EngineSetting.FULL_TURN_RADIANS_DOUBLE
                / WeatherSetting.WEATHER_FLOW_MEANDER_SECONDARY_PERIOD_SECONDS;
        double secondaryWeight = WeatherSetting.WEATHER_FLOW_MEANDER_SECONDARY_WEIGHT;

        return lateralSpeed * ((1.0 - secondaryWeight) / primaryOmega * Math.sin(primaryOmega * flowSeconds)
                + secondaryWeight / secondaryOmega
                        * Math.sin(secondaryOmega * flowSeconds + WeatherSetting.WEATHER_FLOW_MEANDER_SECONDARY_PHASE));
    }

    private static double resolvePrevailingSpeed(WorldHandle worldHandle) {
        return -WeatherScaleUtility.kphToBlocksPerSecond(worldHandle, WeatherSetting.WEATHER_FLOW_SPEED_KPH)
                * worldHandle.getRotationSpeed();
    }
}
