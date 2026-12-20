package engine.root;

import application.bootstrap.imagepipeline.ImageSetting;
import application.bootstrap.renderpipeline.RenderSetting;
import application.bootstrap.weatherpipeline.WeatherSetting;
import application.bootstrap.worldpipeline.WorldSetting;
import engine.graphics.color.Color;
import it.unimi.dsi.fastutil.objects.ObjectArraySet;

public class EngineSetting {

    /*
     * The engine's own constants: the OpenGL and OpenAL values, sentinels, shared math and units, colours, file paths,
     * the ARPG format, tools, the camera and the math library's tuning, then one section for each kernel pipeline.
     * Pipelines keep their constants in their own Setting class beside them; sections below the kernel's are
     * pipelines not yet moved out. Within a section, a short label groups each class's constants in the order it
     * reads them.
     */

    // Internal \\

    // OpenGL Constants
    public static final int GL_ARRAY_BUFFER = 0x8892;
    public static final int GL_BACK = 0x0405;
    public static final int GL_BGRA = 0x80E1;
    public static final int GL_BLEND = 0x0BE2;
    public static final int GL_CCW = 0x0901;
    public static final int GL_CLAMP_TO_EDGE = 0x812F;
    public static final int GL_COLOR_ATTACHMENT0 = 0x8CE0;
    public static final int GL_COLOR_BUFFER_BIT = 0x4000;
    public static final int GL_COMPILE_STATUS = 0x8B81;
    public static final int GL_COMPRESSED_RGBA_BPTC_UNORM = 0x8E8C;
    public static final int GL_COMPRESSED_RG_RGTC2 = 0x8DBD;
    public static final int GL_CULL_FACE = 0x0B44;
    public static final int GL_DEPTH_ATTACHMENT = 0x8D00;
    public static final int GL_DEPTH_BUFFER_BIT = 0x0100;
    public static final int GL_DEPTH_COMPONENT = 0x1902;
    public static final int GL_DEPTH_COMPONENT32F = 0x8CAC;
    public static final int GL_DEPTH_TEST = 0x0B71;
    public static final int GL_DYNAMIC_DRAW = 0x88E8;
    public static final int GL_ELEMENT_ARRAY_BUFFER = 0x8893;
    public static final int GL_EXTENSIONS = 0x1F03;
    public static final String GL_EXTENSION_TEXTURE_COMPRESSION_BPTC = "GL_ARB_texture_compression_bptc";
    public static final String GL_EXTENSION_TEXTURE_FILTER_ANISOTROPIC = "GL_EXT_texture_filter_anisotropic";
    public static final String GL_EXTENSION_TEXTURE_FILTER_ANISOTROPIC_ARB = "GL_ARB_texture_filter_anisotropic";
    public static final int GL_FLOAT = 0x1406;
    public static final int GL_FRAGMENT_SHADER = 0x8B30;
    public static final int GL_FRAMEBUFFER = 0x8D40;
    public static final int GL_FRAMEBUFFER_COMPLETE = 0x8CD5;
    public static final int GL_FRONT = 0x0404;
    public static final int GL_INT_2_10_10_10_REV = 0x8D9F;
    public static final int GL_LEQUAL = 0x0203;
    public static final int GL_LINEAR = 0x2601;
    public static final int GL_LINEAR_MIPMAP_LINEAR = 0x2703;
    public static final int GL_LINK_STATUS = 0x8B82;
    public static final int GL_MAJOR_VERSION = 0x821B;
    public static final int GL_MAP_READ_BIT = 0x0001;
    public static final int GL_MAX_ARRAY_TEXTURE_LAYERS = 0x88FF;
    public static final int GL_MAX_TEXTURE_IMAGE_UNITS = 0x8872;
    public static final int GL_MAX_TEXTURE_MAX_ANISOTROPY = 0x84FF;
    public static final int GL_MINOR_VERSION = 0x821C;
    public static final int GL_NEAREST = 0x2600;
    public static final int GL_NUM_EXTENSIONS = 0x821D;
    public static final int GL_ONE = 0x0001;
    public static final int GL_ONE_MINUS_SRC_ALPHA = 0x0303;
    public static final int GL_PATCHES = 0x000E;
    public static final int GL_PATCH_VERTICES = 0x8E72;
    public static final int GL_PIXEL_PACK_BUFFER = 0x88EB;
    public static final int GL_PIXEL_UNPACK_BUFFER = 0x88EC;
    public static final int GL_QUERY_RESULT = 0x8866;
    public static final int GL_QUERY_RESULT_AVAILABLE = 0x8867;
    public static final int GL_R32F = 0x822E;
    public static final int GL_RED = 0x1903;
    public static final int GL_RENDERBUFFER = 0x8D41;
    public static final int GL_REPEAT = 0x2901;
    public static final int GL_RG = 0x8227;
    public static final int GL_RG32F = 0x8230;
    public static final int GL_RG32UI = 0x823C;
    public static final int GL_RGB = 0x1907;
    public static final int GL_RGB16F = 0x881B;
    public static final int GL_RGB32F = 0x8815;
    public static final int GL_RGB8 = 0x8051;
    public static final int GL_RGBA = 0x1908;
    public static final int GL_RGBA16F = 0x881A;
    public static final int GL_RGBA32F = 0x8814;
    public static final int GL_RGBA32UI = 0x8D70;
    public static final int GL_RGBA8 = 0x8058;
    public static final int GL_RG_INTEGER = 0x8228;
    public static final int GL_SCISSOR_TEST = 0x0C11;
    public static final int GL_SRC_ALPHA = 0x0302;
    public static final int GL_STATIC_DRAW = 0x88E4;
    public static final int GL_STREAM_DRAW = 0x88E0;
    public static final int GL_STREAM_READ = 0x88E1;
    public static final int GL_TESS_CONTROL_SHADER = 0x8E88;
    public static final int GL_TESS_EVALUATION_SHADER = 0x8E87;
    public static final int GL_TEXTURE0 = 0x84C0;
    public static final int GL_TEXTURE_2D = 0x0DE1;
    public static final int GL_TEXTURE_2D_ARRAY = 0x8C1A;
    public static final int GL_TEXTURE_BASE_LEVEL = 0x813C;
    public static final int GL_TEXTURE_BUFFER = 0x8C2A;
    public static final int GL_TEXTURE_MAG_FILTER = 0x2800;
    public static final int GL_TEXTURE_MAX_ANISOTROPY = 0x84FE;
    public static final int GL_TEXTURE_MAX_LEVEL = 0x813D;
    public static final int GL_TEXTURE_MIN_FILTER = 0x2801;
    public static final int GL_TEXTURE_WRAP_S = 0x2802;
    public static final int GL_TEXTURE_WRAP_T = 0x2803;
    public static final int GL_TIMESTAMP = 0x8E28;
    public static final int GL_TRIANGLES = 0x0004;
    public static final int GL_UNIFORM_BUFFER = 0x8A11;
    public static final int GL_UNSIGNED_BYTE = 0x1401;
    public static final int GL_UNSIGNED_INT = 0x1405;
    public static final int GL_UNSIGNED_SHORT = 0x1403;
    public static final int GL_VERTEX_SHADER = 0x8B31;

    // Float Textures
    public static final int[] GL_FLOAT_TEXTURE_INTERNAL_FORMATS = { GL_R32F, GL_RG32F, GL_RGB32F, GL_RGBA32F };
    public static final int[] GL_FLOAT_TEXTURE_PIXEL_FORMATS = { GL_RED, GL_RG, GL_RGB, GL_RGBA };

    // OpenAL Constants
    public static final int AL_BUFFER = 0x1009;
    public static final int AL_FALSE = 0;
    public static final int AL_FORMAT_MONO16 = 0x1101;
    public static final int AL_FORMAT_STEREO16 = 0x1103;
    public static final int AL_GAIN = 0x100A;
    public static final int AL_INVERSE_DISTANCE_CLAMPED = 0xD002;
    public static final int AL_LOOP_POINTS_SOFT = 0x2015;
    public static final int AL_LOOPING = 0x1007;
    public static final int AL_MAX_DISTANCE = 0x1023;
    public static final int AL_NONE = 0;
    public static final int AL_ORIENTATION = 0x100F;
    public static final int AL_PAUSED = 0x1013;
    public static final int AL_PITCH = 0x1003;
    public static final int AL_PLAYING = 0x1012;
    public static final int AL_POSITION = 0x1004;
    public static final int AL_REFERENCE_DISTANCE = 0x1020;
    public static final int AL_ROLLOFF_FACTOR = 0x1021;
    public static final int AL_SEC_OFFSET = 0x1024;
    public static final int AL_SOURCE_RELATIVE = 0x202;
    public static final int AL_SOURCE_STATE = 0x1010;
    public static final String AL_SOFT_LOOP_POINTS_EXTENSION = "AL_SOFT_loop_points";
    public static final int AL_TRUE = 1;

    // Buffers
    public static final int BYTES_PER_PIXEL_BGRA = 4;
    public static final int BYTES_PER_PIXEL_RGBA = 4;
    public static final int SCRATCH_BUFFER_GROWTH_FACTOR = 2;

    // Uniform Components
    public static final int VECTOR2_COMPONENT_COUNT = 2;
    public static final int VECTOR3_COMPONENT_COUNT = 3;
    public static final int VECTOR4_COMPONENT_COUNT = 4;
    public static final int MATRIX2_ELEMENT_COUNT = 4;
    public static final int MATRIX3_ELEMENT_COUNT = 9;
    public static final int MATRIX4_ELEMENT_COUNT = 16;

    // Sentinel & Utility Values
    public static final int AXIS_COUNT = 3;
    public static final int AXIS_X = 0;
    public static final int AXIS_Y = 1;
    public static final int AXIS_Z = 2;
    public static final int AXIS_W = 3;
    public static final String[] AXIS_KEYS = { "x", "y", "z" };
    public static final int AXIS_U_OFFSET = 1;
    public static final int AXIS_V_OFFSET = 2;
    public static final int BOX_INT_STRIDE = 6;
    public static final int BOX_MAX_X = 3;
    public static final int BOX_MAX_Y = 4;
    public static final int BOX_MAX_Z = 5;
    public static final int BOX_MIN_X = 0;
    public static final int BOX_MIN_Y = 1;
    public static final int BOX_MIN_Z = 2;
    public static final int BOX_CORNER_BIT_X = 1;
    public static final int BOX_CORNER_BIT_Y = 2;
    public static final int BOX_CORNER_BIT_Z = 4;
    public static final int BOX_CORNER_COUNT = 8;
    public static final float COLOR_CHANNEL_BYTE_MAX = 255f;
    public static final int COLOR_CHANNEL_COUNT = 4;
    public static final int COLOR_RGB_CHANNEL_COUNT = 3;
    public static final float COLOR_CHANNEL_MAX = 1.0f;
    public static final float COLOR_CHANNEL_MIN = 0.0f;
    public static final int PACKED_COLOR_ALPHA_SHIFT = 24;
    public static final int PACKED_COLOR_CHANNEL_MASK = 0xFF;
    public static final int PACKED_COLOR_GREEN_SHIFT = 8;
    public static final int PACKED_COLOR_RED_SHIFT = 16;
    public static final int PACKED_COLOR_WHITE = 0xFFFFFF;
    public static final String HEX_COLOR_PREFIX = "#";
    public static final int HEX_COLOR_DIGITS = 6;
    public static final int HEX_COLOR_RADIX = 16;
    public static final int RGBA_RED_SHIFT = 24;
    public static final int RGBA_GREEN_SHIFT = 16;
    public static final int RGBA_BLUE_SHIFT = 8;
    public static final int RGBA_RGB_SHIFT = 8;
    public static final int RGBA_RED_OFFSET = 0;
    public static final int RGBA_GREEN_OFFSET = 1;
    public static final int RGBA_BLUE_OFFSET = 2;
    public static final int RGBA_ALPHA_OFFSET = 3;
    public static final int ABGR_ALPHA_SHIFT = 24;
    public static final int ABGR_BLUE_SHIFT = 16;
    public static final int ABGR_GREEN_SHIFT = 8;
    public static final int ABGR_FLOAT_BITS_MASK = 0xFEFFFFFF;
    public static final float COLOR_HUE_SECTORS = 6f;
    public static final float COLOR_HUE_GREEN_OFFSET = 2f;
    public static final float COLOR_HUE_BLUE_OFFSET = 4f;
    public static final int COLOR_HUE_SECTOR_RED_YELLOW = 0;
    public static final int COLOR_HUE_SECTOR_YELLOW_GREEN = 1;
    public static final int COLOR_HUE_SECTOR_GREEN_CYAN = 2;
    public static final int COLOR_HUE_SECTOR_CYAN_BLUE = 3;
    public static final int COLOR_HUE_SECTOR_BLUE_MAGENTA = 4;
    public static final int FNV_OFFSET_BASIS = 0x811c9dc5;
    public static final int FNV_PRIME = 0x01000193;
    public static final long FNV64_OFFSET_BASIS = 0xcbf29ce484222325L;
    public static final long FNV64_PRIME = 0x100000001b3L;
    public static final int GL_HANDLE_NONE = 0;
    public static final int GL_INVALID_INDEX = 0xFFFFFFFF;
    public static final int GL_INVALID_LOCATION = -1;
    public static final int STD140_ARRAY_STRIDE_ALIGNMENT = 16;
    public static final long HASH_FINALIZER_MULTIPLIER_1 = 0xff51afd7ed558ccdL;
    public static final long HASH_FINALIZER_MULTIPLIER_2 = 0xc4ceb9fe1a85ec53L;
    public static final int HASH_SEED = 17;
    public static final int HASH_PRIME = 31;
    public static final int INDEX_NOT_FOUND = -1;
    public static final int UNSIGNED_BYTE_MASK = 0xFF;
    public static final int UNSIGNED_BYTE_MAX = 0xFF;
    public static final int UNSIGNED_SHORT_MASK = 0xFFFF;
    public static final float DIVISION_EPSILON = 0.001f;
    public static final float PERCENT_MAX = 100f;
    public static final float QUARTER_TURN_DEGREES = 90f;
    public static final float HALF_TURN_DEGREES = 180f;
    public static final float HALF = 0.5f;
    public static final double HALF_DOUBLE = 0.5;
    public static final float FULL_TURN_RADIANS = (float) (Math.PI * 2.0);
    public static final double FULL_TURN_RADIANS_DOUBLE = Math.PI * 2.0;
    public static final float CELL_CENTER_OFFSET = 0.5f;
    public static final double CELL_CENTER_OFFSET_DOUBLE = 0.5;
    public static final int HALVES_PER_WHOLE = 2;
    public static final float HALVES_PER_WHOLE_FLOAT = 2f;
    public static final double HALVES_PER_WHOLE_DOUBLE = 2.0;
    public static final int QUARTERS_PER_TURN = 4;
    public static final int QUARTER_TURN_MASK = QUARTERS_PER_TURN - 1;
    public static final double QUARTER_TURN_RADIANS_DOUBLE = Math.PI * 0.5;
    public static final double SQUARE_DIAGONAL_RATIO = Math.sqrt(2.0);
    public static final float CLIP_SPACE_SPAN = 2f;
    public static final float SIGNED_UNIT_SPAN = 2f;
    public static final double SIGNED_UNIT_SPAN_DOUBLE = 2.0;
    public static final int RADIUS_SIDES = 2;
    public static final int RANGE_ENDS = 2;
    public static final int POINTS_PER_SEGMENT = 2;
    public static final int SIGNS_PER_AXIS = 2;
    public static final int SIGN_STEP = 2;
    public static final int HALF_TURN_QUARTERS = 2;
    public static final int THREE_QUARTER_TURN_QUARTERS = 3;
    public static final int[] QUARTER_TURN_COSINES = { 1, 0, -1, 0 };
    public static final int[] QUARTER_TURN_SINES = { 0, 1, 0, -1 };
    public static final int BIT_SET_WORD_SHIFT = Integer.numberOfTrailingZeros(Long.SIZE);
    public static final int BIT_SET_BIT_MASK = Long.SIZE - 1;
    public static final int RECT_X = 0;
    public static final int RECT_Y = 1;
    public static final int RECT_WIDTH = 2;
    public static final int RECT_HEIGHT = 3;
    public static final String EXTENSION_SEPARATOR = ".";
    public static final double NOISE_SEAM_BLEND_WAVELENGTHS = 3.0;
    public static final short REGISTRY_RESERVED_ID = 0;
    public static final int REGISTRY_ID_NONE = -1;
    public static final int REGISTRY_SHORT_ID_COUNT = 0x8000;
    public static final int REGISTRY_INT_ID_COUNT = Integer.MAX_VALUE;
    public static final int REGISTRY_ITEM_ID_COUNT = 0x10000;
    public static final int REGISTRY_ITEM_ID_SHIFT = 16;
    public static final int REGISTRY_ITEM_ID_MASK = 0xFFFF0000;
    public static final int REGISTRY_NAME_SEED_MASK = 0x7FFF;
    public static final double DEGREES_PER_FULL_ROTATION = 360.0;

    // Startup
    public static final String STARTUP_OS_NAME_PROPERTY = "os.name";
    public static final String STARTUP_MAC_OS_NAME = "mac";
    public static final String STARTUP_NATIVE_IMAGE_PROPERTY = "org.graalvm.nativeimage.imagecode";
    public static final String STARTUP_OBJC_MESSAGE_SEND = "objc_msgSend";
    public static final String STARTUP_THREAD_CLASS = "NSThread";
    public static final String STARTUP_CURRENT_THREAD_SELECTOR = "currentThread";
    public static final String STARTUP_IS_MAIN_THREAD_SELECTOR = "isMainThread";
    public static final String STARTUP_FIRST_THREAD_ENV_PREFIX = "JAVA_STARTED_ON_FIRST_THREAD_";
    public static final String STARTUP_FIRST_THREAD_ENV_VALUE = "1";
    public static final String STARTUP_RESTARTED_PROPERTY = "jvmIsRestarted";
    public static final String STARTUP_RESTARTED_VALUE = "true";
    public static final String STARTUP_JAVA_HOME_PROPERTY = "java.home";
    public static final String STARTUP_JAVA_EXECUTABLE = "bin/java";
    public static final String STARTUP_FIRST_THREAD_ARGUMENT = "-XstartOnFirstThread";
    public static final String STARTUP_RESTARTED_ARGUMENT = "-D" + STARTUP_RESTARTED_PROPERTY + "="
            + STARTUP_RESTARTED_VALUE;
    public static final String STARTUP_CLASS_PATH_ARGUMENT = "-cp";
    public static final String STARTUP_CLASS_PATH_PROPERTY = "java.class.path";
    public static final String STARTUP_MAIN_CLASS_ENV_PREFIX = "JAVA_MAIN_CLASS_";
    public static final String SYNC_CONTAINER_LOCK_FIELD = "locked";

    // Colors
    public static final Color COLOR_CLEAR = new Color(0.0f, 0.0f, 0.0f, 0.0f);
    public static final Color COLOR_WHITE = new Color(1.0f, 1.0f, 1.0f, 1.0f);
    public static final float SKY_LUMINANCE_B = 0.0722f;
    public static final float SKY_LUMINANCE_G = 0.7152f;
    public static final float SKY_LUMINANCE_R = 0.2126f;

    // Engine & Application
    public static final String BIN_DIRECTORY = "bin";
    public static final int CHARACTER_NAME_FIRST_NUMBER = 1;
    public static final String CHARACTER_NAME_PREFIX = "Character ";
    public static final String CHARACTER_SAVE_DIRECTORY = "Characters";
    public static final String EDITOR_LAYOUT_DIRECTORY = "editorLayout";
    public static final String EDITOR_SETTINGS_FILE_NAME = "EditorSettings.arpg";
    public static final String GAME_DIRECTORY = "AdventureRPG";
    public static final String GAME_DOCUMENTS_SUBPATH = "Documents/My Games";
    public static final String TEMPORARY_FILE_SUFFIX = ".tmp";
    public static final int LOADER_BATCH_SIZE = 32;
    public static final String SAVE_DIRECTORY = "Saves";
    public static final String WORLD_SAVE_DIRECTORY = "Worlds";
    public static final String WORLD_SAVE_PLACEMENTS_FILE = "Placements";
    public static final String WORLD_SAVE_MEMORY_FILE = "Memory";
    public static final String WORLD_SAVE_EDITS_DIRECTORY = "Edits";
    public static final String WORLD_SAVE_ITEMS_FILE = "Items";
    public static final String SCREENSHOT_DIRECTORY = "Screenshots";
    public static final String USER_ASSETS_DIRECTORY = BIN_DIRECTORY + "/Assets";
    public static final String MEDIA_USER_DIRECTORY = USER_ASSETS_DIRECTORY + "/Media";
    public static final String SETTINGS_FILE_NAME = "Settings.arpg";
    public static final String SETTINGS_UBO = "SettingsData";
    public static final String POST_PROCESS_UBO = "PostProcessData";
    public static final String VERSION = "0.0.0.1a";

    // Logging
    public static final String LOG_DIRECTORY = BIN_DIRECTORY + "/Logs";
    public static final String LOG_DIRECTORY_PROPERTY = "adventurerpg.logDirectory";
    public static final String LOG_DEFAULT_PACKAGE_NAME = "<default>";
    public static final String LOG_FILE_NAME_FORMAT = "AdventureRPG_%s_%s.log";
    public static final String LOG_FILE_TIMESTAMP_PATTERN = "yyyy-MM-dd_HH-mm-ss";
    public static final int LOG_HISTORY_CAPACITY = 4096;
    public static final String LOG_LINE_BREAK_PATTERN = "\\R";
    public static final String LOG_LINE_FORMAT = "[%s] [%s] %s";
    public static final String LOG_SESSION_BENCHMARK = "Benchmark";
    public static final String LOG_SESSION_EDITOR = "Editor";
    public static final String LOG_SESSION_GAME = "Game";
    public static final String LOG_SESSION_LAUNCHER = "Launcher";
    public static final String LOG_SESSION_TRAINER = "Trainer";
    public static final String LOG_TIME_PATTERN = "HH:mm:ss.SSS";

    // File Paths & Extensions
    public static final String ACTIVITY_PATH = "activities";
    public static final String ANIMATION_PATH = "animations";
    public static final String ANIMATION_TREE_PATH = "animationtrees";
    public static final String ARCHITECTURE_PATH = "architectures";
    public static final String ASSET_MANIFEST_KEY_ASSETS = "assets";
    public static final String ASSET_MANIFEST_PATH = "application/manifests";
    public static final String ASSET_ROOT_PATH = ".";
    public static final String ATTRIBUTE_PATH = "attributes";
    public static final String AWAY_LIFE_PATH = "awaylives";
    public static final String BEHAVIOR_PATH = "behaviors";
    public static final String BIOME_PATH = "biomes";
    public static final String BLOCK_PATH = "blocks";
    public static final String BLOCK_TEXTURE_ALIAS_PATH = "texturealiases";
    public static final String BLOCK_TEXTURE_PATH = "textures";
    public static final String CALENDAR_PATH = "calendars";
    public static final String CAVE_BIOME_PATH = "cavebiomes";
    public static final String CLOUD_PATH = "clouds";
    public static final String CONTENT_PATH = "contents";
    public static final String COVERING_PATH = "coverings";
    public static final String DAMAGE_TYPE_PATH = "damagetypes";
    public static final String PHOTO_FILTER_PATH = "photofilters";
    public static final String DEED_PATH = "deeds";
    public static final String RECIPE_PATH = "recipes";
    public static final String SCHEDULE_PATH = "schedules";
    public static final String ENTITY_PATH = "entities";
    public static final String FEATURE_PATH = "features";
    public static final String FBO_CATALOG_PATH = "application/fbos";
    public static final String FURNISHING_PATH = "furnishings";
    public static final ObjectArraySet<String> FONT_FILE_EXTENSIONS = new ObjectArraySet<>(new String[] { "ttf",
        "otf" });
    public static final String FONT_PATH = "fonts";
    public static final ObjectArraySet<String> FRAG_FILE_EXTENSIONS = new ObjectArraySet<>(new String[] { "fsh",
        "frag", "fs", "fragment", "pixel" });
    public static final ObjectArraySet<String> INCLUDE_FILE_EXTENSIONS = new ObjectArraySet<>(new String[] { "glsl",
        "inc", "glslinc" });
    public static final String GENDER_PATH = "genders";
    public static final String INTENT_PATH = "intents";
    public static final String LIVING_PATH = "livings";
    public static final String ITEM_PATH = "items";
    public static final String LAYOUT_PATH = "layouts";
    public static final String LESSON_PATH = "lessons";
    public static final String LOOT_TABLE_PATH = "loottables";
    public static final String MATERIAL_PATH = "materials";
    public static final String MENU_PATH = "menus";
    public static final String MESH_PATH = "mesh";
    public static final String MOOD_PATH = "moods";
    public static final String NPC_PATH = "npcs";
    public static final String PASS_PATH = "processingpasses";
    public static final String PHRASE_PATH = "phrases";
    public static final String POSSESSION_PATH = "possessions";
    public static final String PROFESSION_PATH = "professions";
    public static final String QUICK_REPLY_PATH = "quickreplies";
    public static final String RACE_PATH = "races";
    public static final String BONE_CONTROL_PATH = "bonecontrols";
    public static final String RELATION_PATH = "relations";
    public static final String REPLY_PATH = "replies";
    public static final String RIG_PATH = "rigs";
    public static final String SCENARIO_PATH = "scenarios";
    public static final String SEASON_PATH = "seasons";
    public static final String SHADER_PATH = "shaders";
    public static final String SKILL_PATH = "skills";
    public static final String SOUND_FILE_EXTENSION = "ogg";
    public static final String SOUND_NOTE_PATH = "notes";
    public static final String SOUND_PATH = "sounds";
    public static final String SPRITE_PATH = "sprites";
    public static final String STAT_PATH = "stats";
    public static final String CONSTRUCT_PATH = "constructs";
    public static final String TIER_PATH = "tiers";
    public static final String TRADE_PATH = "trades";
    public static final String TREE_PATH = "trees";
    public static final ObjectArraySet<String> TCS_FILE_EXTENSIONS = new ObjectArraySet<>(new String[] { "tcs",
        "tesc" });
    public static final ObjectArraySet<String> TES_FILE_EXTENSIONS = new ObjectArraySet<>(new String[] { "tes",
        "tese" });
    public static final ObjectArraySet<String> TEXTURE_FILE_EXTENSIONS = new ObjectArraySet<>(new String[] { "png",
        "jpg", "jpeg", "tga", "bmp" });
    public static final String THREAD_CATALOG_PATH = "application/threads";
    public static final String TOOL_TYPE_PATH = "tools";
    public static final String TOPIC_PATH = "topics";
    public static final String TRAIT_PATH = "traits";
    public static final String UBO_PATH = "ubos";
    public static final String VEHICLE_PATH = "vehicles";
    public static final String VERDICT_PATH = "verdicts";
    public static final ObjectArraySet<String> VERT_FILE_EXTENSIONS = new ObjectArraySet<>(new String[] { "vsh",
        "vert", "vs", "vertex" });
    public static final String WEAPON_PATH = "weapons";
    public static final String WEATHER_PATH = "weathers";
    public static final String WORD_PATH = "words";
    public static final String WORLD_TEXTURE_PATH = "worlds";

    // File Names
    public static final String FILE_NAME_FORBIDDEN_CHARACTERS = "<>:\"/\\|?*";
    public static final char FILE_NAME_CONTROL_LIMIT = ' ';
    public static final String FILE_NAME_TRAILING_FORBIDDEN = " .";
    public static final ObjectArraySet<String> FILE_NAME_RESERVED = new ObjectArraySet<>(new String[] { "con", "prn",
        "aux", "nul", "com1", "com2", "com3", "com4", "com5", "com6", "com7", "com8", "com9", "lpt1", "lpt2", "lpt3",
        "lpt4", "lpt5", "lpt6", "lpt7", "lpt8", "lpt9" });

    // ARPG Files
    public static final String ARPG_FILE_EXTENSION = "arpg";
    public static final ObjectArraySet<String> ARPG_FILE_EXTENSIONS = new ObjectArraySet<>(new String[] { "arpg" });
    public static final String ARPG_FILE_MAGIC = "ARPG";
    public static final int ARPG_FORMAT_VERSION = 2;
    public static final String ARPG_TEXT_FILE_EXTENSION = "json";

    // ARPG Binary
    public static final int ARPG_TAG_NULL = 0;
    public static final int ARPG_TAG_FALSE = 1;
    public static final int ARPG_TAG_TRUE = 2;
    public static final int ARPG_TAG_INTEGER = 3;
    public static final int ARPG_TAG_DECIMAL = 4;
    public static final int ARPG_TAG_DOUBLE = 5;
    public static final int ARPG_TAG_STRING = 6;
    public static final int ARPG_TAG_ARRAY = 7;
    public static final int ARPG_TAG_OBJECT = 8;
    public static final int ARPG_TAG_BYTES = 9;
    public static final int ARPG_TAG_BUFFER = 10;
    public static final int ARPG_SHORT_MASK = 0xFFFF;
    public static final int ARPG_BYTE_MASK = 0xFF;
    public static final int ARPG_BYTE_BITS = 8;
    public static final int ARPG_VARINT_PAYLOAD_MASK = 0x7F;
    public static final int ARPG_VARINT_CONTINUE_BIT = 0x80;
    public static final int ARPG_VARINT_SHIFT = 7;
    public static final int ARPG_VARINT_MAX_SHIFT = 63;
    public static final int ARPG_DECIMAL_MAX_SCALE = 22;
    public static final long ARPG_DECIMAL_MAX_MANTISSA = 1L << 53;
    public static final int ARPG_DECIMAL_BASE = 10;
    public static final int ARPG_BUFFER_INITIAL_CAPACITY = 256;

    // ARPG Text
    public static final String ARPG_TEXT_INDENT = "  ";
    public static final String ARPG_TEXT_NULL_LITERAL = "null";
    public static final char ARPG_TEXT_BYTE_ORDER_MARK = '\uFEFF';
    public static final char ARPG_TEXT_ESCAPE_LIMIT = 0x20;
    public static final int ARPG_TEXT_UNICODE_DIGITS = 4;
    public static final int ARPG_TEXT_HEX_RADIX = 16;
    public static final String ARPG_TEXT_BYTES_MARKER = "$bytes:";
    public static final String ARPG_TEXT_BUFFER_KEY = "$buffer";
    public static final String ARPG_TEXT_BUFFER_VALUES_KEY = "values";
    public static final int ARPG_TEXT_BUFFER_KEY_COUNT = 2;
    public static final String ARPG_TEXT_EMPTY_OBJECT = "{}";
    public static final String ARPG_TEXT_EMPTY_ARRAY = "[]";
    public static final String ARPG_TEXT_FIRST_ITEM_BREAK = "\n";
    public static final String ARPG_TEXT_ITEM_BREAK = ",\n";
    public static final String ARPG_TEXT_ESCAPE_QUOTE = "\\\"";
    public static final String ARPG_TEXT_ESCAPE_BACKSLASH = "\\\\";
    public static final String ARPG_TEXT_ESCAPE_BACKSPACE = "\\b";
    public static final String ARPG_TEXT_ESCAPE_FORM_FEED = "\\f";
    public static final String ARPG_TEXT_ESCAPE_NEWLINE = "\\n";
    public static final String ARPG_TEXT_ESCAPE_RETURN = "\\r";
    public static final String ARPG_TEXT_ESCAPE_TAB = "\\t";
    public static final String ARPG_TEXT_ESCAPE_UNICODE = "\\u";

    // Texture Bake Tool
    public static final String TEXTURE_BAKE_TOOL_ASSET_ROOT = "assets";
    public static final String TEXTURE_BAKE_TOOL_FORCE = "force";
    public static final String TEXTURE_BAKE_TOOL_USAGE = String.join("\n",
            "Texture bake tool, run from the project root.",
            "  (no arguments)  Bake every tile under assets/textures whose sources changed into assets/bakedtextures.",
            "  force           Bake every tile, changed or not.");

    // ARPG Tool
    public static final int ARPG_TOOL_MIN_ARGUMENTS = 2;
    public static final int ARPG_TOOL_OUTPUT_ARGUMENT = 2;
    public static final String ARPG_TOOL_REPORT_SEALED = "sealed";
    public static final String ARPG_TOOL_REPORT_OPENED = "opened";
    public static final String ARPG_TOOL_COMMAND_ENCODE = "encode";
    public static final String ARPG_TOOL_COMMAND_DECODE = "decode";
    public static final String ARPG_TOOL_COMMAND_CONVERT = "convert";
    public static final String ARPG_TOOL_COMMAND_EXPORT = "export";
    public static final String ARPG_TOOL_COMMAND_VERIFY = "verify";
    public static final int ARPG_TOOL_EXIT_SUCCESS = 0;
    public static final int ARPG_TOOL_EXIT_FAILURE = 1;
    public static final String ARPG_TOOL_USAGE = String.join("\n",
            "ARPG data tool. Every path is relative to the project root.",
            "  encode <text.json> [file.arpg]  Seal one text file (default target: same name, .arpg).",
            "  decode <file.arpg> [text.json]  Open one sealed file as text (default: print it).",
            "  convert <directory>             Seal every .json below the directory and delete the .json.",
            "  export <directory>              Write a .json text copy beside every .arpg below the directory.",
            "  verify <file-or-directory>      Open every .arpg and report any that fail.");

    // Benchmark
    public static final String BENCHMARK_WORLD_NAME = WorldSetting.STARTING_WORLD;
    public static final int[] BENCHMARK_CHUNK_COORDINATES = {
            27664, 20496, 38928, 27664, 18192, 46096, 26640, 42512,
            109072, 34320, 106000, 13328, 36368, 53264, 57360, 11792
    };
    public static final int BENCHMARK_WARMUP_PASSES = 20;
    public static final int BENCHMARK_MEASURED_PASSES = 40;
    public static final double BENCHMARK_PERCENTILE = 0.95;
    public static final long BENCHMARK_HASH_SEED = 0xCBF29CE484222325L;
    public static final long BENCHMARK_HASH_PRIME = 0x100000001B3L;
    public static final String BENCHMARK_ROUTINE_GENERATION_FORMAT = "Generation (kernel v%d)";
    public static final String BENCHMARK_ROUTINE_MESHING = "Meshing (Java)";
    public static final String BENCHMARK_HEADER_FORMAT = "%nWorld %s: %d corpus chunks, %d generated, "
            + "%d warm-up and %d measured passes, kernels at x86-64-v%d. Times are per chunk.%n"
            + "Routine                    Median ms     P95 ms   Bytes/call   Checksum%n";
    public static final String BENCHMARK_ROW_FORMAT = "%-24s %11.3f %10.3f %12d   %016x%n";
    public static final String BENCHMARK_IDENTICAL = "Every kernel variant produced output identical to the first run.";
    public static final String BENCHMARK_DIFFERENT = "A kernel variant's output differs from the first run's.";
    public static final int BENCHMARK_EXIT_SUCCESS = 0;
    public static final int BENCHMARK_EXIT_FAILURE = 1;
    public static final String BENCHMARK_WINDOW_TITLE = "AdventureRPG — Benchmark";
    public static final int BENCHMARK_WINDOW_WIDTH = 640;
    public static final int BENCHMARK_WINDOW_HEIGHT = 360;

    // Trainer
    public static final String TRAINER_WINDOW_TITLE = "AdventureRPG — Dialogue Trainer";

    // User Settings
    public static final float CAMERA_SHAKE_INTENSITY_MAX = 1f;
    public static final float CAMERA_SHAKE_INTENSITY_MIN = 0f;
    public static final int DETAIL_RADIUS_MAX = 128;
    public static final int DETAIL_RADIUS_MIN = 16;
    public static final float FIELD_OF_VIEW_MAX = 110f;
    public static final float FIELD_OF_VIEW_MIN = 50f;
    public static final float VOLUME_MAX = 1f;
    public static final float VOLUME_MIN = 0f;
    public static final float MOUSE_SENSITIVITY_MAX = 1.0f;
    public static final float MOUSE_SENSITIVITY_MIN = 0.01f;
    public static final int RENDER_DISTANCE_MAX = 112;
    public static final int RENDER_DISTANCE_MIN = 16;
    public static final int TREE_DETAIL_DISTANCE_MAX = 6;
    public static final int TREE_DETAIL_DISTANCE_MIN = 2;
    public static final int TREE_MODEL_DISTANCE_DEFAULT = 500;
    public static final int TREE_MODEL_DISTANCE_MAX = 1500;
    public static final int TREE_MODEL_DISTANCE_MIN = 250;
    public static final int TREE_LOD_LEVEL_COUNT = 8;
    public static final int TREE_LOD_SHARED_DEFAULT = 3;
    public static final int TREE_LOD_SHARED_MIN = 1;
    public static final int TREE_LOD_SHARED_MAX = TREE_LOD_LEVEL_COUNT;
    public static final int CHARACTER_DETAIL_DISTANCE_MAX = 48;
    public static final int CHARACTER_DETAIL_DISTANCE_MIN = 2;
    public static final int TEXTURE_QUALITY_LOW = 0;
    public static final int TEXTURE_QUALITY_MEDIUM = 1;
    public static final int TEXTURE_QUALITY_HIGH = 2;
    public static final int[] TEXTURE_ANISOTROPY_LEVELS = { 1, 2, 4, 8, 16 };
    public static final int TEXTURE_ANISOTROPY_DEFAULT = 8;
    public static final float BLOOM_INTENSITY_MAX = 1f;
    public static final float BLOOM_INTENSITY_MIN = 0f;
    public static final float BRIGHTNESS_MAX = 1.5f;
    public static final float BRIGHTNESS_MIN = 0.5f;
    public static final float CHROMATIC_ABERRATION_MAX = 1f;
    public static final float CHROMATIC_ABERRATION_MIN = 0f;
    public static final float CONTRAST_MAX = 1.5f;
    public static final float CONTRAST_MIN = 0.5f;
    public static final float DEPTH_OF_FIELD_BLUR_MAX = 1f;
    public static final float DEPTH_OF_FIELD_BLUR_MIN = 0f;
    public static final float DEPTH_OF_FIELD_STRENGTH_MAX = 1f;
    public static final float DEPTH_OF_FIELD_STRENGTH_MIN = 0f;
    public static final float DEPTH_OF_FIELD_THIRD_PERSON_STRENGTH_MAX = 1f;
    public static final float DEPTH_OF_FIELD_THIRD_PERSON_STRENGTH_MIN = 0f;
    public static final float FILM_GRAIN_MAX = 1f;
    public static final float FILM_GRAIN_MIN = 0f;
    public static final float OUTLINE_STRENGTH_MAX = 1f;
    public static final float OUTLINE_STRENGTH_MIN = 0f;
    public static final int OUTLINE_THICKNESS_MAX = 3;
    public static final int OUTLINE_THICKNESS_MIN = 1;
    public static final float SATURATION_MAX = 2f;
    public static final float SATURATION_MIN = 0f;
    public static final float VIGNETTE_MAX = 1f;
    public static final float VIGNETTE_MIN = 0f;
    public static final String UNIFORM_CHARACTER_DETAIL = "u_characterDetail";

    // World Scale
    public static final int BIOME_SIZE = 4;
    public static final int BLOCK_PALETTE_THRESHOLD = 512;
    public static final int BLOCK_STORAGE_POOL_CAPACITY = 1024;
    public static final float BLOCK_SIZE = 1.0f;
    public static final int CHUNKS_PER_PIXEL = 32;
    public static final int CHUNK_SIZE = 16;
    public static final int MACRO_CHUNK_SIZE = 16;
    public static final int MEGA_CHUNK_SIZE = 4;
    public static final int HALF_CHUNK_SIZE = CHUNK_SIZE / 2;
    public static final int HALF_MACRO_CHUNK_SIZE = MACRO_CHUNK_SIZE / 2;
    public static final int SUB_BLOCK_DIVISIONS = 2;
    public static final int SUB_VOXEL_RESOLUTION = 16;
    public static final int SUB_VOXEL_CENTER = SUB_VOXEL_RESOLUTION / 2;
    public static final float SUB_VOXEL_SIZE = 1f / SUB_VOXEL_RESOLUTION;
    public static final int WORLD_HEIGHT = 64;
    public static final int WORLD_HEIGHT_BLOCKS = WORLD_HEIGHT * CHUNK_SIZE;

    // Natural Noise
    public static final float NATURAL_DETAIL_NORMAL_AMPLITUDE_BLOCKS = 0.22f;
    public static final float NATURAL_EDGE_WARP_DETAIL_SHARE = 0.5f;
    public static final float NATURAL_EDGE_WARP_HORIZONTAL_BLOCKS = 0.35f;
    public static final float NATURAL_EDGE_WARP_VERTICAL_BLOCKS = 0.18f;
    public static final float NATURAL_GROUND_OFFSET_SMOOTHING = 10.0f;
    public static final float NATURAL_NOISE_CELL_BLOCKS = 2.0f;
    public static final int NATURAL_NOISE_CHANNELS = 4;
    public static final float NATURAL_NOISE_DETAIL_DENSITY_MARGIN_BLOCKS = 12.0f;
    public static final int NATURAL_NOISE_PERIOD_CHUNKS = 4;
    public static final int NATURAL_NOISE_PLANES = 3;
    public static final int NATURAL_NOISE_PERIOD_BLOCKS = NATURAL_NOISE_PERIOD_CHUNKS * CHUNK_SIZE;
    public static final int NATURAL_NOISE_LATTICE_PERIOD =
            (int) (NATURAL_NOISE_PERIOD_BLOCKS / NATURAL_NOISE_CELL_BLOCKS);
    public static final int NATURAL_NOISE_LATTICE_SIZE = NATURAL_NOISE_LATTICE_PERIOD * NATURAL_NOISE_LATTICE_PERIOD;
    public static final float NATURAL_NOISE_PLANE_OFFSET_CELLS = 11.37f;
    public static final long NATURAL_NOISE_SEED = 1592148161L;
    public static final String NATURAL_NOISE_UBO = "NaturalNoiseData";
    public static final String UNIFORM_NATURAL_NOISE_LATTICE = "u_naturalNoiseLattice";

    // Camera
    public static final float CAMERA_FAR_PLANE = 10000f;
    public static final float CAMERA_MAX_PITCH_DEGREES = 89f;
    public static final float CAMERA_MIN_FOV_DEGREES = 1f;
    public static final float CAMERA_MAX_FOV_DEGREES = 179f;
    public static final float CAMERA_MIN_VIEWPORT_DIMENSION = 1f;
    public static final float CAMERA_NEAR_PLANE = 0.1f;

    // Mathematics
    public static final float RIG_SPRING_DIRECTION_EPSILON = 0.000001f;
    public static final float RIG_SLERP_LINEAR_COSINE = 0.9995f;
    public static final float CURVE_KEY_MIN_GAP_SECONDS = 0.01f;
    public static final int CURVE_SOLVE_STEPS = 16;
    public static final double CURVE_SOLVE_EPSILON = 1e-5;

    // Thread \\

    // Threading & Frame Rate
    public static final int AUTO_THREAD_POOL_RESERVED_CORES = 2;
    public static final int DEFAULT_IN_FLIGHT_MULTIPLIER = 3;
    public static final String THREAD_KEY_THREADS = "threads";
    public static final String THREAD_KEY_NAME = "name";
    public static final String THREAD_KEY_SIZE = "size";
    public static final String THREAD_KEY_MAX_IN_FLIGHT = "maxInFlight";
    public static final String THREAD_SIZE_AUTO = "auto";
    public static final String THREAD_NAME_SEPARATOR = "-";
    public static final long THREAD_SHUTDOWN_TIMEOUT_SECONDS = 5L;
    public static final long FRAME_PACING_SLEEP_CHUNK_NANOS = 1_000_000L;
    public static final long FRAME_PACING_SLEEP_THRESHOLD_NANOS = 2_000_000L;
    public static final int MAX_THREAD_POOL_SIZE = 32;
    public static final int MIN_AUTO_THREAD_POOL_SIZE = 2;
    public static final String WORLD_STREAMING_THREAD_NAME = "WorldStreaming";
    public static final String GENERAL_THREAD_NAME = "General";
    public static final long NANOS_PER_MILLI = 1_000_000L;
    public static final long NANOS_PER_SECOND = 1_000_000_000L;
    public static final int TARGET_FRAME_RATE = 60;
    public static final float FIXED_TIME_STEP = 0.02f;
    public static final int MAX_FIXED_STEPS_PER_FRAME = 5;
    public static final double MILLIS_PER_SECOND = 1000.0;
    public static final float MILLIS_PER_SECOND_FLOAT = 1000f;

    // Kernel \\

    // Kernels
    public static final String KERNEL_CAVE_DENSITY = "CaveDensity";
    public static final String[] KERNEL_NAMES = { KERNEL_CAVE_DENSITY };
    public static final int KERNEL_ID_COUNT = 256;
    public static final String KERNEL_LIBRARY_MODULE = "adventurerpg";
    public static final String KERNEL_LIBRARY_NAME = "AdventureRPG";
    public static final String KERNEL_SYMBOL_PREFIX = "ARPG_";
    public static final String KERNEL_ABI_SYMBOL = "ARPG_KernelABI";
    public static final String KERNEL_CPU_LEVEL_SYMBOL = "ARPG_KernelCpuLevel";
    public static final int KERNEL_ABI_VERSION = 1;
    public static final int KERNEL_STATUS_SUCCESS = 0;
    public static final int KERNEL_CPU_LEVEL_V2 = 2;
    public static final int KERNEL_CPU_LEVEL_V3 = 3;
    public static final String[] KERNEL_VARIANT_SUFFIXES = { "", "", "_V2", "_V3" };
    public static final String KERNEL_CPU_LEVEL_PROPERTY = "adventurerpg.kernelCpuLevel";
    public static final int KERNEL_ARGUMENT_SLOTS = 128;
    public static final int KERNEL_ARGUMENT_SLOT_BYTES = Long.BYTES;
    public static final String KERNEL_PROFILER_CALLS_FORMAT = "Kernel %s Calls";
    public static final String KERNEL_PROFILER_MILLIS_FORMAT = "Kernel %s ms";
    public static final String KERNEL_REBUILD_ADVICE = "Rebuild the natives with gradlew core:natives "
            + "(clang and lld from llvm-mingw on the PATH, or the Gradle property adventurerpg.clang).";

    // Window \\

    // Window & Display
    public static final int WINDOW_FALLBACK_DISPLAY_WIDTH = 1920;
    public static final int WINDOW_FALLBACK_DISPLAY_HEIGHT = 1080;
    public static final int WINDOW_FALLBACK_REFRESH_RATE = 60;
    public static final int CURSOR_DEFAULT = 0;
    public static final int CURSOR_RESIZE_H = 1;
    public static final int CURSOR_RESIZE_V = 2;
    public static final int CURSOR_RESIZE_NWSE = 3;
    public static final int CURSOR_RESIZE_NESW = 4;
    public static final int MIN_WINDOW_DIMENSION = 64;
    public static final int WINDOW_POSITION_UNSET = Integer.MIN_VALUE;
    public static final String WINDOW_TITLE = "TerraArcana";
    public static final String LAUNCHER_WINDOW_TITLE = "AdventureRPG";
    public static final String LAUNCHER_EDITOR_WINDOW_TITLE = "AdventureRPG — Editor";
    public static final String GAME_LAUNCHER_WINDOW_TITLE = "AdventureRPG — Launcher";
    public static final int GAME_LAUNCHER_WINDOW_WIDTH = 860;
    public static final int GAME_LAUNCHER_WINDOW_HEIGHT = 800;
    public static final float SCREEN_CLEAR_ALPHA_OPAQUE = 1f;
    public static final float SCREEN_CLEAR_ALPHA_TRANSPARENT = 0f;
    public static final int OPENGL_VERSION_MAJOR = 4;
    public static final int OPENGL_VERSION_MINOR = 1;
    public static final String USER_HOME_PROPERTY = "user.home";
    public static final String PATH_SEPARATOR = "/";
    public static final String[][] AWT_RASTERIZATION_PROPERTIES = {
            { "java.awt.headless", "true" },
            { "sun.java2d.noddraw", "true" },
            { "sun.java2d.d3d", "false" },
            { "sun.java2d.opengl", "false" } };

    // Input \\

    // Input & Bindings
    public static final int BINDING_MOUSE_CODE_OFFSET = 1000;
    public static final int INPUT_KEY_CODE_COUNT = 512;
    public static final int INPUT_MOUSE_BUTTON_COUNT = 8;
    public static final String INPUT_NAME_COMBO_SEPARATOR = " + ";
    public static final String INPUT_NAME_FIELD_SEPARATOR = "_";
    public static final String INPUT_NAME_MOUSE_PREFIX = "Mouse ";
    public static final String INPUT_NAME_UNKNOWN = "Unbound";
    public static final String INPUT_NAME_WORD_SEPARATOR = " ";

    // Profiler \\

    // Profiler
    public static final float BYTES_PER_MEGABYTE = 1024f * 1024f;
    public static final int PROFILER_CAPTURE_FRAMES = 600;
    public static final String PROFILER_COUNTER_DRAW_CALLS = "Draw Calls";
    public static final String PROFILER_COUNTER_TRIANGLES = "Triangles";
    public static final String PROFILER_COUNTER_TEXTURE_TILES = "Texture Tiles Referenced";
    public static final String[] PROFILER_COUNTER_TEXTURE_RESIDENT = {
            "Texture Tiles Resident 128", "Texture Tiles Resident 256", "Texture Tiles Resident 512" };
    public static final String PROFILER_COUNTER_TEXTURE_EVICTIONS = "Texture Evictions";
    public static final String PROFILER_COUNTER_TEXTURE_FALLBACK = "Texture Fallback Tiles";
    public static final String PROFILER_COUNTER_TEXTURE_UPLOADS = "Texture Uploads";
    public static final String PROFILER_COUNTER_TEXTURE_UPLOAD_MILLIS = "Texture Upload ms";
    public static final String PROFILER_DIRECTORY = "Profiler";
    public static final String PROFILER_GPU_FRAME_LABEL = "GPU Frame";
    public static final String PROFILER_GPU_PASS_PREFIX = "Pass: ";
    public static final int PROFILER_GPU_QUERY_GROWTH = 32;
    public static final String PROFILER_GPU_SCREEN_PASS = "Screen";
    public static final int PROFILER_GPU_SLOT_COUNT = 4;
    public static final String PROFILER_GROUP_ENGINE = "Engine";
    public static final String PROFILER_MEMORY_GC_COLLECTIONS = "GC Collections";
    public static final String PROFILER_MEMORY_GC_MILLIS = "GC Time (ms)";
    public static final String PROFILER_MEMORY_HEAP_COMMITTED = "Heap Committed (MB)";
    public static final String PROFILER_MEMORY_HEAP_USED = "Heap Used (MB)";
    public static final String PROFILER_FRAME_LABEL = "Frame";
    public static final int PROFILER_HISTORY_FRAMES = 240;
    public static final float[] PROFILER_PERCENTILES = { 0.5f, 0.95f, 0.99f };
    public static final String PROFILER_REPORT_PREFIX = "Report_";
    public static final String PROFILER_REPORT_TIMESTAMP_PATTERN = "yyyy-MM-dd_HH-mm-ss";
    public static final int PROFILER_REPORT_TOP_ENTRIES = 80;
    public static final String PROFILER_REPORT_KEY_VERSION = "version";
    public static final String PROFILER_REPORT_KEY_FRAME = "frame";
    public static final String PROFILER_REPORT_KEY_PHASES = "phases";
    public static final String PROFILER_REPORT_KEY_GROUPS = "groups";
    public static final String PROFILER_REPORT_KEY_SYSTEMS = "systems";
    public static final String PROFILER_REPORT_KEY_GPU = "gpu";
    public static final String PROFILER_REPORT_KEY_THREADS = "threads";
    public static final String PROFILER_REPORT_KEY_COUNTERS = "counters";
    public static final String PROFILER_REPORT_KEY_MEMORY = "memory";
    public static final String PROFILER_REPORT_KEY_FRAMES = "frames";
    public static final String PROFILER_REPORT_KEY_AVERAGE_MS = "averageMs";
    public static final String PROFILER_REPORT_KEY_AVERAGE_FPS = "averageFps";
    public static final String PROFILER_REPORT_KEY_PEAK_MS = "peakMs";
    public static final String PROFILER_REPORT_KEY_PERCENTILE = "percentile";
    public static final String PROFILER_REPORT_KEY_MS = "ms";
    public static final String PROFILER_REPORT_KEY_PERCENTILES = "percentiles";
    public static final String PROFILER_REPORT_KEY_GROUP = "group";
    public static final String PROFILER_REPORT_KEY_DRAW_CALLS = "drawCalls";
    public static final String PROFILER_REPORT_KEY_TRIANGLES = "triangles";
    public static final String PROFILER_REPORT_KEY_NAME = "name";
    public static final String PROFILER_REPORT_KEY_THREAD_SIZE = "threads";
    public static final String PROFILER_REPORT_KEY_BUSY_MS = "busyMsPerFrame";
    public static final String PROFILER_REPORT_KEY_UTILIZATION = "utilization";
    public static final String PROFILER_REPORT_KEY_TASKS = "tasksPerFrame";
    public static final String PROFILER_REPORT_KEY_IN_FLIGHT = "inFlight";
    public static final String PROFILER_REPORT_KEY_AVERAGE = "average";
    public static final String PROFILER_REPORT_KEY_PEAK = "peak";
    public static final String PROFILER_REPORT_KEY_PER_FRAME_CALLS = "perFrameCalls";
    public static final long PROFILER_UNSTAMPED = Long.MIN_VALUE;

    // Sound \\

    // Sound
    public static final int SOUND_VOICE_COUNT = 64;
    public static final int SOUND_VOICE_SLOT_BITS = 8;
    public static final int SOUND_VOICE_SLOT_MASK = (1 << SOUND_VOICE_SLOT_BITS) - 1;
    public static final int SOUND_VOICE_GENERATION_MASK = 0x7FFFFF;
    public static final int SOUND_MAX_SAMPLE_RATE = 48_000;
    public static final int SOUND_SAMPLE_BITS = 16;
    public static final int SOUND_MONO_CHANNELS = 1;
    public static final int SOUND_STEREO_CHANNELS = 2;
    public static final float SOUND_SAMPLE_SCALE = 32767f;
    public static final float SOUND_SECONDS_PER_MILLI = 0.001f;
    public static final double SOUND_QUARTER_TURN = Math.PI / 2.0;
    public static final float SOUND_LISTENER_FALLBACK_FORWARD_Z = -1f;
    public static final float SOUND_LISTENER_FALLBACK_UP_Y = 1f;
    public static final int SOUND_LISTENER_ORIENTATION_FLOATS = 6;

    // Sound Defaults
    public static final String DEFAULT_SOUND_CATEGORY = "effect";
    public static final float DEFAULT_SOUND_VOLUME = 1f;
    public static final float DEFAULT_SOUND_PITCH = 1f;
    public static final boolean DEFAULT_SOUND_LOOP = false;
    public static final boolean DEFAULT_SOUND_SPATIAL = false;
    public static final boolean DEFAULT_SOUND_MONO = false;
    public static final float DEFAULT_SOUND_LENGTH = 0f;
    public static final float DEFAULT_SOUND_LOOP_CROSSFADE = 0.5f;
    public static final float DEFAULT_SOUND_LOOP_START = 0f;
    public static final float DEFAULT_SOUND_LOOP_END = 0f;
    public static final float DEFAULT_SOUND_REFERENCE_DISTANCE = 4f;
    public static final float DEFAULT_SOUND_MAX_DISTANCE = 48f;
    public static final float DEFAULT_SOUND_ROLLOFF = 1f;

    // Sound Cues
    public static final String SOUND_CUE_PATH = "soundcues";
    public static final long SOUND_CUE_RANDOM_SEED = 0x50554E44L;
    public static final float DEFAULT_SOUND_CUE_VOLUME = 1f;
    public static final float DEFAULT_SOUND_CUE_VOLUME_VARIANCE = 0f;
    public static final float DEFAULT_SOUND_CUE_PITCH = 1f;
    public static final float DEFAULT_SOUND_CUE_PITCH_VARIANCE = 0f;
    public static final float DEFAULT_SOUND_CUE_FADE_SECONDS = 0.5f;

    // Sound Surfaces
    public static final String SOUND_SURFACE_NONE = "";
    public static final String SOUND_SURFACE_CUE_PATH = "surfaces/";
    public static final String SOUND_SURFACE_STEP_CUE = "/Step";
    public static final String SOUND_SURFACE_DIG_CUE = "/Dig";
    public static final String SOUND_SURFACE_BREAK_CUE = "/Break";
    public static final String SOUND_SURFACE_PLACE_CUE = "/Place";
    public static final String SOUND_SURFACE_LEAVES = "leaves";
    public static final String SOUND_SURFACE_DECK = "wood";

    // Sound Cue Names
    public static final String SOUND_CUE_JUMP = "movement/Jump";
    public static final String SOUND_CUE_LAND = "movement/Land";
    public static final String SOUND_CUE_LAND_HARD = "movement/LandHard";
    public static final String SOUND_CUE_WADE = "movement/Wade";
    public static final String SOUND_CUE_SWIM = "movement/Swim";
    public static final String SOUND_CUE_SPLASH = "movement/Splash";
    public static final String SOUND_CUE_SPLASH_BIG = "movement/SplashBig";
    public static final String SOUND_CUE_CLIMB = "movement/Climb";
    public static final String SOUND_CUE_SWING = "combat/Swing";
    public static final String SOUND_CUE_HIT = "combat/Hit";
    public static final String SOUND_CUE_GUARD = "combat/Guard";
    public static final String SOUND_CUE_TURNED = "combat/Turned";
    public static final String SOUND_CUE_DEFEAT = "combat/Defeat";
    public static final String SOUND_CUE_THROW = "combat/Throw";
    public static final String SOUND_CUE_PROJECTILE_BOUNCE = "combat/ProjectileBounce";
    public static final String SOUND_CUE_PICK_UP = "items/PickUp";
    public static final String SOUND_CUE_SET_DOWN = "items/SetDown";
    public static final String SOUND_CUE_CHOP = "trees/Chop";
    public static final String SOUND_CUE_TREE_FALL = "trees/Fall";
    public static final String SOUND_CUE_TREE_LAND = "trees/Land";
    public static final String SOUND_CUE_SHIP_HULL = "ships/Hull";
    public static final String SOUND_CUE_SHIP_WAKE = "ships/Wake";
    public static final String SOUND_CUE_SHIP_SAILS = "ships/Sails";
    public static final String SOUND_CUE_SHIP_RIGGING = "ships/Rigging";
    public static final String SOUND_CUE_SAIL_HOIST = "ships/SailHoist";
    public static final String SOUND_CUE_SAIL_SET = "ships/SailSet";
    public static final String SOUND_CUE_ANCHOR = "ships/Anchor";
    public static final String SOUND_CUE_HELM = "ships/Helm";
    public static final String SOUND_CUE_SHIP_DOOR = "ships/Door";
    public static final String SOUND_CUE_SHIP_GROUND = "ships/Ground";
    public static final String SOUND_CUE_SHIP_LAUNCH = "ships/Launch";
    public static final String SOUND_CUE_SHIPWRIGHT_PLACE = "shipwright/Place";
    public static final String SOUND_CUE_SHIPWRIGHT_REFUSED = "shipwright/Refused";
    public static final String SOUND_CUE_LEVEL_UP = "progression/LevelUp";
    public static final String SOUND_CUE_SKILL = "progression/Skill";
    public static final String SOUND_CUE_PROFESSION = "progression/Profession";

    // Sound Moments
    public static final float SOUND_STEP_STRIDE = 1.1f;
    public static final float SOUND_STEP_STRIDE_PER_SPEED = 0.12f;
    public static final float SOUND_STEP_FIRST_SHARE = 0.6f;
    public static final float SOUND_STEP_SPEED_MIN = 0.4f;
    public static final float SOUND_STEP_SPEED_LOUD = 7f;
    public static final float SOUND_STEP_VOLUME_MIN = 0.45f;
    public static final float SOUND_SWIM_STRIDE = 1.6f;
    public static final float SOUND_HIT_VOLUME_MIN = 0.6f;
    public static final float SOUND_LAND_SPEED_MIN = 3f;
    public static final float SOUND_LAND_SPEED_HARD = 11f;
    public static final float SOUND_SPLASH_SPEED_BIG = 9f;
    public static final float SOUND_SHIP_HEARING_DISTANCE = 96f;
    public static final float SOUND_SHIP_SPEED_FULL = 8f;
    public static final float SOUND_SHIP_TURN_FULL = 0.35f;
    public static final float SOUND_SHIP_WIND_FULL = 12f;
    public static final float SOUND_SHIP_HULL_REST = 0.25f;
    public static final float SOUND_SHIP_GROUND_SPEED_MIN = 1.5f;
    public static final float SOUND_SHIP_GROUND_SPEED_LOUD = 6f;
    public static final float SOUND_SHIP_GROUND_SECONDS = 1.2f;
    public static final float SOUND_PROJECTILE_SPEED_LOUD = 20f;

    // Sound Decoding
    public static final int SOUND_VORBIS_FORMAT_FIELDS = 2;
    public static final int SOUND_VORBIS_FORMAT_CHANNELS = 0;
    public static final int SOUND_VORBIS_FORMAT_SAMPLE_RATE = 1;

    // Music \\

    // Music Notes
    public static final int NOTE_PITCH_MIN = 0;
    public static final int NOTE_PITCH_MAX = 127;
    public static final int NOTE_PITCH_COUNT = 128;
    public static final int NOTE_VELOCITY_MIN = 1;
    public static final int NOTE_VELOCITY_MAX = 127;
    public static final int NOTE_SEMITONES_PER_OCTAVE = 12;
    public static final float NOTE_CENTS_PER_OCTAVE = 1200f;
    public static final float NOTE_DECIBELS_PER_GAIN_DECADE = 20f;
    public static final int NOTE_OCTAVE_OFFSET = 1;
    public static final String[] NOTE_NAMES = { "C", "C#", "D", "D#", "E", "F", "F#", "G", "G#", "A", "A#", "B" };
    public static final String NOTE_LETTERS = "CDEFGAB";
    public static final int[] NOTE_LETTER_STEPS = { 0, 2, 4, 5, 7, 9, 11 };
    public static final String NOTE_ACCIDENTALS = "#b";
    public static final char NOTE_SHARP = '#';
    public static final int NOTE_NAME_MIN_LENGTH = 2;

    // Music Scales
    public static final int[] NOTE_SCALE_MAJOR = { 0, 2, 4, 5, 7, 9, 11 };
    public static final int[] NOTE_SCALE_MINOR = { 0, 2, 3, 5, 7, 8, 10 };
    public static final int[] NOTE_SCALE_HARMONIC_MINOR = { 0, 2, 3, 5, 7, 8, 11 };
    public static final int[] NOTE_SCALE_MELODIC_MINOR = { 0, 2, 3, 5, 7, 9, 11 };
    public static final int[] NOTE_SCALE_MAJOR_PENTATONIC = { 0, 2, 4, 7, 9 };
    public static final int[] NOTE_SCALE_MINOR_PENTATONIC = { 0, 3, 5, 7, 10 };
    public static final int[] NOTE_SCALE_BLUES = { 0, 3, 5, 6, 7, 10 };
    public static final int[] NOTE_SCALE_DORIAN = { 0, 2, 3, 5, 7, 9, 10 };
    public static final int[] NOTE_SCALE_PHRYGIAN = { 0, 1, 3, 5, 7, 8, 10 };
    public static final int[] NOTE_SCALE_LYDIAN = { 0, 2, 4, 6, 7, 9, 11 };
    public static final int[] NOTE_SCALE_MIXOLYDIAN = { 0, 2, 4, 5, 7, 9, 10 };
    public static final int[] NOTE_SCALE_LOCRIAN = { 0, 1, 3, 5, 6, 8, 10 };
    public static final int[] NOTE_SCALE_CHROMATIC = { 0, 1, 2, 3, 4, 5, 6, 7, 8, 9, 10, 11 };

    // Music Note Sets
    public static final String NOTE_SET_PATH = "notesets";
    public static final int NOTE_SET_MAX_TRANSPOSE = 12;
    public static final float NOTE_SET_MAX_TUNE = 100f;
    public static final float NOTE_SET_MIN_VOLUME = -96f;
    public static final float NOTE_SET_MAX_VOLUME = 0f;
    public static final float NOTE_ENVELOPE_MAX_SECONDS = 100f;
    public static final double NOTE_ENVELOPE_CURVE = 2.0;
    public static final int DEFAULT_NOTE_ROUND_ROBIN = 0;
    public static final int DEFAULT_NOTE_ROUND_ROBIN_COUNT = 1;
    public static final float DEFAULT_NOTE_TUNE = 0f;
    public static final float DEFAULT_NOTE_VOLUME = 0f;
    public static final float DEFAULT_NOTE_VELOCITY_TRACKING = 1f;
    public static final float DEFAULT_NOTE_ATTACK = 0f;
    public static final float DEFAULT_NOTE_HOLD = 0f;
    public static final float DEFAULT_NOTE_DECAY = 0f;
    public static final float DEFAULT_NOTE_SUSTAIN = 1f;
    public static final float DEFAULT_NOTE_RELEASE = 0.001f;
    public static final byte NOTE_SET_SAMPLES_UNLOADED = 0;
    public static final byte NOTE_SET_SAMPLES_LOADING = 1;
    public static final byte NOTE_SET_SAMPLES_READY = 2;

    // Music Instruments
    public static final String INSTRUMENT_PATH = "instruments";
    public static final String INSTRUMENT_DISPLAY_NAME_NONE = "";
    public static final int DEFAULT_INSTRUMENT_POLYPHONY = 16;
    public static final float DEFAULT_INSTRUMENT_VOLUME = 1f;
    public static final boolean DEFAULT_INSTRUMENT_PERCUSSION = false;
    public static final int INSTRUMENT_MIDI_PROGRAM_NONE = -1;
    public static final int INSTRUMENT_MIDI_PROGRAM_MAX = 127;
    public static final String ITEM_INSTRUMENT_NONE = "";
    public static final short INSTRUMENT_NONE = 0;

    // Music Sampler
    public static final int SAMPLER_NOTE_COUNT = 32;
    public static final int SAMPLER_NOTE_SLOT_BITS = 8;
    public static final int SAMPLER_NOTE_SLOT_MASK = (1 << SAMPLER_NOTE_SLOT_BITS) - 1;
    public static final int SAMPLER_NOTE_GENERATION_MASK = 0x7FFFFF;
    public static final int SAMPLER_ROUND_ROBIN_MASK = 0x7FFFFFFF;
    public static final float SAMPLER_NOTE_FULL_VOLUME = 1f;
    public static final int SAMPLER_MIX_CHANNELS = 2;

    // Music Songs
    public static final String SONG_PATH = "songs";
    public static final int SONG_TICKS_PER_BEAT = 480;
    public static final int SONG_LANE_COUNT = 16;
    public static final int SONG_LANE_ALL = -1;
    public static final float SONG_BPM_MIN = 20f;
    public static final float SONG_BPM_MAX = 999f;
    public static final double SONG_SECONDS_PER_MINUTE = 60.0;
    public static final int SONG_QUARTER_NOTE_UNIT = 4;
    public static final int SONG_BEATS_PER_BAR_MAX = 32;
    public static final int SONG_BEAT_UNIT_MAX = 32;
    public static final int SONG_KEY_ROOT_MAX = 11;
    public static final int SONG_CLIP_MAX_TRANSPOSE = 48;
    public static final int SONG_NOTE_STRIDE = 4;
    public static final int SONG_NOTE_START = 0;
    public static final int SONG_NOTE_LENGTH = 1;
    public static final int SONG_NOTE_PITCH = 2;
    public static final int SONG_NOTE_VELOCITY = 3;
    public static final String SONG_DISPLAY_NAME_NONE = "";
    public static final String SONG_LANE_NAME_NONE = "";
    public static final String SONG_REFERENCE_NONE = "";
    public static final String SONG_LOOP_SEPARATOR = " > ";
    public static final String SONG_DEFAULT_INSTRUMENT = "FolkHarp";
    public static final short SONG_NONE = 0;
    public static final int DEFAULT_SONG_BEATS_PER_BAR = 4;
    public static final int DEFAULT_SONG_BEAT_UNIT = 4;
    public static final int DEFAULT_SONG_KEY_ROOT = 0;
    public static final float DEFAULT_SONG_LANE_VOLUME = 1f;
    public static final float DEFAULT_SONG_LANE_PAN = 0f;
    public static final boolean DEFAULT_SONG_LANE_MUTED = false;
    public static final boolean DEFAULT_SONG_LANE_SOLO = false;
    public static final int DEFAULT_SONG_CLIP_OFFSET = 0;
    public static final boolean DEFAULT_SONG_CLIP_MUTED = false;
    public static final float DEFAULT_SONG_CLIP_VOLUME = 1f;
    public static final int DEFAULT_SONG_CLIP_TRANSPOSE = 0;

    // Music MIDI
    public static final String SONG_USER_FILE_EXTENSION = "mid";
    public static final int SONG_MIDI_FILE_TYPE = 1;
    public static final int SONG_MIDI_CHANNEL_COUNT = 16;
    public static final int SONG_MIDI_PERCUSSION_CHANNEL = 9;
    public static final int SONG_MIDI_META_TRACK_NAME = 0x03;
    public static final int SONG_MIDI_META_END_OF_TRACK = 0x2F;
    public static final int SONG_MIDI_META_TEMPO = 0x51;
    public static final int SONG_MIDI_META_TIME_SIGNATURE = 0x58;
    public static final int SONG_MIDI_META_KEY_SIGNATURE = 0x59;
    public static final int SONG_MIDI_TEMPO_BYTES = 3;
    public static final int SONG_MIDI_SIGNATURE_BYTES = 2;
    public static final int SONG_MIDI_BYTE_BITS = 8;
    public static final int SONG_MIDI_BYTE_MASK = 0xFF;
    public static final double SONG_MIDI_MICROSECONDS_PER_MINUTE = 60_000_000.0;
    public static final double SONG_MIDI_BPM_SCALE = 1000.0;
    public static final float SONG_MIDI_DEFAULT_BPM = 120f;
    public static final int SONG_MIDI_TIME_SIGNATURE_CLOCKS = 24;
    public static final int SONG_MIDI_TIME_SIGNATURE_32NDS = 8;
    public static final int SONG_MIDI_KEY_FIFTH_STEPS = 7;
    public static final int SONG_MIDI_KEY_MINOR_STEPS = 9;
    public static final int SONG_MIDI_KEY_MAJOR = 0;
    public static final int SONG_MIDI_KEY_MINOR = 1;
    public static final int SONG_MIDI_KEY_SHARPS_MAX = 7;
    public static final int SONG_MIDI_CONTROL_VOLUME = 7;
    public static final int SONG_MIDI_CONTROL_PAN = 10;
    public static final int SONG_MIDI_CONTROL_MAX = 127;
    public static final int SONG_MIDI_PAN_CENTRE = 64;
    public static final int SONG_MIDI_PAN_RANGE = 63;
    public static final int SONG_MIDI_PROGRAM_DEFAULT = 0;
    public static final String SONG_MIDI_LANE_NAME_FORMAT = "Track %d";
    public static final String SONG_MIDI_CHANNEL_NAME_FORMAT = "%s Ch %d";

    // Music Playback
    public static final int SONG_PLAYBACK_HELD_NOTE_COUNT = SAMPLER_NOTE_COUNT;
    public static final int SONG_PLAYBACK_START_TICK = -1;

    // Music Performance
    public static final int PERFORMANCE_KEY_COUNT = 13;
    public static final int PERFORMANCE_KEY_CENTRE = 6;
    public static final int PERFORMANCE_VELOCITY_DEFAULT = 100;
    public static final int PERFORMANCE_VELOCITY_STEP = 10;
    public static final float PERFORMANCE_PLAY_LINGER_SECONDS = 0.4f;

    // Dialogue \\

    // Dialogue
    public static final float[] DIALOGUE_AFFINITY_BANDS = { -50f, -15f, 15f, 50f };
    public static final float DIALOGUE_CONFIDENCE_MIN = 0.3f;
    public static final int DIALOGUE_EXPANSION_DEPTH_MAX = 8;
    public static final int DIALOGUE_FUZZY_FORM_MIN_LENGTH = 5;
    public static final int DIALOGUE_FUZZY_MIN_LENGTH = 4;
    public static final int DIALOGUE_HEARD_FEATURE_CAPACITY = 512;
    public static final int DIALOGUE_HEARD_MAX_LENGTH = 160;
    public static final char DIALOGUE_HEARD_TAG_CLOSE = '}';
    public static final char DIALOGUE_HEARD_TAG_OPEN = '{';
    public static final String DIALOGUE_INTENT_CHAT = "chat";
    public static final String DIALOGUE_INTENT_CONFUSED = "confused";
    public static final String DIALOGUE_INTENT_NOTICED = "noticed";
    public static final String DIALOGUE_INTENT_OVERHEARD = "overheard";
    public static final String DIALOGUE_INTENT_OVERHEARD_PRIVATE = "overheard_private";
    public static final String DIALOGUE_INTENT_STRUCK = "struck";
    public static final String DIALOGUE_LESSON_FILE = "Lessons";
    public static final String DIALOGUE_LINE_CLOSINGS = "}]>";
    public static final String DIALOGUE_LINE_OPENINGS = "{[<";
    public static final char DIALOGUE_LINE_PHRASE_OPEN = '{';
    public static final char DIALOGUE_LINE_VALUE_CLOSE = '>';
    public static final char DIALOGUE_LINE_VALUE_OPEN = '<';
    public static final float DIALOGUE_LINE_WEIGHT_DEFAULT = 1f;
    public static final char DIALOGUE_LINE_WORD_OPEN = '[';
    public static final String DIALOGUE_MARKS = ",.!?;:";
    public static final String DIALOGUE_MOOD_CALM = "calm";
    public static final float DIALOGUE_MOOD_HALF_LIFE_SECONDS = 600f;
    public static final float DIALOGUE_MOOD_THRESHOLD = 0.25f;
    public static final float DIALOGUE_MORALITY_BAND = 0.3f;
    public static final long DIALOGUE_NAME_SALT = 0xBB67AE8584CAA73BL;
    public static final long DIALOGUE_NICKNAME_SALT = 0x243185BE4EE4B28CL;
    public static final String DIALOGUE_PHRASE_NICKNAME = "nickname";
    public static final String DIALOGUE_PHRASE_TOPIC = "topic";
    public static final String DIALOGUE_RELATION_STRANGER = "stranger";
    public static final float DIALOGUE_REPEAT_PENALTY = 4f;
    public static final int DIALOGUE_RESPONSE_FEATURE_CAPACITY = 64;
    public static final char DIALOGUE_SENTENCE_CLOSE = '.';
    public static final String DIALOGUE_SENTENCE_ENDS = ".!?";
    public static final String DIALOGUE_SENTENCE_MARKS = "?!";
    public static final String DIALOGUE_SPEAKER_NAME_DEFAULT = "traveller";
    public static final String DIALOGUE_TAG_FUNCTION = "function";
    public static final String DIALOGUE_TAG_NAME = "name";
    public static final String DIALOGUE_TAG_NOUN = "noun";
    public static final String DIALOGUE_TAG_SEPARATOR = " +";
    public static final String DIALOGUE_TEXT_NONE = "";
    public static final float DIALOGUE_TONE_AFFINITY = 1f;
    public static final float DIALOGUE_TONE_BAND = 0.2f;
    public static final int DIALOGUE_TRAIT_DRAW_TRIES = 4;
    public static final float DIALOGUE_TRAIT_INHERIT_CHANCE = 0.5f;
    public static final long DIALOGUE_TRAIT_INHERIT_SALT = 0x550C7DC3D5FFB4E2L;
    public static final int DIALOGUE_TRAIT_MAX = 8;
    public static final long DIALOGUE_TRAIT_SALT = 0x6A09E667F3BCC908L;
    public static final float DIALOGUE_TRAIT_SCALE_DEFAULT = 1f;
    public static final String DIALOGUE_VOWELS = "aeiou";
    public static final int DIALOGUE_WORDING_CANDIDATES = 4;
    public static final int DIALOGUE_WORDING_FEATURE_CAPACITY = 256;
    public static final String DIALOGUE_WORD_JOINERS = "'-";

    // Quick Replies
    public static final int QUICK_REPLY_OFFERED = 6;
    public static final int QUICK_REPLY_LENGTH_MAX = 32;
    public static final float QUICK_REPLY_OCCASION_FIT = 2f;
    public static final float QUICK_REPLY_TOPIC_FIT = 2f;
    public static final float QUICK_REPLY_SHUFFLE = 0.6f;
    public static final int QUICK_REPLY_SHUFFLE_SHIFT = 8;
    public static final String QUICK_REPLY_OCCASION_ANY = "any";
    public static final String QUICK_REPLY_OCCASION_OPENING = "opening";
    public static final String QUICK_REPLY_OWN_PREFIX = "own_";
    public static final int QUICK_REPLY_SALT = 0x6C44198C;

    // Dialogue Models
    public static final int DIALOGUE_HASH_MIX_FIRST = 0x85EBCA6B;
    public static final int DIALOGUE_HASH_MIX_SECOND = 0xC2B2AE35;
    public static final int DIALOGUE_HASH_MULTIPLIER = 0x9E3779B1;
    public static final int DIALOGUE_RESPONSE_BUCKETS = 1 << 11;
    public static final float DIALOGUE_RESPONSE_RATE = 0.5f;
    public static final float DIALOGUE_RESPONSE_TEMPERATURE = 0.7f;
    public static final long DIALOGUE_ROLL_MULTIPLIER = 0x2545F4914F6CDD1DL;
    public static final float DIALOGUE_ROLL_SCALE = 1f / (1 << 24);
    public static final long DIALOGUE_ROLL_SEED = 0x9E3779B97F4A7C15L;
    public static final int DIALOGUE_SALT_AFFINITY = 0x1B873593;
    public static final int DIALOGUE_SALT_BIAS = 0x27D4EB2F;
    public static final int DIALOGUE_SALT_BIGRAM = 0x165667B1;
    public static final int DIALOGUE_SALT_DRAW = 0x2C1B3C6D;
    public static final int DIALOGUE_SALT_FIRST = 0x297A2D39;
    public static final int DIALOGUE_SALT_INTENT = 0x3C6EF372;
    public static final int DIALOGUE_SALT_LINE = 0x510E527F;
    public static final int DIALOGUE_SALT_MARK = 0x1F83D9AB;
    public static final int DIALOGUE_SALT_MOOD = 0x5BE0CD19;
    public static final int DIALOGUE_SALT_MORALITY = 0x428A2F98;
    public static final int DIALOGUE_SALT_PAIR = 0x71374491;
    public static final int DIALOGUE_SALT_PROFESSION = 0x3956C25B;
    public static final int DIALOGUE_SALT_RELATION = 0x59F111F1;
    public static final int DIALOGUE_SALT_TAG = 0x12835B01;
    public static final int DIALOGUE_SALT_TONE = 0x243185BE;
    public static final int DIALOGUE_SALT_TOPIC = 0x550C7DC3;
    public static final int DIALOGUE_SALT_TRAIT = 0x72BE5D74;
    public static final int DIALOGUE_SALT_UNKNOWN = 0x0FC19DC6;
    public static final int DIALOGUE_SALT_WORD = 0x240CA1CC;
    public static final int DIALOGUE_UNDERSTANDING_BUCKETS = 1 << 14;
    public static final int DIALOGUE_UNDERSTANDING_PASSES = 30;
    public static final float DIALOGUE_UNDERSTANDING_RATE = 2f;
    public static final int DIALOGUE_UNDERSTANDING_STEPS = 4;
    public static final float DIALOGUE_WEIGHT_MAX = 8f;
    public static final int DIALOGUE_WORDING_BUCKETS = 1 << 15;
    public static final float DIALOGUE_WORDING_RATE = 0.5f;
    public static final float DIALOGUE_WORDING_TEMPERATURE = 0.5f;

    // Vehicle \\

    // Vehicles
    public static final float VEHICLE_AIR_DENSITY = 0.001225f;
    public static final float VEHICLE_AIR_SCALE_HEIGHT = 64f;
    public static final int VEHICLE_BRACE_SAMPLES = 13;
    public static final float VEHICLE_DOOR_SWING_SECONDS = 0.5f;
    public static final float VEHICLE_DOWNFLOOD_UPRIGHTNESS = 0.75f;
    public static final float VEHICLE_DRAG_LINEAR_SPEED = 0.5f;
    public static final float VEHICLE_DRY_FLOOD_LIMIT = 0.5f;
    public static final float VEHICLE_FREE_RUDDER_GAIN = 0.1f;
    public static final String VEHICLE_ITEM_MATERIAL = "items/VehicleItemMaterial";
    public static final String VEHICLE_MATERIAL_ICON = "items/InventoryVehicleMaterial";
    public static final float VEHICLE_MAX_SPEED = 30f;
    public static final float VEHICLE_MAX_SPIN = 3f;
    public static final float VEHICLE_PROPELLED_HOIST = 0.05f;
    public static final float VEHICLE_PUMP_UPRIGHTNESS = 0.85f;
    public static final int VEHICLE_QUAD_INT_STRIDE = 1 + RenderSetting.QUAD_VERTEX_COUNT * AXIS_COUNT;
    public static final int VEHICLE_QUAD_SIDES = 2;
    public static final int VEHICLE_RENDER_CHUNK_RADIUS = 12;
    public static final float VEHICLE_SAIL_FURLED_SCALE = 0.08f;
    public static final String VEHICLE_SAVED_PREFIX = "saved/";
    public static final String VEHICLE_SAVE_DIRECTORY = "Vehicles";
    public static final float VEHICLE_SWAMP_SHARE = 0.5f;
    public static final int VEHICLE_SUB_STEPS = 4;
    public static final float VEHICLE_WATER_DENSITY = 1.025f;
    public static final float VEHICLE_WHEEL_TURNS_PER_RUDDER = 6f;

    // Vehicle Drive
    public static final float VEHICLE_ENVELOPE_DRAG = 0.5f;
    public static final float VEHICLE_FULL_TURN = (float) (Math.PI * 2.0);
    public static final float VEHICLE_INFLATION_RATE = 0.1f;
    public static final float VEHICLE_MOTOR_ASTERN_SHARE = 0.5f;
    public static final float VEHICLE_MOTOR_SPIN_RATE = 30f;
    public static final float VEHICLE_PROPELLED_INFLATION = 0.05f;
    public static final float VEHICLE_THROTTLE_RATE = 0.5f;

    // Vehicle Anchors
    public static final float VEHICLE_ANCHOR_BITE = 0.125f;
    public static final float VEHICLE_ANCHOR_CABLE_DAMPING = 2f;
    public static final float VEHICLE_ANCHOR_CABLE_STIFFNESS = 4f;
    public static final float VEHICLE_ANCHOR_HAUL_RATE = 1.5f;
    public static final float VEHICLE_ANCHOR_PAYOUT_RATE = 3f;
    public static final float VEHICLE_ANCHOR_SCOPE = 1.5f;
    public static final float VEHICLE_CABLE_DAMPING = 0.98f;
    public static final int VEHICLE_CABLE_POINTS = 13;
    public static final float VEHICLE_CABLE_HALF_WIDTH = 0.06f;
    public static final String VEHICLE_CABLE_TEXTURE = "items/standard/Rope";
    public static final float VEHICLE_CAPSTAN_TURNS_PER_BLOCK = 1.2f;
    public static final int VEHICLE_ROPE_ITERATIONS = 6;

    // Vehicle Cloth
    public static final float VEHICLE_CLOTH_CLEW_PULL = 0.5f;
    public static final int VEHICLE_CLOTH_COLUMNS = 7;
    public static final float VEHICLE_CLOTH_DAMPING = 0.97f;
    public static final int VEHICLE_CLOTH_ITERATIONS = 4;
    public static final int VEHICLE_CLOTH_ROWS = 6;
    public static final String VEHICLE_DESIGN_NONE = "";
    public static final int VEHICLE_CLOTH_POINTS = VEHICLE_CLOTH_COLUMNS * VEHICLE_CLOTH_ROWS;
    public static final float VEHICLE_CLOTH_WEIGHT = 0.3f;
    public static final float VEHICLE_CLOTH_WIND_DRAG = 1.5f;
    public static final float VEHICLE_FLAG_FLUTTER = 0.6f;
    public static final float VEHICLE_FLAG_FLUTTER_PHASE = 1.1f;
    public static final float VEHICLE_FLAG_FLUTTER_RATE = 9f;

    // Vehicle Categories
    public static final String VEHICLE_CATEGORY_TITLE_SHIP = "Ships";

    // Vehicle Hull
    public static final int VEHICLE_COLUMN_EXTENT_FLOATS = 5;
    public static final int VEHICLE_COLUMN_SUB_VOXELS = 32;
    public static final int VEHICLE_CONTACT_LAYER_STEP = 4;
    public static final int VEHICLE_DRY_CELL_SUB_VOXELS = 8;
    public static final int VEHICLE_HULL_MASK_BAND_CELLS = 2;
    public static final int VEHICLE_MIN_COLUMNS_ACROSS = 4;
    public static final float VEHICLE_PITCH_GYRATION_RATIO = 0.26f;
    public static final float VEHICLE_ROLL_GYRATION_RATIO = 0.38f;
    public static final float VEHICLE_YAW_GYRATION_RATIO = 0.27f;

    // Vehicle Form
    public static final float VEHICLE_ENTRANCE_COEFFICIENT_FINE = 0.5f;
    public static final float VEHICLE_ENTRANCE_SHARE = 0.5f;
    public static final int VEHICLE_FORM_ENTRANCE = 1;
    public static final int VEHICLE_FORM_ENTRY_ANGLE = 2;
    public static final int VEHICLE_FORM_FLOATS = 3;
    public static final int VEHICLE_FORM_SURGE_DRAG = 0;
    public static final float VEHICLE_SURGE_DRAG_BLUNT = 0.012f;
    public static final float VEHICLE_SURGE_DRAG_FINE = 0.002f;

    // Vehicle Float
    public static final float VEHICLE_DRAFT_SINKS = -Float.MAX_VALUE;
    public static final int VEHICLE_FLOAT_SOLVE_STEPS = 24;

    // Vehicle Spawn
    public static final float VEHICLE_SPAWN_CLEARANCE = 6f;

    // Vehicle Ground
    public static final float VEHICLE_GROUND_DAMPING = 20f;
    public static final int VEHICLE_GROUND_ESCAPE_STEPS = 4;
    public static final float VEHICLE_GROUND_FRICTION = 0.6f;
    public static final float VEHICLE_GROUND_FRICTION_SPEED = 0.5f;
    public static final float VEHICLE_GROUND_STIFFNESS = 200f;

    // Vehicle Riders
    public static final float VEHICLE_CLIMB_CREST_HEIGHT = 0.5f;
    public static final float VEHICLE_CLIMB_NONE = -Float.MAX_VALUE;
    public static final float VEHICLE_CLIMB_SIDESTEP_SHARE = 0.4f;
    public static final float VEHICLE_CLIMB_SPEED = 2.4f;
    public static final float VEHICLE_HELM_SLACK = 1f;
    public static final float VEHICLE_HULL_PROBE_HEIGHT = 0.25f;
    public static final int VEHICLE_LADDER_REACH_SUB_VOXELS = 8;
    public static final float VEHICLE_RIDER_REACH = 2f;
    public static final float VEHICLE_RIDER_UNSTICK_LIMIT = 0.5f;

    // Vehicle Defaults
    public static final float DEFAULT_VEHICLE_ANCHOR_HOLD = 0.6f;
    public static final float DEFAULT_VEHICLE_ANCHOR_REACH = 48f;
    public static final float DEFAULT_VEHICLE_BRACE_LIMIT_DEGREES = 50f;
    public static final float DEFAULT_VEHICLE_BRACE_RATE_DEGREES = 8f;
    public static final float DEFAULT_VEHICLE_ENVELOPE_LIFT = 0.25f;
    public static final float DEFAULT_VEHICLE_FLOOD_RATE = 0.06f;
    public static final float DEFAULT_VEHICLE_HEAVE_DRAG = 0.4f;
    public static final float DEFAULT_VEHICLE_HOIST_SECONDS = 6f;
    public static final float DEFAULT_VEHICLE_MOTOR_FORCE = 40f;
    public static final float DEFAULT_VEHICLE_PUMP_RATE = 0.002f;
    public static final float DEFAULT_VEHICLE_RUDDER_FORCE = 3f;
    public static final float DEFAULT_VEHICLE_RUDDER_LIMIT_DEGREES = 35f;
    public static final float DEFAULT_VEHICLE_RUDDER_RATE_DEGREES = 15f;
    public static final float DEFAULT_VEHICLE_SAIL_FORCE = 20f;
    public static final float DEFAULT_VEHICLE_SWAY_DRAG = 0.1f;

    // Rendering Pipeline
    public static final int QUAD_TRIANGLE_COUNT = 2;

    // Shipwright \\

    // Ships
    public static final String SHIP_LINK_NONE = "";
    public static final int SHIP_NAME_MAX_LENGTH = 24;
    public static final String SHIP_NAME_NONE = "";
    public static final String SHIP_PROBLEM_NONE = "";
    public static final int SHIP_TRIANGLE_LIMIT = 24000;

    // Ship Sheet
    public static final int SHIP_AFT_MARGIN = 4;
    public static final int SHIP_DECK_HEIGHT = 5;
    public static final int SHIP_DECK_NONE = -1;
    public static final int SHIP_HEADROOM = 6;
    public static final int SHIP_LEVEL_NONE = -1;
    public static final int SHIP_MAX_DECKS = 10;
    public static final int SHIP_OCTANT_SUB_VOXELS = SUB_VOXEL_RESOLUTION / SUB_BLOCK_DIVISIONS;
    public static final int SHIP_SHEET_HALF_BREADTH = 16;
    public static final int SHIP_SHEET_BREADTH = SHIP_SHEET_HALF_BREADTH * 2;
    public static final int SHIP_SHEET_LENGTH = 120;
    public static final int SHIP_SIDE_COUNT = 2;
    public static final int SHIP_SIDE_PORT = 1;
    public static final int SHIP_SIDE_STARBOARD = 0;

    // Ship Cells
    public static final int SHIP_CELL_LEVEL_MASK = 0xFF;
    public static final int SHIP_CELL_LEVEL_SHIFT = 20;
    public static final int SHIP_CELL_NONE = -1;
    public static final int SHIP_CELL_SPIN_MASK = 0x3;
    public static final int SHIP_CELL_X_MASK = 0x3FF;
    public static final int SHIP_CELL_X_SHIFT = 10;
    public static final int SHIP_CELL_Z_MASK = 0xFF;
    public static final int SHIP_CELL_Z_SHIFT = 2;
    public static final int SHIP_PLACE_FIELDS = 2;

    // Ship Hull
    public static final int SHIP_BULWARK_HEIGHT = 2;
    public static final int SHIP_DECKHOUSE_HEIGHT = 4;
    public static final int SHIP_FITTING_OCTANTS = 2;
    public static final int SHIP_GUN_PLATFORM_SUB_VOXELS = 2;
    public static final int SHIP_GUN_PORT_HEIGHT = 2;
    public static final int SHIP_GUN_PORT_SILL = 2;
    public static final int SHIP_HALF_WALL_HEIGHT = 2;
    public static final int SHIP_HATCH_MAX_OCTANTS = 16;
    public static final int SHIP_GRATE_MAX_OCTANTS = 64;
    public static final int SHIP_HATCH_OCTANTS = 2;
    public static final int SHIP_HULL_LADDER_MIN_RISE = 2;
    public static final int SHIP_HULL_LADDER_RECESS_SUB_VOXELS = 3;
    public static final int SHIP_HULL_LADDER_RUNG_SUB_VOXELS = 2;
    public static final int SHIP_LADDER_HANDHOLD = 2;
    public static final int SHIP_LIP_SUB_VOXELS = 1;
    public static final int SHIP_OPENING_REACH = 3;
    public static final int SHIP_RAILING_CAP_SUB_VOXELS = 2;
    public static final int SHIP_RAILING_CAP_WIDTH_SUB_VOXELS = 4;
    public static final int SHIP_RAILING_HEIGHT = 2;
    public static final int SHIP_RAILING_POST_SUB_VOXELS = 2;
    public static final int SHIP_ROOF_CELL_STRIDE = 3;
    public static final int SHIP_ROOF_RIDGE_HEIGHT = 1 + SHIP_HALF_WALL_HEIGHT;
    public static final int SHIP_ROOF_THICKNESS_SUB_VOXELS = 2;
    public static final int SHIP_ROOF_LAID = -1;
    public static final int SHIP_STAIR_HEADROOM = 2;
    public static final int SHIP_STAIR_MAX_RISE = 12;
    public static final int SHIP_STAIR_WIDTH = 2;
    public static final int SHIP_TUMBLEHOME_OCTANTS = 2;
    public static final int SHIP_WAIST_RAIL_HEIGHT = 2;
    public static final int SHIP_WINDOW_HEIGHT = 2;
    public static final int SHIP_WINDOW_SILL = 2;

    // Ship Float
    public static final float SHIP_BALLAST_DENSITY = 2.6f;
    public static final float SHIP_DRAFT_BEAM_SHARE = 0.4f;
    public static final float SHIP_DRAFT_SHARE = 0.45f;
    public static final float SHIP_MATERIAL_DENSITY_DEFAULT = 0.15f;

    // Ship Limits
    public static final float SHIP_MAX_ENTRY_DEGREES = 60f;
    public static final float SHIP_MIN_LENGTH_BEAM_RATIO = 2f;
    public static final float SHIP_MIN_WATERLINE_LENGTH = 3f;

    // Ship Rig
    public static final int SHIP_BOWSPRIT_DEPTH = 2;
    public static final int SHIP_BOWSPRIT_INBOARD = 4;
    public static final float SHIP_BOWSPRIT_LENGTH_SHARE = 0.2f;
    public static final int SHIP_BOWSPRIT_MAX_LENGTH = 40;
    public static final int SHIP_BOWSPRIT_MIN_HULL_LENGTH = 24;
    public static final int SHIP_BOWSPRIT_MIN_LENGTH = 8;
    public static final int SHIP_BOWSPRIT_RUN = 3;
    public static final int SHIP_CROWS_NEST_GAP = 2;
    public static final int SHIP_CROWS_NEST_TIERS = 3;
    public static final int SHIP_CROWS_NEST_RAIL = 8;
    public static final int SHIP_CROWS_NEST_REACH = 2;
    public static final float SHIP_MAST_BEAM_SHARE = 1.8f;
    public static final float SHIP_MAST_END_TAPER = 0.45f;
    public static final int SHIP_MAST_HEAD = 3;
    public static final float SHIP_MAST_HEIGHT_SHARE = 0.8f;
    public static final int SHIP_MAST_MAX_HEIGHT = 128;
    public static final int SHIP_MAST_MIN_HEIGHT = 18;
    public static final String SHIP_MAST_NAME_PREFIX = "Mast";
    public static final String SHIP_MAST_NAME_SINGLE = "Mainmast";
    public static final String[] SHIP_MAST_NAMES = { "Foremast", "Mainmast", "Mizzenmast", "Jiggermast" };
    public static final int SHIP_MAST_OCTANTS = 2;
    public static final int SHIP_MAST_SPACING_OCTANTS = 6;
    public static final int SHIP_MAX_MASTS = 5;
    public static final int SHIP_RAFT_MAST_HEIGHT = SHIP_MAST_MIN_HEIGHT;
    public static final int SHIP_RAFT_SAIL_HALF_SPAN = 24;
    public static final int SHIP_ROPE_HALF_WIDTH = 1;
    public static final int SHIP_SAIL_CLEARANCE = 5;
    public static final int SHIP_SAIL_MIN_HALF_SPAN = 16;
    public static final int SHIP_SAIL_OFFSET = 4;
    public static final float SHIP_SAIL_SPAN_SHARE = 1f;
    public static final float SHIP_SAIL_TAPER = 0.8f;
    public static final String[] SHIP_SAIL_TIER_NAMES = { "Course", "Topsail", "Topgallant", "Royal" };
    public static final int SHIP_SAIL_TIER_PITCH = 10;
    public static final float SHIP_SHROUD_CURVE = 2f;
    public static final int SHIP_SHROUD_HALF_SPAN = 12;
    public static final int SHIP_STAY_FOOT = 2;
    public static final int SHIP_YARD_OVERHANG = 4;

    // Ship Fittings
    public static final int SHIP_ANCHOR_ARM_SUB_VOXELS = 6;
    public static final int SHIP_ANCHOR_FLUKE_SUB_VOXELS = 4;
    public static final float SHIP_ANCHOR_LENGTH_PER_ANCHOR = 12f;
    public static final int SHIP_ANCHOR_OUTBOARD_SUB_VOXELS = 4;
    public static final float SHIP_ANCHOR_SETBACK_SHARE = 0.15f;
    public static final int SHIP_ANCHOR_SHANK_SUB_VOXELS = 16;
    public static final int SHIP_BOARDING_OUTBOARD_SUB_VOXELS = 1;
    public static final int SHIP_BOARDING_STEP_SUB_VOXELS = 4;
    public static final String SHIP_CANNON_FURNISHING = "ship/Cannon";
    public static final int SHIP_CAPSTAN_BAR_REACH = 14;
    public static final int SHIP_CHANNEL_REACH_SUB_VOXELS = 4;
    public static final int SHIP_CHANNEL_THICKNESS_SUB_VOXELS = 2;
    public static final int SHIP_CAPSTAN_DRUM_HEIGHT = 12;
    public static final int SHIP_DOOR_FACING_TURN = 1;
    public static final String SHIP_DOOR_FURNISHING = "ship/Door";
    public static final int SHIP_FITTING_BOX_STRIDE = BOX_INT_STRIDE + 1;
    public static final int SHIP_FITTING_SPIN = BOX_INT_STRIDE;
    public static final int SHIP_GLASS_FLOOR_BAR_SUB_VOXELS = 2;
    public static final int SHIP_GLASS_FLOOR_PANE_OCTANTS = 2;
    public static final int SHIP_GRATE_GAP_SUB_VOXELS = 3;
    public static final int SHIP_GRATE_SLAT_SUB_VOXELS = 1;
    public static final float SHIP_HATCH_OPEN_DEGREES = 110f;
    public static final int SHIP_LADDER_INSET_SUB_VOXELS = 1;
    public static final int SHIP_LADDER_RAIL_SUB_VOXELS = 2;
    public static final int SHIP_LID_BATTEN_COUNT = 2;
    public static final int SHIP_LID_BATTEN_SUB_VOXELS = 2;
    public static final int SHIP_LID_FRAME_SUB_VOXELS = 2;
    public static final int SHIP_LID_GAP_SUB_VOXELS = 1;
    public static final int SHIP_LID_RECESS_SUB_VOXELS = 1;
    public static final int SHIP_LID_SLAT_SUB_VOXELS = 2;
    public static final int SHIP_LID_THICKNESS_SUB_VOXELS = 3;
    public static final int SHIP_MAX_ANCHORS = 4;
    public static final int SHIP_PANE_SUB_VOXELS = 2;
    public static final int SHIP_PORTHOLE_FILLET_SUB_VOXELS = 2;
    public static final int SHIP_PORTHOLE_FRAME_SUB_VOXELS = 1;
    public static final int SHIP_PORT_LINING_FACES = 4;
    public static final int SHIP_PORT_LINING_SUB_VOXELS = 1;
    public static final float SHIP_PORT_OPEN_DEGREES = 80f;
    public static final int SHIP_RUDDER_DEPTH = 2;
    public static final int SHIP_RUDDER_HALF_THICKNESS = 3;
    public static final int SHIP_WHEEL_HANDLE_REACH = 12;
    public static final int SHIP_WHEEL_HEIGHT = 16;
    public static final int SHIP_WHEEL_RADIUS = 9;
    public static final int SHIP_WHEEL_THICKNESS = 2;

    // Ship Drives
    public static final int SHIP_CONSOLE_DESK_SUB_VOXELS = 4;
    public static final int SHIP_CONSOLE_HEIGHT = 14;
    public static final int SHIP_ENGINE_OCTANTS = 2;
    public static final float SHIP_ENVELOPE_BEAM_SHARE = 1.2f;
    public static final float SHIP_ENVELOPE_BELLY_SHARE = 0.7f;
    public static final int SHIP_ENVELOPE_CLEARANCE = 4;
    public static final float SHIP_ENVELOPE_LENGTH_SHARE = 0.85f;
    public static final float SHIP_ENVELOPE_MAX_RADIUS_SHARE = 0.2f;
    public static final int SHIP_ENVELOPE_MIN_TETHER_PAIRS = 2;
    public static final float SHIP_ENVELOPE_SKIN_MASS = 0.002f;
    public static final int SHIP_ENVELOPE_RINGS = 16;
    public static final int SHIP_ENVELOPE_SEGMENTS = 16;
    public static final int SHIP_ENVELOPE_TETHER_SPACING = 24;
    public static final int SHIP_FAN_HUB_SUB_VOXELS = 4;
    public static final int SHIP_FAN_PYLON_OCTANTS = 6;
    public static final int SHIP_FAN_RADIUS_SUB_VOXELS = 28;
    public static final int SHIP_MAX_SCREWS = 3;
    public static final int SHIP_MOTOR_BLADE_SUB_VOXELS = 2;
    public static final int SHIP_OUTBOARD_HEAD_SUB_VOXELS = 6;
    public static final int SHIP_OUTBOARD_RADIUS_SUB_VOXELS = 7;
    public static final int SHIP_OUTBOARD_SHAFT_SUB_VOXELS = 2;
    public static final int SHIP_SCREW_RADIUS_SUB_VOXELS = 7;
    public static final int SHIP_SCREW_SPACING = 3;
    public static final String[] SHIP_DRIVE_KEYS = { "inboard_motors", "outboard_motors", "fans", "envelopes" };

    // Ship Styles
    public static final String SHIP_STYLE_AS_BUILT = "";
    public static final int SHIP_STYLE_BAND_HEIGHT = 1;
    public static final int SHIP_STYLE_BAND_MAX_HEIGHT = 8;
    public static final int SHIP_STYLE_HULL_BANDS = 4;
    public static final String[] SHIP_STYLE_BAND_SUFFIXES = {
            "Bottom", "Band", "Topsides", "Upperworks", "", "", "", "", "", "", "", "", "", "" };
    public static final int SHIP_STYLE_MATERIAL_WARNING = 8;
    public static final String SHIP_STYLE_PATH = "shipstyles";

    // Ship Designs
    public static final int SHIP_DESIGN_SIZE = 128;
    public static final String SHIP_DESIGN_KEY_SAILS = "sail_design";
    public static final String SHIP_DESIGN_KEY_FLAG = "flag_design";
    public static final String SHIP_DESIGN_PACK = "designs";
    public static final String SHIP_DESIGN_SAVED_PACK = "saved";
    public static final String SHIP_DESIGN_SAVE_DIRECTORY = "Designs";
    public static final String SHIP_DESIGN_BAKE_DIRECTORY = "Baked";
    public static final String SHIP_DESIGN_PICTURE_ALIAS = "A";
    public static final String SHIP_DESIGN_PICTURE_SEPARATOR = "_";
    public static final String SHIP_DESIGN_DOCUMENT_PREFIX = "ship_design/";
    public static final int SHIP_DESIGN_GROUND = 0xFFFFFFFF;
    public static final String SHIP_DESIGN_UNNAMED = "Untitled";
    public static final int[] SHIP_DESIGN_PALETTE = {
            0x000000, 0x000040, 0x000080, 0x0000BF, 0x0000FF, 0x004000, 0x004040, 0x004080,
            0x0040BF, 0x0040FF, 0x008000, 0x008040, 0x008080, 0x0080BF, 0x0080FF, 0x00BF00,
            0x00BF40, 0x00BF80, 0x00BFBF, 0x00BFFF, 0x00FF00, 0x00FF40, 0x00FF80, 0x00FFBF,
            0x00FFFF, 0x400000, 0x400040, 0x400080, 0x4000BF, 0x4000FF, 0x404000, 0x404040,
            0x404080, 0x4040BF, 0x4040FF, 0x408000, 0x408040, 0x408080, 0x4080BF, 0x4080FF,
            0x40BF00, 0x40BF40, 0x40BF80, 0x40BFBF, 0x40BFFF, 0x40FF00, 0x40FF40, 0x40FF80,
            0x40FFBF, 0x40FFFF, 0x800000, 0x800040, 0x800080, 0x8000BF, 0x8000FF, 0x804000,
            0x804040, 0x804080, 0x8040BF, 0x8040FF, 0x808000, 0x808040, 0x808080, 0x8080BF,
            0x8080FF, 0x80BF00, 0x80BF40, 0x80BF80, 0x80BFBF, 0x80BFFF, 0x80FF00, 0x80FF40,
            0x80FF80, 0x80FFBF, 0x80FFFF, 0xBF0000, 0xBF0040, 0xBF0080, 0xBF00BF, 0xBF00FF,
            0xBF4000, 0xBF4040, 0xBF4080, 0xBF40BF, 0xBF40FF, 0xBF8000, 0xBF8040, 0xBF8080,
            0xBF80BF, 0xBF80FF, 0xBFBF00, 0xBFBF40, 0xBFBF80, 0xBFBFBF, 0xBFBFFF, 0xBFFF00,
            0xBFFF40, 0xBFFF80, 0xBFFFBF, 0xBFFFFF, 0xFF0000, 0xFF0040, 0xFF0080, 0xFF00BF,
            0xFF00FF, 0xFF4000, 0xFF4040, 0xFF4080, 0xFF40BF, 0xFF40FF, 0xFF8000, 0xFF8040,
            0xFF8080, 0xFF80BF, 0xFF80FF, 0xFFBF00, 0xFFBF40, 0xFFBF80, 0xFFBFBF, 0xFFBFFF,
            0xFFFF00, 0xFFFF40, 0xFFFF80, 0xFFFFBF, 0xFFFFFF, 0x202020, 0x606060, 0xDFDFDF };

    // Ship Design Easel
    public static final int SHIP_DESIGN_BRUSH_SIZE_DEFAULT = 2;
    public static final int SHIP_DESIGN_BRUSH_SIZE_MAX = 24;
    public static final int SHIP_DESIGN_BRUSH_SIZE_MIN = 0;
    public static final float SHIP_DESIGN_BRUSH_STRENGTH = 1f;
    public static final int SHIP_DESIGN_SWATCHES_PER_ROW = 16;

    // Ship Design Easel Text
    public static final String SHIP_DESIGN_NAME_UNNAMED = "Unnamed design - click to name";
    public static final String SHIP_DESIGN_STATUS_DELETED = "Deleted ";
    public static final String SHIP_DESIGN_STATUS_LAYER_ADDED = "Layer added: ";
    public static final String SHIP_DESIGN_STATUS_LAYER_FULL = "A design holds at most " + ImageSetting.IMAGE_MAX_LAYERS
            + " layers";
    public static final String SHIP_DESIGN_STATUS_LAYER_LAST = "A design keeps at least one layer";
    public static final String SHIP_DESIGN_STATUS_LAYER_REMOVED = "Layer deleted: ";
    public static final String SHIP_DESIGN_STATUS_NEW = "A new design, a white ground on its one layer";
    public static final String SHIP_DESIGN_STATUS_NOT_DELETED = "The design could not be deleted";
    public static final String SHIP_DESIGN_STATUS_NOT_SAVED = "Not saved: ";
    public static final String SHIP_DESIGN_STATUS_NO_NAME = "name the design first";
    public static final String SHIP_DESIGN_STATUS_NOT_WRITTEN = "the design could not be written";
    public static final String SHIP_DESIGN_STATUS_OPENED = "Opened ";
    public static final String SHIP_DESIGN_STATUS_SAVED = "Saved; it goes on sails and flags at the drafting table: ";
    public static final String SHIP_DESIGN_STATUS_UNREADABLE = "Could not read ";
    public static final String SHIP_DESIGN_TEXT_BRUSH = "Brush ";
    public static final String SHIP_DESIGN_TEXT_COLOR = "Colour ";
    public static final String SHIP_DESIGN_TEXT_HINT =
            "Left paints with the tool, right erases; Q/F turns the brush, Page Up/Down sizes it";
    public static final String SHIP_DESIGN_TEXT_LAYER_HIDDEN = " (hidden)";
    public static final String SHIP_DESIGN_TEXT_NONE_KEPT = "No designs kept yet";
    public static final String SHIP_DESIGN_TEXT_TEXEL = "Texel ";
    public static final String SHIP_DESIGN_TEXT_UNSAVED_CHANGES = " has unsaved changes. Save it first?";
    public static final String SHIP_DESIGN_TOOL_BRUSH = "Brush";
    public static final String SHIP_DESIGN_TOOL_ERASE = "Erase";
    public static final String SHIP_DESIGN_TOOL_FILL = "Fill";
    public static final String SHIP_DESIGN_TOOL_PICK = "Pick";

    // Ship Design Easel Menus
    public static final int SHIP_DESIGN_ENTRY_CANVAS = 0;
    public static final int SHIP_DESIGN_ENTRY_NAME = 1;
    public static final int SHIP_DESIGN_ENTRY_STATUS = 2;
    public static final int SHIP_DESIGN_ENTRY_HINT = 3;
    public static final int SHIP_DESIGN_ENTRY_INSPECT = 4;
    public static final int SHIP_DESIGN_ENTRY_SWATCHES = 5;
    public static final int SHIP_DESIGN_ENTRY_LAYERS = 6;
    public static final int SHIP_DESIGN_ENTRY_TOOLS = 7;
    public static final int SHIP_DESIGN_ENTRY_COLOR = 8;
    public static final int SHIP_DESIGN_ENTRY_DESIGN_LIST = 0;
    public static final String SHIP_DESIGN_MENU_CONFIRM = "Easel/Confirm";
    public static final String SHIP_DESIGN_MENU_DESIGNS = "Easel/Designs";
    public static final String SHIP_DESIGN_MENU_EASEL = "Easel/Easel";
    public static final String SHIP_DESIGN_MENU_NOTICE = "Easel/Notice";
    public static final String SHIP_DESIGN_ELEMENT_LAYER_EYE = "easel_layer_row_eye";
    public static final String SHIP_DESIGN_ELEMENT_LAYER_LABEL = "easel_layer_row_label";
    public static final String SHIP_DESIGN_ELEMENT_LAYER_PICK = "easel_layer_row_pick";
    public static final String SHIP_DESIGN_ELEMENT_DESIGN_ROW_LABEL = "easel_design_row_label";
    public static final String SHIP_DESIGN_TEMPLATE_DESIGN_ROW = "Easel/easel_design_row";
    public static final String SHIP_DESIGN_TEMPLATE_LAYER_ROW = "Easel/easel_layer_row";
    public static final String SHIP_DESIGN_TEMPLATE_SWATCH = "Easel/easel_swatch";
    public static final String SHIP_DESIGN_TEMPLATE_SWATCH_ROW = "Easel/easel_swatch_row";

    // Ship Flag
    public static final int SHIP_FLAG_HEIGHT_SUB_VOXELS = 20;
    public static final int SHIP_FLAG_LENGTH_SUB_VOXELS = 32;
    public static final int SHIP_FLAG_STAFF_OCTANTS = 4;
    public static final int SHIP_FLAG_STAFF_SUB_VOXELS = 2;

    // Ship Parts
    public static final String SHIP_PART_ANCHOR = "Anchor";
    public static final String SHIP_PART_BOARDING_LADDERS = "BoardingLadders";
    public static final String SHIP_PART_BOARDING_ROPES = "BoardingRopes";
    public static final String SHIP_PART_BOARDING_STEPS = "BoardingSteps";
    public static final String SHIP_PART_BOTTOM = "Bottom";
    public static final String SHIP_PART_BOWSPRIT = "Bowsprit";
    public static final String SHIP_PART_BULWARK = "Bulwark";
    public static final String SHIP_PART_CAPSTAN = "Capstan";
    public static final String SHIP_PART_CHANNELS = "Channels";
    public static final String SHIP_PART_DECKS = "Decks";
    public static final String SHIP_PART_GLASS = "Glass";
    public static final String SHIP_PART_GLASS_FLOOR = "GlassFloor";
    public static final String SHIP_PART_GLASS_FLOOR_FRAME = "GlassFloorFrame";
    public static final String SHIP_PART_GRATE = "Grate";
    public static final String SHIP_PART_GUN_PLATFORMS = "GunPlatforms";
    public static final String SHIP_PART_HATCH = "Hatch";
    public static final String SHIP_PART_HULL = "Hull";
    public static final String SHIP_PART_LADDERS = "Ladders";
    public static final String SHIP_PART_MAST_LADDER_RAILS_SUFFIX = "LadderRails";
    public static final String SHIP_PART_MAST_LADDER_SUFFIX = "Ladder";
    public static final String SHIP_PART_LADDER_RAILS = "LadderRails";
    public static final String SHIP_PART_LIPS = "Lips";
    public static final String SHIP_PART_PORTHOLES = "Portholes";
    public static final String SHIP_PART_PORT_LID = "PortLid";
    public static final String SHIP_PART_PORT_LININGS = "PortLinings";
    public static final String SHIP_PART_CONSOLE = "Console";
    public static final String SHIP_PART_ENGINES = "Engines";
    public static final String SHIP_PART_ENVELOPE = "Envelope";
    public static final String SHIP_PART_FAN = "Fan";
    public static final String SHIP_PART_FAN_PYLONS = "FanPylons";
    public static final String SHIP_PART_FLAG = "Flag";
    public static final String SHIP_PART_FLAG_STAFF = "FlagStaff";
    public static final String SHIP_PART_HULL_LADDERS = "HullLadders";
    public static final String SHIP_PART_HULL_LADDER_BACKS = "HullLadderBacks";
    public static final String SHIP_PART_MOORING = "EnvelopeMooring";
    public static final String SHIP_PART_OUTBOARD = "Outboard";
    public static final String SHIP_PART_OUTBOARD_MOUNTS = "OutboardMounts";
    public static final String SHIP_PART_SCREW = "Screw";
    public static final String SHIP_PART_TETHERS = "Tethers";
    public static final String SHIP_PART_RAILS = "Rails";
    public static final String SHIP_PART_ROOFS = "Roofs";
    public static final String SHIP_PART_RUDDER = "Rudder";
    public static final String SHIP_PART_SHROUDS_SUFFIX = "Shrouds";
    public static final String SHIP_PART_STAIRS = "Stairs";
    public static final String SHIP_PART_STAYS = "Stays";
    public static final String SHIP_PART_TOPS = "Tops";
    public static final String SHIP_PART_WALLS = "Walls";
    public static final String SHIP_PART_WEATHER_DECK = "WeatherDeck";
    public static final String SHIP_PART_WHEEL = "Wheel";
    public static final String SHIP_PART_WHEEL_STAND = "WheelStand";
    public static final String SHIP_PART_YARD_SUFFIX = "Yard";

    // Ship Textures
    public static final String SHIP_TEXTURE_DECK = "items/standard/OakPlanks";
    public static final String SHIP_TEXTURE_FLAG = "items/standard/Canvas";
    public static final String SHIP_TEXTURE_GLASS = "items/standard/ShipGlass";
    public static final String SHIP_TEXTURE_HULL = "items/standard/Oak";
    public static final String SHIP_TEXTURE_IRON = "items/standard/Iron";
    public static final String SHIP_TEXTURE_RATLINES = "items/standard/Ratlines";
    public static final String SHIP_TEXTURE_ROOF = "items/standard/Shingle";
    public static final String SHIP_TEXTURE_ROPE = "items/standard/Rope";
    public static final String SHIP_TEXTURE_RUNGS = "items/standard/Rungs";
    public static final String SHIP_TEXTURE_SAIL = "items/standard/Canvas";
    public static final String SHIP_TEXTURE_SPAR = "items/standard/PineHeartwood";
    public static final String SHIP_TEXTURE_WALL = "items/standard/OakHeartwood";
    public static final String[] SHIP_MATERIAL_TEXTURES = {
            SHIP_TEXTURE_HULL, SHIP_TEXTURE_DECK, SHIP_TEXTURE_WALL, SHIP_TEXTURE_SPAR, SHIP_TEXTURE_SAIL,
            SHIP_TEXTURE_ROPE };
    public static final float[] SHIP_MATERIAL_DENSITIES = { 0.2f, 0.15f, 0.15f, 0.08f, 0.05f, 0.05f };

    // Shipwright
    public static final float SHIPWRIGHT_BREEZE_WIND = WeatherSetting.DEFAULT_SEASON_BASE_WIND_SPEED;
    public static final float SHIPWRIGHT_GALE_WIND = WeatherSetting.DEFAULT_SEASON_BASE_WIND_SPEED * 2.5f;
    public static final String SHIPWRIGHT_FURNISHING_FOLDER = "";
    public static final float SHIPWRIGHT_STABILITY_MAX_DEGREES = 90f;
    public static final float SHIPWRIGHT_STABILITY_STEP_DEGREES = 5f;
    public static final float SHIPWRIGHT_SURVEY_DELAY = 0.35f;
    public static final float SHIPWRIGHT_TENDER_DEGREES = 30f;

    // Shipwright Unlocks
    public static final String SHIPWRIGHT_UNLOCK_AS_BUILT = "as_built";
    public static final String SHIPWRIGHT_UNLOCK_CAPSTAN = "capstan";
    public static final String SHIPWRIGHT_UNLOCK_CONSOLE = "console";
    public static final String SHIPWRIGHT_UNLOCK_DESIGN = "design";
    public static final String SHIPWRIGHT_UNLOCK_HELM = "helm";
    public static final String SHIPWRIGHT_UNLOCK_MAST = "mast";
    public static final String SHIPWRIGHT_UNLOCK_MIRRORED = "mirrored";
    public static final String SHIPWRIGHT_UNLOCK_ONE_SIDE = "one_side";
    public static final String SHIPWRIGHT_UNLOCK_PREFIX = "shipwright/";

    // Shipwright Options
    public static final int SHIPWRIGHT_OPTION_MIRRORED = 0;
    public static final int SHIPWRIGHT_OPTION_ONE_SIDE = 1;

    // Shipwright Items
    public static final int SHIPWRIGHT_ITEM_CAPSTAN = 1;
    public static final int SHIPWRIGHT_ITEM_CONSOLE = 2;
    public static final int SHIPWRIGHT_ITEM_DRIVES = 3;
    public static final int SHIPWRIGHT_ITEM_FURNISHINGS = SHIPWRIGHT_ITEM_DRIVES + 4;
    public static final int SHIPWRIGHT_ITEM_HELM = 0;

    // Shipwright Catalogue
    public static final int SHIPWRIGHT_CATALOGUE_COLUMNS = 8;
    public static final float SHIPWRIGHT_ICON_ZOOM = 1.3f;
    public static final int SHIPWRIGHT_PREVIEW_MAST_OCTANTS = 12;
    public static final int[] SHIPWRIGHT_PREVIEW_BAND_SUB_VOXELS = { 8, 3, 10, 7 };
    public static final int SHIPWRIGHT_PREVIEW_ORIGIN_SUB_VOXELS = 16;
    public static final int SHIPWRIGHT_PREVIEW_SPAN_OCTANTS = 4;

    // Shipwright Cursor
    public static final float SHIPWRIGHT_CURSOR_REPEAT_DELAY = 0.3f;
    public static final float SHIPWRIGHT_CURSOR_REPEAT_INTERVAL = 0.05f;

    // Shipwright Draft
    public static final int SHIPWRIGHT_GAUGE_MARGIN = 2;
    public static final int SHIPWRIGHT_GAUGE_WIDTH = 2;
    public static final int SHIPWRIGHT_GAUGE_X = 1;
    public static final int SHIPWRIGHT_INK_SCALE = 4;
    public static final float SHIPWRIGHT_SAIL_PLAN_SHARE = 0.7f;
    public static final int SHIPWRIGHT_SHEET_TEXELS_X = 512;
    public static final int SHIPWRIGHT_SHEET_TEXELS_Y = 128;
    public static final int SHIPWRIGHT_SIDE_TEXELS_X = 512;
    public static final int SHIPWRIGHT_SIDE_TEXELS_Y = 384;
    public static final int SHIPWRIGHT_TOP_TEXELS_X = 512;
    public static final int SHIPWRIGHT_TOP_TEXELS_Y = 128;
    public static final float SHIPWRIGHT_VIEW_SHADE_FAR = 0.55f;
    public static final int SHIPWRIGHT_VIEW_SUB_VOXELS = 4;

    // Shipwright Ink
    public static final int SHIPWRIGHT_INK_ABOVE = 0x8A2B2040;
    public static final int SHIPWRIGHT_INK_BELOW = 0x1F3A6850;
    public static final int SHIPWRIGHT_INK_BOARDING = 0xA8823EFF;
    public static final int SHIPWRIGHT_INK_CANNON = 0x454A52FF;
    public static final int SHIPWRIGHT_INK_DOOR = 0xB0302AFF;
    public static final int SHIPWRIGHT_INK_DRIVE = 0x3A5A7AFF;
    public static final int SHIPWRIGHT_INK_ENVELOPE = 0xB8C4CCFF;
    public static final int SHIPWRIGHT_INK_FACING = 0xF2C230FF;
    public static final int SHIPWRIGHT_INK_FITTING = 0xD07A1EFF;
    public static final int SHIPWRIGHT_INK_FLOOR = 0xC8A876C0;
    public static final int SHIPWRIGHT_INK_FURNITURE = 0x7A4C9AFF;
    public static final int SHIPWRIGHT_INK_GAUGE_EMPTY = 0xE8DCC0C0;
    public static final int SHIPWRIGHT_INK_GAUGE_FRAME = 0x2A2018FF;
    public static final int SHIPWRIGHT_INK_GAUGE_WATER = 0x2E6EA8FF;
    public static final int SHIPWRIGHT_INK_GHOST = 0x52B8F0A0;
    public static final int SHIPWRIGHT_INK_GLASS_FLOOR = 0x7FC8E8FF;
    public static final int SHIPWRIGHT_INK_GHOST_BLOCKED = 0xD03030A0;
    public static final int SHIPWRIGHT_INK_GRATING = 0x4A3220FF;
    public static final int SHIPWRIGHT_INK_HALF_WALL = 0xA07A50FF;
    public static final int SHIPWRIGHT_INK_GRATE = 0x6B5233FF;
    public static final int SHIPWRIGHT_INK_HATCH = 0x8C6A3EFF;
    public static final int SHIPWRIGHT_INK_HIGHLIGHT = 0xFF7A1AFF;
    public static final int SHIPWRIGHT_INK_HINGE = 0x1A1008FF;
    public static final int SHIPWRIGHT_INK_LADDER = 0x5A8A3AFF;
    public static final int SHIPWRIGHT_INK_LIP = 0x9C7A56FF;
    public static final int SHIPWRIGHT_INK_MAST = 0x101010FF;
    public static final int SHIPWRIGHT_INK_OUTLINE = 0x2A1A10C0;
    public static final int SHIPWRIGHT_INK_PANE = 0xEAF6FFFF;
    public static final int SHIPWRIGHT_INK_PICKED_MAST = 0xE0B030FF;
    public static final int SHIPWRIGHT_INK_PLATFORM = 0x5E4630FF;
    public static final int SHIPWRIGHT_INK_RAIL = 0x4A3020FF;
    public static final int SHIPWRIGHT_INK_RAILING = 0x7A5230FF;
    public static final int SHIPWRIGHT_INK_ROOF = 0x5B6170C0;
    public static final int SHIPWRIGHT_INK_RUNG = 0x2E3A1EFF;
    public static final int SHIPWRIGHT_INK_SHELL = 0x2A2018FF;
    public static final int SHIPWRIGHT_INK_STAIRS = 0x3E7A3AFF;
    public static final int SHIPWRIGHT_INK_STAIR_HIGH = 0x2E5E2AFF;
    public static final int SHIPWRIGHT_INK_STAIR_LOW = 0x8CCB72FF;
    public static final int SHIPWRIGHT_INK_TREAD = 0x1E3A1AFF;
    public static final int SHIPWRIGHT_INK_WAIST = 0x3B2A1EA0;
    public static final int SHIPWRIGHT_INK_WALL = 0x6B4426FF;
    public static final int SHIPWRIGHT_INK_WELL = 0x2A201850;
    public static final int SHIPWRIGHT_INK_WINDOW = 0x7FC8E8FF;

    // Shipwright Views
    public static final int SHIPWRIGHT_COLOR_CARGO = 0x7A4C9AFF;
    public static final int SHIPWRIGHT_COLOR_DEFAULT = 0x8A8A8AFF;
    public static final int SHIPWRIGHT_COLOR_SAIL_PLAN = 0xC4B48CB0;
    public static final int SHIPWRIGHT_COLOR_SEA = 0x4F86B060;
    public static final int SHIPWRIGHT_COLOR_WATERLINE = 0x2E7BC8FF;
    public static final int[] SHIPWRIGHT_VIEW_COLORS = {
            0x6B4426FF, 0xB38B5AFF, 0x8A5A32FF, 0xC9A36AFF, 0xEDE3CCFF, 0x3A2A1AFF };

    // Shipwright Tabs
    public static final String SHIPWRIGHT_SECTION_CLIMBS = "Stairs & Ladders";
    public static final String SHIPWRIGHT_SECTION_DESIGNS = "Designs";
    public static final String SHIPWRIGHT_SECTION_DRIVES = "Drives";
    public static final String SHIPWRIGHT_SECTION_FLOORS = "Floors";
    public static final String SHIPWRIGHT_SECTION_GUNS = "Gunnery";
    public static final String SHIPWRIGHT_SECTION_HULL = "Hull";
    public static final String SHIPWRIGHT_SECTION_MASTS = "Masts";
    public static final String SHIPWRIGHT_SECTION_STYLES = "Styles";
    public static final String SHIPWRIGHT_SECTION_OPENINGS = "Doors & Windows";
    public static final String SHIPWRIGHT_SECTION_WALLS = "Walls";
    public static final String SHIPWRIGHT_TAB_FITTINGS = "Fittings";
    public static final String SHIPWRIGHT_TAB_FURNITURE = "Furniture";
    public static final String SHIPWRIGHT_TAB_HULL = "Hull";
    public static final String SHIPWRIGHT_TAB_MASTS = "Masts";
    public static final String SHIPWRIGHT_TAB_STYLES = "Styles";

    // Shipwright Tools
    public static final String SHIPWRIGHT_TOOL_DECK = "Deck";
    public static final String SHIPWRIGHT_TOOL_FURNITURE = "Furniture";
    public static final String SHIPWRIGHT_TOOL_MASTS = "Masts";
    public static final String SHIPWRIGHT_TOOL_OPENINGS = "Openings";
    public static final String SHIPWRIGHT_TOOL_STAIRS = "Stairs & Ladders";
    public static final String SHIPWRIGHT_TOOL_STYLES = "Styles";
    public static final String SHIPWRIGHT_TOOL_ROOF = "Roof";
    public static final String SHIPWRIGHT_TOOL_WAIST = "Waist";
    public static final String SHIPWRIGHT_TOOL_WALLS = "Walls";

    // Shipwright Problems
    public static final String SHIPWRIGHT_PROBLEM_BOARDING_EDGE = "A boarding ladder hangs from an open deck's edge";
    public static final String SHIPWRIGHT_PROBLEM_CANNON_MOUNTED = "A cannon already stands on that gun platform";
    public static final String SHIPWRIGHT_PROBLEM_CANNON_PLATFORM = "A cannon must stand on a gun platform";
    public static final String SHIPWRIGHT_PROBLEM_CAPSTAN_FLOOR = "The capstan must stand on open floor";
    public static final String SHIPWRIGHT_PROBLEM_CARGO_FIT = "No room to stand ";
    public static final String SHIPWRIGHT_PROBLEM_DECK_EMPTY = " is empty: draw it or remove it";
    public static final String SHIPWRIGHT_PROBLEM_DECK_FLOATING = " has a piece not resting on the deck below it";
    public static final String SHIPWRIGHT_PROBLEM_FURNISHING_UNKNOWN = "No furnishing is named ";
    public static final String SHIPWRIGHT_PROBLEM_FURNITURE_FLOOR = "Furniture must stand on open floor";
    public static final String SHIPWRIGHT_PROBLEM_GRATE_OPENING = "A grate must lie over an opening in a deck's floor";
    public static final String SHIPWRIGHT_PROBLEM_HATCH_BOTTOM = "A hatch cannot lie in the bottom deck";
    public static final String SHIPWRIGHT_PROBLEM_HATCH_FLOOR = "A hatch must lie in open floor over open room below";
    public static final String SHIPWRIGHT_PROBLEM_HELM_FLOOR = "The helm must stand on open floor";
    public static final String SHIPWRIGHT_PROBLEM_LOCKED = "Locked: needs ";
    public static final String SHIPWRIGHT_PROBLEM_CONSOLE_FLOOR = "The console must stand on open floor";
    public static final String SHIPWRIGHT_PROBLEM_ENVELOPE_DECK = "The envelope moors on the top deck's open floor";
    public static final String SHIPWRIGHT_PROBLEM_ENVELOPE_ONE = "A ship carries one envelope";
    public static final String SHIPWRIGHT_PROBLEM_FAN_FLOOR = "A fan stands on open floor under the open sky";
    public static final String SHIPWRIGHT_PROBLEM_INBOARD_FLOOR = "An inboard motor stands on the bottom deck";
    public static final String SHIPWRIGHT_PROBLEM_ONE_HELM = "A ship is steered from a helm or a console, not both";
    public static final String SHIPWRIGHT_PROBLEM_OUTBOARD_EDGE = "An outboard motor hangs over an open deck's edge";
    public static final String SHIPWRIGHT_PROBLEM_SCREW_ROOM = "No room for another screw under the stern";
    public static final String SHIPWRIGHT_PROBLEM_LADDER_BLOCKED = "A ladder runs into the hull or a wall";
    public static final String SHIPWRIGHT_PROBLEM_LADDER_FLOOR = "A ladder must stand on open floor";
    public static final String SHIPWRIGHT_PROBLEM_LADDER_NO_FLOOR = "A ladder has no floor above it to climb to";
    public static final String SHIPWRIGHT_PROBLEM_MAST_BLOCKED = "A mast stands in a stair or a wall";
    public static final String SHIPWRIGHT_PROBLEM_MAST_NO_HULL = "A mast stands where there is no hull";
    public static final String SHIPWRIGHT_PROBLEM_MAST_ROOM = "A mast needs the hull under it, clear of the others";
    public static final String SHIPWRIGHT_PROBLEM_NO_HULL = "Draw the bottom deck first";
    public static final String SHIPWRIGHT_PROBLEM_OCCUPIED = "Something already stands there";
    public static final String SHIPWRIGHT_PROBLEM_OFF_DECK = "Set it down on this deck";
    public static final String SHIPWRIGHT_PROBLEM_OPENING_HEIGHT = "A door is taller than the room it opens from";
    public static final String SHIPWRIGHT_PROBLEM_OPENING_SUBMERGED = "A door or window lies under the waterline";
    public static final String SHIPWRIGHT_PROBLEM_OPENING_WALL = "A door or window must face a wall or the side";
    public static final String SHIPWRIGHT_PROBLEM_PLATFORM_FLOOR = "A gun platform must stand on open floor";
    public static final String SHIPWRIGHT_PROBLEM_PLATFORM_PORT = "A gun platform must face the planking of the side";
    public static final String SHIPWRIGHT_PROBLEM_PLATFORM_SHARED = "Gun platforms stand too close to cut a port each";
    public static final String SHIPWRIGHT_PROBLEM_ROOF_COVERED = "A roof is laid over open floor with no deck above";
    public static final String SHIPWRIGHT_PROBLEM_RAILING_WATER =
            "A railing, half wall or lip in the side must stand above the waterline";
    public static final String SHIPWRIGHT_PROBLEM_SINKS = "Too heavy: the sea would come over her side";
    public static final String SHIPWRIGHT_PROBLEM_STAIRS_BLOCKED = "A stair runs into something already built";
    public static final String SHIPWRIGHT_PROBLEM_STAIRS_FLOOR = "A stair must stand on open floor";
    public static final String SHIPWRIGHT_PROBLEM_STAIRS_HULL = "A stair runs into the hull";
    public static final String SHIPWRIGHT_PROBLEM_STAIRS_NO_FLOOR =
            "A stair climbs one deck: no floor a deck up to land on";
    public static final String SHIPWRIGHT_PROBLEM_TOO_BLUNT = "Her bow is too blunt to cut the water";
    public static final String SHIPWRIGHT_PROBLEM_TOO_ROUND = "Too round to sail: make her twice as long as broad";
    public static final String SHIPWRIGHT_PROBLEM_TOO_SHORT = "Too short to sail: draw her longer";
    public static final String SHIPWRIGHT_PROBLEM_WAIST_FLOOR = "The waist must be cut through open floor";
    public static final String SHIPWRIGHT_PROBLEM_WALL_FLOOR = "A wall stands on open floor or in the deck's side";
    public static final String SHIPWRIGHT_PROBLEM_WALL_SIDE = "The side is a full wall already";

    // Shipwright Refusals
    public static final String SHIPWRIGHT_REFUSAL_CAPSTAN = "Set a capstan down before saving";
    public static final String SHIPWRIGHT_REFUSAL_DECKS_FULL = "No more decks can be laid";
    public static final String SHIPWRIGHT_REFUSAL_CONSOLE = "Motors, fans and an envelope are run from a console";
    public static final String SHIPWRIGHT_REFUSAL_HELM = "Set a helm or a console down before saving";
    public static final String SHIPWRIGHT_REFUSAL_LAST_DECK = "A ship needs at least one deck";
    public static final String SHIPWRIGHT_REFUSAL_LAUNCH = "Save the ship before launching it";
    public static final String SHIPWRIGHT_REFUSAL_NAME = "Name the ship before saving";
    public static final String SHIPWRIGHT_REFUSAL_NAME_TAKEN = "A ship of that name is already kept";
    public static final String SHIPWRIGHT_REFUSAL_TRIANGLES = "Too detailed: over the triangle limit of ";

    // Drafting
    public static final char DRAFTING_NAME_WORD_JOINER = '-';
    public static final char DRAFTING_NAME_WORD_SEPARATOR = ' ';
    public static final String DRAFTING_NAME_NONE = "";
    public static final String DRAFTING_PROBLEM_NONE = "";
    public static final String DRAFTING_STATUS_NONE = "";
    public static final String DRAFTING_STATUS_REDONE = "Redone";
    public static final String DRAFTING_STATUS_UNDONE = "Undone";
    public static final int DRAFTING_UNDO_DEPTH = 64;

    // Shipwright Status
    public static final String SHIPWRIGHT_STATUS_LAUNCHED = "Launched ";
    public static final String SHIPWRIGHT_STATUS_NEW = "New ship";
    public static final String SHIPWRIGHT_STATUS_NONE_KEPT = "No ships are kept here yet";
    public static final String SHIPWRIGHT_STATUS_NOT_SAVED = "Not saved: ";
    public static final String SHIPWRIGHT_STATUS_OPENED = "Opened ";
    public static final String SHIPWRIGHT_STATUS_PICKED_UP = "Picked up, set it down anywhere: ";
    public static final String SHIPWRIGHT_STATUS_REMOVED = "Took away ";
    public static final String SHIPWRIGHT_STATUS_SAVED = "Saved to ";
    public static final String SHIPWRIGHT_STATUS_STYLED = "Dressed in ";
    public static final String SHIPWRIGHT_STATUS_DESIGNED = "Laid ";
    public static final String SHIPWRIGHT_STATUS_SAVE_FAILED = "The ship could not be written";
    public static final String SHIPWRIGHT_STATUS_UNREADABLE = "Could not read ";

    // Shipwright Screen
    public static final float SHIPWRIGHT_CARD_MARGIN = 0.06f;
    public static final int SHIPWRIGHT_DEPTH_ICON = 0;
    public static final int SHIPWRIGHT_DEPTH_PAPER = 1;
    public static final int SHIPWRIGHT_DEPTH_TABLE = 0;
    public static final String SHIPWRIGHT_FBO = "ShipwrightScene";
    public static final int SHIPWRIGHT_LAYER = 9;
    public static final String SHIPWRIGHT_MATERIAL_PAPER = "shipwright/ShipwrightPaperMaterial";
    public static final String SHIPWRIGHT_MESH_QUAD = "shipwright/ShipwrightQuad";
    public static final float SHIPWRIGHT_MODE_CANVAS = 3f;
    public static final float SHIPWRIGHT_MODE_CARD = 2f;
    public static final float SHIPWRIGHT_MODE_SHEET = 1f;
    public static final float SHIPWRIGHT_MODE_TABLE = 0f;
    public static final Color SHIPWRIGHT_PICKED_TOOL_COLOR = new Color(1f, 0.78f, 0.38f, 1f);

    // Shipwright Uniforms
    public static final String SHIPWRIGHT_UNIFORM_CELLS = "u_cells";
    public static final String SHIPWRIGHT_UNIFORM_CONTENT_RECT = "u_contentRect";
    public static final String SHIPWRIGHT_UNIFORM_CURSOR = "u_cursor";
    public static final String SHIPWRIGHT_UNIFORM_INK_RECT = "u_inkRect";
    public static final String SHIPWRIGHT_UNIFORM_INK_TEXTURE = "u_inkTexture";
    public static final String SHIPWRIGHT_UNIFORM_MIRROR = "u_mirror";
    public static final String SHIPWRIGHT_UNIFORM_MODE = "u_mode";
    public static final String SHIPWRIGHT_UNIFORM_VIEW_RECT = "u_viewRect";

    // Shipwright Menus
    public static final int SHIPWRIGHT_ENTRY_BUOYANCY = 9;
    public static final int SHIPWRIGHT_ENTRY_DECK = 6;
    public static final int SHIPWRIGHT_ENTRY_DIALOG_MESSAGE = 0;
    public static final int SHIPWRIGHT_ENTRY_NAME = 3;
    public static final int SHIPWRIGHT_ENTRY_CATALOGUE = 14;
    public static final int SHIPWRIGHT_ENTRY_CATALOGUE_TITLE = 15;
    public static final int SHIPWRIGHT_ENTRY_INSPECT = 7;
    public static final int SHIPWRIGHT_ENTRY_SHEET = 0;
    public static final int SHIPWRIGHT_ENTRY_SHIP_LIST = 0;
    public static final int SHIPWRIGHT_ENTRY_SIDE = 1;
    public static final int SHIPWRIGHT_ENTRY_SIZE = 12;
    public static final int SHIPWRIGHT_ENTRY_SPEED = 11;
    public static final int SHIPWRIGHT_ENTRY_STABILITY = 10;
    public static final int SHIPWRIGHT_ENTRY_STATUS = 4;
    public static final int SHIPWRIGHT_ENTRY_TOOL = 5;
    public static final int SHIPWRIGHT_ENTRY_TABS = 16;
    public static final int SHIPWRIGHT_ENTRY_TOP = 2;
    public static final int SHIPWRIGHT_ENTRY_TRIANGLES = 13;
    public static final int SHIPWRIGHT_ENTRY_WATER = 8;
    public static final String SHIPWRIGHT_MENU_CONFIRM = "Shipwright/Confirm";
    public static final String SHIPWRIGHT_MENU_DESIGN = "Shipwright/Design";
    public static final String SHIPWRIGHT_MENU_LEAVE = "Shipwright/Leave";
    public static final String SHIPWRIGHT_MENU_NOTICE = "Shipwright/Notice";
    public static final String SHIPWRIGHT_MENU_SHIPS = "Shipwright/Ships";
    public static final String SHIPWRIGHT_MENU_TABLE = "Shipwright/Table";
    public static final String SHIPWRIGHT_ELEMENT_CATALOGUE_HEADING_LABEL = "shipwright_catalogue_heading_label";
    public static final String SHIPWRIGHT_ELEMENT_CATALOGUE_ICON = "shipwright_catalogue_item_icon";
    public static final String SHIPWRIGHT_ELEMENT_CATALOGUE_LABEL = "shipwright_catalogue_item_label";
    public static final String SHIPWRIGHT_ELEMENT_SHIP_ROW_LABEL = "shipwright_ship_row_label";
    public static final String SHIPWRIGHT_TEMPLATE_CATALOGUE_HEADING = "Shipwright/shipwright_catalogue_heading";
    public static final String SHIPWRIGHT_TEMPLATE_CATALOGUE_ITEM = "Shipwright/shipwright_catalogue_item";
    public static final String SHIPWRIGHT_TEMPLATE_CATALOGUE_ROW = "Shipwright/shipwright_catalogue_row";
    public static final String SHIPWRIGHT_TEMPLATE_CATALOGUE_TEXT = "Shipwright/shipwright_catalogue_text";
    public static final String SHIPWRIGHT_TEMPLATE_SHIP_ROW = "Shipwright/shipwright_ship_row";

    // Shipwright Text
    public static final String[] SHIPWRIGHT_FACINGS = { "facing forward", "facing starboard", "facing aft",
            "facing port" };
    public static final String SHIPWRIGHT_FORMAT_BUOYANCY = "%.0f t, %.0f t ballast; floats %.0f%% more";
    public static final String SHIPWRIGHT_FORMAT_SIZE = "%.1f x %.1f blocks, %d decks, %d sails";
    public static final String SHIPWRIGHT_FORMAT_SPEED = "Top speed %.1f in a breeze, %.1f in a gale";
    public static final String SHIPWRIGHT_FORMAT_STABLE = "Stable: rights herself to %.0f deg";
    public static final String SHIPWRIGHT_FORMAT_TENDER = "Tender: rights herself only to %.0f deg";
    public static final String SHIPWRIGHT_FORMAT_TRIANGLES = "Triangles %d of %d";
    public static final String SHIPWRIGHT_FORMAT_WATER = "Waterline %.1f up, %.1f to spare";
    public static final String SHIPWRIGHT_FORMAT_WEIGHT = "Weighs %.0f t";
    public static final String[] SHIPWRIGHT_HINTS = {
            "Decks, waists and roofs both sides or one; glass floors the bottom waist, take it up for a diving bay",
            "Walls, railings and lips; doors, windows, floors, guns, helm or console, motors, fans, envelope, stairs",
            "Pick a style to dress the whole ship, or a design for its sails or its flag",
            "Step a mast on the centre line; its height, sails and rigging follow from the hull",
            "Pick an item below and set it down; a cannon stands on a gun platform set in Fittings" };
    public static final String SHIPWRIGHT_NAME_CARET = "|";
    public static final String SHIPWRIGHT_NAME_DIRTY = " *";
    public static final String SHIPWRIGHT_NAME_UNNAMED = "Unnamed ship - click to name";
    public static final String SHIPWRIGHT_NAME_UNNAMED_SHIP = "This ship";
    public static final String SHIPWRIGHT_TEXT_ABOVE_WATER = "  (above water)";
    public static final String SHIPWRIGHT_TEXT_AS_BUILT = "As built";
    public static final String SHIPWRIGHT_TEXT_DRESSES = ": dresses the whole ship";
    public static final String SHIPWRIGHT_TEXT_GOES_ON_CLOTH = ": goes on the sails or the flag";
    public static final String SHIPWRIGHT_TEXT_LAY = "Lay ";
    public static final String SHIPWRIGHT_TEXT_ON_CLOTH = " on the sails or the flag?";
    public static final String SHIPWRIGHT_TEXT_ON_FLAG = " on the flag";
    public static final String SHIPWRIGHT_TEXT_ON_SAILS = " on the sails";
    public static final String SHIPWRIGHT_TEXT_PLAIN_CLOTH = "Plain cloth";
    public static final String SHIPWRIGHT_TEXT_BLOCKS = " blocks";
    public static final String SHIPWRIGHT_TEXT_BOARDING = "Boarding ladder";
    public static final String SHIPWRIGHT_TEXT_CAPSIZES = "Capsizes! Too tall or too narrow";
    public static final String SHIPWRIGHT_TEXT_CAPSTAN = "Capstan";
    public static final String SHIPWRIGHT_TEXT_CHOOSES = " choose";
    public static final String SHIPWRIGHT_TEXT_COMMA = ", ";
    public static final String SHIPWRIGHT_TEXT_DASH = "  -  ";
    public static final String SHIPWRIGHT_TEXT_DECK = "Deck ";
    public static final String SHIPWRIGHT_TEXT_DOOR = "Door";
    public static final String SHIPWRIGHT_TEXT_ERASES = " erases";
    public static final String SHIPWRIGHT_TEXT_CONSOLE = "Console";
    public static final String SHIPWRIGHT_TEXT_ENVELOPE = "Envelope";
    public static final String SHIPWRIGHT_TEXT_FAN = "Fan";
    public static final String SHIPWRIGHT_TEXT_FITTINGS = "Helm, Console & Capstan";
    public static final String SHIPWRIGHT_TEXT_INBOARD = "Inboard motor";
    public static final String SHIPWRIGHT_TEXT_OUTBOARD = "Outboard motor";
    public static final String SHIPWRIGHT_TEXT_FULL_WALL = "Full walls";
    public static final String SHIPWRIGHT_TEXT_HALF_WALL = "Half walls";
    public static final String SHIPWRIGHT_TEXT_GLASS_FLOOR = "Glass floor";
    public static final String SHIPWRIGHT_TEXT_GRATE = "Grate";
    public static final String SHIPWRIGHT_TEXT_GUN_PLATFORM = "Gun platform";
    public static final String SHIPWRIGHT_TEXT_HATCH = "Hatch";
    public static final String SHIPWRIGHT_TEXT_HELM = "Helm";
    public static final String SHIPWRIGHT_TEXT_LADDER = "Ladder";
    public static final String SHIPWRIGHT_TEXT_LEFT_CLICK = " / left click";
    public static final String SHIPWRIGHT_TEXT_LIP = "Lip";
    public static final String SHIPWRIGHT_TEXT_NEST = "crow's nest";
    public static final String SHIPWRIGHT_TEXT_NEW_MAST = "New mast";
    public static final String SHIPWRIGHT_TEXT_NOTHING_IN_HAND = "Pick something from the catalogue";
    public static final String SHIPWRIGHT_TEXT_NOT_AFLOAT = "Not afloat";
    public static final String SHIPWRIGHT_TEXT_NO_CATALOGUE = "nothing to choose: draw straight onto the sheet";
    public static final String SHIPWRIGHT_TEXT_NO_MASTS = "no masts yet: set one on the centre line";
    public static final String SHIPWRIGHT_TEXT_OF = " of ";
    public static final String SHIPWRIGHT_TEXT_OTHER_FURNITURE = "Other";
    public static final String SHIPWRIGHT_TEXT_PAINTS = " paints";
    public static final String SHIPWRIGHT_TEXT_PICKS_UP = " picks it up";
    public static final String SHIPWRIGHT_TEXT_PORCH = "Porch";
    public static final String SHIPWRIGHT_TEXT_RAILING = "Railing";
    public static final String SHIPWRIGHT_TEXT_SIDE_ROOF = "Side roof";
    public static final String SHIPWRIGHT_TEXT_SIDE_WAIST = "Side waist";
    public static final String SHIPWRIGHT_TEXT_RIGHT_CLICK = " / right click";
    public static final String SHIPWRIGHT_TEXT_SAILS = " sails";
    public static final String SHIPWRIGHT_TEXT_SEPARATOR = "  |  ";
    public static final String SHIPWRIGHT_TEXT_SETS_DOWN = " sets it down";
    public static final String SHIPWRIGHT_TEXT_SLASH = " / ";
    public static final String SHIPWRIGHT_TEXT_STAIR = "Staircase";
    public static final String SHIPWRIGHT_TEXT_TAKES_AWAY = " takes it away";
    public static final String SHIPWRIGHT_TEXT_TO_CHOOSE = " to choose";
    public static final String SHIPWRIGHT_TEXT_TURNS = " turn";
    public static final String SHIPWRIGHT_TEXT_UNDER_WATER = "  (under water)";
    public static final String SHIPWRIGHT_TEXT_UNKNOWN_ITEM = "Unknown furniture";
    public static final String SHIPWRIGHT_TEXT_UNSAVED_CHANGES = " has unsaved changes. Save them before going on?";
    public static final String SHIPWRIGHT_TEXT_WINDOW = "Window";

    // Images And Brushes
    public static final String IMAGE_FILE_EXTENSION = "." + ImageSetting.IMAGE_FORMAT;

    // Menu \\

    // Font
    public static final String FONT_DEFAULT_CHARSET =
            "ABCDEFGHIJKLMNOPQRSTUVWXYZabcdefghijklmnopqrstuvwxyz0123456789 .,!?:;'\"-+*/\\()[]{}@#$%^&=<>|~`_";
    public static final Color FONT_DEFAULT_COLOR = new Color(1.0f, 0.0f, 0.0f, 1.0f);
    public static final String FONT_DEFAULT_MATERIAL = "fonts/StandardFontMaterial";
    public static final String FONT_DEFAULT_MESH = "fonts/FontMesh";
    public static final String FONT_DEFAULT_NAME = "MontserratAlternates";
    public static final String FONT_DEFAULT_SIZE_PERCENT = "50%";
    public static final String FONT_ELLIPSIS = "...";
    public static final float FONT_FIT_PADDING_X_PIXELS = 6f;
    public static final float FONT_FIT_PADDING_Y_PIXELS = 2f;
    public static final String UNIFORM_FONT_ATLAS = "u_fontAtlas";

    // Tab Strips
    public static final int STRIP_CAP_SEARCH_STEPS = 24;
    public static final float FONT_LETTER_SPACING_RATIO = 0.05f;
    public static final int FONT_MIN_SIZE_DEFAULT = 11;
    public static final int FONT_MIN_SIZE_MAX = 24;
    public static final int FONT_MIN_SIZE_MIN = 6;
    public static final int FONT_RASTER_SIZE = 24;
    public static final float FONT_SPACE_ADVANCE_RATIO = 0.25f;

    // Menu & UI
    public static final float DROPDOWN_COLLAPSE_TOLERANCE = 12f;
    public static final String ELEMENT_DEFAULT_MAX_SIZE = "100%";
    public static final String ELEMENT_DEFAULT_MIN_SIZE = "0%";
    public static final String ELEMENT_DEFAULT_POSITION = "0%";
    public static final String ELEMENT_DEFAULT_SIZE = "100%";
    public static final String ELEMENT_SIZE_FIT = "fit";
    public static final String HIERARCHY_COLLAPSED_MARKER = "+";
    public static final String HIERARCHY_ELEMENT_LABEL = "hierarchy_label";
    public static final String HIERARCHY_ELEMENT_TAB_LABEL = "hierarchy_tab_label";
    public static final String HIERARCHY_ELEMENT_TOGGLE = "hierarchy_toggle";
    public static final String HIERARCHY_ELEMENT_TOGGLE_LABEL = "hierarchy_toggle_label";
    public static final int HIERARCHY_ENTRY_ROWS = 1;
    public static final int HIERARCHY_ENTRY_TAB_BAR = 2;
    public static final int HIERARCHY_ENTRY_TABS = 0;
    public static final String HIERARCHY_EXPANDED_MARKER = "-";
    public static final float HIERARCHY_INDENT_PIXELS = 14f;
    public static final String HIERARCHY_LEAF_MARKER = "";
    public static final String HIERARCHY_ROW_SELECTED_TEMPLATE = "util/Hierarchy/hierarchy_row_selected";
    public static final float HIERARCHY_ROWS_MARGIN_PIXELS = 8f;
    public static final String HIERARCHY_ROW_TEMPLATE = "util/Hierarchy/hierarchy_row";
    public static final String HIERARCHY_TAB_ACTIVE_TEMPLATE = "util/Hierarchy/hierarchy_tab_active";
    public static final float HIERARCHY_TAB_BAR_PADDING_PIXELS = 4f;
    public static final float HIERARCHY_TAB_ROW_HEIGHT_PIXELS = 26f;
    public static final String HIERARCHY_TAB_ROW_TEMPLATE = "util/Hierarchy/hierarchy_tab_row";
    public static final float HIERARCHY_TAB_SPACING_PIXELS = 2f;
    public static final String HIERARCHY_TAB_TEMPLATE = "util/Hierarchy/hierarchy_tab";
    public static final float HIERARCHY_TOGGLE_WIDTH_PIXELS = 16f;
    public static final int MAX_MASK_DEPTH = 8;
    public static final int DEFAULT_RENDER_DEPTH = 0;
    public static final int SUB_BLOCK_AXIS_BIT_X = 1;
    public static final int SUB_BLOCK_AXIS_BIT_Z = 2;
    public static final int SUB_BLOCK_AXIS_BIT_Y = 4;
    public static final int SUB_BLOCK_AXIS_SHIFT_Z = 1;
    public static final int SUB_BLOCK_AXIS_SHIFT_Y = 2;
    public static final int FBO_LAYER_STRIDE = 10_000;
    public static final int FBO_STAND_IN_LAYER = 0;
    public static final int SUB_VOXEL_FLOATS_PER_TRIANGLE = 9;
    public static final int PARTIAL_CELLS_PER_EDGE_ENTRY = 1;
    public static final int FONT_FLOATS_PER_INSTANCE = 8;
    public static final int MAIN_WINDOW_ID = 0;
    public static final int SCREEN_ORDER_BACKGROUND = 0;
    public static final int SCREEN_ORDER_FOREGROUND = 1;
    public static final float MENU_ANIMATION_MAX_STEP_SECONDS = 0.1f;
    public static final float MENU_EASE_BACK_OVERSHOOT = 1.70158f;
    public static final String MENU_HIERARCHY = "util/Hierarchy/Hierarchy";
    public static final float MENU_SCROLL_PIXELS = 48f;
    public static final float MENU_THEME_ALPHA_DEFAULT = 1.0f;

    // Rendering Pipeline
    public static final Color SPRITE_DEFAULT_COLOR = new Color(1.0f, 1.0f, 1.0f, 1.0f);

    // Menu Render
    public static final String UNIFORM_TRANSFORM = "u_transform";

    // Save \\

    // Chunk Edits
    public static final int CHUNK_EDIT_REGION_CHUNKS = 16;
    public static final String CHUNK_EDIT_REGION_SEPARATOR = "_";
    public static final String CHUNK_EDIT_KEY_BLOCKS = "blocks";
    public static final String CHUNK_EDIT_KEY_COVERINGS = "coverings";
    public static final String CHUNK_EDIT_KEY_CHUNKS = "chunks";
    public static final String CHUNK_EDIT_KEY_X = "x";
    public static final String CHUNK_EDIT_KEY_Z = "z";
    public static final String CHUNK_EDIT_KEY_CELLS = "cells";
    public static final String CHUNK_EDIT_KEY_MASKS = "masks";
    public static final String CHUNK_EDIT_KEY_LEVELS = "levels";
    public static final String CHUNK_EDIT_KEY_HOURS = "hours";
    public static final int CHUNK_EDIT_HOURS_PER_DAY = 24;

    // World Memory
    public static final long WORLD_EPOCH_NONE = Long.MIN_VALUE;
    public static final double WORLD_MEMORY_NEVER_FALLEN = Double.POSITIVE_INFINITY;
    public static final double WORLD_MEMORY_NEVER_TAKEN = Double.POSITIVE_INFINITY;
    public static final float WORLD_MEMORY_REGARD_HALF_LIFE_YEARS = 0.5f;
    public static final float WORLD_MEMORY_REGARD_KNOWN_SCALE = 6f;
    public static final float WORLD_MEMORY_REGARD_FORGOTTEN = 1f;
    public static final float WORLD_MEMORY_NAME_KEPT_YEARS = 2f;
}
