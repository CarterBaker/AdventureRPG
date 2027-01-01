package application.bootstrap.worldpipeline.blockmanager;

import application.bootstrap.contentpipeline.ContentSetting;
import application.bootstrap.entitypipeline.placement.PlacementPreviewKind;
import application.bootstrap.entitypipeline.placement.PlacementPreviewStruct;
import application.bootstrap.geometrypipeline.GeometrySetting;
import application.bootstrap.geometrypipeline.dynamicgeometrymanager.DynamicGeometryAsyncContainer;
import application.bootstrap.geometrypipeline.dynamicgeometrymanager.DynamicGeometryManager;
import application.bootstrap.geometrypipeline.dynamicgeometrymanager.DynamicGeometryType;
import application.bootstrap.physicspipeline.util.BlockCastStruct;
import application.bootstrap.savepipeline.savemanager.SaveManager;
import application.bootstrap.weatherpipeline.snowmanager.SnowManager;
import application.bootstrap.worldpipeline.WorldSetting;
import application.bootstrap.worldpipeline.block.BlockRotationType;
import application.bootstrap.worldpipeline.chunk.ChunkDataSyncContainer;
import application.bootstrap.worldpipeline.chunk.ChunkInstance;
import application.bootstrap.worldpipeline.liquidmanager.LiquidManager;
import application.bootstrap.worldpipeline.subchunk.SubChunkInstance;
import application.bootstrap.worldpipeline.util.ChunkCoordinateUtility;
import application.bootstrap.worldpipeline.util.ColumnHeightUtility;
import application.bootstrap.worldpipeline.util.ConstructPlacementUtility;
import application.bootstrap.worldpipeline.util.SubBlockUtility;
import application.bootstrap.worldpipeline.worlditemmanager.WorldItemSpaceSystem;
import application.bootstrap.worldpipeline.worldrendermanager.WorldRenderManager;
import application.bootstrap.worldpipeline.worldstreammanager.WorldStreamManager;
import engine.root.EngineSetting;
import engine.root.SystemPackage;
import engine.util.mathematics.extras.Coordinate3Int;
import engine.util.mathematics.extras.Direction2Vector;
import engine.util.mathematics.extras.Direction3Vector;
import engine.util.mathematics.vectors.Vector3;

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
     * built up from pieces stores like any other block. A two-sided block
     * built into a cell faces its outside the way the run it joins does, the
     * block below or above first and then one beside it whose outside lies
     * across the step to it, or else toward whoever built it, and a piece
     * added to its own block keeps that block's facing. editCoverage()
     * changes only the coverage grown over a cell, which touches no surface
     * but the cell's own, so it rebuilds the cell's subchunk alone. A cell's
     * content is never edited here: it is set by generation and goes the
     * moment its block is edited. Every edit is recorded through SaveManager,
     * with what stood there before, so it is laid back whenever the chunk is
     * generated again, and restoreCell() gives a changed cell back as
     * generation stood it. layCell() stands a cell as generation would now,
     * recording nothing, where the world changes by its own formula. An edit at the top of its column bares the snow
     * there and rebuilds the ground it covered or opened, and meltCell() takes
     * a cell down a layer at a time for the melting tick, which holds the
     * chunk's lock and rebuilds what it touched.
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
    private SnowManager snowManager;

    // Settings
    private int worldHeight;
    private int chunkSize;
    private int subVoxelResolution;
    private int subVoxelsPerSubBlock;

    // Target
    private ChunkInstance targetChunkInstance;
    private int targetSubChunkY;
    private int targetPackedXYZ;
    private int targetOctant;

    // Neighbour
    private ChunkInstance neighbourChunkInstance;
    private int neighbourSubChunkY;
    private int neighbourPackedXYZ;

    // Internal \\

    @Override
    protected void create() {

        // Settings
        this.worldHeight = EngineSetting.WORLD_HEIGHT;
        this.chunkSize = EngineSetting.CHUNK_SIZE;
        this.subVoxelResolution = EngineSetting.SUB_VOXEL_RESOLUTION;
        this.subVoxelsPerSubBlock = subVoxelResolution / EngineSetting.SUB_BLOCK_DIVISIONS;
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
        this.snowManager = get(SnowManager.class);
    }

    // Placement \\

    public boolean replaceBlock(BlockCastStruct blockCastStruct, short blockID) {

        ChunkInstance chunkInstance = worldStreamManager.getChunkInstance(blockCastStruct.getChunkCoordinate());

        if (chunkInstance == null)
            return false;

        editCell(chunkInstance, blockCastStruct.getSubChunkY(), toHitXYZ(blockCastStruct), blockID,
                GeometrySetting.SUB_BLOCK_MASK_FULL, WorldSetting.DEFAULT_BLOCK_ORIENTATION);

        return true;
    }

    public boolean removeSubBlock(BlockCastStruct blockCastStruct) {

        ChunkInstance chunkInstance = worldStreamManager.getChunkInstance(blockCastStruct.getChunkCoordinate());

        if (chunkInstance == null)
            return false;

        int packedXYZ = toHitXYZ(blockCastStruct);
        SubChunkInstance subChunkInstance = chunkInstance.getSubChunk(blockCastStruct.getSubChunkY());
        int mask = SubBlockUtility.resolveBrokenMask(subChunkInstance.getSubBlockMask(packedXYZ),
                blockCastStruct.getHitOctant());

        editCell(chunkInstance, blockCastStruct.getSubChunkY(), packedXYZ, subChunkInstance.getBlock(packedXYZ), mask,
                subChunkInstance.getBlockRotationPaletteHandle().getBlock(packedXYZ));

        return true;
    }

    public boolean placeSubBlockAgainstFace(BlockCastStruct blockCastStruct, short blockID, Vector3 viewDirection) {
        return placeAgainstFace(blockCastStruct, blockID, true, viewDirection);
    }

    public boolean placeSubBlock(ChunkInstance chunkInstance, int subChunkY, int packedXYZ, int octant, short blockID) {
        return placeInCell(chunkInstance, subChunkY, packedXYZ, octant, blockID, true, null);
    }

    private boolean placeAgainstFace(
            BlockCastStruct blockCastStruct,
            short blockID,
            boolean subBlock,
            Vector3 viewDirection) {

        if (!resolveTarget(blockCastStruct))
            return false;

        return placeInCell(targetChunkInstance, targetSubChunkY, targetPackedXYZ, targetOctant, blockID, subBlock,
                viewDirection);
    }

    public boolean previewAgainstFace(
            BlockCastStruct blockCastStruct,
            short blockID,
            boolean subBlock,
            PlacementPreviewStruct outPlacementPreviewStruct) {

        outPlacementPreviewStruct.clear();

        if (!resolveTarget(blockCastStruct))
            return false;

        boolean valid = resolveCellMask(
                targetChunkInstance, targetSubChunkY, targetPackedXYZ, targetOctant, blockID, subBlock)
                != GeometrySetting.SUB_BLOCK_MASK_REFUSED;

        outPlacementPreviewStruct.setCell(
                PlacementPreviewKind.PLACE,
                valid,
                targetChunkInstance.getCoordinate(),
                Coordinate3Int.unpackX(targetPackedXYZ),
                targetSubChunkY * chunkSize + Coordinate3Int.unpackY(targetPackedXYZ),
                Coordinate3Int.unpackZ(targetPackedXYZ),
                subBlock ? targetOctant : EngineSetting.INDEX_NOT_FOUND);

        return valid;
    }

    private boolean resolveTarget(BlockCastStruct blockCastStruct) {

        ChunkInstance chunkInstance = worldStreamManager.getChunkInstance(blockCastStruct.getChunkCoordinate());

        if (chunkInstance == null)
            return false;

        Direction3Vector hitFaceDirection3Vector = blockCastStruct.getHitFace();
        int hitOctant = blockCastStruct.getHitOctant();
        int hitPackedXYZ = toHitXYZ(blockCastStruct);

        this.targetChunkInstance = chunkInstance;
        this.targetSubChunkY = blockCastStruct.getSubChunkY();
        this.targetPackedXYZ = hitPackedXYZ;
        this.targetOctant = SubBlockUtility.stepOctant(hitOctant, hitFaceDirection3Vector);

        if (!SubBlockUtility.leavesCell(hitOctant, hitFaceDirection3Vector))
            return true;

        this.targetPackedXYZ = ChunkCoordinateUtility.getNeighborAndWrap(hitPackedXYZ, hitFaceDirection3Vector);

        if (!ChunkCoordinateUtility.isAtEdge(hitPackedXYZ, hitFaceDirection3Vector))
            return true;

        if (hitFaceDirection3Vector == Direction3Vector.UP || hitFaceDirection3Vector == Direction3Vector.DOWN) {

            this.targetSubChunkY += hitFaceDirection3Vector.y;
            return targetSubChunkY >= 0 && targetSubChunkY < worldHeight;
        }

        this.targetChunkInstance =
                chunkInstance.getChunkNeighbors().getNeighborChunk(hitFaceDirection3Vector.to2D().index);

        return targetChunkInstance != null;
    }

    private boolean placeInCell(
            ChunkInstance chunkInstance,
            int subChunkY,
            int packedXYZ,
            int octant,
            short blockID,
            boolean subBlock,
            Vector3 viewDirection) {

        int mask = resolveCellMask(chunkInstance, subChunkY, packedXYZ, octant, blockID, subBlock);

        if (mask == GeometrySetting.SUB_BLOCK_MASK_REFUSED)
            return false;

        editCell(chunkInstance, subChunkY, packedXYZ, blockID, mask,
                resolveOrientation(chunkInstance, subChunkY, packedXYZ, blockID, viewDirection));

        return true;
    }

    private int resolveCellMask(
            ChunkInstance chunkInstance,
            int subChunkY,
            int packedXYZ,
            int octant,
            short blockID,
            boolean subBlock) {

        SubChunkInstance subChunkInstance = chunkInstance.getSubChunk(subChunkY);
        short currentBlockID = subChunkInstance.getBlock(packedXYZ);
        int mask = SubBlockUtility.resolvePlacedMask(
                blockManager.getGeometryFromBlockID(currentBlockID),
                currentBlockID == blockID,
                subChunkInstance.getSubBlockMask(packedXYZ),
                blockManager.getGeometryFromBlockID(blockID),
                octant,
                subBlock);

        if (mask == GeometrySetting.SUB_BLOCK_MASK_REFUSED)
            return mask;

        boolean claimed = subBlock
                ? isClaimedByItems(
                        chunkInstance,
                        subChunkY,
                        packedXYZ,
                        blockID,
                        SubBlockUtility.getOctantX(octant) * subVoxelsPerSubBlock,
                        SubBlockUtility.getOctantY(octant) * subVoxelsPerSubBlock,
                        SubBlockUtility.getOctantZ(octant) * subVoxelsPerSubBlock,
                        subVoxelsPerSubBlock)
                : isClaimedByItems(chunkInstance, subChunkY, packedXYZ, blockID, 0, 0, 0, subVoxelResolution);

        return claimed ? GeometrySetting.SUB_BLOCK_MASK_REFUSED : mask;
    }

    private boolean isClaimedByItems(
            ChunkInstance chunkInstance,
            int subChunkY,
            int packedXYZ,
            short blockID,
            int offsetX,
            int offsetY,
            int offsetZ,
            int size) {

        DynamicGeometryType dynamicGeometryType = blockManager.getGeometryFromBlockID(blockID);

        if (dynamicGeometryType == DynamicGeometryType.NONE || dynamicGeometryType == DynamicGeometryType.LIQUID)
            return false;

        int minX = Coordinate3Int.unpackX(packedXYZ) * subVoxelResolution + offsetX;
        int minY = (subChunkY * chunkSize + Coordinate3Int.unpackY(packedXYZ)) * subVoxelResolution + offsetY;
        int minZ = Coordinate3Int.unpackZ(packedXYZ) * subVoxelResolution + offsetZ;

        return worldItemSpaceSystem.isRegionClaimed(
                chunkInstance.getWorldHandle(),
                chunkInstance.getCoordinate(),
                minX,
                minY,
                minZ,
                minX + size,
                minY + size,
                minZ + size);
    }

    private int toHitXYZ(BlockCastStruct blockCastStruct) {
        return Coordinate3Int.pack(blockCastStruct.getBlockX(), blockCastStruct.getBlockY(),
                blockCastStruct.getBlockZ());
    }

    // Orientation \\

    private short resolveOrientation(
            ChunkInstance chunkInstance,
            int subChunkY,
            int packedXYZ,
            short blockID,
            Vector3 viewDirection) {

        if (blockManager.getBlockHandleFromBlockID(blockID).getRotationType() != BlockRotationType.CARDINAL)
            return WorldSetting.DEFAULT_BLOCK_ORIENTATION;

        SubChunkInstance subChunkInstance = chunkInstance.getSubChunk(subChunkY);

        if (subChunkInstance.getBlock(packedXYZ) == blockID)
            return subChunkInstance.getBlockRotationPaletteHandle().getBlock(packedXYZ);

        for (Direction3Vector direction3Vector : WorldSetting.SIDED_RUN_DIRECTIONS) {

            if (!resolveNeighbour(chunkInstance, subChunkY, packedXYZ, direction3Vector))
                continue;

            SubChunkInstance neighbourSubChunkInstance = neighbourChunkInstance.getSubChunk(neighbourSubChunkY);

            if (blockManager.getBlockHandleFromBlockID(neighbourSubChunkInstance.getBlock(neighbourPackedXYZ))
                    .getRotationType() != BlockRotationType.CARDINAL)
                continue;

            short orientation = neighbourSubChunkInstance.getBlockRotationPaletteHandle().getBlock(neighbourPackedXYZ);
            Direction3Vector outside =
                    Direction3Vector.LATERAL[orientation % WorldSetting.CONSTRUCT_ORIENTATION_SPIN_COUNT];

            if (outside.x * direction3Vector.x + outside.z * direction3Vector.z == 0)
                return orientation;
        }

        return faceViewer(viewDirection);
    }

    private boolean resolveNeighbour(
            ChunkInstance chunkInstance,
            int subChunkY,
            int packedXYZ,
            Direction3Vector direction3Vector) {

        this.neighbourChunkInstance = chunkInstance;
        this.neighbourSubChunkY = subChunkY;
        this.neighbourPackedXYZ = ChunkCoordinateUtility.getNeighborAndWrap(packedXYZ, direction3Vector);

        if (!ChunkCoordinateUtility.isAtEdge(packedXYZ, direction3Vector))
            return true;

        if (direction3Vector == Direction3Vector.UP || direction3Vector == Direction3Vector.DOWN) {

            this.neighbourSubChunkY += direction3Vector.y;
            return neighbourSubChunkY >= 0 && neighbourSubChunkY < worldHeight;
        }

        this.neighbourChunkInstance =
                chunkInstance.getChunkNeighbors().getNeighborChunk(direction3Vector.to2D().index);

        return neighbourChunkInstance != null;
    }

    private short faceViewer(Vector3 viewDirection) {

        if (viewDirection == null)
            return WorldSetting.DEFAULT_BLOCK_ORIENTATION;

        Direction3Vector outside = Math.abs(viewDirection.x) >= Math.abs(viewDirection.z)
                ? Direction3Vector.getDirectionX(viewDirection.x > 0 ? -1 : 1)
                : Direction3Vector.getDirectionZ(viewDirection.z > 0 ? -1 : 1);

        return ConstructPlacementUtility.encodeOrientation(Direction3Vector.UP, outside.ordinal());
    }

    // Edit \\

    private void editCell(
            ChunkInstance chunkInstance,
            int subChunkY,
            int packedXYZ,
            short blockID,
            int mask,
            short orientation) {

        SubChunkInstance subChunkInstance = chunkInstance.getSubChunk(subChunkY);
        ChunkDataSyncContainer chunkDataSyncContainer = chunkInstance.getChunkDataSyncContainer();

        chunkDataSyncContainer.acquire();

        try {
            short priorBlockID = subChunkInstance.getBlock(packedXYZ);
            int priorMask = subChunkInstance.getSubBlockMask(packedXYZ);
            short priorOrientation = subChunkInstance.getBlockRotationPaletteHandle().getBlock(packedXYZ);
            short priorCoverage = subChunkInstance.getCoverage(packedXYZ);

            writeCell(subChunkInstance, packedXYZ, blockID, mask, orientation);
            saveManager.recordCell(chunkInstance, subChunkY, packedXYZ, priorBlockID, priorMask, priorOrientation,
                    priorCoverage);
            settleCell(chunkInstance, subChunkY, packedXYZ);
        } finally {
            chunkDataSyncContainer.release();
        }

        settleNeighbours(chunkInstance, subChunkY, packedXYZ);
    }

    public boolean restoreCell(ChunkInstance chunkInstance, int subChunkY, int packedXYZ) {

        boolean restored;
        ChunkDataSyncContainer chunkDataSyncContainer = chunkInstance.getChunkDataSyncContainer();

        chunkDataSyncContainer.acquire();

        try {
            restored = saveManager.restoreCell(chunkInstance, subChunkY, packedXYZ);

            if (restored)
                settleCell(chunkInstance, subChunkY, packedXYZ);
        } finally {
            chunkDataSyncContainer.release();
        }

        if (restored)
            settleNeighbours(chunkInstance, subChunkY, packedXYZ);

        return restored;
    }

    public void layCell(
            ChunkInstance chunkInstance,
            int subChunkY,
            int packedXYZ,
            short blockID,
            int mask,
            short orientation,
            short coverage) {

        ChunkDataSyncContainer chunkDataSyncContainer = chunkInstance.getChunkDataSyncContainer();

        chunkDataSyncContainer.acquire();

        try {
            writeCell(chunkInstance.getSubChunk(subChunkY), packedXYZ, blockID, mask, orientation);
            chunkInstance.getSubChunk(subChunkY).setCoverage(packedXYZ, coverage);
            settleCell(chunkInstance, subChunkY, packedXYZ);
        } finally {
            chunkDataSyncContainer.release();
        }

        settleNeighbours(chunkInstance, subChunkY, packedXYZ);
    }

    private void settleCell(ChunkInstance chunkInstance, int subChunkY, int packedXYZ) {

        liquidManager.wakeLiquid(chunkInstance, subChunkY, packedXYZ);
        rebuildColumn(chunkInstance, subChunkY, packedXYZ);
        settleSnow(chunkInstance, subChunkY, packedXYZ);
        mergeAndRender(chunkInstance);
    }

    private void settleSnow(ChunkInstance chunkInstance, int subChunkY, int packedXYZ) {

        int blockX = Coordinate3Int.unpackX(packedXYZ);
        int blockZ = Coordinate3Int.unpackZ(packedXYZ);
        int blockY = subChunkY * chunkSize + Coordinate3Int.unpackY(packedXYZ);

        if (ColumnHeightUtility.findColumnTop(chunkInstance, blockManager, blockX, blockZ) > blockY + 1)
            return;

        snowManager.bare(chunkInstance, blockX, blockZ);

        int groundSubChunkY = (ColumnHeightUtility.findColumnTop(
                chunkInstance, blockManager, blockX, blockZ, blockY) - 1) / chunkSize;

        if (groundSubChunkY < subChunkY - 1
                || groundSubChunkY < subChunkY && !ChunkCoordinateUtility.isAtEdge(packedXYZ, Direction3Vector.DOWN))
            rebuildSubChunk(chunkInstance, groundSubChunkY);
    }

    private void settleNeighbours(ChunkInstance chunkInstance, int subChunkY, int packedXYZ) {

        invalidateChunk(chunkInstance.getCoordinate());

        for (Direction2Vector direction : Direction2Vector.VALUES)
            if (isAtLateralEdge(packedXYZ, direction))
                rebuildNeighbourChunk(chunkInstance, subChunkY, packedXYZ, direction);
    }

    public void writeCell(
            SubChunkInstance subChunkInstance,
            int packedXYZ,
            short blockID,
            int mask,
            short orientation) {

        subChunkInstance.setSubBlocks(packedXYZ, blockID, mask);
        subChunkInstance.getBlockRotationPaletteHandle().setBlock(packedXYZ, orientation);

        if (mask == GeometrySetting.SUB_BLOCK_MASK_EMPTY)
            return;

        if (blockManager.getBlockHandleFromBlockID(blockID).melts())
            subChunkInstance.beginMelting();

        if (mask == GeometrySetting.SUB_BLOCK_MASK_FULL
                && blockManager.getGeometryFromBlockID(blockID) == DynamicGeometryType.LIQUID)
            subChunkInstance.setLiquidLevel(packedXYZ, WorldSetting.LIQUID_LEVEL_MAX);
    }

    // Melt \\

    public void meltCell(ChunkInstance chunkInstance, int subChunkY, int packedXYZ, int mask) {

        SubChunkInstance subChunkInstance = chunkInstance.getSubChunk(subChunkY);
        short priorBlockID = subChunkInstance.getBlock(packedXYZ);
        int priorMask = subChunkInstance.getSubBlockMask(packedXYZ);
        short orientation = subChunkInstance.getBlockRotationPaletteHandle().getBlock(packedXYZ);
        short priorCoverage = subChunkInstance.getCoverage(packedXYZ);

        writeCell(subChunkInstance, packedXYZ, priorBlockID, mask, orientation);
        saveManager.recordCell(chunkInstance, subChunkY, packedXYZ, priorBlockID, priorMask, orientation,
                priorCoverage);
        liquidManager.wakeLiquid(chunkInstance, subChunkY, packedXYZ);
    }

    // Rebuild \\

    private boolean isAtLateralEdge(int packedXYZ, Direction2Vector direction2Vector) {

        if (direction2Vector.x != 0
                && !ChunkCoordinateUtility.isAtEdge(packedXYZ, Direction3Vector.getDirectionX(direction2Vector.x)))
            return false;

        return direction2Vector.y == 0
                || ChunkCoordinateUtility.isAtEdge(packedXYZ, Direction3Vector.getDirectionZ(direction2Vector.y));
    }

    private void rebuildNeighbourChunk(
            ChunkInstance chunkInstance,
            int subChunkY,
            int packedXYZ,
            Direction2Vector direction2Vector) {

        ChunkInstance neighbourChunkInstance =
                chunkInstance.getChunkNeighbors().getNeighborChunk(direction2Vector.index);

        if (neighbourChunkInstance == null)
            return;

        ChunkDataSyncContainer neighbourChunkDataSyncContainer = neighbourChunkInstance.getChunkDataSyncContainer();

        neighbourChunkDataSyncContainer.acquire();

        try {
            rebuildColumn(neighbourChunkInstance, subChunkY, packedXYZ);
            mergeAndRender(neighbourChunkInstance);
        } finally {
            neighbourChunkDataSyncContainer.release();
        }

        invalidateChunk(neighbourChunkInstance.getCoordinate());
    }

    private void rebuildColumn(ChunkInstance chunkInstance, int subChunkY, int packedXYZ) {

        rebuildSubChunk(chunkInstance, subChunkY);

        if (ChunkCoordinateUtility.isAtEdge(packedXYZ, Direction3Vector.DOWN) && subChunkY > 0)
            rebuildSubChunk(chunkInstance, subChunkY - 1);

        if (ChunkCoordinateUtility.isAtEdge(packedXYZ, Direction3Vector.UP) && subChunkY < worldHeight - 1)
            rebuildSubChunk(chunkInstance, subChunkY + 1);
    }

    private void rebuildSubChunk(ChunkInstance chunkInstance, int subChunkY) {
        dynamicGeometryManager.buildSubChunk(dynamicGeometryAsyncContainer, chunkInstance, subChunkY);
    }

    private void mergeAndRender(ChunkInstance chunkInstance) {

        chunkInstance.merge();
        worldRenderManager.addChunkInstance(chunkInstance);
    }

    private void invalidateChunk(long chunkCoordinate) {

        worldStreamManager.invalidateMegaForChunk(chunkCoordinate);
        worldStreamManager.invalidateChunkBatch(chunkCoordinate);
    }

    // Coverage \\

    public boolean editCoverage(BlockCastStruct blockCastStruct, short coverage) {

        ChunkInstance chunkInstance = worldStreamManager.getChunkInstance(blockCastStruct.getChunkCoordinate());

        if (chunkInstance == null)
            return false;

        int subChunkY = blockCastStruct.getSubChunkY();
        ChunkDataSyncContainer chunkDataSyncContainer = chunkInstance.getChunkDataSyncContainer();

        chunkDataSyncContainer.acquire();

        try {
            SubChunkInstance subChunkInstance = chunkInstance.getSubChunk(subChunkY);
            int packedXYZ = toHitXYZ(blockCastStruct);
            short priorCoverage = subChunkInstance.getCoverage(packedXYZ);

            subChunkInstance.setCoverage(packedXYZ, coverage);
            saveManager.recordCell(
                    chunkInstance, subChunkY, packedXYZ,
                    subChunkInstance.getBlock(packedXYZ), subChunkInstance.getSubBlockMask(packedXYZ),
                    subChunkInstance.getBlockRotationPaletteHandle().getBlock(packedXYZ), priorCoverage);

            rebuildSubChunk(chunkInstance, subChunkY);
            mergeAndRender(chunkInstance);
        } finally {
            chunkDataSyncContainer.release();
        }

        invalidateChunk(chunkInstance.getCoordinate());

        return true;
    }

    // Accessible \\

    public short getCoverage(BlockCastStruct blockCastStruct) {

        ChunkInstance chunkInstance = worldStreamManager.getChunkInstance(blockCastStruct.getChunkCoordinate());

        if (chunkInstance == null)
            return WorldSetting.COVERAGE_NONE;

        return chunkInstance.getSubChunk(blockCastStruct.getSubChunkY()).getCoverage(toHitXYZ(blockCastStruct));
    }

    public short getContent(BlockCastStruct blockCastStruct) {

        ChunkInstance chunkInstance = worldStreamManager.getChunkInstance(blockCastStruct.getChunkCoordinate());

        if (chunkInstance == null)
            return ContentSetting.CONTENT_NONE;

        return chunkInstance.getSubChunk(blockCastStruct.getSubChunkY()).getContent(toHitXYZ(blockCastStruct));
    }

    public int getSubBlockMask(BlockCastStruct blockCastStruct) {

        ChunkInstance chunkInstance = worldStreamManager.getChunkInstance(blockCastStruct.getChunkCoordinate());

        if (chunkInstance == null)
            return GeometrySetting.SUB_BLOCK_MASK_FULL;

        return chunkInstance.getSubChunk(blockCastStruct.getSubChunkY()).getSubBlockMask(toHitXYZ(blockCastStruct));
    }
}
