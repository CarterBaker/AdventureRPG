package application.bootstrap.weatherpipeline.util;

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

    // How far the image has been carried along, in blocks, after so many game seconds
    public static double resolveOffsetXBlocks(WorldHandle worldHandle, double flowSeconds) {
        return resolvePrevailingSpeed(worldHandle) * flowSeconds;
    }

    // How far the image has been swung across, in blocks, after so many game seconds
    public static double resolveOffsetZBlocks(WorldHandle worldHandle, double flowSeconds) {

        double lateralSpeed = Math.abs(resolvePrevailingSpeed(worldHandle))
                * Math.tan(Math.toRadians(EngineSetting.WEATHER_FLOW_MEANDER_ANGLE_DEGREES));
        double primaryOmega = (Math.PI * 2.0) / EngineSetting.WEATHER_FLOW_MEANDER_PERIOD_SECONDS;
        double secondaryOmega = (Math.PI * 2.0) / EngineSetting.WEATHER_FLOW_MEANDER_SECONDARY_PERIOD_SECONDS;
        double secondaryWeight = EngineSetting.WEATHER_FLOW_MEANDER_SECONDARY_WEIGHT;

        return lateralSpeed * ((1.0 - secondaryWeight) / primaryOmega * Math.sin(primaryOmega * flowSeconds)
                + secondaryWeight / secondaryOmega
                        * Math.sin(secondaryOmega * flowSeconds + EngineSetting.WEATHER_FLOW_MEANDER_SECONDARY_PHASE));
    }

    private static double resolvePrevailingSpeed(WorldHandle worldHandle) {
        return -WeatherScaleUtility.kphToBlocksPerSecond(worldHandle, EngineSetting.WEATHER_FLOW_SPEED_KPH)
                * worldHandle.getRotationSpeed();
    }
}
