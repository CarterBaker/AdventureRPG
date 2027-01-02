package application.bootstrap.entitypipeline;

import application.bootstrap.dialoguepipeline.dialogue.DialogueMatter;
import engine.root.EngineSetting;

public class EntitySetting {

    /*
     * Every constant the entity pipeline owns: the rig, appearance and creator values, the player's movement, camera,
     * camera shake, photo camera and placement preview, pathfinding, and the residents' lives, households, places,
     * roaming, days, possessions, sight, speech, repair and combat minds, the player's discoveries and speech bubbles.
     */
    // Behavior Builder
    public static final String BEHAVIOR_KEY_JUMP_DURATION = "jump_duration";
    public static final String BEHAVIOR_KEY_TURN_RESPONSIVENESS = "turn_responsiveness";

    // Feature Builder
    public static final String FEATURE_KEY_SLOT = "slot";
    public static final String FEATURE_KEY_OFFERED = "offered";
    public static final boolean DEFAULT_FEATURE_OFFERED = true;
    public static final String FEATURE_KEY_MESH = "mesh";
    public static final String FEATURE_KEY_VARIANTS = "variants";
    public static final String FEATURE_KEY_MATERIAL = "material";

    // Animation Tree Builder
    public static final String ANIMATION_TREE_KEY_RIG = "rig";
    public static final String ANIMATION_TREE_KEY_LAYERS = "layers";
    public static final String ANIMATION_TREE_KEY_NAME = "name";
    public static final String ANIMATION_TREE_KEY_MODE = "mode";
    public static final String ANIMATION_TREE_KEY_WEIGHT = "weight";
    public static final String ANIMATION_TREE_KEY_BLEND = "blend";
    public static final String ANIMATION_TREE_KEY_NODES = "nodes";
    public static final String ANIMATION_TREE_KEY_MASK = "mask";
    public static final String ANIMATION_TREE_KEY_ACTIONS = "actions";
    public static final String ANIMATION_TREE_KEY_CLIP = "clip";
    public static final String ANIMATION_TREE_KEY_CLIPS = "clips";
    public static final String ANIMATION_TREE_KEY_PARAMETER = "parameter";
    public static final String ANIMATION_TREE_KEY_RATE = "rate";
    public static final String ANIMATION_TREE_KEY_RATE_SCALE = "rate_scale";
    public static final String ANIMATION_TREE_KEY_DELAY = "delay";
    public static final String ANIMATION_TREE_KEY_VALUE = "value";
    public static final String ANIMATION_TREE_KEY_DEFAULT = "default";
    public static final String ANIMATION_TREE_KEY_STATES = "states";
    public static final String ANIMATION_TREE_KEY_TRANSITIONS = "transitions";
    public static final String ANIMATION_TREE_KEY_FROM = "from";
    public static final String ANIMATION_TREE_KEY_TO = "to";

    // Animation State
    public static final float ANIMATION_RATE_SCALE_MIN = 0.35f;
    public static final float ANIMATION_RATE_SCALE_MAX = 1.5f;

    // Hand Grip
    public static final float HAND_GRIP_OPEN = 0f;
    public static final float HAND_GRIP_HOLD = 1f;
    public static final float HAND_GRIP_FIST = 2f;
    public static final float HAND_GRIP_PER_SECOND = 12f;

    // Rig Springs
    public static final float RIG_SPRING_STEP = 1f / 120f;
    public static final int RIG_SPRING_MAX_STEPS = 8;
    public static final float RIG_SPRING_MAX_DELTA = 0.1f;
    public static final float RIG_SPRING_RESET_DISTANCE = 4f;
    public static final float RIG_SPRING_SWING_COSINE = (float) Math.cos(Math.toRadians(75.0));

    // Rig Colliders
    public static final int RIG_COLLIDER_END_FLOATS = 6;
    public static final float RIG_COLLIDER_SEGMENT_SHARE_MIN = 0.25f;

    // Bone Control Builder
    public static final String BONE_CONTROL_KEY_CONTROLS = "controls";
    public static final String BONE_CONTROL_KEY_NAME = "name";
    public static final String BONE_CONTROL_KEY_DRIVES = "drives";
    public static final String BONE_CONTROL_KEY_GROUP = "group";
    public static final String BONE_CONTROL_KEY_SLIDER = "slider";
    public static final String BONE_CONTROL_KEY_INCREASE = "increase";
    public static final String BONE_CONTROL_KEY_KEYS = "keys";

    // Bone Slider Names
    public static final String BONE_SIDE_SUFFIX_LEFT = "_l";
    public static final String BONE_SIDE_SUFFIX_RIGHT = "_r";
    public static final String BONE_SLIDER_NAME_SEPARATOR = "/";

    // Bone Controls
    public static final int BONE_CONTROL_MAX_KEYS = 2;
    public static final int BONE_CONTROL_KEY_FLOATS = 2;
    public static final int BONE_CONTROL_KEY_PLACE = 0;
    public static final int BONE_CONTROL_KEY_SHARE = 1;

    // Bone Control Curves
    public static final int BONE_CONTROL_CURVE_POINTS = 4;
    public static final int BONE_CONTROL_CURVE_PLACES = 0;
    public static final int BONE_CONTROL_CURVE_SHARES = BONE_CONTROL_CURVE_POINTS;
    public static final int BONE_CONTROL_CURVE_TANGENTS = BONE_CONTROL_CURVE_SHARES + BONE_CONTROL_CURVE_POINTS;
    public static final int BONE_CONTROL_CURVE_SLOPES = BONE_CONTROL_CURVE_TANGENTS + BONE_CONTROL_CURVE_POINTS;
    public static final int BONE_CONTROL_CURVE_SCRATCH_FLOATS = BONE_CONTROL_CURVE_SLOPES + BONE_CONTROL_CURVE_POINTS;
    public static final float BONE_CONTROL_CURVE_TANGENT_LIMIT = 3f;
    public static final float BONE_CONTROL_CURVE_TANGENT_LIMIT_SQUARED =
            BONE_CONTROL_CURVE_TANGENT_LIMIT * BONE_CONTROL_CURVE_TANGENT_LIMIT;

    // Species Loader
    public static final String SPECIES_KEY_SPECIES = "species";
    public static final String SPECIES_KEY_NAME = "name";

    // Species Builder
    public static final String SPECIES_KEY_BREATHES = "breathes";
    public static final String SPECIES_KEY_BREATHES_WATER = "breathes_water";
    public static final String SPECIES_KEY_PARTICLE = "particle";
    public static final String SPECIES_KEY_MIN_PRESSURE = "min_pressure";
    public static final String SPECIES_KEY_POISONS = "poisons";
    public static final String SPECIES_KEY_MAX_PRESSURE = "max_pressure";
    public static final String SPECIES_KEY_TEMPERATURE = "temperature";
    public static final String SPECIES_KEY_UNDRESSED = "undressed";
    public static final String SPECIES_KEY_PRESSURE = "pressure";
    public static final String SPECIES_KEY_MIN = "min";
    public static final String SPECIES_KEY_MAX = "max";

    // Race Builder
    public static final String RACE_KEY_GENDERS = "genders";
    public static final String RACE_KEY_EQUIPMENT = "equipment";
    public static final String RACE_KEY_APPEARANCE = "appearance";
    public static final String RACE_KEY_SPECIES = "species";
    public static final String RACE_KEY_LIFE = "life";
    public static final String RACE_KEY_LIFESPAN = "lifespan";
    public static final String RACE_KEY_SPREAD = "spread";
    public static final String RACE_KEY_ADULT = "adult";
    public static final String RACE_KEY_CHILD_SCALE = "child_scale";
    public static final String RACE_KEY_AGE_SHAPE = "age_shape";
    public static final String RACE_KEY_PLAYABLE = "playable";
    public static final String RACE_KEY_MESH = "mesh";
    public static final String RACE_KEY_RIG = "rig";
    public static final String RACE_KEY_MATERIAL = "material";
    public static final String RACE_KEY_ANIMATION_TREE = "animation_tree";
    public static final String RACE_KEY_OVERLAYS = "overlays";
    public static final String RACE_KEY_STYLES = "styles";
    public static final String RACE_KEY_REGION = "region";
    public static final String RACE_KEY_BOX_NAME = "name";
    public static final String RACE_KEY_BOX_LABEL = "label";
    public static final String RACE_KEY_BOX_SLOTS = "slots";
    public static final String RACE_KEY_BOX_HAND = "hand";
    public static final String RACE_KEY_BOX_PACK = "pack";
    public static final String RACE_KEY_BOX_HIDEABLE = "hideable";
    public static final String RACE_KEY_BOX_SIDE = "side";
    public static final String RACE_KEY_BOX_BOARD = "board";
    public static final String RACE_KEY_BOX_ANCHORS = "anchors";
    public static final String RACE_KEY_BONE = "bone";
    public static final String RACE_KEY_POSITION = "position";
    public static final String RACE_KEY_ROTATION = "rotation";
    public static final String RACE_KEY_SIZE = "size";
    public static final String RACE_KEY_HOLD = "hold";
    public static final String RACE_KEY_GRIP = "grip";
    public static final String RACE_KEY_BODY = "body";
    public static final String RACE_KEY_PART_NAME = "name";
    public static final String RACE_KEY_PART_CONTAINER = "container";
    public static final String RACE_KEY_PART_MASS = "mass";
    public static final String RACE_KEY_PART_TOUGHNESS = "toughness";
    public static final String RACE_KEY_PART_CUT = "cut";
    public static final String RACE_KEY_PART_POINTS = "points";
    public static final String RACE_KEY_PART_RADIUS = "radius";
    public static final String RACE_KEY_PART_LIMITS = "limits";
    public static final String RACE_KEY_PART_LIMIT_MIN = "min";
    public static final String RACE_KEY_PART_LIMIT_MAX = "max";
    public static final String RACE_KEY_PART_EQUIPMENT = "equipment";
    public static final String RACE_KEY_X = "x";
    public static final String RACE_KEY_Y = "y";
    public static final String RACE_KEY_Z = "z";
    public static final float RACE_PART_TOUGHNESS_NONE = 0f;
    public static final int BODY_POINT_FLOATS = 4;
    public static final int BODY_POINT_RADIUS = 3;
    public static final int RACE_REGION_FLOATS = 4;
    public static final int RACE_REGION_MIN_U = 0;
    public static final int RACE_REGION_MIN_V = 1;
    public static final int RACE_REGION_MAX_U = 2;
    public static final int RACE_REGION_MAX_V = 3;

    // Appearance Builder
    public static final String APPEARANCE_KEY_HEAD_BONE = "head_bone";
    public static final String APPEARANCE_KEY_BUILD = "build";
    public static final String APPEARANCE_KEY_THIN = "thin";
    public static final String APPEARANCE_KEY_HEAVY = "heavy";
    public static final String APPEARANCE_KEY_LAYERS = "layers";
    public static final String APPEARANCE_KEY_LAYER_COLOR = "color";
    public static final String APPEARANCE_KEY_LAYER_DETAIL = "detail";
    public static final String APPEARANCE_KEY_LAYER_SOURCE = "source";
    public static final String APPEARANCE_KEY_LAYER_BLEND = "blend";
    public static final String APPEARANCE_KEY_LAYER_MASK = "mask";
    public static final String APPEARANCE_KEY_LAYER_CELLS = "cells";
    public static final String APPEARANCE_KEY_LAYER_DENSITY = "density";
    public static final String APPEARANCE_KEY_LAYER_STRENGTH = "strength";
    public static final String APPEARANCE_KEY_LAYER_ADULT = "adult";
    public static final boolean APPEARANCE_ADULT_LAYERS_SHOWN = false;
    public static final String APPEARANCE_KEY_SHADING = "shading";
    public static final String APPEARANCE_KEY_LABEL = "label";
    public static final float APPEARANCE_DETAIL_MIN = 0f;
    public static final float APPEARANCE_DETAIL_MAX = 1f;
    public static final String APPEARANCE_KEY_COLORS = "colors";
    public static final String APPEARANCE_KEY_PALETTES = "palettes";
    public static final String APPEARANCE_KEY_DETAILS = "details";
    public static final String APPEARANCE_KEY_SLIDERS = "sliders";
    public static final String APPEARANCE_KEY_MIN = "min";
    public static final String APPEARANCE_KEY_MAX = "max";
    public static final String APPEARANCE_KEY_DEFAULT = "default";
    public static final String APPEARANCE_KEY_GROUP = "group";
    public static final String APPEARANCE_KEY_PLAYER = "player";
    public static final String APPEARANCE_KEY_PATH_SEPARATOR = ".";
    public static final String APPEARANCE_KEY_SHAPES = "shapes";
    public static final String APPEARANCE_KEY_RANGES = "ranges";
    public static final String APPEARANCE_KEY_FEATURES = "features";
    public static final String APPEARANCE_KEY_FEATURE_VARIANTS = "feature_variants";
    public static final String APPEARANCE_KEY_CREATOR = "creator";
    public static final String APPEARANCE_KEY_NAME = "name";
    public static final String APPEARANCE_KEY_FOCUS = "focus";
    public static final String APPEARANCE_KEY_SIDE = "side";
    public static final String APPEARANCE_KEY_SECTIONS = "sections";
    public static final String APPEARANCE_KEY_OPTIONS = "options";
    public static final String APPEARANCE_KEY_KIND = "kind";
    public static final String APPEARANCE_KEY_BONES = "bones";

    // Appearance
    public static final float APPEARANCE_SHAPE_MIN = -1f;
    public static final float APPEARANCE_SHAPE_MAX = 1f;
    public static final float APPEARANCE_SHAPE_DEFAULT = 0f;
    public static final String APPEARANCE_SHAPE_GROUP_DEFAULT = "face";
    public static final float DEFAULT_BUILD_FACTOR = 1f;
    public static final float DEFAULT_WEIGHT_RATIO = 0.5f;

    // Appearance Features
    public static final String APPEARANCE_FEATURE_NONE = "";

    // Appearance Creator
    public static final String APPEARANCE_PLAYER_COLORS = "colors";
    public static final String APPEARANCE_PLAYER_DETAILS = "details";
    public static final String APPEARANCE_PLAYER_OVERLAYS = "overlays";
    public static final String APPEARANCE_PLAYER_FEATURES = "features";
    public static final String APPEARANCE_CREATOR_SECTION_COLORS = "Colors";
    public static final String APPEARANCE_CREATOR_SECTION_DETAILS = "Details";
    public static final String APPEARANCE_CREATOR_SECTION_OVERLAYS = "Marks";
    public static final String APPEARANCE_CREATOR_SECTION_FEATURES = "Features";
    public static final String APPEARANCE_CREATOR_TAB_BODY = "Body";
    public static final String APPEARANCE_CREATOR_TAB_LOOK = "Look";
    public static final String APPEARANCE_CREATOR_SECTION_BUILD = "Build";
    public static final String APPEARANCE_CREATOR_SECTION_HEAD = "Head Shape";

    // Face Animation
    public static final String FACE_EXPRESSION_BLINK = "blink";
    public static final float FACE_BLINK_INTERVAL_MIN = 2.2f;
    public static final float FACE_BLINK_INTERVAL_MAX = 6.0f;
    public static final float FACE_BLINK_CLOSED_PHASE = 0.5f;
    public static final float FACE_EXPRESSION_FADE = 0.25f;
    public static final long FACE_BLINK_SALT = 0x3B9F5D27A61C48E3L;

    // Appearance Fields
    public static final String APPEARANCE_FIELD_EXPRESSIONS = "expressions";

    // Appearance Bones
    public static final float APPEARANCE_BONE_SCALE_MIN = 0.1f;
    public static final float NPC_SHAPE_VARIATION = 0.18f;

    // Entity Builder
    public static final String ENTITY_KEY_RACE = "race";
    public static final String ENTITY_KEY_WEAPON = "weapon";
    public static final String ENTITY_KEY_SIZE_MIN = "size_min";
    public static final String ENTITY_KEY_X = "x";
    public static final String ENTITY_KEY_Y = "y";
    public static final String ENTITY_KEY_Z = "z";
    public static final String ENTITY_KEY_SIZE_MAX = "size_max";
    public static final String ENTITY_KEY_WEIGHT_MIN = "weight_min";
    public static final String ENTITY_KEY_WEIGHT_MAX = "weight_max";
    public static final String ENTITY_KEY_EYE_LEVEL = "eye_level";
    public static final String ENTITY_KEY_BEHAVIOR = "behavior";
    public static final String ENTITY_KEY_OUTFIT = "outfit";
    public static final int NEW_CHARACTER_PLACE_TRIES = 96;
    public static final double NEW_CHARACTER_SUN_ELEVATION = 0.35;
    public static final float NEW_CHARACTER_HABITABILITY = 0.6f;
    public static final long GEAR_SALT = 0x72BE5D74F27B896FL;

    // Entity Rig And Player
    public static final float BLOCK_PLACEMENT_INTERVAL = 0.1f;

    // Snow Branch
    public static final float SNOW_DIG_HALF_BLOCKS = 0.25f;
    public static final int SNOW_DIG_FLAKES = 22;
    public static final float SNOW_DIG_FLAKE_SPEED = 2.6f;
    public static final float SNOW_GATHER_HALF_BLOCKS = 0.12f;
    public static final float SNOW_GATHER_DEPTH_BLOCKS = 0.125f;
    public static final float SNOW_GATHER_INTERVAL = 0.5f;
    public static final int SNOW_GATHER_FLAKES = 8;
    public static final float SNOW_GATHER_FLAKE_SPEED = 1.4f;

    // Coverage Branch
    public static final int COVERAGE_GATHER_LEVEL = 8;
    public static final int COVERAGE_GATHER_LEVELS_CUT = 6;
    public static final float COVERAGE_GATHER_INTERVAL = 0.6f;
    public static final long COVERAGE_GATHER_SALT = 0x2D94E7B13C5F0A68L;

    // Placement
    public static final float DEFAULT_ENTITY_SIZE = 1f;
    public static final float DEFAULT_ENTITY_WEIGHT = 1f;
    public static final float DEFAULT_EYE_LEVEL = 0.91f;
    public static final float DEFAULT_JUMP_DURATION = 0.5f;
    public static final float DEFAULT_JUMP_HEIGHT = 0.5f;
    public static final float DEFAULT_MOVEMENT_SPEED = 3.3f;
    public static final String DEFAULT_PLAYER_RACE = "HumanoidEntity";
    public static final float DEFAULT_REACH = 1f;
    public static final float DEFAULT_SPRINT_SPEED = 7f;
    public static final float DEFAULT_SWIM_SPEED = 2.4f;
    public static final float DEFAULT_TURN_RESPONSIVENESS = 12f;
    public static final float DEFAULT_WALK_SPEED = 1.4f;

    // Spring Wind
    public static final float RIG_SPRING_WIND_SHARE = 0.5f;
    public static final float RIG_SPRING_GUST_SPEED = 0.37f;
    public static final float RIG_SPRING_GUST_SWELL = 0.91f;
    public static final float RIG_SPRING_GUST_PHASE = 1.3f;
    public static final float RIG_SPRING_GUST_FLOOR = 0.55f;

    // Entity Render
    public static final float TEXTURE_ENTITY_REACH_BLOCKS = 1f;

    // Character Preview
    public static final float CHARACTER_PREVIEW_ZOOM_MARGIN = 0.08f;
    public static final float CHARACTER_PREVIEW_ZOOM_RADIUS_MIN = 0.12f;
    public static final float CHARACTER_PREVIEW_ZOOM_RATE = 4f;
    public static final float CHARACTER_PREVIEW_RETURN_RATE = 3f;
    public static final float CHARACTER_PREVIEW_PITCH_MIN = -0.3f;
    public static final float CHARACTER_PREVIEW_PITCH_MAX = 0.9f;
    public static final float CHARACTER_PREVIEW_SETTLE_ZOOM = 0.02f;
    public static final float CHARACTER_PREVIEW_CLEAR_SHARE_MIN = 0.5f;
    public static final float CHARACTER_PREVIEW_CLEAR_SHARE_OPEN = 0.95f;
    public static final int CHARACTER_PREVIEW_OPEN_TRIES = 15;
    public static final float CHARACTER_PREVIEW_OPEN_STEP_RADIANS = 0.3926991f;
    public static final String UNIFORM_PLAYER_CHUNK_X = "u_playerChunkX";
    public static final String UNIFORM_PLAYER_CHUNK_Z = "u_playerChunkZ";
    public static final String UNIFORM_PLAYER_POSITION = "u_playerPosition";

    // Player Standing
    public static final float PLAYER_TALK_ROOM_NONE = -1f;
    public static final float PLAYER_TALK_PROBE_HEIGHT_BLOCKS = 1f;
    public static final int PLAYER_TALK_SIDES = 8;
    public static final float PLAYER_TALK_DISTANCE_BLOCKS = 1.6f;
    public static final float PLAYER_TALK_SIDE_RADIANS = (float) (2.0 * Math.PI / PLAYER_TALK_SIDES);
    public static final float PLAYER_TALK_PROBE_RADIUS_BLOCKS = 0.45f;
    public static final float PLAYER_TALK_LOOK_SLOPE = -0.35f;

    // Player Camera
    public static final float CAMERA_EYE_BLEND_DISTANCE = 1f;
    public static final float CAMERA_EYE_FORWARD = 0.13f;
    public static final float CAMERA_FIRST_PERSON_BEND_SHARE = 0.45f;
    public static final float CAMERA_FIRST_PERSON_THRESHOLD = 0.1f;
    public static final float CAMERA_FIRST_PERSON_TWIST_SHARE = 0.15f;
    public static final float CAMERA_FOLLOW_HEAD_DISTANCE = 0.35f;
    public static final float CAMERA_FOLLOW_MARGIN = 0.05f;
    public static final float CAMERA_FOLLOW_RELEASE_RATE = 5f;
    public static final float CAMERA_ZOOM_DEFAULT = 4f;
    public static final float CAMERA_ZOOM_MAX = 6f;
    public static final float CAMERA_ZOOM_MIN = 0f;
    public static final float CAMERA_ZOOM_SCROLL_SPEED = 0.75f;
    public static final float CAMERA_ZOOM_SMOOTHING = 10f;
    public static final float CHARACTER_PREVIEW_DISTANCE = 2.1f;
    public static final float CHARACTER_PREVIEW_FOCUS_HEIGHT = 0.55f;
    public static final float CHARACTER_PREVIEW_LATERAL_OFFSET = 0.26f;
    public static final float CHARACTER_PREVIEW_LIFT = 0.2f;

    // Menu View
    public static final float MENU_CAMERA_DEFAULT_HEIGHT = 24f;
    public static final float MENU_CAMERA_DEFAULT_YAW = 0f;
    public static final float MENU_CAMERA_DEFAULT_PITCH = -12f;

    // Camera Shake
    public static final float CAMERA_SHAKE_DECAY = 1.6f;
    public static final float CAMERA_SHAKE_FREQUENCY = 14f;
    public static final float CAMERA_SHAKE_HIT_HEALTH_MIN = 0.01f;
    public static final float CAMERA_SHAKE_HIT_TRAUMA_MIN = 0.4f;
    public static final float CAMERA_SHAKE_HIT_TRAUMA_PER_HEALTH = 2f;
    public static final float CAMERA_SHAKE_LAND_SPEED_MAX = 20f;
    public static final float CAMERA_SHAKE_LAND_SPEED_MIN = 6f;
    public static final float CAMERA_SHAKE_LAND_TRAUMA = 0.8f;
    public static final float CAMERA_SHAKE_MAX_PITCH_DEGREES = 3f;
    public static final float CAMERA_SHAKE_MAX_ROLL_DEGREES = 5f;
    public static final float CAMERA_SHAKE_MAX_YAW_DEGREES = 3f;
    public static final float CAMERA_SHAKE_RECOIL_TRAUMA = 0.45f;
    public static final long CAMERA_SHAKE_SEED_PITCH = 2L;
    public static final long CAMERA_SHAKE_SEED_ROLL = 3L;
    public static final long CAMERA_SHAKE_SEED_YAW = 1L;
    public static final float CAMERA_SHAKE_STAGGER_TRAUMA = 0.65f;
    public static final float CAMERA_SHAKE_TIME_PERIOD = 1000f;

    // Photo Camera
    public static final float PHOTO_CAMERA_REACH_BLOCKS = 12f;

    // Player Buffer
    public static final String PLAYER_POSITION_UBO = "PlayerPositionData";

    // Placement Preview
    public static final String PLACEMENT_PREVIEW_VALID_MATERIAL = "placement/PlacementValidMaterial";
    public static final String PLACEMENT_PREVIEW_REFUSED_MATERIAL = "placement/PlacementRefusedMaterial";
    public static final String PLACEMENT_PREVIEW_BREAK_MATERIAL = "placement/PlacementBreakMaterial";
    public static final String PLACEMENT_PREVIEW_GHOST_VALID_MATERIAL = "placement/PlacementGhostValidMaterial";
    public static final String PLACEMENT_PREVIEW_GHOST_REFUSED_MATERIAL = "placement/PlacementGhostRefusedMaterial";
    public static final int PLACEMENT_PREVIEW_FRAME_THICKNESS = 1;
    public static final float PLACEMENT_PREVIEW_FRAME_GROWTH = 0.02f;
    public static final int PLACEMENT_PREVIEW_RENDER_DEPTH = 0;

    // Pathfinding
    public static final float PATH_CLEARANCE_EPSILON = 0.01f;
    public static final float PATH_CLIMB_COST_PER_LAYER = 0.5f;
    public static final int PATH_CLIMB_LAYERS = EngineSetting.SUB_BLOCK_DIVISIONS;
    public static final float PATH_COLUMN_CENTER = 0.5f;
    public static final float PATH_DIAGONAL_COST = 1.41421356f;
    public static final float PATH_DROP_COST_PER_LAYER = 0.15f;
    public static final int PATH_DROP_LAYERS = 3 * EngineSetting.SUB_BLOCK_DIVISIONS;
    public static final float PATH_FEET_LIFT_BLOCKS = 0.05f;
    public static final int PATH_FLOOR_UNRESOLVED = -2;
    public static final float PATH_GOAL_DRIFT_BLOCKS = 1.5f;
    public static final int PATH_GOAL_LAYER_TOLERANCE = 2 * EngineSetting.SUB_BLOCK_DIVISIONS;
    public static final int PATH_GOAL_RADIUS_BLOCKS = 1;
    public static final float PATH_HEURISTIC_WEIGHT = 1.2f;
    public static final int PATH_JUMP_LAYERS = EngineSetting.SUB_BLOCK_DIVISIONS;
    public static final float PATH_JUMP_REACH_BLOCKS = 1.2f;
    public static final int PATH_LAYER_NONE = -1;
    public static final int PATH_NODE_CAPACITY = 8192;
    public static final int PATH_NODE_LIMIT = 768;
    public static final int PATH_NODE_NONE = -1;
    public static final int PATH_OBSTACLE_CAPACITY = 2048;
    public static final float PATH_REPATH_SECONDS = 0.75f;
    public static final int PATH_SCRAMBLE_LAYERS = 6 * EngineSetting.SUB_BLOCK_DIVISIONS;
    public static final int PATH_SEARCH_HEIGHT_LAYERS = 8 * EngineSetting.SUB_BLOCK_DIVISIONS;
    public static final int PATH_SEARCH_RADIUS_BLOCKS = 24;
    public static final int PATH_SEARCHES_PER_FRAME = 2;
    public static final int PATH_SQUEEZE_RADIUS_BLOCKS = 48;
    public static final float PATH_STEP_OVER_BLOCKS = 0.35f;
    public static final float PATH_STEP_ROUND_BLOCKS = 0.55f;
    public static final float PATH_STRAIGHT_COST = 1f;
    public static final float PATH_STUCK_PROGRESS_BLOCKS = 0.25f;
    public static final float PATH_STUCK_SECONDS = 1.2f;
    public static final int PATH_WAY_NODE_LIMIT = 4096;
    public static final int PATH_WAYPOINT_CAPACITY = 64;
    public static final float PATH_WAYPOINT_REACH_BLOCKS = 0.35f;

    // Living Builder
    public static final String LIVING_KEY_PLACE = "place";
    public static final String LIVING_KEY_WEIGHT = "weight";
    public static final String LIVING_KEY_AGE_MIN = "age_min";
    public static final String LIVING_KEY_AGE_MAX = "age_max";
    public static final String LIVING_KEY_ROAM = "roam";
    public static final String LIVING_KEY_NPC = "npc";
    public static final String LIVING_KEY_SPACING_BLOCKS = "spacing_blocks";
    public static final String LIVING_KEY_DRIFT_BLOCKS = "drift_blocks";
    public static final String LIVING_KEY_SWAY_BLOCKS = "sway_blocks";
    public static final String LIVING_KEY_SWAY_DAYS = "sway_days";
    public static final String LIVING_KEY_WALKS_FROM = "walks_from";
    public static final String LIVING_KEY_WALKS_TO = "walks_to";
    public static final String LIVING_KEY_SCHEDULE = "schedule";
    public static final String LIVING_KEY_TRAITS = "traits";
    public static final String LIVING_KEY_NOT_TRAITS = "not_traits";

    // Roaming
    public static final String LIVING_ROAM_NONE = "";
    public static final float DEFAULT_ROAM_SPACING_BLOCKS = 800f;
    public static final float DEFAULT_ROAM_DRIFT_BLOCKS = 200f;
    public static final float DEFAULT_ROAM_SWAY_BLOCKS = 1500f;
    public static final float DEFAULT_ROAM_SWAY_DAYS = 3f;
    public static final float DEFAULT_ROAM_WALKS_FROM_HOUR = 7f;
    public static final float DEFAULT_ROAM_WALKS_TO_HOUR = 19f;
    public static final int NPC_ROAM_FOUND_CAPACITY = 16;
    public static final int NPC_ROAM_CLOCK_PASSES = 3;
    public static final float NPC_ROAM_CLOCK_SCALE = 1.25f;
    public static final int NPC_ROAM_STREAMS = 2;
    public static final float NPC_ROAM_TURN_YEARS = 40f;
    public static final float NPC_ROAM_TENURE_YEARS = 6f;
    public static final float NPC_ROAM_SLOPE = 0.4f;
    public static final float NPC_ROAM_SECOND_WAVE = 1.7f;
    public static final float NPC_ROAM_FIRST_WEIGHT = 0.6f;
    public static final float NPC_ROAM_SECOND_WEIGHT = 0.4f;
    public static final float NPC_ROAM_PACE_SHARE = 0.8f;
    public static final float NPC_ROAM_SPAWN_BLOCKS = 96f;
    public static final float NPC_ROAM_LEAVE_BLOCKS = 144f;
    public static final int NPC_ROAM_GROUND_BLOCKS = 8;
    public static final int NPC_ROAM_RING_SIDES = 4;
    public static final long NPC_ROAM_JITTER_SALT = 0x2E1B21385C26C926L;
    public static final long NPC_ROAM_PHASE_SALT = 0x4D2C6DFC5AC42AEDL;
    public static final long NPC_ROAM_DRIFT_SALT = 0x53380D139D95B3DFL;
    public static final long NPC_ROAM_AGE_SALT = 0x650A73548BAF63DEL;
    public static final long NPC_ROAM_HARDINESS_SALT = 0x766A0ABB3C77B2A8L;
    public static final int NPC_ROAM_WAVE_FIRST = 0;
    public static final int NPC_ROAM_WAVE_SECOND = 1;
    public static final int NPC_ROAM_WAVE_THIRD = 2;
    public static final int NPC_ROAM_WAVE_FOURTH = 3;

    // Trip Builder
    public static final String TRIP_KEY_TO = "to";
    public static final String TRIP_KEY_WEIGHT = "weight";
    public static final String TRIP_KEY_TOWNS_MAX = "towns_max";
    public static final String TRIP_KEY_NIGHTS_MIN = "nights_min";
    public static final String TRIP_KEY_NIGHTS_MAX = "nights_max";
    public static final String TRIP_KEY_AGE_MIN = "age_min";
    public static final String TRIP_KEY_AGE_MAX = "age_max";
    public static final String TRIP_KEY_SHOP = "shop";
    public static final String TRIP_KEY_ROLES = "roles";
    public static final String TRIP_KEY_PROFESSIONS = "professions";
    public static final String TRIP_KEY_TRAITS = "traits";
    public static final String TRIP_KEY_NOT_TRAITS = "not_traits";
    public static final String TRIP_KEY_LODGINGS = "lodgings";
    public static final String TRIP_KEY_SCHEDULE = "schedule";

    // Trips
    public static final int NPC_ROUTE_TOWNS_MAX = 2;
    public static final int NPC_ROUTE_STREAMS = 2;
    public static final long NPC_ROUTE_SALT = 0x3B7D1E94C86A52F1L;
    public static final int NPC_CROSSING_CACHE_MAX = 64;
    public static final int NPC_TRIP_PERIOD_DAYS = 14;
    public static final int NPC_TRIP_MARGIN_DAYS = 1;
    public static final int NPC_TRIP_LEGS_PER_TOWN = 2;
    public static final int NPC_TRIP_HOMES_PER_FRAME = 8;
    public static final float NPC_TRIP_CHANCE = 0.45f;
    public static final float NPC_TRIP_KIN_BLOCKS = 256f;
    public static final float NPC_TRIP_SET_OUT_DAY_SHARE = 0.25f;
    public static final int NPC_TRIP_SET_OUT_SLOTS = 2;
    public static final float NPC_TRIP_ROAD_DAY_SHARE = 0.5f;
    public static final double NPC_TRIP_ASIDE_BLOCKS = 1.2;
    public static final int NPC_TRIP_FEET_BLOCKS = 3;
    public static final long NPC_TRIP_SALT = 0x51C8E0A37F2B946DL;
    public static final long NPC_TRIP_KIND_SALT = 0x68F3A95B1D74C02EL;
    public static final long NPC_TRIP_STREAM_SALT = 0x7A1946DCE3B58F03L;
    public static final long NPC_TRIP_NIGHTS_SALT = 0x0C5E72F8946AD1B7L;
    public static final long NPC_TRIP_START_SALT = 0x1F8B3D60A2E7C495L;
    public static final long NPC_TRIP_WHO_SALT = 0x24D6917CB05FE83AL;
    public static final long NPC_TRIP_LODGING_SALT = 0x397AC4E15D820B6FL;
    public static final long NPC_TRIP_SET_OUT_SALT = 0x4E03B85F6C91D72AL;

    // Mending
    public static final int NPC_MEND_LEDGER_CACHE_MAX = 32;
    public static final double NPC_MEND_HIRE_FROM_HOUR = 7.0;
    public static final double NPC_MEND_HIRE_TO_HOUR = 7.5;
    public static final double NPC_MEND_COLLECT_FROM_HOUR = 8.0;
    public static final double NPC_MEND_GATHER_FROM_HOUR = 9.0;
    public static final double NPC_MEND_FROM_HOUR = 10.0;
    public static final double NPC_MEND_DONE_HOUR = 19.0;
    public static final int NPC_MEND_LOTS_PER_FRAME = 4;
    public static final int NPC_MEND_HIRE_TRIES = 6;
    public static final float NPC_MEND_FIRST_DRAW = -1f;
    public static final long NPC_MEND_HOME_SALT = 0x4C8D2F61A97B3E05L;
    public static final long NPC_MEND_HAND_SALT = 0x5D9E3072BA8C4F16L;
    public static final int NPC_MEND_SPELL_WINDOWS = 5;
    public static final float NPC_MEND_REACH_BLOCKS = 2f;
    public static final long NPC_MEND_SIDE_SALT = 0x6EAF4183CB9D5027L;
    public static final double NPC_MEND_OUTSIDE_BLOCKS = 4.0;

    // Possession Builder
    public static final String POSSESSION_KEY_LOOT = "loot";
    public static final String POSSESSION_KEY_FILLING = "filling";
    public static final String POSSESSION_KEY_AGE_MIN = "age_min";
    public static final String POSSESSION_KEY_AGE_MAX = "age_max";
    public static final String POSSESSION_KEY_SERVES = "serves";
    public static final String POSSESSION_KEY_CHANCE = "chance";
    public static final String POSSESSION_KEY_LASTS_YEARS = "lasts_years";
    public static final String POSSESSION_KEY_DELAY_DAYS = "delay_days";
    public static final String POSSESSION_KEY_CALLED = "called";
    public static final String POSSESSION_CALLED_NONE = "";
    public static final String POSSESSION_KEY_FURNISHING = "furnishing";
    public static final String POSSESSION_KEY_REST_BLOCKS = "rest_blocks";
    public static final String POSSESSION_KEY_TRAITS = "traits";
    public static final String POSSESSION_KEY_NOT_TRAITS = "not_traits";
    public static final String POSSESSION_KEY_TAGS = "tags";
    public static final String POSSESSION_KEY_ROLES = "roles";

    // Possessions
    public static final int DEFAULT_POSSESSION_SERVES = 1;
    public static final float DEFAULT_POSSESSION_CHANCE = 1f;
    public static final float DEFAULT_POSSESSION_AGE_MAX_YEARS = 200f;
    public static final float POSSESSION_REST_TOP = -1f;
    public static final String[] DEFAULT_POSSESSION_ROLES = { "head", "mate", "elder", "child", "kin" };
    public static final String POSSESSION_TAG_NONE = "";
    public static final float NPC_POSSESSION_LASTS_SPREAD = 0.25f;
    public static final int NPC_POSSESSION_SERIAL_MAX = 4096;
    public static final int NPC_POSSESSION_FLOOR_TRIES = 64;
    public static final long NPC_POSSESSION_CHANCE_SALT = 0x1A2B3C4D5E6F7081L;
    public static final long NPC_POSSESSION_DELAY_SALT = 0x2B3C4D5E6F708192L;
    public static final long NPC_POSSESSION_LASTS_SALT = 0x3C4D5E6F708192A3L;
    public static final long NPC_POSSESSION_AGE_SALT = 0x4D5E6F708192A3B4L;
    public static final long NPC_POSSESSION_ITEM_SALT = 0x5E6F708192A3B4C5L;
    public static final long NPC_POSSESSION_SLOT_SALT = 0x6F708192A3B4C5D6L;
    public static final long NPC_POSSESSION_FLOOR_SALT = 0x708192A3B4C5D6E7L;
    public static final long NPC_POSSESSION_SPIN_SALT = 0x8192A3B4C5D6E7F8L;
    public static final long NPC_POSSESSION_TAKEN_SALT = 0x92A3B4C5D6E7F809L;
    public static final long NPC_POSSESSION_BEARER_SALT = 0xA3B4C5D6E7F8091AL;

    // Activity Builder
    public static final String ACTIVITY_KEY_SAYING = "saying";
    public static final String ACTIVITY_KEY_CLIP = "clip";
    public static final String ACTIVITY_KEY_USES = "uses";
    public static final String ACTIVITY_KEY_PLACE = "place";
    public static final String ACTIVITY_KEY_WANDER = "wander";
    public static final String ACTIVITY_KEY_USE = "use";
    public static final String ACTIVITY_KEY_ASLEEP = "asleep";
    public static final String ACTIVITY_KEY_REPAIR = "repair";
    public static final String ACTIVITY_KEY_MATERIALS = "materials";

    // Schedule Builder
    public static final String SCHEDULE_KEY_BLOCKS = "blocks";
    public static final String SCHEDULE_KEY_DEATHBED = "deathbed";
    public static final String SCHEDULE_KEY_NIGHT_FEAR = "night_fear";
    public static final String SCHEDULE_KEY_ACTIVITY = "activity";
    public static final String SCHEDULE_KEY_DAYS = "days";
    public static final String SCHEDULE_KEY_REPLACES = "replaces";
    public static final String SCHEDULE_KEY_AGE_MAX = "age_max";
    public static final String SCHEDULE_KEY_CHANCE = "chance";
    public static final String SCHEDULE_KEY_FROM = "from";
    public static final String SCHEDULE_KEY_TO = "to";
    public static final String SCHEDULE_KEY_AGE_MIN = "age_min";
    public static final String SCHEDULE_KEY_ACTIVITIES = "activities";
    public static final String SCHEDULE_KEY_ROLES = "roles";
    public static final String SCHEDULE_KEY_WEIGHT = "weight";

    // Days
    public static final String ACTIVITY_CLIP_NONE = "";
    public static final String NPC_SCHEDULE_NONE = "";
    public static final int NPC_ACTIVITY_SLOT_HOURS = 2;
    public static final int NPC_WINDOWS_PER_HOUR = 10;
    public static final float NPC_ACTIVITY_LAG_SECONDS = 90f;
    public static final double NPC_VISIT_REACH_BLOCKS = 96.0;
    public static final float NPC_CHAT_WINDOW_SECONDS = 20f;
    public static final float NPC_GREET_REGARD_SHARE = 1.5f;
    public static final long NPC_ACTIVITY_SALT = 0x5FCB6FAB3AD6FAECL;
    public static final long NPC_ACTIVITY_FEAR_SALT = 0x6C44198C4A475817L;
    public static final long NPC_BED_SALT = 0x7BA0EA2D3C4B7D71L;
    public static final long NPC_WORKPLACE_SALT = 0x8A9B3C3D4E5F6071L;
    public static final long NPC_HAUNT_SALT = 0x9C1E2F3A4B5C6D7EL;
    public static final long NPC_ACTIVITY_LAG_SALT = 0x1D2E3F405162738AL;
    public static final long NPC_WANDER_SALT = 0xA3B4C5D6E7F80912L;
    public static final long NPC_WANDER_DEPART_SALT = 0xA3B4C5D6E7F80913L;
    public static final long NPC_CHAT_START_SALT = 0xB4C5D6E7F8091A2BL;
    public static final long NPC_CHAT_NOTICE_SALT = 0xC5D6E7F8091A2B3CL;
    public static final long NPC_GREET_SALT = 0xD6E7F8091A2B3C4DL;
    public static final long NPC_SPEECH_SALT = 0xE7F8091A2B3C4D5EL;
    public static final long NPC_REPAIR_SEEK_SALT = 0xF8091A2B3C4D5E6FL;
    public static final long NPC_PERCEPTION_SALT = 0x091A2B3C4D5E6F70L;
    public static final long NPC_WINDOW_MIX = 0x9E3779B97F4A7C15L;

    // Resident Animation
    public static final float NPC_ANIMATION_NEAR_BLOCKS = 20f;
    public static final float NPC_ANIMATION_SECONDS_PER_BLOCK = 0.001f;
    public static final float NPC_ANIMATION_SECONDS_MAX = 0.25f;
    public static final float NPC_ANIMATIONS_PER_FRAME = 64f;

    // Resident Classes
    public static final float NPC_CLASS_SECONDS = 2f;
    public static final String NPC_CLASS_DAY = " day";
    public static final String NPC_CLASS_DAYS = " days";
    public static final String NPC_CLASS_LESSONS_AND = " and from ";
    public static final String NPC_CLASS_LESSONS_TO = " to ";

    // Resident Spots
    public static final int NPC_SPOT_NONE = -1;
    public static final int NPC_SPOT_CACHE_MAX = 256;
    public static final int NPC_SPOT_OUTSIDE_BLOCKS = 3;
    public static final float NPC_SPOT_LONER_REACH_BLOCKS = 32f;
    public static final float NPC_SPOT_LONER_STAND_BLOCKS = 1f;
    public static final int NPC_SPOT_ORDER_LONER = 0;
    public static final int NPC_SPOT_ORDER_SEATED = 1;
    public static final int NPC_SPOT_ORDER_BESIDE = 2;
    public static final int NPC_SPOT_ORDER_STANDING = 3;
    public static final int NPC_SPOT_ORDER_WANDERING = 4;

    // Resident Journeys
    public static final int NPC_JOURNEY_POINT_STRIDE = 4;
    public static final int NPC_JOURNEY_POINT_BLOCKS = 3;
    public static final float NPC_JOURNEY_RISE_SPAN = 0.5f;
    public static final int NPC_JOURNEY_POST_REACH_BLOCKS = 10;
    public static final float NPC_JOURNEY_STRETCH_MIN_BLOCKS = 4f;
    public static final float NPC_JOURNEY_BEND_SCALE = 1.5f;
    public static final float NPC_JOURNEY_SPARE_SECONDS = 20f;
    public static final float NPC_JOURNEY_HURRY_SCALE = 1.6f;
    public static final double NPC_JOURNEY_CLOCK_JUMP_SECONDS = 10.0;
    public static final double NPC_JOURNEY_RETRY_SECONDS = 1.0;
    public static final float NPC_JOURNEY_STRAY_BLOCKS = 0.6f;
    public static final float NPC_JOURNEY_STILL_BLOCKS = 0.001f;
    public static final float NPC_JOURNEY_JOG_SPEED = 2.2f;
    public static final float NPC_JOURNEY_FLOOR_WEIGHT = 4f;
    public static final long NPC_JOURNEY_FACING_SALT = 0x2E3F405162738A9BL;
    public static final long NPC_JOURNEY_SPREAD_SALT = 0x3F405162738A9BACL;

    // Resident Doors
    public static final float NPC_DOOR_REACH_BLOCKS = 1.2f;
    public static final float NPC_DOOR_OPEN_SECONDS = 2f;
    public static final float NPC_DOOR_PLAYER_BLOCKS = 1.5f;

    // Npc Builder
    public static final String NPC_KEY_ENTITY = "entity";
    public static final String NPC_KEY_LOOT = "loot";
    public static final String NPC_KEY_WANDER_BLOCKS = "wander_blocks";
    public static final String NPC_KEY_PROFESSION = "profession";
    public static final String NPC_KEY_LEVEL_MIN = "level_min";
    public static final String NPC_KEY_LEVEL_MAX = "level_max";
    public static final String NPC_KEY_TRAITS = "traits";
    public static final String NPC_KEY_TRAIT_POOL = "trait_pool";
    public static final String NPC_KEY_TRAIT_DRAWS = "trait_draws";
    public static final String NPC_KEY_POSSESSIONS = "possessions";
    public static final String NPC_KEY_SHOP = "shop";
    public static final String NPC_KEY_GRANTS = "grants";
    public static final String NPC_KEY_RULES = "rules";
    public static final int NPC_RULING_NONE = 0;
    public static final String NPC_KEY_CROWNED = "crowned";
    public static final String NPC_KEY_WEARS_ARMS = "wears_arms";
    public static final String NPC_KEY_SLAIN_UNSEEN = "slain_unseen";
    public static final String NPC_KEY_SIGHT_BLOCKS = "sight_blocks";
    public static final String NPC_KEY_LEASH_BLOCKS = "leash_blocks";
    public static final String NPC_KEY_HOSTILITY = "hostility";
    public static final String NPC_KEY_FLEE_HEALTH = "flee_health";
    public static final String NPC_KEY_DEFENDS = "defends";
    public static final String NPC_KEY_LAWLESS = "lawless";
    public static final String NPC_KEY_REACTION_SECONDS = "reaction_seconds";
    public static final String NPC_KEY_GUARD_CHANCE = "guard_chance";
    public static final String NPC_KEY_AGGRESSION = "aggression";
    public static final String NPC_KEY_COMBO_CHANCE = "combo_chance";
    public static final String NPC_KEY_FEINT_CHANCE = "feint_chance";
    public static final String NPC_KEY_BONDS = "bonds";
    public static final String NPC_KEY_BLOCKS = "blocks";
    public static final String NPC_KEY_CHANCE = "chance";
    public static final String NPC_KEY_NPC = "npc";
    public static final String NPC_KEY_RELATION = "relation";
    public static final String NPC_KEY_SCHEDULE = "schedule";
    public static final String NPC_KEY_WORKPLACES = "workplaces";
    public static final String NPC_KEY_MENDS = "mends";
    public static final String NPC_KEY_GEAR = "gear";

    // Residents
    public static final float DEFAULT_NPC_BOND_BLOCKS = 32f;
    public static final float DEFAULT_NPC_BOND_CHANCE = 1f;
    public static final int DEFAULT_NPC_TRAIT_DRAWS = 0;
    public static final float DEFAULT_NPC_WANDER_BLOCKS = 4f;
    public static final String NPC_DEFAULT_PROFESSION = "villager";
    public static final long NPC_GENDER_SALT = 0x5BE0CD19137E2179L;
    public static final long NPC_LEVEL_SALT = 0x428A2F98D728AE22L;
    public static final long NPC_LOOT_SALT = 0x80DEB1FE3B1696B1L;
    public static final long NPC_BOND_SALT = 0x9BDC06A725C71235L;
    public static final float NPC_ARRIVE_DISTANCE_BLOCKS = 0.5f;
    public static final float NPC_EARSHOT_BLOCKS = 12f;
    public static final float NPC_OVERHEAR_SHARE = 0.5f;
    public static final int NPC_RENDER_CHUNK_RADIUS = 8;
    public static final float NPC_INDOOR_SIGHT_BLOCKS = 32f;
    public static final float NPC_SIGHT_MARGIN_BLOCKS = 3f;
    public static final int NPC_TABLE_CAPACITY = 64;
    public static final int NPC_TABLE_GROWTH_FACTOR = 2;
    public static final long NPC_BLOCK_CHUNK_NONE = Long.MIN_VALUE;
    public static final int NPC_TABLE_SLOT_NONE = -1;
    public static final int NPC_PLACE_TABLE_INDEX_NONE = -1;
    public static final int NPC_PLACE_TABLE_INDEX_UNRESOLVED = -2;
    public static final int NPC_TENURE_HEIR_NONE = -1;
    public static final int NPC_LEDGER_HOLDER_NONE = -1;

    // Resident Lives
    public static final long NPC_BLOODLINE_SEED = 14L;
    public static final float DEFAULT_RACE_LIFESPAN_YEARS = 70f;
    public static final float DEFAULT_RACE_LIFESPAN_SPREAD_YEARS = 10f;
    public static final float DEFAULT_RACE_ADULT_YEARS = 16f;
    public static final float NPC_LINEAGE_CHILD_CHANCE = 0.65f;
    public static final float NPC_NEWCOMER_AGE_SPAN_YEARS = 30f;
    public static final float NPC_LIFE_LEFT_MIN_YEARS = 2f;
    public static final int NPC_STAND_IN_MAX = 64;
    public static final float NPC_SHAPE_INHERIT_SHARE = 0.6f;
    public static final float NPC_COLOR_INHERIT_CHANCE = 0.5f;
    public static final float NPC_LIFE_CHECK_SECONDS = 5f;
    public static final int NPC_PLACES_LOOKED_AT_PER_FRAME = 64;
    public static final int NPC_PLACES_PEOPLED_PER_FRAME = 2;
    public static final int NPC_PLACES_STOOD_PER_FRAME = 2;
    public static final float NPC_LIFE_UNSEEN_BLOCKS = 48f;
    public static final long NPC_LIFESPAN_SALT = 0x59F111F1B605D019L;
    public static final long NPC_AGE_SALT = 0x923F82A4AF194F9BL;
    public static final long NPC_LINEAGE_SALT = 0xAB1C5ED5DA6D8118L;
    public static final long NPC_STAND_IN_SALT = 0x3E1D7A5C9B2F4806L;
    public static final long NPC_LOOKS_SALT = 0xD807AA98A3030242L;
    public static final long NPC_INHERIT_SALT = 0x12835B0145706FBEL;
    public static final long NPC_PARENT_PICK_SALT = 0x243185BE4EE4B28CL;
    public static final long NPC_SHAPE_SALT = 0x550C7DC3D5FFB4E2L;
    public static final float NPC_PARENT_PICK_SHARE = 0.5f;
    public static final float DEFAULT_RACE_CHILD_SCALE = 0.35f;
    public static final String RACE_AGE_SHAPE_NONE = "";
    public static final long NPC_SIZE_SALT = 0x550C7DC3D5FFB4E2L;
    public static final long NPC_WEIGHT_SALT = 0x72BE5D74F27B8960L;
    public static final int NPC_PARENT_COUNT = 2;

    // Tenures
    public static final float NPC_TENURE_PAST_ADULT_YEARS = 12f;
    public static final float NPC_TENURE_JITTER_SHARE = 0.3f;
    public static final float NPC_TENURE_TAKEOVER_SPAN_YEARS = 14f;
    public static final int NPC_INHERIT_ERA_TENURES = 8;
    public static final int NPC_TENURE_CACHE_MAX = 16384;
    public static final long NPC_TENURE_PHASE_SALT = 0x1F83D9ABFB41BD6BL;
    public static final long NPC_TENURE_JITTER_SALT = 0x27B70A8546D22FFCL;

    // Households
    public static final int NPC_HOUSEHOLD_MAX = 16;
    public static final int NPC_HOUSEHOLD_FAMILY_KEEPER_SLOT = 0;
    public static final int NPC_HOUSEHOLD_FAMILY_MATE_SLOT = 1;
    public static final int NPC_HOUSEHOLD_FAMILY_CHILD_SLOT = 2;
    public static final float NPC_HOUSEHOLD_MATE_CHANCE = 0.85f;
    public static final float NPC_HOUSEHOLD_AGE_GAP_YEARS = 6f;
    public static final float NPC_HOUSEHOLD_UNION_SPAN_YEARS = 10f;
    public static final float[] NPC_HOUSEHOLD_CHILD_WEIGHTS = {1f, 2f, 3f, 3f, 2f, 1f, 0.5f};
    public static final float NPC_HOUSEHOLD_FIRST_CHILD_YEARS = 1f;
    public static final float NPC_HOUSEHOLD_CHILD_SPACING_YEARS = 2f;
    public static final float NPC_HOUSEHOLD_BEARING_YEARS = 26f;
    public static final float NPC_HOUSEHOLD_LEAVE_SPAN_YEARS = 10f;
    public static final float NPC_HOUSEHOLD_HEIR_CHANCE = 0.8f;
    public static final String NPC_RELATION_MATE = "mate";
    public static final String NPC_RELATION_PARENT = "parent";
    public static final String NPC_RELATION_SIBLING = "sibling";
    public static final String NPC_CALLED_STUDENT = "Student";
    public static final String NPC_CALLED_YOUNG = "Child";
    public static final long NPC_HOUSEHOLD_FLOOR_SALT = 0x2DE92C6F592B0275L;
    public static final long NPC_HOUSEHOLD_MATE_SALT = 0x4A7484AA6EA6E483L;
    public static final long NPC_HOUSEHOLD_AGE_GAP_SALT = 0x5CB0A9DCBD41FBD4L;
    public static final long NPC_HOUSEHOLD_UNION_SALT = 0x76F988DA831153B5L;
    public static final long NPC_HOUSEHOLD_CHILDREN_SALT = 0x983E5152EE66DFABL;
    public static final long NPC_HOUSEHOLD_BIRTH_SALT = 0xA831C66D2DB43210L;
    public static final long NPC_HOUSEHOLD_LEAVE_SALT = 0xB00327C898FB213FL;
    public static final long NPC_HOUSEHOLD_HEIR_SALT = 0xBF597FC7BEEF0EE4L;

    // Npc Keeper Branch
    public static final long NPC_KEEPER_SHOP_SALT = 0x4A7484AA6EA6E483L;
    public static final float NPC_KEEPER_REACH_BLOCKS = 1.8f;
    public static final float NPC_KEEPER_WATCH_SECONDS = 5f;
    public static final float NPC_KEEPER_WATCH_SHARE = 0.55f;
    public static final long NPC_KEEPER_WATCH_SALT = 0x3C6EF372FE94F82BL;

    // Npc Warden Branch
    public static final float NPC_WARD_REACH_BLOCKS = 2.4f;
    public static final float NPC_WARD_LOSE_BLOCKS = 32f;
    public static final float NPC_WARD_PATIENCE_SECONDS = 25f;
    public static final float NPC_WARD_LEAVE_SECONDS = 12f;
    public static final float NPC_WARD_REST_SECONDS = 1.5f;

    // Npc Outlaw Branch
    public static final double NPC_OUTLAW_CELL_BLOCKS = 512.0;
    public static final double NPC_OUTLAW_DAYS = 4.0;
    public static final double NPC_OUTLAW_REACH_BLOCKS = 3000.0;
    public static final float NPC_OUTLAW_SHARE = 0.35f;
    public static final long NPC_OUTLAW_SALT = 0x923F82A4AF194F9BL;
    public static final int NPC_OUTLAW_SILVER = 60;
    public static final int NPC_OUTLAW_LEVEL_SILVER = 22;

    // Npc Encounter Branch
    public static final float NPC_ENCOUNTER_CHECK_SECONDS = 1.5f;
    public static final float NPC_ENCOUNTER_SIGHT_BLOCKS = 24f;
    public static final float NPC_ENCOUNTER_REACH_BLOCKS = 2.4f;
    public static final float NPC_ENCOUNTER_LOSE_BLOCKS = 32f;

    // Npc Witness Branch
    public static final String NPC_HUSH_COAXING_TRADE = "diplomacy";
    public static final String NPC_HUSH_MENACING_TRADE = "intimidation";
    public static final float NPC_WITNESS_SIGHT_BLOCKS = 24f;
    public static final float NPC_WITNESS_CRY_BLOCKS = 12f;
    public static final float NPC_REPORT_CORNER_SECONDS = 9f;
    public static final float NPC_REPORT_BOLT_SECONDS = 6f;
    public static final float NPC_REPORT_START_SECONDS = 1.5f;
    public static final float NPC_REPORT_SEARCH_SECONDS = 2f;
    public static final float NPC_REPORT_UNSEEN_SECONDS = 25f;
    public static final float NPC_REPORT_PRESSED_BLOCKS = 32f;
    public static final float NPC_REPORT_CAUGHT_BLOCKS = 2.4f;
    public static final float NPC_REPORT_REACH_BLOCKS = 96f;
    public static final float NPC_REPORT_SHUN_BLOCKS = 6f;
    public static final float NPC_REPORT_KEEPER_SHARE = 0.25f;
    public static final float NPC_REPORT_TELL_BLOCKS = 2f;
    public static final long NPC_HUSH_BRIBE_SALT = 0x1F83D9ABFB41BD6BL;
    public static final long NPC_HUSH_FEAR_SALT = 0x5BE0CD19137E2179L;
    public static final long NPC_HUSH_BREAK_SALT = 0x9B05688C2B3E6C1FL;
    public static final float NPC_HUSH_BREAK_CHANCE = 0.4f;
    public static final float NPC_HUSH_BREAK_DAYS_MIN = 0.5f;
    public static final float NPC_HUSH_BREAK_DAYS_SPAN = 4f;
    public static final int NPC_HUSH_SILVER_BASE = 40;
    public static final int NPC_HUSH_SILVER_PER_LEVEL = 12;
    public static final float NPC_HUSH_GREED_BASE = 0.4f;
    public static final float NPC_HUSH_SKILL_SHARE = 0.45f;
    public static final float NPC_HUSH_REGARD_SHARE = 0.3f;
    public static final float NPC_HUSH_FEAR_BASE = 0.45f;
    public static final float NPC_HUSH_FEAR_PER_LEVEL = 0.03f;
    public static final float NPC_HUSH_FEAR_TIMID_SHARE = 0.4f;

    // Npc Inquest Branch
    public static final float NPC_INQUEST_SIGHT_BLOCKS = 16f;
    public static final double NPC_INQUEST_LEFT_DAYS = 1.0;
    public static final double NPC_INQUEST_FRESH_DAYS = 0.04;
    public static final float NPC_INQUEST_CRY_BLOCKS = 20f;
    public static final float NPC_INQUEST_GIVE_UP_SECONDS = 120f;
    public static final float NPC_INQUEST_REACH_BLOCKS = 1.8f;
    public static final float NPC_INQUEST_EXAMINE_SECONDS = 7f;
    public static final float NPC_INQUEST_SUSPECT_BLOCKS = 40f;
    public static final double NPC_INQUEST_CLEAR_DAYS = 0.2;
    public static final float NPC_INQUEST_CHECK_SECONDS = 5f;
    public static final double NPC_INQUEST_STUMBLE_DAYS_MIN = 1.0;
    public static final double NPC_INQUEST_STUMBLE_DAYS_SPAN = 3.0;
    public static final long NPC_INQUEST_STUMBLE_SALT = 0x428A2F98D728AE22L;
    public static final float NPC_INQUEST_COVER_BLOCKS = 32f;
    public static final float NPC_INQUEST_PEOPLE_BLOCKS = 48f;

    // Npc Way Branch
    public static final double NPC_WAY_HERE_BLOCKS = 14.0;
    public static final double NPC_WAY_STEPS_BLOCKS = 60.0;
    public static final double NPC_WAY_FINE_BLOCKS = 200.0;
    public static final double NPC_WAY_COARSE_BLOCKS = 1000.0;
    public static final int NPC_WAY_FINE_ROUNDING = 10;
    public static final int NPC_WAY_ROUNDING = 50;
    public static final int NPC_WAY_COARSE_ROUNDING = 100;
    public static final double NPC_WAY_LANDMARK_BLOCKS = 48.0;
    public static final double NPC_WAY_ROAD_MIN_BLOCKS = 150.0;
    public static final double NPC_WAY_ROAD_BLOCKS = 128.0;
    public static final double NPC_SEAT_OWN_BLOCKS = 160.0;
    public static final String NPC_SEAT_TITLE_SEPARATOR = " ";

    // Npc Land
    public static final float NPC_LAND_THRIVING_MIN = 0.62f;
    public static final float NPC_LAND_STRUGGLING_MAX = 0.35f;
    public static final float NPC_LAND_TAX_LEAST = 0.015f;
    public static final String NPC_LAND_TAX_NONE = "next to nothing";
    public static final String NPC_LAND_TAX_SHARE = "one coin in every ";

    // Npc Dress
    public static final float NPC_DRESS_MEANS_STRAY = 0.5f;
    public static final long NPC_DRESS_MEANS_SALT = 0x38E1B5F7046CD92AL;

    // Npc Holding
    public static final double NPC_LAND_CLEAR_BLOCKS = 4.0;
    public static final double NPC_WAY_ASKED_BLOCKS = 768.0;
    public static final String NPC_WAY_ARTICLE = "the";
    public static final String[] NPC_WAY_COMPASS = { "east", "north-east", "north", "north-west", "west", "south-west",
            "south", "south-east" };
    public static final String NPC_WAY_HERE = "right here";
    public static final String NPC_WAY_ROAD = "along the road, ";
    public static final String NPC_WAY_STEPS = "a few steps ";
    public static final String NPC_WAY_PACES_BEFORE = "some ";
    public static final String NPC_WAY_PACES_AFTER = " paces ";
    public static final String NPC_WAY_BY = ", by ";

    // Npc Need Branch
    public static final String NPC_NEED_UNNAMED_PREFIX = NPC_WAY_ARTICLE + " ";
    public static final double NPC_NEED_MESSAGE_BLOCKS_MIN = 40.0;
    public static final int NPC_NEED_MESSAGE_TRIES = 6;
    public static final long NPC_NEED_SALT = 0x20596801CC92D33DL;
    public static final long NPC_NEED_PHASE_SALT = 0x19419883536E95DFL;
    public static final long NPC_NEED_THING_SALT = 0x18B87D593D90FBADL;
    public static final long NPC_NEED_PLACE_SALT = 0x7846D917D293056BL;

    // Places Backstories And Stays
    public static final double NPC_PLACE_REACH_BLOCKS = 768.0;
    public static final float NPC_HOME_VACANCY_CHANCE = 0.15f;
    public static final int NPC_BACKSTORY_TRIES = 12;
    public static final int NPC_COMMONS_MAX = 8;
    public static final int NPC_COMMONS_SPREAD_BLOCKS = 4;
    public static final float NPC_STAY_YEARS = 3f;
    public static final float NPC_STAY_JITTER_SHARE = 0.6f;
    public static final int NPC_STAY_PLACE_TRIES = 8;
    public static final int NPC_GUEST_HOMES_UNASKED = -1;
    public static final int NPC_GUEST_HOMES_PER_FRAME = 8;
    public static final long NPC_HOME_VACANCY_SALT = 0xD192E819D6EF5218L;
    public static final float NPC_BACKSTORY_FIRST_DRAW = -1f;
    public static final long NPC_BACKSTORY_SALT = 0x2748774CDF8EEB99L;
    public static final long NPC_STAY_LIVING_SALT = 0x34B0BCB5E19B48A8L;
    public static final long NPC_STAY_PLACE_SALT = 0x391C0CB3C5C95A63L;
    public static final long NPC_STAY_JITTER_SALT = 0x4ED8AA4AE3418ACBL;
    public static final long NPC_COMMONS_SPOT_SALT = 0x5B9CCA4F7763E373L;

    // Resident Sight
    public static final float NPC_SEEN_REACH_BLOCKS = (NPC_RENDER_CHUNK_RADIUS + 1) * (float) EngineSetting.CHUNK_SIZE;
    public static final float NPC_SEEN_VIEW_COSINE = 0.25f;
    public static final float NPC_SEEN_EYE_BLOCKS = 1.6f;

    // Resident Speech
    public static final int NPC_SPEECH_MAX = 12;
    public static final float NPC_SPEECH_SECONDS = 4f;
    public static final float NPC_BARK_CHECK_SECONDS = 1f;
    public static final float NPC_BARK_REACH_BLOCKS = 6f;
    public static final float NPC_BARK_CHANCE = 0.25f;
    public static final float NPC_BARK_COOLDOWN_SECONDS = 90f;
    public static final float NPC_STRUCK_BARK_COOLDOWN_SECONDS = 4f;
    public static final int NPC_CHAT_MAX = 8;
    public static final float NPC_CHAT_START_CHANCE = 0.5f;
    public static final float NPC_CHAT_REACH_BLOCKS = 4f;
    public static final float NPC_CHAT_LEAVE_BLOCKS = 7f;
    public static final float NPC_CHAT_LINE_SECONDS = 3.5f;
    public static final int NPC_CHAT_TURNS_MAX = 6;
    public static final float NPC_CHAT_NOTICE_CHANCE = 0.35f;

    // Resident Moment
    public static final float NPC_MOMENT_HURT_SHARE = 0.5f;
    public static final double[] NPC_HOUR_STARTS = { 0.0, 0.21, 0.29, 0.46, 0.55, 0.72, 0.87 };
    public static final String[] NPC_HOUR_NAMES = {
            "night", "dawn", "morning", "midday", "afternoon", "evening", "night"
    };
    public static final String NPC_MOMENT_DATE_DAY = ", day ";
    public static final String NPC_MOMENT_DATE_MONTH = " of ";
    public static final String NPC_MOMENT_DATE_YEAR = " in the year ";
    public static final float NPC_MOMENT_RAIN_MIN = 0.15f;
    public static final float NPC_MOMENT_FOG_VISIBILITY_MAX = 0.4f;
    public static final float NPC_MOMENT_WIND_MIN = 1.5f;
    public static final float NPC_MOMENT_COLD_CELSIUS = 4f;
    public static final float NPC_MOMENT_HOT_CELSIUS = 28f;

    // Resident Situation
    public static final float NPC_SITUATION_MOOD_CHANCE = 0.7f;
    public static final float NPC_SITUATION_MOOD_MIN = 0.4f;
    public static final float NPC_SITUATION_MET_CHANCE = 0.6f;
    public static final float NPC_SITUATION_AFFINITY_MIN = -60f;
    public static final float NPC_SITUATION_AFFINITY_MAX = 80f;
    public static final float NPC_SITUATION_BUSY_CHANCE = 0.5f;
    public static final float NPC_SITUATION_HURT_CHANCE = 0.12f;
    public static final float NPC_SITUATION_ARMED_CHANCE = 0.2f;
    public static final float NPC_SITUATION_BLEEDING_CHANCE = 0.15f;
    public static final float NPC_SITUATION_DEATH_CHANCE = 0.08f;
    public static final float NPC_SITUATION_WINDY_CHANCE = 0.2f;
    public static final float NPC_SITUATION_FALLING_CHANCE = 0.4f;
    public static final float NPC_SITUATION_WARMTH_CHANCE = 0.3f;
    public static final DialogueMatter[] NPC_SITUATION_SKIES = {
            DialogueMatter.RAINING, DialogueMatter.SNOWING, DialogueMatter.FOGGY
    };
    public static final long NPC_SITUATION_MATTERS = DialogueMatter.BUSY.toMask() | DialogueMatter.HURT.toMask()
            | DialogueMatter.ARMED.toMask() | DialogueMatter.BLEEDING.toMask() | DialogueMatter.DEATH.toMask()
            | DialogueMatter.RAINING.toMask() | DialogueMatter.SNOWING.toMask() | DialogueMatter.FOGGY.toMask()
            | DialogueMatter.WINDY.toMask() | DialogueMatter.COLD.toMask() | DialogueMatter.HOT.toMask();

    // Resident Repair
    public static final float NPC_REPAIR_SEEK_SECONDS = 6f;
    public static final float NPC_REPAIR_REACH_BLOCKS = 32f;
    public static final float NPC_REPAIR_ARRIVE_BLOCKS = 2f;
    public static final float NPC_REPAIR_WORK_SECONDS = 2f;
    public static final float NPC_REPAIR_WALK_MAX_SECONDS = 30f;

    // Resident Minds
    public static final float DEFAULT_NPC_AGGRESSION = 1f;
    public static final float DEFAULT_NPC_COMBO_CHANCE = 0.3f;
    public static final boolean DEFAULT_NPC_DEFENDS = false;
    public static final float DEFAULT_NPC_FEINT_CHANCE = 0.1f;
    public static final float DEFAULT_NPC_FLEE_HEALTH = 0.2f;
    public static final float DEFAULT_NPC_GUARD_CHANCE = 0.5f;
    public static final float DEFAULT_NPC_HOSTILITY = -10f;
    public static final float DEFAULT_NPC_LEASH_BLOCKS = 24f;
    public static final float DEFAULT_NPC_REACTION_SECONDS = 0.3f;
    public static final float DEFAULT_NPC_SIGHT_BLOCKS = 16f;
    public static final float NPC_AIM_HEIGHT_SHARE = 0.6f;
    public static final float NPC_ALARM_BLOCKS = 16f;
    public static final float NPC_ATTACK_PAUSE_MAX_SECONDS = 1.4f;
    public static final float NPC_ATTACK_PAUSE_MIN_SECONDS = 0.5f;
    public static final int NPC_COMBO_MAX = 2;
    public static final float NPC_CROWD_REACH_SHARE = 0.3f;
    public static final float NPC_DEFEND_AFFINITY_SHARE = 0.5f;
    public static final float NPC_ENGAGE_REACH_SHARE = 1.1f;
    public static final float NPC_FEINT_FOLLOW_SECONDS = 0.2f;
    public static final float NPC_FEINT_LEAD_SECONDS = 0.25f;
    public static final float NPC_FLEE_BLOCKS = 12f;
    public static final float NPC_FLEE_SPREAD_DEGREES = 40f;
    public static final float NPC_GUARD_LINGER_SECONDS = 0.2f;
    public static final float NPC_PERCEPTION_JITTER_MAX = 1.5f;
    public static final float NPC_PERCEPTION_JITTER_MIN = 0.5f;
    public static final float NPC_PERCEPTION_SECONDS = 0.4f;
    public static final float NPC_PROVOKED_SECONDS = 20f;
    public static final float NPC_REACTION_JITTER_MAX = 1.3f;
    public static final float NPC_REACTION_JITTER_MIN = 0.7f;
    public static final float NPC_RETURN_MAX_SECONDS = 30f;
    public static final int NPC_SEQUENCE_NONE = -1;
    public static final float NPC_SIGHT_KEEP_SCALE = 1.5f;
    public static final float NPC_SIGHT_CLEARANCE_BLOCKS = 0.4f;
    public static final float NPC_NOTICE_BLOCKS = 14f;
    public static final float NPC_NOTICE_COSINE = 0f;
    public static final float NPC_NOTICE_QUIET_SCALE = 0.6f;
    public static final float NPC_NOTICE_STEALTH_SHARE = 0.5f;
    public static final float NPC_HEAR_BLOCKS = 5f;
    public static final float NPC_HEAR_QUIET_SCALE = 0.35f;
    public static final float NPC_HEAR_STILL_SCALE = 0.2f;
    public static final String NPC_STEALTH_TRADE = "stealth";
    public static final float NPC_SPRINT_GAP_BLOCKS = 5f;
    public static final float NPC_STRAFE_MAX_SECONDS = 1.6f;
    public static final float NPC_STRAFE_MIN_SECONDS = 0.6f;
    public static final float NPC_STRAFE_STILL_CHANCE = 0.4f;
    public static final float NPC_STRIKE_REACH_SHARE = 0.7f;
    public static final float NPC_THREAT_REACH_SCALE = 1.15f;
    public static final float NPC_TRADE_MARGIN_SECONDS = 0.08f;

    // Player Discovery System
    public static final float DISCOVERY_CHECK_SECONDS = 0.5f;

    // Speech Bubble System
    public static final String MENU_SPEECH_BUBBLE = "Dialogue/Bubble";
    public static final int ENTRY_SPEECH_BUBBLE_ACROSS = 0;
    public static final int ENTRY_SPEECH_BUBBLE_UP = 1;
    public static final int ENTRY_SPEECH_BUBBLE_WORDS = 2;
    public static final float SPEECH_BUBBLE_RANGE_BLOCKS = 24f;
    public static final float SPEECH_BUBBLE_HEAD_LIFT_BLOCKS = 0.3f;

    // Remains Manager
    public static final double REMAINS_LIFE_DAYS = 30.0;
    public static final int REMAINS_CHECKS_PER_FRAME = 4;

    // Remains Content Branch
    public static final int REMAINS_LOOSE_CAPACITY = 16;

    // Remains Strike Branch
    public static final String SOUND_CUE_REMAINS_STRIKE = "remains/Strike";
    public static final String SOUND_CUE_REMAINS_SEVER = "remains/Sever";
    public static final float REMAINS_CAST_MARGIN_METERS = 0.04f;
    public static final float REMAINS_CAST_BODY_METERS = 2.2f;
    public static final float REMAINS_FATAL_REACH_METERS = 6f;
    public static final float REMAINS_FATAL_MARGIN_METERS = 0.25f;
    public static final float REMAINS_FATAL_SHARE = 1.5f;
    public static final float REMAINS_STRIKE_SPEED = 1.6f;
    public static final float REMAINS_SEVER_SPEED = 2.4f;
    public static final float REMAINS_SEVER_LIFT_SPEED = 1.8f;

    // Remains Hold Branch
    public static final String SOUND_CUE_REMAINS_GRAB = "remains/Grab";
    public static final float REMAINS_HOLD_AHEAD_METERS = 0.55f;
    public static final float REMAINS_HOLD_HEIGHT_METERS = 0.75f;
    public static final float REMAINS_HOLD_REACH_METERS = 2.6f;
    public static final float REMAINS_HOLD_BREAK_METERS = 2.5f;
    public static final float REMAINS_HOLD_HEAVY_KILOGRAMS = 15f;

    // Remains Render System
    public static final int REMAINS_RENDER_CHUNK_RADIUS = 8;
}
