package application.bootstrap.worldpipeline.biome;

import application.bootstrap.worldpipeline.WorldSetting;
import application.bootstrap.worldpipeline.util.BiomeFieldUtility;
import engine.root.StructPackage;
import engine.util.registry.RegistryUtility;

public class ProbableBiomeStruct extends StructPackage {

    /*
     * One biome chained into a parent: its placement, chance, patch size and
     * arm ranges, core scales when centered, and the edge its patches meet the
     * parent with, which sets how far beyond its outline a patch reaches.
     * Coverage is the part of what
     * earlier entries leave that keeps the chance a share of the whole; past
     * the inverted coverage the biome becomes the ground and its patches the
     * parent's pockets. Scatter density and cell size are resolved once here,
     * and the patches are salted by the biome's name seed, so they fall in the
     * same place whatever order biomes load in.
     */

    private final String biomeName;
    private final int nameSeed;
    private final ProbableBiomePlacement placement;
    private final float chance;
    private final float coverage;
    private final float minSizeBlocks;
    private final float maxSizeBlocks;
    private final int minArms;
    private final int maxArms;
    private final float minCoreScale;
    private final float maxCoreScale;
    private final ProbableEdgeStruct probableEdgeStruct;

    private final double sizeLogRatio;
    private final boolean inverted;
    private final double patchDensity;
    private final float patchReach;
    private final double shapeReachRadius;
    private final double exclusiveReachRadius;
    private final double cellSizeBlocks;

    public ProbableBiomeStruct(
            String biomeName,
            ProbableBiomePlacement placement,
            float chance,
            float coverage,
            float minSizeBlocks,
            float maxSizeBlocks,
            int minArms,
            int maxArms,
            float minCoreScale,
            float maxCoreScale,
            ProbableEdgeStruct probableEdgeStruct) {

        this.biomeName = biomeName;
        this.nameSeed = RegistryUtility.toNameSeed(biomeName);
        this.placement = placement;
        this.chance = chance;
        this.coverage = coverage;
        this.minSizeBlocks = minSizeBlocks;
        this.maxSizeBlocks = maxSizeBlocks;
        this.minArms = minArms;
        this.maxArms = maxArms;
        this.minCoreScale = minCoreScale;
        this.maxCoreScale = maxCoreScale;
        this.probableEdgeStruct = probableEdgeStruct;

        this.sizeLogRatio = Math.log((double) maxSizeBlocks / minSizeBlocks);
        this.inverted = coverage > WorldSetting.BIOME_PROBABLE_INVERTED_COVERAGE;

        double meanPatchAreaBlocks = BiomeFieldUtility.computeMeanPatchAreaBlocks(
                minSizeBlocks, maxSizeBlocks, minArms, maxArms);

        this.patchDensity = BiomeFieldUtility.computePatchDensity(
                inverted ? 1f - coverage : coverage, meanPatchAreaBlocks);
        this.patchReach = BiomeFieldUtility.computePatchReach(probableEdgeStruct);
        this.shapeReachRadius = BiomeFieldUtility.computeShapeReachRadius(patchReach);
        this.exclusiveReachRadius = BiomeFieldUtility.computeShapeReachRadius(
                patchReach + WorldSetting.BIOME_PROBABLE_EXCLUSIVE_DIVIDE);
        this.cellSizeBlocks = BiomeFieldUtility.computeScatterCellSizeBlocks(
                patchDensity, maxSizeBlocks, shapeReachRadius);
    }

    public String getBiomeName() {
        return biomeName;
    }

    public int getNameSeed() {
        return nameSeed;
    }

    public ProbableBiomePlacement getPlacement() {
        return placement;
    }

    public boolean isCentered() {
        return placement == ProbableBiomePlacement.CENTER;
    }

    public float getChance() {
        return chance;
    }

    public float getCoverage() {
        return coverage;
    }

    public float getMinSizeBlocks() {
        return minSizeBlocks;
    }

    public float getMaxSizeBlocks() {
        return maxSizeBlocks;
    }

    public int getMinArms() {
        return minArms;
    }

    public int getMaxArms() {
        return maxArms;
    }

    public float getMinCoreScale() {
        return minCoreScale;
    }

    public float getMaxCoreScale() {
        return maxCoreScale;
    }

    public ProbableEdgeStruct getEdge() {
        return probableEdgeStruct;
    }

    public double getSizeLogRatio() {
        return sizeLogRatio;
    }

    public boolean isInverted() {
        return inverted;
    }

    public double getPatchDensity() {
        return patchDensity;
    }

    public float getPatchReach() {
        return patchReach;
    }

    public double getShapeReachRadius() {
        return shapeReachRadius;
    }

    public double getExclusiveReachRadius() {
        return exclusiveReachRadius;
    }

    public double getCellSizeBlocks() {
        return cellSizeBlocks;
    }
}
