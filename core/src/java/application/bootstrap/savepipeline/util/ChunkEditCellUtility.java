package application.bootstrap.savepipeline.util;

import engine.root.EngineSetting;
import engine.root.EngineUtility;

public class ChunkEditCellUtility extends EngineUtility {

    /*
     * A cell of a chunk packed into one int, its place across, its height in the world and its place along, as the
     * world's saves key every cell changed after generation.
     */

    // Settings

    // Pack \\

    public static int pack(int x, int worldY, int z) {
        return (worldY * EngineSetting.CHUNK_SIZE + z) * EngineSetting.CHUNK_SIZE + x;
    }

    public static int getX(int cell) {
        return cell % EngineSetting.CHUNK_SIZE;
    }

    public static int getY(int cell) {
        return cell / (EngineSetting.CHUNK_SIZE * EngineSetting.CHUNK_SIZE);
    }

    public static int getZ(int cell) {
        return (cell / EngineSetting.CHUNK_SIZE) % EngineSetting.CHUNK_SIZE;
    }
}
