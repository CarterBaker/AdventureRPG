package editor.bootstrap.charactereditorpipeline.util;

import editor.bootstrap.charactereditorpipeline.CharacterEditorSetting;
import editor.bootstrap.charactereditorpipeline.charactermesh.CharacterStrandStruct;
import editor.runtime.characterview.util.CharacterPoseUtility;
import engine.root.EngineSetting;
import engine.root.EngineUtility;
import engine.util.mathematics.matrices.Matrix4;
import engine.util.mathematics.vectors.Vector3;
import it.unimi.dsi.fastutil.floats.FloatArrayList;

public class CharacterStrandUtility extends EngineUtility {

    /*
     * Stateless layout of a hair strand's card, shared by the export that
     * builds it and the overlay that shows it: at every point a row of
     * corners across the strand, one per card column, half the strand's width
     * out either side along a side vector carried down the strand from the
     * root's (the root tangent crossed with the surface normal, then kept
     * square to each tangent as it goes, a rotation-minimising frame), the
     * width narrowing from the root to the taper at the tip. Each row holds
     * three floats per column, followed by the v the row stands at, 1 at the
     * root to 0 at the tip. A strand is shown posed by the skinning of the
     * bone its card is weighed onto, a point at a time.
     */

    // Card \\

    public static void resolveCardRows(CharacterStrandStruct characterStrandStruct, FloatArrayList rows) {

        int count = characterStrandStruct.getPointCount();
        int columns = CharacterEditorSetting.CHARACTER_HAIR_CARD_U.length;
        float length = Math.max(characterStrandStruct.getLength(), CharacterEditorSetting.CHARACTER_HAIR_EPSILON);
        float reach = 0f;
        float nx = characterStrandStruct.getNormal().x;
        float ny = characterStrandStruct.getNormal().y;
        float nz = characterStrandStruct.getNormal().z;
        float tx = resolveTangent(characterStrandStruct, 0, EngineSetting.AXIS_X);
        float ty = resolveTangent(characterStrandStruct, 0, EngineSetting.AXIS_Y);
        float tz = resolveTangent(characterStrandStruct, 0, EngineSetting.AXIS_Z);
        float sx = ty * nz - tz * ny;
        float sy = tz * nx - tx * nz;
        float sz = tx * ny - ty * nx;

        rows.clear();
        rows.ensureCapacity(count * (columns * EngineSetting.AXIS_COUNT + 1));

        if (sx * sx + sy * sy + sz * sz < CharacterEditorSetting.CHARACTER_HAIR_EPSILON) {
            sx = 1f;
            sy = 0f;
            sz = 0f;
        }

        for (int i = 0; i < count; i++) {

            if (i > 0)
                reach += characterStrandStruct.getSegmentLength(i - 1);

            tx = resolveTangent(characterStrandStruct, i, EngineSetting.AXIS_X);
            ty = resolveTangent(characterStrandStruct, i, EngineSetting.AXIS_Y);
            tz = resolveTangent(characterStrandStruct, i, EngineSetting.AXIS_Z);

            float along = sx * tx + sy * ty + sz * tz;

            sx -= tx * along;
            sy -= ty * along;
            sz -= tz * along;

            float sideLength = (float) Math.sqrt(sx * sx + sy * sy + sz * sz);

            if (sideLength > CharacterEditorSetting.CHARACTER_HAIR_EPSILON) {
                sx /= sideLength;
                sy /= sideLength;
                sz /= sideLength;
            }

            float share = reach / length;
            float half = characterStrandStruct.getWidth() * EngineSetting.HALF * (
                    1f + (characterStrandStruct.getTaper() - 1f) * share);

            for (int u = 0; u < columns; u++) {

                float across =
                        (CharacterEditorSetting.CHARACTER_HAIR_CARD_U[u] * EngineSetting.SIGNED_UNIT_SPAN - 1f) * half;

                rows.add(characterStrandStruct.getX(i) + sx * across);
                rows.add(characterStrandStruct.getY(i) + sy * across);
                rows.add(characterStrandStruct.getZ(i) + sz * across);
            }

            rows.add(1f - share);
        }
    }

    // Pose \\

    public static void resolveShownPoint(Matrix4 skinning, float x, float y, float z, Vector3 out) {

        if (skinning == null) {
            out.set(x, y, z);
            return;
        }

        CharacterPoseUtility.transformPoint(skinning, x, y, z, out);
    }

    public static void resolveShownPoint(
            CharacterStrandStruct characterStrandStruct,
            int pointIndex,
            Matrix4 skinning,
            Vector3 out) {
        resolveShownPoint(
                skinning, characterStrandStruct.getX(pointIndex), characterStrandStruct.getY(pointIndex),
                characterStrandStruct.getZ(pointIndex), out);
    }

    public static int getRowFloats() {
        return CharacterEditorSetting.CHARACTER_HAIR_CARD_U.length * EngineSetting.AXIS_COUNT + 1;
    }

    private static float resolveTangent(CharacterStrandStruct characterStrandStruct, int pointIndex, int axis) {

        int from = Math.max(0, pointIndex - 1);
        int to = Math.min(characterStrandStruct.getPointCount() - 1, pointIndex + 1);
        float dx = characterStrandStruct.getX(to) - characterStrandStruct.getX(from);
        float dy = characterStrandStruct.getY(to) - characterStrandStruct.getY(from);
        float dz = characterStrandStruct.getZ(to) - characterStrandStruct.getZ(from);
        float length = (float) Math.sqrt(dx * dx + dy * dy + dz * dz);

        if (length < CharacterEditorSetting.CHARACTER_HAIR_EPSILON)
            return axis == 1 ? -1f : 0f;

        return (axis == 0 ? dx : axis == 1 ? dy : dz) / length;
    }
}
