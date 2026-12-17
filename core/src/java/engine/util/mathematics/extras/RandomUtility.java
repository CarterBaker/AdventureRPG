package engine.util.mathematics.extras;

import engine.root.EngineUtility;

public class RandomUtility extends EngineUtility {

    /*
     * Marsaglia's 32-bit xorshift, with its published shifts unchanged: one step of a fast sequence that runs the same
     * from the same state every time, for strokes and drawings that must never flicker. It holds no state and
     * allocates nothing.
     */

    private static final int XORSHIFT_FIRST_LEFT = 13;
    private static final int XORSHIFT_RIGHT = 17;
    private static final int XORSHIFT_SECOND_LEFT = 5;

    // Xorshift \\

    public static int xorshift(int state) {

        state ^= state << XORSHIFT_FIRST_LEFT;
        state ^= state >>> XORSHIFT_RIGHT;
        state ^= state << XORSHIFT_SECOND_LEFT;

        return state;
    }
}
