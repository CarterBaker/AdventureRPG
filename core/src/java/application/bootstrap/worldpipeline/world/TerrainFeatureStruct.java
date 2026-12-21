package application.bootstrap.worldpipeline.world;

import application.bootstrap.worldpipeline.WorldSetting;
import application.bootstrap.worldpipeline.util.TerrainShapeUtility;
import engine.root.StructPackage;

public class TerrainFeatureStruct extends StructPackage {

    /*
     * Every biome-blended control that shapes and hollows the ground at one
     * position: coastal reach and the sea's own share, detail, ridge and cliff
     * layers with their coverage masks already applied, sea cliffs, cave
     * controls and the still water standing over it. Filled in place by
     * TerrainShapeUtility.resolveFeatures(), or blended from four filled
     * corners, so sampling never allocates. Detail, ridges and cliffs are kept
     * as layers, one per wavelength or step, so biomes of different scales
     * blend what their noise and terraces produce rather than the scale
     * itself: on a world this wide the slightest change of wavelength moves
     * the noise to an unrelated place. Still water never blends between
     * levels: a blend takes the level of its strongest corner and only the
     * weight of the corners that share it.
     */

    // Coast
    public float coastalWeight;
    public float oceanWeight;
    public float coastCliffHeightBlocks;
    public float coastOverhangBlocks;
    public float seaCaves;

    // Detail Layers
    public final float[] detailWavelengthBlocks;
    public final float[] detailAmplitudeBlocks;
    public int detailLayerCount;

    // Ridge Layers
    public final float[] ridgeWavelengthBlocks;
    public final float[] ridgeAmplitudeBlocks;
    public int ridgeLayerCount;

    // Cliff Layers
    public final float[] cliffStepBlocks;
    public final float[] cliffStrength;
    public int cliffLayerCount;

    // Caves
    public float caveTunnels;
    public float caveCaverns;
    public float caveNoodles;
    public float caveLakes;
    public float caveMinHeightBlocks;
    public float caveMaxDepthBlocks;
    public float caveEntrances;

    // Still Water
    public int lakeLevelBlocks;
    public float lakeWeight;

    // Constructor \\

    public TerrainFeatureStruct() {

        // Detail Layers
        this.detailWavelengthBlocks = new float[WorldSetting.TERRAIN_FEATURE_LAYERS_MAX];
        this.detailAmplitudeBlocks = new float[WorldSetting.TERRAIN_FEATURE_LAYERS_MAX];

        // Ridge Layers
        this.ridgeWavelengthBlocks = new float[WorldSetting.TERRAIN_FEATURE_LAYERS_MAX];
        this.ridgeAmplitudeBlocks = new float[WorldSetting.TERRAIN_FEATURE_LAYERS_MAX];

        // Cliff Layers
        this.cliffStepBlocks = new float[WorldSetting.TERRAIN_FEATURE_LAYERS_MAX];
        this.cliffStrength = new float[WorldSetting.TERRAIN_FEATURE_LAYERS_MAX];
    }

    // Blend \\

    public void blendBilinear(
            TerrainFeatureStruct corner00TerrainFeatureStruct,
            TerrainFeatureStruct corner10TerrainFeatureStruct,
            TerrainFeatureStruct corner01TerrainFeatureStruct,
            TerrainFeatureStruct corner11TerrainFeatureStruct,
            float tx,
            float tz) {

        float weight00 = (1f - tx) * (1f - tz);
        float weight10 = tx * (1f - tz);
        float weight01 = (1f - tx) * tz;
        float weight11 = tx * tz;

        coastalWeight = interpolate(
                corner00TerrainFeatureStruct.coastalWeight, corner10TerrainFeatureStruct.coastalWeight,
                corner01TerrainFeatureStruct.coastalWeight, corner11TerrainFeatureStruct.coastalWeight,
                weight00, weight10, weight01, weight11);
        oceanWeight = interpolate(
                corner00TerrainFeatureStruct.oceanWeight, corner10TerrainFeatureStruct.oceanWeight,
                corner01TerrainFeatureStruct.oceanWeight, corner11TerrainFeatureStruct.oceanWeight,
                weight00, weight10, weight01, weight11);
        coastCliffHeightBlocks = interpolate(
                corner00TerrainFeatureStruct.coastCliffHeightBlocks,
                corner10TerrainFeatureStruct.coastCliffHeightBlocks,
                corner01TerrainFeatureStruct.coastCliffHeightBlocks,
                corner11TerrainFeatureStruct.coastCliffHeightBlocks,
                weight00, weight10, weight01, weight11);
        coastOverhangBlocks = interpolate(
                corner00TerrainFeatureStruct.coastOverhangBlocks, corner10TerrainFeatureStruct.coastOverhangBlocks,
                corner01TerrainFeatureStruct.coastOverhangBlocks, corner11TerrainFeatureStruct.coastOverhangBlocks,
                weight00, weight10, weight01, weight11);
        seaCaves = interpolate(
                corner00TerrainFeatureStruct.seaCaves, corner10TerrainFeatureStruct.seaCaves,
                corner01TerrainFeatureStruct.seaCaves, corner11TerrainFeatureStruct.seaCaves,
                weight00, weight10, weight01, weight11);

        clearLayers();

        blendLayers(corner00TerrainFeatureStruct, weight00);
        blendLayers(corner10TerrainFeatureStruct, weight10);
        blendLayers(corner01TerrainFeatureStruct, weight01);
        blendLayers(corner11TerrainFeatureStruct, weight11);

        caveTunnels = interpolate(
                corner00TerrainFeatureStruct.caveTunnels, corner10TerrainFeatureStruct.caveTunnels,
                corner01TerrainFeatureStruct.caveTunnels, corner11TerrainFeatureStruct.caveTunnels,
                weight00, weight10, weight01, weight11);
        caveCaverns = interpolate(
                corner00TerrainFeatureStruct.caveCaverns, corner10TerrainFeatureStruct.caveCaverns,
                corner01TerrainFeatureStruct.caveCaverns, corner11TerrainFeatureStruct.caveCaverns,
                weight00, weight10, weight01, weight11);
        caveNoodles = interpolate(
                corner00TerrainFeatureStruct.caveNoodles, corner10TerrainFeatureStruct.caveNoodles,
                corner01TerrainFeatureStruct.caveNoodles, corner11TerrainFeatureStruct.caveNoodles,
                weight00, weight10, weight01, weight11);
        caveLakes = interpolate(
                corner00TerrainFeatureStruct.caveLakes, corner10TerrainFeatureStruct.caveLakes,
                corner01TerrainFeatureStruct.caveLakes, corner11TerrainFeatureStruct.caveLakes,
                weight00, weight10, weight01, weight11);
        caveMinHeightBlocks = interpolate(
                corner00TerrainFeatureStruct.caveMinHeightBlocks, corner10TerrainFeatureStruct.caveMinHeightBlocks,
                corner01TerrainFeatureStruct.caveMinHeightBlocks, corner11TerrainFeatureStruct.caveMinHeightBlocks,
                weight00, weight10, weight01, weight11);
        caveMaxDepthBlocks = interpolate(
                corner00TerrainFeatureStruct.caveMaxDepthBlocks, corner10TerrainFeatureStruct.caveMaxDepthBlocks,
                corner01TerrainFeatureStruct.caveMaxDepthBlocks, corner11TerrainFeatureStruct.caveMaxDepthBlocks,
                weight00, weight10, weight01, weight11);
        caveEntrances = interpolate(
                corner00TerrainFeatureStruct.caveEntrances, corner10TerrainFeatureStruct.caveEntrances,
                corner01TerrainFeatureStruct.caveEntrances, corner11TerrainFeatureStruct.caveEntrances,
                weight00, weight10, weight01, weight11);

        blendLake(corner00TerrainFeatureStruct, corner10TerrainFeatureStruct, corner01TerrainFeatureStruct,
                corner11TerrainFeatureStruct, weight00, weight10, weight01, weight11);
    }

    private static float interpolate(
            float value00, float value10, float value01, float value11,
            float weight00, float weight10, float weight01, float weight11) {
        return value00 * weight00 + value10 * weight10 + value01 * weight01 + value11 * weight11;
    }

    private void blendLayers(TerrainFeatureStruct cornerTerrainFeatureStruct, float weight) {

        for (int i = 0; i < cornerTerrainFeatureStruct.detailLayerCount; i++)
            addDetailLayer(cornerTerrainFeatureStruct.detailWavelengthBlocks[i],
                    cornerTerrainFeatureStruct.detailAmplitudeBlocks[i] * weight);

        for (int i = 0; i < cornerTerrainFeatureStruct.ridgeLayerCount; i++)
            addRidgeLayer(cornerTerrainFeatureStruct.ridgeWavelengthBlocks[i],
                    cornerTerrainFeatureStruct.ridgeAmplitudeBlocks[i] * weight);

        for (int i = 0; i < cornerTerrainFeatureStruct.cliffLayerCount; i++)
            addCliffLayer(cornerTerrainFeatureStruct.cliffStepBlocks[i],
                    cornerTerrainFeatureStruct.cliffStrength[i] * weight);
    }

    // Layers \\

    public void clearLayers() {

        detailLayerCount = 0;
        ridgeLayerCount = 0;
        cliffLayerCount = 0;
    }

    public void addDetailLayer(float wavelengthBlocks, float amplitudeBlocks) {
        detailLayerCount = mergeLayer(
                detailWavelengthBlocks, detailAmplitudeBlocks, detailLayerCount, wavelengthBlocks, amplitudeBlocks);
    }

    public void addRidgeLayer(float wavelengthBlocks, float amplitudeBlocks) {
        ridgeLayerCount = mergeLayer(
                ridgeWavelengthBlocks, ridgeAmplitudeBlocks, ridgeLayerCount, wavelengthBlocks, amplitudeBlocks);
    }

    public void addCliffLayer(float stepBlocks, float strength) {
        cliffLayerCount = mergeLayer(cliffStepBlocks, cliffStrength, cliffLayerCount, stepBlocks, strength);
    }

    private static int mergeLayer(float[] scales, float[] weights, int count, float scale, float weight) {

        if (weight <= 0f)
            return count;

        for (int i = 0; i < count; i++) {
            if (scales[i] == scale) {
                weights[i] += weight;
                return count;
            }
        }

        if (count < WorldSetting.TERRAIN_FEATURE_LAYERS_MAX) {
            scales[count] = scale;
            weights[count] = weight;
            return count + 1;
        }

        int weakest = 0;

        for (int i = 1; i < WorldSetting.TERRAIN_FEATURE_LAYERS_MAX; i++)
            if (weights[i] < weights[weakest])
                weakest = i;

        if (weights[weakest] < weight) {
            scales[weakest] = scale;
            weights[weakest] = weight;
        }

        return count;
    }

    private void blendLake(
            TerrainFeatureStruct corner00TerrainFeatureStruct,
            TerrainFeatureStruct corner10TerrainFeatureStruct,
            TerrainFeatureStruct corner01TerrainFeatureStruct,
            TerrainFeatureStruct corner11TerrainFeatureStruct,
            float weight00,
            float weight10,
            float weight01,
            float weight11) {

        TerrainFeatureStruct strongestTerrainFeatureStruct = corner00TerrainFeatureStruct;

        if (corner10TerrainFeatureStruct.lakeWeight > strongestTerrainFeatureStruct.lakeWeight)
            strongestTerrainFeatureStruct = corner10TerrainFeatureStruct;

        if (corner01TerrainFeatureStruct.lakeWeight > strongestTerrainFeatureStruct.lakeWeight)
            strongestTerrainFeatureStruct = corner01TerrainFeatureStruct;

        if (corner11TerrainFeatureStruct.lakeWeight > strongestTerrainFeatureStruct.lakeWeight)
            strongestTerrainFeatureStruct = corner11TerrainFeatureStruct;

        lakeLevelBlocks = strongestTerrainFeatureStruct.lakeLevelBlocks;

        if (lakeLevelBlocks == WorldSetting.LAKE_LEVEL_UNDEFINED) {
            lakeWeight = 0f;
            return;
        }

        lakeWeight = sharedLakeWeight(corner00TerrainFeatureStruct, weight00)
                + sharedLakeWeight(corner10TerrainFeatureStruct, weight10)
                + sharedLakeWeight(corner01TerrainFeatureStruct, weight01)
                + sharedLakeWeight(corner11TerrainFeatureStruct, weight11);
    }

    private float sharedLakeWeight(TerrainFeatureStruct cornerTerrainFeatureStruct, float weight) {
        return cornerTerrainFeatureStruct.lakeLevelBlocks == lakeLevelBlocks
                ? cornerTerrainFeatureStruct.lakeWeight * weight : 0f;
    }

    // Accessible \\

    public float getCoastalWeight() {
        return coastalWeight;
    }

    public float getCoastOverhangBlocks() {
        return coastOverhangBlocks;
    }

    public float getSeaCaves() {
        return seaCaves;
    }

    public float getCaveTunnels() {
        return caveTunnels;
    }

    public float getCaveCaverns() {
        return caveCaverns;
    }

    public float getCaveNoodles() {
        return caveNoodles;
    }

    public float getCaveLakes() {
        return caveLakes;
    }

    public int getCaveMinHeightBlocks() {
        return Math.round(caveMinHeightBlocks);
    }

    public int getCaveMaxDepthBlocks() {
        return Math.round(caveMaxDepthBlocks);
    }

    public boolean hasCaveEntrances() {
        return caveEntrances >= WorldSetting.CAVE_ENTRANCE_SHARE;
    }

    public boolean hasCaves() {
        return caveTunnels > 0f || caveCaverns > 0f || caveNoodles > 0f || caveLakes > 0f;
    }

    public int getLakeLevelBlocks() {
        return lakeLevelBlocks;
    }

    public float getLakeWeight() {
        return lakeWeight;
    }

    public boolean hasLake() {
        return lakeLevelBlocks != WorldSetting.LAKE_LEVEL_UNDEFINED && lakeWeight > 0f;
    }
}
