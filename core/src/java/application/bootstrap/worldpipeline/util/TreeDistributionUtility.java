package application.bootstrap.worldpipeline.util;

import application.bootstrap.worldpipeline.WorldSetting;
import application.bootstrap.worldpipeline.biome.BiomeTreeStruct;
import application.bootstrap.worldpipeline.tree.TreeDistribution;
import application.bootstrap.worldpipeline.tree.TreeHandle;
import application.bootstrap.worldpipeline.world.SurfacePointStruct;
import engine.root.EngineSetting;
import engine.root.EngineUtility;
import engine.util.mathematics.extras.NoiseUtility;

public final class TreeDistributionUtility extends EngineUtility {

    /*
     * How a biome's kinds of tree spread across its ground, as the one
     * definition both ends of the world read: placement, which rolls every
     * tree a chunk holds, and distant terrain, which only needs the woods they
     * add up to. A field kind keeps its trees inside the patches of a slow
     * noise; every kind covers a share of the ground set by its spacing, its
     * chance and the size of its groves, against the crown a typical wild tree
     * of it spreads — its middle mature height at its middle wild age — and
     * every wild tree keeps room around its root by that same crown.
     */

    // Patch \\

    public static boolean isInPatch(
            long worldSeed,
            BiomeTreeStruct biomeTreeStruct,
            SurfacePointStruct surfacePointStruct) {

        long seed = worldSeed ^ WorldSetting.TREE_PATCH_SALT ^ biomeTreeStruct.getNameSeed();
        double wavelength = biomeTreeStruct.getPatchWavelengthBlocks();
        float noise = surfacePointStruct.isGlobe()
                ? NoiseUtility.noise3_Fallback(
                        seed, surfacePointStruct.getNoiseX() / wavelength, surfacePointStruct.getNoiseY() / wavelength,
                        surfacePointStruct.getNoiseZ() / wavelength)
                : NoiseUtility.noise2(seed, surfacePointStruct.getX() / wavelength,
                surfacePointStruct.getZ() / wavelength);

        return (noise + 1f) * EngineSetting.HALF < biomeTreeStruct.getPatchCoverage();
    }

    // Coverage \\

    public static float resolveCoverage(
            long worldSeed,
            BiomeTreeStruct biomeTreeStruct,
            TreeHandle treeHandle,
            SurfacePointStruct surfacePointStruct) {

        if (biomeTreeStruct.getDistribution() == TreeDistribution.FIELD
                && !isInPatch(worldSeed, biomeTreeStruct, surfacePointStruct))
            return 0f;

        float trees = biomeTreeStruct.getDistribution() == TreeDistribution.CLUSTERED
                ? biomeTreeStruct.getChance()
                * (biomeTreeStruct.getMinClusterTrees() + biomeTreeStruct.getMaxClusterTrees()) * EngineSetting.HALF
                : biomeTreeStruct.getChance();
        float radius = resolveTypicalCrownRadius(treeHandle);
        float spacing = biomeTreeStruct.getSpacingBlocks();

        return Math.min(1f, trees * (float) Math.PI * radius * radius / (spacing * spacing));
    }

    // Clearance \\

    public static float resolveClearance(TreeHandle treeHandle) {

        float matureHeight = resolveTypicalMatureHeight(treeHandle);
        float scale = TreeShapeUtility.resolveScale(matureHeight, resolveTypicalAge(treeHandle));
        float trunk = (treeHandle.getTrunk().getRadiusBlocks() + treeHandle.getTrunk().getStemSpreadBlocks()) * scale
                + WorldSetting.TREE_CLEARANCE_TRUNK_MARGIN_BLOCKS;

        return Math.max(trunk, resolveTypicalCrownRadius(treeHandle) * WorldSetting.TREE_CLEARANCE_CROWN_SHARE);
    }

    // Typical Tree \\

    public static float resolveTypicalHeight(TreeHandle treeHandle) {

        float matureHeight = resolveTypicalMatureHeight(treeHandle);
        float scale = TreeShapeUtility.resolveScale(matureHeight, resolveTypicalAge(treeHandle));

        return (matureHeight + treeHandle.getLeaves().getRadiusBlocks()) * scale;
    }

    private static float resolveTypicalCrownRadius(TreeHandle treeHandle) {

        float matureHeight = resolveTypicalMatureHeight(treeHandle);
        float scale = TreeShapeUtility.resolveScale(matureHeight, resolveTypicalAge(treeHandle));

        return TreeShapeUtility.resolveCrownRadius(treeHandle, matureHeight, scale);
    }

    private static float resolveTypicalMatureHeight(TreeHandle treeHandle) {
        return (treeHandle.getTrunk().getMinHeightBlocks() + treeHandle.getTrunk().getMaxHeightBlocks())
                * EngineSetting.HALF;
    }

    private static float resolveTypicalAge(TreeHandle treeHandle) {
        return (treeHandle.getGrowth().getWildMinAge() + treeHandle.getGrowth().getWildMaxAge()) * EngineSetting.HALF;
    }
}
