package application.bootstrap.calendarpipeline.clockmanager;

import application.bootstrap.calendarpipeline.calendar.CalendarHandle;
import application.bootstrap.calendarpipeline.clock.ClockHandle;
import application.bootstrap.calendarpipeline.util.CelestialUtility;
import engine.root.BranchPackage;

class SolarTrackerBranch extends BranchPackage {

    /*
     * Places the sun every frame from the year's progress, as an ephemeris
     * does. The world runs its orbit by Kepler's laws: the year counted from
     * perihelion is the mean anomaly, solved for how far round the orbit the
     * world truly stands and how far from its star, so the sun crawls and
     * shrinks near aphelion and hurries and swells near perihelion. Its
     * ecliptic longitude, counted from the vernal equinox, is turned by the
     * world's axial tilt onto the equatorial sphere, which gives the sun's
     * declination: high in summer, low in winter, on the equator at either
     * equinox. Every grid's sun, its day length and its stars read it.
     */

    private static final double TWO_PI = Math.PI * 2.0;

    // Internal
    private CalendarHandle calendarHandle;
    private ClockHandle clockHandle;
    private double obliquity;

    // Assignment \\

    void assignData(CalendarHandle calendarHandle, ClockHandle clockHandle, float axialTilt) {

        // Internal
        this.calendarHandle = calendarHandle;
        this.clockHandle = clockHandle;
        this.obliquity = Math.toRadians(axialTilt);
    }

    // Solar Tracker \\

    void advanceOrbit() {

        double eccentricity = calendarHandle.getStarEccentricity();
        double perihelion = calendarHandle.getStarPerihelion();
        double meanAnomaly = CelestialUtility.wrapFraction(clockHandle.getVisualYearProgress() - perihelion) * TWO_PI;
        double eccentricAnomaly = CelestialUtility.resolveEccentricAnomaly(meanAnomaly, eccentricity);
        double longitude = CelestialUtility.resolveTrueAnomaly(eccentricAnomaly, eccentricity)
                + CelestialUtility.wrapFraction(perihelion - calendarHandle.getStarEquinox()) * TWO_PI;

        clockHandle.setSolarLongitude(longitude);
        clockHandle.setSolarDistance(CelestialUtility.resolveOrbitDistance(eccentricAnomaly, eccentricity));
        CelestialUtility.resolveEquatorialPlace(longitude, 0.0, obliquity, clockHandle.getSolarPlace());
    }

    // Accessible \\

    double getObliquity() {
        return obliquity;
    }
}
