package application.bootstrap.lightingpipeline.naturallightmanager;

import application.bootstrap.calendarpipeline.clock.ClockInstance;
import application.bootstrap.calendarpipeline.util.CelestialUtility;
import engine.root.SystemPackage;
import engine.util.mathematics.vectors.Vector3;

public class SunLightSystem extends SystemPackage {

    /*
     * Computes sun direction, color, and intensity each frame for one grid.
     * Direction is the true sun the grid's clock turned onto its horizon,
     * high in summer and low in winter by the world's tilt; intensity is the
     * sunlight the air lets through, full overhead, dimming only as the sun
     * nears the horizon and its light crosses more air, and gone once it
     * sets.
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
        this.color = new Vector3(1f, 1f, 1f);
    }

    // Update \\

    public void update(ClockInstance clockInstance) {

        direction.set(clockInstance.getSunDirection());
        color.set(1f, 1f, 1f);
        intensity = CelestialUtility.resolveAirTransmittance(direction);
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