package application.bootstrap.weatherpipeline.skymanager;

import application.bootstrap.physicspipeline.raycastmanager.RaycastManager;
import application.bootstrap.physicspipeline.util.BlockCastStruct;
import application.bootstrap.renderpipeline.RenderSetting;
import application.bootstrap.renderpipeline.fbo.FBOInstance;
import application.bootstrap.renderpipeline.fbomanager.FBOManager;
import application.bootstrap.renderpipeline.postprocessingmanager.PostEffectsSystem;
import application.bootstrap.renderpipeline.rendermanager.FBORenderSystem;
import application.bootstrap.renderpipeline.rendermanager.RenderManager;
import application.bootstrap.shaderpipeline.material.MaterialInstance;
import application.bootstrap.shaderpipeline.pass.PassInstance;
import application.bootstrap.shaderpipeline.passmanager.PassManager;
import application.bootstrap.weatherpipeline.WeatherSetting;
import application.bootstrap.weatherpipeline.cloudmanager.WeatherSystem;
import application.bootstrap.weatherpipeline.util.SkyColorUtility;
import application.bootstrap.worldpipeline.grid.GridInstance;
import application.bootstrap.worldpipeline.gridmanager.WorldSystem;
import application.bootstrap.worldpipeline.liquidmanager.WaterSystem;
import engine.assets.camera.CameraInstance;
import engine.root.EngineSetting;
import engine.root.SystemPackage;
import engine.util.mathematics.curves.CurveUtility;
import engine.util.mathematics.extras.TransformUtility;
import engine.util.mathematics.matrices.Matrix4;
import engine.util.mathematics.vectors.Vector2;
import engine.util.mathematics.vectors.Vector3;

public class SquintSystem extends SystemPackage {

    /*
     * Narrows this window's view while its player looks into the sun. Each
     * frame the glare is measured from how near the camera looks to the sun,
     * how high the sun stands above the horizon, how far inside the screen
     * it sits, how clear this grid's sky is, and whether anything solid
     * stands between the eye and the sun; no glare reaches an eye under the
     * sea. The eyes close toward that glare quickly and open again slowly,
     * and while they are narrowed a fullscreen pass darkens the top and
     * bottom of the screen like closing lids and blurs the finished frame
     * between them around a clear middle, easing open wherever the scene or
     * the clouds hide the sun's disc. The sky's sun swirls by the same
     * squint. Nothing is drawn while the eyes are fully open.
     */

    // Internal
    private PassManager passManager;
    private RenderManager renderManager;
    private FBOManager fboManager;
    private FBORenderSystem fboRenderSystem;
    private RaycastManager raycastManager;
    private WorldSystem worldSystem;
    private WaterSystem waterSystem;
    private WeatherSystem weatherSystem;
    private PostEffectsSystem postEffectsSystem;

    // Render Target
    private PassInstance squintPassInstance;
    private FBOInstance squintFBOInstance;

    // Look
    private float lookInner;
    private float lookOuter;

    // Glare
    private Vector3 sunDirection;
    private Vector2 sunScreen;
    private Vector3 clipScratch;
    private BlockCastStruct blockCastStruct;
    private float squint;

    // Internal \\

    @Override
    protected void create() {

        // Look
        this.lookInner = (float) Math.cos(Math.toRadians(WeatherSetting.SQUINT_LOOK_INNER_DEGREES));
        this.lookOuter = (float) Math.cos(Math.toRadians(WeatherSetting.SQUINT_LOOK_OUTER_DEGREES));

        // Glare
        this.sunDirection = new Vector3();
        this.sunScreen = new Vector2();
        this.clipScratch = new Vector3();
        this.blockCastStruct = new BlockCastStruct();
    }

    @Override
    protected void get() {

        this.passManager = get(PassManager.class);
        this.renderManager = get(RenderManager.class);
        this.fboManager = get(FBOManager.class);
        this.fboRenderSystem = get(FBORenderSystem.class);
        this.raycastManager = get(RaycastManager.class);
        this.worldSystem = get(WorldSystem.class);
        this.waterSystem = get(WaterSystem.class);
        this.weatherSystem = get(WeatherSystem.class);
        this.postEffectsSystem = get(PostEffectsSystem.class);
    }

    @Override
    protected void awake() {

        this.squintPassInstance = passManager.clonePass(RenderSetting.PASS_SQUINT);
        this.squintFBOInstance = fboManager.cloneFbo(RenderSetting.FBO_SQUINT, context.getWindow());

        MaterialInstance matMaterialInstance = squintPassInstance.getModelInstance().getMaterial();
        FBOInstance weatherFBOInstance = weatherSystem.getWeatherFbo();

        matMaterialInstance.setUniform(RenderSetting.UNIFORM_SCENE_DEPTH, worldSystem.getWorldFbo().getDepthTexture());
        matMaterialInstance.setUniform(
                RenderSetting.UNIFORM_CLOUD_COLOR,
                weatherFBOInstance.getColorTexture(RenderSetting.ATTACHMENT_COLOR));
        matMaterialInstance.setUniform(
                RenderSetting.UNIFORM_SCENE_COLOR,
                postEffectsSystem.getCompositeFbo().getColorTexture(RenderSetting.ATTACHMENT_COLOR));
    }

    @Override
    protected void update() {

        float glare = resolveGlare();
        float rate = glare > squint ? WeatherSetting.SQUINT_CLOSE_RATE : WeatherSetting.SQUINT_OPEN_RATE;

        squint += (glare - squint) * (1f - (float) Math.exp(-rate * internal.getDeltaTime()));
    }

    @Override
    protected void render() {

        if (squint < WeatherSetting.SQUINT_VISIBLE_THRESHOLD)
            return;

        MaterialInstance matMaterialInstance = squintPassInstance.getModelInstance().getMaterial();

        matMaterialInstance.setUniform(WeatherSetting.UNIFORM_SQUINT, squint);
        matMaterialInstance.setUniform(WeatherSetting.UNIFORM_SQUINT_SUN_SCREEN, sunScreen);

        renderManager.ensureFboRendered(worldSystem.getWorldFbo(), context.getWindow());
        renderManager.ensureFboRendered(weatherSystem.getWeatherFbo(), context.getWindow());
        renderManager.ensureFboRendered(postEffectsSystem.getCompositeFbo(), context.getWindow());
        renderManager.pushRenderCall(
                squintPassInstance.getModelInstance(),
                squintFBOInstance,
                RenderSetting.PASS_DRAW_DEPTH,
                context.getWindow());
        fboRenderSystem.pushFbo(squintFBOInstance, RenderSetting.LAYER_SQUINT, context.getWindow());
    }

    // Glare \\

    private float resolveGlare() {

        GridInstance gridInstance = worldSystem.getGridInstance();
        CameraInstance cameraInstance = context.getWindow().getActiveCamera();

        if (gridInstance == null || cameraInstance == null || waterSystem.isCameraSubmerged())
            return 0f;

        sunDirection.set(gridInstance.getClockInstance().getSunDirection());

        float glare = resolveSunHeight()
                * resolveLook(cameraInstance.getDirection())
                * resolveOnScreen(cameraInstance)
                * resolveClearSky(gridInstance);

        if (glare <= 0f || isSunBlocked(gridInstance, cameraInstance))
            return 0f;

        return glare;
    }

    private float resolveSunHeight() {
        return CurveUtility.smoothstep(
                WeatherSetting.SQUINT_SUN_ELEVATION_START,
                WeatherSetting.SQUINT_SUN_ELEVATION_END,
                sunDirection.y);
    }

    private float resolveLook(Vector3 lookDirection) {

        float facing = (lookDirection.x * sunDirection.x
                + lookDirection.y * sunDirection.y
                + lookDirection.z * sunDirection.z) / lookDirection.length();

        return CurveUtility.smoothstep(lookOuter, lookInner, facing);
    }

    private float resolveOnScreen(CameraInstance cameraInstance) {

        Matrix4 viewProjection = cameraInstance.getViewProjection();
        float clipW = TransformUtility.resolveClipDirectionW(
                viewProjection, sunDirection.x, sunDirection.y, sunDirection.z);

        if (clipW <= 0f)
            return 0f;

        Vector3 clip = TransformUtility.transformDirection(
                viewProjection, sunDirection.x, sunDirection.y, sunDirection.z, clipScratch);
        float ndcX = clip.x / clipW;
        float ndcY = clip.y / clipW;

        sunScreen.set(ndcX * EngineSetting.HALF + EngineSetting.HALF, ndcY * EngineSetting.HALF + EngineSetting.HALF);

        return 1f - CurveUtility.smoothstep(
                WeatherSetting.SQUINT_SCREEN_EDGE_START,
                WeatherSetting.SQUINT_SCREEN_EDGE_END,
                Math.max(Math.abs(ndcX), Math.abs(ndcY)));
    }

    private float resolveClearSky(GridInstance gridInstance) {
        return 1f
                - SkyColorUtility.resolveOvercast(
                        gridInstance.getWeatherInstance()) * WeatherSetting.SQUINT_OVERCAST_RELIEF;
    }

    private boolean isSunBlocked(GridInstance gridInstance, CameraInstance cameraInstance) {

        raycastManager.castSolidBlock(
                gridInstance.getActiveChunkCoordinate(),
                cameraInstance.getPosition(),
                sunDirection,
                WeatherSetting.SQUINT_OCCLUSION_DISTANCE,
                blockCastStruct);

        return blockCastStruct.isHit();
    }
}
