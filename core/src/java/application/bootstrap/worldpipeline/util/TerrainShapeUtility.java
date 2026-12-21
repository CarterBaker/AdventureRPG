package application.bootstrap.worldpipeline.util;

import application.bootstrap.oceanpipeline.OceanSetting;
import application.bootstrap.worldpipeline.WorldSetting;
import application.bootstrap.worldpipeline.biome.BiomeBlendStruct;
import application.bootstrap.worldpipeline.biome.BiomeCaveStruct;
import application.bootstrap.worldpipeline.biome.BiomeCliffStruct;
import application.bootstrap.worldpipeline.biome.BiomeCoastStruct;
import application.bootstrap.worldpipeline.biome.BiomeHandle;
import application.bootstrap.worldpipeline.biome.BiomeRidgeStruct;
import application.bootstrap.worldpipeline.world.SurfacePointStruct;
import application.bootstrap.worldpipeline.world.TerrainFeatureStruct;
import engine.root.EngineSetting;
import engine.root.EngineUtility;
import engine.util.mathematics.curves.CurveUtility;
import engine.util.mathematics.extras.LinearSpline;

public final class TerrainShapeUtility extends EngineUtility {

    /*
     * Combines the continentalness, erosion and peaks-valleys noise fields with
     * the biome field to produce ground height. The noise is identical
     * everywhere; only each biome's curves differ. Absolute biomes lay the
     * ground, each weighted by the share of it it holds; relative biomes lay
     * their curves as offsets over that ground, shaped across their patches by
     * their crown and the crest of the patch, so hills roll up from their host,
     * lake basins sink into it, and either breaks sharp only where its edge
     * does. Blended small-scale detail and ridged layers follow. The ground is
     * then shaped in a fixed order: cliff terraces break its smooth macro
     * slopes into ledges and sheer risers before ridges are laid over them, sea
     * cliffs lift sheer from that broad shoreline wherever the sea is near and
     * plunge into deep water at their toe, fine detail roughens it all, and
     * still water floods the ground below its level within its reach and holds
     * a rim around it. Coverage masks decide where cliffs and sea cliffs stand,
     * so they come and go along a range or a coastline. The world's height
     * layer then lifts or sinks each biome's macro height: land toward the
     * height limit or the shore, the sea floor toward the surface or the bottom
     * of the world, each only as far as its share of the way, and only where
     * its own kind holds the position, so shores stay where the biome map draws
     * them and islands still break the surface.
     */

    // Continentalness
    public static final LinearSpline DEFAULT_CONTINENTALNESS_SPLINE = new LinearSpline(
            WorldSetting.TERRAIN_CONTINENTALNESS_SPLINE_X,
            WorldSetting.TERRAIN_CONTINENTALNESS_SPLINE_HEIGHT_BLOCKS);

    // Spline
    public static final LinearSpline DEFAULT_EROSION_SPLINE = new LinearSpline(
            WorldSetting.TERRAIN_EROSION_SPLINE_X,
            WorldSetting.TERRAIN_EROSION_SPLINE_AMPLITUDE_BLOCKS);

    // Peaks and Valleys
    public static final LinearSpline DEFAULT_PEAKS_VALLEYS_SPLINE = new LinearSpline(
            WorldSetting.TERRAIN_PV_SPLINE_X,
            WorldSetting.TERRAIN_PV_SPLINE_CONTRIBUTION);

    // Macro Shape \\

    public static float computeMacroShapeBlocks(
            long seed, SurfacePointStruct surfacePointStruct,
            BiomeBlendStruct biomeBlendStruct,
            float elevation) {
        return computeShapeBlocks(seed, surfacePointStruct, biomeBlendStruct, elevation, true);
    }

    public static float computeBaseShapeBlocks(
            long seed, SurfacePointStruct surfacePointStruct,
            BiomeBlendStruct biomeBlendStruct,
            float elevation) {
        return computeShapeBlocks(seed, surfacePointStruct, biomeBlendStruct, elevation, false);
    }

    private static float computeShapeBlocks(
            long seed, SurfacePointStruct surfacePointStruct,
            BiomeBlendStruct biomeBlendStruct,
            float elevation,
            boolean withRelief) {

        if (biomeBlendStruct.isEmpty())
            return WorldSetting.TERRAIN_SEA_LEVEL_BLOCKS;

        float continentalness = sampleContinentalness(seed, surfacePointStruct);
        float erosion = sampleErosion(seed, surfacePointStruct);
        float ridge = sampleRidge(seed, surfacePointStruct);

        float oceanWeight = biomeBlendStruct.getOceanWeight();
        float landReach = computeElevationReach(1f - oceanWeight);
        float oceanReach = computeElevationReach(oceanWeight);

        float seaLevel = WorldSetting.TERRAIN_SEA_LEVEL_BLOCKS;
        float groundHeight = 0f;

        for (int i = 0; i < biomeBlendStruct.getBaseCount(); i++) {

            BiomeHandle biomeHandle = biomeBlendStruct.getBaseBiome(i);
            float biomeHeight = seaLevel + computeCurveBlocks(biomeHandle, continentalness, erosion, ridge, seaLevel);

            float elevatedHeight = biomeHandle.hasOceanWater()
                    ? elevateOcean(biomeHeight, elevation * oceanReach)
                    : elevateLand(biomeHeight, elevation * landReach);

            groundHeight += elevatedHeight * biomeBlendStruct.getBaseWeight(i);
        }

        if (!withRelief)
            return groundHeight;

        float height = groundHeight;

        for (int i = 0; i < biomeBlendStruct.getCount(); i++) {

            BiomeHandle biomeHandle = biomeBlendStruct.getBiome(i);

            if (!biomeHandle.isRelative())
                continue;

            float crownHold = 1f - biomeHandle.getRelief().getCrown() * (1f - biomeBlendStruct.getCrest(i));

            height += computeReliefBlocks(biomeBlendStruct, i, continentalness, erosion, ridge, groundHeight)
                    * crownHold * biomeBlendStruct.getWeight(i);
        }

        return height;
    }

    // Macro Fields \\

    public static float sampleContinentalness(
            long seed, SurfacePointStruct surfacePointStruct) {
        return TerrainNoiseUtility.sampleFractal(
                seed ^ WorldSetting.TERRAIN_CONTINENTALNESS_SEED_SALT,
                surfacePointStruct,
                WorldSetting.TERRAIN_CONTINENTALNESS_WAVELENGTH_BLOCKS,
                WorldSetting.TERRAIN_CONTINENTALNESS_OCTAVES,
                WorldSetting.TERRAIN_CONTINENTALNESS_PERSISTENCE,
                WorldSetting.TERRAIN_CONTINENTALNESS_LACUNARITY);
    }

    public static float sampleErosion(
            long seed, SurfacePointStruct surfacePointStruct) {
        return TerrainNoiseUtility.sampleFractal(
                seed ^ WorldSetting.TERRAIN_EROSION_SEED_SALT,
                surfacePointStruct,
                WorldSetting.TERRAIN_EROSION_WAVELENGTH_BLOCKS,
                WorldSetting.TERRAIN_EROSION_OCTAVES,
                WorldSetting.TERRAIN_EROSION_PERSISTENCE,
                WorldSetting.TERRAIN_EROSION_LACUNARITY);
    }

    public static float sampleRidge(
            long seed, SurfacePointStruct surfacePointStruct) {

        float peaksValleysRaw = TerrainNoiseUtility.sampleFractal(
                seed ^ WorldSetting.TERRAIN_PV_SEED_SALT,
                surfacePointStruct,
                WorldSetting.TERRAIN_PV_WAVELENGTH_BLOCKS,
                WorldSetting.TERRAIN_PV_OCTAVES,
                WorldSetting.TERRAIN_PV_PERSISTENCE,
                WorldSetting.TERRAIN_PV_LACUNARITY);

        return 1f - Math.abs(peaksValleysRaw);
    }

    // Drainage \\

    public static float sampleDrainageRoughness(
            long seed, SurfacePointStruct surfacePointStruct) {
        return TerrainNoiseUtility.sampleFractal(
                seed ^ WorldSetting.RIVER_ROUGHNESS_SALT,
                surfacePointStruct,
                WorldSetting.RIVER_ROUGHNESS_WAVELENGTH_BLOCKS,
                WorldSetting.RIVER_ROUGHNESS_OCTAVES,
                WorldSetting.RIVER_ROUGHNESS_PERSISTENCE,
                WorldSetting.RIVER_ROUGHNESS_LACUNARITY);
    }

    public static float computeDrainageHeightBlocks(
            BiomeHandle biomeHandle,
            float continentalness,
            float erosion,
            float elevation) {

        if (biomeHandle.getWaterLevelBlocks() != WorldSetting.LAKE_LEVEL_UNDEFINED)
            return biomeHandle.getWaterLevelBlocks();

        float seaLevel = WorldSetting.TERRAIN_SEA_LEVEL_BLOCKS;
        float biomeHeight = seaLevel + computeCurveBlocks(
                biomeHandle, continentalness, erosion, WorldSetting.RIVER_PROXY_RIDGE, seaLevel);

        return elevateLand(biomeHeight, elevation);
    }

    private static float computeReliefBlocks(
            BiomeBlendStruct biomeBlendStruct,
            int index,
            float continentalness,
            float erosion,
            float ridge,
            float groundHeight) {

        float offset = computeCurveBlocks(biomeBlendStruct.getBiome(index), continentalness, erosion, ridge, 0f);
        int waterLevel = biomeBlendStruct.getWaterLevelBlocks(index);

        if (!biomeBlendStruct.getBiome(index).hasRelativeStillWater()
                || waterLevel == WorldSetting.LAKE_LEVEL_UNDEFINED)
            return offset;

        return offset + waterLevel - groundHeight;
    }

    private static float computeCurveBlocks(
            BiomeHandle biomeHandle,
            float continentalness,
            float erosion,
            float ridge,
            float datumBlocks) {

        float baseHeight = biomeHandle.getContinentalnessSpline().evaluate(continentalness);
        float erosionAmplitude = biomeHandle.getErosionSpline().evaluate(erosion);
        float peaksValleysContribution = biomeHandle.getPeaksValleysSpline().evaluate(ridge) * erosionAmplitude;

        return (baseHeight - datumBlocks + peaksValleysContribution) * biomeHandle.getTerrainHeightScale();
    }

    // Elevation \\

    private static float computeElevationReach(float kindWeight) {

        float start = WorldSetting.TERRAIN_ELEVATION_SHORE_FADE_START;

        return CurveUtility.smoothstepClamped((kindWeight - start) / (1f - start));
    }

    private static float elevateLand(float heightBlocks, float elevation) {

        if (elevation > 0f)
            return pullToward(heightBlocks, WorldSetting.TERRAIN_MAX_HEIGHT_BLOCKS,
                    elevation * WorldSetting.TERRAIN_ELEVATION_LAND_RAISE_SHARE);

        return pullToward(heightBlocks,
                WorldSetting.TERRAIN_SEA_LEVEL_BLOCKS + WorldSetting.TERRAIN_ELEVATION_LAND_FLOOR_BLOCKS,
                -elevation * WorldSetting.TERRAIN_ELEVATION_LAND_LOWER_SHARE);
    }

    private static float elevateOcean(float heightBlocks, float elevation) {

        if (elevation > 0f)
            return pullToward(heightBlocks,
                    WorldSetting.TERRAIN_SEA_LEVEL_BLOCKS - WorldSetting.TERRAIN_ELEVATION_OCEAN_CEILING_BLOCKS,
                    elevation * WorldSetting.TERRAIN_ELEVATION_OCEAN_RAISE_SHARE);

        return pullToward(heightBlocks, WorldSetting.TERRAIN_MIN_HEIGHT_BLOCKS,
                -elevation * WorldSetting.TERRAIN_ELEVATION_OCEAN_DEEPEN_SHARE);
    }

    private static float pullToward(float heightBlocks, float limitBlocks, float fraction) {

        if (fraction <= 0f)
            return heightBlocks;

        float pulled = heightBlocks + (limitBlocks - heightBlocks) * fraction;

        return limitBlocks >= heightBlocks
                ? Math.max(heightBlocks, pulled)
                : Math.min(heightBlocks, pulled);
    }

    // Features \\

    public static void resolveFeatures(
            long seed, SurfacePointStruct surfacePointStruct,
            BiomeBlendStruct biomeBlendStruct,
            TerrainFeatureStruct outTerrainFeatureStruct) {

        outTerrainFeatureStruct.coastalWeight = biomeBlendStruct.isEmpty() ? 0f : biomeBlendStruct.getCoastalWeight();
        outTerrainFeatureStruct.oceanWeight = biomeBlendStruct.isEmpty() ? 0f : biomeBlendStruct.getOceanWeight();
        outTerrainFeatureStruct.clearLayers();

        resolveDetail(biomeBlendStruct, outTerrainFeatureStruct);
        resolveRidges(biomeBlendStruct, outTerrainFeatureStruct);
        resolveCliffs(seed, surfacePointStruct, biomeBlendStruct, outTerrainFeatureStruct);
        resolveCoast(seed, surfacePointStruct, biomeBlendStruct, outTerrainFeatureStruct);
        resolveCaves(biomeBlendStruct, outTerrainFeatureStruct);
        resolveLake(biomeBlendStruct, outTerrainFeatureStruct);
    }

    private static void resolveDetail(BiomeBlendStruct biomeBlendStruct, TerrainFeatureStruct outTerrainFeatureStruct) {
        for (int i = 0; i < biomeBlendStruct.getCount(); i++) {

            BiomeHandle biomeHandle = biomeBlendStruct.getBiome(i);

            outTerrainFeatureStruct.addDetailLayer(
                    biomeHandle.getDetailWavelengthBlocks(),
                    biomeHandle.getDetailAmplitudeBlocks() * biomeHandle.getTerrainHeightScale()
                    * biomeBlendStruct.getWeight(i));
        }
    }

    private static void resolveRidges(BiomeBlendStruct biomeBlendStruct, TerrainFeatureStruct outTerrainFeatureStruct) {
        for (int i = 0; i < biomeBlendStruct.getCount(); i++) {

            BiomeHandle biomeHandle = biomeBlendStruct.getBiome(i);
            BiomeRidgeStruct biomeRidgeStruct = biomeHandle.getRidges();

            outTerrainFeatureStruct.addRidgeLayer(
                    biomeRidgeStruct.getWavelengthBlocks(),
                    biomeRidgeStruct.getAmplitudeBlocks() * biomeHandle.getTerrainHeightScale()
                    * biomeBlendStruct.getWeight(i));
        }
    }

    private static void resolveCliffs(
            long seed,
            SurfacePointStruct surfacePointStruct,
            BiomeBlendStruct biomeBlendStruct,
            TerrainFeatureStruct outTerrainFeatureStruct) {

        float strength = 0f;
        float coverage = 0f;

        for (int i = 0; i < biomeBlendStruct.getCount(); i++) {

            BiomeCliffStruct biomeCliffStruct = biomeBlendStruct.getBiome(i).getCliffs();

            if (!biomeCliffStruct.hasCliffs())
                continue;

            float share = biomeCliffStruct.getStrength() * biomeBlendStruct.getWeight(i);

            strength += share;
            coverage += biomeCliffStruct.getCoverage() * share;
            outTerrainFeatureStruct.addCliffLayer(biomeCliffStruct.getStepBlocks(), share);
        }

        if (strength <= 0f)
            return;

        float mask = computeCoverageMask(
                seed ^ WorldSetting.TERRAIN_CLIFF_MASK_SEED_SALT,
                surfacePointStruct,
                WorldSetting.TERRAIN_CLIFF_MASK_WAVELENGTH_BLOCKS,
                coverage / strength,
                WorldSetting.TERRAIN_CLIFF_MASK_EDGE);

        for (int i = 0; i < outTerrainFeatureStruct.cliffLayerCount; i++)
            outTerrainFeatureStruct.cliffStrength[i] *= mask;
    }

    private static void resolveCoast(
            long seed,
            SurfacePointStruct surfacePointStruct,
            BiomeBlendStruct biomeBlendStruct,
            TerrainFeatureStruct outTerrainFeatureStruct) {

        float landWeight = 0f;
        float height = 0f;
        float coverage = 0f;
        float overhang = 0f;
        float seaCaves = 0f;

        for (int i = 0; i < biomeBlendStruct.getCount(); i++) {

            BiomeHandle biomeHandle = biomeBlendStruct.getBiome(i);

            if (biomeHandle.hasOceanWater())
                continue;

            BiomeCoastStruct biomeCoastStruct = biomeHandle.getCoast();
            float weight = biomeBlendStruct.getNaturalWeight(i);

            landWeight += weight;
            height += biomeCoastStruct.getCliffHeightBlocks() * weight;
            coverage += biomeCoastStruct.getCoverage() * weight;
            overhang += biomeCoastStruct.getOverhangBlocks() * weight;
            seaCaves += biomeCoastStruct.getSeaCaves() * weight;
        }

        if (landWeight <= 0f || height <= 0f) {
            outTerrainFeatureStruct.coastCliffHeightBlocks = 0f;
            outTerrainFeatureStruct.coastOverhangBlocks = 0f;
            outTerrainFeatureStruct.seaCaves = 0f;
            return;
        }

        float mask = computeCoverageMask(
                seed ^ WorldSetting.TERRAIN_COAST_MASK_SEED_SALT,
                surfacePointStruct,
                WorldSetting.TERRAIN_COAST_MASK_WAVELENGTH_BLOCKS,
                coverage / landWeight,
                WorldSetting.TERRAIN_COAST_MASK_EDGE);

        outTerrainFeatureStruct.coastCliffHeightBlocks = height / landWeight * mask;
        outTerrainFeatureStruct.coastOverhangBlocks = overhang / landWeight * mask;
        outTerrainFeatureStruct.seaCaves = seaCaves / landWeight * mask;
    }

    private static void resolveCaves(BiomeBlendStruct biomeBlendStruct, TerrainFeatureStruct outTerrainFeatureStruct) {

        float tunnels = 0f;
        float caverns = 0f;
        float noodles = 0f;
        float lakes = 0f;
        float minHeight = 0f;
        float maxDepth = 0f;
        float entrances = 0f;

        for (int i = 0; i < biomeBlendStruct.getCount(); i++) {

            BiomeCaveStruct biomeCaveStruct = biomeBlendStruct.getBiome(i).getCaves();
            float weight = biomeBlendStruct.getWeight(i);

            tunnels += biomeCaveStruct.getTunnels() * weight;
            caverns += biomeCaveStruct.getCaverns() * weight;
            noodles += biomeCaveStruct.getNoodles() * weight;
            lakes += biomeCaveStruct.getLakes() * weight;
            minHeight += biomeCaveStruct.getMinHeightBlocks() * weight;
            maxDepth += biomeCaveStruct.getMaxDepthBlocks() * weight;
            entrances += biomeCaveStruct.hasEntrances() ? weight : 0f;
        }

        outTerrainFeatureStruct.caveTunnels = tunnels;
        outTerrainFeatureStruct.caveCaverns = caverns;
        outTerrainFeatureStruct.caveNoodles = noodles;
        outTerrainFeatureStruct.caveLakes = lakes;
        outTerrainFeatureStruct.caveMinHeightBlocks = minHeight;
        outTerrainFeatureStruct.caveMaxDepthBlocks = maxDepth;
        outTerrainFeatureStruct.caveEntrances = entrances;
    }

    private static void resolveLake(BiomeBlendStruct biomeBlendStruct, TerrainFeatureStruct outTerrainFeatureStruct) {

        int bestLevel = WorldSetting.LAKE_LEVEL_UNDEFINED;
        float bestWeight = 0f;

        for (int i = 0; i < biomeBlendStruct.getCount(); i++) {

            int level = biomeBlendStruct.getWaterLevelBlocks(i);

            if (level == WorldSetting.LAKE_LEVEL_UNDEFINED)
                continue;

            float levelWeight = 0f;

            for (int j = 0; j < biomeBlendStruct.getCount(); j++)
                if (biomeBlendStruct.getWaterLevelBlocks(j) == level)
                    levelWeight += biomeBlendStruct.getWeight(j);

            if (levelWeight > bestWeight) {
                bestWeight = levelWeight;
                bestLevel = level;
            }
        }

        outTerrainFeatureStruct.lakeLevelBlocks = bestLevel;
        outTerrainFeatureStruct.lakeWeight = bestWeight;
    }

    private static float computeCoverageMask(
            long seed,
            SurfacePointStruct surfacePointStruct,
            double wavelengthBlocks,
            float coverage,
            float edge) {

        if (coverage <= 0f)
            return 0f;

        if (coverage >= 1f)
            return 1f;

        float noise = TerrainNoiseUtility.sampleFractal(
                seed, surfacePointStruct,
                wavelengthBlocks,
                WorldSetting.TERRAIN_FEATURE_MASK_OCTAVES,
                WorldSetting.TERRAIN_FEATURE_MASK_PERSISTENCE,
                WorldSetting.TERRAIN_FEATURE_MASK_LACUNARITY);

        float threshold = (1f - EngineSetting.HALVES_PER_WHOLE_FLOAT * coverage)
                * WorldSetting.TERRAIN_FEATURE_MASK_SPAN;

        return CurveUtility.smoothstepClamped((noise - threshold) / edge + EngineSetting.CELL_CENTER_OFFSET);
    }

    // Detail \\

    public static float computeDetailBlocks(
            long seed, SurfacePointStruct surfacePointStruct,
            TerrainFeatureStruct terrainFeatureStruct) {

        if (terrainFeatureStruct.detailLayerCount == 0)
            return 0f;

        float detail = 0f;

        for (int i = 0; i < terrainFeatureStruct.detailLayerCount; i++)
            detail += TerrainNoiseUtility.sampleFractal(
                    seed ^ WorldSetting.TERRAIN_DETAIL_SEED_SALT,
                    surfacePointStruct,
                    terrainFeatureStruct.detailWavelengthBlocks[i],
                    WorldSetting.TERRAIN_DETAIL_OCTAVES,
                    WorldSetting.TERRAIN_DETAIL_PERSISTENCE,
                    WorldSetting.TERRAIN_DETAIL_LACUNARITY)
                    * terrainFeatureStruct.detailAmplitudeBlocks[i];

        return detail;
    }

    public static float computeRidgeBlocks(
            long seed, SurfacePointStruct surfacePointStruct,
            TerrainFeatureStruct terrainFeatureStruct) {

        if (terrainFeatureStruct.ridgeLayerCount == 0)
            return 0f;

        float ridges = 0f;

        for (int i = 0; i < terrainFeatureStruct.ridgeLayerCount; i++)
            ridges += (TerrainNoiseUtility.sampleRidged(
                    seed ^ WorldSetting.TERRAIN_RIDGE_SEED_SALT,
                    surfacePointStruct,
                    terrainFeatureStruct.ridgeWavelengthBlocks[i],
                    WorldSetting.TERRAIN_RIDGE_OCTAVES,
                    WorldSetting.TERRAIN_RIDGE_GAIN,
                    WorldSetting.TERRAIN_RIDGE_LACUNARITY)
                    - WorldSetting.TERRAIN_RIDGE_BIAS) * terrainFeatureStruct.ridgeAmplitudeBlocks[i];

        return ridges;
    }

    // Shape \\

    public static float shapeGroundHeightBlocks(
            float macroShapeBlocks,
            float ridgeBlocks,
            float detailBlocks,
            TerrainFeatureStruct terrainFeatureStruct) {

        float height = applyCliffs(macroShapeBlocks, terrainFeatureStruct) + ridgeBlocks;

        height = applyCoast(height, terrainFeatureStruct) + detailBlocks;
        height = applyLake(height, terrainFeatureStruct);

        return Math.max(
                WorldSetting.TERRAIN_MIN_HEIGHT_BLOCKS,
                Math.min(WorldSetting.TERRAIN_MAX_HEIGHT_BLOCKS, height));
    }

    public static int finalizeGroundHeightBlocks(float shapedHeightBlocks) {
        return Math.round(shapedHeightBlocks);
    }

    private static float applyCliffs(float heightBlocks, TerrainFeatureStruct terrainFeatureStruct) {

        float height = heightBlocks;

        for (int i = 0; i < terrainFeatureStruct.cliffLayerCount; i++)
            height += (terrace(heightBlocks, terrainFeatureStruct.cliffStepBlocks[i]) - heightBlocks)
                    * Math.min(terrainFeatureStruct.cliffStrength[i], 1f);

        return height;
    }

    private static float terrace(float heightBlocks, float stepBlocks) {

        float steps = heightBlocks / stepBlocks;
        float floor = (float) Math.floor(steps);
        float riserFraction = WorldSetting.TERRAIN_CLIFF_RISER_FRACTION;
        float riser = CurveUtility.smoothstepClamped((steps - floor - (1f - riserFraction)) / riserFraction);

        return (floor + riser) * stepBlocks;
    }

    private static float applyCoast(float heightBlocks, TerrainFeatureStruct terrainFeatureStruct) {

        float cliffHeight = terrainFeatureStruct.coastCliffHeightBlocks;

        if (cliffHeight < WorldSetting.TERRAIN_COAST_CLIFF_MIN_HEIGHT_BLOCKS)
            return heightBlocks;

        float zone = CurveUtility.smoothstepClamped(terrainFeatureStruct.oceanWeight
                / WorldSetting.TERRAIN_COAST_ZONE_OCEAN_WEIGHT);

        if (zone <= 0f)
            return heightBlocks;

        float seaLevel = WorldSetting.TERRAIN_SEA_LEVEL_BLOCKS;

        if (heightBlocks >= seaLevel) {

            float aboveSea = heightBlocks - seaLevel;
            float lift = cliffHeight * zone
                    * CurveUtility.smoothstepClamped(aboveSea / WorldSetting.TERRAIN_COAST_CLIFF_RISE_BLOCKS);

            return Math.max(heightBlocks, seaLevel + lift + aboveSea * WorldSetting.TERRAIN_COAST_PLATEAU_RELIEF);
        }

        if (!isOceanReached(terrainFeatureStruct))
            return heightBlocks;

        float drop =
                CurveUtility.smoothstepClamped((seaLevel - heightBlocks) / WorldSetting.TERRAIN_COAST_TOE_DROP_BLOCKS);
        float toeFloor = TideUtility.getTopWaterY(OceanSetting.OCEAN_TIDE_MIN_SURFACE_LEVELS)
                - WorldSetting.TERRAIN_COAST_TOE_CLEARANCE_BLOCKS;

        return Math.min(heightBlocks, seaLevel - 1f - (seaLevel - 1f - toeFloor) * zone * drop);
    }

    private static float applyLake(float heightBlocks, TerrainFeatureStruct terrainFeatureStruct) {

        if (!terrainFeatureStruct.hasLake() || isOceanReached(terrainFeatureStruct))
            return heightBlocks;

        int level = terrainFeatureStruct.lakeLevelBlocks;
        float weight = terrainFeatureStruct.lakeWeight;

        if (weight >= WorldSetting.LAKE_SHORE_WEIGHT) {

            if (heightBlocks >= level)
                return heightBlocks;

            return Math.min(heightBlocks, level - 1f
                    - (weight - WorldSetting.LAKE_SHORE_WEIGHT) * WorldSetting.LAKE_BED_DEPTH_PER_WEIGHT);
        }

        float rim = level + WorldSetting.LAKE_RIM_BLOCKS;

        if (heightBlocks >= rim)
            return heightBlocks;

        return heightBlocks
                + (rim - heightBlocks) * CurveUtility.smoothstepClamped(weight / WorldSetting.LAKE_RIM_FULL_WEIGHT);
    }

    // Water \\

    public static boolean isOceanReached(TerrainFeatureStruct terrainFeatureStruct) {
        return terrainFeatureStruct.coastalWeight > OceanSetting.OCEAN_REACH_THRESHOLD;
    }

    public static boolean isLakeCovered(TerrainFeatureStruct terrainFeatureStruct, int groundHeightBlocks) {
        return terrainFeatureStruct.hasLake()
                && terrainFeatureStruct.lakeWeight >= WorldSetting.LAKE_SHORE_WEIGHT
                && groundHeightBlocks < terrainFeatureStruct.lakeLevelBlocks
                && !isOceanReached(terrainFeatureStruct);
    }

    public static float computeShoreDistanceBlocks(float rawHeightBlocks, float rawSlope) {
        return (rawHeightBlocks - WorldSetting.TERRAIN_SEA_LEVEL_BLOCKS)
                / Math.max(rawSlope, WorldSetting.TERRAIN_COAST_MIN_SLOPE);
    }

    public static float computeCliffFaceDistanceBlocks(float rawHeightBlocks, float rawSlope) {
        return computeShoreDistanceBlocks(rawHeightBlocks - WorldSetting.TERRAIN_COAST_CLIFF_RISE_BLOCKS, rawSlope);
    }
}
