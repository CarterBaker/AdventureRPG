package application.bootstrap.worldpipeline.util;

import application.bootstrap.oceanpipeline.OceanSetting;
import application.bootstrap.worldpipeline.WorldSetting;
import application.bootstrap.worldpipeline.biome.BiomeVeinStruct;
import application.bootstrap.worldpipeline.world.LatticePointStruct;
import application.bootstrap.worldpipeline.world.SurfacePointStruct;
import engine.root.EngineSetting;
import engine.root.EngineUtility;
import engine.util.mathematics.curves.CurveUtility;

public final class TerrainCarveUtility extends EngineUtility {

    /*
     * Stateless volume fields that hollow and thread the ground. Caves are a
     * signed density measured in blocks from the nearest wall, positive inside
     * the hollow: long winding tunnels where two noise surfaces cross, thin
     * passages where two finer ones cross behind a gate, and caverns where a
     * broad field roughened by the finer ones swells, swelling wider the
     * deeper they lie. Each closes
     * smoothly toward the floor and roof of its band and below the tide where
     * the sea is walled off, so nothing ends on a flat cut and a wall can be
     * placed at sub-block precision. Sea caves run in from the shore through
     * the tide band, a notch is cut beneath sea cliffs, and mineral veins run
     * as thin seams gated by a broad field. Noise is sampled on a lattice
     * anchored to the world grid every CAVE_LATTICE_STEP_BLOCKS and read back
     * trilinearly, so every caller filling the lattice over any range reads
     * the same value at the same point, and a lattice cell's corners bound
     * every value inside it, which lets solid rock be skipped a cell at a time.
     * Every lattice column is read at its surface point, so the fields run on
     * unbroken across a globe's edges.
     */

    // Lattice \\

    public static int computeLatticeRows(int fromY, int toY) {
        return (alignDown(toY) - alignDown(fromY)) / WorldSetting.CAVE_LATTICE_STEP_BLOCKS
                + WorldSetting.CAVE_LATTICE_ROW_MARGIN;
    }

    public static int alignDown(int worldY) {
        return Math.floorDiv(worldY, WorldSetting.CAVE_LATTICE_STEP_BLOCKS) * WorldSetting.CAVE_LATTICE_STEP_BLOCKS;
    }

    public static long alignDown(long worldXZ) {
        return Math.floorDiv(worldXZ, (long) WorldSetting.CAVE_LATTICE_STEP_BLOCKS)
                * WorldSetting.CAVE_LATTICE_STEP_BLOCKS;
    }

    public static void fillCaveLattice(
            long seed,
            SurfacePointStruct surfacePointStruct,
            long originX, int originY, long originZ,
            int side,
            int rows,
            boolean seaChannel,
            float[] outLattice) {
        for (int z = 0; z < side; z++) {
            for (int x = 0; x < side; x++) {

                surfacePointStruct.resolve(originX + (long) x * WorldSetting.CAVE_LATTICE_STEP_BLOCKS,
                        originZ + (long) z * WorldSetting.CAVE_LATTICE_STEP_BLOCKS);

                for (int row = 0; row < rows; row++) {

                    double worldY = originY + row * WorldSetting.CAVE_LATTICE_STEP_BLOCKS;
                    int base = latticeIndex(side, x, row, z) * WorldSetting.CAVE_CHANNELS;

                    outLattice[base + WorldSetting.CAVE_CHANNEL_SPAGHETTI_A] = TerrainNoiseUtility.sampleVolume(
                            seed ^ WorldSetting.CAVE_SPAGHETTI_SEED_SALT_A,
                            surfacePointStruct, worldY,
                            WorldSetting.CAVE_SPAGHETTI_WAVELENGTH_BLOCKS,
                            WorldSetting.CAVE_SPAGHETTI_VERTICAL_SCALE);

                    outLattice[base + WorldSetting.CAVE_CHANNEL_SPAGHETTI_B] = TerrainNoiseUtility.sampleVolume(
                            seed ^ WorldSetting.CAVE_SPAGHETTI_SEED_SALT_B,
                            surfacePointStruct, worldY,
                            WorldSetting.CAVE_SPAGHETTI_WAVELENGTH_BLOCKS,
                            WorldSetting.CAVE_SPAGHETTI_VERTICAL_SCALE);

                    outLattice[base + WorldSetting.CAVE_CHANNEL_SPAGHETTI_RADIUS] = TerrainNoiseUtility.sampleVolume(
                            seed ^ WorldSetting.CAVE_SPAGHETTI_RADIUS_SEED_SALT,
                            surfacePointStruct, worldY,
                            WorldSetting.CAVE_SPAGHETTI_RADIUS_WAVELENGTH_BLOCKS, 1f);

                    outLattice[base + WorldSetting.CAVE_CHANNEL_CHEESE] = TerrainNoiseUtility.sampleVolume(
                            seed ^ WorldSetting.CAVE_CHEESE_SEED_SALT,
                            surfacePointStruct, worldY,
                            WorldSetting.CAVE_CHEESE_WAVELENGTH_BLOCKS, WorldSetting.CAVE_CHEESE_VERTICAL_SCALE);

                    outLattice[base + WorldSetting.CAVE_CHANNEL_NOODLE_A] = TerrainNoiseUtility.sampleVolume(
                            seed ^ WorldSetting.CAVE_NOODLE_SEED_SALT_A,
                            surfacePointStruct, worldY,
                            WorldSetting.CAVE_NOODLE_WAVELENGTH_BLOCKS, WorldSetting.CAVE_NOODLE_VERTICAL_SCALE);

                    outLattice[base + WorldSetting.CAVE_CHANNEL_NOODLE_B] = TerrainNoiseUtility.sampleVolume(
                            seed ^ WorldSetting.CAVE_NOODLE_SEED_SALT_B,
                            surfacePointStruct, worldY,
                            WorldSetting.CAVE_NOODLE_WAVELENGTH_BLOCKS, WorldSetting.CAVE_NOODLE_VERTICAL_SCALE);

                    outLattice[base + WorldSetting.CAVE_CHANNEL_NOODLE_GATE] = TerrainNoiseUtility.sampleVolume(
                            seed ^ WorldSetting.CAVE_NOODLE_GATE_SEED_SALT,
                            surfacePointStruct, worldY,
                            WorldSetting.CAVE_NOODLE_GATE_WAVELENGTH_BLOCKS, 1f);

                    outLattice[base + WorldSetting.CAVE_CHANNEL_CHEESE] += outLattice[base
                            + WorldSetting.CAVE_CHANNEL_SPAGHETTI_RADIUS]
                            * WorldSetting.CAVE_CHEESE_SWELL_DETAIL
                            + outLattice[base + WorldSetting.CAVE_CHANNEL_NOODLE_A]
                            * WorldSetting.CAVE_CHEESE_FINE_DETAIL;

                    outLattice[base + WorldSetting.CAVE_CHANNEL_SEA] = seaChannel
                            ? TerrainNoiseUtility.sampleVolume(
                                    seed ^ WorldSetting.CAVE_SEA_SEED_SALT,
                                    surfacePointStruct, worldY,
                                    WorldSetting.CAVE_SEA_WAVELENGTH_BLOCKS, WorldSetting.CAVE_SEA_VERTICAL_SCALE)
                            : 0f;
                }
            }
        }
    }

    public static void fillVeinLattice(
            long seed,
            SurfacePointStruct surfacePointStruct,
            long originX, int originY, long originZ,
            int rows,
            long[] veinSeeds,
            boolean[] activeVeins,
            int veinCount,
            float[] outLattice) {

        int channels = veinCount * WorldSetting.CAVE_VEIN_CHANNELS_PER_VEIN;

        for (int z = 0; z < WorldSetting.CAVE_LATTICE_SIDE; z++) {
            for (int x = 0; x < WorldSetting.CAVE_LATTICE_SIDE; x++) {

                surfacePointStruct.resolve(originX + (long) x * WorldSetting.CAVE_LATTICE_STEP_BLOCKS,
                        originZ + (long) z * WorldSetting.CAVE_LATTICE_STEP_BLOCKS);

                for (int row = 0; row < rows; row++) {

                    double worldY = originY + row * WorldSetting.CAVE_LATTICE_STEP_BLOCKS;
                    int base = latticeIndex(WorldSetting.CAVE_LATTICE_SIDE, x, row, z) * channels;

                    for (int vein = 0; vein < veinCount; vein++) {

                        if (!activeVeins[vein])
                            continue;

                        long veinSeed = seed ^ WorldSetting.TERRAIN_VEIN_SEED_SALT ^ veinSeeds[vein];
                        int veinBase = base + vein * WorldSetting.CAVE_VEIN_CHANNELS_PER_VEIN;

                        outLattice[veinBase + WorldSetting.CAVE_CHANNEL_VEIN_RIBBON] = TerrainNoiseUtility.sampleVolume(
                                veinSeed, surfacePointStruct, worldY,
                                WorldSetting.TERRAIN_VEIN_WAVELENGTH_BLOCKS, 1f);

                        outLattice[veinBase + WorldSetting.CAVE_CHANNEL_VEIN_GATE] = TerrainNoiseUtility.sampleVolume(
                                veinSeed ^ WorldSetting.TERRAIN_VEIN_GATE_SEED_SALT,
                                surfacePointStruct, worldY,
                                WorldSetting.TERRAIN_VEIN_GATE_WAVELENGTH_BLOCKS, 1f);
                    }
                }
            }
        }
    }

    public static void resolveLatticePoint(
            LatticePointStruct latticePointStruct,
            int side,
            int rows,
            int channels,
            float localX,
            float localY,
            float localZ) {

        int cellX = Math.min((int) (localX / WorldSetting.CAVE_LATTICE_STEP_BLOCKS),
                side - EngineSetting.POINTS_PER_SEGMENT);
        int cellY = Math.min((int) (localY / WorldSetting.CAVE_LATTICE_STEP_BLOCKS),
                rows - EngineSetting.POINTS_PER_SEGMENT);
        int cellZ = Math.min((int) (localZ / WorldSetting.CAVE_LATTICE_STEP_BLOCKS),
                side - EngineSetting.POINTS_PER_SEGMENT);

        latticePointStruct.weightX = (localX - cellX * WorldSetting.CAVE_LATTICE_STEP_BLOCKS)
                / WorldSetting.CAVE_LATTICE_STEP_BLOCKS;
        latticePointStruct.weightY = (localY - cellY * WorldSetting.CAVE_LATTICE_STEP_BLOCKS)
                / WorldSetting.CAVE_LATTICE_STEP_BLOCKS;
        latticePointStruct.weightZ = (localZ - cellZ * WorldSetting.CAVE_LATTICE_STEP_BLOCKS)
                / WorldSetting.CAVE_LATTICE_STEP_BLOCKS;

        latticePointStruct.base = latticeIndex(side, cellX, cellY, cellZ) * channels;
        latticePointStruct.strideX = channels;
        latticePointStruct.strideY = side * side * channels;
        latticePointStruct.strideZ = side * channels;
    }

    public static float sampleLatticePoint(float[] lattice, LatticePointStruct latticePointStruct, int channel) {

        int corner = latticePointStruct.base + channel;
        int strideX = latticePointStruct.strideX;
        int strideY = latticePointStruct.strideY;
        int strideZ = latticePointStruct.strideZ;

        float v000 = lattice[corner];
        float v100 = lattice[corner + strideX];
        float v010 = lattice[corner + strideY];
        float v110 = lattice[corner + strideX + strideY];
        float v001 = lattice[corner + strideZ];
        float v101 = lattice[corner + strideX + strideZ];
        float v011 = lattice[corner + strideY + strideZ];
        float v111 = lattice[corner + strideX + strideY + strideZ];

        float near =
                lerp(
                lerp(v000, v100, latticePointStruct.weightX), lerp(v010, v110, latticePointStruct.weightX),
                latticePointStruct.weightY);
        float far =
                lerp(
                lerp(v001, v101, latticePointStruct.weightX), lerp(v011, v111, latticePointStruct.weightX),
                latticePointStruct.weightY);

        return lerp(near, far, latticePointStruct.weightZ);
    }

    public static float readLattice(float[] lattice, int side, int channels, int channel, int x, int row, int z) {
        return lattice[latticeIndex(side, x, row, z) * channels + channel];
    }

    private static int latticeIndex(int side, int x, int row, int z) {
        return (row * side + z) * side + x;
    }

    // Tunnels \\

    private static float computeNoodleOpening(float gate, float noodles) {

        if (noodles <= 0f)
            return 0f;

        float threshold = WorldSetting.CAVE_NOODLE_GATE_THRESHOLD - noodles * WorldSetting.CAVE_NOODLE_GATE_RANGE;

        return CurveUtility.smoothstepClamped((gate - threshold) / WorldSetting.CAVE_NOODLE_GATE_EDGE);
    }

    private static float computeCheeseThreshold(float amount) {
        return WorldSetting.CAVE_CHEESE_THRESHOLD_MAX
                - (WorldSetting.CAVE_CHEESE_THRESHOLD_MAX - WorldSetting.CAVE_CHEESE_THRESHOLD_MIN)
                        * Math.min(amount, 1f);
    }

    private static float computeAmountScale(float amount) {
        return WorldSetting.CAVE_SPAGHETTI_AMOUNT_FLOOR
                + (1f - WorldSetting.CAVE_SPAGHETTI_AMOUNT_FLOOR) * Math.min(amount, 1f);
    }

    // Bounds \\

    public static float boundSpaghetti(float minA, float maxA, float minB, float maxB, float tunnels) {

        if (tunnels <= 0f)
            return WorldSetting.CAVE_DENSITY_SOLID;

        float nearA = computeNearestToZero(minA, maxA);
        float nearB = computeNearestToZero(minB, maxB);
        float distance = (float) Math.sqrt(nearA * nearA + nearB * nearB) * WorldSetting.CAVE_SPAGHETTI_SCALE;

        return WorldSetting.CAVE_SPAGHETTI_MAX_RADIUS_BLOCKS * computeAmountScale(tunnels) - distance;
    }

    public static float boundNoodle(float minA, float maxA, float minB, float maxB, float maxGate, float noodles) {

        float open = computeNoodleOpening(maxGate, noodles);

        if (open <= 0f)
            return WorldSetting.CAVE_DENSITY_SOLID;

        float nearA = computeNearestToZero(minA, maxA);
        float nearB = computeNearestToZero(minB, maxB);
        float distance = (float) Math.sqrt(nearA * nearA + nearB * nearB) * WorldSetting.CAVE_NOODLE_SCALE;

        return WorldSetting.CAVE_NOODLE_MAX_RADIUS_BLOCKS * open - distance;
    }

    public static float boundCheese(float maxCheese, float caverns) {

        if (caverns <= 0f)
            return WorldSetting.CAVE_DENSITY_SOLID;

        return (maxCheese - computeCheeseThreshold(caverns)) * WorldSetting.CAVE_CHEESE_SCALE;
    }

    private static float computeNearestToZero(float min, float max) {

        if (min <= 0f && max >= 0f)
            return 0f;

        return Math.min(Math.abs(min), Math.abs(max));
    }

    // Band \\

    public static int computeRoofBlocks(float slope) {
        return Math.min(
                WorldSetting.CAVE_ROOF_MAX_BLOCKS,
                WorldSetting.CAVE_ROOF_BLOCKS + Math.round(slope * WorldSetting.CAVE_ROOF_SLOPE_BLOCKS));
    }

    // Sea \\

    public static float computeBarrierWeight(float coastalWeight) {

        float edge = WorldSetting.CAVE_SEA_BARRIER_EDGE;
        float rise =
                CurveUtility.smoothstepClamped((coastalWeight - (WorldSetting.CAVE_SEA_BARRIER_WEIGHT - edge)) / edge);
        float fall = 1f - CurveUtility.smoothstepClamped((coastalWeight - WorldSetting.CAVE_SEA_FLOOD_WEIGHT) / edge);

        return Math.min(rise, fall);
    }

    public static boolean isSeaCave(float sea, float seaCaves, int worldY, float shoreDistanceBlocks) {

        if (seaCaves <= 0f || shoreDistanceBlocks < 0f || shoreDistanceBlocks >= WorldSetting.CAVE_SEA_REACH_BLOCKS)
            return false;

        float center = (OceanSetting.OCEAN_TIDE_BAND_MIN_Y + OceanSetting.OCEAN_TIDE_BAND_MAX_Y) * EngineSetting.HALF;
        float halfHeight = (OceanSetting.OCEAN_TIDE_BAND_MAX_Y - OceanSetting.OCEAN_TIDE_BAND_MIN_Y)
                * EngineSetting.HALF
                + WorldSetting.CAVE_SEA_HEADROOM_BLOCKS;
        float offset = (worldY - center) / halfHeight;
        float profile = 1f - offset * offset;

        if (profile <= 0f)
            return false;

        float inland = 1f - shoreDistanceBlocks / WorldSetting.CAVE_SEA_REACH_BLOCKS;
        float width = Math.min(seaCaves, 1f) * WorldSetting.CAVE_SEA_MAX_WIDTH * profile * inland;

        return Math.abs(sea) < width;
    }

    public static boolean isNotch(int worldY, float faceDistanceBlocks, float overhangBlocks) {

        if (overhangBlocks <= 0f || worldY < OceanSetting.OCEAN_TIDE_BAND_MIN_Y || worldY > getNotchTopY())
            return false;

        int seaLevel = WorldSetting.TERRAIN_SEA_LEVEL_BLOCKS;
        float closing = 1f - Math.max(0, worldY - seaLevel) / (float) (getNotchTopY() - seaLevel + 1);

        return faceDistanceBlocks < overhangBlocks * closing;
    }

    private static int getNotchTopY() {
        return OceanSetting.OCEAN_TIDE_BAND_MAX_Y + WorldSetting.TERRAIN_COAST_NOTCH_SPLASH_BLOCKS;
    }

    public static int getSeaFeatureFloorY() {
        return OceanSetting.OCEAN_TIDE_BAND_MIN_Y - WorldSetting.CAVE_SEA_HEADROOM_BLOCKS;
    }

    public static int getSeaFeatureCeilingY() {
        return Math.max(getNotchTopY(), OceanSetting.OCEAN_TIDE_BAND_MAX_Y + WorldSetting.CAVE_SEA_HEADROOM_BLOCKS);
    }

    // Entrances \\

    public static boolean isEntrance(long seed, SurfacePointStruct surfacePointStruct) {

        float field = TerrainNoiseUtility.sampleFractal(
                seed ^ WorldSetting.CAVE_ENTRANCE_SEED_SALT,
                surfacePointStruct,
                WorldSetting.CAVE_ENTRANCE_WAVELENGTH_BLOCKS,
                WorldSetting.TERRAIN_FEATURE_MASK_OCTAVES,
                WorldSetting.TERRAIN_FEATURE_MASK_PERSISTENCE,
                WorldSetting.TERRAIN_FEATURE_MASK_LACUNARITY);

        return field > WorldSetting.CAVE_ENTRANCE_THRESHOLD;
    }

    // Veins \\

    public static boolean isVeinGateOpen(float gate, BiomeVeinStruct biomeVeinStruct) {
        return biomeVeinStruct.getAbundance() > 0f && gate > WorldSetting.TERRAIN_VEIN_GATE_THRESHOLD
                - biomeVeinStruct.getAbundance() * WorldSetting.TERRAIN_VEIN_GATE_RANGE;
    }

    public static float resolveVeinRichness(float ribbon, BiomeVeinStruct biomeVeinStruct) {

        float halfWidth = biomeVeinStruct.getThicknessBlocks() * WorldSetting.TERRAIN_VEIN_SHEET_GRADIENT
                / (float) WorldSetting.TERRAIN_VEIN_WAVELENGTH_BLOCKS;

        if (halfWidth <= 0f)
            return 0f;

        return 1f - Math.abs(ribbon) / halfWidth;
    }

    // Hashing \\

    public static long hashCell(long seed, int cellX, int cellY, int cellZ) {
        return BiomeFieldUtility.hashCell(seed ^ (cellY * WorldSetting.CAVE_HASH_Y_MULTIPLIER), cellX, cellZ);
    }

    public static float rollCell(long seed, long salt, int cellX, int cellY, int cellZ) {
        return BiomeFieldUtility.hash01(hashCell(seed ^ salt, cellX, cellY, cellZ));
    }

    // Math \\

    private static float lerp(float from, float to, float t) {
        return from + (to - from) * t;
    }
}
