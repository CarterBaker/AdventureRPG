package application.bootstrap.worldpipeline.util;

import application.bootstrap.worldpipeline.WorldSetting;
import application.bootstrap.worldpipeline.world.SurfacePointStruct;
import engine.root.EngineSetting;
import engine.root.EngineUtility;
import engine.util.mathematics.curves.CurveUtility;
import engine.util.mathematics.extras.NoiseUtility;
import engine.util.mathematics.extras.SeamlessAxisNoiseUtility;

public final class TerrainNoiseUtility extends EngineUtility {

    /*
     * Fractal noise for terrain, read at a surface point so it has no seam on
     * any world. On a torus X rides a circle in 3D noise space and Z wraps
     * through SeamlessAxisNoiseUtility; on a globe the point's place on the
     * ball is itself the 3D noise position, which no edge interrupts. Results
     * depend only on seed and place. Ridged fractals fold each octave into
     * sharp crests weighted by the one before, and volume noise samples the
     * ground in three dimensions, the height running along the place's up: a
     * torus blends toward the one-period-back sample only within a thin margin
     * of each seam so it wraps on both axes.
     */

    static float sampleFractal(
            long seed,
            SurfacePointStruct surfacePointStruct,
            double baseWavelengthBlocks,
            int octaves, float persistence, float lacunarity) {

        float amplitude = 1f;
        float amplitudeSum = 0f;
        float sum = 0f;
        double wavelength = baseWavelengthBlocks;

        for (int octave = 0; octave < octaves; octave++) {

            long octaveSeed = seed ^ (WorldSetting.TERRAIN_OCTAVE_HASH_SALT
                    * (octave * WorldSetting.TERRAIN_OCTAVE_SEED_STRIDE + 1L));

            sum += sampleSingle(octaveSeed, surfacePointStruct, wavelength) * amplitude;
            amplitudeSum += amplitude;

            amplitude *= persistence;
            wavelength /= lacunarity;
        }

        return amplitudeSum > 0f ? sum / amplitudeSum : 0f;
    }

    static float sampleRidged(
            long seed,
            SurfacePointStruct surfacePointStruct,
            double baseWavelengthBlocks,
            int octaves, float gain, float lacunarity) {

        float amplitude = 1f;
        float amplitudeSum = 0f;
        float weight = 1f;
        float sum = 0f;
        double wavelength = baseWavelengthBlocks;

        for (int octave = 0; octave < octaves; octave++) {

            long octaveSeed = seed ^ (WorldSetting.TERRAIN_OCTAVE_HASH_SALT
                    * (octave * WorldSetting.TERRAIN_OCTAVE_SEED_STRIDE + 1L));
            float crest = 1f - Math.abs(sampleSingle(octaveSeed, surfacePointStruct, wavelength));

            crest *= crest * weight;
            weight = crest;

            sum += crest * amplitude;
            amplitudeSum += amplitude;

            amplitude *= gain;
            wavelength /= lacunarity;
        }

        return amplitudeSum > 0f ? sum / amplitudeSum : 0f;
    }

    public static float sampleVolume(
            long seed,
            SurfacePointStruct surfacePointStruct,
            double worldY,
            double wavelengthBlocks,
            float verticalScale) {

        if (surfacePointStruct.isGlobe()) {

            double lift = worldY * verticalScale;

            return NoiseUtility.noise3_Fallback(
                    seed,
                    (surfacePointStruct.getNoiseX() + surfacePointStruct.getDirection().x * lift) / wavelengthBlocks,
                    (surfacePointStruct.getNoiseY() + surfacePointStruct.getDirection().y * lift) / wavelengthBlocks,
                    (surfacePointStruct.getNoiseZ() + surfacePointStruct.getDirection().z * lift) / wavelengthBlocks);
        }

        double worldWidthBlocks = surfacePointStruct.getWrapWidth();
        double worldHeightBlocks = surfacePointStruct.getWrapHeight();
        double wrappedX = wrapIntoRange(surfacePointStruct.getX(), worldWidthBlocks);
        double wrappedZ = wrapIntoRange(surfacePointStruct.getZ(), worldHeightBlocks);
        double scaledY = worldY * verticalScale / wavelengthBlocks;
        double margin = wavelengthBlocks * EngineSetting.NOISE_SEAM_BLEND_WAVELENGTHS;

        float seamX = computeSeamWeight(wrappedX, worldWidthBlocks, margin);
        float seamZ = computeSeamWeight(wrappedZ, worldHeightBlocks, margin);

        float direct = sampleVolumePoint(seed, wrappedX, scaledY, wrappedZ, wavelengthBlocks);

        if (seamX == 0f && seamZ == 0f)
            return direct;

        float acrossX = seamX > 0f
                ? sampleVolumePoint(seed, wrappedX - worldWidthBlocks, scaledY, wrappedZ, wavelengthBlocks)
                : direct;
        float acrossZ = seamZ > 0f
                ? sampleVolumePoint(seed, wrappedX, scaledY, wrappedZ - worldHeightBlocks, wavelengthBlocks)
                : direct;
        float acrossBoth = seamX > 0f && seamZ > 0f
                ? sampleVolumePoint(
                        seed, wrappedX - worldWidthBlocks, scaledY, wrappedZ - worldHeightBlocks, wavelengthBlocks)
                : (seamX > 0f ? acrossX : acrossZ);

        float near = direct + (acrossX - direct) * seamX;
        float far = acrossZ + (acrossBoth - acrossZ) * seamX;

        return near + (far - near) * seamZ;
    }

    private static float sampleVolumePoint(
            long seed, double worldX, double scaledY, double worldZ, double wavelengthBlocks) {
        return NoiseUtility.noise3_ImproveXZ(seed, worldX / wavelengthBlocks, scaledY, worldZ / wavelengthBlocks);
    }

    private static float computeSeamWeight(double axis, double period, double margin) {

        double clampedMargin = Math.min(margin, period * EngineSetting.HALF_DOUBLE);
        double distanceFromSeam = period - axis;

        if (period <= 0.0 || clampedMargin <= 0.0 || distanceFromSeam >= clampedMargin)
            return 0f;

        return CurveUtility.smoothstep((float) (1.0 - distanceFromSeam / clampedMargin));
    }

    private static double wrapIntoRange(double value, double range) {

        if (range <= 0.0)
            return value;

        double wrapped = value % range;

        return wrapped < 0.0 ? wrapped + range : wrapped;
    }

    private static float sampleSingle(long seed, SurfacePointStruct surfacePointStruct, double wavelengthBlocks) {

        double effectiveWavelength = Math.max(wavelengthBlocks, EngineSetting.DIVISION_EPSILON);

        if (surfacePointStruct.isGlobe())
            return NoiseUtility.noise3_Fallback(
                    seed,
                    surfacePointStruct.getNoiseX() / effectiveWavelength,
                    surfacePointStruct.getNoiseY() / effectiveWavelength,
                    surfacePointStruct.getNoiseZ() / effectiveWavelength);

        double embeddingRadius = surfacePointStruct.getWrapWidth()
                / (Math.PI * EngineSetting.HALVES_PER_WHOLE_DOUBLE * effectiveWavelength);

        double ex = surfacePointStruct.getCosAngle() * embeddingRadius;
        double ey = surfacePointStruct.getSinAngle() * embeddingRadius;

        return SeamlessAxisNoiseUtility.sample3D(
                surfacePointStruct.getZ(), effectiveWavelength, surfacePointStruct.getWrapHeight(),
                EngineSetting.NOISE_SEAM_BLEND_WAVELENGTHS,
                seed, ex, ey);
    }
}
