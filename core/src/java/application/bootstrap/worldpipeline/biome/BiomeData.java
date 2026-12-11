package application.bootstrap.worldpipeline.biome;

import engine.graphics.color.Color;
import engine.root.DataPackage;
import engine.root.EngineSetting;
import engine.util.mathematics.extras.LinearSpline;
import it.unimi.dsi.fastutil.floats.FloatArrayList;
import it.unimi.dsi.fastutil.objects.Object2ObjectOpenHashMap;
import it.unimi.dsi.fastutil.objects.ObjectArrayList;

public class BiomeData extends DataPackage {

    /*
     * Persistent biome record: registry and display names and every curve world
     * generation shapes this biome with — continentalness, erosion and
     * peaks-valleys splines, detail amplitude and wavelength, height scale,
     * and whether they lay heights of their own or offsets over a host —
     * its cliffs, ridges, coast, rivers, caves, the cave biomes it holds
     * beneath it and its veins, the rock its steep faces
     * bare and the slope they bare it from, the coverings it lays over its
     * surface, rock and underwater ground and the tint it lends every
     * covering growing in it, plus its ocean flag, the level of
     * its own still water, fixed or relative to the host ground at the heart
     * of each of its lakes, its beach biome and the probable biomes chained
     * into it, the trees it grows and how it spreads them, and the
     * architectures settlements on it may be built in, none letting no
     * settlement grow there on its own, the away life a player who stays
     * away from the game lives on it, none taking its world's, and how readily
     * beings who roam the world are found on it. Omitted curves
     * default to
     * TerrainShapeUtility's.
     */

    public static final int MAP_COLOR_UNDEFINED = EngineSetting.BIOME_MAP_COLOR_UNDEFINED;
    public static final int WATER_LEVEL_UNDEFINED = EngineSetting.LAKE_LEVEL_UNDEFINED;

    private final String biomeName;
    private final String displayName;
    private final short biomeID;

    private final Color biomeColor;

    private final Object2ObjectOpenHashMap<String, ObjectArrayList<String>> seasonWeatherNames;
    private final Object2ObjectOpenHashMap<String, FloatArrayList> seasonWeatherChances;
    private final ObjectArrayList<String> seasonNames;

    private final int mapColor;
    private final ObjectArrayList<ProbableBiomeStruct> probableBiomes;

    private final String surfaceBlockName;
    private final String subsurfaceBlockName;
    private final String underwaterBlockName;
    private final String rockBlockName;
    private final float rockSlope;

    private final BiomeCoveringStruct surfaceCovering;
    private final BiomeCoveringStruct rockCovering;
    private final BiomeCoveringStruct underwaterCovering;

    private final LinearSpline continentalnessSpline;
    private final LinearSpline erosionSpline;
    private final LinearSpline peaksValleysSpline;
    private final float detailAmplitudeBlocks;
    private final float detailWavelengthBlocks;
    private final float terrainHeightScale;
    private final BiomeReliefStruct relief;

    private final BiomeCliffStruct cliffs;
    private final BiomeRidgeStruct ridges;
    private final BiomeCoastStruct coast;
    private final BiomeRiverStruct river;
    private final BiomeCaveStruct caves;
    private final ObjectArrayList<BiomeCaveBiomeStruct> caveBiomes;
    private final ObjectArrayList<BiomeVeinStruct> veins;
    private final ObjectArrayList<BiomeTreeStruct> trees;
    private final ObjectArrayList<String> architectureNames;

    private final boolean oceanWater;
    private final int waterLevelBlocks;
    private final int waterLevelOffsetBlocks;
    private final String beachBiomeName;
    private final String awayLifeName;
    private final float habitability;

    public BiomeData(
            String biomeName,
            String displayName,
            short biomeID,
            Color biomeColor,
            Object2ObjectOpenHashMap<String, ObjectArrayList<String>> seasonWeatherNames,
            Object2ObjectOpenHashMap<String, FloatArrayList> seasonWeatherChances,
            ObjectArrayList<String> seasonNames,
            int mapColor,
            ObjectArrayList<ProbableBiomeStruct> probableBiomes,
            String surfaceBlockName,
            String subsurfaceBlockName,
            String underwaterBlockName,
            String rockBlockName,
            float rockSlope,
            BiomeCoveringStruct surfaceCovering,
            BiomeCoveringStruct rockCovering,
            BiomeCoveringStruct underwaterCovering,
            LinearSpline continentalnessSpline,
            LinearSpline erosionSpline,
            LinearSpline peaksValleysSpline,
            float detailAmplitudeBlocks,
            float detailWavelengthBlocks,
            float terrainHeightScale,
            BiomeReliefStruct relief,
            BiomeCliffStruct cliffs,
            BiomeRidgeStruct ridges,
            BiomeCoastStruct coast,
            BiomeRiverStruct river,
            BiomeCaveStruct caves,
            ObjectArrayList<BiomeCaveBiomeStruct> caveBiomes,
            ObjectArrayList<BiomeVeinStruct> veins,
            ObjectArrayList<BiomeTreeStruct> trees,
            ObjectArrayList<String> architectureNames,
            boolean oceanWater,
            int waterLevelBlocks,
            int waterLevelOffsetBlocks,
            String beachBiomeName,
            String awayLifeName,
            float habitability) {

        this.biomeName = biomeName;
        this.displayName = displayName;
        this.biomeID = biomeID;

        this.biomeColor = biomeColor;

        this.seasonWeatherNames = seasonWeatherNames;
        this.seasonWeatherChances = seasonWeatherChances;
        this.seasonNames = seasonNames;

        this.mapColor = mapColor;
        this.probableBiomes = probableBiomes;

        this.surfaceBlockName = surfaceBlockName;
        this.subsurfaceBlockName = subsurfaceBlockName;
        this.underwaterBlockName = underwaterBlockName;
        this.rockBlockName = rockBlockName;
        this.rockSlope = rockSlope;

        this.surfaceCovering = surfaceCovering;
        this.rockCovering = rockCovering;
        this.underwaterCovering = underwaterCovering;

        this.continentalnessSpline = continentalnessSpline;
        this.erosionSpline = erosionSpline;
        this.peaksValleysSpline = peaksValleysSpline;
        this.detailAmplitudeBlocks = detailAmplitudeBlocks;
        this.detailWavelengthBlocks = detailWavelengthBlocks;
        this.terrainHeightScale = terrainHeightScale;
        this.relief = relief;

        this.cliffs = cliffs;
        this.ridges = ridges;
        this.coast = coast;
        this.river = river;
        this.caves = caves;
        this.caveBiomes = caveBiomes;
        this.veins = veins;
        this.trees = trees;
        this.architectureNames = architectureNames;

        this.oceanWater = oceanWater;
        this.waterLevelBlocks = waterLevelBlocks;
        this.waterLevelOffsetBlocks = waterLevelOffsetBlocks;
        this.beachBiomeName = beachBiomeName;
        this.awayLifeName = awayLifeName;
        this.habitability = habitability;
    }

    public String getBiomeName() {
        return biomeName;
    }

    public String getDisplayName() {
        return displayName;
    }

    public boolean hasDisplayName() {
        return displayName != null;
    }

    public short getBiomeID() {
        return biomeID;
    }

    public Color getBiomeColor() {
        return biomeColor;
    }

    public ObjectArrayList<String> getWeatherNamesForSeason(String seasonName) {
        return seasonWeatherNames.get(seasonName);
    }

    public FloatArrayList getWeatherChancesForSeason(String seasonName) {
        return seasonWeatherChances.get(seasonName);
    }

    public ObjectArrayList<String> getSeasonNames() {
        return seasonNames;
    }

    public int getMapColor() {
        return mapColor;
    }

    public boolean hasMapColor() {
        return mapColor != MAP_COLOR_UNDEFINED;
    }

    public ObjectArrayList<ProbableBiomeStruct> getProbableBiomes() {
        return probableBiomes;
    }

    public String getSurfaceBlockName() {
        return surfaceBlockName;
    }

    public String getSubsurfaceBlockName() {
        return subsurfaceBlockName;
    }

    public String getUnderwaterBlockName() {
        return underwaterBlockName;
    }

    public String getRockBlockName() {
        return rockBlockName;
    }

    public float getRockSlope() {
        return rockSlope;
    }

    public BiomeCoveringStruct getSurfaceCovering() {
        return surfaceCovering;
    }

    public BiomeCoveringStruct getRockCovering() {
        return rockCovering;
    }

    public BiomeCoveringStruct getUnderwaterCovering() {
        return underwaterCovering;
    }

    public LinearSpline getContinentalnessSpline() {
        return continentalnessSpline;
    }

    public LinearSpline getErosionSpline() {
        return erosionSpline;
    }

    public LinearSpline getPeaksValleysSpline() {
        return peaksValleysSpline;
    }

    public float getDetailAmplitudeBlocks() {
        return detailAmplitudeBlocks;
    }

    public float getDetailWavelengthBlocks() {
        return detailWavelengthBlocks;
    }

    public float getTerrainHeightScale() {
        return terrainHeightScale;
    }

    public BiomeReliefStruct getRelief() {
        return relief;
    }

    public BiomeCliffStruct getCliffs() {
        return cliffs;
    }

    public BiomeRidgeStruct getRidges() {
        return ridges;
    }

    public BiomeCoastStruct getCoast() {
        return coast;
    }

    public BiomeRiverStruct getRiver() {
        return river;
    }

    public BiomeCaveStruct getCaves() {
        return caves;
    }

    public ObjectArrayList<BiomeCaveBiomeStruct> getCaveBiomes() {
        return caveBiomes;
    }

    public ObjectArrayList<BiomeVeinStruct> getVeins() {
        return veins;
    }

    public ObjectArrayList<BiomeTreeStruct> getTrees() {
        return trees;
    }

    public ObjectArrayList<String> getArchitectureNames() {
        return architectureNames;
    }

    public boolean hasOceanWater() {
        return oceanWater;
    }

    public int getWaterLevelBlocks() {
        return waterLevelBlocks;
    }

    public int getWaterLevelOffsetBlocks() {
        return waterLevelOffsetBlocks;
    }

    public boolean hasRelativeStillWater() {
        return waterLevelOffsetBlocks != WATER_LEVEL_UNDEFINED;
    }

    public boolean hasLakeWater() {
        return waterLevelBlocks != WATER_LEVEL_UNDEFINED || hasRelativeStillWater();
    }

    public String getBeachBiomeName() {
        return beachBiomeName;
    }

    public boolean hasBeachBiome() {
        return beachBiomeName != null;
    }

    public String getAwayLifeName() {
        return awayLifeName;
    }

    public boolean hasAwayLife() {
        return awayLifeName != null;
    }

    public float getHabitability() {
        return habitability;
    }
}
