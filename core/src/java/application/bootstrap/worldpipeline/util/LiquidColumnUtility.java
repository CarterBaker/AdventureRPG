package application.bootstrap.worldpipeline.util;

import application.bootstrap.geometrypipeline.dynamicgeometrymanager.DynamicGeometryType;
import application.bootstrap.worldpipeline.WorldSetting;
import application.bootstrap.worldpipeline.block.BlockHandle;
import application.bootstrap.worldpipeline.blockmanager.BlockManager;
import application.bootstrap.worldpipeline.chunk.ChunkInstance;
import application.bootstrap.worldpipeline.subchunk.SubChunkInstance;
import engine.root.EngineSetting;
import engine.root.EngineUtility;
import engine.util.mathematics.extras.Coordinate3Int;

public class LiquidColumnUtility extends EngineUtility {

    /*
     * Block-space liquid queries shared by anything that needs to know where
     * a water surface actually is — SwimBranch, and WaveManager deciding
     * whether a camera is under the sea. findWaterY() is the one place that
     * decides which liquid a position stands in, a passing wave crest over
     * the open air above the tide line included. totalY follows the same
     * convention as WorldPositionUtility.findSafeSpawnHeight: an absolute
     * block Y, unrolled across every subchunk in the column
     * (0..WORLD_HEIGHT * CHUNK_SIZE), not a chunk-local coordinate.
     */

    // Lookup \\

    public static BlockHandle getBlockAt(
            ChunkInstance chunkInstance,
            BlockManager blockManager,
            int blockX,
            int totalY,
            int blockZ) {

        if (totalY < 0 || totalY >= EngineSetting.WORLD_HEIGHT_BLOCKS)
            return null;

        int subChunkIndex = totalY / EngineSetting.CHUNK_SIZE;
        int localY = totalY % EngineSetting.CHUNK_SIZE;

        SubChunkInstance subChunkInstance = chunkInstance.getSubChunk(subChunkIndex);
        short blockID = subChunkInstance.getBlock(blockX, localY, blockZ);

        return blockManager.getBlockHandleFromBlockID(blockID);
    }

    public static boolean isLiquid(BlockHandle blockHandle) {
        return blockHandle != null && blockHandle.getGeometry() == DynamicGeometryType.LIQUID;
    }

    public static boolean isTidal(ChunkInstance chunkInstance, int blockX, int totalY, int blockZ) {

        if (totalY < 0 || totalY >= EngineSetting.WORLD_HEIGHT_BLOCKS)
            return false;

        SubChunkInstance subChunkInstance = chunkInstance.getSubChunk(totalY / EngineSetting.CHUNK_SIZE);

        return subChunkInstance.isLiquidTidal(Coordinate3Int.pack(blockX, totalY % EngineSetting.CHUNK_SIZE, blockZ));
    }

    // Water \\

    public static int findWaterY(
            ChunkInstance chunkInstance,
            BlockManager blockManager,
            int blockX,
            int totalY,
            int blockZ,
            float tideSurfaceHeight) {

        if (isLiquid(getBlockAt(chunkInstance, blockManager, blockX, totalY, blockZ)))
            return totalY;

        int beneathTideY = (int) Math.floor(tideSurfaceHeight) - 1;

        if (totalY <= beneathTideY)
            return EngineSetting.INDEX_NOT_FOUND;

        boolean tidalBeneath = isLiquid(getBlockAt(chunkInstance, blockManager, blockX, beneathTideY, blockZ))
                && isTidal(chunkInstance, blockX, beneathTideY, blockZ);

        return tidalBeneath ? beneathTideY : EngineSetting.INDEX_NOT_FOUND;
    }

    // Surface \\

    public static float findSurfaceHeight(
            ChunkInstance chunkInstance,
            BlockManager blockManager,
            int blockX,
            int fromTotalY,
            int blockZ) {

        BlockHandle startBlockHandle = getBlockAt(chunkInstance, blockManager, blockX, fromTotalY, blockZ);

        if (!isLiquid(startBlockHandle))
            return WorldSetting.LIQUID_NO_SURFACE;

        short liquidBlockID = startBlockHandle.getBlockID();
        int scanY = Math.max(0, fromTotalY);

        for (; scanY < EngineSetting.WORLD_HEIGHT_BLOCKS; scanY++) {

            int subChunkIndex = scanY / EngineSetting.CHUNK_SIZE;
            int localY = scanY % EngineSetting.CHUNK_SIZE;

            SubChunkInstance subChunkInstance = chunkInstance.getSubChunk(subChunkIndex);
            short blockID = subChunkInstance.getBlock(blockX, localY, blockZ);

            if (blockID != liquidBlockID)
                return scanY;

            int level = subChunkInstance.getLiquidLevel(blockX, localY, blockZ);

            if (level < WorldSetting.LIQUID_LEVEL_MAX)
                return scanY + ((float) level / WorldSetting.LIQUID_LEVEL_MAX);
        }

        return EngineSetting.WORLD_HEIGHT_BLOCKS;
    }

    // Floor \\

    public static float findFloorHeight(
            ChunkInstance chunkInstance,
            BlockManager blockManager,
            int blockX,
            int fromTotalY,
            int blockZ,
            int minTotalY) {

        int floorLimit = Math.max(0, minTotalY);

        for (int scanY = fromTotalY; scanY >= floorLimit; scanY--) {

            BlockHandle blockHandle = getBlockAt(chunkInstance, blockManager, blockX, scanY, blockZ);

            if (!isLiquid(blockHandle))
                return scanY + 1;
        }

        return floorLimit;
    }
}