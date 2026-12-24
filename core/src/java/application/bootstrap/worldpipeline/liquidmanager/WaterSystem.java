package application.bootstrap.worldpipeline.liquidmanager;

import application.bootstrap.oceanpipeline.OceanSetting;
import application.bootstrap.oceanpipeline.wavemanager.WaveManager;
import application.bootstrap.renderpipeline.RenderSetting;
import application.bootstrap.renderpipeline.fbo.FBOInstance;
import application.bootstrap.renderpipeline.fbomanager.FBOManager;
import application.bootstrap.renderpipeline.postprocessingmanager.LightingSystem;
import application.bootstrap.renderpipeline.postprocessingmanager.PostEffectsSystem;
import application.bootstrap.renderpipeline.rendermanager.RenderManager;
import application.bootstrap.shaderpipeline.material.MaterialInstance;
import application.bootstrap.shaderpipeline.pass.PassInstance;
import application.bootstrap.shaderpipeline.passmanager.PassManager;
import application.bootstrap.weatherpipeline.cloudmanager.WeatherSystem;
import application.bootstrap.weatherpipeline.skymanager.SkySystem;
import application.bootstrap.worldpipeline.grid.GridInstance;
import application.bootstrap.worldpipeline.grid.WaterTargetStruct;
import application.bootstrap.worldpipeline.gridmanager.WorldSystem;
import engine.root.SystemPackage;

public class WaterSystem extends SystemPackage {

    /*
     * Forward water for this window. Clones the water target, binds it onto
     * the grid with everything water reads — the lit scene it refracts, the
     * scene depth it tests against, and the sky and clouds it reflects — and
     * composites it over the lit world. The target is queued behind the lit,
     * sky and cloud targets, so water always reads this frame's scene. While
     * the camera is under the sea, the underwater pass fogs the whole scene
     * into the target first, its caustics reading the wave manager's baked
     * phase table, and the water surface draws over it seen from below.
     */

    // Internal
    private PassManager passManager;
    private RenderManager renderManager;
    private FBOManager fboManager;
    private PostEffectsSystem postEffectsSystem;
    private WorldSystem worldSystem;
    private LightingSystem lightingSystem;
    private SkySystem skySystem;
    private WeatherSystem weatherSystem;
    private WaveManager waveManager;

    // Render Target
    private PassInstance underwaterPassInstance;
    private FBOInstance waterFBOInstance;

    // Internal \\

    @Override
    protected void get() {

        this.passManager = get(PassManager.class);
        this.renderManager = get(RenderManager.class);
        this.fboManager = get(FBOManager.class);
        this.postEffectsSystem = get(PostEffectsSystem.class);
        this.worldSystem = get(WorldSystem.class);
        this.lightingSystem = get(LightingSystem.class);
        this.skySystem = get(SkySystem.class);
        this.weatherSystem = get(WeatherSystem.class);
        this.waveManager = get(WaveManager.class);
    }

    @Override
    protected void awake() {

        this.underwaterPassInstance = passManager.clonePass(RenderSetting.PASS_UNDERWATER);
        this.waterFBOInstance = fboManager.cloneFbo(RenderSetting.FBO_WATER, context.getWindow());

        worldSystem.getGridInstance().setWaterTarget(new WaterTargetStruct(
                waterFBOInstance,
                worldSystem.getWorldFbo(),
                lightingSystem.getLitFbo(),
                skySystem.getSkyFbo(),
                weatherSystem.getWeatherFbo(),
                RenderSetting.ATTACHMENT_COLOR,
                RenderSetting.ATTACHMENT_DISTANCE));
    }

    @Override
    protected void update() {

        renderManager.ensureFboRendered(skySystem.getSkyFbo(), context.getWindow());
        renderManager.ensureFboRendered(weatherSystem.getWeatherFbo(), context.getWindow());
        renderManager.ensureFboRendered(waterFBOInstance, context.getWindow());
    }

    @Override
    protected void lateUpdate() {

        GridInstance gridInstance = worldSystem.getGridInstance();

        if (gridInstance != null && gridInstance.getWaveInstance().isCameraSubmerged())
            pushUnderwaterPass(gridInstance);

        postEffectsSystem.pushSceneLayer(waterFBOInstance, RenderSetting.LAYER_WATER);
    }

    // Underwater \\

    private void pushUnderwaterPass(GridInstance gridInstance) {

        WaterTargetStruct waterTargetStruct = gridInstance.getWaterTarget();
        MaterialInstance matMaterialInstance = underwaterPassInstance.getModelInstance().getMaterial();

        matMaterialInstance.setUBO(gridInstance.getOceanDataUBO());
        matMaterialInstance.setUBO(gridInstance.getSunLightUBO());
        matMaterialInstance.setUBO(gridInstance.getMoonLightUBO());
        matMaterialInstance.setUBO(gridInstance.getSkyColorUBO());
        matMaterialInstance.setUniform(
                OceanSetting.UNIFORM_WATER_SCENE_COLOR, waterTargetStruct.getSceneColorTexture());
        matMaterialInstance.setUniform(
                OceanSetting.UNIFORM_WATER_SCENE_DEPTH, waterTargetStruct.getSceneDepthTexture());
        matMaterialInstance.setUniform(
                OceanSetting.UNIFORM_OCEAN_CAUSTIC_PHASES, waveManager.getCausticPhaseTexture());

        renderManager.pushRenderCall(
                underwaterPassInstance.getModelInstance(),
                waterFBOInstance,
                RenderSetting.UNDERWATER_DRAW_DEPTH,
                context.getWindow());
    }

    // Accessible \\

    public FBOInstance getWaterFbo() {
        return waterFBOInstance;
    }

    public boolean isCameraSubmerged() {

        GridInstance gridInstance = worldSystem.getGridInstance();

        return gridInstance != null && gridInstance.getWaveInstance().isCameraSubmerged();
    }
}
