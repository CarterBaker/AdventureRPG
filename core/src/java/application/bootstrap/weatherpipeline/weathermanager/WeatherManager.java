package application.bootstrap.weatherpipeline.weathermanager;

import application.bootstrap.calendarpipeline.clockmanager.ClockManager;
import application.bootstrap.weatherpipeline.WeatherSetting;
import application.bootstrap.weatherpipeline.seasonmanager.SeasonManager;
import application.bootstrap.weatherpipeline.weather.WeatherHandle;
import application.bootstrap.weatherpipeline.weather.WeatherPoolStruct;
import application.bootstrap.worldpipeline.biome.BiomeHandle;
import application.bootstrap.worldpipeline.biomemanager.BiomeManager;
import application.bootstrap.worldpipeline.util.WorldWrapUtility;
import application.bootstrap.worldpipeline.worldmanager.WorldManager;
import engine.root.EngineSetting;
import engine.root.ManagerPackage;
import engine.util.mathematics.vectors.Vector2;
import engine.util.registry.RegistryUtility;
import it.unimi.dsi.fastutil.floats.FloatArrayList;
import it.unimi.dsi.fastutil.longs.Long2ObjectOpenHashMap;
import it.unimi.dsi.fastutil.objects.Object2IntOpenHashMap;
import it.unimi.dsi.fastutil.objects.ObjectArrayList;
import it.unimi.dsi.fastutil.shorts.Short2ObjectOpenHashMap;

public class WeatherManager extends ManagerPackage {

    /*
     * Owns the weather definition palette and says which weather belongs to
     * the air over a place: how unsettled that air is and how fast it blows
     * pick from the governing biome's pool for the season, which is built
     * once per season and kept by biome until the season turns or a biome is
     * rebuilt live. resolveWeatherInSeason() answers for any season, its pools
     * kept apart from the live ones, so any thread can work out the weather of
     * another day, and resolveExpectedPrecipitation() what a biome's season
     * can be expected to drop, by its intensity and how far below the season
     * its wet hours run. WeatherFlowSystem keeps the day the weather runs on
     * and carries the clouds overhead with the wind; a recording can hold
     * both and let them go again. Every weather is resolved in awake(), so
     * the pools build off the main thread.
     */

    // Internal
    private ClockManager clockManager;
    private BiomeManager biomeManager;
    private SeasonManager seasonManager;
    private WorldManager worldManager;
    private WeatherFlowSystem weatherFlowSystem;

    // Palette
    private Object2IntOpenHashMap<String> weatherName2WeatherID;
    private ObjectArrayList<WeatherHandle> weatherID2WeatherHandle;

    // Season
    private String activeSeason;
    private int poolBiomeRevision;

    // Biome Pools
    private Short2ObjectOpenHashMap<WeatherPoolStruct> biomeID2WeatherPoolStruct;

    // History Pools
    private Long2ObjectOpenHashMap<WeatherPoolStruct> historyKey2WeatherPoolStruct;

    // Internal \\

    @Override
    protected void create() {

        // Palette
        this.weatherName2WeatherID = RegistryUtility.createNameIndex();
        this.weatherID2WeatherHandle = RegistryUtility.createPalette();

        // Biome Pools
        this.biomeID2WeatherPoolStruct = new Short2ObjectOpenHashMap<>();

        // History Pools
        this.historyKey2WeatherPoolStruct = new Long2ObjectOpenHashMap<>();

        this.weatherFlowSystem = create(WeatherFlowSystem.class);

        create(WeatherLoader.class);
    }

    @Override
    protected void awake() {
        internalLoader.requestAll();
    }

    @Override
    protected void get() {

        this.clockManager = get(ClockManager.class);
        this.biomeManager = get(BiomeManager.class);
        this.seasonManager = get(SeasonManager.class);
        this.worldManager = get(WorldManager.class);
    }

    @Override
    protected void update() {

        String currentSeason = clockManager.getClockHandle().getCurrentSeason();
        int biomeRevision = biomeManager.getRevision();

        if (currentSeason == null || (currentSeason.equals(activeSeason) && biomeRevision == poolBiomeRevision))
            return;

        if (biomeRevision != poolBiomeRevision)
            clearHistoryPools();

        biomeID2WeatherPoolStruct.clear();
        this.activeSeason = currentSeason;
        this.poolBiomeRevision = biomeRevision;
    }

    // Management \\

    short registerWeatherName(String weatherName) {
        return (short) RegistryUtility.registerID(
                weatherName2WeatherID, weatherID2WeatherHandle, weatherName, EngineSetting.REGISTRY_SHORT_ID_COUNT);
    }

    void addWeatherHandle(WeatherHandle weatherHandle) {

        if (weatherID2WeatherHandle.get(weatherHandle.getWeatherID()) != null)
            throwException("Duplicate weather name: '" + weatherHandle.getWeatherName()
                    + "' was registered more than once");

        weatherID2WeatherHandle.set(weatherHandle.getWeatherID(), weatherHandle);
    }

    // On-Demand \\

    public void request(String weatherName) {
        ((WeatherLoader) internalLoader).request(weatherName);
    }

    // Biome Pool \\

    private BiomeHandle resolveBiome(long worldChunkCoordinate) {
        return biomeManager.getBiome(
                worldManager.getActiveWorld(),
                WorldWrapUtility.wrapAroundWorld(worldManager.getActiveWorld(), worldChunkCoordinate));
    }

    private WeatherPoolStruct buildPool(BiomeHandle biomeHandle, String seasonName) {

        String resolvedSeason = seasonName;
        ObjectArrayList<String> names = biomeHandle.getWeatherNamesForSeason(seasonName);

        if (names.isEmpty()) {
            resolvedSeason = resolveFallbackSeasonName(biomeHandle, seasonName);
            names = biomeHandle.getWeatherNamesForSeason(resolvedSeason);
        }

        FloatArrayList chances = biomeHandle.getWeatherChancesForSeason(resolvedSeason);
        float precipitationBias = seasonManager.getSeasonHandleFromSeasonName(resolvedSeason)
                .getPrecipitationChanceScale();

        WeatherPoolStruct weatherPoolStruct = new WeatherPoolStruct();

        for (int i = 0; i < names.size(); i++) {

            WeatherHandle weatherHandle = getWeatherHandleFromWeatherName(names.get(i));
            float chance = chances.getFloat(i);

            if (weatherHandle.getPrecipitationIntensity() > 0f)
                chance *= precipitationBias;

            weatherPoolStruct.add(weatherHandle, chance);
        }

        return weatherPoolStruct;
    }

    // History \\

    public WeatherHandle resolveWeatherInSeason(
            BiomeHandle biomeHandle,
            float severity,
            float breeze,
            String seasonName) {
        synchronized (historyKey2WeatherPoolStruct) {
            return resolveHistoryPool(biomeHandle, seasonName).pick(severity, breeze);
        }
    }

    public void resolveExpectedPrecipitation(BiomeHandle biomeHandle, String seasonName, Vector2 out) {
        synchronized (historyKey2WeatherPoolStruct) {

            WeatherPoolStruct weatherPoolStruct = resolveHistoryPool(biomeHandle, seasonName);
            float totalChance = weatherPoolStruct.getTotalChance();
            float intensity = 0f;
            float wetOffset = 0f;

            for (int i = 0; i < weatherPoolStruct.size(); i++) {

                WeatherHandle weatherHandle = weatherPoolStruct.getWeatherHandle(i);
                float fallen = weatherPoolStruct.getChance(i) * weatherHandle.getPrecipitationIntensity();

                intensity += fallen;
                wetOffset += fallen * (weatherHandle.getTemperatureModifier()
                        - weatherHandle.getPrecipitationIntensity()
                        * WeatherSetting.TEMPERATURE_PRECIPITATION_COOLING);
            }

            out.set(totalChance > 0f ? intensity / totalChance : 0f, intensity > 0f ? wetOffset / intensity : 0f);
        }
    }

    private void clearHistoryPools() {
        synchronized (historyKey2WeatherPoolStruct) {
            historyKey2WeatherPoolStruct.clear();
        }
    }

    private WeatherPoolStruct resolveHistoryPool(BiomeHandle biomeHandle, String seasonName) {

        long key = ((long) biomeHandle.getBiomeID() << Integer.SIZE)
                | (RegistryUtility.toNameSeed(seasonName) & WeatherSetting.WEATHER_HISTORY_KEY_MASK);
        WeatherPoolStruct weatherPoolStruct = historyKey2WeatherPoolStruct.get(key);

        if (weatherPoolStruct == null) {
            weatherPoolStruct = buildPool(biomeHandle, seasonName);
            historyKey2WeatherPoolStruct.put(key, weatherPoolStruct);
        }

        return weatherPoolStruct;
    }

    // Pools \\

    private String resolveFallbackSeasonName(BiomeHandle biomeHandle, String season) {

        if (!biomeHandle.hasAnyWeathers())
            throwException("Biome \"" + biomeHandle.getBiomeName() +
                    "\" has no \"weathers\" block defined at all — cannot resolve any season, including \""
                    + season + "\"");

        String fallbackSeason = biomeHandle.getDefinedSeasonNames().get(0);

        errorLog("[WeatherManager] Biome \"" + biomeHandle.getBiomeName() +
                "\" has no weathers defined for season \"" + season + "\" — falling back to \"" +
                fallbackSeason + "\". Defined seasons: " + biomeHandle.getDefinedSeasonNames());

        return fallbackSeason;
    }

    // Accessible \\

    public boolean hasWeather(String weatherName) {
        return RegistryUtility.getHandle(weatherName2WeatherID, weatherID2WeatherHandle, weatherName) != null;
    }

    public short getWeatherIDFromWeatherName(String weatherName) {

        if (!hasWeather(weatherName))
            request(weatherName);

        if (!hasWeather(weatherName))
            throwException("Weather \"" + weatherName + "\" was not registered after its on-demand load completed — "
                    + "the loaded file must declare a different weather name than the one requested. "
                    + "Check for a resource-name/path mismatch between the weather directory and its declared name.");

        return (short) weatherName2WeatherID.getInt(weatherName);
    }

    public WeatherHandle getWeatherHandleFromWeatherID(short weatherID) {

        WeatherHandle weatherHandle = RegistryUtility.getHandle(weatherID2WeatherHandle, weatherID);

        if (weatherHandle == null)
            throwException("No handle registered for weather ID: " + weatherID);

        return weatherHandle;
    }

    public WeatherHandle getWeatherHandleFromWeatherName(String weatherName) {
        return getWeatherHandleFromWeatherID(getWeatherIDFromWeatherName(weatherName));
    }

    public boolean hasActiveWeatherPool() {
        return activeSeason != null;
    }

    public void holdFlow(double calendarDay, double offsetXBlocks, double offsetZBlocks) {
        weatherFlowSystem.holdFlow(calendarDay, offsetXBlocks, offsetZBlocks);
    }

    public void releaseFlow() {
        weatherFlowSystem.releaseFlow();
    }

    public void carryFlow(float windX, float windZ) {
        weatherFlowSystem.carryFlow(windX, windZ);
    }

    public double getWeatherDay() {
        return weatherFlowSystem.getWeatherDay();
    }

    public double getFlowOffsetXBlocks() {
        return weatherFlowSystem.getOffsetXBlocks();
    }

    public double getFlowOffsetZBlocks() {
        return weatherFlowSystem.getOffsetZBlocks();
    }

    public int getWeatherCount() {
        return weatherID2WeatherHandle.size();
    }

    public WeatherHandle resolveWeather(long worldChunkCoordinate, float severity, float breeze) {

        if (!hasActiveWeatherPool())
            throwException("Cannot resolve weather before any season has been resolved. "
                    + "Callers should check hasActiveWeatherPool() first.");

        BiomeHandle biomeHandle = resolveBiome(worldChunkCoordinate);
        WeatherPoolStruct weatherPoolStruct = biomeID2WeatherPoolStruct.get(biomeHandle.getBiomeID());

        if (weatherPoolStruct == null) {
            weatherPoolStruct = buildPool(biomeHandle, activeSeason);
            biomeID2WeatherPoolStruct.put(biomeHandle.getBiomeID(), weatherPoolStruct);
        }

        return weatherPoolStruct.pick(severity, breeze);
    }
}
