package application.bootstrap.savepipeline.util;

import application.bootstrap.worldpipeline.chunk.ChunkInstance;
import application.bootstrap.worldpipeline.util.GlobeUtility;
import application.bootstrap.worldpipeline.util.WorldWrapUtility;
import application.bootstrap.worldpipeline.world.GlobeFrameStruct;
import application.bootstrap.worldpipeline.world.WorldHandle;
import engine.root.EngineSetting;
import engine.root.UtilityPackage;
import engine.util.mathematics.quaternions.Quaternion;

public class SaveAxisUtility extends UtilityPackage {

    /*
     * Turns a place in a chunk, and how a thing stands there, onto the world's own axes and back, so what is saved
     * near the edge of a face comes back right whichever way the chunks about it were laid out.
     */

    // Chunk \\

    public static long resolveChunk(ChunkInstance chunkInstance) {
        return resolveChunk(chunkInstance.getWorldHandle(), chunkInstance.getFrame());
    }

    public static long resolveChunk(WorldHandle worldHandle, GlobeFrameStruct globeFrameStruct) {
        return WorldWrapUtility.wrapAroundWorld(worldHandle, globeFrameStruct.getCanonicalCoordinate());
    }

    // Turn \\

    public static float turnX(float x, float z, int turns) {

        float center = EngineSetting.CHUNK_SIZE * EngineSetting.HALF;

        return (float) GlobeUtility.turnX((double) x - center, (double) z - center, turns) + center;
    }

    public static float turnZ(float x, float z, int turns) {

        float center = EngineSetting.CHUNK_SIZE * EngineSetting.HALF;

        return (float) GlobeUtility.turnZ((double) x - center, (double) z - center, turns) + center;
    }

    public static Quaternion turn(float w, float x, float y, float z, int turns, Quaternion out) {
        return out
                .setFromAxisAngle(0f, 1f, 0f, -turns * EngineSetting.QUARTER_TURN_RADIANS)
                .multiply(w, x, y, z);
    }
}
