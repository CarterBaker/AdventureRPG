package application.bootstrap.lightingpipeline.naturallightmanager;

import application.bootstrap.calendarpipeline.clock.ClockHandle;
import application.bootstrap.calendarpipeline.clock.ClockInstance;
import application.bootstrap.calendarpipeline.clockmanager.ClockManager;
import application.bootstrap.calendarpipeline.util.CelestialUtility;
import application.bootstrap.lightingpipeline.LightingSetting;
import engine.root.SystemPackage;
import engine.util.mathematics.vectors.Vector3;

public class MoonLightSystem extends SystemPackage {

    /*
     * Computes moon direction, color and intensity each frame from time of day
     * and the moon's place in its orbit, read live from the clock so it follows
     * world switches. The moon stands on the sky its phase ahead of the sun —
     * beside it when new, opposite it when full — so it rises later every
     * day, riding above or below the sun's path by its orbital latitude, as
     * the grid's clock turned it onto its horizon. Its light grows
     * with how much of its face is lit and with how close it passes, dims by
     * the air it crosses, and a calendar with no moon gives none.
     */

    // Output
    private Vector3 direction;
    private Vector3 color;
    private float intensity;

    // Internal
    private ClockManager clockManager;

    // Settings
    private float MOON_BRIGHTNESS_BASE;
    private float MOON_BRIGHTNESS_LUNAR_SCALE;
    private float MOON_COLOR_R;
    private float MOON_COLOR_G;
    private float MOON_COLOR_B;
    private float MOON_PHASE_MIN;
    private float MOON_PHASE_MAX;
    private float MOON_MAX_INTENSITY;

    // Internal \\

    @Override
    protected void create() {

        // Output
        this.direction = new Vector3();
        this.color = new Vector3();

        // Settings
        this.MOON_BRIGHTNESS_BASE = LightingSetting.MOON_BRIGHTNESS_BASE;
        this.MOON_BRIGHTNESS_LUNAR_SCALE = LightingSetting.MOON_BRIGHTNESS_LUNAR_SCALE;
        this.MOON_COLOR_R = LightingSetting.MOON_COLOR_R;
        this.MOON_COLOR_G = LightingSetting.MOON_COLOR_G;
        this.MOON_COLOR_B = LightingSetting.MOON_COLOR_B;
        this.MOON_PHASE_MIN = LightingSetting.MOON_PHASE_MIN;
        this.MOON_PHASE_MAX = LightingSetting.MOON_PHASE_MAX;
        this.MOON_MAX_INTENSITY = LightingSetting.MOON_MAX_INTENSITY;
    }

    @Override
    protected void get() {

        // Internal
        this.clockManager = get(ClockManager.class);
    }

    // Update \\

    public void update(ClockInstance clockInstance) {

        ClockHandle clockHandle = clockManager.getClockHandle();
        float illumination = clockHandle.getLunarIllumination();
        float sizeScale = clockHandle.getLunarSizeScale();

        direction.set(clockInstance.getMoonDirection());

        float brightness = MOON_BRIGHTNESS_BASE + illumination * MOON_BRIGHTNESS_LUNAR_SCALE;

        color.set(brightness * MOON_COLOR_R, brightness * MOON_COLOR_G, brightness * MOON_COLOR_B);
        intensity = computeIntensity(CelestialUtility.resolveAirTransmittance(direction), illumination)
                * sizeScale * sizeScale;
    }

    private float computeIntensity(float transmittance, float illumination) {

        float phaseScale = MOON_PHASE_MIN + illumination * MOON_PHASE_MAX;

        return transmittance * phaseScale * MOON_MAX_INTENSITY;
    }

    // Accessible \\

    public Vector3 getDirection() {
        return direction;
    }

    public Vector3 getColor() {
        return color;
    }

    public float getIntensity() {
        return intensity;
    }
}
