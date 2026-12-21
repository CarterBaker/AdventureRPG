package application.bootstrap.worldpipeline.biome;

import application.bootstrap.worldpipeline.WorldSetting;
import engine.root.EngineSetting;
import engine.root.StructPackage;

public class BiomeBlendStruct extends StructPackage {

    /*
     * One position's resolved biome influence: the distinct biomes reaching it
     * and their normalized weights, filled in place so field sampling never
     * allocates. Past BIOME_FIELD_MAX_CONTRIBUTORS the smallest weight is
     * displaced, and weight moved into shore buffers is tallied separately,
     * in total and per biome on both sides of the move, so the biome a
     * position naturally belongs to stays readable beneath its shore buffer.
     * Each biome keeps the crest of the patches it fills and, when it holds
     * still water relative to its host, the lake it belongs to and the level
     * resolved for it. The base list holds the ground the height is laid on:
     * every absolute biome's own weight, and every relative biome's weight
     * credited to the absolute biome it is chained beneath, so a relative
     * patch's heart still stands on its host's ground.
     */

    // Contributors
    private final BiomeHandle[] biomes;
    private final float[] weights;
    private final float[] bufferShares;
    private final float[] convertedShares;
    private final float[] crests;

    // Still Water
    private final int[] waterLevels;
    private final long[] lakeHashes;
    private final double[] lakeCentersX;
    private final double[] lakeCentersZ;
    private final int[] lakeOffsets;

    // Base
    private final BiomeHandle[] baseBiomes;
    private final float[] baseWeights;

    // Weight
    private int count;
    private float weightSum;
    private float bufferWeight;
    private int baseCount;
    private float baseWeightSum;

    // Constructor \\

    public BiomeBlendStruct() {

        // Contributors
        this.biomes = new BiomeHandle[WorldSetting.BIOME_FIELD_MAX_CONTRIBUTORS];
        this.weights = new float[WorldSetting.BIOME_FIELD_MAX_CONTRIBUTORS];
        this.bufferShares = new float[WorldSetting.BIOME_FIELD_MAX_CONTRIBUTORS];
        this.convertedShares = new float[WorldSetting.BIOME_FIELD_MAX_CONTRIBUTORS];
        this.crests = new float[WorldSetting.BIOME_FIELD_MAX_CONTRIBUTORS];

        // Still Water
        this.waterLevels = new int[WorldSetting.BIOME_FIELD_MAX_CONTRIBUTORS];
        this.lakeHashes = new long[WorldSetting.BIOME_FIELD_MAX_CONTRIBUTORS];
        this.lakeCentersX = new double[WorldSetting.BIOME_FIELD_MAX_CONTRIBUTORS];
        this.lakeCentersZ = new double[WorldSetting.BIOME_FIELD_MAX_CONTRIBUTORS];
        this.lakeOffsets = new int[WorldSetting.BIOME_FIELD_MAX_CONTRIBUTORS];

        // Base
        this.baseBiomes = new BiomeHandle[WorldSetting.BIOME_FIELD_MAX_CONTRIBUTORS];
        this.baseWeights = new float[WorldSetting.BIOME_FIELD_MAX_CONTRIBUTORS];
    }

    // Accumulation \\

    public void reset() {

        for (int i = 0; i < count; i++)
            biomes[i] = null;

        for (int i = 0; i < baseCount; i++)
            baseBiomes[i] = null;

        count = 0;
        weightSum = 0f;
        bufferWeight = 0f;
        baseCount = 0;
        baseWeightSum = 0f;
    }

    public int accumulate(BiomeHandle biomeHandle, float weight, float crest) {

        if (biomeHandle == null || weight <= 0f)
            return EngineSetting.INDEX_NOT_FOUND;

        for (int i = 0; i < count; i++) {
            if (biomes[i] == biomeHandle) {
                crests[i] = (crests[i] * weights[i] + crest * weight) / (weights[i] + weight);
                weights[i] += weight;
                weightSum += weight;
                return i;
            }
        }

        if (count < WorldSetting.BIOME_FIELD_MAX_CONTRIBUTORS) {
            place(count, biomeHandle, weight, crest);
            weightSum += weight;
            return count++;
        }

        int smallest = 0;

        for (int i = 1; i < WorldSetting.BIOME_FIELD_MAX_CONTRIBUTORS; i++)
            if (weights[i] < weights[smallest])
                smallest = i;

        if (weights[smallest] >= weight)
            return EngineSetting.INDEX_NOT_FOUND;

        weightSum += weight - weights[smallest];
        place(smallest, biomeHandle, weight, crest);

        return smallest;
    }

    private void place(int index, BiomeHandle biomeHandle, float weight, float crest) {

        biomes[index] = biomeHandle;
        weights[index] = weight;
        bufferShares[index] = 0f;
        convertedShares[index] = 0f;
        crests[index] = crest;
        waterLevels[index] = biomeHandle.hasRelativeStillWater() ? WorldSetting.LAKE_LEVEL_UNDEFINED
                : biomeHandle.getWaterLevelBlocks();
        lakeHashes[index] = 0L;
        lakeCentersX[index] = 0.0;
        lakeCentersZ[index] = 0.0;
        lakeOffsets[index] = 0;
    }

    public void accumulateBase(BiomeHandle baseBiomeHandle, float weight) {

        if (baseBiomeHandle == null || weight <= 0f)
            return;

        baseWeightSum += weight;

        for (int i = 0; i < baseCount; i++) {
            if (baseBiomes[i] == baseBiomeHandle) {
                baseWeights[i] += weight;
                return;
            }
        }

        if (baseCount < WorldSetting.BIOME_FIELD_MAX_CONTRIBUTORS) {
            baseBiomes[baseCount] = baseBiomeHandle;
            baseWeights[baseCount] = weight;
            baseCount++;
            return;
        }

        int smallest = 0;

        for (int i = 1; i < WorldSetting.BIOME_FIELD_MAX_CONTRIBUTORS; i++)
            if (baseWeights[i] < baseWeights[smallest])
                smallest = i;

        if (baseWeights[smallest] >= weight) {
            baseWeightSum -= weight;
            return;
        }

        baseWeightSum -= baseWeights[smallest];
        baseBiomes[smallest] = baseBiomeHandle;
        baseWeights[smallest] = weight;
    }

    public void normalize() {

        if (count == 0 || weightSum <= 0f)
            return;

        float inverse = 1f / weightSum;

        for (int i = 0; i < count; i++) {
            weights[i] *= inverse;
            bufferShares[i] *= inverse;
            convertedShares[i] *= inverse;
        }

        bufferWeight *= inverse;
        weightSum = 1f;

        if (baseWeightSum <= 0f)
            return;

        float baseInverse = 1f / baseWeightSum;

        for (int i = 0; i < baseCount; i++)
            baseWeights[i] *= baseInverse;

        baseWeightSum = 1f;
    }

    public void convertToBuffer(int index, BiomeHandle bufferBiomeHandle, float fraction) {

        float converted = weights[index] * fraction;

        if (converted <= 0f)
            return;

        weights[index] -= converted;
        convertedShares[index] += converted;
        weightSum -= converted;
        bufferWeight += converted;

        accumulate(bufferBiomeHandle, converted, crests[index]);

        for (int i = 0; i < count; i++) {
            if (biomes[i] == bufferBiomeHandle) {
                bufferShares[i] = Math.min(weights[i], bufferShares[i] + converted);
                return;
            }
        }
    }

    public void convertBaseToBuffer(int index, BiomeHandle bufferBiomeHandle, float fraction) {

        float converted = baseWeights[index] * fraction;

        if (converted <= 0f)
            return;

        baseWeights[index] -= converted;
        baseWeightSum -= converted;

        accumulateBase(bufferBiomeHandle, converted);
    }

    // Still Water \\

    public void setLake(int index, long lakeHash, double centerX, double centerZ, int offsetBlocks) {

        lakeHashes[index] = lakeHash;
        lakeCentersX[index] = centerX;
        lakeCentersZ[index] = centerZ;
        lakeOffsets[index] = offsetBlocks;
    }

    public void setWaterLevelBlocks(int index, int waterLevelBlocks) {
        waterLevels[index] = waterLevelBlocks;
    }

    // Accessible \\

    public int getCount() {
        return count;
    }

    public boolean isEmpty() {
        return count == 0;
    }

    public BiomeHandle getBiome(int index) {
        return biomes[index];
    }

    public float getWeight(int index) {
        return weights[index];
    }

    public float getNaturalWeight(int index) {
        return weights[index] - bufferShares[index] + convertedShares[index];
    }

    public float getCrest(int index) {
        return crests[index];
    }

    public int getWaterLevelBlocks(int index) {
        return waterLevels[index];
    }

    public long getLakeHash(int index) {
        return lakeHashes[index];
    }

    public double getLakeCenterX(int index) {
        return lakeCentersX[index];
    }

    public double getLakeCenterZ(int index) {
        return lakeCentersZ[index];
    }

    public int getLakeOffsetBlocks(int index) {
        return lakeOffsets[index];
    }

    public int getBaseCount() {
        return baseCount;
    }

    public BiomeHandle getBaseBiome(int index) {
        return baseBiomes[index];
    }

    public float getBaseWeight(int index) {
        return baseWeights[index];
    }

    public BiomeHandle getDominantBiome() {

        if (count == 0)
            return throwException("Biome blend was queried for its dominant biome before any biome was "
                    + "accumulated into it — sampleBiomeField() must run against this struct first.");

        int dominant = 0;

        for (int i = 1; i < count; i++)
            if (weights[i] > weights[dominant])
                dominant = i;

        return biomes[dominant];
    }

    public BiomeHandle getDominantLandBiome() {

        BiomeHandle dominantBiomeHandle = getDominantBiome();
        float dominantWeight = 0f;

        for (int i = 0; i < count; i++) {

            float naturalWeight = getNaturalWeight(i);

            if (!biomes[i].hasOceanWater() && naturalWeight > dominantWeight) {
                dominantWeight = naturalWeight;
                dominantBiomeHandle = biomes[i];
            }
        }

        return dominantBiomeHandle;
    }

    public float getOceanWeight() {

        float oceanWeight = 0f;

        for (int i = 0; i < count; i++)
            if (biomes[i].hasOceanWater())
                oceanWeight += weights[i];

        return oceanWeight;
    }

    public float getCoastalWeight() {
        return getOceanWeight() + bufferWeight;
    }
}
