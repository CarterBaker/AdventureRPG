package application.bootstrap.worldpipeline.util;

import application.bootstrap.worldpipeline.WorldSetting;
import application.bootstrap.worldpipeline.road.RoadPathStruct;
import application.bootstrap.worldpipeline.road.RoadQueryStruct;
import engine.root.EngineSetting;
import engine.root.EngineUtility;
import it.unimi.dsi.fastutil.doubles.DoubleArrayList;

public final class RoadPathUtility extends EngineUtility {

    /*
     * Pure geometry of road centrelines, shared by every road a layout lays:
     * streets, rings, walls, trails and the roads between settlements. A
     * curve between two points bows sideways along a few seeded sine waves
     * that vanish at both ends, so it starts and arrives where it was asked
     * yet wanders smoothly between, and a ring wobbles about its centre the
     * same way. Points fall a fixed spacing apart, so a road reads round from
     * any distance. locate() finds where a point stands against a planned
     * road, searching the run of it nearest the point first and then only the
     * runs that could come nearer, and sampleAlong() where the road is a distance along it. Every
     * result is a pure function of its inputs and seed.
     */

    // Curves \\

    public static void buildCurve(
            double startX,
            double startZ,
            double endX,
            double endZ,
            float bend,
            long seed,
            DoubleArrayList outX,
            DoubleArrayList outZ) {

        outX.clear();
        outZ.clear();

        double deltaX = endX - startX;
        double deltaZ = endZ - startZ;
        double length = Math.sqrt(deltaX * deltaX + deltaZ * deltaZ);

        if (length < EngineSetting.DIVISION_EPSILON) {
            outX.add(startX);
            outZ.add(startZ);
            return;
        }

        double normalX = -deltaZ / length;
        double normalZ = deltaX / length;
        double first = signedRoll(seed, WorldSetting.ROAD_CURVE_FIRST_ROLL);
        double second = signedRoll(seed, WorldSetting.ROAD_CURVE_SECOND_ROLL)
                * WorldSetting.ROAD_CURVE_HARMONIC_FALLOFF;
        double third = signedRoll(seed, WorldSetting.ROAD_CURVE_THIRD_ROLL) * WorldSetting.ROAD_CURVE_HARMONIC_FALLOFF
                * WorldSetting.ROAD_CURVE_HARMONIC_FALLOFF;
        double amplitude = length * bend * WorldSetting.ROAD_CURVE_BEND_SCALE;
        int count = Math.max(1, (int) Math.ceil(length * (1.0 + bend) / WorldSetting.ROAD_POINT_SPACING_BLOCKS));

        for (int i = 0; i <= count; i++) {

            double t = (double) i / count;
            double offset = amplitude * (first * Math.sin(Math.PI * t)
                    + second * Math.sin(WorldSetting.ROAD_CURVE_SECOND_HARMONIC * Math.PI * t)
                    + third * Math.sin(WorldSetting.ROAD_CURVE_THIRD_HARMONIC * Math.PI * t));

            outX.add(startX + deltaX * t + normalX * offset);
            outZ.add(startZ + deltaZ * t + normalZ * offset);
        }
    }

    public static void buildRing(
            double centerX,
            double centerZ,
            double radius,
            float wobble,
            long seed,
            DoubleArrayList outX,
            DoubleArrayList outZ) {

        outX.clear();
        outZ.clear();

        double first = signedRoll(seed, WorldSetting.ROAD_CURVE_FIRST_ROLL);
        double second = signedRoll(seed, WorldSetting.ROAD_CURVE_SECOND_ROLL)
                * WorldSetting.ROAD_CURVE_HARMONIC_FALLOFF;
        double firstPhase = (signedRoll(seed, WorldSetting.ROAD_RING_FIRST_PHASE_ROLL) + 1.0) * Math.PI;
        double secondPhase = (signedRoll(seed, WorldSetting.ROAD_RING_SECOND_PHASE_ROLL) + 1.0) * Math.PI;
        int count = Math.max(WorldSetting.ROAD_RING_MIN_POINTS,
                (int) Math.ceil(EngineSetting.FULL_TURN_RADIANS_DOUBLE
                * radius / WorldSetting.ROAD_POINT_SPACING_BLOCKS));

        for (int i = 0; i <= count; i++) {

            double angle = EngineSetting.FULL_TURN_RADIANS_DOUBLE * (i % count) / count;
            double ringRadius = radius
                    * (1.0 + wobble * (first * Math.sin(WorldSetting.ROAD_RING_FIRST_HARMONIC * angle + firstPhase)
                    + second * Math.sin(WorldSetting.ROAD_RING_SECOND_HARMONIC * angle + secondPhase)));

            outX.add(centerX + Math.cos(angle) * ringRadius);
            outZ.add(centerZ + Math.sin(angle) * ringRadius);
        }
    }

    private static double signedRoll(long seed, int index) {
        return BiomeFieldUtility.hash01(BiomeFieldUtility.hashCell(seed, index, WorldSetting.ROAD_CURVE_ROLL_ROW))
                * EngineSetting.SIGNED_UNIT_SPAN_DOUBLE - 1.0;
    }

    // Query \\

    public static boolean reaches(RoadPathStruct roadPathStruct, double x, double z, double margin) {

        if (x < roadPathStruct.getMinX() - margin || x > roadPathStruct.getMaxX() + margin
                || z < roadPathStruct.getMinZ() - margin || z > roadPathStruct.getMaxZ() + margin)
            return false;

        for (int run = 0; run < roadPathStruct.getRunCount(); run++)
            if (roadPathStruct.isRunWithin(run, x, z, margin))
                return true;

        return false;
    }

    public static double locate(RoadPathStruct roadPathStruct, double x, double z, RoadQueryStruct roadQueryStruct) {

        int count = roadPathStruct.getPointCount();

        if (count == 1) {

            double deltaX = x - roadPathStruct.getPointX(0);
            double deltaZ = z - roadPathStruct.getPointZ(0);
            double distance = Math.sqrt(deltaX * deltaX + deltaZ * deltaZ);

            roadQueryStruct.set(distance, roadPathStruct.getPointX(0), roadPathStruct.getPointZ(0), 0f,
                    roadPathStruct.getPointY(0), roadPathStruct.getPointSpan(0),
                    0.0, 0.0, 0, 0f);
            return distance;
        }

        int nearestRun = findNearestRun(roadPathStruct, x, z);

        roadQueryStruct.setNearest(Double.MAX_VALUE, 0, 0.0);
        searchRun(roadPathStruct, nearestRun, x, z, roadQueryStruct);

        for (int run = 0; run < roadPathStruct.getRunCount(); run++)
            if (run != nearestRun
                    && roadPathStruct.getRunDistanceSquared(run, x, z) < roadQueryStruct.getNearestSquared())
                searchRun(roadPathStruct, run, x, z, roadQueryStruct);

        writeSegment(roadPathStruct, roadQueryStruct.getNearestSegment(), roadQueryStruct.getNearestFraction(),
                Math.sqrt(roadQueryStruct.getNearestSquared()), roadQueryStruct);

        return roadQueryStruct.getDistance();
    }

    private static int findNearestRun(RoadPathStruct roadPathStruct, double x, double z) {

        int nearestRun = 0;
        double nearestSquared = Double.MAX_VALUE;

        for (int run = 0; run < roadPathStruct.getRunCount(); run++) {

            double distanceSquared = roadPathStruct.getRunDistanceSquared(run, x, z);

            if (distanceSquared >= nearestSquared)
                continue;

            nearestSquared = distanceSquared;
            nearestRun = run;
        }

        return nearestRun;
    }

    private static void searchRun(
            RoadPathStruct roadPathStruct,
            int run,
            double x,
            double z,
            RoadQueryStruct roadQueryStruct) {

        int first = run * WorldSetting.ROAD_RUN_SEGMENTS;
        int last = Math.min(roadPathStruct.getPointCount() - 1, first + WorldSetting.ROAD_RUN_SEGMENTS);
        double nearestSquared = roadQueryStruct.getNearestSquared();

        for (int i = first; i < last; i++) {

            double ax = roadPathStruct.getPointX(i);
            double az = roadPathStruct.getPointZ(i);
            double segmentX = roadPathStruct.getPointX(i + 1) - ax;
            double segmentZ = roadPathStruct.getPointZ(i + 1) - az;
            double lengthSquared = segmentX * segmentX + segmentZ * segmentZ;
            double t = lengthSquared > 0.0
                    ? Math.max(0.0, Math.min(1.0, ((x - ax) * segmentX + (z - az) * segmentZ) / lengthSquared))
                    : 0.0;
            double deltaX = x - (ax + segmentX * t);
            double deltaZ = z - (az + segmentZ * t);
            double distanceSquared = deltaX * deltaX + deltaZ * deltaZ;

            if (distanceSquared >= nearestSquared)
                continue;

            nearestSquared = distanceSquared;
            roadQueryStruct.setNearest(distanceSquared, i, t);
        }
    }

    public static void sampleAlong(RoadPathStruct roadPathStruct, float along, RoadQueryStruct roadQueryStruct) {

        int count = roadPathStruct.getPointCount();

        if (count == 1) {
            roadQueryStruct.set(0.0, roadPathStruct.getPointX(0), roadPathStruct.getPointZ(0), 0f,
                    roadPathStruct.getPointY(0), roadPathStruct.getPointSpan(0),
                    0.0, 0.0, 0, 0f);
            return;
        }

        int segment = 0;
        int lastSegment = count - EngineSetting.POINTS_PER_SEGMENT;

        while (segment < lastSegment) {

            int middle = (segment + lastSegment) / EngineSetting.HALVES_PER_WHOLE;

            if (roadPathStruct.getPointDistance(middle + 1) < along)
                segment = middle + 1;
            else
                lastSegment = middle;
        }

        float segmentLength = roadPathStruct.getPointDistance(segment + 1) - roadPathStruct.getPointDistance(segment);
        double t = segmentLength > 0f
                ? Math.max(0.0, Math.min(1.0, (along - roadPathStruct.getPointDistance(segment)) / segmentLength))
                : 0.0;

        writeSegment(roadPathStruct, segment, t, 0.0, roadQueryStruct);
    }

    private static void writeSegment(
            RoadPathStruct roadPathStruct,
            int segment,
            double t,
            double distance,
            RoadQueryStruct roadQueryStruct) {

        int next = segment + 1;
        double headingX = roadPathStruct.getPointX(next) - roadPathStruct.getPointX(segment);
        double headingZ = roadPathStruct.getPointZ(next) - roadPathStruct.getPointZ(segment);
        double headingLength = Math.max(EngineSetting.DIVISION_EPSILON,
                Math.sqrt(headingX * headingX + headingZ * headingZ));
        float fraction = (float) t;

        roadQueryStruct.set(
                distance,
                roadPathStruct.getPointX(segment) + headingX * t,
                roadPathStruct.getPointZ(segment) + headingZ * t,
                roadPathStruct.getPointDistance(segment)
                + (roadPathStruct.getPointDistance(next) - roadPathStruct.getPointDistance(segment))
                        * fraction,
                roadPathStruct.getPointY(segment) + (roadPathStruct.getPointY(next) - roadPathStruct.getPointY(segment))
                * fraction,
                fraction < EngineSetting.HALF ? roadPathStruct.getPointSpan(segment)
                : roadPathStruct.getPointSpan(next),
                headingX / headingLength,
                headingZ / headingLength,
                segment,
                fraction);
    }

    // Headings \\

    public static double turnHeadingX(double headingX, double headingZ, double angle) {
        return headingX * Math.cos(angle) - headingZ * Math.sin(angle);
    }

    public static double turnHeadingZ(double headingX, double headingZ, double angle) {
        return headingX * Math.sin(angle) + headingZ * Math.cos(angle);
    }
}
