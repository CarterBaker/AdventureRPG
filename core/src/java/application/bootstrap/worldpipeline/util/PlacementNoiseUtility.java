package application.bootstrap.worldpipeline.util;

import application.bootstrap.worldpipeline.WorldSetting;
import engine.root.EngineUtility;
import engine.util.mathematics.curves.CurveUtility;
import engine.util.mathematics.extras.NoiseUtility;
import engine.util.mathematics.extras.RandomUtility;

public final class PlacementNoiseUtility extends EngineUtility {

    /*
     * The baked noise every generation field that decides where things go
     * reads instead of computing noise: the biome border warp, the woods a
     * field kind of tree keeps to, and the warp, edge and sharp stretches of
     * a probable biome patch's outline. The engine's own simplex noise is
     * baked once into a tile that wraps on both axes, a few texels to a
     * wavelength, each edge blended toward the tile's far side within a
     * margin and its spread kept, so a read looks and spreads as the noise
     * did. A read names the seed the noise was called with: the seed picks
     * where in the tile it reads, so every world, every patch and every octave
     * reads its own stretch, and the tile's period lies past anything one
     * field shows at once. A read is scaled to the spread of the 2D noise, so
     * a threshold means the same share of ground on every world. A place on a
     * globe is read on the planes that squarely face it, the standard
     * sharpened triplanar blend, so most places read one plane and nothing
     * parts along a plane's edge. Ores and terrain shape never read it: they are
     * computed per world.
     */

    // Tile
    private static final float[] TILE = bakeTile();

    // Bake \\

    private static float[] bakeTile() {

        int texels = WorldSetting.PLACEMENT_NOISE_TILE_TEXELS;
        double period = WorldSetting.PLACEMENT_NOISE_PERIOD_WAVELENGTHS;
        float[] tile = new float[texels * texels];

        for (int texelZ = 0; texelZ < texels; texelZ++) {

            double v = (double) texelZ / WorldSetting.PLACEMENT_NOISE_TEXELS_PER_WAVELENGTH;

            for (int texelX = 0; texelX < texels; texelX++) {

                double u = (double) texelX / WorldSetting.PLACEMENT_NOISE_TEXELS_PER_WAVELENGTH;

                tile[texelZ * texels + texelX] = bakeSeamless(u, v, period);
            }
        }

        return tile;
    }

    private static float bakeSeamless(double u, double v, double period) {

        float seamU = resolveSeamWeight(u, period);
        float seamV = resolveSeamWeight(v, period);
        float near = blend(
                NoiseUtility.noise2(WorldSetting.PLACEMENT_NOISE_SEED, u, v),
                NoiseUtility.noise2(WorldSetting.PLACEMENT_NOISE_SEED, u - period, v),
                seamU);

        if (seamV <= 0f)
            return near;

        float far = blend(
                NoiseUtility.noise2(WorldSetting.PLACEMENT_NOISE_SEED, u, v - period),
                NoiseUtility.noise2(WorldSetting.PLACEMENT_NOISE_SEED, u - period, v - period),
                seamU);

        return blend(near, far, seamV);
    }

    private static float resolveSeamWeight(double coordinate, double period) {

        double margin = WorldSetting.PLACEMENT_NOISE_SEAM_MARGIN_WAVELENGTHS;
        double distanceFromSeam = period - coordinate;

        if (distanceFromSeam >= margin)
            return 0f;

        return CurveUtility.smoothstep((float) (1.0 - distanceFromSeam / margin));
    }

    private static float blend(float direct, float wrapped, float weight) {

        if (weight <= 0f)
            return direct;

        float spread = (float) Math.sqrt(weight * weight + (1f - weight) * (1f - weight));

        return (direct * (1f - weight) + wrapped * weight) / spread;
    }

    // Read \\

    public static float sample2(long seed, double x, double z) {

        long offsetDraw = RandomUtility.mix64(seed ^ WorldSetting.PLACEMENT_NOISE_OFFSET_SALT);

        return readTile(
                x * WorldSetting.PLACEMENT_NOISE_TEXELS_PER_WAVELENGTH
                        + (int) offsetDraw * WorldSetting.PLACEMENT_NOISE_OFFSET_SCALE,
                z * WorldSetting.PLACEMENT_NOISE_TEXELS_PER_WAVELENGTH
                        + (int) (offsetDraw >>> Integer.SIZE) * WorldSetting.PLACEMENT_NOISE_OFFSET_SCALE);
    }

    public static float sample3(long seed, double x, double y, double z) {

        double length = Math.sqrt(x * x + y * y + z * z);

        if (length <= 0.0)
            return sample2(seed, x, z);

        float weightX = resolvePlaneWeight(x / length);
        float weightY = resolvePlaneWeight(y / length);
        float weightZ = resolvePlaneWeight(z / length);
        float weightSum = weightX + weightY + weightZ;

        weightX /= weightSum;
        weightY /= weightSum;
        weightZ /= weightSum;

        float value = 0f;

        if (weightX > 0f)
            value += weightX * sample2(seed, y, z);

        if (weightY > 0f)
            value += weightY * sample2(RandomUtility.mix64(seed), z, x);

        if (weightZ > 0f)
            value += weightZ * sample2(RandomUtility.mix64(~seed), x, y);

        return value / (float) Math.sqrt(weightX * weightX + weightY * weightY + weightZ * weightZ);
    }

    // Utility \\

    private static float readTile(double texelX, double texelZ) {

        double floorX = Math.floor(texelX);
        double floorZ = Math.floor(texelZ);
        float fractionX = (float) (texelX - floorX);
        float fractionZ = (float) (texelZ - floorZ);

        int mask = WorldSetting.PLACEMENT_NOISE_TILE_MASK;
        int x0 = (int) ((long) floorX & mask);
        int z0 = (int) ((long) floorZ & mask);
        int x1 = (x0 + 1) & mask;
        int z1 = (z0 + 1) & mask;
        int row0 = z0 * WorldSetting.PLACEMENT_NOISE_TILE_TEXELS;
        int row1 = z1 * WorldSetting.PLACEMENT_NOISE_TILE_TEXELS;

        float near = TILE[row0 + x0] + (TILE[row0 + x1] - TILE[row0 + x0]) * fractionX;
        float far = TILE[row1 + x0] + (TILE[row1 + x1] - TILE[row1 + x0]) * fractionX;

        return (near + (far - near) * fractionZ) * WorldSetting.PLACEMENT_NOISE_SPREAD;
    }

    private static float resolvePlaneWeight(double component) {

        float facing = (float) Math.abs(component) - WorldSetting.PLACEMENT_NOISE_PLANE_THRESHOLD;

        return facing > 0f ? facing * facing : 0f;
    }
}
