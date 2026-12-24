package application.bootstrap.weatherpipeline.skymanager;

import application.bootstrap.shaderpipeline.texturemanager.TextureManager;
import application.bootstrap.weatherpipeline.WeatherSetting;
import application.bootstrap.weatherpipeline.util.SkyNoiseUtility;
import engine.root.EngineSetting;
import engine.root.ManagerPackage;

public class SkyManager extends ManagerPackage {

    /*
     * Owns the sky's live color state. SkyPaletteBranch blends the season
     * palettes the year currently sits between and places them at any solar
     * elevation; SkyColorSystem combines that with each grid's temperature
     * and local weather into the per-grid SkyColorData UBO every frame. The
     * season blend follows the clock's calendar on its own, so a world
     * switch needs nothing from here. It also bakes the sky's gradient noise
     * once on waking (SkyNoiseUtility), a map and a curve kept on the GPU for
     * the sky pass to read.
     */

    // Internal
    private TextureManager textureManager;

    // Branches
    private SkyPaletteBranch skyPaletteBranch;
    private SkyColorSystem skyColorSystem;

    // Sky Noise
    private int skyNoiseTexture;
    private int skyNoiseCurveTexture;

    // Internal \\

    @Override
    protected void create() {

        // Branches
        this.skyPaletteBranch = create(SkyPaletteBranch.class);
        this.skyColorSystem = create(SkyColorSystem.class);
    }

    @Override
    protected void get() {
        this.textureManager = get(TextureManager.class);
    }

    @Override
    protected void awake() {

        skyColorSystem.assignData(skyPaletteBranch);

        // Sky Noise
        this.skyNoiseTexture = textureManager.createHalfFloatTexture2D(
                SkyNoiseUtility.bakeSkyNoise(),
                WeatherSetting.SKY_NOISE_MAP_SIZE,
                WeatherSetting.SKY_NOISE_MAP_SIZE,
                WeatherSetting.SKY_NOISE_CHANNELS,
                EngineSetting.GL_CLAMP_TO_EDGE,
                EngineSetting.GL_LINEAR);
        this.skyNoiseCurveTexture = textureManager.createHalfFloatTexture2D(
                SkyNoiseUtility.bakeSkyNoiseCurve(),
                WeatherSetting.SKY_NOISE_CURVE_SIZE,
                1,
                WeatherSetting.SKY_NOISE_CHANNELS,
                EngineSetting.GL_CLAMP_TO_EDGE,
                EngineSetting.GL_LINEAR);
    }

    // Accessible \\

    public int getSkyNoiseTexture() {
        return skyNoiseTexture;
    }

    public int getSkyNoiseCurveTexture() {
        return skyNoiseCurveTexture;
    }
}
