package application.bootstrap.worldpipeline.macrostreammanager;

import application.bootstrap.worldpipeline.WorldSetting;
import application.bootstrap.worldpipeline.biome.BiomeHandle;
import application.bootstrap.worldpipeline.biome.BiomeTreeStruct;
import application.bootstrap.worldpipeline.tree.TreeHandle;
import application.bootstrap.worldpipeline.treemanager.TreeManager;
import application.bootstrap.worldpipeline.util.BiomeFieldUtility;
import application.bootstrap.worldpipeline.util.TreeDistributionUtility;
import application.bootstrap.worldpipeline.world.WorldHandle;
import application.bootstrap.worldpipeline.worldgenerationmanager.TerrainSurfaceSampleStruct;
import engine.graphics.color.PackedColorUtility;
import engine.root.BranchPackage;
import engine.root.EngineSetting;
import it.unimi.dsi.fastutil.objects.ObjectArrayList;

public class MacroCanopyBranch extends BranchPackage {

    /*
     * Async — the woods the farthest macro terrain shows, on tiles sampled
     * too coarsely to stand their trees in one by one, judged per lattice
     * point without placing or growing a single tree. Every kind of tree the
     * point's biome grows covers a share of its ground, as tree placement
     * would spread it; where they cover enough of it together, a canopy
     * stands over the ground as high as their typical wild trees, jittered a
     * little from point to point so its top is ragged, in the colors their
     * leaves show from afar. Open sea and still water carry none.
     */

    // Internal
    private TreeManager treeManager;

    // Internal \\

    @Override
    protected void get() {
        this.treeManager = get(TreeManager.class);
    }

    // Sample \\

    // Worker
    void sampleCanopy(
            MacroBuildAsyncContainer macroBuildAsyncContainer,
            WorldHandle worldHandle,
            int index,
            double x,
            double z) {

        macroBuildAsyncContainer.canopyHeights[index] = 0f;

        TerrainSurfaceSampleStruct terrainSurfaceSampleStruct = macroBuildAsyncContainer.terrainSurfaceSampleStruct;

        if (terrainSurfaceSampleStruct.isOpenWater() || terrainSurfaceSampleStruct.isLakeWater())
            return;

        BiomeHandle biomeHandle = terrainSurfaceSampleStruct.getBlend().getDominantBiome();

        if (biomeHandle == null)
            return;

        ObjectArrayList<BiomeTreeStruct> kinds = biomeHandle.getTrees();
        float coverage = 0f;
        float height = 0f;
        float red = 0f;
        float green = 0f;
        float blue = 0f;

        for (int k = 0; k < kinds.size(); k++) {

            BiomeTreeStruct biomeTreeStruct = kinds.get(k);
            TreeHandle treeHandle = treeManager.findTreeHandle(biomeTreeStruct.getTreeName());

            if (treeHandle == null)
                continue;

            float share = TreeDistributionUtility.resolveCoverage(
                    worldHandle.getSeed(), biomeTreeStruct, treeHandle, terrainSurfaceSampleStruct.getPoint());

            if (share <= 0f)
                continue;

            int albedo = treeHandle.getPartAlbedos()[WorldSetting.TREE_PART_LEAF];

            coverage += share;
            height += share * TreeDistributionUtility.resolveTypicalHeight(treeHandle);
            red += share * PackedColorUtility.red(albedo);
            green += share * PackedColorUtility.green(albedo);
            blue += share * PackedColorUtility.blue(albedo);
        }

        if (coverage < WorldSetting.TREE_CANOPY_MIN_COVERAGE)
            return;

        float roll = BiomeFieldUtility.hash01(BiomeFieldUtility.hashCell(
                worldHandle.getSeed() ^ WorldSetting.TREE_CANOPY_SALT, (int) Math.floor(x), (int) Math.floor(z)));
        int topColor = PackedColorUtility.pack(red / coverage, green / coverage, blue / coverage);

        macroBuildAsyncContainer.canopyHeights[index] = height / coverage
                * (1f + WorldSetting.TREE_CANOPY_JITTER * (roll * EngineSetting.SIGNED_UNIT_SPAN - 1f));
        macroBuildAsyncContainer.canopyTopColors[index] = topColor;
        macroBuildAsyncContainer.canopySideColors[index] =
                PackedColorUtility.scale(topColor, WorldSetting.TREE_CANOPY_SIDE_SHADE);
        macroBuildAsyncContainer.canopyCount++;
    }
}
