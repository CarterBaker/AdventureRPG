package editor.runtime.worldmap;

import engine.input.Buttons;

public class WorldMapSetting {

    /*
     * Constants used only by WorldMapContext — its viewport mesh and
     * materials and overlay uniforms, zoom limits, the character marker and
     * how near it a press grabs it, mouse binding and status menu. The map
     * itself, its tiles and palette, is the engine's.
     */

    // Meshes
    public static final String MESH_QUAD = "editor/EditorViewportQuad";

    // Materials
    public static final String MATERIAL_TILE = "editor/WorldMapTileMaterial";
    public static final String MATERIAL_MARKER = "editor/WorldMapMarkerMaterial";
    public static final String MATERIAL_GLOBE_TILE = "editor/WorldMapGlobeTileMaterial";

    // Uniforms
    public static final String UNIFORM_VIEW_RECT = "u_viewRect";
    public static final String UNIFORM_UV_RECT = "u_uvRect";
    public static final String UNIFORM_TILE_TEXTURE = "u_tileTexture";
    public static final String UNIFORM_MARKER_CENTER = "u_markerCenter";
    public static final String UNIFORM_MARKER_DIRECTION = "u_markerDirection";
    public static final String UNIFORM_MARKER_SCALE = "u_markerScale";
    public static final String UNIFORM_WORLD_RECT = "u_worldRect";
    public static final String UNIFORM_DAYLIGHT_TEXTURE = "u_daylightTexture";
    public static final String UNIFORM_WEATHER_TEXTURE = "u_weatherTexture";
    public static final String UNIFORM_WEATHER_OFFSET = "u_weatherOffset";
    public static final String UNIFORM_SHOW_DAY_NIGHT = "u_showDayNight";
    public static final String UNIFORM_SHOW_WEATHER = "u_showWeather";
    public static final String UNIFORM_FACE = "u_face";
    public static final String UNIFORM_FACE_RECT = "u_faceRect";
    public static final String UNIFORM_GLOBE_CAMERA = "u_globeCamera";
    public static final String UNIFORM_GLOBE_FORWARD = "u_globeForward";
    public static final String UNIFORM_GLOBE_RIGHT = "u_globeRight";
    public static final String UNIFORM_GLOBE_UP = "u_globeUp";
    public static final String UNIFORM_CUBE_AXIS_X = "u_cubeAxisX";
    public static final String UNIFORM_CUBE_AXIS_Y = "u_cubeAxisY";
    public static final String UNIFORM_CUBE_AXIS_Z = "u_cubeAxisZ";

    // Render Order
    public static final int DEPTH_TILES = 0;
    public static final int DEPTH_SPACE = 1;
    public static final int DEPTH_PLACEMENTS = 2;
    public static final int DEPTH_MARKER = 3;

    // View
    public static final double DEFAULT_BLOCKS_PER_PIXEL = 4.0;
    public static final double MIN_BLOCKS_PER_PIXEL = 0.125;
    public static final double ZOOM_STEP = 1.25;

    // Globe — a globe world is shown on a ball of this radius, the character's facing found a step away
    public static final float GLOBE_RADIUS = 1f;
    public static final double GLOBE_HEADING_STEP_BLOCKS = 1.0;

    // Marker
    public static final float MARKER_SIZE_PIXELS = 14f;
    public static final float MARKER_GRAB_RADIUS_PIXELS = 14f;

    // Mouse
    public static final int BUTTON_PAN = Buttons.LEFT;
    public static final float CLICK_SLOP_PIXELS = 4f;

    // Menus
    public static final String MENU_STATUS = "editor/WorldMap/Status";
    public static final int ENTRY_STATUS = 0;
    public static final int ENTRY_FOLLOW_LABEL = 1;

    // Layers
    public static final String LAYER_DAY_NIGHT = "Day And Night";
    public static final String LAYER_WEATHER = "Weather";
    public static final String LAYER_PLAYER = "Player";
}
