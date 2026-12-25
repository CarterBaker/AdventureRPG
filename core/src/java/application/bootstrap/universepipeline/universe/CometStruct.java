package application.bootstrap.universepipeline.universe;

import engine.root.StructPackage;
import engine.util.mathematics.vectors.Vector3;
import engine.util.mathematics.vectors.Vector3Double;

public class CometStruct extends StructPackage {

    /*
     * One comet of a star system and the long ellipse it keeps round its star,
     * in astronomical units and the universe's own years: how many years pass
     * between visits, how close it comes to the star, the years after the
     * calendar's first day it first does, and how its path lies against the
     * planets': its tilt from their plane, the turn at which it rises through
     * it and the turn from there to its closest point. How large the ellipse
     * is follows from its period by Kepler's third law, and how stretched from
     * its closest point. The brightness is how it shines one unit from both
     * the star and the watcher, and the tail length how far its tail reaches
     * there. The two axes of the ellipse are worked out once: one toward its
     * closest point, one along its short side.
     */

    // Orbit
    private final double periodYears;
    private final double firstReturnYears;
    private final double eccentricity;

    // Look
    private final float brightness;
    private final float tailLength;
    private final Vector3 color;

    // Calculated
    private final Vector3Double longAxis;
    private final Vector3Double shortAxis;

    // Constructor \\

    public CometStruct(
            float periodYears,
            float perihelionDistance,
            float firstReturnYears,
            double inclination,
            double node,
            double periapsis,
            float brightness,
            float tailLength,
            Vector3 color) {

            // Orbit
        double semiMajorAxis = Math.cbrt((double) periodYears * periodYears);

        this.periodYears = periodYears;
        this.firstReturnYears = firstReturnYears;
        this.eccentricity = 1.0 - perihelionDistance / semiMajorAxis;

        // Look
        this.brightness = brightness;
        this.tailLength = tailLength;
        this.color = color;

        // Calculated
        double semiMinorAxis = semiMajorAxis * Math.sqrt(1.0 - eccentricity * eccentricity);
        double cosTilt = Math.cos(inclination);
        double sinTilt = Math.sin(inclination);
        double cosNode = Math.cos(node);
        double sinNode = Math.sin(node);
        double cosPeriapsis = Math.cos(periapsis);
        double sinPeriapsis = Math.sin(periapsis);

        this.longAxis = new Vector3Double(
                cosNode * cosPeriapsis - sinNode * sinPeriapsis * cosTilt,
                sinNode * cosPeriapsis + cosNode * sinPeriapsis * cosTilt,
                sinPeriapsis * sinTilt).multiply(semiMajorAxis);
        this.shortAxis = new Vector3Double(
                -cosNode * sinPeriapsis - sinNode * cosPeriapsis * cosTilt,
                -sinNode * sinPeriapsis + cosNode * cosPeriapsis * cosTilt,
                cosPeriapsis * sinTilt).multiply(semiMinorAxis);
    }

    // Accessible \\

    public double getPeriodYears() {
        return periodYears;
    }

    public double getFirstReturnYears() {
        return firstReturnYears;
    }

    public double getEccentricity() {
        return eccentricity;
    }

    public Vector3Double getLongAxis() {
        return longAxis;
    }

    public Vector3Double getShortAxis() {
        return shortAxis;
    }

    public float getBrightness() {
        return brightness;
    }

    public float getTailLength() {
        return tailLength;
    }

    public Vector3 getColor() {
        return color;
    }
}
