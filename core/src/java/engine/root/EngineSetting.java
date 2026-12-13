package engine.root;

import engine.graphics.color.Color;
import it.unimi.dsi.fastutil.objects.ObjectArraySet;

public class EngineSetting {

    /*
     * Every constant the engine needs or that more than one context shares —
     * GL enums, paths, registry sentinels, tuning values, uniform and block
     * names, and launcher defaults. Context-only constants live in that
     * context's own Setting class.
     */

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
    public static final int GL_CULL_FACE = 0x0B44;
    public static final int GL_DEPTH_ATTACHMENT = 0x8D00;
    public static final int GL_DEPTH_BUFFER_BIT = 0x0100;
    public static final int GL_DEPTH_COMPONENT = 0x1902;
    public static final int GL_DEPTH_COMPONENT32F = 0x8CAC;
    public static final int GL_DEPTH_TEST = 0x0B71;
    public static final int GL_DYNAMIC_DRAW = 0x88E8;
    public static final int GL_ELEMENT_ARRAY_BUFFER = 0x8893;
    public static final int GL_EXTENSIONS = 0x1F03;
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
    public static final int GL_RENDERBUFFER = 0x8D41;
    public static final int GL_REPEAT = 0x2901;
    public static final int GL_RGB = 0x1907;
    public static final int GL_RGB16F = 0x881B;
    public static final int GL_RGB32F = 0x8815;
    public static final int GL_RGB8 = 0x8051;
    public static final int GL_RG32UI = 0x823C;
    public static final int GL_RG_INTEGER = 0x8228;
    public static final int GL_RGBA = 0x1908;
    public static final int GL_RGBA16F = 0x881A;
    public static final int GL_RGBA32F = 0x8814;
    public static final int GL_RGBA32UI = 0x8D70;
    public static final int GL_RGBA8 = 0x8058;
    public static final int GL_SCISSOR_TEST = 0x0C11;
    public static final int GL_SRC_ALPHA = 0x0302;
    public static final int GL_STATIC_DRAW = 0x88E4;
    public static final int GL_STREAM_DRAW = 0x88E0;
    public static final int GL_STREAM_READ = 0x88E1;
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
    public static final String[] AXIS_KEYS = { "x", "y", "z" };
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
    public static final float COLOR_CHANNEL_MAX = 1.0f;
    public static final float COLOR_CHANNEL_MIN = 0.0f;
    public static final int PACKED_COLOR_ALPHA_SHIFT = 24;
    public static final int PACKED_COLOR_CHANNEL_MASK = 0xFF;
    public static final int PACKED_COLOR_GREEN_SHIFT = 8;
    public static final int PACKED_COLOR_RED_SHIFT = 16;
    public static final int PACKED_COLOR_WHITE = 0xFFFFFF;
    public static final int RGBA_RED_SHIFT = 24;
    public static final int RGBA_GREEN_SHIFT = 16;
    public static final int RGBA_BLUE_SHIFT = 8;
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
    public static final int INDEX_NOT_FOUND = -1;
    public static final float DIVISION_EPSILON = 0.001f;
    public static final float PERCENT_MAX = 100f;
    public static final float QUARTER_TURN_DEGREES = 90f;
    public static final float HALF_TURN_DEGREES = 180f;
    public static final double NOISE_SEAM_BLEND_WAVELENGTHS = 3.0;
    public static final short REGISTRY_RESERVED_ID = 0;
    public static final int REGISTRY_ID_NONE = -1;
    public static final int REGISTRY_SHORT_ID_COUNT = 0x8000;
    public static final int REGISTRY_INT_ID_COUNT = Integer.MAX_VALUE;
    public static final int REGISTRY_ITEM_ID_COUNT = 0x10000;
    public static final int REGISTRY_ITEM_ID_SHIFT = 16;
    public static final int REGISTRY_NAME_SEED_MASK = 0x7FFF;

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
    public static final String[][] USER_FOLDER_RELOCATIONS = {
            { "Assets", USER_ASSETS_DIRECTORY },
            { EDITOR_SETTINGS_FILE_NAME, BIN_DIRECTORY + "/" + EDITOR_SETTINGS_FILE_NAME },
            { SETTINGS_FILE_NAME, BIN_DIRECTORY + "/" + SETTINGS_FILE_NAME },
            { "Logs", BIN_DIRECTORY + "/Logs" } };
    public static final String SETTINGS_UBO = "SettingsData";
    public static final String POST_PROCESS_UBO = "PostProcessData";
    public static final String VERSION = "0.0.0.1a";

    // Chunk Edits — every cell changed after generation, kept per world in region files of square chunks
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

    // Logging
    public static final String LOG_DIRECTORY = BIN_DIRECTORY + "/Logs";
    public static final String LOG_DIRECTORY_PROPERTY = "adventurerpg.logDirectory";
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

    // File Names — a name any operating system the game runs on can store: none of the characters Windows forbids
    // (nor a control character), no space or dot at its end, and none of Windows' reserved device names, in any case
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

    // Texture Bake Tool
    public static final String TEXTURE_BAKE_TOOL_ASSET_ROOT = "assets";
    public static final String TEXTURE_BAKE_TOOL_FORCE = "force";
    public static final String TEXTURE_BAKE_TOOL_USAGE = String.join("\n",
            "Texture bake tool, run from the project root.",
            "  (no arguments)  Bake every tile under assets/textures whose sources changed into assets/bakedtextures.",
            "  force           Bake every tile, changed or not.");

    // ARPG Tool
    public static final String ARPG_TOOL_COMMAND_ENCODE = "encode";
    public static final String ARPG_TOOL_COMMAND_DECODE = "decode";
    public static final String ARPG_TOOL_COMMAND_CONVERT = "convert";
    public static final String ARPG_TOOL_COMMAND_EXPORT = "export";
    public static final String ARPG_TOOL_COMMAND_VERIFY = "verify";
    public static final String ARPG_TOOL_COMMAND_COMPACT = "compact";
    public static final int ARPG_TOOL_EXIT_SUCCESS = 0;
    public static final int ARPG_TOOL_EXIT_FAILURE = 1;
    public static final String ARPG_TOOL_USAGE = String.join("\n",
            "ARPG data tool. Every path is relative to the project root.",
            "  encode <text.json> [file.arpg]  Seal one text file (default target: same name, .arpg).",
            "  decode <file.arpg> [text.json]  Open one sealed file as text (default: print it).",
            "  convert <directory>             Seal every .json below the directory and delete the .json.",
            "  compact <directory>             Rewrite every quad-entry mesh below the directory in the compact layout.",
            "  export <directory>              Write a .json text copy beside every .arpg below the directory.",
            "  verify <file-or-directory>      Open every .arpg and report any that fail.");

    // Benchmark
    public static final String BENCHMARK_WORLD_NAME = EngineSetting.STARTING_WORLD;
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

    // Threading & Frame Rate
    public static final int AUTO_THREAD_POOL_RESERVED_CORES = 2;
    public static final int DEFAULT_IN_FLIGHT_MULTIPLIER = 3;
    public static final long FRAME_PACING_SLEEP_CHUNK_NANOS = 1_000_000L;
    public static final long FRAME_PACING_SLEEP_THRESHOLD_NANOS = 2_000_000L;
    public static final int MAX_THREAD_POOL_SIZE = 32;
    public static final int MIN_AUTO_THREAD_POOL_SIZE = 2;
    public static final String WORLD_STREAMING_THREAD_NAME = "WorldStreaming";
    public static final String GENERAL_THREAD_NAME = "General";
    public static final long NANOS_PER_MILLI = 1_000_000L;
    public static final long NANOS_PER_SECOND = 1_000_000_000L;
    public static final int TARGET_FRAME_RATE = 60;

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
    public static final long PROFILER_UNSTAMPED = Long.MIN_VALUE;

    // Window & Display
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

    // Sound — every sound is decoded once into 16-bit samples at no more than the sample rate cap, a spatial one
    // downmixed to mono so it can be placed, and played through a fixed pool of voices. A voice handle packs its
    // pool slot in the low bits and the generation of that slot above them, so a handle kept after its voice ended
    // or was taken never reaches the sound that took its slot.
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

    // Sound Defaults — every optional field of a sound's companion file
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

    // Sound Cues — what the game plays for each kind of moment, and the defaults of every optional cue field
    public static final String SOUND_CUE_PATH = "soundcues";
    public static final long SOUND_CUE_RANDOM_SEED = 0x50554E44L;
    public static final float DEFAULT_SOUND_CUE_VOLUME = 1f;
    public static final float DEFAULT_SOUND_CUE_VOLUME_VARIANCE = 0f;
    public static final float DEFAULT_SOUND_CUE_PITCH = 1f;
    public static final float DEFAULT_SOUND_CUE_PITCH_VARIANCE = 0f;
    public static final float DEFAULT_SOUND_CUE_FADE_SECONDS = 0.5f;

    // Sound Surfaces — the cue folder a block or covering names, and the four cues every surface folder holds
    public static final String SOUND_SURFACE_NONE = "";
    public static final String SOUND_SURFACE_CUE_PATH = "surfaces/";
    public static final String SOUND_SURFACE_STEP_CUE = "/Step";
    public static final String SOUND_SURFACE_DIG_CUE = "/Dig";
    public static final String SOUND_SURFACE_BREAK_CUE = "/Break";
    public static final String SOUND_SURFACE_PLACE_CUE = "/Place";
    public static final String SOUND_SURFACE_LEAVES = "leaves";
    public static final String SOUND_SURFACE_DECK = "wood";

    // Sound Cue Names — the moments the shared world sounds, each a file under SOUND_CUE_PATH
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

    // Sound Moments — how the shared world's movement, blows and ships set what they sound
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

    // Sound Decoding — where the backend writes a decoded file's format
    public static final int SOUND_VORBIS_FORMAT_FIELDS = 2;
    public static final int SOUND_VORBIS_FORMAT_CHANNELS = 0;
    public static final int SOUND_VORBIS_FORMAT_SAMPLE_RATE = 1;

    // Music Notes — a pitch is a MIDI note number, 60 is middle C (C4), twelve steps to an octave; a velocity is
    // how hard a note is played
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

    // Music Scales — the steps above a key's root each scale holds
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

    // Music Note Sets — the samples an instrument plays from, each region stretched no more than an octave from the
    // pitch it was recorded at, its volume no louder than the sample as recorded; the defaults of every optional field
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

    // Music Instruments — what plays notes, and the defaults of every optional field
    public static final String INSTRUMENT_PATH = "instruments";
    public static final String INSTRUMENT_DISPLAY_NAME_NONE = "";
    public static final int DEFAULT_INSTRUMENT_POLYPHONY = 16;
    public static final float DEFAULT_INSTRUMENT_VOLUME = 1f;
    public static final boolean DEFAULT_INSTRUMENT_PERCUSSION = false;
    public static final int INSTRUMENT_MIDI_PROGRAM_NONE = -1;
    public static final int INSTRUMENT_MIDI_PROGRAM_MAX = 127;
    public static final String ITEM_INSTRUMENT_NONE = "";
    public static final short INSTRUMENT_NONE = 0;

    // Music Sampler — the notes that sound at once, in a fixed array of slots; a note handle packs its slot in the
    // low bits and the generation of that slot above them
    public static final int SAMPLER_NOTE_COUNT = 32;
    public static final int SAMPLER_NOTE_SLOT_BITS = 8;
    public static final int SAMPLER_NOTE_SLOT_MASK = (1 << SAMPLER_NOTE_SLOT_BITS) - 1;
    public static final int SAMPLER_NOTE_GENERATION_MASK = 0x7FFFFF;
    public static final int SAMPLER_ROUND_ROBIN_MASK = 0x7FFFFFFF;
    public static final float SAMPLER_NOTE_FULL_VOLUME = 1f;
    public static final int SAMPLER_MIX_CHANNELS = 2;

    // Music Songs — a tick is a 480th of a quarter-note beat, as MIDI counts time; a tempo is quarter-note beats a
    // minute; a note is four packed ints, its start and length in ticks from its clip's start, its pitch and velocity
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

    // Music MIDI — Standard MIDI Files read and written as songs, player songs read from MEDIA_USER_DIRECTORY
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

    // Music Playback — the notes a song holds at once, let go when they end
    public static final int SONG_PLAYBACK_HELD_NOTE_COUNT = SAMPLER_NOTE_COUNT;
    public static final int SONG_PLAYBACK_START_TICK = -1;

    // Music Performance — an entity playing the instrument it holds: thirteen keys from one C to the next, the
    // velocity they start at and how far a step moves it, and how long the play clip stays after the last note
    public static final int PERFORMANCE_KEY_COUNT = 13;
    public static final int PERFORMANCE_KEY_CENTRE = 6;
    public static final int PERFORMANCE_VELOCITY_DEFAULT = 100;
    public static final int PERFORMANCE_VELOCITY_STEP = 10;
    public static final float PERFORMANCE_PLAY_LINGER_SECONDS = 0.4f;

    // Input & Bindings
    public static final int BINDING_MOUSE_CODE_OFFSET = 1000;
    public static final int INPUT_KEY_CODE_COUNT = 512;
    public static final int INPUT_MOUSE_BUTTON_COUNT = 8;
    public static final String INPUT_NAME_COMBO_SEPARATOR = " + ";
    public static final String INPUT_NAME_FIELD_SEPARATOR = "_";
    public static final String INPUT_NAME_MOUSE_PREFIX = "Mouse ";
    public static final String INPUT_NAME_UNKNOWN = "Unbound";
    public static final String INPUT_NAME_WORD_SEPARATOR = " ";

    // Camera Shake
    public static final float CAMERA_SHAKE_DECAY = 1.6f;
    public static final float CAMERA_SHAKE_FREQUENCY = 14f;
    public static final float CAMERA_SHAKE_HIT_HEALTH_MIN = 0.01f;
    public static final float CAMERA_SHAKE_HIT_TRAUMA_MIN = 0.4f;
    public static final float CAMERA_SHAKE_HIT_TRAUMA_PER_HEALTH = 2f;
    public static final float CAMERA_SHAKE_LAND_SPEED_MAX = 20f;
    public static final float CAMERA_SHAKE_LAND_SPEED_MIN = 6f;
    public static final float CAMERA_SHAKE_LAND_TRAUMA = 0.8f;
    public static final float CAMERA_SHAKE_MAX_PITCH_DEGREES = 3f;
    public static final float CAMERA_SHAKE_MAX_ROLL_DEGREES = 5f;
    public static final float CAMERA_SHAKE_MAX_YAW_DEGREES = 3f;
    public static final float CAMERA_SHAKE_RECOIL_TRAUMA = 0.45f;
    public static final long CAMERA_SHAKE_SEED_PITCH = 2L;
    public static final long CAMERA_SHAKE_SEED_ROLL = 3L;
    public static final long CAMERA_SHAKE_SEED_YAW = 1L;
    public static final float CAMERA_SHAKE_STAGGER_TRAUMA = 0.65f;
    public static final float CAMERA_SHAKE_TIME_PERIOD = 1000f;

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
    public static final int CHARACTER_DETAIL_DISTANCE_MAX = 48;
    public static final int CHARACTER_DETAIL_DISTANCE_MIN = 2;
    public static final int TEXTURE_QUALITY_LOW = 0;
    public static final int TEXTURE_QUALITY_MEDIUM = 1;
    public static final int TEXTURE_QUALITY_HIGH = 2;
    public static final int[] TEXTURE_ANISOTROPY_LEVELS = { 1, 2, 4, 8, 16 };
    public static final int TEXTURE_ANISOTROPY_DEFAULT = 8;

    // User Settings — Post Processing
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

    // World Scale
    public static final int BIOME_SIZE = 4;
    public static final int BLOCK_PALETTE_THRESHOLD = 512;
    public static final int BLOCK_STORAGE_POOL_CAPACITY = 1024;
    public static final float BLOCK_SIZE = 1.0f;
    public static final int CHUNKS_PER_PIXEL = 32;
    public static final int CHUNK_SIZE = 16;
    public static final int MACRO_CHUNK_SIZE = 16;
    public static final int MEGA_CHUNK_SIZE = 4;
    public static final int SUB_BLOCK_DIVISIONS = 2;
    public static final int SUB_VOXEL_RESOLUTION = 16;
    public static final int WORLD_HEIGHT = 64;

    // Globe — a globe world's image holds its six cube faces side by side in the standard cube map order, each as
    // tall as the image, and its cube rotation turns the block grid's cube inside the globe, in degrees about X, Y
    // and Z. Its canonical coordinates lay face after face along x a stride of face spans apart, with a margin of
    // spans before and after each face, so a place measured past a face's edge still names that face
    public static final int GLOBE_FACE_COUNT = 6;
    public static final float GLOBE_CUBE_ROTATION_MAX_DEGREES = 180f;
    public static final int GLOBE_FACE_STRIDE_SPANS = 3;
    public static final int GLOBE_FACE_MARGIN_SPANS = 1;
    public static final int GLOBE_GREAT_CIRCLE_FACES = 4;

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

    // Rendering Pipeline
    public static final float BLIT_FULLSCREEN_SENTINEL = -1f;
    public static final String BLIT_PREMULTIPLIED_UNIFORM = "u_premultiplied";
    public static final String BLIT_RESOLVE_UNIFORM = "u_resolve";
    public static final String CAMERA_DATA_UBO = "CameraData";
    public static final String CELESTIAL_DATA_UBO = "CelestialData";
    public static final int COMPOSITE_BUFFER_INITIAL_CAPACITY = 64;
    public static final int COMPOSITE_UPLOAD_VERSION_UNINITIALIZED = INDEX_NOT_FOUND;
    public static final String DEFAULT_BLIT_MATERIAL = "util/BlitMaterial";
    public static final String DEFAULT_BLIT_MESH = "util/BlitMesh";
    public static final int DEFAULT_BLOCK_DIRECTION = 4;
    public static final float DEFAULT_FBO_RESOLUTION_SCALE = 1.0f;
    public static final float FRUSTUM_ALWAYS_VISIBLE_DIST_SQ = 4.5f;
    public static final float FRUSTUM_CHUNK_BLEED_SCALE = 0.75f;
    public static final float FRUSTUM_HALF_PI = (float) (Math.PI / 2f);
    public static final float FRUSTUM_MIN_BLEED = 0.1f;
    public static final float FRUSTUM_PI = (float) Math.PI;
    public static final float FRUSTUM_PITCH_MIN_DIST_SQ = 25f;
    public static final float FRUSTUM_PITCH_POWER_ANGLE = 1f;
    public static final float FRUSTUM_PITCH_POWER_DISTANCE = 6f;
    public static final float FRUSTUM_TWO_PI = (float) (Math.PI * 2f);
    public static final int GL_TESS_CONTROL_SHADER = 0x8E88;
    public static final int GL_TESS_EVALUATION_SHADER = 0x8E87;
    public static final String GRID_COORDINATE_UBO = "GridCoordinateData";
    public static final int MAX_RENDER_CALLS_PER_FRAME = 16384;
    public static final float MESH_UV_EDGE_INSET_TEXELS = 0.05f;
    public static final int MESH_VERT_LIMIT = 32767;
    public static final String MOON_LIGHT_UBO = "MoonLightData";
    public static final String ORTHO_DATA_UBO = "OrthoData";
    public static final String PLAYER_POSITION_UBO = "PlayerPositionData";
    public static final int QUAD_INDEX_COUNT = 6;
    public static final int[] QUAD_INDEX_CORNERS = { 0, 1, 2, 2, 3, 0 };
    public static final int QUAD_TRIANGLE_COUNT = 2;
    public static final int QUAD_VERTEX_COUNT = 4;
    public static final String SHADER_ALIAS_ALBEDO = "Albedo";
    public static final float SHADER_ALIAS_DEFAULT_ALPHA = 1.0f;
    public static final String SHADER_ALIAS_GROWTH = "Growth";
    public static final int SHADER_UBO_UNSPECIFIED_BINDING = INDEX_NOT_FOUND;
    public static final String SPRITE_COLOR_UNIFORM = "u_color";
    public static final Color SPRITE_DEFAULT_COLOR = Color.WHITE;
    public static final String SPRITE_DEFAULT_MATERIAL = "sprites/StandardSpriteMaterial";
    public static final String SPRITE_DEFAULT_MESH = "sprites/SpriteMesh";
    public static final String SPRITE_STRETCH_UNIFORM = "u_stretch";
    public static final String SUN_LIGHT_UBO = "SunLightData";
    public static final int TRIANGLE_INDEX_COUNT = 3;
    public static final int TRIANGLE_VERTEX_COUNT = 3;
    public static final String UBO_TIME_DATA_NAME = "TimeData";
    public static final String WORLD_SHAPE_UBO = "WorldShapeData";

    // Texture Compression — BC7 mode 6 for colour and packed maps, BC5 for normal maps, as the GPU reads them
    public static final int GL_COMPRESSED_RGBA_BPTC_UNORM = 0x8E8C;
    public static final int GL_COMPRESSED_RG_RGTC2 = 0x8DBD;
    public static final int TEXTURE_BLOCK_EDGE = 4;
    public static final int TEXTURE_BLOCK_TEXELS = TEXTURE_BLOCK_EDGE * TEXTURE_BLOCK_EDGE;
    public static final int TEXTURE_BLOCK_BYTES = 16;
    public static final int TEXTURE_BC7_MODE6_HEADER = 1 << 6;
    public static final int TEXTURE_BC7_MODE6_HEADER_BITS = 7;
    public static final int TEXTURE_BC7_ENDPOINT_BITS = 7;
    public static final int TEXTURE_BC7_ENDPOINT_MAX = (1 << TEXTURE_BC7_ENDPOINT_BITS) - 1;
    public static final int TEXTURE_BC7_INDEX_BITS = 4;
    public static final int TEXTURE_BC7_ANCHOR_INDEX_BITS = TEXTURE_BC7_INDEX_BITS - 1;
    public static final int TEXTURE_BC7_INDEX_COUNT = 1 << TEXTURE_BC7_INDEX_BITS;
    public static final int TEXTURE_BC7_ANCHOR_INDEX_LIMIT = 1 << TEXTURE_BC7_ANCHOR_INDEX_BITS;
    public static final int[] TEXTURE_BC7_WEIGHTS = { 0, 4, 9, 13, 17, 21, 26, 30, 34, 38, 43, 47, 51, 55, 60, 64 };
    public static final int TEXTURE_BC7_WEIGHT_TOTAL = 64;
    public static final int TEXTURE_BC7_WEIGHT_ROUNDING = 32;
    public static final int TEXTURE_BC7_WEIGHT_SHIFT = 6;
    public static final int TEXTURE_BC7_PCA_ITERATIONS = 8;
    public static final int TEXTURE_BC7_REFINE_PASSES = 2;
    public static final float TEXTURE_BC7_FLAT_VARIANCE = 1e-4f;
    public static final int TEXTURE_BC4_BYTES = 8;
    public static final int TEXTURE_BC4_INDEX_BITS = 3;
    public static final int TEXTURE_BC4_PALETTE_SIZE = 1 << TEXTURE_BC4_INDEX_BITS;
    public static final int TEXTURE_BC4_INTERPOLATION_STEPS = TEXTURE_BC4_PALETTE_SIZE - 1;
    public static final int TEXTURE_BC5_CHANNELS = 2;

    // Texture Bake — what the bake tool writes under bakedtextures/ from the sources under textures/, one definition
    // per tile (its average, reveal, fallback and extra maps) and one file per tier it fills
    public static final String BAKED_TEXTURE_PATH = "bakedtextures";
    public static final String BAKED_TEXTURE_TILE_DIRECTORY = "tiles";
    public static final String BAKED_TEXTURE_TIER_PREFIX = "tier";
    public static final int TEXTURE_BAKE_VERSION = 1;
    public static final int[] TEXTURE_TIER_SIZES = { 128, 256, 512 };
    public static final int TEXTURE_TIER_COUNT = TEXTURE_TIER_SIZES.length;
    public static final int TEXTURE_TIER_BASE_SIZE = TEXTURE_TIER_SIZES[0];
    public static final int TEXTURE_TIER_TOP_SIZE = TEXTURE_TIER_SIZES[TEXTURE_TIER_COUNT - 1];
    public static final int TEXTURE_FALLBACK_SIZE = 16;
    public static final int TEXTURE_EXTRA_SIZE = 128;
    public static final int TEXTURE_NORMAL_SOURCE_CHANNELS = 3;
    public static final int TEXTURE_SCALAR_SOURCE_CHANNELS = 1;
    public static final float TEXTURE_COVERAGE_SCALE_MAX = 4f;
    public static final int TEXTURE_COVERAGE_SEARCH_STEPS = 12;
    public static final String TEXTURE_BAKE_KEY_SOURCE = "source";
    public static final String TEXTURE_BAKE_KEY_SIZE = "size";
    public static final String TEXTURE_BAKE_KEY_AVERAGE = "average";
    public static final String TEXTURE_BAKE_KEY_REVEAL = "reveal";
    public static final String TEXTURE_BAKE_KEY_SHARES = "shares";
    public static final String TEXTURE_BAKE_KEY_COLOR = "color";
    public static final String TEXTURE_BAKE_KEY_TINTABLE = "tintable";
    public static final String TEXTURE_BAKE_KEY_FALLBACK = "fallback";
    public static final String TEXTURE_BAKE_KEY_EXTRA = "extra";
    public static final String TEXTURE_TILE_NAME_SEPARATOR = "/";
    public static final String TEXTURE_ALIAS_KEY_DEFAULT_COLOR = "defaultColor";
    public static final int TEXTURE_ALIAS_DEFAULT_COLOR_CHANNELS = 3;
    public static final String TEXTURE_ALIAS_KEY_MAP = "map";
    public static final String TEXTURE_ALIAS_KEY_CHANNEL = "channel";
    public static final String TEXTURE_ALIAS_KEY_ALIASES = "aliases";

    // Texture Streaming — fixed pools allocated once from the quality setting; slot N of a tier holds the same tile
    // in every map's array, layer 0 of each array is the reserved sentinel, and the tile lookup texture maps a tile ID
    // to its slots in two words: the base and middle tier slots, then the top tier slot, the extra layer and the
    // fallback layer. Layouts must match includes/TileTextures.glsl.
    public static final int[] TEXTURE_TIER_SLOTS = { 1024, 256, 64 };
    public static final int TEXTURE_TILE_CAPACITY = 2047;
    public static final int TEXTURE_EXTRA_SLOTS = 255;
    public static final int TEXTURE_SENTINEL_LAYERS = 1;
    public static final int TEXTURE_LOOKUP_WIDTH = 256;
    public static final int TEXTURE_LOOKUP_WORDS = 2;
    public static final int TEXTURE_LOOKUP_WIDE_BITS = 16;
    public static final int TEXTURE_LOOKUP_NARROW_BITS = 8;
    public static final int TEXTURE_TIER_NONE = -1;
    public static final int TEXTURE_STREAM_MAX_IN_FLIGHT = 32;
    public static final int TEXTURE_STREAM_UPLOAD_BYTES_PER_FRAME = 2 * 1024 * 1024;
    public static final int TEXTURE_STREAM_STAGING_BUFFERS = 3;
    public static final int TEXTURE_STREAM_MAX_UPLOADS_PER_FLUSH = 64;
    public static final int TEXTURE_STREAM_USER_CAPACITY = 16384;
    public static final int TEXTURE_USER_BOUNDS_FLOATS = 4;
    public static final float TEXTURE_ENTITY_REACH_BLOCKS = 1f;
    public static final float TEXTURE_STREAM_PREFETCH_SECONDS = 1.5f;
    public static final float TEXTURE_STREAM_TIER_DISTANCE_BIAS = 1.5f;
    public static final String TEXTURE_STREAM_THREAD_NAME = GENERAL_THREAD_NAME;
    public static final int TEXTURE_SHADER_SAMPLER_HEADROOM = 2;
    public static final int TEXTURE_BPTC_CORE_MAJOR = 4;
    public static final int TEXTURE_BPTC_CORE_MINOR = 2;
    public static final String GL_EXTENSION_TEXTURE_COMPRESSION_BPTC = "GL_ARB_texture_compression_bptc";
    public static final String GL_EXTENSION_TEXTURE_FILTER_ANISOTROPIC = "GL_EXT_texture_filter_anisotropic";
    public static final String GL_EXTENSION_TEXTURE_FILTER_ANISOTROPIC_ARB = "GL_ARB_texture_filter_anisotropic";
    public static final String UNIFORM_TILE_SLOTS = "u_tileSlots";
    public static final String UNIFORM_TILE_EXTRA = "u_tileExtra";
    public static final String UNIFORM_TEXTURE_ANISOTROPY = "u_textureAnisotropy";
    public static final String[][] TEXTURE_TIER_SAMPLER_NAMES = {
            { "u_tileAlbedo0", "u_tileNormal0", "u_tileMaterial0" },
            { "u_tileAlbedo1", "u_tileNormal1", "u_tileMaterial1" },
            { "u_tileAlbedo2", "u_tileNormal2", "u_tileMaterial2" } };
    public static final String[] TEXTURE_FALLBACK_SAMPLER_NAMES = {
            "u_tileAlbedoFallback", "u_tileNormalFallback", "u_tileMaterialFallback" };
    public static final int TEXTURE_SINGLE_SAMPLER_COUNT = 2;
    public static final int TEXTURE_SAMPLER_COUNT = (TEXTURE_TIER_COUNT + 1) * TEXTURE_FALLBACK_SAMPLER_NAMES.length
            + TEXTURE_SINGLE_SAMPLER_COUNT;

    // Camera
    public static final float CAMERA_EYE_BLEND_DISTANCE = 1f;
    public static final float CAMERA_EYE_FORWARD = 0.13f;
    public static final float CAMERA_FAR_PLANE = 10000f;
    public static final float CAMERA_FIRST_PERSON_BEND_SHARE = 0.45f;
    public static final float CAMERA_FIRST_PERSON_THRESHOLD = 0.1f;
    public static final float CAMERA_FIRST_PERSON_TWIST_SHARE = 0.15f;
    public static final float CAMERA_MAX_PITCH_DEGREES = 89f;
    public static final float CAMERA_MIN_FOV_DEGREES = 1f;
    public static final float CAMERA_MAX_FOV_DEGREES = 179f;
    public static final float CAMERA_MIN_VIEWPORT_DIMENSION = 1f;
    public static final float CAMERA_NEAR_PLANE = 0.1f;
    public static final float CAMERA_ZOOM_DEFAULT = 4f;
    public static final float CAMERA_ZOOM_MAX = 6f;
    public static final float CAMERA_ZOOM_MIN = 0f;
    public static final float CAMERA_ZOOM_SCROLL_SPEED = 0.75f;
    public static final float CAMERA_ZOOM_SMOOTHING = 10f;
    public static final float CHARACTER_PREVIEW_CENTER_HEIGHT = 0.5f;
    public static final float CHARACTER_PREVIEW_DISTANCE = 2.1f;
    public static final float CHARACTER_PREVIEW_FOCUS_HEIGHT = 0.55f;
    public static final float CHARACTER_PREVIEW_LATERAL_OFFSET = 0.26f;
    public static final float CHARACTER_PREVIEW_LIFT = 0.2f;

    // Character Preview — zoom: while a slider is worked the preview closes in on the bones it moves, framing them
    // with this margin and never tighter than the smallest radius; turning the view eases it back out to the whole
    // body, and once the turn has stopped for the release time it eases back in and turns back to where it stood
    public static final float CHARACTER_PREVIEW_ZOOM_MARGIN = 0.08f;
    public static final float CHARACTER_PREVIEW_ZOOM_RADIUS_MIN = 0.12f;
    public static final float CHARACTER_PREVIEW_ZOOM_RATE = 4f;
    public static final float CHARACTER_PREVIEW_RETURN_RATE = 3f;
    public static final float CHARACTER_PREVIEW_RELEASE_SECONDS = 0.15f;
    public static final String UNIFORM_CAM_FAR_PLANE = "u_farPlane";
    public static final String UNIFORM_CAM_FOV = "u_cameraFOV";
    public static final String UNIFORM_CAM_INVERSE_PROJECTION = "u_inverseProjection";
    public static final String UNIFORM_CAM_INVERSE_VIEW = "u_inverseView";
    public static final String UNIFORM_CAM_NEAR_PLANE = "u_nearPlane";
    public static final String UNIFORM_CAM_POSITION = "u_cameraPosition";
    public static final String UNIFORM_CAM_PROJECTION = "u_projection";
    public static final String UNIFORM_CAM_VIEW = "u_view";
    public static final String UNIFORM_CAM_VIEWPORT = "u_viewport";
    public static final String UNIFORM_CAM_VIEW_PROJECTION = "u_viewProjection";
    public static final String UNIFORM_ORTHO_PROJECTION = "u_orthoProjection";
    public static final String UNIFORM_ORTHO_SCREEN_SIZE = "u_screenSize";
    public static final String UNIFORM_BONE_PALETTE = "u_bonePalette";
    public static final String ITEM_ROTATION_DATA_UBO = "ItemRotationData";
    public static final String BLOCK_ORIENTATION_MAP_DATA_UBO = "BlockOrientationMapData";
    public static final String SLICE_DATA_UBO = "SliceData";
    public static final String UNIFORM_BORDER = "u_border";
    public static final String UNIFORM_CHUNK_SIZE = "u_chunkSize";
    public static final String UNIFORM_CURRENT_DAY = "u_currentDay";
    public static final String UNIFORM_CURRENT_HOUR = "u_currentHour";
    public static final String UNIFORM_CURRENT_MINUTE = "u_currentMinute";
    public static final String UNIFORM_DELTA_TIME = "u_deltaTime";
    public static final String UNIFORM_DETAIL_RADIUS = "u_detailRadius";
    public static final String UNIFORM_CHARACTER_DETAIL = "u_characterDetail";
    public static final String UNIFORM_DEST_RECT = "u_destRect";
    public static final String UNIFORM_DISTANCE_FROM_CENTER = "u_distanceFromCenter";
    public static final String UNIFORM_FACE_ORIENTATIONS = "u_faceOrientations";
    public static final String UNIFORM_FONT_ATLAS = "u_fontAtlas";
    public static final String UNIFORM_GRID_POSITION = "u_gridPosition";
    public static final String UNIFORM_HORIZON_CURVATURE = "u_horizonCurvature";
    public static final String UNIFORM_MACRO_COVERAGE = "u_macroCoverage";
    public static final String UNIFORM_NATURAL_NOISE_LATTICE = "u_naturalNoiseLattice";
    public static final String UNIFORM_PLAYER_CHUNK_X = "u_playerChunkX";
    public static final String UNIFORM_PLAYER_CHUNK_Z = "u_playerChunkZ";
    public static final String UNIFORM_PLAYER_POSITION = "u_playerPosition";
    public static final String UNIFORM_RANDOM_NOISE_FROM_DAY = "u_randomNoiseFromDay";
    public static final String UNIFORM_RAW_TIME_OF_DAY = "u_rawTimeOfDay";
    public static final String UNIFORM_RENDER_DISTANCE = "u_renderDistance";
    public static final String UNIFORM_RESOLUTION = "u_resolution";
    public static final String UNIFORM_ROTATIONS = "u_rotations";
    public static final String UNIFORM_SOURCE = "u_source";
    public static final String UNIFORM_SPRITE = "u_sprite";
    public static final String UNIFORM_TEX_SIZE = "u_texSize";
    public static final String UNIFORM_TIME = "u_time";
    public static final String UNIFORM_TIME_OF_DAY = "u_timeOfDay";
    public static final String UNIFORM_TIME_OF_YEAR = "u_timeOfYear";
    public static final String UNIFORM_TRANSFORM = "u_transform";
    public static final String UNIFORM_WEATHER_CELLS = "u_weatherCells";
    public static final String UNIFORM_WEATHER_DOME = "u_weatherDome";
    public static final String UNIFORM_WEATHER_LAYER_COLOR = "u_weatherLayerColor";
    public static final String UNIFORM_WEATHER_LAYER_COUNT = "u_weatherLayerCount";
    public static final String UNIFORM_WEATHER_LAYER_NOISE = "u_weatherLayerNoise";
    public static final String UNIFORM_WEATHER_LAYER_PRECIPITATION = "u_weatherLayerPrecipitation";
    public static final String UNIFORM_WEATHER_LAYER_SHAPE = "u_weatherLayerShape";
    public static final String UNIFORM_WEATHER_LAYER_SURFACE = "u_weatherLayerSurface";
    public static final String UNIFORM_WEATHER_MAP_ORIGIN = "u_weatherMapOrigin";

    // Post Processing
    public static final String UNIFORM_ANTI_ALIASING = "u_antiAliasing";
    public static final String UNIFORM_BLOOM_ENABLED = "u_bloomEnabled";
    public static final String UNIFORM_BLOOM_INTENSITY = "u_bloomIntensity";
    public static final String UNIFORM_BRIGHTNESS = "u_brightness";
    public static final String UNIFORM_CHROMATIC_ABERRATION = "u_chromaticAberration";
    public static final String UNIFORM_CONTRAST = "u_contrast";
    public static final String UNIFORM_DOF_BLUR = "u_dofBlur";
    public static final String UNIFORM_DOF_ENABLED = "u_dofEnabled";
    public static final String UNIFORM_DOF_STRENGTH = "u_dofStrength";
    public static final String UNIFORM_FILM_GRAIN = "u_filmGrain";
    public static final String UNIFORM_OUTLINE_ENABLED = "u_outlineEnabled";
    public static final String UNIFORM_OUTLINE_STRENGTH = "u_outlineStrength";
    public static final String UNIFORM_OUTLINE_THICKNESS = "u_outlineThickness";
    public static final String UNIFORM_SATURATION = "u_saturation";
    public static final String UNIFORM_VIGNETTE = "u_vignette";

    // Lighting
    public static final int CELESTIAL_KEPLER_ITERATIONS = 6;
    public static final double CELESTIAL_CELSIUS_TO_KELVIN = 273.15;
    public static final double CELESTIAL_REFRACTION_SCALE = 1.02;
    public static final double CELESTIAL_REFRACTION_LIFT = 10.3;
    public static final double CELESTIAL_REFRACTION_OFFSET = 5.11;
    public static final double CELESTIAL_REFRACTION_REFERENCE_KELVIN = 283.0;
    public static final double CELESTIAL_REFRACTION_MIN_ALTITUDE_DEGREES = -1.9;
    public static final double CELESTIAL_REFRACTION_FADE_DEGREES = 3.0;
    public static final double CELESTIAL_REFRACTION_SQUASH_STEP_DEGREES = 0.5;
    public static final double CELESTIAL_REFRACTION_SQUASH_MIN = 0.5;
    public static final double CELESTIAL_AIR_MASS_SCALE = 0.50572;
    public static final double CELESTIAL_AIR_MASS_OFFSET_DEGREES = 6.07995;
    public static final double CELESTIAL_AIR_MASS_EXPONENT = -1.6364;
    public static final double CELESTIAL_AIR_CLEAR_TRANSMITTANCE = 0.7;
    public static final double CELESTIAL_AIR_TRANSMITTANCE_EXPONENT = 0.678;
    public static final float CELESTIAL_POLE_MAX_ELEVATION_DEGREES = 90f;
    public static final float DEFAULT_MOON_DISTANCE = 60.3f;
    public static final float DEFAULT_MOON_RADIUS = 0.2727f;
    public static final float DEFAULT_STAR_ECCENTRICITY = 0.0167f;
    public static final float DEFAULT_STAR_EQUINOX = 0.0f;
    public static final float DEFAULT_STAR_PERIHELION = 0.0f;
    public static final float MOON_BRIGHTNESS_BASE = 0.7f;
    public static final float MOON_BRIGHTNESS_LUNAR_SCALE = 0.3f;
    public static final float MOON_COLOR_B = 1.0f;
    public static final float MOON_COLOR_G = 0.85f;
    public static final float MOON_COLOR_R = 0.75f;
    public static final float MOON_MAX_INCLINATION_DEGREES = 90f;
    public static final float MOON_MAX_INTENSITY = 0.25f;
    public static final float MOON_PHASE_MAX = 0.95f;
    public static final float MOON_PHASE_MIN = 0.05f;
    public static final String UNIFORM_MOON_COLOR = "u_moonColor";
    public static final String UNIFORM_MOON_DIRECTION = "u_moonDirection";
    public static final String UNIFORM_MOON_INTENSITY = "u_moonIntensity";
    public static final String UNIFORM_MOON_SCALE = "u_moonScale";
    public static final String UNIFORM_MOON_SQUASH = "u_moonSquash";
    public static final String UNIFORM_STAR_ROTATION = "u_starRotation";
    public static final String UNIFORM_SUN_COLOR = "u_sunColor";
    public static final String UNIFORM_SUN_DIRECTION = "u_sunDirection";
    public static final String UNIFORM_SUN_INTENSITY = "u_sunIntensity";
    public static final String UNIFORM_SUN_SCALE = "u_sunScale";
    public static final String UNIFORM_SUN_SQUASH = "u_sunSquash";

    // Block & World
    public static final String AIR_BLOCK_NAME = "TerraArcanaBlocks/Air";
    public static final double BLOCK_CENTER_OFFSET = 0.5;
    public static final double PIXEL_CENTER_OFFSET = 0.5;
    public static final int BLOCK_MAP_COLOR_UNDEFINED = -1;
    public static final int BLOCK_TEXTURE_UNDEFINED = -1;
    public static final float BLOCK_VISCOSITY_UNDEFINED = -1.0f;
    public static final int CHUNK_POOL_MAX_OVERFLOW = 32;
    public static final String CHUNK_VAO = "util/vao/ChunkVAO";
    public static final int COMPLEX_TICK_INTERVAL_FRAMES = 60;
    public static final int COMPLEX_TICK_PHASE_FRAMES = 30;
    public static final float DEFAULT_ATMOSPHERE_SCALE_HEIGHT_BLOCKS = 1500f;
    public static final float DEFAULT_AXIAL_TILT_DEGREES = 23.5f;
    public static final short DEFAULT_BLOCK_ORIENTATION = (short) (DEFAULT_BLOCK_DIRECTION * 4);
    public static final String DEFAULT_CALENDAR_NAME = "standard/Default";
    public static final double STAR_TEMPERATURE_EXPONENT = 0.25;
    public static final float DEFAULT_GRAVITY_MULTIPLIER = 1.0f;
    public static final float DEFAULT_GRAVITY_X = 0.0f;
    public static final float DEFAULT_GRAVITY_Y = -1.0f;
    public static final float DEFAULT_GRAVITY_Z = 0.0f;
    public static final float DEFAULT_PLANETARY_OFFSET = 0.0f;
    public static final boolean DEFAULT_TICK_TIME = true;
    public static final float DEFAULT_WORLD_ROTATION_SPEED = 1.0f;
    public static final int ENCODED_FACE_NATURAL_FULL_OFFSET = 24;
    public static final int ENCODED_FACE_SPIN_COUNT = 4;
    public static final int FULL_TICK_INTERVAL_FRAMES = 60;
    public static final int FULL_TICK_PHASE_FRAMES = 0;
    public static final int GRID_SLOTS_SCAN_PER_FRAME = 32;
    public static final int LIQUID_TICK_INTERVAL_FRAMES = 6;
    public static final int LIQUID_TICK_PHASE_FRAMES = 3;
    public static final int MAX_CHUNK_GPU_UPLOADS_PER_FRAME = 16;
    public static final int MAX_CHUNK_STREAM_PER_BATCH = 32;
    public static final int MAX_CHUNK_STREAM_PER_FRAME = 128;
    public static final int MAX_CHUNK_STREAM_PER_QUEUE = 1024;
    public static final int MAX_CHUNK_UNLOADS_PER_FRAME = 64;
    public static final int MAX_MEGA_GPU_UPLOADS_PER_FRAME = 4;
    public static final int MEGA_ASSESS_PER_FRAME = GRID_SLOTS_SCAN_PER_FRAME / MEGA_CHUNK_SIZE;
    public static final int MEGA_POOL_MAX_OVERFLOW = 8;
    public static final int PARTIAL_TICK_INTERVAL_FRAMES = 60;
    public static final int PARTIAL_TICK_PHASE_FRAMES = 15;
    public static final String STARTING_WORLD = "TerraArcana";
    public static final int WORLD_RENDER_ENTRY_POOL_MAX_PER_MATERIAL = 256;
    public static final int WORLD_TICK_REBUILDS_PER_FRAME = 4;

    // Macro Terrain
    public static final int MACRO_ADMISSIONS_PER_FRAME = 16;
    public static final float MACRO_ANCHOR_CENTER_CHUNKS = 0.5f;
    public static final int MACRO_ASSESS_PER_FRAME = 128;
    public static final float MACRO_CELL_ANGLE_RADIANS = 0.03f;
    public static final int MACRO_CELLS_PER_SIDE_MAX = 32;
    public static final int MACRO_CELLS_PER_SIDE_MIN = 1;
    public static final int MACRO_COVERAGE_BITS_PER_WORD = Integer.SIZE;
    public static final String MACRO_COVERAGE_UBO = "MacroCoverageData";
    public static final float MACRO_COVER_OWN_CHUNK = -1f;
    public static final int MACRO_COVERAGE_MASK_WORDS = MACRO_CHUNK_SIZE * MACRO_CHUNK_SIZE
            / MACRO_COVERAGE_BITS_PER_WORD;
    public static final int MACRO_COVERAGE_TREE_BIT_OFFSET = MACRO_CHUNK_SIZE * MACRO_CHUNK_SIZE;
    public static final int MACRO_COVERAGE_WORD_COUNT = MACRO_COVERAGE_MASK_WORDS * 2;
    public static final int MACRO_COVERAGE_VECTOR_COUNT = MACRO_COVERAGE_WORD_COUNT / VECTOR4_COMPONENT_COUNT;
    public static final String MACRO_MATERIAL = "surface/MacroTerrainMaterial";
    public static final int MACRO_POOL_MAX_OVERFLOW = 16;
    public static final float MACRO_RENDER_DISTANCE_BLOCKS = 8192f;
    public static final int MACRO_TILE_SIZE_BLOCKS = MACRO_CHUNK_SIZE * CHUNK_SIZE;
    public static final int MACRO_RING_REACH_TILES = (int) Math.ceil(MACRO_RENDER_DISTANCE_BLOCKS
            / MACRO_TILE_SIZE_BLOCKS) + 1;
    public static final float MACRO_SKIRT_DEPTH_CELLS = 1f;
    public static final int MACRO_STREAMING_MARGIN_CHUNKS = MACRO_CHUNK_SIZE;
    public static final String MACRO_STREAMING_THREAD_NAME = "MacroStreaming";
    public static final float MACRO_SURFACE_OFFSET_BLOCKS = BLOCK_SIZE;
    public static final String MACRO_VAO = "util/vao/MacroVAO";
    public static final int MACRO_VERTEX_FLOAT_COUNT = 6;
    public static final int MAX_MACRO_GPU_UPLOADS_PER_FRAME = 16;

    // Macro Water
    public static final int MACRO_WATER_COVERAGE_SIZE = RENDER_DISTANCE_MAX;
    public static final String MACRO_WATER_MATERIAL = "liquid/MacroWaterMaterial";
    public static final int MACRO_WATER_MASK_TEXELS_PER_TILE = 16;
    public static final int MACRO_WATER_MASK_TILES = MACRO_RING_REACH_TILES * 2 + 1;
    public static final int MACRO_WATER_MASK_SIZE = MACRO_WATER_MASK_TILES * MACRO_WATER_MASK_TEXELS_PER_TILE;
    public static final int MACRO_WATER_MASK_SPAN_CHUNKS = MACRO_WATER_MASK_TILES * MACRO_CHUNK_SIZE;
    public static final String MACRO_WATER_VAO = "util/vao/MacroWaterVAO";
    public static final String UNIFORM_MACRO_WATER_ANCHOR = "u_macroWaterAnchor";
    public static final String UNIFORM_MACRO_WATER_COVERAGE = "u_macroWaterCoverage";
    public static final String UNIFORM_MACRO_WATER_MASK = "u_macroWaterMask";

    // World Map — a tile pyramid whose finest tile spans one macro tile at one block per texel
    public static final int MAP_CHUNKS_PER_FRAME = 24;
    public static final long MAP_CHUNK_VERSION_NONE = -1L;
    public static final int MAP_COLOR_UNKNOWN = 0x202020;
    public static final int MAP_COLOR_WATER_DEEP = 0x05295C;
    public static final int MAP_COLOR_WATER_SHALLOW = 0x38CCC2;
    public static final float MAP_HILLSHADE_STRENGTH = 0.35f;
    public static final float MAP_LIGHT_X = -0.70710677f;
    public static final float MAP_LIGHT_Z = -0.70710677f;
    public static final int MAP_MAX_LEVELS = 24;
    public static final float MAP_RELIEF_PER_BLOCK = 0.6f;
    public static final float MAP_SLOPE_END = 0.75f;
    public static final float MAP_SLOPE_START = 0.35f;
    public static final String MAP_THREAD_NAME = "WorldMap";
    public static final int MAP_TILE_CACHE_MAX = 192;
    public static final int MAP_TILE_KEY_LEVEL_SHIFT = 48;
    public static final long MAP_TILE_KEY_AXIS_MASK = 0xFFFFFFL;
    public static final int MAP_TILE_KEY_X_SHIFT = 24;
    public static final int MAP_TILE_SAMPLE_SPACING_MIN_BLOCKS = 2;
    public static final int MAP_TILE_SAMPLES_PER_SIDE = 128;
    public static final int MAP_TILE_TEXELS = MACRO_TILE_SIZE_BLOCKS;
    public static final int MAP_TILE_UPLOADS_PER_FRAME = 4;
    public static final float MAP_WATER_CLEAR_BLOCKS = 4f;
    public static final float MAP_WATER_DEEP_BLOCKS = 24f;
    public static final float MAP_WATER_FLOOR_SHARE = 0.45f;

    // World Map — the shared day and night and weather overlays any view can show, and how far a world image edit
    // reaches past the pixels it changed, through the biome field's blend and warp
    public static final int MAP_EDIT_MARGIN_PIXELS = 2;

    // Map Globe — a globe tile's reach from its middle as a share of its side, how many steps along each side its
    // window rectangle is found from, and how far that rectangle is widened for the bow of its edges between them
    public static final double MAP_GLOBE_TILE_REACH = 0.8;
    public static final int MAP_GLOBE_TILE_BOUND_STEPS = 2;
    public static final float MAP_GLOBE_TILE_BOW_SHARE = 0.1f;
    public static final float MAP_GLOBE_TILE_BOW_PIXELS = 2f;
    public static final float MAP_NIGHT_ELEVATION_DARK = -0.2f;
    public static final float MAP_NIGHT_ELEVATION_LIGHT = 0.1f;
    public static final int MAP_OVERLAY_DAYLIGHT_COLUMNS = 256;
    public static final int MAP_OVERLAY_DAYLIGHT_ROWS = 64;
    public static final int MAP_OVERLAY_WEATHER_SAMPLES_PER_FRAME = 512;
    public static final int MAP_OVERLAY_WEATHER_TEXELS = 256;

    // World — live edits restream what they reach of every loaded grid once edits have been quiet this long, and an
    // edited world pixel reaches terrain this far past itself, through the biome field and the constructs it places
    public static final float WORLD_LIVE_REBUILD_DELAY_SECONDS = 0.4f;
    public static final int WORLD_LIVE_REBUILD_MARGIN_CHUNKS = MAP_EDIT_MARGIN_PIXELS * CHUNKS_PER_PIXEL
            + EngineSetting.CONSTRUCT_MAX_EXTENT_BLOCKS / CHUNK_SIZE;

    // Sub-Block
    public static final int CHUNK_VERTEX_FLOAT_COUNT = 16;
    public static final int GEOMETRY_EDGE_BITS_PER_CELL = 4;
    public static final int GEOMETRY_EDGE_CELLS_PER_WORD = 6;
    public static final int GEOMETRY_MAX_MERGE_EXTENT = 10;
    public static final int GEOMETRY_META_ENCODED_FACE_BITS = 6;
    public static final int GEOMETRY_META_FACE_BITS = 3;
    public static final int GEOMETRY_META_SIZE_BITS = 5;
    public static final int SUB_BLOCK_MASK_EMPTY = 0;
    public static final int SUB_BLOCK_OCTANT_COUNT = SUB_BLOCK_DIVISIONS * SUB_BLOCK_DIVISIONS
            * SUB_BLOCK_DIVISIONS;
    public static final int SUB_BLOCK_MASK_FULL = (1 << SUB_BLOCK_OCTANT_COUNT) - 1;
    public static final int SUB_BLOCK_MASK_REFUSED = -1;
    public static final float SUB_BLOCK_SIZE = BLOCK_SIZE / SUB_BLOCK_DIVISIONS;
    public static final float SUB_BLOCK_SMOOTHING_THRESHOLD_BLOCKS = 0.5f;

    // Quad Records — the packed per-quad records terrain and water draw from, pulled by their shaders from a buffer
    // texture with no vertex attributes. Word 0 of every layout is the quad's position in sub-blocks from its draw's
    // origin, so merging shifts a record with one add. A solid record carries the geometry meta word, the content its
    // block holds above the meta's flags, the coverage word below the tile's ID (QUAD_RECORD_TILE_SHIFT up, so a tile
    // ID fits in sixteen bits), then one stream of 24-bit words — four corner tints, four low and four high edge words
    // — packed four words to three ints. A liquid record carries its face, extents, level and tidal flag in one word.
    // Layouts must match includes/QuadRecord.glsl.
    public static final String QUAD_VAO = "util/vao/QuadVAO";
    public static final String UNIFORM_QUAD_BUFFER = "u_quadBuffer";
    public static final int QUAD_PACKET_INITIAL_BUCKETS = 4;
    public static final int QUAD_BUFFER_SHRINK_DIVISOR = 4;
    public static final int QUAD_RECORD_POSITION_X_BITS = 10;
    public static final int QUAD_RECORD_POSITION_Z_BITS = 10;
    public static final int QUAD_RECORD_POSITION_Z_SHIFT = QUAD_RECORD_POSITION_X_BITS;
    public static final int QUAD_RECORD_POSITION_Y_SHIFT = QUAD_RECORD_POSITION_X_BITS + QUAD_RECORD_POSITION_Z_BITS;
    public static final int QUAD_RECORD_TEXEL_INTS = 4;
    public static final int QUAD_RECORD_SOLID_INTS = 12;
    public static final int QUAD_RECORD_TILE_SHIFT = 16;
    public static final int QUAD_RECORD_STREAM_WORD_BITS = 24;
    public static final int QUAD_RECORD_STREAM_WORD_MASK = (1 << QUAD_RECORD_STREAM_WORD_BITS) - 1;
    public static final int QUAD_RECORD_LIQUID_INTS = 2;
    public static final int QUAD_RECORD_LIQUID_SIZE_A_SHIFT = GEOMETRY_META_FACE_BITS;
    public static final int QUAD_RECORD_LIQUID_SIZE_BITS = 4;
    public static final int QUAD_RECORD_LIQUID_SIZE_B_SHIFT = QUAD_RECORD_LIQUID_SIZE_A_SHIFT
            + QUAD_RECORD_LIQUID_SIZE_BITS;
    public static final int QUAD_RECORD_LIQUID_LEVEL_SHIFT = QUAD_RECORD_LIQUID_SIZE_B_SHIFT
            + QUAD_RECORD_LIQUID_SIZE_BITS;
    public static final int QUAD_RECORD_LIQUID_LEVEL_BITS = 7;
    public static final int QUAD_RECORD_LIQUID_TIDAL_SHIFT = QUAD_RECORD_LIQUID_LEVEL_SHIFT
            + QUAD_RECORD_LIQUID_LEVEL_BITS;
    public static final int QUAD_RECORD_LIQUID_FLOW_SHIFT = QUAD_RECORD_LIQUID_TIDAL_SHIFT + 1;
    public static final int QUAD_RECORD_LIQUID_FLOW_BITS = 5;
    public static final int QUAD_RECORD_LIQUID_FALL_SHIFT = QUAD_RECORD_LIQUID_FLOW_SHIFT
            + QUAD_RECORD_LIQUID_FLOW_BITS;

    // Liquid Flow — the way a column's water runs, one code per block column: still, one of a ring of directions
    // (east first, turning toward south), or churning where water pours onto it from beside; an upright face water
    // pours out through, over open air or down onto the same liquid standing lower, falls
    public static final int LIQUID_FLOW_DIRECTIONS = 16;
    public static final byte LIQUID_FLOW_STILL = 0;
    public static final byte LIQUID_FLOW_CHURN = (byte) (LIQUID_FLOW_DIRECTIONS + 1);
    public static final byte LIQUID_FLOW_FALL = (byte) (LIQUID_FLOW_DIRECTIONS + 2);

    // Liquid Falls — water pouring over open air: an upright face carries how far above its top edge its fall's lip
    // stands and a churning top face the drop poured onto it, both held to the most the record's fall bits hold; the
    // foot of a fall is kept per subchunk as one packed word: the cell it churns, the pool face's extents along x and
    // z less one, the drop and the side it pours from
    public static final int LIQUID_FALL_DROP_BITS = 8;
    public static final int LIQUID_FALL_MAX_BLOCKS = (1 << LIQUID_FALL_DROP_BITS) - 1;
    public static final int LIQUID_FALL_FOOT_NONE = 0;
    public static final int LIQUID_FALL_FOOT_CELL_BITS = 4;
    public static final int LIQUID_FALL_FOOT_CELL_MASK = (1 << LIQUID_FALL_FOOT_CELL_BITS) - 1;
    public static final int LIQUID_FALL_FOOT_Y_SHIFT = LIQUID_FALL_FOOT_CELL_BITS;
    public static final int LIQUID_FALL_FOOT_Z_SHIFT = LIQUID_FALL_FOOT_Y_SHIFT + LIQUID_FALL_FOOT_CELL_BITS;
    public static final int LIQUID_FALL_FOOT_SIZE_X_SHIFT = LIQUID_FALL_FOOT_Z_SHIFT + LIQUID_FALL_FOOT_CELL_BITS;
    public static final int LIQUID_FALL_FOOT_SIZE_Z_SHIFT = LIQUID_FALL_FOOT_SIZE_X_SHIFT
            + LIQUID_FALL_FOOT_CELL_BITS;
    public static final int LIQUID_FALL_FOOT_DROP_SHIFT = LIQUID_FALL_FOOT_SIZE_Z_SHIFT + LIQUID_FALL_FOOT_CELL_BITS;
    public static final int LIQUID_FALL_FOOT_SIDE_SHIFT = LIQUID_FALL_FOOT_DROP_SHIFT + LIQUID_FALL_DROP_BITS;
    public static final int LIQUID_FALL_FOOT_SIDE_MASK = 3;
    public static final int LIQUID_FALL_FEET_INITIAL = 8;

    // Coverage — a covering's ID and level packed into one short per cell, the same with the face it shows on packed
    // into one exact float per vertex, and the table the surface shader reads every covering's tiles from
    public static final int COVERAGE_LEVEL_BITS = 4;
    public static final int COVERAGE_LEVEL_MAX = (1 << COVERAGE_LEVEL_BITS) - 1;
    public static final short COVERAGE_NONE = 0;
    public static final int COVERAGE_VERTEX_ID_SHIFT = COVERAGE_LEVEL_BITS + 1;
    public static final int COVERAGE_VERTEX_SIDE_BIT = 1 << COVERAGE_LEVEL_BITS;
    public static final String COVERING_DATA_UBO = "CoveringData";
    public static final int COVERING_ID_COUNT = 64;
    public static final int COVERING_FACES_PER_COVERING = 2;
    public static final int COVERING_FACE_COUNT = COVERING_ID_COUNT * COVERING_FACES_PER_COVERING;
    public static final float COVERING_TILE_NONE = -1f;
    public static final String UNIFORM_COVERING_REVEAL_COLOR = "u_coveringRevealColor";
    public static final String UNIFORM_COVERING_REVEAL_SHARES = "u_coveringRevealShares";
    public static final String UNIFORM_COVERING_REVEAL_TINTABLE = "u_coveringRevealTintable";
    public static final String UNIFORM_COVERING_STYLE = "u_coveringStyle";
    public static final String UNIFORM_COVERING_TILES = "u_coveringTiles";

    // Coverage Reveal — how a covering's tile shows over a face, which the surface shader draws in full within the
    // detail radius and the texture builder bakes for every tile so distant faces and maps approximate it: a texel
    // shows once its growth is reached and its alpha clears the cutoff, and takes the biome's tint as far as its
    // chroma stays below the band. Shares travel one byte per level, four levels to an int.
    public static final float COVERAGE_ALPHA_CUTOFF = 0.5f;
    public static final int COVERAGE_SHARE_BITS = Byte.SIZE;
    public static final int COVERAGE_SHARE_MAX = (1 << COVERAGE_SHARE_BITS) - 1;
    public static final int COVERAGE_SHARES_PER_WORD = Integer.SIZE / COVERAGE_SHARE_BITS;
    public static final float COVERAGE_TINT_CHROMA_HIGH = 0.3f;
    public static final float COVERAGE_TINT_CHROMA_LOW = 0.08f;

    // Coverage Growth — how often coverage ticks, how many cells of a covered subchunk each tick draws, how far up
    // or down a covering spreads, and the salts its rolls are drawn with
    public static final int COVERAGE_SPREAD_REACH_Y = 1;
    public static final long COVERAGE_SPREAD_DIRECTION_SALT = 0x2C7B19E05D3F8A64L;
    public static final long COVERAGE_SPREAD_HEIGHT_SALT = 0x71E4A0C58B26D39FL;
    public static final long COVERAGE_SPREAD_SALT = 0x4A9F3D61C07E2B85L;
    public static final long COVERAGE_GROWTH_SALT = 0x93D50B7A2E1C648FL;
    public static final long COVERAGE_SAMPLE_SALT = 0x5E08C3B7F1A9246DL;
    public static final int COVERAGE_TICK_INTERVAL_FRAMES = 20;
    public static final int COVERAGE_TICK_PHASE_FRAMES = 10;
    public static final int COVERAGE_TICK_SAMPLES_PER_SUBCHUNK = 64;

    // Covering Defaults — every optional field of a covering file
    public static final float DEFAULT_COVERING_GROWTH_CHANCE = 0.05f;
    public static final int DEFAULT_COVERING_MOISTURE_RADIUS = 0;
    public static final boolean DEFAULT_COVERING_REQUIRES_OPEN_TOP = true;
    public static final float DEFAULT_COVERING_SPREAD_CHANCE = 0f;
    public static final int DEFAULT_COVERING_SPREAD_LEVEL = COVERAGE_LEVEL_MAX;
    public static final float DEFAULT_COVERING_TINT_STRENGTH = 1f;
    public static final String COVERING_DROP_NONE = "";
    public static final String COVERING_TEXTURE_NONE = "";

    // Contents — the ore, rock or root a whole block holds and how much of it, its ID above the amount's bits in one
    // short per cell, the same word carried in the geometry meta word above the quad's flags, and the table the
    // surface shader reads every content's overlay tile and baked approximation from
    public static final int CONTENT_ID_BITS = 8;
    public static final int CONTENT_ID_COUNT = 1 << CONTENT_ID_BITS;
    public static final int CONTENT_AMOUNT_BITS = 3;
    public static final int CONTENT_AMOUNT_MAX = (1 << CONTENT_AMOUNT_BITS) - 1;
    public static final int CONTENT_WORD_MASK = (1 << (CONTENT_ID_BITS + CONTENT_AMOUNT_BITS)) - 1;
    public static final short CONTENT_NONE = 0;
    public static final String CONTENT_DATA_UBO = "ContentData";
    public static final String UNIFORM_CONTENT_REVEAL = "u_contentReveal";
    public static final String UNIFORM_CONTENT_REVEAL_SHARES = "u_contentRevealShares";
    public static final String UNIFORM_CONTENT_TILES = "u_contentTiles";

    // Content Defaults — every optional field of a content file
    public static final int DEFAULT_CONTENT_BREAK_TIER = 0;
    public static final int DEFAULT_CONTENT_DURABILITY = 0;
    public static final int DEFAULT_CONTENT_MAX_AMOUNT = CONTENT_AMOUNT_MAX;
    public static final String CONTENT_ITEM_TEXTURE_NONE = "";

    // Biome Coverings — the tint a biome lends the coverings that grow in it, and the optional coverings it lays
    public static final String DEFAULT_BIOME_COVERING_TINT = "#8CB85C";
    public static final int DEFAULT_BIOME_COVERING_VARIANCE = 0;
    public static final int BIOME_COVERING_VARIANCE_PATCH_BLOCKS = 4;
    public static final long BIOME_COVERING_VARIANCE_SALT = 0x6F2A8D41C9B37E05L;

    // Liquid & Swimming
    public static final int LIQUID_BASIN_MIN_DEPTH = 8;
    public static final int LIQUID_BASIN_SCAN_LIMIT = 1024;
    public static final int LIQUID_BASIN_TRIGGER_LEVEL = 32;
    public static final float LIQUID_EVAPORATION_CHANCE = 0.125f;
    public static final int LIQUID_EVAPORATION_LEVEL = 3;
    public static final int LIQUID_EVAPORATION_RATE = 1;
    public static final float LIQUID_FLOW_INTERVAL_MAX_SECONDS = 20.0f;
    public static final float LIQUID_FLOW_INTERVAL_MIN_SECONDS = 0.1f;
    public static final short LIQUID_LEVEL_BLOCKED = -1;
    public static final short LIQUID_LEVEL_EMPTY = 0;
    public static final short LIQUID_LEVEL_MAX = 64;
    public static final float LIQUID_NO_SURFACE = Float.NaN;
    public static final int LIQUID_PERMANENCE_THRESHOLD = 512;
    public static final int LIQUID_SCAN_SUBCHUNK_LIMIT = 32;
    public static final int LIQUID_SPREAD_LOSS = 1;
    public static final int LIQUID_SPREAD_MIN_DIFFERENCE = 2;
    public static final int LIQUID_SPREAD_RATE = 4;
    public static final float LIQUID_VISCOSITY_TO_FLOW_SECONDS = 2.0f;
    public static final int LIQUID_WET_MIN_LEVEL = 4;
    public static final float SWIM_CLIMB_OUT_HEIGHT_FRACTION = 0.6f;
    public static final float SWIM_CLIMB_OUT_LIFT = 0.05f;
    public static final float SWIM_CLIMB_OUT_MAX_VISCOSITY = 1.0f;
    public static final int SWIM_CLIMB_OUT_SCAN_DEPTH = 4;
    public static final float SWIM_DEEP_THRESHOLD = 0.1f;
    public static final float SWIM_DEPTH_FRACTION = 0.75f;
    public static final float SWIM_DIVE_PITCH_THRESHOLD = 0.5f;
    public static final float SWIM_DIVE_SPEED = 2.0f;
    public static final float SWIM_HEAD_CLEARANCE = 0.12f;
    public static final float SWIM_LEAP_REST_TOLERANCE = 0.1f;
    public static final float SWIM_MIN_SPEED_MULTIPLIER = 0.15f;
    public static final float SWIM_SINK_SPEED = 0.15f;
    public static final float SWIM_SURFACE_HOLD_DEPTH = 0.6f;
    public static final float SWIM_TREAD_RESPONSIVENESS = 6.0f;
    public static final float SWIM_TREAD_SPEED = 2.0f;
    public static final float SWIM_UP_SPEED = 2.4f;
    public static final float SWIM_VERTICAL_RESPONSIVENESS = 4.0f;
    public static final float SWIM_VERTICAL_STATE_SPEED = 0.8f;
    public static final float SWIM_VISCOSITY_DRAG_SCALE = 0.12f;
    public static final float SWIM_VISCOSITY_REFERENCE = 1.0f;
    public static final float SWIM_WAVE_CURRENT_SCALE = 0.75f;
    public static final float WADE_DEEP_SPEED_MULTIPLIER = 0.55f;
    public static final float WADE_RUN_SPEED_MULTIPLIER = 0.4f;
    public static final float WADE_SHALLOW_DEPTH_FACTOR = 0.4f;
    public static final float WATER_ENTRY_LEAP_MAX_FALL_SPEED = 5.0f;
    public static final float WATER_ENTRY_LEAP_MIN_DEPTH_FACTOR = 0.3f;
    public static final float WATER_ENTRY_LEAP_MULTIPLIER = 0.6f;
    public static final float WATER_JUMP_DEEP_MULTIPLIER = 0.4f;
    public static final float WATER_JUMP_MIN_HEIGHT = 0.35f;

    // Biome
    public static final float BIOME_BLEND_BAND_PIXELS = 0.9f;
    public static final float BIOME_BORDER_WARP_DETAIL_FREQUENCY = 2.7f;
    public static final float BIOME_BORDER_WARP_DETAIL_STRENGTH_PIXELS = 0.11f;
    public static final float BIOME_BORDER_WARP_FREQUENCY = 0.5f;
    public static final long BIOME_BORDER_WARP_SEED = 0x8B3C9F1E2A47D5B1L;
    public static final float BIOME_BORDER_WARP_STRENGTH_PIXELS = 0.4f;
    public static final int BIOME_FIELD_MAX_CONTRIBUTORS = 12;
    public static final int BIOME_MAP_COLOR_UNDEFINED = -1;
    public static final int BIOME_MAP_SAMPLE_COUNT = 4;
    public static final long BIOME_MATERIAL_DITHER_SEED = 0x7D2B5E0C93A6F418L;
    public static final float BIOME_OCEAN_FLOOD_THRESHOLD = 0.5f;
    public static final long BIOME_PROBABLE_CORE_SEED = 0x6B19E4D03C7A5F28L;
    public static final float BIOME_PROBABLE_DEFAULT_EDGE_BAND = 0.3f;
    public static final float BIOME_PROBABLE_DEFAULT_EDGE_ROUGHNESS = 0.25f;
    public static final float BIOME_PROBABLE_DEFAULT_EDGE_SHARP_RISE = 0.6f;
    public static final float BIOME_PROBABLE_DEFAULT_EDGE_SHARP_SHARE = 0f;
    public static final float BIOME_PROBABLE_DEFAULT_EDGE_SHARP_WAVELENGTH = 0.3f;
    public static final int BIOME_PROBABLE_DEFAULT_MAX_ARMS = 3;
    public static final float BIOME_PROBABLE_DEFAULT_MAX_CORE_SCALE = 0.7f;
    public static final float BIOME_PROBABLE_DEFAULT_MAX_SIZE_BLOCKS = 1024f;
    public static final int BIOME_PROBABLE_DEFAULT_MIN_ARMS = 1;
    public static final float BIOME_PROBABLE_DEFAULT_MIN_CORE_SCALE = 0.4f;
    public static final float BIOME_PROBABLE_DEFAULT_MIN_SIZE_BLOCKS = 192f;
    public static final float BIOME_PROBABLE_EDGE_DETAIL_FREQUENCY = 6.5f;
    public static final float BIOME_PROBABLE_EDGE_DETAIL_WEIGHT = 0.45f;
    public static final float BIOME_PROBABLE_EDGE_NOISE_FREQUENCY = 2.4f;
    public static final long BIOME_PROBABLE_EDGE_NOISE_SEED = 0x2E8A5C71D94B0F63L;
    public static final float BIOME_PROBABLE_EDGE_SHARP_FADE = 0.25f;
    public static final long BIOME_PROBABLE_EDGE_SHARP_SEED = 0x71C4E9A03B5D28F6L;
    public static final float BIOME_PROBABLE_EDGE_SHARP_SPAN = 0.6f;
    public static final float BIOME_PROBABLE_EXCLUSIVE_DIVIDE = 0.35f;
    public static final float BIOME_PROBABLE_INVERTED_COVERAGE = 0.5f;
    public static final float BIOME_PROBABLE_MAX_CELL_OCCUPANCY = 0.45f;
    public static final int BIOME_PROBABLE_MAX_PATCHES_PER_CELL = 32;
    public static final float BIOME_PROBABLE_NO_PATCH_SHAPE = Float.POSITIVE_INFINITY;
    public static final long BIOME_PROBABLE_SEED = 0x4F1D2C6E9A7B31F5L;
    public static final int BIOME_PROBABLE_SHAPE_AREA_RESOLUTION = 48;
    public static final int BIOME_PROBABLE_SHAPE_AREA_SAMPLES = 64;
    public static final float BIOME_PROBABLE_SHAPE_ARM_BRANCH_CHANCE = 0.3f;
    public static final float BIOME_PROBABLE_SHAPE_ARM_BRANCH_MIN_POSITION = 0.35f;
    public static final float BIOME_PROBABLE_SHAPE_ARM_CENTER_CHANCE = 0.15f;
    public static final float BIOME_PROBABLE_SHAPE_ARM_CONTINUE_CHANCE = 0.35f;
    public static final float BIOME_PROBABLE_SHAPE_ARM_MAX_BEND = 2.0f;
    public static final float BIOME_PROBABLE_SHAPE_ARM_MAX_LENGTH = 0.4f;
    public static final float BIOME_PROBABLE_SHAPE_ARM_MAX_RADIUS = 0.22f;
    public static final float BIOME_PROBABLE_SHAPE_ARM_MAX_TAPER = 1.2f;
    public static final float BIOME_PROBABLE_SHAPE_ARM_MIN_LENGTH = 0.2f;
    public static final float BIOME_PROBABLE_SHAPE_ARM_MIN_RADIUS = 0.12f;
    public static final float BIOME_PROBABLE_SHAPE_ARM_MIN_TAPER = 0.65f;
    public static final float BIOME_PROBABLE_SHAPE_BODY_MAX_RADIUS = 0.28f;
    public static final float BIOME_PROBABLE_SHAPE_BODY_MIN_RADIUS = 0.16f;
    public static final int BIOME_PROBABLE_SHAPE_MAX_ARMS = 6;
    public static final long BIOME_PROBABLE_SHAPE_SEED = 0x9C3B7E14A5D2068FL;
    public static final float BIOME_PROBABLE_SHAPE_WARP_FREQUENCY = 1.4f;
    public static final long BIOME_PROBABLE_SHAPE_WARP_SEED = 0x58D2A97E1F04C6B3L;
    public static final float BIOME_PROBABLE_SHAPE_WARP_STRENGTH = 0.09f;
    public static final float BIOME_SHORE_BUFFER_FULL_OCEAN_SHARE = 0.12f;

    // Biome Habitability — how readily beings who roam the world are found on a biome that names none, and on an
    // ocean that names none
    public static final float DEFAULT_BIOME_HABITABILITY = 1f;
    public static final float BIOME_OCEAN_HABITABILITY = 0f;

    // Terrain Generation
    public static final float DEFAULT_BIOME_RELIEF_CROWN = 0f;
    public static final float DEFAULT_BIOME_TERRAIN_HEIGHT_SCALE = 1.0f;
    public static final String DEFAULT_STONE_BLOCK_NAME = "TerraArcanaBlocks/Stone Block";
    public static final String DEFAULT_SUBSURFACE_BLOCK_NAME = "TerraArcanaBlocks/Dirt Block";
    public static final String DEFAULT_SURFACE_BLOCK_NAME = "TerraArcanaBlocks/Dirt Block";
    public static final String DEFAULT_UNDERWATER_BLOCK_NAME = "TerraArcanaBlocks/Sand";
    public static final String DEFAULT_WATER_BLOCK_NAME = "TerraArcanaBlocks/Water";
    public static final int TERRAIN_BEACH_HEIGHT_RANGE_BLOCKS = 3;
    public static final float TERRAIN_CONTINENTALNESS_LACUNARITY = 2.0f;
    public static final int TERRAIN_CONTINENTALNESS_OCTAVES = 4;
    public static final float TERRAIN_CONTINENTALNESS_PERSISTENCE = 0.5f;
    public static final long TERRAIN_CONTINENTALNESS_SEED_SALT = 0x6C4F3A2E9D1B8F73L;
    public static final float[] TERRAIN_CONTINENTALNESS_SPLINE_HEIGHT_BLOCKS = { 40f, 60f, 100f, 145f, 160f,
        168f, 190f, 230f, 290f };
    public static final float[] TERRAIN_CONTINENTALNESS_SPLINE_X = { -1.0f, -0.55f, -0.25f, -0.05f, 0.0f, 0.10f,
        0.30f, 0.60f, 1.0f };
    public static final double TERRAIN_CONTINENTALNESS_WAVELENGTH_BLOCKS = 2400.0;
    public static final float TERRAIN_DETAIL_AMPLITUDE_BLOCKS = 3.0f;
    public static final float TERRAIN_DETAIL_LACUNARITY = 2.0f;
    public static final int TERRAIN_DETAIL_OCTAVES = 3;
    public static final float TERRAIN_DETAIL_PERSISTENCE = 0.5f;
    public static final int TERRAIN_DETAIL_SAMPLE_STRIDE_BLOCKS = 4;
    public static final long TERRAIN_DETAIL_SEED_SALT = 0x4B9F2D6E8C1A3075L;
    public static final float TERRAIN_DETAIL_WAVELENGTH_BLOCKS = 40.0f;
    public static final float TERRAIN_EROSION_LACUNARITY = 2.0f;
    public static final int TERRAIN_EROSION_OCTAVES = 3;
    public static final float TERRAIN_EROSION_PERSISTENCE = 0.5f;
    public static final long TERRAIN_EROSION_SEED_SALT = 0x2F8E4C7A19D3B650L;
    public static final float[] TERRAIN_EROSION_SPLINE_AMPLITUDE_BLOCKS = { 220f, 150f, 70f, 30f, 10f, 4f };
    public static final float[] TERRAIN_EROSION_SPLINE_X = { -1.0f, -0.6f, -0.2f, 0.2f, 0.6f, 1.0f };
    public static final double TERRAIN_EROSION_WAVELENGTH_BLOCKS = 1100.0;
    public static final int TERRAIN_MACRO_SAMPLE_STRIDE_BLOCKS = 8;
    public static final int TERRAIN_MAX_HEIGHT_BLOCKS = 900;
    public static final int TERRAIN_MIN_HEIGHT_BLOCKS = 24;
    public static final long TERRAIN_OCTAVE_HASH_SALT = 0x9E3779B97F4A7C15L;
    public static final float TERRAIN_PV_LACUNARITY = 2.0f;
    public static final int TERRAIN_PV_OCTAVES = 4;
    public static final float TERRAIN_PV_PERSISTENCE = 0.5f;
    public static final long TERRAIN_PV_SEED_SALT = 0xA37D1E9C5B2F8064L;
    public static final float[] TERRAIN_PV_SPLINE_CONTRIBUTION = { -1.0f, -0.1f, 0.3f, 0.7f, 1.0f };
    public static final float[] TERRAIN_PV_SPLINE_X = { 0.0f, 0.5f, 0.75f, 0.9f, 1.0f };
    public static final double TERRAIN_PV_WAVELENGTH_BLOCKS = 380.0;
    public static final int TERRAIN_SEA_LEVEL_BLOCKS = 160;
    public static final int TERRAIN_SURFACE_DEPTH_BLOCKS = 4;

    // Terrain Elevation — a world's height layer, a grey image beside its world image with one level per world
    // pixel, neutral leaving the biomes as they are. Raising pulls land toward the height limit and the sea floor
    // toward the surface, lowering pulls land toward the shore and the sea floor toward the bottom of the world, each
    // by its share of the way there, and elevation fades in across the shore so the coastlines, islands and lakes
    // the biome map draws keep their shape
    public static final float TERRAIN_ELEVATION_LAND_FLOOR_BLOCKS = 6f;
    public static final float TERRAIN_ELEVATION_LAND_LOWER_SHARE = 0.9f;
    public static final float TERRAIN_ELEVATION_LAND_RAISE_SHARE = 0.5f;
    public static final float TERRAIN_ELEVATION_OCEAN_CEILING_BLOCKS = 6f;
    public static final float TERRAIN_ELEVATION_OCEAN_DEEPEN_SHARE = 0.9f;
    public static final float TERRAIN_ELEVATION_OCEAN_RAISE_SHARE = 0.9f;
    public static final float TERRAIN_ELEVATION_SHORE_FADE_START = 0.5f;
    public static final int WORLD_HEIGHT_LAYER_MAX_LEVEL = 255;
    public static final int WORLD_HEIGHT_LAYER_NEUTRAL_LEVEL = 128;
    public static final String WORLD_HEIGHT_LAYER_SUFFIX = "_Height";

    // Terrain Features
    public static final float DEFAULT_BIOME_CLIFF_COVERAGE = 0.5f;
    public static final float DEFAULT_BIOME_CLIFF_STEP_BLOCKS = 10f;
    public static final float DEFAULT_BIOME_CLIFF_STRENGTH = 0.85f;
    public static final float DEFAULT_BIOME_COAST_COVERAGE = 0.6f;
    public static final float DEFAULT_BIOME_COAST_OVERHANG_BLOCKS = 2f;
    public static final float DEFAULT_BIOME_COAST_SEA_CAVES = 0.4f;
    public static final float DEFAULT_BIOME_RIDGE_WAVELENGTH_BLOCKS = 220f;
    public static final float DEFAULT_BIOME_ROCK_SLOPE = 1.3f;
    public static final float TERRAIN_BEACH_MAX_SLOPE = 0.55f;
    public static final float TERRAIN_CLIFF_MASK_EDGE = 0.2f;
    public static final long TERRAIN_CLIFF_MASK_SEED_SALT = 0x5D3A9E71C2B84F06L;
    public static final double TERRAIN_CLIFF_MASK_WAVELENGTH_BLOCKS = 340.0;
    public static final float TERRAIN_CLIFF_RISER_FRACTION = 0.2f;
    public static final float TERRAIN_COAST_CLIFF_MIN_HEIGHT_BLOCKS = 1f;
    public static final float TERRAIN_COAST_CLIFF_RISE_BLOCKS = 1f;
    public static final float TERRAIN_COAST_MASK_EDGE = 0.2f;
    public static final long TERRAIN_COAST_MASK_SEED_SALT = 0x31C7E5A94D0B2F68L;
    public static final double TERRAIN_COAST_MASK_WAVELENGTH_BLOCKS = 280.0;
    public static final float TERRAIN_COAST_MIN_SLOPE = 0.02f;
    public static final int TERRAIN_COAST_NOTCH_SPLASH_BLOCKS = 1;
    public static final float TERRAIN_COAST_PLATEAU_RELIEF = 0.6f;
    public static final int TERRAIN_COAST_TOE_CLEARANCE_BLOCKS = 3;
    public static final float TERRAIN_COAST_TOE_DROP_BLOCKS = 1f;
    public static final float TERRAIN_COAST_ZONE_OCEAN_WEIGHT = 0.05f;
    public static final int TERRAIN_FEATURE_LAYERS_MAX = 4;
    public static final float TERRAIN_FEATURE_MASK_LACUNARITY = 2.0f;
    public static final int TERRAIN_FEATURE_MASK_OCTAVES = 2;
    public static final float TERRAIN_FEATURE_MASK_PERSISTENCE = 0.5f;
    public static final float TERRAIN_FEATURE_MASK_SPAN = 0.6f;
    public static final float TERRAIN_RIDGE_BIAS = 0.3f;
    public static final float TERRAIN_RIDGE_GAIN = 0.55f;
    public static final float TERRAIN_RIDGE_LACUNARITY = 2.1f;
    public static final int TERRAIN_RIDGE_OCTAVES = 3;
    public static final long TERRAIN_RIDGE_SEED_SALT = 0x7E2B04D9A6C3851FL;

    // Caves — long tunnels, deep caverns and thin passages, measured in blocks from the nearest wall
    public static final int CAVE_CHEESE_DEPTH_RAMP_BLOCKS = 72;
    public static final float CAVE_CHEESE_FINE_DETAIL = 0.12f;
    public static final int CAVE_CHEESE_MIN_DEPTH_BLOCKS = 16;
    public static final long CAVE_CHEESE_SEED_SALT = 0x1A6F3C8E5B92D074L;
    public static final float CAVE_CHEESE_SHALLOW_SHARE = 0.2f;
    public static final float CAVE_CHEESE_SWELL_DETAIL = 0.2f;
    public static final float CAVE_CHEESE_THRESHOLD_MAX = 0.62f;
    public static final float CAVE_CHEESE_THRESHOLD_MIN = 0.18f;
    public static final float CAVE_CHEESE_VERTICAL_SCALE = 2.2f;
    public static final double CAVE_CHEESE_WAVELENGTH_BLOCKS = 128.0;
    public static final int CAVE_CRUMB_MIN_OCTANTS = 3;
    public static final float CAVE_CRUMB_REACH_BLOCKS = 1.8f;
    public static final int CAVE_DENSITY_LAKE_FLOATS = 7;
    public static final float CAVE_DENSITY_SOLID = -1024f;
    public static final long CAVE_ENTRANCE_SEED_SALT = 0x7B3E19C5A24D8F60L;
    public static final float CAVE_ENTRANCE_SHARE = 0.5f;
    public static final float CAVE_ENTRANCE_THRESHOLD = 0.42f;
    public static final double CAVE_ENTRANCE_WAVELENGTH_BLOCKS = 160.0;
    public static final int CAVE_FLOOR_FADE_BLOCKS = 8;
    public static final float CAVE_FLOOR_FADE_STRENGTH = 1.5f;
    public static final int CAVE_FLOOR_NONE = Integer.MIN_VALUE;
    public static final long CAVE_HASH_Y_MULTIPLIER = 0xD6E8FEB86659FD93L;
    public static final int CAVE_LATTICE_STEP_BLOCKS = 4;
    public static final float CAVE_NOISE_GRADIENT = 2.6f;
    public static final float CAVE_NOODLE_GATE_EDGE = 0.15f;
    public static final float CAVE_NOODLE_GATE_RANGE = 0.6f;
    public static final long CAVE_NOODLE_GATE_SEED_SALT = 0x2C5E8A1F70B94D36L;
    public static final float CAVE_NOODLE_GATE_THRESHOLD = 0.55f;
    public static final double CAVE_NOODLE_GATE_WAVELENGTH_BLOCKS = 140.0;
    public static final float CAVE_NOODLE_MAX_RADIUS_BLOCKS = 1.5f;
    public static final float CAVE_NOODLE_MIN_RADIUS_BLOCKS = 0.9f;
    public static final long CAVE_NOODLE_SEED_SALT_A = 0x5D2A97C0E1F3B468L;
    public static final long CAVE_NOODLE_SEED_SALT_B = 0x91E4B07D3C6A25F8L;
    public static final float CAVE_NOODLE_VERTICAL_SCALE = 1.0f;
    public static final double CAVE_NOODLE_WAVELENGTH_BLOCKS = 40.0;
    public static final long CAVE_ROLL_STRIDE = 0x9E3779B97F4A7C15L;
    public static final int CAVE_ROOF_BLOCKS = 6;
    public static final int CAVE_ROOF_MAX_BLOCKS = 28;
    public static final float CAVE_ROOF_SLOPE_BLOCKS = 10f;
    public static final int CAVE_ROOF_TAPER_BLOCKS = 6;
    public static final float CAVE_ROOF_TAPER_STRENGTH = 1.0f;
    public static final float CAVE_SEA_BARRIER_EDGE = 0.04f;
    public static final float CAVE_SEA_BARRIER_PENALTY_BLOCKS = 12f;
    public static final int CAVE_SEA_BARRIER_RISE_BLOCKS = 6;
    public static final float CAVE_SEA_BARRIER_WEIGHT = 0.12f;
    public static final float CAVE_SEA_FLOOD_WEIGHT = 0.2f;
    public static final int CAVE_SEA_HEADROOM_BLOCKS = 2;
    public static final float CAVE_SEA_MAX_WIDTH = 0.14f;
    public static final float CAVE_SEA_REACH_BLOCKS = 36f;
    public static final long CAVE_SEA_SEED_SALT = 0x4C8B1E7D20F5A963L;
    public static final float CAVE_SEA_VERTICAL_SCALE = 0.2f;
    public static final double CAVE_SEA_WAVELENGTH_BLOCKS = 44.0;
    public static final float CAVE_SMOOTHING_MARGIN_BLOCKS = 0.9f;
    public static final float CAVE_SPAGHETTI_AMOUNT_FLOOR = 0.5f;
    public static final float CAVE_SPAGHETTI_CLOSE_SHARE = 0.15f;
    public static final float CAVE_SPAGHETTI_MAX_RADIUS_BLOCKS = 4.5f;
    public static final float CAVE_SPAGHETTI_MIN_RADIUS_BLOCKS = 1.8f;
    public static final long CAVE_SPAGHETTI_RADIUS_SEED_SALT = 0x4E81C3A62F9D07B5L;
    public static final double CAVE_SPAGHETTI_RADIUS_WAVELENGTH_BLOCKS = 64.0;
    public static final long CAVE_SPAGHETTI_SEED_SALT_A = 0x63D1A0F4B7E2C958L;
    public static final long CAVE_SPAGHETTI_SEED_SALT_B = 0x2B97E5C10D4A3F86L;
    public static final float CAVE_SPAGHETTI_VERTICAL_SCALE = 1.4f;
    public static final double CAVE_SPAGHETTI_WAVELENGTH_BLOCKS = 72.0;
    public static final int CAVE_SURFACE_LAKE_GUARD_DEPTH_BLOCKS = 44;
    public static final float CAVE_SURFACE_LAKE_GUARD_WEIGHT = 0.25f;
    public static final int CAVE_WATER_ROOF_BLOCKS = 6;
    public static final int CAVE_WORLD_FLOOR_BLOCKS = 6;
    public static final float DEFAULT_BIOME_CAVE_CAVERNS = 0.4f;
    public static final boolean DEFAULT_BIOME_CAVE_ENTRANCES = true;
    public static final float DEFAULT_BIOME_CAVE_LAKES = 0.35f;
    public static final int DEFAULT_BIOME_CAVE_MAX_DEPTH_BLOCKS = TERRAIN_MAX_HEIGHT_BLOCKS;
    public static final int DEFAULT_BIOME_CAVE_MIN_HEIGHT_BLOCKS = CAVE_WORLD_FLOOR_BLOCKS;
    public static final float DEFAULT_BIOME_CAVE_NOODLES = 0.4f;
    public static final float DEFAULT_BIOME_CAVE_TUNNELS = 0.6f;

    // Cave Lakes — still water standing in basin chambers at their own level, at any height
    public static final int CAVE_LAKE_CELL_BLOCKS = 96;
    public static final int CAVE_LAKE_CELL_HEIGHT_BLOCKS = 48;
    public static final long CAVE_LAKE_CHANCE_SALT = 0x3A7D5E91C04B26F8L;
    public static final long CAVE_LAKE_DEPTH_SALT = 0x6E0B4C27A9F513D8L;
    public static final float CAVE_LAKE_GUARD_BLOCKS = 4f;
    public static final long CAVE_LAKE_HEADROOM_SALT = 0xB25F8D0369E1C7A4L;
    public static final float CAVE_LAKE_MAX_DEPTH_BLOCKS = 7f;
    public static final float CAVE_LAKE_MAX_HEADROOM_BLOCKS = 12f;
    public static final float CAVE_LAKE_MAX_RADIUS_BLOCKS = 18f;
    public static final float CAVE_LAKE_MIN_DEPTH_BLOCKS = 3f;
    public static final float CAVE_LAKE_MIN_HEADROOM_BLOCKS = 5f;
    public static final float CAVE_LAKE_MIN_RADIUS_BLOCKS = 7f;
    public static final long CAVE_LAKE_OFFSET_X_SALT = 0x8F16C3B5D027A94EL;
    public static final long CAVE_LAKE_OFFSET_Y_SALT = 0x17E9A54C3B8F0D26L;
    public static final long CAVE_LAKE_OFFSET_Z_SALT = 0xC4A0279D5E6B13F8L;
    public static final int CAVE_LAKE_PROBE_CACHE_SIZE = 16;
    public static final long CAVE_LAKE_RADIUS_X_SALT = 0x5B93E1F0A7C24D86L;
    public static final long CAVE_LAKE_RADIUS_Z_SALT = 0x2D68A4C7F1093BE5L;
    public static final int CAVE_LAKE_ROOF_BLOCKS = 10;
    public static final long CAVE_LAKE_SEED_SALT = 0x947C2E0B5A1D86F3L;
    public static final float CAVE_LAKE_SHORE_WOBBLE = 0.15f;
    public static final int CAVE_LAKE_SITE_MAX = 16;
    public static final float CAVE_LAKE_TAPER_BLOCKS = 6f;
    public static final float CAVE_LAKE_TAPER_PENALTY_BLOCKS = 10f;

    // Cave Regions — which cave biome lines each stretch of the underground
    public static final int CAVE_REGION_CACHE_SIZE = 16;
    public static final int CAVE_REGION_CELL_BLOCKS = 80;
    public static final int CAVE_REGION_CELL_HEIGHT_BLOCKS = 40;
    public static final long CAVE_REGION_SEED_SALT = 0x0E7B94A2D3C561F8L;
    public static final float CAVE_REGION_WARP_BLOCKS = 16f;
    public static final float CAVE_REGION_WARP_VERTICAL_BLOCKS = 8f;

    // Cave Biomes
    public static final int BIOME_MAX_CAVE_BIOMES = 6;
    public static final int CAVE_BIOME_MAX_SHELL_BLOCKS = 12;
    public static final int CAVE_BIOME_MAX_VEINS = 6;
    public static final float DEFAULT_BIOME_CAVE_BIOME_CHANCE = 0.25f;
    public static final int DEFAULT_BIOME_CAVE_BIOME_MAX_DEPTH_BLOCKS = TERRAIN_MAX_HEIGHT_BLOCKS;
    public static final int DEFAULT_BIOME_CAVE_BIOME_MAX_HEIGHT_BLOCKS = TERRAIN_MAX_HEIGHT_BLOCKS;
    public static final int DEFAULT_BIOME_CAVE_BIOME_MIN_HEIGHT_BLOCKS = 0;
    public static final int DEFAULT_CAVE_BIOME_COVERING_VARIANCE = 0;
    public static final int DEFAULT_CAVE_BIOME_SHELL_BLOCKS = 5;

    // Speleothems — small stalactites and stalagmites cut from sub-blocks, giant ones built of blocks
    public static final float DEFAULT_SPELEOTHEM_GIANTS = 0f;
    public static final int DEFAULT_SPELEOTHEM_MAX_GIANT_RADIUS_BLOCKS = 3;
    public static final int DEFAULT_SPELEOTHEM_MAX_LENGTH_BLOCKS = 3;
    public static final float DEFAULT_SPELEOTHEM_STALACTITES = 0f;
    public static final float DEFAULT_SPELEOTHEM_STALAGMITES = 0f;
    public static final float SPELEOTHEM_BLUNT_SHARE = 0.5f;
    public static final float SPELEOTHEM_GIANT_COLUMN_MIN_REACH = 0.5f;
    public static final float SPELEOTHEM_GIANT_COLUMN_SHARE = 0.35f;
    public static final int SPELEOTHEM_GIANT_FLARE_BLOCKS = 3;
    public static final long SPELEOTHEM_GIANT_FORM_SALT = 0x6C1E9B3A0F4D7258L;
    public static final float SPELEOTHEM_GIANT_MAX_REACH = 0.6f;
    public static final int SPELEOTHEM_GIANT_MAX_RADIUS_BLOCKS = 5;
    public static final int SPELEOTHEM_GIANT_MAX_SPAN_BLOCKS = 48;
    public static final float SPELEOTHEM_GIANT_MIN_RADIUS_BLOCKS = 1.5f;
    public static final float SPELEOTHEM_GIANT_MIN_REACH = 0.25f;
    public static final int SPELEOTHEM_GIANT_MIN_SPAN_BLOCKS = 8;
    public static final long SPELEOTHEM_GIANT_SITE_SALT = 0x3D8A61F2C9B04E57L;
    public static final int SPELEOTHEM_GIANT_SITES_PER_CHUNK = 2;
    public static final float SPELEOTHEM_GIANT_STALACTITE_SHARE = 0.5f;
    public static final float SPELEOTHEM_GIANT_STALAGMITE_SHARE = 0.6f;
    public static final float SPELEOTHEM_GIANT_TAPER_EXPONENT = 0.85f;
    public static final float SPELEOTHEM_GIANT_WAIST_RATIO = 0.4f;
    public static final int SPELEOTHEM_MAX_LENGTH_BLOCKS = 4;
    public static final long SPELEOTHEM_STALACTITE_SEED_SALT = 0xA1F06D38B5C2E794L;
    public static final float SPELEOTHEM_STALACTITE_THICK_SHARE = 0.35f;
    public static final long SPELEOTHEM_STALAGMITE_SEED_SALT = 0x5E2C7B91D0A4F368L;
    public static final float SPELEOTHEM_STALAGMITE_THICK_SHARE = 0.55f;

    // Veins
    public static final int BIOME_MAX_VEINS = 12;
    public static final float DEFAULT_BIOME_VEIN_ABUNDANCE = 0.3f;
    public static final int DEFAULT_BIOME_VEIN_MAX_DEPTH_BLOCKS = 48;
    public static final int DEFAULT_BIOME_VEIN_MAX_HEIGHT_BLOCKS = TERRAIN_MAX_HEIGHT_BLOCKS;
    public static final int DEFAULT_BIOME_VEIN_MIN_HEIGHT_BLOCKS = 0;
    public static final float DEFAULT_BIOME_VEIN_THICKNESS_BLOCKS = 2f;
    public static final float TERRAIN_VEIN_GATE_RANGE = 0.8f;
    public static final long TERRAIN_VEIN_GATE_SEED_SALT = 0x0F5E9A27C3B81D64L;
    public static final float TERRAIN_VEIN_GATE_THRESHOLD = 0.6f;
    public static final double TERRAIN_VEIN_GATE_WAVELENGTH_BLOCKS = 96.0;
    public static final int TERRAIN_VEIN_PALETTE_MAX = 48;
    public static final long TERRAIN_VEIN_SEED_SALT = 0x95A3D7E04C1B6F28L;
    public static final float TERRAIN_VEIN_SHEET_GRADIENT = 0.8f;
    public static final double TERRAIN_VEIN_WAVELENGTH_BLOCKS = 36.0;

    // Biome Trees — how a biome spreads each kind of tree it links
    public static final int BIOME_MAX_CLUSTER_TREES = 24;
    public static final int BIOME_MAX_TREE_CLUSTER_RADIUS_BLOCKS = 48;
    public static final int BIOME_MAX_TREE_KINDS = 8;
    public static final int BIOME_MIN_TREE_SPACING_BLOCKS = 2;
    public static final float DEFAULT_BIOME_TREE_CHANCE = 0.5f;
    public static final float DEFAULT_BIOME_TREE_CLUSTER_RADIUS_BLOCKS = 8f;
    public static final String DEFAULT_BIOME_TREE_DISTRIBUTION = "scattered";
    public static final int DEFAULT_BIOME_TREE_MAX_CLUSTER_TREES = 6;
    public static final int DEFAULT_BIOME_TREE_MIN_CLUSTER_TREES = 3;
    public static final float DEFAULT_BIOME_TREE_PATCH_COVERAGE = 0.6f;
    public static final float DEFAULT_BIOME_TREE_PATCH_WAVELENGTH_BLOCKS = 96f;
    public static final int DEFAULT_BIOME_TREE_SPACING_BLOCKS = 12;

    // Lakes
    public static final float LAKE_BED_DEPTH_PER_WEIGHT = 24f;
    public static final int LAKE_LEVEL_CACHE_SIZE = 16;
    public static final int LAKE_LEVEL_UNDEFINED = Integer.MIN_VALUE;
    public static final int LAKE_RIM_BLOCKS = 1;
    public static final float LAKE_RIM_FULL_WEIGHT = 0.3f;
    public static final float LAKE_SHORE_WEIGHT = 0.5f;

    // Rivers — a world drains over a grid of map cells, each shedding its biome's runoff down the lowest way to the
    // sea; a cell whose gathered flow passes the threshold carries a river to the cell it drains into, traced over
    // the real ground between their jittered hearts, wound across flat land and cut into the land by its biome. No
    // river above ground runs below the highest tide, so where one meets the sea it pours over its lip whenever
    // the tide falls, and a reach a biome sends underground runs as a cave river beneath the land
    public static final float DEFAULT_BIOME_RIVER_DEPTH_SCALE = 1f;
    public static final int DEFAULT_BIOME_RIVER_FLOODPLAIN_BLOCKS = 3;
    public static final int DEFAULT_BIOME_RIVER_INCISION_BLOCKS = 2;
    public static final float DEFAULT_BIOME_RIVER_MEANDER = 0.5f;
    public static final float DEFAULT_BIOME_RIVER_RUNOFF = 1f;
    public static final int DEFAULT_BIOME_RIVER_TUNNEL_HEADROOM_BLOCKS = 5;
    public static final float DEFAULT_BIOME_RIVER_UNDERGROUND = 0f;
    public static final float DEFAULT_BIOME_RIVER_WALL_SLOPE = 0.6f;
    public static final float DEFAULT_BIOME_RIVER_WIDTH_SCALE = 1f;
    public static final int RIVER_CACHE_CAPACITY = 768;
    public static final int RIVER_CAVE_GUARD_BLOCKS = 3;
    public static final int RIVER_CAVE_GUARD_DEPTH_BLOCKS = 6;
    public static final int RIVER_CELL_PIXELS = 2;
    public static final float RIVER_COARSE_WIDTH_GAIN = 16f;
    public static final int RIVER_CURTAIN_BLOCKS = 2;
    public static final float RIVER_DEPTH_PER_DOUBLING_BLOCKS = 0.5f;
    public static final float RIVER_DISCHARGE_THRESHOLD = 24f;
    public static final int RIVER_FILL_QUANTA_PER_BLOCK = 16;
    public static final long RIVER_FLAT_SALT = 0x4E8A1D3F96C27B05L;
    public static final int RIVER_FLAT_TIE_BITS = 15;
    public static final float RIVER_HALF_WIDTH_PER_DOUBLING_BLOCKS = 1.25f;
    public static final int RIVER_LEVEL_NONE = Short.MIN_VALUE;
    public static final float RIVER_MAX_DEPTH_BLOCKS = 8f;
    public static final int RIVER_MAX_FLOODPLAIN_BLOCKS = 24;
    public static final float RIVER_MAX_HALF_WIDTH_BLOCKS = 28f;
    public static final int RIVER_MAX_INCISION_BLOCKS = 160;
    public static final float RIVER_MAX_VALLEY_BLOCKS = 128f;
    public static final float RIVER_MEANDER_MAX_AMPLITUDE_BLOCKS = 160f;
    public static final float RIVER_MEANDER_MAX_AMPLITUDE_PER_WAVELENGTH = 0.3f;
    public static final float RIVER_MEANDER_MAX_WAVELENGTH_BLOCKS = 640f;
    public static final float RIVER_MEANDER_MIN_WAVELENGTH_BLOCKS = 48f;
    public static final float RIVER_MEANDER_OVERTONE_SHARE = 0.35f;
    public static final float RIVER_MEANDER_RELIEF_BLOCKS = 24f;
    public static final long RIVER_MEANDER_SALT = 0xD5486C2E19F7B3A0L;
    public static final float RIVER_MEANDER_WAVELENGTH_PER_WIDTH = 12f;
    public static final int RIVER_MIN_BANK_BLOCKS = 1;
    public static final float RIVER_MIN_DEPTH_BLOCKS = 1f;
    public static final float RIVER_MIN_HALF_WIDTH_BLOCKS = 1f;
    public static final int RIVER_MOUTH_SEARCH_BLOCKS = 384;
    public static final int RIVER_MOUTH_TRENCH_BLOCKS = 48;
    public static final float RIVER_NODE_JITTER = 0.3f;
    public static final long RIVER_NODE_SALT = 0x71C3E5A90B2D4F68L;
    public static final double RIVER_PLANNED_SPACING_BLOCKS = 32.0;
    public static final double RIVER_POINT_SPACING_BLOCKS = 4.0;
    public static final float RIVER_PROXY_RIDGE = 0.7f;
    public static final float RIVER_RIM_SLOPE = 6f;
    public static final float RIVER_ROUGHNESS_BLOCKS = 8f;
    public static final float RIVER_ROUGHNESS_LACUNARITY = 2.0f;
    public static final int RIVER_ROUGHNESS_OCTAVES = 2;
    public static final float RIVER_ROUGHNESS_PERSISTENCE = 0.5f;
    public static final long RIVER_ROUGHNESS_SALT = 0x9A2C5F70E31B8D46L;
    public static final double RIVER_ROUGHNESS_WAVELENGTH_BLOCKS = 5000.0;
    public static final float RIVER_RIM_WIDTH_BLOCKS = 16f;
    public static final int RIVER_SMOOTHING_PASSES = 3;
    public static final int RIVER_STRENGTH_STEPS_PER_DOUBLING = 16;
    public static final float RIVER_TRACE_CORRIDOR = 0.45f;
    public static final int RIVER_TRACE_HEADINGS = 5;
    public static final float RIVER_TRACE_MAX_STEP_FACTOR = 4f;
    public static final float RIVER_TRACE_PULL_BLOCKS = 24f;
    public static final double RIVER_TRACE_STEP_BLOCKS = 32.0;
    public static final double RIVER_TRACE_TURN_RADIANS = 0.35;
    public static final int RIVER_TUNNEL_MIN_COVER_BLOCKS = 4;
    public static final int RIVER_TUNNEL_MIN_HEADROOM_BLOCKS = 2;
    public static final int RIVER_TUNNEL_MIN_POINTS = 6;
    public static final long RIVER_TUNNEL_SALT = 0x2B9F47D1C6E03A85L;
    public static final int RIVER_WALL_DRESS_BLOCKS = 2;

    // Ocean & Tide
    public static final String OCEAN_DATA_UBO = "OceanData";
    public static final int OCEAN_SPILL_CHUNKS = 2;
    public static final float OCEAN_REACH_THRESHOLD = BIOME_OCEAN_FLOOD_THRESHOLD
            - OCEAN_SPILL_CHUNKS / (BIOME_BLEND_BAND_PIXELS * CHUNKS_PER_PIXEL);
    public static final float OCEAN_TIDE_AMPLITUDE_BLOCKS = 5.0f;
    public static final int OCEAN_TIDE_CHUNKS_PER_TICK = 24;
    public static final int OCEAN_TIDE_LEVEL_STEP = 4;
    public static final float OCEAN_TIDE_LUNAR_SHARE = 0.7f;
    public static final int OCEAN_TIDE_RANGE_CHUNKS = 16;
    public static final float OCEAN_TIDE_SOLAR_SHARE = 0.3f;
    public static final int OCEAN_TIDE_UNAPPLIED = Integer.MIN_VALUE;
    public static final float OCEAN_TIDE_VOXEL_LEAD_BLOCKS = 0.5f;

    // Ocean Turbulence
    public static final float OCEAN_TURBULENCE_CELL_WEIGHT = 4.0f;
    public static final float OCEAN_TURBULENCE_GUST_FREQUENCY = 0.05f;
    public static final float OCEAN_TURBULENCE_GUST_VARIANCE = 0.35f;
    public static final float OCEAN_TURBULENCE_MAX_STRENGTH = 4.0f;
    public static final float OCEAN_TURBULENCE_PRECIPITATION_WEIGHT = 0.8f;
    public static final long OCEAN_TURBULENCE_SEED = 0x3C6EF372FE94F82BL;
    public static final float OCEAN_TURBULENCE_STRENGTH_EPSILON = 0.01f;
    public static final int OCEAN_TURBULENCE_STRENGTHS_PER_VECTOR = 4;
    public static final int OCEAN_TURBULENCE_UBO_MAX_ENTRIES = 16;
    public static final float OCEAN_TURBULENCE_WEATHER_CELL_RADIUS_RATIO = 1.0f;
    public static final float OCEAN_TURBULENCE_WEATHER_FADE_START_RATIO = 0.5f;
    public static final float OCEAN_TURBULENCE_WEATHER_RANGE_CELLS = 2.0f;
    public static final float OCEAN_TURBULENCE_WIND_WEIGHT = 1.0f;

    // Ocean Exposure
    public static final int OCEAN_EXPOSURE_BLUR_RADIUS_CELLS = 2;
    public static final int OCEAN_EXPOSURE_CACHE_MAX_CELLS = 16384;
    public static final int OCEAN_EXPOSURE_CELL_BLOCKS = 64;
    public static final float OCEAN_EXPOSURE_FULL_FRACTION = 0.8f;
    public static final int OCEAN_EXPOSURE_GRID_SIZE = 32;
    public static final int OCEAN_EXPOSURE_PROBE_CELLS_PER_FRAME = 24;
    public static final int OCEAN_EXPOSURE_PROBES_PER_AXIS = 2;
    public static final float OCEAN_EXPOSURE_RESPONSE_PER_SECOND = 0.5f;
    public static final float OCEAN_EXPOSURE_START_FRACTION = 0.15f;
    public static final byte OCEAN_EXPOSURE_UNKNOWN = -1;
    public static final int OCEAN_EXPOSURE_VALUES_PER_VECTOR = 4;

    // Ocean Sea State
    public static final double OCEAN_NOISE_GRADIENT_SCALE = 2.0 / 4294967295.0;
    public static final int OCEAN_NOISE_OCTAVE_SEED_STEP = 1013;
    public static final int OCEAN_NOISE_PCG_INCREMENT = 1013904223;
    public static final int OCEAN_NOISE_PCG_MULTIPLIER = 1664525;
    public static final int OCEAN_NOISE_PCG_SEED_MULTIPLIER = 747796405;
    public static final int OCEAN_NOISE_PCG_SHIFT = 16;
    public static final long OCEAN_NOISE_UINT_MASK = 0xFFFFFFFFL;
    public static final float OCEAN_SEA_NOISE_CELL_BLOCKS = 192.0f;
    public static final float OCEAN_SEA_NOISE_CONTRAST = 1.6f;
    public static final float OCEAN_SEA_NOISE_DETAIL_WEIGHT = 0.35f;
    public static final float OCEAN_SEA_NOISE_DRIFT_BLOCKS_PER_SECOND = 1.5f;
    public static final float OCEAN_SEA_NOISE_MAX = 1.45f;
    public static final float OCEAN_SEA_NOISE_MIN = 0.4f;
    public static final int OCEAN_SEA_NOISE_SEED = 7919;
    public static final float OCEAN_SEA_STATE_CALM = 0.35f;
    public static final float OCEAN_WHITECAP_CREST_START = 0.55f;
    public static final float OCEAN_WHITECAP_SEA_STATE_FULL = 3.6f;
    public static final float OCEAN_WHITECAP_SEA_STATE_START = 1.8f;

    // Ocean Waves
    public static final float[] OCEAN_WAVE_AMPLITUDE_RATIOS = { 1.0f, 0.6f, 1.0f, 0.65f, 0.4f, 0.25f };
    public static final float OCEAN_WAVE_AMPLITUDE_EPSILON = 0.001f;
    public static final float[] OCEAN_WAVE_ANGLES_DEGREES = { 0.0f, 18.0f, -30.0f, 25.0f, 55.0f, -65.0f };
    public static final float OCEAN_WAVE_CHOP_AMPLITUDE_PER_SEA_STATE = 0.35f;
    public static final float OCEAN_WAVE_CHOP_MAX_AMPLITUDE_BLOCKS = 1.8f;
    public static final int OCEAN_WAVE_COUNT = 6;
    public static final int OCEAN_WAVE_SHAPE_MEAN_TERMS = 12;
    public static final float OCEAN_WAVE_SHARPNESS = 1.5f;
    public static final float OCEAN_WAVE_SPEED_SCALE = 0.8f;
    public static final float OCEAN_WAVE_SWELL_AMPLITUDE_PER_SEA_STATE = 2.6f;
    public static final int OCEAN_WAVE_SWELL_COUNT = 2;
    public static final float OCEAN_WAVE_SWELL_MAX_AMPLITUDE_BLOCKS = 9.0f;
    public static final float OCEAN_WAVE_SWELL_SEA_STATE_START = 1.2f;
    public static final double OCEAN_WAVE_TIME_WRAP_SECONDS = 3600.0;
    public static final float[] OCEAN_WAVE_WAVELENGTHS_BLOCKS = { 150.0f, 110.0f, 34.0f, 22.0f, 14.0f, 9.0f };

    // Ocean Hulls
    public static final int OCEAN_HULL_HEADER_VECTORS = 4;
    public static final int OCEAN_HULL_MAX_ENTRIES = 4;
    public static final int OCEAN_HULL_STATIONS = 16;
    public static final int OCEAN_HULL_VECTORS_PER_ENTRY = OCEAN_HULL_HEADER_VECTORS
            + OCEAN_HULL_STATIONS / VECTOR4_COMPONENT_COUNT;

    // Ocean Tessellation
    public static final int OCEAN_TESSELLATION_FADE_CHUNKS = 2;
    public static final int OCEAN_TESSELLATION_FAR_RADIUS_CHUNKS = 20;
    public static final int OCEAN_TESSELLATION_MID_RADIUS_CHUNKS = 10;
    public static final int OCEAN_TESSELLATION_NEAR_RADIUS_CHUNKS = 4;

    // Ocean Uniforms
    public static final String UNIFORM_OCEAN_CAMERA = "u_oceanCamera";
    public static final String UNIFORM_OCEAN_EXPOSURE = "u_oceanExposure";
    public static final String UNIFORM_OCEAN_EXPOSURE_GRID = "u_oceanExposureGrid";
    public static final String UNIFORM_OCEAN_HULL_COUNT = "u_oceanHullCount";
    public static final String UNIFORM_OCEAN_HULLS = "u_oceanHulls";
    public static final String UNIFORM_OCEAN_NOISE = "u_oceanNoise";
    public static final String UNIFORM_OCEAN_NOISE_PERIOD = "u_oceanNoisePeriod";
    public static final String UNIFORM_OCEAN_NOISE_SHAPE = "u_oceanNoiseShape";
    public static final String UNIFORM_OCEAN_SEA_STATE = "u_oceanSeaState";
    public static final String UNIFORM_OCEAN_SURFACE = "u_oceanSurface";
    public static final String UNIFORM_OCEAN_TESSELLATION = "u_oceanTessellation";
    public static final String UNIFORM_OCEAN_TURBULENCE_CELLS = "u_oceanTurbulenceCells";
    public static final String UNIFORM_OCEAN_TURBULENCE_COUNT = "u_oceanTurbulenceCount";
    public static final String UNIFORM_OCEAN_TURBULENCE_STRENGTHS = "u_oceanTurbulenceStrengths";
    public static final String UNIFORM_OCEAN_WAVES = "u_oceanWaves";
    public static final String UNIFORM_OCEAN_WAVE_SCALE = "u_oceanWaveScale";
    public static final String UNIFORM_OCEAN_WHITECAP = "u_oceanWhitecap";

    // Water Pass
    public static final String UNIFORM_WATER_CLOUD_COLOR = "u_waterCloudColor";
    public static final String UNIFORM_WATER_CLOUD_DISTANCE = "u_waterCloudDistance";
    public static final String UNIFORM_WATER_SCENE_COLOR = "u_waterSceneColor";
    public static final String UNIFORM_WATER_SCENE_DEPTH = "u_waterSceneDepth";
    public static final String UNIFORM_WATER_SKY_COLOR = "u_waterSkyColor";

    // Construct Generation
    public static final String DEFAULT_CONSTRUCT_CONNECTOR_SOCKET = "door";
    public static final int DEFAULT_CONSTRUCT_SEPARATION_BLOCKS = 0;
    public static final float DEFAULT_CONSTRUCT_WEIGHT = 1f;
    public static final int DEFAULT_CONSTRUCT_Y_OFFSET_BLOCKS = 0;
    public static final String CONSTRUCT_CONTENT_NONE = "";
    public static final String CONSTRUCT_COVERING_NONE = "";
    public static final int CONSTRUCT_CAVE_FOUNDATION_MAX_BLOCKS = 16;
    public static final long CONSTRUCT_CHANCE_SALT = 0x3E9A71C45B0D82F6L;
    public static final long CONSTRUCT_NAME_SEED_MULTIPLIER = 0xD6E8FEB86659FD93L;
    public static final int CONSTRUCT_MAX_BLOCK_COUNT = 262144;
    public static final int CONSTRUCT_MAX_EXTENT_BLOCKS = 1024;
    public static final long CONSTRUCT_OFFSET_X_SALT = 0x5C1F8B2A7E94D063L;
    public static final long CONSTRUCT_OFFSET_Z_SALT = 0x8D47E0B3169AC52FL;
    public static final int CONSTRUCT_ORIENTATION_SPIN_COUNT = 4;
    public static final long CONSTRUCT_PLACEMENT_SEED = 0x1B7F3D95C28E46A0L;
    public static final int CONSTRUCT_QUARTER_TURN_COUNT = 4;
    public static final long CONSTRUCT_ROTATION_SALT = 0xA60C9E4F2D7B1853L;

    // Construct Drawing — a construct drawn at a land drafting table, in octants: each storey's height, how high its
    // half walls, railings, doorways and windows reach above its floor, how a cell is packed (across, along, then a
    // byte of its own: a stair's turn or a cell's wear), how steep a roof may be, and how wear crumbles a storey, the
    // floor least and the top most; a turn steps east, south, west then north
    public static final int CONSTRUCT_DRAWING_STOREY_OCTANTS = 8;
    public static final int CONSTRUCT_DRAWING_HALF_WALL_OCTANTS = 3;
    public static final int CONSTRUCT_DRAWING_RAILING_OCTANTS = 2;
    public static final int CONSTRUCT_DRAWING_DOORWAY_OCTANTS = 5;
    public static final int CONSTRUCT_DRAWING_WINDOW_SILL_OCTANT = 2;
    public static final int CONSTRUCT_DRAWING_WINDOW_TOP_OCTANT = 5;
    public static final int CONSTRUCT_DRAWING_STAIR_WIDTH_OCTANTS = 2;
    public static final int CONSTRUCT_DRAWING_STAIR_HEADROOM_OCTANTS = 2;
    public static final int CONSTRUCT_DRAWING_CELL_BITS = 12;
    public static final int CONSTRUCT_DRAWING_CELL_MASK = (1 << CONSTRUCT_DRAWING_CELL_BITS) - 1;
    public static final int CONSTRUCT_DRAWING_DATA_SHIFT = 24;
    public static final int CONSTRUCT_DRAWING_DATA_MASK = 0xFF;
    public static final int CONSTRUCT_DRAWING_POSITION_MASK = (1 << CONSTRUCT_DRAWING_DATA_SHIFT) - 1;
    public static final int CONSTRUCT_DRAWING_ROLE_BITS = 4;
    public static final int CONSTRUCT_DRAWING_ROLE_MASK = (1 << CONSTRUCT_DRAWING_ROLE_BITS) - 1;
    public static final float CONSTRUCT_DRAWING_DEFAULT_PITCH = 1f;
    public static final float CONSTRUCT_DRAWING_MIN_PITCH = 0.25f;
    public static final float CONSTRUCT_DRAWING_MAX_PITCH = 4f;
    public static final int CONSTRUCT_DRAWING_WEAR_MAX = 255;
    public static final float CONSTRUCT_DRAWING_WEAR_FLOOR_SHARE = 0.35f;
    public static final float CONSTRUCT_DRAWING_WEAR_HEIGHT_SHARE = 0.65f;
    public static final long CONSTRUCT_DRAWING_WEAR_SALT = 0x62B9D04E7A1F3C85L;
    public static final int[] CONSTRUCT_DRAWING_TURN_STEP_X = { 1, 0, -1, 0 };
    public static final int[] CONSTRUCT_DRAWING_TURN_STEP_Z = { 0, 1, 0, -1 };

    // Construct Draft — the structure drafting table: its sheet of octant cells, the border always kept clear
    // around what is drawn, its zoom, the options it steps through and the materials and slots a new drawing starts
    // with, by ConstructDrawingRole
    public static final int CONSTRUCT_DRAFT_BORDER_CELLS = 5;
    public static final int CONSTRUCT_DRAFT_MIN_SHEET_CELLS = 32;
    public static final int CONSTRUCT_DRAFT_MAX_CELL = CONSTRUCT_DRAWING_CELL_MASK - CONSTRUCT_DRAFT_BORDER_CELLS;
    public static final int CONSTRUCT_DRAFT_MIN_VIEW_CELLS = 8;
    public static final int CONSTRUCT_DRAFT_MAX_STOREYS = 16;
    public static final int CONSTRUCT_DRAFT_NAME_MAX_LENGTH = 24;
    public static final int CONSTRUCT_DRAFT_SHEET_TEXELS = 512;
    public static final int CONSTRUCT_DRAFT_GRID_MIN_TEXELS = 4;
    public static final float CONSTRUCT_DRAFT_PITCH_STEP = 0.25f;
    public static final int CONSTRUCT_DRAFT_WEAR_STEP = 32;
    public static final int CONSTRUCT_DRAFT_DEFAULT_WEAR = 128;
    public static final float CONSTRUCT_DRAFT_DEFAULT_CHANCE = 1f;
    public static final String CONSTRUCT_DRAFT_TYPE = "simple";
    public static final String CONSTRUCT_DRAFT_ASSET_FOLDER = "drawn";
    public static final String CONSTRUCT_DRAFT_SAVE_DIRECTORY = "Structures";
    public static final String CONSTRUCT_DRAFT_FURNITURE_FOLDER = "";
    public static final String CONSTRUCT_DRAFT_UNLOCK_PREFIX = "structure/";
    public static final String CONSTRUCT_DRAFT_UNLOCK_FURNITURE = "structure/furniture/";
    public static final String[] CONSTRUCT_DRAFT_DEFAULT_BLOCKS = {
            "TerraArcanaBlocks/White Plaster", "TerraArcanaBlocks/Leaded Window", "TerraArcanaBlocks/Dark Timber",
            "TerraArcanaBlocks/Oak Planks", "TerraArcanaBlocks/Thatch", "TerraArcanaBlocks/Oak Planks" };
    public static final String[] CONSTRUCT_DRAFT_DEFAULT_SLOTS = {
            "siding/wall", "siding/window", "siding/beam", "floor/boards", "roof/cover", "floor/boards" };

    // Construct Draft Sheet — RGBA colors of the sheet, the storey drawn's layers by ConstructDraftLayer
    public static final int CONSTRUCT_DRAFT_COLOR_PAPER = 0xE8DCC0FF;
    public static final int CONSTRUCT_DRAFT_COLOR_GRID = 0xD4C6A6FF;
    public static final int CONSTRUCT_DRAFT_COLOR_BORDER = 0xC9B994FF;
    public static final int CONSTRUCT_DRAFT_COLOR_BELOW = 0xBFB49AFF;
    public static final int CONSTRUCT_DRAFT_COLOR_ROOF = 0x9C4A3AFF;
    public static final int CONSTRUCT_DRAFT_COLOR_FURNITURE = 0x2F6B3AFF;
    public static final int CONSTRUCT_DRAFT_COLOR_STAIR_STEP = 0x3A2A1AFF;
    public static final int[] CONSTRUCT_DRAFT_LAYER_COLORS = {
            0xA88B5EFF, 0x3B3F4AFF, 0x5D6474FF, 0x7E8696FF, 0x6FA8D6FF, 0xE8DCC0FF, 0x6B4A2BFF, 0x00000000 };
    public static final float CONSTRUCT_DRAFT_WEAR_DARKEN = 0.6f;

    // Construct Draft Status
    public static final String CONSTRUCT_DRAFT_STATUS_NEW = "New structure";
    public static final String CONSTRUCT_DRAFT_STATUS_NOT_SAVED = "Not saved: ";
    public static final String CONSTRUCT_DRAFT_STATUS_OPENED = "Opened ";
    public static final String CONSTRUCT_DRAFT_STATUS_SAVED = "Saved to ";
    public static final String CONSTRUCT_DRAFT_STATUS_SAVE_FAILED = "The structure could not be written";
    public static final String CONSTRUCT_DRAFT_STATUS_UNREADABLE = "Could not read ";
    public static final String CONSTRUCT_DRAFT_REFUSAL_EMPTY = "Draw something before saving";
    public static final String CONSTRUCT_DRAFT_REFUSAL_NAME = "Name the structure before saving";
    public static final String CONSTRUCT_DRAFT_REFUSAL_NAME_TAKEN = "A structure of that name is already kept";
    public static final String CONSTRUCT_DRAFT_REFUSAL_LAST_STOREY = "A structure keeps at least one storey";
    public static final String CONSTRUCT_DRAFT_REFUSAL_STOREYS = "No more storeys fit";
    public static final String CONSTRUCT_DRAFT_REFUSAL_EDGE = "The sheet ends here";
    public static final String CONSTRUCT_DRAFT_REFUSAL_EDITOR_ONLY = "Only the editor's table lays wear";
    public static final String CONSTRUCT_DRAFT_PROBLEM_LOCKED = "Locked: needs ";
    public static final String CONSTRUCT_DRAFT_PROBLEM_OCCUPIED = "Something already stands here";
    public static final String CONSTRUCT_DRAFT_PROBLEM_NO_FURNITURE = "No furniture to set down";

    // Construct Site — the builder's bench: a square of blocks about the player surveyed into a map at a texel a
    // block, the most the ground under a construct's corners and anchor may climb where its rules set no limit, the
    // tint every anchor takes by whether the construct chosen fits there and every block a structure the player
    // placed stands on, the resource folder a kept structure registers under, the unlock a construct is built by,
    // how far past a placed construct's reach the world is streamed again, in world image pixels, and the blocks a
    // storey of a drawn structure rises
    public static final int CONSTRUCT_SITE_BLOCKS = 128;
    public static final int CONSTRUCT_SITE_MAX_SLOPE_BLOCKS = 3;
    public static final float CONSTRUCT_SITE_TINT = 0.3f;
    public static final int CONSTRUCT_SITE_COLOR_FITS = 0x3FAF4F;
    public static final int CONSTRUCT_SITE_COLOR_REFUSED = 0xC8443A;
    public static final int CONSTRUCT_SITE_COLOR_OWNED = 0x3F7FD8;
    public static final String CONSTRUCT_SAVED_FOLDER = "saved/";
    public static final String CONSTRUCT_SITE_UNLOCK_PREFIX = "structure/build/";
    public static final int CONSTRUCT_SITE_RESTREAM_MARGIN_PIXELS = 1;
    public static final int CONSTRUCT_SITE_STOREY_BLOCKS = CONSTRUCT_DRAWING_STOREY_OCTANTS / SUB_BLOCK_DIVISIONS;

    // Construct Site Status
    public static final String CONSTRUCT_SITE_STATUS_SURVEYING = "Surveying the land about you";
    public static final String CONSTRUCT_SITE_STATUS_NOTHING = "No structure is unlocked to build yet";
    public static final String CONSTRUCT_SITE_STATUS_PLACED = "Placed ";
    public static final String CONSTRUCT_SITE_STATUS_PICKED_UP = "Picked up ";
    public static final String CONSTRUCT_SITE_STATUS_PLACE_AGAIN = ": place it anywhere it fits";
    public static final String CONSTRUCT_SITE_STATUS_TAKEN_DOWN = "Took down ";
    public static final String CONSTRUCT_SITE_STATUS_NOT_FORGOTTEN = "Taken down, but your saves could not be changed";
    public static final String CONSTRUCT_SITE_REFUSAL_NOT_YOURS = "Only a structure you placed can be taken down";
    public static final String CONSTRUCT_SITE_REFUSAL_NOTHING_HERE = "Nothing you placed stands here";
    public static final String CONSTRUCT_SITE_REFUSAL_HOLDS = "Take down what stands inside it first";
    public static final String CONSTRUCT_SITE_STATUS_NOT_KEPT = "Placed, but it could not be kept in your saves";
    public static final String CONSTRUCT_SITE_REFUSAL_GROUND =
            "It needs level, open ground clear of other buildings, or room on a storey inside one of yours";
    public static final String CONSTRUCT_SITE_REFUSAL_UNCHOSEN = "Choose a structure to place";

    // Structure Bench — the screen of the builder's bench: its menu, the entries it holds (the map, the list of
    // structures offered, the labels), the template a structure's row is made from, and the words it shows; its
    // paper, cursor and colours are the ship table's
    public static final String STRUCTURE_BENCH_MENU = "StructureBench/Bench";
    public static final String STRUCTURE_BENCH_TEMPLATE_ROW = "StructureBench/structure_bench_row";
    public static final String STRUCTURE_BENCH_ELEMENT_ROW_LABEL = "structure_bench_row_label";
    public static final int STRUCTURE_BENCH_ENTRY_MAP = 0;
    public static final int STRUCTURE_BENCH_ENTRY_LIST = 1;
    public static final int STRUCTURE_BENCH_ENTRY_CHOSEN = 2;
    public static final int STRUCTURE_BENCH_ENTRY_STATUS = 3;
    public static final int STRUCTURE_BENCH_ENTRY_INSPECT = 4;
    public static final String STRUCTURE_BENCH_TEXT_BLOCK = "Block ";
    public static final String STRUCTURE_BENCH_TEXT_PLACES = " places it here";
    public static final String STRUCTURE_BENCH_TEXT_JOINS = " joins it to your piece here";
    public static final String STRUCTURE_BENCH_TEXT_PICKS_UP = " picks it up to move";
    public static final String STRUCTURE_BENCH_TEXT_NONE = "Nothing to build";

    // Structure Table — the screen of the structure drafting table: its menus, the entries they hold (the sheet,
    // its labels, then a button for each tool the table offers in ConstructDraftTool order, an authoring tool's in
    // the menu the editor's table alone opens), the template a kept structure's row is made from, and the words it
    // shows; its paper, cursor and colours are the ship table's
    public static final String STRUCTURE_TABLE_MENU_TABLE = "StructureTable/Table";
    public static final String STRUCTURE_TABLE_MENU_AUTHORING = "StructureTable/Authoring";
    public static final String STRUCTURE_TABLE_MENU_LEAVE = "StructureTable/Leave";
    public static final String STRUCTURE_TABLE_MENU_STRUCTURES = "StructureTable/Structures";
    public static final String STRUCTURE_TABLE_MENU_CONFIRM = "StructureTable/Confirm";
    public static final String STRUCTURE_TABLE_MENU_NOTICE = "StructureTable/Notice";
    public static final String STRUCTURE_TABLE_TEMPLATE_ROW = "StructureTable/structure_table_row";
    public static final String STRUCTURE_TABLE_ELEMENT_ROW_LABEL = "structure_table_row_label";
    public static final int STRUCTURE_TABLE_ENTRY_SHEET = 0;
    public static final int STRUCTURE_TABLE_ENTRY_NAME = 1;
    public static final int STRUCTURE_TABLE_ENTRY_STATUS = 2;
    public static final int STRUCTURE_TABLE_ENTRY_TOOL = 3;
    public static final int STRUCTURE_TABLE_ENTRY_STOREY = 4;
    public static final int STRUCTURE_TABLE_ENTRY_INSPECT = 5;
    public static final int STRUCTURE_TABLE_ENTRY_HAND = 6;
    public static final int STRUCTURE_TABLE_ENTRY_TOOLS = 7;
    public static final int STRUCTURE_TABLE_ENTRY_AUTHORING_TOOLS = 0;
    public static final int STRUCTURE_TABLE_ENTRY_DIALOG_MESSAGE = 0;
    public static final int STRUCTURE_TABLE_ENTRY_LIST = 0;
    public static final String[] STRUCTURE_TABLE_TOOL_NAMES = { "Floor", "Wall", "Half wall", "Railing", "Window",
            "Doorway", "Stair", "Roof", "Furniture", "Wear" };
    public static final String[] STRUCTURE_TABLE_TOOL_HINTS = {
            "lays floor, a cell a click, every cell along a drag",
            "raises walls a whole storey high",
            "raises walls half a storey high",
            "sets railings along an edge",
            "sets windows into walls",
            "cuts doorways through walls",
            "sets a stair climbing the way it is turned",
            "paints a roof of the kind, pitch and turn in hand",
            "sets the furniture in hand down",
            "crumbles cells by the wear in hand" };
    public static final String[] STRUCTURE_TABLE_ROOF_NAMES = { "Flat roof", "Shed roof", "Gable roof", "Hip roof" };
    public static final String[] STRUCTURE_TABLE_FACINGS = { "facing east", "facing north", "facing west",
            "facing south" };
    public static final String STRUCTURE_TABLE_FORMAT_PITCH = "pitch %.2f";
    public static final String STRUCTURE_TABLE_FORMAT_WEAR = "Wear %d of %d";
    public static final String STRUCTURE_TABLE_TEXT_CELL = "Cell ";
    public static final String STRUCTURE_TABLE_TEXT_STOREY = "Storey ";
    public static final String STRUCTURE_TABLE_TEXT_LAYS = " lays";
    public static final String STRUCTURE_TABLE_TEXT_TAKES_AWAY = " takes away";
    public static final String STRUCTURE_TABLE_TEXT_NOTHING_TO_CHOOSE = "Nothing to choose";
    public static final String STRUCTURE_TABLE_NAME_UNNAMED = "Unnamed structure - click to name";
    public static final String STRUCTURE_TABLE_NAME_UNNAMED_STRUCTURE = "This structure";
    public static final String STRUCTURE_TABLE_STATUS_NONE_KEPT = "No structures are kept here yet";

    // Construct Content — the space a layer row leaves untouched, a footprint column with no solid block, and the
    // salts a placed construct's furnishing and spawn rolls are drawn with
    public static final long CONSTRUCT_FURNISHING_ITEM_SALT = 0x4F1C8A6E39D2B705L;
    public static final long CONSTRUCT_FURNISHING_SALT = 0x93B6D0E47A215C8FL;
    public static final long CONSTRUCT_SPAWN_SALT = 0x6A3E91D75C08B24FL;
    public static final String CONSTRUCT_HOUSEHOLD_NONE = "";
    public static final int CONSTRUCT_FOOTPRINT_EMPTY = Integer.MIN_VALUE;
    public static final char CONSTRUCT_LAYER_SKIP_CHARACTER = ' ';

    // Construct Tags — the tag a road construct carries for each kind of road a layout lays, and the salt the road
    // an architecture's settlements lay for a kind is drawn with
    public static final String CONSTRUCT_TAG_STREET = "street";
    public static final String CONSTRUCT_TAG_ROAD = "road";
    public static final String CONSTRUCT_TAG_PATH = "path";
    public static final long CONSTRUCT_ROAD_DRAW_SALT = 0x71B4E29C0D5A86F3L;

    // Architecture Slots — a slot is named as its group and its place ("siding/wall"); a furniture slot is a
    // furnishing table, its group the table's folder
    public static final char ARCHITECTURE_SLOT_SEPARATOR = '/';

    // Roads — centrelines a few blocks a point, bent by a few seeded harmonics, and the defaults of every optional
    // road field
    public static final int DEFAULT_ROAD_BRIDGE_MIN_HEIGHT_BLOCKS = 4;
    public static final int DEFAULT_ROAD_CLEARANCE_BLOCKS = 4;
    public static final float DEFAULT_ROAD_MAX_GRADE = 0.18f;
    public static final int DEFAULT_ROAD_PILLAR_SPACING_BLOCKS = 8;
    public static final int DEFAULT_ROAD_TUNNEL_HEIGHT_BLOCKS = 5;
    public static final int DEFAULT_ROAD_TUNNEL_MIN_DEPTH_BLOCKS = 8;
    public static final double ROAD_CURVE_BEND_SCALE = 0.25;
    public static final double ROAD_CURVE_HARMONIC_FALLOFF = 0.5;
    public static final int ROAD_CURVE_ROLL_ROW = 0x5A17;
    public static final float ROAD_HALF_STEP_FRACTION = 0.5f;
    public static final float ROAD_HEIGHT_FREE = Float.NaN;
    public static final float ROAD_MAX_WIDTH_BLOCKS = 12f;
    public static final int ROAD_MIN_SPAN_POINTS = 4;
    public static final float ROAD_PILLAR_DEPTH_BLOCKS = 1.5f;
    public static final double ROAD_POINT_SPACING_BLOCKS = 2.0;
    public static final double ROAD_RAIL_WIDTH_BLOCKS = 1.0;
    public static final int ROAD_RING_MIN_POINTS = 16;
    public static final int ROAD_SHOULDER_MAX_STEP_BLOCKS = 1;
    public static final int ROAD_SMOOTHING_RADIUS_POINTS = 4;
    public static final long ROAD_SURFACE_SALT = 0x2D8F61B3C40E9A57L;
    public static final double ROAD_TUNNEL_ARCH_DROP_BLOCKS = 2.0;
    public static final int ROAD_TUNNEL_MIN_HEIGHT_BLOCKS = 3;
    public static final float ROAD_WATER_CLEARANCE_BLOCKS = 2f;

    // Layouts — how lots keep apart from one another and from roads, the ground they stand on, and walls' battlements
    public static final int LAYOUT_GROUND_FLOODED = Integer.MIN_VALUE;
    public static final double LAYOUT_LOT_GAP_BLOCKS = 2.0;
    public static final int LAYOUT_LOT_GROUND_SAMPLES = 5;
    public static final int LAYOUT_LOT_MAX_SLOPE_BLOCKS = 4;
    public static final int LAYOUT_LOT_MAX_STEP_BLOCKS = 4;
    public static final double LAYOUT_LOT_ROAD_GAP_BLOCKS = 1.0;
    public static final double LAYOUT_LOT_SAMPLE_STEP_BLOCKS = 2.0;
    public static final long LAYOUT_RANDOM_STEP_SALT = 0x9E3779B97F4A7C15L;
    public static final double LAYOUT_WALL_CRENEL_DEPTH_BLOCKS = 1.0;
    public static final float LAYOUT_WALL_CRENEL_SPACING_BLOCKS = 2f;

    // Dungeons — the share of a piece's further exits a dungeon follows unless its layout names one, and how many
    // pieces it draws for an open exit before it gives up on it
    public static final float DEFAULT_DUNGEON_BRANCH_CHANCE = 0.35f;
    public static final int DUNGEON_PIECE_ATTEMPTS = 8;

    // Settlements — one settlement cell per this many blocks each way, each holding at most one settlement a margin
    // inside it, and how a settlement's ring, streets, lanes, wall, lots and trails are drawn
    public static final boolean DEFAULT_NATURAL_SETTLEMENTS = true;
    public static final int DEFAULT_SETTLEMENT_MAX_SLOPE_BLOCKS = 20;
    public static final int DEFAULT_SETTLEMENT_MIN_GROUND_HEIGHT_BLOCKS = 161;
    public static final float DEFAULT_SETTLEMENT_OUTPOST_CHANCE = 0.6f;
    public static final int DEFAULT_SETTLEMENT_SETBACK_BLOCKS = 1;
    public static final float DEFAULT_SETTLEMENT_STREET_BEND = 0.3f;
    public static final int DEFAULT_SETTLEMENT_TOWER_SPACING_BLOCKS = 32;
    public static final float SETTLEMENT_BRANCH_END_FRACTION = 0.85f;
    public static final float SETTLEMENT_BRANCH_START_FRACTION = 0.3f;
    public static final double SETTLEMENT_BRANCH_TILT_RADIANS = 0.35;
    public static final int SETTLEMENT_CACHE_CAPACITY = 1024;
    public static final float SETTLEMENT_CELL_CHANCE = 0.55f;
    public static final int SETTLEMENT_CELL_MARGIN_BLOCKS = 256;
    public static final int SETTLEMENT_CELL_SIZE_BLOCKS = 1024;
    public static final float SETTLEMENT_GATE_MARGIN_BLOCKS = 1f;
    public static final int SETTLEMENT_LOT_EDGE_BLOCKS = 4;
    public static final int SETTLEMENT_LOT_STEP_BLOCKS = 3;
    public static final float SETTLEMENT_MACRO_MAX_CELL_BLOCKS = 32f;
    public static final float SETTLEMENT_MACRO_SINK_BLOCKS = 2f;
    public static final double SETTLEMENT_MAP_MAX_SPACING_BLOCKS = 32.0;
    public static final int SETTLEMENT_MAX_REACH_BLOCKS = 448;
    public static final float SETTLEMENT_OVERPASS_END_FRACTION = 0.6f;
    public static final float SETTLEMENT_OVERPASS_START_FRACTION = 0.25f;
    public static final int SETTLEMENT_REACH_MARGIN_BLOCKS = 24;
    public static final int SETTLEMENT_RING_MAX_RADIUS_BLOCKS = 48;
    public static final int SETTLEMENT_RING_MIN_RADIUS_BLOCKS = 12;
    public static final float SETTLEMENT_RING_WOBBLE = 0.08f;
    public static final int SETTLEMENT_ROLE_ATTEMPTS = 40;
    public static final String SETTLEMENT_ROLE_GATEHOUSE = "gatehouse";
    public static final String SETTLEMENT_ROLE_OUTPOST = "outpost";
    public static final String SETTLEMENT_ROLE_OVERPASS = "overpass";
    public static final String SETTLEMENT_ROLE_WALL_TOWER = "wall_tower";
    public static final double SETTLEMENT_SLOPE_PROBE_FRACTION = 0.6;
    public static final int SETTLEMENT_SLOPE_PROBES = 6;
    public static final double SETTLEMENT_SPOKE_JITTER = 0.35;
    public static final float SETTLEMENT_TOWER_GATE_CLEARANCE_BLOCKS = 6f;
    public static final float SETTLEMENT_TRAIL_BEND = 0.4f;
    public static final double SETTLEMENT_TRAIL_MAX_TURN_RADIANS = 0.8;
    public static final double SETTLEMENT_TREE_CLEARANCE_BLOCKS = 3.0;
    public static final float SETTLEMENT_WALL_WOBBLE = 0.06f;

    // Settlement Links — the roads joining neighbouring settlements east and south, the side trails off them, and
    // how far one may stray from the straight run between its ends
    public static final float SETTLEMENT_LINK_BEND = 0.18f;
    public static final float SETTLEMENT_LINK_CHANCE = 0.75f;
    public static final int SETTLEMENT_LINK_DIRECTIONS = 2;
    public static final int SETTLEMENT_LINK_EAST = 0;
    public static final int SETTLEMENT_LINK_MAX_TRAILS = 2;
    public static final float SETTLEMENT_LINK_OUTPOST_CHANCE = 0.6f;
    public static final double SETTLEMENT_LINK_REACH_BLOCKS = 768.0;
    public static final int SETTLEMENT_LINK_SOUTH = 1;
    public static final int SETTLEMENT_LINK_WEST = 2;
    public static final int SETTLEMENT_LINK_NORTH = 3;
    public static final int SETTLEMENT_LINK_SIDES = 4;
    public static final float SETTLEMENT_LINK_TRAIL_END_FRACTION = 0.8f;
    public static final int SETTLEMENT_LINK_TRAIL_MAX_BLOCKS = 110;
    public static final int SETTLEMENT_LINK_TRAIL_MIN_BLOCKS = 30;
    public static final float SETTLEMENT_LINK_TRAIL_START_FRACTION = 0.2f;
    public static final int SETTLEMENT_LINK_WINDOW_CELLS = 2;

    // Settlement Salts
    public static final long SETTLEMENT_ARCHITECTURE_SALT = 0x6B2E91F04D7C38A5L;
    public static final long SETTLEMENT_CHANCE_SALT = 0x1F7A4C93E25B60D8L;
    public static final long SETTLEMENT_LINK_SALT = 0xC4D90A37E6812F5BL;
    public static final long SETTLEMENT_OFFSET_X_SALT = 0x8E35B27C10F94DA6L;
    public static final long SETTLEMENT_OFFSET_Z_SALT = 0x3A60F8D51B2E97C4L;
    public static final long SETTLEMENT_PLAN_SALT = 0xD1B84F2763AC059EL;
    public static final long SETTLEMENT_SITE_SALT = 0x57E2C9A0B3F6184DL;
    public static final long SETTLEMENT_TYPE_SALT = 0xA98D3C6F207E51B4L;
    public static final long SETTLEMENT_LAYOUT_SALT = 0x2C7E5A93D1F04B68L;

    // World Placements — a hand placement's numbered layout, 0 growing the one its settlement cell would, and the
    // anchor height of a construct standing on the ground of its column rather than at a block of its own
    public static final int WORLD_PLACEMENT_LAYOUT_CELL = 0;
    public static final int WORLD_PLACEMENT_LAYOUT_MAX = 9999;
    public static final int WORLD_PLACEMENT_ANCHOR_Y_GROUND = Integer.MIN_VALUE;

    // Menu Cameras — how far above the ground of its column a camera placement may look out from and the one turn
    // its yaw is held to; the view the main menu takes above the column its player stands on in a world without one
    public static final float MENU_CAMERA_HEIGHT_MAX = 256f;
    public static final float MENU_CAMERA_YAW_TURN = 360f;
    public static final float MENU_CAMERA_DEFAULT_HEIGHT = 24f;
    public static final float MENU_CAMERA_DEFAULT_YAW = 0f;
    public static final float MENU_CAMERA_DEFAULT_PITCH = -12f;

    // Tree Parts — the four parts every tree species is drawn with, and the texture corner each carries
    public static final int TREE_PART_BARK = 0;
    public static final int TREE_PART_WOOD = 1;
    public static final int TREE_PART_LEAF = 2;
    public static final int TREE_PART_ACCENT = 3;
    public static final int TREE_PART_COUNT = 4;
    public static final int TREE_TILE_PADDING_FLOATS = 1;
    public static final int TREE_WOOD_PART_COUNT = 2;

    // Tree Mesh — how a wood vertex packs its face and edge kinds, the slots a wood and a leaf vertex leave empty,
    // the last of which a macro tile's tree model fills with the chunk of the tile its tree roots in, and how many
    // upright leaf cards a cluster turns about its centre beside its level one
    public static final int TREE_EDGE_BITS = 2;
    public static final int TREE_HIDER_FLOATS = 5;
    public static final float TREE_LEAF_HIDE_SHARE = 0.66f;
    public static final int TREE_EDGE_CONCAVE = 2;
    public static final int TREE_EDGE_CONVEX = 1;
    public static final int TREE_EDGE_FLAT = 0;
    public static final int TREE_LEAF_PADDING_FLOATS = 1;
    public static final int TREE_LEAF_UPRIGHT_CARDS = 3;
    public static final int TREE_META_EDGE_SHIFT = 3;
    public static final int TREE_WOOD_PADDING_FLOATS = 5;
    public static final int TREE_VERTEX_COVER_OFFSET = CHUNK_VERTEX_FLOAT_COUNT - 1;

    // Tree Defaults — every optional field of a tree species file
    public static final float TREE_DEFAULT_ACCENT_CHANCE = 0f;
    public static final String TREE_DEFAULT_BARK_COLOR = "#FFFFFF";
    public static final int TREE_DEFAULT_BARK_SUB_VOXELS = 2;
    public static final String TREE_DEFAULT_BARK_TEXTURE = "items/standard/OakBark";
    public static final float TREE_DEFAULT_BRANCH_ANGLE_DEGREES = 50f;
    public static final int TREE_DEFAULT_BRANCH_CHILDREN = 3;
    public static final float TREE_DEFAULT_BRANCH_CHILD_ANGLE_DEGREES = 35f;
    public static final float TREE_DEFAULT_BRANCH_CHILD_LENGTH = 0.6f;
    public static final float TREE_DEFAULT_BRANCH_GRAVITY = -0.05f;
    public static final float TREE_DEFAULT_BRANCH_LENGTH = 0.4f;
    public static final int TREE_DEFAULT_BRANCH_LEVELS = 2;
    public static final float TREE_DEFAULT_BRANCH_RADIUS_RATIO = 0.6f;
    public static final int TREE_DEFAULT_BRANCH_SEGMENTS = 4;
    public static final float TREE_DEFAULT_BRANCH_TWIST_DEGREES = 137.5f;
    public static final float TREE_DEFAULT_CROWN_START = 0.35f;
    public static final String TREE_DEFAULT_FORM = "broadleaf";
    public static final float TREE_DEFAULT_GROWTH_DAYS = 20f;
    public static final float TREE_DEFAULT_HANG_BLOCKS = 0f;
    public static final String TREE_DEFAULT_LEAF_COLOR = "#FFFFFF";
    public static final float TREE_DEFAULT_LEAF_DENSITY = 0.8f;
    public static final float TREE_DEFAULT_LEAF_RADIUS_BLOCKS = 2f;
    public static final float TREE_DEFAULT_LEAF_SQUASH = 0.75f;
    public static final String TREE_DEFAULT_LEAF_TEXTURE = "items/standard/LeavesBroad";
    public static final float TREE_DEFAULT_LOG_LENGTH_BLOCKS = 1f;
    public static final int TREE_DEFAULT_LOD_SEED = 0;
    public static final int TREE_DEFAULT_MAX_BRANCH_COUNT = 6;
    public static final float TREE_DEFAULT_MAX_HEIGHT_BLOCKS = 16f;
    public static final int TREE_DEFAULT_MIN_BRANCH_COUNT = 4;
    public static final float TREE_DEFAULT_MIN_HEIGHT_BLOCKS = 10f;
    public static final float TREE_DEFAULT_SEED_CHANCE = 0.2f;
    public static final String TREE_DEFAULT_TOOL = "Standard/Axe";
    public static final float TREE_DEFAULT_TRUNK_FLARE = 0.3f;
    public static final float TREE_DEFAULT_TRUNK_LEADER = 0.6f;
    public static final float TREE_DEFAULT_TRUNK_LEAN_DEGREES = 4f;
    public static final float TREE_DEFAULT_TRUNK_RADIUS_BLOCKS = 0.45f;
    public static final int TREE_DEFAULT_TRUNK_STEMS = 1;
    public static final float TREE_DEFAULT_TRUNK_STEM_SPREAD_BLOCKS = 0f;
    public static final float TREE_DEFAULT_TRUNK_TAPER = 0.4f;
    public static final float TREE_DEFAULT_TRUNK_WOBBLE = 0.04f;
    public static final float TREE_DEFAULT_WILD_MAX_AGE = 1f;
    public static final float TREE_DEFAULT_WILD_MIN_AGE = 0.6f;
    public static final String TREE_DEFAULT_WOOD_TEXTURE = "items/standard/OakHeartwood";

    // Tree Limits
    public static final int TREE_COLOR_HEX_DIGITS = 6;
    public static final int TREE_MAX_BRANCH_CHILDREN = 8;
    public static final int TREE_MAX_BRANCH_COUNT = 48;
    public static final int TREE_MAX_BRANCH_LEVELS = 5;
    public static final int TREE_MAX_BRANCH_SEGMENTS = 12;
    public static final float TREE_MAX_HEIGHT_BLOCKS = 240f;
    public static final int TREE_MAX_LOD_SEED = 9999;
    public static final int TREE_MAX_STEMS = 12;
    public static final float TREE_MAX_TRUNK_RADIUS_BLOCKS = 16f;
    public static final float TREE_NO_SPREAD = 0f;
    public static final float TREE_REACH_MARGIN_BLOCKS = 1f;
    public static final int TREE_MAX_LEAF_CLUSTERS = 4096;
    public static final int TREE_MAX_SEGMENTS = 8192;

    // Tree Growth — how a species grows its skeleton, every share of its height or length
    public static final float TREE_ALONG_LEAF_TIP_SHARE = 0.35f;
    public static final float TREE_ANGLE_JITTER_MAX = 1.15f;
    public static final float TREE_ANGLE_JITTER_MIN = 0.85f;
    public static final float TREE_BRANCH_GROW_SPAN = 0.06f;
    public static final float TREE_BRANCH_TIP_RADIUS_SHARE = 0.35f;
    public static final float TREE_BRANCH_WANDER = 0.12f;
    public static final float TREE_CHILD_FIRST_SHARE = 0.3f;
    public static final float TREE_CHILD_LENGTH_FALLOFF = 0.4f;
    public static final float TREE_CONE_TIP_SHARE = 0.08f;
    public static final float TREE_FLARE_HEIGHT_RADII = 2.5f;
    public static final float TREE_FLARE_MAX_SHARE = 0.3f;
    public static final float TREE_GROWTH_CURVE = 0.7f;
    public static final float TREE_GROWTH_CHECK_SECONDS = 1f;
    public static final int TREE_GROWTH_REBUILDS_PER_CHECK = 2;
    public static final int TREE_GROWTH_STAGES = 24;
    public static final float TREE_LEAN_MIN_SHARE = 0.5f;
    public static final float TREE_LENGTH_JITTER_MAX = 1.2f;
    public static final float TREE_LENGTH_JITTER_MIN = 0.8f;
    public static final float TREE_LEVEL_BIRTH_STEP = 0.05f;
    public static final float TREE_LIMB_AZIMUTH_JITTER = 0.26f;
    public static final float TREE_LIMB_BIRTH_MAX = 0.06f;
    public static final float TREE_LIMB_BIRTH_MIN = 0.02f;
    public static final float TREE_LIMB_JITTER_MAX = 0.9f;
    public static final float TREE_LIMB_JITTER_MIN = 0.1f;
    public static final float TREE_LIMB_LENGTH_FALLOFF = 0.35f;
    public static final float TREE_LIMB_TOP_ANGLE_SHARE = 0.55f;
    public static final float TREE_LIMB_TOP_SHARE = 0.2f;
    public static final int TREE_MAX_TRUNK_SEGMENTS = 32;
    public static final int TREE_MID_LEAF_MIN_SEGMENTS = 3;
    public static final float TREE_MID_LEAF_SHARE = 0.65f;
    public static final float TREE_MIN_LEAF_RADIUS_BLOCKS = 0.125f;
    public static final float TREE_MIN_RADIUS_BLOCKS = 1f / 32f;
    public static final float TREE_MIN_SEGMENT_BLOCKS = 0.05f;
    public static final int TREE_MIN_TRUNK_SEGMENTS = 3;
    public static final float TREE_PALM_BEND = 0.06f;
    public static final float TREE_PINNATE_FIRST_SHARE = 0.12f;
    public static final float TREE_SAPLING_HEIGHT_BLOCKS = 0.75f;
    public static final float TREE_SHARE_EPSILON = 0.001f;
    public static final float TREE_SPINDLE_BASE_SHARE = 0.55f;
    public static final float TREE_STEM_MIN_HEIGHT_SHARE = 0.7f;
    public static final float TREE_STEM_MIN_SPREAD_SHARE = 0.5f;
    public static final int TREE_STRAND_DEPTH = TREE_MAX_BRANCH_LEVELS + 1;
    public static final float TREE_STRAND_LEAF_SHARE = 0.45f;
    public static final int TREE_STRAND_SEGMENTS = 3;
    public static final float TREE_STRAND_STRETCH = 2f;
    public static final float TREE_STRAND_SWAY = 0.12f;
    public static final float TREE_TRUNK_SEGMENT_BLOCKS = 3f;
    public static final float TREE_TRUNK_SINK_BLOCKS = 1f;
    public static final float TREE_TUFT_RADIUS_SHARE = 0.7f;
    public static final float TREE_UPRIGHT_LIMIT = 0.95f;
    public static final float TREE_WEEPING_DROOP = 0.35f;
    public static final int TREE_WHORL_MAX_BOUGHS = 6;
    public static final int TREE_WHORL_MIN_BOUGHS = 3;
    public static final float TREE_WHORL_TOP_SHARE = 0.96f;

    // Tree Raster — a node's radius in sub-voxels, and the salts of a leaf cluster's keep and accent rolls
    public static final float TREE_LEAF_CAST_SHARE = 0.86f;
    public static final long TREE_LEAF_ACCENT_SALT = 0x2C5E8A13F07D49B6L;
    public static final long TREE_LEAF_KEEP_SALT = 0x7A4D1C93E5B2068FL;
    public static final long TREE_LEAF_SEED_SALT = 0x51E3B7A90C4D682FL;
    public static final int TREE_MAX_NODE_RADIUS = 256;
    public static final int TREE_NODE_MAX_BOXES = 7;
    public static final int TREE_MIN_NODE_RADIUS = 1;

    // Tree Placement — the salts every placement roll is drawn with, the spacing biomes are looked for at around a
    // chunk, and the ground cache's bound and markers
    public static final long TREE_AGE_SALT = 0x3C81E5A7D20F96B4L;
    public static final int TREE_BIOME_SAMPLE_SPACING_BLOCKS = 16;
    public static final long TREE_CHANCE_SALT = 0x6F2A9D04C7B3E851L;
    public static final long TREE_CLUSTER_ANGLE_SALT = 0x0B57E3C9A1D86F24L;
    public static final long TREE_CLUSTER_COUNT_SALT = 0x94D0B62E5F1A7C38L;
    public static final long TREE_CLUSTER_SPREAD_SALT = 0x2E6C1F8A4B93D705L;
    public static final int TREE_GROUND_CACHE_MAX = 16384;
    public static final int TREE_GROUND_FLOODED = Integer.MIN_VALUE;
    public static final int TREE_GROUND_UNKNOWN = Integer.MAX_VALUE;
    public static final long TREE_OFFSET_X_SALT = 0xA7193F5C0E2D84B6L;
    public static final long TREE_OFFSET_Z_SALT = 0x5D8E2B07F6C1A943L;
    public static final long TREE_PATCH_SALT = 0xC24F6A1D93E05B78L;
    public static final long TREE_PLACEMENT_SALT = 0x1F9B4E72A8C6D035L;
    public static final long TREE_PLANTED_SEED_SALT = 0x6D03A9F1C85B2E47L;
    public static final long TREE_SEED_SALT = 0xE3A05C8B17F4296DL;

    // Tree Clearance — the room a wild tree keeps around its root: a share of its typical crown, never less than its
    // trunk and a margin
    public static final float TREE_CLEARANCE_CROWN_SHARE = 0.5f;
    public static final float TREE_CLEARANCE_TRUNK_MARGIN_BLOCKS = 1f;

    // Tree Geometry — the blocks of wood laid around a chunk so its borders mesh as if nothing ended there, and
    // where a root's centre lies across its block
    public static final int TREE_GEOMETRY_MARGIN_BLOCKS = 1;
    public static final float TREE_ROOT_CENTER_BLOCKS = 0.5f;

    // Tree Lifetime — how long a tree nothing has touched keeps its grown shape before letting it go
    public static final float TREE_SHAPE_IDLE_SECONDS = 30f;

    // Tree Detail — how often every tree is judged against the LOD ladder besides whenever a grid moves, and the
    // chunks past the tree detail distance a tree drawn in full keeps its detail for
    public static final float TREE_DETAIL_CHECK_SECONDS = 1f;
    public static final int TREE_DETAIL_KEEP_CHUNKS = 1;

    // Tree Fade — how long a chunk's or mega's old trees take to fall away under its new ones, the steps of the
    // dither pattern they fall through (TreeFade.glsl draws sixteen), the fade age that marks none under way, the
    // uniform each standing tree material takes its fade through, the fade that shows a tree whole, and the uniform
    // marking a macro tile's tree models as the far side of the grid's hand-over band
    public static final float TREE_FADE_NONE = -1f;
    public static final float TREE_FADE_SECONDS = 0.6f;
    public static final int TREE_FADE_STEPS = 16;
    public static final String UNIFORM_TREE_FADE = "u_treeFade";
    public static final float TREE_FADE_SHOWN = 0f;
    public static final String UNIFORM_TREE_FAR = "u_treeFar";
    public static final float TREE_FAR_ON = 1f;

    // Tree LOD — the ladder every tree is drawn by, whatever chunk, mega or macro tile draws it, judged from its own
    // distance to the grid: level 0 grown in full within the tree detail distance, then each coarser level from the
    // distance it starts at, its crown merged on a lattice of cells across and tiers up, never smaller than a block,
    // each merged cluster pulled in to a share of its bounds and its cell laid out as below. A limb thinner than its
    // level's girth (the level's distance times the girth a block of distance hides, never under the least girth)
    // is left out only when every cluster it carries lies within half a cell of where it sets out, so a cluster
    // never floats from the wood drawn. How near a segment must set out to the last one's end to carry its trunk on,
    // how far a trunk box runs before its top strays past a share of its foot's radius or thins below a share of
    // its girth, the steps a limb is boxed in, and the blocks past a level's start a tree keeps its level for. From
    // the shared level on a tree stands at the one last stage, its species' impostor (Tree Impostor, below), drawn
    // as such while nothing has altered it and its species has one baked; the shared level equal to the level count
    // never reaches it. A tree with no LOD yet is judged without holding to any
    public static final int TREE_LOD_NONE = -1;
    public static final int TREE_LOD_FULL = 0;
    public static final int TREE_LOD_LEVEL_COUNT = 8;
    public static final int TREE_LOD_IMPOSTOR = TREE_LOD_LEVEL_COUNT;
    public static final float[] TREE_LOD_START_BLOCKS = { 0f, 0f, 64f, 128f, 192f, 288f, 416f, 576f };
    public static final int[] TREE_LOD_CELLS_PER_AXIS = { 0, 8, 6, 5, 4, 3, 3, 2 };
    public static final int[] TREE_LOD_MAX_TIERS = { 0, 8, 6, 5, 4, 4, 3, 2 };
    public static final float TREE_LOD_GIRTH_PER_BLOCK = 0.0015f;
    public static final float TREE_LOD_MIN_GIRTH_BLOCKS = 0.1f;
    public static final float TREE_LOD_COVER_SHARE = 0.5f;
    public static final int TREE_LOD_KEEP_BLOCKS = 16;
    public static final int TREE_LOD_SHARED_DEFAULT = 3;
    public static final int TREE_LOD_SHARED_MIN = 1;
    public static final int TREE_LOD_SHARED_MAX = TREE_LOD_LEVEL_COUNT;
    public static final long TREE_LOD_SHARED_SEED_SALT = 0x5C1D7E93A04B26F1L;
    public static final int TREE_LOD_MAX_CELLS = 8 * 8 * 8;
    public static final int TREE_MODEL_CELL_MIN_X = 0;
    public static final int TREE_MODEL_CELL_MIN_Y = 1;
    public static final int TREE_MODEL_CELL_MIN_Z = 2;
    public static final int TREE_MODEL_CELL_MAX_X = 3;
    public static final int TREE_MODEL_CELL_MAX_Y = 4;
    public static final int TREE_MODEL_CELL_MAX_Z = 5;
    public static final int TREE_MODEL_CELL_COUNT = 6;
    public static final int TREE_MODEL_CELL_ACCENTS = 7;
    public static final int TREE_MODEL_CELL_SEED = 8;
    public static final int TREE_MODEL_CELL_FLOATS = 9;
    public static final float TREE_MODEL_JOIN_BLOCKS = 0.05f;
    public static final int TREE_MODEL_LIMB_PIECES = 2;
    public static final float TREE_MODEL_MERGE_REACH_SHARE = 0.85f;
    public static final float TREE_MODEL_MIN_CELL_BLOCKS = 1f;
    public static final float TREE_MODEL_RUN_DRIFT_SHARE = 0.5f;
    public static final float TREE_MODEL_RUN_GIRTH_SHARE = 0.7f;

    // Tree Impostor — each species' shared tree, grown from its LOD seed at full age, baked by the editor into a
    // hemi-octahedral atlas of frames across and down, each seen from its own direction over the upper hemisphere,
    // every frame square in texels and every map a BC7 chain from the atlas down to one texel, in its own directory
    // beside the baked textures with the bake's version in its source checksum: albedo with the coverage the cutout
    // keeps above a share, and the object-space normal with the occlusion. In the world every tree from the shared
    // level on is one instance of its species' camera-facing quad, laid in per-species buffers rebuilt only when
    // the trees they hold change, at most once a check; the instance carries its root chunk (as raw bits), its
    // place in it, the height its framing sphere's centre stands at, that sphere's radius, its turn and its species'
    // layer, then when its fade starts on the shaders' clock and which way it runs. A tree's turn is rolled from its
    // seed; a tree reaching its impostor rises in over the fade, one leaving it keeps it for a hold while the mesh
    // taking its place lands and falls away over the hold's last fade, and one arriving there stands whole from long
    // before; the instances are laid again no more often than an interval
    public static final String TREE_IMPOSTOR_PATH = "bakedimpostors";
    public static final int TREE_IMPOSTOR_BAKE_VERSION = 1;
    public static final int TREE_IMPOSTOR_FRAMES = 8;
    public static final int TREE_IMPOSTOR_FRAME_TEXELS = 64;
    public static final int TREE_IMPOSTOR_ATLAS_TEXELS = TREE_IMPOSTOR_FRAMES * TREE_IMPOSTOR_FRAME_TEXELS;
    public static final float TREE_IMPOSTOR_CUTOFF = 0.5f;
    public static final String TREE_IMPOSTOR_MATERIAL = "trees/TreeImpostorMaterial";
    public static final String TREE_IMPOSTOR_MESH = "trees/TreeImpostorQuad";
    public static final String UNIFORM_TREE_IMPOSTOR_ALBEDO = "u_impostorAlbedo";
    public static final String UNIFORM_TREE_IMPOSTOR_NORMAL = "u_impostorNormal";
    public static final int[] TREE_IMPOSTOR_INSTANCE_ATTR_SIZES = { 4, 4, 2 };
    public static final int TREE_IMPOSTOR_INSTANCE_FLOATS = 10;
    public static final int TREE_IMPOSTOR_CHUNK_X_FLOAT = 0;
    public static final int TREE_IMPOSTOR_CHUNK_Z_FLOAT = 1;
    public static final int TREE_IMPOSTOR_LOCAL_X_FLOAT = 2;
    public static final int TREE_IMPOSTOR_LOCAL_Z_FLOAT = 3;
    public static final int TREE_IMPOSTOR_CENTER_Y_FLOAT = 4;
    public static final int TREE_IMPOSTOR_RADIUS_FLOAT = 5;
    public static final int TREE_IMPOSTOR_TURN_FLOAT = 6;
    public static final int TREE_IMPOSTOR_LAYER_FLOAT = 7;
    public static final int TREE_IMPOSTOR_FADE_START_FLOAT = 8;
    public static final int TREE_IMPOSTOR_FADE_DIRECTION_FLOAT = 9;
    public static final float TREE_IMPOSTOR_RISING = 1f;
    public static final float TREE_IMPOSTOR_FALLING = -1f;
    public static final float TREE_IMPOSTOR_WHOLE_START = -1000000f;
    public static final float TREE_IMPOSTOR_FADE_SECONDS = 0.3f;
    public static final float TREE_IMPOSTOR_LAY_SECONDS = 0.2f;
    public static final long TREE_IMPOSTOR_TURN_SALT = 0x2F6B1D93C47E05A8L;
    public static final float TREE_IMPOSTOR_HOLD_SECONDS = 2f;
    public static final float TREE_IMPOSTOR_FULL_TURN = (float) (Math.PI * 2.0);

    // Tree Impostor — a tree's trunk and the few lumps its crown is judged as without growing it, what macro terrain
    // shapes its stand-ins from
    public static final float TREE_IMPOSTOR_COLUMNAR_TAPER = 0.45f;
    public static final float TREE_IMPOSTOR_CONIFER_TAPER = 0.9f;
    public static final int TREE_IMPOSTOR_CONE_TIERS = 3;
    public static final int TREE_IMPOSTOR_CROWN_BOTTOM = 0;
    public static final int TREE_IMPOSTOR_CROWN_FLOATS = 5;
    public static final int TREE_IMPOSTOR_CROWN_RADIUS = 2;
    public static final float TREE_IMPOSTOR_CROWN_REACH_SHARE = 0.55f;
    public static final int TREE_IMPOSTOR_CROWN_TOP = 1;
    public static final int TREE_IMPOSTOR_LUMP_CENTER_Y = 0;
    public static final int TREE_IMPOSTOR_LUMP_FLOATS = 3;
    public static final int TREE_IMPOSTOR_LUMP_RADIUS_H = 1;
    public static final int TREE_IMPOSTOR_LUMP_RADIUS_V = 2;
    public static final int TREE_IMPOSTOR_LUMPS_MAX_FLOATS = TREE_IMPOSTOR_CONE_TIERS * TREE_IMPOSTOR_LUMP_FLOATS;
    public static final float TREE_IMPOSTOR_PALM_SQUASH = 0.35f;
    public static final float TREE_IMPOSTOR_TIER_RADIUS_SHARE = 0.75f;
    public static final int TREE_IMPOSTOR_TRUNK_HALF_WIDTH = 4;
    public static final float TREE_IMPOSTOR_TRUNK_REACH_SHARE = 0.5f;
    public static final int TREE_IMPOSTOR_TRUNK_TOP = 3;

    // Tree Stand-In — the trees macro terrain draws one by one in flat colors on every tile sampled at least as
    // finely as its coarsest tier, coarser tiles laying the canopy instead: the resolution each tier starts at, the
    // sides its shapes turn with, the levels and reaches of a cone's, diamond's and dome's rings as shares of a
    // lump's half-height and radius with the tip above and the foot below, how far up its crown a spire is widest,
    // a trunk's reach from its box's half-width and its taper, and the salt every shape's turn is rolled with
    public static final float[] TREE_STAND_IN_CONE_LEVELS = { -1f };
    public static final float[] TREE_STAND_IN_CONE_REACHES = { 1f };
    public static final float TREE_STAND_IN_CONE_FOOT = -0.6f;
    public static final float TREE_STAND_IN_CONE_TIP = 1.4f;
    public static final float[] TREE_STAND_IN_DIAMOND_LEVELS = { 0f };
    public static final float[] TREE_STAND_IN_DIAMOND_REACHES = { 1f };
    public static final float TREE_STAND_IN_DIAMOND_FOOT = -1f;
    public static final float TREE_STAND_IN_DIAMOND_TIP = 1f;
    public static final float[] TREE_STAND_IN_DOME_LEVELS = { 0.55f, -0.25f };
    public static final float[] TREE_STAND_IN_DOME_REACHES = { 0.83f, 0.97f };
    public static final float TREE_STAND_IN_DOME_FOOT = -0.85f;
    public static final float TREE_STAND_IN_DOME_TIP = 1f;
    public static final float TREE_STAND_IN_FACETED_CROWN_CELLS = 0.75f;
    public static final int TREE_STAND_IN_FACETED_CELLS_PER_SIDE = 32;
    public static final int TREE_STAND_IN_FACETED_SIDES = 6;
    public static final int TREE_STAND_IN_FACETED_TRUNK_SIDES = 4;
    public static final int TREE_STAND_IN_MIN_CELLS_PER_SIDE = 4;
    public static final float TREE_STAND_IN_PLAIN_CROWN_CELLS = 0.35f;
    public static final int TREE_STAND_IN_PLAIN_CELLS_PER_SIDE = 16;
    public static final int TREE_STAND_IN_PLAIN_SIDES = 4;
    public static final int TREE_STAND_IN_PLAIN_TRUNK_SIDES = 3;
    public static final float TREE_STAND_IN_SPIRE_POINTED_WAIST = 0.15f;
    public static final float TREE_STAND_IN_SPIRE_ROUND_WAIST = 0.5f;
    public static final float TREE_STAND_IN_TRUNK_REACH = 1.41f;
    public static final float TREE_STAND_IN_TRUNK_TAPER = 0.55f;
    public static final long TREE_STAND_IN_TURN_SALT = 0x5B17E2D94C08A63FL;

    // Tree Canopy — the jagged blanket distant macro terrain lays over its woods
    public static final float TREE_CANOPY_JITTER = 0.35f;
    public static final float TREE_CANOPY_MIN_COVERAGE = 0.3f;
    public static final long TREE_CANOPY_SALT = 0x6C2F94A1E8D3075BL;
    public static final float TREE_CANOPY_SIDE_SHADE = 0.7f;
    public static final float TREE_CANOPY_SINK_BLOCKS = 2f;

    // Tree Materials
    public static final String TREE_BARK_MATERIAL = "trees/TreeBarkMaterial";
    public static final String TREE_LEAF_MATERIAL = "trees/TreeLeafMaterial";
    public static final String TREE_BARK_FALLING_MATERIAL = "trees/TreeBarkFallingMaterial";
    public static final String TREE_LEAF_FALLING_MATERIAL = "trees/TreeLeafFallingMaterial";

    // Tree Fall — how a felled piece comes down, rests and breaks into its drops
    public static final long TREE_DROP_ANGLE_SALT = 0x8E2C47B05A1F96D3L;
    public static final float TREE_DROP_LIFT_BLOCKS = 0.5f;
    public static final float TREE_DROP_LIFT_SPEED = 3f;
    public static final float TREE_DROP_SPIN_RATE = 4f;
    public static final float TREE_DROP_SPREAD_SPEED = 1.5f;
    public static final float TREE_FALL_DROP_BLOCKS = 3f;
    public static final float TREE_FALL_HINGE_ACCELERATION = 1.5f;
    public static final float TREE_FALL_MIN_LENGTH_BLOCKS = 1f;
    public static final float TREE_FALL_REST_RADIANS = 1.48f;
    public static final float TREE_FALL_REST_SECONDS = 1.5f;
    public static final float TREE_FALL_START_RADIANS = 0.02f;
    public static final float TREE_FALL_STUMP_WAIT_SECONDS = 1.5f;
    public static final long TREE_FULL_SHAPE_MAX_CELLS = 64L * 1024L * 1024L;
    public static final int TREE_MAX_LOG_DROPS = 40;
    public static final int TREE_MAX_LOG_KINDS = 8;
    public static final int TREE_MAX_SEED_DROPS = 4;
    public static final long TREE_SEED_DROP_SALT = 0x4B9D1E6372C0A85FL;

    // Tree Chop — a level stroke's wedge, in sub-voxels, and the share of a cross-section that must stand for the
    // wood to hold
    public static final float TREE_CHOP_BITE_SUB_VOXELS = 3f;
    public static final float TREE_CHOP_HALF_HEIGHT_SUB_VOXELS = 4f;
    public static final float TREE_CHOP_LEVEL_EPSILON = 0.05f;
    public static final float TREE_CHOP_MOUTH_SUB_VOXELS = 1f;
    public static final float TREE_CHOP_TIER_BITE_SUB_VOXELS = 1f;
    public static final float TREE_CHOP_WEDGE_TAPER = 0.5f;
    public static final int TREE_CHOP_WIDTH_MARGIN_SUB_VOXELS = 2;
    public static final float TREE_SEVER_REMAINING_SHARE = 0.25f;

    // Sky & Atmosphere
    public static final double DEGREES_PER_FULL_ROTATION = 360.0;
    public static final float SKY_BELT_ELEVATION_END = 0.10f;
    public static final float SKY_BELT_ELEVATION_PEAK = -0.07f;
    public static final float SKY_BELT_ELEVATION_START = -0.24f;
    public static final float SKY_CLOUD_COLOR_ACCENT_STRENGTH = 0.7f;
    public static final String SKY_COLOR_UBO = "SkyColorData";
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
    public static final float SKY_LUMINANCE_B = 0.0722f;
    public static final float SKY_LUMINANCE_G = 0.7152f;
    public static final float SKY_LUMINANCE_R = 0.2126f;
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
    public static final int PRECIPITATION_HEIGHTS_PER_BLOCK = SUB_VOXEL_RESOLUTION;
    public static final int PRECIPITATION_HEIGHTS_PER_INT = 2;
    public static final int PRECIPITATION_INTS_PER_VECTOR = 4;
    public static final int PRECIPITATION_MAP_SIZE = 64;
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

    // Time & Clock
    public static final long CLOCK_DAILY_STREAM_NOISE = 0L;
    public static final long CLOCK_DAILY_STREAM_SALT = 0x9E3779B97F4A7C15L;
    public static final float CLOCK_NOISE_MIN = 0.001f;
    public static final double CLOCK_NOON = 0.5;
    public static final double CLOCK_QUARTER = 0.25;
    public static final double CLOCK_SUNRISE_MAX = 0.45;
    public static final double CLOCK_SUNRISE_MIN = 0.05;
    public static final double CLOCK_SUNSET_MAX = 0.95;
    public static final double CLOCK_SUNSET_MIN = 0.55;
    public static final double CLOCK_THREE_QUARTERS = 0.75;
    public static final long MILLIS_PER_REAL_DAY = 86400000L;
    public static final double MILLIS_PER_SECOND = 1000.0;
    public static final float MILLIS_PER_SECOND_FLOAT = 1000f;

    // Physics & Movement
    public static final float COLLISION_SKIN_BLOCKS = 0.001f;
    public static final float FIXED_TIME_STEP = 0.02f;
    public static final int MAX_FIXED_STEPS_PER_FRAME = 5;
    public static final float GRAVITY_FORCE = 9.8f;
    public static final float GRAVITY_BLOCK_EPSILON = 0.0001f;
    public static final float GROUNDED_FALL_SPEED = 5.0f;
    public static final float JUMP_HOLD_FRACTION = 0.4f;
    public static final float JUMP_SCALE = 1.8f;
    public static final float MOVEMENT_ACCELERATION = 8.0f;
    public static final float MOVEMENT_SCALE = 1.5f;
    public static final float REACH_SCALE = 4.0f;
    public static final float STEP_UP_HEIGHT_BLOCKS = SUB_BLOCK_SIZE;

    // Ledges — a grounded entity walked into a ledge no higher than the clamber height climbs it with its hands, and
    // one in the air blocked by a ledge its arms reach above its head grabs the edge and pulls itself up; each moves
    // along a path swept clear before it starts, rising over its rise span and stepping onto the ledge over its
    // forward span, both shares of its duration, and plays the state's clip for exactly that long
    public static final float LEDGE_ARM_REACH_BLOCKS = 0.6f;
    public static final float LEDGE_BLOCKED_SHARE = 0.5f;
    public static final float LEDGE_CLAMBER_HEIGHT_BLOCKS = 1.1f;
    public static final float LEDGE_CLAMBER_DURATION = 0.6f;
    public static final float LEDGE_CLAMBER_RISE_START = 0f;
    public static final float LEDGE_CLAMBER_RISE_END = 0.55f;
    public static final float LEDGE_CLAMBER_FORWARD_START = 0.45f;
    public static final float LEDGE_CLAMBER_FORWARD_END = 1f;
    public static final float LEDGE_CLEARANCE_BLOCKS = 0.02f;
    public static final float LEDGE_FORWARD_BLOCKS = 0.6f;
    public static final float LEDGE_MANTLE_DURATION = 1f;
    public static final float LEDGE_MANTLE_RISE_START = 0.1f;
    public static final float LEDGE_MANTLE_RISE_END = 0.7f;
    public static final float LEDGE_MANTLE_FORWARD_START = 0.6f;
    public static final float LEDGE_MANTLE_FORWARD_END = 0.95f;
    public static final float LEDGE_STALL_SHARE = 0.5f;

    // Entity, Rig & Player
    public static final float BLOCK_PLACEMENT_INTERVAL = 0.1f;
    public static final float BONE_WEIGHT_SUM_EPSILON = 0.001f;
    public static final float DEFAULT_BONE_SIZE = 0.25f;
    public static final int RIG_IK_CHAIN_BONES = 3;
    public static final float DEFAULT_ENTITY_SIZE = 1f;
    public static final float DEFAULT_ENTITY_WEIGHT = 1f;
    public static final float DEFAULT_EYE_LEVEL = 0.91f;
    public static final float DEFAULT_JUMP_DURATION = 0.5f;
    public static final float DEFAULT_JUMP_HEIGHT = 0.5f;
    public static final float DEFAULT_MOVEMENT_SPEED = 3.3f;
    public static final String DEFAULT_PLAYER_RACE = "HumanoidEntity";
    public static final float DEFAULT_REACH = 1f;
    public static final float DEFAULT_SPRINT_SPEED = 7f;
    public static final float DEFAULT_SWIM_SPEED = 2.4f;
    public static final float DEFAULT_TURN_RESPONSIVENESS = 12f;
    public static final float DEFAULT_WALK_SPEED = 1.4f;
    public static final float FACING_TWIST_LIMIT_DEGREES = 60f;
    public static final float FACING_VELOCITY_EPSILON = 0.01f;
    public static final float FREE_CAMERA_FLIGHT_SPEED = 12f;
    public static final float FREE_CAMERA_SPRINT_MULTIPLIER = 4f;
    public static final float TURN_RATE_SMOOTHING = 8f;
    public static final int MAX_BONE_INFLUENCES = 4;
    public static final int SKINNED_BONE_TEXELS_PER_BONE = 3;
    public static final int SKINNED_NORMAL_FLOATS = 3;
    public static final float SKINNED_NORMAL_SMOOTH_COSINE = 0.5f;
    public static final int RIGGED_MESH_POSITION_FLOATS = 3;
    public static final int RIGGED_MESH_UV_FLOATS = 2;
    // Bone sliders — how far either way a new bone channel slider slides: blocks moved, degrees turned, share sized
    public static final float BONE_SLIDER_MOVE_RANGE = 0.01f;
    public static final float BONE_SLIDER_TURN_RANGE = 15f;
    public static final float BONE_SLIDER_SIZE_RANGE = 0.25f;
    // Bone sliders — a sided bone's suffixes, and what joins a bone slider's bone and channel in its name
    public static final String BONE_SIDE_SUFFIX_LEFT = "_l";
    public static final String BONE_SIDE_SUFFIX_RIGHT = "_r";
    public static final String BONE_SLIDER_NAME_SEPARATOR = "/";
    // Bone controls — the most keys one drive's curve may hold
    public static final int BONE_CONTROL_MAX_KEYS = 2;
    // Bone control curves — the most points one holds (both ends and every key) and the scratch it is worked in
    public static final int BONE_CONTROL_CURVE_POINTS = 4;
    public static final int BONE_CONTROL_CURVE_SCRATCH_FLOATS = BONE_CONTROL_CURVE_POINTS * 4;
    // A face's UV flag in a mesh file: the lowest bit marks the UVs as its own, the four above it its pinned corners
    public static final int RIGGED_MESH_UV_AUTHORED_BIT = 1;
    public static final int RIGGED_MESH_UV_PIN_SHIFT = 1;
    public static final int RIGGED_MESH_UV_PIN_MASK = 0xF;
    public static final int RIGGED_MESH_MORPH_FLOATS = 2;
    public static final int RIGGED_MESH_DETAIL_FLOATS = 2;
    public static final String[] RIGGED_MESH_MASK_CHANNELS = { "freckles", "blush", "lips", "liner" };
    public static final int RIGGED_MESH_MASK_FLOATS = 4;
    public static final int RIGGED_MESH_NORMAL_COMPONENTS = 4;
    public static final int[] RIGGED_MESH_ATTRIBUTE_SIZES = {
            RIGGED_MESH_POSITION_FLOATS, RIGGED_MESH_UV_FLOATS, MAX_BONE_INFLUENCES, MAX_BONE_INFLUENCES,
            RIGGED_MESH_NORMAL_COMPONENTS, RIGGED_MESH_MORPH_FLOATS, RIGGED_MESH_DETAIL_FLOATS, RIGGED_MESH_MASK_FLOATS };
    public static final int[] RIGGED_MESH_ATTRIBUTE_TYPES = {
            GL_FLOAT, GL_UNSIGNED_SHORT, GL_UNSIGNED_BYTE, GL_UNSIGNED_BYTE,
            GL_INT_2_10_10_10_REV, GL_UNSIGNED_INT, GL_UNSIGNED_SHORT, GL_UNSIGNED_BYTE };
    public static final boolean[] RIGGED_MESH_ATTRIBUTE_NORMALIZED = {
            false, true, false, true, true, false, false, true };
    public static final int RIGGED_MESH_VERTEX_INTS = 11;
    public static final int RIGGED_MESH_UV_SCALE = 65535;
    public static final int RIGGED_MESH_BYTE_SCALE = 255;
    public static final int RIGGED_MESH_NORMAL_SCALE = 511;
    public static final int RIGGED_MESH_NORMAL_MASK = 0x3FF;
    public static final int RIGGED_MESH_NORMAL_BITS = 10;
    public static final int RIGGED_MESH_TILE_LIMIT = 65536;
    public static final int RIGGED_MESH_BONE_LIMIT = 256;
    public static final int RIGGED_MESH_TILE_INTS = 2;
    public static final int RIGGED_MESH_VERT_LIMIT = 65536;
    public static final int RIGGED_MESH_MORPH_ENTRY_FLOATS = 4;
    public static final String[] RIGGED_MESH_NO_MORPHS = {};
    public static final int RIGGED_MESH_MORPH_TEXTURE_WIDTH = 1024;
    public static final float RIGGED_MESH_MORPH_DELTA_EPSILON = 0.000001f;
    public static final float[] MESH_QUAD_DEFAULT_UVS = { 0f, 0f, 1f, 0f, 1f, 1f, 0f, 1f };
    public static final int[] SKINNED_INSTANCE_ATTRIBUTE_SIZES = { 4, 4, 4, 4 };
    public static final int SKINNED_INSTANCE_INITIAL_CAPACITY = 64;
    public static final int SKINNED_INSTANCE_MODEL_FLOATS = 16;
    public static final int SKINNED_INSTANCE_FLOATS = SKINNED_INSTANCE_MODEL_FLOATS;
    public static final int SKINNED_APPEARANCE_HEADER_TEXELS = 1;
    public static final int SKINNED_APPEARANCE_DETAIL_TEXELS = 5;
    public static final int SKINNED_BONE_MASK_TEXELS = 4;
    public static final int SKINNED_BONE_MASK_BITS = 24;
    public static final int SKINNED_BONE_MASK_CAPACITY = SKINNED_BONE_MASK_TEXELS * COLOR_CHANNEL_COUNT
            * SKINNED_BONE_MASK_BITS;
    public static final int SKINNED_OVERLAY_TEXELS = 3;
    public static final int SKINNED_VARIANT_TEXELS = 1;
    public static final int SKINNED_MORPH_WEIGHTS_PER_TEXEL = 4;
    public static final String UNIFORM_MORPH_TARGETS = "u_morphTargets";
    public static final String UNIFORM_APPEARANCE_BASE = "u_appearanceBase";
    public static final String UNIFORM_MORPH_BASE = "u_morphBase";

    // Rig Springs — chains of bones a rig simulates instead of keying, stepped in substeps no longer than the step,
    // at most the step count per update and no more time than the delta allows, reset when a body travels farther
    // than the reset distance in one update; a joint swings at most the angle whose cosine is given from the way the
    // pose holds its bone; their stiffness, damping, gravity, drag and radius stay within these ranges, a chain naming
    // no radius as thick as the default
    public static final int RIG_SPRING_MIN_BONES = 2;
    public static final float RIG_SPRING_STEP = 1f / 120f;
    public static final int RIG_SPRING_MAX_STEPS = 8;
    public static final float RIG_SPRING_MAX_DELTA = 0.1f;
    public static final float RIG_SPRING_RESET_DISTANCE = 4f;
    public static final float RIG_SPRING_DIRECTION_EPSILON = 0.000001f;
    public static final float RIG_SPRING_SWING_COSINE = (float) Math.cos(Math.toRadians(75.0));
    public static final float RIG_SPRING_STIFFNESS_MAX = 2000f;
    public static final float RIG_SPRING_DAMPING_MAX = 100f;
    public static final float RIG_SPRING_GRAVITY_MAX = 50f;
    public static final float RIG_SPRING_DRAG_MAX = 50f;
    public static final float RIG_SPRING_RADIUS_MAX = 0.5f;
    public static final float RIG_SPRING_RADIUS_DEFAULT = 0.01f;
    // Spring wind — the share of the wind's speed the air moving past a body carries into its springs' drag, and the
    // gusts it swells and eases in on the wind's own clock (speed, swell, the share of the wind still blowing between
    // gusts), as the hair shader's gusts do
    public static final float RIG_SPRING_WIND_SHARE = 0.5f;
    public static final float RIG_SPRING_GUST_SPEED = 0.37f;
    public static final float RIG_SPRING_GUST_SWELL = 0.91f;
    public static final float RIG_SPRING_GUST_PHASE = 1.3f;
    public static final float RIG_SPRING_GUST_FLOOR = 0.55f;

    // Rig Blending — turns closer than the angle whose cosine is given are blended straight and normalised, where
    // slerp would divide by almost nothing
    public static final float RIG_SLERP_LINEAR_COSINE = 0.9995f;

    // Rig Colliders — spheres and capsules a rig's bones carry for its spring chains to rest against, at most the
    // count given per rig, each a radius up to the maximum; a bone's segment is pushed out only where it meets a
    // collider at least the share given of the way from its joint above, the rest of the push left to that joint
    public static final int RIG_COLLIDER_MAX = 32;
    public static final int RIG_COLLIDER_END_FLOATS = 6;
    public static final float RIG_COLLIDER_RADIUS_MAX = 2f;
    public static final float RIG_COLLIDER_SEGMENT_SHARE_MIN = 0.25f;

    // Rig Parts — names the editor keeps for its own layers
    public static final String RIG_PART_RESERVED_WHOLE = "whole";
    public static final String RIG_PART_RESERVED_HAIR = "hair";

    // Face Animation — a race's expressions are clips by name: the one named blink plays by itself, once at a
    // pseudo-random moment in every interval of a length each character draws between the two given, its clip closing
    // the lids fully at the phase given; any other fades in and out over the fade given, a looping clip playing on and
    // any other held at its end; the salt seeds each character's blinks
    public static final String FACE_EXPRESSION_BLINK = "blink";
    public static final float FACE_BLINK_INTERVAL_MIN = 2.2f;
    public static final float FACE_BLINK_INTERVAL_MAX = 6.0f;
    public static final float FACE_BLINK_CLOSED_PHASE = 0.5f;
    public static final float FACE_EXPRESSION_FADE = 0.25f;
    public static final long FACE_BLINK_SALT = 0x3B9F5D27A61C48E3L;

    // Curves — keys closer together than this are one key, and a Bezier segment is solved for a moment in at most
    // this many steps, to within this share of a second
    public static final float CURVE_KEY_MIN_GAP_SECONDS = 0.01f;
    public static final int CURVE_SOLVE_STEPS = 16;
    public static final double CURVE_SOLVE_EPSILON = 1e-5;

    // Animation Fields — the keys of a clip, its bone channels' curves, each axis's keys and their handles (a
    // moment and a value from the key), and its morph curves
    public static final String ANIMATION_FIELD_TRACKS = "tracks";
    public static final String ANIMATION_FIELD_PARTS = "parts";
    public static final String ANIMATION_FIELD_MORPHS = "morphs";
    public static final String ANIMATION_FIELD_TIME = "time";
    public static final String ANIMATION_FIELD_VALUE = "value";
    public static final String ANIMATION_FIELD_RIG = "rig";
    public static final String ANIMATION_FIELD_LOOP = "loop";
    public static final String ANIMATION_FIELD_ROTATION = "rotation";
    public static final String ANIMATION_FIELD_POSITION = "position";
    public static final String ANIMATION_FIELD_SCALE = "scale";
    public static final String ANIMATION_FIELD_MODE = "mode";
    public static final String ANIMATION_FIELD_IN = "in";
    public static final String ANIMATION_FIELD_OUT = "out";
    public static final String[] ANIMATION_AXIS_NAMES = { "x", "y", "z" };
    public static final int ANIMATION_HANDLE_LENGTH = 2;
    public static final String APPEARANCE_FIELD_EXPRESSIONS = "expressions";

    // Appearance — detail defaults in SkinnedDetail order (iris size, pupil size, hair shine, lips, blush, freckles,
    // liner, blemishes, brows, nipples, then the chest, stomach, pubic, underarm, arm and leg hair), and the range a shape slider takes when its template leaves it out
    public static final float[] APPEARANCE_DETAIL_DEFAULTS = {
            1f, 1f, 0.6f, 0.55f, 0.3f, 0f, 0f, 0f, 1f, 1f, 0f, 0f, 0f, 0f, 0f, 0f, 0f };
    public static final float APPEARANCE_SHAPE_MIN = -1f;
    public static final float APPEARANCE_SHAPE_MAX = 1f;
    public static final float APPEARANCE_SHAPE_DEFAULT = 0f;
    public static final String APPEARANCE_SHAPE_GROUP_DEFAULT = "face";

    // Appearance Features — the name a look gives a slot to wear nothing there, so a gender can go bald under a race
    // that gives hair
    public static final String APPEARANCE_FEATURE_NONE = "";

    // Appearance Creator — the blocks of a race's "player" flags, the section a layout gains for each kind of option
    // it leaves out while the player is offered it, and the layout a race without "creator" is shown in
    public static final String APPEARANCE_PLAYER_COLORS = "colors";
    public static final String APPEARANCE_PLAYER_DETAILS = "details";
    public static final String APPEARANCE_PLAYER_OVERLAYS = "overlays";
    public static final String APPEARANCE_PLAYER_FEATURES = "features";
    public static final String APPEARANCE_CREATOR_SECTION_COLORS = "Colors";
    public static final String APPEARANCE_CREATOR_SECTION_DETAILS = "Details";
    public static final String APPEARANCE_CREATOR_SECTION_OVERLAYS = "Marks";
    public static final String APPEARANCE_CREATOR_SECTION_FEATURES = "Features";
    public static final String APPEARANCE_CREATOR_TAB_BODY = "Body";
    public static final String APPEARANCE_CREATOR_TAB_LOOK = "Look";
    public static final String APPEARANCE_CREATOR_SECTION_RACE = "Race";
    public static final String APPEARANCE_CREATOR_SECTION_GENDER = "Gender";
    public static final String APPEARANCE_CREATOR_SECTION_BUILD = "Build";
    public static final String APPEARANCE_CREATOR_SECTION_HEAD = "Head Shape";

    // Appearance Bones — the least a face slider's scale may leave a bone at, so a bone never turns inside out
    public static final float APPEARANCE_BONE_SCALE_MIN = 0.1f;
    public static final float NPC_SHAPE_VARIATION = 0.18f;

    // Progression Text
    public static final String PROGRESSION_TEXT_NONE = "";

    // Stats — the stats the engine reads by name, and the defaults of every optional stat field
    public static final String STAT_ARMOR = "armor";
    public static final String STAT_ATTACK_SPEED = "attack_speed";
    public static final String STAT_CARRY_CAPACITY = "carry_capacity";
    public static final String STAT_CRIT_CHANCE = "crit_chance";
    public static final String STAT_DAMAGE = "damage";
    public static final float STAT_DEFAULT_BASE = 0f;
    public static final float STAT_DEFAULT_BONUS_VALUE = 0f;
    public static final float STAT_DEFAULT_BONUS_WEIGHT = 0f;
    public static final float STAT_DEFAULT_MAX = Float.MAX_VALUE;
    public static final float STAT_DEFAULT_MIN = -Float.MAX_VALUE;
    public static final String STAT_HEALTH = "health";
    public static final String STAT_HEALTH_REGEN = "health_regen";
    public static final String STAT_LEARNING = "learning";
    public static final String STAT_LUCK = "luck";
    public static final String STAT_MOVE_SPEED = "move_speed";
    public static final String STAT_PERSUASION = "persuasion";
    public static final String STAT_POISE = "poise";
    public static final String STAT_RETENTION = "retention";
    public static final String STAT_THROW_POWER = "throw_power";
    public static final String STAT_WORK_POWER = "work_power";

    // Levels & Experience — an even-level kill is worth experience per level it was made at, a level takes one more
    // such kill than the level before, and the window above a level widens with it
    public static final double EXPERIENCE_PER_KILL_LEVEL = 10.0;
    public static final double KILLS_ADDED_PER_LEVEL = 1.0;
    public static final double KILLS_FOR_FIRST_LEVEL = 10.0;
    public static final int LEVEL_NONE = 0;
    public static final int LEVEL_START = 1;
    public static final int LEVEL_WINDOW_BASE = 2;
    public static final float LEVEL_WINDOW_PER_LEVEL = 0.1f;

    // Attributes — every attribute starts here, creation gives a pool capped per attribute, and each level one more
    public static final int ATTRIBUTE_CREATION_MAX = 5;
    public static final int ATTRIBUTE_CREATION_POINTS = 9;
    public static final int ATTRIBUTE_POINTS_PER_LEVEL = 1;
    public static final int ATTRIBUTE_START = 1;

    // Power — the growth every level is worth, the widest level gap it is raised over, and how absolute values read
    public static final String POWER_NEGATIVE_SIGN = "-";
    public static final double POWER_GROWTH_PER_LEVEL = 1.05;
    public static final int POWER_LEVEL_GAP_MAX = 1500;
    public static final String POWER_SCIENTIFIC_FORMAT = "%.2fe%d";
    public static final String POWER_SUFFIX_FORMAT = "%.1f%s";
    public static final int POWER_SUFFIX_GROUP_LOG10 = 3;
    public static final double POWER_SUFFIX_START_LOG10 = 4.0;
    public static final String[] POWER_SUFFIXES = { "", "K", "M", "B", "T" };

    // Proficiency — the range and rates trades and skills default to, how learning slows and relearning speeds, and
    // how neglect wears them down over game days
    public static final double PROFICIENCY_DECAY_GRACE_SECONDS = 172800.0;
    public static final double PROFICIENCY_DECAY_PER_DAY = 1.0;
    public static final double PROFICIENCY_DECAY_SOFTNESS = 40.0;
    public static final float PROFICIENCY_DEFAULT_LEARN_RATE = 1f;
    public static final float PROFICIENCY_DEFAULT_MAX = 100f;
    public static final float PROFICIENCY_DEFAULT_MIN = -100f;
    public static final float PROFICIENCY_LEARN_SOFTNESS = 50f;
    public static final float PROFICIENCY_MEMORY_FLOOR = 0.25f;
    public static final float PROFICIENCY_RELEARN_BOOST = 3f;
    public static final float PROFICIENCY_RETENTION_MIN = 0.1f;
    public static final double PROFICIENCY_SECONDS_PER_DAY = 86400.0;
    public static final int PROFICIENCY_SETTLE_BEINGS_PER_FRAME = 4;

    // Skills — the skill bare hands train, the share of fed trades a skill carries, and the practice each use gives
    public static final String ITEM_SKILL_NONE = "";
    public static final short SKILL_NONE = 0;
    public static final float SKILL_PRACTICE_PER_GUARD = 0.2f;
    public static final float SKILL_PRACTICE_PER_STRIKE = 0.2f;
    public static final float SKILL_PRACTICE_PER_THROW = 0.2f;
    public static final float SKILL_PRACTICE_PER_WORK = 0.1f;
    public static final float SKILL_TRADE_CARRY = 0.25f;
    public static final String SKILL_THROWN = "thrown";
    public static final String SKILL_UNARMED = "unarmed";

    // Conduct — morality and affinity ranges, how a kill weighs the victim's morality, how a wound sours regard, the
    // deeds the engine performs by name, and the salts identities are hashed apart by
    public static final float AFFINITY_MAX = 100f;
    public static final float AFFINITY_MORALITY_SWAY = 10f;
    public static final float AFFINITY_PER_WOUND = 20f;
    public static final String DEED_KILL = "kill";
    public static final String DEED_SKILL_ADVANCE = "skill_advance";
    public static final String DEED_TRADE_ADVANCE = "trade_advance";
    public static final String DEED_TRADE_PRACTICE = "trade_practice";
    public static final long IDENTITY_LINEAGE_SALT = 0x3956C25BF348B538L;
    public static final long IDENTITY_NAME_SALT = 0x3C6EF372FE94F82BL;
    public static final long IDENTITY_NONE = 0L;
    public static final long IDENTITY_SPAWN_SALT = 0xA54FF53A5F1D36F1L;
    public static final long IDENTITY_HOME_SALT = 0xC6E00BF33DA88FC2L;
    public static final long IDENTITY_MEMBER_SALT = 0xD5A79147930AA725L;
    public static final long IDENTITY_POSSESSION_SALT = 0x06CA6351E003826FL;
    public static final long IDENTITY_ROAM_SALT = 0x14292967_0A0E6E70L;
    public static final float KILL_MORALITY_SHARE = 0.05f;
    public static final float MORALITY_MAX = 1000f;

    // Professions
    public static final int PROFESSION_DEFAULT_DEED_COUNT = 1;

    // Images and Brushes — the layered images, their strokes, history and maps, and the brush tips, shared by the
    // editor's painting tools and the game's design table
    public static final float BRUSH_ANGLE_DEFAULT = 0f;
    public static final float BRUSH_ANGLE_MAX = 180f;
    public static final String BRUSH_DEFAULT = "Basic";
    public static final float BRUSH_DENSITY_DEFAULT = 1f;
    public static final float BRUSH_FIELD_MIN = 0.05f;
    public static final float BRUSH_HARDNESS_DEFAULT = 1f;
    public static final String BRUSH_KEY_ANGLE = "angle";
    public static final String BRUSH_KEY_DENSITY = "density";
    public static final String BRUSH_KEY_HARDNESS = "hardness";
    public static final String BRUSH_KEY_RATIO = "ratio";
    public static final String BRUSH_KEY_SPACING = "spacing";
    public static final String BRUSH_PATH = "brushes";
    public static final float BRUSH_RATIO_DEFAULT = 1f;
    public static final String BRUSH_SHAPE_DIAMOND = "Diamond";
    public static final String BRUSH_SHAPE_ROUND = "Round";
    public static final String BRUSH_SHAPE_SQUARE = "Square";
    public static final float BRUSH_SPACING_DEFAULT = 0.1f;
    public static final int BRUSH_THUMBNAIL_HEIGHT = 32;
    public static final float BRUSH_THUMBNAIL_PATH_STEP = 0.25f;
    public static final float BRUSH_THUMBNAIL_RADIUS = 9f;
    public static final int BRUSH_THUMBNAIL_SEED = 0x3C6EF372;
    public static final float BRUSH_THUMBNAIL_WAVE = 0.22f;
    public static final int BRUSH_THUMBNAIL_WIDTH = 96;
    public static final float IMAGE_BRUSH_EDGE_PIXELS = 0.5f;
    public static final float IMAGE_BRUSH_RANDOM_SCALE = 1f / (1 << 24);
    public static final int IMAGE_BRUSH_RANDOM_SEED = 0x2545F491;
    public static final String IMAGE_DOCUMENT_COMPOSITE = "composite";
    public static final String IMAGE_DOCUMENT_LAYER = "layer";
    public static final String IMAGE_DOCUMENT_SEPARATOR = "/";
    public static final String IMAGE_FILE_KEY_ACTIVE_LAYER = "active_layer";
    public static final String IMAGE_FILE_KEY_HEIGHT = "height";
    public static final String IMAGE_FILE_KEY_LAYERS = "layers";
    public static final String IMAGE_FILE_KEY_NAME = "name";
    public static final String IMAGE_FILE_KEY_NEXT_LAYER = "next_layer";
    public static final String IMAGE_FILE_KEY_OPACITY = "opacity";
    public static final String IMAGE_FILE_KEY_PIXELS = "pixels";
    public static final String IMAGE_FILE_KEY_VISIBLE = "visible";
    public static final String IMAGE_FILE_KEY_WIDTH = "width";
    public static final String IMAGE_FORMAT = "png";
    public static final String IMAGE_FILE_EXTENSION = "." + IMAGE_FORMAT;
    public static final long IMAGE_HISTORY_MAX_PIXELS = 16777216L;
    public static final int IMAGE_HISTORY_MAX_STEPS = 64;
    public static final String IMAGE_LAYER_BACKGROUND = "Background";
    public static final String IMAGE_LAYER_NAME = "Layer ";
    public static final int IMAGE_MAX_LAYERS = 64;
    public static final float IMAGE_RAISE_LEVELS = 6f;
    public static final float IMAGE_RELIEF_MIN_Z = 0.05f;
    public static final float IMAGE_RELIEF_SLOPE = 0.08f;
    public static final int IMAGE_SMOOTH_REACH_PIXELS = 1;
    public static final String IMAGE_TEMP_SUFFIX = ".tmp";
    public static final float MAP_GENERATE_MAX_DIELECTRIC_SPECULAR = 0.08f;
    public static final float MAP_GENERATE_MIN_GLOW_SOFTNESS = 0.001f;
    public static final float MAP_GENERATE_TOGGLE_ON = 0.5f;

    // Recipes — the section a recipe is listed under when it names none
    public static final String RECIPE_SECTION_NONE = "";

    // Requirements — a requirement in words, shared by the character page, crafting tables and the drafting table
    public static final String REQUIREMENT_FORMAT_DEED = "%s  x%d";
    public static final String REQUIREMENT_FORMAT_DISCOVERED = "Discovered %s";
    public static final String REQUIREMENT_FORMAT_DISCOVERED_COUNT = "Discovered %s  x%d";
    public static final String REQUIREMENT_FORMAT_LEVEL = "Level %d";
    public static final String REQUIREMENT_FORMAT_MORALITY_MAX = "Morality %d or less";
    public static final String REQUIREMENT_FORMAT_MORALITY_MIN = "Morality %d or more";
    public static final String REQUIREMENT_FORMAT_MORALITY_RANGE = "Morality %d to %d";
    public static final String REQUIREMENT_FORMAT_PROFESSION = "Unlocked %s";
    public static final String REQUIREMENT_FORMAT_PROFICIENCY = "%s %d";
    public static final String REQUIREMENT_SEPARATOR = ", ";
    public static final String REQUIREMENT_TEXT_GRANTED = "Granted in the world";
    public static final String REQUIREMENT_TEXT_OR = " or ";
    public static final float NPC_TRADE_GROWTH_PER_LEVEL = 0.05f;

    // Discovery — what a being finds is named as a path, so a requirement counts everything found under a name: a
    // construct walked into, a layout and each of its constructs, or anything else the world records
    public static final int DISCOVERY_DEFAULT_COUNT = 1;
    public static final String DISCOVERY_PREFIX_CONSTRUCT = "construct/";
    public static final String DISCOVERY_PREFIX_LAYOUT = "layout/";
    public static final char DISCOVERY_SEPARATOR = '/';

    // Gear Tiers — tiers multiply nothing until gear is forged, and luck tilts every draw toward the rarer ranks
    public static final int TIER_COLOR_CHANNEL_COUNT = 3;
    public static final int TIER_DEFAULT_BONUS_COUNT = 0;
    public static final float TIER_DEFAULT_MULTIPLIER = 1f;
    public static final float TIER_DEFAULT_WEIGHT = 1f;
    public static final float TIER_LUCK_TILT = 1f;
    public static final short TIER_NONE = 0;
    public static final long TIER_ROLL_SALT = 0x6A09E667F3BCC908L;

    // Gear — condition from new to old, the share of its stats old gear keeps, how far each use wears it, and how
    // rolled bonuses are drawn
    public static final float ARMOR_WEAR_PER_WOUND = 0.05f;
    public static final float CONDITION_FLOOR = 0.5f;
    public static final float CONDITION_NEW = 1f;
    public static final float CONDITION_WORN_OUT = 0f;
    public static final short[] GEAR_BONUS_IDS_NONE = new short[0];
    public static final float GEAR_BONUS_ROLL_MIN = 0.5f;
    public static final long GEAR_BONUS_SALT = 0xBB67AE8584CAA73BL;
    public static final long GEAR_BONUS_VALUE_SALT = 0x510E527FADE682D1L;
    public static final float[] GEAR_BONUS_VALUES_NONE = new float[0];
    public static final long GEAR_FORGE_SALT = 0x9B05688C2B3E6C1FL;
    public static final float TOOL_WEAR_PER_WORK = 0.0005f;
    public static final float WEAPON_WEAR_PER_STRIKE = 0.001f;

    // Vitality — health is a share from none to full; a wound holds regeneration off and freshens bleeding, which
    // fades with time and with health regained
    public static final float BLEED_FADE_PER_SECOND = 0.04f;
    public static final float BLEED_HEAL_SHARE = 1.5f;
    public static final float BLEED_PER_WOUND = 2.5f;
    public static final float REGENERATION_DELAY_SECONDS = 5f;
    public static final float VITALITY_FULL = 1f;

    // Photo Filters — each file's array of filters, the plain one photo mode opens on, and the matrix a filter that
    // names none lays: three rows of red, green, blue and offset, one per output channel
    public static final String PHOTO_FILTER_ENTRIES = "photo_filters";
    public static final String PHOTO_FILTER_PLAIN = "none";
    public static final float PHOTO_CAMERA_REACH_BLOCKS = 12f;
    public static final String ANIMATION_POSE_FOLDER = "poses";
    public static final float[] PHOTO_FILTER_IDENTITY = {
            1f, 0f, 0f, 0f,
            0f, 1f, 0f, 0f,
            0f, 0f, 1f, 0f };

    // Hazards — a landing faster than a fall from the safe height hurts by the share of the way on to the lethal
    // height its speed reached; a breath lasts so long under water or buried and returns once clear, and once spent
    // every tick costs a share of health
    public static final float BREATH_HOLD_SECONDS = 30f;
    public static final float BREATH_RECOVER_SECONDS = 4f;
    public static final float BREATH_TICK_SECONDS = 1f;
    public static final float BREATH_SHARE_PER_TICK = 0.1f;
    public static final float FALL_LETHAL_BLOCKS = 32f;
    public static final float FALL_SAFE_BLOCKS = 7f;

    // Placement Preview — the frame drawn round the cell or octant a piece is laid in or a blow breaks, and the ghost
    // of an item set down, glowing green where the game takes it, red where it refuses and black on what breaks; the
    // frame's bars are sub-voxels thick and it stands a share of its size proud of the cell, never on a face's plane
    public static final String PLACEMENT_PREVIEW_VALID_MATERIAL = "placement/PlacementValidMaterial";
    public static final String PLACEMENT_PREVIEW_REFUSED_MATERIAL = "placement/PlacementRefusedMaterial";
    public static final String PLACEMENT_PREVIEW_BREAK_MATERIAL = "placement/PlacementBreakMaterial";
    public static final String PLACEMENT_PREVIEW_GHOST_VALID_MATERIAL = "placement/PlacementGhostValidMaterial";
    public static final String PLACEMENT_PREVIEW_GHOST_REFUSED_MATERIAL = "placement/PlacementGhostRefusedMaterial";
    public static final int PLACEMENT_PREVIEW_FRAME_THICKNESS = 1;
    public static final float PLACEMENT_PREVIEW_FRAME_GROWTH = 0.02f;
    public static final int PLACEMENT_PREVIEW_RENDER_DEPTH = 0;

    // Equipment
    public static final String EQUIPMENT_ITEM_MATERIAL = "items/EquipmentItemMaterial";
    public static final int EQUIPMENT_RENDER_DEPTH = 0;
    public static final String UNIFORM_ITEM_MODEL = "u_model";

    // Animation
    public static final float ANIMATION_BLEND_SECONDS = 0.22f;
    public static final float ANIMATION_RATE_SCALE_MAX = 1.5f;
    public static final float ANIMATION_RATE_SCALE_MIN = 0.35f;
    public static final float DEFAULT_ANIMATION_LAYER_WEIGHT = 1f;
    public static final float DEFAULT_ANIMATION_NODE_DELAY = 0f;
    public static final float DEFAULT_ANIMATION_NODE_RATE = 1f;

    // Residents — how far an NPC wanders from its spot and how near counts as arrived, how long it walks before giving
    // up, how far off it is drawn, how what it drops is thrown clear of it, the profession
    // it holds unless it names one, the salts its level, gender, gear, loot and bonds are drawn from its identity
    // with, how many traits it draws, how far apart its home may be from another's and the chance the two are bound
    // unless it says, and how far off it overhears what is said and how much of it moves it
    public static final float DEFAULT_NPC_BOND_BLOCKS = 32f;
    public static final float DEFAULT_NPC_BOND_CHANCE = 1f;
    public static final int DEFAULT_NPC_TRAIT_DRAWS = 0;
    public static final float DEFAULT_NPC_WANDER_BLOCKS = 4f;
    public static final String NPC_DEFAULT_PROFESSION = "villager";
    public static final long NPC_GENDER_SALT = 0x5BE0CD19137E2179L;
    public static final long NPC_LEVEL_SALT = 0x428A2F98D728AE22L;
    public static final long NPC_GEAR_SALT = 0x72BE5D74F27B896FL;
    public static final long NPC_LOOT_SALT = 0x80DEB1FE3B1696B1L;
    public static final long NPC_BOND_SALT = 0x9BDC06A725C71235L;
    public static final float NPC_ARRIVE_DISTANCE_BLOCKS = 0.5f;
    public static final float NPC_DROP_LIFT_BLOCKS = 0.5f;
    public static final float NPC_DROP_LIFT_SPEED = 3f;
    public static final float NPC_DROP_SPIN_RATE = 4f;
    public static final float NPC_DROP_SPREAD_SPEED = 1.5f;
    public static final float NPC_EARSHOT_BLOCKS = 12f;
    public static final float NPC_OVERHEAR_SHARE = 0.5f;
    public static final int NPC_RENDER_CHUNK_RADIUS = 8;
    public static final int NPC_TABLE_CAPACITY = 64;
    public static final float NPC_WALK_MAX_SECONDS = 10f;

    // Resident Sight — how far out NPCs are drawn, square about a player (one chunk past the drawn radius, so a being at
    // its corner still counts), how far off where a player looks a being still shows (the cosine of the angle), the
    // height of a being's eye over a spot it would stand at, how far up or down a point a being is stood at its ground
    // is looked for, and how far a being no player sees may stray from where its formula has it before it is stood there
    public static final float NPC_SEEN_REACH_BLOCKS = (NPC_RENDER_CHUNK_RADIUS + 1) * (float) CHUNK_SIZE;
    public static final float NPC_SEEN_VIEW_COSINE = 0.25f;
    public static final float NPC_SEEN_EYE_BLOCKS = 1.6f;
    public static final int NPC_GROUND_REACH_BLOCKS = 4;
    public static final float NPC_RESYNC_BLOCKS = 6f;

    // Resident Speech — how many lines may hang over residents' heads at once and how long each hangs; how often a
    // resident looks for a player to greet, how near one must be, the chance it greets on a look and how long before
    // it greets again, and how soon a struck resident cries out again; how many chats run at once, the chance a
    // resident opens one in a window of game time before its nature scales it, how near they must stand, how long apart their lines
    // fall and how many a chat runs to, and the chance a speaker notices a player listening in on each line
    public static final int NPC_SPEECH_MAX = 12;
    public static final float NPC_SPEECH_SECONDS = 4f;
    public static final float NPC_BARK_CHECK_SECONDS = 1f;
    public static final float NPC_BARK_REACH_BLOCKS = 6f;
    public static final float NPC_BARK_CHANCE = 0.25f;
    public static final float NPC_BARK_COOLDOWN_SECONDS = 90f;
    public static final float NPC_STRUCK_BARK_COOLDOWN_SECONDS = 4f;
    public static final int NPC_CHAT_MAX = 8;
    public static final float NPC_CHAT_START_CHANCE = 0.5f;
    public static final float NPC_CHAT_REACH_BLOCKS = 4f;
    public static final float NPC_CHAT_LINE_SECONDS = 3.5f;
    public static final int NPC_CHAT_TURNS_MAX = 6;
    public static final float NPC_CHAT_NOTICE_CHANCE = 0.35f;

    // Resident Repair — how often a calm resident of a village looks for damage to its buildings, how far from home
    // it looks, how near it stands to mend a cell, how long the mending takes and how long the walk there may last
    public static final float NPC_REPAIR_SEEK_SECONDS = 6f;
    public static final float NPC_REPAIR_REACH_BLOCKS = 32f;
    public static final float NPC_REPAIR_ARRIVE_BLOCKS = 2f;
    public static final float NPC_REPAIR_WORK_SECONDS = 2f;
    public static final float NPC_REPAIR_WALK_MAX_SECONDS = 30f;

    // Resident Minds — what an NPC's temper defaults to, how often and how far it looks about and how long a blow
    // provokes it, how near a defender must stand to take a side and how far that sours it, how long a way home may
    // take, and how it fights: where it aims, the shares of its reach it closes, strikes and backs off within, when
    // it runs, how it circles, how far a foe's blow is feared, how long its guard lingers, how much sooner its own
    // blow must land to be traded, when it feints, how long it pauses between attacks, how many it chains, and how
    // it runs
    public static final float DEFAULT_NPC_AGGRESSION = 1f;
    public static final float DEFAULT_NPC_COMBO_CHANCE = 0.3f;
    public static final boolean DEFAULT_NPC_DEFENDS = false;
    public static final float DEFAULT_NPC_FEINT_CHANCE = 0.1f;
    public static final float DEFAULT_NPC_FLEE_HEALTH = 0.2f;
    public static final float DEFAULT_NPC_GUARD_CHANCE = 0.5f;
    public static final float DEFAULT_NPC_HOSTILITY = -10f;
    public static final float DEFAULT_NPC_LEASH_BLOCKS = 24f;
    public static final float DEFAULT_NPC_REACTION_SECONDS = 0.3f;
    public static final float DEFAULT_NPC_SIGHT_BLOCKS = 16f;
    public static final float NPC_AIM_HEIGHT_SHARE = 0.6f;
    public static final float NPC_ALARM_BLOCKS = 16f;
    public static final float NPC_ATTACK_PAUSE_MAX_SECONDS = 1.4f;
    public static final float NPC_ATTACK_PAUSE_MIN_SECONDS = 0.5f;
    public static final int NPC_COMBO_MAX = 2;
    public static final float NPC_CROWD_REACH_SHARE = 0.3f;
    public static final float NPC_DEFEND_AFFINITY_SHARE = 0.5f;
    public static final float NPC_ENGAGE_REACH_SHARE = 1.1f;
    public static final float NPC_FEINT_FOLLOW_SECONDS = 0.2f;
    public static final float NPC_FEINT_LEAD_SECONDS = 0.25f;
    public static final float NPC_FLEE_BLOCKS = 12f;
    public static final float NPC_FLEE_SPREAD_DEGREES = 40f;
    public static final float NPC_GUARD_LINGER_SECONDS = 0.2f;
    public static final float NPC_PERCEPTION_JITTER_MAX = 1.5f;
    public static final float NPC_PERCEPTION_JITTER_MIN = 0.5f;
    public static final float NPC_PERCEPTION_SECONDS = 0.4f;
    public static final float NPC_PROVOKED_SECONDS = 20f;
    public static final float NPC_REACTION_JITTER_MAX = 1.3f;
    public static final float NPC_REACTION_JITTER_MIN = 0.7f;
    public static final float NPC_RETURN_MAX_SECONDS = 30f;
    public static final int NPC_SEQUENCE_NONE = -1;
    public static final float NPC_SIGHT_KEEP_SCALE = 1.5f;
    public static final float NPC_SPRINT_GAP_BLOCKS = 5f;
    public static final float NPC_STRAFE_MAX_SECONDS = 1.6f;
    public static final float NPC_STRAFE_MIN_SECONDS = 0.6f;
    public static final float NPC_STRAFE_STILL_CHANCE = 0.4f;
    public static final float NPC_STRIKE_REACH_SHARE = 0.7f;
    public static final float NPC_THREAT_REACH_SCALE = 1.15f;
    public static final float NPC_TRADE_MARGIN_SECONDS = 0.08f;

    // Resident Lives — how long a being of a race lives, how far one life strays either way and the age it comes of age
    // at, unless its race says; the chance a spot passes to its last holder's child rather than to a newcomer, the
    // years past coming of age a newcomer standing in for a fallen holder arrives within, the fewest years a life is
    // left to run once it takes a spot or a home, the most stand-ins one tenure of a spot is traced through, the share
    // of a parent's shape and the chance of each of its colors a child takes after, how often residents are looked over
    // for having outlived their years, how near a player stands that may turn to a being any moment, so it neither
    // comes, goes nor is stood anew in their reach whichever way they look, the salts a life is drawn from its identity
    // with, the salt and share a child's color is taken from one parent or the other by, how tall a newborn stands of a
    // grown being unless its race says, a race naming no age shape, and the salts a being's size and build are drawn
    // with
    public static final float DEFAULT_RACE_LIFESPAN_YEARS = 70f;
    public static final float DEFAULT_RACE_LIFESPAN_SPREAD_YEARS = 10f;
    public static final float DEFAULT_RACE_ADULT_YEARS = 16f;
    public static final float NPC_LINEAGE_CHILD_CHANCE = 0.65f;
    public static final float NPC_NEWCOMER_AGE_SPAN_YEARS = 30f;
    public static final float NPC_LIFE_LEFT_MIN_YEARS = 2f;
    public static final int NPC_STAND_IN_MAX = 64;
    public static final float NPC_SHAPE_INHERIT_SHARE = 0.6f;
    public static final float NPC_COLOR_INHERIT_CHANCE = 0.5f;
    public static final float NPC_LIFE_CHECK_SECONDS = 5f;
    public static final float NPC_LIFE_UNSEEN_BLOCKS = 48f;
    public static final long NPC_LIFESPAN_SALT = 0x59F111F1B605D019L;
    public static final long NPC_AGE_SALT = 0x923F82A4AF194F9BL;
    public static final long NPC_LINEAGE_SALT = 0xAB1C5ED5DA6D8118L;
    public static final long NPC_STAND_IN_SALT = 0x3E1D7A5C9B2F4806L;
    public static final long NPC_LOOKS_SALT = 0xD807AA98A3030242L;
    public static final long NPC_INHERIT_SALT = 0x12835B0145706FBEL;
    public static final long NPC_PARENT_PICK_SALT = 0x243185BE4EE4B28CL;
    public static final float NPC_PARENT_PICK_SHARE = 0.5f;
    public static final float DEFAULT_RACE_CHILD_SCALE = 0.35f;
    public static final String RACE_AGE_SHAPE_NONE = "";
    public static final long NPC_SIZE_SALT = 0x550C7DC3D5FFB4E2L;
    public static final long NPC_WEIGHT_SALT = 0x72BE5D74F27B8960L;

    // Tenures — every line of holders a spot or a home has is cut into tenures, one keeper to each, so who holds it
    // on any day is a few draws whatever the day: how many years past its race's coming of age a tenure lasts, the
    // share of a tenure its start strays later by, how many years past coming of age a keeper takes its tenure within,
    // how many tenures a family's looks and nature are passed down through before a line draws them afresh, the most
    // tenures kept worked out at once, and the salts a line's tenures are laid with
    public static final float NPC_TENURE_PAST_ADULT_YEARS = 12f;
    public static final float NPC_TENURE_JITTER_SHARE = 0.3f;
    public static final float NPC_TENURE_TAKEOVER_SPAN_YEARS = 14f;
    public static final int NPC_INHERIT_ERA_TENURES = 8;
    public static final int NPC_TENURE_CACHE_MAX = 4096;
    public static final long NPC_TENURE_PHASE_SALT = 0x1F83D9ABFB41BD6BL;
    public static final long NPC_TENURE_JITTER_SALT = 0x5BE0CD19137E2179L;

    // Households — how many live in one home at most, the places of the keeper, its mate and its first child in a
    // tenure, the chance a keeper takes a mate, how far apart in age the two may be and how long after both come of
    // age and the keeper takes the home they join, the weight of each count of children a couple has (none first),
    // how long after the union the first child comes, the years between children, how long past coming of age a
    // parent may still bear and a child stays home, the chance a home passes to the keeping couple's child born in
    // time to take it, the names of the bonds a family makes, the salt a member's floor cell is drawn with and the
    // salts a household is drawn from its identities with
    public static final int NPC_HOUSEHOLD_MAX = 16;
    public static final int NPC_HOUSEHOLD_FAMILY_KEEPER_SLOT = 0;
    public static final int NPC_HOUSEHOLD_FAMILY_MATE_SLOT = 1;
    public static final int NPC_HOUSEHOLD_FAMILY_CHILD_SLOT = 2;
    public static final float NPC_HOUSEHOLD_MATE_CHANCE = 0.85f;
    public static final float NPC_HOUSEHOLD_AGE_GAP_YEARS = 6f;
    public static final float NPC_HOUSEHOLD_UNION_SPAN_YEARS = 10f;
    public static final float[] NPC_HOUSEHOLD_CHILD_WEIGHTS = {1f, 2f, 3f, 3f, 2f, 1f, 0.5f};
    public static final float NPC_HOUSEHOLD_FIRST_CHILD_YEARS = 1f;
    public static final float NPC_HOUSEHOLD_CHILD_SPACING_YEARS = 2f;
    public static final float NPC_HOUSEHOLD_BEARING_YEARS = 26f;
    public static final float NPC_HOUSEHOLD_LEAVE_SPAN_YEARS = 10f;
    public static final float NPC_HOUSEHOLD_HEIR_CHANCE = 0.8f;
    public static final String NPC_RELATION_MATE = "mate";
    public static final String NPC_RELATION_PARENT = "parent";
    public static final String NPC_RELATION_SIBLING = "sibling";
    public static final long NPC_HOUSEHOLD_FLOOR_SALT = 0x2DE92C6F592B0275L;
    public static final long NPC_HOUSEHOLD_MATE_SALT = 0x4A7484AA6EA6E483L;
    public static final long NPC_HOUSEHOLD_AGE_GAP_SALT = 0x5CB0A9DCBD41FBD4L;
    public static final long NPC_HOUSEHOLD_UNION_SALT = 0x76F988DA831153B5L;
    public static final long NPC_HOUSEHOLD_CHILDREN_SALT = 0x983E5152EE66DFABL;
    public static final long NPC_HOUSEHOLD_BIRTH_SALT = 0xA831C66D2DB43210L;
    public static final long NPC_HOUSEHOLD_LEAVE_SALT = 0xB00327C898FB213FL;
    public static final long NPC_HOUSEHOLD_HEIR_SALT = 0xBF597FC7BEEF0EE4L;

    // Places, Backstories and Stays — how far from a place the homes, inns and commons stand that its people come
    // from and go to, the chance a home no heir takes stands empty that tenure, how many homes are tried for the one
    // a newcomer or a mate was born in, the most a commons gathers and how far about it they spread, how many years
    // one stay of a being that left home lasts and the share it strays later by, how many places are tried for one
    // stay, and the salts each is drawn with
    public static final double NPC_PLACE_REACH_BLOCKS = 768.0;
    public static final float NPC_HOME_VACANCY_CHANCE = 0.15f;
    public static final int NPC_BACKSTORY_TRIES = 12;
    public static final int NPC_COMMONS_MAX = 8;
    public static final int NPC_COMMONS_SPREAD_BLOCKS = 4;
    public static final float NPC_STAY_YEARS = 3f;
    public static final float NPC_STAY_JITTER_SHARE = 0.6f;
    public static final int NPC_STAY_PLACE_TRIES = 8;
    public static final long NPC_HOME_VACANCY_SALT = 0xD192E819D6EF5218L;
    public static final long NPC_BACKSTORY_SALT = 0x2748774CDF8EEB99L;
    public static final long NPC_STAY_LIVING_SALT = 0x34B0BCB5E19B48A8L;
    public static final long NPC_STAY_PLACE_SALT = 0x391C0CB3C5C95A63L;
    public static final long NPC_STAY_JITTER_SALT = 0x4ED8AA4AE3418ACBL;
    public static final long NPC_COMMONS_SPOT_SALT = 0x5B9CCA4F7763E373L;

    // Roaming — those whose lives keep them to no place: a living that names no roam, its defaults, how many found at
    // a place a list first holds, how many streams each roaming living is spread in, how many years a stream's drift
    // takes to turn full circle, how many years one being holds a point of a roaming living's spread before another
    // takes it, how steep the sway may lean
    // (blocks across per block along) and how much faster and lighter its second wave is, the share of a walker's
    // pace the fastest roamer may move at, how near a player a roamer's way must come for it to come into the world
    // and how far from every player it leaves, how far ahead along its way it walks toward, how far its way must move
    // before it turns toward it again, and the salts its spread, phases, drift, age and hardiness are drawn with
    public static final String LIVING_ROAM_NONE = "";
    public static final float DEFAULT_ROAM_SPACING_BLOCKS = 800f;
    public static final float DEFAULT_ROAM_DRIFT_BLOCKS = 200f;
    public static final float DEFAULT_ROAM_SWAY_BLOCKS = 1500f;
    public static final float DEFAULT_ROAM_SWAY_DAYS = 3f;
    public static final int NPC_ROAM_FOUND_CAPACITY = 16;
    public static final int NPC_ROAM_STREAMS = 2;
    public static final float NPC_ROAM_TURN_YEARS = 40f;
    public static final float NPC_ROAM_TENURE_YEARS = 6f;
    public static final float NPC_ROAM_SLOPE = 0.4f;
    public static final float NPC_ROAM_SECOND_WAVE = 1.7f;
    public static final float NPC_ROAM_FIRST_WEIGHT = 0.6f;
    public static final float NPC_ROAM_SECOND_WEIGHT = 0.4f;
    public static final float NPC_ROAM_PACE_SHARE = 0.8f;
    public static final float NPC_ROAM_SPAWN_BLOCKS = 96f;
    public static final float NPC_ROAM_LEAVE_BLOCKS = 144f;
    public static final float NPC_ROAM_LOOKAHEAD_SECONDS = 3f;
    public static final float NPC_ROAM_RETARGET_BLOCKS = 2f;
    public static final long NPC_ROAM_JITTER_SALT = 0x2E1B21385C26C926L;
    public static final long NPC_ROAM_PHASE_SALT = 0x4D2C6DFC5AC42AEDL;
    public static final long NPC_ROAM_DRIFT_SALT = 0x53380D139D95B3DFL;
    public static final long NPC_ROAM_AGE_SALT = 0x650A73548BAF63DEL;
    public static final long NPC_ROAM_HARDINESS_SALT = 0x766A0ABB3C77B2A8L;

    // Days — the clip an activity names for none, the NPC naming no schedule, how many hours of a schedule's block
    // keep one activity, how far apart and for how long a being keeps to a point it wanders to, how near a spot it
    // must stand to keep its activity there and how much further it may be nudged before it walks back, how often
    // residents look to open a chat and greet, how much likelier a being that thinks the world of a player greets it,
    // and the salts each is drawn with
    public static final String ACTIVITY_CLIP_NONE = "";
    public static final String NPC_SCHEDULE_NONE = "";
    public static final float NPC_ACTIVITY_SLOT_HOURS = 2f;
    public static final float NPC_WANDER_WINDOW_SECONDS = 18f;
    public static final float NPC_ACTIVITY_ARRIVE_BLOCKS = 0.6f;
    public static final float NPC_ACTIVITY_STRAY_BLOCKS = 0.75f;
    public static final float NPC_CHAT_WINDOW_SECONDS = 20f;
    public static final float NPC_GREET_REGARD_SHARE = 1.5f;
    public static final long NPC_ACTIVITY_SALT = 0x5FCB6FAB3AD6FAECL;
    public static final long NPC_ACTIVITY_FEAR_SALT = 0x6C44198C4A475817L;
    public static final long NPC_BED_SALT = 0x7BA0EA2D3C4B7D71L;
    public static final long NPC_WORKPLACE_SALT = 0x8A9B3C3D4E5F6071L;
    public static final long NPC_HAUNT_SALT = 0x9C1E2F3A4B5C6D7EL;
    public static final long NPC_WANDER_SALT = 0xA3B4C5D6E7F80912L;
    public static final long NPC_CHAT_START_SALT = 0xB4C5D6E7F8091A2BL;
    public static final long NPC_CHAT_NOTICE_SALT = 0xC5D6E7F8091A2B3CL;
    public static final long NPC_GREET_SALT = 0xD6E7F8091A2B3C4DL;
    public static final long NPC_SPEECH_SALT = 0xE7F8091A2B3C4D5EL;
    public static final long NPC_REPAIR_SEEK_SALT = 0xF8091A2B3C4D5E6FL;
    public static final long NPC_PERCEPTION_SALT = 0x091A2B3C4D5E6F70L;
    public static final long NPC_WINDOW_MIX = 0x9E3779B97F4A7C15L;

    // Possessions — how many members one serves, the chance a household gets one, the eldest it serves and how high
    // a being rests on it (its top) when a possession names none, the household roles it serves then, the tag an
    // activity asks for when it asks for none, the share a worn thing's years stray either way, the most times one
    // unit is got in a home's walk, how many floor cells are tried for one, how far past a thing's own reach a being
    // stands to use it and how far off its resting place it may stand before it is set there again, and the salts each
    // is drawn with
    public static final int DEFAULT_POSSESSION_SERVES = 1;
    public static final float DEFAULT_POSSESSION_CHANCE = 1f;
    public static final float DEFAULT_POSSESSION_AGE_MAX_YEARS = 200f;
    public static final float POSSESSION_REST_TOP = -1f;
    public static final String[] DEFAULT_POSSESSION_ROLES = { "head", "mate", "elder", "child", "kin" };
    public static final String POSSESSION_TAG_NONE = "";
    public static final short[] NPC_POSSESSIONS_NONE = {};
    public static final float NPC_POSSESSION_LASTS_SPREAD = 0.25f;
    public static final int NPC_POSSESSION_SERIAL_MAX = 4096;
    public static final int NPC_POSSESSION_FLOOR_TRIES = 64;
    public static final float NPC_POSSESSION_REACH_BLOCKS = 0.9f;
    public static final float NPC_POSSESSION_REST_BLOCKS = 0.3f;
    public static final long NPC_POSSESSION_CHANCE_SALT = 0x1A2B3C4D5E6F7081L;
    public static final long NPC_POSSESSION_DELAY_SALT = 0x2B3C4D5E6F708192L;
    public static final long NPC_POSSESSION_LASTS_SALT = 0x3C4D5E6F708192A3L;
    public static final long NPC_POSSESSION_AGE_SALT = 0x4D5E6F708192A3B4L;
    public static final long NPC_POSSESSION_ITEM_SALT = 0x5E6F708192A3B4C5L;
    public static final long NPC_POSSESSION_SLOT_SALT = 0x6F708192A3B4C5D6L;
    public static final long NPC_POSSESSION_FLOOR_SALT = 0x708192A3B4C5D6E7L;
    public static final long NPC_POSSESSION_SPIN_SALT = 0x8192A3B4C5D6E7F8L;
    public static final long NPC_POSSESSION_TAKEN_SALT = 0x92A3B4C5D6E7F809L;

    // World Memory — what play changes laid over what code derives, kept once per world: the epoch the world's clock
    // counts from when none is kept, the day a being that never fell falls on, the day a possession never taken was
    // taken on, the years in which a being's regard for a character it barely knew fades by half and how many times
    // longer the strongest regard lasts, the regard either way below which it is forgotten, and the years a name a
    // being was asked to call a character by is kept once it has forgotten the character
    public static final long WORLD_EPOCH_NONE = Long.MIN_VALUE;
    public static final double WORLD_MEMORY_NEVER_FALLEN = Double.POSITIVE_INFINITY;
    public static final double WORLD_MEMORY_NEVER_TAKEN = Double.POSITIVE_INFINITY;
    public static final float WORLD_MEMORY_REGARD_HALF_LIFE_YEARS = 0.5f;
    public static final float WORLD_MEMORY_REGARD_KNOWN_SCALE = 6f;
    public static final float WORLD_MEMORY_REGARD_FORGOTTEN = 1f;
    public static final float WORLD_MEMORY_NAME_KEPT_YEARS = 2f;

    // Storms and Mending — what the weather does to settlements' buildings and how a settlement mends them and what
    // players broke: the site no lot weathers at, how many days, least and most, a block a player broke stands before
    // its settlement mends it, no settlement, how far past a settlement's edge its quarry and wood lot stand and how
    // far about a column they are sought, how wide a quarry pit is, how many blocks of wood a tree gives and how much
    // ground each clears, how many days, least and most, a block a gust broke stands down before its settlement mends
    // it, the chance a gusting hour strikes a block open to the sky, how far about a player lots are looked over each
    // hour for blocks broken or mended, and the salts each is drawn with
    public static final long CONSTRUCT_SITE_UNWEATHERED = Long.MIN_VALUE;
    public static final double SETTLE_MEND_MIN_DAYS = 2.0;
    public static final double SETTLE_MEND_MAX_DAYS = 10.0;
    public static final long SETTLE_MEND_SALT = 0xA2C3E46F8091B2D3L;
    public static final long SETTLEMENT_NONE = Long.MIN_VALUE;
    public static final long SETTLEMENT_KEY_SALT = 0xB3D4F5708192A3C4L;
    public static final double SETTLEMENT_WORKS_MARGIN_BLOCKS = 24.0;
    public static final double SETTLEMENT_WORKS_REACH_BLOCKS = 64.0;
    public static final int QUARRY_WIDTH_BLOCKS = 8;
    public static final long QUARRY_SITE_SALT = 0xC4E5068192A3B4D5L;
    public static final int WOOD_LOT_BLOCKS_PER_TREE = 8;
    public static final double WOOD_LOT_AREA_PER_TREE = 36.0;
    public static final long WOOD_LOT_SITE_SALT = 0xD5F617A2B3C4E5F6L;
    public static final double STORM_MEND_MIN_DAYS = 1.0;
    public static final double STORM_MEND_MAX_DAYS = 6.0;
    public static final float STORM_STRIKE_CHANCE = 0.02f;
    public static final double STORM_WATCH_REACH_BLOCKS = 160.0;
    public static final long STORM_SITE_SALT = 0x5D7E9F1A3B4C6D8EL;
    public static final long STORM_CELL_SALT = 0x6E8FA02B4C5D7E9FL;
    public static final long STORM_STRIKE_SALT = 0x7F90B13C5D6E8FA0L;
    public static final long STORM_GUST_SALT = 0x80A1C24D6E7F90B1L;
    public static final long STORM_MEND_SALT = 0x91B2D35E7F80A1C2L;

    // World Items — what the world's saves keep of the items players changed: how many days, least and most, an item
    // set down in play lies in a settlement and in the wild before someone takes it, the salt that day is drawn with,
    // and the keys a record is written under
    public static final float[] WORLD_ITEM_SETTLEMENT_LINGER_DAYS = { 2f, 12f };
    public static final float[] WORLD_ITEM_WILD_LINGER_DAYS = { 20f, 120f };
    public static final long WORLD_ITEM_LINGER_SALT = 0xA3B5C7D9E1F30517L;
    public static final String WORLD_ITEM_KEY_ITEMS = "items";
    public static final String WORLD_ITEM_KEY_KIND = "kind";
    public static final String WORLD_ITEM_KEY_X = "x";
    public static final String WORLD_ITEM_KEY_Z = "z";
    public static final String WORLD_ITEM_KEY_SUB_X = "sub_x";
    public static final String WORLD_ITEM_KEY_SUB_Y = "sub_y";
    public static final String WORLD_ITEM_KEY_SUB_Z = "sub_z";
    public static final String WORLD_ITEM_KEY_TURN = "turn";
    public static final String WORLD_ITEM_KEY_ITEM = "item";
    public static final String WORLD_ITEM_KEY_KEPT = "kept";
    public static final String WORLD_ITEM_KEY_GONE = "gone";

    // Away Life — what a player who stays away makes of the time where it last stood: the entry a world takes when
    // it names none and the name a biome gives for none, how far from where it stood and how far apart a stage's
    // construct is sought, how near it keeps to claimed ground, how far the climb under it may run, how far a later
    // stage stands from the first and how far from the first the player may wander before a new life begins there,
    // the fewest days away anything is made of, how near a home of the player's own it must have stood to live there
    // instead, the fewest days away it sets its things down after when an away life names none, and the salts the
    // draws of a stay are taken with
    public static final String DEFAULT_AWAY_LIFE_NAME = "Temperate";
    public static final String AWAY_LIFE_NONE = "";
    public static final int AWAY_LIFE_SITE_REACH_BLOCKS = 72;
    public static final int AWAY_LIFE_SITE_STEP_BLOCKS = 3;
    public static final int AWAY_LIFE_SITE_SAMPLE_BLOCKS = 2;
    public static final double AWAY_LIFE_SITE_CLAIM_MARGIN_BLOCKS = 4.0;
    public static final int AWAY_LIFE_SITE_MAX_SLOPE_BLOCKS = 3;
    public static final int AWAY_LIFE_BESIDE_GAP_BLOCKS = 2;
    public static final double AWAY_LIFE_HOME_REACH_BLOCKS = 96.0;
    public static final double AWAY_LIFE_MIN_DAYS = 1.0;
    public static final double AWAY_LIFE_OWNED_HOME_REACH_BLOCKS = 128.0;
    public static final float DEFAULT_AWAY_LIFE_SET_DOWN_DAYS = 1f;
    public static final long AWAY_LIFE_BUILD_SALT = 0x3C6EF372FE94F82BL;
    public static final long AWAY_LIFE_PERIL_SALT = 0xA54FF53A5F1D36F1L;
    public static final long AWAY_LIFE_SITE_SALT = 0x510E527FADE682D1L;
    public static final long AWAY_LIFE_STAGE_SALT = 0x1F83D9ABFB41BD6BL;
    public static final long AWAY_LIFE_TURN_SALT = 0x9B05688C2B3E6C1FL;

    // Dialogue — how a talk is read, answered and worded: the affinity a being's regard is banded at and how far
    // its morality and a sentence's tone must lean to count, how sure an intent must be before it is acted on, how
    // deep phrases expand, how short a word may be and still be matched one letter off, how long a sentence may be
    // and how many features it and a turn may raise, the names the engine reserves, the brackets and marks of a
    // line, what a mood and a trait default to, how hard kind or harsh words land, how much a repeated wording is
    // marked down, how many wordings a reply is tried in, the salts and tries a being's name and traits are drawn
    // from its identity with and the chance a child keeps each trait of its parent's, the phrase whose lines are the
    // names a being calls another by and the salt one is drawn with, and the tag of the words a name given in talk
    // is taken from when it gives no name the dictionary keeps or does not know, once a word that only joins others
    // (the tag of such words) has come before it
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

    // Quick Replies — the lines a talk offers its speaker to say instead of typing: how many are offered at once and
    // the longest one may run, what a line suited to the occasion and to the topic is worth beside its weight, how
    // far the offer is shuffled from one turn to the next, the occasions a line may name besides the intents it
    // follows, the prefix of the keys a player's own lines are given, and the salt and shift the shuffle is drawn
    // with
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

    // Dialogue Models — the three weight tables built at every boot from the content and the lessons: how many
    // feature buckets each holds, how fast each learns and how sharply it chooses, how many times the examples are
    // passed over and how many steps one new lesson is given at once, the bound no weight passes, the numbers
    // features are hashed with and the salt of each kind of feature, and the numbers an exchange's rolls are drawn
    // with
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

    // Pathfinding — how many searches a frame may run, how many nodes one may open and hold and how far it may
    // reach, how many waypoints and obstacle layers are kept, how far a body climbs and drops between columns, how
    // feet and height are read into layers, what each step costs and how hard the search leans to its goal, how near
    // the goal counts as reached and how far it may drift before a search again, how searches are paced and a stuck
    // walker found, and when a walker counts a waypoint reached or jumps for it
    public static final float PATH_CLEARANCE_EPSILON = 0.01f;
    public static final float PATH_CLIMB_COST_PER_LAYER = 0.5f;
    public static final int PATH_CLIMB_LAYERS = SUB_BLOCK_DIVISIONS;
    public static final float PATH_COLUMN_CENTER = 0.5f;
    public static final float PATH_DIAGONAL_COST = 1.41421356f;
    public static final float PATH_DROP_COST_PER_LAYER = 0.15f;
    public static final int PATH_DROP_LAYERS = 3 * SUB_BLOCK_DIVISIONS;
    public static final float PATH_FEET_LIFT_BLOCKS = 0.05f;
    public static final int PATH_FLOOR_UNRESOLVED = -2;
    public static final float PATH_GOAL_DRIFT_BLOCKS = 1.5f;
    public static final int PATH_GOAL_LAYER_TOLERANCE = 2 * SUB_BLOCK_DIVISIONS;
    public static final int PATH_GOAL_RADIUS_BLOCKS = 1;
    public static final float PATH_HEURISTIC_WEIGHT = 1.2f;
    public static final int PATH_JUMP_LAYERS = SUB_BLOCK_DIVISIONS;
    public static final float PATH_JUMP_REACH_BLOCKS = 1.2f;
    public static final int PATH_LAYER_NONE = -1;
    public static final int PATH_NODE_CAPACITY = 4096;
    public static final int PATH_NODE_LIMIT = 768;
    public static final int PATH_NODE_NONE = -1;
    public static final int PATH_OBSTACLE_CAPACITY = 2048;
    public static final float PATH_REPATH_SECONDS = 0.75f;
    public static final int PATH_SEARCH_HEIGHT_LAYERS = 8 * SUB_BLOCK_DIVISIONS;
    public static final int PATH_SEARCH_RADIUS_BLOCKS = 24;
    public static final int PATH_SEARCHES_PER_FRAME = 2;
    public static final float PATH_STRAIGHT_COST = 1f;
    public static final float PATH_STUCK_PROGRESS_BLOCKS = 0.25f;
    public static final float PATH_STUCK_SECONDS = 1.2f;
    public static final int PATH_WAYPOINT_CAPACITY = 64;
    public static final float PATH_WAYPOINT_REACH_BLOCKS = 0.35f;

    // Combat — a blow's momentum is the mass it drives times its speed, and does a point of durability's work for
    // every BLOW_MOMENTUM_PER_DURABILITY of it
    public static final float AIM_RAISE_SECONDS = 0.3f;
    public static final float ARM_MASS = 1.5f;
    public static final float ARMOR_MITIGATION_SCALE = 50f;
    public static final float ATTACK_ARC_MAX = 180f;
    public static final int ATTACK_ARC_RAYS = 5;
    public static final float ATTACK_BUFFER_SECONDS = 0.3f;
    public static final float ATTACK_CHAIN_FRACTION = 0.5f;
    public static final float ATTACK_COMMIT_SECONDS = 0.12f;
    public static final float BLOCK_ARC_COSINE = 0.5f;
    public static final float BLOCK_MITIGATION_MAX = 0.9f;
    public static final float BLOCK_MITIGATION_PER_ARMOR = 0.05f;
    public static final float BLOCK_MITIGATION_PER_WEIGHT = 0.06f;
    public static final float BLOW_DAMAGE_MIN = 1f;
    public static final float BLOW_DAMAGE_PER_MOMENTUM = 0.2f;
    public static final float BLOW_MOMENTUM_PER_DURABILITY = 20f;
    public static final float CRIT_DAMAGE_MULTIPLIER = 2f;
    public static final String DAMAGE_TYPE_ASPHYXIATION = "asphyxiation";
    public static final String DAMAGE_TYPE_BLUNT = "blunt";
    public static final String DAMAGE_TYPE_DROWNING = "drowning";
    public static final String DAMAGE_TYPE_FALL = "fall";
    public static final float DEFAULT_ATTACK_ARC = 0f;
    public static final float DEFAULT_ATTACK_DAMAGE = 1f;
    public static final float DEFAULT_ATTACK_REACH = 1f;
    public static final float DEFAULT_ATTACK_STRIKE = 0.5f;
    public static final float DEFAULT_GUARD_CATCH = 0.5f;
    public static final float DEFAULT_GUARD_RAISE_SECONDS = 0.14f;
    public static final float DEFAULT_GUARD_SHIFT_SECONDS = 0.1f;
    public static final float GESTURE_IMPACT = 0.5f;
    public static final float GUARD_LOOK_SCALE = 0.4f;
    public static final float KNOCKBACK_SPEED = 4f;
    public static final float PICK_UP_GESTURE_SECONDS = 0.4f;
    public static final float PLACE_GESTURE_SECONDS = 0.3f;
    public static final float REACTION_IMPACT = 1f;
    public static final float RECOIL_SECONDS = 0.4f;
    public static final float STAGGER_SECONDS = 0.35f;
    public static final float SWING_IMPULSE = 31.5f;

    // Combat Gestures — a step's side read from the movement axes, each a whole step of one
    public static final float COMBAT_STEP_DEADZONE = 0.5f;
    public static final float LOOK_SCALE_FULL = 1f;

    // Weapons
    public static final String DEFAULT_ENTITY_WEAPON = "Unarmed";
    public static final String DEFAULT_ITEM_WEAPON = "Improvised";
    public static final float DEFAULT_WEAPON_MASS = 0.5f;
    public static final String ITEM_WEAPON_NONE = "";
    public static final short WEAPON_NONE = 0;

    // Throwing
    public static final float THROW_IMPULSE = 36f;
    public static final float THROW_RELEASE = 0.3f;
    public static final float THROW_RELEASE_DISTANCE = 0.6f;
    public static final float THROW_RELEASE_MARGIN = 0.05f;
    public static final float THROW_SECONDS = 0.35f;
    public static final float THROW_SPIN_RATE = 18f;

    // Projectiles
    public static final float PROJECTILE_AIR_DRAG = 0.05f;
    public static final float PROJECTILE_BOUNCE_FRICTION = 0.6f;
    public static final float PROJECTILE_BOUNCE_RESTITUTION = 0.25f;
    public static final float PROJECTILE_BOUNCE_SPIN_DAMPING = 0.5f;
    public static final float PROJECTILE_DEBRIS_SCATTER = 3f;
    public static final float PROJECTILE_DEBRIS_SPEED_SHARE = 0.4f;
    public static final float PROJECTILE_DEBRIS_SPIN_RATE = 9f;
    public static final float PROJECTILE_LAND_SPEED = 2.5f;
    public static final float PROJECTILE_LIQUID_DRAG = 3f;
    public static final float PROJECTILE_MAX_FLIGHT_SECONDS = 20f;
    public static final int PROJECTILE_PIECE_CLIMB_LIMIT = 8;
    public static final int PROJECTILE_PIECE_RING_LIMIT = 2;
    public static final int PROJECTILE_RENDER_CHUNK_RADIUS = 2;
    public static final float PROJECTILE_SNAP_EPSILON = 0.001f;
    public static final float PROJECTILE_STRIKE_REBOUND = 0.2f;
    public static final float PROJECTILE_SURFACE_OFFSET = 0.001f;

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
    public static final int VEHICLE_QUAD_INT_STRIDE = 1 + QUAD_VERTEX_COUNT * AXIS_COUNT;
    public static final int VEHICLE_QUAD_SIDES = 2;
    public static final int VEHICLE_RENDER_CHUNK_RADIUS = 12;
    public static final float VEHICLE_SAIL_FURLED_SCALE = 0.08f;
    public static final String VEHICLE_SAVED_PREFIX = "saved/";
    public static final String VEHICLE_SAVE_DIRECTORY = "Vehicles";
    public static final float VEHICLE_SWAMP_SHARE = 0.5f;
    public static final int VEHICLE_SUB_STEPS = 4;
    public static final float VEHICLE_WATER_DENSITY = 1.025f;
    public static final float VEHICLE_WHEEL_TURNS_PER_RUDDER = 6f;

    // Vehicle Drive — the throttle and blades of the motors, the envelope's gas and its drag through the air
    public static final float VEHICLE_ENVELOPE_DRAG = 0.5f;
    public static final float VEHICLE_FULL_TURN = (float) (Math.PI * 2.0);
    public static final float VEHICLE_INFLATION_RATE = 0.1f;
    public static final float VEHICLE_MOTOR_ASTERN_SHARE = 0.5f;
    public static final float VEHICLE_MOTOR_SPIN_RATE = 30f;
    public static final float VEHICLE_PROPELLED_INFLATION = 0.05f;
    public static final float VEHICLE_THROTTLE_RATE = 0.5f;

    // Vehicle Anchors — cable paid out and hauled in, in blocks a second, each cable a Verlet rope of
    // VEHICLE_CABLE_POINTS points, its taut pull per tonne of the hull's share, and the capstan's turn per block run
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

    // Vehicle Cloth — every sail and flag a Verlet grid of columns along its edge and rows away from it, and no
    // design laid across it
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

    // Vehicle Form — surge drag runs from a fine wedge bow to a square one, half from how full the entrance is and
    // half from how wide it opens
    public static final float VEHICLE_ENTRANCE_COEFFICIENT_FINE = 0.5f;
    public static final float VEHICLE_ENTRANCE_SHARE = 0.5f;
    public static final int VEHICLE_FORM_ENTRANCE = 1;
    public static final int VEHICLE_FORM_ENTRY_ANGLE = 2;
    public static final int VEHICLE_FORM_FLOATS = 3;
    public static final int VEHICLE_FORM_SURGE_DRAG = 0;
    public static final float VEHICLE_SURGE_DRAG_BLUNT = 0.012f;
    public static final float VEHICLE_SURGE_DRAG_FINE = 0.002f;

    // Vehicle Float — how finely a draft or a heeled waterline is solved for, and the draft of a hull that sinks
    public static final float VEHICLE_DRAFT_SINKS = -Float.MAX_VALUE;
    public static final int VEHICLE_FLOAT_SOLVE_STEPS = 24;

    // Vehicle Spawn — how far beyond its half-beam a vehicle launched beside an entity lies clear of it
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

    // Ships — ship names, problems and the triangle limit
    public static final String SHIP_LINK_NONE = "";
    public static final int SHIP_NAME_MAX_LENGTH = 24;
    public static final String SHIP_NAME_NONE = "";
    public static final String SHIP_PROBLEM_NONE = "";
    public static final int SHIP_TRIANGLE_LIMIT = 24000;

    // Ship Sheet — octants, the half-block partial blocks a ship is drawn in, every deck on one sheet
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

    // Ship Cells — deck, length, breadth and quarter turn packed into one int
    public static final int SHIP_CELL_LEVEL_MASK = 0xFF;
    public static final int SHIP_CELL_LEVEL_SHIFT = 20;
    public static final int SHIP_CELL_NONE = -1;
    public static final int SHIP_CELL_SPIN_MASK = 0x3;
    public static final int SHIP_CELL_X_MASK = 0x3FF;
    public static final int SHIP_CELL_X_SHIFT = 10;
    public static final int SHIP_CELL_Z_MASK = 0xFF;
    public static final int SHIP_CELL_Z_SHIFT = 2;
    public static final int SHIP_PLACE_FIELDS = 2;

    // Ship Hull — octants unless named sub-voxels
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

    // Ship Float — ballast is laid until a ship sinks to its share of its sill, no deeper than its share of its
    // beam; densities in tonnes per block
    public static final float SHIP_BALLAST_DENSITY = 2.6f;
    public static final float SHIP_DRAFT_BEAM_SHARE = 0.4f;
    public static final float SHIP_DRAFT_SHARE = 0.45f;
    public static final float SHIP_MATERIAL_DENSITY_DEFAULT = 0.15f;

    // Ship Limits — what a hull must be at its waterline to sail, lengths in blocks
    public static final float SHIP_MAX_ENTRY_DEGREES = 60f;
    public static final float SHIP_MIN_LENGTH_BEAM_RATIO = 2f;
    public static final float SHIP_MIN_WATERLINE_LENGTH = 3f;

    // Ship Rig — octants unless named sub-voxels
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

    // Ship Fittings — sub-voxels unless named octants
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

    // Ship Drives — sub-voxels unless named octants: the console's pedestal, the motors' blades, the fan's pylon,
    // the envelope's size as shares of the hull, its clearance over the highest thing aboard and its tethers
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

    // Ship Styles — the material slots a style paints, the band along the waterline in octants, the part name suffix
    // of every hull band by ShipStyleSlot, and how many materials a style may paint before it is reported
    public static final String SHIP_STYLE_AS_BUILT = "";
    public static final int SHIP_STYLE_BAND_HEIGHT = 1;
    public static final int SHIP_STYLE_BAND_MAX_HEIGHT = 8;
    public static final int SHIP_STYLE_HULL_BANDS = 4;
    public static final String[] SHIP_STYLE_BAND_SUFFIXES = {
            "Bottom", "Band", "Topsides", "Upperworks", "", "", "", "", "", "", "", "", "", "" };
    public static final int SHIP_STYLE_MATERIAL_WARNING = 8;
    public static final String SHIP_STYLE_PATH = "shipstyles";

    // Ship Designs — the pictures a ship flies on its flag and sets on its sails: their size in texels, the
    // blueprint key each is kept under, the texture pack the game's own are baked in, the pack a player's are named
    // in, the folders under the saves a player's are kept and baked in, the alias a design's picture is named with in
    // its pack, and the fixed palette every design is held to: 128 colours packed as RGB, every step of a
    // five-level cube, then three greys between its own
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

    // Ship Design Easel — the brush's sizes in texels and its strength, the swatches to a row, the layers listed, and
    // how long a held movement binding waits to step the cursor again
    public static final int SHIP_DESIGN_BRUSH_SIZE_DEFAULT = 2;
    public static final int SHIP_DESIGN_BRUSH_SIZE_MAX = 24;
    public static final int SHIP_DESIGN_BRUSH_SIZE_MIN = 0;
    public static final float SHIP_DESIGN_BRUSH_STRENGTH = 1f;
    public static final int SHIP_DESIGN_SWATCHES_PER_ROW = 16;

    // Ship Design Easel Text
    public static final String SHIP_DESIGN_NAME_UNNAMED = "Unnamed design - click to name";
    public static final String SHIP_DESIGN_STATUS_DELETED = "Deleted ";
    public static final String SHIP_DESIGN_STATUS_LAYER_ADDED = "Layer added: ";
    public static final String SHIP_DESIGN_STATUS_LAYER_FULL = "A design holds at most " + IMAGE_MAX_LAYERS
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

    // Ship Design Easel Menus — entry points in the order each menu lists them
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

    // Ship Flag — sub-voxels unless named octants: the staff over the tallest mast's head and the flag flying aft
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

    // Ship Textures — every material a ship is built of, with what a block of it weighs in tonnes as it is built
    // into an octant: planking, spars and rope far thinner than the octant they fill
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

    // Shipwright — the drafting table the editor and the game share; its furniture is every furnishing in the game
    public static final float SHIPWRIGHT_BREEZE_WIND = DEFAULT_SEASON_BASE_WIND_SPEED;
    public static final float SHIPWRIGHT_GALE_WIND = DEFAULT_SEASON_BASE_WIND_SPEED * 2.5f;
    public static final String SHIPWRIGHT_FURNISHING_FOLDER = "";
    public static final float SHIPWRIGHT_STABILITY_MAX_DEGREES = 90f;
    public static final float SHIPWRIGHT_STABILITY_STEP_DEGREES = 5f;
    public static final float SHIPWRIGHT_SURVEY_DELAY = 0.35f;
    public static final float SHIPWRIGHT_TENDER_DEGREES = 30f;

    // Shipwright Unlocks — the names recipes unlock the table's options by: shipwright/<tool>/<option>
    public static final String SHIPWRIGHT_UNLOCK_AS_BUILT = "as_built";
    public static final String SHIPWRIGHT_UNLOCK_CAPSTAN = "capstan";
    public static final String SHIPWRIGHT_UNLOCK_CONSOLE = "console";
    public static final String SHIPWRIGHT_UNLOCK_DESIGN = "design";
    public static final String SHIPWRIGHT_UNLOCK_HELM = "helm";
    public static final String SHIPWRIGHT_UNLOCK_MAST = "mast";
    public static final String SHIPWRIGHT_UNLOCK_MIRRORED = "mirrored";
    public static final String SHIPWRIGHT_UNLOCK_ONE_SIDE = "one_side";
    public static final String SHIPWRIGHT_UNLOCK_PREFIX = "shipwright/";

    // Shipwright Options — a sided tool's two options: mirrored either side of the centre line, or one side alone
    public static final int SHIPWRIGHT_OPTION_MIRRORED = 0;
    public static final int SHIPWRIGHT_OPTION_ONE_SIDE = 1;

    // Shipwright Items — the furniture tool's list: the helm, the capstan, the console, the four drives
    // (ShipDrive), then every furnishing table
    public static final int SHIPWRIGHT_ITEM_CAPSTAN = 1;
    public static final int SHIPWRIGHT_ITEM_CONSOLE = 2;
    public static final int SHIPWRIGHT_ITEM_DRIVES = 3;
    public static final int SHIPWRIGHT_ITEM_FURNISHINGS = SHIPWRIGHT_ITEM_DRIVES + 4;
    public static final int SHIPWRIGHT_ITEM_HELM = 0;

    // Shipwright Catalogue — the options of the tab open as tiles in rows under section headings, each picture
    // drawn this much larger than an inventory slot draws it, the fittings pictured from a corner this far out in
    // sub-voxels, every option no item stands for built in a little model this many octants across and a mast this
    // many high
    public static final int SHIPWRIGHT_CATALOGUE_COLUMNS = 8;
    public static final float SHIPWRIGHT_ICON_ZOOM = 1.3f;
    public static final int SHIPWRIGHT_PREVIEW_MAST_OCTANTS = 12;
    public static final int[] SHIPWRIGHT_PREVIEW_BAND_SUB_VOXELS = { 8, 3, 10, 7 };
    public static final int SHIPWRIGHT_PREVIEW_ORIGIN_SUB_VOXELS = 16;
    public static final int SHIPWRIGHT_PREVIEW_SPAN_OCTANTS = 4;

    // Shipwright Cursor — seconds a held movement binding waits before it repeats, then between steps
    public static final float SHIPWRIGHT_CURSOR_REPEAT_DELAY = 0.3f;
    public static final float SHIPWRIGHT_CURSOR_REPEAT_INTERVAL = 0.05f;

    // Shipwright Draft — texture sizes in texels, the sheet's ink in texels a side per octant, the views at their
    // finest in sub-voxels per texel, the water gauge in octants of the sheet's aft margin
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

    // Shipwright Ink — RGBA, drawn over the sheet's paper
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

    // Shipwright Views — RGBA, every material a ship is built of drawn in its own colour, as SHIP_MATERIAL_TEXTURES
    public static final int SHIPWRIGHT_COLOR_CARGO = 0x7A4C9AFF;
    public static final int SHIPWRIGHT_COLOR_DEFAULT = 0x8A8A8AFF;
    public static final int SHIPWRIGHT_COLOR_SAIL_PLAN = 0xC4B48CB0;
    public static final int SHIPWRIGHT_COLOR_SEA = 0x4F86B060;
    public static final int SHIPWRIGHT_COLOR_WATERLINE = 0x2E7BC8FF;
    public static final int[] SHIPWRIGHT_VIEW_COLORS = {
            0x6B4426FF, 0xB38B5AFF, 0x8A5A32FF, 0xC9A36AFF, 0xEDE3CCFF, 0x3A2A1AFF };

    // Shipwright Tabs — the catalogue's four tabs and the sections their options are listed under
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

    // Shipwright Problems — what keeps a ship from being built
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
    public static final String SHIPWRIGHT_PROBLEM_RAILING_WATER = "A railing, half wall or lip in the side must stand above the waterline";
    public static final String SHIPWRIGHT_PROBLEM_SINKS = "Too heavy: the sea would come over her side";
    public static final String SHIPWRIGHT_PROBLEM_STAIRS_BLOCKED = "A stair runs into something already built";
    public static final String SHIPWRIGHT_PROBLEM_STAIRS_FLOOR = "A stair must stand on open floor";
    public static final String SHIPWRIGHT_PROBLEM_STAIRS_HULL = "A stair runs into the hull";
    public static final String SHIPWRIGHT_PROBLEM_STAIRS_NO_FLOOR = "A stair climbs one deck: no floor a deck up to land on";
    public static final String SHIPWRIGHT_PROBLEM_TOO_BLUNT = "Her bow is too blunt to cut the water";
    public static final String SHIPWRIGHT_PROBLEM_TOO_ROUND = "Too round to sail: make her twice as long as broad";
    public static final String SHIPWRIGHT_PROBLEM_TOO_SHORT = "Too short to sail: draw her longer";
    public static final String SHIPWRIGHT_PROBLEM_WAIST_FLOOR = "The waist must be cut through open floor";
    public static final String SHIPWRIGHT_PROBLEM_WALL_FLOOR = "A wall stands on open floor or in the deck's side";
    public static final String SHIPWRIGHT_PROBLEM_WALL_SIDE = "The side is a full wall already";

    // Shipwright Refusals — why a change, a save or a launch was not made
    public static final String SHIPWRIGHT_REFUSAL_CAPSTAN = "Set a capstan down before saving";
    public static final String SHIPWRIGHT_REFUSAL_DECKS_FULL = "No more decks can be laid";
    public static final String SHIPWRIGHT_REFUSAL_CONSOLE = "Motors, fans and an envelope are run from a console";
    public static final String SHIPWRIGHT_REFUSAL_HELM = "Set a helm or a console down before saving";
    public static final String SHIPWRIGHT_REFUSAL_LAST_DECK = "A ship needs at least one deck";
    public static final String SHIPWRIGHT_REFUSAL_LAUNCH = "Save the ship before launching it";
    public static final String SHIPWRIGHT_REFUSAL_NAME = "Name the ship before saving";
    public static final String SHIPWRIGHT_REFUSAL_NAME_TAKEN = "A ship of that name is already kept";
    public static final String SHIPWRIGHT_REFUSAL_TRIANGLES = "Too detailed: over the triangle limit of ";

    // Drafting — the core every drafting table shares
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

    // Shipwright Screen — drawn between the vitality overlay and the menus, the views on cards inside a margin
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

    // Shipwright Menus — entry points in the order each menu lists them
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

    // Appearance
    public static final float DEFAULT_BUILD_FACTOR = 1f;
    public static final float DEFAULT_WEIGHT_RATIO = 0.5f;

    // Item
    public static final String DEFAULT_ITEM_MATERIAL = "items/StandardItemMaterial";
    public static final int ITEM_CLEARANCE_GRID_SPAN = 3;
    public static final String ITEM_DESCRIPTION_NONE = "";
    public static final String ITEM_DISPLAY_NAME_NONE = "";
    public static final String ITEM_NAME_WORD_BOUNDARY_PATTERN = "(?<=[a-z])(?=[A-Z])";
    public static final String ITEM_NAME_WORD_SEPARATOR = " ";
    public static final int ITEM_PLACEMENT_PUSH_LIMIT = SUB_VOXEL_RESOLUTION;
    public static final float ITEM_RAY_EPSILON = 1e-4f;
    public static final int ITEM_ROTATION_COUNT = 4;
    public static final int DEFAULT_ITEM_STACK_SIZE = 1;
    public static final String ITEM_MESH_NONE = "";
    public static final String INVENTORY_ITEM_MATERIAL = "items/InventoryItemMaterial";

    // Painted Items — the field naming the painted mesh an item is drawn with, the name its drawn copy goes by, the
    // layout of that copy (position, normal, UV, tile) and its stride in floats, and each item material's twin that
    // draws it
    public static final String ITEM_PAINTED_FIELD = "painted";
    public static final String ITEM_PAINTED_MESH_PREFIX = "painted/";
    public static final String PAINTED_ITEM_VAO = "util/vao/PaintedItemVAO";
    public static final int PAINTED_ITEM_VERTEX_STRIDE = 9;
    public static final String[][] ITEM_PAINTED_MATERIAL_TWINS = {
            { DEFAULT_ITEM_MATERIAL, "items/StandardPaintedItemMaterial" },
            { EQUIPMENT_ITEM_MATERIAL, "items/EquipmentPaintedItemMaterial" },
            { VEHICLE_ITEM_MATERIAL, "items/VehiclePaintedItemMaterial" },
            { INVENTORY_ITEM_MATERIAL, "items/InventoryPaintedItemMaterial" } };
    public static final String ITEM_TOOL_NONE = "";
    public static final int MAX_ITEM_STACK_SIZE = 512;

    // Worn Items — the field listing the models an item is worn as, the gender a model fitted to every gender names
    // and the gender it stands for, the material a model drawn with the body's names, and how much a model fitted to
    // the wearer's own gender, and to the slot's own side, counts toward being the one worn
    public static final String ITEM_WORN_FIELD = "worn";
    public static final String ITEM_WORN_GENDER_NONE = "";
    public static final short ITEM_WORN_GENDER_ANY = INDEX_NOT_FOUND;
    public static final String ITEM_WORN_MATERIAL_BODY = "";
    public static final int ITEM_WORN_GENDER_FIT = 2;
    public static final int ITEM_WORN_SIDE_FIT = 1;

    // Item Actions
    public static final String ITEM_ACTION_FIRE_NONE = "";
    public static final String ITEM_ACTION_HELD_ANY = "";
    public static final String ITEM_PICK_UP_AS_SELF = "";
    public static final String ITEM_PLANTS_NONE = "";
    public static final int ITEM_NURTURES_NONE = 0;
    public static final String ITEM_SOWS_NONE = "";

    // Tools
    public static final int DEFAULT_TOOL_TIER = 0;
    public static final short TOOL_NONE = 0;

    // Loot — the defaults of every optional table field, the table nothing names, and the salts a draw's rolls, its
    // guaranteed entries, an entry's count and a found container's contents are drawn with
    public static final int DEFAULT_LOOT_COUNT = 1;
    public static final int DEFAULT_LOOT_ROLLS = 1;
    public static final float DEFAULT_LOOT_WEIGHT = 1f;
    public static final long LOOT_CONTAINER_SALT = 0xC4E07A93B1D6582FL;
    public static final long LOOT_COUNT_SALT = 0x2D9B6F14E8A37C05L;
    public static final long LOOT_GUARANTEED_SALT = 0x5E8A1C37F0B4D962L;
    public static final long LOOT_LEVEL_SALT = 0x1F83D9ABFB41BD6BL;
    public static final long LOOT_ROLL_SALT = 0x7F35C2A9064BE1D8L;
    public static final long LOOT_ROLLS_SALT = 0xB81E4D07C6A3925FL;
    public static final String LOOT_TABLE_NAME_NONE = "";
    public static final short LOOT_TABLE_NONE = REGISTRY_RESERVED_ID;

    // Block Pieces
    public static final String BLOCK_ITEM_TEXTURE_NONE = "";
    public static final String BLOCK_PIECE_DESCRIPTION = "A piece of a block, ready to build with.";
    public static final String BLOCK_PIECE_NAME_PREFIX = "block:";
    public static final short BLOCK_PIECE_NONE = -1;
    public static final String BLOCK_PIECE_PART_NAME = "Piece";
    public static final int BLOCK_PIECE_SIZE = 2;
    public static final int BLOCK_PIECE_STACK_SIZE = MAX_ITEM_STACK_SIZE;
    public static final float BLOCK_PIECE_WEIGHT = 0.1f;

    // Content Pieces — what a whole block hands out in place of its own pieces when the content it holds breaks
    // into pieces, named after the content behind a reserved prefix no item file can produce
    public static final String CONTENT_PIECE_DESCRIPTION = "Broken out of the rock that held it.";
    public static final String CONTENT_PIECE_NAME_PREFIX = "content:";

    // Item Categories
    public static final String ITEM_CATEGORY_TITLE_ARMOR = "Armor";
    public static final String ITEM_CATEGORY_TITLE_CLOTHING = "Clothing";
    public static final String ITEM_CATEGORY_TITLE_CONSUMABLE = "Consumables";
    public static final String ITEM_CATEGORY_TITLE_CONTAINER = "Containers";
    public static final String ITEM_CATEGORY_TITLE_FURNITURE = "Furniture";
    public static final String ITEM_CATEGORY_TITLE_JEWELRY = "Jewelry";
    public static final String ITEM_CATEGORY_TITLE_MATERIAL = "Materials";
    public static final String ITEM_CATEGORY_TITLE_MISC = "Miscellaneous";
    public static final String ITEM_CATEGORY_TITLE_TOOL = "Tools";
    public static final String ITEM_CATEGORY_TITLE_WEAPON = "Weapons";

    // Container
    public static final int CONTAINER_MAX_CELLS = 65536;
    public static final float CONTAINER_RAY_EPSILON = 1e-4f;
    public static final String CONTAINER_TEXTURE_NONE = "";

    // Sub-Voxel Model
    public static final int SUB_VOXEL_CELL_COUNT = SUB_VOXEL_RESOLUTION * SUB_VOXEL_RESOLUTION
            * SUB_VOXEL_RESOLUTION;
    public static final int SUB_VOXEL_EMPTY_CELL = 0;
    public static final int SUB_VOXEL_FACE_COUNT = 6;
    public static final int SUB_VOXEL_FACE_NEGATIVE_X = 3;
    public static final int SUB_VOXEL_FACE_NEGATIVE_Y = 5;
    public static final int SUB_VOXEL_FACE_NEGATIVE_Z = 2;
    public static final int SUB_VOXEL_FACE_POSITIVE_X = 1;
    public static final int SUB_VOXEL_FACE_POSITIVE_Y = 4;
    public static final int SUB_VOXEL_FACE_POSITIVE_Z = 0;
    public static final float SUB_VOXEL_IMPORT_EPSILON = 1e-6f;
    public static final float SUB_VOXEL_IMPORT_RAY_Y = 0.0137f;
    public static final float SUB_VOXEL_IMPORT_RAY_Z = 0.0071f;
    public static final int SUB_VOXEL_MAX_PARTS = 255;
    public static final int SUB_VOXEL_MAX_MODEL_BLOCKS = 8;
    public static final String SUB_VOXEL_VAO = "util/vao/SubVoxelVAO";
    public static final int SUB_VOXEL_VERTEX_STRIDE = 5;
    public static final int SUB_VOXEL_TILE_OFFSET = 4;
    public static final int SUB_VOXEL_AXIS_COUNT = 3;
    public static final float SUB_VOXEL_WALL_EDGE_SNAP = 0.25f;
    public static final String[] SUB_VOXEL_WALL_AXIS_KEYS = { "x", "y", "z" };

    // Font
    public static final String FONT_DEFAULT_CHARSET = "ABCDEFGHIJKLMNOPQRSTUVWXYZabcdefghijklmnopqrstuvwxyz0123456789 .,!?:;'\"-+*/\\()[]{}@#$%^&=<>|~`_";
    public static final Color FONT_DEFAULT_COLOR = Color.RED;
    public static final String FONT_DEFAULT_MATERIAL = "fonts/StandardFontMaterial";
    public static final String FONT_DEFAULT_MESH = "fonts/FontMesh";
    public static final String FONT_DEFAULT_NAME = "MontserratAlternates";
    public static final String FONT_DEFAULT_SIZE_PERCENT = "50%";
    public static final String FONT_ELLIPSIS = "...";
    public static final float FONT_FIT_PADDING_X_PIXELS = 6f;
    public static final float FONT_FIT_PADDING_Y_PIXELS = 2f;

    // Tab Strips — the halvings that find the width a row's widest tabs shrink to (StripLayoutUtility)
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
}
