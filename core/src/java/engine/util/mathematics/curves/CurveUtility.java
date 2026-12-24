package engine.util.mathematics.curves;

import engine.root.EngineSetting;
import engine.root.EngineUtility;
import it.unimi.dsi.fastutil.floats.FloatArrayList;

public class CurveUtility extends EngineUtility {

    /*
     * Stateless arithmetic every curve of keys shares: the key at or before
     * a moment by binary search, a cubic Bezier segment and its slope, the
     * share of the way along a segment at which its time reaches a moment,
     * and the slope through a key that keeps the curve from overshooting
     * either neighbour, a cubic Hermite segment between two values and their
     * tangents, the smoothstep and smootherstep easings of a share (and the
     * smootherstep's slope), and the
     * four weights of a uniform cubic B-spline. None of it allocates.
     */

    // Bezier
    private static final float BEZIER_HANDLE_DIVISOR = 3f;

    // Hermite
    private static final float HERMITE_CUBIC = 2f;
    private static final float HERMITE_SQUARE = 3f;
    private static final float HERMITE_TANGENT_SQUARE = 2f;

    // Easing
    private static final float SMOOTHSTEP_CUBIC = 3f;
    private static final float SMOOTHSTEP_SLOPE = 2f;
    private static final float SMOOTHERSTEP_QUINTIC = 6f;
    private static final float SMOOTHERSTEP_QUARTIC = 15f;
    private static final float SMOOTHERSTEP_CUBIC = 10f;
    private static final float SMOOTHERSTEP_SLOPE_SCALE = 30f;

    // B-Spline
    private static final float B_SPLINE_DIVISOR = 6f;
    private static final float B_SPLINE_INNER_CUBIC = 3f;
    private static final float B_SPLINE_INNER_SQUARE = 6f;
    private static final float B_SPLINE_INNER_CONSTANT = 4f;
    private static final int B_SPLINE_TAP_FIRST = 0;
    private static final int B_SPLINE_TAP_SECOND = 1;
    private static final int B_SPLINE_TAP_THIRD = 2;

    // Search \\

    public static int findAtOrBefore(FloatArrayList times, float time) {

        int low = 0;
        int high = times.size() - 1;
        int found = EngineSetting.INDEX_NOT_FOUND;

        while (low <= high) {

            int middle = (low + high) >>> 1;

            if (times.getFloat(middle) <= time) {
                found = middle;
                low = middle + 1;
            }
            else
                high = middle - 1;
        }

        return found;
    }

    // Bezier \\

    public static double bezier(double start, double startHandle, double endHandle, double end, double u) {

        double v = 1.0 - u;

        return v * v * v * start + 3.0 * v * v * u * startHandle + 3.0 * v * u * u * endHandle + u * u * u * end;
    }

    public static double bezierSlope(double start, double startHandle, double endHandle, double end, double u) {

        double v = 1.0 - u;

        return 3.0 * v * v * (startHandle - start) + 6.0 * v * u * (endHandle - startHandle)
                + 3.0 * u * u * (end - endHandle);
    }

    public static double solveBezier(
            float time,
            double startTime,
            double startHandle,
            double endHandle,
            double endTime) {

        double low = 0.0;
        double high = 1.0;
        double u = (time - startTime) / (endTime - startTime);

        for (int i = 0; i < EngineSetting.CURVE_SOLVE_STEPS; i++) {

            double miss = bezier(startTime, startHandle, endHandle, endTime, u) - time;

            if (Math.abs(miss) < EngineSetting.CURVE_SOLVE_EPSILON)
                return u;

            if (miss > 0.0)
                high = u;
            else
                low = u;

            double slope = bezierSlope(startTime, startHandle, endHandle, endTime, u);
            double next = slope != 0.0 ? u - miss / slope : low;

            u = next > low && next < high ? next : (low + high) / 2.0;
        }

        return u;
    }

    public static float toHandleOffset(float reach) {
        return reach / BEZIER_HANDLE_DIVISOR;
    }

    public static double toHandleOffset(double reach) {
        return reach / BEZIER_HANDLE_DIVISOR;
    }

    // Slopes \\

    public static double resolveSmoothSlope(double before, double after, double spanBefore, double spanAfter) {

        if (before == 0.0 || after == 0.0 || before > 0.0 != after > 0.0)
            return 0.0;

        double weightBefore = 2.0 * spanAfter + spanBefore;
        double weightAfter = spanAfter + 2.0 * spanBefore;

        return (weightBefore + weightAfter) / (weightBefore / before + weightAfter / after);
    }

    // Hermite \\

    public static float hermite(float start, float startTangent, float end, float endTangent, float span, float share) {

        float square = share * share;
        float cube = square * share;

        return (HERMITE_CUBIC * cube - HERMITE_SQUARE * square + 1f) * start
                + (cube - HERMITE_TANGENT_SQUARE * square + share) * span * startTangent
                + (HERMITE_SQUARE * square - HERMITE_CUBIC * cube) * end
                + (cube - square) * span * endTangent;
    }

    public static double hermiteStartWeight(double share) {

        double square = share * share;

        return HERMITE_CUBIC * square * share - HERMITE_SQUARE * square + 1.0;
    }

    public static double hermiteStartTangentWeight(double share) {

        double square = share * share;

        return square * share - HERMITE_TANGENT_SQUARE * square + share;
    }

    public static double hermiteEndWeight(double share) {

        double square = share * share;

        return HERMITE_SQUARE * square - HERMITE_CUBIC * square * share;
    }

    public static double hermiteEndTangentWeight(double share) {

        double square = share * share;

        return square * share - square;
    }

    // Easing \\

    public static float smoothstep(float share) {
        return share * share * (SMOOTHSTEP_CUBIC - SMOOTHSTEP_SLOPE * share);
    }

    public static float smoothstepClamped(float share) {
        return smoothstep(Math.clamp(share, 0f, 1f));
    }

    public static double smoothstepClamped(double share) {

        double clamped = Math.clamp(share, 0.0, 1.0);

        return clamped * clamped * (SMOOTHSTEP_CUBIC - SMOOTHSTEP_SLOPE * clamped);
    }

    public static float smoothstep(float edge0, float edge1, float value) {
        return smoothstep(Math.clamp((value - edge0) / (edge1 - edge0), 0f, 1f));
    }

    public static float smootherstep(float share) {
        return share * share * share * (share * (share * SMOOTHERSTEP_QUINTIC - SMOOTHERSTEP_QUARTIC)
                + SMOOTHERSTEP_CUBIC);
    }

    public static float smootherstepSlope(float share) {

        float rest = share - 1f;

        return SMOOTHERSTEP_SLOPE_SCALE * share * share * rest * rest;
    }

    // B-Spline \\

    public static float cubicBSplineWeight(int tap, float share) {

        float rest = 1f - share;

        return switch (tap) {
            case B_SPLINE_TAP_FIRST -> rest * rest * rest / B_SPLINE_DIVISOR;
            case B_SPLINE_TAP_SECOND -> (B_SPLINE_INNER_CUBIC * share * share * share
                    - B_SPLINE_INNER_SQUARE * share * share + B_SPLINE_INNER_CONSTANT) / B_SPLINE_DIVISOR;
            case B_SPLINE_TAP_THIRD -> (B_SPLINE_INNER_CUBIC * rest * rest * rest
                    - B_SPLINE_INNER_SQUARE * rest * rest + B_SPLINE_INNER_CONSTANT) / B_SPLINE_DIVISOR;
            default -> share * share * share / B_SPLINE_DIVISOR;
        };
    }
}
