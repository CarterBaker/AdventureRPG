package application.bootstrap.worldpipeline.biomemanager;

import application.bootstrap.weatherpipeline.WeatherSetting;
import application.bootstrap.worldpipeline.WorldSetting;
import application.bootstrap.worldpipeline.biome.BiomeCaveBiomeStruct;
import application.bootstrap.worldpipeline.biome.BiomeCaveStruct;
import application.bootstrap.worldpipeline.biome.BiomeCliffStruct;
import application.bootstrap.worldpipeline.biome.BiomeCoastStruct;
import application.bootstrap.worldpipeline.biome.BiomeCoveringStruct;
import application.bootstrap.worldpipeline.biome.BiomeData;
import application.bootstrap.worldpipeline.biome.BiomeReliefStruct;
import application.bootstrap.worldpipeline.biome.BiomeRidgeStruct;
import application.bootstrap.worldpipeline.biome.BiomeRiverStruct;
import application.bootstrap.worldpipeline.biome.BiomeTreeStruct;
import application.bootstrap.worldpipeline.biome.BiomeVeinStruct;
import application.bootstrap.worldpipeline.biome.ProbableBiomePlacement;
import application.bootstrap.worldpipeline.biome.ProbableBiomeStruct;
import application.bootstrap.worldpipeline.biome.ProbableEdgeStruct;
import application.bootstrap.worldpipeline.tree.TreeDistribution;
import application.bootstrap.worldpipeline.util.TerrainShapeUtility;
import engine.graphics.color.Color;
import engine.graphics.color.PackedColorUtility;
import engine.root.EngineSetting;
import engine.root.EngineUtility;
import engine.root.UtilityPackage.InternalException;
import engine.util.arpg.ArpgArrayStruct;
import engine.util.arpg.ArpgElementStruct;
import engine.util.arpg.ArpgObjectStruct;
import engine.util.arpg.ArpgUtility;
import engine.util.mathematics.extras.LinearSpline;
import it.unimi.dsi.fastutil.floats.FloatArrayList;
import it.unimi.dsi.fastutil.objects.Object2ObjectOpenHashMap;
import it.unimi.dsi.fastutil.objects.ObjectArrayList;

public class BiomeArpgUtility extends EngineUtility {

    /*
     * The single definition of the biome format: display name, how its places are named and in which tongue, weathers,
     * map color, probable biomes with their placement, patch sizes and shapes and the edge they meet their parent with,
     * surface and rock blocks, the coverings laid over them and the tint every covering takes from the biome, ocean,
     * still water and beach settings, the optional terrain shape splines and detail controls, each falling back to
     * TerrainShapeUtility's defaults, its relief, and the optional cliffs, ridges, coast, rivers, caves, the cave
     * biomes it holds beneath it, veins, trees and the architectures settlements on it are built in. Coverings and
     * veins are read the same way for cave biomes. A malformed field throws a catchable InternalException naming the
     * biome, so BiomeBuilder fails the boot on it while a live rebuild from the editor reports it and keeps the biome
     * it already had.
     */

    // Parse \\

    static BiomeData parse(String biomeName, short biomeID, ArpgObjectStruct biomeArpg) {

        ObjectArrayList<String> seasonNames = new ObjectArrayList<>();
        Object2ObjectOpenHashMap<String, ObjectArrayList<String>> seasonWeatherNames = new Object2ObjectOpenHashMap<>();
        Object2ObjectOpenHashMap<String, FloatArrayList> seasonWeatherChances = new Object2ObjectOpenHashMap<>();

        parseWeathers(biomeArpg, biomeName, seasonNames, seasonWeatherNames, seasonWeatherChances);

        int mapColor = parseMapColor(biomeArpg, biomeName);
        String displayName = parseDisplayName(biomeArpg, biomeName, mapColor);
        String placeNamingName = parseNamingName(biomeArpg, WorldSetting.BIOME_KEY_PLACE_NAMING);
        String tongueName = parseTongueName(biomeArpg, biomeName, mapColor);

        ObjectArrayList<ProbableBiomeStruct> probableBiomes = parseProbableBiomes(biomeArpg, biomeName);

        String surfaceBlockName = parseBlockName(
                biomeArpg, WorldSetting.BIOME_KEY_SURFACE_BLOCK, WorldSetting.DEFAULT_SURFACE_BLOCK_NAME);
        String subsurfaceBlockName = parseBlockName(
                biomeArpg, WorldSetting.BIOME_KEY_SUBSURFACE_BLOCK, WorldSetting.DEFAULT_SUBSURFACE_BLOCK_NAME);
        String underwaterBlockName = parseBlockName(
                biomeArpg, WorldSetting.BIOME_KEY_UNDERWATER_BLOCK, WorldSetting.DEFAULT_UNDERWATER_BLOCK_NAME);
        String rockBlockName = parseBlockName(
                biomeArpg, WorldSetting.BIOME_KEY_ROCK_BLOCK, WorldSetting.DEFAULT_STONE_BLOCK_NAME);

        float rockSlope = ArpgUtility.getFloat(biomeArpg, WorldSetting.BIOME_KEY_ROCK_SLOPE,
                WorldSetting.DEFAULT_BIOME_ROCK_SLOPE);

        if (rockSlope <= 0f)
            throw new InternalException("Biome \"" + biomeName + "\" \"rock_slope\" must be greater than 0.");

        Color coveringTint = parseCoveringTint(biomeArpg, biomeName);
        BiomeCoveringStruct surfaceBiomeCoveringStruct =
                parseCovering(biomeArpg, WorldSetting.BIOME_KEY_SURFACE_COVERING, biomeName);
        BiomeCoveringStruct rockBiomeCoveringStruct =
                parseCovering(biomeArpg, WorldSetting.BIOME_KEY_ROCK_COVERING, biomeName);
        BiomeCoveringStruct underwaterBiomeCoveringStruct =
                parseCovering(biomeArpg, WorldSetting.BIOME_KEY_UNDERWATER_COVERING, biomeName);

        boolean oceanWater = ArpgUtility.getBoolean(biomeArpg, WorldSetting.BIOME_KEY_OCEAN_WATER, false);
        BiomeReliefStruct biomeReliefStruct = parseRelief(biomeArpg, biomeName, oceanWater, mapColor);
        int waterLevelBlocks = parseWaterLevel(biomeArpg, biomeName, oceanWater);
        int waterLevelOffsetBlocks = parseWaterLevelOffset(
                biomeArpg, biomeName, oceanWater, biomeReliefStruct, waterLevelBlocks);
        String beachBiomeName = parseBeachBiomeName(biomeArpg, biomeName, oceanWater);
        String awayLifeName = parseAwayLifeName(biomeArpg);
        float habitability = parseHabitability(biomeArpg, biomeName, oceanWater);
        float temperature = ArpgUtility.getFloat(
                biomeArpg, WorldSetting.BIOME_KEY_TEMPERATURE, WorldSetting.DEFAULT_BIOME_TEMPERATURE);

        LinearSpline continentalnessSpline = parseSpline(
                biomeArpg, WorldSetting.BIOME_KEY_CONTINENTALNESS_SPLINE, WorldSetting.BIOME_KEY_X,
                WorldSetting.BIOME_KEY_HEIGHT_BLOCKS,
                TerrainShapeUtility.DEFAULT_CONTINENTALNESS_SPLINE, biomeName);

        LinearSpline erosionSpline = parseSpline(
                biomeArpg, WorldSetting.BIOME_KEY_EROSION_SPLINE, WorldSetting.BIOME_KEY_X,
                WorldSetting.BIOME_KEY_AMPLITUDE_BLOCKS,
                TerrainShapeUtility.DEFAULT_EROSION_SPLINE, biomeName);

        LinearSpline peaksValleysSpline = parseSpline(
                biomeArpg, WorldSetting.BIOME_KEY_PEAKS_VALLEYS_SPLINE, WorldSetting.BIOME_KEY_X,
                WorldSetting.BIOME_KEY_CONTRIBUTION,
                TerrainShapeUtility.DEFAULT_PEAKS_VALLEYS_SPLINE, biomeName);

        float detailAmplitudeBlocks = ArpgUtility.getFloat(
                biomeArpg, WorldSetting.BIOME_KEY_DETAIL_AMPLITUDE_BLOCKS,
                WorldSetting.TERRAIN_DETAIL_AMPLITUDE_BLOCKS);

        float detailWavelengthBlocks = ArpgUtility.getFloat(
                biomeArpg, WorldSetting.BIOME_KEY_DETAIL_WAVELENGTH_BLOCKS,
                WorldSetting.TERRAIN_DETAIL_WAVELENGTH_BLOCKS);

        if (detailWavelengthBlocks <= 0f)
            throw new InternalException("Biome \"" + biomeName
                    + "\" \"detail_wavelength_blocks\" must be greater than 0.");

        float terrainHeightScale = ArpgUtility.getFloat(
                biomeArpg, WorldSetting.BIOME_KEY_TERRAIN_HEIGHT_SCALE,
                WorldSetting.DEFAULT_BIOME_TERRAIN_HEIGHT_SCALE);

        BiomeCliffStruct biomeCliffStruct = parseCliffs(biomeArpg, biomeName);
        BiomeRidgeStruct biomeRidgeStruct = parseRidges(biomeArpg, biomeName);
        BiomeCoastStruct biomeCoastStruct = parseCoast(biomeArpg, biomeName, oceanWater);
        BiomeRiverStruct biomeRiverStruct = parseRiver(
                biomeArpg, biomeName, oceanWater, surfaceBlockName, underwaterBlockName, rockBlockName);
        BiomeCaveStruct biomeCaveStruct = parseCaves(biomeArpg, biomeName);
        ObjectArrayList<BiomeCaveBiomeStruct> caveBiomes = parseCaveBiomes(biomeArpg, biomeName);
        ObjectArrayList<BiomeVeinStruct> veins = parseVeins(biomeArpg, biomeName, WorldSetting.BIOME_MAX_VEINS);
        ObjectArrayList<BiomeTreeStruct> trees = parseTrees(biomeArpg, biomeName);
        ObjectArrayList<String> architectureNames = parseArchitectures(biomeArpg);

        return new BiomeData(
                biomeName, displayName, placeNamingName, tongueName, biomeID, coveringTint,
                seasonWeatherNames, seasonWeatherChances, seasonNames,
                mapColor, probableBiomes,
                surfaceBlockName, subsurfaceBlockName, underwaterBlockName, rockBlockName, rockSlope,
                surfaceBiomeCoveringStruct, rockBiomeCoveringStruct, underwaterBiomeCoveringStruct,
                continentalnessSpline, erosionSpline, peaksValleysSpline,
                detailAmplitudeBlocks, detailWavelengthBlocks, terrainHeightScale, biomeReliefStruct,
                biomeCliffStruct, biomeRidgeStruct, biomeCoastStruct, biomeRiverStruct, biomeCaveStruct, caveBiomes,
                veins, trees, architectureNames,
                oceanWater, waterLevelBlocks, waterLevelOffsetBlocks, beachBiomeName, awayLifeName, habitability,
                temperature);
    }

    // Display Name \\

    private static String parseDisplayName(ArpgObjectStruct biomeArpg, String biomeName, int mapColor) {

        if (!biomeArpg.has(WorldSetting.BIOME_KEY_DISPLAY_NAME)) {

            if (mapColor != WorldSetting.BIOME_MAP_COLOR_UNDEFINED)
                throw new InternalException("Biome \"" + biomeName
                        + "\" is painted on the world map but declares no \"display_name\" — only "
                        + "variants linked through \"probable_biomes\" may be unnamed.");

            return null;
        }

        String displayName = biomeArpg.get(WorldSetting.BIOME_KEY_DISPLAY_NAME).getAsString().trim();

        if (displayName.isEmpty())
            throw new InternalException("Biome \"" + biomeName + "\" declares an empty \"display_name\".");

        return displayName;
    }

    // Namings \\

    private static String parseNamingName(ArpgObjectStruct biomeArpg, String key) {

        String namingName = ArpgUtility.getString(biomeArpg, key, WorldSetting.BIOME_NAMING_NONE);

        return namingName.equals(WorldSetting.BIOME_NAMING_NONE) ? null : namingName;
    }

    private static String parseTongueName(ArpgObjectStruct biomeArpg, String biomeName, int mapColor) {

        String tongueName = parseNamingName(biomeArpg, WorldSetting.BIOME_KEY_TONGUE);

        if (tongueName == null && mapColor != WorldSetting.BIOME_MAP_COLOR_UNDEFINED)
            throw new InternalException("Biome \"" + biomeName
                    + "\" is painted on the world map but declares no \"tongue\" — every place in it, and every "
                    + "province about it, is named in one.");

        return tongueName;
    }

    // Weathers \\

    private static void parseWeathers(
            ArpgObjectStruct biomeArpg,
            String biomeName,
            ObjectArrayList<String> outSeasonNames,
            Object2ObjectOpenHashMap<String, ObjectArrayList<String>> outSeasonWeatherNames,
            Object2ObjectOpenHashMap<String, FloatArrayList> outSeasonWeatherChances) {

        if (!biomeArpg.has(WorldSetting.BIOME_KEY_WEATHERS))
            return;

        ArpgObjectStruct weathersArpg = biomeArpg.getAsObject(WorldSetting.BIOME_KEY_WEATHERS);

        for (String seasonName : weathersArpg.keySet()) {

            ArpgArrayStruct weatherArray = weathersArpg.getAsArray(seasonName);

            ObjectArrayList<String> names = new ObjectArrayList<>(weatherArray.size());
            FloatArrayList chances = new FloatArrayList(weatherArray.size());

            for (ArpgElementStruct element : weatherArray)
                parseWeatherEntry(element, biomeName, names, chances);

            outSeasonWeatherNames.put(seasonName, names);
            outSeasonWeatherChances.put(seasonName, chances);
            outSeasonNames.add(seasonName);
        }
    }

    private static void parseWeatherEntry(
            ArpgElementStruct element,
            String biomeName,
            ObjectArrayList<String> names,
            FloatArrayList chances) {

        if (element.isValue()) {
            names.add(element.getAsString());
            chances.add(WeatherSetting.DEFAULT_BIOME_WEATHER_CHANCE);
            return;
        }

        ArpgObjectStruct entryArpg = element.getAsObject();

        names.add(requireString(entryArpg, WorldSetting.BIOME_KEY_NAME, biomeName, WorldSetting.BIOME_KEY_WEATHERS));
        chances.add(ArpgUtility.getFloat(entryArpg, WorldSetting.BIOME_KEY_CHANCE,
                WeatherSetting.DEFAULT_BIOME_WEATHER_CHANCE));
    }

    // Map Color \\

    static int parseMapColor(ArpgObjectStruct biomeArpg, String biomeName) {

        if (!biomeArpg.has(WorldSetting.BIOME_KEY_MAP_COLOR))
            return WorldSetting.BIOME_MAP_COLOR_UNDEFINED;

        return parseHexColor(biomeArpg.get(WorldSetting.BIOME_KEY_MAP_COLOR).getAsString(),
                WorldSetting.BIOME_KEY_MAP_COLOR, biomeName);
    }

    private static int parseHexColor(String raw, String field, String biomeName) {

        if (!PackedColorUtility.isHexColor(raw))
            throw new InternalException("Biome \"" + biomeName + "\" has invalid " + field + " \"" + raw
                    + "\" — expected a 6-digit hex RGB value, e.g. \"#5B8C3A\".");

        return PackedColorUtility.parseHexColor(raw);
    }

    // Coverings \\

    private static Color parseCoveringTint(ArpgObjectStruct biomeArpg, String biomeName) {

        int tint = parseHexColor(
                ArpgUtility.getString(biomeArpg, WorldSetting.BIOME_KEY_COVERING_TINT,
                WorldSetting.DEFAULT_BIOME_COVERING_TINT),
                WorldSetting.BIOME_KEY_COVERING_TINT, biomeName);

        return new Color(
                PackedColorUtility.red(tint) / EngineSetting.COLOR_CHANNEL_BYTE_MAX,
                PackedColorUtility.green(tint) / EngineSetting.COLOR_CHANNEL_BYTE_MAX,
                PackedColorUtility.blue(tint) / EngineSetting.COLOR_CHANNEL_BYTE_MAX);
    }

    public static BiomeCoveringStruct parseCovering(ArpgObjectStruct biomeArpg, String field, String biomeName) {

        if (!ArpgUtility.hasObject(biomeArpg, field))
            return null;

        ArpgObjectStruct coveringArpg = biomeArpg.getAsObject(field);
        String coveringName = requireString(coveringArpg, WorldSetting.BIOME_KEY_COVERING, biomeName, field);
        int level = ArpgUtility.getInt(coveringArpg, WorldSetting.BIOME_KEY_LEVEL, WorldSetting.COVERAGE_LEVEL_MAX);
        int variance = ArpgUtility.getInt(coveringArpg, WorldSetting.BIOME_KEY_VARIANCE,
                WorldSetting.DEFAULT_BIOME_COVERING_VARIANCE);

        if (level < 1 || level > WorldSetting.COVERAGE_LEVEL_MAX)
            throw new InternalException("Biome \"" + biomeName + "\" \"" + field + "\" has level " + level
                    + " — it must run from 1 to "
                    + WorldSetting.COVERAGE_LEVEL_MAX + ".");

        if (variance < 0 || variance >= level)
            throw new InternalException("Biome \"" + biomeName + "\" \"" + field + "\" has variance " + variance
                    + " — it must run from 0 up to one below its level, so every column keeps some covering.");

        return new BiomeCoveringStruct(coveringName, level, variance);
    }

    // Probable Biomes \\

    private static ObjectArrayList<ProbableBiomeStruct> parseProbableBiomes(
            ArpgObjectStruct biomeArpg,
            String biomeName) {

        ObjectArrayList<ProbableBiomeStruct> probableBiomes = new ObjectArrayList<>();

        if (!biomeArpg.has(WorldSetting.BIOME_KEY_PROBABLE_BIOMES))
            return probableBiomes;

        ArpgArrayStruct probableArray = biomeArpg.getAsArray(WorldSetting.BIOME_KEY_PROBABLE_BIOMES);
        float scatteredTotal = 0f;

        for (ArpgElementStruct element : probableArray) {

            ProbableBiomeStruct probableBiomeStruct =
                    parseProbableBiome(element.getAsObject(), biomeName, scatteredTotal);

            if (!probableBiomeStruct.isCentered())
                scatteredTotal += probableBiomeStruct.getChance();

            if (scatteredTotal > 1f)
                throw new InternalException("Biome \"" + biomeName + "\" probable_biomes scattered chances sum to "
                        + scatteredTotal
                        + ", which exceeds 1.0 — reduce the chances so they share no more than the whole biome.");

            probableBiomes.add(probableBiomeStruct);
        }

        return probableBiomes;
    }

    private static ProbableBiomeStruct parseProbableBiome(
            ArpgObjectStruct entryArpg,
            String biomeName,
            float scatteredTotal) {

        String variantName = requireString(entryArpg, WorldSetting.BIOME_KEY_NAME, biomeName,
                WorldSetting.BIOME_KEY_PROBABLE_BIOMES);

        if (variantName.equals(biomeName))
            throw new InternalException("Biome \"" + biomeName + "\" lists itself in \"probable_biomes\".");

        if (!entryArpg.has(WorldSetting.BIOME_KEY_CHANCE))
            throw new InternalException("Biome \"" + biomeName + "\" probable_biomes entry \"" + variantName
                    + "\" is missing required \"chance\" field.");

        float chance = entryArpg.get(WorldSetting.BIOME_KEY_CHANCE).getAsFloat();

        if (chance <= 0f || chance > 1f)
            throw new InternalException("Biome \"" + biomeName + "\" probable_biomes entry \"" + variantName
                    + "\" has chance " + chance
                    + " — chance must be greater than 0 and no more than 1.");

        ProbableBiomePlacement placement = parsePlacement(entryArpg, biomeName, variantName);

        float minSizeBlocks = ArpgUtility.getFloat(
                entryArpg, WorldSetting.BIOME_KEY_MIN_SIZE_BLOCKS, WorldSetting.BIOME_PROBABLE_DEFAULT_MIN_SIZE_BLOCKS);

        float maxSizeBlocks = ArpgUtility.getFloat(
                entryArpg, WorldSetting.BIOME_KEY_MAX_SIZE_BLOCKS,
                Math.max(minSizeBlocks, WorldSetting.BIOME_PROBABLE_DEFAULT_MAX_SIZE_BLOCKS));

        if (minSizeBlocks <= 0f)
            throw new InternalException("Biome \"" + biomeName + "\" probable_biomes entry \"" + variantName
                    + "\" has min_size_blocks "
                    + minSizeBlocks + " — it must be greater than 0.");

        if (maxSizeBlocks < minSizeBlocks)
            throw new InternalException("Biome \"" + biomeName + "\" probable_biomes entry \"" + variantName
                    + "\" has max_size_blocks "
                    + maxSizeBlocks + ", smaller than its min_size_blocks " + minSizeBlocks + ".");

        int minArms = ArpgUtility.getInt(entryArpg, WorldSetting.BIOME_KEY_MIN_ARMS,
                WorldSetting.BIOME_PROBABLE_DEFAULT_MIN_ARMS);
        int maxArms = ArpgUtility.getInt(
                entryArpg, WorldSetting.BIOME_KEY_MAX_ARMS,
                Math.max(minArms, WorldSetting.BIOME_PROBABLE_DEFAULT_MAX_ARMS));

        if (minArms < 0 || maxArms < minArms || maxArms > WorldSetting.BIOME_PROBABLE_SHAPE_MAX_ARMS)
            throw new InternalException("Biome \"" + biomeName + "\" probable_biomes entry \"" + variantName
                    + "\" has arms " + minArms + " to "
                    + maxArms + " — they must run from 0 up to " + WorldSetting.BIOME_PROBABLE_SHAPE_MAX_ARMS
                    + ", with min_arms no more than max_arms.");

        float minCoreScale = ArpgUtility.getFloat(
                entryArpg, WorldSetting.BIOME_KEY_MIN_CORE_SCALE, WorldSetting.BIOME_PROBABLE_DEFAULT_MIN_CORE_SCALE);

        float maxCoreScale = ArpgUtility.getFloat(
                entryArpg, WorldSetting.BIOME_KEY_MAX_CORE_SCALE,
                Math.max(minCoreScale, WorldSetting.BIOME_PROBABLE_DEFAULT_MAX_CORE_SCALE));

        if (minCoreScale <= 0f || maxCoreScale < minCoreScale || maxCoreScale > 1f)
            throw new InternalException("Biome \"" + biomeName + "\" probable_biomes entry \"" + variantName
                    + "\" has core scales " + minCoreScale
                    + " to " + maxCoreScale + " — they must be greater than 0 and no more than 1, "
                    + "with min_core_scale no more than max_core_scale.");

        float coverage = placement == ProbableBiomePlacement.CENTER
                ? chance
                : computeScatterCoverage(chance, scatteredTotal);

        ProbableEdgeStruct probableEdgeStruct = parseEdge(entryArpg, biomeName, variantName);

        return new ProbableBiomeStruct(
                variantName, placement, chance, coverage,
                minSizeBlocks, maxSizeBlocks, minArms, maxArms, minCoreScale, maxCoreScale, probableEdgeStruct);
    }

    private static ProbableEdgeStruct parseEdge(ArpgObjectStruct entryArpg, String biomeName, String variantName) {

        if (!entryArpg.has(WorldSetting.BIOME_KEY_EDGE) || entryArpg.get(WorldSetting.BIOME_KEY_EDGE).isNull())
            return ProbableEdgeStruct.DEFAULT;

        ArpgObjectStruct edgeArpg = entryArpg.getAsObject(WorldSetting.BIOME_KEY_EDGE);
        String field = "probable_biomes entry \"" + variantName + "\" \"edge\"";

        float softBand = ArpgUtility.getFloat(edgeArpg, WorldSetting.BIOME_KEY_SOFT_BAND,
                WorldSetting.BIOME_PROBABLE_DEFAULT_EDGE_BAND);
        float sharpBand = ArpgUtility.getFloat(edgeArpg, WorldSetting.BIOME_KEY_SHARP_BAND, softBand);
        float sharpShare = ArpgUtility.getFloat(
                edgeArpg, WorldSetting.BIOME_KEY_SHARP_SHARE, WorldSetting.BIOME_PROBABLE_DEFAULT_EDGE_SHARP_SHARE);
        float sharpWavelength = ArpgUtility.getFloat(
                edgeArpg, WorldSetting.BIOME_KEY_SHARP_WAVELENGTH,
                WorldSetting.BIOME_PROBABLE_DEFAULT_EDGE_SHARP_WAVELENGTH);
        float sharpRise = ArpgUtility.getFloat(
                edgeArpg, WorldSetting.BIOME_KEY_SHARP_RISE, WorldSetting.BIOME_PROBABLE_DEFAULT_EDGE_SHARP_RISE);
        float roughness = ArpgUtility.getFloat(
                edgeArpg, WorldSetting.BIOME_KEY_ROUGHNESS, WorldSetting.BIOME_PROBABLE_DEFAULT_EDGE_ROUGHNESS);

        requireEdgeRange(softBand, false, biomeName, field, WorldSetting.BIOME_KEY_SOFT_BAND);
        requireEdgeRange(sharpBand, false, biomeName, field, WorldSetting.BIOME_KEY_SHARP_BAND);
        requireEdgeRange(sharpShare, true, biomeName, field, WorldSetting.BIOME_KEY_SHARP_SHARE);
        requireEdgeRange(sharpRise, true, biomeName, field, WorldSetting.BIOME_KEY_SHARP_RISE);
        requireEdgeRange(roughness, true, biomeName, field, WorldSetting.BIOME_KEY_ROUGHNESS);

        if (sharpWavelength <= 0f)
            throw new InternalException("Biome \"" + biomeName + "\" " + field
                    + " \"sharp_wavelength\" must be greater than 0.");

        return new ProbableEdgeStruct(softBand, sharpBand, sharpShare, sharpWavelength, sharpRise, roughness);
    }

    private static float computeScatterCoverage(float chance, float scatteredTotal) {

        float remainingShare = 1f - scatteredTotal;

        return remainingShare > chance ? chance / remainingShare : 1f;
    }

    private static ProbableBiomePlacement parsePlacement(
            ArpgObjectStruct entryArpg,
            String biomeName,
            String variantName) {

        if (!entryArpg.has(WorldSetting.BIOME_KEY_PLACEMENT))
            return ProbableBiomePlacement.SCATTER;

        String raw = entryArpg.get(WorldSetting.BIOME_KEY_PLACEMENT).getAsString();

        for (ProbableBiomePlacement placement : ProbableBiomePlacement.values())
            if (placement.name().equalsIgnoreCase(raw))
                return placement;

        throw new InternalException("Biome \"" + biomeName + "\" probable_biomes entry \"" + variantName
                + "\" has invalid placement \"" + raw
                + "\" — expected \"scatter\" or \"center\".");
    }

    // Beach Biome \\

    private static String parseBeachBiomeName(ArpgObjectStruct biomeArpg, String biomeName, boolean oceanWater) {

        if (!biomeArpg.has(WorldSetting.BIOME_KEY_BEACH_BIOME))
            return null;

        String beachBiomeName = biomeArpg.get(WorldSetting.BIOME_KEY_BEACH_BIOME).getAsString();

        if (oceanWater)
            throw new InternalException("Biome \"" + biomeName + "\" is an ocean and declares \"beach_biome\" \""
                    + beachBiomeName
                    + "\" — beaches are declared by the land biomes an ocean borders.");

        if (beachBiomeName.equals(biomeName))
            throw new InternalException("Biome \"" + biomeName + "\" declares itself as its own \"beach_biome\".");

        return beachBiomeName;
    }

    // Away Life \\

    private static String parseAwayLifeName(ArpgObjectStruct biomeArpg) {

        String awayLifeName =
                ArpgUtility.getString(biomeArpg, WorldSetting.BIOME_KEY_AWAY_LIFE, WorldSetting.AWAY_LIFE_NONE);

        return awayLifeName.equals(WorldSetting.AWAY_LIFE_NONE) ? null : awayLifeName;
    }

    // Habitability \\

    private static float parseHabitability(ArpgObjectStruct biomeArpg, String biomeName, boolean oceanWater) {

        float habitability = ArpgUtility.getFloat(biomeArpg, WorldSetting.BIOME_KEY_HABITABILITY,
                oceanWater ? WorldSetting.BIOME_OCEAN_HABITABILITY : WorldSetting.DEFAULT_BIOME_HABITABILITY);

        if (habitability < 0f || habitability > 1f)
            throw new InternalException("Biome \"" + biomeName + "\" has \"habitability\" " + habitability
                    + " — it must be from 0 to 1.");

        return habitability;
    }

    // Still Water \\

    private static int parseWaterLevel(ArpgObjectStruct biomeArpg, String biomeName, boolean oceanWater) {

        if (!biomeArpg.has(WorldSetting.BIOME_KEY_WATER_LEVEL_BLOCKS))
            return WorldSetting.LAKE_LEVEL_UNDEFINED;

        int waterLevelBlocks = biomeArpg.get(WorldSetting.BIOME_KEY_WATER_LEVEL_BLOCKS).getAsInt();

        if (oceanWater)
            throw new InternalException("Biome \"" + biomeName + "\" is an ocean and declares \"water_level_blocks\" "
                    + waterLevelBlocks
                    + " — the sea always stands at sea level and rides the tide; only still water declares its "
                    + "own level.");

        if (waterLevelBlocks <= WorldSetting.TERRAIN_MIN_HEIGHT_BLOCKS
                || waterLevelBlocks >= WorldSetting.TERRAIN_MAX_HEIGHT_BLOCKS)
            throw new InternalException("Biome \"" + biomeName + "\" has \"water_level_blocks\" " + waterLevelBlocks
                    + " — it must lie between "
                    + WorldSetting.TERRAIN_MIN_HEIGHT_BLOCKS + " and " + WorldSetting.TERRAIN_MAX_HEIGHT_BLOCKS
                    + ", exclusive.");

        return waterLevelBlocks;
    }

    private static int parseWaterLevelOffset(
            ArpgObjectStruct biomeArpg,
            String biomeName,
            boolean oceanWater,
            BiomeReliefStruct biomeReliefStruct,
            int waterLevelBlocks) {

        if (!biomeArpg.has(WorldSetting.BIOME_KEY_WATER_LEVEL_OFFSET_BLOCKS))
            return WorldSetting.LAKE_LEVEL_UNDEFINED;

        int offsetBlocks = ArpgUtility.validateInt(biomeArpg, WorldSetting.BIOME_KEY_WATER_LEVEL_OFFSET_BLOCKS);

        if (oceanWater)
            throw new InternalException("Biome \"" + biomeName
                    + "\" is an ocean and declares \"water_level_offset_blocks\" " + offsetBlocks
                    + " — the sea always stands at sea level and rides the tide.");

        if (waterLevelBlocks != WorldSetting.LAKE_LEVEL_UNDEFINED)
            throw new InternalException("Biome \"" + biomeName
                    + "\" declares both \"water_level_blocks\" and \"water_level_offset_blocks\""
                    + " — still water stands either at a fixed level or relative to its host, not both.");

        if (!biomeReliefStruct.isRelative())
            throw new InternalException("Biome \"" + biomeName
                    + "\" declares \"water_level_offset_blocks\" without relative \"relief\""
                    + " — a lake reads its level from the host ground beneath it, so it must lay its basin "
                    + "over that ground.");

        int heightRangeBlocks = WorldSetting.TERRAIN_MAX_HEIGHT_BLOCKS - WorldSetting.TERRAIN_MIN_HEIGHT_BLOCKS;

        if (Math.abs(offsetBlocks) >= heightRangeBlocks)
            throw new InternalException("Biome \"" + biomeName + "\" has \"water_level_offset_blocks\" " + offsetBlocks
                    + " — it must be smaller than the world's height range.");

        return offsetBlocks;
    }

    // Relief \\

    private static BiomeReliefStruct parseRelief(
            ArpgObjectStruct biomeArpg,
            String biomeName,
            boolean oceanWater,
            int mapColor) {

        if (!biomeArpg.has(WorldSetting.BIOME_KEY_RELIEF) || biomeArpg.get(WorldSetting.BIOME_KEY_RELIEF).isNull())
            return BiomeReliefStruct.NONE;

        ArpgObjectStruct reliefArpg = biomeArpg.getAsObject(WorldSetting.BIOME_KEY_RELIEF);

        boolean relative = ArpgUtility.getBoolean(reliefArpg, WorldSetting.BIOME_KEY_RELATIVE, false);
        float crown =
                ArpgUtility.getFloat(reliefArpg, WorldSetting.BIOME_KEY_CROWN, WorldSetting.DEFAULT_BIOME_RELIEF_CROWN);

        requireUnit(crown, biomeName, WorldSetting.BIOME_KEY_RELIEF, WorldSetting.BIOME_KEY_CROWN);

        if (!relative) {

            if (crown > 0f)
                throw new InternalException("Biome \"" + biomeName + "\" \"relief\" has \"crown\" " + crown
                        + " without \"relative\""
                        + " — only an offset laid over a host can gather toward its patch's heart.");

            return BiomeReliefStruct.NONE;
        }

        if (oceanWater)
            throw new InternalException("Biome \"" + biomeName
                    + "\" is an ocean with relative \"relief\" — the sea floor is laid absolutely, "
                    + "so its water always meets the sea level.");

        if (mapColor != WorldSetting.BIOME_MAP_COLOR_UNDEFINED)
            throw new InternalException("Biome \"" + biomeName
                    + "\" has relative \"relief\" and a \"map_color\" — a relative biome lays its "
                    + "height over a host, so it must be chained into one through \"probable_biomes\" "
                    + "rather than painted on the world map.");

        return new BiomeReliefStruct(true, crown);
    }

    // Terrain Features \\

    private static BiomeCliffStruct parseCliffs(ArpgObjectStruct biomeArpg, String biomeName) {

        if (!biomeArpg.has(WorldSetting.BIOME_KEY_CLIFFS) || biomeArpg.get(WorldSetting.BIOME_KEY_CLIFFS).isNull())
            return BiomeCliffStruct.NONE;

        ArpgObjectStruct cliffsArpg = biomeArpg.getAsObject(WorldSetting.BIOME_KEY_CLIFFS);

        float stepBlocks = ArpgUtility.getFloat(
                cliffsArpg, WorldSetting.BIOME_KEY_STEP_BLOCKS, WorldSetting.DEFAULT_BIOME_CLIFF_STEP_BLOCKS);
        float strength = ArpgUtility.getFloat(cliffsArpg, WorldSetting.BIOME_KEY_STRENGTH,
                WorldSetting.DEFAULT_BIOME_CLIFF_STRENGTH);
        float coverage = ArpgUtility.getFloat(cliffsArpg, WorldSetting.BIOME_KEY_COVERAGE,
                WorldSetting.DEFAULT_BIOME_CLIFF_COVERAGE);

        if (stepBlocks <= 0f)
            throw new InternalException("Biome \"" + biomeName
                    + "\" \"cliffs\" \"step_blocks\" must be greater than 0.");

        requireUnit(strength, biomeName, WorldSetting.BIOME_KEY_CLIFFS, WorldSetting.BIOME_KEY_STRENGTH);
        requireUnit(coverage, biomeName, WorldSetting.BIOME_KEY_CLIFFS, WorldSetting.BIOME_KEY_COVERAGE);

        return new BiomeCliffStruct(stepBlocks, strength, coverage);
    }

    private static BiomeRidgeStruct parseRidges(ArpgObjectStruct biomeArpg, String biomeName) {

        if (!biomeArpg.has(WorldSetting.BIOME_KEY_RIDGES) || biomeArpg.get(WorldSetting.BIOME_KEY_RIDGES).isNull())
            return BiomeRidgeStruct.NONE;

        ArpgObjectStruct ridgesArpg = biomeArpg.getAsObject(WorldSetting.BIOME_KEY_RIDGES);

        float amplitudeBlocks = ArpgUtility.getFloat(ridgesArpg, WorldSetting.BIOME_KEY_AMPLITUDE_BLOCKS, 0f);
        float wavelengthBlocks = ArpgUtility.getFloat(
                ridgesArpg, WorldSetting.BIOME_KEY_WAVELENGTH_BLOCKS,
                WorldSetting.DEFAULT_BIOME_RIDGE_WAVELENGTH_BLOCKS);

        if (amplitudeBlocks < 0f)
            throw new InternalException("Biome \"" + biomeName
                    + "\" \"ridges\" \"amplitude_blocks\" must not be negative.");

        if (wavelengthBlocks <= 0f)
            throw new InternalException("Biome \"" + biomeName
                    + "\" \"ridges\" \"wavelength_blocks\" must be greater than 0.");

        return new BiomeRidgeStruct(amplitudeBlocks, wavelengthBlocks);
    }

    private static BiomeCoastStruct parseCoast(ArpgObjectStruct biomeArpg, String biomeName, boolean oceanWater) {

        if (!biomeArpg.has(WorldSetting.BIOME_KEY_COAST) || biomeArpg.get(WorldSetting.BIOME_KEY_COAST).isNull())
            return BiomeCoastStruct.NONE;

        if (oceanWater)
            throw new InternalException("Biome \"" + biomeName
                    + "\" is an ocean and declares \"coast\" — coasts are declared by the land biomes "
                    + "an ocean borders.");

        ArpgObjectStruct coastArpg = biomeArpg.getAsObject(WorldSetting.BIOME_KEY_COAST);

        float cliffHeightBlocks = ArpgUtility.getFloat(coastArpg, WorldSetting.BIOME_KEY_CLIFF_HEIGHT_BLOCKS, 0f);
        float coverage = ArpgUtility.getFloat(coastArpg, WorldSetting.BIOME_KEY_COVERAGE,
                WorldSetting.DEFAULT_BIOME_COAST_COVERAGE);
        float overhangBlocks = ArpgUtility.getFloat(
                coastArpg, WorldSetting.BIOME_KEY_OVERHANG_BLOCKS, WorldSetting.DEFAULT_BIOME_COAST_OVERHANG_BLOCKS);
        float seaCaves = ArpgUtility.getFloat(coastArpg, WorldSetting.BIOME_KEY_SEA_CAVES,
                WorldSetting.DEFAULT_BIOME_COAST_SEA_CAVES);

        if (cliffHeightBlocks < 0f)
            throw new InternalException("Biome \"" + biomeName
                    + "\" \"coast\" \"cliff_height_blocks\" must not be negative.");

        if (overhangBlocks < 0f)
            throw new InternalException("Biome \"" + biomeName
                    + "\" \"coast\" \"overhang_blocks\" must not be negative.");

        requireUnit(coverage, biomeName, WorldSetting.BIOME_KEY_COAST, WorldSetting.BIOME_KEY_COVERAGE);
        requireUnit(seaCaves, biomeName, WorldSetting.BIOME_KEY_COAST, WorldSetting.BIOME_KEY_SEA_CAVES);

        return new BiomeCoastStruct(cliffHeightBlocks, coverage, overhangBlocks, seaCaves);
    }

    private static BiomeRiverStruct parseRiver(
            ArpgObjectStruct biomeArpg,
            String biomeName,
            boolean oceanWater,
            String surfaceBlockName,
            String underwaterBlockName,
            String rockBlockName) {

        boolean declared = biomeArpg.has(WorldSetting.BIOME_KEY_RIVER)
                && !biomeArpg.get(WorldSetting.BIOME_KEY_RIVER).isNull();

        if (declared && oceanWater)
            throw new InternalException("Biome \"" + biomeName
                    + "\" is an ocean and declares \"river\" — rivers run only on land and end at the sea.");

        ArpgObjectStruct riverArpg = declared ? biomeArpg.getAsObject(WorldSetting.BIOME_KEY_RIVER)
                : new ArpgObjectStruct();

        float runoff =
                ArpgUtility.getFloat(riverArpg, WorldSetting.BIOME_KEY_RUNOFF, WorldSetting.DEFAULT_BIOME_RIVER_RUNOFF);
        float meander = ArpgUtility.getFloat(riverArpg, WorldSetting.BIOME_KEY_MEANDER,
                WorldSetting.DEFAULT_BIOME_RIVER_MEANDER);
        int incisionBlocks = ArpgUtility.getInt(
                riverArpg, WorldSetting.BIOME_KEY_INCISION_BLOCKS, WorldSetting.DEFAULT_BIOME_RIVER_INCISION_BLOCKS);
        float wallSlope = ArpgUtility.getFloat(riverArpg, WorldSetting.BIOME_KEY_WALL_SLOPE,
                WorldSetting.DEFAULT_BIOME_RIVER_WALL_SLOPE);
        int floodplainBlocks = ArpgUtility.getInt(
                riverArpg, WorldSetting.BIOME_KEY_FLOODPLAIN_BLOCKS,
                WorldSetting.DEFAULT_BIOME_RIVER_FLOODPLAIN_BLOCKS);
        float widthScale = ArpgUtility.getFloat(
                riverArpg, WorldSetting.BIOME_KEY_WIDTH_SCALE, WorldSetting.DEFAULT_BIOME_RIVER_WIDTH_SCALE);
        float depthScale = ArpgUtility.getFloat(
                riverArpg, WorldSetting.BIOME_KEY_DEPTH_SCALE, WorldSetting.DEFAULT_BIOME_RIVER_DEPTH_SCALE);
        String bedBlockName = parseRiverBlockName(riverArpg, WorldSetting.BIOME_KEY_BED_BLOCK, underwaterBlockName);
        String bankBlockName = parseRiverBlockName(riverArpg, WorldSetting.BIOME_KEY_BANK_BLOCK, surfaceBlockName);
        String wallBlockName = parseRiverBlockName(riverArpg, WorldSetting.BIOME_KEY_WALL_BLOCK, rockBlockName);
        float underground = ArpgUtility.getFloat(
                riverArpg, WorldSetting.BIOME_KEY_UNDERGROUND, WorldSetting.DEFAULT_BIOME_RIVER_UNDERGROUND);
        int tunnelHeadroomBlocks = ArpgUtility.getInt(
                riverArpg, WorldSetting.BIOME_KEY_TUNNEL_HEADROOM_BLOCKS,
                WorldSetting.DEFAULT_BIOME_RIVER_TUNNEL_HEADROOM_BLOCKS);

        if (runoff < 0f)
            throw new InternalException("Biome \"" + biomeName + "\" \"river\" \"runoff\" must not be negative.");

        if (incisionBlocks < 0 || incisionBlocks > WorldSetting.RIVER_MAX_INCISION_BLOCKS)
            throw new InternalException("Biome \"" + biomeName + "\" \"river\" \"incision_blocks\" is " + incisionBlocks
                    + " — it must run from 0 to " + WorldSetting.RIVER_MAX_INCISION_BLOCKS + ".");

        if (wallSlope <= 0f)
            throw new InternalException("Biome \"" + biomeName + "\" \"river\" \"wall_slope\" must be greater than 0.");

        if (floodplainBlocks < 0 || floodplainBlocks > WorldSetting.RIVER_MAX_FLOODPLAIN_BLOCKS)
            throw new InternalException("Biome \"" + biomeName + "\" \"river\" \"floodplain_blocks\" is "
                    + floodplainBlocks
                    + " — it must run from 0 to " + WorldSetting.RIVER_MAX_FLOODPLAIN_BLOCKS + ".");

        if (widthScale <= 0f)
            throw new InternalException("Biome \"" + biomeName
                    + "\" \"river\" \"width_scale\" must be greater than 0.");

        if (depthScale <= 0f)
            throw new InternalException("Biome \"" + biomeName
                    + "\" \"river\" \"depth_scale\" must be greater than 0.");

        if (tunnelHeadroomBlocks < WorldSetting.RIVER_TUNNEL_MIN_HEADROOM_BLOCKS)
            throw new InternalException("Biome \"" + biomeName
                    + "\" \"river\" \"tunnel_headroom_blocks\" must be at least "
                    + WorldSetting.RIVER_TUNNEL_MIN_HEADROOM_BLOCKS + ".");

        requireUnit(meander, biomeName, WorldSetting.BIOME_KEY_RIVER, WorldSetting.BIOME_KEY_MEANDER);
        requireUnit(underground, biomeName, WorldSetting.BIOME_KEY_RIVER, WorldSetting.BIOME_KEY_UNDERGROUND);

        return new BiomeRiverStruct(
                runoff, meander, incisionBlocks, wallSlope, floodplainBlocks, widthScale, depthScale,
                bedBlockName, bankBlockName, wallBlockName, underground, tunnelHeadroomBlocks);
    }

    private static BiomeCaveStruct parseCaves(ArpgObjectStruct biomeArpg, String biomeName) {

        if (!biomeArpg.has(WorldSetting.BIOME_KEY_CAVES) || biomeArpg.get(WorldSetting.BIOME_KEY_CAVES).isNull())
            return BiomeCaveStruct.DEFAULT;

        ArpgObjectStruct cavesArpg = biomeArpg.getAsObject(WorldSetting.BIOME_KEY_CAVES);

        float tunnels = ArpgUtility.getFloat(cavesArpg, WorldSetting.BIOME_KEY_TUNNELS,
                WorldSetting.DEFAULT_BIOME_CAVE_TUNNELS);
        float caverns = ArpgUtility.getFloat(cavesArpg, WorldSetting.BIOME_KEY_CAVERNS,
                WorldSetting.DEFAULT_BIOME_CAVE_CAVERNS);
        float noodles = ArpgUtility.getFloat(cavesArpg, WorldSetting.BIOME_KEY_NOODLES,
                WorldSetting.DEFAULT_BIOME_CAVE_NOODLES);
        float lakes =
                ArpgUtility.getFloat(cavesArpg, WorldSetting.BIOME_KEY_LAKES, WorldSetting.DEFAULT_BIOME_CAVE_LAKES);
        int minHeightBlocks = ArpgUtility.getInt(
                cavesArpg, WorldSetting.BIOME_KEY_MIN_HEIGHT_BLOCKS, WorldSetting.DEFAULT_BIOME_CAVE_MIN_HEIGHT_BLOCKS);
        int maxDepthBlocks = ArpgUtility.getInt(
                cavesArpg, WorldSetting.BIOME_KEY_MAX_DEPTH_BLOCKS, WorldSetting.DEFAULT_BIOME_CAVE_MAX_DEPTH_BLOCKS);
        boolean entrances = ArpgUtility.getBoolean(
                cavesArpg, WorldSetting.BIOME_KEY_ENTRANCES, WorldSetting.DEFAULT_BIOME_CAVE_ENTRANCES);

        requireUnit(tunnels, biomeName, WorldSetting.BIOME_KEY_CAVES, WorldSetting.BIOME_KEY_TUNNELS);
        requireUnit(caverns, biomeName, WorldSetting.BIOME_KEY_CAVES, WorldSetting.BIOME_KEY_CAVERNS);
        requireUnit(noodles, biomeName, WorldSetting.BIOME_KEY_CAVES, WorldSetting.BIOME_KEY_NOODLES);
        requireUnit(lakes, biomeName, WorldSetting.BIOME_KEY_CAVES, WorldSetting.BIOME_KEY_LAKES);

        if (minHeightBlocks < 0)
            throw new InternalException("Biome \"" + biomeName
                    + "\" \"caves\" \"min_height_blocks\" must not be negative.");

        if (maxDepthBlocks <= 0)
            throw new InternalException("Biome \"" + biomeName
                    + "\" \"caves\" \"max_depth_blocks\" must be greater than 0.");

        return new BiomeCaveStruct(tunnels, caverns, noodles, lakes, minHeightBlocks, maxDepthBlocks, entrances);
    }

    private static ObjectArrayList<BiomeCaveBiomeStruct> parseCaveBiomes(ArpgObjectStruct biomeArpg, String biomeName) {

        ObjectArrayList<BiomeCaveBiomeStruct> caveBiomes = new ObjectArrayList<>();

        if (!ArpgUtility.hasArray(biomeArpg, WorldSetting.BIOME_KEY_CAVE_BIOMES))
            return caveBiomes;

        ArpgArrayStruct caveBiomeArray = biomeArpg.getAsArray(WorldSetting.BIOME_KEY_CAVE_BIOMES);
        float chanceTotal = 0f;

        if (caveBiomeArray.size() > WorldSetting.BIOME_MAX_CAVE_BIOMES)
            throw new InternalException("Biome \"" + biomeName + "\" declares " + caveBiomeArray.size()
                    + " \"cave_biomes\" — no more than "
                    + WorldSetting.BIOME_MAX_CAVE_BIOMES + " are allowed.");

        for (ArpgElementStruct element : caveBiomeArray) {

            BiomeCaveBiomeStruct biomeCaveBiomeStruct = parseCaveBiome(element.getAsObject(), biomeName);

            chanceTotal += biomeCaveBiomeStruct.getChance();

            if (chanceTotal > 1f)
                throw new InternalException("Biome \"" + biomeName + "\" \"cave_biomes\" chances sum to " + chanceTotal
                        + ", which exceeds 1.0 — they share the regions beneath the biome.");

            caveBiomes.add(biomeCaveBiomeStruct);
        }

        return caveBiomes;
    }

    private static BiomeCaveBiomeStruct parseCaveBiome(ArpgObjectStruct entryArpg, String biomeName) {

        String caveBiomeName = requireString(entryArpg, WorldSetting.BIOME_KEY_CAVE_BIOME, biomeName,
                WorldSetting.BIOME_KEY_CAVE_BIOMES);

        float chance = ArpgUtility.getFloat(entryArpg, WorldSetting.BIOME_KEY_CHANCE,
                WorldSetting.DEFAULT_BIOME_CAVE_BIOME_CHANCE);
        int minHeightBlocks = ArpgUtility.getInt(
                entryArpg, WorldSetting.BIOME_KEY_MIN_HEIGHT_BLOCKS,
                WorldSetting.DEFAULT_BIOME_CAVE_BIOME_MIN_HEIGHT_BLOCKS);
        int maxHeightBlocks = ArpgUtility.getInt(
                entryArpg, WorldSetting.BIOME_KEY_MAX_HEIGHT_BLOCKS,
                WorldSetting.DEFAULT_BIOME_CAVE_BIOME_MAX_HEIGHT_BLOCKS);
        int maxDepthBlocks = ArpgUtility.getInt(
                entryArpg, WorldSetting.BIOME_KEY_MAX_DEPTH_BLOCKS,
                WorldSetting.DEFAULT_BIOME_CAVE_BIOME_MAX_DEPTH_BLOCKS);

        if (chance <= 0f || chance > 1f)
            throw new InternalException("Biome \"" + biomeName + "\" \"cave_biomes\" entry \"" + caveBiomeName
                    + "\" has chance " + chance
                    + " — chance must be greater than 0 and no more than 1.");

        if (maxHeightBlocks < minHeightBlocks)
            throw new InternalException("Biome \"" + biomeName + "\" \"cave_biomes\" entry \"" + caveBiomeName
                    + "\" has \"max_height_blocks\" "
                    + maxHeightBlocks + ", below its \"min_height_blocks\" " + minHeightBlocks + ".");

        if (maxDepthBlocks <= 0)
            throw new InternalException("Biome \"" + biomeName + "\" \"cave_biomes\" entry \"" + caveBiomeName
                    + "\" must have \"max_depth_blocks\" "
                    + "greater than 0.");

        return new BiomeCaveBiomeStruct(caveBiomeName, chance, minHeightBlocks, maxHeightBlocks, maxDepthBlocks);
    }

    public static ObjectArrayList<BiomeVeinStruct> parseVeins(
            ArpgObjectStruct biomeArpg,
            String biomeName,
            int maxVeins) {

        ObjectArrayList<BiomeVeinStruct> veins = new ObjectArrayList<>();

        if (!biomeArpg.has(WorldSetting.BIOME_KEY_VEINS))
            return veins;

        ArpgArrayStruct veinArray = biomeArpg.getAsArray(WorldSetting.BIOME_KEY_VEINS);

        if (veinArray.size() > maxVeins)
            throw new InternalException("Biome \"" + biomeName + "\" declares " + veinArray.size()
                    + " \"veins\" — no more than "
                    + maxVeins + " are allowed.");

        for (ArpgElementStruct element : veinArray)
            veins.add(parseVein(element.getAsObject(), biomeName));

        return veins;
    }

    // Architectures \\

    private static ObjectArrayList<String> parseArchitectures(ArpgObjectStruct biomeArpg) {

        ObjectArrayList<String> architectureNames = new ObjectArrayList<>();

        if (!ArpgUtility.hasArray(biomeArpg, WorldSetting.BIOME_KEY_ARCHITECTURES))
            return architectureNames;

        for (ArpgElementStruct element : biomeArpg.getAsArray(WorldSetting.BIOME_KEY_ARCHITECTURES))
            architectureNames.add(element.getAsString());

        return architectureNames;
    }

    // Trees \\

    private static ObjectArrayList<BiomeTreeStruct> parseTrees(ArpgObjectStruct biomeArpg, String biomeName) {

        ObjectArrayList<BiomeTreeStruct> trees = new ObjectArrayList<>();

        if (!biomeArpg.has(WorldSetting.BIOME_KEY_TREES))
            return trees;

        ArpgArrayStruct treeArray = biomeArpg.getAsArray(WorldSetting.BIOME_KEY_TREES);

        if (treeArray.size() > WorldSetting.BIOME_MAX_TREE_KINDS)
            throw new InternalException("Biome \"" + biomeName + "\" declares " + treeArray.size()
                    + " \"trees\" — no more than "
                    + WorldSetting.BIOME_MAX_TREE_KINDS + " are allowed.");

        for (ArpgElementStruct element : treeArray)
            trees.add(parseTree(element.getAsObject(), biomeName));

        return trees;
    }

    private static BiomeTreeStruct parseTree(ArpgObjectStruct treeArpg, String biomeName) {

        String treeName = requireString(treeArpg, WorldSetting.BIOME_KEY_TREE, biomeName, WorldSetting.BIOME_KEY_TREES);
        String distributionName = ArpgUtility.getString(
                treeArpg, WorldSetting.BIOME_KEY_DISTRIBUTION, WorldSetting.DEFAULT_BIOME_TREE_DISTRIBUTION);
        TreeDistribution distribution = null;

        for (TreeDistribution candidate : TreeDistribution.values())
            if (candidate.name().equalsIgnoreCase(distributionName))
                distribution = candidate;

        if (distribution == null)
            throw new InternalException("Biome \"" + biomeName + "\" \"trees\" entry \"" + treeName
                    + "\" has unknown \"distribution\" \""
                    + distributionName + "\".");

        int spacingBlocks = ArpgUtility.getInt(
                treeArpg, WorldSetting.BIOME_KEY_SPACING_BLOCKS, WorldSetting.DEFAULT_BIOME_TREE_SPACING_BLOCKS);
        float chance =
                ArpgUtility.getFloat(treeArpg, WorldSetting.BIOME_KEY_CHANCE, WorldSetting.DEFAULT_BIOME_TREE_CHANCE);
        float clusterRadiusBlocks = ArpgUtility.getFloat(
                treeArpg, WorldSetting.BIOME_KEY_CLUSTER_RADIUS_BLOCKS,
                WorldSetting.DEFAULT_BIOME_TREE_CLUSTER_RADIUS_BLOCKS);
        int minClusterTrees = WorldSetting.DEFAULT_BIOME_TREE_MIN_CLUSTER_TREES;
        int maxClusterTrees = WorldSetting.DEFAULT_BIOME_TREE_MAX_CLUSTER_TREES;
        float patchWavelengthBlocks = ArpgUtility.getFloat(
                treeArpg, WorldSetting.BIOME_KEY_PATCH_WAVELENGTH_BLOCKS,
                WorldSetting.DEFAULT_BIOME_TREE_PATCH_WAVELENGTH_BLOCKS);
        float patchCoverage = ArpgUtility.getFloat(
                treeArpg, WorldSetting.BIOME_KEY_PATCH_COVERAGE, WorldSetting.DEFAULT_BIOME_TREE_PATCH_COVERAGE);

        if (ArpgUtility.hasArray(treeArpg, WorldSetting.BIOME_KEY_CLUSTER_TREES)) {

            ArpgArrayStruct clusterTrees = treeArpg.getAsArray(WorldSetting.BIOME_KEY_CLUSTER_TREES);

            if (clusterTrees.size() != EngineSetting.RANGE_ENDS)
                throw new InternalException("Biome \"" + biomeName + "\" \"trees\" entry \"" + treeName
                        + "\" \"cluster_trees\" must be a "
                        + "[min, max] pair.");

            minClusterTrees = clusterTrees.get(0).getAsInt();
            maxClusterTrees = clusterTrees.get(1).getAsInt();
        }

        if (spacingBlocks < WorldSetting.BIOME_MIN_TREE_SPACING_BLOCKS)
            throw new InternalException("Biome \"" + biomeName + "\" \"trees\" entry \"" + treeName
                    + "\" must have \"spacing_blocks\" of at least "
                    + WorldSetting.BIOME_MIN_TREE_SPACING_BLOCKS + ".");

        requireUnit(chance, biomeName, WorldSetting.BIOME_KEY_TREES, WorldSetting.BIOME_KEY_CHANCE);
        requireUnit(patchCoverage, biomeName, WorldSetting.BIOME_KEY_TREES, WorldSetting.BIOME_KEY_PATCH_COVERAGE);

        if (clusterRadiusBlocks < 0f || clusterRadiusBlocks > WorldSetting.BIOME_MAX_TREE_CLUSTER_RADIUS_BLOCKS)
            throw new InternalException("Biome \"" + biomeName + "\" \"trees\" entry \"" + treeName
                    + "\" must have \"cluster_radius_blocks\" from 0 to "
                    + WorldSetting.BIOME_MAX_TREE_CLUSTER_RADIUS_BLOCKS + ".");

        if (minClusterTrees < 1 || maxClusterTrees < minClusterTrees
                || maxClusterTrees > WorldSetting.BIOME_MAX_CLUSTER_TREES)
            throw new InternalException("Biome \"" + biomeName + "\" \"trees\" entry \"" + treeName
                    + "\" \"cluster_trees\" must run from 1 up to "
                    + WorldSetting.BIOME_MAX_CLUSTER_TREES + ", its maximum no lower than its minimum.");

        if (patchWavelengthBlocks <= 0f)
            throw new InternalException("Biome \"" + biomeName + "\" \"trees\" entry \"" + treeName
                    + "\" must have \"patch_wavelength_blocks\" "
                    + "greater than 0.");

        return new BiomeTreeStruct(
                treeName, distribution, spacingBlocks, chance, clusterRadiusBlocks,
                minClusterTrees, maxClusterTrees, patchWavelengthBlocks, patchCoverage);
    }

    private static BiomeVeinStruct parseVein(ArpgObjectStruct veinArpg, String biomeName) {

        String contentName =
                requireString(veinArpg, WorldSetting.BIOME_KEY_CONTENT, biomeName, WorldSetting.BIOME_KEY_VEINS);

        float abundance = ArpgUtility.getFloat(veinArpg, WorldSetting.BIOME_KEY_ABUNDANCE,
                WorldSetting.DEFAULT_BIOME_VEIN_ABUNDANCE);
        float thicknessBlocks = ArpgUtility.getFloat(
                veinArpg, WorldSetting.BIOME_KEY_THICKNESS_BLOCKS, WorldSetting.DEFAULT_BIOME_VEIN_THICKNESS_BLOCKS);
        int minHeightBlocks = ArpgUtility.getInt(
                veinArpg, WorldSetting.BIOME_KEY_MIN_HEIGHT_BLOCKS, WorldSetting.DEFAULT_BIOME_VEIN_MIN_HEIGHT_BLOCKS);
        int maxHeightBlocks = ArpgUtility.getInt(
                veinArpg, WorldSetting.BIOME_KEY_MAX_HEIGHT_BLOCKS, WorldSetting.DEFAULT_BIOME_VEIN_MAX_HEIGHT_BLOCKS);
        int maxDepthBlocks = ArpgUtility.getInt(
                veinArpg, WorldSetting.BIOME_KEY_MAX_DEPTH_BLOCKS, WorldSetting.DEFAULT_BIOME_VEIN_MAX_DEPTH_BLOCKS);

        requireUnit(abundance, biomeName, WorldSetting.BIOME_KEY_VEINS, WorldSetting.BIOME_KEY_ABUNDANCE);

        if (thicknessBlocks <= 0f)
            throw new InternalException("Biome \"" + biomeName + "\" \"veins\" entry \"" + contentName
                    + "\" must have \"thickness_blocks\" "
                    + "greater than 0.");

        if (maxHeightBlocks < minHeightBlocks)
            throw new InternalException("Biome \"" + biomeName + "\" \"veins\" entry \"" + contentName
                    + "\" has \"max_height_blocks\" "
                    + maxHeightBlocks + ", below its \"min_height_blocks\" " + minHeightBlocks + ".");

        if (maxDepthBlocks <= 0)
            throw new InternalException("Biome \"" + biomeName + "\" \"veins\" entry \"" + contentName
                    + "\" must have \"max_depth_blocks\" "
                    + "greater than 0.");

        return new BiomeVeinStruct(
                contentName, abundance, thicknessBlocks, minHeightBlocks, maxHeightBlocks, maxDepthBlocks);
    }

    // Terrain Shape \\

    private static LinearSpline parseSpline(
            ArpgObjectStruct biomeArpg,
            String field,
            String xKey,
            String yKey,
            LinearSpline defaultSpline,
            String biomeName) {

        if (!biomeArpg.has(field) || biomeArpg.get(field).isNull())
            return defaultSpline;

        ArpgObjectStruct splineArpg = biomeArpg.getAsObject(field);

        if (!splineArpg.has(xKey) || !splineArpg.has(yKey))
            throw new InternalException("Biome \"" + biomeName + "\" \"" + field + "\" must declare both \"" + xKey
                    + "\" and \"" + yKey + "\".");

        float[] x = parseFloatArray(splineArpg.getAsArray(xKey));
        float[] y = parseFloatArray(splineArpg.getAsArray(yKey));

        if (x.length != y.length)
            throw new InternalException("Biome \"" + biomeName + "\" \"" + field + "\" has " + x.length + " \"" + xKey
                    + "\" entries but "
                    + y.length + " \"" + yKey + "\" entries — they must match.");

        if (x.length < EngineSetting.POINTS_PER_SEGMENT)
            throw new InternalException("Biome \"" + biomeName + "\" \"" + field + "\" needs at least "
                    + EngineSetting.POINTS_PER_SEGMENT + " control points.");

        for (int i = 1; i < x.length; i++)
            if (x[i] <= x[i - 1])
                throw new InternalException("Biome \"" + biomeName + "\" \"" + field + "\" \"" + xKey
                        + "\" values must be strictly increasing.");

        return new LinearSpline(x, y);
    }

    private static float[] parseFloatArray(ArpgArrayStruct array) {

        float[] result = new float[array.size()];

        for (int i = 0; i < array.size(); i++)
            result[i] = array.get(i).getAsFloat();

        return result;
    }

    // Terrain Blocks \\

    private static String parseBlockName(ArpgObjectStruct biomeArpg, String field, String fallback) {
        return biomeArpg.has(field) ? biomeArpg.get(field).getAsString() : fallback;
    }

    private static String parseRiverBlockName(ArpgObjectStruct riverArpg, String field, String fallback) {

        String blockName = parseBlockName(riverArpg, field, fallback);

        return blockName.isEmpty() ? fallback : blockName;
    }

    // Utility \\

    private static String requireString(ArpgObjectStruct entryArpg, String key, String biomeName, String field) {

        if (!entryArpg.has(key))
            throw new InternalException("Biome \"" + biomeName + "\" \"" + field + "\" entry is missing required \""
                    + key + "\" field.");

        return entryArpg.get(key).getAsString();
    }

    private static void requireUnit(float value, String biomeName, String field, String key) {
        if (value < 0f || value > 1f)
            throw new InternalException("Biome \"" + biomeName + "\" \"" + field + "\" \"" + key + "\" is " + value
                    + " — it must run from 0 to 1.");
    }

    private static void requireEdgeRange(
            float value,
            boolean allowZero,
            String biomeName,
            String field,
            String key) {
        if ((allowZero ? value < 0f : value <= 0f) || value > 1f)
            throw new InternalException("Biome \"" + biomeName + "\" " + field + " \"" + key + "\" is " + value
                    + " — it must be "
                    + (allowZero ? "from 0" : "greater than 0") + " and no more than 1.");
    }
}
