package editor.bootstrap.worldeditorpipeline;

import engine.input.Buttons;

public class WorldEditorSetting {

    /*
     * Every constant the world editor pipeline owns, the window it runs in included:
     * its manager and branches first, then its runtime context.
     */

    // World Editor Manager
    public static final String WORLD_EDITOR_MESSAGE_SAVED = "Saved ";
    public static final String WORLD_EDITOR_MESSAGE_SAVE_FAILED = "Could not save ";
    public static final String WORLD_EDITOR_STATUS_NO_BIOME =
            "No biome selected: list the biomes this world paints with in its Biomes field (Worlds tab)";
    public static final String WORLD_EDITOR_MESSAGE_UNKNOWN_COLOR = "No biome paints this color";
    public static final String WORLD_EDITOR_MESSAGE_PICKED = "Picked ";
    public static final String WORLD_EDITOR_MESSAGE_NOTHING_TO_UNDO = "Nothing to undo";
    public static final String WORLD_EDITOR_MESSAGE_NOTHING_TO_REDO = "Nothing to redo";
    public static final String WORLD_EDITOR_MESSAGE_RELOAD_FAILED = "Could not reload ";
    public static final String WORLD_EDITOR_MESSAGE_RELOADED = "Reloaded ";
    public static final String WORLD_EDITOR_MESSAGE_PLACEMENTS_RELOAD_FAILED = "Could not reload placements of ";
    public static final String WORLD_EDITOR_DIRTY_MARKER = "*";
    public static final String WORLD_EDITOR_STATUS_SEPARATOR = "  |  ";
    public static final String TOOL_STATUS_SIZE = "Size ";
    public static final String WORLD_EDITOR_STATUS_X = "X ";
    public static final String WORLD_EDITOR_STATUS_Y = "  Y ";
    public static final String WORLD_EDITOR_STATUS_UNPAINTED = "Unpainted color";

    // World Biome Branch
    public static final String WORLD_EDITOR_KEY_BIOMES = "biomes";
    public static final String WORLD_EDITOR_MESSAGE_BIOME_LIVE = "Biome live: ";
    public static final String WORLD_EDITOR_MESSAGE_BIOME_RETIRED = "Biome retired: ";
    public static final String WORLD_EDITOR_MESSAGE_BIOME_REFUSED = "Biome not applied: ";

    // World Height Branch
    public static final float WORLD_EDITOR_HEIGHT_PERCENT_SCALE = 100f;
    public static final String WORLD_EDITOR_HEIGHT_NEUTRAL = "Neutral";
    public static final String WORLD_EDITOR_HEIGHT_RAISE = "Raise ";
    public static final String WORLD_EDITOR_HEIGHT_LOWER = "Lower ";
    public static final String WORLD_EDITOR_HEIGHT_PERCENT = "%";

    // World Tree Branch
    public static final String WORLD_EDITOR_MESSAGE_TREE_LIVE = "Tree live: ";
    public static final String WORLD_EDITOR_MESSAGE_TREE_REFUSED = "Tree not applied: ";

    // World Placement Branch
    public static final String WORLD_EDITOR_STATUS_NO_PLACEABLE = "Nothing to place";
    public static final String WORLD_EDITOR_MESSAGE_PLACED = "Placed ";
    public static final double WORLD_EDITOR_CLEAR_RADIUS_BLOCKS = 384.0;
    public static final String WORLD_EDITOR_MESSAGE_NOTHING_NEAR = "No placement near the pointer";
    public static final String WORLD_EDITOR_MESSAGE_PLACEMENT_GONE = "The edited placement no longer stands";
    public static final String WORLD_EDITOR_MESSAGE_CLEARED = "Cleared ";
    public static final String WORLD_EDITOR_MESSAGE_CELL_HELD = "This settlement cell already holds ";
    public static final int WORLD_EDITOR_PLACEMENT_REACH_PIXELS = 5;

    // World Selection Branch
    public static final String WORLD_EDITOR_MESSAGE_MOVED = "Moved the selection";
    public static final String WORLD_EDITOR_MESSAGE_NOTHING_SELECTED = "Nothing selected";
    public static final String WORLD_EDITOR_MESSAGE_DELETED = "Deleted ";
    public static final String WORLD_EDITOR_MESSAGE_SELECTED = " selected";

    // World Cube Branch
    public static final String WORLD_EDITOR_KEY_CUBE_ROTATION = "cube_rotation";
    public static final double WORLD_EDITOR_CUBE_DEGREE_STEP = 0.01;

    // World Editor Layer
    public static final String GLOBE_SPACE_LAYER_STARS = "Stars";
    public static final String GLOBE_SPACE_LAYER_SUN = "Sun";
    public static final String GLOBE_SPACE_LAYER_MOON = "Moon";
    public static final String WORLD_EDITOR_LAYER_BIOMES = "Biomes";
    public static final String WORLD_EDITOR_LAYER_HEIGHTS = "Heights";
    public static final String WORLD_EDITOR_LAYER_CUBE = "Cube";
    public static final String GLOBE_SPACE_LAYER_ATMOSPHERE = "Atmosphere";
    public static final String WORLD_EDITOR_LAYER_PLAYERS = "Players";

    // World Editor Mode
    public static final String WORLD_EDITOR_MODE_PAINT = "Paint";
    public static final String WORLD_EDITOR_MODE_SETTLEMENTS = "Settlements";
    public static final String WORLD_EDITOR_MODE_CAMERAS = "Cameras";

    // Meshes
    public static final String MESH_QUAD = "editor/EditorViewportQuad";

    // Materials
    public static final String MATERIAL_IMAGE = "editor/WorldEditorImageMaterial";
    public static final String MATERIAL_HEIGHTS = "editor/WorldEditorHeightMaterial";
    public static final String MATERIAL_BRUSH = "editor/WorldEditorBrushMaterial";
    public static final String MATERIAL_MARKER = "editor/WorldMapMarkerMaterial";
    public static final String MATERIAL_GLOBE = "editor/WorldEditorGlobeMaterial";

    // Uniforms
    public static final String UNIFORM_VIEW_RECT = "u_viewRect";
    public static final String UNIFORM_UV_RECT = "u_uvRect";
    public static final String UNIFORM_TILE_TEXTURE = "u_tileTexture";
    public static final String UNIFORM_OVERLAY_ALPHA = "u_overlayAlpha";
    public static final String UNIFORM_MARKER_CENTER = "u_markerCenter";
    public static final String UNIFORM_MARKER_DIRECTION = "u_markerDirection";
    public static final String UNIFORM_MARKER_SCALE = "u_markerScale";
    public static final String UNIFORM_BRUSH_SHAPE = "u_shape";
    public static final String UNIFORM_BRUSH_RATIO = "u_ratio";
    public static final String UNIFORM_BRUSH_ANGLE = "u_angle";
    public static final String UNIFORM_HEIGHT_TEXTURE = "u_heightTexture";
    public static final String UNIFORM_SHOW_BIOMES = "u_showBiomes";
    public static final String UNIFORM_SHOW_HEIGHTS = "u_showHeights";
    public static final String UNIFORM_FACE_TEXELS = "u_faceTexels";
    public static final String UNIFORM_GLOBE_CAMERA = "u_globeCamera";
    public static final String UNIFORM_GLOBE_FORWARD = "u_globeForward";
    public static final String UNIFORM_GLOBE_RIGHT = "u_globeRight";
    public static final String UNIFORM_GLOBE_UP = "u_globeUp";
    public static final String UNIFORM_BRUSH_FACE = "u_brushFace";
    public static final String UNIFORM_BRUSH_CENTER = "u_brushCenter";
    public static final String UNIFORM_BRUSH_RADIUS = "u_brushRadius";
    public static final String UNIFORM_FOOTPRINT_FACE = "u_footprintFace";
    public static final String UNIFORM_FOOTPRINT_CENTER = "u_footprintCenter";
    public static final String UNIFORM_FOOTPRINT_RADIUS = "u_footprintRadius";
    public static final String UNIFORM_SHOW_BOX = "u_showBox";
    public static final String UNIFORM_BOX_RECT = "u_boxRect";
    public static final String UNIFORM_SHOW_CUBE = "u_showCube";
    public static final String UNIFORM_CUBE_AXIS_X = "u_cubeAxisX";
    public static final String UNIFORM_CUBE_AXIS_Y = "u_cubeAxisY";
    public static final String UNIFORM_CUBE_AXIS_Z = "u_cubeAxisZ";

    // Render Order
    public static final int DEPTH_IMAGE = 0;
    public static final int DEPTH_SPACE = 1;
    public static final int DEPTH_HEIGHTS = 2;
    public static final int DEPTH_BRUSH = 3;
    public static final int DEPTH_MARKERS = 4;

    // Heights
    public static final float HEIGHT_OVERLAY_ALPHA = 0.7f;

    // Markers
    public static final float MARKER_SIZE_PIXELS = 14f;

    // View
    public static final double MIN_IMAGE_PIXELS_PER_SCREEN_PIXEL = 0.03125;
    public static final double MAX_FIT_MULTIPLE = 2.0;
    public static final double ZOOM_STEP = 1.25;

    // Globe
    public static final float GLOBE_RADIUS = 1f;
    public static final float GLOBE_NO_FACE = -1f;

    // Mouse
    public static final int BUTTON_APPLY = Buttons.LEFT;
    public static final int BUTTON_PAN = Buttons.RIGHT;

    // Selection
    public static final float DRAG_PIXELS = 4f;
    public static final float SELECT_REACH_PIXELS = 12f;

    // Shortcuts
    public static final String SHORTCUT_ADD_SELECTION = "WorldEditor/AddSelection";
    public static final String SHORTCUT_SUBTRACT_SELECTION = "WorldEditor/SubtractSelection";
    public static final String SHORTCUT_INVERT_STROKE = "WorldEditor/InvertStroke";

    // Menus
    public static final String MENU_TOOLBAR = "editor/WorldEditor/Toolbar";
    public static final int ENTRY_STATUS = 0;
    public static final int ENTRY_MODE_LABEL = 1;
}
