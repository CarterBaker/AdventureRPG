package engine.util.mathematics.extras;

import engine.root.EngineSetting;
public final class Coordinate4Long {

    /*
     * Packs four signed 16-bit components into one long, used for sub-voxel
     * position plus rotation.
     */

    // Pack \\

    public static long pack(int x, int y, int z, int w) {
        return ((long) (x & 0xFFFF) << 48)
                | ((long) (y & 0xFFFF) << 32)
                | ((long) (z & 0xFFFF) << 16)
                | ((long) (w & 0xFFFF));
    }

    // Unpack — sign extended \\

    public static int unpack(long packed, int axis) {

        if (axis == EngineSetting.AXIS_X)
            return unpackX(packed);

        return axis == EngineSetting.AXIS_Y ? unpackY(packed) : unpackZ(packed);
    }

    public static int unpackX(long packed) {
        return (int) (packed >> 48);
    }

    public static int unpackY(long packed) {
        return (int) ((packed << 16) >> 48);
    }

    public static int unpackZ(long packed) {
        return (int) ((packed << 32) >> 48);
    }

    public static int unpackW(long packed) {
        return (int) ((packed << 48) >> 48);
    }

    // Java Utility \\

    public static String toString(long packed) {
        return "Coordinate4Long(" +
                unpackX(packed) + ", " +
                unpackY(packed) + ", " +
                unpackZ(packed) + ", " +
                unpackW(packed) + ")";
    }
}