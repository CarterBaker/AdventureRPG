package application.bootstrap.weatherpipeline;

import engine.root.EngineSetting;

public class WeatherSetting {

    /*
     * Every constant the weather pipeline owns: season, cloud and weather keys, weather patterns, clouds, wind,
     * precipitation, temperature, seasons, the sky and atmosphere, the weather map buffer, the sky bodies,
     * precipitation pictures, wind lines, falling leaves and the squint.
     */

    // Cloud Builder
    public static final String CLOUD_KEY_COLOR = "color";
    public static final String CLOUD_KEY_SATURATION = "saturation";
    public static final String CLOUD_KEY_SCALE_KM = "scaleKm";
    public static final String CLOUD_KEY_DENSITY = "density";
    public static final String CLOUD_KEY_VERTICAL_THICKNESS_KM = "verticalThicknessKm";
    public static final String CLOUD_KEY_FULLNESS = "fullness";
    public static final String CLOUD_KEY_ELONGATION = "elongation";
    public static final String CLOUD_KEY_DENSITY_NOISE_SCALE = "densityNoiseScale";
    public static final String CLOUD_KEY_NOISE_WARP_STRENGTH = "noiseWarpStrength";
    public static final String CLOUD_KEY_COVERAGE_BIAS = "coverageBias";
    public static final String CLOUD_KEY_SILHOUETTE_SOFTNESS = "silhouetteSoftness";
    public static final String CLOUD_KEY_BASE_ALTITUDE_KM = "baseAltitudeKm";
    public static final String CLOUD_KEY_DRIFT_SPEED_SCALE = "driftSpeedScale";
    public static final String CLOUD_KEY_PRECIPITATION = "precipitation";
    public static final String CLOUD_KEY_R = "r";
    public static final String CLOUD_KEY_G = "g";
    public static final String CLOUD_KEY_B = "b";

    // Season Builder
    public static final String SEASON_KEY_BASE_WIND_SPEED = "baseWindSpeed";
    public static final String SEASON_KEY_WIND_VARIANCE = "windVariance";
    public static final String SEASON_KEY_PREVAILING_WIND_DIRECTION_DEGREES = "prevailingWindDirectionDegrees";
    public static final String SEASON_KEY_BASE_TEMPERATURE = "baseTemperature";
    public static final String SEASON_KEY_TEMPERATURE_VARIANCE = "temperatureVariance";
    public static final String SEASON_KEY_PRECIPITATION_CHANCE_SCALE = "precipitationChanceScale";
    public static final String SEASON_KEY_SKY = "sky";
    public static final String SEASON_KEY_PHASES = "phases";
    public static final String SEASON_KEY_GLOW_STRENGTH = "glowStrength";
    public static final String SEASON_KEY_BELT_STRENGTH = "beltStrength";
    public static final String SEASON_KEY_VARIETY = "variety";
    public static final String SEASON_KEY_ZENITH = "zenith";
    public static final String SEASON_KEY_HORIZON = "horizon";
    public static final String SEASON_KEY_GLOW = "glow";
    public static final String SEASON_KEY_BELT = "belt";
    public static final String SEASON_KEY_CLOUD = "cloud";
    public static final String SEASON_KEY_CLOUD_LIGHT = "cloudLight";
    public static final String SEASON_KEY_CLOUD_SHADOW = "cloudShadow";

    // Weather Builder
    public static final String WEATHER_KEY_CLOUD_COVERAGE = "cloudCoverage";
    public static final String WEATHER_KEY_CLOUD_DENSITY_MULTIPLIER = "cloudDensityMultiplier";
    public static final String WEATHER_KEY_PRECIPITATION_INTENSITY = "precipitationIntensity";
    public static final String WEATHER_KEY_WIND_SPEED_SCALE = "windSpeedScale";
    public static final String WEATHER_KEY_WIND_TURBULENCE_SCALE = "windTurbulenceScale";
    public static final String WEATHER_KEY_GUST_MOMENTUM = "gustMomentum";
    public static final String WEATHER_KEY_FOG_DENSITY_SCALE = "fogDensityScale";
    public static final String WEATHER_KEY_HUMIDITY = "humidity";
    public static final String WEATHER_KEY_VISIBILITY = "visibility";
    public static final String WEATHER_KEY_TEMPERATURE_MODIFIER = "temperatureModifier";
    public static final String WEATHER_KEY_CLOUDS = "clouds";
    public static final String WEATHER_KEY_NAME = "name";
    public static final String WEATHER_KEY_CHANCE = "chance";
    public static final String WEATHER_KEY_DENSITY_MULTIPLIER = "densityMultiplier";

    // Weather
    public static final float DEFAULT_BIOME_WEATHER_CHANCE = 1.0f;
    public static final float DEFAULT_CLOUD_ENTRY_CHANCE = 1.0f;
    public static final float DEFAULT_CLOUD_ENTRY_DENSITY_MULTIPLIER = 1.0f;
    public static final float DEFAULT_WEATHER_CLOUD_COVERAGE = 0.0f;
    public static final float DEFAULT_WEATHER_CLOUD_DENSITY_MULTIPLIER = 1.0f;
    public static final float DEFAULT_WEATHER_FOG_DENSITY_SCALE = 1.0f;
    public static final float DEFAULT_WEATHER_HUMIDITY = 0.5f;
    public static final float DEFAULT_WEATHER_PRECIPITATION_INTENSITY = 0.0f;
    public static final float DEFAULT_WEATHER_TEMPERATURE_MODIFIER = 0.0f;
    public static final float DEFAULT_WEATHER_VISIBILITY = 1.0f;
    public static final float DEFAULT_WEATHER_GUST_MOMENTUM = 0f;
    public static final long WEATHER_HISTORY_KEY_MASK = 0xFFFFFFFFL;
    public static final float DEFAULT_WEATHER_WIND_SPEED_SCALE = 1.0f;
    public static final float DEFAULT_WEATHER_WIND_TURBULENCE_SCALE = 1.0f;
    public static final float KPH_TO_METERS_PER_SECOND = 1000f / 3600f;
    public static final int MAX_CLOUDS_PER_WEATHER = 3;
    public static final int WEATHER_CELL_RESOLVES_PER_FRAME = 32;
    public static final int WEATHER_CELL_SIZE_PIXELS = 2;
    public static final double WEATHER_FLOW_MEANDER_ANGLE_DEGREES = 18.0;
    public static final double WEATHER_FLOW_MEANDER_PERIOD_SECONDS = 108000.0;
    public static final double WEATHER_FLOW_MEANDER_SECONDARY_PERIOD_SECONDS = 39600.0;
    public static final double WEATHER_FLOW_MEANDER_SECONDARY_PHASE = 1.7;
    public static final double WEATHER_FLOW_MEANDER_SECONDARY_WEIGHT = 0.35;
    public static final double WEATHER_FLOW_RESYNC_SECONDS = 1.0;
    public static final double WEATHER_FLOW_SPEED_KPH = 40.0;
    public static final double WEATHER_FLOW_SYNC_RATE = 2.0;
    public static final long WEATHER_HASH_SALT_PRIMARY = 0x2545F4914F6CDD1DL;
    public static final long WEATHER_HASH_SALT_SECONDARY = 0x9E3779B97F4A7C15L;
    public static final long WEATHER_LOCAL_KEY_SEED = Long.MIN_VALUE;
    public static final float WEATHER_MAP_CHANNEL_MAX = 255f;
    public static final float WEATHER_MAP_DENSITY_SCALE_MAX = 2.5f;
    public static final int WEATHER_MAP_LAYERS_PER_COMPONENT = 4;
    public static final int WEATHER_MAP_MAX_LAYERS = 8;
    public static final int WEATHER_MAP_RESOLUTION = 24;
    public static final int WEATHER_MAP_CELL_COUNT = WEATHER_MAP_RESOLUTION * WEATHER_MAP_RESOLUTION;
    public static final int WEATHER_MAP_PRECIPITATION_VECTORS = WEATHER_MAP_MAX_LAYERS
            / WEATHER_MAP_LAYERS_PER_COMPONENT;
    public static final int WEATHER_MAP_RETAIN_MARGIN_CELLS = 1;
    public static final int WEATHER_MAP_SHAPE_PERIOD_MAX_CELLS = 16;
    public static final String WEATHER_MAP_UBO = "WeatherMapData";
    public static final float WEATHER_NOISE_CELL_SIZE = 512.0f;
    public static final double WEATHER_NOISE_CROSS_STREAM_COMPRESSION = 3.2;
    public static final double WEATHER_NOISE_DETAIL_FREQUENCY = 3.2;
    public static final float WEATHER_NOISE_DETAIL_WEIGHT = 0.26f;
    public static final int WEATHER_NOISE_DISTRIBUTION_SAMPLES_X = 128;
    public static final int WEATHER_NOISE_DISTRIBUTION_SAMPLES_Z = 64;
    public static final double WEATHER_NOISE_MACRO_FREQUENCY = 0.36;
    public static final float WEATHER_NOISE_MACRO_WEIGHT = 0.55f;
    public static final double WEATHER_NOISE_MIN_CYCLES_AROUND_WORLD = 4.0;
    public static final long WEATHER_NOISE_SEED = 0x51A5F00DCAFEBEEFL;
    public static final double WEATHER_REFERENCE_CIRCUMFERENCE_METERS = 40_075_000.0;
    public static final float WEATHER_TRANSITION_DURATION_SECONDS = 20.0f;

    // Cloud
    public static final float CLOUD_ALTITUDE_BLOCKS_PER_KILOMETER = 50.0f;
    public static final float CLOUD_ALTITUDE_FLOOR_BLOCKS = 570.0f;
    public static final float CLOUD_BLOCKS_PER_KILOMETER = 200.0f;
    public static final float CLOUD_DETAIL_FREQUENCY_RATIO = 4.0f;
    public static final int CLOUD_NOISE_CHANNELS = 3;
    public static final int CLOUD_NOISE_CHANNEL_SHAPE = 0;
    public static final int CLOUD_NOISE_CHANNEL_LOBES = 1;
    public static final int CLOUD_NOISE_CHANNEL_TOWERS = 2;
    public static final int CLOUD_NOISE_LOBE_CELLS = 32;
    public static final float CLOUD_NOISE_LOBE_JITTER = 0.6f;
    public static final float CLOUD_NOISE_LOBE_RADIUS = 0.72f;
    public static final long CLOUD_NOISE_SEED = 0x6C0D5EEDF1A7B33DL;
    public static final int CLOUD_NOISE_SHAPE_CELLS = 8;
    public static final int CLOUD_NOISE_SHAPE_OCTAVES = 4;
    public static final float CLOUD_NOISE_SHAPE_PERSISTENCE = 0.5f;
    public static final int CLOUD_NOISE_SIZE = 512;
    public static final int CLOUD_NOISE_TOWER_CELLS = 4;
    public static final int CLOUD_NOISE_TOWER_OCTAVES = 2;
    public static final float DEFAULT_CLOUD_BASE_ALTITUDE_KM = 1.5f;
    public static final float DEFAULT_CLOUD_COLOR_B = 1.0f;
    public static final float DEFAULT_CLOUD_COLOR_G = 1.0f;
    public static final float DEFAULT_CLOUD_COLOR_R = 1.0f;
    public static final float DEFAULT_CLOUD_COVERAGE_BIAS = 0.5f;
    public static final float DEFAULT_CLOUD_DENSITY = 0.8f;
    public static final float DEFAULT_CLOUD_DENSITY_NOISE_SCALE = 1.0f;
    public static final float DEFAULT_CLOUD_DRIFT_SPEED_SCALE = 1.0f;
    public static final float DEFAULT_CLOUD_ELONGATION = 1.5f;
    public static final float DEFAULT_CLOUD_FULLNESS = 0.7f;
    public static final float DEFAULT_CLOUD_NOISE_WARP_STRENGTH = 0.6f;
    public static final float DEFAULT_CLOUD_PRECIPITATION = 0.0f;
    public static final float DEFAULT_CLOUD_SATURATION = 1.0f;
    public static final float DEFAULT_CLOUD_SCALE_KM = 2.0f;
    public static final float DEFAULT_CLOUD_SILHOUETTE_SOFTNESS = 0.08f;
    public static final float DEFAULT_CLOUD_VERTICAL_THICKNESS_KM = 1.0f;
    public static final int MAX_CLOUD_TYPES = 8;
    public static final String UNIFORM_CLOUD_NOISE = "u_cloudNoise";

    // Wind
    public static final String UNIFORM_TEMPERATURE = "u_temperature";
    public static final String UNIFORM_WIND_DIRECTION = "u_windDirection";
    public static final String UNIFORM_WIND_SPEED = "u_windSpeed";
    public static final String WIND_DATA_UBO = "WindData";
    public static final float WIND_DIURNAL_PEAK_TIME = 0.65f;
    public static final float WIND_DIURNAL_STRENGTH = 0.25f;
    public static final float WIND_GLOBAL_DIRECTION_DEGREES = 45.0f;
    public static final float WIND_GLOBAL_SPEED = 1.0f;
    public static final float WIND_GUST_DIRECTION_FREQUENCY = 0.07f;
    public static final float WIND_GUST_DIRECTION_WOBBLE_DEGREES = 8.0f;
    public static final float WIND_GUST_SPEED_FREQUENCY = 0.13f;
    public static final double WIND_GUST_PRIMARY_WEIGHT = 0.6;
    public static final double WIND_GUST_SECONDARY_WEIGHT = 0.4;
    public static final double WIND_GUST_SECONDARY_PHASE = 1.7;
    public static final float WIND_GUST_SPEED_FREQUENCY_SECONDARY = 0.045f;
    public static final float WIND_MIN_SPEED_FLOOR = 0.05f;

    // Precipitation
    public static final String PRECIPITATION_DATA_UBO = "PrecipitationData";
    public static final int PRECIPITATION_HEIGHT_BITS = 16;
    public static final int PRECIPITATION_HEIGHT_MASK = 0xFFFF;
    public static final int PRECIPITATION_HEIGHTS_PER_BLOCK = EngineSetting.SUB_VOXEL_RESOLUTION;
    public static final int PRECIPITATION_HEIGHTS_PER_INT = 2;
    public static final int PRECIPITATION_INTS_PER_VECTOR = 4;
    public static final int PRECIPITATION_MAP_SIZE = 64;
    public static final int PRECIPITATION_COLUMN_VECTORS = PRECIPITATION_MAP_SIZE * PRECIPITATION_MAP_SIZE
            / (PRECIPITATION_HEIGHTS_PER_INT * PRECIPITATION_INTS_PER_VECTOR);
    public static final int PRECIPITATION_REFRESH_PER_FRAME = 128;
    public static final float PRECIPITATION_SNOW_BLEND_RANGE = 1.5f;
    public static final float PRECIPITATION_SNOW_TEMPERATURE = 0.5f;
    public static final int PRECIPITATION_STALE_REFRESH_LIMIT = 1024;
    public static final int PRECIPITATION_UNASSIGNED_COLUMN = Integer.MIN_VALUE;
    public static final int PRECIPITATION_UNKNOWN_HEIGHT = 0xFFFF;
    public static final float PRECIPITATION_WIND_DRIFT_SCALE = 1.0f;
    public static final String UNIFORM_PRECIPITATION_COLUMNS = "u_precipitationColumns";
    public static final String UNIFORM_PRECIPITATION_STATE = "u_precipitationState";
    public static final String UNIFORM_PRECIPITATION_WINDOW = "u_precipitationWindow";

    // Temperature
    public static final float DEFAULT_BASE_TEMPERATURE = 15.0f;
    public static final long TEMPERATURE_DAILY_STREAM = 1L;
    public static final float TEMPERATURE_DAILY_VARIANCE_SCALE = 0.6f;
    public static final float TEMPERATURE_DIURNAL_PEAK_TIME = 0.65f;
    public static final float TEMPERATURE_DRIFT_FREQUENCY = 0.02f;
    public static final float TEMPERATURE_KELVIN_OFFSET = 273.15f;
    public static final float TEMPERATURE_PRECIPITATION_COOLING = 4.0f;

    // Season
    public static final float DEFAULT_SEASON_BASE_WIND_SPEED = 3.0f;
    public static final float DEFAULT_SEASON_PRECIPITATION_CHANCE_SCALE = 1.0f;
    public static final float DEFAULT_SEASON_PREVAILING_WIND_DIRECTION_DEGREES = 0.0f;
    public static final float DEFAULT_SEASON_TEMPERATURE_VARIANCE = 5.0f;
    public static final float DEFAULT_SEASON_WIND_VARIANCE = 1.0f;
    public static final float SEASON_BLEND_RECOMPUTE_EPSILON = 0.00001f;

    // Sky & Atmosphere
    public static final float SKY_BELT_ELEVATION_END = 0.10f;
    public static final float SKY_BELT_ELEVATION_PEAK = -0.07f;
    public static final float SKY_BELT_ELEVATION_START = -0.24f;
    public static final float SKY_CLOUD_COLOR_ACCENT_STRENGTH = 0.7f;
    public static final float SKY_DAILY_BELT_HUE_DEGREES = 34.0f;
    public static final float SKY_DAILY_BELT_STRENGTH_RANGE = 0.50f;
    public static final float SKY_DAILY_CLOUD_HUE_DEGREES = 18.0f;
    public static final float SKY_DAILY_COLD_CRISP_BIAS = 0.5f;
    public static final float SKY_DAILY_COLD_HUE_BIAS_DEGREES = 12.0f;
    public static final float SKY_DAILY_CRISP_CLARITY = 0.20f;
    public static final float SKY_DAILY_DOME_HUE_DEGREES = 9.0f;
    public static final float SKY_DAILY_DUST_GLOW_BOOST = 0.45f;
    public static final float SKY_DAILY_DUST_HAZE = 0.25f;
    public static final float SKY_DAILY_GLOW_HUE_DEGREES = 28.0f;
    public static final float SKY_DAILY_GLOW_STRENGTH_RANGE = 0.40f;
    public static final float SKY_DAILY_HOT_DUST_BIAS = 0.5f;
    public static final float SKY_DAILY_HOT_HUE_BIAS_DEGREES = 6.0f;
    public static final float SKY_DAILY_SATURATION_RANGE = 0.20f;
    public static final long SKY_DAILY_STREAM_AIR = 9L;
    public static final long SKY_DAILY_STREAM_BELT_HUE = 3L;
    public static final long SKY_DAILY_STREAM_BELT_STRENGTH = 8L;
    public static final long SKY_DAILY_STREAM_CLOUD_HUE = 5L;
    public static final long SKY_DAILY_STREAM_DOME_HUE = 4L;
    public static final long SKY_DAILY_STREAM_GLOW_HUE = 2L;
    public static final long SKY_DAILY_STREAM_GLOW_STRENGTH = 7L;
    public static final long SKY_DAILY_STREAM_SATURATION = 6L;
    public static final float SKY_DAYLIGHT_ELEVATION_END = 0.35f;
    public static final float SKY_DAYLIGHT_ELEVATION_START = -0.08f;
    public static final float SKY_FOG_COLOR_LIFT = 0.04f;
    public static final float SKY_FOG_GLOW_TRANSFER = 0.35f;
    public static final float SKY_GLOW_ELEVATION_END = 0.30f;
    public static final float SKY_GLOW_ELEVATION_PEAK = -0.02f;
    public static final float SKY_GLOW_ELEVATION_START = -0.30f;
    public static final float SKY_HAZE_LIFT = 0.35f;
    public static final float SKY_HUE_AXIS_INVERSE_ROOT = 0.57735027f;
    public static final float SKY_HUMIDITY_HAZE = 0.20f;
    public static final float SKY_OVERCAST_CLOUD_SHADE = 0.35f;
    public static final float SKY_OVERCAST_COVERAGE_WEIGHT = 0.8f;
    public static final float SKY_OVERCAST_DESATURATION = 0.75f;
    public static final float SKY_OVERCAST_DIMMING = 0.30f;
    public static final float SKY_OVERCAST_GLOW_DAMPING = 0.85f;
    public static final float SKY_OVERCAST_PRECIPITATION_WEIGHT = 0.6f;
    public static final float[] SKY_PHASE_ELEVATIONS = { -0.30f, -0.08f, 0.06f, 0.35f };
    public static final String[] SKY_PHASE_NAMES = { "night", "twilight", "golden", "day" };
    public static final float SKY_TEMPERATURE_ACCENT_STRENGTH = 0.55f;
    public static final float SKY_TEMPERATURE_COLD_ACCENT_B = 0.88f;
    public static final float SKY_TEMPERATURE_COLD_ACCENT_G = 0.75f;
    public static final float SKY_TEMPERATURE_COLD_ACCENT_R = 0.95f;
    public static final float SKY_TEMPERATURE_COLD_BELT_BOOST = 0.6f;
    public static final float SKY_TEMPERATURE_COLD_CLARITY = 0.15f;
    public static final float SKY_TEMPERATURE_COLD_REFERENCE = -10.0f;
    public static final float SKY_TEMPERATURE_HOT_ACCENT_B = 0.18f;
    public static final float SKY_TEMPERATURE_HOT_ACCENT_G = 0.55f;
    public static final float SKY_TEMPERATURE_HOT_ACCENT_R = 1.00f;
    public static final float SKY_TEMPERATURE_HOT_GLOW_BOOST = 0.35f;
    public static final float SKY_TEMPERATURE_HOT_HAZE = 0.30f;
    public static final float SKY_TEMPERATURE_HOT_REFERENCE = 30.0f;
    public static final float SKY_TEMPERATURE_MILD_REFERENCE = 12.0f;
    public static final String UNIFORM_SKY_BELT_COLOR = "u_skyBeltColor";
    public static final String UNIFORM_SKY_BLEND = "u_skyBlend";
    public static final String UNIFORM_SKY_ATMOSPHERE = "u_skyAtmosphere";
    public static final float SKY_ALTITUDE_HORIZON_EXPONENT = 0.5f;
    public static final float SKY_ALTITUDE_BAND_EXPONENT = 0.5f;
    public static final float SKY_ALTITUDE_BAND_MIN = 0.05f;
    public static final float SKY_HAZE_HUMIDITY_SHARE = 0.5f;
    public static final float SKY_HAZE_REFERENCE = 0.3f;
    public static final float SKY_HAZE_HALO_GAIN = 2.0f;
    public static final float SKY_HAZE_MIN = 0.5f;
    public static final float SKY_HAZE_LOW_SUN_ELEVATION = 0.35f;
    public static final float SKY_HAZE_LOW_SUN_GAIN = 1.0f;
    public static final String UNIFORM_SKY_CLOUD_COLOR = "u_skyCloudColor";
    public static final String UNIFORM_SKY_CLOUD_LIGHT_COLOR = "u_skyCloudLightColor";
    public static final String UNIFORM_SKY_CLOUD_SHADOW_COLOR = "u_skyCloudShadowColor";
    public static final String UNIFORM_SKY_FOG_COLOR = "u_skyFogColor";
    public static final String UNIFORM_SKY_GLOW_COLOR = "u_skyGlowColor";
    public static final String UNIFORM_SKY_HORIZON_COLOR = "u_skyHorizonColor";
    public static final String UNIFORM_SKY_ZENITH_COLOR = "u_skyZenithColor";

    // Sky Noise
    public static final int SKY_NOISE_MAP_SIZE = 256;
    public static final int SKY_NOISE_CURVE_SIZE = 256;
    public static final int SKY_NOISE_CHANNELS = 1;
    public static final float SKY_NOISE_SCALE = 2.3f;
    public static final float SKY_NOISE_CURVE_MIN = -0.125f;
    public static final float SKY_NOISE_CURVE_MAX = 1.0f;
    public static final long SKY_NOISE_SEED = 0x2C9E5A1F7B03D864L;
    public static final long SKY_NOISE_CURVE_SEED = 0x71D4A0E3B95C26F8L;
    public static final int SKY_NOISE_OCTAVES = 3;
    public static final float SKY_NOISE_FIRST_AMPLITUDE = 0.5f;
    public static final double SKY_NOISE_LACUNARITY = 2.0;
    public static final float SKY_NOISE_GAIN = 0.5f;
    public static final float SKY_NOISE_MEAN = 0.48f;
    public static final float SKY_NOISE_SPREAD = 0.095f;
    public static final float SKY_NOISE_CURVE_MEAN = 0.37f;
    public static final float SKY_NOISE_CURVE_SPREAD = 0.16f;
    public static final String UNIFORM_SKY_NOISE = "u_skyNoise";
    public static final String UNIFORM_SKY_NOISE_CURVE = "u_skyNoiseCurve";

    // Weather Map Buffer
    public static final String UNIFORM_WEATHER_MAP_ORIGIN = "u_weatherMapOrigin";
    public static final String UNIFORM_WEATHER_CELLS = "u_weatherCells";
    public static final String UNIFORM_WEATHER_DOME = "u_weatherDome";
    public static final String UNIFORM_WEATHER_LAYER_COUNT = "u_weatherLayerCount";
    public static final String UNIFORM_WEATHER_LAYER_SHAPE = "u_weatherLayerShape";
    public static final String UNIFORM_WEATHER_LAYER_NOISE = "u_weatherLayerNoise";
    public static final String UNIFORM_WEATHER_LAYER_COLOR = "u_weatherLayerColor";
    public static final String UNIFORM_WEATHER_LAYER_PRECIPITATION = "u_weatherLayerPrecipitation";
    public static final String UNIFORM_WEATHER_LAYER_SURFACE = "u_weatherLayerSurface";

    // Sky Bodies
    public static final String SPRITE_SKY_SUN = "sky/Sun";
    public static final String SPRITE_SKY_SUN_FLAMES = "sky/SunFlames";
    public static final String SPRITE_SKY_MOON = "sky/Moon";
    public static final String SPRITE_SKY_STAR = "sky/Star";
    public static final String UNIFORM_SKY_SUN_TEXTURE = "u_sunTexture";
    public static final String UNIFORM_SKY_SUN_FLAME_TEXTURE = "u_sunFlameTexture";
    public static final String UNIFORM_SKY_MOON_TEXTURE = "u_moonTexture";
    public static final String UNIFORM_SKY_STAR_TEXTURE = "u_starTexture";

    // Precipitation System
    public static final String SPRITE_WEATHER_SNOWFLAKE = "weather/Snowflake";
    public static final String SPRITE_WEATHER_RAINDROP = "weather/Raindrop";
    public static final String UNIFORM_SNOWFLAKE_TEXTURE = "u_snowflakeTexture";
    public static final String UNIFORM_RAINDROP_TEXTURE = "u_raindropTexture";

    // Wind Line System
    public static final String WIND_LINE_MATERIAL = "particles/WindLineMaterial";
    public static final long WIND_LINE_RANDOM_SEED = 0x57494E44L;
    public static final int WIND_LINE_CAPACITY = 24;
    public static final float WIND_LINE_RATE = 2.5f;
    public static final float WIND_LINE_LIFE_MIN = 2.2f;
    public static final float WIND_LINE_LIFE_MAX = 3.4f;
    public static final float WIND_LINE_REACH_MIN = 5f;
    public static final float WIND_LINE_REACH_MAX = 26f;
    public static final float WIND_LINE_RETIRE_REACH = 48f;
    public static final float WIND_LINE_SPREAD_RADIANS = 1.2f;
    public static final float WIND_LINE_HEIGHT_MIN = -1.5f;
    public static final float WIND_LINE_HEIGHT_MAX = 4f;
    public static final float WIND_LINE_CLEARANCE = 0.8f;
    public static final float WIND_LINE_CLEARANCE_SPREAD = 2.5f;
    public static final float WIND_LINE_SHELTER = 1f;
    public static final float WIND_LINE_STRAIGHT_MIN = 3.5f;
    public static final float WIND_LINE_STRAIGHT_MAX = 6.5f;
    public static final float WIND_LINE_RADIUS_MIN = 0.35f;
    public static final float WIND_LINE_RADIUS_MAX = 0.7f;
    public static final float WIND_LINE_LOOP_AT_MIN = 0.35f;
    public static final float WIND_LINE_LOOP_AT_MAX = 0.65f;
    public static final float WIND_LINE_WAVE_MIN = 0.08f;
    public static final float WIND_LINE_WAVE_MAX = 0.25f;
    public static final float WIND_LINE_OPACITY = 0.85f;
    public static final float WIND_LINE_OPACITY_MIN_SHARE = 0.6f;
    public static final float WIND_LINE_DRIFT_SHARE = 0.45f;
    public static final float WIND_LINE_MIN_HEADING = 0.0001f;
    public static final int WIND_LINE_AGE = 0;
    public static final int WIND_LINE_LIFE = 1;
    public static final int WIND_LINE_HEADING_X = 2;
    public static final int WIND_LINE_HEADING_Z = 3;
    public static final int WIND_LINE_STRAIGHT = 4;
    public static final int WIND_LINE_RADIUS = 5;
    public static final int WIND_LINE_LOOP_AT = 6;
    public static final int WIND_LINE_WAVE = 7;
    public static final int WIND_LINE_SEED = 8;
    public static final int WIND_LINE_OPACITY_SHARE = 9;
    public static final int WIND_LINE_FLOATS = 10;
    public static final int[] WIND_LINE_INSTANCE_ATTR_SIZES = { 4, 4, 4 };
    public static final int WIND_LINE_INSTANCE_FLOATS = 12;

    // Falling Leaf System
    public static final String LEAF_MATERIAL = "particles/LeafMaterial";
    public static final String SPRITE_WEATHER_LEAF = "weather/Leaf";
    public static final String UNIFORM_LEAF_TEXTURE = "u_leafTexture";
    public static final long LEAF_RANDOM_SEED = 0x4C454146L;
    public static final int LEAF_CAPACITY = 160;
    public static final int LEAF_SOURCE_CHUNKS = 2;
    public static final float LEAF_SOURCE_REACH = 36f;
    public static final float LEAF_SOURCE_SECONDS = 1f;
    public static final int LEAF_SOURCE_FULL = 6;
    public static final float LEAF_RATE_CALM = 1.2f;
    public static final float LEAF_RATE_GUST = 9f;
    public static final float LEAF_RETIRE_REACH = 56f;
    public static final float LEAF_LIFE_MAX = 30f;
    public static final float LEAF_FALL_SPEED = 0.8f;
    public static final float LEAF_GUST_FALL_SHARE = 0.45f;
    public static final float LEAF_DRIFT_SHARE = 0.6f;
    public static final float LEAF_DRAG = 1.5f;
    public static final float LEAF_SHELL_MIN = 0.55f;
    public static final float LEAF_SIZE_MIN = 0.14f;
    public static final float LEAF_SIZE_MAX = 0.22f;
    public static final float LEAF_SPIN_MIN = 0.6f;
    public static final float LEAF_SPIN_MAX = 2.2f;
    public static final float LEAF_SHADE_MIN = 0.85f;
    public static final float LEAF_SHADE_MAX = 1.1f;
    public static final float LEAF_DRY_SHARE = 0.2f;
    public static final float LEAF_DRY_MIX = 0.6f;
    public static final float LEAF_DRY_RED = 0.86f;
    public static final float LEAF_DRY_GREEN = 0.55f;
    public static final float LEAF_DRY_BLUE = 0.18f;
    public static final float LEAF_COLOR_SCALE = 1f / 255f;
    public static final float LEAF_FADE_IN_SECONDS = 0.4f;
    public static final float LEAF_REST_SECONDS = 6f;
    public static final float LEAF_SETTLE_SECONDS = 0.35f;
    public static final float LEAF_FADE_OUT_SECONDS = 1.5f;
    public static final float LEAF_REST_LIFT = 0.03f;
    public static final float LEAF_REST_SNAP_LIFTS = 2f;
    public static final float LEAF_AIRBORNE = -1f;
    public static final int LEAF_AGE = 0;
    public static final int LEAF_VELOCITY_X = 1;
    public static final int LEAF_VELOCITY_Z = 2;
    public static final int LEAF_SEED = 3;
    public static final int LEAF_RED = 4;
    public static final int LEAF_GREEN = 5;
    public static final int LEAF_BLUE = 6;
    public static final int LEAF_GROUND = 7;
    public static final int LEAF_COLUMN_X = 8;
    public static final int LEAF_COLUMN_Z = 9;
    public static final int LEAF_REST = 10;
    public static final int LEAF_SIZE = 11;
    public static final int LEAF_SPIN = 12;
    public static final int LEAF_FLOATS = 13;
    public static final int[] LEAF_INSTANCE_ATTR_SIZES = { 4, 4, 4 };
    public static final int LEAF_INSTANCE_FLOATS = 12;

    // Squint System
    public static final String UNIFORM_SQUINT = "u_squint";
    public static final String UNIFORM_SQUINT_SUN_SCREEN = "u_sunScreen";
    public static final float SQUINT_LOOK_INNER_DEGREES = 6f;
    public static final float SQUINT_LOOK_OUTER_DEGREES = 28f;
    public static final float SQUINT_SUN_ELEVATION_START = 0f;
    public static final float SQUINT_SUN_ELEVATION_END = 0.25f;
    public static final float SQUINT_OVERCAST_RELIEF = 0.9f;
    public static final float SQUINT_OCCLUSION_DISTANCE = 96f;
    public static final float SQUINT_SCREEN_EDGE_START = 0.7f;
    public static final float SQUINT_SCREEN_EDGE_END = 1f;
    public static final float SQUINT_CLOSE_RATE = 6f;
    public static final float SQUINT_OPEN_RATE = 2.5f;
    public static final float SQUINT_VISIBLE_THRESHOLD = 0.005f;
}
