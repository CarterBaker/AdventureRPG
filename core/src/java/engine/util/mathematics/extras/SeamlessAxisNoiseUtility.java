package engine.util.mathematics.extras;

import engine.root.EngineUtility;
import engine.util.mathematics.curves.CurveUtility;

public final class SeamlessAxisNoiseUtility extends EngineUtility {

    /*
     * Wraps a 3D noise field seamlessly along one linear axis by blending
     * toward the one-period-back sample only within a thin margin of the seam,
     * so everywhere else costs a single sample. The sampler is handed the seed
     * and the two fixed coordinates, so a static method reference serves it
     * without allocating. sample3D() inlines the blend for the terrain hot
     * path.
     */

    @FunctionalInterface
    public interface AxisSampler {
        float sample(long seed, double ex, double ey, double axisNoiseSpaceValue);
    }

    // Sample \\

    public static float sample(
            double rawAxis,
            double axisWavelength,
            double wrapPeriod,
            double marginWavelengths,
            long seed,
            double ex,
            double ey,
            AxisSampler axisSampler) {

        if (wrapPeriod <= 0.0)
            return axisSampler.sample(seed, ex, ey, rawAxis / axisWavelength);

        double axis = PeriodUtility.wrap(rawAxis, wrapPeriod);
        double margin = Math.min(axisWavelength * marginWavelengths, wrapPeriod * 0.5);
        double distanceFromSeam = wrapPeriod - axis;

        if (margin <= 0.0 || distanceFromSeam >= margin)
            return axisSampler.sample(seed, ex, ey, axis / axisWavelength);

        float direct = axisSampler.sample(seed, ex, ey, axis / axisWavelength);
        float wrapped = axisSampler.sample(seed, ex, ey, (axis - wrapPeriod) / axisWavelength);

        float t = (float) (1.0 - distanceFromSeam / margin);
        float eased = CurveUtility.smoothstep(t);

        return direct * (1f - eased) + wrapped * eased;
    }

    public static float sample3D(
            double rawAxis,
            double axisWavelength,
            double wrapPeriod,
            double marginWavelengths,
            long seed,
            double ex,
            double ey) {

        if (wrapPeriod <= 0.0)
            return NoiseUtility.noise3_ImproveXY(seed, ex, ey, rawAxis / axisWavelength);

        double axis = PeriodUtility.wrap(rawAxis, wrapPeriod);
        double margin = Math.min(axisWavelength * marginWavelengths, wrapPeriod * 0.5);
        double distanceFromSeam = wrapPeriod - axis;

        if (margin <= 0.0 || distanceFromSeam >= margin)
            return NoiseUtility.noise3_ImproveXY(seed, ex, ey, axis / axisWavelength);

        float direct = NoiseUtility.noise3_ImproveXY(seed, ex, ey, axis / axisWavelength);
        float wrapped = NoiseUtility.noise3_ImproveXY(seed, ex, ey, (axis - wrapPeriod) / axisWavelength);

        float t = (float) (1.0 - distanceFromSeam / margin);
        float eased = CurveUtility.smoothstep(t);

        return direct * (1f - eased) + wrapped * eased;
    }

}