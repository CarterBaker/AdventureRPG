package engine.util.mathematics.extras;

import engine.root.EngineSetting;

public final class Coordinate2Long {

    /*
     * Packs two signed ints into one long, x in the high half and y in the low,
     * with packed arithmetic and neighbor helpers.
     */

    // Shift
    private static final int MEGA_SHIFT = Integer.numberOfTrailingZeros(EngineSetting.MEGA_CHUNK_SIZE);

    // Pack \\

    public static long pack(int x, int y) {
        return ((long) x << 32) | (y & 0xFFFFFFFFL);
    }

    public static int unpackX(long value) {

        // Arithmetic right shift preserves sign
        return (int) (value >> 32);
    }

    public static int unpackY(long value) {
        return (int) value;
    }

    public static long getNeighbor(long packed, Direction2Vector direction) {
        return add(packed, direction.coordinate2Long);
    }

    public static long getNeighbor(long packed, Direction3Vector direction) {
        return add(packed, direction.coordinate2Long);
    }

    // Addition \\

    public static long add(long a, long b) {

        int aX = unpackX(a);
        int aY = unpackY(a);
        int bX = unpackX(b);
        int bY = unpackY(b);

        return pack(aX + bX, aY + bY);
    }

    public static long add(long a, int bX, int bY) {

        int aX = unpackX(a);
        int aY = unpackY(a);

        return pack(aX + bX, aY + bY);
    }

    // Subtraction \\

    public static long subtract(long a, long b) {

        int aX = unpackX(a);
        int aY = unpackY(a);
        int bX = unpackX(b);
        int bY = unpackY(b);

        return pack(aX - bX, aY - bY);
    }

    public static long subtract(long a, int bX, int bY) {

        int aX = unpackX(a);
        int aY = unpackY(a);

        return pack(aX - bX, aY - bY);
    }

    // Java \\

    public static String toString(long value) {
        return "Coordinate2Long(" +
                unpackX(value) + ", " +
                unpackY(value) + ")";
    }

    // Utility \\

    public static long toMegaChunkCoordinate(long packedChunk) {

        int chunkX = unpackX(packedChunk);
        int chunkY = unpackY(packedChunk);

        int megaSize = 1 << MEGA_SHIFT;
        int megaX = Math.floorDiv(chunkX, megaSize) * megaSize;
        int megaY = Math.floorDiv(chunkY, megaSize) * megaSize;

        return pack(megaX, megaY);
    }
}