package application.bootstrap.lightingpipeline.naturallightmanager;

import application.bootstrap.calendarpipeline.clock.ClockInstance;
import application.bootstrap.calendarpipeline.util.CelestialUtility;
import engine.root.EngineSetting;
import engine.root.SystemPackage;
import engine.util.mathematics.vectors.Vector3;

public class SunLightSystem extends SystemPackage {

    /*
     * Computes sun direction, color, and intensity each frame for one grid.
     * Direction is the true sun the grid's clock turned onto its horizon,
     * high in summer and low in winter by the world's tilt; intensity peaks
     * with the sun overhead and falls to zero at the horizon cutoff, so a
     * winter noon is weaker than a summer one.
     */

    // Output
    private final Vector3 direction = new Vector3();
    private final Vector3 color = new Vector3(1f, 1f, 1f);
    private float intensity;

    // Settings
    private float SUN_HORIZON_CUTOFF;

    // Internal \\

    @Override
    protected void create() {

        // Settings
        this.SUN_HORIZON_CUTOFF = EngineSetting.SUN_HORIZON_CUTOFF;
    }

    // Update \\

    public void update(ClockInstance clockInstance) {

        direction.set(clockInstance.getSunDirection());
        color.set(1f, 1f, 1f);
        intensity = computeIntensity(CelestialUtility.resolveZenithShare(direction) * 2f);
    }

    private float computeIntensity(float zenithDistance) {

        if (zenithDistance > SUN_HORIZON_CUTOFF)
            return 0f;

        float blend = 1f - (zenithDistance / SUN_HORIZON_CUTOFF);

        return blend * blend;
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