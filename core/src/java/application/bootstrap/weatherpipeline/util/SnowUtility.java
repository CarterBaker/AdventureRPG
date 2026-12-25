package application.bootstrap.weatherpipeline.util;

import application.bootstrap.weatherpipeline.WeatherSetting;
import application.bootstrap.weatherpipeline.snow.SnowHandle;
import application.bootstrap.worldpipeline.util.WorldWrapUtility;
import application.bootstrap.worldpipeline.world.WorldHandle;
import engine.root.EngineSetting;
import engine.root.EngineUtility;
import engine.util.mathematics.curves.CurveUtility;
import engine.util.mathematics.extras.Coordinate2Long;

public class SnowUtility extends EngineUtility {

    /*
     * One step of snow lying on open ground, the degree-day method snow
     * hydrology uses: what falls below freezing is added, what lies settles
     * under its own weight, and every degree above freezing melts its share.
     * The deeper it lies the more it settles, so ground that never thaws keeps
     * a lasting layer through any dry spell and never piles up forever. The
     * day's swing is taken at two points, so a day whose nights freeze still
     * melts at noon. Also names the block a trail's tile lies over.
     */

    // Fall \\

    public static float resolveSnowShare(SnowHandle snowHandle, float temperature) {
        return 1f - CurveUtility.smoothstep(
                snowHandle.getFreezingTemperature() - snowHandle.getFreezingRange(),
                snowHandle.getFreezingTemperature() + snowHandle.getFreezingRange(),
                temperature);
    }

    // Trail \\

    public static long resolveBlockCoordinate(WorldHandle worldHandle, long chunkCoordinate, int blockX, int blockZ) {

        long wrappedCoordinate = WorldWrapUtility.wrapAroundWorld(worldHandle, Coordinate2Long.add(
                chunkCoordinate,
                Math.floorDiv(blockX, EngineSetting.CHUNK_SIZE),
                Math.floorDiv(blockZ, EngineSetting.CHUNK_SIZE)));

        return Coordinate2Long.pack(
                Coordinate2Long.unpackX(wrappedCoordinate) * EngineSetting.CHUNK_SIZE
                + Math.floorMod(blockX, EngineSetting.CHUNK_SIZE),
                Coordinate2Long.unpackY(wrappedCoordinate) * EngineSetting.CHUNK_SIZE
                + Math.floorMod(blockZ, EngineSetting.CHUNK_SIZE));
    }

    // Step \\

    public static float advanceDepth(
            SnowHandle snowHandle,
            float depth,
            float intensity,
            float wetTemperature,
            float temperature,
            float temperatureVariance,
            float days) {

        float fall = intensity > 0f
                ? intensity * resolveSnowShare(snowHandle, wetTemperature) * snowHandle.getFallMetersPerDay() * days
                : 0f;
        float swing = temperatureVariance * WeatherSetting.SNOW_SWING_SHARE;
        float warmth = temperature - snowHandle.getFreezingTemperature();
        float degreeDays = (Math.max(0f, warmth + swing) + Math.max(0f, warmth - swing)) * EngineSetting.HALF * days;
        float settling = snowHandle.getSettleSharePerDay() * depth / snowHandle.getMaxDepth();
        float lying = (depth + fall) * (1f - settling * days)
                - degreeDays * snowHandle.getMeltMetersPerDegreeDay();

        return Math.clamp(lying, 0f, snowHandle.getMaxDepth());
    }
}
