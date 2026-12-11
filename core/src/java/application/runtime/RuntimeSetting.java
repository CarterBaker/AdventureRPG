package application.runtime;

import application.runtime.menueventsmanager.menus.charactercreator.CreatorSlider;
import engine.graphics.color.Color;
import engine.util.mathematics.vectors.Vector4;

public class RuntimeSetting {

    /*
     * Compile-time constants for the runtime layer. FBO target keys mirror
     * EngineSetting so runtime code has a single import. Composite layers
     * control blit order — lower renders first, higher composites on top.
     * The character creator's, settings menu's, and inventory's menus, text,
     * ranges, and colors live here too.
     */

    // Full Screen Passes
    public static final String PASS_SKY = "Sky";
    public static final String PASS_SSAO = "SSAO";
    public static final String PASS_LIGHTING = "Lighting";
    public static final String PASS_WEATHER = "Weather";
    public static final String PASS_PRECIPITATION = "Precipitation";
    public static final String PASS_UNDERWATER = "Underwater";
    public static final String PASS_SQUINT = "Squint";
    public static final String PASS_VITALITY = "Vitality";
    public static final String PASS_POST_PREFILTER = "PostPrefilter";
    public static final String PASS_POST_BLUR = "PostBlur";
    public static final String PASS_POST_COMPOSITE = "PostComposite";

    // FBO Targets
    public static final String FBO_SKY = "SkyScene";
    public static final String FBO_WORLD = "MainScene";
    public static final String FBO_LIT = "LitScene";
    public static final String FBO_SSAO = "SSAOScene";
    public static final String FBO_UI = "UIScene";
    public static final String FBO_WEATHER = "WeatherScene";
    public static final String FBO_PRECIPITATION = "PrecipitationScene";
    public static final String FBO_INVENTORY = "InventoryScene";
    public static final String FBO_WATER = "WaterScene";
    public static final String FBO_SQUINT = "SquintScene";
    public static final String FBO_VITALITY = "VitalityScene";
    public static final String FBO_POST_SCENE = "PostScene";
    public static final String FBO_POST_PREFILTER = "PostPrefilterScene";
    public static final String FBO_POST_BLUR = "PostBlurScene";
    public static final String FBO_POST_COMPOSITE = "PostCompositeScene";

    // Composite Layers
    public static final int LAYER_SKY = -10;
    public static final int LAYER_WEATHER = -5;
    public static final int LAYER_WORLD = 0;
    public static final int LAYER_WATER = 1;
    public static final int LAYER_PRECIPITATION = 5;
    public static final int LAYER_SQUINT = 7;
    public static final int LAYER_VITALITY = 8;
    public static final int LAYER_UI = 10;
    public static final int LAYER_INVENTORY = 15;

    // Pass Uniforms
    public static final String UNIFORM_SCENE_DEPTH = "u_sceneDepth";
    public static final String UNIFORM_WATER_DEPTH = "u_waterDepth";
    public static final int PASS_DRAW_DEPTH = 0;
    public static final int UNDERWATER_DRAW_DEPTH = -1;

    // Sky Bodies
    public static final String SPRITE_SKY_SUN = "sky/Sun";
    public static final String SPRITE_SKY_SUN_FLAMES = "sky/SunFlames";
    public static final String SPRITE_SKY_MOON = "sky/Moon";
    public static final String SPRITE_SKY_STAR = "sky/Star";
    public static final String UNIFORM_SKY_SUN_TEXTURE = "u_sunTexture";
    public static final String UNIFORM_SKY_SUN_FLAME_TEXTURE = "u_sunFlameTexture";
    public static final String UNIFORM_SKY_MOON_TEXTURE = "u_moonTexture";
    public static final String UNIFORM_SKY_STAR_TEXTURE = "u_starTexture";
    public static final String UNIFORM_SKY_SUN_SQUINT = "u_sunSquint";

    // Precipitation Pictures
    public static final String SPRITE_WEATHER_SNOWFLAKE = "weather/Snowflake";
    public static final String SPRITE_WEATHER_RAINDROP = "weather/Raindrop";
    public static final String UNIFORM_SNOWFLAKE_TEXTURE = "u_snowflakeTexture";
    public static final String UNIFORM_RAINDROP_TEXTURE = "u_raindropTexture";

    // Particles — every kind drawn into the precipitation target on one shared card or ribbon; the wind gusts from a
    // breeze at the start to a gale at the full speed
    public static final String PARTICLE_VAO = "util/vao/ParticleVAO";
    public static final String PARTICLE_QUAD_MESH = "particles/ParticleQuad";
    public static final String PARTICLE_RIBBON_MESH = "particles/ParticleRibbon";
    public static final int PARTICLE_RIBBON_SEGMENTS = 64;
    public static final float PARTICLE_GUST_START = 3f;
    public static final float PARTICLE_GUST_FULL = 9f;
    public static final float PARTICLE_FULL_TURN = (float) (Math.PI * 2.0);

    // Wind Lines — spawned ahead of the camera in the open air a second at a full gust, each inked in, curled and
    // erased over its life while the wind carries it; a line's floats, then its instance's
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

    // Falling Leaves — torn from the leaf clusters of the trees standing near the camera, a few in calm air and many
    // in a gust; each drifts with the wind as it falls, rests on the ground a while, then fades; a leaf's floats, then
    // its instance's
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

    // Waterfall Spray — thrown up at the foot of every fall near the camera, gathered from the feet the geometry
    // build keeps per subchunk: splashes leaping and falling back, foam riding off on the pool away from the fall and
    // mist rising and swelling over a tall one, each kind's rate, size and reach growing with the drop; the tables
    // are indexed by kind (splash, foam, mist); a particle's floats, then its instance's
    public static final String SPRAY_MATERIAL = "particles/WaterfallSprayMaterial";
    public static final long SPRAY_RANDOM_SEED = 0x53505241L;
    public static final int SPRAY_CAPACITY = 1536;
    public static final int SPRAY_SOURCE_CAPACITY = 96;
    public static final int SPRAY_SOURCE_CHUNKS = 3;
    public static final float SPRAY_SOURCE_REACH = 64f;
    public static final float SPRAY_SOURCE_SECONDS = 1f;
    public static final float SPRAY_RETIRE_REACH = 80f;
    public static final int SPRAY_KIND_SPLASH = 0;
    public static final int SPRAY_KIND_FOAM = 1;
    public static final int SPRAY_KIND_MIST = 2;
    public static final int SPRAY_KINDS = 3;
    public static final float[] SPRAY_RATE_PER_BLOCK = { 4f, 0.7f, 0.9f };
    public static final float[] SPRAY_RATE_PER_DROP = { 0.35f, 0.12f, 0.2f };
    public static final float[] SPRAY_RATE_MAX_PER_BLOCK = { 40f, 6f, 6f };
    public static final float[] SPRAY_SIZE_MIN = { 0.05f, 0.18f, 0.9f };
    public static final float[] SPRAY_SIZE_MAX = { 0.12f, 0.34f, 1.6f };
    public static final float[] SPRAY_SIZE_PER_DROP = { 0.012f, 0.03f, 0.18f };
    public static final float[] SPRAY_SIZE_LIMIT = { 0.3f, 1.2f, 6f };
    public static final float[] SPRAY_LIFE_MIN = { 0.6f, 2.5f, 2.2f };
    public static final float[] SPRAY_LIFE_MAX = { 1.4f, 5f, 4.2f };
    public static final float[] SPRAY_GRAVITY = { 22f, 0f, -0.6f };
    public static final float[] SPRAY_DRAG = { 0.4f, 0.6f, 1.2f };
    public static final float[] SPRAY_FADE_IN_SECONDS = { 0.05f, 0.3f, 0.6f };
    public static final float[] SPRAY_FADE_OUT_SECONDS = { 0.15f, 1.2f, 1.6f };
    public static final float[] SPRAY_DROP_MIN = { 0f, 0f, 2f };
    public static final float[] SPRAY_DROP_FULL = { 1f, 1f, 14f };
    public static final float[] SPRAY_SPEED_BASE = { 2.2f, 0.8f, 0.5f };
    public static final float[] SPRAY_SPEED_PER_ROOT_DROP = { 1.6f, 0.35f, 0.25f };
    public static final float[] SPRAY_SPEED_LIMIT = { 11f, 3f, 3f };
    public static final float[] SPRAY_UPWARD = { 1f, 0f, 0.6f };
    public static final float[] SPRAY_AWAY = { 0.3f, 1f, 0.8f };
    public static final float[] SPRAY_SCATTER = { 0.55f, 0.45f, 0.5f };
    public static final float[] SPRAY_LIFT = { 0.05f, 0.06f, 0.2f };
    public static final float SPRAY_SPEED_JITTER_MIN = 0.5f;
    public static final int SPRAY_AGE = 0;
    public static final int SPRAY_LIFE = 1;
    public static final int SPRAY_KIND = 2;
    public static final int SPRAY_SIZE = 3;
    public static final int SPRAY_SEED = 4;
    public static final int SPRAY_VELOCITY_X = 5;
    public static final int SPRAY_VELOCITY_Y = 6;
    public static final int SPRAY_VELOCITY_Z = 7;
    public static final int SPRAY_FLOOR = 8;
    public static final int SPRAY_FLOATS = 9;
    public static final int[] SPRAY_INSTANCE_ATTR_SIZES = { 4, 4 };
    public static final int SPRAY_INSTANCE_FLOATS = 8;

    // Bubbles — breathed out while the camera is under water, a puff now and then beside the view that rises past its
    // sides: seldom and few just under the surface, often and many deep down; each pops at the surface; a bubble's
    // floats, then its instance's
    public static final String BUBBLE_MATERIAL = "particles/BubbleMaterial";
    public static final String SPRITE_WATER_BUBBLE = "water/Bubble";
    public static final String UNIFORM_BUBBLE_TEXTURE = "u_bubbleTexture";
    public static final long BUBBLE_RANDOM_SEED = 0x42554242L;
    public static final int BUBBLE_CAPACITY = 48;
    public static final float BUBBLE_DEPTH_MIN = 0.15f;
    public static final float BUBBLE_DEPTH_SHALLOW = 0.4f;
    public static final float BUBBLE_DEPTH_DEEP = 4f;
    public static final float BUBBLE_BREATH_SHALLOW_SECONDS = 7f;
    public static final float BUBBLE_BREATH_DEEP_SECONDS = 2.6f;
    public static final float BUBBLE_BREATH_JITTER = 0.25f;
    public static final float BUBBLE_PUFF_SHALLOW = 1f;
    public static final float BUBBLE_PUFF_DEEP = 4f;
    public static final float BUBBLE_PUFF_EXTRA_SHALLOW = 1f;
    public static final float BUBBLE_PUFF_EXTRA_DEEP = 4f;
    public static final float BUBBLE_PUFF_GAP_SECONDS = 0.07f;
    public static final float BUBBLE_FORWARD_MIN = 0.25f;
    public static final float BUBBLE_FORWARD_MAX = 0.5f;
    public static final float BUBBLE_SIDE_MIN = 0.28f;
    public static final float BUBBLE_SIDE_MAX = 0.5f;
    public static final float BUBBLE_DROP = 0.22f;
    public static final float BUBBLE_RADIUS_MIN = 0.025f;
    public static final float BUBBLE_RADIUS_MAX = 0.07f;
    public static final float BUBBLE_RISE_BASE = 0.6f;
    public static final float BUBBLE_RISE_PER_RADIUS = 12f;
    public static final float BUBBLE_RISE_ACCELERATION = 0.4f;
    public static final float BUBBLE_SPREAD_SPEED = 0.35f;
    public static final float BUBBLE_DRAG = 2.5f;
    public static final float BUBBLE_LIFE_MAX = 6f;
    public static final float BUBBLE_RETIRE_REACH = 10f;
    public static final float BUBBLE_FADE_IN_SECONDS = 0.12f;
    public static final float BUBBLE_POP_BLOCKS = 0.08f;
    public static final int BUBBLE_AGE = 0;
    public static final int BUBBLE_RADIUS = 1;
    public static final int BUBBLE_SEED = 2;
    public static final int BUBBLE_RISE = 3;
    public static final int BUBBLE_VELOCITY_X = 4;
    public static final int BUBBLE_VELOCITY_Z = 5;
    public static final int BUBBLE_FLOATS = 6;
    public static final int[] BUBBLE_INSTANCE_ATTR_SIZES = { 4, 4 };
    public static final int BUBBLE_INSTANCE_FLOATS = 8;

    // Squint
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

    // Vitality — the darkness closes in below a share of health, easing in toward death, and part of the way as a
    // held breath runs out; it, the veins of bleeding
    // and the level-up glow each follow their targets at their own rates, and nothing is drawn below a threshold
    public static final String UNIFORM_VITALITY = "u_vitality";
    public static final String UNIFORM_VITALITY_GLOW_COLOR = "u_glowColor";
    public static final float VITALITY_BLEED_RATE = 3f;
    public static final float VITALITY_BREATH_DARKNESS_MAX = 0.6f;
    public static final float VITALITY_BREATH_DARKNESS_START = 0.35f;
    public static final float VITALITY_DARKNESS_EASE = 1.25f;
    public static final float VITALITY_DARKNESS_RATE = 4f;
    public static final float VITALITY_DARKNESS_START = 0.7f;
    public static final float VITALITY_GLOW_SECONDS = 2.2f;
    public static final float VITALITY_TIME_PERIOD = 1000f;
    public static final float VITALITY_VISIBLE_THRESHOLD = 0.005f;

    // Deferred Attachments
    public static final String ATTACHMENT_ALBEDO = "albedo";
    public static final String ATTACHMENT_NORMAL = "normal";
    public static final String ATTACHMENT_MATERIAL = "material";
    public static final String ATTACHMENT_SURFACE = "surface";
    public static final String ATTACHMENT_AO = "ao";
    public static final String ATTACHMENT_COLOR = "color";
    public static final String ATTACHMENT_DISTANCE = "distance";

    // Deferred Uniforms
    public static final String UNIFORM_G_ALBEDO = "u_gAlbedo";
    public static final String UNIFORM_G_NORMAL = "u_gNormal";
    public static final String UNIFORM_G_MATERIAL = "u_gMaterial";
    public static final String UNIFORM_G_SURFACE = "u_gSurface";
    public static final String UNIFORM_G_DEPTH = "u_gDepth";
    public static final String UNIFORM_SSAO_TEXTURE = "u_ssaoTex";
    public static final String UNIFORM_CLOUD_COLOR = "u_cloudColor";
    public static final String UNIFORM_CLOUD_DISTANCE = "u_cloudDistance";

    // SSAO
    public static final String SSAO_DATA_UBO = "SSAOData";
    public static final String UNIFORM_SSAO_NOISE = "u_texNoise";
    public static final String UNIFORM_SSAO_SAMPLES = "u_samples";
    public static final String UNIFORM_SSAO_KERNEL_SIZE = "u_kernelSize";
    public static final String UNIFORM_SSAO_RADIUS = "u_radius";
    public static final String UNIFORM_SSAO_BIAS = "u_bias";
    public static final int SSAO_KERNEL_SIZE = 64;
    public static final float SSAO_KERNEL_MIN_SCALE = 0.1f;
    public static final float SSAO_RADIUS = 0.3f;
    public static final float SSAO_BIAS = 0.025f;
    public static final int SSAO_NOISE_SIZE = 4;
    public static final int SSAO_NOISE_CHANNELS = 3;

    // Post Effects
    public static final String ATTACHMENT_FOCUS = "focus";
    public static final String ATTACHMENT_BLOOM = "bloom";
    public static final String ATTACHMENT_DEPTH_OF_FIELD = "depthOfField";
    public static final String UNIFORM_SCENE_COLOR = "u_sceneColor";
    public static final String UNIFORM_FOCUS_INVERSE = "u_focusInverse";
    public static final String UNIFORM_FOCUS_NEAR_APERTURE = "u_focusNearAperture";
    public static final String UNIFORM_FOCUS_FAR_APERTURE = "u_focusFarAperture";
    public static final String UNIFORM_SUBJECT_NEAR_INVERSE = "u_subjectNearInverse";
    public static final String UNIFORM_SUBJECT_FAR_INVERSE = "u_subjectFarInverse";
    public static final String UNIFORM_SCENE_NORMAL = "u_sceneNormal";
    public static final String UNIFORM_PREFILTER_FOCUS = "u_prefilterFocus";
    public static final String UNIFORM_PREFILTER_BLOOM = "u_prefilterBloom";
    public static final String UNIFORM_BLUR_DEPTH_OF_FIELD = "u_blurDepthOfField";
    public static final String UNIFORM_BLUR_BLOOM = "u_blurBloom";
    public static final String UNIFORM_GRAIN_TIME = "u_grainTime";

    // Screenshots — Screenshot_<date>_<time>.png, numbered on when two are taken in one second
    public static final String SCREENSHOT_NAME_PREFIX = "Screenshot_";
    public static final String SCREENSHOT_NAME_PATTERN = "yyyy-MM-dd_HH-mm-ss";
    public static final String SCREENSHOT_COPY_SEPARATOR = "_";
    public static final String SCREENSHOT_EXTENSION = ".png";
    public static final String SCREENSHOT_FORMAT = "png";
    public static final String[] UNIFORM_PHOTO_ROWS = { "u_photoRed", "u_photoGreen", "u_photoBlue" };
    public static final String UNIFORM_PHOTO_EXPOSURE = "u_photoExposure";
    public static final String UNIFORM_PHOTO_CONTRAST = "u_photoContrast";
    public static final String UNIFORM_PHOTO_SATURATION = "u_photoSaturation";
    public static final String UNIFORM_PHOTO_VIGNETTE = "u_photoVignette";
    public static final String UNIFORM_PHOTO_GRAIN = "u_photoGrain";
    public static final float GRAIN_TIME_PERIOD = 60f;

    // Auto Focus
    public static final float FOCUS_REACH = 256f;
    public static final float FOCUS_MIN_DISTANCE = 0.25f;
    public static final float FOCUS_INFINITY_INVERSE = 0f;
    public static final float FOCUS_RATE = 6f;
    public static final float FOCUS_SUBJECT_CENTER = 0.5f;
    public static final float FOCUS_FIRST_PERSON_NEAR_APERTURE = 0.5f;
    public static final float FOCUS_FIRST_PERSON_FAR_APERTURE = 1f;
    public static final float FOCUS_PORTRAIT_NEAR_APERTURE = 1f;
    public static final float FOCUS_PORTRAIT_FAR_APERTURE = 1f;
    public static final float FOCUS_THIRD_PERSON_NEAR_SHARE = 0.35f;
    public static final float FOCUS_SUBJECT_RADIUS_SHARE = 0.5f;
    public static final float FOCUS_SUBJECT_MARGIN = 0.25f;
    public static final float FOCUS_SUBJECT_NONE_INVERSE = -1f;

    // Load Menu
    public static final String MENU_LOAD = "MainMenu/Load";
    public static final String MENU_LOAD_CHARACTER_SLOT = "MainMenu/character_slot";
    public static final String MENU_LOAD_EMPTY_NOTICE = "MainMenu/character_list_empty";
    public static final String ELEMENT_CHARACTER_SLOT_LABEL = "character_label";
    public static final int ENTRY_CHARACTER_LIST = 0;

    // Songbook Menus — the Songbook lists the shipped songs and the player's, then a chosen song's parts
    public static final String MENU_SONGBOOK = "SongbookMenu/Songbook";
    public static final String MENU_SONGBOOK_SONG_ROW = "SongbookMenu/song_row";
    public static final String MENU_SONGBOOK_PART_ROW = "SongbookMenu/part_row";
    public static final String MENU_SONGBOOK_SECTION = "SongbookMenu/song_section";
    public static final String MENU_SONGBOOK_EMPTY_NOTICE = "SongbookMenu/song_list_empty";
    public static final String MENU_PLAYING = "SongbookMenu/Playing";
    public static final String MENU_PLAYING_NOTICE = "SongbookMenu/Notice";
    public static final String ELEMENT_SONGBOOK_SONG_ROW_LABEL = "song_row_label";
    public static final String ELEMENT_SONGBOOK_PART_ROW_LABEL = "part_row_label";
    public static final int ENTRY_SONGBOOK_LIST = 0;
    public static final int ENTRY_SONGBOOK_TITLE = 1;
    public static final int ENTRY_PLAYING_TITLE = 0;
    public static final int ENTRY_PLAYING_DETAIL = 1;
    public static final int ENTRY_PLAYING_HINT = 2;
    public static final int ENTRY_PLAYING_NOTICE = 0;

    // Songbook Text
    public static final String SONGBOOK_TITLE = "Songbook";
    public static final String SONGBOOK_SECTION_SONGS = "Songs";
    public static final String SONGBOOK_SECTION_USER_SONGS = "My Songs";
    public static final String SONGBOOK_SECTION_PARTS = "Parts";
    public static final String SONGBOOK_EMPTY_SONGS = "No songs";
    public static final String SONGBOOK_EMPTY_USER_SONGS = "Put .mid files in My Games/AdventureRPG/Songs";
    public static final String SONGBOOK_EMPTY_PARTS = "This song has no parts to play";
    public static final String SONGBOOK_PART_FORMAT = "Part %d";

    // Playing — the play mode HUD, and the notice a refused instrument shows
    public static final String PLAYING_DETAIL_FORMAT = "%s to %s, loudness %d";
    public static final String PLAYING_HINT_FORMAT = "%s Songbook   %s Leave";
    public static final String PLAYING_SONG_FORMAT = "%s Songbook   %s Leave   (playing a song)";
    public static final String PLAYING_NOTICE_RACE = "Your race can't play this.";
    public static final float PLAYING_NOTICE_SECONDS = 2.5f;

    // Pause Menu — and the warning shown before leaving the game where staying away may kill: its lines, how many
    // and how long each may run
    public static final String MENU_PAUSE = "PauseMenu/Pause";
    public static final String MENU_QUIT_WARNING = "PauseMenu/QuitWarning";
    public static final int ENTRY_QUIT_WARNING_LINE = 0;
    public static final int QUIT_WARNING_LINES = 4;
    public static final int QUIT_WARNING_LINE_LENGTH = 46;

    // Photo Mode — its panel, the row every option is stepped on, and what the panel's rows say
    public static final String MENU_PHOTO_MODE = "PhotoMode/PhotoMode";
    public static final String MENU_PHOTO_ROW = "PhotoMode/photo_row";
    public static final String MENU_PHOTO_FLY_HINT = "PhotoMode/PhotoFlyHint";
    public static final int ENTRY_PHOTO_FLY_HINT = 0;
    public static final String PHOTO_FORMAT_FLY_HINT =
            "Flying: move and look to frame the shot    %s: panel    %s: take a photo    %s: leave";
    public static final int ENTRY_PHOTO_ROWS = 0;
    public static final int ENTRY_PHOTO_HINT = 1;
    public static final String PHOTO_FORMAT_HINT = "%s or Fly Camera: move the camera    %s: photo    %s: leave";
    public static final String PHOTO_OPTION_FILTER = "Filter";
    public static final String PHOTO_OPTION_POSE = "Pose";
    public static final String PHOTO_OPTION_HIDE_PLAYER = "Hide Player";
    public static final String PHOTO_OPTION_FIELD_OF_VIEW = "Field of View";
    public static final String PHOTO_OPTION_EXPOSURE = "Exposure";
    public static final String PHOTO_OPTION_CONTRAST = "Contrast";
    public static final String PHOTO_OPTION_SATURATION = "Saturation";
    public static final String PHOTO_OPTION_VIGNETTE = "Vignette";
    public static final String PHOTO_OPTION_GRAIN = "Grain";
    public static final String PHOTO_VALUE_NO_POSE = "As Caught";
    public static final String PHOTO_POSE_WORD_SPLIT = "(?<=[a-z])(?=[A-Z])";
    public static final String PHOTO_POSE_WORD_SPACE = " ";

    // Discovery — how often the construct a player stands in is looked up, so walking into one discovers it
    public static final float DISCOVERY_CHECK_SECONDS = 0.5f;

    // HUD
    public static final String MENU_HUD_CROSSHAIR = "HUD/Crosshair";
    public static final String MENU_HUD_ACTIVATE = "HUD/Activate";
    public static final int ENTRY_HUD_ACTIVATE_KEY = 0;

    // Dialogue — the talk menu and its entry points, how near a resident must be faced to be spoken to, how many
    // lines each paper holds and how long a line may run, what the player is named on its paper, how the caret
    // blinks, and how long a talk's last words linger
    public static final String MENU_DIALOGUE = "Dialogue/Talk";
    public static final int ENTRY_DIALOGUE_SAID_NAME = 0;
    public static final int ENTRY_DIALOGUE_SAID = 1;
    public static final int ENTRY_DIALOGUE_HEARD_NAME = 4;
    public static final int ENTRY_DIALOGUE_HEARD = 5;
    public static final String DIALOGUE_CARET = "_";
    public static final float DIALOGUE_CARET_BLINK_SECONDS = 0.5f;
    public static final float DIALOGUE_END_SECONDS = 2f;
    public static final int DIALOGUE_HEARD_LINES = 3;
    public static final int DIALOGUE_LINE_LENGTH = 58;
    public static final String DIALOGUE_PLAYER_NAME = "You";
    public static final float DIALOGUE_REACH_BLOCKS = 3.5f;
    public static final int DIALOGUE_SAID_LINES = 3;
    public static final int DIALOGUE_TYPED_MAX_LENGTH = 96;

    // Dialogue Quick Replies — the lower paper's two columns of quick replies, the first column's entry point and
    // the next column's after it, the row injected for each line and its label, how many rows a column holds, the
    // flip tab's label and what it reads while the paper types and while it lists, and the colour of the line marked
    public static final int ENTRY_DIALOGUE_REPLIES = 8;
    public static final int ENTRY_DIALOGUE_FLIP_LABEL = 10;
    public static final String MENU_DIALOGUE_REPLY_ROW = "Dialogue/reply_row";
    public static final String ELEMENT_DIALOGUE_REPLY_LABEL = "reply_label";
    public static final int DIALOGUE_REPLY_ROWS = 3;
    public static final String DIALOGUE_FLIP_TO_REPLIES = "Replies";
    public static final String DIALOGUE_FLIP_TO_TYPING = "Type";
    public static final Color DIALOGUE_REPLY_MARKED_COLOR = new Color(0.463f, 0.086f, 0.071f, 1f);

    // Speech Bubbles — the bubble menu and its entry points, how many lines a bubble holds and how long each may
    // run, how finely a bubble is placed across the screen, how far off a speaker's bubble still shows, and how far
    // over its head it hangs
    public static final String MENU_SPEECH_BUBBLE = "Dialogue/Bubble";
    public static final int ENTRY_SPEECH_BUBBLE_ACROSS = 0;
    public static final int ENTRY_SPEECH_BUBBLE_UP = 1;
    public static final int ENTRY_SPEECH_BUBBLE_LINE = 2;
    public static final int SPEECH_BUBBLE_LINES = 2;
    public static final int SPEECH_BUBBLE_LINE_LENGTH = 30;
    public static final int SPEECH_BUBBLE_POSITION_STEPS = 1000;
    public static final float SPEECH_BUBBLE_RANGE_BLOCKS = 24f;
    public static final float SPEECH_BUBBLE_HEAD_LIFT_BLOCKS = 0.3f;

    // Character Creator Menus
    public static final String MENU_CREATOR = "CharacterCreator/Creator";
    public static final String MENU_CREATOR_TAB = "CharacterCreator/creator_tab";
    public static final String MENU_CREATOR_SECTION_HEADER = "CharacterCreator/section_header";
    public static final String MENU_CREATOR_FEATURE_ROW = "CharacterCreator/feature_row";
    public static final String MENU_CREATOR_STYLE_ROW = "CharacterCreator/style_row";
    public static final String MENU_CREATOR_VARIANT_ROW = "CharacterCreator/variant_row";
    public static final String MENU_CREATOR_SWATCH_ROW = "CharacterCreator/swatch_row";
    public static final String MENU_CREATOR_SWATCH = "CharacterCreator/swatch";
    public static final String MENU_CREATOR_SLIDER_ROW = "CharacterCreator/slider_row";
    public static final String MENU_CREATOR_ATTRIBUTE_ROW = "CharacterCreator/attribute_row";
    public static final String MENU_CREATOR_PROFESSION_ROW = "CharacterCreator/profession_row";
    public static final String MENU_CREATOR_GENDER_ROW = "CharacterCreator/gender_row";
    public static final String MENU_CREATOR_RACE_ROW = "CharacterCreator/race_row";
    public static final String MENU_CREATOR_DETAIL_LINE = "CharacterCreator/detail_line";
    public static final String MENU_CREATOR_STAT_ROW = "CharacterCreator/stat_row";

    // Character Creator Entry Points
    public static final int ENTRY_CREATOR_TABS = 0;
    public static final int ENTRY_CREATOR_OPTIONS = 1;
    public static final int ENTRY_CREATOR_STATS = 2;
    public static final int ENTRY_CREATOR_NAME = 3;
    public static final int ENTRY_CREATOR_STATUS = 4;

    // Character Creator Elements
    public static final String ELEMENT_CREATOR_TAB_LABEL = "tab_label";
    public static final String ELEMENT_CREATOR_ROW_LABEL = "row_label";
    public static final String ELEMENT_CREATOR_ROW_VALUE = "row_value";
    public static final String ELEMENT_CREATOR_ROW_PREVIOUS = "row_previous";
    public static final String ELEMENT_CREATOR_ROW_NEXT = "row_next";
    public static final String ELEMENT_CREATOR_SWATCH_RING = "swatch_ring";
    public static final String ELEMENT_CREATOR_SLIDER_TRACK = "slider_track";
    public static final String ELEMENT_CREATOR_SLIDER_KNOB = "slider_knob";
    public static final String ELEMENT_CREATOR_SLIDER_LABEL = "slider_label";
    public static final String ELEMENT_CREATOR_SLIDER_VALUE = "slider_value";
    public static final String ELEMENT_CREATOR_STAT_NAME = "stat_name";
    public static final String ELEMENT_CREATOR_STAT_VALUE = "stat_value";

    // Character Creator Tabs
    public static final String CREATOR_TAB_ATTRIBUTES = "Attributes";
    public static final String CREATOR_TAB_PROFESSION = "Profession";

    // Character Creator Sections
    public static final String CREATOR_SECTION_PROFESSION = "Start Out As";
    public static final String CREATOR_FORMAT_POINTS = "Points to spend: %d  -  at most %d in each";
    public static final String CREATOR_FORMAT_STAT_BONUS = "%s  %+.0f%%";
    public static final String CREATOR_FORMAT_TRADE_LEARNING = "Learns %s  x%.2f";
    public static final String CREATOR_FORMAT_STARTING_TRADE = "Starts with %s  %.0f";
    public static final String CREATOR_FEATURE_NONE = "None";
    public static final String CREATOR_VARIANT_SUFFIX = " Style";
    public static final String CREATOR_FEATURE_PATH_SEPARATOR = "/";
    public static final String CREATOR_WORD_BOUNDARY_PATTERN = "(?<=[a-z])(?=[A-Z])";
    public static final String CREATOR_WORD_SEPARATOR = " ";
    public static final int CREATOR_SWATCHES_PER_ROW = 6;
    public static final String CREATOR_ARGUMENT_SEPARATOR = ":";
    public static final float CREATOR_COLOR_MATCH_EPSILON = 0.002f;

    // Character Creator Sliders
    public static final String CREATOR_SLIDER_HEIGHT = "Height";
    public static final String CREATOR_SLIDER_BUILD = "Weight";
    public static final String CREATOR_SLIDER_HEAD_WIDTH = "Width";
    public static final String CREATOR_SLIDER_HEAD_HEIGHT = "Length";
    public static final String CREATOR_SLIDER_HEAD_DEPTH = "Depth";
    public static final String CREATOR_FORMAT_HEIGHT = "%.2f m";
    public static final String CREATOR_FORMAT_WEIGHT = "%.0f kg";
    public static final String CREATOR_FORMAT_PERCENT = "%.0f%%";
    public static final String CREATOR_FORMAT_DEGREES = "%.0f°";
    public static final float CREATOR_HUE_DEGREES = 360f;
    public static final String CREATOR_SLIDER_HUE = "Hue";
    public static final String CREATOR_SLIDER_SATURATION = "Saturation";
    public static final String CREATOR_SLIDER_BRIGHTNESS = "Brightness";
    public static final float CREATOR_HEAD_PROPORTION_MIN = 0.85f;
    public static final float CREATOR_HEAD_PROPORTION_MAX = 1.15f;

    // Character Creator — shapes and details: a shape's name splits into words at its separators; each detail's label
    // and range follow SkinnedDetail order
    public static final String CREATOR_SHAPE_NAME_SEPARATOR = "_";
    public static final String[] CREATOR_DETAIL_LABELS = {
            "Iris Size", "Pupil Size", "Shine", "Lips", "Blush", "Freckles", "Eyeliner", "Blemishes",
            "Brow Thickness", "Nipples", "Chest Hair", "Stomach Hair", "Pubic Hair", "Underarm Hair", "Arm Hair",
            "Leg Hair", "Eyeshadow" };
    public static final float[] CREATOR_DETAIL_MIN = { 0.75f, 0.6f, 0f, 0f, 0f, 0f, 0f, 0f, 0f, 0f, 0f, 0f, 0f, 0f,
            0f, 0f, 0f };
    public static final float[] CREATOR_DETAIL_MAX = { 1.3f, 1.4f, 1f, 1f, 1f, 1f, 1f, 1f, 1f, 1f, 1f, 1f, 1f, 1f,
            1f, 1f, 1f };

    // Character Creator — the sliders under every color's swatches
    public static final CreatorSlider[] CREATOR_COLOR_SLIDERS = {
            CreatorSlider.COLOR_HUE, CreatorSlider.COLOR_SATURATION, CreatorSlider.COLOR_BRIGHTNESS };
    public static final float CREATOR_PERCENT_SCALE = 100f;

    // Character Creator Name
    public static final int CREATOR_NAME_MAX_LENGTH = 24;
    public static final String CREATOR_NAME_CARET = "|";
    public static final float CREATOR_CARET_BLINK_SECONDS = 0.5f;
    public static final String CREATOR_STATUS_NAME_EMPTY = "Give your character a name";
    public static final String CREATOR_STATUS_NAME_TAKEN = "That name is already taken";

    // Character Creator Preview
    public static final float CREATOR_ROTATE_DEGREES_PER_PIXEL = 0.6f;

    // Character Creator Colors
    public static final Color CREATOR_TAB_ACTIVE_COLOR = new Color(1f, 1f, 1f, 1f);
    public static final Color CREATOR_TAB_ACTIVE_LABEL_COLOR = new Color(0.463f, 0.086f, 0.071f, 1f);
    public static final Color CREATOR_SWATCH_SELECTED_COLOR = new Color(1f, 0.84f, 0.42f, 1f);
    public static final Color CREATOR_SWATCH_UNSELECTED_COLOR = new Color(1f, 1f, 1f, 0f);

    // Settings Menus
    public static final String MENU_SETTINGS = "Settings/Settings";
    public static final String MENU_SETTINGS_TAB = "Settings/settings_tab";
    public static final String MENU_SETTINGS_SECTION_HEADER = "Settings/section_header";
    public static final String MENU_SETTINGS_OPTION_ROW = "Settings/option_row";
    public static final String MENU_SETTINGS_SLIDER_ROW = "Settings/slider_row";
    public static final String MENU_SETTINGS_BINDING_ROW = "Settings/binding_row";
    public static final String MENU_SETTINGS_ACTION_ROW = "Settings/action_row";
    public static final String MENU_SETTINGS_NOTE = "Settings/settings_note";
    public static final String MENU_SETTINGS_PLACEHOLDER = "Settings/placeholder_note";
    public static final String MENU_SETTINGS_REPLY_HEADER = "Settings/reply_header";
    public static final String MENU_SETTINGS_REPLY_ROW = "Settings/reply_row";
    public static final String MENU_SETTINGS_REPLY_ADD = "Settings/reply_add";
    public static final String MENU_SETTINGS_REPLY_RESTORE = "Settings/reply_restore";

    // Settings Entry Points
    public static final int ENTRY_SETTINGS_TABS = 0;
    public static final int ENTRY_SETTINGS_OPTIONS = 1;

    // Settings Elements
    public static final String ELEMENT_SETTINGS_TAB_LABEL = "tab_label";
    public static final String ELEMENT_SETTINGS_ROW_LABEL = "row_label";
    public static final String ELEMENT_SETTINGS_ROW_VALUE = "row_value";
    public static final String ELEMENT_SETTINGS_ROW_PREVIOUS = "row_previous";
    public static final String ELEMENT_SETTINGS_ROW_NEXT = "row_next";
    public static final String ELEMENT_SETTINGS_SLIDER_TRACK = "slider_track";
    public static final String ELEMENT_SETTINGS_SLIDER_KNOB = "slider_knob";
    public static final String ELEMENT_SETTINGS_SLIDER_LABEL = "slider_label";
    public static final String ELEMENT_SETTINGS_SLIDER_VALUE = "slider_value";
    public static final String ELEMENT_SETTINGS_BINDING_LABEL = "binding_label";
    public static final String ELEMENT_SETTINGS_BINDING_VALUE = "binding_value";
    public static final String ELEMENT_SETTINGS_ACTION_LABEL = "action_label";
    public static final String ELEMENT_SETTINGS_PLACEHOLDER_TITLE = "placeholder_title";
    public static final String ELEMENT_SETTINGS_PLACEHOLDER_SUBTITLE = "placeholder_subtitle";
    public static final String ELEMENT_SETTINGS_PLACEHOLDER_TEXT = "placeholder_text";
    public static final String ELEMENT_SETTINGS_REPLY_HEADER_LABEL = "reply_header_label";
    public static final String ELEMENT_SETTINGS_REPLY_WORDS = "reply_words";
    public static final String ELEMENT_SETTINGS_REPLY_WORDS_LABEL = "reply_words_label";
    public static final String ELEMENT_SETTINGS_REPLY_TURN = "reply_turn";
    public static final String ELEMENT_SETTINGS_REPLY_TURN_LABEL = "reply_turn_label";
    public static final String ELEMENT_SETTINGS_REPLY_ACTION_LABEL = "reply_action_label";

    // Settings Tabs
    public static final String SETTINGS_TAB_DISPLAY = "Display";
    public static final String SETTINGS_TAB_GRAPHICS = "Graphics";
    public static final String SETTINGS_TAB_MAIN_MENU = "Main Menu";
    public static final String SETTINGS_TAB_CONTROLS = "Controls";
    public static final String SETTINGS_TAB_AUDIO = "Audio";
    public static final String SETTINGS_TAB_GAMEPLAY = "Gameplay";
    public static final String SETTINGS_TAB_TALK = "Talk";
    public static final String SETTINGS_TAB_ACCESSIBILITY = "Accessibility";
    public static final String SETTINGS_PLACEHOLDER_ACCESSIBILITY = "Text size and color options will be set here.";
    public static final String SETTINGS_PLACEHOLDER_COMING_SOON = "Coming soon";
    public static final String SETTINGS_PLACEHOLDER_GAME_WINDOW_ONLY = "Game window only";
    public static final String SETTINGS_PLACEHOLDER_DISPLAY_UNAVAILABLE = "Display settings change in the game window.";
    public static final String SETTINGS_PLACEHOLDER_GAME_ONLY = "In the game";
    public static final String SETTINGS_PLACEHOLDER_TALK_UNAVAILABLE = "Quick replies are set in the game's Settings.";

    // Settings Sections
    public static final String SETTINGS_SECTION_WINDOW = "Window";
    public static final String SETTINGS_SECTION_INTERFACE = "Interface";
    public static final String SETTINGS_SECTION_VIEW = "View";
    public static final String SETTINGS_SECTION_WORLD = "World";
    public static final String SETTINGS_SECTION_MENU_WORLD = "World Behind the Menu";
    public static final String SETTINGS_SECTION_MOUSE = "Mouse";
    public static final String SETTINGS_SECTION_VOLUME = "Volume";
    public static final String SETTINGS_SECTION_MOVEMENT = "Movement";
    public static final String SETTINGS_SECTION_ACTIONS = "Actions";
    public static final String SETTINGS_SECTION_MUSIC = "Music";
    public static final String SETTINGS_SECTION_OUTLINES = "Outlines";
    public static final String SETTINGS_SECTION_DEPTH_OF_FIELD = "Depth of Field";
    public static final String SETTINGS_SECTION_IMAGE = "Image";
    public static final String SETTINGS_SECTION_COLOR = "Color";
    public static final String SETTINGS_SECTION_LENS = "Lens";
    public static final String SETTINGS_SECTION_CAMERA = "Camera";
    public static final String SETTINGS_SECTION_TALK = "Talk";
    public static final String SETTINGS_SECTION_QUICK_REPLIES = "Quick Replies";
    public static final String SETTINGS_NOTE_WORLD_APPLY = "World changes apply when you leave Settings";
    public static final String SETTINGS_NOTE_MACRO_TERRAIN = "Distant terrain fills the view beyond Distance";
    public static final String SETTINGS_NOTE_MENU_WORLD = "Only the main menu's world, never play's";
    public static final String SETTINGS_NOTE_AUTO_FOCUS = "Focus follows whatever you look at";
    public static final String SETTINGS_NOTE_THIRD_PERSON_FOCUS = "Your character always stays sharp in third person";
    public static final String SETTINGS_NOTE_HEAD_BOB = "Head bob follows your stride in first person";
    public static final String SETTINGS_NOTE_QUICK_REPLIES = "Lines the talk board offers in place of typing";
    public static final String SETTINGS_NOTE_QUICK_REPLY_WORDS = "Click a line to rewrite it; clear it to restore it";

    // Settings Options
    public static final String SETTINGS_OPTION_FULLSCREEN = "Fullscreen";
    public static final String SETTINGS_OPTION_VSYNC = "VSync";
    public static final String SETTINGS_OPTION_FIELD_OF_VIEW = "Field of View";
    public static final String SETTINGS_OPTION_RENDER_DISTANCE = "Distance";
    public static final String SETTINGS_OPTION_TERRAIN_DETAIL = "Detail";
    public static final String SETTINGS_OPTION_TREE_DETAIL = "Tree Detail";
    public static final String SETTINGS_OPTION_TREE_MODEL_DISTANCE = "Tree Model Distance";
    public static final String SETTINGS_OPTION_TREE_SHARED_LEVEL = "Shared Tree LOD";
    public static final String SETTINGS_OPTION_CHARACTER_DETAIL = "Character Detail";
    public static final String SETTINGS_OPTION_MACRO_TERRAIN = "Distant Terrain";
    public static final String SETTINGS_OPTION_CHUNK_STREAMING = "Chunks";
    public static final String SETTINGS_OPTION_OUTLINES = "Outlines";
    public static final String SETTINGS_OPTION_OUTLINE_THICKNESS = "Thickness";
    public static final String SETTINGS_OPTION_MIN_TEXT_SIZE = "Minimum Text Size";
    public static final String SETTINGS_OPTION_ANTI_ALIASING = "Anti-Aliasing";
    public static final String SETTINGS_OPTION_TEXTURE_QUALITY = "Texture Quality";
    public static final String SETTINGS_OPTION_TEXTURE_ANISOTROPY = "Anisotropic Filtering";
    public static final String SETTINGS_OPTION_DEPTH_OF_FIELD = "Depth of Field";
    public static final String SETTINGS_OPTION_DEPTH_OF_FIELD_THIRD_PERSON = "Third Person";
    public static final String SETTINGS_OPTION_BLOOM = "Bloom";
    public static final String SETTINGS_OPTION_CAMERA_SHAKE = "Camera Shake";
    public static final String SETTINGS_OPTION_HEAD_BOB = "Head Bob";
    public static final String SETTINGS_SLIDER_MOUSE_SENSITIVITY = "Sensitivity";
    public static final String SETTINGS_SLIDER_OUTLINE_STRENGTH = "Strength";
    public static final String SETTINGS_SLIDER_DEPTH_OF_FIELD_STRENGTH = "Strength";
    public static final String SETTINGS_SLIDER_DEPTH_OF_FIELD_BLUR = "Blur Size";
    public static final String SETTINGS_SLIDER_DEPTH_OF_FIELD_THIRD_PERSON_STRENGTH = "Third Person Strength";
    public static final String SETTINGS_SLIDER_BLOOM_INTENSITY = "Bloom Intensity";
    public static final String SETTINGS_SLIDER_BRIGHTNESS = "Brightness";
    public static final String SETTINGS_SLIDER_CONTRAST = "Contrast";
    public static final String SETTINGS_SLIDER_SATURATION = "Saturation";
    public static final String SETTINGS_SLIDER_VIGNETTE = "Vignette";
    public static final String SETTINGS_SLIDER_CHROMATIC_ABERRATION = "Chromatic Aberration";
    public static final String SETTINGS_SLIDER_FILM_GRAIN = "Film Grain";
    public static final String SETTINGS_SLIDER_CAMERA_SHAKE_INTENSITY = "Shake Intensity";
    public static final String SETTINGS_SLIDER_MASTER_VOLUME = "Master";
    public static final String SETTINGS_SLIDER_MUSIC_VOLUME = "Music";
    public static final String SETTINGS_SLIDER_EFFECT_VOLUME = "Effects";
    public static final String SETTINGS_SLIDER_AMBIENT_VOLUME = "Ambience";
    public static final String SETTINGS_SLIDER_INTERFACE_VOLUME = "Interface";
    public static final String SETTINGS_SLIDER_VOICE_VOLUME = "Voices";
    public static final String SETTINGS_VALUE_ON = "On";
    public static final String SETTINGS_VALUE_OFF = "Off";
    public static final String SETTINGS_FORMAT_BLOCKS = "%d blocks";
    public static final String SETTINGS_FORMAT_CHUNKS = "%d chunks";
    public static final String SETTINGS_FORMAT_LEVEL = "Level %d";
    public static final String SETTINGS_FORMAT_FIELD_OF_VIEW = "%.0f";
    public static final String SETTINGS_FORMAT_SENSITIVITY = "%.2f";
    public static final String SETTINGS_FORMAT_PIXELS = "%d px";
    public static final String SETTINGS_FORMAT_ANISOTROPY = "%dx";
    public static final String[] SETTINGS_TEXTURE_QUALITY_VALUES = { "Low", "Medium", "High" };
    public static final String SETTINGS_FORMAT_PERCENT = "%.0f%%";
    public static final int SETTINGS_OUTLINE_THICKNESS_STEP = 1;
    public static final int SETTINGS_MIN_TEXT_SIZE_STEP = 1;
    public static final int SETTINGS_RENDER_DISTANCE_STEP = 8;
    public static final int SETTINGS_RENDER_DISTANCE_PER_RADIUS = 2;
    public static final int SETTINGS_TERRAIN_DETAIL_STEP = 8;
    public static final int SETTINGS_TREE_DETAIL_STEP = 1;
    public static final int SETTINGS_TREE_MODEL_DISTANCE_STEP = 250;
    public static final int SETTINGS_TREE_SHARED_LEVEL_STEP = 1;
    public static final int SETTINGS_CHARACTER_DETAIL_STEP = 2;
    public static final float SETTINGS_FIELD_OF_VIEW_STEP = 5f;
    public static final float SETTINGS_SLIDER_PERCENT_SCALE = 100f;

    // Settings Bindings
    public static final String SETTINGS_BINDING_MOVE_FORWARD = "Move Forward";
    public static final String SETTINGS_BINDING_MOVE_BACK = "Move Back";
    public static final String SETTINGS_BINDING_MOVE_LEFT = "Move Left";
    public static final String SETTINGS_BINDING_MOVE_RIGHT = "Move Right";
    public static final String SETTINGS_BINDING_JUMP = "Jump";
    public static final String SETTINGS_BINDING_WALK = "Walk";
    public static final String SETTINGS_BINDING_SPRINT = "Sprint / Aim";
    public static final String SETTINGS_BINDING_ACTIVATE = "Activate / Place";
    public static final String SETTINGS_BINDING_BLOCK = "Block";
    public static final String SETTINGS_BINDING_INVENTORY = "Inventory";
    public static final String SETTINGS_BINDING_SCREENSHOT = "Screenshot";
    public static final String SETTINGS_BINDING_PHOTO_PANEL = "Photo Mode Panel";
    public static final String SETTINGS_BINDING_ROTATE_ITEM = "Rotate Item";
    public static final String SETTINGS_BINDING_TURN_LEFT = "Turn Left";
    public static final String SETTINGS_BINDING_TURN_RIGHT = "Turn Right";
    public static final String SETTINGS_BINDING_CYCLE_PREVIOUS = "Previous Option";
    public static final String SETTINGS_BINDING_CYCLE_NEXT = "Next Option";
    public static final String SETTINGS_BINDING_LEVEL_UP = "Level Up";
    public static final String SETTINGS_BINDING_LEVEL_DOWN = "Level Down";
    public static final String SETTINGS_BINDING_PLAY_INSTRUMENT = "Play Instrument";
    public static final String SETTINGS_BINDING_SONGBOOK = "Songbook";
    public static final String SETTINGS_BINDING_LEAVE_INSTRUMENT = "Leave";
    public static final String SETTINGS_BINDING_NOTE_C = "Note C";
    public static final String SETTINGS_BINDING_NOTE_C_SHARP = "Note C#";
    public static final String SETTINGS_BINDING_NOTE_D = "Note D";
    public static final String SETTINGS_BINDING_NOTE_D_SHARP = "Note D#";
    public static final String SETTINGS_BINDING_NOTE_E = "Note E";
    public static final String SETTINGS_BINDING_NOTE_F = "Note F";
    public static final String SETTINGS_BINDING_NOTE_F_SHARP = "Note F#";
    public static final String SETTINGS_BINDING_NOTE_G = "Note G";
    public static final String SETTINGS_BINDING_NOTE_G_SHARP = "Note G#";
    public static final String SETTINGS_BINDING_NOTE_A = "Note A";
    public static final String SETTINGS_BINDING_NOTE_A_SHARP = "Note A#";
    public static final String SETTINGS_BINDING_NOTE_B = "Note B";
    public static final String SETTINGS_BINDING_NOTE_HIGH_C = "Note High C";
    public static final String SETTINGS_BINDING_OCTAVE_DOWN = "Octave Down";
    public static final String SETTINGS_BINDING_OCTAVE_UP = "Octave Up";
    public static final String SETTINGS_BINDING_SOFTER = "Softer";
    public static final String SETTINGS_BINDING_LOUDER = "Louder";
    public static final String SETTINGS_BINDING_CAPTURE_PROMPT = "Press a key";
    public static final String SETTINGS_ACTION_RESET_BINDINGS = "Reset Controls";
    public static final String SETTINGS_BINDING_TALK_UP = "Reply Up";
    public static final String SETTINGS_BINDING_TALK_DOWN = "Reply Down";
    public static final String SETTINGS_BINDING_TALK_LEFT = "Reply Left";
    public static final String SETTINGS_BINDING_TALK_RIGHT = "Reply Right";
    public static final String SETTINGS_BINDING_TALK_SAY = "Say Reply";

    // Settings Quick Replies — the Talk tab's actions, how a section's header reads and the marks of a section
    // folded open or shut, what the opening and any turn are called and how an intent's occasion is, the stop an
    // intent's description ends with, and the colours of a line turned off and of one being written
    public static final String SETTINGS_ACTION_ADD_REPLY = "Add a Line";
    public static final String SETTINGS_ACTION_RESTORE_REPLIES = "Restore Every Line";
    public static final String SETTINGS_FORMAT_REPLY_HEADER = "%s  %s (%d)";
    public static final String SETTINGS_REPLY_FOLD_OPEN = "-";
    public static final String SETTINGS_REPLY_FOLD_SHUT = "+";
    public static final String SETTINGS_REPLY_OPENING = "Opening a Talk";
    public static final String SETTINGS_REPLY_ANY = "Any Time";
    public static final String SETTINGS_FORMAT_REPLY_AFTER = "After: %s";
    public static final String SETTINGS_REPLY_DESCRIPTION_STOP = ".";
    public static final Color SETTINGS_REPLY_OFF_COLOR = new Color(0.24f, 0.15f, 0.08f, 0.4f);
    public static final Color SETTINGS_REPLY_WRITING_COLOR = new Color(0.463f, 0.086f, 0.071f, 1f);

    // Settings Binding Scopes — where a binding is read; bindings sharing one never share a key
    public static final int SETTINGS_SCOPE_WORLD = 1;
    public static final int SETTINGS_SCOPE_MUSIC = 1 << 1;
    public static final int SETTINGS_SCOPE_TALK = 1 << 2;

    // Settings Colors
    public static final Color SETTINGS_TAB_ACTIVE_COLOR = new Color(1f, 1f, 1f, 1f);
    public static final Color SETTINGS_TAB_ACTIVE_LABEL_COLOR = new Color(0.463f, 0.086f, 0.071f, 1f);
    public static final Color SETTINGS_BINDING_CAPTURE_COLOR = new Color(1f, 0.84f, 0.42f, 1f);

    // Inventory Menus
    public static final String MENU_INVENTORY_SCENE = "Inventory/Scene";
    public static final String MENU_INVENTORY_EQUIPMENT = "Inventory/Equipment";
    public static final String MENU_INVENTORY_BAG = "Inventory/Bag";
    public static final String MENU_INVENTORY_BAG_LIST = "Inventory/BagList";
    public static final String MENU_INVENTORY_CHEST = "Inventory/Chest";
    public static final String MENU_INVENTORY_CHEST_LIST = "Inventory/ChestList";
    public static final String MENU_INVENTORY_EQUIPMENT_SLOT = "Inventory/equipment_slot";
    public static final String MENU_INVENTORY_RING_SLOT = "Inventory/ring_slot";
    public static final String MENU_INVENTORY_LIST_HEADER = "Inventory/list_header";
    public static final String MENU_INVENTORY_LIST_ROW = "Inventory/list_row";
    public static final String MENU_INVENTORY_LIST_EMPTY = "Inventory/list_empty";
    public static final String MENU_INVENTORY_STAT_HEADER = "Inventory/stat_header";
    public static final String MENU_INVENTORY_STAT_ROW = "Inventory/stat_row";
    public static final String MENU_INVENTORY_DETAIL_TITLE = "Inventory/detail_title";
    public static final String MENU_INVENTORY_DETAIL_LINE = "Inventory/detail_line";

    // Inventory Entry Points — Equipment
    public static final int ENTRY_INVENTORY_BACKPACK_SLOT = 0;
    public static final int ENTRY_INVENTORY_SLOT_COLUMN_A = 1;
    public static final int ENTRY_INVENTORY_SLOT_COLUMN_B = 2;
    public static final int ENTRY_INVENTORY_RING_ROW_A = 3;
    public static final int ENTRY_INVENTORY_STATS = 4;
    public static final int ENTRY_INVENTORY_DETAILS = 5;
    public static final int ENTRY_INVENTORY_PREVIEW = 6;
    public static final int ENTRY_INVENTORY_CLOSE_HINT = 7;
    public static final int ENTRY_INVENTORY_RING_ROW_B = 8;

    // Inventory Entry Points — Container panels, shared by the bag's and the chest's
    public static final int ENTRY_CONTAINER_TITLE = 0;
    public static final int ENTRY_CONTAINER_WEIGHT = 1;
    public static final int ENTRY_CONTAINER_TOGGLE_LABEL = 2;
    public static final int ENTRY_CONTAINER_HINT = 3;
    public static final int ENTRY_CONTAINER_AREA = 4;

    // Inventory Entry Points — Lists, shared by the bag's and the chest's
    public static final int ENTRY_LIST_TITLE = 0;
    public static final int ENTRY_LIST_WEIGHT = 1;
    public static final int ENTRY_LIST_ROWS = 2;
    public static final int ENTRY_LIST_TOGGLE_LABEL = 3;

    // Inventory Elements
    public static final String ELEMENT_INVENTORY_SLOT_LABEL = "slot_label";
    public static final String ELEMENT_INVENTORY_SLOT_EYE = "slot_eye";
    public static final String ELEMENT_INVENTORY_EYE_OPEN = "eye_open";
    public static final String ELEMENT_INVENTORY_EYE_CLOSED = "eye_closed";
    public static final String ELEMENT_INVENTORY_ROW_NAME = "row_name";
    public static final String ELEMENT_INVENTORY_ROW_WEIGHT = "row_weight";
    public static final String ELEMENT_INVENTORY_STAT_NAME = "stat_name";
    public static final String ELEMENT_INVENTORY_STAT_VALUE = "stat_value";

    // Inventory Slot Titles
    public static final String INVENTORY_SLOT_BACKPACK = "Pack";
    public static final String INVENTORY_SLOT_HEAD = "Head";
    public static final String INVENTORY_SLOT_CLOAK = "Cloak";
    public static final String INVENTORY_SLOT_CHEST = "Chest";
    public static final String INVENTORY_SLOT_SHIRT = "Shirt";
    public static final String INVENTORY_SLOT_BELT = "Belt";
    public static final String INVENTORY_SLOT_PANTS = "Pants";
    public static final String INVENTORY_SLOT_RIGHT_SHOULDER = "R. Shoulder";
    public static final String INVENTORY_SLOT_LEFT_SHOULDER = "L. Shoulder";
    public static final String INVENTORY_SLOT_RIGHT_ARM = "R. Arm";
    public static final String INVENTORY_SLOT_LEFT_ARM = "L. Arm";
    public static final String INVENTORY_SLOT_RIGHT_GLOVE = "R. Glove";
    public static final String INVENTORY_SLOT_LEFT_GLOVE = "L. Glove";
    public static final String INVENTORY_SLOT_RIGHT_LEG = "R. Leg";
    public static final String INVENTORY_SLOT_LEFT_LEG = "L. Leg";
    public static final String INVENTORY_SLOT_RIGHT_FOOT = "R. Boot";
    public static final String INVENTORY_SLOT_LEFT_FOOT = "L. Boot";
    public static final String INVENTORY_SLOT_MAIN_HAND = "Main Hand";
    public static final String INVENTORY_SLOT_OFF_HAND = "Off Hand";
    public static final String INVENTORY_SLOT_RING = "Ring";

    // Inventory Text
    public static final String INVENTORY_ARGUMENT_SEPARATOR = ":";
    public static final String INVENTORY_FORMAT_WEIGHT = "%.1f kg";
    public static final String INVENTORY_FORMAT_STACK_NAME = "%s  x%d";
    public static final String INVENTORY_FORMAT_HOLDING = "Holding %.1f kg";
    public static final String INVENTORY_FORMAT_LOAD = "%.1f / %.0f kg";
    public static final String INVENTORY_FORMAT_STAT = "%.0f";
    public static final String INVENTORY_FORMAT_STAT_BONUS = "%.0f (%+.0f)";
    public static final String INVENTORY_FORMAT_ITEM_STAT = "%s  %s";
    public static final String INVENTORY_FORMAT_ITEM_BONUS = "%s  %s  (rolled)";
    public static final String INVENTORY_FORMAT_ITEM_TIER = "%s tier";
    public static final String INVENTORY_FORMAT_ITEM_LEVEL = "Level %d";
    public static final String INVENTORY_FORMAT_ITEM_LEVEL_LOCKED = "Level %d  -  wield at level %d";
    public static final String INVENTORY_FORMAT_ITEM_CONDITION = "Condition %.0f%%  -  %s";
    public static final String INVENTORY_FORMAT_ITEM_SKILL = "Trains %s";
    public static final String INVENTORY_FORMAT_ITEM_KIND = "%s  -  %s";
    public static final String INVENTORY_FORMAT_ITEM_SPACE = "Holds %d x %d x %d";
    public static final String INVENTORY_FORMAT_ITEM_SIZE = "Size %d x %d x %d";
    public static final String INVENTORY_FORMAT_ITEM_WEIGHT = "Weight %.1f kg";
    public static final String INVENTORY_FORMAT_ITEM_STACK = "Stack %d / %d";
    public static final String INVENTORY_FORMAT_ITEM_TOOL = "%s  -  tier %d";
    public static final String INVENTORY_TEXT_NONE = "";
    public static final String INVENTORY_FORMAT_CLOSE_HINT = "%s or %s to close";
    public static final String INVENTORY_FORMAT_CHEST_HINT = "Drag beside it to tilt and turn it  -  scroll to zoom"
            + "  -  %s, %s or %s to close";
    public static final String INVENTORY_FORMAT_VIEW_HINT = "Drag items to move them  -  %s turns a held item"
            + "  -  drag beside the bag to tilt and turn it  -  scroll to zoom";
    public static final String INVENTORY_TEXT_TWO_HANDED = "Two-handed";
    public static final String INVENTORY_TEXT_NO_SELECTION = "Point at an item to see it.";
    public static final String INVENTORY_TEXT_SHOW_LIST = "Show List";
    public static final String INVENTORY_TEXT_HIDE_LIST = "Hide List";
    public static final String INVENTORY_STAT_SECTION_CHARACTER = "Character";
    public static final String INVENTORY_STAT_SECTION_ATTRIBUTES = "Attributes";
    public static final String INVENTORY_STAT_SECTION_COMBAT = "Stats";
    public static final String INVENTORY_STAT_LEVEL = "Level";
    public static final String INVENTORY_STAT_EXPERIENCE = "Experience";
    public static final String INVENTORY_STAT_PROFESSION = "Profession";
    public static final String INVENTORY_STAT_UNSPENT = "Points to Spend";
    public static final String INVENTORY_STAT_SECTION_LOAD = "Load";
    public static final String INVENTORY_STAT_CARRIED = "Carried";
    public static final String INVENTORY_STAT_ITEMS_WORN = "Items Worn";

    // Character Sheet Menus
    public static final String MENU_CHARACTER = "Character/Sheet";
    public static final String MENU_CHARACTER_TAB = "Character/sheet_tab";
    public static final String MENU_CHARACTER_SECTION_HEADER = "Character/section_header";
    public static final String MENU_CHARACTER_SUMMARY_ROW = "Character/summary_row";
    public static final String MENU_CHARACTER_VALUE_ROW = "Character/value_row";
    public static final String MENU_CHARACTER_ATTRIBUTE_ROW = "Character/attribute_row";
    public static final String MENU_CHARACTER_PROFESSION_ROW = "Character/profession_row";

    // Character Sheet Entry Points
    public static final int ENTRY_CHARACTER_TABS = 0;
    public static final int ENTRY_CHARACTER_OPTIONS = 1;
    public static final int ENTRY_CHARACTER_SUMMARY = 2;
    public static final int ENTRY_CHARACTER_NOTICE = 3;

    // Character Sheet Elements
    public static final String ELEMENT_CHARACTER_TAB_LABEL = "tab_label";
    public static final String ELEMENT_CHARACTER_ROW_NAME = "row_name";
    public static final String ELEMENT_CHARACTER_ROW_VALUE = "row_value";
    public static final String ELEMENT_CHARACTER_ROW_NOTE = "row_note";
    public static final String ELEMENT_CHARACTER_ROW_LOWER = "row_lower";
    public static final String ELEMENT_CHARACTER_ROW_RAISE = "row_raise";

    // Character Sheet Text
    public static final String CHARACTER_TAB_ATTRIBUTES = "Attributes";
    public static final String CHARACTER_TAB_TRADES = "Trades";
    public static final String CHARACTER_TAB_SKILLS = "Skills";
    public static final String CHARACTER_TAB_PROFESSION = "Profession";
    public static final String CHARACTER_SECTION_STATS = "Stats";
    public static final String CHARACTER_SECTION_SKILLS = "Skills";
    public static final String CHARACTER_SUMMARY_LEVEL = "Level";
    public static final String CHARACTER_SUMMARY_EXPERIENCE = "Experience";
    public static final String CHARACTER_SUMMARY_PROFESSION = "Profession";
    public static final String CHARACTER_SUMMARY_GENDER = "Gender";
    public static final String CHARACTER_SUMMARY_MORALITY = "Morality";
    public static final String CHARACTER_SUMMARY_POINTS = "Points to Spend";
    public static final String CHARACTER_PROFESSION_ACTIVE = "Active";
    public static final String CHARACTER_PROFESSION_UNLOCKED = "Unlocked";
    public static final String CHARACTER_PROFESSION_LOCKED = "Locked";
    public static final String CHARACTER_FORMAT_POINTS = "Points to spend: %d  -  staged: %d";
    public static final String CHARACTER_FORMAT_STAGED = "%d  +%d";
    public static final String CHARACTER_FORMAT_PREVIEW = "%s  >  %s";
    public static final String CHARACTER_FORMAT_PEAK = "peak %s";
    public static final String CHARACTER_FORMAT_EFFECTIVE = "with trades %s";
    public static final String CHARACTER_FORMAT_WAY = "Way %d";
    public static final String CHARACTER_FORMAT_SWITCHED = "You are now a %s.";
    public static final String CHARACTER_TEXT_YES = "Yes";
    public static final String CHARACTER_TEXT_NO = "No";
    public static final String CHARACTER_TEXT_NONE = "";
    public static final String CHARACTER_TEXT_NOTHING_STAGED = "Stage points with + first.";
    public static final String CHARACTER_TEXT_CONFIRM_WARNING = "Spent points are for good. Confirm again to spend.";
    public static final String CHARACTER_TEXT_CONFIRMED = "Points spent.";

    // Character Sheet Colors
    public static final Color CHARACTER_TAB_ACTIVE_COLOR = new Color(1f, 1f, 1f, 1f);
    public static final Color CHARACTER_TAB_ACTIVE_LABEL_COLOR = new Color(0.463f, 0.086f, 0.071f, 1f);
    public static final Color CHARACTER_INEPT_COLOR = new Color(0.62f, 0.12f, 0.08f, 1f);
    public static final Color CHARACTER_MET_COLOR = new Color(0.18f, 0.42f, 0.14f, 1f);

    // Progression Text — how stats, experience, morality and condition read on any screen
    public static final float[] PROGRESSION_CONDITION_THRESHOLDS = { 0.9f, 0.6f, 0.3f };
    public static final String[] PROGRESSION_CONDITION_WORDS = { "New", "Used", "Worn", "Old" };
    public static final String PROGRESSION_FORMAT_DECIMAL = "%.2f";
    public static final String PROGRESSION_FORMAT_EXPERIENCE = "%.0f / %.0f";
    public static final String PROGRESSION_FORMAT_PERCENT = "%.1f%%";
    public static final String PROGRESSION_FORMAT_WHOLE = "%.0f";
    public static final float[] PROGRESSION_MORALITY_THRESHOLDS = { -0.6f, -0.3f, -0.1f, 0.1f, 0.3f, 0.6f };
    public static final String[] PROGRESSION_MORALITY_WORDS = {
            "Villainous", "Wicked", "Dishonest", "Neutral", "Decent", "Virtuous", "Saintly" };
    public static final String PROGRESSION_TEXT_NO_PROFESSION = "None";

    // Inventory View
    public static final float INVENTORY_VIEW_DEFAULT_YAW_DEGREES = 0f;
    public static final float INVENTORY_VIEW_TURN_DEGREES_PER_PIXEL = 0.5f;
    public static final float INVENTORY_VIEW_PITCH_DEFAULT_DEGREES = 62f;
    public static final float INVENTORY_VIEW_PITCH_MIN_DEGREES = 30f;
    public static final float INVENTORY_VIEW_PITCH_MAX_DEGREES = 89f;
    public static final float INVENTORY_VIEW_FOV_DEGREES = 30f;
    public static final float INVENTORY_VIEW_FILL = 1.15f;
    public static final float INVENTORY_VIEW_DEPTH_MARGIN = 1.5f;
    public static final float INVENTORY_VIEW_NEAR_MIN = 0.01f;
    public static final float INVENTORY_VIEW_ZOOM_MIN = 1f;
    public static final float INVENTORY_VIEW_ZOOM_MAX = 2f;
    public static final float INVENTORY_VIEW_ZOOM_STEP = 1.15f;
    public static final float INVENTORY_ICON_FILL = 0.74f;
    public static final float INVENTORY_ICON_PITCH_DEGREES = 22f;
    public static final float INVENTORY_ICON_YAW_DEGREES = -34f;
    public static final float INVENTORY_HELD_ICON_SIZE = 72f;
    public static final float INVENTORY_DEPTH_RANGE = 8192f;
    public static final float INVENTORY_PREVIEW_FILL = 0.84f;
    public static final float INVENTORY_ROTATE_DEGREES_PER_PIXEL = 0.6f;
    public static final float INVENTORY_PREVIEW_ZOOM_MIN = 1f;
    public static final float INVENTORY_PREVIEW_ZOOM_MAX = 3.5f;
    public static final float INVENTORY_PREVIEW_ZOOM_STEP = 1.15f;
    public static final float INVENTORY_PREVIEW_PAN_PER_PIXEL = 0.0025f;
    public static final int INVENTORY_DRAW_DEPTH = 0;
    public static final int INVENTORY_RING_ROW_LENGTH = 5;

    // Inventory Render
    public static final String UNIFORM_INVENTORY_PROJECTION = "u_projection";
    public static final String UNIFORM_INVENTORY_MODEL = "u_model";
    public static final String UNIFORM_INVENTORY_TINT = "u_tint";

    // Inventory Frames — the material and mesh tier frames draw with, how far back behind the icons they sit as a
    // share of the depth range, and the period their running time wraps at
    public static final float INVENTORY_FRAME_DEPTH_SHARE = 0.98f;
    public static final float INVENTORY_FRAME_TIME_PERIOD = 1000f;
    public static final String MATERIAL_INVENTORY_FRAME = "items/TierFrameMaterial";
    public static final String MESH_INVENTORY_FRAME = "util/BlitMesh";
    public static final String UNIFORM_FRAME_COLOR = "u_frameColor";
    public static final String UNIFORM_FRAME_EFFECTS = "u_frameEffects";
    public static final String UNIFORM_FRAME_MOTION = "u_frameMotion";

    // Inventory Colors
    public static final Color INVENTORY_EYE_SHOWN_COLOR = new Color(1f, 1f, 1f, 1f);
    public static final Color INVENTORY_EYE_HIDDEN_COLOR = new Color(1f, 1f, 1f, 0f);
    public static final Color INVENTORY_LOCKED_COLOR = new Color(1f, 0.45f, 0.36f, 1f);
    public static final Vector4 INVENTORY_TINT_NONE = new Vector4(1f, 1f, 1f, 0f);
    public static final Vector4 INVENTORY_TINT_HIDDEN = new Vector4(0.35f, 0.35f, 0.35f, 0.55f);
    public static final Vector4 INVENTORY_TINT_VALID = new Vector4(0.45f, 1f, 0.5f, 0.45f);
    public static final Vector4 INVENTORY_TINT_INVALID = new Vector4(1f, 0.35f, 0.3f, 0.55f);

    // Sound Cue Names — the moments a window itself sounds, each a file under EngineSetting.SOUND_CUE_PATH
    public static final String SOUND_CUE_WIND = "ambience/Wind";
    public static final String SOUND_CUE_WIND_STRONG = "ambience/WindStrong";
    public static final String SOUND_CUE_TREES_CALM = "ambience/TreesCalm";
    public static final String SOUND_CUE_TREES_WINDY = "ambience/TreesWindy";
    public static final String SOUND_CUE_TREES_STORMY = "ambience/TreesStormy";
    public static final String SOUND_CUE_RAIN = "ambience/Rain";
    public static final String SOUND_CUE_RAIN_HEAVY = "ambience/RainHeavy";
    public static final String SOUND_CUE_OCEAN = "ambience/Ocean";
    public static final String SOUND_CUE_SHORE = "ambience/Shore";
    public static final String SOUND_CUE_BIRDS = "ambience/Birds";
    public static final String SOUND_CUE_CRICKETS = "ambience/Crickets";
    public static final String SOUND_CUE_UNDERWATER = "ambience/Underwater";
    public static final String SOUND_CUE_THUNDER = "ambience/Thunder";
    public static final String SOUND_CUE_GUST = "ambience/Gust";
    public static final String SOUND_CUE_MUSIC_MENU = "music/MainMenu";
    public static final String SOUND_CUE_MUSIC_DAY = "music/Day";
    public static final String SOUND_CUE_MUSIC_NIGHT = "music/Night";
    public static final String SOUND_CUE_HEARTBEAT = "vitality/Heartbeat";
    public static final String SOUND_CUE_DEFEAT = "vitality/Defeat";
    public static final String SOUND_CUE_EQUIP = "items/Equip";
    public static final String SOUND_CUE_STOW = "items/Stow";

    // Sound Ambience — how the weather, the land and the hour set what a window hears around its player
    public static final long SOUND_AMBIENCE_RANDOM_SEED = 0x414D4249L;
    public static final float SOUND_WIND_SPEED_FULL = 12f;
    public static final float SOUND_WIND_STRONG_START = 0.55f;
    public static final float SOUND_RAIN_HEAVY_START = 0.6f;
    public static final float SOUND_OCEAN_HEARD_HEIGHT = 24f;
    public static final float SOUND_DAY_TWILIGHT = 0.15f;
    public static final float SOUND_BIRDS_OPEN_SHARE = 0.35f;
    public static final float SOUND_THUNDER_START = 0.7f;
    public static final float SOUND_THUNDER_SECONDS_MIN = 9f;
    public static final float SOUND_THUNDER_SECONDS_MAX = 40f;
    public static final float SOUND_GUST_START = 0.6f;
    public static final float SOUND_GUST_SECONDS_MIN = 6f;
    public static final float SOUND_GUST_SECONDS_MAX = 22f;

    // Sound Music — the silence left between in-game pieces
    public static final long SOUND_MUSIC_RANDOM_SEED = 0x4D555349L;
    public static final float SOUND_MUSIC_GAP_SECONDS_MIN = 45f;
    public static final float SOUND_MUSIC_GAP_SECONDS_MAX = 150f;
    public static final float SOUND_MUSIC_FIRST_GAP_SECONDS = 8f;
}
