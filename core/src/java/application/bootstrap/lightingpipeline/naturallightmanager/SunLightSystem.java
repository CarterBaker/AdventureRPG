package application.bootstrap.lightingpipeline.naturallightmanager;

import application.bootstrap.calendarpipeline.clock.ClockHandle;
import application.bootstrap.calendarpipeline.clock.ClockInstance;
import application.bootstrap.calendarpipeline.util.CelestialUtility;
import application.bootstrap.lightingpipeline.LightingSetting;
import engine.root.SystemPackage;
import engine.util.mathematics.vectors.Vector3;

public class SunLightSystem extends SystemPackage {

    /*
     * Computes sun direction, color, and intensity each frame for one grid.
     * Direction is the true sun the grid's clock turned onto its horizon, high
     * in summer and low in winter by the world's tilt; intensity is the
     * sunlight the air lets through, full overhead, dimming only as the sun
     * nears the horizon and its light crosses more air, and gone once it sets.
     * The star the planet circles gives the light its color, and how far out
     * it circles how bright noon is. Out in space no air dims it and no ground
     * hides it, and a ship's deck is lit as if the sun never sank below it.
     */

    // Output
    private Vector3 direction;
    private Vector3 color;
    private float intensity;

    // Internal \\

    @Override
    protected void create() {

        // Output
        this.direction = new Vector3();
        this.color = new Vector3();
    }

    // Update \\

    public void update(ClockInstance clockInstance, ClockHandle clockHandle, float skyThickness) {

        direction.set(clockInstance.getSunDirection());
        color.set(clockHandle.getStarColor());

        if (clockInstance.isInSpace()) {
            direction.y = Math.max(direction.y, LightingSetting.SUN_SPACE_LEAST_ELEVATION);
            direction.normalize();
            intensity = clockInstance.getStarBrightness();
            return;
        }

        intensity = clockInstance.getStarBrightness()
                * CelestialUtility.resolveAirTransmittance(direction, skyThickness);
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
