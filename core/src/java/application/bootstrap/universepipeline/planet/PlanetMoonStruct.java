package application.bootstrap.universepipeline.planet;

import application.bootstrap.universepipeline.UniverseSetting;
import engine.root.StructPackage;
import engine.util.mathematics.vectors.Vector3;

public class PlanetMoonStruct extends StructPackage {

    /*
     * One moon of a planet and the orbit it keeps, in the planet's own days
     * and radii: how many days pass from one new moon to the next, the phase
     * it shows on the first day, how far its path tilts from the sun's, how
     * many days it takes to swing above that path and back, how many lie
     * between one close pass and the next and how much larger it looks at its
     * closest, its mean distance from the planet's centre, its own radius and
     * the color of its ground. The apparent scale is how large it stands in
     * the sky against our own moon, and the tidal scale how hard it pulls the
     * sea against ours, which falls off with the cube of distance.
     */

    // Identity
    private final String moonName;

    // Orbit
    private final float cycleDays;
    private final float phaseOffset;
    private final float inclinationRadians;
    private final float nodalCycleDays;
    private final float distanceCycleDays;
    private final float sizeVariation;

    // Body
    private final float distance;
    private final float radius;
    private final Vector3 color;

    // Calculated
    private final float apparentScale;
    private final float tidalScale;

    // Constructor \\

    public PlanetMoonStruct(
            String moonName,
            float cycleDays,
            float phaseOffset,
            float inclinationRadians,
            float nodalCycleDays,
            float distanceCycleDays,
            float sizeVariation,
            float distance,
            float radius,
            Vector3 color) {

        // Identity
        this.moonName = moonName;

        // Orbit
        this.cycleDays = cycleDays;
        this.phaseOffset = phaseOffset;
        this.inclinationRadians = inclinationRadians;
        this.nodalCycleDays = nodalCycleDays;
        this.distanceCycleDays = distanceCycleDays;
        this.sizeVariation = sizeVariation;

        // Body
        this.distance = distance;
        this.radius = radius;
        this.color = color;

        // Calculated
        this.apparentScale = radius / distance / UniverseSetting.REFERENCE_MOON_APPARENT_SIZE;
        this.tidalScale = apparentScale * apparentScale * apparentScale;
    }

    // Accessible \\

    public String getMoonName() {
        return moonName;
    }

    public float getCycleDays() {
        return cycleDays;
    }

    public int getWholeCycleDays() {
        return Math.max(1, Math.round(cycleDays));
    }

    public float getPhaseOffset() {
        return phaseOffset;
    }

    public float getInclinationRadians() {
        return inclinationRadians;
    }

    public float getNodalCycleDays() {
        return nodalCycleDays;
    }

    public float getDistanceCycleDays() {
        return distanceCycleDays;
    }

    public float getSizeVariation() {
        return sizeVariation;
    }

    public float getDistance() {
        return distance;
    }

    public float getRadius() {
        return radius;
    }

    public Vector3 getColor() {
        return color;
    }

    public float getApparentScale() {
        return apparentScale;
    }

    public float getTidalScale() {
        return tidalScale;
    }
}
