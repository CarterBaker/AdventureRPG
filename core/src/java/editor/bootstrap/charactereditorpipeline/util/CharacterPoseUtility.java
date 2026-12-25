package editor.bootstrap.charactereditorpipeline.util;

import application.kernel.windowpipeline.window.WindowInstance;
import editor.bootstrap.charactereditorpipeline.CharacterEditorSetting;
import engine.root.EngineSetting;
import engine.root.EngineUtility;
import engine.util.mathematics.extras.TransformUtility;
import engine.util.mathematics.matrices.Matrix4;
import engine.util.mathematics.vectors.Vector2;
import engine.util.mathematics.vectors.Vector3;

public class CharacterPoseUtility extends EngineUtility {

    /*
     * Stateless geometry the character tools' viewport gestures share: a
     * point's place in a window and a window pixel's ray through the window's
     * camera, where a ray meets a plane, a matrix's rotation alone and its mirror across x, a rotation
     * built from and read back into the Euler degrees bones are stored in —
     * composed Z, then Y, then X as the rig composes them — and a turn about
     * a world axis carried into a bone's own rotation under its parent. An
     * angle read back is the one of its two equal Euler forms, each wrapped
     * by whole turns, nearest the angle it replaces, so a key never spins
     * the long way round to its neighbour.
     */

    // Window \\

    public static boolean project(WindowInstance windowInstance, float x, float y, float z, Vector2 out) {

        Matrix4 viewProjection = windowInstance.getActiveCamera().getViewProjection();
        float clipW = TransformUtility.resolveClipW(viewProjection, x, y, z);

        if (clipW <= 0f)
            return false;

        float clipX = viewProjection.getM00() * x + viewProjection.getM01() * y + viewProjection.getM02() * z
                + viewProjection.getM03();
        float clipY = viewProjection.getM10() * x + viewProjection.getM11() * y + viewProjection.getM12() * z
                + viewProjection.getM13();

        out.set(
                (clipX / clipW + 1f) * EngineSetting.HALF * windowInstance.getWidth(),
                (clipY / clipW + 1f) * EngineSetting.HALF * windowInstance.getHeight());

        return true;
    }

    public static void resolveRay(
            WindowInstance windowInstance,
            float pixelX,
            float pixelY,
            Vector3 origin,
            Vector3 direction) {
        windowInstance.getActiveCamera().getPickRay(
                pixelX / windowInstance.getWidth() * EngineSetting.CLIP_SPACE_SPAN - 1f,
                pixelY / windowInstance.getHeight() * EngineSetting.CLIP_SPACE_SPAN - 1f,
                origin,
                direction);
    }

    // Rays \\

    public static void resolvePlaneHit(
            Vector3 origin,
            Vector3 direction,
            Vector3 point,
            Vector3 normal,
            Vector3 out) {

        float facing = direction.x * normal.x + direction.y * normal.y + direction.z * normal.z;

        if (Math.abs(facing) < CharacterEditorSetting.CHARACTER_VIEW_RAY_EPSILON) {
            out.set(point);
            return;
        }

        float t = ((point.x - origin.x) * normal.x
                + (point.y - origin.y) * normal.y
                + (point.z - origin.z) * normal.z) / facing;

        out.set(origin.x + direction.x * t, origin.y + direction.y * t, origin.z + direction.z * t);
    }

    // Matrices \\

    public static void extractRotation(Matrix4 matrix, Matrix4 out) {

        float scaleX = length(matrix.getM00(), matrix.getM10(), matrix.getM20());
        float scaleY = length(matrix.getM01(), matrix.getM11(), matrix.getM21());
        float scaleZ = length(matrix.getM02(), matrix.getM12(), matrix.getM22());

        out.set(
                matrix.getM00() / scaleX, matrix.getM01() / scaleY, matrix.getM02() / scaleZ, 0f,
                matrix.getM10() / scaleX, matrix.getM11() / scaleY, matrix.getM12() / scaleZ, 0f,
                matrix.getM20() / scaleX, matrix.getM21() / scaleY, matrix.getM22() / scaleZ, 0f,
                0f, 0f, 0f, 1f);
    }

    private static float length(float x, float y, float z) {

        float length = (float) Math.sqrt(x * x + y * y + z * z);

        return length > CharacterEditorSetting.CHARACTER_VIEW_RAY_EPSILON ? length : 1f;
    }

    public static void reflectX(Matrix4 source, Matrix4 out) {

        float[] sourceValues = source.val;
        float[] outValues = out.val;

        for (int column = 0; column < EngineSetting.MATRIX4_COLUMN_COUNT; column++)
            for (int row = 0; row < EngineSetting.MATRIX4_COLUMN_COUNT; row++) {

                int slot = column * EngineSetting.MATRIX4_COLUMN_STRIDE + row;

                outValues[slot] = (column == 0) != (row == 0) ? -sourceValues[slot] : sourceValues[slot];
            }
    }

    // Rotation \\

    public static void resolveBindMove(
            Matrix4 sourceWorld,
            Matrix4 targetWorld,
            boolean mirrored,
            Matrix4 out,
            Matrix4 scratch) {

        out.set(targetWorld);

        if (mirrored)
            for (int row = 0; row < EngineSetting.AXIS_COUNT; row++)
                out.val[row] = -out.val[row];

        out.multiply(scratch.set(sourceWorld).inverse());
    }

    public static void toRotation(Vector3 degrees, Matrix4 out) {

        double x = Math.toRadians(degrees.x);
        double y = Math.toRadians(degrees.y);
        double z = Math.toRadians(degrees.z);
        float cx = (float) Math.cos(x);
        float sx = (float) Math.sin(x);
        float cy = (float) Math.cos(y);
        float sy = (float) Math.sin(y);
        float cz = (float) Math.cos(z);
        float sz = (float) Math.sin(z);

        out.set(
                cz * cy, cz * sy * sx - sz * cx, cz * sy * cx + sz * sx, 0f,
                sz * cy, sz * sy * sx + cz * cx, sz * sy * cx - cz * sx, 0f,
                -sy, cy * sx, cy * cx, 0f,
                0f, 0f, 0f, 1f);
    }

    public static void toAxisRotation(Vector3 axis, float radians, Matrix4 out) {

        float cos = (float) Math.cos(radians);
        float sin = (float) Math.sin(radians);
        float t = 1f - cos;
        float x = axis.x;
        float y = axis.y;
        float z = axis.z;

        out.set(
                t * x * x + cos, t * x * y - sin * z, t * x * z + sin * y, 0f,
                t * x * y + sin * z, t * y * y + cos, t * y * z - sin * x, 0f,
                t * x * z - sin * y, t * y * z + sin * x, t * z * z + cos, 0f,
                0f, 0f, 0f, 1f);
    }

    public static void applyWorldTurn(
            Matrix4 parentRotation,
            Matrix4 turn,
            Matrix4 local,
            Matrix4 out,
            Matrix4 scratch) {

        scratch.set(parentRotation).inverse();
        out.set(scratch).multiply(turn).multiply(parentRotation).multiply(local);
    }

    public static void composeBindTurn(Vector3 bindDegrees, Vector3 keyDegrees, Matrix4 out, Matrix4 scratch) {

        toRotation(bindDegrees, out);
        toRotation(keyDegrees, scratch);
        out.multiply(scratch);
    }

    public static void toKeyEuler(
            Matrix4 local,
            Vector3 bindDegrees,
            Vector3 reference,
            Vector3 out,
            Matrix4 scratchA,
            Matrix4 scratchB) {

        toRotation(bindDegrees, scratchA);
        scratchB.set(scratchA).inverse().multiply(local);
        toEuler(scratchB, reference, out);
    }

    public static void toEuler(Matrix4 rotation, Vector3 reference, Vector3 out) {

        float sinY = Math.clamp(-rotation.getM20(), -1f, 1f);
        float y = (float) Math.asin(sinY);
        float x;
        float z;

        if (Math.abs(sinY) < CharacterEditorSetting.CHARACTER_VIEW_GIMBAL_LIMIT) {
            x = (float) Math.atan2(rotation.getM21(), rotation.getM22());
            z = (float) Math.atan2(rotation.getM10(), rotation.getM00());
        } else {
            x = 0f;
            z = (float) Math.atan2(-rotation.getM01(), rotation.getM11());
        }

        float ax = (float) Math.toDegrees(x);
        float ay = (float) Math.toDegrees(y);
        float az = (float) Math.toDegrees(z);
        float half = CharacterEditorSetting.CHARACTER_VIEW_HALF_TURN_DEGREES;
        float bx = unwrap(ax + half, reference.x);
        float by = unwrap(half - ay, reference.y);
        float bz = unwrap(az + half, reference.z);

        ax = unwrap(ax, reference.x);
        ay = unwrap(ay, reference.y);
        az = unwrap(az, reference.z);

        float first = Math.abs(ax - reference.x) + Math.abs(ay - reference.y) + Math.abs(az - reference.z);
        float second = Math.abs(bx - reference.x) + Math.abs(by - reference.y) + Math.abs(bz - reference.z);

        if (first <= second)
            out.set(ax, ay, az);
        else
            out.set(bx, by, bz);
    }

    public static float unwrap(float degrees, float reference) {

        float turn = CharacterEditorSetting.CHARACTER_VIEW_HALF_TURN_DEGREES * EngineSetting.HALVES_PER_WHOLE_FLOAT;

        return degrees + Math.round((reference - degrees) / turn) * turn;
    }
}
