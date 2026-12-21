package editor.bootstrap.cameraplannerpipeline;

public class CameraPlannerSetting {

    /*
     * Every constant the camera planner pipeline owns, the window it runs in included:
     * its manager and branches first, then its runtime context.
     */

    // Camera Planner Manager
    public static final String CAMERA_PLANNER_DEFAULT_NAME = "Camera";
    public static final float CAMERA_PLANNER_DEFAULT_HEIGHT = 16f;
    public static final float CAMERA_PLANNER_DEFAULT_YAW = 0f;
    public static final float CAMERA_PLANNER_DEFAULT_PITCH = -10f;
    public static final String CAMERA_PLANNER_MESSAGE_PLACING = "Placing cameras: click the World Editor with Place";
    public static final String CAMERA_PLANNER_NAME_SEPARATOR = " ";
    public static final String CAMERA_PLANNER_MESSAGE_PREVIEWING = "Previewing the main menu from ";
    public static final String CAMERA_PLANNER_PREVIEW_RANDOM = "a random camera";
    public static final String CAMERA_PLANNER_MESSAGE_EDITING = "Editing ";
    public static final String CAMERA_PLANNER_MESSAGE_RELEASED = "No longer editing a camera";
    public static final String CAMERA_PLANNER_MESSAGE_NOTHING_EDITED = "Select a camera first";
    public static final String CAMERA_PLANNER_MESSAGE_REMOVED = "Removed ";
    public static final float CAMERA_PLANNER_HEIGHT_STEP = 2f;
    public static final float CAMERA_PLANNER_YAW_STEP = 15f;
    public static final float CAMERA_PLANNER_PITCH_STEP = 5f;
    public static final String CAMERA_PLANNER_MESSAGE_MOVED = "Moved";
    public static final String CAMERA_PLANNER_STATUS_SEPARATOR = "  |  ";
    public static final String CAMERA_PLANNER_STATUS_HEIGHT = "Height ";
    public static final String CAMERA_PLANNER_STATUS_YAW = "  Yaw ";
    public static final String CAMERA_PLANNER_STATUS_PITCH = "  Pitch ";
    public static final String CAMERA_PLANNER_STATUS_NOTHING_EDITED =
            "Nothing selected: place a camera on the World Editor, or pick one from the list";
    public static final String CAMERA_PLANNER_STATUS_COLUMN_X = "  X ";
    public static final String CAMERA_PLANNER_STATUS_Z = "  Z ";
    public static final String CAMERA_PLANNER_STATUS_NONE = "No cameras: the main menu looks out over its player";
    public static final String CAMERA_PLANNER_STATUS_COUNT = "Cameras the main menu picks from at random: ";
    public static final String CAMERA_PLANNER_VALUE_FORMAT = "%.1f";

    // Menus
    public static final String MENU_TOOLBAR = "editor/CameraPlanner/Toolbar";
    public static final String TEMPLATE_CAMERA_ROW = "editor/CameraPlanner/camera_planner_camera_row";
    public static final String TEMPLATE_CAMERA_ROW_SELECTED =
            "editor/CameraPlanner/camera_planner_camera_row_selected";
    public static final int ENTRY_STATUS = 0;
    public static final int ENTRY_CAMERAS = 1;
    public static final int ENTRY_COUNT = 2;
    public static final int ENTRY_DESIGN = 3;
    public static final int ENTRY_EDITED = 4;

    // Elements
    public static final String ELEMENT_CAMERA_LABEL = "camera_planner_camera_label";
    public static final String ELEMENT_CAMERA_SWATCH = "camera_planner_camera_swatch";
}
