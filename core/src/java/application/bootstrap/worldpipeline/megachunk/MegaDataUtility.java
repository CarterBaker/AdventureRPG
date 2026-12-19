package application.bootstrap.worldpipeline.megachunk;

import application.bootstrap.worldpipeline.gridslot.GridSlotDetailLevel;
import engine.root.EngineUtility;

public final class MegaDataUtility extends EngineUtility {

    /*
     * Stateless graph walker for MegaData stage transitions. Megas dump in the
     * opposite direction to chunks — when a slot becomes MORE detailed (level
     * goes down) rather than more distant. maximumLevel on MegaData is the most
     * detailed level at which that stage must remain present. Below that level
     * it dumps. No render mode checks — purely level-number driven.
     */

    // Load \\

    public static MegaData nextToLoad(boolean[] flags, GridSlotDetailLevel gridSlotDetailLevel) {

        for (MegaData stageMegaData : MegaData.VALUES) {

            if (flags[stageMegaData.index])
                continue;

            if (!requiresMet(stageMegaData, flags))
                continue;

            if (!isNeeded(stageMegaData, gridSlotDetailLevel))
                continue;

            return stageMegaData;
        }

        return null;
    }

    private static boolean isNeeded(MegaData stageMegaData, GridSlotDetailLevel gridSlotDetailLevel) {

        if (!stageMegaData.dumpable)
            return true;

        if (stageMegaData.maximumGridSlotDetailLevel == null)
            return false;

        return gridSlotDetailLevel.level >= stageMegaData.maximumGridSlotDetailLevel.level;
    }

    private static boolean requiresMet(MegaData stageMegaData, boolean[] flags) {

        for (MegaData requiredMegaData : stageMegaData.requires)
            if (!flags[requiredMegaData.index])
                return false;

        return true;
    }

    // Dump \\

    public static MegaData nextToDump(boolean[] flags, GridSlotDetailLevel gridSlotDetailLevel) {

        for (int i = MegaData.LENGTH - 1; i >= 0; i--) {

            MegaData stageMegaData = MegaData.VALUES[i];

            if (!flags[stageMegaData.index])
                continue;

            if (!stageMegaData.dumpable)
                continue;

            if (stageMegaData.maximumGridSlotDetailLevel == null)
                continue;

            if (gridSlotDetailLevel.level >= stageMegaData.maximumGridSlotDetailLevel.level)
                continue;

            if (leadsToSafe(stageMegaData, flags))
                return stageMegaData;
        }

        return null;
    }

    private static boolean leadsToSafe(MegaData stageMegaData, boolean[] flags) {

        for (MegaData nextMegaData : stageMegaData.leadsTo) {

            if (!flags[nextMegaData.index])
                return false;

            if (!leadsToSafe(nextMegaData, flags))
                return false;
        }

        return true;
    }

    // Cascade Clear \\

    public static void cascadeClear(MegaData stageMegaData, boolean[] flags) {

        flags[stageMegaData.index] = false;

        for (MegaData nextMegaData : stageMegaData.leadsTo) {

            if (!flags[nextMegaData.index])
                continue;

            if (!nextMegaData.dumpable)
                continue;

            cascadeClear(nextMegaData, flags);
        }
    }
}