package application.bootstrap.geometrypipeline.dynamicgeometrymanager;

import java.util.BitSet;

import application.bootstrap.geometrypipeline.GeometrySetting;
import application.bootstrap.geometrypipeline.quadpacket.QuadPacketInstance;
import application.bootstrap.geometrypipeline.quadpacket.QuadRecordUtility;
import application.bootstrap.worldpipeline.WorldSetting;
import application.bootstrap.worldpipeline.biome.BiomeHandle;
import application.bootstrap.worldpipeline.biomemanager.BiomeManager;
import application.bootstrap.worldpipeline.block.BlockHandle;
import application.bootstrap.worldpipeline.block.BlockPaletteHandle;
import application.bootstrap.worldpipeline.blockmanager.BlockManager;
import application.bootstrap.worldpipeline.chunk.ChunkInstance;
import application.bootstrap.worldpipeline.chunk.ChunkNeighborHandle;
import application.bootstrap.worldpipeline.subchunk.SubChunkInstance;
import application.bootstrap.worldpipeline.util.ChunkCoordinateUtility;
import application.bootstrap.worldpipeline.util.LiquidFlowUtility;
import application.bootstrap.worldpipeline.util.SubBlockUtility;
import application.bootstrap.worldpipeline.worldgenerationmanager.GenerationCacheStruct;
import engine.graphics.color.Color;
import engine.root.BranchPackage;
import engine.root.EngineSetting;
import engine.util.mathematics.extras.Coordinate3Int;
import engine.util.mathematics.extras.Direction2Vector;
import engine.util.mathematics.extras.Direction3Vector;
import it.unimi.dsi.fastutil.ints.IntArrayList;

class LiquidGeometryBranch extends BranchPackage {

    /*
     * Geometry branch for liquid blocks. Settled water emits its UP faces and
     * the faces it pours over open air from, a river stepping down its channel
     * or a fall off a cliff; flowing water emits every exposed face; all
     * greedily merged. Faces against opaque blocks are dropped, and each face
     * becomes one packed record of its first corner, extents, fill level,
     * tidal flag, flow and fall, from which the water shader rebuilds its
     * corners and surface flags. A top face carries the way its column's water
     * runs, as world generation left it in the chunk's terrain cache, or
     * churns where water pours onto it from beside, the foot of a fall,
     * carrying the drop poured onto it; an upright face water pours out
     * through, over open air or onto the same liquid standing lower, falls,
     * carrying how far above its top edge its fall's lip stands, while every
     * other upright face stands still; an upright face stands full height
     * wherever the same liquid lies over it, so a falling column pours as one
     * sheet; only faces carrying the same flow and fall merge. Each merged
     * churning face is recorded as the foot of a fall in its subchunk's
     * LiquidFallStruct, where the spray at the foot is thrown up from.
     */

    // Internal
    private DynamicGeometryManager dynamicGeometryManager;
    private BiomeManager biomeManager;
    private BlockManager blockManager;
    private SubChunkInstance ERROR;

    // Internal \\

    @Override
    protected void create() {
        this.ERROR = create(SubChunkInstance.class);
    }

    @Override
    protected void get() {
        this.dynamicGeometryManager = get(DynamicGeometryManager.class);
    }

    @Override
    protected void start() {

        this.biomeManager = dynamicGeometryManager.getBiomeManager();
        this.blockManager = dynamicGeometryManager.getBlockManager();
    }

    // Build \\

    boolean assembleQuads(
            ChunkInstance chunkInstance,
            SubChunkInstance subChunkInstance,
            BlockPaletteHandle biomeBlockPaletteHandle,
            BlockPaletteHandle blockPaletteHandle,
            BlockPaletteHandle rotationBlockPaletteHandle,
            int xyz,
            Direction3Vector direction3Vector,
            BiomeHandle biomeHandle,
            BlockHandle blockHandle,
            QuadPacketInstance quadPacketInstance,
            BitSet accumulatedBatch,
            BitSet batchReturn,
            Color vertColorAccumulator) {

        if (subChunkInstance.isLiquidStable() && direction3Vector != Direction3Vector.UP
                && !isOpenFall(chunkInstance, subChunkInstance, xyz, direction3Vector))
            return false;

        if (!hasExposedFace(chunkInstance, subChunkInstance, xyz, direction3Vector, blockHandle))
            return false;

        assembleQuad(
                chunkInstance,
                subChunkInstance,
                biomeBlockPaletteHandle,
                blockPaletteHandle,
                xyz,
                direction3Vector,
                biomeHandle,
                blockHandle,
                quadPacketInstance,
                accumulatedBatch,
                batchReturn);

        return true;
    }

    // Greedy Expansion \\

    private void assembleQuad(
            ChunkInstance chunkInstance,
            SubChunkInstance subChunkInstance,
            BlockPaletteHandle biomeBlockPaletteHandle,
            BlockPaletteHandle blockPaletteHandle,
            int xyz,
            Direction3Vector direction3Vector,
            BiomeHandle biomeHandle,
            BlockHandle blockHandle,
            QuadPacketInstance quadPacketInstance,
            BitSet accumulatedBatch,
            BitSet batchReturn) {

        short level = resolveLevel(chunkInstance, subChunkInstance, xyz, direction3Vector, blockHandle);
        boolean tidal = subChunkInstance.isLiquidTidal(xyz);
        byte flow = resolveFlow(chunkInstance, subChunkInstance, xyz, direction3Vector, blockHandle);
        int fall = resolveFall(chunkInstance, subChunkInstance, xyz, direction3Vector, blockHandle, flow);
        boolean tidalSurface = tidal
                && isBeneathOpenSurface(chunkInstance, subChunkInstance, xyz, blockHandle);

        byte sizeA = 1;
        byte sizeB = 1;

        Direction3Vector tangentA = Direction3Vector.getTangentA(direction3Vector);
        Direction3Vector tangentB = Direction3Vector.getTangentB(direction3Vector);

        while (tryExpand(
                chunkInstance, subChunkInstance, biomeBlockPaletteHandle, blockPaletteHandle,
                xyz, direction3Vector, tangentA, tangentB, sizeA, sizeB,
                level, tidal, flow, fall, biomeHandle, blockHandle, accumulatedBatch, batchReturn)) {
            accumulatedBatch.or(batchReturn);
            sizeA++;
        }

        while (tryExpand(
                chunkInstance, subChunkInstance, biomeBlockPaletteHandle, blockPaletteHandle,
                xyz, direction3Vector, tangentB, tangentA, sizeB, sizeA,
                level, tidal, flow, fall, biomeHandle, blockHandle, accumulatedBatch, batchReturn)) {
            accumulatedBatch.or(batchReturn);
            sizeB++;
        }

        if (flow == WorldSetting.LIQUID_FLOW_CHURN)
            recordFoot(chunkInstance, subChunkInstance, xyz, sizeA, sizeB, fall, blockHandle);

        finalizeFace(quadPacketInstance, subChunkInstance, xyz, sizeA, sizeB, direction3Vector, blockHandle,
                level, tidalSurface, flow, fall);
    }

    private boolean tryExpand(
            ChunkInstance chunkInstance,
            SubChunkInstance subChunkInstance,
            BlockPaletteHandle biomeBlockPaletteHandle,
            BlockPaletteHandle blockPaletteHandle,
            int xyz,
            Direction3Vector direction3Vector,
            Direction3Vector expandDirection,
            Direction3Vector tangentDirection,
            int currentSize,
            int tangentSize,
            short level,
            boolean tidal,
            byte flow,
            int fall,
            BiomeHandle biomeHandle,
            BlockHandle blockHandle,
            BitSet accumulatedBatch,
            BitSet batchReturn) {

        if (currentSize >= EngineSetting.CHUNK_SIZE)
            return false;

        int nextXYZ = ChunkCoordinateUtility.getNeighborWithOffset(xyz, expandDirection, currentSize);

        if (nextXYZ == -1)
            return false;

        for (int i = 0; i < tangentSize; i++) {

            int checkXYZ = ChunkCoordinateUtility.getNeighborWithOffset(nextXYZ, tangentDirection, i);

            if (checkXYZ == -1)
                return false;

            short comparativeBiomeID = biomeBlockPaletteHandle.getBlock(checkXYZ);
            BiomeHandle comparativeBiomeHandle = biomeManager.getBiomeHandleFromBiomeID(comparativeBiomeID);
            short comparativeBlockID = blockPaletteHandle.getBlock(checkXYZ);

            if (comparativeBlockID != blockHandle.getBlockID() ||
                    comparativeBiomeHandle != biomeHandle ||
                    subChunkInstance.isLiquidTidal(checkXYZ) != tidal ||
                    accumulatedBatch.get(ChunkCoordinateUtility.getIndex(checkXYZ)) ||
                    resolveLevel(chunkInstance, subChunkInstance, checkXYZ, direction3Vector, blockHandle) != level ||
                    !hasExposedFace(chunkInstance, subChunkInstance, checkXYZ, direction3Vector, blockHandle) ||
                    (subChunkInstance.isLiquidStable() && direction3Vector != Direction3Vector.UP
                            && !isOpenFall(chunkInstance, subChunkInstance, checkXYZ, direction3Vector))) {
                batchReturn.clear();
                return false;
            }

            byte comparativeFlow = resolveFlow(
                    chunkInstance, subChunkInstance, checkXYZ, direction3Vector, blockHandle);

            if (comparativeFlow != flow
                    || resolveFall(chunkInstance, subChunkInstance, checkXYZ, direction3Vector, blockHandle, flow)
                            != fall) {
                batchReturn.clear();
                return false;
            }

            batchReturn.set(ChunkCoordinateUtility.getIndex(checkXYZ));
        }

        return true;
    }

    // Flow \\

    private byte resolveFlow(
            ChunkInstance chunkInstance,
            SubChunkInstance subChunkInstance,
            int xyz,
            Direction3Vector direction3Vector,
            BlockHandle blockHandle) {

        if (isLateral(direction3Vector))
            return isPouring(chunkInstance, subChunkInstance, xyz, direction3Vector, blockHandle)
                    ? WorldSetting.LIQUID_FLOW_FALL
                    : WorldSetting.LIQUID_FLOW_STILL;

        if (direction3Vector != Direction3Vector.UP)
            return WorldSetting.LIQUID_FLOW_STILL;

        if (resolvePourSide(chunkInstance, subChunkInstance, xyz, blockHandle) != null)
            return WorldSetting.LIQUID_FLOW_CHURN;

        GenerationCacheStruct generationCacheStruct = chunkInstance.getTerrainCache();

        if (!generationCacheStruct.isValidFor(chunkInstance.getCoordinate()))
            return WorldSetting.LIQUID_FLOW_STILL;

        return generationCacheStruct.getFlow(Coordinate3Int.unpackZ(xyz) * EngineSetting.CHUNK_SIZE
                + Coordinate3Int.unpackX(xyz));
    }

    private Direction3Vector resolvePourSide(
            ChunkInstance chunkInstance,
            SubChunkInstance subChunkInstance,
            int xyz,
            BlockHandle blockHandle) {

        SubChunkInstance aboveSubChunkInstance = getComparativeSubChunkInstance(
                chunkInstance, subChunkInstance, xyz, Direction3Vector.UP);

        if (aboveSubChunkInstance == null || aboveSubChunkInstance == ERROR)
            return null;

        int aboveXYZ = ChunkCoordinateUtility.getNeighborAndWrap(xyz, Direction3Vector.UP);

        for (Direction3Vector lateral : Direction3Vector.LATERAL)
            if (isLiquidBeside(chunkInstance, aboveSubChunkInstance, aboveXYZ, lateral, blockHandle))
                return lateral;

        return null;
    }

    private boolean isLiquidBeside(
            ChunkInstance chunkInstance,
            SubChunkInstance subChunkInstance,
            int xyz,
            Direction3Vector lateral,
            BlockHandle blockHandle) {

        SubChunkInstance besideSubChunkInstance = getComparativeSubChunkInstance(
                chunkInstance, subChunkInstance, xyz, lateral);

        return besideSubChunkInstance != null && besideSubChunkInstance != ERROR
                && besideSubChunkInstance.getBlock(ChunkCoordinateUtility.getNeighborAndWrap(xyz, lateral))
                        == blockHandle.getBlockID();
    }

    // Fall \\

    private short resolveLevel(
            ChunkInstance chunkInstance,
            SubChunkInstance subChunkInstance,
            int xyz,
            Direction3Vector direction3Vector,
            BlockHandle blockHandle) {

        if (isLateral(direction3Vector) && !isBeneathOpenSurface(chunkInstance, subChunkInstance, xyz, blockHandle))
            return WorldSetting.LIQUID_LEVEL_MAX;

        return subChunkInstance.getLiquidLevel(xyz);
    }

    private int resolveFall(
            ChunkInstance chunkInstance,
            SubChunkInstance subChunkInstance,
            int xyz,
            Direction3Vector direction3Vector,
            BlockHandle blockHandle,
            byte flow) {

        if (flow == WorldSetting.LIQUID_FLOW_FALL)
            return resolveLipY(chunkInstance, subChunkInstance, xyz, direction3Vector, blockHandle);

        if (flow != WorldSetting.LIQUID_FLOW_CHURN)
            return 0;

        Direction3Vector side = resolvePourSide(chunkInstance, subChunkInstance, xyz, blockHandle);

        return side == null ? 0 : resolveDrop(chunkInstance, subChunkInstance, xyz, side, blockHandle);
    }

    private int resolveLipY(
            ChunkInstance chunkInstance,
            SubChunkInstance subChunkInstance,
            int xyz,
            Direction3Vector direction3Vector,
            BlockHandle blockHandle) {

        SubChunkInstance cellSubChunkInstance = subChunkInstance;
        int cellXYZ = xyz;
        int lipY = resolveTotalY(subChunkInstance, xyz) + 1;

        for (int climbed = 0; climbed < WorldSetting.LIQUID_FALL_MAX_BLOCKS; climbed++) {

            SubChunkInstance aboveSubChunkInstance = getComparativeSubChunkInstance(
                    chunkInstance, cellSubChunkInstance, cellXYZ, Direction3Vector.UP);

            if (aboveSubChunkInstance == null || aboveSubChunkInstance == ERROR)
                break;

            int aboveXYZ = ChunkCoordinateUtility.getNeighborAndWrap(cellXYZ, Direction3Vector.UP);

            if (aboveSubChunkInstance.getBlock(aboveXYZ) != blockHandle.getBlockID()
                    || !isPouring(chunkInstance, aboveSubChunkInstance, aboveXYZ, direction3Vector, blockHandle))
                break;

            cellSubChunkInstance = aboveSubChunkInstance;
            cellXYZ = aboveXYZ;
            lipY++;
        }

        return lipY;
    }

    private int resolveDrop(
            ChunkInstance chunkInstance,
            SubChunkInstance subChunkInstance,
            int xyz,
            Direction3Vector side,
            BlockHandle blockHandle) {

        SubChunkInstance cellSubChunkInstance = subChunkInstance;
        int cellXYZ = xyz;
        int drop = 0;

        while (drop < WorldSetting.LIQUID_FALL_MAX_BLOCKS) {

            SubChunkInstance aboveSubChunkInstance = getComparativeSubChunkInstance(
                    chunkInstance, cellSubChunkInstance, cellXYZ, Direction3Vector.UP);

            if (aboveSubChunkInstance == null || aboveSubChunkInstance == ERROR)
                break;

            int aboveXYZ = ChunkCoordinateUtility.getNeighborAndWrap(cellXYZ, Direction3Vector.UP);

            if (aboveSubChunkInstance.getBlock(aboveXYZ) == blockHandle.getBlockID()
                    || !isLiquidBeside(chunkInstance, aboveSubChunkInstance, aboveXYZ, side, blockHandle))
                break;

            cellSubChunkInstance = aboveSubChunkInstance;
            cellXYZ = aboveXYZ;
            drop++;
        }

        return LiquidFlowUtility.clampDrop(drop);
    }

    private void recordFoot(
            ChunkInstance chunkInstance,
            SubChunkInstance subChunkInstance,
            int xyz,
            byte sizeA,
            byte sizeB,
            int drop,
            BlockHandle blockHandle) {

        Direction3Vector side = resolvePourSide(chunkInstance, subChunkInstance, xyz, blockHandle);

        if (side == null)
            return;

        subChunkInstance.getLiquidFalls().add(LiquidFlowUtility.packFoot(
                Coordinate3Int.unpackX(xyz),
                Coordinate3Int.unpackY(xyz),
                Coordinate3Int.unpackZ(xyz),
                sizeA,
                sizeB,
                drop,
                side.index));
    }

    private int resolveTotalY(SubChunkInstance subChunkInstance, int xyz) {
        return (int) subChunkInstance.getCoordinate() * EngineSetting.CHUNK_SIZE + Coordinate3Int.unpackY(xyz);
    }

    // Face Exposure \\

    private boolean hasExposedFace(
            ChunkInstance chunkInstance,
            SubChunkInstance subChunkInstance,
            int xyz,
            Direction3Vector direction3Vector,
            BlockHandle blockHandle) {

        SubChunkInstance comparativeSubChunkInstance = getComparativeSubChunkInstance(
                chunkInstance, subChunkInstance, xyz, direction3Vector);

        if (comparativeSubChunkInstance == ERROR)
            return false;

        if (comparativeSubChunkInstance == null) {
            byte subY = (byte) subChunkInstance.getCoordinate();
            return (direction3Vector == Direction3Vector.DOWN && subY == 0)
                    || (direction3Vector == Direction3Vector.UP && subY == EngineSetting.WORLD_HEIGHT - 1);
        }

        int comparativeXYZ = ChunkCoordinateUtility.getNeighborAndWrap(xyz, direction3Vector);
        short comparativeBlockID = comparativeSubChunkInstance.getBlockPaletteHandle().getBlock(comparativeXYZ);

        if (comparativeBlockID == blockHandle.getBlockID())
            return isLateral(direction3Vector)
                    && comparativeSubChunkInstance.getLiquidLevel(comparativeXYZ)
                            < subChunkInstance.getLiquidLevel(xyz);

        BlockHandle comparativeBlockHandle = blockManager.getBlockHandleFromBlockID(comparativeBlockID);

        if (SubBlockUtility.isSubdivided(comparativeSubChunkInstance.getSubBlockMask(comparativeXYZ)))
            return true;

        return comparativeBlockHandle.getGeometry() != DynamicGeometryType.FULL;
    }

    private boolean isBeneathOpenSurface(
            ChunkInstance chunkInstance,
            SubChunkInstance subChunkInstance,
            int xyz,
            BlockHandle blockHandle) {

        SubChunkInstance aboveSubChunkInstance = getComparativeSubChunkInstance(
                chunkInstance, subChunkInstance, xyz, Direction3Vector.UP);

        if (aboveSubChunkInstance == null)
            return true;

        int aboveXYZ = ChunkCoordinateUtility.getNeighborAndWrap(xyz, Direction3Vector.UP);

        return aboveSubChunkInstance.getBlock(aboveXYZ) != blockHandle.getBlockID();
    }

    private boolean isOpenFall(
            ChunkInstance chunkInstance,
            SubChunkInstance subChunkInstance,
            int xyz,
            Direction3Vector direction3Vector) {

        if (!isLateral(direction3Vector) || subChunkInstance.isLiquidTidal(xyz))
            return false;

        SubChunkInstance comparativeSubChunkInstance = getComparativeSubChunkInstance(
                chunkInstance, subChunkInstance, xyz, direction3Vector);

        if (comparativeSubChunkInstance == null || comparativeSubChunkInstance == ERROR)
            return false;

        int comparativeXYZ = ChunkCoordinateUtility.getNeighborAndWrap(xyz, direction3Vector);

        return !SubBlockUtility.isSubdivided(comparativeSubChunkInstance.getSubBlockMask(comparativeXYZ))
                && blockManager.getBlockHandleFromBlockID(comparativeSubChunkInstance.getBlock(comparativeXYZ))
                        .getGeometry() == DynamicGeometryType.NONE;
    }

    private boolean isPouring(
            ChunkInstance chunkInstance,
            SubChunkInstance subChunkInstance,
            int xyz,
            Direction3Vector direction3Vector,
            BlockHandle blockHandle) {

        if (isOpenFall(chunkInstance, subChunkInstance, xyz, direction3Vector))
            return true;

        SubChunkInstance comparativeSubChunkInstance = getComparativeSubChunkInstance(
                chunkInstance, subChunkInstance, xyz, direction3Vector);

        if (comparativeSubChunkInstance == null || comparativeSubChunkInstance == ERROR)
            return false;

        int comparativeXYZ = ChunkCoordinateUtility.getNeighborAndWrap(xyz, direction3Vector);

        return comparativeSubChunkInstance.getBlock(comparativeXYZ) == blockHandle.getBlockID()
                && comparativeSubChunkInstance.getLiquidLevel(comparativeXYZ) < subChunkInstance.getLiquidLevel(xyz);
    }

    private boolean isLateral(Direction3Vector direction3Vector) {
        return direction3Vector != Direction3Vector.UP && direction3Vector != Direction3Vector.DOWN;
    }

    private SubChunkInstance getComparativeSubChunkInstance(
            ChunkInstance chunkInstance,
            SubChunkInstance subChunkInstance,
            int xyz,
            Direction3Vector direction3Vector) {

        if (!ChunkCoordinateUtility.isAtEdge(xyz, direction3Vector))
            return subChunkInstance;

        byte subChunkCoordinate = (byte) subChunkInstance.getCoordinate();

        if (direction3Vector == Direction3Vector.UP || direction3Vector == Direction3Vector.DOWN) {
            byte comparativeSubChunkCoordinate = (byte) (subChunkCoordinate + direction3Vector.y);

            if (comparativeSubChunkCoordinate >= 0 && comparativeSubChunkCoordinate < EngineSetting.WORLD_HEIGHT)
                return chunkInstance.getSubChunk(comparativeSubChunkCoordinate);
            else
                return null;
        }

        Direction2Vector direction2Vector = direction3Vector.to2D();
        ChunkNeighborHandle chunkNeighborHandle = chunkInstance.getChunkNeighbors();
        ChunkInstance neighborChunkInstance = chunkNeighborHandle.getBuildNeighborChunk(direction2Vector.index);

        if (neighborChunkInstance == null)
            return ERROR;

        SubChunkInstance comparativeSubChunkInstance = neighborChunkInstance.getSubChunk(subChunkCoordinate);

        if (comparativeSubChunkInstance == null)
            return ERROR;

        return comparativeSubChunkInstance;
    }

    // Face Finalization \\

    private void finalizeFace(
            QuadPacketInstance quadPacketInstance,
            SubChunkInstance subChunkInstance,
            int xyz,
            byte sizeA,
            byte sizeB,
            Direction3Vector direction3Vector,
            BlockHandle blockHandle,
            short level,
            boolean tidalSurface,
            byte flow,
            int fall) {

        int vertXYZ = ChunkCoordinateUtility.convertToVertSpace(xyz, direction3Vector);
        IntArrayList records = quadPacketInstance.getRecords(blockHandle.getMaterialID(),
                GeometrySetting.QUAD_RECORD_LIQUID_INTS);

        records.add(QuadRecordUtility.packPosition(
                Coordinate3Int.unpackX(vertXYZ) * EngineSetting.SUB_BLOCK_DIVISIONS,
                Coordinate3Int.unpackY(vertXYZ) * EngineSetting.SUB_BLOCK_DIVISIONS,
                Coordinate3Int.unpackZ(vertXYZ) * EngineSetting.SUB_BLOCK_DIVISIONS));

        int recordFall = flow == WorldSetting.LIQUID_FLOW_FALL
                ? Math.min(Math.max(fall - resolveTotalY(subChunkInstance, xyz) - sizeB, 0),
                        WorldSetting.LIQUID_FALL_MAX_BLOCKS)
                : fall;

        records.add(QuadRecordUtility.packLiquid(
                direction3Vector.index, sizeA, sizeB, level, tidalSurface, flow, recordFall));
    }
}
