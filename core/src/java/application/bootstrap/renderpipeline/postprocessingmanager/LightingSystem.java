package application.bootstrap.renderpipeline.postprocessingmanager;

import application.bootstrap.renderpipeline.RenderSetting;
import application.bootstrap.renderpipeline.fbo.FBOInstance;
import application.bootstrap.renderpipeline.fbomanager.FBOManager;
import application.bootstrap.renderpipeline.rendermanager.RenderManager;
import application.bootstrap.shaderpipeline.material.MaterialInstance;
import application.bootstrap.shaderpipeline.pass.PassInstance;
import application.bootstrap.shaderpipeline.passmanager.PassManager;
import application.bootstrap.weatherpipeline.cloudmanager.WeatherSystem;
import application.bootstrap.worldpipeline.grid.GridInstance;
import application.bootstrap.worldpipeline.gridmanager.WorldSystem;
import engine.root.SystemPackage;

public class LightingSystem extends SystemPackage {

    /*
     * Deferred lighting pass. Reads the G-buffer and SSAO result, lays the
     * weather pass's clouds standing in front of each fragment and the fog of
     * a cloud the camera stands in over it, and writes LitScene. Binds this
     * window's grid UBOs — sun, moon, sky color and the render settings its
     * fog seam meets the grid's rim by — and the weather targets
     * onto the pass each frame. The world, SSAO and weather targets are queued
     * ahead of this pass, so the lit world is always drawn with this frame's
     * camera, the same one the sky and clouds are drawn with.
     */

    // Internal
    private PassManager passManager;
    private RenderManager renderManager;
    private FBOManager fboManager;
    private PostEffectsSystem postEffectsSystem;
    private WorldSystem worldSystem;
    private SSAOSystem ssaoSystem;
    private WeatherSystem weatherSystem;

    // Render Target
    private PassInstance lightingPassInstance;
    private FBOInstance litFBOInstance;

    // Internal \\

    @Override
    protected void get() {

        this.passManager = get(PassManager.class);
        this.renderManager = get(RenderManager.class);
        this.fboManager = get(FBOManager.class);
        this.postEffectsSystem = get(PostEffectsSystem.class);
        this.worldSystem = get(WorldSystem.class);
        this.ssaoSystem = get(SSAOSystem.class);
        this.weatherSystem = get(WeatherSystem.class);
    }

    @Override
    protected void awake() {

        this.lightingPassInstance = passManager.clonePass(RenderSetting.PASS_LIGHTING);
        this.litFBOInstance = fboManager.cloneFbo(RenderSetting.FBO_LIT, context.getWindow());

        FBOInstance worldFBOInstance = worldSystem.getWorldFbo();
        FBOInstance ssaoFBOInstance = ssaoSystem.getSsaoFbo();
        MaterialInstance matMaterialInstance = lightingPassInstance.getModelInstance().getMaterial();

        matMaterialInstance.setUniform(
                RenderSetting.UNIFORM_G_ALBEDO, worldFBOInstance.getColorTexture(RenderSetting.ATTACHMENT_ALBEDO));
        matMaterialInstance.setUniform(
                RenderSetting.UNIFORM_G_NORMAL, worldFBOInstance.getColorTexture(RenderSetting.ATTACHMENT_NORMAL));
        matMaterialInstance.setUniform(
                RenderSetting.UNIFORM_G_MATERIAL,
                worldFBOInstance.getColorTexture(RenderSetting.ATTACHMENT_MATERIAL));
        matMaterialInstance.setUniform(
                RenderSetting.UNIFORM_G_SURFACE, worldFBOInstance.getColorTexture(RenderSetting.ATTACHMENT_SURFACE));
        matMaterialInstance.setUniform(RenderSetting.UNIFORM_G_DEPTH, worldFBOInstance.getDepthTexture());
        matMaterialInstance.setUniform(
                RenderSetting.UNIFORM_SSAO_TEXTURE, ssaoFBOInstance.getColorTexture(RenderSetting.ATTACHMENT_AO));
    }

    @Override
    protected void update() {

        bindGridLightingData();
        bindCloudTargets();

        renderManager.ensureFboRendered(worldSystem.getWorldFbo(), context.getWindow());
        renderManager.ensureFboRendered(ssaoSystem.getSsaoFbo(), context.getWindow());
        renderManager.ensureFboRendered(weatherSystem.getWeatherFbo(), context.getWindow());
        renderManager.pushRenderCall(
                lightingPassInstance.getModelInstance(),
                litFBOInstance,
                RenderSetting.PASS_DRAW_DEPTH,
                context.getWindow());
        postEffectsSystem.pushSceneLayer(litFBOInstance, RenderSetting.LAYER_WORLD);
    }

    // Grid Lighting \\

    private void bindGridLightingData() {

        GridInstance gridInstance = worldSystem.getGridInstance();

        if (gridInstance == null)
            return;

        MaterialInstance matMaterialInstance = lightingPassInstance.getModelInstance().getMaterial();

        matMaterialInstance.setUBO(gridInstance.getSunLightUBO());
        matMaterialInstance.setUBO(gridInstance.getMoonLightUBO());
        matMaterialInstance.setUBO(gridInstance.getSkyColorUBO());
        matMaterialInstance.setUBO(gridInstance.getSettingsDataUBO());
    }

    // Clouds \\

    private void bindCloudTargets() {

        FBOInstance weatherFBOInstance = weatherSystem.getWeatherFbo();
        MaterialInstance matMaterialInstance = lightingPassInstance.getModelInstance().getMaterial();

        matMaterialInstance.setUniform(
                RenderSetting.UNIFORM_CLOUD_COLOR,
                weatherFBOInstance.getColorTexture(RenderSetting.ATTACHMENT_COLOR));
        matMaterialInstance.setUniform(
                RenderSetting.UNIFORM_CLOUD_DISTANCE,
                weatherFBOInstance.getColorTexture(RenderSetting.ATTACHMENT_DISTANCE));
    }

    // Accessible \\

    public FBOInstance getLitFbo() {
        return litFBOInstance;
    }
}