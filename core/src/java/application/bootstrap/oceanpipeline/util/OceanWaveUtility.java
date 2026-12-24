package application.bootstrap.oceanpipeline.util;

import application.bootstrap.oceanpipeline.OceanSetting;
import engine.root.EngineSetting;
import engine.root.EngineUtility;
import engine.util.mathematics.curves.CurveUtility;

public final class OceanWaveUtility extends EngineUtility {

    /*
     * CPU mirror of liquid/includes/OceanSurface.glsl, kept formula for formula so
     * a gameplay query and a tessellated vertex at the same position agree on the
     * sea. Sea state is weather turbulence, scaled by a drifting periodic noise
     * and by how exposed the water is; it splits into short chop and long swell
     * amplitudes. Every wave is a crest-sharpened sine with a zero mean, so the
     * tide stays the mean surface. The sea noise is baked once into a tiling map
     * of OCEAN_SEA_NOISE_TILE_CELLS lattice cells, two octaves of integer PCG
     * gradient noise with their weight and contrast applied, which the shader
     * reads from a texture of the same values; both sides fetch its four nearest
     * texels and blend them with the same arithmetic, so the CPU and GPU agree
     * without either computing noise. The GPU-only detail the water shaders draw
     * is baked here too: a tile of the same gradient noise holding each texel's
     * value and its slope along both axes, which ripples, foam and running water
     * read filtered, and a table of each caustic cell's two phase angles as sines
     * and cosines, so a caustic cell turns its point with one fetch instead of a
     * hash and two sines.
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

    // Sea Noise Bake \\

    public static float[] bakeSeaNoise() {

        int mapSize = OceanSetting.OCEAN_SEA_NOISE_MAP_SIZE;
        int tileCells = OceanSetting.OCEAN_SEA_NOISE_TILE_CELLS;
        int detailScale = OceanSetting.OCEAN_SEA_NOISE_DETAIL_SCALE;
        int detailSeed = OceanSetting.OCEAN_SEA_NOISE_SEED + OceanSetting.OCEAN_NOISE_OCTAVE_SEED_STEP;
        float texelsPerCell = OceanSetting.OCEAN_SEA_NOISE_TEXELS_PER_CELL;
        float detailWeight = OceanSetting.OCEAN_SEA_NOISE_DETAIL_WEIGHT;
        float[] seaNoiseMap = new float[mapSize * mapSize];

        for (int z = 0; z < mapSize; z++) {

            float latticeZ = z / texelsPerCell;

            for (int x = 0; x < mapSize; x++) {

                float latticeX = x / texelsPerCell;
                float coarse = periodicGradientNoise2D(latticeX, latticeZ, tileCells, tileCells,
                        OceanSetting.OCEAN_SEA_NOISE_SEED);
                float detail = periodicGradientNoise2D(latticeX * detailScale, latticeZ * detailScale,
                        tileCells * detailScale, tileCells * detailScale, detailSeed);
                float noise = (coarse + detail * detailWeight) / (1f + detailWeight);

                seaNoiseMap[z * mapSize + x] = Math.clamp(
                        noise * OceanSetting.OCEAN_SEA_NOISE_CONTRAST + EngineSetting.HALF, 0f, 1f);
            }
        }

        return seaNoiseMap;
    }

    // Detail Noise Bake \\

    public static float[] bakeDetailNoise() {

        int mapSize = OceanSetting.OCEAN_DETAIL_NOISE_MAP_SIZE;
        int tileCells = OceanSetting.OCEAN_DETAIL_NOISE_TILE_CELLS;
        int channels = OceanSetting.OCEAN_DETAIL_NOISE_CHANNELS;
        float texelsPerCell = OceanSetting.OCEAN_DETAIL_NOISE_TEXELS_PER_CELL;
        float[] detailNoiseMap = new float[mapSize * mapSize * channels];

        for (int z = 0; z < mapSize; z++) {

            float latticeZ = (z + EngineSetting.TEXEL_CENTER_OFFSET) / texelsPerCell;

            for (int x = 0; x < mapSize; x++)
                writeDetailTexel(detailNoiseMap, (z * mapSize + x) * channels,
                        (x + EngineSetting.TEXEL_CENTER_OFFSET) / texelsPerCell, latticeZ, tileCells);
        }

        return detailNoiseMap;
    }

    private static void writeDetailTexel(float[] detailNoiseMap, int index, float x, float z, int period) {

        int seed = OceanSetting.OCEAN_DETAIL_NOISE_SEED;
        float cellX = (float) Math.floor(x);
        float cellZ = (float) Math.floor(z);
        float fx = x - cellX;
        float fz = z - cellZ;
        float ux = CurveUtility.smootherstep(fx);
        float uz = CurveUtility.smootherstep(fz);
        float slopeUX = CurveUtility.smootherstepSlope(fx);
        float slopeUZ = CurveUtility.smootherstepSlope(fz);

        int x0 = Math.floorMod((int) cellX, period);
        int x1 = Math.floorMod((int) cellX + 1, period);
        int z0 = Math.floorMod((int) cellZ, period);
        int z1 = Math.floorMod((int) cellZ + 1, period);

        long hash00 = hashGradient(x0, z0, seed);
        long hash10 = hashGradient(x1, z0, seed);
        long hash01 = hashGradient(x0, z1, seed);
        long hash11 = hashGradient(x1, z1, seed);

        float n00 = toGradientX(hash00) * fx + toGradientZ(hash00) * fz;
        float n10 = toGradientX(hash10) * (fx - 1f) + toGradientZ(hash10) * fz;
        float n01 = toGradientX(hash01) * fx + toGradientZ(hash01) * (fz - 1f);
        float n11 = toGradientX(hash11) * (fx - 1f) + toGradientZ(hash11) * (fz - 1f);

        float nx0 = n00 + (n10 - n00) * ux;
        float nx1 = n01 + (n11 - n01) * ux;
        float slopeX0 = toGradientX(hash00) + (toGradientX(hash10) - toGradientX(hash00)) * ux
                + (n10 - n00) * slopeUX;
        float slopeX1 = toGradientX(hash01) + (toGradientX(hash11) - toGradientX(hash01)) * ux
                + (n11 - n01) * slopeUX;
        float slopeZ0 = toGradientZ(hash00) + (toGradientZ(hash10) - toGradientZ(hash00)) * ux;
        float slopeZ1 = toGradientZ(hash01) + (toGradientZ(hash11) - toGradientZ(hash01)) * ux;

        detailNoiseMap[index] = nx0 + (nx1 - nx0) * uz;
        detailNoiseMap[index + OceanSetting.OCEAN_DETAIL_NOISE_SLOPE_CHANNEL_X] = slopeX0 + (slopeX1 - slopeX0) * uz;
        detailNoiseMap[index + OceanSetting.OCEAN_DETAIL_NOISE_SLOPE_CHANNEL_Z] = slopeZ0 + (slopeZ1 - slopeZ0) * uz
                + (nx1 - nx0) * slopeUZ;
    }

    // Caustic Phase Bake \\

    public static float[] bakeCausticPhases() {

        int tileCells = OceanSetting.OCEAN_CAUSTIC_TILE_CELLS;
        int channels = OceanSetting.OCEAN_CAUSTIC_PHASE_CHANNELS;
        float[] causticPhases = new float[tileCells * tileCells * channels];

        for (int z = 0; z < tileCells; z++)
            for (int x = 0; x < tileCells; x++) {

                long gradientHash = hashGradient(x, z, OceanSetting.OCEAN_CAUSTIC_SEED);
                double angleX = toGradientX(gradientHash) * EngineSetting.FULL_TURN_RADIANS_DOUBLE;
                double angleZ = toGradientZ(gradientHash) * EngineSetting.FULL_TURN_RADIANS_DOUBLE;
                int index = (z * tileCells + x) * channels;

                causticPhases[index] = (float) Math.sin(angleX);
                causticPhases[index + OceanSetting.OCEAN_CAUSTIC_COSINE_X_CHANNEL] = (float) Math.cos(angleX);
                causticPhases[index + OceanSetting.OCEAN_CAUSTIC_SINE_Z_CHANNEL] = (float) Math.sin(angleZ);
                causticPhases[index + OceanSetting.OCEAN_CAUSTIC_COSINE_Z_CHANNEL] = (float) Math.cos(angleZ);
            }

        return causticPhases;
    }

    // Gradient Noise \\

    private static float periodicGradientNoise2D(float x, float z, int periodX, int periodZ, int seed) {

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

        long gradientHash = hashGradient(latticeX, latticeZ, seed);

        return toGradientX(gradientHash) * dx + toGradientZ(gradientHash) * dz;
    }

    private static long hashGradient(int latticeX, int latticeZ, int seed) {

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

        return ((long) hx << Integer.SIZE) | (hz & OceanSetting.OCEAN_NOISE_UINT_MASK);
    }

    private static float toGradientX(long gradientHash) {
        return (float) ((gradientHash >>> Integer.SIZE) * OceanSetting.OCEAN_NOISE_GRADIENT_SCALE) - 1f;
    }

    private static float toGradientZ(long gradientHash) {
        return (float) ((gradientHash & OceanSetting.OCEAN_NOISE_UINT_MASK) * OceanSetting.OCEAN_NOISE_GRADIENT_SCALE)
                - 1f;
    }

    // Sea Noise Sample \\

    public static float sampleSeaNoiseMultiplier(float[] seaNoiseMap, float latticeX, float latticeZ) {

        int mapSize = OceanSetting.OCEAN_SEA_NOISE_MAP_SIZE;
        float tileCells = OceanSetting.OCEAN_SEA_NOISE_TILE_CELLS;
        float texelsPerCell = OceanSetting.OCEAN_SEA_NOISE_TEXELS_PER_CELL;
        float texelX = (latticeX - tileCells * (float) Math.floor(latticeX / tileCells)) * texelsPerCell;
        float texelZ = (latticeZ - tileCells * (float) Math.floor(latticeZ / tileCells)) * texelsPerCell;
        int cellX = (int) texelX;
        int cellZ = (int) texelZ;
        float fx = texelX - cellX;
        float fz = texelZ - cellZ;

        int x0 = cellX % mapSize;
        int z0 = cellZ % mapSize;
        int x1 = (x0 + 1) % mapSize;
        int z1 = (z0 + 1) % mapSize;

        float top = seaNoiseMap[z0 * mapSize + x0] * (1f - fx) + seaNoiseMap[z0 * mapSize + x1] * fx;
        float bottom = seaNoiseMap[z1 * mapSize + x0] * (1f - fx) + seaNoiseMap[z1 * mapSize + x1] * fx;
        float noise01 = top * (1f - fz) + bottom * fz;

        return OceanSetting.OCEAN_SEA_NOISE_MIN * (1f - noise01) + OceanSetting.OCEAN_SEA_NOISE_MAX * noise01;
    }
}
