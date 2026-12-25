package application.bootstrap.geometrypipeline.dynamicgeometrymanager;

import application.bootstrap.geometrypipeline.GeometrySetting;
import application.bootstrap.geometrypipeline.dynamicgeometry.SubCellGridStruct;
import application.bootstrap.worldpipeline.biome.BiomeHandle;
import application.bootstrap.worldpipeline.biomemanager.BiomeManager;
import application.bootstrap.worldpipeline.block.BlockHandle;
import application.bootstrap.worldpipeline.block.BlockPaletteHandle;
import application.bootstrap.worldpipeline.block.BlockRotationType;
import application.bootstrap.worldpipeline.blockmanager.BlockManager;
import application.bootstrap.worldpipeline.chunk.ChunkInstance;
import application.bootstrap.worldpipeline.subchunk.SubChunkInstance;
import application.bootstrap.worldpipeline.util.ColumnHeightUtility;
import application.bootstrap.worldpipeline.util.SubBlockUtility;
import engine.root.BranchPackage;
import engine.root.EngineSetting;
import engine.util.mathematics.extras.Coordinate3Int;
import engine.util.mathematics.extras.Direction2Vector;
import engine.util.mathematics.extras.Direction3Vector;

class SubCellSampleBranch extends BranchPackage {

    /*
     * Read-only sub-cell sampling shared by the solid geometry branches.
     * gather() resolves the subchunk being built and the one-cell shell
     * around it through its neighbors once, into the build's SubCellGridStruct,
     * treating unloaded space as null and out-of-world space as air; every
     * sample after that is one grid read. Classifies the columns beside a
     * quad edge for the surface shader, telling it too which of them stand
     * under a roof beside an upper face, and which end at the open sky above an
     * upright one, so snow is laid on the one and stands on the other's edge.
     * Decides when a block face can mesh at block resolution.
     */

    // Internal
    private DynamicGeometryManager dynamicGeometryManager;

    // Sources
    private BlockManager blockManager;
    private BiomeManager biomeManager;
    private BlockHandle airBlockHandle;
    private DynamicGeometryType airDynamicGeometryType;

    // Settings
    private int chunkSize;
    private int worldHeight;
    private int divisions;
    private int divisionShift;
    private int divisionMask;

    // Internal \\

    @Override
    protected void create() {

        // Settings
        this.chunkSize = EngineSetting.CHUNK_SIZE;
        this.worldHeight = EngineSetting.WORLD_HEIGHT;
        this.divisions = EngineSetting.SUB_BLOCK_DIVISIONS;
        this.divisionShift = Integer.numberOfTrailingZeros(divisions);
        this.divisionMask = divisions - 1;

        if (Integer.bitCount(divisions) != 1)
            throwException("Sub-block divisions must be a power of two to sample sub-cells by shift: " + divisions);
    }

    @Override
    protected void get() {

        // Internal
        this.dynamicGeometryManager = get(DynamicGeometryManager.class);
    }

    @Override
    protected void start() {

        // Sources
        this.blockManager = dynamicGeometryManager.getBlockManager();
        this.biomeManager = dynamicGeometryManager.getBiomeManager();
        this.airBlockHandle = dynamicGeometryManager.getAirBlockHandle();
        this.airDynamicGeometryType = dynamicGeometryManager.getAirDynamicGeometryType();
    }

    // Gather \\

    void gather(SubCellGridStruct subCellGridStruct, ChunkInstance chunkInstance, SubChunkInstance subChunkInstance) {

        subCellGridStruct.beginSky(chunkInstance, (int) subChunkInstance.getCoordinate() * chunkSize);

        for (int regionY = -1; regionY <= 1; regionY++)
            for (int regionZ = -1; regionZ <= 1; regionZ++)
                for (int regionX = -1; regionX <= 1; regionX++)
                    gatherRegion(subCellGridStruct, chunkInstance, subChunkInstance, regionX, regionY, regionZ);
    }

    private void gatherRegion(
            SubCellGridStruct subCellGridStruct,
            ChunkInstance chunkInstance,
            SubChunkInstance subChunkInstance,
            int regionX, int regionY, int regionZ) {

        int lowX = toRegionLow(regionX);
        int lowY = toRegionLow(regionY);
        int lowZ = toRegionLow(regionZ);
        int highX = toRegionHigh(regionX);
        int highY = toRegionHigh(regionY);
        int highZ = toRegionHigh(regionZ);

        if (isOutsideWorld(subChunkInstance, lowY)) {
            fillRegion(subCellGridStruct, lowX, lowY, lowZ, highX, highY, highZ, airBlockHandle);
            return;
        }

        SubChunkInstance cellSubChunkInstance = resolveSubChunk(chunkInstance, subChunkInstance, lowX, lowY, lowZ);

        if (cellSubChunkInstance == null) {
            fillRegion(subCellGridStruct, lowX, lowY, lowZ, highX, highY, highZ, null);
            return;
        }

        BlockPaletteHandle biomeBlockPaletteHandle = cellSubChunkInstance.getBiomePaletteHandle();
        int wrapX = regionX * chunkSize;
        int wrapY = regionY * chunkSize;
        int wrapZ = regionZ * chunkSize;

        for (int cellY = lowY; cellY <= highY; cellY++)
            for (int cellZ = lowZ; cellZ <= highZ; cellZ++)
                for (int cellX = lowX; cellX <= highX; cellX++) {

                    int cellXYZ = Coordinate3Int.pack(cellX - wrapX, cellY - wrapY, cellZ - wrapZ);

                    int index = subCellGridStruct.toIndex(cellX, cellY, cellZ);

                    subCellGridStruct.setCell(
                            index,
                            blockManager.getBlockHandleFromBlockID(cellSubChunkInstance.getBlock(cellXYZ)),
                            cellSubChunkInstance.getSubBlockMask(cellXYZ));

                    BiomeHandle biomeHandle =
                            biomeManager.getBiomeHandleFromBiomeID(biomeBlockPaletteHandle.getBlock(cellXYZ));

                    subCellGridStruct.setBiomeColor(index, biomeHandle.getBiomeColor());
                }
    }

    private void fillRegion(
            SubCellGridStruct subCellGridStruct,
            int lowX, int lowY, int lowZ,
            int highX, int highY, int highZ,
            BlockHandle blockHandle) {
        for (int cellY = lowY; cellY <= highY; cellY++)
            for (int cellZ = lowZ; cellZ <= highZ; cellZ++)
                for (int cellX = lowX; cellX <= highX; cellX++) {

                    int index = subCellGridStruct.toIndex(cellX, cellY, cellZ);

                    subCellGridStruct.setCell(index, blockHandle, GeometrySetting.SUB_BLOCK_MASK_FULL);
                    subCellGridStruct.clearBiomeColor(index);
                }
    }

    private int toRegionLow(int region) {
        return region < 0 ? -1 : region * chunkSize;
    }

    private int toRegionHigh(int region) {
        return region > 0 ? chunkSize : (region + 1) * chunkSize - 1;
    }

    private boolean isOutsideWorld(SubChunkInstance subChunkInstance, int cellY) {

        int subChunkCoordinate = (int) subChunkInstance.getCoordinate() + Math.floorDiv(cellY, chunkSize);

        return subChunkCoordinate < 0 || subChunkCoordinate >= worldHeight;
    }

    private SubChunkInstance resolveSubChunk(
            ChunkInstance chunkInstance,
            SubChunkInstance subChunkInstance,
            int cellX, int cellY, int cellZ) {

        int chunkOffsetX = Math.floorDiv(cellX, chunkSize);
        int chunkOffsetY = Math.floorDiv(cellY, chunkSize);
        int chunkOffsetZ = Math.floorDiv(cellZ, chunkSize);

        ChunkInstance cellChunkInstance = chunkInstance;

        if (chunkOffsetX != 0 || chunkOffsetZ != 0) {

            Direction2Vector direction2Vector = Direction2Vector.getDirection(chunkOffsetX, chunkOffsetZ);

            cellChunkInstance = chunkInstance.getChunkNeighbors().getBuildNeighborChunk(direction2Vector.index);

            if (cellChunkInstance == null)
                return null;
        }

        if (chunkOffsetY == 0 && cellChunkInstance == chunkInstance)
            return subChunkInstance;

        return cellChunkInstance.getSubChunk((int) subChunkInstance.getCoordinate() + chunkOffsetY);
    }

    // Lookup \\

    private BlockHandle sampleSubCell(SubCellGridStruct subCellGridStruct, int subX, int subY, int subZ) {

        int index = subCellGridStruct.toIndex(subX >> divisionShift, subY >> divisionShift, subZ >> divisionShift);
        BlockHandle blockHandle = subCellGridStruct.getBlockHandle(index);

        if (blockHandle == null)
            return null;

        int octant = SubBlockUtility.getOctant(subX & divisionMask, subY & divisionMask, subZ & divisionMask);

        if (!SubBlockUtility.hasOctant(subCellGridStruct.getMask(index), octant))
            return airBlockHandle;

        return blockHandle;
    }

    private DynamicGeometryType sampleGeometry(SubCellGridStruct subCellGridStruct, int index, int octant) {

        DynamicGeometryType geometry = subCellGridStruct.getGeometry(index);

        if (geometry == null)
            return null;

        if (!SubBlockUtility.hasOctant(subCellGridStruct.getMask(index), octant))
            return airDynamicGeometryType;

        return geometry;
    }

    private boolean isWholeCell(SubCellGridStruct subCellGridStruct, int index) {
        return !SubBlockUtility.isSubdivided(subCellGridStruct.getMask(index));
    }

    // Face Presence \\

    boolean hasSubFace(
            SubCellGridStruct subCellGridStruct,
            int subX, int subY, int subZ,
            BlockHandle blockHandle,
            Direction3Vector faceDirection) {

        if (blockHandle.getGeometry() == DynamicGeometryType.NONE)
            return false;

        int frontX = subX + faceDirection.x;
        int frontY = subY + faceDirection.y;
        int frontZ = subZ + faceDirection.z;
        DynamicGeometryType comparativeGeometry = sampleGeometry(
                subCellGridStruct,
                subCellGridStruct.toIndex(frontX >> divisionShift, frontY >> divisionShift, frontZ >> divisionShift),
                SubBlockUtility.getOctant(frontX & divisionMask, frontY & divisionMask, frontZ & divisionMask));

        if (comparativeGeometry == null)
            return false;

        return comparativeGeometry != blockHandle.getGeometry();
    }

    boolean isBlockSimple(
            SubCellGridStruct subCellGridStruct,
            int cellXYZ,
            Direction3Vector faceDirection,
            BlockHandle blockHandle) {

        int cellIndex = subCellGridStruct.toIndex(
                Coordinate3Int.unpackX(cellXYZ),
                Coordinate3Int.unpackY(cellXYZ),
                Coordinate3Int.unpackZ(cellXYZ));
        int faceOffset = subCellGridStruct.toOffset(faceDirection.x, faceDirection.y, faceDirection.z);
        int frontIndex = cellIndex + faceOffset;

        if (!isWholeCell(subCellGridStruct, frontIndex))
            return false;

        DynamicGeometryType frontGeometry = sampleGeometry(subCellGridStruct, frontIndex,
                GeometrySetting.SUB_CELL_FRONT_OCTANT);

        if (frontGeometry == null || frontGeometry == blockHandle.getGeometry())
            return true;

        for (Direction3Vector tangent : Direction3Vector.getTangents(faceDirection)) {

            int tangentOffset = subCellGridStruct.toOffset(tangent.x, tangent.y, tangent.z);

            for (int sign = -1; sign <= 1; sign += GeometrySetting.SUB_CELL_SIDE_SIGN_STEP) {

                int sideIndex = cellIndex + tangentOffset * sign;

                if (!isWholeCell(subCellGridStruct, sideIndex))
                    return false;

                if (!isWholeCell(subCellGridStruct, sideIndex + faceOffset))
                    return false;
            }
        }

        return true;
    }

    // Column Classification \\

    int classifyColumn(
            SubCellGridStruct subCellGridStruct,
            BlockPaletteHandle rotationBlockPaletteHandle,
            int subX, int subY, int subZ,
            Direction3Vector faceDirection,
            Direction3Vector sideDirection,
            BlockHandle blockHandle,
            short orientation) {

        int behindX = subX + sideDirection.x;
        int behindY = subY + sideDirection.y;
        int behindZ = subZ + sideDirection.z;

        BlockHandle behindBlockHandle = sampleSubCell(subCellGridStruct, behindX, behindY, behindZ);
        BlockHandle frontBlockHandle = sampleSubCell(
                subCellGridStruct,
                behindX + faceDirection.x,
                behindY + faceDirection.y,
                behindZ + faceDirection.z);

        if (behindBlockHandle == null || frontBlockHandle == null)
            return GeometrySetting.SUB_CELL_COLUMN_BEHIND_ARTIFICIAL
                    | (GeometrySetting.SUB_CELL_COLUMN_FRONT_EMPTY << GeometrySetting.SUB_CELL_COLUMN_FRONT_SHIFT);

        int behindState = GeometrySetting.SUB_CELL_COLUMN_BEHIND_EMPTY;

        if (behindBlockHandle.getGeometry() == blockHandle.getGeometry()) {

            if (isSameSurface(rotationBlockPaletteHandle, behindX, behindY, behindZ,
                    behindBlockHandle, blockHandle, orientation))
                behindState = GeometrySetting.SUB_CELL_COLUMN_BEHIND_SAME;
            else
                behindState = behindBlockHandle.isNatural()
                        ? GeometrySetting.SUB_CELL_COLUMN_BEHIND_NATURAL
                        : GeometrySetting.SUB_CELL_COLUMN_BEHIND_ARTIFICIAL;
        }

        int frontState = GeometrySetting.SUB_CELL_COLUMN_FRONT_EMPTY;

        if (frontBlockHandle.getGeometry() == blockHandle.getGeometry())
            frontState = frontBlockHandle.isNatural()
                    ? GeometrySetting.SUB_CELL_COLUMN_FRONT_NATURAL
                    : GeometrySetting.SUB_CELL_COLUMN_FRONT_ARTIFICIAL;
        else if (showsSky(subCellGridStruct, behindX, behindY, behindZ, faceDirection, behindState))
            frontState = GeometrySetting.SUB_CELL_COLUMN_FRONT_SKY;

        return behindState | (frontState << GeometrySetting.SUB_CELL_COLUMN_FRONT_SHIFT);
    }

    private boolean showsSky(
            SubCellGridStruct subCellGridStruct,
            int behindX, int behindY, int behindZ,
            Direction3Vector faceDirection,
            int behindState) {

        if (faceDirection == Direction3Vector.DOWN)
            return false;

        if (faceDirection == Direction3Vector.UP)
            return behindState != GeometrySetting.SUB_CELL_COLUMN_BEHIND_EMPTY
                    && !isSkyOpen(subCellGridStruct, behindX, behindY + 1, behindZ);

        return behindState == GeometrySetting.SUB_CELL_COLUMN_BEHIND_EMPTY
                && isSkyOpen(subCellGridStruct, behindX, behindY, behindZ);
    }

    private boolean isSameSurface(
            BlockPaletteHandle rotationBlockPaletteHandle,
            int subX, int subY, int subZ,
            BlockHandle cellBlockHandle,
            BlockHandle blockHandle,
            short orientation) {

        if (cellBlockHandle != blockHandle)
            return false;

        if (!requiresOrientationMatch(blockHandle))
            return true;

        return isInsideSubChunk(subX, subY, subZ)
                && rotationBlockPaletteHandle.getBlock(toCellXYZ(subX, subY, subZ)) == orientation;
    }

    // Sky \\

    boolean isSkyOpen(SubCellGridStruct subCellGridStruct, int subX, int subY, int subZ) {

        int skyIndex = subCellGridStruct.toSkyIndex(subX, subZ);
        int skyFloor = subCellGridStruct.getSkyFloor(skyIndex);

        if (skyFloor == EngineSetting.INDEX_NOT_FOUND) {
            resolveSkyFloors(subCellGridStruct, subX >> divisionShift, subZ >> divisionShift);
            skyFloor = subCellGridStruct.getSkyFloor(skyIndex);
        }

        return subY + divisions >= skyFloor;
    }

    private void resolveSkyFloors(SubCellGridStruct subCellGridStruct, int cellX, int cellZ) {

        int topCellY = isRoofed(subCellGridStruct, cellX, cellZ) ? Integer.MAX_VALUE
                : resolveColumnTop(subCellGridStruct, cellX, cellZ) - 1 - subCellGridStruct.getBaseY();

        for (int subX = cellX << divisionShift; subX >> divisionShift == cellX; subX++)
            for (int subZ = cellZ << divisionShift; subZ >> divisionShift == cellZ; subZ++)
                subCellGridStruct.setSkyFloor(
                        subCellGridStruct.toSkyIndex(subX, subZ),
                        resolveSkyFloor(subCellGridStruct, subX, topCellY, subZ));
    }

    private boolean isRoofed(SubCellGridStruct subCellGridStruct, int cellX, int cellZ) {

        int index = subCellGridStruct.toIndex(cellX, chunkSize, cellZ);
        BlockHandle blockHandle = subCellGridStruct.getBlockHandle(index);

        return blockHandle != null && blockHandle.getGeometry() != DynamicGeometryType.NONE
                && isWholeCell(subCellGridStruct, index);
    }

    private int resolveSkyFloor(SubCellGridStruct subCellGridStruct, int subX, int topCellY, int subZ) {

        if (topCellY < -1)
            return 0;

        if (topCellY > chunkSize)
            return Integer.MAX_VALUE;

        int bottomSubY = topCellY << divisionShift;

        for (int subY = bottomSubY + divisions - 1; subY >= bottomSubY; subY--) {

            BlockHandle blockHandle = sampleSubCell(subCellGridStruct, subX, subY, subZ);

            if (blockHandle == null || blockHandle.getGeometry() != DynamicGeometryType.NONE)
                return subY + 1 + divisions;
        }

        return bottomSubY + divisions;
    }

    private int resolveColumnTop(SubCellGridStruct subCellGridStruct, int cellX, int cellZ) {

        ChunkInstance chunkInstance = subCellGridStruct.getChunkInstance();
        int chunkOffsetX = Math.floorDiv(cellX, chunkSize);
        int chunkOffsetZ = Math.floorDiv(cellZ, chunkSize);

        if (chunkOffsetX != 0 || chunkOffsetZ != 0)
            chunkInstance = chunkInstance.getChunkNeighbors().getBuildNeighborChunk(
                    Direction2Vector.getDirection(chunkOffsetX, chunkOffsetZ).index);

        if (chunkInstance == null)
            return EngineSetting.WORLD_HEIGHT_BLOCKS;

        return ColumnHeightUtility.findColumnTop(
                chunkInstance, blockManager, Math.floorMod(cellX, chunkSize), Math.floorMod(cellZ, chunkSize));
    }

    // Utility \\

    boolean requiresOrientationMatch(BlockHandle blockHandle) {

        BlockRotationType rotationType = blockHandle.getRotationType();

        return rotationType != BlockRotationType.NONE && rotationType != BlockRotationType.NATURAL_FULL;
    }

    boolean isInsideSubChunk(int subX, int subY, int subZ) {

        int subChunkSize = chunkSize * divisions;

        return subX >= 0 && subX < subChunkSize &&
                subY >= 0 && subY < subChunkSize &&
                subZ >= 0 && subZ < subChunkSize;
    }

    int toCellXYZ(int subX, int subY, int subZ) {
        return Coordinate3Int.pack(subX >> divisionShift, subY >> divisionShift, subZ >> divisionShift);
    }
}
