package application.bootstrap.weatherpipeline.weathermanager;

import java.util.Arrays;

import application.bootstrap.weatherpipeline.WeatherSetting;
import application.bootstrap.weatherpipeline.util.WeatherNoiseUtility;
import application.bootstrap.weatherpipeline.weather.WeatherHandle;
import application.bootstrap.worldpipeline.world.WorldHandle;
import application.bootstrap.worldpipeline.worldmanager.WorldManager;
import engine.root.EngineSetting;
import engine.root.SystemPackage;
import it.unimi.dsi.fastutil.floats.FloatArrayList;
import it.unimi.dsi.fastutil.objects.ObjectArrayList;

class RegionSampleSystem extends SystemPackage {

    /*
     * Reads the static weather image and turns a pixel of it into exactly one
     * weather. Raw noise clusters around its midpoint, so every read is first
     * converted into a percentile against the active world's own measured
     * noise distribution — a weather authored at 20% chance then genuinely
     * owns 20% of the map. The percentile walks a biome pool that
     * WeatherManager has ordered from calmest to most severe, so neighbouring
     * weathers in the image grade into one another the way a front does.
     */

    // Internal
    private WorldManager worldManager;

    // Distribution
    private WorldHandle distributionWorldHandle;
    private float[] noiseDistribution;

    // Internal \\

    @Override
    protected void create() {

        int sampleCount = WeatherSetting.WEATHER_NOISE_DISTRIBUTION_SAMPLES_X
                * WeatherSetting.WEATHER_NOISE_DISTRIBUTION_SAMPLES_Z;

        this.noiseDistribution = new float[sampleCount];
    }

    @Override
    protected void get() {
        this.worldManager = get(WorldManager.class);
    }

    // Sample \\

    float samplePercentile(double noiseChunkX, double noiseChunkZ) {

        WorldHandle worldHandle = worldManager.getActiveWorld();

        if (worldHandle != distributionWorldHandle)
            buildDistribution(worldHandle);

        return resolvePercentile(sampleNoise(worldHandle, noiseChunkX, noiseChunkZ));
    }

    private float sampleNoise(WorldHandle worldHandle, double noiseChunkX, double noiseChunkZ) {
        return WeatherNoiseUtility.sample(
                WeatherSetting.WEATHER_NOISE_SEED,
                noiseChunkX,
                noiseChunkZ,
                worldHandle.getWorldScale().x / (double) EngineSetting.CHUNK_SIZE,
                worldHandle.getWorldScale().y / (double) EngineSetting.CHUNK_SIZE,
                WeatherSetting.WEATHER_NOISE_CELL_SIZE);
    }

    // Distribution \\

    private void buildDistribution(WorldHandle worldHandle) {

        int samplesX = WeatherSetting.WEATHER_NOISE_DISTRIBUTION_SAMPLES_X;
        int samplesZ = WeatherSetting.WEATHER_NOISE_DISTRIBUTION_SAMPLES_Z;
        double stepX = worldHandle.getWorldScale().x / (double) EngineSetting.CHUNK_SIZE / samplesX;
        double stepZ = worldHandle.getWorldScale().y / (double) EngineSetting.CHUNK_SIZE / samplesZ;

        for (int z = 0; z < samplesZ; z++)
            for (int x = 0; x < samplesX; x++)
                noiseDistribution[z * samplesX + x] = sampleNoise(
                        worldHandle, (x + EngineSetting.CELL_CENTER_OFFSET_DOUBLE) * stepX,
                        (z + EngineSetting.CELL_CENTER_OFFSET_DOUBLE) * stepZ);

        Arrays.sort(noiseDistribution);
        this.distributionWorldHandle = worldHandle;
    }

    private float resolvePercentile(float noise) {

        int index = Arrays.binarySearch(noiseDistribution, noise);
        int insertion = index >= 0 ? index : -index - 1;

        return clamp01(insertion / (float) noiseDistribution.length);
    }

    // Pool \\

    WeatherHandle pickFromPool(
            ObjectArrayList<WeatherHandle> poolHandles,
            FloatArrayList poolChances,
            float percentile) {

        if (poolHandles.size() == 1)
            return poolHandles.get(0);

        float total = 0f;

        for (int i = 0; i < poolChances.size(); i++)
            total += Math.max(0f, poolChances.getFloat(i));

        if (total <= 0f)
            return poolHandles.get(0);

        float target = clamp01(percentile) * total;
        float cumulative = 0f;

        for (int i = 0; i < poolHandles.size(); i++) {

            cumulative += Math.max(0f, poolChances.getFloat(i));

            if (target <= cumulative)
                return poolHandles.get(i);
        }

        return poolHandles.get(poolHandles.size() - 1);
    }

    // Utility \\

    private float clamp01(float value) {
        return Math.max(0f, Math.min(1f, value));
    }
}
