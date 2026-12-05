package application.bootstrap.worldpipeline.blockmanager;

import application.bootstrap.contentpipeline.util.ContentUtility;
import application.bootstrap.entitypipeline.placement.PlacementPreviewKind;
import application.bootstrap.entitypipeline.placement.PlacementPreviewStruct;
import application.bootstrap.geometrypipeline.dynamicgeometrymanager.DynamicGeometryManager;
import application.bootstrap.geometrypipeline.dynamicgeometrymanager.DynamicGeometryType;
import application.bootstrap.geometrypipeline.dynamicgeometrymanager.util.DynamicGeometryAsyncContainer;
import application.bootstrap.physicspipeline.util.BlockCastStruct;
import application.bootstrap.savepipeline.savemanager.SaveManager;
import application.bootstrap.worldpipeline.chunk.ChunkDataSyncContainer;
import application.bootstrap.worldpipeline.chunk.ChunkInstance;
import application.bootstrap.worldpipeline.liquidmanager.LiquidManager;
import application.bootstrap.worldpipeline.subchunk.SubChunkInstance;
import application.bootstrap.worldpipeline.util.ChunkCoordinateUtility;
import application.bootstrap.worldpipeline.util.CoverageUtility;
import application.bootstrap.worldpipeline.util.SubBlockUtility;
import application.bootstrap.worldpipeline.worlditemmanager.WorldItemSpaceSystem;
import application.bootstrap.worldpipeline.worldrendermanager.WorldRenderManager;
import application.bootstrap.worldpipeline.worldstreammanager.WorldStreamManager;
import engine.root.EngineSetting;
import engine.root.SystemPackage;
import engine.util.mathematics.extras.Coordinate3Int;
import engine.util.mathematics.extras.Direction2Vector;
import engine.util.mathematics.extras.Direction3Vector;

public class BlockPlacementSystem extends SystemPackage {

    /*
     * Single entry point for editing blocks in the loaded world: breaking,
     * building and pouring liquid, whole blocks or single sub-blocks. A solid
     * block or sub-block is never built into space a world item claims.
     * editCell() writes the cell, wakes nearby liquid, and rebuilds every
     * subchunk the edit touched, diagonals included, each under its chunk's
     * lock. What a cell takes follows SubBlockUtility's one building rule,
     * and previewAgainstFace() answers by it without building. A cell whose
     * eighth sub-block is filled in becomes a whole block again, so a cell
     * built up from pieces stores like any other block. editCoverage()
     * changes only the coverage grown over a cell, which touches no surface
     * but the cell's own, so it rebuilds the cell's subchunk alone. A cell's
     * content is never edited here: it is set by generation and goes the
     * moment its block is edited. Every edit is recorded through SaveManager,
     * with what stood there before, so it is laid back whenever the chunk is
     * generated again, and restoreCell() gives a changed cell back as
     * generation stood it.
     */

    // Internal
    private WorldStreamManager worldStreamManager;
    private BlockManager blockManager;
    private LiquidManager liquidManager;
    private DynamicGeometryManager dynamicGeometryManager;
    private DynamicGeometryAsyncContainer dynamicGeometryAsyncContainer;
    private WorldRenderManager worldRenderManager;
    private WorldItemSpaceSystem worldItemSpaceSystem;
    private SaveManager saveManager;

    // Settings
    private int worldHeight;
    private int chunkSize;
    private int subVoxelResolution;
    private int subVoxelsPerSubBlock;

    // Target — the cell and octant resolveTarget() last found a piece goes into
    private ChunkInstance targetChunk;
    private int targetSubChunkY;
    private int targetPackedXYZ;
    private int targetOctant;

    // Base \\

    @Override
    protected void create() {

        // Settings
        this.worldHeight = EngineSetting.WORLD_HEIGHT;
        this.chunkSize = EngineSetting.CHUNK_SIZE;
        this.subVoxelResolution = EngineSetting.SUB_VOXEL_RESOLUTION;
        this.subVoxelsPerSubBlock = subVoxelResolution / SubBlockUtility.DIVISIONS;
    }

    @Override
    protected void get() {

        // Internal
        this.worldStreamManager = get(WorldStreamManager.class);
        this.blockManager = get(BlockManager.class);
        this.liquidManager = get(LiquidManager.class);
        this.dynamicGeometryManager = get(DynamicGeometryManager.class);
        this.dynamicGeometryAsyncContainer = dynamicGeometryManager.getDynamicGeometryAsyncInstance();
        this.worldRenderManager = get(WorldRenderManager.class);
        this.worldItemSpaceSystem = get(WorldItemSpaceSystem.class);
        this.saveManager = get(SaveManager.class);
    }

    // Placement \\

    public boolean replaceBlock(BlockCastStruct castStruct, short blockID) {

        ChunkInstance chunk = worldStreamManager.getChunkInstance(castStruct.getChunkCoordinate());

        if (chunk == null)
            return false;

        editCell(chunk, castStruct.getSubChunkY(), toHitXYZ(castStruct), blockID, SubBlockUtility.MASK_FULL);

        return true;
    }

    public boolean removeSubBlock(BlockCastStruct castStruct) {

        ChunkInstance chunk = worldStreamManager.getChunkInstance(castStruct.getChunkCoordinate());

        if (chunk == null)
            return false;

        int packedXYZ = toHitXYZ(castStruct);
        SubChunkInstance subChunk = chunk.getSubChunk(castStruct.getSubChunkY());
        int mask = SubBlockUtility.resolveBrokenMask(subChunk.getSubBlockMask(packedXYZ), castStruct.getHitOctant());

        editCell(chunk, castStruct.getSubChunkY(), packedXYZ, subChunk.getBlock(packedXYZ), mask);

        return true;
    }

    public boolean placeBlockAgainstFace(BlockCastStruct castStruct, short blockID) {
        return placeAgainstFace(castStruct, blockID, false);
    }

    public boolean placeSubBlockAgainstFace(BlockCastStruct castStruct, short blockID) {
        return placeAgainstFace(castStruct, blockID, true);
    }

    // One sub-block in a given octant of a cell — false when the cell holds another block or the octant is taken
    public boolean placeSubBlock(ChunkInstance chunk, int subChunkY, int packedXYZ, int octant, short blockID) {
        return placeInCell(chunk, subChunkY, packedXYZ, octant, blockID, true);
    }

    private boolean placeAgainstFace(BlockCastStruct castStruct, short blockID, boolean subBlock) {

        if (!resolveTarget(castStruct))
            return false;

        return placeInCell(targetChunk, targetSubChunkY, targetPackedXYZ, targetOctant, blockID, subBlock);
    }

    // Whether a block, or a sub-block, laid against the face a cast struck would be taken, by the very rule laying it
    // follows; the cell it would go into, and the octant for a sub-block, written to the preview either way, which
    // is left clear where that cell lies off the loaded world
    public boolean previewAgainstFace(
            BlockCastStruct castStruct,
            short blockID,
            boolean subBlock,
            PlacementPreviewStruct out) {

        out.clear();

        if (!resolveTarget(castStruct))
            return false;

        boolean valid = resolveCellMask(
                targetChunk, targetSubChunkY, targetPackedXYZ, targetOctant, blockID, subBlock)
                != SubBlockUtility.MASK_REFUSED;

        out.setCell(
                PlacementPreviewKind.PLACE,
                valid,
                targetChunk.getCoordinate(),
                Coordinate3Int.unpackX(targetPackedXYZ),
                targetSubChunkY * chunkSize + Coordinate3Int.unpackY(targetPackedXYZ),
                Coordinate3Int.unpackZ(targetPackedXYZ),
                subBlock ? targetOctant : EngineSetting.INDEX_NOT_FOUND);

        return valid;
    }

    // The cell and octant a piece laid against the face a cast struck goes into, one sub-block across the face and
    // into the next cell, subchunk or chunk where that steps out of the one struck — false where it lies off the
    // loaded world
    private boolean resolveTarget(BlockCastStruct castStruct) {

        ChunkInstance chunk = worldStreamManager.getChunkInstance(castStruct.getChunkCoordinate());

        if (chunk == null)
            return false;

        Direction3Vector hitFace = castStruct.getHitFace();
        int hitOctant = castStruct.getHitOctant();
        int hitPackedXYZ = toHitXYZ(castStruct);

        this.targetChunk = chunk;
        this.targetSubChunkY = castStruct.getSubChunkY();
        this.targetPackedXYZ = hitPackedXYZ;
        this.targetOctant = SubBlockUtility.stepOctant(hitOctant, hitFace);

        if (!SubBlockUtility.leavesCell(hitOctant, hitFace))
            return true;

        this.targetPackedXYZ = ChunkCoordinateUtility.getNeighborAndWrap(hitPackedXYZ, hitFace);

        if (!ChunkCoordinateUtility.isAtEdge(hitPackedXYZ, hitFace))
            return true;

        if (hitFace == Direction3Vector.UP || hitFace == Direction3Vector.DOWN) {

            this.targetSubChunkY += hitFace.y;

            return targetSubChunkY >= 0 && targetSubChunkY < worldHeight;
        }

        this.targetChunk = chunk.getChunkNeighbors().getNeighborChunk(hitFace.to2D().index);

        return targetChunk != null;
    }

    private boolean placeInCell(
            ChunkInstance chunk,
            int subChunkY,
            int packedXYZ,
            int octant,
            short blockID,
            boolean subBlock) {

        int mask = resolveCellMask(chunk, subChunkY, packedXYZ, octant, blockID, subBlock);

        if (mask == SubBlockUtility.MASK_REFUSED)
            return false;

        editCell(chunk, subChunkY, packedXYZ, blockID, mask);
        return true;
    }

    // The mask the cell takes with the block laid in it, whole or one octant, by the one rule building follows,
    // refused besides where a solid piece would fill space world items claim
    private int resolveCellMask(
            ChunkInstance chunk,
            int subChunkY,
            int packedXYZ,
            int octant,
            short blockID,
            boolean subBlock) {

        SubChunkInstance subChunk = chunk.getSubChunk(subChunkY);
        short currentBlockID = subChunk.getBlock(packedXYZ);
        int mask = SubBlockUtility.resolvePlacedMask(
                blockManager.getGeometryFromBlockID(currentBlockID),
                currentBlockID == blockID,
                subChunk.getSubBlockMask(packedXYZ),
                blockManager.getGeometryFromBlockID(blockID),
                octant,
                subBlock);

        if (mask == SubBlockUtility.MASK_REFUSED)
            return mask;

        boolean claimed = subBlock
                ? isClaimedByItems(
                        chunk,
                        subChunkY,
                        packedXYZ,
                        blockID,
                        SubBlockUtility.getOctantX(octant) * subVoxelsPerSubBlock,
                        SubBlockUtility.getOctantY(octant) * subVoxelsPerSubBlock,
                        SubBlockUtility.getOctantZ(octant) * subVoxelsPerSubBlock,
                        subVoxelsPerSubBlock)
                : isClaimedByItems(chunk, subChunkY, packedXYZ, blockID, 0, 0, 0, subVoxelResolution);

        return claimed ? SubBlockUtility.MASK_REFUSED : mask;
    }

    // True when a solid block would fill a cube of the cell, offset and sized in sub-voxels, that items claim
    private boolean isClaimedByItems(
            ChunkInstance chunk,
            int subChunkY,
            int packedXYZ,
            short blockID,
            int offsetX,
            int offsetY,
            int offsetZ,
            int size) {

        DynamicGeometryType geometry = blockManager.getGeometryFromBlockID(blockID);

        if (geometry == DynamicGeometryType.NONE || geometry == DynamicGeometryType.LIQUID)
            return false;

        int minX = Coordinate3Int.unpackX(packedXYZ) * subVoxelResolution + offsetX;
        int minY = (subChunkY * chunkSize + Coordinate3Int.unpackY(packedXYZ)) * subVoxelResolution + offsetY;
        int minZ = Coordinate3Int.unpackZ(packedXYZ) * subVoxelResolution + offsetZ;

        return worldItemSpaceSystem.isRegionClaimed(
                chunk.getWorldHandle(),
                chunk.getCoordinate(),
                minX,
                minY,
                minZ,
                minX + size,
                minY + size,
                minZ + size);
    }

    private int toHitXYZ(BlockCastStruct castStruct) {
        return Coordinate3Int.pack(castStruct.getBlockX(), castStruct.getBlockY(), castStruct.getBlockZ());
    }

    // Edit \\

    private void editCell(ChunkInstance chunk, int subChunkY, int packedXYZ, short blockID, int mask) {

        SubChunkInstance subChunk = chunk.getSubChunk(subChunkY);
        ChunkDataSyncContainer syncContainer = chunk.getChunkDataSyncContainer();
        syncContainer.acquire();

        try {
            short priorBlockID = subChunk.getBlock(packedXYZ);
            int priorMask = subChunk.getSubBlockMask(packedXYZ);
            short priorCoverage = subChunk.getCoverage(packedXYZ);

            writeCell(subChunk, packedXYZ, blockID, mask);
            saveManager.recordCell(chunk, subChunkY, packedXYZ, priorBlockID, priorMask, priorCoverage);
            settleCell(chunk, subChunkY, packedXYZ);
        } finally {
            syncContainer.release();
        }

        settleNeighbours(chunk, subChunkY, packedXYZ);
    }

    // A cell changed after generation given back as generation stood it, as a builder mends what was broken; false
    // when it is not changed or its chunk has not generated this session
    public boolean restoreCell(ChunkInstance chunk, int subChunkY, int packedXYZ) {

        boolean restored;
        ChunkDataSyncContainer syncContainer = chunk.getChunkDataSyncContainer();
        syncContainer.acquire();

        try {
            restored = saveManager.restoreCell(chunk, subChunkY, packedXYZ);

            if (restored)
                settleCell(chunk, subChunkY, packedXYZ);
        } finally {
            syncContainer.release();
        }

        if (restored)
            settleNeighbours(chunk, subChunkY, packedXYZ);

        return restored;
    }

    // Under the chunk's lock — the liquid about a written cell woken and every subchunk it touches built again
    private void settleCell(ChunkInstance chunk, int subChunkY, int packedXYZ) {
        liquidManager.wakeLiquid(chunk, subChunkY, packedXYZ);
        rebuildColumn(chunk, subChunkY, packedXYZ);
        mergeAndRender(chunk);
    }

    // The chunk's batches and every neighbour a written cell borders built again, each under its own lock
    private void settleNeighbours(ChunkInstance chunk, int subChunkY, int packedXYZ) {

        invalidateChunk(chunk.getCoordinate());

        for (Direction2Vector direction : Direction2Vector.VALUES)
            if (isAtLateralEdge(packedXYZ, direction))
                rebuildNeighbourChunk(chunk, subChunkY, packedXYZ, direction);
    }

    // The one way an edit writes a cell, made live or laid back from the world's saves as a chunk generates
    public void writeCell(SubChunkInstance subChunk, int packedXYZ, short blockID, int mask) {

        subChunk.setSubBlocks(packedXYZ, blockID, mask);

        if (mask == SubBlockUtility.MASK_FULL
                && blockManager.getGeometryFromBlockID(blockID) == DynamicGeometryType.LIQUID)
            subChunk.setLiquidLevel(packedXYZ, EngineSetting.LIQUID_LEVEL_MAX);
    }

    // Rebuild \\

    private boolean isAtLateralEdge(int packedXYZ, Direction2Vector direction) {

        if (direction.x != 0
                && !ChunkCoordinateUtility.isAtEdge(packedXYZ, Direction3Vector.getDirectionX(direction.x)))
            return false;

        return direction.y == 0
                || ChunkCoordinateUtility.isAtEdge(packedXYZ, Direction3Vector.getDirectionZ(direction.y));
    }

    private void rebuildNeighbourChunk(
            ChunkInstance chunk,
            int subChunkY,
            int packedXYZ,
            Direction2Vector direction) {

        ChunkInstance neighbour = chunk.getChunkNeighbors().getNeighborChunk(direction.index);

        if (neighbour == null)
            return;

        ChunkDataSyncContainer neighbourSync = neighbour.getChunkDataSyncContainer();
        neighbourSync.acquire();

        try {
            rebuildColumn(neighbour, subChunkY, packedXYZ);
            mergeAndRender(neighbour);
        } finally {
            neighbourSync.release();
        }

        invalidateChunk(neighbour.getCoordinate());
    }

    // The edited cell's subchunk, and the one across its vertical border when it sits on one
    private void rebuildColumn(ChunkInstance chunk, int subChunkY, int packedXYZ) {

        rebuildSubChunk(chunk, subChunkY);

        if (ChunkCoordinateUtility.isAtEdge(packedXYZ, Direction3Vector.DOWN) && subChunkY > 0)
            rebuildSubChunk(chunk, subChunkY - 1);

        if (ChunkCoordinateUtility.isAtEdge(packedXYZ, Direction3Vector.UP) && subChunkY < worldHeight - 1)
            rebuildSubChunk(chunk, subChunkY + 1);
    }

    private void rebuildSubChunk(ChunkInstance chunk, int subChunkY) {
        dynamicGeometryManager.buildSubChunk(dynamicGeometryAsyncContainer, chunk, subChunkY);
    }

    private void mergeAndRender(ChunkInstance chunk) {
        chunk.merge();
        worldRenderManager.addChunkInstance(chunk);
    }

    private void invalidateChunk(long chunkCoordinate) {
        worldStreamManager.invalidateMegaForChunk(chunkCoordinate);
        worldStreamManager.invalidateChunkBatch(chunkCoordinate);
    }

    // Coverage \\

    // The cell the cast struck given a new coverage — callers have checked its block hosts the covering
    public boolean editCoverage(BlockCastStruct castStruct, short coverage) {

        ChunkInstance chunk = worldStreamManager.getChunkInstance(castStruct.getChunkCoordinate());

        if (chunk == null)
            return false;

        int subChunkY = castStruct.getSubChunkY();
        ChunkDataSyncContainer syncContainer = chunk.getChunkDataSyncContainer();
        syncContainer.acquire();

        try {
            SubChunkInstance subChunk = chunk.getSubChunk(subChunkY);
            int packedXYZ = toHitXYZ(castStruct);
            short priorCoverage = subChunk.getCoverage(packedXYZ);

            subChunk.setCoverage(packedXYZ, coverage);
            saveManager.recordCell(
                    chunk, subChunkY, packedXYZ,
                    subChunk.getBlock(packedXYZ), subChunk.getSubBlockMask(packedXYZ), priorCoverage);

            rebuildSubChunk(chunk, subChunkY);
            mergeAndRender(chunk);
        } finally {
            syncContainer.release();
        }

        invalidateChunk(chunk.getCoordinate());

        return true;
    }

    // Accessible \\

    public short getCoverage(BlockCastStruct castStruct) {

        ChunkInstance chunk = worldStreamManager.getChunkInstance(castStruct.getChunkCoordinate());

        if (chunk == null)
            return CoverageUtility.NONE;

        return chunk.getSubChunk(castStruct.getSubChunkY()).getCoverage(toHitXYZ(castStruct));
    }

    public short getContent(BlockCastStruct castStruct) {

        ChunkInstance chunk = worldStreamManager.getChunkInstance(castStruct.getChunkCoordinate());

        if (chunk == null)
            return ContentUtility.NONE;

        return chunk.getSubChunk(castStruct.getSubChunkY()).getContent(toHitXYZ(castStruct));
    }

    public int getSubBlockMask(BlockCastStruct castStruct) {

        ChunkInstance chunk = worldStreamManager.getChunkInstance(castStruct.getChunkCoordinate());

        if (chunk == null)
            return SubBlockUtility.MASK_FULL;

        return chunk.getSubChunk(castStruct.getSubChunkY()).getSubBlockMask(toHitXYZ(castStruct));
    }
}
