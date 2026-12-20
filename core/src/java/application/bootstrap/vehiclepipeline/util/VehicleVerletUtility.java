package application.bootstrap.vehiclepipeline.util;

import engine.root.EngineSetting;
import engine.root.EngineUtility;

public class VehicleVerletUtility extends EngineUtility {

    /*
     * The one constraint every Verlet rope and cloth of a vehicle is held to: two points, three floats each in one
     * array, moved toward or apart along the line between them to a link's length, an end that is fixed left where it
     * is and the other taking the whole correction. The anchor cables and the cloth share it.
     */

    // Links \\

    public static void holdLink(
            float[] points,
            int first,
            int second,
            float link,
            boolean fixedFirst,
            boolean fixedSecond) {

        float dx = points[second] - points[first];
        float dy = points[second + 1] - points[first + 1];
        float dz = points[second + EngineSetting.AXIS_Z] - points[first + EngineSetting.AXIS_Z];
        float length = (float) Math.sqrt(dx * dx + dy * dy + dz * dz);

        if (length < EngineSetting.DIVISION_EPSILON || fixedFirst && fixedSecond)
            return;

        float error = (length - link) / length;
        float firstShare = fixedFirst ? 0f : fixedSecond ? 1f : EngineSetting.HALF;
        float secondShare = 1f - firstShare;

        points[first] += dx * error * firstShare;
        points[first + 1] += dy * error * firstShare;
        points[first + EngineSetting.AXIS_Z] += dz * error * firstShare;
        points[second] -= dx * error * secondShare;
        points[second + 1] -= dy * error * secondShare;
        points[second + EngineSetting.AXIS_Z] -= dz * error * secondShare;
    }
}
