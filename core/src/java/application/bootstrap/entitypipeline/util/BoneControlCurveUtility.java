package application.bootstrap.entitypipeline.util;

import application.bootstrap.entitypipeline.EntitySetting;
import engine.root.EngineSetting;
import engine.root.EngineUtility;
import engine.util.mathematics.curves.CurveUtility;

public class BoneControlCurveUtility extends EngineUtility {

    /*
     * The curve a bone slider follows as a control moves: a smooth monotone
     * cubic (Fritsch and Carlson) through the start (0, 0), the drive's keys
     * and the end (1, 1), a key at either end taking that end's place, so
     * the curve passes through every key without overshooting between them.
     * The caller hands in a scratch array of at least
     * BONE_CONTROL_CURVE_SCRATCH_FLOATS floats, so evaluating allocates
     * nothing.
     */

    // Curve \\

    public static float evaluate(float[] keys, float place, float[] scratch) {

        int count = gatherPoints(keys, scratch);
        int x = EntitySetting.BONE_CONTROL_CURVE_PLACES;
        int y = EntitySetting.BONE_CONTROL_CURVE_SHARES;
        int m = EntitySetting.BONE_CONTROL_CURVE_TANGENTS;
        int d = EntitySetting.BONE_CONTROL_CURVE_SLOPES;
        float t = Math.max(0f, Math.min(1f, place));

        if (count == 1)
            return scratch[y];

        resolveTangents(scratch, count, x, y, m, d);

        int segments = count - 1;
        int segment = 0;

        while (segment + 1 < segments && t > scratch[x + segment + 1])
            segment++;

        float x0 = scratch[x + segment];
        float span = scratch[x + segment + 1] - x0;
        float s = span > 0f ? (t - x0) / span : 0f;

        return CurveUtility.hermite(
                scratch[y + segment],
                scratch[m + segment],
                scratch[y + segment + 1],
                scratch[m + segment + 1],
                span,
                s);
    }

    private static int gatherPoints(float[] keys, float[] scratch) {

        int count = 0;
        int keyCount = keys.length / EntitySetting.BONE_CONTROL_KEY_FLOATS;
        int lastKey = keys.length - EntitySetting.BONE_CONTROL_KEY_FLOATS;
        boolean startKeyed = keyCount > 0 && keys[EntitySetting.BONE_CONTROL_KEY_PLACE] <= 0f;
        boolean endKeyed = keyCount > 0 && keys[lastKey + EntitySetting.BONE_CONTROL_KEY_PLACE] >= 1f;

        if (!startKeyed)
            count = putPoint(scratch, count, 0f, 0f);

        for (int k = 0; k < keys.length; k += EntitySetting.BONE_CONTROL_KEY_FLOATS)
            count = putPoint(scratch, count, keys[k + EntitySetting.BONE_CONTROL_KEY_PLACE],
                    keys[k + EntitySetting.BONE_CONTROL_KEY_SHARE]);

        if (!endKeyed)
            count = putPoint(scratch, count, 1f, 1f);

        return count;
    }

    private static int putPoint(float[] scratch, int count, float place, float share) {

        scratch[EntitySetting.BONE_CONTROL_CURVE_PLACES + count] = place;
        scratch[EntitySetting.BONE_CONTROL_CURVE_SHARES + count] = share;

        return count + 1;
    }

    private static void resolveTangents(float[] scratch, int count, int x, int y, int m, int d) {

        int segments = count - 1;

        for (int i = 0; i < segments; i++) {

            float span = scratch[x + i + 1] - scratch[x + i];

            scratch[d + i] = span > 0f ? (scratch[y + i + 1] - scratch[y + i]) / span : 0f;
        }

        scratch[m] = scratch[d];
        scratch[m + segments] = scratch[d + segments - 1];

        for (int i = 1; i < segments; i++)
            scratch[m + i] = scratch[d + i - 1] * scratch[d + i] <= 0f ? 0f : (scratch[d + i - 1] + scratch[d + i])
                    * EngineSetting.HALF;

        for (int i = 0; i < segments; i++) {

            float slope = scratch[d + i];

            if (slope == 0f) {
                scratch[m + i] = 0f;
                scratch[m + i + 1] = 0f;
                continue;
            }

            float a = scratch[m + i] / slope;
            float b = scratch[m + i + 1] / slope;
            float length = a * a + b * b;

            if (length > EntitySetting.BONE_CONTROL_CURVE_TANGENT_LIMIT_SQUARED) {
                float tau = EntitySetting.BONE_CONTROL_CURVE_TANGENT_LIMIT / (float) Math.sqrt(length);

                scratch[m + i] = tau * a * slope;
                scratch[m + i + 1] = tau * b * slope;
            }
        }
    }
}
