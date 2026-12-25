package application.bootstrap.geometrypipeline.util;

import application.bootstrap.geometrypipeline.GeometrySetting;
import engine.root.EngineSetting;
import engine.root.EngineUtility;

public class PackedNormalUtility extends EngineUtility {

    /*
     * Packs a normal into the one 10-bit-per-axis word the rigged vertex buffer and mesh files hold, reads its axes
     * back, and turns an authored normal with the surface it was authored on. A packed word of 0 is no normal at all,
     * since a normal always has length.
     */

    // Pack \\

    public static int pack(float x, float y, float z) {

        float length = (float) Math.sqrt(x * x + y * y + z * z);

        if (length <= 0f)
            return 0;

        return packAxis(x / length)
                | packAxis(y / length) << GeometrySetting.RIGGED_MESH_NORMAL_BITS
                | packAxis(z / length) << (GeometrySetting.RIGGED_MESH_NORMAL_BITS * EngineSetting.AXIS_Z);
    }

    private static int packAxis(float value) {
        return Math.round(value * GeometrySetting.RIGGED_MESH_NORMAL_SCALE) & GeometrySetting.RIGGED_MESH_NORMAL_MASK;
    }

    // Read \\

    public static float getAxis(int packed, int axis) {

        int above = Integer.SIZE - GeometrySetting.RIGGED_MESH_NORMAL_BITS * (axis + 1);

        return (float) (packed << above >> Integer.SIZE - GeometrySetting.RIGGED_MESH_NORMAL_BITS)
                / GeometrySetting.RIGGED_MESH_NORMAL_SCALE;
    }

    // Turn \\

    public static int mirror(int packed) {
        return pack(
                -getAxis(packed, EngineSetting.AXIS_X),
                getAxis(packed, EngineSetting.AXIS_Y),
                getAxis(packed, EngineSetting.AXIS_Z));
    }

    public static int turn(int packed, int fromSurface, int toSurface) {

        if (packed == 0 || fromSurface == 0 || toSurface == 0 || fromSurface == toSurface)
            return packed;

        float x = getAxis(packed, EngineSetting.AXIS_X);
        float y = getAxis(packed, EngineSetting.AXIS_Y);
        float z = getAxis(packed, EngineSetting.AXIS_Z);
        float ax = getAxis(fromSurface, EngineSetting.AXIS_X);
        float ay = getAxis(fromSurface, EngineSetting.AXIS_Y);
        float az = getAxis(fromSurface, EngineSetting.AXIS_Z);
        float bx = getAxis(toSurface, EngineSetting.AXIS_X);
        float by = getAxis(toSurface, EngineSetting.AXIS_Y);
        float bz = getAxis(toSurface, EngineSetting.AXIS_Z);
        float side = Math.signum(ax * bx + ay * by + az * bz);

        if (side == 0f)
            return toSurface;

        bx *= side;
        by *= side;
        bz *= side;

        float hx = ax + bx;
        float hy = ay + by;
        float hz = az + bz;
        float halfShare =
                GeometrySetting.REFLECTION_SHARE * (x * hx + y * hy + z * hz) / (hx * hx + hy * hy + hz * hz);
        float fromShare = GeometrySetting.REFLECTION_SHARE * (x * ax + y * ay + z * az);

        return pack(
                x - halfShare * hx + fromShare * bx,
                y - halfShare * hy + fromShare * by,
                z - halfShare * hz + fromShare * bz);
    }
}
