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
     * and deepens by a step for every doubling of its flow.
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
        return Math.max(WorldSetting.RIVER_MIN_HALF_WIDTH_BLOCKS,
                Math.min(WorldSetting.RIVER_MAX_HALF_WIDTH_BLOCKS,
                        WorldSetting.RIVER_MIN_HALF_WIDTH_BLOCKS + WorldSetting.RIVER_HALF_WIDTH_PER_DOUBLING_BLOCKS
                                * Math.max(0f, strength - 1f) / WorldSetting.RIVER_STRENGTH_STEPS_PER_DOUBLING));
    }

    public static float resolveDepth(float strength) {
        return Math.min(WorldSetting.RIVER_MAX_DEPTH_BLOCKS,
                WorldSetting.RIVER_MIN_DEPTH_BLOCKS + WorldSetting.RIVER_DEPTH_PER_DOUBLING_BLOCKS
                        * Math.max(0f, strength - 1f) / WorldSetting.RIVER_STRENGTH_STEPS_PER_DOUBLING);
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
