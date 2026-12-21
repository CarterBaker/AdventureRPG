package engine.util.mathematics.extras;

import engine.root.EngineUtility;

public class PeriodUtility extends EngineUtility {

    /*
     * The math library's one wrap of a value into a repeating range: a coordinate into a wrapping world's span, a noise
     * axis into its period, a time or angle into its fraction of a whole turn. A period of zero or less leaves the
     * value as it is.
     */

    // Wrap \\

    public static double wrap(double value, double period) {

        if (period <= 0.0)
            return value;

        double wrapped = value % period;

        return wrapped < 0.0 ? wrapped + period : wrapped;
    }

    public static long wrap(long value, long period) {
        return period <= 0 ? value : Math.floorMod(value, period);
    }

    public static double wrapFraction(double value) {
        return wrap(value, 1.0);
    }

    public static float wrapFraction(float value) {

        float wrapped = value % 1f;

        return wrapped < 0f ? wrapped + 1f : wrapped;
    }
}
