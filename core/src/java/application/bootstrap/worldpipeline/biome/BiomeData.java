package application.bootstrap.worldpipeline.biome;

import application.bootstrap.worldpipeline.WorldSetting;
import engine.graphics.color.Color;
import engine.root.DataPackage;
import engine.util.mathematics.extras.LinearSpline;
import it.unimi.dsi.fastutil.floats.FloatArrayList;
import it.unimi.dsi.fastutil.objects.Object2ObjectOpenHashMap;
import it.unimi.dsi.fastutil.objects.ObjectArrayList;

public class BiomeData extends DataPackage {

    /*
     * Persistent biome record: registry and display names, the naming its places are named by, none when they are
     * called as it is, the tongue everything in it is named in, and every curve world generation shapes this biome with
     * — continentalness, erosion and peaks-valleys splines, detail amplitude and wavelength, height scale, and whether
     * they lay heights of their own or offsets over a host — its cliffs, ridges, coast, rivers, caves, the cave biomes
     * it holds beneath it and its veins, the rock its steep faces bare and the slope they bare it from, the coverings
     * it lays over its surface, rock and underwater ground and the tint it lends every covering growing in it, plus its
     * ocean flag, the level of its own still water, fixed or relative to the host ground at the heart of each of its
     * lakes, its beach biome and the probable biomes chained into it, the trees it grows and how it spreads them, and
     * the architectures settlements on it may be built in, none letting no settlement grow there on its own, the away
     * life a player who stays away from the game lives on it, none taking its world's, and how readily beings who roam
     * the world are found on it, and how many degrees Celsius warmer than its season it stands, below zero for colder.
     * Omitted curves default to TerrainShapeUtility's.
     */

    // Identity
    private final String biomeName;
    private final String displayName;
    private final String placeNamingName;
    private final String tongueName;
    private final short biomeID;

    // Colors
    private final Color biomeColor;

    // Season
    private final Object2ObjectOpenHashMap<String, ObjectArrayList<String>> seasonWeatherNames;
    private final Object2ObjectOpenHashMap<String, FloatArrayList> seasonWeatherChances;
    private final ObjectArrayList<String> seasonNames;

    // Map
    private final int mapColor;
    private final ObjectArrayList<ProbableBiomeStruct> probableBiomes;

    // Blocks
    private final String surfaceBlockName;
    private final String subsurfaceBlockName;
    private final String underwaterBlockName;
    private final String rockBlockName;
    private final float rockSlope;

    // Coverings
    private final BiomeCoveringStruct surfaceBiomeCoveringStruct;
    private final BiomeCoveringStruct rockBiomeCoveringStruct;
    private final BiomeCoveringStruct underwaterBiomeCoveringStruct;

    // Shape
    private final LinearSpline continentalnessSpline;
    private final LinearSpline erosionSpline;
    private final LinearSpline peaksValleysSpline;
    private final float detailAmplitudeBlocks;
    private final float detailWavelengthBlocks;
    private final float terrainHeightScale;
    private final BiomeReliefStruct biomeReliefStruct;

    // Features
    private final BiomeCliffStruct biomeCliffStruct;
    private final BiomeRidgeStruct biomeRidgeStruct;
    private final BiomeCoastStruct biomeCoastStruct;
    private final BiomeRiverStruct biomeRiverStruct;
    private final BiomeCaveStruct biomeCaveStruct;
    private final ObjectArrayList<BiomeCaveBiomeStruct> caveBiomes;
    private final ObjectArrayList<BiomeVeinStruct> veins;
    private final ObjectArrayList<BiomeTreeStruct> trees;
    private final ObjectArrayList<String> architectureNames;

    // Water
    private final boolean oceanWater;
    private final int waterLevelBlocks;
    private final int waterLevelOffsetBlocks;
    private final String beachBiomeName;
    private final String awayLifeName;
    private final float habitability;
    private final float temperature;

    // Constructor \\

    public BiomeData(
            String biomeName,
            String displayName,
            String placeNamingName,
            String tongueName,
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
            BiomeCoveringStruct surfaceBiomeCoveringStruct,
            BiomeCoveringStruct rockBiomeCoveringStruct,
            BiomeCoveringStruct underwaterBiomeCoveringStruct,
            LinearSpline continentalnessSpline,
            LinearSpline erosionSpline,
            LinearSpline peaksValleysSpline,
            float detailAmplitudeBlocks,
            float detailWavelengthBlocks,
            float terrainHeightScale,
            BiomeReliefStruct biomeReliefStruct,
            BiomeCliffStruct biomeCliffStruct,
            BiomeRidgeStruct biomeRidgeStruct,
            BiomeCoastStruct biomeCoastStruct,
            BiomeRiverStruct biomeRiverStruct,
            BiomeCaveStruct biomeCaveStruct,
            ObjectArrayList<BiomeCaveBiomeStruct> caveBiomes,
            ObjectArrayList<BiomeVeinStruct> veins,
            ObjectArrayList<BiomeTreeStruct> trees,
            ObjectArrayList<String> architectureNames,
            boolean oceanWater,
            int waterLevelBlocks,
            int waterLevelOffsetBlocks,
            String beachBiomeName,
            String awayLifeName,
            float habitability,
            float temperature) {

        this.biomeName = biomeName;
        this.displayName = displayName;
        this.placeNamingName = placeNamingName;
        this.tongueName = tongueName;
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

        this.surfaceBiomeCoveringStruct = surfaceBiomeCoveringStruct;
        this.rockBiomeCoveringStruct = rockBiomeCoveringStruct;
        this.underwaterBiomeCoveringStruct = underwaterBiomeCoveringStruct;

        this.continentalnessSpline = continentalnessSpline;
        this.erosionSpline = erosionSpline;
        this.peaksValleysSpline = peaksValleysSpline;
        this.detailAmplitudeBlocks = detailAmplitudeBlocks;
        this.detailWavelengthBlocks = detailWavelengthBlocks;
        this.terrainHeightScale = terrainHeightScale;
        this.biomeReliefStruct = biomeReliefStruct;

        this.biomeCliffStruct = biomeCliffStruct;
        this.biomeRidgeStruct = biomeRidgeStruct;
        this.biomeCoastStruct = biomeCoastStruct;
        this.biomeRiverStruct = biomeRiverStruct;
        this.biomeCaveStruct = biomeCaveStruct;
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
        this.temperature = temperature;
    }

    // Accessible \\

    public String getBiomeName() {
        return biomeName;
    }

    public String getDisplayName() {
        return displayName;
    }

    public boolean hasDisplayName() {
        return displayName != null;
    }

    public String getPlaceNamingName() {
        return placeNamingName;
    }

    public boolean hasPlaceNaming() {
        return placeNamingName != null;
    }

    public String getTongueName() {
        return tongueName;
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
        return mapColor != WorldSetting.BIOME_MAP_COLOR_UNDEFINED;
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
        return surfaceBiomeCoveringStruct;
    }

    public BiomeCoveringStruct getRockCovering() {
        return rockBiomeCoveringStruct;
    }

    public BiomeCoveringStruct getUnderwaterCovering() {
        return underwaterBiomeCoveringStruct;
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
        return biomeReliefStruct;
    }

    public BiomeCliffStruct getCliffs() {
        return biomeCliffStruct;
    }

    public BiomeRidgeStruct getRidges() {
        return biomeRidgeStruct;
    }

    public BiomeCoastStruct getCoast() {
        return biomeCoastStruct;
    }

    public BiomeRiverStruct getRiver() {
        return biomeRiverStruct;
    }

    public BiomeCaveStruct getCaves() {
        return biomeCaveStruct;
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
        return waterLevelOffsetBlocks != WorldSetting.LAKE_LEVEL_UNDEFINED;
    }

    public boolean hasLakeWater() {
        return waterLevelBlocks != WorldSetting.LAKE_LEVEL_UNDEFINED || hasRelativeStillWater();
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

    public float getTemperature() {
        return temperature;
    }
}
