package application.bootstrap.brushpipeline.util;

import application.bootstrap.brushpipeline.brush.BrushHandle;
import engine.root.EngineSetting;
import engine.root.EngineUtility;
import engine.util.mathematics.curves.CurveUtility;

public class BrushUtility extends EngineUtility {

    /*
     * Stateless brush arithmetic every stroking tool, outline and thumbnail
     * shares: how far an offset from a tip's centre lies in the tip's own
     * metric, turned by its angle and squashed by its ratio, so one radius
     * out is the tip's edge whatever its shape; how much of a tip covers an
     * offset, all of it across the hard core easing smoothly to none at that
     * edge, for the tool to scale by its own strength; and the gap between
     * two stamps of a stroke for a tip of a given radius. Offsets are taken
     * with y pointing up the screen, so an angle turns every tip the same way
     * in every window.
     */

    // Shape \\

    public static float measure(BrushHandle brushHandle, float dx, float dy) {

        float cos = brushHandle.getAngleCos();
        float sin = brushHandle.getAngleSin();

        return brushHandle.getShape().measure(
                dx * cos + dy * sin,
                (dy * cos - dx * sin) * brushHandle.getInverseRatio());
    }

    // Coverage \\

    public static float resolveCoverage(BrushHandle brushHandle, float dx, float dy, float radius) {

        float distance = measure(brushHandle, dx, dy);

        if (radius <= 0f)
            return distance <= 0f ? 1f : 0f;

        float reach = distance / radius;

        if (reach > 1f)
            return 0f;

        float hardness = brushHandle.getValue(BrushField.HARDNESS);

        if (reach <= hardness)
            return 1f;

        float t = (1f - reach) / (1f - hardness);

        return CurveUtility.smoothstep(t);
    }

    public static float resolveRoundedCoverage(BrushHandle brushHandle, float dx, float dy, float radius) {

        float coverage = resolveCoverage(brushHandle, dx, dy, radius);

        return coverage > 0f && radius > 0f
                ? Math.min(coverage, CurveUtility.smoothstep(1f - measure(brushHandle, dx, dy) / radius))
                : coverage;
    }

    // Spacing \\

    public static float resolveSpacing(BrushHandle brushHandle, float radius) {
        return Math.max(1f, brushHandle.getValue(BrushField.SPACING)
                * (radius * EngineSetting.HALVES_PER_WHOLE_FLOAT + 1f));
    }
}
