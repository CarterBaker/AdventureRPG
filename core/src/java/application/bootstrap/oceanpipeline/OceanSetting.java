package application.bootstrap.oceanpipeline;

import application.bootstrap.worldpipeline.WorldSetting;
import engine.root.EngineSetting;

public class OceanSetting {

    /*
     * Every constant the ocean pipeline owns: the ocean UBO, tides, turbulence and waves.
     */

    // Tide
    public static final float OCEAN_TIDE_LUNAR_SHARE = 0.7f;
    public static final float OCEAN_TIDE_SOLAR_SHARE = 0.3f;
    public static final float OCEAN_TIDE_AMPLITUDE_BLOCKS = 5.0f;
    public static final double OCEAN_TIDE_DOUBLE_ANGLE_FACTOR = 2.0;
    public static final float OCEAN_TIDE_VOXEL_LEAD_BLOCKS = 0.5f;

    // Turbulence
    public static final float OCEAN_TURBULENCE_WEATHER_RANGE_CELLS = 2.0f;
    public static final float OCEAN_TURBULENCE_STRENGTH_EPSILON = 0.01f;
    public static final float OCEAN_TURBULENCE_WEATHER_CELL_RADIUS_RATIO = 1.0f;
    public static final float OCEAN_TURBULENCE_CELL_WEIGHT = 4.0f;
    public static final float OCEAN_TURBULENCE_WEATHER_FADE_START_RATIO = 0.5f;
    public static final long OCEAN_TURBULENCE_SEED = 0x3C6EF372FE94F82BL;
    public static final float OCEAN_TURBULENCE_GUST_FREQUENCY = 0.05f;
    public static final float OCEAN_TURBULENCE_GUST_VARIANCE = 0.35f;
    public static final float OCEAN_TURBULENCE_MAX_STRENGTH = 4.0f;
    public static final float OCEAN_TURBULENCE_WIND_WEIGHT = 1.0f;
    public static final float OCEAN_TURBULENCE_PRECIPITATION_WEIGHT = 0.8f;

    // Exposure
    public static final byte OCEAN_EXPOSURE_UNKNOWN = -1;
    public static final int OCEAN_EXPOSURE_GRID_SIZE = 32;
    public static final int OCEAN_EXPOSURE_BLUR_RADIUS_CELLS = 2;
    public static final int OCEAN_EXPOSURE_BLUR_DIAMETER_CELLS = OCEAN_EXPOSURE_BLUR_RADIUS_CELLS
            * EngineSetting.RADIUS_SIDES;
    public static final int OCEAN_EXPOSURE_WINDOW_SPAN = OCEAN_EXPOSURE_GRID_SIZE + OCEAN_EXPOSURE_BLUR_DIAMETER_CELLS;
    public static final int OCEAN_EXPOSURE_PROBE_CELLS_PER_FRAME = 24;
    public static final float OCEAN_EXPOSURE_RESPONSE_PER_SECOND = 0.5f;
    public static final int OCEAN_EXPOSURE_CACHE_MAX_CELLS = 16384;
    public static final int OCEAN_EXPOSURE_CELL_BLOCKS = 64;
    public static final int OCEAN_EXPOSURE_HALF_GRID_SIZE = OCEAN_EXPOSURE_GRID_SIZE / 2;
    public static final int OCEAN_EXPOSURE_PROBES_PER_AXIS = 2;
    public static final int OCEAN_EXPOSURE_HALF_CELL_BLOCKS = OCEAN_EXPOSURE_CELL_BLOCKS / 2;
    public static final float OCEAN_EXPOSURE_GRID_CENTER = (OCEAN_EXPOSURE_GRID_SIZE - 1) * EngineSetting.HALF;
    public static final long OCEAN_NOISE_UINT_MASK = 0xFFFFFFFFL;

    // Wave
    public static final int OCEAN_WAVE_COUNT = 6;
    public static final float OCEAN_WAVE_SHARPNESS = 1.5f;
    public static final float OCEAN_WAVE_AMPLITUDE_EPSILON = 0.001f;
    public static final double OCEAN_SWELL_DIRECTION_DEGREES = 45.0;
    public static final float[] OCEAN_WAVE_ANGLES_DEGREES = { 0.0f, 18.0f, -30.0f, 25.0f, 55.0f, -65.0f };
    public static final float[] OCEAN_WAVE_WAVELENGTHS_BLOCKS = { 150.0f, 110.0f, 34.0f, 22.0f, 14.0f, 9.0f };
    public static final float OCEAN_WAVE_SPEED_SCALE = 0.8f;
    public static final float[] OCEAN_WAVE_AMPLITUDE_RATIOS = { 1.0f, 0.6f, 1.0f, 0.65f, 0.4f, 0.25f };
    public static final float OCEAN_SEA_NOISE_CELL_BLOCKS = 192.0f;
    public static final float OCEAN_SEA_NOISE_DRIFT_BLOCKS_PER_SECOND = 1.5f;
    public static final int OCEAN_SEA_NOISE_TILE_CELLS = 64;
    public static final int OCEAN_SEA_NOISE_TEXELS_PER_CELL = 8;
    public static final int OCEAN_SEA_NOISE_MAP_SIZE = OCEAN_SEA_NOISE_TILE_CELLS * OCEAN_SEA_NOISE_TEXELS_PER_CELL;
    public static final int OCEAN_SEA_NOISE_CHANNELS = 1;
    public static final int OCEAN_DETAIL_NOISE_TILE_CELLS = 64;
    public static final int OCEAN_DETAIL_NOISE_TEXELS_PER_CELL = 8;
    public static final int OCEAN_DETAIL_NOISE_MAP_SIZE = OCEAN_DETAIL_NOISE_TILE_CELLS
            * OCEAN_DETAIL_NOISE_TEXELS_PER_CELL;
    public static final int OCEAN_DETAIL_NOISE_CHANNELS = 3;
    public static final int OCEAN_CAUSTIC_TILE_CELLS = 64;
    public static final int OCEAN_CAUSTIC_PHASE_CHANNELS = 4;
    public static final int OCEAN_WAVE_SWELL_COUNT = 2;

    // Wave Buffer
    public static final int OCEAN_TURBULENCE_UBO_MAX_ENTRIES = 16;
    public static final int OCEAN_TURBULENCE_STRENGTHS_PER_VECTOR = 4;
    public static final int OCEAN_TURBULENCE_STRENGTH_VECTORS = OCEAN_TURBULENCE_UBO_MAX_ENTRIES
            / OCEAN_TURBULENCE_STRENGTHS_PER_VECTOR;
    public static final int OCEAN_EXPOSURE_VALUES_PER_VECTOR = 4;
    public static final int OCEAN_EXPOSURE_VECTOR_COUNT = OCEAN_EXPOSURE_GRID_SIZE * OCEAN_EXPOSURE_GRID_SIZE
            / OCEAN_EXPOSURE_VALUES_PER_VECTOR;
    public static final float OCEAN_WAVE_CHOP_AMPLITUDE_PER_SEA_STATE = 0.35f;
    public static final float OCEAN_WAVE_CHOP_MAX_AMPLITUDE_BLOCKS = 1.8f;
    public static final float OCEAN_WAVE_SWELL_AMPLITUDE_PER_SEA_STATE = 2.6f;
    public static final float OCEAN_WAVE_SWELL_MAX_AMPLITUDE_BLOCKS = 9.0f;
    public static final float OCEAN_WHITECAP_SEA_STATE_START = 1.8f;
    public static final float OCEAN_WHITECAP_SEA_STATE_FULL = 3.6f;
    public static final float OCEAN_WHITECAP_CREST_START = 0.55f;
    public static final float OCEAN_SEA_NOISE_MIN = 0.4f;
    public static final float OCEAN_SEA_NOISE_MAX = 1.45f;
    public static final int OCEAN_TESSELLATION_NEAR_RADIUS_CHUNKS = 4;
    public static final int OCEAN_TESSELLATION_MID_RADIUS_CHUNKS = 10;
    public static final int OCEAN_TESSELLATION_FAR_RADIUS_CHUNKS = 20;
    public static final int OCEAN_TESSELLATION_FADE_CHUNKS = 2;
    public static final int OCEAN_HULL_MAX_ENTRIES = 4;
    public static final int OCEAN_HULL_HEADER_VECTORS = 4;
    public static final int OCEAN_HULL_STATIONS = 16;
    public static final int OCEAN_HULL_VECTORS_PER_ENTRY = OCEAN_HULL_HEADER_VECTORS
            + OCEAN_HULL_STATIONS / EngineSetting.VECTOR4_COMPONENT_COUNT;
    public static final int OCEAN_HULL_VECTOR_COUNT = OCEAN_HULL_MAX_ENTRIES * OCEAN_HULL_VECTORS_PER_ENTRY;
    public static final double OCEAN_WAVE_TIME_WRAP_SECONDS = 3600.0;
    public static final float OCEAN_SEA_STATE_CALM = 0.35f;
    public static final float OCEAN_WAVE_SWELL_SEA_STATE_START = 1.2f;
    public static final String UNIFORM_OCEAN_WAVES = "u_oceanWaves";
    public static final String UNIFORM_OCEAN_TURBULENCE_CELLS = "u_oceanTurbulenceCells";
    public static final String UNIFORM_OCEAN_TURBULENCE_STRENGTHS = "u_oceanTurbulenceStrengths";
    public static final String UNIFORM_OCEAN_EXPOSURE = "u_oceanExposure";
    public static final String UNIFORM_OCEAN_SURFACE = "u_oceanSurface";
    public static final String UNIFORM_OCEAN_WAVE_SCALE = "u_oceanWaveScale";
    public static final String UNIFORM_OCEAN_SEA_STATE = "u_oceanSeaState";
    public static final String UNIFORM_OCEAN_WHITECAP = "u_oceanWhitecap";
    public static final String UNIFORM_OCEAN_NOISE = "u_oceanNoise";
    public static final String UNIFORM_OCEAN_NOISE_RANGE = "u_oceanNoiseRange";
    public static final String UNIFORM_OCEAN_EXPOSURE_GRID = "u_oceanExposureGrid";
    public static final String UNIFORM_OCEAN_CAMERA = "u_oceanCamera";
    public static final String UNIFORM_OCEAN_TESSELLATION = "u_oceanTessellation";
    public static final String UNIFORM_OCEAN_TURBULENCE_COUNT = "u_oceanTurbulenceCount";
    public static final String UNIFORM_OCEAN_HULLS = "u_oceanHulls";
    public static final String UNIFORM_OCEAN_HULL_COUNT = "u_oceanHullCount";

    // Ocean Wave
    public static final float OCEAN_EXPOSURE_START_FRACTION = 0.15f;
    public static final float OCEAN_EXPOSURE_FULL_FRACTION = 0.8f;
    public static final int OCEAN_WAVE_SHAPE_MEAN_TERMS = 12;
    public static final int OCEAN_SEA_NOISE_SEED = 7919;
    public static final int OCEAN_SEA_NOISE_DETAIL_SCALE = 2;
    public static final float OCEAN_SEA_NOISE_DETAIL_WEIGHT = 0.35f;
    public static final float OCEAN_SEA_NOISE_CONTRAST = 1.6f;
    public static final int OCEAN_DETAIL_NOISE_SEED = 3571;
    public static final int OCEAN_DETAIL_NOISE_SLOPE_CHANNEL_X = 1;
    public static final int OCEAN_DETAIL_NOISE_SLOPE_CHANNEL_Z = 2;
    public static final int OCEAN_CAUSTIC_SEED = 4093;
    public static final int OCEAN_CAUSTIC_COSINE_X_CHANNEL = 1;
    public static final int OCEAN_CAUSTIC_SINE_Z_CHANNEL = 2;
    public static final int OCEAN_CAUSTIC_COSINE_Z_CHANNEL = 3;
    public static final int OCEAN_NOISE_OCTAVE_SEED_STEP = 1013;
    public static final int OCEAN_NOISE_PCG_MULTIPLIER = 1664525;
    public static final int OCEAN_NOISE_PCG_SHIFT = 16;
    public static final int OCEAN_NOISE_PCG_SEED_MULTIPLIER = 747796405;
    public static final int OCEAN_NOISE_PCG_INCREMENT = 1013904223;
    public static final double OCEAN_NOISE_GRADIENT_SCALE = 2.0 / 4294967295.0;

    // Cave Carve
    public static final double OCEAN_TIDE_MEAN_SURFACE_BLOCKS = WorldSetting.TERRAIN_SEA_LEVEL_BLOCKS + 1.0;
    public static final int OCEAN_TIDE_LEVEL_STEP = 4;
    public static final int OCEAN_TIDE_MAX_SURFACE_LEVELS =
            (int) Math.round((OCEAN_TIDE_MEAN_SURFACE_BLOCKS + OCEAN_TIDE_AMPLITUDE_BLOCKS)
            * WorldSetting.LIQUID_LEVEL_MAX / OCEAN_TIDE_LEVEL_STEP) * OCEAN_TIDE_LEVEL_STEP;
    public static final int OCEAN_TIDE_BAND_MAX_Y = (OCEAN_TIDE_MAX_SURFACE_LEVELS - 1) / WorldSetting.LIQUID_LEVEL_MAX;

    // Chunk
    public static final int OCEAN_TIDE_UNAPPLIED = Integer.MIN_VALUE;

    // Grid Build
    public static final String OCEAN_DATA_UBO = "OceanData";

    // Liquid Tick
    public static final int OCEAN_TIDE_RANGE_CHUNKS = 16;
    public static final int OCEAN_TIDE_CHUNKS_PER_TICK = 24;

    // River Column
    public static final int OCEAN_TIDE_MIN_SURFACE_LEVELS =
            (int) Math.round((OCEAN_TIDE_MEAN_SURFACE_BLOCKS - OCEAN_TIDE_AMPLITUDE_BLOCKS)
            * WorldSetting.LIQUID_LEVEL_MAX / OCEAN_TIDE_LEVEL_STEP) * OCEAN_TIDE_LEVEL_STEP;
    public static final int OCEAN_TIDE_BAND_MIN_Y = OCEAN_TIDE_MIN_SURFACE_LEVELS / WorldSetting.LIQUID_LEVEL_MAX;

    // Terrain Shape
    public static final float OCEAN_SPILL_PIXELS = 0.0625f;
    public static final float OCEAN_REACH_THRESHOLD = WorldSetting.BIOME_OCEAN_FLOOD_THRESHOLD
            - OCEAN_SPILL_PIXELS / WorldSetting.BIOME_BLEND_BAND_PIXELS;

    // Water
    public static final String UNIFORM_WATER_SCENE_COLOR = "u_waterSceneColor";
    public static final String UNIFORM_WATER_SCENE_DEPTH = "u_waterSceneDepth";

    // World Render
    public static final String UNIFORM_OCEAN_SEA_NOISE = "u_oceanSeaNoise";
    public static final String UNIFORM_OCEAN_DETAIL_NOISE = "u_oceanDetailNoise";
    public static final String UNIFORM_OCEAN_CAUSTIC_PHASES = "u_oceanCausticPhases";
    public static final String UNIFORM_WATER_SKY_COLOR = "u_waterSkyColor";
    public static final String UNIFORM_WATER_CLOUD_COLOR = "u_waterCloudColor";
    public static final String UNIFORM_WATER_CLOUD_DISTANCE = "u_waterCloudDistance";
}
