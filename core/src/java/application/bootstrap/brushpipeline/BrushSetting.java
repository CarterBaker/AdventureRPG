package application.bootstrap.brushpipeline;

public class BrushSetting {

    /*
     * Every constant the brush pipeline owns: the default brush, the brush folder and keys, each field's default and
     * range, the tip shapes and the thumbnail's size and stroke.
     */

    // Brush Builder
    public static final String BRUSH_KEY_DISPLAY_NAME = "display_name";
    public static final String BRUSH_KEY_SHAPE = "shape";

    // Brush Manager
    public static final String BRUSH_DEFAULT = "Basic";

    // Brush Loader
    public static final String BRUSH_PATH = "brushes";

    // Brush Fields
    public static final String BRUSH_KEY_SPACING = "spacing";
    public static final float BRUSH_SPACING_DEFAULT = 0.1f;
    public static final String BRUSH_KEY_HARDNESS = "hardness";
    public static final float BRUSH_HARDNESS_DEFAULT = 1f;
    public static final String BRUSH_KEY_DENSITY = "density";
    public static final float BRUSH_DENSITY_DEFAULT = 1f;
    public static final String BRUSH_KEY_ANGLE = "angle";
    public static final float BRUSH_ANGLE_DEFAULT = 0f;
    public static final float BRUSH_ANGLE_MAX = 180f;
    public static final String BRUSH_KEY_RATIO = "ratio";
    public static final float BRUSH_RATIO_DEFAULT = 1f;
    public static final float BRUSH_FIELD_MIN = 0.05f;

    // Brush Shapes
    public static final String BRUSH_SHAPE_ROUND = "Round";
    public static final String BRUSH_SHAPE_SQUARE = "Square";
    public static final String BRUSH_SHAPE_DIAMOND = "Diamond";

    // Brush Thumbnail Branch
    public static final int BRUSH_THUMBNAIL_WIDTH = 96;
    public static final int BRUSH_THUMBNAIL_HEIGHT = 32;
    public static final float BRUSH_THUMBNAIL_RADIUS = 9f;
    public static final float BRUSH_THUMBNAIL_WAVE = 0.22f;
    public static final float BRUSH_THUMBNAIL_PATH_STEP = 0.25f;
    public static final int BRUSH_THUMBNAIL_SEED = 0x3C6EF372;
}
