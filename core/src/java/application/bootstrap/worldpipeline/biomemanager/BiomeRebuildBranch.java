package application.bootstrap.worldpipeline.biomemanager;

import application.bootstrap.contentpipeline.contentmanager.ContentManager;
import application.bootstrap.namingpipeline.namingmanager.NamingManager;
import application.bootstrap.weatherpipeline.seasonmanager.SeasonManager;
import application.bootstrap.weatherpipeline.weathermanager.WeatherManager;
import application.bootstrap.worldpipeline.WorldSetting;
import application.bootstrap.worldpipeline.architecturemanager.ArchitectureManager;
import application.bootstrap.worldpipeline.biome.BiomeCaveBiomeStruct;
import application.bootstrap.worldpipeline.biome.BiomeCoveringStruct;
import application.bootstrap.worldpipeline.biome.BiomeData;
import application.bootstrap.worldpipeline.biome.BiomeHandle;
import application.bootstrap.worldpipeline.biome.BiomeTreeStruct;
import application.bootstrap.worldpipeline.biome.BiomeVeinStruct;
import application.bootstrap.worldpipeline.biome.ProbableBiomeStruct;
import application.bootstrap.worldpipeline.blockmanager.BlockManager;
import application.bootstrap.worldpipeline.cavebiomemanager.CaveBiomeManager;
import application.bootstrap.worldpipeline.covering.CoveringHandle;
import application.bootstrap.worldpipeline.coveringmanager.CoveringManager;
import application.bootstrap.worldpipeline.treemanager.TreeManager;
import engine.root.BranchPackage;
import engine.root.UtilityPackage.InternalException;
import engine.util.arpg.ArpgObjectStruct;
import it.unimi.dsi.fastutil.objects.ObjectArrayList;

class BiomeRebuildBranch extends BranchPackage {

    /*
     * Builds the handle for a live biome edit and proves it can go live before anything changes. Once the boot loaders
     * are released nothing can be loaded on demand, so every naming, biome, block, covering, content, weather, season,
     * tree, cave biome and architecture it names must already be registered, and every covering must host the ground it
     * is laid on; its variants must not belong to another parent or chain back into it; and the last biome painted on
     * the world map must keep its color. A biome keeps the ID its name was first registered under. Every refusal is a
     * catchable InternalException.
     */

    // Internal
    private BiomeManager biomeManager;
    private BlockManager blockManager;
    private CoveringManager coveringManager;
    private ContentManager contentManager;
    private WeatherManager weatherManager;
    private SeasonManager seasonManager;
    private TreeManager treeManager;
    private ArchitectureManager architectureManager;
    private CaveBiomeManager caveBiomeManager;
    private NamingManager namingManager;

    // Internal \\

    @Override
    protected void get() {

        this.biomeManager = get(BiomeManager.class);
        this.blockManager = get(BlockManager.class);
        this.coveringManager = get(CoveringManager.class);
        this.contentManager = get(ContentManager.class);
        this.weatherManager = get(WeatherManager.class);
        this.seasonManager = get(SeasonManager.class);
        this.treeManager = get(TreeManager.class);
        this.architectureManager = get(ArchitectureManager.class);
        this.caveBiomeManager = get(CaveBiomeManager.class);
        this.namingManager = get(NamingManager.class);
    }

    // Build \\

    BiomeHandle build(String biomeName, ArpgObjectStruct biomeArpg) {

        BiomeData biomeData = BiomeArpgUtility.parse(
                biomeName, biomeManager.registerBiomeName(biomeName), biomeArpg);

        validateNamings(biomeData);
        validateVariants(biomeData);
        validateBlocks(biomeData);
        validateCoverings(biomeData);
        validateVeins(biomeData);
        validateWeathers(biomeData);
        validateTrees(biomeData);
        validateCaveBiomes(biomeData);
        validateArchitectures(biomeData);
        validateMapColor(biomeData);

        BiomeHandle biomeHandle = create(BiomeHandle.class);

        biomeHandle.constructor(biomeData);

        return biomeHandle;
    }

    // Validation \\

    private void validateNamings(BiomeData biomeData) {

        String owner = WorldSetting.BIOME_NAMING_OWNER + biomeData.getBiomeName();

        namingManager.requireNaming(owner, biomeData.getPlaceNamingName(), false);
        namingManager.requireNaming(owner, biomeData.getTongueName(), true);
    }

    private void validateVariants(BiomeData biomeData) {

        String biomeName = biomeData.getBiomeName();
        ObjectArrayList<ProbableBiomeStruct> probableBiomes = biomeData.getProbableBiomes();

        for (int i = 0; i < probableBiomes.size(); i++) {

            String variantName = probableBiomes.get(i).getBiomeName();
            String parentName = biomeManager.getVariantParentName(variantName);

            requireBiome(biomeName, variantName, WorldSetting.BIOME_KEY_PROBABLE_BIOMES);

            if (parentName != null && !parentName.equals(biomeName))
                throwException("Biome \"" + biomeName + "\" lists \"" + variantName
                        + "\" in \"probable_biomes\", which already belongs "
                        + "to \"" + parentName + "\".");

            if (biomeManager.isChainedBeneath(biomeName, variantName))
                throwException("Biome \"" + biomeName + "\" lists \"" + variantName
                        + "\" in \"probable_biomes\", but is already chained "
                        + "beneath it — a probable biome chain cannot loop back on itself.");
        }

        if (biomeData.getBeachBiomeName() != null)
            requireBiome(biomeName, biomeData.getBeachBiomeName(), WorldSetting.BIOME_KEY_BEACH_BIOME);
    }

    private void validateBlocks(BiomeData biomeData) {

        requireBlock(biomeData.getBiomeName(), biomeData.getSurfaceBlockName(), WorldSetting.BIOME_KEY_SURFACE_BLOCK);
        requireBlock(biomeData.getBiomeName(), biomeData.getSubsurfaceBlockName(),
                WorldSetting.BIOME_KEY_SUBSURFACE_BLOCK);
        requireBlock(biomeData.getBiomeName(), biomeData.getUnderwaterBlockName(),
                WorldSetting.BIOME_KEY_UNDERWATER_BLOCK);
        requireBlock(biomeData.getBiomeName(), biomeData.getRockBlockName(), WorldSetting.BIOME_KEY_ROCK_BLOCK);
    }

    private void validateCoverings(BiomeData biomeData) {

        requireCovering(
                biomeData, biomeData.getSurfaceCovering(), biomeData.getSurfaceBlockName(),
                WorldSetting.BIOME_KEY_SURFACE_COVERING);
        requireCovering(
                biomeData, biomeData.getRockCovering(), biomeData.getRockBlockName(),
                WorldSetting.BIOME_KEY_ROCK_COVERING);
        requireCovering(
                biomeData, biomeData.getUnderwaterCovering(), biomeData.getUnderwaterBlockName(),
                WorldSetting.BIOME_KEY_UNDERWATER_COVERING);
    }

    private void validateVeins(BiomeData biomeData) {

        ObjectArrayList<BiomeVeinStruct> veins = biomeData.getVeins();

        for (int i = 0; i < veins.size(); i++)
            if (!contentManager.hasContent(veins.get(i).getContentName()))
                throwException("Biome \"" + biomeData.getBiomeName() + "\" \"veins\" names unknown content \""
                        + veins.get(i).getContentName() + "\".");
    }

    private void validateWeathers(BiomeData biomeData) {

        String biomeName = biomeData.getBiomeName();
        ObjectArrayList<String> seasonNames = biomeData.getSeasonNames();

        for (int i = 0; i < seasonNames.size(); i++) {

            String seasonName = seasonNames.get(i);
            ObjectArrayList<String> weatherNames = biomeData.getWeatherNamesForSeason(seasonName);

            if (!seasonManager.hasSeason(seasonName))
                throwException("Biome \"" + biomeName + "\" \"weathers\" names unknown season \"" + seasonName + "\".");

            for (int j = 0; j < weatherNames.size(); j++)
                if (!weatherManager.hasWeather(weatherNames.get(j)))
                    throwException("Biome \"" + biomeName + "\" \"weathers\" names unknown weather \""
                            + weatherNames.get(j) + "\".");
        }
    }

    private void validateTrees(BiomeData biomeData) {

        ObjectArrayList<BiomeTreeStruct> trees = biomeData.getTrees();

        for (int i = 0; i < trees.size(); i++)
            if (!treeManager.hasTree(trees.get(i).getTreeName()))
                throwException("Biome \"" + biomeData.getBiomeName() + "\" \"trees\" names unknown tree \""
                        + trees.get(i).getTreeName() + "\".");
    }

    private void validateCaveBiomes(BiomeData biomeData) {

        ObjectArrayList<BiomeCaveBiomeStruct> caveBiomes = biomeData.getCaveBiomes();

        for (int i = 0; i < caveBiomes.size(); i++)
            if (!caveBiomeManager.hasCaveBiome(caveBiomes.get(i).getCaveBiomeName()))
                throwException("Biome \"" + biomeData.getBiomeName() + "\" \"cave_biomes\" names unknown cave biome \""
                        + caveBiomes.get(i).getCaveBiomeName() + "\".");
    }

    private void validateArchitectures(BiomeData biomeData) {

        ObjectArrayList<String> architectureNames = biomeData.getArchitectureNames();

        for (int i = 0; i < architectureNames.size(); i++)
            if (!architectureManager.hasArchitecture(architectureNames.get(i)))
                throwException("Biome \"" + biomeData.getBiomeName()
                        + "\" \"architectures\" names unknown architecture \""
                        + architectureNames.get(i) + "\".");
    }

    private void validateMapColor(BiomeData biomeData) {
        if (biomeData.getMapColor() == WorldSetting.BIOME_MAP_COLOR_UNDEFINED
                && biomeManager.isLastPaintedBiome(biomeData.getBiomeName()))
            throwException("Biome \"" + biomeData.getBiomeName()
                    + "\" is the last biome painted on the world map and must keep its "
                    + "\"map_color\".");
    }

    // Utility \\

    private void requireBiome(String biomeName, String referencedName, String field) {
        if (!biomeManager.hasBiome(referencedName))
            throwException("Biome \"" + biomeName + "\" \"" + field + "\" names unknown biome \"" + referencedName
                    + "\".");
    }

    private void requireBlock(String biomeName, String blockName, String field) {
        if (!blockManager.hasBlock(blockName))
            throwException("Biome \"" + biomeName + "\" \"" + field + "\" names unknown block \"" + blockName + "\".");
    }

    private void requireCovering(
            BiomeData biomeData,
            BiomeCoveringStruct biomeCoveringStruct,
            String blockName,
            String field) {

        if (biomeCoveringStruct == null)
            return;

        String biomeName = biomeData.getBiomeName();
        CoveringHandle coveringHandle = coveringManager.findCoveringHandle(biomeCoveringStruct.getCoveringName());

        if (coveringHandle == null)
            throwException("Biome \"" + biomeName + "\" \"" + field + "\" names unknown covering \""
                    + biomeCoveringStruct.getCoveringName() + "\".");

        if (!coveringHandle.canHost(blockManager.getBlockHandleFromBlockName(blockName).getBlockID()))
            throwException("Biome \"" + biomeName + "\" \"" + field + "\" lays \""
                    + biomeCoveringStruct.getCoveringName() + "\" over \"" + blockName
                    + "\", which it does not name among its \"hosts\".");
    }
}
