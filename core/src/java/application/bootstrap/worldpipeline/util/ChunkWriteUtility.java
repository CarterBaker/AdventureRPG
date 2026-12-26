package application.bootstrap.worldpipeline.util;

import application.bootstrap.geometrypipeline.GeometrySetting;
import application.bootstrap.worldpipeline.WorldSetting;
import application.bootstrap.worldpipeline.subchunk.SubChunkInstance;
import engine.root.EngineSetting;
import engine.root.EngineUtility;
import engine.util.mathematics.extras.Coordinate3Int;

public final class ChunkWriteUtility extends EngineUtility {

    /*
     * The one way world generation writes a block into a chunk column after
     * its terrain is laid: constructs, roads, passages and settlement walls
     * all go through here. A write sets the block whole or as a sub-block mask, its
     * orientation, and fills or empties its liquid, and a write outside the
     * world's height is dropped, so a caller never checks the column's ends.
     * Coverage and content are written after their block, since writing a
     * block bares and empties it.
     */

    // Write \\

    public static void writeBlock(
            SubChunkInstance[] subChunks,
            int localX,
            int worldY,
            int localZ,
            short blockID,
            short orientation,
            int mask,
            boolean liquid) {

        if (worldY < 0 || worldY >= EngineSetting.WORLD_HEIGHT_BLOCKS)
            return;

        SubChunkInstance subChunkInstance = subChunks[worldY / EngineSetting.CHUNK_SIZE];
        int packedXYZ = Coordinate3Int.pack(localX, worldY % EngineSetting.CHUNK_SIZE, localZ);

        subChunkInstance.setSubBlocks(packedXYZ, blockID, mask);
        subChunkInstance.getBlockRotationPaletteHandle().setBlock(packedXYZ, orientation);
        subChunkInstance.setLiquidLevel(packedXYZ,
                liquid ? WorldSetting.LIQUID_LEVEL_MAX : WorldSetting.LIQUID_LEVEL_EMPTY);
    }

    public static void writeCoverage(SubChunkInstance[] subChunks, int localX, int worldY, int localZ, short coverage) {

        if (worldY < 0 || worldY >= EngineSetting.WORLD_HEIGHT_BLOCKS)
            return;

        subChunks[worldY / EngineSetting.CHUNK_SIZE].setCoverage(
                Coordinate3Int.pack(localX, worldY % EngineSetting.CHUNK_SIZE, localZ),
                coverage);
    }

    public static void writeContent(SubChunkInstance[] subChunks, int localX, int worldY, int localZ, short content) {

        if (worldY < 0 || worldY >= EngineSetting.WORLD_HEIGHT_BLOCKS)
            return;

        subChunks[worldY / EngineSetting.CHUNK_SIZE].setContent(
                Coordinate3Int.pack(localX, worldY % EngineSetting.CHUNK_SIZE, localZ),
                content);
    }

    public static void writeSolid(SubChunkInstance[] subChunks, int localX, int worldY, int localZ, short blockID) {
        writeBlock(
                subChunks, localX, worldY, localZ, blockID,
                WorldSetting.DEFAULT_BLOCK_ORIENTATION, GeometrySetting.SUB_BLOCK_MASK_FULL, false);
    }

    public static void clearBlock(SubChunkInstance[] subChunks, int localX, int worldY, int localZ) {
        writeBlock(
                subChunks, localX, worldY, localZ, EngineSetting.REGISTRY_RESERVED_ID,
                WorldSetting.DEFAULT_BLOCK_ORIENTATION, GeometrySetting.SUB_BLOCK_MASK_EMPTY, false);
    }

    public static void writeStillLiquid(
            SubChunkInstance[] subChunks,
            int localX,
            int worldY,
            int localZ,
            short liquidBlockID) {

        if (worldY < 0 || worldY >= EngineSetting.WORLD_HEIGHT_BLOCKS)
            return;

        clearBlock(subChunks, localX, worldY, localZ);
        subChunks[worldY / EngineSetting.CHUNK_SIZE].writeStillLiquid(
                Coordinate3Int.pack(localX, worldY % EngineSetting.CHUNK_SIZE, localZ), liquidBlockID);
    }

    public static boolean isFilled(SubChunkInstance[] subChunks, int localX, int worldY, int localZ) {
        return worldY >= 0 && worldY < EngineSetting.WORLD_HEIGHT_BLOCKS
                && !subChunks[worldY / EngineSetting.CHUNK_SIZE].isAir(
                        Coordinate3Int.pack(localX, worldY % EngineSetting.CHUNK_SIZE, localZ));
    }

    public static void clearColumn(SubChunkInstance[] subChunks, int localX, int fromY, int toY, int localZ) {
        for (int worldY = Math.max(fromY, 0); worldY <= Math.min(toY, EngineSetting.WORLD_HEIGHT_BLOCKS - 1); worldY++)
            clearBlock(subChunks, localX, worldY, localZ);
    }
}
