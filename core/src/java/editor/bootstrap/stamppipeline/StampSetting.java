package editor.bootstrap.stamppipeline;

public class StampSetting {

    /*
     * Every constant the stamp pipeline owns: stamp files, fields and thumbnails.
     */

    // Stamp Manager
    public static final String STAMP_MESSAGE_REFUSED = "Stamp not applied: ";

    // Stamp Thumbnail Branch
    public static final int STAMP_THUMBNAIL_SIZE = 64;
    public static final float STAMP_THUMBNAIL_MARGIN = 0.08f;
    public static final float STAMP_THUMBNAIL_SHADE_MIN = 0.35f;

    // Stamp Image Branch
    public static final String IMAGE_STAMP_DIRECTORY = "Stamps";

    // Stamp Loader
    public static final String STAMP_PATH = "stamps";

    // Stamp Builder
    public static final String STAMP_FIELD_BONES = "bones";
    public static final String STAMP_FIELD_BONE = "bone";
    public static final String STAMP_FIELD_PARTS = "parts";
    public static final String STAMP_FIELD_PLUG = "plug";
    public static final String STAMP_FIELD_FUR = "fur";
    public static final String STAMP_RIG_PREFIX = "stamp:";
    public static final String STAMP_FIELD_DISPLAY_NAME = "display_name";
    public static final String STAMP_FIELD_CATEGORY = "category";
    public static final String STAMP_FIELD_ANIMATIONS = "animations";
    public static final String STAMP_FIELD_LEFT = "left";
    public static final String STAMP_FIELD_RIGHT = "right";
    public static final String STAMP_FIELD_TRACKS = "tracks";
    public static final String[] STAMP_ANIMATION_GROUPS = { STAMP_FIELD_TRACKS, STAMP_FIELD_LEFT, STAMP_FIELD_RIGHT };
    public static final String STAMP_HOST_BONE = "host";
    public static final String STAMP_FIELD_SOCKETS = "sockets";
    public static final String STAMP_FIELD_NAME = "name";
    public static final String STAMP_FIELD_NORMAL = "normal";
    public static final String STAMP_FIELD_RADIUS = "radius";
    public static final String STAMP_FIELD_POSITION = "position";
    public static final String STAMP_FIELD_SPACING = "spacing";
    public static final String STAMP_FIELD_JITTER = "jitter";
    public static final float STAMP_FUR_JITTER_DEFAULT = 0.25f;

    // Stamp Rig Utility
    public static final String STAMP_RIG_KEY_NAME = "name";
    public static final String STAMP_RIG_KEY_POSITION = "position";
    public static final String STAMP_RIG_KEY_PARENT = "parent";
    public static final String STAMP_RIG_KEY_BONES = "bones";
}
