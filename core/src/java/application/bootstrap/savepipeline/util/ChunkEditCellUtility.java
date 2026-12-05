package application.bootstrap.savepipeline.util;

import engine.root.EngineSetting;
import engine.root.EngineUtility;

public class ChunkEditCellUtility extends EngineUtility {

    /*
     * A cell of a chunk packed into one int, its place across, its height in
     * the world and its place along, as the world's saves key every cell
     * changed after generation.
     */

    // Settings
    private static final int CHUNK_SIZE = EngineSetting.CHUNK_SIZE;

    // Pack \\

    public static int pack(int x, int worldY, int z) {
        return (worldY * CHUNK_SIZE + z) * CHUNK_SIZE + x;
    }

    public static int getX(int cell) {
        return cell % CHUNK_SIZE;
    }

    public static int getY(int cell) {
        return cell / (CHUNK_SIZE * CHUNK_SIZE);
    }

    public static int getZ(int cell) {
        return (cell / CHUNK_SIZE) % CHUNK_SIZE;
    }
}
