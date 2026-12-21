package application.bootstrap.renderpipeline.postprocessingmanager;

import application.bootstrap.renderpipeline.RenderSetting;
import application.bootstrap.renderpipeline.fbo.FBOInstance;
import application.bootstrap.renderpipeline.fbomanager.FBOManager;
import application.bootstrap.renderpipeline.photofilter.PhotoFilterHandle;
import application.bootstrap.renderpipeline.rendermanager.FBORenderSystem;
import application.bootstrap.renderpipeline.rendermanager.RenderManager;
import application.bootstrap.shaderpipeline.material.MaterialInstance;
import application.bootstrap.shaderpipeline.pass.PassInstance;
import application.bootstrap.shaderpipeline.passmanager.PassManager;
import application.bootstrap.weatherpipeline.cloudmanager.WeatherSystem;
import application.bootstrap.worldpipeline.gridmanager.WorldSystem;
import application.bootstrap.worldpipeline.liquidmanager.WaterSystem;
import application.kernel.windowpipeline.window.WindowInstance;
import engine.root.EngineSetting;
import engine.root.SystemPackage;
import engine.util.mathematics.vectors.Vector4;
import it.unimi.dsi.fastutil.ints.IntArrayList;
import it.unimi.dsi.fastutil.objects.ObjectArrayList;

public class PostEffectsSystem extends SystemPackage {

    /*
     * Gathers this window's scene layers — sky, clouds, the lit world, water
     * and precipitation — into one scene target and runs the post effects over
     * it before it reaches the screen. Scene systems hand their targets to
     * pushSceneLayer() instead of the screen, and the layers are blitted in
     * layer order during render, once every one of them is queued for the
     * frame. A half-resolution prefilter measures each pixel's blur against
     * AutoFocusSystem's focus, kept sharp on the player behind the camera and
     * wherever the weather pass's clouds hide a surface, and draws out the bright parts, a
     * half-resolution blur gathers the depth of field and the bloom, and the
     * composite applies anti-aliasing, depth of field, bloom, color grading
     * and the lens effects at full resolution. Both half-resolution passes are
     * skipped while depth of field and bloom are off. The passes are cloned
     * for this window, so every window binds its own targets and focus, and
     * its own photo look, which photo mode sets and every other moment keeps
     * neutral.
     */

    // Internal
    private PassManager passManager;
    private RenderManager renderManager;
    private FBOManager fboManager;
    private FBORenderSystem fboRenderSystem;
    private WorldSystem worldSystem;
    private WaterSystem waterSystem;
    private WeatherSystem weatherSystem;
    private AutoFocusSystem autoFocusSystem;

    // Render Target
    private PassInstance prefilterPassInstance;
    private PassInstance blurPassInstance;
    private PassInstance compositePassInstance;
    private FBOInstance sceneFBOInstance;
    private FBOInstance prefilterFBOInstance;
    private FBOInstance blurFBOInstance;
    private FBOInstance compositeFBOInstance;

    // Scene Layers
    private ObjectArrayList<FBOInstance> sceneLayers;
    private IntArrayList sceneLayerOrders;

    // Grain
    private float grainTime;

    // Photo Look
    private Vector4 photoRow;

    // Internal \\

    @Override
    protected void create() {

        // Scene Layers
        this.sceneLayers = new ObjectArrayList<>();
        this.sceneLayerOrders = new IntArrayList();

        // Photo Look
        this.photoRow = new Vector4();
    }

    @Override
    protected void get() {

        this.passManager = get(PassManager.class);
        this.renderManager = get(RenderManager.class);
        this.fboManager = get(FBOManager.class);
        this.fboRenderSystem = get(FBORenderSystem.class);
        this.worldSystem = get(WorldSystem.class);
        this.waterSystem = get(WaterSystem.class);
        this.weatherSystem = get(WeatherSystem.class);
        this.autoFocusSystem = get(AutoFocusSystem.class);
    }

    @Override
    protected void awake() {

        WindowInstance windowInstance = context.getWindow();

        this.prefilterPassInstance = passManager.clonePass(RenderSetting.PASS_POST_PREFILTER);
        this.blurPassInstance = passManager.clonePass(RenderSetting.PASS_POST_BLUR);
        this.compositePassInstance = passManager.clonePass(RenderSetting.PASS_POST_COMPOSITE);
        this.sceneFBOInstance = fboManager.cloneFbo(RenderSetting.FBO_POST_SCENE, windowInstance);
        this.prefilterFBOInstance = fboManager.cloneFbo(RenderSetting.FBO_POST_PREFILTER, windowInstance);
        this.blurFBOInstance = fboManager.cloneFbo(RenderSetting.FBO_POST_BLUR, windowInstance);
        this.compositeFBOInstance = fboManager.cloneFbo(RenderSetting.FBO_POST_COMPOSITE, windowInstance);

        bindEffectTargets();
        clearPhotoLook();
    }

    @Override
    protected void update() {
        grainTime = (grainTime + internal.getDeltaTime()) % RenderSetting.GRAIN_TIME_PERIOD;
    }

    @Override
    protected void render() {

        WindowInstance windowInstance = context.getWindow();

        bindFocusData();
        queueFocusSources(windowInstance);
        compositeSceneLayers(windowInstance);

        if (settings.depthOfField || settings.bloom) {
            pushPrefilterPass(windowInstance);
            pushBlurPass(windowInstance);
        }

        pushCompositePass(windowInstance);
        fboRenderSystem.pushFbo(compositeFBOInstance, RenderSetting.LAYER_WORLD, windowInstance);
    }

    // Scene Layers \\

    public void pushSceneLayer(FBOInstance fBOInstance, int layer) {

        sceneLayers.add(fBOInstance);
        sceneLayerOrders.add(layer);
    }

    private void compositeSceneLayers(WindowInstance windowInstance) {

        for (int i = 0; i < sceneLayers.size(); i++) {

            FBOInstance layerFBOInstance = sceneLayers.get(i);

            renderManager.ensureFboRendered(layerFBOInstance, windowInstance);
            fboRenderSystem.pushFboToTarget(
                    layerFBOInstance, sceneFBOInstance, sceneLayerOrders.getInt(i), windowInstance);
        }

        renderManager.ensureFboRendered(sceneFBOInstance, windowInstance);

        sceneLayers.clear();
        sceneLayerOrders.clear();
    }

    // Targets \\

    private void bindEffectTargets() {

        int sceneColor = sceneFBOInstance.getColorTexture(RenderSetting.ATTACHMENT_COLOR);

        MaterialInstance prefilterMaterialInstance = prefilterPassInstance.getMaterial();

        prefilterMaterialInstance.setUniform(RenderSetting.UNIFORM_SCENE_COLOR, sceneColor);

        MaterialInstance blurMaterialInstance = blurPassInstance.getMaterial();

        blurMaterialInstance.setUniform(
                RenderSetting.UNIFORM_PREFILTER_FOCUS,
                prefilterFBOInstance.getColorTexture(RenderSetting.ATTACHMENT_FOCUS));
        blurMaterialInstance.setUniform(
                RenderSetting.UNIFORM_PREFILTER_BLOOM,
                prefilterFBOInstance.getColorTexture(RenderSetting.ATTACHMENT_BLOOM));

        MaterialInstance compositeMaterialInstance = compositePassInstance.getMaterial();

        compositeMaterialInstance.setUniform(RenderSetting.UNIFORM_SCENE_COLOR, sceneColor);
        compositeMaterialInstance.setUniform(
                RenderSetting.UNIFORM_BLUR_DEPTH_OF_FIELD,
                blurFBOInstance.getColorTexture(RenderSetting.ATTACHMENT_DEPTH_OF_FIELD));
        compositeMaterialInstance.setUniform(
                RenderSetting.UNIFORM_BLUR_BLOOM,
                blurFBOInstance.getColorTexture(RenderSetting.ATTACHMENT_BLOOM));
    }

    private void bindFocusData() {

        bindFocusData(prefilterPassInstance.getMaterial());
        bindFocusData(compositePassInstance.getMaterial());
    }

    private void bindFocusData(MaterialInstance materialInstance) {

        FBOInstance worldFBOInstance = worldSystem.getWorldFbo();
        FBOInstance weatherFBOInstance = weatherSystem.getWeatherFbo();

        materialInstance.setUniform(RenderSetting.UNIFORM_SCENE_DEPTH, worldFBOInstance.getDepthTexture());
        materialInstance.setUniform(
                RenderSetting.UNIFORM_SCENE_NORMAL,
                worldFBOInstance.getColorTexture(RenderSetting.ATTACHMENT_NORMAL));
        materialInstance.setUniform(RenderSetting.UNIFORM_WATER_DEPTH, waterSystem.getWaterFbo().getDepthTexture());
        materialInstance.setUniform(
                RenderSetting.UNIFORM_CLOUD_COLOR,
                weatherFBOInstance.getColorTexture(RenderSetting.ATTACHMENT_COLOR));
        materialInstance.setUniform(
                RenderSetting.UNIFORM_CLOUD_DISTANCE,
                weatherFBOInstance.getColorTexture(RenderSetting.ATTACHMENT_DISTANCE));
        materialInstance.setUniform(RenderSetting.UNIFORM_FOCUS_INVERSE, autoFocusSystem.getFocusInverse());
        materialInstance.setUniform(RenderSetting.UNIFORM_FOCUS_NEAR_APERTURE, autoFocusSystem.getNearAperture());
        materialInstance.setUniform(RenderSetting.UNIFORM_FOCUS_FAR_APERTURE, autoFocusSystem.getFarAperture());
        materialInstance.setUniform(
                RenderSetting.UNIFORM_SUBJECT_NEAR_INVERSE, autoFocusSystem.getSubjectNearInverse());
        materialInstance.setUniform(RenderSetting.UNIFORM_SUBJECT_FAR_INVERSE, autoFocusSystem.getSubjectFarInverse());
    }

    private void queueFocusSources(WindowInstance windowInstance) {

        renderManager.ensureFboRendered(worldSystem.getWorldFbo(), windowInstance);
        renderManager.ensureFboRendered(waterSystem.getWaterFbo(), windowInstance);
        renderManager.ensureFboRendered(weatherSystem.getWeatherFbo(), windowInstance);
    }

    // Passes \\

    private void pushPrefilterPass(WindowInstance windowInstance) {
        renderManager.pushRenderCall(
                prefilterPassInstance.getModelInstance(),
                prefilterFBOInstance,
                RenderSetting.PASS_DRAW_DEPTH,
                windowInstance);
    }

    private void pushBlurPass(WindowInstance windowInstance) {

        renderManager.ensureFboRendered(prefilterFBOInstance, windowInstance);
        renderManager.pushRenderCall(
                blurPassInstance.getModelInstance(),
                blurFBOInstance,
                RenderSetting.PASS_DRAW_DEPTH,
                windowInstance);
    }

    private void pushCompositePass(WindowInstance windowInstance) {

        compositePassInstance.getMaterial().setUniform(RenderSetting.UNIFORM_GRAIN_TIME, grainTime);
        renderManager.pushRenderCall(
                compositePassInstance.getModelInstance(),
                compositeFBOInstance,
                RenderSetting.PASS_DRAW_DEPTH,
                windowInstance);
    }

    // Photo Look \\

    public void setPhotoLook(
            PhotoFilterHandle photoFilterHandle,
            float exposure,
            float contrast,
            float saturation,
            float vignette,
            float grain) {
        writePhotoLook(photoFilterHandle, 1f, exposure, contrast, saturation, vignette, grain);
    }

    public void blendPhotoLook(PhotoFilterHandle photoFilterHandle, float amount) {
        writePhotoLook(photoFilterHandle, Math.clamp(amount, 0f, 1f), 1f, 1f, 1f, 0f, 0f);
    }

    private void writePhotoLook(
            PhotoFilterHandle photoFilterHandle,
            float amount,
            float exposure,
            float contrast,
            float saturation,
            float vignette,
            float grain) {

        MaterialInstance compositeMaterialInstance = compositePassInstance.getMaterial();
        float[] identity = RenderSetting.PHOTO_FILTER_IDENTITY;

        for (int channel = 0; channel < RenderSetting.UNIFORM_PHOTO_ROWS.length; channel++) {

            int offset = channel * EngineSetting.VECTOR4_COMPONENT_COUNT;

            photoFilterHandle.writeRow(channel, photoRow);
            photoRow.set(
                    identity[offset] + (photoRow.x - identity[offset]) * amount,
                    identity[offset + EngineSetting.AXIS_Y]
                            + (photoRow.y - identity[offset + EngineSetting.AXIS_Y]) * amount,
                    identity[offset + EngineSetting.AXIS_Z]
                            + (photoRow.z - identity[offset + EngineSetting.AXIS_Z]) * amount,
                    identity[offset + EngineSetting.AXIS_W]
                            + (photoRow.w - identity[offset + EngineSetting.AXIS_W]) * amount);
            compositeMaterialInstance.setUniform(RenderSetting.UNIFORM_PHOTO_ROWS[channel], photoRow);
        }

        compositeMaterialInstance.setUniform(RenderSetting.UNIFORM_PHOTO_EXPOSURE, exposure);
        compositeMaterialInstance.setUniform(RenderSetting.UNIFORM_PHOTO_CONTRAST,
                contrast * (1f + (photoFilterHandle.getContrast() - 1f) * amount));
        compositeMaterialInstance.setUniform(RenderSetting.UNIFORM_PHOTO_SATURATION, saturation);
        compositeMaterialInstance.setUniform(
                RenderSetting.UNIFORM_PHOTO_VIGNETTE, vignette + photoFilterHandle.getVignette() * amount);
        compositeMaterialInstance.setUniform(
                RenderSetting.UNIFORM_PHOTO_GRAIN, grain + photoFilterHandle.getGrain() * amount);
    }

    public void clearPhotoLook() {

        MaterialInstance compositeMaterialInstance = compositePassInstance.getMaterial();
        float[] identity = RenderSetting.PHOTO_FILTER_IDENTITY;

        for (int channel = 0; channel < RenderSetting.UNIFORM_PHOTO_ROWS.length; channel++) {

            int offset = channel * EngineSetting.VECTOR4_COMPONENT_COUNT;

            compositeMaterialInstance.setUniform(
                    RenderSetting.UNIFORM_PHOTO_ROWS[channel],
                    photoRow.set(
                            identity[offset], identity[offset + EngineSetting.AXIS_Y],
                            identity[offset + EngineSetting.AXIS_Z], identity[offset + EngineSetting.AXIS_W]));
        }

        compositeMaterialInstance.setUniform(RenderSetting.UNIFORM_PHOTO_EXPOSURE, 1f);
        compositeMaterialInstance.setUniform(RenderSetting.UNIFORM_PHOTO_CONTRAST, 1f);
        compositeMaterialInstance.setUniform(RenderSetting.UNIFORM_PHOTO_SATURATION, 1f);
        compositeMaterialInstance.setUniform(RenderSetting.UNIFORM_PHOTO_VIGNETTE, 0f);
        compositeMaterialInstance.setUniform(RenderSetting.UNIFORM_PHOTO_GRAIN, 0f);
    }

    // Accessible \\

    public FBOInstance getCompositeFbo() {
        return compositeFBOInstance;
    }
}
