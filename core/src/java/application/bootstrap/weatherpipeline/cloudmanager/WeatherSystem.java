package application.bootstrap.weatherpipeline.cloudmanager;

import application.bootstrap.renderpipeline.RenderSetting;
import application.bootstrap.renderpipeline.fbo.FBOInstance;
import application.bootstrap.renderpipeline.fbomanager.FBOManager;
import application.bootstrap.renderpipeline.postprocessingmanager.PostEffectsSystem;
import application.bootstrap.renderpipeline.rendermanager.RenderManager;
import application.bootstrap.shaderpipeline.material.MaterialInstance;
import application.bootstrap.shaderpipeline.pass.PassInstance;
import application.bootstrap.shaderpipeline.passmanager.PassManager;
import application.bootstrap.weatherpipeline.WeatherSetting;
import application.bootstrap.worldpipeline.grid.GridInstance;
import application.bootstrap.worldpipeline.gridmanager.WorldSystem;
import engine.root.SystemPackage;

public class WeatherSystem extends SystemPackage {

    /*
     * Renders the sky's clouds in a single fullscreen raymarched pass, driven
     * by the shared processing-pass pipeline. This system only clones the
     * per-window FBO target, binds the cloud noise the shapes are read from,
     * and binds the grid's own UBOs — the weather map, its cloud layers, and
     * where the flow has carried them are all written per grid by
     * WeatherMapBufferSystem, so nothing about the clouds is a material
     * setting here.
     */

    // Internal
    private PassManager passManager;
    private RenderManager renderManager;
    private FBOManager fboManager;
    private PostEffectsSystem postEffectsSystem;
    private WorldSystem worldSystem;
    private CloudManager cloudManager;

    // Render Target
    private PassInstance weatherPassInstance;
    private FBOInstance weatherFBOInstance;

    // Internal \\

    @Override
    protected void get() {

        this.passManager = get(PassManager.class);
        this.renderManager = get(RenderManager.class);
        this.fboManager = get(FBOManager.class);
        this.postEffectsSystem = get(PostEffectsSystem.class);
        this.worldSystem = get(WorldSystem.class);
        this.cloudManager = get(CloudManager.class);
    }

    @Override
    protected void awake() {

        this.weatherPassInstance = passManager.clonePass(RenderSetting.PASS_WEATHER);
        this.weatherFBOInstance = fboManager.cloneFbo(RenderSetting.FBO_WEATHER, context.getWindow());

        weatherPassInstance.getModelInstance().getMaterial().setUniform(
                WeatherSetting.UNIFORM_CLOUD_NOISE,
                cloudManager.getCloudNoiseTexture());
    }

    @Override
    protected void lateUpdate() {

        GridInstance gridInstance = worldSystem.getGridInstance();

        bindGridLightingData(gridInstance);

        renderManager.pushRenderCall(
                weatherPassInstance.getModelInstance(),
                weatherFBOInstance,
                RenderSetting.PASS_DRAW_DEPTH,
                context.getWindow());
        postEffectsSystem.pushSceneLayer(weatherFBOInstance, RenderSetting.LAYER_WEATHER);
    }

    // Grid Lighting \\

    private void bindGridLightingData(GridInstance gridInstance) {

        if (gridInstance == null)
            return;

        MaterialInstance matMaterialInstance = weatherPassInstance.getModelInstance().getMaterial();

        matMaterialInstance.setUBO(gridInstance.getSkyColorUBO());
        matMaterialInstance.setUBO(gridInstance.getSunLightUBO());
        matMaterialInstance.setUBO(gridInstance.getMoonLightUBO());
        matMaterialInstance.setUBO(gridInstance.getWeatherMapUBO());
    }

    // Accessible \\

    public FBOInstance getWeatherFbo() {
        return weatherFBOInstance;
    }
}
