package application.bootstrap.mappipeline.mapmanager;

import java.nio.ByteBuffer;
import java.util.concurrent.atomic.AtomicInteger;

import application.bootstrap.calendarpipeline.clockmanager.ClockManager;
import application.bootstrap.mappipeline.MapSetting;
import application.bootstrap.shaderpipeline.texturemanager.TextureManager;
import application.bootstrap.weatherpipeline.WeatherSetting;
import application.bootstrap.weatherpipeline.climate.AirStruct;
import application.bootstrap.weatherpipeline.climate.StormFieldStruct;
import application.bootstrap.weatherpipeline.climatemanager.ClimateManager;
import application.bootstrap.weatherpipeline.cloud.CloudHandle;
import application.bootstrap.weatherpipeline.snow.SnowHandle;
import application.bootstrap.weatherpipeline.snowmanager.SnowManager;
import application.bootstrap.weatherpipeline.util.SnowUtility;
import application.bootstrap.weatherpipeline.weather.WeatherGasStruct;
import application.bootstrap.weatherpipeline.weather.WeatherHandle;
import application.bootstrap.weatherpipeline.weathermanager.WeatherManager;
import application.bootstrap.weatherpipeline.weatherpatternmanager.WeatherPatternManager;
import application.bootstrap.worldpipeline.WorldSetting;
import application.bootstrap.worldpipeline.biome.BiomeHandle;
import application.bootstrap.worldpipeline.biomemanager.BiomeManager;
import application.bootstrap.worldpipeline.util.GlobeUtility;
import application.bootstrap.worldpipeline.world.WorldHandle;
import application.kernel.threadpipeline.thread.ThreadHandle;
import engine.root.BranchPackage;
import engine.root.EngineSetting;
import engine.util.mathematics.extras.Coordinate2Long;
import engine.util.mathematics.extras.PeriodUtility;
import engine.util.mathematics.vectors.Vector2;
import engine.util.mathematics.vectors.Vector3;
import engine.util.memory.BufferUtility;
import it.unimi.dsi.fastutil.shorts.Short2ObjectOpenHashMap;

class MapWeatherBranch extends BranchPackage {

    /*
     * Keeps the weather image a map view lays over its tiles: which weather
     * stands over every part of the world at this moment, and what share of
     * what it drops falls as snow, for whichever planet the map shows. It is
     * the game's own weather, read from the same image, biomes and season as
     * the sky over a player, on a grid as fine as the weather's own cells. A
     * globe's image lays its six faces side by side, each face's outer texels
     * standing on its edges, so the faces either side of an edge read the same
     * weather along it. The image is worked out on the WorldMap pool, a face
     * to a task, all at once the first time a world is shown and one at a time
     * after, and only once the weather has moved a share of a texel, the
     * season turned or a biome changed, and not before the planet's climate
     * is known. A texel is two bytes, a pixel two
     * texels. What each weather looks like from above, its clouds, its gas and
     * what falls from it, stands once in a small table beside the image,
     * indexed by the weather.
     */

    // Internal
    private ThreadHandle threadHandle;
    private TextureManager textureManager;
    private ClockManager clockManager;
    private ClimateManager climateManager;
    private WeatherManager weatherManager;
    private WeatherPatternManager weatherPatternManager;
    private SnowManager snowManager;
    private BiomeManager biomeManager;

    // Image
    private int imageTexture;
    private int imageSpans;
    private ByteBuffer[] spanBuffers;
    private long requestFrame;
    private boolean ready;

    // Table
    private int tableTexture;
    private ByteBuffer tableBuffer;

    // Pass
    private WorldHandle worldHandle;
    private String seasonName;
    private int biomeRevision;
    private float seaLevelTemperature;
    private SnowHandle snowHandle;
    private double weatherDay;
    private StormFieldStruct stormFieldStruct;
    private int nextSpan;
    private int uploadedSpans;
    private boolean interrupted;
    private AtomicInteger finishedSpans;

    // Internal \\

    @Override
    protected void create() {

        // Image
        this.requestFrame = EngineSetting.INDEX_NOT_FOUND;

        // Pass
        this.stormFieldStruct = new StormFieldStruct();
        this.finishedSpans = new AtomicInteger();
    }

    @Override
    protected void get() {

        this.threadHandle = getThreadHandleFromThreadName(MapSetting.MAP_THREAD_NAME);
        this.textureManager = get(TextureManager.class);
        this.clockManager = get(ClockManager.class);
        this.climateManager = get(ClimateManager.class);
        this.weatherManager = get(WeatherManager.class);
        this.weatherPatternManager = get(WeatherPatternManager.class);
        this.snowManager = get(SnowManager.class);
        this.biomeManager = get(BiomeManager.class);
    }

    @Override
    protected void dispose() {

        if (imageTexture == 0)
            return;

        textureManager.deleteTexture2D(imageTexture);
        textureManager.deleteTexture2D(tableTexture);
    }

    // Request \\

    void request(long frame) {
        this.requestFrame = frame;
    }

    // Update \\

    void update(WorldHandle shownWorldHandle, long frame) {

        if (isPassRunning()) {
            uploadFinishedSpans(shownWorldHandle);
            continuePass();
            return;
        }

        if (shownWorldHandle != worldHandle)
            this.ready = false;

        if (requestFrame >= frame - 1 && climateManager.hasClimate(shownWorldHandle) && needsPass(shownWorldHandle))
            beginPass(shownWorldHandle);
    }

    // Pass \\

    private boolean isPassRunning() {
        return uploadedSpans < imageSpans;
    }

    private boolean needsPass(WorldHandle shownWorldHandle) {

        if (!ready || biomeManager.getRevision() != biomeRevision
                || !resolveSeasonName(shownWorldHandle).equals(seasonName))
            return true;

        return Math.abs(weatherManager.getWeatherDay() - weatherDay) > MapSetting.MAP_WEATHER_PASS_DAYS;
    }

    private String resolveSeasonName(WorldHandle shownWorldHandle) {
        return clockManager.getSeasonOfDay(shownWorldHandle, (long) Math.floor(clockManager.getCalendarDay()));
    }

    private void beginPass(WorldHandle shownWorldHandle) {

        this.worldHandle = shownWorldHandle;
        this.seasonName = resolveSeasonName(shownWorldHandle);
        this.biomeRevision = biomeManager.getRevision();
        this.seaLevelTemperature = weatherPatternManager.resolveSeaLevelTemperature(shownWorldHandle);
        this.snowHandle = snowManager.findSnowHandle(shownWorldHandle);
        this.weatherDay = weatherManager.getWeatherDay();

        climateManager.layStorms(shownWorldHandle, weatherDay, stormFieldStruct);

        resolveImage(shownWorldHandle.isGlobe() ? WorldSetting.GLOBE_FACE_COUNT : 1);
        fillTable();

        this.nextSpan = 0;
        this.uploadedSpans = 0;
        this.interrupted = false;
        finishedSpans.set(0);

        continuePass();
    }

    private void continuePass() {

        int atOnce = ready ? MapSetting.MAP_WEATHER_PASSES_AT_ONCE : imageSpans;

        while (nextSpan < imageSpans && nextSpan - finishedSpans.get() < atOnce) {

            int span = nextSpan++;

            executeAsync(threadHandle, () -> fillSpan(span));
        }
    }

    private void uploadFinishedSpans(WorldHandle shownWorldHandle) {

        if (finishedSpans.get() < imageSpans)
            return;

        int span = uploadedSpans++;

        this.interrupted |= shownWorldHandle != worldHandle;

        if (interrupted) {
            this.ready = false;
            return;
        }

        textureManager.updateTexture2D(
                imageTexture, span * MapSetting.MAP_WEATHER_IMAGE_TEXELS, 0, MapSetting.MAP_WEATHER_IMAGE_TEXELS,
                MapSetting.MAP_WEATHER_TEXELS, spanBuffers[span]);

        this.ready |= uploadedSpans == imageSpans;
    }

    // Image \\

    private void resolveImage(int spans) {

        if (spans == imageSpans)
            return;

        if (imageTexture != 0)
            textureManager.deleteTexture2D(imageTexture);

        this.imageSpans = spans;
        this.spanBuffers = new ByteBuffer[spans];

        for (int i = 0; i < spans; i++)
            spanBuffers[i] = BufferUtility.newByteBuffer(
                    MapSetting.MAP_WEATHER_TEXELS * MapSetting.MAP_WEATHER_TEXELS * Short.BYTES);

        this.imageTexture = textureManager.createTexture2D(
                spans * MapSetting.MAP_WEATHER_IMAGE_TEXELS, MapSetting.MAP_WEATHER_TEXELS,
                EngineSetting.GL_CLAMP_TO_EDGE, EngineSetting.GL_NEAREST);
    }

    private void fillSpan(int span) {
        try {

            AirStruct airStruct = new AirStruct();
            Short2ObjectOpenHashMap<short[]> biomeID2Weathers = new Short2ObjectOpenHashMap<>();
            ByteBuffer spanBuffer = spanBuffers[span];
            boolean globe = worldHandle.isGlobe();
            long originX = globe ? GlobeUtility.faceOriginX(span, GlobeUtility.getFaceBlocks(worldHandle)) : 0L;
            int widthBlocks = globe ? GlobeUtility.getFaceBlocks(worldHandle) : worldHandle.getWorldScale().x;
            int heightBlocks = worldHandle.getWorldScale().y;
            int texels = MapSetting.MAP_WEATHER_TEXELS;

            for (int row = 0; row < texels; row++) {

                double worldZ = resolveSpanBlock(row, heightBlocks);

                for (int column = 0; column < texels; column++)
                    spanBuffer.putShort(
                            (row * texels + column) * Short.BYTES,
                            sampleTexel(
                                    originX + resolveSpanBlock(column, widthBlocks), worldZ, biomeID2Weathers,
                                    airStruct));
            }
        } finally {
            finishedSpans.incrementAndGet();
        }
    }

    private double resolveSpanBlock(int texel, int spanBlocks) {
        return Math.min(spanBlocks - 1.0, texel / (MapSetting.MAP_WEATHER_TEXELS - 1.0) * spanBlocks);
    }

    private short sampleTexel(
            double worldX,
            double worldZ,
            Short2ObjectOpenHashMap<short[]> biomeID2Weathers,
            AirStruct airStruct) {

        BiomeHandle biomeHandle = biomeManager.getBiome(
                worldHandle, Coordinate2Long.pack(
                        (int) Math.floor(worldX / EngineSetting.CHUNK_SIZE),
                        (int) Math.floor(worldZ / EngineSetting.CHUNK_SIZE)));
        short[] weathers = biomeID2Weathers.get(biomeHandle.getBiomeID());

        if (weathers == null) {
            weathers = resolveBiomeWeathers(biomeHandle);
            biomeID2Weathers.put(biomeHandle.getBiomeID(), weathers);
        }

        climateManager.sampleAir(stormFieldStruct, worldX, worldZ, airStruct);

        int severity = Math.min(
                MapSetting.MAP_WEATHER_SEVERITIES - 1,
                (int) (airStruct.getSeverity() * MapSetting.MAP_WEATHER_SEVERITIES));
        int breeze = Math.min(
                MapSetting.MAP_WEATHER_BREEZES - 1, (int) (airStruct.getBreeze() * MapSetting.MAP_WEATHER_BREEZES));

        return weathers[severity * MapSetting.MAP_WEATHER_BREEZES + breeze];
    }

    private short[] resolveBiomeWeathers(BiomeHandle biomeHandle) {

        short[] weathers = new short[MapSetting.MAP_WEATHER_SEVERITIES * MapSetting.MAP_WEATHER_BREEZES];

        for (int i = 0; i < weathers.length; i++) {

            WeatherHandle weatherHandle = weatherManager.resolveWeatherInSeason(
                    biomeHandle,
                    (i / MapSetting.MAP_WEATHER_BREEZES + EngineSetting.CELL_CENTER_OFFSET)
                    / MapSetting.MAP_WEATHER_SEVERITIES,
                    (i % MapSetting.MAP_WEATHER_BREEZES + EngineSetting.CELL_CENTER_OFFSET)
                    / MapSetting.MAP_WEATHER_BREEZES,
                    seasonName);
            int snow = Math.round(resolveSnowShare(biomeHandle, weatherHandle) * MapSetting.MAP_WEATHER_CHANNEL_MAX);

            weathers[i] = (short) (weatherHandle.getWeatherID() | snow << MapSetting.MAP_WEATHER_SNOW_SHIFT);
        }

        return weathers;
    }

    private float resolveSnowShare(BiomeHandle biomeHandle, WeatherHandle weatherHandle) {

        if (snowHandle == null)
            return 0f;

        return SnowUtility.resolveSnowShare(
                snowHandle, seaLevelTemperature + biomeHandle.getTemperature() + weatherHandle.getTemperatureModifier()
                - weatherHandle.getPrecipitationIntensity() * WeatherSetting.TEMPERATURE_PRECIPITATION_COOLING);
    }

    // Table \\

    private void fillTable() {

        int weatherCount = weatherManager.getWeatherCount();

        if (weatherCount > MapSetting.MAP_WEATHER_KINDS)
            throwException("The world map holds " + MapSetting.MAP_WEATHER_KINDS + " weathers, and " + weatherCount
                    + " are registered");

        if (tableTexture == 0) {
            this.tableBuffer = BufferUtility.newByteBuffer(
                    MapSetting.MAP_WEATHER_KINDS * MapSetting.MAP_WEATHER_ROWS * EngineSetting.COLOR_CHANNEL_COUNT);
            this.tableTexture = textureManager.createTexture2D(
                    MapSetting.MAP_WEATHER_KINDS, MapSetting.MAP_WEATHER_ROWS, EngineSetting.GL_CLAMP_TO_EDGE,
                    EngineSetting.GL_NEAREST);
        }

        for (short weatherID = 1; weatherID < weatherCount; weatherID++)
            fillWeather(weatherManager.getWeatherHandleFromWeatherID(weatherID));

        textureManager.updateTexture2D(
                tableTexture, 0, 0, MapSetting.MAP_WEATHER_KINDS, MapSetting.MAP_WEATHER_ROWS, tableBuffer);
    }

    private void fillWeather(WeatherHandle weatherHandle) {

        float red = 0f;
        float green = 0f;
        float blue = 0f;
        float fullness = 0f;
        float total = 0f;

        for (int i = 0; i < weatherHandle.getCloudCount(); i++) {

            CloudHandle cloudHandle = weatherHandle.getCloudHandle(i);
            float share = weatherHandle.getCloudCoverage(i);

            red += cloudHandle.getCloudColor().x * share;
            green += cloudHandle.getCloudColor().y * share;
            blue += cloudHandle.getCloudColor().z * share;
            fullness += cloudHandle.getFullness() * share;
            total += share;
        }

        float scale = total > 0f ? 1f / total : 0f;
        WeatherGasStruct weatherGasStruct = weatherHandle.getGas();
        Vector3 gasColor = weatherGasStruct.getColor();
        float gasCover = 1f - (float) Math.exp(
                -weatherGasStruct.getDensity() * weatherGasStruct.getHeight() * MapSetting.MAP_WEATHER_GAS_DEPTH);

        writeRow(
                weatherHandle, MapSetting.MAP_WEATHER_ROW_CLOUD, red * scale, green * scale, blue * scale,
                weatherHandle.getCloudCoverage());
        writeRow(weatherHandle, MapSetting.MAP_WEATHER_ROW_GAS, gasColor.x, gasColor.y, gasColor.z, gasCover);
        writeRow(
                weatherHandle, MapSetting.MAP_WEATHER_ROW_FALL, weatherHandle.getPrecipitationIntensity(),
                weatherHandle.getWindSpeedScale() / MapSetting.MAP_WEATHER_WIND_MAX, fullness * scale,
                weatherGasStruct.getSwirl());
    }

    private void writeRow(WeatherHandle weatherHandle, int row, float x, float y, float z, float w) {

        int offset = (row * MapSetting.MAP_WEATHER_KINDS + weatherHandle.getWeatherID())
                * EngineSetting.COLOR_CHANNEL_COUNT;

        tableBuffer.put(offset + EngineSetting.RGBA_RED_OFFSET, toChannel(x));
        tableBuffer.put(offset + EngineSetting.RGBA_GREEN_OFFSET, toChannel(y));
        tableBuffer.put(offset + EngineSetting.RGBA_BLUE_OFFSET, toChannel(z));
        tableBuffer.put(offset + EngineSetting.RGBA_ALPHA_OFFSET, toChannel(w));
    }

    private byte toChannel(float value) {
        return (byte) Math.round(Math.clamp(value, 0f, 1f) * MapSetting.MAP_WEATHER_CHANNEL_MAX);
    }

    // Accessible \\

    boolean isReady(WorldHandle shownWorldHandle) {
        return ready && shownWorldHandle == worldHandle;
    }

    int getImageTexture() {
        return imageTexture;
    }

    int getTableTexture() {
        return tableTexture;
    }

    void resolveTurn(Vector2 out) {

        double turns = weatherManager.getWeatherDay() * MapSetting.MAP_WEATHER_TURNS_PER_DAY;

        if (!worldHandle.isGlobe()) {
            out.set((float) -PeriodUtility.wrapFraction(turns), 0f);
            return;
        }

        double spin = PeriodUtility.wrapFraction(turns) * EngineSetting.FULL_TURN_RADIANS_DOUBLE;

        out.set((float) Math.cos(spin), (float) Math.sin(spin));
    }
}
