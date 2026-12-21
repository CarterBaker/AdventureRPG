package application.bootstrap.calendarpipeline.calendar;

import engine.root.EngineSetting;
import engine.root.StructPackage;
import engine.util.mathematics.curves.CurveUtility;
import engine.util.mathematics.extras.PeriodUtility;

public class SeasonKeyframeStruct extends StructPackage {

    /*
     * A calendar's named seasons resolved into sorted, wrapped keyframe
     * centers — each season's center date expressed as a [0, 1) fraction
     * of the year. order[i] gives the original season index backing
     * sorted slot i, so callers can build their own per-season value
     * arrays (day length, color, anything else) in the same sorted order.
     * resolveEasedT() is the single shared entry point for blending any
     * such per-season value array against a point in the year.
     */

    // Keyframes
    private final double[] centers;
    private final int[] order;
    private final int count;

    // Constructor \\

    public SeasonKeyframeStruct(double[] centers, int[] order, int count) {

        this.centers = centers;
        this.order = order;
        this.count = count;
    }

    // Easing \\

    public double resolveEasedT(double yearProgress, int[] indexOut) {

        double t = PeriodUtility.wrapFraction(yearProgress);

        if (count == 1) {
            indexOut[0] = 0;
            indexOut[1] = 0;
            return 0.0;
        }

        int nextIndex = EngineSetting.INDEX_NOT_FOUND;

        for (int i = 0; i < count; i++) {
            if (centers[i] > t) {
                nextIndex = i;
                break;
            }
        }

        int prevIndex;
        double prevCenter;
        double nextCenter;

        if (nextIndex == EngineSetting.INDEX_NOT_FOUND) {
            prevIndex = count - 1;
            nextIndex = 0;
            prevCenter = centers[prevIndex];
            nextCenter = centers[nextIndex] + 1.0;
        } else if (nextIndex == 0) {
            prevIndex = count - 1;
            prevCenter = centers[prevIndex] - 1.0;
            nextCenter = centers[nextIndex];
        } else {
            prevIndex = nextIndex - 1;
            prevCenter = centers[prevIndex];
            nextCenter = centers[nextIndex];
        }

        indexOut[0] = prevIndex;
        indexOut[1] = nextIndex;

        double span = nextCenter - prevCenter;
        double localT = (span <= 0.0) ? 0.0 : (t - prevCenter) / span;

        return CurveUtility.smoothstepClamped(localT);
    }

    // Accessible \\

    public int[] getOrder() {
        return order;
    }

    public int getCount() {
        return count;
    }
}
