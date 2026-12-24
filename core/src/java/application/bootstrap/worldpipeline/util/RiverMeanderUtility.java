package application.bootstrap.worldpipeline.util;

import application.bootstrap.worldpipeline.WorldSetting;
import application.bootstrap.worldpipeline.river.RiverMeanderStruct;
import engine.root.EngineSetting;
import engine.root.EngineUtility;
import engine.util.mathematics.curves.CurveUtility;
import it.unimi.dsi.fastutil.doubles.DoubleArrayList;

public class RiverMeanderUtility extends EngineUtility {

    /*
     * Winds a river line into meanders the way a river grows them, rather
     * than laying waves over it. The line is first nudged off its trace by a
     * gentle random wander. Then each pass moves every node out across its
     * bend, toward the outer bank, by how sharply it turns there and by how
     * the bends just upstream turned, so bends grow, sharpen and drift
     * downstream, each its own size; nodes are relaxed a little, split where
     * they spread and merged where they bunch, and where a loop swings round
     * until its neck nearly touches, the loop is cut off and left behind as
     * the river straightens through. A node moves only within the valley
     * floor its struct allows on either side of the traced line and only as
     * far as its ground is flat, and both ends never move, so the river
     * still leaves and reaches its hearts where it did.
     */

    // Wind \\

    public static void wind(
            RiverMeanderStruct line,
            RiverMeanderStruct swap,
            DoubleArrayList curvatures,
            DoubleArrayList rates,
            int passes,
            double halfWidth,
            double spacing,
            long seed) {

        if (line.size() < WorldSetting.RIVER_SMOOTH_MIN_POINTS || passes <= 0)
            return;

        wander(line, halfWidth, spacing, seed);

        for (int pass = 0; pass < passes; pass++) {

            if (!migrate(line, curvatures, rates, halfWidth, spacing))
                return;

            rebuild(line, swap, spacing);
            cutOff(swap, line, halfWidth);
        }
    }

    // Wander \\

    private static void wander(RiverMeanderStruct line, double halfWidth, double spacing, long seed) {

        int count = line.size();
        double length = (count - 1) * spacing;
        double wavelength = halfWidth * EngineSetting.HALVES_PER_WHOLE * WorldSetting.RIVER_MEANDER_WANDER_WIDTHS;
        double amplitude = halfWidth * WorldSetting.RIVER_MEANDER_WANDER_SHARE;

        for (int i = 1; i < count - 1; i++) {

            double along = i * spacing;
            double offset = amplitude * line.getFlatness(i) * resolveTaper(along, length, halfWidth)
                    * (sampleNoise(seed, along / wavelength)
                    + WorldSetting.RIVER_MEANDER_WANDER_OCTAVE_SHARE
                    * sampleNoise(seed ^ WorldSetting.RIVER_MEANDER_SALT,
                            along * WorldSetting.RIVER_MEANDER_WANDER_OCTAVE_RATIO / wavelength));

            line.move(i,
                    line.getX(i) - line.getBaseTangentZ(i) * offset,
                    line.getZ(i) + line.getBaseTangentX(i) * offset);
        }
    }

    private static double sampleNoise(long seed, double position) {

        int cell = (int) Math.floor(position);
        double fraction = position - cell;
        double eased = CurveUtility.smoothstep((float) fraction);
        double from = BiomeFieldUtility.hash01(BiomeFieldUtility.hashCell(seed, cell, 0));
        double to = BiomeFieldUtility.hash01(BiomeFieldUtility.hashCell(seed, cell + 1, 0));

        return (from + (to - from) * eased) * EngineSetting.HALVES_PER_WHOLE_DOUBLE - 1.0;
    }

    // Migrate \\

    private static boolean migrate(
            RiverMeanderStruct line,
            DoubleArrayList curvatures,
            DoubleArrayList rates,
            double halfWidth,
            double spacing) {

        int count = line.size();
        int window = Math.max(1, (int) Math.round(halfWidth * WorldSetting.RIVER_MEANDER_CURVATURE_WIDTHS / spacing));
        double decay = Math.exp(-spacing / (halfWidth * EngineSetting.HALVES_PER_WHOLE
                * WorldSetting.RIVER_MEANDER_MEMORY_WIDTHS));
        double length = 0.0;

        curvatures.clear();
        rates.clear();
        curvatures.add(0.0);

        for (int i = 1; i < count - 1; i++)
            curvatures.add(resolveCurvature(line, i));

        curvatures.add(0.0);

        for (int i = 1; i < count; i++)
            length += distance(line, i - 1, i);

        double upstream = 0.0;
        double along = 0.0;
        double largest = 0.0;

        rates.add(0.0);

        for (int i = 1; i < count - 1; i++) {

            double smoothed = 0.0;
            int from = Math.max(0, i - window);
            int to = Math.min(count - 1, i + window);

            for (int j = from; j <= to; j++)
                smoothed += curvatures.getDouble(j);

            smoothed /= to - from + 1;
            along += distance(line, i - 1, i);
            upstream = upstream * decay + smoothed * (1.0 - decay);

            double rate = (WorldSetting.RIVER_MEANDER_LOCAL_WEIGHT * smoothed
                    + WorldSetting.RIVER_MEANDER_UPSTREAM_WEIGHT * upstream)
                    * line.getFlatness(i) * resolveTaper(along, length, halfWidth);

            rates.add(rate);
            largest = Math.max(largest, Math.abs(rate));
        }

        rates.add(0.0);

        if (largest < EngineSetting.DIVISION_EPSILON)
            return false;

        double scale = WorldSetting.RIVER_MEANDER_STEP_SHARE * spacing / largest;

        for (int i = 1; i < count - 1; i++) {

            double offset = rates.getDouble(i) * scale;
            double tangentX = line.getX(i + 1) - line.getX(i - 1);
            double tangentZ = line.getZ(i + 1) - line.getZ(i - 1);
            double tangentLength = Math.max(Math.sqrt(tangentX * tangentX + tangentZ * tangentZ),
                    EngineSetting.DIVISION_EPSILON);

            curvatures.set(i, line.getX(i) - tangentZ / tangentLength * offset);
            rates.set(i, line.getZ(i) + tangentX / tangentLength * offset);
        }

        for (int i = 1; i < count - 1; i++)
            step(line, i, curvatures.getDouble(i), rates.getDouble(i));

        return true;
    }

    private static double resolveCurvature(RiverMeanderStruct line, int i) {

        double ax = line.getX(i) - line.getX(i - 1);
        double az = line.getZ(i) - line.getZ(i - 1);
        double bx = line.getX(i + 1) - line.getX(i);
        double bz = line.getZ(i + 1) - line.getZ(i);
        double span = (Math.sqrt(ax * ax + az * az) + Math.sqrt(bx * bx + bz * bz)) * EngineSetting.HALF_DOUBLE;

        return Math.atan2(ax * bz - az * bx, ax * bx + az * bz) / Math.max(span, EngineSetting.DIVISION_EPSILON);
    }

    private static void step(RiverMeanderStruct line, int i, double movedX, double movedZ) {

        double lateral = line.getBaseTangentX(i) * (movedZ - line.getBaseZ(i))
                - line.getBaseTangentZ(i) * (movedX - line.getBaseX(i));

        if (lateral > line.getRoomLeft(i) || -lateral > line.getRoomRight(i))
            return;

        line.move(i, movedX, movedZ);
    }

    // Rebuild \\

    private static void rebuild(RiverMeanderStruct line, RiverMeanderStruct out, double spacing) {

        int count = line.size();
        int kept = 0;

        out.clear();

        for (int i = 0; i < count; i++) {

            boolean end = i == 0 || i == count - 1;
            double x = end ? line.getX(i) : relax(line.getX(i - 1), line.getX(i), line.getX(i + 1));
            double z = end ? line.getZ(i) : relax(line.getZ(i - 1), line.getZ(i), line.getZ(i + 1));

            if (!end && kept > 0 && Math.hypot(x - out.getX(kept - 1), z - out.getZ(kept - 1))
                    < spacing * WorldSetting.RIVER_MEANDER_MERGE_SHARE)
                continue;

            out.addFrom(line, i, x, z);
            kept++;

            if (i < count - 1 && distance(line, i, i + 1) > spacing * WorldSetting.RIVER_MEANDER_SPLIT_SHARE) {
                out.addBetween(line, i);
                kept++;
            }
        }
    }

    private static double relax(double previous, double current, double next) {
        return current + WorldSetting.RIVER_MEANDER_RELAX_SHARE * ((previous + next) * EngineSetting.HALF_DOUBLE
                - current);
    }

    // Cut Off \\

    private static void cutOff(RiverMeanderStruct line, RiverMeanderStruct out, double halfWidth) {

        int count = line.size();
        double neck = halfWidth * EngineSetting.HALVES_PER_WHOLE * WorldSetting.RIVER_MEANDER_NECK_WIDTHS;

        out.clear();

        for (int i = 0; i < count; i++) {

            out.addFrom(line, i, line.getX(i), line.getZ(i));

            int last = Math.min(count - 1, i + WorldSetting.RIVER_MEANDER_NECK_MAX_NODES);

            for (int j = last; j >= i + WorldSetting.RIVER_MEANDER_NECK_MIN_NODES; j--) {

                if (distance(line, i, j) >= neck)
                    continue;

                i = j - 1;
                break;
            }
        }
    }

    // Utility \\

    private static double resolveTaper(double along, double length, double halfWidth) {

        double taper = halfWidth * EngineSetting.HALVES_PER_WHOLE * WorldSetting.RIVER_MEANDER_TAPER_WIDTHS;

        return Math.clamp(Math.min(along, length - along) / taper, 0.0, 1.0);
    }

    private static double distance(RiverMeanderStruct line, int a, int b) {
        return Math.hypot(line.getX(b) - line.getX(a), line.getZ(b) - line.getZ(a));
    }
}
