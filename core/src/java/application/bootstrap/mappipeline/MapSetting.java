package application.bootstrap.mappipeline;

import application.bootstrap.worldpipeline.WorldSetting;

public class MapSetting {

    /*
     * Every constant the map pipeline owns: map tiles, their streaming and shading, the globe view and the day and
     * weather overlays.
     */

    // Construct Site
    public static final String MAP_THREAD_NAME = "WorldMap";
    public static final float MAP_LIGHT_X = -0.70710677f;
    public static final float MAP_LIGHT_Z = -0.70710677f;

    // Map Chunk
    public static final int MAP_COLOR_UNKNOWN = 0x202020;

    // Map Generation
    public static final int MAP_TILE_EXTRA_SAMPLES = 3;
    public static final int MAP_TILE_SAMPLES_PER_SIDE = 128;
    public static final int MAP_TILE_SAMPLE_SPACING_MIN_BLOCKS = 2;
    public static final int MAP_TILE_TEXELS = WorldSetting.MACRO_TILE_SIZE_BLOCKS;
    public static final int MAP_TILE_TEXELS_PER_SIDE = MAP_TILE_TEXELS + 2;

    // Map
    public static final int MAP_MAX_LEVELS = 24;
    public static final int MAP_TILE_KEY_LEVEL_SHIFT = 51;
    public static final int MAP_TILE_KEY_SPAN_SHIFT = 48;
    public static final long MAP_TILE_KEY_AXIS_MASK = 0xFFFFFFL;
    public static final int MAP_TILE_KEY_X_SHIFT = 24;
    public static final double MAP_GLOBE_TILE_REACH = 0.8;
    public static final int MAP_TILE_CHILDREN_PER_AXIS = 2;
    public static final int MAP_GLOBE_TILE_BOUND_STEPS = 2;
    public static final float MAP_GLOBE_TILE_BOW_SHARE = 0.1f;
    public static final float MAP_GLOBE_TILE_BOW_PIXELS = 2f;
    public static final int MAP_TILE_UPLOADS_PER_FRAME = 4;
    public static final int MAP_CHUNKS_PER_FRAME = 24;
    public static final int MAP_TILE_CACHE_MAX = 192;

    // Map Overlay
    public static final int MAP_OVERLAY_DAYLIGHT_ROWS = 64;
    public static final int MAP_OVERLAY_DAYLIGHT_COLUMNS = 256;
    public static final float MAP_NIGHT_ELEVATION_DARK = -0.2f;
    public static final float MAP_NIGHT_ELEVATION_LIGHT = 0.1f;

    // Map Weather
    public static final int MAP_WEATHER_TEXELS = 512;
    public static final int MAP_WEATHER_TEXELS_PER_PIXEL = 2;
    public static final int MAP_WEATHER_IMAGE_TEXELS = MAP_WEATHER_TEXELS / MAP_WEATHER_TEXELS_PER_PIXEL;
    public static final double MAP_WEATHER_PASS_DAYS = 0.01;
    public static final double MAP_WEATHER_TURNS_PER_DAY = 9.0 / 360.0;
    public static final int MAP_WEATHER_SEVERITIES = 256;
    public static final int MAP_WEATHER_BREEZES = 16;
    public static final int MAP_WEATHER_PASSES_AT_ONCE = 1;
    public static final int MAP_WEATHER_KINDS = 256;
    public static final int MAP_WEATHER_ROWS = 3;
    public static final int MAP_WEATHER_ROW_CLOUD = 0;
    public static final int MAP_WEATHER_ROW_GAS = 1;
    public static final int MAP_WEATHER_ROW_FALL = 2;
    public static final int MAP_WEATHER_SNOW_SHIFT = 8;
    public static final int MAP_WEATHER_CHANNEL_MAX = 255;
    public static final float MAP_WEATHER_WIND_MAX = 4f;
    public static final float MAP_WEATHER_GAS_DEPTH = 0.35f;

    // Map Kingdom
    public static final int MAP_KINGDOM_TEXELS = 512;
    public static final int MAP_KINGDOM_HOLDER_ROWS = 2;
    public static final int MAP_KINGDOM_CHANNEL_MAX = 255;

    // Map Shade
    public static final float MAP_SLOPE_END = 0.75f;
    public static final float MAP_SLOPE_START = 0.35f;
    public static final float MAP_RELIEF_PER_BLOCK = 0.6f;
    public static final float MAP_HILLSHADE_STRENGTH = 0.35f;
    public static final float MAP_WATER_DEEP_BLOCKS = 24f;
    public static final float MAP_WATER_CLEAR_BLOCKS = 4f;
    public static final int MAP_COLOR_WATER_DEEP = 0x05295C;
    public static final int MAP_COLOR_WATER_SHALLOW = 0x38CCC2;
    public static final float MAP_WATER_FLOOR_SHARE = 0.45f;

    // Map Tile
    public static final int MAP_TILE_MAX_SAMPLES_PER_SIDE = MAP_TILE_SAMPLES_PER_SIDE + 3;
    public static final long MAP_CHUNK_VERSION_NONE = -1L;
}
