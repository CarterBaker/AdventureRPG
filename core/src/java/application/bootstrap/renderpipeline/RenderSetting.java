package application.bootstrap.renderpipeline;

import engine.root.EngineSetting;

public class RenderSetting {

    /*
     * Every constant the render pipeline owns: FBO files, the draw pipeline, the per-window passes, targets and
     * composite layers, the deferred and SSAO passes, post effects, screenshots, auto focus and photo filters.
     */

    // FBO Builder
    public static final String FBO_KEY_ENTRIES = "fbos";
    public static final String FBO_KEY_NAME = "name";
    public static final String FBO_KEY_SIZING_STRATEGY = "sizingStrategy";
    public static final String FBO_DEFAULT_SIZING_STRATEGY = "WINDOW_RELATIVE";
    public static final String FBO_KEY_WIDTH = "width";
    public static final String FBO_KEY_HEIGHT = "height";
    public static final String FBO_KEY_PREMULTIPLIED_BLEND = "premultipliedBlend";
    public static final String FBO_KEY_PREMULTIPLIED_BLIT = "premultipliedBlit";
    public static final String FBO_KEY_RESOLVE_BLIT = "resolveBlit";
    public static final String FBO_KEY_RESOLUTION_SCALE = "resolutionScale";
    public static final String FBO_KEY_ATTACHMENTS = "attachments";
    public static final String FBO_KEY_ATTACHMENT_TYPE = "type";
    public static final String FBO_KEY_ATTACHMENT_FORMAT = "format";
    public static final String FBO_KEY_ATTACHMENT_NAME = "name";
    public static final String FBO_ATTACHMENT_TYPE_COLOR = "color";
    public static final String FBO_ATTACHMENT_TYPE_DEPTH = "depth";
    public static final String FBO_DEFAULT_COLOR_FORMAT = "RGBA8";
    public static final String FBO_DEFAULT_DEPTH_FORMAT = "DEPTH32F";
    public static final String[] FBO_FORMAT_NAMES = { "RGBA8", "RGBA16F", "RGB16F", "RGB8", "DEPTH32F" };
    public static final int[] FBO_FORMAT_VALUES = { EngineSetting.GL_RGBA8, EngineSetting.GL_RGBA16F,
            EngineSetting.GL_RGB16F, EngineSetting.GL_RGB8, EngineSetting.GL_DEPTH_COMPONENT32F };
    public static final String FBO_KEY_CLEAR_COLOR = "clearColor";

    // Rendering Pipeline
    public static final float BLIT_FULLSCREEN_SENTINEL = -1f;
    public static final String BLIT_PREMULTIPLIED_UNIFORM = "u_premultiplied";
    public static final String BLIT_RESOLVE_UNIFORM = "u_resolve";
    public static final String CAMERA_DATA_UBO = "CameraData";
    public static final int COMPOSITE_UPLOAD_VERSION_UNINITIALIZED = EngineSetting.INDEX_NOT_FOUND;
    public static final String DEFAULT_BLIT_MATERIAL = "util/BlitMaterial";
    public static final String DEFAULT_BLIT_MESH = "util/BlitMesh";
    public static final float DEFAULT_FBO_RESOLUTION_SCALE = 1.0f;
    public static final int MAX_RENDER_CALLS_PER_FRAME = 16384;
    public static final int MAX_RETAINED_CALLS_PER_FRAME = 65536;
    public static final String ORTHO_DATA_UBO = "OrthoData";
    public static final int QUAD_INDEX_COUNT = 6;
    public static final int QUAD_VERTEX_COUNT = 4;
    public static final String SHADER_ALIAS_ALBEDO = "Albedo";
    public static final int TRIANGLE_VERTEX_COUNT = 3;
    public static final int[] SKINNED_INSTANCE_ATTRIBUTE_SIZES = { 4, 4, 4, 4 };
    public static final String UNIFORM_MORPH_TARGETS = "u_morphTargets";
    public static final String UNIFORM_APPEARANCE_BASE = "u_appearanceBase";
    public static final String UNIFORM_MORPH_BASE = "u_morphBase";

    // Camera
    public static final float CHARACTER_PREVIEW_CENTER_HEIGHT = 0.5f;

    // Camera Buffer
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

    // Render System
    public static final int DEPTH_OVER_SKINNED = 1 << 20;
    public static final String UNIFORM_BONE_PALETTE = "u_bonePalette";
    public static final int SCREEN_ORDER_FOREGROUND = 1;

    // FBO Render
    public static final String UNIFORM_SOURCE = "u_source";
    public static final String UNIFORM_DEST_RECT = "u_destRect";
    public static final String UNIFORM_RESOLUTION = "u_resolution";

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

    // Photo Filters
    public static final String PHOTO_FILTER_ENTRIES = "photo_filters";
    public static final String PHOTO_FILTER_PLAIN = "none";
    public static final float[] PHOTO_FILTER_IDENTITY = {
            1f, 0f, 0f, 0f,
            0f, 1f, 0f, 0f,
            0f, 0f, 1f, 0f };
    public static final String PHOTO_FILTER_KEY_NAME = "name";
    public static final String PHOTO_FILTER_KEY_DISPLAY_NAME = "display_name";
    public static final String PHOTO_FILTER_KEY_CONTRAST = "contrast";
    public static final float PHOTO_FILTER_DEFAULT_CONTRAST = 1f;
    public static final String PHOTO_FILTER_KEY_VIGNETTE = "vignette";
    public static final float PHOTO_FILTER_DEFAULT_VIGNETTE = 0f;
    public static final String PHOTO_FILTER_KEY_GRAIN = "grain";
    public static final float PHOTO_FILTER_DEFAULT_GRAIN = 0f;
    public static final String PHOTO_FILTER_KEY_MATRIX = "matrix";

    // Render Manager
    public static final int SCREEN_ORDER_BACKGROUND = 0;

    // FBO Render System
    public static final int FBO_LAYER_STRIDE = 10_000;
    public static final int FBO_STAND_IN_LAYER = 0;

    // Full Screen Passes
    public static final String PASS_SKY = "Sky";
    public static final String PASS_SSAO = "SSAO";
    public static final String PASS_LIGHTING = "Lighting";
    public static final String PASS_WEATHER = "Weather";
    public static final String PASS_PRECIPITATION = "Precipitation";
    public static final String PASS_UNDERWATER = "Underwater";
    public static final String PASS_SQUINT = "Squint";
    public static final String PASS_THERMAL = "Thermal";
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
    public static final String FBO_THERMAL = "ThermalScene";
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
    public static final int LAYER_THERMAL = 8;
    public static final int LAYER_VITALITY = 9;
    public static final int LAYER_UI = 10;
    public static final int LAYER_INVENTORY = 15;

    // Pass Uniforms
    public static final String UNIFORM_SCENE_DEPTH = "u_sceneDepth";
    public static final String UNIFORM_WATER_DEPTH = "u_waterDepth";
    public static final int PASS_DRAW_DEPTH = 0;
    public static final int UNDERWATER_DRAW_DEPTH = -1;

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

    // SSAO System
    public static final int SSAO_NOISE_SIZE = 4;
    public static final String SSAO_DATA_UBO = "SSAOData";
    public static final String UNIFORM_SSAO_NOISE = "u_texNoise";
    public static final String UNIFORM_SSAO_SAMPLES = "u_samples";
    public static final String UNIFORM_SSAO_RADIUS = "u_radius";
    public static final String UNIFORM_SSAO_BIAS = "u_bias";
    public static final int SSAO_KERNEL_SIZE = 64;
    public static final float SSAO_KERNEL_MIN_SCALE = 0.1f;
    public static final float SSAO_RADIUS = 0.3f;
    public static final float SSAO_BIAS = 0.025f;
    public static final float SSAO_SIGNED_SPAN = 2f;
    public static final int SSAO_NOISE_CHANNELS = 3;

    // Post Effects System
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

    // PBO Instance
    public static final int PBO_RING_SIZE = 2;

    // Screenshot System
    public static final String SCREENSHOT_NAME_PREFIX = "Screenshot_";
    public static final String SCREENSHOT_NAME_PATTERN = "yyyy-MM-dd_HH-mm-ss";
    public static final String SCREENSHOT_COPY_SEPARATOR = "_";
    public static final String SCREENSHOT_EXTENSION = ".png";
    public static final int SCREENSHOT_FIRST_COPY = 2;
    public static final String SCREENSHOT_FORMAT = "png";
    public static final String[] UNIFORM_PHOTO_ROWS = { "u_photoRed", "u_photoGreen", "u_photoBlue" };
    public static final String UNIFORM_PHOTO_EXPOSURE = "u_photoExposure";
    public static final String UNIFORM_PHOTO_CONTRAST = "u_photoContrast";
    public static final String UNIFORM_PHOTO_SATURATION = "u_photoSaturation";
    public static final String UNIFORM_PHOTO_VIGNETTE = "u_photoVignette";
    public static final String UNIFORM_PHOTO_GRAIN = "u_photoGrain";
    public static final float GRAIN_TIME_PERIOD = 60f;

    // Auto Focus System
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
}
