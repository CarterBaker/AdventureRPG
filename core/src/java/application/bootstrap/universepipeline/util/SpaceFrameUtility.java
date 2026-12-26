package application.bootstrap.universepipeline.util;

import application.bootstrap.universepipeline.UniverseSetting;
import application.bootstrap.universepipeline.planet.PlanetOrbitStruct;
import engine.root.EngineSetting;
import engine.root.EngineUtility;
import engine.util.mathematics.matrices.Matrix3Double;
import engine.util.mathematics.vectors.Vector3Double;

public final class SpaceFrameUtility extends EngineUtility {

    /*
     * The turns between the frames of a star system: a planet's equator
     * against the plane the planets circle in, its spinning ground against its
     * equator, the path it keeps round its star (which way it leans to its
     * nearest pass and how far, and its width beside the star), and any frame
     * against another, with the small rotations a ship's deck makes to stay
     * level over a planet or to follow its bow. A frame is a matrix whose
     * columns are its own axes seen from the system. What stands far off is
     * drawn larger than it is, by its swell, as the moon over a planet's
     * ground has always been, and shrinks to its true size as it is neared.
     */

    // Planet \\

    public static void resolveEquator(double longitude, double obliquity, Matrix3Double out) {

        double cosLongitude = Math.cos(longitude);
        double sinLongitude = Math.sin(longitude);
        double cosObliquity = Math.cos(obliquity);
        double sinObliquity = Math.sin(obliquity);

        out.set(
                cosLongitude, -sinLongitude * cosObliquity, -sinLongitude * sinObliquity,
                sinLongitude, cosLongitude * cosObliquity, cosLongitude * sinObliquity,
                0.0, -sinObliquity, cosObliquity);
    }

    public static void resolveGlobe(Matrix3Double equator, double spin, Matrix3Double out) {

        double cosSpin = Math.cos(spin);
        double sinSpin = Math.sin(spin);

        out.set(equator).multiply(
                -sinSpin, 0.0, cosSpin,
                cosSpin, 0.0, sinSpin,
                0.0, 1.0, 0.0);
    }

    public static void resolvePath(PlanetOrbitStruct planetOrbitStruct, double astronomicalUnit, Vector3Double out) {

        double eccentricity = planetOrbitStruct.getEccentricity();
        double heading = (planetOrbitStruct.getPerihelion() - planetOrbitStruct.getEquinox())
                * EngineSetting.FULL_TURN_RADIANS_DOUBLE + planetOrbitStruct.getLongitude();

        out.set(
                -Math.cos(heading) * eccentricity,
                -Math.sin(heading) * eccentricity,
                planetOrbitStruct.getDistance() * astronomicalUnit * (1.0 - eccentricity * eccentricity));
    }

    // Swell \\

    public static double resolveSwell(double distanceRadii) {
        return Math.pow(
                Math.clamp(
                        distanceRadii / UniverseSetting.SPACE_SWELL_FIRST_RADII,
                        1.0, UniverseSetting.SPACE_SWELL_REACH),
                UniverseSetting.SPACE_SWELL_EXPONENT);
    }

    // Turn \\

    public static Vector3Double turnOut(Matrix3Double frame, double x, double y, double z, Vector3Double out) {
        return out.set(
                frame.getM00() * x + frame.getM01() * y + frame.getM02() * z,
                frame.getM10() * x + frame.getM11() * y + frame.getM12() * z,
                frame.getM20() * x + frame.getM21() * y + frame.getM22() * z);
    }

    public static Vector3Double turnIn(Matrix3Double frame, double x, double y, double z, Vector3Double out) {
        return out.set(
                frame.getM00() * x + frame.getM10() * y + frame.getM20() * z,
                frame.getM01() * x + frame.getM11() * y + frame.getM21() * z,
                frame.getM02() * x + frame.getM12() * y + frame.getM22() * z);
    }

    // Rotate \\

    public static void rotate(Matrix3Double frame, Vector3Double axis, double angle) {

        rotateColumn(frame, 0, axis, angle);
        rotateColumn(frame, EngineSetting.AXIS_COUNT, axis, angle);
        rotateColumn(frame, EngineSetting.AXIS_COUNT * EngineSetting.AXIS_Z, axis, angle);
    }

    public static void rotate(Vector3Double vector, Vector3Double axis, double angle) {

        double cosAngle = Math.cos(angle);
        double sinAngle = Math.sin(angle);
        double along = (axis.x * vector.x + axis.y * vector.y + axis.z * vector.z) * (1.0 - cosAngle);

        vector.set(
                vector.x * cosAngle + (axis.y * vector.z - axis.z * vector.y) * sinAngle + axis.x * along,
                vector.y * cosAngle + (axis.z * vector.x - axis.x * vector.z) * sinAngle + axis.y * along,
                vector.z * cosAngle + (axis.x * vector.y - axis.y * vector.x) * sinAngle + axis.z * along);
    }

    private static void rotateColumn(Matrix3Double frame, int column, Vector3Double axis, double angle) {

        double[] val = frame.val;
        double cosAngle = Math.cos(angle);
        double sinAngle = Math.sin(angle);
        double x = val[column];
        double y = val[column + EngineSetting.AXIS_Y];
        double z = val[column + EngineSetting.AXIS_Z];
        double along = (axis.x * x + axis.y * y + axis.z * z) * (1.0 - cosAngle);

        val[column] = x * cosAngle + (axis.y * z - axis.z * y) * sinAngle + axis.x * along;
        val[column + EngineSetting.AXIS_Y] = y * cosAngle + (axis.z * x - axis.x * z) * sinAngle + axis.y * along;
        val[column + EngineSetting.AXIS_Z] = z * cosAngle + (axis.x * y - axis.y * x) * sinAngle + axis.z * along;
    }

    // Square \\

    public static void square(Matrix3Double frame, Vector3Double upScratch, Vector3Double aheadScratch) {

        upScratch.set(frame.getM01(), frame.getM11(), frame.getM21()).normalize();
        aheadScratch.set(frame.getM02(), frame.getM12(), frame.getM22());

        double along = upScratch.x * aheadScratch.x + upScratch.y * aheadScratch.y + upScratch.z * aheadScratch.z;

        aheadScratch.subtract(upScratch.x * along, upScratch.y * along, upScratch.z * along).normalize();
        frame.set(
                upScratch.y * aheadScratch.z - upScratch.z * aheadScratch.y, upScratch.x, aheadScratch.x,
                upScratch.z * aheadScratch.x - upScratch.x * aheadScratch.z, upScratch.y, aheadScratch.y,
                upScratch.x * aheadScratch.y - upScratch.y * aheadScratch.x, upScratch.z, aheadScratch.z);
    }
}
