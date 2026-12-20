package application.bootstrap.renderpipeline;

import engine.root.EngineSetting;

public class RenderSetting {

    /*
     * Every constant the render pipeline owns: FBO files, the draw pipeline, post processing, SSAO and photo filters.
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

    // SSAO
    public static final int SSAO_KERNEL_SIZE = 64;
    public static final int SSAO_NOISE_SIZE = 4;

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
}
