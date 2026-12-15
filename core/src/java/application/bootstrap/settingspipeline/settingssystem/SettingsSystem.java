package application.bootstrap.settingspipeline.settingssystem;

import application.bootstrap.shaderpipeline.texturemanager.TextureManager;
import application.bootstrap.shaderpipeline.ubo.UBOHandle;
import application.bootstrap.shaderpipeline.ubomanager.UBOManager;
import application.bootstrap.worldpipeline.grid.GridRangeStruct;
import application.kernel.windowpipeline.window.WindowInstance;
import application.kernel.windowpipeline.windowmanager.WindowManager;
import engine.root.EngineSetting;
import engine.root.SystemPackage;
import engine.settings.SettingsUtility;
import it.unimi.dsi.fastutil.objects.ObjectArrayList;

public class SettingsSystem extends SystemPackage {

    /*
     * Applies user settings to the running engine and writes them to disk.
     * Every settings change routes through one method per category: display
     * mode through the window platform, field of view onto every window's
     * camera, render settings through onRenderSettingsChanged() (character
     * detail through applyCharacterDetail(), the uniform alone), effect
     * settings through applyPostProcessing(), and saveSettings() for the
     * file. Owns the RenderSettingsData and PostProcessData UBOs — the single
     * source of truth for render and effect settings on the GPU — and the two
     * ranges grids follow: the play range, and the main menu's range. Either
     * leaves out its chunks or its distant terrain as a reach of zero. A
     * settings change edits both in place and raises the range revision,
     * which WorldStreamManager follows, so settings never reach into the world
     * and an engine without one runs them alone.
     */

    // Internal
    private UBOManager uboManager;
    private TextureManager textureManager;
    private WindowManager windowManager;

    // UBO
    private UBOHandle renderSettingsUBOHandle;
    private UBOHandle postProcessUBOHandle;

    // Ranges
    private GridRangeStruct playRangeGridRangeStruct;
    private GridRangeStruct menuRangeGridRangeStruct;
    private int rangeRevision;

    // Internal \\

    @Override
    protected void create() {

        // Ranges
        this.playRangeGridRangeStruct = new GridRangeStruct();
        this.menuRangeGridRangeStruct = new GridRangeStruct();
    }

    @Override
    protected void get() {

        this.uboManager = get(UBOManager.class);
        this.textureManager = get(TextureManager.class);
        this.windowManager = get(WindowManager.class);
    }

    @Override
    protected void awake() {

        this.renderSettingsUBOHandle = uboManager.getUBOHandleFromUBOName(EngineSetting.SETTINGS_UBO);
        this.postProcessUBOHandle = uboManager.getUBOHandleFromUBOName(EngineSetting.POST_PROCESS_UBO);

        refreshRanges();
        pushEngineSettings();
        pushRenderSettings();
        applyPostProcessing();
    }

    // Settings \\

    private void pushEngineSettings() {
        renderSettingsUBOHandle.updateUniform(EngineSetting.UNIFORM_CHUNK_SIZE, (float) EngineSetting.CHUNK_SIZE);
    }

    private void pushRenderSettings() {

        renderSettingsUBOHandle.updateUniform(EngineSetting.UNIFORM_RENDER_DISTANCE, (float) settings.maxRenderDistance);
        renderSettingsUBOHandle.updateUniform(EngineSetting.UNIFORM_DETAIL_RADIUS, (float) settings.detailRadius);
        renderSettingsUBOHandle.updateUniform(
                EngineSetting.UNIFORM_CHARACTER_DETAIL,
                (float) settings.characterDetailDistance);
        renderSettingsUBOHandle.updateUniform(
                EngineSetting.UNIFORM_TEXTURE_ANISOTROPY,
                textureManager.getTextureAnisotropy());
        uboManager.push(renderSettingsUBOHandle);
    }

    public void applyRenderSettings() {
        pushRenderSettings();
    }

    public void onRenderSettingsChanged() {

        refreshRanges();
        this.rangeRevision++;
        pushRenderSettings();
    }

    public void applyCharacterDetail() {
        pushRenderSettings();
    }

    // Textures \\

    public void applyTextureQuality() {
        textureManager.applyTextureQuality(settings.textureQuality);
    }

    public void applyTextureAnisotropy() {

        textureManager.applyTextureAnisotropy(settings.textureAnisotropy);
        pushRenderSettings();
    }

    // Ranges \\

    public void applyTreeDetail() {
        refreshRanges();
    }

    private void refreshRanges() {

        int playMacros = settings.macroTerrain ? 1 : 0;
        int menuChunks = settings.menuChunkStreaming ? 1 : 0;
        int menuMacros = settings.menuMacroTerrain ? 1 : 0;

        playRangeGridRangeStruct.set(
                settings.maxRenderDistance,
                settings.treeDetailDistance,
                EngineSetting.MACRO_RENDER_DISTANCE_BLOCKS * playMacros,
                settings.treeModelDistance,
                settings.treeSharedLevel);
        menuRangeGridRangeStruct.set(
                settings.menuRenderDistance * menuChunks,
                settings.menuTreeDetailDistance,
                EngineSetting.MACRO_RENDER_DISTANCE_BLOCKS * menuMacros,
                settings.treeModelDistance,
                settings.treeSharedLevel);
    }

    // Post Processing \\

    public void applyPostProcessing() {

        // Outlines
        postProcessUBOHandle.updateUniform(EngineSetting.UNIFORM_OUTLINE_ENABLED, settings.outlines);
        postProcessUBOHandle.updateUniform(EngineSetting.UNIFORM_OUTLINE_THICKNESS, settings.outlineThickness);
        postProcessUBOHandle.updateUniform(EngineSetting.UNIFORM_OUTLINE_STRENGTH, settings.outlineStrength);

        // Image
        postProcessUBOHandle.updateUniform(EngineSetting.UNIFORM_ANTI_ALIASING, settings.antiAliasing);
        postProcessUBOHandle.updateUniform(EngineSetting.UNIFORM_DOF_ENABLED, settings.depthOfField);
        postProcessUBOHandle.updateUniform(EngineSetting.UNIFORM_DOF_STRENGTH, settings.depthOfFieldStrength);
        postProcessUBOHandle.updateUniform(EngineSetting.UNIFORM_DOF_BLUR, settings.depthOfFieldBlur);
        postProcessUBOHandle.updateUniform(EngineSetting.UNIFORM_BLOOM_ENABLED, settings.bloom);
        postProcessUBOHandle.updateUniform(EngineSetting.UNIFORM_BLOOM_INTENSITY, settings.bloomIntensity);

        // Color
        postProcessUBOHandle.updateUniform(EngineSetting.UNIFORM_BRIGHTNESS, settings.brightness);
        postProcessUBOHandle.updateUniform(EngineSetting.UNIFORM_CONTRAST, settings.contrast);
        postProcessUBOHandle.updateUniform(EngineSetting.UNIFORM_SATURATION, settings.saturation);

        // Lens
        postProcessUBOHandle.updateUniform(EngineSetting.UNIFORM_VIGNETTE, settings.vignette);
        postProcessUBOHandle.updateUniform(EngineSetting.UNIFORM_CHROMATIC_ABERRATION, settings.chromaticAberration);
        postProcessUBOHandle.updateUniform(EngineSetting.UNIFORM_FILM_GRAIN, settings.filmGrain);

        uboManager.push(postProcessUBOHandle);
    }

    // Display \\

    public void applyFullscreen() {
        internal.windowPlatform.setFullscreen(settings.fullscreen);
    }

    public void applyVsync() {
        internal.windowPlatform.setVsync(settings.vsync);
    }

    // Camera \\

    public void applyFieldOfView() {

        ObjectArrayList<WindowInstance> windows = windowManager.getWindows();

        for (int i = 0; i < windows.size(); i++)
            windows.get(i).getActiveCamera().setFOV(settings.FOV);
    }

    // Bindings \\

    public void resetBindings() {
        SettingsUtility.resetBindings(settings);
    }

    // Persistence \\

    public void saveSettings() {

        SettingsUtility.flushBindings(settings);
        SettingsUtility.save(internal.settingsFile, settings);
    }

    // Accessible \\

    public GridRangeStruct getPlayRange() {
        return playRangeGridRangeStruct;
    }

    public GridRangeStruct getMenuRange() {
        return menuRangeGridRangeStruct;
    }

    public int getRangeRevision() {
        return rangeRevision;
    }
}
