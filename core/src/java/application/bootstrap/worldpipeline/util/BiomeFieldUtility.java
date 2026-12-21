package application.bootstrap.worldpipeline.util;

import application.bootstrap.worldpipeline.WorldSetting;
import application.bootstrap.worldpipeline.biome.ProbableBiomeStruct;
import application.bootstrap.worldpipeline.biome.ProbableEdgeStruct;
import application.bootstrap.worldpipeline.biome.ProbablePatchStruct;
import application.bootstrap.worldpipeline.world.GlobeTexelStruct;
import application.bootstrap.worldpipeline.world.ScatterLatticeStruct;
import engine.root.EngineSetting;
import engine.root.EngineUtility;
import engine.util.mathematics.curves.CurveUtility;
import engine.util.mathematics.extras.Coordinate2Long;
import engine.util.mathematics.extras.RandomUtility;
import engine.util.mathematics.vectors.Vector3Double;

public final class BiomeFieldUtility extends EngineUtility {

    /*
     * Pure geometry behind the biome field: the domain warp that breaks map
     * pixel edges, the four-tap reconstruction kernel, and the scatter that
     * shapes probable biome patches. World-tiling cells each hold a random
     * number of patches: a body with arms, bent by a broad warp and broken by
     * two octaves of edge noise into natural, irregular outlines, merging
     * where they overlap, unless they are exclusive: then a patch holds no
     * share within the reach of one of lower hash and returns across a divide
     * beyond it, so each stays a body of its own and the two part on ground
     * neither holds. Each entry's edge decides how wide the fade across the
     * outline runs, and a sharpness mask drawn per patch narrows it along
     * stretches of the outline into cliffs that fade back into rolling
     * ground. Everything depends only on seed and position, so neighboring
     * chunks agree exactly. On a globe the warp displaces a place's direction
     * across the ball, the kernel reads across the image faces and the cells
     * tile every cube face whole (see ScatterLatticeStruct), so nothing parts
     * along an edge. Every noise here, the warp and each patch's outline, is
     * read from the baked placement noise (PlacementNoiseUtility).
     */

    // By
    private static final float[] SHAPE_AREA_BY_ARMS = measureShapeAreas();

    // Border Warp \\

    public static double computeBorderWarpOffset(long seed, double pixelX, double pixelZ) {

        float broad = PlacementNoiseUtility.sample2(
                seed,
                pixelX * WorldSetting.BIOME_BORDER_WARP_FREQUENCY,
                pixelZ * WorldSetting.BIOME_BORDER_WARP_FREQUENCY);

        float fine = PlacementNoiseUtility.sample2(
                seed ^ EngineSetting.HASH_FINALIZER_MULTIPLIER_2,
                pixelX * WorldSetting.BIOME_BORDER_WARP_DETAIL_FREQUENCY,
                pixelZ * WorldSetting.BIOME_BORDER_WARP_DETAIL_FREQUENCY);

        return broad * WorldSetting.BIOME_BORDER_WARP_STRENGTH_PIXELS
                + fine * WorldSetting.BIOME_BORDER_WARP_DETAIL_STRENGTH_PIXELS;
    }

    public static void warpGlobeDirection(long seed, Vector3Double direction, double radiusPixels, Vector3Double out) {

        double pointX = direction.x * radiusPixels;
        double pointY = direction.y * radiusPixels;
        double pointZ = direction.z * radiusPixels;

        double warpX = computeBorderWarpOffset3(seed, pointX, pointY, pointZ);
        double warpY =
                computeBorderWarpOffset3(seed ^ EngineSetting.HASH_FINALIZER_MULTIPLIER_1, pointX, pointY, pointZ);
        double warpZ =
                computeBorderWarpOffset3(seed ^ EngineSetting.HASH_FINALIZER_MULTIPLIER_2, pointX, pointY, pointZ);
        double radial = warpX * direction.x + warpY * direction.y + warpZ * direction.z;

        out.set(
                direction.x + (warpX - radial * direction.x) / radiusPixels,
                direction.y + (warpY - radial * direction.y) / radiusPixels,
                direction.z + (warpZ - radial * direction.z) / radiusPixels);
    }

    private static double computeBorderWarpOffset3(long seed, double x, double y, double z) {

        float broad = PlacementNoiseUtility.sample3(
                seed,
                x * WorldSetting.BIOME_BORDER_WARP_FREQUENCY,
                y * WorldSetting.BIOME_BORDER_WARP_FREQUENCY,
                z * WorldSetting.BIOME_BORDER_WARP_FREQUENCY);

        float fine = PlacementNoiseUtility.sample3(
                seed ^ EngineSetting.HASH_FINALIZER_MULTIPLIER_2,
                x * WorldSetting.BIOME_BORDER_WARP_DETAIL_FREQUENCY,
                y * WorldSetting.BIOME_BORDER_WARP_DETAIL_FREQUENCY,
                z * WorldSetting.BIOME_BORDER_WARP_DETAIL_FREQUENCY);

        return broad * WorldSetting.BIOME_BORDER_WARP_STRENGTH_PIXELS
                + fine * WorldSetting.BIOME_BORDER_WARP_DETAIL_STRENGTH_PIXELS;
    }

    // Map Reconstruction \\

    public static void computeMapSamples(
            double pixelX, double pixelZ,
            int mapWidth, int mapHeight,
            int[] outPixelX, int[] outPixelZ, float[] outWeights) {

        double latticeX = pixelX - EngineSetting.HALF_DOUBLE;
        double latticeZ = pixelZ - EngineSetting.HALF_DOUBLE;

        int baseX = floorToInt(latticeX);
        int baseZ = floorToInt(latticeZ);

        float weightX = contrast((float) (latticeX - baseX));
        float weightZ = contrast((float) (latticeZ - baseZ));

        int lowX = wrapIndex(baseX, mapWidth);
        int highX = wrapIndex(baseX + 1, mapWidth);
        int lowZ = wrapIndex(baseZ, mapHeight);
        int highZ = wrapIndex(baseZ + 1, mapHeight);

        outPixelX[WorldSetting.BIOME_FIELD_CORNER_LOW_LOW] = lowX;
        outPixelZ[WorldSetting.BIOME_FIELD_CORNER_LOW_LOW] = lowZ;
        outWeights[WorldSetting.BIOME_FIELD_CORNER_LOW_LOW] = (1f - weightX) * (1f - weightZ);

        outPixelX[WorldSetting.BIOME_FIELD_CORNER_HIGH_LOW] = highX;
        outPixelZ[WorldSetting.BIOME_FIELD_CORNER_HIGH_LOW] = lowZ;
        outWeights[WorldSetting.BIOME_FIELD_CORNER_HIGH_LOW] = weightX * (1f - weightZ);

        outPixelX[WorldSetting.BIOME_FIELD_CORNER_LOW_HIGH] = lowX;
        outPixelZ[WorldSetting.BIOME_FIELD_CORNER_LOW_HIGH] = highZ;
        outWeights[WorldSetting.BIOME_FIELD_CORNER_LOW_HIGH] = (1f - weightX) * weightZ;

        outPixelX[WorldSetting.BIOME_FIELD_CORNER_HIGH_HIGH] = highX;
        outPixelZ[WorldSetting.BIOME_FIELD_CORNER_HIGH_HIGH] = highZ;
        outWeights[WorldSetting.BIOME_FIELD_CORNER_HIGH_HIGH] = weightX * weightZ;
    }

    public static void computeGlobeMapSamples(
            GlobeTexelStruct globeTexelStruct,
            int faceTexels,
            GlobeTexelStruct scratchGlobeTexelStruct,
            int[] outPixelX, int[] outPixelZ, float[] outWeights) {

        double latticeX = globeTexelStruct.getX() - EngineSetting.HALF_DOUBLE;
        double latticeZ = globeTexelStruct.getY() - EngineSetting.HALF_DOUBLE;

        int baseX = floorToInt(latticeX);
        int baseZ = floorToInt(latticeZ);

        float weightX = contrast((float) (latticeX - baseX));
        float weightZ = contrast((float) (latticeZ - baseZ));

        for (int i = 0; i < WorldSetting.BIOME_MAP_SAMPLE_COUNT; i++) {

            int stepX = i & 1;
            int stepZ = i >> 1;
            long pixel = GlobeUtility.resolveImagePixel(
                    faceTexels, globeTexelStruct.getFace(), baseX + stepX, baseZ + stepZ, scratchGlobeTexelStruct);

            outPixelX[i] = Coordinate2Long.unpackX(pixel);
            outPixelZ[i] = Coordinate2Long.unpackY(pixel);
            outWeights[i] = (stepX == 1 ? weightX : 1f - weightX) * (stepZ == 1 ? weightZ : 1f - weightZ);
        }
    }

    // Probable Biome Scatter \\

    public static double computeMeanPatchAreaBlocks(
            float minSizeBlocks,
            float maxSizeBlocks,
            int minArms,
            int maxArms) {

        double minSq = (double) minSizeBlocks * minSizeBlocks;
        double maxSq = (double) maxSizeBlocks * maxSizeBlocks;

        double meanDiameterSq = maxSizeBlocks > minSizeBlocks
                ? (maxSq - minSq)
                / (EngineSetting.HALVES_PER_WHOLE_DOUBLE * Math.log((double) maxSizeBlocks / minSizeBlocks))
                : minSq;

        double shapeArea = 0.0;

        for (int arms = minArms; arms <= maxArms; arms++)
            shapeArea += SHAPE_AREA_BY_ARMS[arms];

        return meanDiameterSq * shapeArea / (maxArms - minArms + 1);
    }

    public static double computePatchDensity(float share, double meanPatchAreaBlocks) {

        if (share <= 0f)
            return 0.0;

        return -Math.log(1.0 - share) / meanPatchAreaBlocks;
    }

    public static float computePatchReach(ProbableEdgeStruct probableEdgeStruct) {
        return 1f + probableEdgeStruct.getMaxBand() + probableEdgeStruct.getRoughness();
    }

    public static double computeShapeReachRadius(float patchReach) {
        return WorldSetting.BIOME_FIELD_SHAPE_BOUND_RADIUS
                + WorldSetting.BIOME_FIELD_SHAPE_MAX_CAPSULE_RADIUS * (patchReach - 1f)
                + WorldSetting.BIOME_PROBABLE_SHAPE_WARP_STRENGTH;
    }

    public static double computeScatterCellSizeBlocks(
            double patchDensity,
            float maxSizeBlocks,
            double shapeReachRadius) {

        double reachBlocks = maxSizeBlocks * shapeReachRadius;

        if (patchDensity <= 0.0)
            return reachBlocks;

        return Math.max(reachBlocks, Math.sqrt(WorldSetting.BIOME_PROBABLE_MAX_CELL_OCCUPANCY / patchDensity));
    }

    public static void computeScatterCoverage(
            long seed,
            ProbableBiomeStruct probableBiomeStruct,
            ScatterLatticeStruct scatterLatticeStruct,
            boolean exclusive,
            ProbablePatchStruct outProbablePatchStruct) {

        outProbablePatchStruct.reset();

        if (probableBiomeStruct.getPatchDensity() <= 0.0) {
            outProbablePatchStruct.setCoverage(probableBiomeStruct.isInverted() ? 1f : 0f);
            return;
        }

        scatterLatticeStruct.configure(probableBiomeStruct.getCellSizeBlocks());

        double cellWidthBlocks = scatterLatticeStruct.getCellWidthBlocks();
        double cellHeightBlocks = scatterLatticeStruct.getCellHeightBlocks();

        double meanPatchesPerCell = probableBiomeStruct.getPatchDensity() * cellWidthBlocks * cellHeightBlocks;
        double emptyCellChance = Math.exp(-meanPatchesPerCell);

        double blockX = scatterLatticeStruct.getQueryX();
        double blockZ = scatterLatticeStruct.getQueryZ();

        double shapeReachRadius = probableBiomeStruct.getShapeReachRadius();
        double maxReachBlocks = probableBiomeStruct.getMaxSizeBlocks() * shapeReachRadius;

        int firstCellX = floorToInt((blockX - maxReachBlocks) / cellWidthBlocks);
        int lastCellX = floorToInt((blockX + maxReachBlocks) / cellWidthBlocks);
        int firstCellZ = floorToInt((blockZ - maxReachBlocks) / cellHeightBlocks);
        int lastCellZ = floorToInt((blockZ + maxReachBlocks) / cellHeightBlocks);

        long scatterSeed = seed ^ RandomUtility.mix64(probableBiomeStruct.getNameSeed());
        ProbableEdgeStruct probableEdgeStruct = probableBiomeStruct.getEdge();

        float uncovered = 1f;
        float bestMembership = 0f;
        float membershipSum = 0f;
        float crestSum = 0f;

        for (int cellZ = firstCellZ; cellZ <= lastCellZ; cellZ++) {
            for (int cellX = firstCellX; cellX <= lastCellX; cellX++) {

                scatterLatticeStruct.resolveCell(cellX, cellZ);

                long draw = drawCell(scatterSeed, scatterLatticeStruct);
                int patchCount = drawPatchCount(draw, meanPatchesPerCell, emptyCellChance);

                for (int patch = 0; patch < patchCount; patch++) {

                    long patchHash = RandomUtility.mix64(draw + patch + 1);
                    double fractionX = drawPatchFraction(patchHash, WorldSetting.BIOME_FIELD_DRAW_CENTER_X);
                    double fractionZ = drawPatchFraction(patchHash, WorldSetting.BIOME_FIELD_DRAW_CENTER_Z);
                    double offsetX = blockX - scatterLatticeStruct.toQueryX(fractionX, fractionZ);
                    double offsetZ = blockZ - scatterLatticeStruct.toQueryZ(fractionX, fractionZ);

                    if (offsetX * offsetX + offsetZ * offsetZ >= maxReachBlocks * maxReachBlocks)
                        continue;

                    double diameter = drawPatchDiameter(probableBiomeStruct, patchHash);

                    double shapeX = scatterLatticeStruct.toCellX(offsetX, offsetZ) / diameter;
                    double shapeZ = scatterLatticeStruct.toCellZ(offsetX, offsetZ) / diameter;

                    if (shapeX * shapeX + shapeZ * shapeZ >= shapeReachRadius * shapeReachRadius)
                        continue;

                    int arms = drawPatchArms(probableBiomeStruct, patchHash);
                    long shapeHash = patchHash ^ WorldSetting.BIOME_PROBABLE_SHAPE_SEED;

                    float shape = computeShapeMetric(shapeHash, arms, shapeX, shapeZ);

                    if (shape >= probableBiomeStruct.getPatchReach())
                        continue;

                    float noise = computeEdgeNoise(shapeHash, shapeX, shapeZ);
                    float edgeMetric = shape - noise * probableEdgeStruct.getRoughness();
                    float sharpness = computeSharpness(shapeHash, probableEdgeStruct, shapeX, shapeZ);
                    float membership = computeOutlineMembership(edgeMetric, probableEdgeStruct, sharpness);

                    if (exclusive && membership > 0f) {
                        membership *= computeExclusiveShare(
                                scatterSeed, probableBiomeStruct, scatterLatticeStruct,
                                meanPatchesPerCell, emptyCellChance,
                                patchHash);
                        scatterLatticeStruct.resolveCell(cellX, cellZ);
                    }

                    if (membership <= 0f)
                        continue;

                    uncovered *= 1f - membership;
                    membershipSum += membership;
                    crestSum += membership * computeCrest(edgeMetric, probableEdgeStruct, sharpness);

                    if (membership > bestMembership) {
                        bestMembership = membership;
                        outProbablePatchStruct.set(
                                0f, patchHash, shape, noise, shapeX, shapeZ,
                                scatterLatticeStruct.toCanonicalX(fractionX, fractionZ),
                                scatterLatticeStruct.toCanonicalZ(fractionX, fractionZ));
                    }
                }
            }
        }

        if (probableBiomeStruct.isInverted()) {
            outProbablePatchStruct.set(uncovered, 0L, WorldSetting.BIOME_PROBABLE_NO_PATCH_SHAPE, 0f, 0.0, 0.0, 0.0,
                    0.0);
            return;
        }

        outProbablePatchStruct.setCoverage(1f - uncovered);

        if (membershipSum > 0f)
            outProbablePatchStruct.setCrest(crestSum / membershipSum);
    }

    public static void computeCenterCoverage(
            ProbableBiomeStruct probableBiomeStruct,
            ProbablePatchStruct hostProbablePatchStruct,
            ProbablePatchStruct outProbablePatchStruct) {

        outProbablePatchStruct.reset();

        if (!hostProbablePatchStruct.hasPatch())
            return;

        long coreHash = RandomUtility.mix64(hostProbablePatchStruct.getPatchHash()
                ^ RandomUtility.mix64(probableBiomeStruct.getNameSeed())
                ^ WorldSetting.BIOME_PROBABLE_CORE_SEED);

        if (RandomUtility.toUnitFloat(coreHash) >= probableBiomeStruct.getChance())
            return;

        float scale = lerp(
                probableBiomeStruct.getMinCoreScale(), probableBiomeStruct.getMaxCoreScale(),
                RandomUtility.toUnitFloat(RandomUtility.mix64(coreHash)));

        ProbableEdgeStruct probableEdgeStruct = probableBiomeStruct.getEdge();
        float coreShape = hostProbablePatchStruct.getPatchShape() / scale;
        double coreX = hostProbablePatchStruct.getPatchX() / scale;
        double coreZ = hostProbablePatchStruct.getPatchZ() / scale;
        float edgeMetric = coreShape - hostProbablePatchStruct.getPatchNoise() * probableEdgeStruct.getRoughness();
        float sharpness = computeSharpness(coreHash, probableEdgeStruct, coreX, coreZ);
        float membership = computeOutlineMembership(edgeMetric, probableEdgeStruct, sharpness);

        if (membership <= 0f)
            return;

        outProbablePatchStruct.set(
                membership, coreHash, coreShape, hostProbablePatchStruct.getPatchNoise(),
                coreX, coreZ, hostProbablePatchStruct.getCenterX(), hostProbablePatchStruct.getCenterZ());
        outProbablePatchStruct.setCrest(computeCrest(edgeMetric, probableEdgeStruct, sharpness));
    }

    private static float computeExclusiveShare(
            long scatterSeed,
            ProbableBiomeStruct probableBiomeStruct,
            ScatterLatticeStruct scatterLatticeStruct,
            double meanPatchesPerCell, double emptyCellChance,
            long patchHash) {

        ProbableEdgeStruct probableEdgeStruct = probableBiomeStruct.getEdge();
        double reachRadius = probableBiomeStruct.getExclusiveReachRadius();
        double maxReachBlocks = probableBiomeStruct.getMaxSizeBlocks() * reachRadius;
        float divideStart = 1f + probableEdgeStruct.getMaxBand();
        double cellWidthBlocks = scatterLatticeStruct.getCellWidthBlocks();
        double cellHeightBlocks = scatterLatticeStruct.getCellHeightBlocks();
        double blockX = scatterLatticeStruct.getQueryX();
        double blockZ = scatterLatticeStruct.getQueryZ();

        int firstCellX = floorToInt((blockX - maxReachBlocks) / cellWidthBlocks);
        int lastCellX = floorToInt((blockX + maxReachBlocks) / cellWidthBlocks);
        int firstCellZ = floorToInt((blockZ - maxReachBlocks) / cellHeightBlocks);
        int lastCellZ = floorToInt((blockZ + maxReachBlocks) / cellHeightBlocks);

        float share = 1f;

        for (int cellZ = firstCellZ; cellZ <= lastCellZ; cellZ++) {
            for (int cellX = firstCellX; cellX <= lastCellX; cellX++) {

                scatterLatticeStruct.resolveCell(cellX, cellZ);

                long draw = drawCell(scatterSeed, scatterLatticeStruct);
                int patchCount = drawPatchCount(draw, meanPatchesPerCell, emptyCellChance);

                for (int patch = 0; patch < patchCount; patch++) {

                    long otherHash = RandomUtility.mix64(draw + patch + 1);

                    if (otherHash >= patchHash)
                        continue;

                    double fractionX = drawPatchFraction(otherHash, WorldSetting.BIOME_FIELD_DRAW_CENTER_X);
                    double fractionZ = drawPatchFraction(otherHash, WorldSetting.BIOME_FIELD_DRAW_CENTER_Z);
                    double offsetX = blockX - scatterLatticeStruct.toQueryX(fractionX, fractionZ);
                    double offsetZ = blockZ - scatterLatticeStruct.toQueryZ(fractionX, fractionZ);

                    if (offsetX * offsetX + offsetZ * offsetZ >= maxReachBlocks * maxReachBlocks)
                        continue;

                    double diameter = drawPatchDiameter(probableBiomeStruct, otherHash);
                    double shapeX = scatterLatticeStruct.toCellX(offsetX, offsetZ) / diameter;
                    double shapeZ = scatterLatticeStruct.toCellZ(offsetX, offsetZ) / diameter;

                    if (shapeX * shapeX + shapeZ * shapeZ >= reachRadius * reachRadius)
                        continue;

                    long shapeHash = otherHash ^ WorldSetting.BIOME_PROBABLE_SHAPE_SEED;
                    float shape = computeShapeMetric(
                            shapeHash, drawPatchArms(probableBiomeStruct, otherHash), shapeX, shapeZ);
                    float edgeMetric = shape
                            - computeEdgeNoise(shapeHash, shapeX, shapeZ) * probableEdgeStruct.getRoughness();

                    share *= CurveUtility.smoothstepClamped((edgeMetric - divideStart)
                            / WorldSetting.BIOME_PROBABLE_EXCLUSIVE_DIVIDE);

                    if (share <= 0f)
                        return 0f;
                }
            }
        }

        return share;
    }

    private static long drawCell(long scatterSeed, ScatterLatticeStruct scatterLatticeStruct) {
        return RandomUtility.mix64(hashCell(scatterSeed, (int) scatterLatticeStruct.getCellKeyX(),
                scatterLatticeStruct.getCellKeyZ()));
    }

    private static long drawPatch(long patchHash, int order) {

        long draw = patchHash;

        for (int i = 0; i < order; i++)
            draw = RandomUtility.mix64(draw);

        return draw;
    }

    private static double drawPatchFraction(long patchHash, int order) {
        return RandomUtility.toUnitFloat(drawPatch(patchHash, order));
    }

    private static double drawPatchDiameter(ProbableBiomeStruct probableBiomeStruct, long patchHash) {
        return probableBiomeStruct.getMinSizeBlocks()
                * Math.exp(probableBiomeStruct.getSizeLogRatio()
                * RandomUtility.toUnitFloat(drawPatch(patchHash, WorldSetting.BIOME_FIELD_DRAW_DIAMETER)));
    }

    private static int drawPatchArms(ProbableBiomeStruct probableBiomeStruct, long patchHash) {
        return drawArms(drawPatch(patchHash, WorldSetting.BIOME_FIELD_DRAW_ARMS), probableBiomeStruct.getMinArms(),
                probableBiomeStruct.getMaxArms());
    }

    private static int drawPatchCount(long draw, double meanPatchesPerCell, double emptyCellChance) {

        float roll = RandomUtility.toUnitFloat(draw);
        double probability = emptyCellChance;
        double cumulative = probability;
        int count = 0;

        while (roll > cumulative && count < WorldSetting.BIOME_PROBABLE_MAX_PATCHES_PER_CELL) {
            count++;
            probability *= meanPatchesPerCell / count;
            cumulative += probability;
        }

        return count;
    }

    private static int drawArms(long draw, int minArms, int maxArms) {

        int range = maxArms - minArms + 1;

        return minArms + Math.min(range - 1, (int) (RandomUtility.toUnitFloat(draw) * range));
    }

    private static float computeOutlineMembership(
            float edgeMetric,
            ProbableEdgeStruct probableEdgeStruct,
            float sharpness) {

        float band = lerp(probableEdgeStruct.getSoftBand(), probableEdgeStruct.getSharpBand(), sharpness);

        return 1f
                - CurveUtility.smoothstepClamped((edgeMetric - (1f - band))
                / (EngineSetting.HALVES_PER_WHOLE_FLOAT * band));
    }

    private static float computeSharpness(long shapeHash, ProbableEdgeStruct probableEdgeStruct, double x, double z) {

        if (!probableEdgeStruct.hasSharpStretches())
            return 0f;

        if (probableEdgeStruct.getSharpShare() >= 1f)
            return 1f;

        double frequency = 1.0 / probableEdgeStruct.getSharpWavelength();
        float noise = PlacementNoiseUtility.sample2(
                shapeHash ^ WorldSetting.BIOME_PROBABLE_EDGE_SHARP_SEED, x * frequency, z * frequency);
        float threshold = (1f - EngineSetting.HALVES_PER_WHOLE_FLOAT * probableEdgeStruct.getSharpShare())
                * WorldSetting.BIOME_PROBABLE_EDGE_SHARP_SPAN;

        return CurveUtility.smoothstepClamped((noise - threshold) / WorldSetting.BIOME_PROBABLE_EDGE_SHARP_FADE
                + EngineSetting.CELL_CENTER_OFFSET);
    }

    private static float computeCrest(float edgeMetric, ProbableEdgeStruct probableEdgeStruct, float sharpness) {
        return 1f
                - (1f - CurveUtility.smoothstepClamped(1f - edgeMetric))
                * (1f - sharpness * probableEdgeStruct.getSharpRise());
    }

    // Patch Shape \\

    private static float computeShapeMetric(long shapeHash, int arms, double x, double z) {

        long warpSeed = shapeHash ^ WorldSetting.BIOME_PROBABLE_SHAPE_WARP_SEED;
        double warpX = x * WorldSetting.BIOME_PROBABLE_SHAPE_WARP_FREQUENCY;
        double warpZ = z * WorldSetting.BIOME_PROBABLE_SHAPE_WARP_FREQUENCY;

        double warpedX = x + PlacementNoiseUtility.sample2(warpSeed, warpX, warpZ)
                * WorldSetting.BIOME_PROBABLE_SHAPE_WARP_STRENGTH;
        double warpedZ = z
                + PlacementNoiseUtility.sample2(warpSeed ^ EngineSetting.HASH_FINALIZER_MULTIPLIER_1, warpX, warpZ)
                * WorldSetting.BIOME_PROBABLE_SHAPE_WARP_STRENGTH;

        return computeSkeletonMetric(shapeHash, arms, warpedX, warpedZ);
    }

    private static float computeEdgeNoise(long shapeHash, double x, double z) {

        long noiseSeed = shapeHash ^ WorldSetting.BIOME_PROBABLE_EDGE_NOISE_SEED;

        float broad = PlacementNoiseUtility.sample2(
                noiseSeed,
                x * WorldSetting.BIOME_PROBABLE_EDGE_NOISE_FREQUENCY,
                z * WorldSetting.BIOME_PROBABLE_EDGE_NOISE_FREQUENCY);

        float detail = PlacementNoiseUtility.sample2(
                noiseSeed ^ EngineSetting.HASH_FINALIZER_MULTIPLIER_2,
                x * WorldSetting.BIOME_PROBABLE_EDGE_DETAIL_FREQUENCY,
                z * WorldSetting.BIOME_PROBABLE_EDGE_DETAIL_FREQUENCY);

        return (broad + detail * WorldSetting.BIOME_PROBABLE_EDGE_DETAIL_WEIGHT)
                / (1f + WorldSetting.BIOME_PROBABLE_EDGE_DETAIL_WEIGHT);
    }

    private static float computeSkeletonMetric(long shapeHash, int arms, double x, double z) {

        long draw = RandomUtility.mix64(shapeHash);
        float bodyRadius = lerp(
                WorldSetting.BIOME_PROBABLE_SHAPE_BODY_MIN_RADIUS,
                WorldSetting.BIOME_PROBABLE_SHAPE_BODY_MAX_RADIUS,
                RandomUtility.toUnitFloat(draw));

        float metric = (float) (Math.sqrt(x * x + z * z) / bodyRadius);

        double armStartX = 0.0;
        double armStartZ = 0.0;
        double armDirectionX = 0.0;
        double armDirectionZ = 0.0;
        double armLength = 0.0;
        float armStartRadius = bodyRadius;
        float armEndRadius = bodyRadius;

        for (int arm = 0; arm < arms; arm++) {

            draw = RandomUtility.mix64(draw);

            float mode = RandomUtility.toUnitFloat(draw);

            draw = RandomUtility.mix64(draw);

            double randomX = RandomUtility.toUnitFloat(draw) * EngineSetting.HALVES_PER_WHOLE_DOUBLE - 1.0;

            draw = RandomUtility.mix64(draw);

            double randomZ = RandomUtility.toUnitFloat(draw) * EngineSetting.HALVES_PER_WHOLE_DOUBLE - 1.0;

            draw = RandomUtility.mix64(draw);

            float position = RandomUtility.toUnitFloat(draw);

            double startX;
            double startZ;
            double directionX;
            double directionZ;
            float attachRadius;

            if (arm == 0 || mode < WorldSetting.BIOME_PROBABLE_SHAPE_ARM_CENTER_CHANCE) {

                startX = 0.0;
                startZ = 0.0;
                directionX = randomX;
                directionZ = randomZ;
                attachRadius = bodyRadius;
            } else if (mode < WorldSetting.BIOME_PROBABLE_SHAPE_ARM_CENTER_CHANCE
                    + WorldSetting.BIOME_PROBABLE_SHAPE_ARM_CONTINUE_CHANCE) {

                double bend = randomX * WorldSetting.BIOME_PROBABLE_SHAPE_ARM_MAX_BEND;

                startX = armStartX + armDirectionX * armLength;
                startZ = armStartZ + armDirectionZ * armLength;
                directionX = armDirectionX - armDirectionZ * bend;
                directionZ = armDirectionZ + armDirectionX * bend;
                attachRadius = armEndRadius;
            } else if (mode < WorldSetting.BIOME_PROBABLE_SHAPE_ARM_CENTER_CHANCE
                    + WorldSetting.BIOME_PROBABLE_SHAPE_ARM_CONTINUE_CHANCE
                    + WorldSetting.BIOME_PROBABLE_SHAPE_ARM_BRANCH_CHANCE) {

                float along = lerp(WorldSetting.BIOME_PROBABLE_SHAPE_ARM_BRANCH_MIN_POSITION, 1f, position);
                double side = randomZ < 0.0 ? -1.0 : 1.0;

                startX = armStartX + armDirectionX * armLength * along;
                startZ = armStartZ + armDirectionZ * armLength * along;
                directionX = -armDirectionZ * side;
                directionZ = armDirectionX * side;
                attachRadius = lerp(armStartRadius, armEndRadius, along);
            } else {

                startX = armStartX;
                startZ = armStartZ;
                directionX = -armDirectionX;
                directionZ = -armDirectionZ;
                attachRadius = armStartRadius;
            }

            double directionLength = Math.sqrt(directionX * directionX + directionZ * directionZ);

            if (directionLength <= 0.0)
                continue;

            directionX /= directionLength;
            directionZ /= directionLength;

            draw = RandomUtility.mix64(draw);

            float startRadius = Math.min(attachRadius, lerp(
                    WorldSetting.BIOME_PROBABLE_SHAPE_ARM_MIN_RADIUS,
                    WorldSetting.BIOME_PROBABLE_SHAPE_ARM_MAX_RADIUS,
                    RandomUtility.toUnitFloat(draw)));

            draw = RandomUtility.mix64(draw);

            float endRadius = startRadius * lerp(
                    WorldSetting.BIOME_PROBABLE_SHAPE_ARM_MIN_TAPER,
                    WorldSetting.BIOME_PROBABLE_SHAPE_ARM_MAX_TAPER,
                    RandomUtility.toUnitFloat(draw));

            draw = RandomUtility.mix64(draw);

            double length = fitArmLength(
                    startX, startZ, directionX, directionZ,
                    lerp(WorldSetting.BIOME_PROBABLE_SHAPE_ARM_MIN_LENGTH,
                            WorldSetting.BIOME_PROBABLE_SHAPE_ARM_MAX_LENGTH,
                            RandomUtility.toUnitFloat(draw)),
                    Math.max(startRadius, endRadius));

            metric = Math.min(metric, computeCapsuleMetric(
                    x, z, startX, startZ, directionX, directionZ, length, startRadius, endRadius));

            armStartX = startX;
            armStartZ = startZ;
            armDirectionX = directionX;
            armDirectionZ = directionZ;
            armLength = length;
            armStartRadius = startRadius;
            armEndRadius = endRadius;
        }

        return metric;
    }

    private static double fitArmLength(
            double startX, double startZ,
            double directionX, double directionZ,
            double length,
            float radius) {

        double boundRadius = WorldSetting.BIOME_FIELD_SHAPE_BOUND_RADIUS - radius;
        double along = startX * directionX + startZ * directionZ;
        double discriminant = along * along - (startX * startX + startZ * startZ - boundRadius * boundRadius);

        if (boundRadius <= 0.0 || discriminant < 0.0)
            return 0.0;

        return Math.max(0.0, Math.min(length, Math.sqrt(discriminant) - along));
    }

    private static float computeCapsuleMetric(
            double x, double z,
            double startX, double startZ,
            double directionX, double directionZ,
            double length,
            float startRadius,
            float endRadius) {

        double offsetX = x - startX;
        double offsetZ = z - startZ;
        double t = length > 0.0
                ? Math.max(0.0, Math.min(1.0, (offsetX * directionX + offsetZ * directionZ) / length))
                : 0.0;

        double nearestX = offsetX - directionX * length * t;
        double nearestZ = offsetZ - directionZ * length * t;

        return (float) (Math.sqrt(nearestX * nearestX + nearestZ * nearestZ)
                / lerp(startRadius, endRadius, (float) t));
    }

    private static float[] measureShapeAreas() {

        int resolution = WorldSetting.BIOME_PROBABLE_SHAPE_AREA_RESOLUTION;
        int samples = WorldSetting.BIOME_PROBABLE_SHAPE_AREA_SAMPLES;
        double step = EngineSetting.HALVES_PER_WHOLE_DOUBLE * WorldSetting.BIOME_FIELD_SHAPE_EXTENT_RADIUS / resolution;

        float[] areas = new float[WorldSetting.BIOME_PROBABLE_SHAPE_MAX_ARMS + 1];

        for (int arms = 0; arms < areas.length; arms++) {

            int inside = 0;

            for (int sample = 0; sample < samples; sample++) {

                long shapeHash = RandomUtility.mix64(sample ^ WorldSetting.BIOME_PROBABLE_SHAPE_SEED);

                for (int row = 0; row < resolution; row++)
                    for (int column = 0; column < resolution; column++)
                        if (computeShapeMetric(
                                shapeHash, arms,
                                (column + EngineSetting.CELL_CENTER_OFFSET_DOUBLE) * step
                                - WorldSetting.BIOME_FIELD_SHAPE_EXTENT_RADIUS,
                                (row + EngineSetting.CELL_CENTER_OFFSET_DOUBLE) * step
                                - WorldSetting.BIOME_FIELD_SHAPE_EXTENT_RADIUS) < 1f)
                            inside++;
            }

            areas[arms] = (float) (inside * step * step / samples);
        }

        return areas;
    }

    // Shore Buffer \\

    public static float computeShoreBufferFraction(float oceanWeight) {
        return CurveUtility.smoothstepClamped(oceanWeight / WorldSetting.BIOME_SHORE_BUFFER_FULL_OCEAN_SHARE);
    }

    // Hashing \\

    public static long hashCell(long seed, int cellX, int cellZ) {
        return seed
                ^ (cellX * EngineSetting.HASH_FINALIZER_MULTIPLIER_1)
                ^ (cellZ * EngineSetting.HASH_FINALIZER_MULTIPLIER_2);
    }

    public static float hash01(long value) {
        return RandomUtility.toUnitFloat(RandomUtility.mix64(value));
    }

    // Math \\

    private static float contrast(float t) {
        return CurveUtility.smoothstepClamped((t - EngineSetting.HALF) / WorldSetting.BIOME_BLEND_BAND_PIXELS
                + EngineSetting.CELL_CENTER_OFFSET);
    }

    private static float lerp(float from, float to, float t) {
        return from + (to - from) * t;
    }

    private static int floorToInt(double value) {

        int truncated = (int) value;

        return value < truncated ? truncated - 1 : truncated;
    }

    private static int wrapIndex(int value, int range) {

        int wrapped = value % range;

        return wrapped < 0 ? wrapped + range : wrapped;
    }
}