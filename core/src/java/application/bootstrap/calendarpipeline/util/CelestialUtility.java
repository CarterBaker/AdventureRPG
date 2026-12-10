package application.bootstrap.calendarpipeline.util;

import engine.root.EngineSetting;
import engine.root.EngineUtility;
import engine.util.mathematics.matrices.Matrix4;
import engine.util.mathematics.vectors.Vector3;
import engine.util.mathematics.vectors.Vector3Double;

public class CelestialUtility extends EngineUtility {

    /*
     * The geometry of the sky, shared by everything that needs to know where
     * something in it stands, worked as an ephemeris works it. The world runs
     * its orbit by Kepler's laws, so the sun's place along the ecliptic and
     * its distance fall out of the year; the moon stands on the ecliptic its
     * phase ahead of the sun, lifted off it by its orbital latitude. A body's
     * ecliptic place is turned by the world's axial tilt onto the equatorial
     * sphere, and the sphere turns once per sidereal day about the celestial
     * pole, which stands due north at an elevation equal to the observer's
     * latitude, so the sun climbs high in summer and low in winter, days
     * lengthen and shorten by the sunrise equation, and the stars, the sun
     * and the moon all turn together. All of it is worked in the sky's own
     * frame, up +Y, north +Z and east -X; a grid whose +Z is not true north
     * turns it by its north heading. The air lifts and flattens a body near
     * the horizon by refraction, more in cold air, and dims its light by the air
     * it crosses. A globe seen from space
     * reads the same places in its own frame, north +Y.
     */

    private static final double TWO_PI = Math.PI * 2.0;
    private static final double HALF_TURN = 0.5;

    // Visual Day \\

    // The vertical component of the sun's direction on the visual day, -1 at visual midnight and 1 at visual noon
    public static double resolveSolarElevation(double visualTimeOfDay) {
        return -Math.cos(visualTimeOfDay * TWO_PI);
    }

    // The share of a day the sun stands above the horizon at latitude radians with the sun at declination radians:
    // the sunrise equation, a whole day under the midnight sun and none in the polar night
    public static double resolveDayLength(double latitude, double declination) {

        double cosHourAngle = -Math.tan(latitude) * Math.tan(declination);

        return Math.acos(Math.max(-1.0, Math.min(1.0, cosHourAngle))) / Math.PI;
    }

    // Orbit \\

    // The eccentric anomaly of a body at mean anomaly radians on an orbit of this eccentricity, solving Kepler's
    // equation by Newton's method
    public static double resolveEccentricAnomaly(double meanAnomaly, double eccentricity) {

        double eccentricAnomaly = meanAnomaly;

        for (int i = 0; i < EngineSetting.CELESTIAL_KEPLER_ITERATIONS; i++)
            eccentricAnomaly -= (eccentricAnomaly - eccentricity * Math.sin(eccentricAnomaly) - meanAnomaly)
                    / (1.0 - eccentricity * Math.cos(eccentricAnomaly));

        return eccentricAnomaly;
    }

    // Radians a body stands past its closest approach at an eccentric anomaly
    public static double resolveTrueAnomaly(double eccentricAnomaly, double eccentricity) {
        return 2.0 * Math.atan2(
                Math.sqrt(1.0 + eccentricity) * Math.sin(eccentricAnomaly * 0.5),
                Math.sqrt(1.0 - eccentricity) * Math.cos(eccentricAnomaly * 0.5));
    }

    // A body's distance at an eccentric anomaly as a share of its orbit's semi-major axis
    public static double resolveOrbitDistance(double eccentricAnomaly, double eccentricity) {
        return 1.0 - eccentricity * Math.cos(eccentricAnomaly);
    }

    // Ecliptic \\

    // A body's place on the equatorial sphere, x toward the vernal equinox and z the north celestial pole, from its
    // ecliptic longitude and latitude in radians on a world whose axis tilts obliquity radians from its orbit
    public static void resolveEquatorialPlace(
            double longitude,
            double latitude,
            double obliquity,
            Vector3Double out) {

        double cosLatitude = Math.cos(latitude);
        double eclipticX = cosLatitude * Math.cos(longitude);
        double eclipticY = cosLatitude * Math.sin(longitude);
        double eclipticZ = Math.sin(latitude);
        double cosObliquity = Math.cos(obliquity);
        double sinObliquity = Math.sin(obliquity);

        out.set(
                eclipticX,
                eclipticY * cosObliquity - eclipticZ * sinObliquity,
                eclipticY * sinObliquity + eclipticZ * cosObliquity);
    }

    // A body's declination in radians from its equatorial place
    public static double resolveDeclination(Vector3Double place) {
        return Math.asin(Math.max(-1.0, Math.min(1.0, place.z)));
    }

    // Horizon \\

    // Local sidereal time as a fraction of a turn: the sun's hour angle at a local solar time, zero at noon, plus its
    // right ascension, so the sun, the moon and the stars turn together
    public static double resolveSiderealTime(double localTimeOfDay, Vector3Double solarPlace) {
        return wrapFraction(localTimeOfDay - HALF_TURN + Math.atan2(solarPlace.y, solarPlace.x) / TWO_PI);
    }

    // Direction toward a body at its equatorial place for an observer at latitude radians while the local sidereal
    // time stands at siderealTime turns, in the sky's own frame
    public static void resolveHorizonDirection(
            Vector3Double place,
            double siderealTime,
            double latitude,
            Vector3 out) {

        double turn = siderealTime * TWO_PI;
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

    // Where a body at its equatorial place stands from a globe world's centre in the globe's own frame, its north pole
    // +Y and its longitudes counted east of +Z, while the local sidereal time on its reference meridian stands at
    // siderealTime turns; the same turn carries the star sphere, x toward the vernal equinox
    public static void resolveGlobeDirection(Vector3Double place, double siderealTime, Vector3 out) {

        double turn = siderealTime * TWO_PI;
        double cosTurn = Math.cos(turn);
        double sinTurn = Math.sin(turn);

        out.set(
                (float) (place.y * cosTurn - place.x * sinTurn),
                (float) place.z,
                (float) (place.x * cosTurn + place.y * sinTurn));
    }

    // Air \\

    // The share of a body's light the air lets through to the ground along a unit direction in the sky's frame: 1
    // straight overhead, falling as the light crosses more air toward the horizon (Kasten and Young's relative air
    // mass through Meinel's clear-sky transmittance), and nothing once the body has set
    public static float resolveAirTransmittance(Vector3 direction) {

        if (direction.y <= 0f)
            return 0f;

        double sinElevation = Math.min(1.0, direction.y);
        double elevationDegrees = Math.toDegrees(Math.asin(sinElevation));
        double lift = Math.pow(
                elevationDegrees + EngineSetting.CELESTIAL_AIR_MASS_OFFSET_DEGREES,
                EngineSetting.CELESTIAL_AIR_MASS_EXPONENT);
        double airMass = 1.0 / (sinElevation + EngineSetting.CELESTIAL_AIR_MASS_SCALE * lift);

        return (float) Math.pow(
                EngineSetting.CELESTIAL_AIR_CLEAR_TRANSMITTANCE,
                Math.pow(airMass, EngineSetting.CELESTIAL_AIR_TRANSMITTANCE_EXPONENT) - 1.0);
    }

    // Refraction \\

    // How far the air lifts a body seen at a true altitude in radians, in radians: Saemundsson's formula, scaled by
    // the air's temperature in degrees Celsius as Bennett's correction scales it (colder, denser air bends light
    // more), held below the lowest altitude it is good for and fading to nothing a little below that
    public static double resolveRefraction(double trueAltitude, double temperature) {

        double degrees = Math.toDegrees(trueAltitude);
        double held = Math.max(degrees, EngineSetting.CELESTIAL_REFRACTION_MIN_ALTITUDE_DEGREES);
        double arcMinutes = EngineSetting.CELESTIAL_REFRACTION_SCALE
                / Math.tan(Math.toRadians(held + EngineSetting.CELESTIAL_REFRACTION_LIFT
                / (held + EngineSetting.CELESTIAL_REFRACTION_OFFSET)));
        double density = EngineSetting.CELESTIAL_REFRACTION_REFERENCE_KELVIN
                / (EngineSetting.CELESTIAL_CELSIUS_TO_KELVIN + temperature);
        double fade = Math.max(0.0, 1.0 - (held - degrees) / EngineSetting.CELESTIAL_REFRACTION_FADE_DEGREES);

        return Math.toRadians(arcMinutes / 60.0) * density * fade;
    }

    // How much the air flattens a body's disc at a true altitude: its top lifted less than its bottom, so its height
    // shrinks by how fast the lift falls with altitude, 1 overhead and near 0.85 on the horizon
    public static float resolveRefractionSquash(double trueAltitude, double temperature) {

        double step = Math.toRadians(EngineSetting.CELESTIAL_REFRACTION_SQUASH_STEP_DEGREES);
        double fall = (resolveRefraction(trueAltitude, temperature)
                - resolveRefraction(trueAltitude + step, temperature)) / step;

        return (float) Math.max(EngineSetting.CELESTIAL_REFRACTION_SQUASH_MIN, 1.0 - fall);
    }

    // Lifts a direction in the sky's frame, up +Y, to where the air shows it, keeping its bearing
    public static void applyRefraction(Vector3 direction, double temperature) {

        double trueAltitude = Math.asin(Math.max(-1.0, Math.min(1.0, direction.y)));
        double seenAltitude = Math.min(Math.PI * 0.5, trueAltitude + resolveRefraction(trueAltitude, temperature));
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

    // Turns a direction from the sky's own frame into a grid's, whose true north lies northHeading radians from its
    // +Z toward its +X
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

    // The observer's latitude in radians from a grid's latitude factor in [-1, 1]
    public static double resolveObserverLatitude(double latitudeFactor) {
        return latitudeFactor * Math.toRadians(EngineSetting.CELESTIAL_POLE_MAX_ELEVATION_DEGREES);
    }

    // Rotation from a grid's space into the star sphere's own fixed frame, whose +Z is the north celestial pole —
    // the grid first turned back by its north heading into the sky's own frame
    public static void resolveStarRotation(double siderealTime, double latitude, double northHeading, Matrix4 out) {

        double turn = siderealTime * TWO_PI;
        float cosTurn = (float) Math.cos(turn);
        float sinTurn = (float) Math.sin(turn);
        float cosLatitude = (float) Math.cos(latitude);
        float sinLatitude = (float) Math.sin(latitude);
        float cosHeading = (float) Math.cos(northHeading);
        float sinHeading = (float) Math.sin(northHeading);

        float m00 = cosTurn;
        float m10 = sinTurn;
        float m20 = 0f;
        float m02 = sinTurn * sinLatitude;
        float m12 = -cosTurn * sinLatitude;
        float m22 = cosLatitude;

        out.set(
                m00 * cosHeading + m02 * sinHeading, -sinTurn * cosLatitude, m02 * cosHeading - m00 * sinHeading, 0f,
                m10 * cosHeading + m12 * sinHeading, cosTurn * cosLatitude, m12 * cosHeading - m10 * sinHeading, 0f,
                m20 * cosHeading + m22 * sinHeading, sinLatitude, m22 * cosHeading - m20 * sinHeading, 0f,
                0f, 0f, 0f, 1f);
    }

    // Utility \\

    public static double wrapFraction(double value) {

        double wrapped = value % 1.0;

        if (wrapped < 0)
            wrapped += 1.0;

        return wrapped;
    }
}
