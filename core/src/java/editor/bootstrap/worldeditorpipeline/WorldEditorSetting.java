package editor.bootstrap.worldeditorpipeline;

import editor.bootstrap.filemenupipeline.filemenu.FileMenuTableStruct;
import editor.bootstrap.filemenupipeline.util.FileMenuAction;
import engine.input.Buttons;

public class WorldEditorSetting {

    /*
     * Every constant the world editor pipeline owns, the window it runs in included: its manager and branches first,
     * then its runtime context.
     */

    // World Planet
    public static final String WORLD_EDITOR_MESSAGE_NO_STAR =
            "List this planet under a star in Universes and restart to see it: ";
    public static final String WORLD_EDITOR_MESSAGE_NOT_SAVED = "Save this planet to see it: ";
    public static final String WORLD_EDITOR_MESSAGE_NO_BIOMES = "Give this planet a biome to see it: ";
    public static final int WORLD_EDITOR_BLANK_FACE_TEXELS = 1024;

    // World Map Pages
    public static final int MAP_ATLAS_PAGES_PER_SIDE = 16;
    public static final int MAP_PAGE_LOADS = 8;
    public static final int MAP_PAGE_RAY_STEP_PIXELS = 48;
    public static final double MAP_PAGE_LEVEL_SPAN = 1.6;

    // World Editor Manager
    public static final String WORLD_EDITOR_HEIGHT_IMAGE_SUFFIX = "_Height";
    public static final String WORLD_EDITOR_STATUS_NO_PLANET = "Pick a planet in the Hierarchy (Planets tab)";
    public static final String WORLD_EDITOR_STATUS_OPENING = "Opening its full map";
    public static final String WORLD_EDITOR_MESSAGE_SAVED = "Saved ";
    public static final String WORLD_EDITOR_MESSAGE_SAVE_FAILED = "Could not save ";
    public static final String WORLD_EDITOR_STATUS_NO_BIOME =
            "No biome selected: list the biomes this planet paints with in its Biomes field (Planets tab)";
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
    public static final String WORLD_EDITOR_MESSAGE_OFF_WORLD = "Those coordinates lie off this world";
    public static final String WORLD_EDITOR_MESSAGE_CELL_HELD = "This settlement cell already holds ";
    public static final int WORLD_EDITOR_PLACEMENT_REACH_PIXELS = 5;

    // World Placement History Branch
    public static final float WORLD_PLACEMENT_HISTORY_REST_SECONDS = 0.5f;
    public static final int WORLD_PLACEMENT_HISTORY_MAX_STEPS = 64;

    // World Selection Branch
    public static final String WORLD_EDITOR_MESSAGE_MOVED = "Moved the selection";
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
    public static final String UNIFORM_PAGE_ATLAS = "u_pageAtlas";
    public static final String UNIFORM_PAGE_TABLE = "u_pageTable";
    public static final String UNIFORM_TOP_LEVEL = "u_topLevel";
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

    // World Editor Context
    public static final FileMenuTableStruct FILE_MENU_WORLD = new FileMenuTableStruct(
            "editor.bootstrap.editormenupipeline.editormenueventsmanager.menus.WorldEditorBranch")
            .with(FileMenuAction.SAVE, "saveImage")
            .with(FileMenuAction.REVERT, "reloadImage")
            .with(FileMenuAction.UNDO, "undo")
            .with(FileMenuAction.REDO, "redo");
    public static final String VIEW_CAMERA_SHARE_WORLD = "world";

    // World Map Menu System
    public static final String WORLD_MAP_STATUS_X = "X ";
    public static final String WORLD_MAP_STATUS_Z = "   Z ";
    public static final String WORLD_MAP_STATUS_SEPARATOR = "   |   ";
    public static final String WORLD_MAP_STATUS_WITHIN = ", ";
    public static final String WORLD_MAP_STATUS_FREE_LAND = "Free land";
    public static final String WORLD_MAP_STATUS_LIFE_FORMAT = ", %.0f%% well off, %.0f%% tax";
    public static final String WORLD_MAP_STATUS_SCALE = "Blocks per pixel ";
    public static final String WORLD_MAP_STATUS_SCALE_FORMAT = "%.3g";
    public static final String WORLD_MAP_STATUS_LATITUDE = "Latitude ";
    public static final String WORLD_MAP_STATUS_LONGITUDE = "   Longitude ";
    public static final String WORLD_MAP_STATUS_DEGREES_FORMAT = "%.2f°";
    public static final String WORLD_MAP_MENU_STATUS = "editor/WorldMap/Status";
    public static final int WORLD_MAP_ENTRY_STATUS = 0;
    public static final String STAR_MAP_STATUS_KILOMETERS_FORMAT = "%,d km";
    public static final String STAR_MAP_STATUS_FROM = " from the ";
    public static final String STAR_MAP_STATUS_IN = " in ";
    public static final String STAR_MAP_STATUS_FROM_PLAYER = " from you";
    public static final int STAR_MAP_STATUS_DIGITS = 3;

    // Star Map Label System
    public static final float STAR_MAP_LABEL_GAP_PIXELS = 4f;
    public static final float STAR_MAP_LABEL_FLOOR_PIXELS = 46f;
    public static final float STAR_MAP_LABEL_WIDTH_PIXELS = 84f;
    public static final float STAR_MAP_LABEL_HEIGHT_PIXELS = 18f;
    public static final int STAR_MAP_ENTRY_LABEL_ACROSS = 0;
    public static final int STAR_MAP_ENTRY_LABEL_UP = 1;
    public static final int STAR_MAP_ENTRY_LABEL_NAME = 2;
    public static final String STAR_MAP_MENU_LABEL = "editor/WorldMap/BodyName";

    // World Map Row System
    public static final String WORLD_MAP_ROWS_TITLE = "View";
    public static final String WORLD_MAP_KEY_FOLLOW = "follow";
    public static final String WORLD_MAP_LABEL_FOLLOW = "Follow Player";
    public static final String WORLD_MAP_FOLLOW_ON = "On";
    public static final String WORLD_MAP_FOLLOW_OFF = "Off";

    // Star Map System
    public static final float STAR_MAP_NEAR_DISTANCE = 0.15f;
    public static final float STAR_MAP_TILT_SLOPE = 0.7f;
    public static final float STAR_MAP_VOYAGE_DISTANCE = 1.2f;
    public static final double STAR_MAP_REACH_UNITS = 3.0;
    public static final double STAR_MAP_LEAST_BODY_PIXELS = 5.0;
    public static final double STAR_MAP_BODY_PIXELS_SPAN = 7.0;
    public static final double STAR_MAP_LEAST_MOON_APART = 1e-9;
    public static final double STAR_MAP_MOON_GAP_PIXELS = 8.0;
    public static final double STAR_MAP_LEAST_STAR_PIXELS = 10.0;
    public static final double STAR_MAP_HEADING_SHARE = 0.01;
    public static final float STAR_MAP_GRAB_PIXELS = 8f;

    // Placement Icon System
    public static final String PLACEMENT_ICON_MESH = "editor/EditorViewportQuad";
    public static final String PLACEMENT_ICON_MATERIAL = "editor/PlacementIconMaterial";
    public static final String PLACEMENT_ICON_UNIFORM_SHAPE = "u_iconShape";
    public static final String PLACEMENT_ICON_UNIFORM_FILL_COLOR = "u_fillColor";
    public static final String PLACEMENT_ICON_UNIFORM_CENTER = "u_markerCenter";
    public static final String PLACEMENT_ICON_UNIFORM_DIRECTION = "u_markerDirection";
    public static final String PLACEMENT_ICON_UNIFORM_SCALE = "u_markerScale";
    public static final float PLACEMENT_ICON_SHAPE_SETTLEMENT = 0f;
    public static final float PLACEMENT_ICON_SHAPE_CONSTRUCT = 1f;
    public static final float PLACEMENT_ICON_SHAPE_CAMERA = 2f;
    public static final float PLACEMENT_ICON_SIZE_PIXELS = 12f;
    public static final float PLACEMENT_ICON_EDITED_SIZE_PIXELS = 16f;
    public static final float[] PLACEMENT_ICON_COLOR_EDITED = { 1f, 0.42f, 0.32f, 1f };

    // Settlement Planner Menu System
    public static final float[] PLACEMENT_ICON_COLOR_SETTLEMENT = { 0.95f, 0.78f, 0.32f, 1f };
    public static final float[] PLACEMENT_ICON_COLOR_CONSTRUCT = { 0.45f, 0.72f, 0.95f, 1f };

    // Camera Planner Menu System
    public static final float[] PLACEMENT_ICON_COLOR_CAMERA = { 0.58f, 0.9f, 0.52f, 1f };

    // Globe Space Render System
    public static final String GLOBE_SPACE_MESH = "editor/EditorViewportQuad";
    public static final String GLOBE_SPACE_MATERIAL = "editor/GlobeSpaceMaterial";
    public static final String GLOBE_SPACE_UNIFORM_VIEW_RECT = "u_viewRect";
    public static final String GLOBE_SPACE_UNIFORM_CAMERA = "u_globeCamera";
    public static final String GLOBE_SPACE_UNIFORM_FORWARD = "u_globeForward";
    public static final String GLOBE_SPACE_UNIFORM_RIGHT = "u_globeRight";
    public static final String GLOBE_SPACE_UNIFORM_UP = "u_globeUp";
    public static final String GLOBE_SPACE_UNIFORM_PIXEL_ANGLE = "u_pixelAngle";
    public static final String GLOBE_SPACE_UNIFORM_SHOW_STARS = "u_showStars";
    public static final String GLOBE_SPACE_UNIFORM_SHOW_SUN = "u_showSun";
    public static final String GLOBE_SPACE_UNIFORM_MOON_COUNT = "u_moonCount";
    public static final String GLOBE_SPACE_UNIFORM_RING_COUNT = "u_ringCount";
    public static final String GLOBE_SPACE_UNIFORM_SHOW_ATMOSPHERE = "u_showAtmosphere";
    public static final String GLOBE_SPACE_UNIFORM_SIDEREAL_TURN = "u_siderealTurn";
    public static final String GLOBE_SPACE_UNIFORM_SUN_DIRECTION = "u_sunDirection";
    public static final String GLOBE_SPACE_UNIFORM_STAR_COLOR = "u_starColor";
    public static final String GLOBE_SPACE_UNIFORM_SUN_RADIUS = "u_sunRadius";
    public static final String GLOBE_SPACE_UNIFORM_MOON_BODIES = "u_moonBodies";
    public static final String GLOBE_SPACE_UNIFORM_MOON_COLORS = "u_moonColors";
    public static final String GLOBE_SPACE_UNIFORM_RING_SPANS = "u_ringSpans";
    public static final String GLOBE_SPACE_UNIFORM_RING_COLORS = "u_ringColors";
    public static final String GLOBE_SPACE_UNIFORM_RAYLEIGH_DEPTH = "u_rayleighDepth";
    public static final String GLOBE_SPACE_UNIFORM_MOON_TEXTURE = "u_moonTexture";
    public static final String GLOBE_SPACE_UNIFORM_RAYLEIGH_HEIGHT = "u_rayleighHeight";
    public static final String GLOBE_SPACE_UNIFORM_MIE_HEIGHT = "u_mieHeight";
    public static final String GLOBE_SPACE_UNIFORM_ATMOSPHERE_HEIGHT = "u_atmosphereHeight";
    public static final double GLOBE_SPACE_SUN_ANGULAR_RADIUS = 0.004652;
    public static final float GLOBE_SPACE_MIE_HEIGHT_SHARE = 0.15f;
    public static final float GLOBE_SPACE_ATMOSPHERE_SCALE_HEIGHTS = 12.5f;

    // Star Map Render System
    public static final String STAR_MAP_MATERIAL = "editor/StarMapMaterial";
    public static final String STAR_MAP_UNIFORM_STAR_BODY = "u_starBody";
    public static final String STAR_MAP_UNIFORM_BODY_COUNT = "u_bodyCount";
    public static final String STAR_MAP_UNIFORM_MIDDLE_BODY = "u_middleBody";
    public static final String STAR_MAP_UNIFORM_BODIES = "u_bodies";
    public static final String STAR_MAP_UNIFORM_TURNS = "u_bodyTurns";
    public static final String STAR_MAP_UNIFORM_PATHS = "u_bodyPaths";
    public static final String STAR_MAP_UNIFORM_RING_SPANS = "u_bodyRingSpans";
    public static final String STAR_MAP_UNIFORM_RING_COLORS = "u_bodyRingColors";
    public static final String STAR_MAP_UNIFORM_GLOBES = "u_spaceGlobes";

    // World Map Render System
    public static final String WORLD_MAP_MESH_QUAD = "editor/EditorViewportQuad";
    public static final String WORLD_MAP_MATERIAL_TILE = "editor/WorldMapTileMaterial";
    public static final String WORLD_MAP_MATERIAL_MARKER = "editor/WorldMapMarkerMaterial";
    public static final String WORLD_MAP_MATERIAL_GLOBE_TILE = "editor/WorldMapGlobeTileMaterial";
    public static final String WORLD_MAP_UNIFORM_VIEW_RECT = "u_viewRect";
    public static final String WORLD_MAP_UNIFORM_UV_RECT = "u_uvRect";
    public static final String WORLD_MAP_UNIFORM_TILE_TEXTURE = "u_tileTexture";
    public static final String WORLD_MAP_UNIFORM_MARKER_CENTER = "u_markerCenter";
    public static final String WORLD_MAP_UNIFORM_MARKER_DIRECTION = "u_markerDirection";
    public static final String WORLD_MAP_UNIFORM_MARKER_SCALE = "u_markerScale";
    public static final String WORLD_MAP_UNIFORM_WORLD_RECT = "u_worldRect";
    public static final String WORLD_MAP_UNIFORM_DAYLIGHT_TEXTURE = "u_daylightTexture";
    public static final String WORLD_MAP_UNIFORM_WEATHER_TEXTURE = "u_weatherTexture";
    public static final String WORLD_MAP_UNIFORM_WEATHER_TABLE = "u_weatherTable";
    public static final String WORLD_MAP_UNIFORM_CLOUD_NOISE = "u_cloudNoise";
    public static final String WORLD_MAP_UNIFORM_WEATHER_TURN = "u_weatherTurn";
    public static final String WORLD_MAP_UNIFORM_SUN_DIRECTION = "u_sunDirection";
    public static final String WORLD_MAP_UNIFORM_SHOW_DAY_NIGHT = "u_showDayNight";
    public static final String WORLD_MAP_UNIFORM_SHOW_WEATHER = "u_showWeather";
    public static final String WORLD_MAP_UNIFORM_SHOW_KINGDOMS = "u_showKingdoms";
    public static final String WORLD_MAP_UNIFORM_PROVINCE_TEXTURE = "u_provinceTexture";
    public static final String WORLD_MAP_UNIFORM_HOLDER_TEXTURE = "u_holderTexture";
    public static final String WORLD_MAP_UNIFORM_FACE = "u_face";
    public static final String WORLD_MAP_UNIFORM_FACE_RECT = "u_faceRect";
    public static final String WORLD_MAP_UNIFORM_GLOBE_CAMERA = "u_globeCamera";
    public static final String WORLD_MAP_UNIFORM_GLOBE_FORWARD = "u_globeForward";
    public static final String WORLD_MAP_UNIFORM_GLOBE_RIGHT = "u_globeRight";
    public static final String WORLD_MAP_UNIFORM_GLOBE_UP = "u_globeUp";
    public static final String WORLD_MAP_UNIFORM_CUBE_AXIS_X = "u_cubeAxisX";
    public static final String WORLD_MAP_UNIFORM_CUBE_AXIS_Y = "u_cubeAxisY";
    public static final String WORLD_MAP_UNIFORM_CUBE_AXIS_Z = "u_cubeAxisZ";
    public static final int WORLD_MAP_DEPTH_TILES = 0;
    public static final int WORLD_MAP_DEPTH_SPACE = 1;
    public static final int WORLD_MAP_DEPTH_PLACEMENTS = 2;
    public static final int WORLD_MAP_DEPTH_MARKER = 3;
    public static final double WORLD_MAP_GLOBE_HEADING_STEP_BLOCKS = 1.0;
    public static final float WORLD_MAP_MARKER_SIZE_PIXELS = 14f;

    // World Map View System
    public static final double WORLD_MAP_DEFAULT_BLOCKS_PER_PIXEL = 4.0;
    public static final double WORLD_MAP_MIN_BLOCKS_PER_PIXEL = 0.125;
    public static final double WORLD_MAP_ZOOM_STEP = 1.25;
    public static final float WORLD_MAP_GLOBE_RADIUS = 1f;
    public static final float STAR_MAP_SURFACE_RADIUS = 1.0e-6f;
    public static final float WORLD_MAP_MARKER_GRAB_RADIUS_PIXELS = 14f;
    public static final int WORLD_MAP_BUTTON_PAN = Buttons.LEFT;
    public static final float WORLD_MAP_CLICK_SLOP_PIXELS = 4f;

    // World Map Layer
    public static final String WORLD_MAP_LAYER_KINGDOMS = "Kingdoms";
    public static final String WORLD_MAP_LAYER_DAY_NIGHT = "Day And Night";
    public static final String WORLD_MAP_LAYER_WEATHER = "Weather";
    public static final String WORLD_MAP_LAYER_PLAYER = "Player";
}
