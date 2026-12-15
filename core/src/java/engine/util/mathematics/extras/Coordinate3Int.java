package engine.util.mathematics.extras;

import engine.root.EngineUtility;

public final class Coordinate3Int extends EngineUtility {

    /*
     * Packs a signed 10-bit x, y, z coordinate into one int in Y-Z-X order.
     */

    // Java \\

    public static String toString(int value) {
        return "Coordinate3Int(" +
                unpackX(value) + ", " +
                unpackY(value) + ", " +
                unpackZ(value) + ")";
    }

    // Accessible \\

    public static int pack(int x, int y, int z) {
        return (y << 20) | (z << 10) | x;
    }

    // Direct unpacking from packed coordinate
    public static int unpackX(int packed) {

        int value = packed & 0x3FF;

        return (value << 22) >> 22;
    }

    public static int unpackY(int packed) {

        int value = (packed >> 20) & 0x3FF;

        return (value << 22) >> 22;
    }

    public static int unpackZ(int packed) {

        int value = (packed >> 10) & 0x3FF;

        return (value << 22) >> 22;
    }
}