package application.runtime.particle;

import java.util.SplittableRandom;

import application.bootstrap.geometrypipeline.compositebuffer.CompositeBufferInstance;
import application.bootstrap.oceanpipeline.util.OceanWaveUtility;
import application.bootstrap.renderpipeline.fbo.FBOInstance;
import application.bootstrap.renderpipeline.rendermanager.RenderManager;
import application.bootstrap.shaderpipeline.material.MaterialInstance;
import application.bootstrap.worldpipeline.util.WorldWrapUtility;
import application.bootstrap.worldpipeline.world.WorldHandle;
import application.kernel.windowpipeline.window.WindowInstance;
import application.runtime.RuntimeSetting;
import engine.root.EngineSetting;
import engine.root.EngineUtility;
import engine.util.mathematics.extras.Coordinate2Long;

public class ParticleUtility extends EngineUtility {

    /*
     * What every particle kind shares: the frame the window's camera sees the world in, the corner
     * of the chunk its player stands in, against which a particle's absolute place is laid across the world's wrap;
     * how hard the wind gusts; a mix and a roll between two bounds; and the push that draws a kind's instances into the
     * precipitation target with the scene's depth bound.
     */

    // Frame \\

    // The corner of a chunk in absolute blocks, the frame a window's camera and every particle it draws stand in
    public static double resolveOriginX(long chunkCoordinate) {
        return (double) Coordinate2Long.unpackX(chunkCoordinate) * EngineSetting.CHUNK_SIZE;
    }

    public static double resolveOriginZ(long chunkCoordinate) {
        return (double) Coordinate2Long.unpackY(chunkCoordinate) * EngineSetting.CHUNK_SIZE;
    }

    // An absolute place laid in that frame, the short way round the world's wrap
    public static float toFrameX(WorldHandle world, double x, double originX) {
        return (float) WorldWrapUtility.wrappedBlockDeltaX(world, x, originX);
    }

    public static float toFrameZ(WorldHandle world, double z, double originZ) {
        return (float) WorldWrapUtility.wrappedBlockDeltaZ(world, z, originZ);
    }

    // Wind \\

    // How hard the wind gusts, from none at a breeze to one in a gale
    public static float resolveGust(float windSpeed) {
        return OceanWaveUtility.smoothstep(RuntimeSetting.PARTICLE_GUST_START, RuntimeSetting.PARTICLE_GUST_FULL,
                windSpeed);
    }

    // Random \\

    public static float lerp(float from, float to, float share) {
        return from + (to - from) * share;
    }

    public static float roll(SplittableRandom random, float min, float max) {
        return min + (max - min) * (float) random.nextDouble();
    }

    // Draw \\

    // A kind's material bound to the scene's and the water's depth, which hide a particle behind them
    public static void bindSceneDepth(MaterialInstance material, int sceneDepth, int waterDepth) {
        material.setUniform(RuntimeSetting.UNIFORM_SCENE_DEPTH, sceneDepth);
        material.setUniform(RuntimeSetting.UNIFORM_WATER_DEPTH, waterDepth);
    }

    // A kind's instances drawn into the target this frame, nothing queued while it has none
    public static void draw(
            RenderManager renderManager,
            MaterialInstance material,
            CompositeBufferInstance buffer,
            FBOInstance target,
            WindowInstance window) {

        if (buffer.isEmpty())
            return;

        renderManager.ensureFboRendered(target, window);
        renderManager.pushCompositeCall(material, buffer, target, window);
    }
}
