package application.bootstrap.oceanpipeline.util;

import application.bootstrap.oceanpipeline.OceanSetting;
import engine.root.EngineSetting;
import engine.root.EngineUtility;
import engine.util.mathematics.curves.CurveUtility;

public final class OceanWaveUtility extends EngineUtility {

    /*
     * CPU mirror of liquid/includes/OceanSurface.glsl, kept formula for
     * formula so a gameplay query and a tessellated vertex at the same position
     * agree on the sea. Sea state is weather turbulence, scaled by a drifting
     * periodic noise and by how exposed the water is; it splits into short chop
     * and long swell amplitudes. Every wave is a crest-sharpened sine with a
     * zero mean, so the tide stays the mean surface. The noise is the shader's
     * integer PCG gradient noise, reproduced with the same 32-bit arithmetic.
     */

    // Sea State \\

    public static float resolveSeaState(float turbulence, float noiseMultiplier, float exposure) {
        return (OceanSetting.OCEAN_SEA_STATE_CALM + turbulence) * noiseMultiplier * exposure;
    }

    public static float resolveChopAmplitudeBlocks(float seaState) {
        return Math.min(
                seaState * OceanSetting.OCEAN_WAVE_CHOP_AMPLITUDE_PER_SEA_STATE,
                OceanSetting.OCEAN_WAVE_CHOP_MAX_AMPLITUDE_BLOCKS);
    }

    public static float resolveSwellAmplitudeBlocks(float seaState) {
        return Math.clamp(
                (seaState - OceanSetting.OCEAN_WAVE_SWELL_SEA_STATE_START)
                        * OceanSetting.OCEAN_WAVE_SWELL_AMPLITUDE_PER_SEA_STATE,
                0f,
                OceanSetting.OCEAN_WAVE_SWELL_MAX_AMPLITUDE_BLOCKS);
    }

    public static float resolveExposure(float openWaterFraction) {
        return CurveUtility.smoothstep(
                OceanSetting.OCEAN_EXPOSURE_START_FRACTION,
                OceanSetting.OCEAN_EXPOSURE_FULL_FRACTION,
                openWaterFraction);
    }

    public static float resolveWhitecap(float seaState, float crest) {
        return CurveUtility.smoothstep(
                OceanSetting.OCEAN_WHITECAP_SEA_STATE_START,
                OceanSetting.OCEAN_WHITECAP_SEA_STATE_FULL,
                seaState)
                * CurveUtility.smoothstep(OceanSetting.OCEAN_WHITECAP_CREST_START, 1f, crest);
    }

    // Wave Shape \\

    public static float computeShapeMean(float sharpness) {

        double halfSharpness = sharpness * EngineSetting.HALF;
        double term = 1.0;
        double besselSum = 1.0;

        for (int m = 1; m < OceanSetting.OCEAN_WAVE_SHAPE_MEAN_TERMS; m++) {
            term *= (halfSharpness * halfSharpness) / ((double) m * m);
            besselSum += term;
        }

        return (float) (Math.exp(-sharpness) * besselSum);
    }

    public static float shape(float theta, float sharpness, float shapeMean) {
        return ((float) Math.exp(sharpness * ((float) Math.sin(theta) - 1f)) - shapeMean) / (1f - shapeMean);
    }

    public static float shapeSlope(float theta, float sharpness, float shapeMean) {
        return sharpness * (float) Math.cos(theta)
                * (float) Math.exp(sharpness * ((float) Math.sin(theta) - 1f)) / (1f - shapeMean);
    }

    // Sea Noise \\

    public static float sampleSeaNoiseMultiplier(float latticeX, float latticeZ, int periodX, int periodZ) {

        float coarse = periodicGradientNoise2D(latticeX, latticeZ, periodX, periodZ,
                OceanSetting.OCEAN_SEA_NOISE_SEED);
        float detail = periodicGradientNoise2D(
                latticeX * OceanSetting.OCEAN_SEA_NOISE_DETAIL_SCALE,
                latticeZ * OceanSetting.OCEAN_SEA_NOISE_DETAIL_SCALE,
                periodX * OceanSetting.OCEAN_SEA_NOISE_DETAIL_SCALE,
                periodZ * OceanSetting.OCEAN_SEA_NOISE_DETAIL_SCALE,
                OceanSetting.OCEAN_SEA_NOISE_SEED + OceanSetting.OCEAN_NOISE_OCTAVE_SEED_STEP);

        float noise = (coarse + detail * OceanSetting.OCEAN_SEA_NOISE_DETAIL_WEIGHT)
                / (1f + OceanSetting.OCEAN_SEA_NOISE_DETAIL_WEIGHT);
        float noise01 = Math.clamp(noise * OceanSetting.OCEAN_SEA_NOISE_CONTRAST + EngineSetting.HALF, 0f, 1f);

        return OceanSetting.OCEAN_SEA_NOISE_MIN
                + (OceanSetting.OCEAN_SEA_NOISE_MAX - OceanSetting.OCEAN_SEA_NOISE_MIN) * noise01;
    }

    public static float periodicGradientNoise2D(float x, float z, int periodX, int periodZ, int seed) {

        float cellX = (float) Math.floor(x);
        float cellZ = (float) Math.floor(z);
        float fx = x - cellX;
        float fz = z - cellZ;
        float ux = CurveUtility.smootherstep(fx);
        float uz = CurveUtility.smootherstep(fz);

        int x0 = Math.floorMod((int) cellX, periodX);
        int x1 = Math.floorMod((int) cellX + 1, periodX);
        int z0 = Math.floorMod((int) cellZ, periodZ);
        int z1 = Math.floorMod((int) cellZ + 1, periodZ);

        float n00 = gradientDot(x0, z0, seed, fx, fz);
        float n10 = gradientDot(x1, z0, seed, fx - 1f, fz);
        float n01 = gradientDot(x0, z1, seed, fx, fz - 1f);
        float n11 = gradientDot(x1, z1, seed, fx - 1f, fz - 1f);

        float nx0 = n00 + (n10 - n00) * ux;
        float nx1 = n01 + (n11 - n01) * ux;

        return nx0 + (nx1 - nx0) * uz;
    }

    private static float gradientDot(int latticeX, int latticeZ, int seed, float dx, float dz) {

        int multiplier = OceanSetting.OCEAN_NOISE_PCG_MULTIPLIER;
        int shift = OceanSetting.OCEAN_NOISE_PCG_SHIFT;

        int hx = latticeX + seed;
        int hz = latticeZ + seed * OceanSetting.OCEAN_NOISE_PCG_SEED_MULTIPLIER;

        hx = hx * multiplier + OceanSetting.OCEAN_NOISE_PCG_INCREMENT;
        hz = hz * multiplier + OceanSetting.OCEAN_NOISE_PCG_INCREMENT;
        hx += hz * multiplier;
        hz += hx * multiplier;
        hx ^= hx >>> shift;
        hz ^= hz >>> shift;
        hx += hz * multiplier;
        hz += hx * multiplier;
        hx ^= hx >>> shift;
        hz ^= hz >>> shift;

        float scale = (float) OceanSetting.OCEAN_NOISE_GRADIENT_SCALE;
        float gradientX = (float) (hx & OceanSetting.OCEAN_NOISE_UINT_MASK) * scale - 1f;
        float gradientZ = (float) (hz & OceanSetting.OCEAN_NOISE_UINT_MASK) * scale - 1f;

        return gradientX * dx + gradientZ * dz;
    }
}
