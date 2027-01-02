package application.bootstrap.worldpipeline.util;

import application.bootstrap.worldpipeline.WorldSetting;
import application.bootstrap.worldpipeline.river.RiverPathStruct;
import application.bootstrap.worldpipeline.river.RiverQueryStruct;
import engine.root.EngineSetting;
import engine.root.EngineUtility;

public final class RiverPathUtility extends EngineUtility {

    /*
     * Stateless geometry of rivers. A span of the world is narrowed once to
     * the run of a reach's segments whose points stand within a margin of it,
     * and a chunk narrows that run again to the segments that can be nearest
     * to any of its columns, so every column measures itself against those
     * alone; a point is located against a run of segments: its distance from
     * the centreline and the channel interpolated at the nearest place on it.
     * Positions are offsets from the reach's origin. A river's channel widens
     * and deepens as a power of its flow, as real rivers do. Along a reach it
     * swells into wide spots and draws in to narrows, and its bed dips into
     * pools and rises to shallows, deeper where the channel is narrow and
     * shallower where it is wide; the swell fades out at both hearts, so
     * reaches meet at one width.
     */

    // Span \\

    public static int findFirstSegment(
            RiverPathStruct riverPathStruct,
            double fromX,
            double fromZ,
            double toX,
            double toZ,
            double margin) {

        int count = riverPathStruct.getPointCount();

        for (int i = 0; i < count; i++)
            if (isWithin(riverPathStruct, i, fromX, fromZ, toX, toZ, margin))
                return Math.max(0, Math.min(i - 1, count - EngineSetting.POINTS_PER_SEGMENT));

        return EngineSetting.INDEX_NOT_FOUND;
    }

    public static int findLastSegment(
            RiverPathStruct riverPathStruct,
            double fromX,
            double fromZ,
            double toX,
            double toZ,
            double margin) {

        int count = riverPathStruct.getPointCount();

        for (int i = count - 1; i >= 0; i--)
            if (isWithin(riverPathStruct, i, fromX, fromZ, toX, toZ, margin))
                return Math.max(0, Math.min(i, count - EngineSetting.POINTS_PER_SEGMENT));

        return EngineSetting.INDEX_NOT_FOUND;
    }

    private static boolean isWithin(
            RiverPathStruct riverPathStruct,
            int index,
            double fromX,
            double fromZ,
            double toX,
            double toZ,
            double margin) {

        float x = riverPathStruct.getPointX(index);
        float z = riverPathStruct.getPointZ(index);

        return x >= fromX - margin && x <= toX + margin && z >= fromZ - margin && z <= toZ + margin;
    }

    public static int findFirstSegmentWithin(
            RiverPathStruct riverPathStruct,
            double x,
            double z,
            int firstSegment,
            int lastSegment,
            double maxDistance) {

        for (int i = firstSegment; i <= lastSegment; i++)
            if (distanceToSegment(riverPathStruct, i, x, z) <= maxDistance)
                return i;

        return EngineSetting.INDEX_NOT_FOUND;
    }

    public static int findLastSegmentWithin(
            RiverPathStruct riverPathStruct,
            double x,
            double z,
            int firstSegment,
            int lastSegment,
            double maxDistance) {

        for (int i = lastSegment; i >= firstSegment; i--)
            if (distanceToSegment(riverPathStruct, i, x, z) <= maxDistance)
                return i;

        return EngineSetting.INDEX_NOT_FOUND;
    }

    private static double distanceToSegment(RiverPathStruct riverPathStruct, int segment, double x, double z) {
        return distanceToSegment(
                x, z, riverPathStruct.getPointX(segment), riverPathStruct.getPointZ(segment),
                riverPathStruct.getPointX(segment + 1), riverPathStruct.getPointZ(segment + 1));
    }

    public static double distanceToSegment(double x, double z, double ax, double az, double bx, double bz) {

        double segmentX = bx - ax;
        double segmentZ = bz - az;
        double lengthSq = segmentX * segmentX + segmentZ * segmentZ;
        double t = lengthSq > 0.0
                ? Math.max(0.0, Math.min(1.0, ((x - ax) * segmentX + (z - az) * segmentZ) / lengthSq))
                : 0.0;
        double deltaX = x - (ax + segmentX * t);
        double deltaZ = z - (az + segmentZ * t);

        return Math.sqrt(deltaX * deltaX + deltaZ * deltaZ);
    }

    // Channel \\

    public static float resolveHalfWidth(float strength) {
        return clampHalfWidth(WorldSetting.RIVER_SOURCE_HALF_WIDTH_BLOCKS
                * resolveGrowth(strength, WorldSetting.RIVER_WIDTH_FLOW_EXPONENT));
    }

    public static float resolveDepth(float strength) {
        return clampDepth(WorldSetting.RIVER_SOURCE_DEPTH_BLOCKS
                * resolveGrowth(strength, WorldSetting.RIVER_DEPTH_FLOW_EXPONENT));
    }

    private static float resolveGrowth(float strength, float flowExponent) {
        return (float) Math.pow(EngineSetting.HALVES_PER_WHOLE_DOUBLE,
                Math.max(0f, strength - 1f) / WorldSetting.RIVER_STRENGTH_STEPS_PER_DOUBLING * flowExponent);
    }

    public static float clampHalfWidth(float halfWidth) {
        return Math.clamp(halfWidth, WorldSetting.RIVER_MIN_HALF_WIDTH_BLOCKS,
                WorldSetting.RIVER_MAX_HALF_WIDTH_BLOCKS);
    }

    public static float clampDepth(float depth) {
        return Math.clamp(depth, WorldSetting.RIVER_MIN_DEPTH_BLOCKS, WorldSetting.RIVER_MAX_DEPTH_BLOCKS);
    }

    // Swell \\

    public static float resolveSwell(long seed, double along, double length, double halfWidth) {
        return (float) Math.pow(EngineSetting.HALVES_PER_WHOLE_DOUBLE, WorldSetting.RIVER_SWELL_DOUBLINGS
                * sampleAlong(seed, along, length, halfWidth, WorldSetting.RIVER_SWELL_WIDTHS));
    }

    public static float resolvePool(long seed, double along, double length, double halfWidth, float swell) {
        return (float) (Math.pow(swell, WorldSetting.RIVER_SWELL_DEPTH_EXPONENT)
                * Math.pow(EngineSetting.HALVES_PER_WHOLE_DOUBLE, WorldSetting.RIVER_POOL_DOUBLINGS
                * sampleAlong(seed ^ WorldSetting.RIVER_POOL_SALT, along, length, halfWidth,
                WorldSetting.RIVER_POOL_WIDTHS)));
    }

    private static double sampleAlong(
            long seed,
            double along,
            double length,
            double halfWidth,
            double wavelengthWidths) {

        double wavelength = halfWidth * EngineSetting.HALVES_PER_WHOLE * wavelengthWidths;

        return RiverMeanderUtility.sampleNoise(seed, along / wavelength)
                * RiverMeanderUtility.resolveTaper(along, length, halfWidth);
    }

    // Locate \\

    public static double locate(
            RiverPathStruct riverPathStruct,
            double x,
            double z,
            int firstSegment,
            int lastSegment,
            RiverQueryStruct outRiverQueryStruct) {

        double nearestSq = Double.MAX_VALUE;
        int nearestSegment = firstSegment;
        double nearestT = 0.0;
        double nearestLength = 0.0;

        for (int i = firstSegment; i <= lastSegment; i++) {

            double ax = riverPathStruct.getPointX(i);
            double az = riverPathStruct.getPointZ(i);
            double segmentX = riverPathStruct.getPointX(i + 1) - ax;
            double segmentZ = riverPathStruct.getPointZ(i + 1) - az;
            double lengthSq = segmentX * segmentX + segmentZ * segmentZ;
            double t = lengthSq > 0.0
                    ? Math.max(0.0, Math.min(1.0, ((x - ax) * segmentX + (z - az) * segmentZ) / lengthSq))
                    : 0.0;
            double deltaX = x - (ax + segmentX * t);
            double deltaZ = z - (az + segmentZ * t);
            double distanceSq = deltaX * deltaX + deltaZ * deltaZ;

            if (distanceSq >= nearestSq)
                continue;

            nearestSq = distanceSq;
            nearestSegment = i;
            nearestT = t;
            nearestLength = Math.sqrt(lengthSq);
        }

        int next = nearestSegment + 1;
        int nearer = nearestT < EngineSetting.HALF_DOUBLE ? nearestSegment : next;
        float fraction = (float) nearestT;

        double flowScale = nearestLength > 0.0 ? 1.0 / nearestLength : 0.0;

        outRiverQueryStruct.set(
                Math.sqrt(nearestSq),
                lerp(riverPathStruct.getPointDistance(nearestSegment), riverPathStruct.getPointDistance(next),
                fraction),
                (float) ((riverPathStruct.getPointX(next) - riverPathStruct.getPointX(nearestSegment)) * flowScale),
                (float) ((riverPathStruct.getPointZ(next) - riverPathStruct.getPointZ(nearestSegment)) * flowScale),
                riverPathStruct.getPointLevel(nearer),
                lerp(riverPathStruct.getPointHalfWidth(nearestSegment), riverPathStruct.getPointHalfWidth(next),
                fraction),
                lerp(riverPathStruct.getPointDepth(nearestSegment), riverPathStruct.getPointDepth(next), fraction),
                riverPathStruct.getPointZone(nearer),
                riverPathStruct.getPointBiome(nearer));

        return outRiverQueryStruct.getDistance();
    }

    private static float lerp(float from, float to, float t) {
        return from + (to - from) * t;
    }
}
