package application.bootstrap.worldpipeline.util;

import application.bootstrap.worldpipeline.WorldSetting;
import engine.root.EngineSetting;
import engine.root.EngineUtility;
import engine.util.mathematics.extras.Coordinate3Int;
import engine.util.mathematics.extras.Direction3Vector;

public class ChunkCoordinateUtility extends EngineUtility {

    /*
     * Every block coordinate of one chunk, packed by Coordinate3Int in Y-Z-X order, precomputed once with the
     * interior columns that never touch the chunk's sides, and the index, neighbour and edge arithmetic geometry and
     * simulation loops step through them with.
     */

    // Tables
    private static final int[] blockCoordinates = buildBlockCoordinates();
    private static final int[] interiorBlockCoordinates = buildInteriorBlockCoordinates();

    // Tables \\

    private static int[] buildBlockCoordinates() {

        int[] coordinates = new int[WorldSetting.CHUNK_BLOCK_COUNT];
        int index = 0;

        for (int y = 0; y < EngineSetting.CHUNK_SIZE; y++)
            for (int z = 0; z < EngineSetting.CHUNK_SIZE; z++)
                for (int x = 0; x < EngineSetting.CHUNK_SIZE; x++)
                    coordinates[index++] = Coordinate3Int.pack(x, y, z);

        return coordinates;
    }

    private static int[] buildInteriorBlockCoordinates() {

        int[] coordinates = new int[WorldSetting.CHUNK_INTERIOR_BLOCK_COUNT];
        int index = 0;

        for (int y = 0; y < EngineSetting.CHUNK_SIZE; y++)
            for (int z = 1; z < WorldSetting.CHUNK_COORDINATE_MAX; z++)
                for (int x = 1; x < WorldSetting.CHUNK_COORDINATE_MAX; x++)
                    coordinates[index++] = Coordinate3Int.pack(x, y, z);

        return coordinates;
    }

    // Accessible \\

    public static int getBlockCoordinate(int index) {
        return blockCoordinates[index];
    }

    public static int[] getInteriorBlockCoordinates() {
        return interiorBlockCoordinates;
    }

    public static int getIndex(int packed) {

        int x = Coordinate3Int.unpackX(packed) & WorldSetting.CHUNK_COORDINATE_MASK;
        int y = Coordinate3Int.unpackY(packed) & WorldSetting.CHUNK_COORDINATE_MASK;
        int z = Coordinate3Int.unpackZ(packed) & WorldSetting.CHUNK_COORDINATE_MASK;

        return (y * EngineSetting.CHUNK_SIZE + z) * EngineSetting.CHUNK_SIZE + x;
    }

    public static int getNeighborAndWrap(int packed, Direction3Vector direction3Vector) {

        int x = (Coordinate3Int.unpackX(packed) + direction3Vector.x) & WorldSetting.CHUNK_COORDINATE_MASK;
        int y = (Coordinate3Int.unpackY(packed) + direction3Vector.y) & WorldSetting.CHUNK_COORDINATE_MASK;
        int z = (Coordinate3Int.unpackZ(packed) + direction3Vector.z) & WorldSetting.CHUNK_COORDINATE_MASK;

        return Coordinate3Int.pack(x, y, z);
    }

    public static int getNeighborWithOffset(int packed, Direction3Vector tangentDirection3Vector, int offset) {

        int x = Coordinate3Int.unpackX(packed) + tangentDirection3Vector.x * offset;
        int y = Coordinate3Int.unpackY(packed) + tangentDirection3Vector.y * offset;
        int z = Coordinate3Int.unpackZ(packed) + tangentDirection3Vector.z * offset;

        if (x < 0 || x >= EngineSetting.CHUNK_SIZE
                || y < 0 || y >= EngineSetting.CHUNK_SIZE
                || z < 0 || z >= EngineSetting.CHUNK_SIZE)
            return EngineSetting.INDEX_NOT_FOUND;

        return Coordinate3Int.pack(x, y, z);
    }

    public static boolean isAtEdge(int packed, Direction3Vector direction3Vector) {
        return isAtAxisEdge(Coordinate3Int.unpackX(packed), direction3Vector.x)
                || isAtAxisEdge(Coordinate3Int.unpackY(packed), direction3Vector.y)
                || isAtAxisEdge(Coordinate3Int.unpackZ(packed), direction3Vector.z);
    }

    private static boolean isAtAxisEdge(int coordinate, int step) {
        return (step < 0 && coordinate == 0) || (step > 0 && coordinate == WorldSetting.CHUNK_COORDINATE_MAX);
    }

    public static int convertToVertSpace(int packed, Direction3Vector direction3Vector) {

        int x = Coordinate3Int.unpackX(packed) + Math.max(direction3Vector.x, 0);
        int y = Coordinate3Int.unpackY(packed) + Math.max(direction3Vector.y, 0);
        int z = Coordinate3Int.unpackZ(packed) + Math.max(direction3Vector.z, 0);

        return Coordinate3Int.pack(x, y, z);
    }
}
