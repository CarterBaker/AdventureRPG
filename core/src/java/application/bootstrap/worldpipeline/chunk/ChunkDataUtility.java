package application.bootstrap.worldpipeline.chunk;

import application.bootstrap.worldpipeline.gridslot.GridSlotDetailLevel;
import engine.root.EngineUtility;

public final class ChunkDataUtility extends EngineUtility {

    /*
     * Stateless walker over the ChunkData dependency graph. Decides the next
     * stage to load or dump from the slot's detail level, individual render
     * need, whether the chunk's own trees are drawn and mega membership. A
     * stage is needed when its own condition holds or a stage that currently
     * needs it requires it, so loading and dumping never drift apart. A
     * chunk's own trees are drawn while the grid draws the chunk on its own,
     * and kept on past that only until its mega's stand-ins are on the GPU.
     * Every stage's need is resolved once per combination of conditions into
     * a table, so the streaming sweep reads a decision instead of walking the
     * graph for every chunk it visits.
     */

    // Need Table
    private static final boolean[][] NEEDED = buildNeedTable();

    // Load \\

    public static ChunkData nextToLoad(
            boolean[] flags,
            GridSlotDetailLevel gridSlotDetailLevel,
            boolean needsIndividualRender,
            boolean treesDrawnIndividually,
            boolean partOfMegaBlock) {

        boolean[] needed = NEEDED[toConditionIndex(
                gridSlotDetailLevel, needsIndividualRender, treesDrawnIndividually, partOfMegaBlock)];

        for (ChunkData stageChunkData : ChunkData.VALUES) {

            if (flags[stageChunkData.index])
                continue;

            if (!needed[stageChunkData.index])
                continue;

            if (!requiresMet(stageChunkData, flags))
                continue;

            return stageChunkData;
        }

        return null;
    }

    private static boolean isNeeded(
            ChunkData stageChunkData,
            GridSlotDetailLevel gridSlotDetailLevel,
            boolean needsIndividualRender,
            boolean treesDrawnIndividually,
            boolean partOfMegaBlock) {

        if (isDirectlyRequired(stageChunkData, gridSlotDetailLevel, needsIndividualRender, treesDrawnIndividually,
                partOfMegaBlock))
            return true;

        for (ChunkData otherChunkData : ChunkData.VALUES) {

            if (!isDirectlyRequired(otherChunkData, gridSlotDetailLevel, needsIndividualRender, treesDrawnIndividually,
                    partOfMegaBlock))
                continue;

            for (ChunkData requiredChunkData : otherChunkData.requires)
                if (requiredChunkData == stageChunkData)
                    return true;
        }

        return false;
    }

    private static boolean isDirectlyRequired(
            ChunkData stageChunkData,
            GridSlotDetailLevel gridSlotDetailLevel,
            boolean needsIndividualRender,
            boolean treesDrawnIndividually,
            boolean partOfMegaBlock) {

        if (stageChunkData == ChunkData.BATCH_DATA)
            return partOfMegaBlock;

        if (stageChunkData == ChunkData.RENDER_DATA)
            return needsIndividualRender;

        if (stageChunkData == ChunkData.TREE_RENDER_DATA)
            return treesDrawnIndividually;

        if (stageChunkData.minimumGridSlotDetailLevel == null)
            return false;

        return gridSlotDetailLevel.level <= stageChunkData.minimumGridSlotDetailLevel.level;
    }

    private static boolean requiresMet(ChunkData stageChunkData, boolean[] flags) {

        for (ChunkData requiredChunkData : stageChunkData.requires)
            if (!flags[requiredChunkData.index])
                return false;

        return true;
    }

    // Dump \\

    public static ChunkData nextToDump(
            boolean[] flags,
            GridSlotDetailLevel gridSlotDetailLevel,
            boolean needsIndividualRender,
            boolean treesDrawnIndividually,
            boolean partOfMegaBlock) {

        boolean[] needed = NEEDED[toConditionIndex(
                gridSlotDetailLevel, needsIndividualRender, treesDrawnIndividually, partOfMegaBlock)];

        for (int i = ChunkData.LENGTH - 1; i >= 0; i--) {

            ChunkData stageChunkData = ChunkData.VALUES[i];

            if (!flags[stageChunkData.index])
                continue;

            if (!stageChunkData.dumpable)
                continue;

            if (needed[stageChunkData.index])
                continue;

            return stageChunkData;
        }

        return null;
    }

    // Need Table \\

    private static boolean[][] buildNeedTable() {

        GridSlotDetailLevel[] levels = GridSlotDetailLevel.values();
        boolean[] states = { false, true };
        boolean[][] table = new boolean[toConditionIndex(levels[levels.length - 1], true, true, true) + 1][];

        for (GridSlotDetailLevel slotLevel : levels)
            for (boolean needsIndividualRender : states)
                for (boolean treesDrawnIndividually : states)
                    for (boolean partOfMegaBlock : states) {

                        int conditionIndex = toConditionIndex(
                                slotLevel, needsIndividualRender, treesDrawnIndividually, partOfMegaBlock);

                        table[conditionIndex] = resolveNeeds(
                                slotLevel, needsIndividualRender, treesDrawnIndividually, partOfMegaBlock);
                    }

        return table;
    }

    private static boolean[] resolveNeeds(
            GridSlotDetailLevel gridSlotDetailLevel,
            boolean needsIndividualRender,
            boolean treesDrawnIndividually,
            boolean partOfMegaBlock) {

        boolean[] needs = new boolean[ChunkData.LENGTH];

        for (ChunkData stageChunkData : ChunkData.VALUES)
            needs[stageChunkData.index] = isNeeded(
                    stageChunkData, gridSlotDetailLevel, needsIndividualRender, treesDrawnIndividually,
                    partOfMegaBlock);

        return needs;
    }

    private static int toConditionIndex(
            GridSlotDetailLevel gridSlotDetailLevel,
            boolean needsIndividualRender,
            boolean treesDrawnIndividually,
            boolean partOfMegaBlock) {

        int index = gridSlotDetailLevel.ordinal();

        index = (index << 1) | (needsIndividualRender ? 1 : 0);
        index = (index << 1) | (treesDrawnIndividually ? 1 : 0);
        index = (index << 1) | (partOfMegaBlock ? 1 : 0);

        return index;
    }

    // Forced Invalidation \\

    public static void cascadeClear(ChunkData stageChunkData, boolean[] flags) {

        flags[stageChunkData.index] = false;

        for (ChunkData nextChunkData : stageChunkData.leadsTo) {

            if (!flags[nextChunkData.index])
                continue;

            if (!nextChunkData.dumpable)
                continue;

            cascadeClear(nextChunkData, flags);
        }
    }
}