package application.bootstrap.calendarpipeline.calendar;

import application.bootstrap.worldpipeline.WorldSetting;
import engine.root.StructPackage;

public class CalendarStarStruct extends StructPackage {

    /*
     * The star this calendar's world orbits and the shape of that orbit: its
     * mean distance in astronomical units, its luminosity relative to our
     * sun, the orbit's eccentricity, the share of the year at which the world
     * passes closest (perihelion) and the share at which the sun crosses the
     * equator northward (the vernal equinox). The calendar's year is that
     * orbit, so the star lives beside it. Received light falls off with the
     * square of distance and a planet's temperature follows the fourth root
     * of received light, so temperatureScale — 1.0 for an Earth-like orbit —
     * is the factor every absolute temperature is multiplied by. The star's
     * disc looks smaller the farther away it is, so apparentScale — also 1.0
     * for an Earth-like orbit — sizes the sun drawn in the sky at the mean
     * distance, the orbit's distance through the year growing and shrinking
     * it about that.
     */

    // Internal
    private final float distance;
    private final float luminosity;
    private final float eccentricity;
    private final float perihelion;
    private final float equinox;

    // Calculated
    private final float temperatureScale;
    private final float apparentScale;

    // Constructor \\

    public CalendarStarStruct(
            float distance,
            float luminosity,
            float eccentricity,
            float perihelion,
            float equinox) {

        // Internal
        this.distance = distance;
        this.luminosity = luminosity;
        this.eccentricity = eccentricity;
        this.perihelion = perihelion;
        this.equinox = equinox;

        // Calculated
        this.temperatureScale = (float) Math.pow(
                luminosity / ((double) distance * distance),
                WorldSetting.STAR_TEMPERATURE_EXPONENT);
        this.apparentScale = 1f / distance;
    }

    // Accessible \\

    public float getDistance() {
        return distance;
    }

    public float getLuminosity() {
        return luminosity;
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

    public float getTemperatureScale() {
        return temperatureScale;
    }

    public float getApparentScale() {
        return apparentScale;
    }
}
