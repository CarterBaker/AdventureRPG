package application.bootstrap.worldpipeline.util;

import application.bootstrap.worldpipeline.WorldSetting;
import engine.root.EngineSetting;
import engine.root.EngineUtility;
import it.unimi.dsi.fastutil.doubles.DoubleArrayList;

public class PathLineUtility extends EngineUtility {

    /*
     * The line work rivers and roads share: rounding a line by cutting its
     * corners, both its ends kept where they are, and laying points evenly
     * along it at a spacing, its last point kept. Each reads one line and
     * writes into another, which it clears first and the caller swaps in, so
     * no line is allocated.
     */

    // Smooth \\

    public static void smooth(DoubleArrayList lineX, DoubleArrayList lineZ, DoubleArrayList outX,
            DoubleArrayList outZ) {

        int count = lineX.size();

        outX.clear();
        outZ.clear();
        outX.add(lineX.getDouble(0));
        outZ.add(lineZ.getDouble(0));

        for (int i = 0; i < count - 1; i++) {

            double ax = lineX.getDouble(i);
            double az = lineZ.getDouble(i);
            double bx = lineX.getDouble(i + 1);
            double bz = lineZ.getDouble(i + 1);

            if (i > 0) {
                outX.add(ax * WorldSetting.PATH_CHAIKIN_NEAR_SHARE + bx * WorldSetting.PATH_CHAIKIN_FAR_SHARE);
                outZ.add(az * WorldSetting.PATH_CHAIKIN_NEAR_SHARE + bz * WorldSetting.PATH_CHAIKIN_FAR_SHARE);
            }

            if (i < count - EngineSetting.POINTS_PER_SEGMENT) {
                outX.add(ax * WorldSetting.PATH_CHAIKIN_FAR_SHARE + bx * WorldSetting.PATH_CHAIKIN_NEAR_SHARE);
                outZ.add(az * WorldSetting.PATH_CHAIKIN_FAR_SHARE + bz * WorldSetting.PATH_CHAIKIN_NEAR_SHARE);
            }
        }

        outX.add(lineX.getDouble(count - 1));
        outZ.add(lineZ.getDouble(count - 1));
    }

    // Resample \\

    public static void resample(
            DoubleArrayList lineX,
            DoubleArrayList lineZ,
            DoubleArrayList outX,
            DoubleArrayList outZ,
            double spacing) {

        double carried = 0.0;

        outX.clear();
        outZ.clear();
        outX.add(lineX.getDouble(0));
        outZ.add(lineZ.getDouble(0));

        for (int i = 0; i < lineX.size() - 1; i++) {

            double ax = lineX.getDouble(i);
            double az = lineZ.getDouble(i);
            double segmentX = lineX.getDouble(i + 1) - ax;
            double segmentZ = lineZ.getDouble(i + 1) - az;
            double length = Math.sqrt(segmentX * segmentX + segmentZ * segmentZ);
            double along = spacing - carried;

            while (along < length) {
                outX.add(ax + segmentX * along / length);
                outZ.add(az + segmentZ * along / length);
                along += spacing;
            }

            carried = length - (along - spacing);
        }

        int last = lineX.size() - 1;

        if (carried > spacing * EngineSetting.HALF_DOUBLE || outX.size() < EngineSetting.POINTS_PER_SEGMENT) {
            outX.add(lineX.getDouble(last));
            outZ.add(lineZ.getDouble(last));
        } else {
            outX.set(outX.size() - 1, lineX.getDouble(last));
            outZ.set(outZ.size() - 1, lineZ.getDouble(last));
        }
    }
}
