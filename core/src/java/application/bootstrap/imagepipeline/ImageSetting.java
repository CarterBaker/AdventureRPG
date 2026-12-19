package application.bootstrap.imagepipeline;

public class ImageSetting {

    /*
     * Every constant the image pipeline owns: images, layers, brushes and their thumbnails.
     */

    // Images And Brushes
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
    public static final float IMAGE_SOBEL_CENTER_WEIGHT = 2f;
    public static final float IMAGE_OCCLUSION_STRENGTH_SCALE = 2f;
    public static final float IMAGE_LAPLACIAN_NEIGHBOURS = 4f;
}
