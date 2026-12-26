package application.bootstrap.weatherpipeline.skymanager;

import application.bootstrap.renderpipeline.RenderSetting;
import application.bootstrap.renderpipeline.fbo.FBOInstance;
import application.bootstrap.renderpipeline.fbomanager.FBOManager;
import application.bootstrap.renderpipeline.postprocessingmanager.PostEffectsSystem;
import application.bootstrap.renderpipeline.rendermanager.RenderManager;
import application.bootstrap.shaderpipeline.material.MaterialInstance;
import application.bootstrap.shaderpipeline.pass.PassInstance;
import application.bootstrap.shaderpipeline.passmanager.PassManager;
import application.bootstrap.shaderpipeline.spritemanager.SpriteManager;
import application.bootstrap.universepipeline.UniverseSetting;
import application.bootstrap.universepipeline.spacemanager.SpaceManager;
import application.bootstrap.weatherpipeline.WeatherSetting;
import application.bootstrap.weatherpipeline.cloudmanager.WeatherSystem;
import application.bootstrap.worldpipeline.grid.GridInstance;
import application.bootstrap.worldpipeline.gridmanager.WorldSystem;
import engine.root.SystemPackage;

public class SkySystem extends SystemPackage {

    /*
     * Submits the sky pass render call each frame and queues the sky FBO for
     * compositing. Binds this window's own grid's Time, Sky, Sun, Moon, and
     * Celestial UBO instances so sky color, the sun-side glow, the sun, the moon
     * in its phase, and the turning stars all reflect this grid's own location and
     * date, with the sky manager's baked gradient noise. The sun, moon and star
     * pictures are sprites, handed to the sky pass once on awake. The sun's flames
     * read the world's depth and the weather pass's clouds, bound each frame since
     * both targets are cloned after this system wakes, so they fade as the sun is
     * hidden. The sky pass has no knowledge of weather or clouds — that is handled
     * entirely by the weather fullscreen pass.
     */

    // Internal
    private PassManager passManager;
    private SpriteManager spriteManager;
    private RenderManager renderManager;
    private FBOManager fboManager;
    private PostEffectsSystem postEffectsSystem;
    private WorldSystem worldSystem;
    private WeatherSystem weatherSystem;
    private SkyManager skyManager;
    private SpaceManager spaceManager;

    // Render Target
    private PassInstance skyPassInstance;
    private FBOInstance skyFBOInstance;

    @Override
    protected void get() {

        // Internal
        this.passManager = get(PassManager.class);
        this.spriteManager = get(SpriteManager.class);
        this.renderManager = get(RenderManager.class);
        this.fboManager = get(FBOManager.class);
        this.postEffectsSystem = get(PostEffectsSystem.class);
        this.worldSystem = get(WorldSystem.class);
        this.weatherSystem = get(WeatherSystem.class);
        this.skyManager = get(SkyManager.class);
        this.spaceManager = get(SpaceManager.class);
    }

    @Override
    protected void awake() {

        this.skyPassInstance = passManager.clonePass(RenderSetting.PASS_SKY);
        this.skyFBOInstance = fboManager.cloneFbo(RenderSetting.FBO_SKY, context.getWindow());

        bindSkyBodyPictures();
    }

    @Override
    protected void update() {

        bindGridLightingData();
        bindSunVisibilitySources();

        renderManager.pushRenderCall(
                skyPassInstance.getModelInstance(),
                skyFBOInstance,
                RenderSetting.PASS_DRAW_DEPTH,
                context.getWindow());
        postEffectsSystem.pushSceneLayer(skyFBOInstance, RenderSetting.LAYER_SKY);
    }

    // Grid Lighting \\

    private void bindGridLightingData() {

        GridInstance gridInstance = worldSystem.getGridInstance();

        if (gridInstance == null)
            return;

        MaterialInstance matMaterialInstance = skyPassInstance.getModelInstance().getMaterial();

        matMaterialInstance.setUBO(gridInstance.getTimeDataUBO());
        matMaterialInstance.setUBO(gridInstance.getSkyColorUBO());
        matMaterialInstance.setUBO(gridInstance.getSunLightUBO());
        matMaterialInstance.setUBO(gridInstance.getMoonLightUBO());
        matMaterialInstance.setUBO(gridInstance.getCelestialDataUBO());
        matMaterialInstance.setUBO(gridInstance.getSpaceDataUBO());
        matMaterialInstance.setUniform(WeatherSetting.UNIFORM_SPACE_GLOBES, spaceManager.getGlobeTexture());
        matMaterialInstance.setUniform(WeatherSetting.UNIFORM_SPACE_GROUND, spaceManager.getGroundTexture());
        matMaterialInstance.setUniform(
                UniverseSetting.UNIFORM_STAR_SKY, spaceManager.resolveStarTexture(gridInstance.getSpaceFrame()));
        matMaterialInstance.setUniform(WeatherSetting.UNIFORM_SKY_NOISE, skyManager.getSkyNoiseTexture());
        matMaterialInstance.setUniform(WeatherSetting.UNIFORM_SKY_NOISE_CURVE, skyManager.getSkyNoiseCurveTexture());
    }

    // Sun Visibility \\

    private void bindSunVisibilitySources() {

        FBOInstance worldFBOInstance = worldSystem.getWorldFbo();
        FBOInstance weatherFBOInstance = weatherSystem.getWeatherFbo();
        MaterialInstance matMaterialInstance = skyPassInstance.getModelInstance().getMaterial();

        matMaterialInstance.setUniform(RenderSetting.UNIFORM_SCENE_DEPTH, worldFBOInstance.getDepthTexture());
        matMaterialInstance.setUniform(
                RenderSetting.UNIFORM_CLOUD_COLOR,
                weatherFBOInstance.getColorTexture(RenderSetting.ATTACHMENT_COLOR));

        renderManager.ensureFboRendered(worldFBOInstance, context.getWindow());
        renderManager.ensureFboRendered(weatherFBOInstance, context.getWindow());
    }

    // Sky Bodies \\

    private void bindSkyBodyPictures() {

        MaterialInstance matMaterialInstance = skyPassInstance.getModelInstance().getMaterial();

        matMaterialInstance.setUniform(
                WeatherSetting.UNIFORM_SKY_SUN_TEXTURE, resolvePicture(WeatherSetting.SPRITE_SKY_SUN));
        matMaterialInstance.setUniform(
                WeatherSetting.UNIFORM_SKY_SUN_FLAME_TEXTURE,
                resolvePicture(WeatherSetting.SPRITE_SKY_SUN_FLAMES));
        matMaterialInstance.setUniform(
                WeatherSetting.UNIFORM_SKY_MOON_TEXTURE, resolvePicture(WeatherSetting.SPRITE_SKY_MOON));
        matMaterialInstance.setUniform(
                WeatherSetting.UNIFORM_SKY_STAR_TEXTURE, resolvePicture(WeatherSetting.SPRITE_SKY_STAR));
    }

    private int resolvePicture(String spriteName) {
        return spriteManager.getSpriteHandleFromSpriteName(spriteName).getGpuHandle();
    }

    // Accessible \\

    public FBOInstance getSkyFbo() {
        return skyFBOInstance;
    }
}
