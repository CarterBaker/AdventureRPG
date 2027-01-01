package application.bootstrap.dialoguepipeline.util;

import engine.root.EngineUtility;

public final class TraitUtility extends EngineUtility {

    /*
     * Whether a being of some traits is one a choice is open to, told by the traits it must hold and those it must not:
     * the way of living it takes up, the trip it goes on.
     */

    // Admit \\

    public static boolean admits(short[] required, short[] forbidden, short[] traitIDs, int traitCount) {

        for (int i = 0; i < required.length; i++)
            if (!holds(required[i], traitIDs, traitCount))
                return false;

        for (int i = 0; i < forbidden.length; i++)
            if (holds(forbidden[i], traitIDs, traitCount))
                return false;

        return true;
    }

    private static boolean holds(short traitID, short[] traitIDs, int traitCount) {

        for (int i = 0; i < traitCount; i++)
            if (traitIDs[i] == traitID)
                return true;

        return false;
    }
}
