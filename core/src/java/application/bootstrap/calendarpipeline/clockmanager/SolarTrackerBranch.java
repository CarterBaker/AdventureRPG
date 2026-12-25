package application.bootstrap.calendarpipeline.clockmanager;

import application.bootstrap.calendarpipeline.clock.ClockHandle;
import application.bootstrap.calendarpipeline.util.CelestialUtility;
import application.bootstrap.universepipeline.planet.PlanetOrbitStruct;
import engine.root.BranchPackage;
import engine.root.EngineSetting;
import engine.util.mathematics.extras.PeriodUtility;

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
     * equinox. Every grid's sun, its day length and its stars read it, and so
     * does any other planet looked at from afar.
     */

    // Solar Tracker \\

    void advanceOrbit(PlanetOrbitStruct planetOrbitStruct, double obliquity, ClockHandle clockHandle) {

        double eccentricity = planetOrbitStruct.getEccentricity();
        double perihelion = planetOrbitStruct.getPerihelion();
        double meanAnomaly = PeriodUtility.wrapFraction(clockHandle.getVisualYearProgress() - perihelion)
                * EngineSetting.FULL_TURN_RADIANS_DOUBLE;
        double eccentricAnomaly = CelestialUtility.resolveEccentricAnomaly(meanAnomaly, eccentricity);
        double longitude = CelestialUtility.resolveTrueAnomaly(eccentricAnomaly, eccentricity)
                + PeriodUtility.wrapFraction(perihelion - planetOrbitStruct.getEquinox())
                * EngineSetting.FULL_TURN_RADIANS_DOUBLE;

        clockHandle.setSolarLongitude(longitude);
        clockHandle.setSolarDistance(CelestialUtility.resolveOrbitDistance(eccentricAnomaly, eccentricity));
        CelestialUtility.resolveEquatorialPlace(longitude, 0.0, obliquity, clockHandle.getSolarPlace());
    }
}
