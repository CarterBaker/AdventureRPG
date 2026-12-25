package application.bootstrap.geometrypipeline.dynamicgeometrymanager;

import java.util.BitSet;

import application.bootstrap.geometrypipeline.GeometrySetting;
import application.bootstrap.geometrypipeline.dynamicgeometry.SubCellGridStruct;
import application.bootstrap.geometrypipeline.quadpacket.QuadPacketInstance;
import application.bootstrap.worldpipeline.biome.BiomeHandle;
import application.bootstrap.worldpipeline.biomemanager.BiomeManager;
import application.bootstrap.worldpipeline.block.BlockHandle;
import application.bootstrap.worldpipeline.block.BlockPaletteHandle;
import application.bootstrap.worldpipeline.blockmanager.BlockManager;
import application.bootstrap.worldpipeline.subchunk.SubChunkInstance;
import application.bootstrap.worldpipeline.util.SubBlockUtility;
import engine.graphics.color.Color;
import engine.root.BranchPackage;
import engine.root.EngineSetting;
import engine.util.mathematics.extras.Coordinate3Int;
import engine.util.mathematics.extras.Direction3Vector;

class PartialGeometryBranch extends BranchPackage {

    /*
     * Sub-block resolution pass. Owns every face of a subdivided block and
     * every whole-block face that is not block-simple, greedily merging
     * sub-faces of matching block, biome, orientation, coverage word, content
     * and openness to the sky within the subchunk and the merge extent limit.
     */

    // Internal
    private DynamicGeometryManager dynamicGeometryManager;
    private BiomeManager biomeManager;
    private BlockManager blockManager;
    private SubCellSampleBranch subCellSampleBranch;
    private SurfaceEmissionBranch surfaceEmissionBranch;

    // Settings
    private int divisions;
    private int subChunkSize;
    private int maxMergeExtent;

    // Internal \\

    @Override
    protected void create() {

        // Settings
        this.divisions = EngineSetting.SUB_BLOCK_DIVISIONS;
        this.subChunkSize = EngineSetting.CHUNK_SIZE * divisions;
        this.maxMergeExtent = GeometrySetting.GEOMETRY_MAX_MERGE_EXTENT;
    }

    @Override
    protected void get() {

        // Internal
        this.dynamicGeometryManager = get(DynamicGeometryManager.class);
        this.subCellSampleBranch = get(SubCellSampleBranch.class);
        this.surfaceEmissionBranch = get(SurfaceEmissionBranch.class);
    }

    @Override
    protected void start() {

        this.biomeManager = dynamicGeometryManager.getBiomeManager();
        this.blockManager = dynamicGeometryManager.getBlockManager();
    }

    // Build \\

    boolean assembleQuads(
            SubCellGridStruct subCellGridStruct,
            SubChunkInstance subChunkInstance,
            BlockPaletteHandle biomeBlockPaletteHandle,
            BlockPaletteHandle blockPaletteHandle,
            BlockPaletteHandle rotationBlockPaletteHandle,
            int xyz,
            Direction3Vector direction3Vector,
            BiomeHandle biomeHandle,
            BlockHandle blockHandle,
            QuadPacketInstance quadPacketInstance,
            BitSet subAccumulatedBatch,
            Color vertColorAccumulator) {

        int mask = blockPaletteHandle.getSubBlockMask(xyz);
        int cellX = Coordinate3Int.unpackX(xyz);
        int cellY = Coordinate3Int.unpackY(xyz);
        int cellZ = Coordinate3Int.unpackZ(xyz);

        boolean assembled = false;

        for (int octant = 0; octant < GeometrySetting.SUB_BLOCK_OCTANT_COUNT; octant++) {

            if (!SubBlockUtility.hasOctant(mask, octant))
                continue;

            int subX = cellX * divisions + SubBlockUtility.getOctantX(octant);
            int subY = cellY * divisions + SubBlockUtility.getOctantY(octant);
            int subZ = cellZ * divisions + SubBlockUtility.getOctantZ(octant);

            if (subAccumulatedBatch.get(getSubIndex(subX, subY, subZ)))
                continue;

            if (!subCellSampleBranch.hasSubFace(
                    subCellGridStruct, subX, subY, subZ, blockHandle, direction3Vector))
                continue;

            assembleQuad(
                    subCellGridStruct,
                    subChunkInstance,
                    biomeBlockPaletteHandle,
                    blockPaletteHandle,
                    rotationBlockPaletteHandle,
                    subX, subY, subZ,
                    direction3Vector,
                    biomeHandle,
                    blockHandle,
                    quadPacketInstance,
                    subAccumulatedBatch,
                    vertColorAccumulator);

            assembled = true;
        }

        return assembled;
    }

    // Merging \\

    private void assembleQuad(
            SubCellGridStruct subCellGridStruct,
            SubChunkInstance subChunkInstance,
            BlockPaletteHandle biomeBlockPaletteHandle,
            BlockPaletteHandle blockPaletteHandle,
            BlockPaletteHandle rotationBlockPaletteHandle,
            int subX, int subY, int subZ,
            Direction3Vector direction3Vector,
            BiomeHandle biomeHandle,
            BlockHandle blockHandle,
            QuadPacketInstance quadPacketInstance,
            BitSet subAccumulatedBatch,
            Color vertColorAccumulator) {

        int sizeA = 1;
        int sizeB = 1;

        Direction3Vector tangentA = Direction3Vector.getTangentA(direction3Vector);
        Direction3Vector tangentB = Direction3Vector.getTangentB(direction3Vector);

        int baseCellXYZ = subCellSampleBranch.toCellXYZ(subX, subY, subZ);
        short baseOrientation = rotationBlockPaletteHandle.getBlock(baseCellXYZ);
        int baseCoverageWord = surfaceEmissionBranch.resolveCoverageWord(
                subChunkInstance, baseCellXYZ, direction3Vector);
        short baseContent = surfaceEmissionBranch.resolveContent(subChunkInstance, baseCellXYZ);
        int baseSkyBit = surfaceEmissionBranch.resolveSkyBit(subCellGridStruct, subX, subY, subZ, direction3Vector);

        subAccumulatedBatch.set(getSubIndex(subX, subY, subZ));

        while (tryExpand(
                subCellGridStruct,
                subChunkInstance,
                biomeBlockPaletteHandle,
                blockPaletteHandle,
                rotationBlockPaletteHandle,
                subX, subY, subZ,
                direction3Vector,
                tangentA,
                tangentB,
                sizeA,
                sizeB,
                biomeHandle,
                blockHandle,
                baseOrientation,
                baseCoverageWord,
                baseContent,
                baseSkyBit,
                subAccumulatedBatch)) {
            markRow(subX, subY, subZ, tangentA, tangentB, sizeA, sizeB, subAccumulatedBatch);
            sizeA++;
        }

        while (tryExpand(
                subCellGridStruct,
                subChunkInstance,
                biomeBlockPaletteHandle,
                blockPaletteHandle,
                rotationBlockPaletteHandle,
                subX, subY, subZ,
                direction3Vector,
                tangentB,
                tangentA,
                sizeB,
                sizeA,
                biomeHandle,
                blockHandle,
                baseOrientation,
                baseCoverageWord,
                baseContent,
                baseSkyBit,
                subAccumulatedBatch)) {
            markRow(subX, subY, subZ, tangentB, tangentA, sizeB, sizeA, subAccumulatedBatch);
            sizeB++;
        }

        surfaceEmissionBranch.emitQuad(
                subCellGridStruct,
                subChunkInstance,
                rotationBlockPaletteHandle,
                quadPacketInstance,
                vertColorAccumulator,
                subX, subY, subZ,
                sizeA,
                sizeB,
                GeometrySetting.PARTIAL_CELLS_PER_EDGE_ENTRY,
                direction3Vector,
                biomeHandle,
                blockHandle);
    }

    private boolean tryExpand(
            SubCellGridStruct subCellGridStruct,
            SubChunkInstance subChunkInstance,
            BlockPaletteHandle biomeBlockPaletteHandle,
            BlockPaletteHandle blockPaletteHandle,
            BlockPaletteHandle rotationBlockPaletteHandle,
            int subX, int subY, int subZ,
            Direction3Vector direction3Vector,
            Direction3Vector expandDirection,
            Direction3Vector tangentDirection,
            int currentSize,
            int tangentSize,
            BiomeHandle biomeHandle,
            BlockHandle blockHandle,
            short baseOrientation,
            int baseCoverageWord,
            short baseContent,
            int baseSkyBit,
            BitSet subAccumulatedBatch) {

        if (currentSize >= maxMergeExtent)
            return false;

        boolean orientationSensitive = subCellSampleBranch.requiresOrientationMatch(blockHandle);

        for (int i = 0; i < tangentSize; i++) {

            int checkX = subX + expandDirection.x * currentSize + tangentDirection.x * i;
            int checkY = subY + expandDirection.y * currentSize + tangentDirection.y * i;
            int checkZ = subZ + expandDirection.z * currentSize + tangentDirection.z * i;

            if (!subCellSampleBranch.isInsideSubChunk(checkX, checkY, checkZ) || !canMerge(
                    subCellGridStruct,
                    subChunkInstance,
                    biomeBlockPaletteHandle,
                    blockPaletteHandle,
                    rotationBlockPaletteHandle,
                    checkX, checkY, checkZ,
                    direction3Vector,
                    biomeHandle,
                    blockHandle,
                    orientationSensitive,
                    baseOrientation,
                    baseCoverageWord,
                    baseContent,
                    baseSkyBit,
                    subAccumulatedBatch))
                return false;
        }

        return true;
    }

    private void markRow(
            int subX, int subY, int subZ,
            Direction3Vector expandDirection,
            Direction3Vector tangentDirection,
            int currentSize,
            int tangentSize,
            BitSet subAccumulatedBatch) {
        for (int i = 0; i < tangentSize; i++)
            subAccumulatedBatch.set(getSubIndex(
                    subX + expandDirection.x * currentSize + tangentDirection.x * i,
                    subY + expandDirection.y * currentSize + tangentDirection.y * i,
                    subZ + expandDirection.z * currentSize + tangentDirection.z * i));
    }

    private boolean canMerge(
            SubCellGridStruct subCellGridStruct,
            SubChunkInstance subChunkInstance,
            BlockPaletteHandle biomeBlockPaletteHandle,
            BlockPaletteHandle blockPaletteHandle,
            BlockPaletteHandle rotationBlockPaletteHandle,
            int checkX, int checkY, int checkZ,
            Direction3Vector direction3Vector,
            BiomeHandle biomeHandle,
            BlockHandle blockHandle,
            boolean orientationSensitive,
            short baseOrientation,
            int baseCoverageWord,
            short baseContent,
            int baseSkyBit,
            BitSet subAccumulatedBatch) {

        if (subAccumulatedBatch.get(getSubIndex(checkX, checkY, checkZ)))
            return false;

        int cellXYZ = subCellSampleBranch.toCellXYZ(checkX, checkY, checkZ);

        if (biomeManager.getBiomeHandleFromBiomeID(biomeBlockPaletteHandle.getBlock(cellXYZ)) != biomeHandle)
            return false;

        if (blockManager.getBlockHandleFromBlockID(blockPaletteHandle.getBlock(cellXYZ)) != blockHandle)
            return false;

        int mask = blockPaletteHandle.getSubBlockMask(cellXYZ);
        int octant = SubBlockUtility.getOctant(
                Math.floorMod(checkX, divisions),
                Math.floorMod(checkY, divisions),
                Math.floorMod(checkZ, divisions));

        if (!SubBlockUtility.hasOctant(mask, octant))
            return false;

        if (orientationSensitive && rotationBlockPaletteHandle.getBlock(cellXYZ) != baseOrientation)
            return false;

        if (surfaceEmissionBranch.resolveCoverageWord(subChunkInstance, cellXYZ, direction3Vector) != baseCoverageWord)
            return false;

        if (surfaceEmissionBranch.resolveContent(subChunkInstance, cellXYZ) != baseContent)
            return false;

        if (!subCellSampleBranch.hasSubFace(
                subCellGridStruct, checkX, checkY, checkZ, blockHandle, direction3Vector))
            return false;

        if (surfaceEmissionBranch.resolveSkyBit(subCellGridStruct, checkX, checkY, checkZ, direction3Vector)
                != baseSkyBit)
            return false;

        return SubBlockUtility.isSubdivided(mask) || !subCellSampleBranch.isBlockSimple(
                subCellGridStruct, cellXYZ, direction3Vector, blockHandle);
    }

    // Utility \\

    private int getSubIndex(int subX, int subY, int subZ) {
        return (subY * subChunkSize + subZ) * subChunkSize + subX;
    }
}
