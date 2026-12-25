package application.bootstrap.geometrypipeline.dynamicgeometrymanager;

import application.bootstrap.contentpipeline.content.ContentHandle;
import application.bootstrap.contentpipeline.contentmanager.ContentManager;
import application.bootstrap.contentpipeline.util.ContentUtility;
import application.bootstrap.geometrypipeline.GeometrySetting;
import application.bootstrap.geometrypipeline.dynamicgeometry.SubCellGridStruct;
import application.bootstrap.geometrypipeline.dynamicgeometrymanager.util.VertBlockNeighbor3Vector;
import application.bootstrap.geometrypipeline.quadpacket.QuadPacketInstance;
import application.bootstrap.geometrypipeline.quadpacket.QuadRecordUtility;
import application.bootstrap.shaderpipeline.texture.TextureHandle;
import application.bootstrap.shaderpipeline.texture.TextureTileSetStruct;
import application.bootstrap.shaderpipeline.texturemanager.TextureManager;
import application.bootstrap.worldpipeline.WorldSetting;
import application.bootstrap.worldpipeline.biome.BiomeHandle;
import application.bootstrap.worldpipeline.block.BlockHandle;
import application.bootstrap.worldpipeline.block.BlockPaletteHandle;
import application.bootstrap.worldpipeline.block.BlockRotationType;
import application.bootstrap.worldpipeline.covering.CoveringHandle;
import application.bootstrap.worldpipeline.coveringmanager.CoveringManager;
import application.bootstrap.worldpipeline.subchunk.SubChunkInstance;
import application.bootstrap.worldpipeline.util.CoverageUtility;
import engine.graphics.color.Color;
import engine.root.BranchPackage;
import engine.root.EngineSetting;
import engine.util.mathematics.extras.Direction3Vector;
import it.unimi.dsi.fastutil.ints.IntArrayList;

class SurfaceEmissionBranch extends BranchPackage {

    /*
     * Turns one merged solid quad into its packed record at either
     * resolution: its origin, the face, extents, flags and the content its
     * block holds, with its amount, in one meta word, the coverage word
     * beside the tile's ID, then its four corner tints and the column codes
     * along each edge as 24-bit words, so the surface shader rebuilds its corners and
     * the sub-cells around any vertex exactly as neighboring quads do. The
     * coverage word carries the cell's covering and level on an upper face,
     * on an upright face only when the covering has side tiles, and never on
     * a lower face; a content shows on every face of the block holding it.
     * An upper face open to the sky carries the sky bit, the ground snow lies
     * on. resolveCoverageWord(), resolveContent() and resolveSkyBit() are the
     * definitions both merge passes compare, so a merged quad never spans two
     * coverages, two contents or a roof's edge. Every value is a local, so builder threads emit through it at
     * once.
     */

    // Internal
    private TextureManager textureManager;
    private DynamicGeometryManager dynamicGeometryManager;
    private CoveringManager coveringManager;
    private ContentManager contentManager;
    private SubCellSampleBranch subCellSampleBranch;

    // Settings
    private int divisions;
    private int edgeBitsPerCell;
    private int edgeCellMask;
    private int edgeWordBits;
    private int edgeWordMask;
    private int faceBits;
    private int encodedFaceShift;
    private int encodedFaceMask;
    private int sizeMask;
    private int sizeAShift;
    private int sizeBShift;
    private int naturalShift;
    private int edgeUnitShift;
    private int contentShift;
    private int tileShift;
    private int skyBitMask;

    // Internal \\

    @Override
    protected void create() {

        // Settings
        this.divisions = EngineSetting.SUB_BLOCK_DIVISIONS;
        this.edgeBitsPerCell = GeometrySetting.GEOMETRY_EDGE_BITS_PER_CELL;
        this.edgeCellMask = (1 << edgeBitsPerCell) - 1;
        this.edgeWordBits = edgeBitsPerCell * GeometrySetting.GEOMETRY_EDGE_CELLS_PER_WORD;
        this.edgeWordMask = (1 << edgeWordBits) - 1;
        this.faceBits = GeometrySetting.GEOMETRY_META_FACE_BITS;
        this.encodedFaceShift = GeometrySetting.GEOMETRY_META_ENCODED_FACE_SHIFT;
        this.encodedFaceMask = (1 << GeometrySetting.GEOMETRY_META_ENCODED_FACE_BITS) - 1;
        this.sizeMask = (1 << GeometrySetting.GEOMETRY_META_SIZE_BITS) - 1;
        this.sizeAShift = GeometrySetting.GEOMETRY_META_SIZE_A_SHIFT;
        this.sizeBShift = GeometrySetting.GEOMETRY_META_SIZE_B_SHIFT;
        this.naturalShift = GeometrySetting.GEOMETRY_META_NATURAL_SHIFT;
        this.edgeUnitShift = GeometrySetting.GEOMETRY_META_EDGE_UNIT_SHIFT;
        this.contentShift = GeometrySetting.GEOMETRY_META_CONTENT_SHIFT;
        this.tileShift = GeometrySetting.QUAD_RECORD_TILE_SHIFT;
        this.skyBitMask = 1 << GeometrySetting.QUAD_RECORD_SKY_SHIFT;
    }

    @Override
    protected void get() {

        // Internal
        this.textureManager = get(TextureManager.class);
        this.dynamicGeometryManager = get(DynamicGeometryManager.class);
        this.subCellSampleBranch = get(SubCellSampleBranch.class);
    }

    @Override
    protected void start() {

        this.coveringManager = dynamicGeometryManager.getCoveringManager();
        this.contentManager = dynamicGeometryManager.getContentManager();
    }

    // Emission \\

    void emitQuad(
            SubCellGridStruct subCellGridStruct,
            SubChunkInstance subChunkInstance,
            BlockPaletteHandle rotationBlockPaletteHandle,
            QuadPacketInstance quadPacketInstance,
            Color vertColorAccumulator,
            int originSubX, int originSubY, int originSubZ,
            int sizeA, int sizeB,
            int cellsPerEntry,
            Direction3Vector faceDirection,
            BiomeHandle biomeHandle,
            BlockHandle blockHandle) {

        Direction3Vector tangentA = Direction3Vector.getTangentA(faceDirection);
        Direction3Vector tangentB = Direction3Vector.getTangentB(faceDirection);
        Direction3Vector oppositeA = Direction3Vector.getOpposite(tangentA);
        Direction3Vector oppositeB = Direction3Vector.getOpposite(tangentB);

        // Vertex corners in sub-cell units
        int vert0X = originSubX + (faceDirection.positive ? faceDirection.x : 0);
        int vert0Y = originSubY + (faceDirection.positive ? faceDirection.y : 0);
        int vert0Z = originSubZ + (faceDirection.positive ? faceDirection.z : 0);

        int vert1X = vert0X + tangentA.x * sizeA;
        int vert1Y = vert0Y + tangentA.y * sizeA;
        int vert1Z = vert0Z + tangentA.z * sizeA;

        int vert2X = vert1X + tangentB.x * sizeB;
        int vert2Y = vert1Y + tangentB.y * sizeB;
        int vert2Z = vert1Z + tangentB.z * sizeB;

        int vert3X = vert0X + tangentB.x * sizeB;
        int vert3Y = vert0Y + tangentB.y * sizeB;
        int vert3Z = vert0Z + tangentB.z * sizeB;

        int vert0Color = resolveVertColor(subCellGridStruct, vert0X, vert0Y, vert0Z,
                biomeHandle, vertColorAccumulator);
        int vert1Color = resolveVertColor(subCellGridStruct, vert1X, vert1Y, vert1Z,
                biomeHandle, vertColorAccumulator);
        int vert2Color = resolveVertColor(subCellGridStruct, vert2X, vert2Y, vert2Z,
                biomeHandle, vertColorAccumulator);
        int vert3Color = resolveVertColor(subCellGridStruct, vert3X, vert3Y, vert3Z,
                biomeHandle, vertColorAccumulator);

        int cellXYZ = subCellSampleBranch.toCellXYZ(originSubX, originSubY, originSubZ);
        short baseOrientation = rotationBlockPaletteHandle.getBlock(cellXYZ);
        int orientation = baseOrientation & EngineSetting.UNSIGNED_SHORT_MASK;
        int textureID = resolveTextureID(blockHandle, faceDirection, orientation);
        TextureHandle textureHandle = textureManager.getTextureHandleFromTileID(textureID);
        int encodedFace = resolveEncodedFace(blockHandle, faceDirection, orientation);
        int coverageWord = resolveCoverageWord(subChunkInstance, cellXYZ, faceDirection);
        short content = resolveContent(subChunkInstance, cellXYZ);
        int skyBit = resolveSkyBit(subCellGridStruct, originSubX, originSubY, originSubZ, faceDirection);

        // Edge columns
        int lastA = sizeA - 1;
        int lastB = sizeB - 1;

        long edgeA0 = buildEdgeCodes(subCellGridStruct, rotationBlockPaletteHandle,
                originSubX, originSubY, originSubZ,
                tangentB, sizeB, cellsPerEntry, faceDirection, oppositeA, blockHandle, baseOrientation);

        long edgeA1 = buildEdgeCodes(subCellGridStruct, rotationBlockPaletteHandle,
                originSubX + tangentA.x * lastA, originSubY + tangentA.y * lastA, originSubZ + tangentA.z * lastA,
                tangentB, sizeB, cellsPerEntry, faceDirection, tangentA, blockHandle, baseOrientation);

        long edgeB0 = buildEdgeCodes(subCellGridStruct, rotationBlockPaletteHandle,
                originSubX, originSubY, originSubZ,
                tangentA, sizeA, cellsPerEntry, faceDirection, oppositeB, blockHandle, baseOrientation);

        long edgeB1 = buildEdgeCodes(subCellGridStruct, rotationBlockPaletteHandle,
                originSubX + tangentB.x * lastB, originSubY + tangentB.y * lastB, originSubZ + tangentB.z * lastB,
                tangentA, sizeA, cellsPerEntry, faceDirection, tangentB, blockHandle, baseOrientation);

        int meta = (faceDirection.index & ((1 << faceBits) - 1))
                | ((encodedFace & encodedFaceMask) << encodedFaceShift)
                | ((lastA & sizeMask) << sizeAShift)
                | ((lastB & sizeMask) << sizeBShift)
                | ((blockHandle.isNatural() ? 1 : 0) << naturalShift)
                | ((cellsPerEntry == divisions ? 1 : 0) << edgeUnitShift)
                | ContentUtility.toMetaBits(content, contentShift);

        IntArrayList records = quadPacketInstance.getRecords(
                blockHandle.getMaterialID(), GeometrySetting.QUAD_RECORD_SOLID_INTS);

        addTiles(quadPacketInstance, textureHandle.getTileID(), subChunkInstance, cellXYZ, faceDirection, coverageWord,
                content);

        records.add(QuadRecordUtility.packPosition(originSubX, originSubY, originSubZ));
        records.add(meta);
        records.add(coverageWord | skyBit | (textureHandle.getTileID() << tileShift));
        QuadRecordUtility.addWords(records, vert0Color, vert1Color, vert2Color, vert3Color);
        QuadRecordUtility.addWords(records, toLowWord(edgeA0), toLowWord(edgeA1), toLowWord(edgeB0),
                toLowWord(edgeB1));
        QuadRecordUtility.addWords(records, toHighWord(edgeA0), toHighWord(edgeA1), toHighWord(edgeB0),
                toHighWord(edgeB1));
    }

    // Edge Classification \\

    private long buildEdgeCodes(
            SubCellGridStruct subCellGridStruct,
            BlockPaletteHandle rotationBlockPaletteHandle,
            int originSubX, int originSubY, int originSubZ,
            Direction3Vector runDirection,
            int runLength,
            int cellsPerEntry,
            Direction3Vector faceDirection,
            Direction3Vector sideDirection,
            BlockHandle blockHandle,
            short baseOrientation) {

        int entryCount = runLength / cellsPerEntry;
        long codes = 0L;

        for (int entry = -1; entry <= entryCount; entry++) {

            int offset;

            if (entry < 0)
                offset = -1;
            else if (entry < entryCount)
                offset = entry * cellsPerEntry;
            else
                offset = runLength;

            int code = subCellSampleBranch.classifyColumn(
                    subCellGridStruct,
                    rotationBlockPaletteHandle,
                    originSubX + runDirection.x * offset,
                    originSubY + runDirection.y * offset,
                    originSubZ + runDirection.z * offset,
                    faceDirection,
                    sideDirection,
                    blockHandle,
                    baseOrientation);

            codes |= (long) (code & edgeCellMask) << ((entry + 1) * edgeBitsPerCell);
        }

        return codes;
    }

    private int toLowWord(long codes) {
        return (int) (codes & edgeWordMask);
    }

    private int toHighWord(long codes) {
        return (int) ((codes >>> edgeWordBits) & edgeWordMask);
    }

    // Texture \\

    private int resolveTextureID(BlockHandle blockHandle, Direction3Vector worldFace, int orientation) {

        BlockRotationType rotationType = blockHandle.getRotationType();

        if (rotationType == BlockRotationType.NONE || rotationType == BlockRotationType.NATURAL_FULL)
            return blockHandle.getTextureForFace(worldFace);

        Direction3Vector textureFace = Direction3Vector.VALUES[Direction3Vector.getEncodedFace(orientation, worldFace)
                / WorldSetting.ENCODED_FACE_SPIN_COUNT];

        return blockHandle.getTextureForFace(textureFace);
    }

    private int resolveEncodedFace(BlockHandle blockHandle, Direction3Vector worldFace, int orientation) {

        BlockRotationType rotationType = blockHandle.getRotationType();

        if (rotationType == BlockRotationType.NONE)
            return worldFace.ordinal() * WorldSetting.ENCODED_FACE_SPIN_COUNT;

        if (rotationType == BlockRotationType.NATURAL_FULL) {
            if (worldFace == Direction3Vector.UP || worldFace == Direction3Vector.DOWN)
                return WorldSetting.ENCODED_FACE_NATURAL_FULL_OFFSET + worldFace.ordinal();
            else
                return worldFace.ordinal() * WorldSetting.ENCODED_FACE_SPIN_COUNT;
        }

        return Direction3Vector.getEncodedFace(orientation, worldFace);
    }

    // Tiles \\

    private void addTiles(
            QuadPacketInstance quadPacketInstance,
            int tileID,
            SubChunkInstance subChunkInstance,
            int cellXYZ,
            Direction3Vector faceDirection,
            int coverageWord,
            short content) {

        TextureTileSetStruct textureTileSetStruct = quadPacketInstance.getTiles();

        textureTileSetStruct.add(tileID);

        ContentHandle contentHandle = contentManager.getContentHandleFromContent(content);

        if (contentHandle != null)
            textureTileSetStruct.add(contentHandle.getTileID());

        if (coverageWord == WorldSetting.COVERAGE_NONE)
            return;

        CoveringHandle coveringHandle = coveringManager.getCoveringHandleFromCoverage(
                subChunkInstance.getCoverage(cellXYZ));

        textureTileSetStruct.add(faceDirection == Direction3Vector.UP
                ? coveringHandle.getTopTileID()
                : coveringHandle.getSideTileID());
    }

    // Coverage \\

    int resolveCoverageWord(SubChunkInstance subChunkInstance, int cellXYZ, Direction3Vector faceDirection) {

        short coverage = subChunkInstance.getCoverage(cellXYZ);

        if (!CoverageUtility.isCovered(coverage) || faceDirection == Direction3Vector.DOWN)
            return WorldSetting.COVERAGE_NONE;

        if (faceDirection == Direction3Vector.UP)
            return CoverageUtility.toVertexWord(coverage, false);

        if (!coveringManager.getCoveringHandleFromCoverage(coverage).hasSide())
            return WorldSetting.COVERAGE_NONE;

        return CoverageUtility.toVertexWord(coverage, true);
    }

    // Sky \\

    int resolveSkyBit(
            SubCellGridStruct subCellGridStruct,
            int subX, int subY, int subZ,
            Direction3Vector faceDirection) {
        return faceDirection == Direction3Vector.UP
                && subCellSampleBranch.isSkyOpen(subCellGridStruct, subX, subY + 1, subZ) ? skyBitMask : 0;
    }

    // Content \\

    short resolveContent(SubChunkInstance subChunkInstance, int cellXYZ) {
        return subChunkInstance.getContent(cellXYZ);
    }

    // Vertex Color \\

    private int resolveVertColor(
            SubCellGridStruct subCellGridStruct,
            int vertSubX, int vertSubY, int vertSubZ,
            BiomeHandle biomeHandle,
            Color vertColorAccumulator) {

        vertColorAccumulator.set(0f, 0f, 0f, 1f);

        Color fallbackColor = biomeHandle.getBiomeColor();
        int sampleCount = 0;

        int lowX = Math.floorDiv(vertSubX, divisions);
        int lowY = Math.floorDiv(vertSubY, divisions);
        int lowZ = Math.floorDiv(vertSubZ, divisions);
        int highX = Math.floorDiv(vertSubX + divisions - 1, divisions);
        int highY = Math.floorDiv(vertSubY + divisions - 1, divisions);
        int highZ = Math.floorDiv(vertSubZ + divisions - 1, divisions);

        for (int vertY = lowY; vertY <= highY; vertY++)
            for (int vertZ = lowZ; vertZ <= highZ; vertZ++)
                for (int vertX = lowX; vertX <= highX; vertX++)
                    for (VertBlockNeighbor3Vector neighbor : VertBlockNeighbor3Vector.VALUES) {

                        int index = subCellGridStruct.toIndex(vertX + neighbor.x, vertY + neighbor.y,
                                vertZ + neighbor.z);

                        if (subCellGridStruct.hasBiome(index)) {
                            vertColorAccumulator.r += subCellGridStruct.getBiomeRed(index);
                            vertColorAccumulator.g += subCellGridStruct.getBiomeGreen(index);
                            vertColorAccumulator.b += subCellGridStruct.getBiomeBlue(index);
                        } else {
                            vertColorAccumulator.r += fallbackColor.r;
                            vertColorAccumulator.g += fallbackColor.g;
                            vertColorAccumulator.b += fallbackColor.b;
                        }

                        sampleCount++;
                    }

        float scale = 1f / sampleCount;

        return packColor(
                vertColorAccumulator.r * scale,
                vertColorAccumulator.g * scale,
                vertColorAccumulator.b * scale);
    }

    private int packColor(float r, float g, float b) {

        int ir = Math.round(Math.min(Math.max(r, EngineSetting.COLOR_CHANNEL_MIN), EngineSetting.COLOR_CHANNEL_MAX)
                * EngineSetting.COLOR_CHANNEL_BYTE_MAX);
        int ig = Math.round(Math.min(Math.max(g, EngineSetting.COLOR_CHANNEL_MIN), EngineSetting.COLOR_CHANNEL_MAX)
                * EngineSetting.COLOR_CHANNEL_BYTE_MAX);
        int ib = Math.round(Math.min(Math.max(b, EngineSetting.COLOR_CHANNEL_MIN), EngineSetting.COLOR_CHANNEL_MAX)
                * EngineSetting.COLOR_CHANNEL_BYTE_MAX);

        return (ir << EngineSetting.PACKED_COLOR_RED_SHIFT) | (ig << EngineSetting.PACKED_COLOR_GREEN_SHIFT) | ib;
    }
}
