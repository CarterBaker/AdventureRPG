package application.bootstrap.worldpipeline.util;

import java.util.concurrent.ThreadLocalRandom;

import application.bootstrap.geometrypipeline.dynamicgeometrymanager.DynamicGeometryType;
import application.bootstrap.worldpipeline.WorldSetting;
import application.bootstrap.worldpipeline.block.BlockHandle;
import application.bootstrap.worldpipeline.blockmanager.BlockManager;
import application.bootstrap.worldpipeline.chunk.ChunkInstance;
import application.bootstrap.worldpipeline.grid.GridInstance;
import application.bootstrap.worldpipeline.subchunk.SubChunkInstance;
import application.bootstrap.worldpipeline.world.GlobeFrameStruct;
import application.bootstrap.worldpipeline.world.WorldHandle;
import application.bootstrap.worldpipeline.world.WorldPositionStruct;
import engine.root.EngineSetting;
import engine.root.EngineUtility;
import engine.util.mathematics.extras.Coordinate2Long;
import engine.util.mathematics.vectors.Vector2Int;
import engine.util.mathematics.vectors.Vector3;

public class WorldPositionUtility extends EngineUtility {

    /*
     * Spawn helpers: picks a random chunk inside a world and finds the nearest
     * safe standing height in a column, or with findStandingHeight() the
     * standing height nearest a height asked for. settleChunk() is the one place a
     * chunk-local position that has moved past its chunk's edge is handed to
     * the chunk it now lies in, wrapped around the world. toCanonical() gives
     * a position a grid holds in its chart as the face cell it stands on, its
     * chunk-local position turned into that face's axes, for anything kept
     * past the grid, such as a save.
     */

    // Chunks \\

    public static long getRandomChunk(WorldHandle worldHandle) {

        if (worldHandle.isGlobe()) {

            int faceChunks = GlobeUtility.getFaceChunks(worldHandle);
            int face = ThreadLocalRandom.current().nextInt(0, WorldSetting.GLOBE_FACE_COUNT);

            return Coordinate2Long.pack(
                    (int) GlobeUtility.faceOriginX(face, faceChunks)
                    + ThreadLocalRandom.current().nextInt(0, faceChunks),
                    ThreadLocalRandom.current().nextInt(0, faceChunks));
        }

        Vector2Int scale = worldHandle.getWorldScale();

        int maxX = scale.x / EngineSetting.CHUNK_SIZE;
        int maxY = scale.y / EngineSetting.CHUNK_SIZE;

        int x = ThreadLocalRandom.current().nextInt(0, maxX);
        int y = ThreadLocalRandom.current().nextInt(0, maxY);

        return Coordinate2Long.pack(x, y);
    }

    public static void settleChunk(WorldHandle worldHandle, WorldPositionStruct worldPositionStruct) {

        Vector3 position = worldPositionStruct.getPosition();
        int chunkOffsetX = Math.floorDiv((int) Math.floor(position.x), EngineSetting.CHUNK_SIZE);
        int chunkOffsetZ = Math.floorDiv((int) Math.floor(position.z), EngineSetting.CHUNK_SIZE);
        long chunkCoordinate = Coordinate2Long.add(
                worldPositionStruct.getChunkCoordinate(), chunkOffsetX, chunkOffsetZ);

        WorldWrapUtility.wrapAroundChunk(position);
        worldPositionStruct.setChunkCoordinate(WorldWrapUtility.wrapAroundWorld(worldHandle, chunkCoordinate));
    }

    public static void toCanonical(
            GridInstance gridInstance,
            WorldPositionStruct chartWorldPositionStruct,
            GlobeFrameStruct globeFrameStruct,
            WorldPositionStruct outWorldPositionStruct) {

        gridInstance.resolveFrame(chartWorldPositionStruct.getChunkCoordinate(), globeFrameStruct);

        Vector3 position = chartWorldPositionStruct.getPosition();
        float center = EngineSetting.CHUNK_SIZE * EngineSetting.HALF;
        float x = position.x - center;
        float z = position.z - center;
        int turns = globeFrameStruct.getTurns();

        outWorldPositionStruct.setChunkCoordinate(globeFrameStruct.getCanonicalCoordinate());
        outWorldPositionStruct.getPosition().set(
                (float) GlobeUtility.turnX(x, z, turns) + center,
                position.y,
                (float) GlobeUtility.turnZ(x, z, turns) + center);
    }

    // Spawn Height \\

    public static int findSafeSpawnHeight(
            ChunkInstance chunkInstance,
            BlockManager blockManager,
            int blockX,
            int totalY,
            int blockZ) {

        if (totalY >= 0 && totalY < EngineSetting.WORLD_HEIGHT * EngineSetting.CHUNK_SIZE) {

            int subChunkIndex = totalY / EngineSetting.CHUNK_SIZE;
            int localY = totalY % EngineSetting.CHUNK_SIZE;

            SubChunkInstance subChunkInstance = chunkInstance.getSubChunk(subChunkIndex);
            short blockId = subChunkInstance.getBlock(blockX, localY, blockZ);
            BlockHandle blockHandle = blockManager.getBlockHandleFromBlockID(blockId);

            if (blockHandle.getGeometry() == DynamicGeometryType.NONE && totalY > 0) {

                int belowSubChunk = (totalY - 1) / EngineSetting.CHUNK_SIZE;
                int belowLocalY = (totalY - 1) % EngineSetting.CHUNK_SIZE;

                SubChunkInstance belowSubChunkInstance = chunkInstance.getSubChunk(belowSubChunk);
                short belowBlockId = belowSubChunkInstance.getBlock(blockX, belowLocalY, blockZ);
                BlockHandle belowBlockHandle = blockManager.getBlockHandleFromBlockID(belowBlockId);

                if (belowBlockHandle.getGeometry() != DynamicGeometryType.NONE)
                    return totalY;
            }
        }

        // Search from top down
        for (int subChunkIndex = EngineSetting.WORLD_HEIGHT - 1; subChunkIndex >= 0; subChunkIndex--) {
            SubChunkInstance subChunkInstance = chunkInstance.getSubChunk(subChunkIndex);

            for (int localY = EngineSetting.CHUNK_SIZE - 1; localY >= 0; localY--) {
                short blockId = subChunkInstance.getBlock(blockX, localY, blockZ);
                BlockHandle blockHandle = blockManager.getBlockHandleFromBlockID(blockId);

                if (blockHandle.getGeometry() != DynamicGeometryType.NONE) {
                    int totalYHere = subChunkIndex * EngineSetting.CHUNK_SIZE + localY;

                    if (localY + 1 < EngineSetting.CHUNK_SIZE) {
                        // Above block is in same subchunk
                        short aboveBlockId = subChunkInstance.getBlock(blockX, localY + 1, blockZ);
                        BlockHandle aboveBlockHandle = blockManager.getBlockHandleFromBlockID(aboveBlockId);

                        if (aboveBlockHandle.getGeometry() == DynamicGeometryType.NONE) {
                            return totalYHere + 1;
                        }
                    } else if (subChunkIndex + 1 < EngineSetting.WORLD_HEIGHT) {
                        // Above block is in next subchunk
                        SubChunkInstance aboveSubChunkInstance = chunkInstance.getSubChunk(subChunkIndex + 1);
                        short aboveBlockId = aboveSubChunkInstance.getBlock(blockX, 0, blockZ);
                        BlockHandle aboveBlockHandle = blockManager.getBlockHandleFromBlockID(aboveBlockId);

                        if (aboveBlockHandle.getGeometry() == DynamicGeometryType.NONE) {
                            return totalYHere + 1;
                        }
                    }
                }
            }
        }

        return -1;
    }

    public static int findStandingHeight(
            ChunkInstance chunkInstance,
            BlockManager blockManager,
            int blockX,
            int totalY,
            int blockZ,
            int reach) {

        for (int step = 0; step <= reach * EngineSetting.RADIUS_SIDES; step++) {

            int y = totalY + ((step & 1) == 0 ? -(step >> 1) : (step + 1) >> 1);

            if (isStandable(chunkInstance, blockManager, blockX, y, blockZ))
                return y;
        }

        return EngineSetting.INDEX_NOT_FOUND;
    }

    private static boolean isStandable(
            ChunkInstance chunkInstance,
            BlockManager blockManager,
            int blockX,
            int totalY,
            int blockZ) {
        return totalY > 0 && totalY + 1 < EngineSetting.WORLD_HEIGHT * EngineSetting.CHUNK_SIZE
                && !isSolid(chunkInstance, blockManager, blockX, totalY, blockZ)
                && !isSolid(chunkInstance, blockManager, blockX, totalY + 1, blockZ)
                && isSolid(chunkInstance, blockManager, blockX, totalY - 1, blockZ);
    }

    private static boolean isSolid(
            ChunkInstance chunkInstance,
            BlockManager blockManager,
            int blockX,
            int totalY,
            int blockZ) {

        short blockID = chunkInstance.getSubChunk(totalY / EngineSetting.CHUNK_SIZE)
                .getBlock(blockX, totalY % EngineSetting.CHUNK_SIZE, blockZ);

        return blockManager.getBlockHandleFromBlockID(blockID).getGeometry() != DynamicGeometryType.NONE;
    }
}
