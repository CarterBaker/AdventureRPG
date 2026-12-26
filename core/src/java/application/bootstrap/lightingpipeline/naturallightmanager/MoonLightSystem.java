package application.bootstrap.lightingpipeline.naturallightmanager;

import application.bootstrap.calendarpipeline.clock.ClockHandle;
import application.bootstrap.calendarpipeline.clock.ClockInstance;
import application.bootstrap.calendarpipeline.clockmanager.ClockManager;
import application.bootstrap.calendarpipeline.util.CelestialUtility;
import application.bootstrap.lightingpipeline.LightingSetting;
import application.bootstrap.universepipeline.planet.PlanetMoonStruct;
import engine.root.SystemPackage;
import engine.util.mathematics.vectors.Vector3;

public class MoonLightSystem extends SystemPackage {

    /*
     * Computes the direction, color and intensity of moonlight each frame from
     * every moon's place in its orbit, read live from the clock so it follows
     * a change of planet. A moon stands on the sky its phase ahead of the sun,
     * beside it when new and opposite it when full, so it rises later every
     * day, riding above or below the sun's path, as the grid's clock turned it
     * onto its horizon. Its light grows with how much of its face is lit and
     * with how large it stands in the sky, up to a limit, so the planet over a
     * moon's ground lights its night without making a day of it, and dims by
     * the air it crosses. Moons up together shine as one light, from between
     * them and nearer the brighter, so the light never jumps as one rises; a
     * planet with no moon has none.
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
    private float MOON_INTENSITY_CEILING;
    private float MOON_MAX_SIZE_SHARE;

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
        this.MOON_INTENSITY_CEILING = LightingSetting.MOON_INTENSITY_CEILING;
        this.MOON_MAX_SIZE_SHARE = LightingSetting.MOON_MAX_SIZE_SHARE;
    }

    @Override
    protected void get() {

        // Internal
        this.clockManager = get(ClockManager.class);
    }

    // Update \\

    public void update(ClockInstance clockInstance, float skyThickness) {

        ClockHandle clockHandle = clockManager.getClockHandle();
        PlanetMoonStruct[] planetMoonStructs = clockHandle.getMoons();

        direction.set(0f, 0f, 0f);
        color.set(0f, 0f, 0f);
        this.intensity = 0f;

        for (int i = 0; i < planetMoonStructs.length; i++)
            addMoon(
                    clockInstance.getMoonDirection(i),
                    clockHandle.getLunarIllumination(i),
                    clockInstance.getMoonScale(i),
                    skyThickness);

        settle(clockInstance);
    }

    private void addMoon(Vector3 moonDirection, float illumination, float sizeScale, float skyThickness) {

        float phaseScale = MOON_PHASE_MIN + illumination * MOON_PHASE_MAX;
        float moonIntensity = Math.min(
                MOON_INTENSITY_CEILING,
                CelestialUtility.resolveAirTransmittance(moonDirection, skyThickness) * phaseScale
                * MOON_MAX_INTENSITY) * Math.min(MOON_MAX_SIZE_SHARE, sizeScale * sizeScale);
        float brightness = (MOON_BRIGHTNESS_BASE + illumination * MOON_BRIGHTNESS_LUNAR_SCALE) * moonIntensity;

        direction.x += moonDirection.x * moonIntensity;
        direction.y += moonDirection.y * moonIntensity;
        direction.z += moonDirection.z * moonIntensity;
        color.x += brightness * MOON_COLOR_R;
        color.y += brightness * MOON_COLOR_G;
        color.z += brightness * MOON_COLOR_B;
        this.intensity += moonIntensity;
    }

    private void settle(ClockInstance clockInstance) {

        if (intensity <= 0f) {
            if (clockManager.getClockHandle().getMoons().length > 0)
                direction.set(clockInstance.getMoonDirection(0));
            else
                direction.set(0f, -1f, 0f);

            return;
        }

        color.multiply(1f / intensity);
        direction.normalize();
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
