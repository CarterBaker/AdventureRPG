package application.bootstrap.universepipeline.planet;

import application.bootstrap.universepipeline.UniverseSetting;
import engine.root.StructPackage;
import engine.util.mathematics.vectors.Vector3;

public class PlanetAtmosphereStruct extends StructPackage {

    /*
     * The air of a planet: the pressure it presses its ground with, in
     * pascals, how many metres up it thins to a third, and the particles it is
     * mixed from, each by its share of that pressure. A particle's partial
     * pressure, its share of the whole, is what a body breathing or poisoned
     * by it feels. The sky's thickness runs from none, a black sky by day as
     * on a planet without air, to the full color of a sky under even thin air.
     * The scattering is how strongly the whole column of air throws red, green
     * and blue light aside, held to what still reads as air from space.
     */

    // Internal
    private final float pressure;
    private final float temperature;
    private final float scaleHeight;
    private final short[] particleIDs;
    private final float[] shares;

    // Calculated
    private final float skyThickness;
    private final Vector3 scattering;

    // Constructor \\

    public PlanetAtmosphereStruct(
            float pressure,
            float temperature,
            float scaleHeight,
            short[] particleIDs,
            float[] shares,
            Vector3 mixedScattering) {

        // Internal
        this.pressure = pressure;
        this.temperature = temperature;
        this.scaleHeight = scaleHeight;
        this.particleIDs = particleIDs;
        this.shares = shares;

        // Calculated
        this.skyThickness = 1f - (float) Math.exp(-pressure / UniverseSetting.ATMOSPHERE_SKY_FULL_PASCALS);
        this.scattering = resolveScattering(mixedScattering);
    }

    private Vector3 resolveScattering(Vector3 mixedScattering) {

        float depth = pressure / UniverseSetting.REFERENCE_PRESSURE_PASCALS;
        float strongest = Math.max(mixedScattering.x, Math.max(mixedScattering.y, mixedScattering.z)) * depth;
        float held = strongest > UniverseSetting.ATMOSPHERE_MAX_SCATTERING
                ? UniverseSetting.ATMOSPHERE_MAX_SCATTERING / strongest
                : 1f;

        return new Vector3(
                mixedScattering.x * depth * held, mixedScattering.y * depth * held, mixedScattering.z * depth * held);
    }

    // Altitude \\

    public float resolvePressure(float altitude) {
        return pressure * resolveThinning(altitude);
    }

    public float resolvePartialPressure(short particleID, float altitude) {

        for (int i = 0; i < particleIDs.length; i++)
            if (particleIDs[i] == particleID)
                return pressure * shares[i] * resolveThinning(altitude);

        return 0f;
    }

    private float resolveThinning(float altitude) {
        return (float) Math.exp(-Math.max(altitude, 0f) / scaleHeight);
    }

    // Accessible \\

    public float getPressure() {
        return pressure;
    }

    public float getTemperature() {
        return temperature;
    }

    public float getScaleHeight() {
        return scaleHeight;
    }

    public float getSkyThickness() {
        return skyThickness;
    }

    public Vector3 getScattering() {
        return scattering;
    }
}
