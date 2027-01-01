package engine.root;

import engine.graphics.color.Color;
import it.unimi.dsi.fastutil.objects.ObjectArraySet;

public class EngineSetting {

    /*
     * The engine's own constants: the OpenGL and OpenAL values, sentinels, shared math and units, colours, file paths,
     * the ARPG format, tools, the camera and the math library's tuning, then one section for each kernel pipeline.
     * Pipelines keep their constants in their own Setting class beside them; sections below the kernel's are pipelines
     * not yet moved out. Within a section, a short label groups each class's constants in the order it reads them.
     */

    // Internal \\

    // OpenGL Constants
    public static final int GL_ARRAY_BUFFER = 0x8892;
    public static final int GL_BGRA = 0x80E1;
    public static final int GL_BLEND = 0x0BE2;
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
    public static final int GL_R16F = 0x822D;
    public static final int GL_R32F = 0x822E;
    public static final int GL_R8 = 0x8229;
    public static final int GL_RED = 0x1903;
    public static final int GL_REPEAT = 0x2901;
    public static final int GL_RG = 0x8227;
    public static final int GL_RG16F = 0x822F;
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
    public static final int[] GL_HALF_FLOAT_TEXTURE_INTERNAL_FORMATS = { GL_R16F, GL_RG16F, GL_RGB16F, GL_RGBA16F };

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

    // OpenAL Decoding
    public static final int SOUND_VORBIS_FORMAT_FIELDS = 2;
    public static final int SOUND_VORBIS_FORMAT_CHANNELS = 0;
    public static final int SOUND_VORBIS_FORMAT_SAMPLE_RATE = 1;

    // Buffers
    public static final int BYTES_PER_PIXEL_BGRA = 4;
    public static final int BYTES_PER_PIXEL_RGBA = 4;
    public static final int SCRATCH_BUFFER_GROWTH_FACTOR = 2;

    // Pixmap Tiles
    public static final int PIXMAP_TILE_SHIFT = 7;
    public static final int PIXMAP_TILE_SIDE = 1 << PIXMAP_TILE_SHIFT;
    public static final int PIXMAP_TILE_MASK = PIXMAP_TILE_SIDE - 1;
    public static final int PIXMAP_TILE_PIXELS = PIXMAP_TILE_SIDE * PIXMAP_TILE_SIDE;
    public static final int PIXMAP_TILE_MAX_COLORS = 256;
    public static final int PIXMAP_TILE_CELL_SHIFT = 5;
    public static final int PIXMAP_TILE_CELL_SIDE = 1 << PIXMAP_TILE_CELL_SHIFT;
    public static final int PIXMAP_TILE_CELLS_PER_SIDE = PIXMAP_TILE_SIDE / PIXMAP_TILE_CELL_SIDE;
    public static final int PIXMAP_TILE_CELL_TAPS_PER_SIDE = 4;
    public static final int PIXMAP_TILE_COLOR_SLOTS = 1024;
    public static final int PIXMAP_TILE_COLOR_HASH = 0x9E3779B1;
    public static final int PIXMAP_TILE_COLOR_HASH_SHIFT = 22;
    public static final int PIXMAP_UNPACKED_TILES = 4096;

    // PNG
    public static final long PNG_SIGNATURE = 0x89504E470D0A1A0AL;
    public static final int PNG_CHUNK_HEADER = 0x49484452;
    public static final int PNG_CHUNK_PALETTE = 0x504C5445;
    public static final int PNG_CHUNK_TRANSPARENCY = 0x74524E53;
    public static final int PNG_CHUNK_DATA = 0x49444154;
    public static final int PNG_CHUNK_END = 0x49454E44;
    public static final int PNG_HEADER_BYTES = 13;
    public static final int PNG_CHECKSUM_BYTES = 4;
    public static final int PNG_BIT_DEPTH = 8;
    public static final int PNG_COLOR_GREY = 0;
    public static final int PNG_COLOR_RGB = 2;
    public static final int PNG_COLOR_INDEXED = 3;
    public static final int PNG_COLOR_GREY_ALPHA = 4;
    public static final int PNG_COLOR_RGB_ALPHA = 6;
    public static final int PNG_GREY_ALPHA_CHANNELS = 2;
    public static final int PNG_FILTER_NONE = 0;
    public static final int PNG_FILTER_SUB = 1;
    public static final int PNG_FILTER_UP = 2;
    public static final int PNG_FILTER_AVERAGE = 3;
    public static final int PNG_FILTER_PAETH = 4;
    public static final int PNG_STREAM_BUFFER_BYTES = 65536;

    // Uniform Components
    public static final int VECTOR2_COMPONENT_COUNT = 2;
    public static final int VECTOR3_COMPONENT_COUNT = 3;
    public static final int VECTOR4_COMPONENT_COUNT = 4;
    public static final int MATRIX2_ELEMENT_COUNT = 4;
    public static final int MATRIX3_ELEMENT_COUNT = 9;
    public static final int MATRIX4_ELEMENT_COUNT = 16;
    public static final int MATRIX4_TRANSLATION_OFFSET = 12;
    public static final int MATRIX4_HOMOGENEOUS_OFFSET = 15;
    public static final int MATRIX4_COLUMN_COUNT = 4;
    public static final int MATRIX4_COLUMN_STRIDE = 4;

    // Sentinel & Utility Values
    public static final int AXIS_COUNT = 3;
    public static final int AXIS_X = 0;
    public static final int AXIS_Y = 1;
    public static final int AXIS_Z = 2;
    public static final int AXIS_W = 3;
    public static final String[] AXIS_KEYS = { "x", "y", "z" };
    public static final int AXIS_U_OFFSET = 1;
    public static final int AXIS_V_OFFSET = 2;
    public static final int AXIS_SECOND_TANGENT_STEP = 2;
    public static final int AXIS_INDEX_SUM = AXIS_X + AXIS_Y + AXIS_Z;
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
    public static final int BGRA_BLUE_OFFSET = 0;
    public static final int BGRA_GREEN_OFFSET = 1;
    public static final int BGRA_RED_OFFSET = 2;
    public static final int BGRA_ALPHA_OFFSET = 3;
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
    public static final float SECONDS_PER_MINUTE = 60f;
    public static final double METERS_PER_KILOMETER = 1000.0;
    public static final double DECIMAL_BASE = 10.0;
    public static final float QUARTER_TURN_DEGREES = 90f;
    public static final float HALF_TURN_DEGREES = 180f;
    public static final float HALF = 0.5f;
    public static final double HALF_DOUBLE = 0.5;
    public static final float FULL_TURN_RADIANS = (float) (Math.PI * 2.0);
    public static final double FULL_TURN_RADIANS_DOUBLE = Math.PI * 2.0;
    public static final float CELL_CENTER_OFFSET = 0.5f;
    public static final double CELL_CENTER_OFFSET_DOUBLE = 0.5;
    public static final float TEXEL_CENTER_OFFSET = 0.5f;
    public static final int HALVES_PER_WHOLE = 2;
    public static final float HALVES_PER_WHOLE_FLOAT = 2f;
    public static final double HALVES_PER_WHOLE_DOUBLE = 2.0;
    public static final int QUARTERS_PER_TURN = 4;
    public static final int QUARTER_TURN_MASK = QUARTERS_PER_TURN - 1;
    public static final float QUARTER_TURN_RADIANS = (float) (Math.PI * 0.5);
    public static final double QUARTER_TURN_RADIANS_DOUBLE = Math.PI * 0.5;
    public static final double EIGHTH_TURN_RADIANS_DOUBLE = Math.PI * 0.25;
    public static final float QUADRATIC_CROSS_TERM = 2f;
    public static final float QUADRATIC_DISCRIMINANT_FACTOR = 4f;
    public static final float QUADRATIC_ROOT_DIVISOR = 2f;
    public static final float ELLIPSE_AREA_PER_DIAMETERS = (float) (Math.PI / 4.0);
    public static final float ELLIPSOID_VOLUME_PER_DIAMETERS = (float) (Math.PI / 6.0);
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
    public static final int RECT_COMPONENT_COUNT = 4;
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
    public static final int REGISTRY_ID_MASK_WORD_SHIFT = 6;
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
    public static final String UNIVERSE_SAVE_FILE = "Universe";
    public static final String WORLD_SAVE_DIRECTORY = "Planets";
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
    public static final String ATOM_PATH = "atoms";
    public static final String ATTRIBUTE_PATH = "attributes";
    public static final String AWAY_LIFE_PATH = "awaylives";
    public static final String BEHAVIOR_PATH = "behaviors";
    public static final String BIOME_PATH = "biomes";
    public static final String BLOCK_PATH = "blocks";
    public static final String BODY_SLOT_PATH = "bodyslots";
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
    public static final String FIT_PATH = "fits";
    public static final String FBO_CATALOG_PATH = "application/fbos";
    public static final String FURNISHING_PATH = "furnishings";
    public static final String FILLING_PATH = "fillings";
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
    public static final String TRIP_PATH = "trips";
    public static final String ITEM_PATH = "items";
    public static final String ITEM_PATTERN_PATH = "itempatterns";
    public static final String ITEM_CATEGORY_PATH = "itemcategories";
    public static final String LAYOUT_PATH = "layouts";
    public static final String LESSON_PATH = "lessons";
    public static final String LOOT_TABLE_PATH = "loottables";
    public static final String MATERIAL_PATH = "materials";
    public static final String MENU_PATH = "menus";
    public static final String MESH_PATH = "mesh";
    public static final String MOOD_PATH = "moods";
    public static final String NPC_PATH = "npcs";
    public static final String PARTICLE_PATH = "particles";
    public static final String SUBSTANCE_PATH = "substances";
    public static final String PASS_PATH = "processingpasses";
    public static final String PHRASE_PATH = "phrases";
    public static final String SPECIES_PATH = "species";
    public static final String SNOW_PATH = "snows";
    public static final String POSSESSION_PATH = "possessions";
    public static final String PROFESSION_PATH = "professions";
    public static final String SOCIAL_CLASS_PATH = "socialclasses";
    public static final String QUICK_REPLY_PATH = "quickreplies";
    public static final String RACE_PATH = "races";
    public static final String BOOK_PATH = "books";
    public static final String BONE_CONTROL_PATH = "bonecontrols";
    public static final String RELATION_PATH = "relations";
    public static final String REPLY_PATH = "replies";
    public static final String RIG_PATH = "rigs";
    public static final String SCENARIO_PATH = "scenarios";
    public static final String SEASON_PATH = "seasons";
    public static final String SHADER_PATH = "shaders";
    public static final String SHOP_PATH = "shops";
    public static final String ENCOUNTER_PATH = "encounters";
    public static final String GUISE_PATH = "guises";
    public static final String CRIME_PATH = "crimes";
    public static final String NAMING_PATH = "namings";
    public static final String HERALDRY_PATH = "heraldries";
    public static final String ECONOMY_PATH = "economies";
    public static final String GOVERNMENT_PATH = "governments";
    public static final String NEED_PATH = "needs";
    public static final String LANDMARK_PATH = "landmarks";
    public static final String ASPECT_PATH = "aspects";
    public static final String LORE_PATH = "lores";
    public static final String HISTORY_PATH = "histories";
    public static final String RANK_PATH = "ranks";
    public static final String COURSE_PATH = "courses";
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
    public static final String WORK_TYPE_PATH = "works";
    public static final String UNIVERSE_PATH = "universes";
    public static final String WORLD_TEXTURE_PATH = "planets";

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
    public static final int FONT_MIN_SIZE_DEFAULT = 11;
    public static final int FONT_MIN_SIZE_MAX = 24;
    public static final int FONT_MIN_SIZE_MIN = 6;

    // Settings Defaults
    public static final float SETTINGS_DEFAULT_FOV = 70;
    public static final int SETTINGS_DEFAULT_WINDOW_WIDTH = 1280;
    public static final int SETTINGS_DEFAULT_WINDOW_HEIGHT = 720;
    public static final int SETTINGS_DEFAULT_MAX_RENDER_DISTANCE = 32;
    public static final int SETTINGS_DEFAULT_DETAIL_RADIUS = 48;
    public static final int SETTINGS_DEFAULT_TREE_DETAIL_DISTANCE = 4;
    public static final int SETTINGS_DEFAULT_CHARACTER_DETAIL_DISTANCE = 12;
    public static final int SETTINGS_DEFAULT_MENU_RENDER_DISTANCE = 16;
    public static final int SETTINGS_DEFAULT_MENU_TREE_DETAIL_DISTANCE = 2;
    public static final int SETTINGS_DEFAULT_OUTLINE_THICKNESS = 2;
    public static final float SETTINGS_DEFAULT_OUTLINE_STRENGTH = 0.8f;
    public static final float SETTINGS_DEFAULT_DEPTH_OF_FIELD_STRENGTH = 0.2f;
    public static final float SETTINGS_DEFAULT_DEPTH_OF_FIELD_BLUR = 0.2f;
    public static final float SETTINGS_DEFAULT_DEPTH_OF_FIELD_THIRD_PERSON_STRENGTH = 0.6f;
    public static final float SETTINGS_DEFAULT_BLOOM_INTENSITY = 0.2f;
    public static final float SETTINGS_DEFAULT_BRIGHTNESS = 1f;
    public static final float SETTINGS_DEFAULT_CONTRAST = 1.08f;
    public static final float SETTINGS_DEFAULT_SATURATION = 1.15f;
    public static final float SETTINGS_DEFAULT_VIGNETTE = 0.2f;
    public static final float SETTINGS_DEFAULT_CHROMATIC_ABERRATION = 0.2f;
    public static final float SETTINGS_DEFAULT_FILM_GRAIN = 0.15f;
    public static final float SETTINGS_DEFAULT_MOUSE_SENSITIVITY = 0.15f;
    public static final float SETTINGS_DEFAULT_CAMERA_SHAKE_INTENSITY = 0.7f;
    public static final float SETTINGS_DEFAULT_MASTER_VOLUME = 1f;
    public static final float SETTINGS_DEFAULT_MUSIC_VOLUME = 0.7f;
    public static final float SETTINGS_DEFAULT_EFFECT_VOLUME = 1f;
    public static final float SETTINGS_DEFAULT_AMBIENT_VOLUME = 0.8f;
    public static final float SETTINGS_DEFAULT_INTERFACE_VOLUME = 0.8f;
    public static final float SETTINGS_DEFAULT_VOICE_VOLUME = 1f;
    public static final float[] SETTINGS_DEFAULT_UI_COLOR_BACKGROUND = { 0.075f, 0.082f, 0.098f, 1.0f };
    public static final float[] SETTINGS_DEFAULT_UI_COLOR_PANEL = { 0.118f, 0.129f, 0.153f, 1.0f };
    public static final float[] SETTINGS_DEFAULT_UI_COLOR_HEADER = { 0.153f, 0.165f, 0.192f, 1.0f };
    public static final float[] SETTINGS_DEFAULT_UI_COLOR_CONTROL = { 0.204f, 0.220f, 0.259f, 1.0f };
    public static final float[] SETTINGS_DEFAULT_UI_COLOR_CONTROL_HOVER = { 0.263f, 0.282f, 0.333f, 1.0f };
    public static final float[] SETTINGS_DEFAULT_UI_COLOR_ACCENT = { 0.298f, 0.553f, 0.965f, 1.0f };
    public static final float[] SETTINGS_DEFAULT_UI_COLOR_ACCENT_HOVER = { 0.420f, 0.643f, 0.984f, 1.0f };
    public static final float[] SETTINGS_DEFAULT_UI_COLOR_OUTLINE = { 0.231f, 0.251f, 0.294f, 1.0f };
    public static final float[] SETTINGS_DEFAULT_UI_COLOR_SHADOW = { 0.0f, 0.0f, 0.0f, 0.55f };
    public static final float[] SETTINGS_DEFAULT_UI_COLOR_TEXT = { 0.886f, 0.898f, 0.925f, 1.0f };
    public static final float[] SETTINGS_DEFAULT_UI_COLOR_TEXT_MUTED = { 0.576f, 0.604f, 0.659f, 1.0f };
    public static final float[] SETTINGS_DEFAULT_UI_COLOR_TEXT_ON_ACCENT = { 1.0f, 1.0f, 1.0f, 1.0f };
    public static final float[] SETTINGS_DEFAULT_UI_COLOR_DANGER = { 0.898f, 0.302f, 0.302f, 1.0f };
    public static final float[] SETTINGS_DEFAULT_UI_COLOR_FRAME = { 0.110f, 0.118f, 0.141f, 1.0f };
    public static final float[] SETTINGS_DEFAULT_UI_COLOR_FRAME_OUTLINE = { 0.231f, 0.251f, 0.294f, 1.0f };
    public static final float[] SETTINGS_DEFAULT_UI_COLOR_WINDOW_ACTIVE = { 0.298f, 0.553f, 0.965f, 1.0f };
    public static final float[] SETTINGS_DEFAULT_UI_COLOR_WINDOW_HOVER = { 0.420f, 0.643f, 0.984f, 1.0f };

    // World Scale
    public static final int BIOME_SIZE = 4;
    public static final int BLOCK_PALETTE_THRESHOLD = 512;
    public static final int BLOCK_STORAGE_POOL_CAPACITY = 1024;
    public static final float BLOCK_SIZE = 1.0f;
    public static final int WORLD_PERIOD_CHUNKS = 32;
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
    public static final String THREAD_KEY_PRIORITY = "priority";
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
    public static final String KERNEL_LANGUAGE_FORWARD = "LanguageForward";
    public static final String KERNEL_LANGUAGE_LEARN = "LanguageLearn";
    public static final String[] KERNEL_NAMES = {
            KERNEL_CAVE_DENSITY, KERNEL_LANGUAGE_FORWARD, KERNEL_LANGUAGE_LEARN };
    public static final int KERNEL_ID_COUNT = 256;
    public static final String KERNEL_LIBRARY_MODULE = "adventurerpg";
    public static final String KERNEL_LIBRARY_NAME = "AdventureRPG";
    public static final String KERNEL_SYMBOL_PREFIX = "ARPG_";
    public static final String KERNEL_ABI_SYMBOL = "ARPG_KernelABI";
    public static final String KERNEL_CPU_LEVEL_SYMBOL = "ARPG_KernelCpuLevel";
    public static final int KERNEL_ABI_VERSION = 3;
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
    public static final String DIALOG_TYPE_YES_NO = "yesno";
    public static final String DIALOG_ICON_WARNING = "warning";
    public static final String USER_HOME_PROPERTY = "user.home";
    public static final String PATH_SEPARATOR = "/";
    public static final char PATH_ORDER_SEPARATOR = '\0';
    public static final String[][] AWT_RASTERIZATION_PROPERTIES = {
            { "java.awt.headless", "true" },
            { "sun.java2d.noddraw", "true" },
            { "sun.java2d.d3d", "false" },
            { "sun.java2d.opengl", "false" } };
    public static final int MAIN_WINDOW_ID = 0;
    public static final int WINDOW_ID_UNKNOWN = -1;

    // Input \\

    // Input & Bindings
    public static final int BINDING_MOUSE_CODE_OFFSET = 1000;
    public static final int INPUT_KEY_CODE_COUNT = 512;
    public static final int INPUT_MOUSE_BUTTON_COUNT = 8;
    public static final String INPUT_NAME_COMBO_SEPARATOR = " + ";
    public static final String INPUT_NAME_FIELD_SEPARATOR = "_";
    public static final String INPUT_NAME_MOUSE_PREFIX = "Mouse ";
    public static final String INPUT_NAME_NUMBER_FIELDS = "NUM_\\d";
    public static final String INPUT_NAME_NUMBER_PREFIX = "NUM_";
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
}
