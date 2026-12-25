package application.bootstrap.universepipeline.planet;

import engine.root.StructPackage;

public class PlanetOrbitStruct extends StructPackage {

    /*
     * The path a planet takes round its star: its mean distance in
     * astronomical units, the orbit's eccentricity, the share of the year at
     * which the planet passes closest (perihelion) and the share at which the
     * sun crosses its equator northward (the vernal equinox), and the
     * longitude round the star its equinox lies at, which spreads the planets
     * of a system apart. The sunlight reaching it, against what reaches a
     * planet one unit out, falls with the square of that distance.
     */

    // Internal
    private final float distance;
    private final float eccentricity;
    private final float perihelion;
    private final float equinox;
    private final double longitude;
    private final float sunlight;

    // Constructor \\

    public PlanetOrbitStruct(float distance, float eccentricity, float perihelion, float equinox, double longitude) {

        // Internal
        this.distance = distance;
        this.eccentricity = eccentricity;
        this.perihelion = perihelion;
        this.equinox = equinox;
        this.longitude = longitude;
        this.sunlight = 1f / (distance * distance);
    }

    // Accessible \\

    public float getDistance() {
        return distance;
    }

    public float getEccentricity() {
        return eccentricity;
    }

    public float getPerihelion() {
        return perihelion;
    }

    public float getEquinox() {
        return equinox;
    }

    public double getLongitude() {
        return longitude;
    }

    public float getSunlight() {
        return sunlight;
    }
}
