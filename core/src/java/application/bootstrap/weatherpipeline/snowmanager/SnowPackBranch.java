package application.bootstrap.weatherpipeline.snowmanager;

import application.bootstrap.calendarpipeline.clockmanager.ClockManager;
import application.bootstrap.weatherpipeline.WeatherSetting;
import application.bootstrap.weatherpipeline.climate.AirStruct;
import application.bootstrap.weatherpipeline.climatemanager.ClimateManager;
import application.bootstrap.weatherpipeline.snow.SnowHandle;
import application.bootstrap.weatherpipeline.snow.SnowInstance;
import application.bootstrap.weatherpipeline.snow.SnowPackStruct;
import application.bootstrap.weatherpipeline.util.ClimateUtility;
import application.bootstrap.weatherpipeline.util.SnowUtility;
import application.bootstrap.weatherpipeline.weather.WeatherHandle;
import application.bootstrap.weatherpipeline.weathermanager.WeatherManager;
import application.bootstrap.weatherpipeline.weatherpatternmanager.WeatherPatternManager;
import application.bootstrap.worldpipeline.biome.BiomeHandle;
import application.bootstrap.worldpipeline.biomemanager.BiomeManager;
import application.bootstrap.worldpipeline.grid.GridInstance;
import application.bootstrap.worldpipeline.util.WorldWrapUtility;
import application.bootstrap.worldpipeline.world.GlobeFrameStruct;
import application.bootstrap.worldpipeline.world.WorldHandle;
import application.kernel.threadpipeline.thread.ThreadHandle;
import engine.root.BranchPackage;
import engine.root.EngineSetting;
import engine.util.mathematics.extras.Coordinate2Long;
import engine.util.mathematics.vectors.Vector2;
import it.unimi.dsi.fastutil.shorts.Short2ObjectOpenHashMap;

class SnowPackBranch extends BranchPackage {

    /*
     * Works out how deep the snow lies on open ground around a grid, as a pure
     * function of place, height and time, so ground nobody has visited holds
     * the snow it would have gathered and every visit finds the same. The year
     * up to a week before is walked a day at a time through each biome's own
     * climate, the weather it can be expected to have; the last days are
     * walked a quarter day at a time through the weather that really passed
     * over each node, its share fading in over the days between, so a storm
     * seen is a storm lying on the ground. Worked on a worker for the start
     * and the end of the quarter day now running, and again whenever that day
     * or the window moves on.
     */

    // Internal
    private ClockManager clockManager;
    private ClimateManager climateManager;
    private WeatherManager weatherManager;
    private WeatherPatternManager weatherPatternManager;
    private BiomeManager biomeManager;
    private ThreadHandle threadHandle;

    // Internal \\

    @Override
    protected void get() {

        this.clockManager = get(ClockManager.class);
        this.climateManager = get(ClimateManager.class);
        this.weatherManager = get(WeatherManager.class);
        this.weatherPatternManager = get(WeatherPatternManager.class);
        this.biomeManager = get(BiomeManager.class);
        this.threadHandle = getThreadHandleFromThreadName(EngineSetting.GENERAL_THREAD_NAME);
    }

    // Follow \\

    void follow(GridInstance gridInstance, SnowInstance snowInstance, SnowHandle snowHandle) {

        if (snowInstance.isPending() && snowInstance.getPendingPack().isReady())
            snowInstance.showPending();

        if (!climateManager.hasClimate(gridInstance.getWorldHandle()))
            return;

        double steps = clockManager.getCalendarDay() * WeatherSetting.SNOW_STEPS_PER_DAY;
        long step = (long) Math.floor(steps);
        long chunkCoordinate = gridInstance.getActiveChunkCoordinate();
        SnowPackStruct shownSnowPackStruct = snowInstance.getShownPack();
        boolean held = snowInstance.isLying()
                && shownSnowPackStruct.getWorldHandle() == gridInstance.getWorldHandle();
        int originChunkX = resolveOrigin(
                Coordinate2Long.unpackX(chunkCoordinate), shownSnowPackStruct.getOriginChunkX(), held);
        int originChunkZ = resolveOrigin(
                Coordinate2Long.unpackY(chunkCoordinate), shownSnowPackStruct.getOriginChunkZ(), held);

        snowInstance.setBlend(Math.clamp(steps - shownSnowPackStruct.getStep(), 0.0, 1.0));

        if (snowInstance.isPending()
                || (held && shownSnowPackStruct.holds(
                gridInstance.getWorldHandle(), originChunkX, originChunkZ, step)))
            return;

        request(gridInstance, snowInstance, snowHandle, originChunkX, originChunkZ, step);
    }

    private int resolveOrigin(int chunk, int heldOrigin, boolean held) {

        int origin = (Math.floorDiv(chunk, WeatherSetting.SNOW_NODE_CHUNKS) - WeatherSetting.SNOW_NODE_HALF_SIDE)
                * WeatherSetting.SNOW_NODE_CHUNKS;

        return held && Math.abs(origin - heldOrigin)
                <= WeatherSetting.SNOW_NODE_DRIFT * WeatherSetting.SNOW_NODE_CHUNKS ? heldOrigin : origin;
    }

    // Request \\

    private void request(
            GridInstance gridInstance,
            SnowInstance snowInstance,
            SnowHandle snowHandle,
            int originChunkX,
            int originChunkZ,
            long step) {

        SnowPackStruct snowPackStruct = snowInstance.getPendingPack();
        int daysPerYear = clockManager.getDaysPerYear();
        long lastDay = Math.floorDiv(step + 1, (long) WeatherSetting.SNOW_STEPS_PER_DAY);
        long firstDay = lastDay - daysPerYear - 1;
        int days = (int) (lastDay - firstDay) + 1;

        snowPackStruct.place(gridInstance.getWorldHandle(), snowHandle, originChunkX, originChunkZ, step);
        snowPackStruct.layClimate(firstDay, days);

        for (int i = 0; i < days; i++) {
            weatherPatternManager.sampleClimate(
                    Math.floorMod(firstDay + i, daysPerYear) / (double) daysPerYear, i,
                    snowPackStruct.getBaseTemperatures(), snowPackStruct.getTemperatureVariances());
            snowPackStruct.getSeasonNames()[i] = clockManager.getSeasonOfDay(
                    gridInstance.getWorldHandle(), firstDay + i);
        }

        snowInstance.beginPending();
        snowPackStruct.setFuture(executeAsync(threadHandle, () -> work(gridInstance, snowPackStruct)));
    }

    // Work \\

    private void work(GridInstance gridInstance, SnowPackStruct snowPackStruct) {

        long[] nodeChunks = resolveNodeChunks(gridInstance, snowPackStruct);
        BiomeHandle[] biomeHandles = resolveBiomes(snowPackStruct, nodeChunks);

        fillDepths(
                snowPackStruct, nodeChunks, biomeHandles, snowPackStruct.getStep(), snowPackStruct.getStartDepths());
        fillDepths(
                snowPackStruct, nodeChunks, biomeHandles, snowPackStruct.getStep() + 1,
                snowPackStruct.getEndDepths());
    }

    private long[] resolveNodeChunks(GridInstance gridInstance, SnowPackStruct snowPackStruct) {

        WorldHandle worldHandle = snowPackStruct.getWorldHandle();
        GlobeFrameStruct globeFrameStruct = new GlobeFrameStruct();
        long[] nodeChunks = new long[WeatherSetting.SNOW_NODE_COUNT];

        for (int node = 0; node < nodeChunks.length; node++) {

            gridInstance.resolveFrame(
                    WorldWrapUtility.wrapAroundWorld(worldHandle, resolveNodeChunk(snowPackStruct, node)),
                    globeFrameStruct);
            nodeChunks[node] = globeFrameStruct.getCanonicalCoordinate();
        }

        return nodeChunks;
    }

    private BiomeHandle[] resolveBiomes(SnowPackStruct snowPackStruct, long[] nodeChunks) {

        BiomeHandle[] biomeHandles = new BiomeHandle[nodeChunks.length];

        for (int node = 0; node < nodeChunks.length; node++)
            biomeHandles[node] = biomeManager.getBiome(snowPackStruct.getWorldHandle(), nodeChunks[node]);

        return biomeHandles;
    }

    private long resolveNodeChunk(SnowPackStruct snowPackStruct, int node) {
        return Coordinate2Long.pack(
                snowPackStruct.getOriginChunkX()
                + node % WeatherSetting.SNOW_NODE_SIDE * WeatherSetting.SNOW_NODE_CHUNKS,
                snowPackStruct.getOriginChunkZ()
                + node / WeatherSetting.SNOW_NODE_SIDE * WeatherSetting.SNOW_NODE_CHUNKS);
    }

    private void fillDepths(
            SnowPackStruct snowPackStruct,
            long[] nodeChunks,
            BiomeHandle[] biomeHandles,
            long step,
            float[] depths) {

        Short2ObjectOpenHashMap<float[]> biomeID2Depths = new Short2ObjectOpenHashMap<>();
        float[] airs = sampleAirs(snowPackStruct.getWorldHandle(), nodeChunks, step);
        Vector2 expected = new Vector2();

        for (int node = 0; node < biomeHandles.length; node++) {

            BiomeHandle biomeHandle = biomeHandles[node];
            float[] yearDepths = biomeID2Depths.get(biomeHandle.getBiomeID());

            if (yearDepths == null) {
                yearDepths = walkYear(snowPackStruct, biomeHandle, step, expected);
                biomeID2Depths.put(biomeHandle.getBiomeID(), yearDepths);
            }

            System.arraycopy(
                    yearDepths, 0, depths, node * WeatherSetting.SNOW_BANDS, WeatherSetting.SNOW_BANDS);
            walkWeather(snowPackStruct, biomeHandle, step, node, airs, depths, expected);
        }
    }

    // Year \\

    private float[] walkYear(SnowPackStruct snowPackStruct, BiomeHandle biomeHandle, long step, Vector2 expected) {

        float[] depths = new float[WeatherSetting.SNOW_BANDS];
        double lastDay = (step - WeatherSetting.SNOW_WEATHER_STEPS) * (double) WeatherSetting.SNOW_STEP_DAYS;
        String seasonName = null;

        for (double day = lastDay - Math.floor(lastDay - snowPackStruct.getFirstDay()); day < lastDay; day++) {

            int index = resolveDayIndex(snowPackStruct, day);
            String daySeasonName = snowPackStruct.getSeasonNames()[index];

            if (!daySeasonName.equals(seasonName)) {
                seasonName = daySeasonName;
                weatherManager.resolveExpectedPrecipitation(biomeHandle, seasonName, expected);
            }

            advanceBands(snowPackStruct, biomeHandle, index, 0f, expected.x, expected.y, 1f, depths, 0);
        }

        return depths;
    }

    private int resolveDayIndex(SnowPackStruct snowPackStruct, double day) {
        return Math.clamp(
                (long) Math.floor(day) - snowPackStruct.getFirstDay(), 0, snowPackStruct.getSeasonNames().length - 1);
    }

    // Weather \\

    private float[] sampleAirs(WorldHandle worldHandle, long[] nodeChunks, long step) {

        int side = WeatherSetting.SNOW_WEATHER_SIDE;
        int places = WeatherSetting.SNOW_WEATHER_STEPS * side * side;
        float[] airs = new float[places * WeatherSetting.SNOW_AIR_VALUES];

        for (int i = 0; i < places; i++) {

            int place = i % (side * side);
            long nodeChunk = nodeChunks[(place / side * WeatherSetting.SNOW_NODE_SIDE + place % side)
                    * WeatherSetting.SNOW_WEATHER_STRIDE];
            AirStruct airStruct = climateManager.resolveAirAt(
                    worldHandle,
                    (double) Coordinate2Long.unpackX(nodeChunk) * EngineSetting.CHUNK_SIZE,
                    (double) Coordinate2Long.unpackY(nodeChunk) * EngineSetting.CHUNK_SIZE,
                    (step - i / (side * side)) * (double) WeatherSetting.SNOW_STEP_DAYS);
            int offset = i * WeatherSetting.SNOW_AIR_VALUES;

            airs[offset + WeatherSetting.SNOW_AIR_SEVERITY] = airStruct.getSeverity();
            airs[offset + WeatherSetting.SNOW_AIR_BREEZE] = airStruct.getBreeze();
            airs[offset + WeatherSetting.SNOW_AIR_WARMTH] = airStruct.getWarmth();
        }

        return airs;
    }

    private void walkWeather(
            SnowPackStruct snowPackStruct,
            BiomeHandle biomeHandle,
            long step,
            int node,
            float[] airs,
            float[] depths,
            Vector2 expected) {

        int side = WeatherSetting.SNOW_WEATHER_SIDE;
        int place = node / WeatherSetting.SNOW_NODE_SIDE / WeatherSetting.SNOW_WEATHER_STRIDE * side
                + node % WeatherSetting.SNOW_NODE_SIDE / WeatherSetting.SNOW_WEATHER_STRIDE;
        String seasonName = null;

        for (int age = WeatherSetting.SNOW_WEATHER_STEPS - 1; age >= 0; age--) {

            int index = resolveDayIndex(snowPackStruct, (step - age) * (double) WeatherSetting.SNOW_STEP_DAYS);
            String daySeasonName = snowPackStruct.getSeasonNames()[index];

            if (!daySeasonName.equals(seasonName)) {
                seasonName = daySeasonName;
                weatherManager.resolveExpectedPrecipitation(biomeHandle, seasonName, expected);
            }

            float intensity = expected.x;
            float wetOffset = expected.y;
            float certainty = resolveCertainty(age);
            float warmth = 0f;

            if (certainty > 0f) {

                int offset = (age * side * side + place) * WeatherSetting.SNOW_AIR_VALUES;
                WeatherHandle weatherHandle = weatherManager.resolveWeatherInSeason(
                        biomeHandle, airs[offset + WeatherSetting.SNOW_AIR_SEVERITY],
                        airs[offset + WeatherSetting.SNOW_AIR_BREEZE], seasonName);

                warmth = airs[offset + WeatherSetting.SNOW_AIR_WARMTH] * certainty;
                intensity += (weatherHandle.getPrecipitationIntensity() - intensity) * certainty;
                wetOffset += (weatherHandle.getTemperatureModifier() - weatherHandle.getPrecipitationIntensity()
                        * WeatherSetting.TEMPERATURE_PRECIPITATION_COOLING - wetOffset) * certainty;
            }

            advanceBands(
                    snowPackStruct, biomeHandle, index, warmth, intensity, wetOffset, WeatherSetting.SNOW_STEP_DAYS,
                    depths, node * WeatherSetting.SNOW_BANDS);
        }
    }

    private float resolveCertainty(int age) {

        float days = age * WeatherSetting.SNOW_STEP_DAYS;

        return Math.clamp((WeatherSetting.SNOW_WEATHER_DAYS - days)
                / (WeatherSetting.SNOW_WEATHER_DAYS - WeatherSetting.SNOW_WEATHER_CERTAIN_DAYS), 0f, 1f);
    }

    // Bands \\

    private void advanceBands(
            SnowPackStruct snowPackStruct,
            BiomeHandle biomeHandle,
            int dayIndex,
            float warmth,
            float intensity,
            float wetOffset,
            float days,
            float[] depths,
            int offset) {

        float seaLevelTemperature = snowPackStruct.getBaseTemperatures()[dayIndex] + biomeHandle.getTemperature()
                + warmth;
        float temperatureVariance = snowPackStruct.getTemperatureVariances()[dayIndex];

        for (int band = 0; band < WeatherSetting.SNOW_BANDS; band++) {

            float temperature = seaLevelTemperature - ClimateUtility.resolveLapse(
                    snowPackStruct.getWorldHandle(), band * WeatherSetting.SNOW_BAND_BLOCKS);

            depths[offset + band] = SnowUtility.advanceDepth(
                    snowPackStruct.getSnowHandle(), depths[offset + band], intensity, temperature + wetOffset,
                    temperature, temperatureVariance, days);
        }
    }
}
