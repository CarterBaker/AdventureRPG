package application.bootstrap.calendarpipeline.clock;

import application.bootstrap.calendarpipeline.util.CelestialUtility;
import engine.root.InstancePackage;
import engine.util.mathematics.vectors.Vector3;
import engine.util.mathematics.vectors.Vector3Double;

public class ClockInstance extends InstancePackage {

    /*
     * Time-of-day state for one place on the world's Y axis rather than the
     * world as a whole — two locations far enough apart on that axis can be
     * in day and night simultaneously. Recomputed every frame per grid by
     * ClockManager, from the shared global clock plus that grid's own
     * active chunk coordinate. One instance per grid, created once and
     * held for that grid's lifetime — never shared, never rebuilt. The local
     * time of day is the true solar time there, which with the latitude
     * turns the sun's and the moon's places on the sky onto this place's
     * horizon, and the local sidereal time the stars turn by. The visual
     * time of day bends the local time so sunrise and sunset fall at a
     * quarter and three quarters, and solar elevation is the vertical
     * component of the sun on that visual day, from -1 through 0 at the
     * horizon to 1. The north heading is the angle from the grid's +Z toward
     * its +X at which true north lies there, which turns the sky onto the
     * grid; the sun and moon directions are given already turned, and lifted
     * by the air's refraction at the place's temperature, with how much the
     * air flattens each disc there.
     */

    // State
    private double visualTimeOfDay;
    private double localTimeOfDay;
    private double locationOffset;
    private double latitudeFactor;
    private double northHeading;
    private double solarElevation;
    private double siderealTime;

    // Sky
    private Vector3 sunDirection;
    private Vector3 moonDirection;
    private float sunSquash;
    private float moonSquash;

    // Constructor \\

    public void constructor() {

        // Sky
        this.sunDirection = new Vector3();
        this.moonDirection = new Vector3();
    }

    // Update \\

    public void update(
            double visualTimeOfDay,
            double localTimeOfDay,
            double locationOffset,
            double latitudeFactor,
            double northHeading,
            ClockHandle clockHandle,
            float temperature) {

        this.visualTimeOfDay = visualTimeOfDay;
        this.localTimeOfDay = localTimeOfDay;
        this.locationOffset = locationOffset;
        this.latitudeFactor = latitudeFactor;
        this.northHeading = northHeading;
        this.solarElevation = CelestialUtility.resolveSolarElevation(visualTimeOfDay);
        this.siderealTime = CelestialUtility.resolveSiderealTime(localTimeOfDay, clockHandle.getSolarPlace());

        this.sunSquash = resolveBodyDirection(clockHandle.getSolarPlace(), temperature, sunDirection);
        this.moonSquash = resolveBodyDirection(clockHandle.getLunarPlace(), temperature, moonDirection);
    }

    private float resolveBodyDirection(Vector3Double place, float temperature, Vector3 out) {

        CelestialUtility.resolveHorizonDirection(
                place,
                siderealTime,
                CelestialUtility.resolveObserverLatitude(latitudeFactor),
                out);

        float squash = CelestialUtility.resolveRefractionSquash(
                Math.asin(Math.max(-1.0, Math.min(1.0, out.y))),
                temperature);

        CelestialUtility.applyRefraction(out, temperature);
        CelestialUtility.applyNorthHeading(northHeading, out);

        return squash;
    }

    // Accessible \\

    public double getVisualTimeOfDay() {
        return visualTimeOfDay;
    }

    public double getLocalTimeOfDay() {
        return localTimeOfDay;
    }

    public double getLocationOffset() {
        return locationOffset;
    }

    public double getLatitudeFactor() {
        return latitudeFactor;
    }

    public double getNorthHeading() {
        return northHeading;
    }

    public double getSolarElevation() {
        return solarElevation;
    }

    public double getSiderealTime() {
        return siderealTime;
    }

    public Vector3 getSunDirection() {
        return sunDirection;
    }

    public Vector3 getMoonDirection() {
        return moonDirection;
    }

    public float getSunSquash() {
        return sunSquash;
    }

    public float getMoonSquash() {
        return moonSquash;
    }
}
