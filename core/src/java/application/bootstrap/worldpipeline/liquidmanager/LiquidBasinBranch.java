package application.bootstrap.worldpipeline.liquidmanager;

import application.bootstrap.worldpipeline.WorldSetting;
import engine.root.BranchPackage;
import engine.util.mathematics.extras.Direction3Vector;

class LiquidBasinBranch extends BranchPackage {

    /*
     * Decides whether slowing water can fill the sealed basin it spreads
     * across. A basin fed by a permanent body joins it; one holding enough
     * volume per cell is levelled and settled; one being poured into holds its
     * rim while filling. Large pooled bodies turn permanent. Each basin
     * resolves at most once per flow pass.
     */

    // Internal
    private LiquidManager liquidManager;

    // State
    private boolean layerEnclosed;
    private int layerSourceLevel;
    private boolean blocked;

    // Layer Scan
    private LiquidCellStruct[] layerCells;
    private LiquidVisitedStruct layerLiquidVisitedStruct;
    private LiquidCellStruct neighborLiquidCellStruct;
    private LiquidCellStruct floorLiquidCellStruct;

    // Basin Pass
    private LiquidVisitedStruct passLiquidVisitedStruct;
    private LiquidVisitedStruct passFedLiquidVisitedStruct;

    // Permanence Scan
    private LiquidCellStruct[] bodyCells;
    private LiquidVisitedStruct bodyLiquidVisitedStruct;

    // Internal \\

    @Override
    protected void create() {

        // Layer Scan
        this.layerCells = createCells(WorldSetting.LIQUID_BASIN_SCAN_LIMIT);
        this.layerLiquidVisitedStruct = new LiquidVisitedStruct();
        this.neighborLiquidCellStruct = new LiquidCellStruct();
        this.floorLiquidCellStruct = new LiquidCellStruct();

        // Basin Pass
        this.passLiquidVisitedStruct = new LiquidVisitedStruct();
        this.passFedLiquidVisitedStruct = new LiquidVisitedStruct();

        // Permanence Scan
        this.bodyCells = createCells(WorldSetting.LIQUID_PERMANENCE_THRESHOLD);
        this.bodyLiquidVisitedStruct = new LiquidVisitedStruct();
    }

    @Override
    protected void get() {
        this.liquidManager = get(LiquidManager.class);
    }

    private LiquidCellStruct[] createCells(int count) {

        LiquidCellStruct[] cells = new LiquidCellStruct[count];

        for (int i = 0; i < count; i++)
            cells[i] = new LiquidCellStruct();

        return cells;
    }

    // Pass \\

    void beginPass() {

        passLiquidVisitedStruct.clear();
        passFedLiquidVisitedStruct.clear();
    }

    // Fill \\

    boolean tryFill(LiquidCellStruct originLiquidCellStruct, short liquidBlockID) {

        blocked = false;

        if (passLiquidVisitedStruct.isVisited(originLiquidCellStruct))
            return false;

        int cellCount = scanLayer(originLiquidCellStruct, liquidBlockID);

        if (!layerEnclosed) {
            markResolved(cellCount);
            return false;
        }

        if (!claimLayer(cellCount)) {
            blocked = true;
            return false;
        }

        markResolved(cellCount);

        if (layerSourceLevel > WorldSetting.LIQUID_LEVEL_EMPTY) {
            joinSource(cellCount, liquidBlockID);
            return true;
        }

        int volume = measureVolume(cellCount);

        if (volume < cellCount * WorldSetting.LIQUID_BASIN_MIN_DEPTH) {

            if (isPouredInto(cellCount, liquidBlockID))
                markFed(cellCount);

            return false;
        }

        levelOut(cellCount, liquidBlockID, volume);
        promoteIfLarge(cellCount, liquidBlockID);

        return true;
    }

    // Layer Scan \\

    private int scanLayer(LiquidCellStruct originLiquidCellStruct, short liquidBlockID) {

        layerLiquidVisitedStruct.clear();
        layerEnclosed = false;
        layerSourceLevel = WorldSetting.LIQUID_LEVEL_EMPTY;

        if (!hasSealedFloor(originLiquidCellStruct, liquidBlockID))
            return 0;

        int cellCount = 0;
        int front = 0;

        layerLiquidVisitedStruct.visit(originLiquidCellStruct);
        layerCells[cellCount++].set(originLiquidCellStruct);

        while (front < cellCount) {

            LiquidCellStruct currentLiquidCellStruct = layerCells[front++];

            for (int d = 0; d < Direction3Vector.LATERAL.length; d++) {

                if (!liquidManager.resolveNeighbor(currentLiquidCellStruct, Direction3Vector.LATERAL[d],
                        neighborLiquidCellStruct))
                    return cellCount;

                if (!layerLiquidVisitedStruct.hasRoomFor(neighborLiquidCellStruct.getSubChunkInstance()))
                    return cellCount;

                if (layerLiquidVisitedStruct.isVisited(neighborLiquidCellStruct))
                    continue;

                layerLiquidVisitedStruct.visit(neighborLiquidCellStruct);

                int neighborLevel = liquidManager.getFillableLevel(neighborLiquidCellStruct, liquidBlockID);

                if (neighborLevel == WorldSetting.LIQUID_LEVEL_BLOCKED)
                    continue;

                if (neighborLevel > WorldSetting.LIQUID_LEVEL_EMPTY
                        && liquidManager.isPermanent(neighborLiquidCellStruct)) {
                    layerSourceLevel = Math.max(layerSourceLevel, neighborLevel);
                    continue;
                }

                if (cellCount == layerCells.length || !hasSealedFloor(neighborLiquidCellStruct, liquidBlockID))
                    return cellCount;

                layerCells[cellCount++].set(neighborLiquidCellStruct);
            }
        }

        layerEnclosed = true;

        return cellCount;
    }

    private boolean hasSealedFloor(LiquidCellStruct liquidCellStruct, short liquidBlockID) {

        if (!liquidManager.resolveNeighbor(liquidCellStruct, Direction3Vector.DOWN, floorLiquidCellStruct))
            return true;

        int floorLevel = liquidManager.getFillableLevel(floorLiquidCellStruct, liquidBlockID);

        return floorLevel == WorldSetting.LIQUID_LEVEL_BLOCKED || floorLevel >= WorldSetting.LIQUID_LEVEL_MAX;
    }

    private boolean claimLayer(int cellCount) {

        for (int i = 0; i < cellCount; i++)
            if (!liquidManager.claimChunk(layerCells[i].getChunkInstance()))
                return false;

        return true;
    }

    private void markResolved(int cellCount) {
        markLayer(passLiquidVisitedStruct, cellCount);
    }

    private void markFed(int cellCount) {
        markLayer(passFedLiquidVisitedStruct, cellCount);
    }

    private void markLayer(LiquidVisitedStruct liquidVisitedStruct, int cellCount) {
        for (int i = 0; i < cellCount; i++) {

            LiquidCellStruct liquidCellStruct = layerCells[i];

            if (liquidVisitedStruct.hasRoomFor(liquidCellStruct.getSubChunkInstance()))
                liquidVisitedStruct.visit(liquidCellStruct);
        }
    }

    // Volume \\

    private boolean isPouredInto(int cellCount, short liquidBlockID) {

        for (int i = 0; i < cellCount; i++)
            if (liquidManager.resolveNeighbor(layerCells[i], Direction3Vector.UP, neighborLiquidCellStruct)
                    && liquidManager.getBlock(neighborLiquidCellStruct) == liquidBlockID)
                return true;

        return false;
    }

    private int measureVolume(int cellCount) {

        int volume = 0;

        for (int i = 0; i < cellCount; i++)
            volume += liquidManager.getLevel(layerCells[i]);

        return volume;
    }

    // Settle \\

    private void joinSource(int cellCount, short liquidBlockID) {

        for (int i = 0; i < cellCount; i++) {

            LiquidCellStruct liquidCellStruct = layerCells[i];
            int level = Math.max(liquidManager.getLevel(liquidCellStruct), layerSourceLevel);

            liquidManager.writeLiquid(liquidCellStruct, liquidBlockID, level);
            liquidManager.setPermanent(liquidCellStruct, true);
        }

        deactivateLayer(cellCount);
    }

    private void levelOut(int cellCount, short liquidBlockID, int volume) {

        int share = volume / cellCount;
        int remainder = volume % cellCount;

        for (int i = 0; i < cellCount; i++) {

            LiquidCellStruct liquidCellStruct = layerCells[i];
            int level = share + (i < remainder ? 1 : 0);

            if (liquidManager.getBlock(liquidCellStruct) != liquidBlockID
                    || liquidManager.getLevel(liquidCellStruct) != level)
                liquidManager.writeLiquid(liquidCellStruct, liquidBlockID, level);
        }

        deactivateLayer(cellCount);
    }

    private void deactivateLayer(int cellCount) {
        for (int i = 0; i < cellCount; i++)
            liquidManager.deactivate(layerCells[i]);
    }

    // Permanence \\

    private void promoteIfLarge(int cellCount, short liquidBlockID) {

        int threshold = WorldSetting.LIQUID_PERMANENCE_THRESHOLD;

        if (cellCount >= threshold) {
            markPermanent(layerCells, cellCount);
            return;
        }

        bodyLiquidVisitedStruct.clear();

        int bodyCount = 0;
        int front = 0;

        for (int i = 0; i < cellCount; i++) {
            bodyLiquidVisitedStruct.visit(layerCells[i]);
            bodyCells[bodyCount++].set(layerCells[i]);
        }

        while (front < bodyCount && bodyCount < threshold) {

            LiquidCellStruct currentLiquidCellStruct = bodyCells[front++];

            for (int d = 0; d < Direction3Vector.LATERAL_AND_DOWN.length && bodyCount < threshold; d++) {

                if (!liquidManager.resolveNeighbor(currentLiquidCellStruct, Direction3Vector.LATERAL_AND_DOWN[d],
                        neighborLiquidCellStruct))
                    continue;

                if (!bodyLiquidVisitedStruct.hasRoomFor(neighborLiquidCellStruct.getSubChunkInstance()))
                    return;

                if (bodyLiquidVisitedStruct.isVisited(neighborLiquidCellStruct))
                    continue;

                bodyLiquidVisitedStruct.visit(neighborLiquidCellStruct);

                if (liquidManager.getBlock(neighborLiquidCellStruct) == liquidBlockID)
                    bodyCells[bodyCount++].set(neighborLiquidCellStruct);
            }
        }

        if (bodyCount >= threshold)
            markPermanent(bodyCells, bodyCount);
    }

    private void markPermanent(LiquidCellStruct[] cells, int count) {
        for (int i = 0; i < count; i++)
            if (liquidManager.claimChunk(cells[i].getChunkInstance()))
                liquidManager.setPermanent(cells[i], true);
    }

    // Accessible \\

    boolean isBlocked() {
        return blocked;
    }

    boolean isFed(LiquidCellStruct liquidCellStruct) {
        return passFedLiquidVisitedStruct.isVisited(liquidCellStruct);
    }
}
