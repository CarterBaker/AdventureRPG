package application.bootstrap.worldpipeline.util;

import java.util.SplittableRandom;

import application.bootstrap.geometrypipeline.compositebuffer.CompositeBufferInstance;
import application.bootstrap.renderpipeline.RenderSetting;
import application.bootstrap.renderpipeline.fbo.FBOInstance;
import application.bootstrap.renderpipeline.rendermanager.RenderManager;
import application.bootstrap.shaderpipeline.material.MaterialInstance;
import application.bootstrap.worldpipeline.WorldSetting;
import application.bootstrap.worldpipeline.world.WorldHandle;
import application.kernel.windowpipeline.window.WindowInstance;
import engine.root.EngineSetting;
import engine.root.EngineUtility;
import engine.util.mathematics.curves.CurveUtility;
import engine.util.mathematics.extras.Coordinate2Long;

public class ParticleUtility extends EngineUtility {

    /*
     * What every particle kind shares: the frame the window's camera sees the world in, the corner
     * of the chunk its player stands in, against which a particle's absolute place is laid across the world's wrap;
     * how hard the wind gusts; a mix and a roll between two bounds; and the push that draws a kind's instances into the
     * precipitation target with the scene's depth bound.
     */

    // Frame \\

    public static double resolveOriginX(long chunkCoordinate) {
        return (double) Coordinate2Long.unpackX(chunkCoordinate) * EngineSetting.CHUNK_SIZE;
    }

    public static double resolveOriginZ(long chunkCoordinate) {
        return (double) Coordinate2Long.unpackY(chunkCoordinate) * EngineSetting.CHUNK_SIZE;
    }

    public static float toFrameX(WorldHandle worldHandle, double x, double originX) {
        return (float) WorldWrapUtility.wrappedBlockDeltaX(worldHandle, x, originX);
    }

    public static float toFrameZ(WorldHandle worldHandle, double z, double originZ) {
        return (float) WorldWrapUtility.wrappedBlockDeltaZ(worldHandle, z, originZ);
    }

    // Wind \\

    public static float resolveGust(float windSpeed) {
        return CurveUtility.smoothstep(WorldSetting.PARTICLE_GUST_START, WorldSetting.PARTICLE_GUST_FULL,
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

    public static void bindSceneDepth(MaterialInstance materialInstance, int sceneDepth, int waterDepth) {

        materialInstance.setUniform(RenderSetting.UNIFORM_SCENE_DEPTH, sceneDepth);
        materialInstance.setUniform(RenderSetting.UNIFORM_WATER_DEPTH, waterDepth);
    }

    public static void draw(
            RenderManager renderManager,
            MaterialInstance materialInstance,
            CompositeBufferInstance compositeBufferInstance,
            FBOInstance targetFBOInstance,
            WindowInstance windowInstance) {

        if (compositeBufferInstance.isEmpty())
            return;

        renderManager.ensureFboRendered(targetFBOInstance, windowInstance);
        renderManager.pushCompositeCall(materialInstance, compositeBufferInstance, targetFBOInstance, windowInstance);
    }
}
