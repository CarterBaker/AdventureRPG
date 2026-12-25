package editor.bootstrap.stamppipeline;

public class StampSetting {

    /*
     * Every constant the stamp pipeline owns: stamp files, fields and thumbnails, then the Stamps tab's menu system.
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
    public static final String STAMP_FIELD_PART = "part";
    public static final String STAMP_FIELD_BONES = "bones";
    public static final String STAMP_FIELD_NEIGHBOURS = "neighbours";
    public static final String STAMP_FIELD_IK = "ik";
    public static final String STAMP_FIELD_SPRINGS = "springs";
    public static final String STAMP_FIELD_COLLIDERS = "colliders";
    public static final String[] STAMP_RIG_FIELDS = {
            STAMP_FIELD_IK, STAMP_FIELD_SPRINGS, STAMP_FIELD_COLLIDERS };
    public static final String STAMP_FIELD_BONE = "bone";
    public static final String STAMP_FIELD_PARTS = "parts";
    public static final String STAMP_FIELD_OTHER_UVS = "other_uvs";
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

    // Stamps Menu System
    public static final int STAMP_TILES_PER_ROW = 3;
    public static final String STAMP_DETAIL_CATEGORY = "Category: ";
    public static final String STAMP_DETAIL_BONES = "Bones: ";
    public static final String STAMP_DETAIL_FACES = "Faces: ";
    public static final String STAMP_DETAIL_PLUG = "Joins a host at: ";
    public static final String STAMP_DETAIL_ROOT = "Root part: placed at the centre of a blank canvas";
    public static final String STAMP_DETAIL_SOCKETS = "Sockets: ";
    public static final String STAMP_DETAIL_NONE = "No stamp chosen";
    public static final String IMAGE_STAMP_DETAIL_EMPTY = "No pictures: put PNG files in the workspace's Stamps folder";
    public static final String IMAGE_STAMP_DETAIL_SIZE = "Picture: ";
    public static final String IMAGE_STAMP_DETAIL_BY = " x ";
    public static final String STAMP_DETAIL_SOCKET_PREFIX = "Socket: ";
    public static final String STAMP_DETAIL_SEPARATOR = ", ";
    public static final String STAMPS_MENU_STAMPS = "editor/Stamps/Stamps";
    public static final String STAMPS_TEMPLATE_TILE_ROW = "editor/Stamps/stamps_tile_row";
    public static final String STAMPS_TEMPLATE_DETAIL_LINE = "editor/Stamps/stamps_detail_line";
    public static final int STAMPS_ENTRY_TILES = 0;
    public static final int STAMPS_ENTRY_DETAILS = 1;
    public static final String STAMPS_ELEMENT_TILE = "stamps_tile_";
    public static final String STAMPS_ELEMENT_TILE_LABEL = "stamps_tile_label_";
    public static final String STAMPS_ELEMENT_TILE_THUMBNAIL = "stamps_tile_thumbnail_";
    public static final String STAMPS_ELEMENT_DETAIL_LABEL = "stamps_detail_label";
    public static final float STAMPS_TILE_SELECTED_ALPHA = 0.32f;
    public static final float STAMPS_TILE_EMPTY_ALPHA = 0f;
}
