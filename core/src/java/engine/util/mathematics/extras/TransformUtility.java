package engine.util.mathematics.extras;

import engine.root.EngineSetting;
import engine.root.EngineUtility;
import engine.util.mathematics.matrices.Matrix4;
import engine.util.mathematics.quaternions.Quaternion;
import engine.util.mathematics.vectors.Vector3;

public class TransformUtility extends EngineUtility {

    /*
     * Stateless transform composition shared by every bone pose: the rig's bind-pose bake, the animation state's
     * per-frame pose, followers, springs and the editors' views, so all of them agree. composeLocal builds a
     * translation, rotation and scale into caller-owned matrices so the per-bone path never allocates, from Euler
     * degrees in Z, Y, X order or from a unit quaternion; toQuaternion turns the authored degrees into the same
     * order, slerp blends two turns, and setPivotTurn turns a bone about its joint onto a new direction, as a
     * spring chain bends its bones after the joints it simulates. transformPoint carries a point through an affine
     * matrix into a packed float array or a vector, transformDirection turns a direction without moving it, and
     * getTranslation reads a matrix's origin.
     */

    // Limit
    private static final float PERPENDICULAR_AXIS_LIMIT = 0.9f;

    // Compose \\

    public static void composeLocal(
            Vector3 position,
            Vector3 rotationDegrees,
            Vector3 scale,
            Matrix4 out,
            Matrix4 scratchA,
            Matrix4 scratchB) {

        setTranslation(out, position);

        setRotationZ(scratchA, (float) Math.toRadians(rotationDegrees.z));
        setRotationY(scratchB, (float) Math.toRadians(rotationDegrees.y));
        scratchA.multiply(scratchB);
        setRotationX(scratchB, (float) Math.toRadians(rotationDegrees.x));
        scratchA.multiply(scratchB);

        out.multiply(scratchA);

        setScale(scratchA, scale);
        out.multiply(scratchA);
    }

    public static void composeLocal(
            Vector3 position,
            Quaternion rotation,
            Vector3 scale,
            Matrix4 out,
            Matrix4 scratch) {

        setTranslation(out, position);
        out.multiply(rotation.toMatrix(scratch));
        setScale(scratch, scale);
        out.multiply(scratch);
    }

    // Quaternion \\

    public static Quaternion toQuaternion(Vector3 degrees, Quaternion out) {

        double halfX = Math.toRadians(degrees.x) * EngineSetting.HALF;
        double halfY = Math.toRadians(degrees.y) * EngineSetting.HALF;
        double halfZ = Math.toRadians(degrees.z) * EngineSetting.HALF;

        return out.set((float) Math.cos(halfZ), 0f, 0f, (float) Math.sin(halfZ))
                .multiply((float) Math.cos(halfY), 0f, (float) Math.sin(halfY), 0f)
                .multiply((float) Math.cos(halfX), (float) Math.sin(halfX), 0f, 0f);
    }

    public static Quaternion toQuaternion(Matrix4 matrix, Quaternion out) {

        float scaleX = resolveAxisLength(matrix.getM00(), matrix.getM10(), matrix.getM20());
        float scaleY = resolveAxisLength(matrix.getM01(), matrix.getM11(), matrix.getM21());
        float scaleZ = resolveAxisLength(matrix.getM02(), matrix.getM12(), matrix.getM22());
        float m00 = matrix.getM00() / scaleX;
        float m11 = matrix.getM11() / scaleY;
        float m22 = matrix.getM22() / scaleZ;
        float w = (float) Math.sqrt(Math.max(0f, 1f + m00 + m11 + m22)) * EngineSetting.HALF;
        float x = (float) Math.sqrt(Math.max(0f, 1f + m00 - m11 - m22)) * EngineSetting.HALF;
        float y = (float) Math.sqrt(Math.max(0f, 1f - m00 + m11 - m22)) * EngineSetting.HALF;
        float z = (float) Math.sqrt(Math.max(0f, 1f - m00 - m11 + m22)) * EngineSetting.HALF;
        float turnX = matrix.getM21() / scaleY - matrix.getM12() / scaleZ;
        float turnY = matrix.getM02() / scaleZ - matrix.getM20() / scaleX;
        float turnZ = matrix.getM10() / scaleX - matrix.getM01() / scaleY;
        float sumXY = matrix.getM10() / scaleX + matrix.getM01() / scaleY;
        float sumXZ = matrix.getM02() / scaleZ + matrix.getM20() / scaleX;
        float sumYZ = matrix.getM21() / scaleY + matrix.getM12() / scaleZ;

        if (w >= Math.max(x, Math.max(y, z)))
            out.set(w, Math.copySign(x, turnX), Math.copySign(y, turnY), Math.copySign(z, turnZ));
        else if (x >= Math.max(y, z))
            out.set(Math.copySign(w, turnX), x, Math.copySign(y, sumXY), Math.copySign(z, sumXZ));
        else if (y >= z)
            out.set(Math.copySign(w, turnY), Math.copySign(x, sumXY), y, Math.copySign(z, sumYZ));
        else
            out.set(Math.copySign(w, turnZ), Math.copySign(x, sumXZ), Math.copySign(y, sumYZ), z);

        return out.normalize();
    }

    private static float resolveAxisLength(float x, float y, float z) {
        return Math.max(EngineSetting.DIVISION_EPSILON, (float) Math.sqrt(x * x + y * y + z * z));
    }

    public static void slerp(Quaternion target, Quaternion to, float share) {

        float[] a = target.val;
        float[] b = to.val;
        float dot = a[0] * b[0] + a[1] * b[1] + a[2] * b[2] + a[3] * b[3];
        float sign = dot < 0f ? -1f : 1f;
        float cos = dot * sign;
        float keep = 1f - share;
        float take = share * sign;

        if (cos < EngineSetting.RIG_SLERP_LINEAR_COSINE) {

            float angle = (float) Math.acos(cos);
            float sin = (float) Math.sin(angle);

            keep = (float) Math.sin(keep * angle) / sin;
            take = (float) Math.sin(share * angle) / sin * sign;
        }

        target.set(
                a[0] * keep + b[0] * take,
                a[1] * keep + b[1] * take,
                a[2] * keep + b[2] * take,
                a[3] * keep + b[3] * take);
        target.normalize();
    }

    // Pivot \\

    public static void setPivotTurn(Matrix4 out, Vector3 pivot, Vector3 from, Vector3 to) {

        float fromLength = from.length();
        float toLength = to.length();

        if (fromLength <= EngineSetting.RIG_SPRING_DIRECTION_EPSILON
                || toLength <= EngineSetting.RIG_SPRING_DIRECTION_EPSILON) {
            out.set(1f);
            return;
        }

        float ax = from.x / fromLength;
        float ay = from.y / fromLength;
        float az = from.z / fromLength;
        float bx = to.x / toLength;
        float by = to.y / toLength;
        float bz = to.z / toLength;
        float cos = ax * bx + ay * by + az * bz;

        if (cos <= EngineSetting.RIG_SPRING_DIRECTION_EPSILON - 1f) {
            setHalfTurn(out, pivot, ax, ay, az);
            return;
        }

        float vx = ay * bz - az * by;
        float vy = az * bx - ax * bz;
        float vz = ax * by - ay * bx;
        float k = 1f / (1f + cos);

        setPivoted(
                out, pivot,
                cos + k * vx * vx, k * vx * vy - vz, k * vx * vz + vy,
                k * vy * vx + vz, cos + k * vy * vy, k * vy * vz - vx,
                k * vz * vx - vy, k * vz * vy + vx, cos + k * vz * vz);
    }

    private static void setHalfTurn(Matrix4 out, Vector3 pivot, float ax, float ay, float az) {

        float ux = Math.abs(ax) < PERPENDICULAR_AXIS_LIMIT ? 0f : -az;
        float uy = Math.abs(ax) < PERPENDICULAR_AXIS_LIMIT ? -az : 0f;
        float uz = Math.abs(ax) < PERPENDICULAR_AXIS_LIMIT ? ay : ax;
        float length = (float) Math.sqrt(ux * ux + uy * uy + uz * uz);

        ux /= length;
        uy /= length;
        uz /= length;

        setPivoted(
                out, pivot,
                2f * ux * ux - 1f, 2f * ux * uy, 2f * ux * uz,
                2f * uy * ux, 2f * uy * uy - 1f, 2f * uy * uz,
                2f * uz * ux, 2f * uz * uy, 2f * uz * uz - 1f);
    }

    private static void setPivoted(
            Matrix4 out,
            Vector3 pivot,
            float r00, float r01, float r02,
            float r10, float r11, float r12,
            float r20, float r21, float r22) {
        out.set(
                r00, r01, r02, pivot.x - (r00 * pivot.x + r01 * pivot.y + r02 * pivot.z),
                r10, r11, r12, pivot.y - (r10 * pivot.x + r11 * pivot.y + r12 * pivot.z),
                r20, r21, r22, pivot.z - (r20 * pivot.x + r21 * pivot.y + r22 * pivot.z),
                0, 0, 0, 1);
    }

    // Translation \\

    private static void setTranslation(Matrix4 out, Vector3 position) {
        out.set(
                1, 0, 0, position.x,
                0, 1, 0, position.y,
                0, 0, 1, position.z,
                0, 0, 0, 1);
    }

    public static Vector3 getTranslation(Matrix4 matrix, Vector3 out) {
        return out.set(matrix.getM03(), matrix.getM13(), matrix.getM23());
    }

    // Points \\

    public static void transformPoint(Matrix4 matrix, float x, float y, float z, float[] out, int offset) {

        out[offset + EngineSetting.AXIS_X] = matrix.getM00() * x + matrix.getM01() * y + matrix.getM02() * z
                + matrix.getM03();
        out[offset + EngineSetting.AXIS_Y] = matrix.getM10() * x + matrix.getM11() * y + matrix.getM12() * z
                + matrix.getM13();
        out[offset + EngineSetting.AXIS_Z] = matrix.getM20() * x + matrix.getM21() * y + matrix.getM22() * z
                + matrix.getM23();
    }

    public static Vector3 transformDirection(Matrix4 matrix, float x, float y, float z, Vector3 out) {
        return out.set(
                matrix.getM00() * x + matrix.getM01() * y + matrix.getM02() * z,
                matrix.getM10() * x + matrix.getM11() * y + matrix.getM12() * z,
                matrix.getM20() * x + matrix.getM21() * y + matrix.getM22() * z);
    }

    public static Vector3 transformPoint(Matrix4 matrix, float x, float y, float z, Vector3 out) {
        return out.set(
                matrix.getM00() * x + matrix.getM01() * y + matrix.getM02() * z + matrix.getM03(),
                matrix.getM10() * x + matrix.getM11() * y + matrix.getM12() * z + matrix.getM13(),
                matrix.getM20() * x + matrix.getM21() * y + matrix.getM22() * z + matrix.getM23());
    }

    public static float resolveClipDirectionW(Matrix4 matrix, float x, float y, float z) {
        return matrix.getM30() * x + matrix.getM31() * y + matrix.getM32() * z;
    }

    public static float resolveClipW(Matrix4 matrix, float x, float y, float z) {
        return matrix.getM30() * x + matrix.getM31() * y + matrix.getM32() * z + matrix.getM33();
    }

    public static Vector3 transformProjected(Matrix4 matrix, float x, float y, float z, Vector3 out) {

        float clipW = resolveClipW(matrix, x, y, z);

        return transformPoint(matrix, x, y, z, out).multiply(1f / clipW);
    }

    // Scale \\

    public static void setScale(Matrix4 out, Vector3 scale) {
        out.set(
                scale.x, 0, 0, 0,
                0, scale.y, 0, 0,
                0, 0, scale.z, 0,
                0, 0, 0, 1);
    }

    // Rotation \\

    private static void setRotationX(Matrix4 out, float radians) {

        float cos = (float) Math.cos(radians);
        float sin = (float) Math.sin(radians);

        out.set(
                1, 0, 0, 0,
                0, cos, -sin, 0,
                0, sin, cos, 0,
                0, 0, 0, 1);
    }

    private static void setRotationY(Matrix4 out, float radians) {

        float cos = (float) Math.cos(radians);
        float sin = (float) Math.sin(radians);

        out.set(
                cos, 0, sin, 0,
                0, 1, 0, 0,
                -sin, 0, cos, 0,
                0, 0, 0, 1);
    }

    private static void setRotationZ(Matrix4 out, float radians) {

        float cos = (float) Math.cos(radians);
        float sin = (float) Math.sin(radians);

        out.set(
                cos, -sin, 0, 0,
                sin, cos, 0, 0,
                0, 0, 1, 0,
                0, 0, 0, 1);
    }
}