package application.bootstrap.mappipeline.mapmanager;

import java.nio.ByteBuffer;

import application.bootstrap.calendarpipeline.clockmanager.ClockManager;
import application.bootstrap.calendarpipeline.util.CelestialUtility;
import application.bootstrap.mappipeline.MapSetting;
import application.bootstrap.mappipeline.util.MapShadeUtility;
import application.bootstrap.shaderpipeline.texturemanager.TextureManager;
import application.bootstrap.worldpipeline.world.WorldHandle;
import engine.graphics.color.PackedColorUtility;
import engine.root.BranchPackage;
import engine.root.EngineSetting;
import engine.util.mathematics.curves.CurveUtility;
import engine.util.mathematics.extras.Coordinate2Long;
import engine.util.memory.BufferUtility;

class MapDaylightBranch extends BranchPackage {

    /*
     * Main thread — keeps the day and night a map view can show over a flat
     * world: a grid of texels over the world, each the darkness of the visual
     * time of day ClockManager gives that spot, so the night side follows
     * longitude and bends with the season by latitude. It is rebuilt every
     * frame while some view shows it. A globe needs no grid, as its shader
     * darkens each pixel by the sun's own direction.
     */

    // Internal
    private TextureManager textureManager;
    private ClockManager clockManager;

    // Daylight
    private WorldHandle worldHandle;
    private int daylightTexture;
    private byte[] daylightPixels;
    private ByteBuffer daylightBuffer;
    private long requestFrame;

    // Internal \\

    @Override
    protected void create() {

        // Daylight
        this.requestFrame = EngineSetting.INDEX_NOT_FOUND;
    }

    @Override
    protected void get() {

        this.textureManager = get(TextureManager.class);
        this.clockManager = get(ClockManager.class);
    }

    @Override
    protected void dispose() {
        if (daylightTexture != 0)
            textureManager.deleteTexture2D(daylightTexture);
    }

    // Request \\

    void request(long frame) {
        this.requestFrame = frame;
    }

    // Update \\

    void update(WorldHandle shownWorldHandle, long frame) {

        if (requestFrame < frame - 1 || shownWorldHandle.isGlobe())
            return;

        if (daylightTexture == 0)
            createGrid();

        refreshDaylight(shownWorldHandle);

        this.worldHandle = shownWorldHandle;
    }

    // Daylight \\

    private void createGrid() {

        this.daylightPixels = new byte[MapSetting.MAP_OVERLAY_DAYLIGHT_COLUMNS * MapSetting.MAP_OVERLAY_DAYLIGHT_ROWS
                * EngineSetting.COLOR_CHANNEL_COUNT];
        this.daylightBuffer = BufferUtility.newByteBuffer(daylightPixels.length);
        this.daylightTexture = textureManager.createTexture2D(
                MapSetting.MAP_OVERLAY_DAYLIGHT_COLUMNS, MapSetting.MAP_OVERLAY_DAYLIGHT_ROWS, EngineSetting.GL_REPEAT,
                EngineSetting.GL_LINEAR);
    }

    private void refreshDaylight(WorldHandle shownWorldHandle) {

        int columns = MapSetting.MAP_OVERLAY_DAYLIGHT_COLUMNS;
        int rows = MapSetting.MAP_OVERLAY_DAYLIGHT_ROWS;

        for (int row = 0; row < rows; row++) {

            int chunkZ = resolveChunk(row, rows, shownWorldHandle.getWorldScale().y);

            for (int column = 0; column < columns; column++) {

                double visualTimeOfDay = clockManager.computeVisualTimeOfDay(
                        shownWorldHandle,
                        Coordinate2Long.pack(
                                resolveChunk(column, columns, shownWorldHandle.getWorldScale().x), chunkZ));
                float night = 1f - CurveUtility.smoothstep(
                        MapSetting.MAP_NIGHT_ELEVATION_DARK,
                        MapSetting.MAP_NIGHT_ELEVATION_LIGHT,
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
    }

    private int resolveChunk(int texel, int texels, int worldBlocks) {
        return (int) ((texel + EngineSetting.CELL_CENTER_OFFSET_DOUBLE) / texels
                * (worldBlocks / EngineSetting.CHUNK_SIZE));
    }

    // Accessible \\

    boolean isReady(WorldHandle shownWorldHandle) {
        return shownWorldHandle == worldHandle;
    }

    int getDaylightTexture() {
        return daylightTexture;
    }
}
