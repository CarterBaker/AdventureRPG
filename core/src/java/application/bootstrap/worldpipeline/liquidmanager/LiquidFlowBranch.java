package application.bootstrap.worldpipeline.liquidmanager;

import application.bootstrap.worldpipeline.WorldSetting;
import application.bootstrap.worldpipeline.chunk.ChunkInstance;
import application.bootstrap.worldpipeline.subchunk.SubChunkInstance;
import application.bootstrap.worldpipeline.util.BiomeFieldUtility;
import application.bootstrap.worldpipeline.util.ChunkCoordinateUtility;
import engine.root.BranchPackage;
import engine.util.mathematics.extras.Direction3Vector;

class LiquidFlowBranch extends BranchPackage {

    /*
     * Advances one subchunk's active liquid cells by one Terraria-style step:
     * pour straight down, then level out sideways toward lower neighbors,
     * favoring drops, splitting evenly otherwise, and passing no more than
     * LIQUID_SPREAD_RATE per neighbor so water holds its shape as it runs.
     * Wetting dry ground costs LIQUID_SPREAD_LOSS, thin water asks
     * LiquidBasinBranch whether it can fill its basin, and a thin rim that
     * cannot move evaporates inward. Permanent cells pour uncapped and give
     * without ever losing level.
     */

    // Internal
    private LiquidManager liquidManager;
    private LiquidBasinBranch liquidBasinBranch;

    // State
    private long passCount;
    private boolean reverseOrder;
    private boolean blocked;

    // Step Snapshot
    private int[] activeCells;
    private LiquidCellStruct liquidCellStruct;
    private LiquidCellStruct belowLiquidCellStruct;
    private LiquidCellStruct probeLiquidCellStruct;

    // Spread Targets
    private LiquidCellStruct[] targets;
    private int[] targetLevels;
    private boolean[] targetDrops;

    // Internal \\

    @Override
    protected void create() {

        // Step Snapshot
        this.activeCells = new int[WorldSetting.CHUNK_BLOCK_COUNT];
        this.liquidCellStruct = new LiquidCellStruct();
        this.belowLiquidCellStruct = new LiquidCellStruct();
        this.probeLiquidCellStruct = new LiquidCellStruct();

        // Spread Targets
        this.targets = new LiquidCellStruct[Direction3Vector.LATERAL.length];
        this.targetLevels = new int[Direction3Vector.LATERAL.length];
        this.targetDrops = new boolean[Direction3Vector.LATERAL.length];

        for (int i = 0; i < targets.length; i++)
            targets[i] = new LiquidCellStruct();
    }

    @Override
    protected void get() {

        // Internal
        this.liquidManager = get(LiquidManager.class);
        this.liquidBasinBranch = get(LiquidBasinBranch.class);
    }

    // Flow \\

    void flow(ChunkInstance chunkInstance, SubChunkInstance subChunkInstance) {

        int activeCount = subChunkInstance.collectActiveLiquid(activeCells);

        passCount++;
        reverseOrder = !reverseOrder;
        liquidBasinBranch.beginPass();

        for (int i = 0; i < activeCount; i++) {

            int cellIndex = activeCells[reverseOrder ? activeCount - 1 - i : i];

            liquidCellStruct.set(chunkInstance, subChunkInstance, ChunkCoordinateUtility.getBlockCoordinate(cellIndex));
            stepCell();
        }

        if (!subChunkInstance.hasActiveLiquid())
            liquidManager.markTouched(chunkInstance, subChunkInstance);
    }

    private void stepCell() {

        short liquidBlockID = liquidManager.getBlock(liquidCellStruct);

        if (!liquidManager.isLiquid(liquidBlockID))
            return;

        int level = liquidManager.getLevel(liquidCellStruct);

        if (level <= WorldSetting.LIQUID_LEVEL_EMPTY) {
            liquidManager.clearLiquid(liquidCellStruct);
            return;
        }

        boolean permanent = liquidManager.isPermanent(liquidCellStruct);

        blocked = false;

        int fallen = fall(liquidBlockID, level);
        int remaining = drain(liquidBlockID, level, fallen, permanent);

        if (remaining <= WorldSetting.LIQUID_LEVEL_EMPTY)
            return;

        if (!permanent
                && remaining <= WorldSetting.LIQUID_BASIN_TRIGGER_LEVEL
                && liquidBasinBranch.tryFill(liquidCellStruct, liquidBlockID))
            return;

        int spread = spread(liquidBlockID, remaining, permanent);

        drain(liquidBlockID, remaining, spread, permanent);

        if (fallen > 0 || spread > 0)
            return;

        settle(liquidBlockID, remaining, permanent);
    }

    // Gravity \\

    private int fall(short liquidBlockID, int level) {

        if (!liquidManager.resolveNeighbor(liquidCellStruct, Direction3Vector.DOWN, belowLiquidCellStruct))
            return 0;

        int belowLevel = liquidManager.getFillableLevel(belowLiquidCellStruct, liquidBlockID);

        if (belowLevel == WorldSetting.LIQUID_LEVEL_BLOCKED)
            return 0;

        int capacity = WorldSetting.LIQUID_LEVEL_MAX - belowLevel;

        if (capacity <= 0)
            return 0;

        if (!liquidManager.claimChunk(belowLiquidCellStruct.getChunkInstance())) {
            blocked = true;
            return 0;
        }

        int amount = Math.min(level, capacity);

        liquidManager.writeLiquid(belowLiquidCellStruct, liquidBlockID, belowLevel + amount);

        return amount;
    }

    // Lateral Spread \\

    private int spread(short liquidBlockID, int level, boolean permanent) {

        int targetCount = collectSpreadTargets(liquidBlockID, level);

        if (targetCount == 0)
            return 0;

        targetCount = keepOnlyTargetsBelowShare(level, targetCount);

        int pool = level;
        int loss = 0;

        for (int i = 0; i < targetCount; i++) {

            pool += targetLevels[i];

            if (targetLevels[i] == WorldSetting.LIQUID_LEVEL_EMPTY)
                loss = WorldSetting.LIQUID_SPREAD_LOSS;
        }

        int poolSize = targetCount + 1;
        int share = pool / poolSize;
        int remainder = pool % poolSize;
        int budget = level - share - loss;

        if (budget <= 0)
            return 0;

        int rate = permanent ? WorldSetting.LIQUID_LEVEL_MAX : WorldSetting.LIQUID_SPREAD_RATE;

        int delivered = 0;

        for (int i = 0; i < targetCount && budget > 0; i++) {

            int need = share + (i < remainder ? 1 : 0) - targetLevels[i];
            int amount = Math.min(Math.min(need, budget), rate);

            if (amount <= 0)
                continue;

            liquidManager.writeLiquid(targets[i], liquidBlockID, targetLevels[i] + amount);

            budget -= amount;
            delivered += amount;
        }

        return delivered > 0 ? delivered + loss : 0;
    }

    private int collectSpreadTargets(short liquidBlockID, int level) {

        int targetCount = 0;
        int dropCount = 0;

        for (int d = 0; d < Direction3Vector.LATERAL.length; d++) {

            LiquidCellStruct targetLiquidCellStruct = targets[targetCount];

            if (!liquidManager.resolveNeighbor(liquidCellStruct, Direction3Vector.LATERAL[d], targetLiquidCellStruct))
                continue;

            int targetLevel = liquidManager.getFillableLevel(targetLiquidCellStruct, liquidBlockID);

            if (!canSpreadInto(level, targetLevel))
                continue;

            if (!liquidManager.claimChunk(targetLiquidCellStruct.getChunkInstance())) {
                blocked = true;
                continue;
            }

            boolean drop = opensOntoDrop(targetLiquidCellStruct, liquidBlockID);

            targetLevels[targetCount] = targetLevel;
            targetDrops[targetCount] = drop;
            targetCount++;

            if (drop)
                dropCount++;
        }

        if (dropCount == 0 || dropCount == targetCount)
            return targetCount;

        int kept = 0;

        for (int i = 0; i < targetCount; i++)
            if (targetDrops[i])
                swapTargets(kept++, i);

        return kept;
    }

    private boolean canSpreadInto(int level, int targetLevel) {

        if (targetLevel == WorldSetting.LIQUID_LEVEL_BLOCKED)
            return false;

        if (targetLevel == WorldSetting.LIQUID_LEVEL_EMPTY)
            return level >= WorldSetting.LIQUID_WET_MIN_LEVEL;

        return level - targetLevel >= WorldSetting.LIQUID_SPREAD_MIN_DIFFERENCE;
    }

    private int keepOnlyTargetsBelowShare(int level, int targetCount) {

        boolean removed = true;

        while (removed && targetCount > 0) {

            int pool = level;

            for (int i = 0; i < targetCount; i++)
                pool += targetLevels[i];

            int share = pool / (targetCount + 1);

            removed = false;

            for (int i = targetCount - 1; i >= 0; i--) {

                if (targetLevels[i] < share)
                    continue;

                swapTargets(i, --targetCount);
                removed = true;
            }
        }

        return targetCount;
    }

    private boolean opensOntoDrop(LiquidCellStruct targetLiquidCellStruct, short liquidBlockID) {

        if (!liquidManager.resolveNeighbor(targetLiquidCellStruct, Direction3Vector.DOWN, probeLiquidCellStruct))
            return false;

        int dropLevel = liquidManager.getFillableLevel(probeLiquidCellStruct, liquidBlockID);

        return dropLevel != WorldSetting.LIQUID_LEVEL_BLOCKED && dropLevel < WorldSetting.LIQUID_LEVEL_MAX;
    }

    private void swapTargets(int a, int b) {

        if (a == b)
            return;

        LiquidCellStruct targetLiquidCellStruct = targets[a];

        targets[a] = targets[b];
        targets[b] = targetLiquidCellStruct;

        int targetLevel = targetLevels[a];

        targetLevels[a] = targetLevels[b];
        targetLevels[b] = targetLevel;

        boolean targetDrop = targetDrops[a];

        targetDrops[a] = targetDrops[b];
        targetDrops[b] = targetDrop;
    }

    // Settle \\

    private void settle(short liquidBlockID, int level, boolean permanent) {

        if (blocked)
            return;

        if (permanent) {
            liquidManager.deactivate(liquidCellStruct);
            return;
        }

        if (liquidBasinBranch.tryFill(liquidCellStruct, liquidBlockID))
            return;

        if (liquidBasinBranch.isBlocked())
            return;

        if (level <= WorldSetting.LIQUID_EVAPORATION_LEVEL
                && !liquidBasinBranch.isFed(liquidCellStruct)
                && bordersDryGround(liquidBlockID)) {
            evaporate(liquidBlockID, level);
            return;
        }

        liquidManager.deactivate(liquidCellStruct);
    }

    private void evaporate(short liquidBlockID, int level) {

        long cellHash = BiomeFieldUtility.hashCell(
                passCount,
                ChunkCoordinateUtility.getIndex(liquidCellStruct.getPackedXYZ()),
                (int) liquidCellStruct.getSubChunkInstance().getCoordinate());

        if (BiomeFieldUtility.hash01(cellHash) >= WorldSetting.LIQUID_EVAPORATION_CHANCE)
            return;

        liquidManager.writeLiquid(liquidCellStruct, liquidBlockID, level - WorldSetting.LIQUID_EVAPORATION_RATE);
    }

    private boolean bordersDryGround(short liquidBlockID) {

        for (int d = 0; d < Direction3Vector.LATERAL.length; d++)
            if (liquidManager.resolveNeighbor(liquidCellStruct, Direction3Vector.LATERAL[d], probeLiquidCellStruct)
                    && liquidManager.getFillableLevel(probeLiquidCellStruct, liquidBlockID)
                    == WorldSetting.LIQUID_LEVEL_EMPTY)
                return true;

        return false;
    }

    // Source \\

    private int drain(short liquidBlockID, int level, int amount, boolean permanent) {

        if (amount <= 0 || permanent)
            return level;

        int remaining = level - amount;

        liquidManager.writeLiquid(liquidCellStruct, liquidBlockID, remaining);

        return remaining;
    }
}
