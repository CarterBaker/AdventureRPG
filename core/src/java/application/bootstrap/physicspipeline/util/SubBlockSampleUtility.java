package application.bootstrap.physicspipeline.util;

import application.bootstrap.geometrypipeline.GeometrySetting;
import application.bootstrap.geometrypipeline.dynamicgeometrymanager.DynamicGeometryType;
import application.bootstrap.worldpipeline.WorldSetting;
import application.bootstrap.worldpipeline.block.BlockHandle;
import application.bootstrap.worldpipeline.blockmanager.BlockManager;
import application.bootstrap.worldpipeline.chunk.ChunkInstance;
import application.bootstrap.worldpipeline.subchunk.SubChunkInstance;
import application.bootstrap.worldpipeline.util.SubBlockUtility;
import application.bootstrap.worldpipeline.worldstreammanager.WorldStreamManager;
import engine.root.EngineSetting;
import engine.root.EngineUtility;
import engine.util.mathematics.extras.Coordinate2Long;
import engine.util.mathematics.extras.Coordinate3Int;

public class SubBlockSampleUtility extends EngineUtility {

    /*
     * Sub-block-space world queries for physics. A sub-cell is addressed in
     * sub-block units measured from the corner of a chunk — X and Z relative
     * to that chunk and free to run into its neighbors, Y absolute across the
     * whole column — which is exactly how an entity's chunk-local position
     * scales into sub-blocks. A whole block answers for all eight of its
     * sub-cells and an absent octant of a subdivided block reads as empty,
     * so collision and raycasting see sub-blocks at their true size. Every
     * read is a value read, never realizing a virtual subchunk's storage.
     */

    // Settings
    private static final int CHUNK_SIZE = EngineSetting.CHUNK_SIZE;
    private static final int WORLD_TOP_CELL = EngineSetting.WORLD_HEIGHT * EngineSetting.CHUNK_SIZE;

    // Lookup \\

    public static BlockHandle getSubBlockAt(
            WorldStreamManager worldStreamManager,
            BlockManager blockManager,
            long chunkCoordinate,
            int subX, int subY, int subZ) {

        SubChunkInstance subChunk = resolveSubChunk(worldStreamManager, chunkCoordinate, subX, subY, subZ);

        if (subChunk == null)
            return null;

        int cellXYZ = resolveCell(subX, subY, subZ);

        int octant = SubBlockUtility.getOctant(
                Math.floorMod(subX, EngineSetting.SUB_BLOCK_DIVISIONS),
                Math.floorMod(subY, EngineSetting.SUB_BLOCK_DIVISIONS),
                Math.floorMod(subZ, EngineSetting.SUB_BLOCK_DIVISIONS));

        if (!SubBlockUtility.hasOctant(subChunk.getSubBlockMask(cellXYZ), octant))
            return null;

        BlockHandle blockHandle = blockManager.getBlockHandleFromBlockID(subChunk.getBlock(cellXYZ));

        return blockHandle.getGeometry() == DynamicGeometryType.NONE ? null : blockHandle;
    }

    // The packed coverage laid over the block holding the sub-cell, bare when its chunk is not loaded
    public static short getCoverageAt(
            WorldStreamManager worldStreamManager,
            long chunkCoordinate,
            int subX, int subY, int subZ) {

        SubChunkInstance subChunk = resolveSubChunk(worldStreamManager, chunkCoordinate, subX, subY, subZ);

        return subChunk != null ? subChunk.getCoverage(resolveCell(subX, subY, subZ)) : WorldSetting.COVERAGE_NONE;
    }

    // The subchunk holding the sub-cell, across into a neighboring chunk; null above or below the world or unloaded
    private static SubChunkInstance resolveSubChunk(
            WorldStreamManager worldStreamManager,
            long chunkCoordinate,
            int subX, int subY, int subZ) {

        int cellX = Math.floorDiv(subX, EngineSetting.SUB_BLOCK_DIVISIONS);
        int cellY = Math.floorDiv(subY, EngineSetting.SUB_BLOCK_DIVISIONS);
        int cellZ = Math.floorDiv(subZ, EngineSetting.SUB_BLOCK_DIVISIONS);

        if (cellY < 0 || cellY >= WORLD_TOP_CELL)
            return null;

        int chunkOffsetX = Math.floorDiv(cellX, CHUNK_SIZE);
        int chunkOffsetZ = Math.floorDiv(cellZ, CHUNK_SIZE);

        if (chunkOffsetX != 0 || chunkOffsetZ != 0)
            chunkCoordinate = Coordinate2Long.add(chunkCoordinate, chunkOffsetX, chunkOffsetZ);

        ChunkInstance chunk = worldStreamManager.getChunkInstance(chunkCoordinate);

        return chunk != null ? chunk.getSubChunk(cellY / CHUNK_SIZE) : null;
    }

    // The sub-cell's block, packed within its subchunk
    private static int resolveCell(int subX, int subY, int subZ) {
        return Coordinate3Int.pack(
                Math.floorMod(Math.floorDiv(subX, EngineSetting.SUB_BLOCK_DIVISIONS), CHUNK_SIZE),
                Math.floorDiv(subY, EngineSetting.SUB_BLOCK_DIVISIONS) % CHUNK_SIZE,
                Math.floorMod(Math.floorDiv(subZ, EngineSetting.SUB_BLOCK_DIVISIONS), CHUNK_SIZE));
    }

    public static boolean isSolid(
            WorldStreamManager worldStreamManager,
            BlockManager blockManager,
            long chunkCoordinate,
            int subX, int subY, int subZ) {

        if (subY < 0)
            return true;

        BlockHandle blockHandle = getSubBlockAt(worldStreamManager, blockManager, chunkCoordinate, subX, subY, subZ);

        return blockHandle != null && blockHandle.getGeometry() != DynamicGeometryType.LIQUID;
    }

    // Conversion \\

    // The sub-cell index holding a coordinate given in blocks
    public static int toSub(float blocks) {
        return (int) Math.floor(blocks / GeometrySetting.SUB_BLOCK_SIZE);
    }
}
