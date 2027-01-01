package application.bootstrap.shaderpipeline;

import java.util.regex.Pattern;

import application.bootstrap.animationpipeline.AnimationSetting;
import application.bootstrap.bookpipeline.BookSetting;
import application.bootstrap.brushpipeline.BrushSetting;
import application.bootstrap.calendarpipeline.CalendarSetting;
import application.bootstrap.combatpipeline.CombatSetting;
import application.bootstrap.contentpipeline.ContentSetting;
import application.bootstrap.craftingpipeline.CraftingSetting;
import application.bootstrap.dialoguepipeline.DialogueSetting;
import application.bootstrap.entitypipeline.EntitySetting;
import application.bootstrap.furnishingpipeline.FurnishingSetting;
import application.bootstrap.geometrypipeline.GeometrySetting;
import application.bootstrap.imagepipeline.ImageSetting;
import application.bootstrap.itempipeline.ItemSetting;
import application.bootstrap.kingdompipeline.KingdomSetting;
import application.bootstrap.languagepipeline.LanguageSetting;
import application.bootstrap.lightingpipeline.LightingSetting;
import application.bootstrap.lootpipeline.LootSetting;
import application.bootstrap.mappipeline.MapSetting;
import application.bootstrap.menupipeline.MenuSetting;
import application.bootstrap.musicpipeline.MusicSetting;
import application.bootstrap.oceanpipeline.OceanSetting;
import application.bootstrap.physicspipeline.PhysicsSetting;
import application.bootstrap.progressionpipeline.ProgressionSetting;
import application.bootstrap.renderpipeline.RenderSetting;
import application.bootstrap.savepipeline.SaveSetting;
import application.bootstrap.shipwrightpipeline.ShipwrightSetting;
import application.bootstrap.soundpipeline.SoundSetting;
import application.bootstrap.universepipeline.UniverseSetting;
import application.bootstrap.vehiclepipeline.VehicleSetting;
import application.bootstrap.weatherpipeline.WeatherSetting;
import application.bootstrap.worldpipeline.WorldSetting;
import engine.root.EngineSetting;

public class ShaderSetting {

    /*
     * Every constant the shader pipeline owns: shader, UBO, material, sprite and pass files, texture compression,
     * baking and streaming, and the list of Setting classes shader tokens resolve against.
     */

    // Shader Setting Tokens
    public static final Class<?>[] SHADER_TOKEN_SETTING_CLASSES = {
            EngineSetting.class,
            GeometrySetting.class,
            AnimationSetting.class,
            ShaderSetting.class,
            RenderSetting.class,
            ImageSetting.class,
            LightingSetting.class,
            UniverseSetting.class,
            WorldSetting.class,
            OceanSetting.class,
            MapSetting.class,
            FurnishingSetting.class,
            LootSetting.class,
            EntitySetting.class,
            ProgressionSetting.class,
            ItemSetting.class,
            CraftingSetting.class,
            PhysicsSetting.class,
            ContentSetting.class,
            CombatSetting.class,
            CalendarSetting.class,
            WeatherSetting.class,
            BrushSetting.class,
            VehicleSetting.class,
            ShipwrightSetting.class,
            SoundSetting.class,
            MusicSetting.class,
            LanguageSetting.class,
            DialogueSetting.class,
            BookSetting.class,
            SaveSetting.class,
            MenuSetting.class,
            KingdomSetting.class
    };

    // Shader Builder
    public static final String SHADER_KEY_VERT = "vert";
    public static final String SHADER_KEY_FRAG = "frag";
    public static final String SHADER_KEY_TCS = "tcs";
    public static final String SHADER_KEY_TES = "tes";
    public static final String SHADER_GLSL_VERSION_DIRECTIVE = "#version";
    public static final String SHADER_GLSL_INCLUDE_DIRECTIVE = "#include";
    public static final String SHADER_GLSL_DEFINE_DIRECTIVE = "#define ";
    public static final String SHADER_GLSL_SETTING_PREFIX = "ENGINE_";
    public static final String SHADER_GLSL_UNIFORM = "uniform";
    public static final String SHADER_GLSL_STRUCT = "struct";
    public static final String SHADER_GLSL_LAYOUT = "layout";
    public static final String SHADER_GLSL_VERTICES = "vertices";
    public static final String SHADER_GLSL_OUT = "out";
    public static final char SHADER_GLSL_STATEMENT_END = ';';
    public static final char SHADER_GLSL_BLOCK_OPEN = '{';
    public static final char SHADER_GLSL_BLOCK_CLOSE = '}';
    public static final char SHADER_GLSL_ARRAY_OPEN = '[';
    public static final char SHADER_GLSL_ARRAY_CLOSE = ']';
    public static final char SHADER_GLSL_NAME_SEPARATOR = ',';
    public static final char SHADER_GLSL_ASSIGN = '=';
    public static final String SHADER_GLSL_ARRAY_FIRST_ELEMENT = "[0]";
    public static final String SHADER_GLSL_LINE_COMMENT = "//";
    public static final String SHADER_GLSL_BLOCK_COMMENT_OPEN = "/*";
    public static final String SHADER_GLSL_BLOCK_COMMENT_CLOSE = "*/";
    public static final String SHADER_GLSL_LINE_SEPARATOR = "\n";
    public static final String SHADER_GLSL_INCLUDE_SEPARATOR = "\n\n";
    public static final String SHADER_GLSL_QUOTE = "\"";
    public static final String SHADER_GLSL_ANGLE_OPEN = "<";
    public static final String SHADER_GLSL_ANGLE_CLOSE = ">";
    public static final Pattern SHADER_GLSL_UNIFORM_SAMPLE_PATTERN = Pattern.compile(".*\\buniform\\s+\\w+\\s+\\w+.*");
    public static final Pattern SHADER_GLSL_LAYOUT_QUALIFIER_PATTERN = Pattern.compile("\\(.*?\\)");
    public static final Pattern SHADER_GLSL_UNIFORM_KEYWORD_PATTERN = Pattern.compile("\\buniform\\b");
    public static final Pattern SHADER_GLSL_DIRECTIVE_LINE_PATTERN = Pattern.compile(
            "(?m)^\\s*#(?:version|include)\\s+.*$");
    public static final Pattern SHADER_GLSL_BLANK_RUN_PATTERN = Pattern.compile("\n{3,}");
    public static final Pattern SHADER_GLSL_SETTING_TOKEN_PATTERN = Pattern.compile("\\bENGINE_(\\w+)");
    public static final Pattern SHADER_GLSL_DIRECTIVE_PREFIX_PATTERN = Pattern.compile("^\\s*#\\w+\\s*");

    // UBO Builder
    public static final String UBO_KEY_BLOCK_NAME = "blockName";
    public static final String UBO_KEY_BINDING = "binding";
    public static final String UBO_KEY_UNIFORMS = "uniforms";
    public static final String UBO_KEY_UNIFORM_NAME = "name";
    public static final String UBO_KEY_UNIFORM_TYPE = "type";
    public static final String UBO_KEY_UNIFORM_COUNT = "count";
    public static final int STD140_BLOCK_ALIGNMENT = 16;
    public static final int SHADER_UBO_UNSPECIFIED_BINDING = EngineSetting.INDEX_NOT_FOUND;

    // Texture Compression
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
    public static final int TEXTURE_BC4_INTERPOLATED_FIRST = 2;
    public static final int TEXTURE_BC4_INDEX_START_BITS = Byte.SIZE * 2;
    public static final int TEXTURE_BLOCK_LONGS = TEXTURE_BLOCK_BYTES / Long.BYTES;

    // Texture Bake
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
    public static final long TEXTURE_POWER_OF_TWO_ROUNDING = 2L;
    public static final int TEXTURE_MIP_REDUCTION = 2;
    public static final int TEXTURE_MIP_BOX_SHIFT = 2;
    public static final int TEXTURE_MIP_BOX_ROUNDING = 2;
    public static final float SHADER_ALIAS_DEFAULT_ALPHA = 1.0f;
    public static final String SHADER_ALIAS_GROWTH = "Growth";

    // Texture Streaming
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
    public static final float TEXTURE_STREAM_PREFETCH_SECONDS = 1.5f;
    public static final float TEXTURE_STREAM_TIER_DISTANCE_BIAS = 1.5f;
    public static final String TEXTURE_STREAM_THREAD_NAME = EngineSetting.GENERAL_THREAD_NAME;
    public static final int TEXTURE_SHADER_SAMPLER_HEADROOM = 2;
    public static final int TEXTURE_BPTC_CORE_MAJOR = 4;
    public static final int TEXTURE_BPTC_CORE_MINOR = 2;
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
    public static final int TEXTURE_LOOKUP_TOP_TIER = 2;
    public static final int TEXTURE_USER_BOUNDS_MIN_X = 0;
    public static final int TEXTURE_USER_BOUNDS_MIN_Z = 1;
    public static final int TEXTURE_USER_BOUNDS_MAX_X = 2;
    public static final int TEXTURE_USER_BOUNDS_MAX_Z = 3;

    // Material Builder
    public static final String MATERIAL_KEY_SHADER = "shader";
    public static final String MATERIAL_KEY_UBOS = "ubos";
    public static final String MATERIAL_KEY_UNIFORMS = "uniforms";
    public static final String MATERIAL_KEY_UNIFORM_VALUE = "value";

    // Sprite Manager
    public static final String SLICE_DATA_UBO = "SliceData";
    public static final String UNIFORM_SPRITE = "u_sprite";
    public static final String UNIFORM_BORDER = "u_border";
    public static final String UNIFORM_TEX_SIZE = "u_texSize";

    // Sprite Builder
    public static final String SPRITE_KEY_BORDER = "border";
    public static final String SPRITE_KEY_STRETCH = "stretch";
    public static final String SPRITE_KEY_REPEAT = "repeat";
    public static final int SPRITE_BORDER_LEFT = 0;
    public static final int SPRITE_BORDER_BOTTOM = 1;
    public static final int SPRITE_BORDER_RIGHT = 2;
    public static final int SPRITE_BORDER_TOP = 3;
    public static final int SPRITE_BORDER_COUNT = 4;
    public static final String SPRITE_COLOR_UNIFORM = "u_color";
    public static final String SPRITE_DEFAULT_MATERIAL = "sprites/StandardSpriteMaterial";
    public static final String SPRITE_DEFAULT_MESH = "sprites/SpriteMesh";
    public static final String SPRITE_STRETCH_UNIFORM = "u_stretch";

    // Pass Builder
    public static final String PASS_KEY_MATERIAL = "material";
    public static final String PASS_KEY_MESH = "mesh";
    public static final String PASS_DEFAULT_MESH = "util/PlanarPass";
}
