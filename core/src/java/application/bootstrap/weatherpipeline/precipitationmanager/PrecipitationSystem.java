package application.bootstrap.weatherpipeline.precipitationmanager;

import application.bootstrap.renderpipeline.RenderSetting;
import application.bootstrap.renderpipeline.fbo.FBOInstance;
import application.bootstrap.renderpipeline.fbomanager.FBOManager;
import application.bootstrap.renderpipeline.postprocessingmanager.PostEffectsSystem;
import application.bootstrap.renderpipeline.rendermanager.RenderManager;
import application.bootstrap.shaderpipeline.material.MaterialInstance;
import application.bootstrap.shaderpipeline.pass.PassInstance;
import application.bootstrap.shaderpipeline.passmanager.PassManager;
import application.bootstrap.shaderpipeline.spritemanager.SpriteManager;
import application.bootstrap.weatherpipeline.WeatherSetting;
import application.bootstrap.weatherpipeline.cloudmanager.CloudManager;
import application.bootstrap.weatherpipeline.cloudmanager.WeatherSystem;
import application.bootstrap.worldpipeline.grid.GridInstance;
import application.bootstrap.worldpipeline.gridmanager.WorldSystem;
import application.bootstrap.worldpipeline.liquidmanager.WaterSystem;
import engine.root.SystemPackage;

public class PrecipitationSystem extends SystemPackage {

    /*
     * Renders rain and snow in a single fullscreen pass composited over the
     * lit world. The pass reads the scene depth so nothing falls in front of
     * terrain it should be behind, and this grid's PrecipitationData column
     * map so nothing falls beneath a block. This system only clones the
     * per-window FBO target and binds the grid's own UBOs — what falls, how
     * hard, and where it is sheltered are all resolved per grid by
     * PrecipitationManager. Drops stop at the water surface too, read from the
     * water target's depth, and nothing falls while the camera is under the
     * sea. Drops fall only beneath the rain-bearing clouds of the grid's
     * weather map, read through the cloud noise, and the rain shafts the
     * weather pass writes into its distance target are laid beneath them, so
     * that target is rendered first. Snowflakes and raindrops close enough to
     * resolve are drawn from their own pictures, as the stars are. The
     * target also takes the particles drawn over it (the wind's lines, the
     * falling leaves and, under the sea, the bubbles), so it is composited
     * whether or not anything falls.
     */

    // Internal
    private PassManager passManager;
    private RenderManager renderManager;
    private FBOManager fboManager;
    private PostEffectsSystem postEffectsSystem;
    private WorldSystem worldSystem;
    private WaterSystem waterSystem;
    private WeatherSystem weatherSystem;
    private CloudManager cloudManager;
    private SpriteManager spriteManager;

    // Render Target
    private PassInstance precipitationPassInstance;
    private FBOInstance precipitationFBOInstance;

    // Internal \\

    @Override
    protected void get() {

        this.passManager = get(PassManager.class);
        this.renderManager = get(RenderManager.class);
        this.fboManager = get(FBOManager.class);
        this.postEffectsSystem = get(PostEffectsSystem.class);
        this.worldSystem = get(WorldSystem.class);
        this.waterSystem = get(WaterSystem.class);
        this.weatherSystem = get(WeatherSystem.class);
        this.cloudManager = get(CloudManager.class);
        this.spriteManager = get(SpriteManager.class);
    }

    @Override
    protected void awake() {

        this.precipitationPassInstance = passManager.clonePass(RenderSetting.PASS_PRECIPITATION);
        this.precipitationFBOInstance = fboManager.cloneFbo(RenderSetting.FBO_PRECIPITATION, context.getWindow());

        MaterialInstance matMaterialInstance = precipitationPassInstance.getModelInstance().getMaterial();

        matMaterialInstance.setUniform(RenderSetting.UNIFORM_SCENE_DEPTH, worldSystem.getWorldFbo().getDepthTexture());
        matMaterialInstance.setUniform(RenderSetting.UNIFORM_WATER_DEPTH, waterSystem.getWaterFbo().getDepthTexture());
        matMaterialInstance.setUniform(
                RenderSetting.UNIFORM_CLOUD_DISTANCE,
                weatherSystem.getWeatherFbo().getColorTexture(RenderSetting.ATTACHMENT_DISTANCE));
        matMaterialInstance.setUniform(WeatherSetting.UNIFORM_CLOUD_NOISE, cloudManager.getCloudNoiseTexture());
        matMaterialInstance.setUniform(
                WeatherSetting.UNIFORM_SNOWFLAKE_TEXTURE,
                resolvePicture(WeatherSetting.SPRITE_WEATHER_SNOWFLAKE));
        matMaterialInstance.setUniform(
                WeatherSetting.UNIFORM_RAINDROP_TEXTURE,
                resolvePicture(WeatherSetting.SPRITE_WEATHER_RAINDROP));
    }

    @Override
    protected void update() {
        renderManager.ensureFboRendered(weatherSystem.getWeatherFbo(), context.getWindow());
    }

    @Override
    protected void lateUpdate() {

        postEffectsSystem.pushSceneLayer(precipitationFBOInstance, RenderSetting.LAYER_PRECIPITATION);

        if (waterSystem.isCameraSubmerged())
            return;

        bindGridPrecipitationData(worldSystem.getGridInstance());

        renderManager.pushRenderCall(
                precipitationPassInstance.getModelInstance(),
                precipitationFBOInstance,
                RenderSetting.PASS_DRAW_DEPTH,
                context.getWindow());
    }

    // Grid Precipitation \\

    private void bindGridPrecipitationData(GridInstance gridInstance) {

        if (gridInstance == null)
            return;

        MaterialInstance matMaterialInstance = precipitationPassInstance.getModelInstance().getMaterial();

        matMaterialInstance.setUBO(gridInstance.getTimeDataUBO());
        matMaterialInstance.setUBO(gridInstance.getSkyColorUBO());
        matMaterialInstance.setUBO(gridInstance.getPrecipitationDataUBO());
        matMaterialInstance.setUBO(gridInstance.getWeatherMapUBO());
    }

    // Pictures \\

    private int resolvePicture(String spriteName) {
        return spriteManager.getSpriteHandleFromSpriteName(spriteName).getGpuHandle();
    }

    // Accessible \\

    public FBOInstance getPrecipitationFbo() {
        return precipitationFBOInstance;
    }
}
