package application.bootstrap.lightingpipeline.naturallightmanager;

import application.bootstrap.calendarpipeline.clock.ClockInstance;
import application.bootstrap.calendarpipeline.util.CelestialUtility;
import engine.root.SystemPackage;
import engine.util.mathematics.matrices.Matrix4;

class StarSphereSystem extends SystemPackage {

    /*
     * Turns the star sphere for one place each frame. The stars are fixed on
     * the sphere; the sphere turns with the grid's own local sidereal time,
     * the same turn that carries its sun and moon across the sky, tilts its
     * pole to the grid's latitude and stands it over the grid's true north,
     * so the sky any window sees is the true sky for its date, hour and
     * place. The resulting world-to-sphere rotation is read by
     * NaturalLightManager and pushed to that grid's CelestialData UBO.
     */

    // Output
    private Matrix4 rotation;

    // Internal \\

    @Override
    protected void create() {

        // Output
        this.rotation = new Matrix4();
    }

    // Update \\

    void update(ClockInstance clockInstance) {

        double latitude = CelestialUtility.resolveObserverLatitude(clockInstance.getLatitudeFactor());

        CelestialUtility.resolveStarRotation(
                clockInstance.getSiderealTime(),
                latitude,
                clockInstance.getNorthHeading(),
                rotation);
    }

    // Accessible \\

    Matrix4 getRotation() {
        return rotation;
    }
}
