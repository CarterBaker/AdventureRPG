package application.bootstrap.weatherpipeline.weathermanager;

import application.bootstrap.calendarpipeline.clockmanager.ClockManager;
import application.bootstrap.weatherpipeline.WeatherSetting;
import application.bootstrap.weatherpipeline.seasonmanager.SeasonManager;
import application.bootstrap.weatherpipeline.weather.WeatherHandle;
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
     * Owns the weather definition palette and answers what the weather is at
     * any point of the world. WeatherFlowSystem scrolls the static weather
     * image across the world; RegionSampleSystem reads a pixel of it as a
     * percentile and walks the governing biome's pool for the active season,
     * which is built once per season, ordered calmest to most severe, and
     * cached by biome ID until the season turns or a biome is rebuilt live.
     * The answer is a pure function of position and shared world time, so
     * every player sees the same weather. The flow can be held where a
     * recording puts it and let go again. resolveWeatherInSeason() answers for
     * any season, its pools kept apart from the live ones, so the weather of
     * another day can be worked out as it stood, and
     * resolveExpectedPrecipitation() what a biome's season can be expected to
     * drop, by its intensity and how far below the season its wet hours run.
     * Every weather is resolved in
     * awake(), so those pools build off the main thread.
     */

    // Internal
    private ClockManager clockManager;
    private BiomeManager biomeManager;
    private SeasonManager seasonManager;
    private WorldManager worldManager;
    private WeatherFlowSystem weatherFlowSystem;
    private RegionSampleSystem regionSampleSystem;

    // Palette
    private Object2IntOpenHashMap<String> weatherName2WeatherID;
    private ObjectArrayList<WeatherHandle> weatherID2WeatherHandle;

    // Season
    private String activeSeason;
    private int poolBiomeRevision;

    // Biome Pools
    private Short2ObjectOpenHashMap<ObjectArrayList<WeatherHandle>> biomeID2WeatherHandles;
    private Short2ObjectOpenHashMap<FloatArrayList> biomeID2WeatherChances;

    // History Pools
    private Long2ObjectOpenHashMap<ObjectArrayList<WeatherHandle>> historyKey2Handles;
    private Long2ObjectOpenHashMap<FloatArrayList> historyKey2Chances;

    // Internal \\

    @Override
    protected void create() {

        // Palette
        this.weatherName2WeatherID = RegistryUtility.createNameIndex();
        this.weatherID2WeatherHandle = RegistryUtility.createPalette();

        // Biome Pools
        this.biomeID2WeatherHandles = new Short2ObjectOpenHashMap<>();
        this.biomeID2WeatherChances = new Short2ObjectOpenHashMap<>();

        // History Pools
        this.historyKey2Handles = new Long2ObjectOpenHashMap<>();
        this.historyKey2Chances = new Long2ObjectOpenHashMap<>();

        this.weatherFlowSystem = create(WeatherFlowSystem.class);
        this.regionSampleSystem = create(RegionSampleSystem.class);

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

        biomeID2WeatherHandles.clear();
        biomeID2WeatherChances.clear();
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

    private void buildBiomePool(BiomeHandle biomeHandle) {

        ObjectArrayList<WeatherHandle> handles = new ObjectArrayList<>();
        FloatArrayList weightedChances = new FloatArrayList();

        buildPool(biomeHandle, activeSeason, handles, weightedChances);
        biomeID2WeatherHandles.put(biomeHandle.getBiomeID(), handles);
        biomeID2WeatherChances.put(biomeHandle.getBiomeID(), weightedChances);
    }

    private void buildPool(
            BiomeHandle biomeHandle,
            String seasonName,
            ObjectArrayList<WeatherHandle> handles,
            FloatArrayList weightedChances) {

        String resolvedSeason = seasonName;
        ObjectArrayList<String> names = biomeHandle.getWeatherNamesForSeason(seasonName);

        if (names.isEmpty()) {
            resolvedSeason = resolveFallbackSeasonName(biomeHandle, seasonName);
            names = biomeHandle.getWeatherNamesForSeason(resolvedSeason);
        }

        FloatArrayList chances = biomeHandle.getWeatherChancesForSeason(resolvedSeason);
        float precipitationBias = seasonManager.getSeasonHandleFromSeasonName(resolvedSeason)
                .getPrecipitationChanceScale();

        for (int i = 0; i < names.size(); i++) {

            WeatherHandle weatherHandle = getWeatherHandleFromWeatherName(names.get(i));
            float chance = chances.getFloat(i);

            if (weatherHandle.getPrecipitationIntensity() > 0f)
                chance *= precipitationBias;

            insertBySeverity(handles, weightedChances, weatherHandle, chance);
        }
    }

    // History \\

    public WeatherHandle resolveWeatherInSeason(long worldChunkCoordinate, float noisePercentile, String seasonName) {
        return resolveWeatherInSeason(resolveBiome(worldChunkCoordinate), noisePercentile, seasonName);
    }

    public WeatherHandle resolveWeatherInSeason(BiomeHandle biomeHandle, float noisePercentile, String seasonName) {
        synchronized (historyKey2Handles) {

            long key = ensureHistoryPool(biomeHandle, seasonName);

            return regionSampleSystem.pickFromPool(
                    historyKey2Handles.get(key), historyKey2Chances.get(key), noisePercentile);
        }
    }

    public void resolveExpectedPrecipitation(BiomeHandle biomeHandle, String seasonName, Vector2 out) {
        synchronized (historyKey2Handles) {

            long key = ensureHistoryPool(biomeHandle, seasonName);
            ObjectArrayList<WeatherHandle> handles = historyKey2Handles.get(key);
            FloatArrayList chances = historyKey2Chances.get(key);
            float totalChance = 0f;
            float intensity = 0f;
            float wetOffset = 0f;

            for (int i = 0; i < handles.size(); i++) {

                float chance = Math.max(0f, chances.getFloat(i));
                float fallen = chance * handles.get(i).getPrecipitationIntensity();

                totalChance += chance;
                intensity += fallen;
                wetOffset += fallen * (handles.get(i).getTemperatureModifier()
                        - handles.get(i).getPrecipitationIntensity()
                        * WeatherSetting.TEMPERATURE_PRECIPITATION_COOLING);
            }

            out.set(totalChance > 0f ? intensity / totalChance : 0f, intensity > 0f ? wetOffset / intensity : 0f);
        }
    }

    private long ensureHistoryPool(BiomeHandle biomeHandle, String seasonName) {

        long key = ((long) biomeHandle.getBiomeID() << Integer.SIZE)
                | (RegistryUtility.toNameSeed(seasonName) & WeatherSetting.WEATHER_HISTORY_KEY_MASK);

        if (historyKey2Handles.containsKey(key))
            return key;

        ObjectArrayList<WeatherHandle> handles = new ObjectArrayList<>();
        FloatArrayList weightedChances = new FloatArrayList();

        buildPool(biomeHandle, seasonName, handles, weightedChances);
        historyKey2Handles.put(key, handles);
        historyKey2Chances.put(key, weightedChances);

        return key;
    }

    // Pools \\

    private void insertBySeverity(
            ObjectArrayList<WeatherHandle> handles,
            FloatArrayList chances,
            WeatherHandle weatherHandle,
            float chance) {

        int index = handles.size();

        while (index > 0 && handles.get(index - 1).getSeverity() > weatherHandle.getSeverity())
            index--;

        handles.add(index, weatherHandle);
        chances.add(index, chance);
    }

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

    public void holdFlow(double offsetXBlocks, double offsetZBlocks) {
        weatherFlowSystem.holdFlow(offsetXBlocks, offsetZBlocks);
    }

    public void releaseFlow() {
        weatherFlowSystem.releaseFlow();
    }

    public double getFlowOffsetXBlocks() {
        return weatherFlowSystem.getOffsetXBlocks();
    }

    public double getFlowOffsetZBlocks() {
        return weatherFlowSystem.getOffsetZBlocks();
    }

    public float sampleNoisePercentile(double noiseChunkX, double noiseChunkZ) {
        return regionSampleSystem.samplePercentile(noiseChunkX, noiseChunkZ);
    }

    public WeatherHandle resolveWeather(long worldChunkCoordinate, float noisePercentile) {

        if (!hasActiveWeatherPool())
            throwException("Cannot resolve weather before any season has been resolved. "
                    + "Callers should check hasActiveWeatherPool() first.");

        BiomeHandle biomeHandle = resolveBiome(worldChunkCoordinate);
        short biomeID = biomeHandle.getBiomeID();

        if (!biomeID2WeatherHandles.containsKey(biomeID))
            buildBiomePool(biomeHandle);

        return regionSampleSystem.pickFromPool(
                biomeID2WeatherHandles.get(biomeID),
                biomeID2WeatherChances.get(biomeID),
                noisePercentile);
    }
}
