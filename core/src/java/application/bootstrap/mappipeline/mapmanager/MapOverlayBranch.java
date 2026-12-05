package application.bootstrap.mappipeline.mapmanager;

import java.nio.ByteBuffer;

import application.bootstrap.calendarpipeline.clockmanager.ClockManager;
import application.bootstrap.calendarpipeline.util.CelestialUtility;
import application.bootstrap.mappipeline.util.MapShadeUtility;
import application.bootstrap.shaderpipeline.texturemanager.TextureManager;
import application.bootstrap.weatherpipeline.util.SkyColorUtility;
import application.bootstrap.weatherpipeline.weather.WeatherHandle;
import application.bootstrap.weatherpipeline.weathermanager.WeatherManager;
import application.bootstrap.weatherpipeline.weatherpatternmanager.WeatherPatternManager;
import application.bootstrap.worldpipeline.util.GlobeUtility;
import application.bootstrap.worldpipeline.world.WorldHandle;
import engine.graphics.color.PackedColorUtility;
import engine.root.BranchPackage;
import engine.root.EngineSetting;
import engine.util.mathematics.extras.Coordinate2Long;
import engine.util.memory.BufferUtility;

class MapOverlayBranch extends BranchPackage {

    /*
     * Main thread — keeps the two overlays a map view can show over its tiles,
     * both read from the shared world state every grid follows, so every view,
     * Dev window and preview agrees. Day and night is a grid of texels over
     * the world, each the darkness of the visual time of day ClockManager
     * gives that spot, so the night side follows longitude and bends with the
     * season by latitude, rebuilt every frame it is shown. On a globe both
     * grids lie over the image's faces side by side, a whole number of texels
     * to each face, so a view reads each face without the next bleeding in,
     * and every day and night texel takes the time of its place on its face,
     * each face's outer texels standing on its edges, so the faces either
     * side of an edge read the same darkness along it and the night side
     * runs across every seam unbroken.
     * The weather covers the whole world in noise space, each texel the cloud
     * cover and precipitation of the weather cell beneath it, resampled a
     * budget of texels per frame and uploaded once a pass completes; views
     * slide it by the weather flow, so clouds drift smoothly between passes.
     * Each overlay only does work while some view showed it this frame or
     * the last.
     */

    // Internal
    private TextureManager textureManager;
    private ClockManager clockManager;
    private WeatherManager weatherManager;
    private WeatherPatternManager weatherPatternManager;

    // World
    private WorldHandle worldHandle;

    // Day and Night
    private int daylightTexture;
    private int daylightColumns;
    private byte[] daylightPixels;
    private ByteBuffer daylightBuffer;
    private long dayNightRequestFrame;
    private boolean daylightReady;

    // Weather
    private int weatherTexture;
    private int weatherTexelsX;
    private int weatherTexelsZ;
    private byte[] weatherPixels;
    private ByteBuffer weatherBuffer;
    private int weatherCursor;
    private long weatherRequestFrame;
    private boolean weatherReady;

    // Base \\

    @Override
    protected void create() {

        // Day and Night
        this.dayNightRequestFrame = EngineSetting.INDEX_NOT_FOUND;

        // Weather
        this.weatherRequestFrame = EngineSetting.INDEX_NOT_FOUND;
    }

    @Override
    protected void get() {
        this.textureManager = get(TextureManager.class);
        this.clockManager = get(ClockManager.class);
        this.weatherManager = get(WeatherManager.class);
        this.weatherPatternManager = get(WeatherPatternManager.class);
    }

    @Override
    protected void dispose() {

        if (daylightTexture != 0)
            textureManager.deleteTexture2D(daylightTexture);

        if (weatherTexture != 0)
            textureManager.deleteTexture2D(weatherTexture);
    }

    // Request \\

    void requestDayNight(long frame) {
        this.dayNightRequestFrame = frame;
    }

    void requestWeather(long frame) {
        this.weatherRequestFrame = frame;
    }

    // Update \\

    void update(WorldHandle nextWorldHandle, long frame) {

        resolveWorld(nextWorldHandle);

        if (dayNightRequestFrame >= frame - 1)
            refreshDaylight();

        if (weatherRequestFrame >= frame - 1)
            refreshWeather();
    }

    // World \\

    // The weather texture keeps the world's aspect, so its texels stay square on the map
    private void resolveWorld(WorldHandle nextWorldHandle) {

        if (nextWorldHandle == worldHandle)
            return;

        this.worldHandle = nextWorldHandle;
        this.daylightReady = false;
        this.weatherReady = false;
        this.weatherCursor = 0;

        resolveDaylightGrid();

        int texelsX = alignToFaces(EngineSetting.MAP_OVERLAY_WEATHER_TEXELS);
        int texelsZ = Math.max(1, (int) Math.round(
                texelsX * (double) nextWorldHandle.getWorldScale().y / nextWorldHandle.getWorldScale().x));

        if (texelsX == weatherTexelsX && texelsZ == weatherTexelsZ)
            return;

        if (weatherTexture != 0)
            textureManager.deleteTexture2D(weatherTexture);

        this.weatherTexelsX = texelsX;
        this.weatherTexelsZ = texelsZ;
        this.weatherPixels = new byte[texelsX * texelsZ * EngineSetting.COLOR_CHANNEL_COUNT];
        this.weatherBuffer = BufferUtility.newByteBuffer(weatherPixels.length);
        this.weatherTexture = textureManager.createTexture2D(
                texelsX, texelsZ, EngineSetting.GL_REPEAT, EngineSetting.GL_LINEAR);
    }

    // A texel count across the world, on a globe the nearest below it that gives every face the same whole number
    private int alignToFaces(int texels) {

        if (!worldHandle.isGlobe())
            return texels;

        return Math.max(1, texels / EngineSetting.GLOBE_FACE_COUNT) * EngineSetting.GLOBE_FACE_COUNT;
    }

    // Day and Night \\

    // On a globe every face holds a square of the rows, so the grid is as many faces of them wide
    private void resolveDaylightGrid() {

        int columns = worldHandle.isGlobe()
                ? EngineSetting.MAP_OVERLAY_DAYLIGHT_ROWS * EngineSetting.GLOBE_FACE_COUNT
                : EngineSetting.MAP_OVERLAY_DAYLIGHT_COLUMNS;

        if (columns == daylightColumns)
            return;

        if (daylightTexture != 0)
            textureManager.deleteTexture2D(daylightTexture);

        this.daylightColumns = columns;
        this.daylightPixels = new byte[columns * EngineSetting.MAP_OVERLAY_DAYLIGHT_ROWS
                * EngineSetting.COLOR_CHANNEL_COUNT];
        this.daylightBuffer = BufferUtility.newByteBuffer(daylightPixels.length);
        this.daylightTexture = textureManager.createTexture2D(
                columns, EngineSetting.MAP_OVERLAY_DAYLIGHT_ROWS, EngineSetting.GL_REPEAT, EngineSetting.GL_LINEAR);
    }

    private void refreshDaylight() {

        int columns = daylightColumns;
        int rows = EngineSetting.MAP_OVERLAY_DAYLIGHT_ROWS;

        for (int row = 0; row < rows; row++) {

            int chunkZ = resolveDaylightChunkZ(row);

            for (int column = 0; column < columns; column++) {

                double visualTimeOfDay = clockManager.computeVisualTimeOfDay(
                        worldHandle,
                        Coordinate2Long.pack(resolveDaylightChunkX(column), chunkZ));
                float night = 1f - SkyColorUtility.smoothstep(
                        EngineSetting.MAP_NIGHT_ELEVATION_DARK,
                        EngineSetting.MAP_NIGHT_ELEVATION_LIGHT,
                        (float) CelestialUtility.resolveSolarElevation(visualTimeOfDay));

                MapShadeUtility.writeTexel(
                        daylightPixels,
                        row * columns + column,
                        PackedColorUtility.packUnit(night, 0f, 0f));
            }
        }

        daylightBuffer.clear();
        daylightBuffer.put(daylightPixels);
        textureManager.updateTexture2D(daylightTexture, 0, 0, columns, rows, daylightBuffer);

        this.daylightReady = true;
    }

    // The chunk column a texel column stands over: across the world's width, or on a globe at its share of its face,
    // in the canonical layout that spaces the faces apart
    private int resolveDaylightChunkX(int column) {

        if (!worldHandle.isGlobe())
            return (int) ((column + 0.5) / daylightColumns * (worldHandle.getWorldScale().x / EngineSetting.CHUNK_SIZE));

        int faceBlocks = GlobeUtility.getFaceBlocks(worldHandle);
        int faceColumns = daylightColumns / EngineSetting.GLOBE_FACE_COUNT;
        int face = column / faceColumns;
        long blockX = GlobeUtility.faceOriginX(face, faceBlocks)
                + resolveFaceBlock(column - face * faceColumns, faceColumns, faceBlocks);

        return (int) Math.floorDiv(blockX, EngineSetting.CHUNK_SIZE);
    }

    // The chunk row a texel row stands over: across the world's height, or on a globe at its share of every face
    private int resolveDaylightChunkZ(int row) {

        int rows = EngineSetting.MAP_OVERLAY_DAYLIGHT_ROWS;

        if (!worldHandle.isGlobe())
            return (int) ((row + 0.5) / rows * (worldHandle.getWorldScale().y / EngineSetting.CHUNK_SIZE));

        return (int) (resolveFaceBlock(row, rows, GlobeUtility.getFaceBlocks(worldHandle)) / EngineSetting.CHUNK_SIZE);
    }

    // The block across a face a texel stands on, the face's first and last texels on its two edges, held on the face
    private long resolveFaceBlock(int texel, int texels, int faceBlocks) {
        return Math.min(faceBlocks - 1, (long) Math.floor(texel / (double) (texels - 1) * faceBlocks));
    }

    // Weather \\

    private void refreshWeather() {

        if (!weatherManager.hasActiveWeatherPool() || weatherPatternManager.getMapWorld() != worldHandle)
            return;

        int texelCount = weatherTexelsX * weatherTexelsZ;
        double texelBlocksX = worldHandle.getWorldScale().x / (double) weatherTexelsX;
        double texelBlocksZ = worldHandle.getWorldScale().y / (double) weatherTexelsZ;

        for (int i = 0; i < EngineSetting.MAP_OVERLAY_WEATHER_SAMPLES_PER_FRAME; i++) {

            int x = weatherCursor % weatherTexelsX;
            int z = weatherCursor / weatherTexelsX;
            WeatherHandle weather = weatherPatternManager.sampleNoiseWeather(
                    (x + 0.5) * texelBlocksX,
                    (z + 0.5) * texelBlocksZ);

            MapShadeUtility.writeTexel(weatherPixels, weatherCursor, PackedColorUtility.packUnit(
                    weather.getCloudCoverage(),
                    weather.getPrecipitationIntensity(),
                    0f));

            weatherCursor++;

            if (weatherCursor == texelCount) {
                uploadWeather();
                weatherCursor = 0;
                return;
            }
        }
    }

    private void uploadWeather() {

        weatherBuffer.clear();
        weatherBuffer.put(weatherPixels);
        textureManager.updateTexture2D(weatherTexture, 0, 0, weatherTexelsX, weatherTexelsZ, weatherBuffer);

        this.weatherReady = true;
    }

    // Accessible \\

    boolean isDaylightReady() {
        return daylightReady;
    }

    boolean isWeatherReady() {
        return weatherReady;
    }

    int getDaylightTexture() {
        return daylightTexture;
    }

    int getWeatherTexture() {
        return weatherTexture;
    }

    // Noise space lags the world by the flow, so a view reads the weather this far behind its own world position
    float getWeatherOffsetU() {
        return (float) CelestialUtility.wrapFraction(
                weatherManager.getFlowOffsetXBlocks() / worldHandle.getWorldScale().x);
    }

    float getWeatherOffsetV() {
        return (float) CelestialUtility.wrapFraction(
                weatherManager.getFlowOffsetZBlocks() / worldHandle.getWorldScale().y);
    }
}
