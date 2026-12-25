package application.bootstrap.universepipeline.universe;

import application.bootstrap.universepipeline.UniverseSetting;
import engine.root.StructPackage;
import engine.util.mathematics.vectors.Vector3;

public class StarSystemStruct extends StructPackage {

    /*
     * One star system of the universe, named for its star. The star is as wide
     * as its radius, in radii of our sun, and glows at its surface temperature
     * in kelvin. Everything else follows from the two as it does for a real
     * star: how brightly it shines against our sun grows with its surface and
     * the fourth power of its temperature, and its light takes the color of a
     * body glowing that hot, white for a star like ours, red for a cooler one
     * and blue for a hotter. Received light falls off with the square of the
     * distance in astronomical units, and a planet's temperature follows its
     * fourth root, so the temperature scale, 1 at one unit from a star like
     * our sun, is the factor every absolute temperature is multiplied by;
     * daylight looks dimmer far out by much less, as the eye opens to it, and
     * the star's disc looks smaller the farther away it is and larger the
     * wider the star. The comets that circle it are seen from every one of its
     * planets.
     */

    // Identity
    private final String systemName;
    private final float radius;
    private final float temperature;
    private final CometStruct[] cometStructs;

    // Calculated
    private final float luminosity;
    private final Vector3 lightColor;

    // Constructor \\

    public StarSystemStruct(String systemName, float radius, float temperature, CometStruct[] cometStructs) {

        // Identity
        this.systemName = systemName;
        this.radius = radius;
        this.temperature = temperature;
        this.cometStructs = cometStructs;

        // Calculated
        this.luminosity = (float) (radius * radius * Math.pow(
                temperature / UniverseSetting.SUN_TEMPERATURE_KELVIN, UniverseSetting.STAR_LUMINOSITY_EXPONENT));
        this.lightColor = resolveLightColor();
    }

    private Vector3 resolveLightColor() {

        double red = resolveGlow(UniverseSetting.PLANCK_RED_KELVIN);
        double green = resolveGlow(UniverseSetting.PLANCK_GREEN_KELVIN);
        double blue = resolveGlow(UniverseSetting.PLANCK_BLUE_KELVIN);
        double strongest = Math.max(red, Math.max(green, blue));

        return new Vector3((float) (red / strongest), (float) (green / strongest), (float) (blue / strongest));
    }

    private double resolveGlow(double planckKelvin) {
        return Math.expm1(planckKelvin / UniverseSetting.SUN_TEMPERATURE_KELVIN)
                / Math.expm1(planckKelvin / temperature);
    }

    // Starlight \\

    public float resolveTemperatureScale(double distance) {
        return (float) Math.pow(resolveReceivedLight(distance), UniverseSetting.STAR_TEMPERATURE_EXPONENT);
    }

    public float resolveBrightness(double distance) {
        return (float) Math.min(
                UniverseSetting.STAR_MAX_BRIGHTNESS,
                Math.pow(resolveReceivedLight(distance), UniverseSetting.STAR_BRIGHTNESS_EXPONENT));
    }

    public float resolveApparentScale(double distance) {
        return (float) (radius / distance);
    }

    private double resolveReceivedLight(double distance) {
        return luminosity / (distance * distance);
    }

    // Accessible \\

    public String getSystemName() {
        return systemName;
    }

    public float getRadius() {
        return radius;
    }

    public CometStruct[] getComets() {
        return cometStructs;
    }

    public float getLuminosity() {
        return luminosity;
    }

    public Vector3 getLightColor() {
        return lightColor;
    }
}
