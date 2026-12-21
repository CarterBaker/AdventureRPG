package engine.util.mathematics.extras;

import engine.root.EngineSetting;
import engine.root.EngineUtility;

public class RandomUtility extends EngineUtility {

    /*
     * Marsaglia's 32-bit xorshift, with its published shifts unchanged: one step of a fast sequence that runs the same
     * from the same state every time, for strokes and drawings that must never flicker. Beside it, the 64-bit
     * MurmurHash3 finalizer that scrambles a long key into an even hash, and the share in [0, 1) a hash's top 53 bits
     * give. It holds no state and allocates nothing.
     */

    // Xorshift
    private static final int XORSHIFT_FIRST_LEFT = 13;
    private static final int XORSHIFT_RIGHT = 17;
    private static final int XORSHIFT_SECOND_LEFT = 5;
    private static final int MIX_SHIFT = 33;
    private static final int UNIT_DROPPED_BITS = 11;
    private static final int UNIT_MANTISSA_BITS = 53;

    // Xorshift \\

    public static int xorshift(int state) {

        state ^= state << XORSHIFT_FIRST_LEFT;
        state ^= state >>> XORSHIFT_RIGHT;
        state ^= state << XORSHIFT_SECOND_LEFT;

        return state;
    }

    // Hash \\

    public static long mix64(long value) {

        long hash = value;

        hash ^= hash >>> MIX_SHIFT;
        hash *= EngineSetting.HASH_FINALIZER_MULTIPLIER_1;
        hash ^= hash >>> MIX_SHIFT;
        hash *= EngineSetting.HASH_FINALIZER_MULTIPLIER_2;
        hash ^= hash >>> MIX_SHIFT;

        return hash;
    }

    public static float toUnitFloat(long hash) {
        return (float) ((hash >>> UNIT_DROPPED_BITS) / (double) (1L << UNIT_MANTISSA_BITS));
    }
}
