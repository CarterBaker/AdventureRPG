package application.bootstrap.calendarpipeline.util;

import application.bootstrap.calendarpipeline.CalendarSetting;
import application.bootstrap.calendarpipeline.clock.ClockHandle;
import application.bootstrap.universepipeline.planet.PlanetOrbitStruct;
import application.bootstrap.universepipeline.universe.CometStruct;
import engine.root.EngineSetting;
import engine.root.EngineUtility;
import engine.util.mathematics.extras.PeriodUtility;
import engine.util.mathematics.matrices.Matrix3Double;
import engine.util.mathematics.vectors.Vector3;
import engine.util.mathematics.vectors.Vector3Double;

public class CelestialUtility extends EngineUtility {

    /*
     * The geometry of the sky, shared by everything that needs to know where
     * something in it stands, worked as an ephemeris works it. The world runs
     * its orbit by Kepler's laws, so the sun's place along the ecliptic and
     * its distance fall out of the year, and a comet's place falls out of its
     * own ellipse the same way; the moon stands on the ecliptic its phase
     * ahead of the sun, lifted off it by its orbital latitude. A body's
     * ecliptic place is turned by the world's axial tilt onto the equatorial
     * sphere, and the sphere turns once per sidereal day about the celestial
     * pole, which stands due north at an elevation equal to the observer's
     * latitude, so the sun climbs high in summer and low in winter, days
     * lengthen and shorten by the sunrise equation, and the stars, the sun and
     * the moon all turn together. All of it is worked in the sky's own frame,
     * up +Y, north +Z and east -X; a grid whose +Z is not true north turns it
     * by its north heading. The air lifts and flattens a body near the horizon
     * by refraction, more in cold air, and dims its light by the air it
     * crosses. A globe seen from space reads the same places in its own frame,
     * north +Y.
     */

    // Visual Day \\

    public static double resolveSolarElevation(double visualTimeOfDay) {
        return -Math.cos(visualTimeOfDay * EngineSetting.FULL_TURN_RADIANS_DOUBLE);
    }

    public static double resolveDayLength(double latitude, double declination) {

        double cosHourAngle = -Math.tan(latitude) * Math.tan(declination);

        return Math.acos(Math.max(-1.0, Math.min(1.0, cosHourAngle))) / Math.PI;
    }

    // Orbit \\

    public static double resolveMeanAnomaly(PlanetOrbitStruct planetOrbitStruct, double yearProgress) {
        return PeriodUtility.wrapFraction(yearProgress - planetOrbitStruct.getPerihelion())
                * EngineSetting.FULL_TURN_RADIANS_DOUBLE;
    }

    public static double resolveEccentricAnomaly(double meanAnomaly, double eccentricity) {

        double eccentricAnomaly = meanAnomaly
                + Math.signum(Math.sin(meanAnomaly)) * CalendarSetting.CELESTIAL_KEPLER_LEAD * eccentricity;

        for (int i = 0; i < CalendarSetting.CELESTIAL_KEPLER_ITERATIONS; i++)
            eccentricAnomaly -= (eccentricAnomaly - eccentricity * Math.sin(eccentricAnomaly) - meanAnomaly)
                    / (1.0 - eccentricity * Math.cos(eccentricAnomaly));

        return eccentricAnomaly;
    }

    public static double resolveTrueAnomaly(double eccentricAnomaly, double eccentricity) {
        return EngineSetting.HALVES_PER_WHOLE_DOUBLE * Math.atan2(
                Math.sqrt(1.0 + eccentricity) * Math.sin(eccentricAnomaly * EngineSetting.HALF_DOUBLE),
                Math.sqrt(1.0 - eccentricity) * Math.cos(eccentricAnomaly * EngineSetting.HALF_DOUBLE));
    }

    public static double resolveSolarLongitude(PlanetOrbitStruct planetOrbitStruct, double eccentricAnomaly) {
        return resolveTrueAnomaly(eccentricAnomaly, planetOrbitStruct.getEccentricity())
                + PeriodUtility.wrapFraction(planetOrbitStruct.getPerihelion() - planetOrbitStruct.getEquinox())
                * EngineSetting.FULL_TURN_RADIANS_DOUBLE;
    }

    public static double resolveOrbitDistance(double eccentricAnomaly, double eccentricity) {
        return 1.0 - eccentricity * Math.cos(eccentricAnomaly);
    }

    public static void resolveCometPlace(CometStruct cometStruct, double years, Vector3Double out) {

        double visits = (years - cometStruct.getFirstReturnYears()) / cometStruct.getPeriodYears();
        double meanAnomaly = (visits - Math.rint(visits)) * EngineSetting.FULL_TURN_RADIANS_DOUBLE;
        double eccentricAnomaly = resolveEccentricAnomaly(meanAnomaly, cometStruct.getEccentricity());
        double along = Math.cos(eccentricAnomaly) - cometStruct.getEccentricity();
        double aside = Math.sin(eccentricAnomaly);
        Vector3Double longAxis = cometStruct.getLongAxis();
        Vector3Double shortAxis = cometStruct.getShortAxis();

        out.set(
                longAxis.x * along + shortAxis.x * aside,
                longAxis.y * along + shortAxis.y * aside,
                longAxis.z * along + shortAxis.z * aside);
    }

    // Ecliptic \\

    public static void resolveEquatorialPlace(
            double longitude,
            double latitude,
            double obliquity,
            Vector3Double out) {

        double cosLatitude = Math.cos(latitude);

        out.set(cosLatitude * Math.cos(longitude), cosLatitude * Math.sin(longitude), Math.sin(latitude));
        turnToEquator(out, obliquity);
    }

    public static void turnToEquator(Vector3Double place, double obliquity) {

        double cosObliquity = Math.cos(obliquity);
        double sinObliquity = Math.sin(obliquity);

        place.set(
                place.x,
                place.y * cosObliquity - place.z * sinObliquity,
                place.y * sinObliquity + place.z * cosObliquity);
    }

    public static double resolveDeclination(Vector3Double place) {
        return Math.asin(Math.max(-1.0, Math.min(1.0, place.z)));
    }

    // Horizon \\

    public static double resolveSiderealTime(double localTimeOfDay, Vector3Double solarPlace) {
        return PeriodUtility.wrapFraction(localTimeOfDay - EngineSetting.HALF_DOUBLE
                + Math.atan2(solarPlace.y, solarPlace.x) / EngineSetting.FULL_TURN_RADIANS_DOUBLE);
    }

    public static double resolveReferenceSiderealTime(ClockHandle clockHandle, float planetaryOffset) {
        return resolveSiderealTime(
                PeriodUtility.wrapFraction(clockHandle.getRawTimeOfDay() - planetaryOffset),
                clockHandle.getSolarPlace());
    }

    public static void resolveHorizonDirection(
            Vector3Double place,
            double siderealTime,
            double latitude,
            Vector3 out) {

        double turn = siderealTime * EngineSetting.FULL_TURN_RADIANS_DOUBLE;
        double cosTurn = Math.cos(turn);
        double sinTurn = Math.sin(turn);
        double meridian = place.x * cosTurn + place.y * sinTurn;
        double east = place.y * cosTurn - place.x * sinTurn;
        double cosLatitude = Math.cos(latitude);
        double sinLatitude = Math.sin(latitude);

        out.set(
                (float) -east,
                (float) (sinLatitude * place.z + cosLatitude * meridian),
                (float) (cosLatitude * place.z - sinLatitude * meridian));
    }

    // Globe \\

    public static void resolveGlobeDirection(Vector3Double place, double siderealTime, Vector3 out) {

        double turn = siderealTime * EngineSetting.FULL_TURN_RADIANS_DOUBLE;
        double cosTurn = Math.cos(turn);
        double sinTurn = Math.sin(turn);

        out.set(
                (float) (place.y * cosTurn - place.x * sinTurn),
                (float) place.z,
                (float) (place.x * cosTurn + place.y * sinTurn));
    }

    // Air \\

    public static float resolveAirTransmittance(Vector3 direction, float skyThickness) {

        if (direction.y <= 0f)
            return 0f;

        double sinElevation = Math.min(1.0, direction.y);
        double elevationDegrees = Math.toDegrees(Math.asin(sinElevation));
        double lift = Math.pow(
                elevationDegrees + CalendarSetting.CELESTIAL_AIR_MASS_OFFSET_DEGREES,
                CalendarSetting.CELESTIAL_AIR_MASS_EXPONENT);
        double airMass = 1.0 / (sinElevation + CalendarSetting.CELESTIAL_AIR_MASS_SCALE * lift);

        return (float) Math.pow(
                CalendarSetting.CELESTIAL_AIR_CLEAR_TRANSMITTANCE,
                skyThickness * (Math.pow(airMass, CalendarSetting.CELESTIAL_AIR_TRANSMITTANCE_EXPONENT) - 1.0));
    }

    // Refraction \\

    public static double resolveRefraction(double trueAltitude, double temperature) {

        double degrees = Math.toDegrees(trueAltitude);
        double held = Math.max(degrees, CalendarSetting.CELESTIAL_REFRACTION_MIN_ALTITUDE_DEGREES);
        double arcMinutes = CalendarSetting.CELESTIAL_REFRACTION_SCALE
                / Math.tan(Math.toRadians(held + CalendarSetting.CELESTIAL_REFRACTION_LIFT
                / (held + CalendarSetting.CELESTIAL_REFRACTION_OFFSET)));
        double density = CalendarSetting.CELESTIAL_REFRACTION_REFERENCE_KELVIN
                / (CalendarSetting.CELESTIAL_CELSIUS_TO_KELVIN + temperature);
        double fade = Math.max(0.0, 1.0 - (held - degrees) / CalendarSetting.CELESTIAL_REFRACTION_FADE_DEGREES);

        return Math.toRadians(arcMinutes / CalendarSetting.CELESTIAL_ARC_MINUTES_PER_DEGREE) * density * fade;
    }

    public static float resolveRefractionSquash(double trueAltitude, double temperature) {

        double step = Math.toRadians(CalendarSetting.CELESTIAL_REFRACTION_SQUASH_STEP_DEGREES);
        double fall = (resolveRefraction(trueAltitude, temperature)
                - resolveRefraction(trueAltitude + step, temperature)) / step;

        return (float) Math.max(CalendarSetting.CELESTIAL_REFRACTION_SQUASH_MIN, 1.0 - fall);
    }

    public static void applyRefraction(Vector3 direction, double temperature) {

        double trueAltitude = Math.asin(Math.max(-1.0, Math.min(1.0, direction.y)));
        double seenAltitude = Math.min(EngineSetting.QUARTER_TURN_RADIANS_DOUBLE, trueAltitude
                + resolveRefraction(trueAltitude, temperature));
        double flat = Math.sqrt(direction.x * direction.x + direction.z * direction.z);

        if (flat <= 0.0)
            return;

        double spread = Math.cos(seenAltitude) / flat;

        direction.set(
                (float) (direction.x * spread),
                (float) Math.sin(seenAltitude),
                (float) (direction.z * spread));
    }

    // North Heading \\

    public static void applyNorthHeading(double northHeading, Vector3 direction) {

        if (northHeading == 0.0)
            return;

        float cosHeading = (float) Math.cos(northHeading);
        float sinHeading = (float) Math.sin(northHeading);
        float x = direction.x;
        float z = direction.z;

        direction.x = x * cosHeading + z * sinHeading;
        direction.z = z * cosHeading - x * sinHeading;
    }

    // Star Sphere \\

    public static double resolveObserverLatitude(double latitudeFactor) {
        return latitudeFactor * Math.toRadians(CalendarSetting.CELESTIAL_POLE_MAX_ELEVATION_DEGREES);
    }

    public static void resolveHorizonFrame(
            double siderealTime,
            double latitude,
            double northHeading,
            Matrix3Double out) {

        double turn = siderealTime * EngineSetting.FULL_TURN_RADIANS_DOUBLE;
        double cosTurn = Math.cos(turn);
        double sinTurn = Math.sin(turn);
        double cosLatitude = Math.cos(latitude);
        double sinLatitude = Math.sin(latitude);
        double cosHeading = Math.cos(northHeading);
        double sinHeading = Math.sin(northHeading);
        double northX = -cosTurn * sinLatitude;
        double northY = -sinTurn * sinLatitude;

        out.set(
                sinTurn * cosHeading + northX * sinHeading, cosTurn * cosLatitude,
                northX * cosHeading - sinTurn * sinHeading,
                northY * sinHeading - cosTurn * cosHeading, sinTurn * cosLatitude,
                northY * cosHeading + cosTurn * sinHeading,
                cosLatitude * sinHeading, sinLatitude, cosLatitude * cosHeading);
    }
}
