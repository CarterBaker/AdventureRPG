package application.bootstrap.vehiclepipeline;

import application.bootstrap.renderpipeline.RenderSetting;
import engine.root.EngineSetting;

public class VehicleSetting {

    /*
     * Every constant the vehicle pipeline owns: the palette and the fixed step, hulls afloat, rigs, motors and the
     * envelope, anchors and their cables, cloth, riders, controls, cargo, casts, sounds and the drawing of vehicles.
     */

    // Vehicle Manager
    public static final int VEHICLE_SUB_STEPS = 4;
    public static final float VEHICLE_SPAWN_CLEARANCE = 6f;
    public static final float VEHICLE_DRY_FLOOD_LIMIT = 0.5f;

    // Vehicle Hull Struct
    public static final int VEHICLE_DRY_CELL_SUB_VOXELS = 8;

    // Vehicle Instance
    public static final int VEHICLE_CLOTH_COLUMNS = 7;
    public static final int VEHICLE_CLOTH_ROWS = 6;
    public static final int VEHICLE_CLOTH_POINTS = VEHICLE_CLOTH_COLUMNS * VEHICLE_CLOTH_ROWS;
    public static final int VEHICLE_CABLE_POINTS = 13;

    // Vehicle Part Struct
    public static final String VEHICLE_DESIGN_NONE = "";
    public static final String VEHICLE_LINK_NONE = "";
    public static final int VEHICLE_QUAD_INT_STRIDE = 1 + RenderSetting.QUAD_VERTEX_COUNT * EngineSetting.AXIS_COUNT;

    // Vehicle Space Utility
    public static final float VEHICLE_SAIL_FURLED_SCALE = 0.08f;
    public static final float VEHICLE_WHEEL_TURNS_PER_RUDDER = 6f;

    // Vehicle Hull Form Branch
    public static final int VEHICLE_FORM_SURGE_DRAG = 0;
    public static final int VEHICLE_FORM_ENTRANCE = 1;
    public static final int VEHICLE_FORM_ENTRY_ANGLE = 2;
    public static final int VEHICLE_COLUMN_SUB_VOXELS = 32;
    public static final int VEHICLE_MIN_COLUMNS_ACROSS = 4;
    public static final int VEHICLE_COLUMN_EXTENT_FLOATS = 5;
    public static final float VEHICLE_WATER_DENSITY = 1.025f;
    public static final float VEHICLE_DRAFT_SINKS = -Float.MAX_VALUE;
    public static final int VEHICLE_FLOAT_SOLVE_STEPS = 24;
    public static final float VEHICLE_ROLL_GYRATION_RATIO = 0.38f;
    public static final float VEHICLE_YAW_GYRATION_RATIO = 0.27f;
    public static final float VEHICLE_PITCH_GYRATION_RATIO = 0.26f;
    public static final int VEHICLE_CONTACT_LAYER_STEP = 4;
    public static final int VEHICLE_HULL_MASK_BAND_CELLS = 2;
    public static final int VEHICLE_FORM_FLOATS = 3;
    public static final float VEHICLE_SURGE_DRAG_BLUNT = 0.012f;
    public static final float VEHICLE_ENTRANCE_COEFFICIENT_FINE = 0.5f;
    public static final float VEHICLE_ENTRANCE_SHARE = 0.5f;
    public static final float VEHICLE_SURGE_DRAG_FINE = 0.002f;
    public static final int VEHICLE_HULL_GRID_BORDER_CELLS = 2;
    public static final int VEHICLE_COLUMN_ORIGIN_FIELDS = 2;
    public static final int VEHICLE_COLUMN_EXTENT_X = 0;
    public static final int VEHICLE_COLUMN_EXTENT_Z = 1;
    public static final int VEHICLE_COLUMN_EXTENT_BOTTOM = 2;
    public static final int VEHICLE_COLUMN_EXTENT_TOP = 3;
    public static final int VEHICLE_COLUMN_EXTENT_VOLUME = 4;
    public static final int VEHICLE_MASK_EXTENT_MIN_X = 0;
    public static final int VEHICLE_MASK_EXTENT_LENGTH = 1;
    public static final int VEHICLE_MASK_EXTENT_BOTTOM = 2;
    public static final int VEHICLE_MASK_EXTENT_TOP = 3;
    public static final int VEHICLE_MASK_EXTENT_CENTER_Z = 4;

    // Vehicle Assembly Branch
    public static final float SHIELD_MARGIN = 0.75f;
    public static final int VEHICLE_LADDER_REACH_SUB_VOXELS = 8;

    // Vehicle Motion Branch
    public static final float VEHICLE_MAX_SPEED = 30f;
    public static final float VEHICLE_MAX_SPIN = 3f;

    // Vehicle Air Branch
    public static final int AIR_CELL_SUB_VOXELS = 8;
    public static final int AIR_SPAN_SUB_VOXELS = 6;
    public static final int AIR_WALL_SPANS = 2;

    // Vehicle Lift Utility
    public static final float FLIGHT_NOZZLE_PRESSURE = 2000f;

    // Vehicle Ellipsoid Utility
    public static final int VEHICLE_ELLIPSOID_RINGS = 16;
    public static final int VEHICLE_ELLIPSOID_SEGMENTS = 16;

    // Vehicle Flight Branch
    public static final float FLIGHT_HIGH_SPEED = 400f;
    public static final float FLIGHT_DAMAGE_SHARE = 0.7f;
    public static final float FLIGHT_LEAST_LIFT = 1.02f;
    public static final float FLIGHT_IDLE_EFFORT = 0.25f;
    public static final float FLIGHT_EFFORT_EASE = 2f;
    public static final float FLIGHT_LANDING_SPEED = 3f;
    public static final float FLIGHT_APPROACH_REACH = 64f;
    public static final float FLIGHT_APPROACH_RATE = 0.35f;
    public static final float FLIGHT_INFLATION_RATE = 1f;
    public static final float FLIGHT_REST_SPEED = 0.6f;
    public static final float FLIGHT_REST_SPIN = 0.2f;
    public static final float FLIGHT_REST_SECONDS = 0.5f;
    public static final float FLIGHT_TURN_EASE = 3f;
    public static final float FLIGHT_TURN_RATE = 0.6f;
    public static final float FLIGHT_FAN_TURN_RATE = 0.3f;
    public static final float FLIGHT_LEVEL_RATE = 1f;
    public static final float FLIGHT_AIR_HOLD = 0.5f;
    public static final float FLIGHT_RESPONSE = 2f;
    public static final float FLIGHT_MAX_ACCELERATION = 40f;
    public static final float FLIGHT_LEAST_FLAME = 0.02f;
    public static final float FLIGHT_FLAME_LENGTH = 6f;
    public static final int FLIGHT_FLAME_CORES = 3;
    public static final float FLIGHT_FLAME_HALF_WIDTH = 0.4f;
    public static final float FLIGHT_SETTLE_SPEED = 2f;
    public static final float FLIGHT_SETTLE_RESPONSE = 10f;
    public static final float FLIGHT_LOW_SPEED = 40f;
    public static final float FLIGHT_FAN_SPEED = 15f;
    public static final float FLIGHT_LOW_CLIMB = 25f;
    public static final float FLIGHT_HIGH_CLIMB = 400f;
    public static final float FLIGHT_GAS_CLIMB = 5f;
    public static final float FLIGHT_CEILING_SHARE = 0.95f;
    public static final float FLIGHT_NEAR_RADII = 1f;
    public static final float FLIGHT_FAR_RADII = 3f;
    public static final double FLIGHT_CLOSING_SECONDS = 4.0;
    public static final double FLIGHT_PITCH_RATE = 0.6;
    public static final double FLIGHT_STAR_CLEARANCE = 1.5;
    public static final double FLIGHT_SKY_FLOOR_SHARE = 0.98;
    public static final double FLIGHT_LEVEL_LEAST_SINE = 1.0e-9;
    public static final double FLIGHT_SPACE_LEVEL = 2.0;

    // Vehicle Ground Branch
    public static final int GROUND_COLUMNS_ACROSS = 3;
    public static final float GROUND_MAX_RISE = 64f;

    // Vehicle Navigation Branch
    public static final float NAVIGATION_RADIUS = 0.75f;
    public static final float NAVIGATION_MOON_REACH = 0.07f;
    public static final float NAVIGATION_MOON_SPREAD = 0.3f;
    public static final float NAVIGATION_CHART_HEIGHT = 0.3f;
    public static final float NAVIGATION_COMPASS_HEIGHT = 0.7f;
    public static final double NAVIGATION_CHART_NEAR_UNITS = 0.3;
    public static final double NAVIGATION_COMPASS_NEAR = 1000.0;
    public static final double NAVIGATION_COMPASS_FAR_UNITS = 30.0;
    public static final double NAVIGATION_COMPASS_LEAST_SHARE = 0.3;
    public static final float NAVIGATION_BODY_SCALE = 0.0004f;
    public static final float NAVIGATION_BODY_LEAST = 0.02f;
    public static final float NAVIGATION_BODY_MOST = 0.05f;
    public static final float NAVIGATION_STAR_SIZE = 0.07f;
    public static final float NAVIGATION_SIGHTED_SCALE = 1.6f;
    public static final int NAVIGATION_PATH_SEGMENTS = 40;
    public static final float NAVIGATION_PATH_WIDTH = 0.002f;
    public static final float NAVIGATION_BOW_LENGTH = 0.12f;
    public static final float NAVIGATION_BOW_WIDTH = 0.012f;
    public static final float NAVIGATION_COURSE_WIDTH = 0.005f;
    public static final float NAVIGATION_SIGHT_WIDTH = 0.08f;
    public static final float NAVIGATION_SIGHT_REACH = 3.5f;
    public static final double NAVIGATION_NEARNESS = 0.5;
    public static final double NAVIGATION_ARRIVAL_CEILINGS = 1.5;
    public static final double NAVIGATION_CLEARANCE_RADII = 2.5;
    public static final double NAVIGATION_HEAD_ON_SHARE = 0.01;
    public static final double NAVIGATION_ROUND_SHARE = 1.4;
    public static final float NAVIGATION_STEER_GAIN = 2f;
    public static final float NAVIGATION_RUN_ANGLE = 0.6f;

    // Vehicle Shield Branch
    public static final float SHIELD_MEND_SECONDS = 180f;
    public static final float SHIELD_RAISE_SECONDS = 1.5f;
    public static final float SHIELD_CHARGE_SECONDS = 30f;
    public static final float SHIELD_STRENGTH = 400f;
    public static final float HULL_STRENGTH_PER_TONNE = 8f;
    public static final int SHIELD_IMPACTS = 6;
    public static final int SHIELD_IMPACT_X = 0;
    public static final int SHIELD_IMPACT_Y = 1;
    public static final int SHIELD_IMPACT_Z = 2;
    public static final int SHIELD_IMPACT_AGE = 3;
    public static final int SHIELD_IMPACT_FLOATS = 4;
    public static final float SHIELD_FLARE_SECONDS = 1.1f;
    public static final String SOUND_CUE_SHIELD_HIT = "ships/ShieldHit";
    public static final float[][] SHIELD_BURSTS = {
            { 1f, 0.9f, 0.6f, 0.9f, 16f, 16f, 4f },
            { 1f, 0.42f, 0.08f, 1.3f, 13f, 40f, 8f },
            { 1f, 0.7f, 0.25f, 1.4f, 4f, 60f, 18f } };
    public static final int SHIELD_BURST_RED = 0;
    public static final int SHIELD_BURST_GREEN = 1;
    public static final int SHIELD_BURST_BLUE = 2;
    public static final int SHIELD_BURST_LIFE = 3;
    public static final int SHIELD_BURST_SIZE = 4;
    public static final int SHIELD_BURST_FLAKES = 5;
    public static final int SHIELD_BURST_SPEED = 6;

    // Vehicle Shield System
    public static final String SHIELD_MATERIAL = "vehicles/ShieldMaterial";
    public static final String SHIELD_MESH = "vehicles/ShieldSphere";
    public static final int SHIELD_MESH_RINGS = 24;
    public static final int SHIELD_MESH_SEGMENTS = 48;
    public static final int[] SHIELD_INSTANCE_ATTR_SIZES = { 4, 4, 4, 4 };
    public static final int SHIELD_INSTANCE_FLOATS = 16;

    // Vehicle Laser Branch
    public static final float LASER_RELOAD_SECONDS = 0.6f;
    public static final float LASER_BEAM_SECONDS = 0.15f;
    public static final float LASER_RANGE = 160f;
    public static final float LASER_BLOW = 40f;
    public static final float LASER_LEAST_PITCH = -0.35f;
    public static final float LASER_MOST_PITCH = 1.4f;
    public static final float LASER_MUZZLE_LENGTH = 1.2f;
    public static final float LASER_BEAM_HALF_WIDTH = 0.12f;

    // Vehicle Glows
    public static final int GLOW_COLD = 0;
    public static final int GLOW_WARM = 1;
    public static final int GLOW_HOT = 2;
    public static final String[] GLOW_TEXTURES = {
            "items/standard/EnergyGlow", "items/standard/ExhaustGlow", "items/standard/LaserGlow" };
    public static final int GLOW_TO = 3;
    public static final int GLOW_HALF_WIDTH = 6;
    public static final int GLOW_KIND = 7;
    public static final int GLOW_FLOATS = 8;
    public static final float GLOW_ORB_WAIST = 0.62f;

    // Vehicle Notices
    public static final String NOTICE_ANCHORED = "Weigh the anchor before she can rise";
    public static final String NOTICE_TOO_HEAVY = "She is too heavy to lift off";
    public static final String NOTICE_THIN_AIR = "The air is too thin to carry her higher";
    public static final String NOTICE_NEEDS_THRUST =
            "Only thrusters that carry her whole weight take her out of the sky";
    public static final String NOTICE_NEEDS_AIR =
            "There is no air beyond the sky. Shut the hull, or fit a shield and life support";
    public static final String NOTICE_WOULD_VENT = "That would let the air out";
    public static final String NOTICE_RAMP_FLYING = "Land before letting the ramp down";
    public static final String NOTICE_RAMP_LOW = "She sits too low for the ramp. Fit landing gear";
    public static final String NOTICE_HULL_HIT = "The hull is hit";
    public static final String NOTICE_CHART = "The chart: every planet and moon on its path";
    public static final String NOTICE_COMPASS = "The compass: every planet and moon where it lies from the bow";
    public static final String NOTICE_FORMAT_BODY = "%s: %,.0f km away, %.0f%% weight, %s. %s";
    public static final String NOTICE_AIR_GOOD = "air to breathe";
    public static final String NOTICE_AIR_BAD = "air you cannot breathe";
    public static final String NOTICE_AIR_NONE = "no air";
    public static final String NOTICE_COURSE_LAY = "Work the table to lay a course for it";
    public static final String NOTICE_COURSE_DROP = "Work the table to give up the course";
    public static final String NOTICE_COURSE_DROPPED = "The course is given up";
    public static final String NOTICE_FORMAT_COURSE = "Course laid for %s. Let go of the controls and she flies there";
    public static final String NOTICE_FORMAT_COURSE_GROUND =
            "Course laid for %s. Climb out of the sky and she flies there";
    public static final String NOTICE_FORMAT_ARRIVED = "Over %s. Sink to go down to it";

    // Vehicle Hull Branch
    public static final float VEHICLE_DRAG_LINEAR_SPEED = 0.5f;
    public static final float VEHICLE_SWAMP_SHARE = 0.5f;
    public static final float VEHICLE_DOWNFLOOD_UPRIGHTNESS = 0.75f;
    public static final float VEHICLE_PUMP_UPRIGHTNESS = 0.85f;

    // Vehicle Rig Branch
    public static final float VEHICLE_PROPELLED_HOIST = 0.05f;
    public static final float VEHICLE_FREE_RUDDER_GAIN = 0.1f;
    public static final float VEHICLE_THROTTLE_RATE = 0.5f;
    public static final float VEHICLE_MOTOR_ASTERN_SHARE = 0.5f;
    public static final float VEHICLE_MOTOR_SPIN_RATE = 30f;
    public static final float VEHICLE_FULL_TURN = (float) (Math.PI * 2.0);
    public static final int VEHICLE_BRACE_SAMPLES = 13;
    public static final float VEHICLE_AIR_DENSITY = 0.001225f;

    // Vehicle Ground Branch
    public static final int VEHICLE_GROUND_ESCAPE_STEPS = 4;
    public static final float VEHICLE_GROUND_STIFFNESS = 200f;
    public static final float VEHICLE_GROUND_DAMPING = 20f;
    public static final float VEHICLE_GROUND_FRICTION = 0.6f;
    public static final float VEHICLE_GROUND_FRICTION_SPEED = 0.5f;

    // Vehicle Mooring Branch
    public static final float VEHICLE_ANCHOR_SCOPE = 1.5f;
    public static final float VEHICLE_ANCHOR_PAYOUT_RATE = 3f;
    public static final float VEHICLE_ANCHOR_HAUL_RATE = 1.5f;
    public static final float VEHICLE_CAPSTAN_TURNS_PER_BLOCK = 1.2f;
    public static final float VEHICLE_CABLE_DAMPING = 0.98f;
    public static final int VEHICLE_ROPE_ITERATIONS = 6;
    public static final float VEHICLE_ANCHOR_BITE = 0.125f;
    public static final float VEHICLE_ANCHOR_CABLE_STIFFNESS = 4f;
    public static final float VEHICLE_ANCHOR_CABLE_DAMPING = 2f;

    // Vehicle Cloth Branch
    public static final float VEHICLE_FLAG_FLUTTER = 0.6f;
    public static final float VEHICLE_FLAG_FLUTTER_RATE = 9f;
    public static final float VEHICLE_FLAG_FLUTTER_PHASE = 1.1f;
    public static final float VEHICLE_CLOTH_WIND_DRAG = 1.5f;
    public static final float VEHICLE_CLOTH_DAMPING = 0.97f;
    public static final float VEHICLE_CLOTH_WEIGHT = 0.3f;
    public static final int VEHICLE_CLOTH_ITERATIONS = 4;
    public static final float VEHICLE_CLOTH_CLEW_PULL = 0.5f;
    public static final int VEHICLE_CLOTH_CLEW_COUNT = 2;

    // Vehicle Door Branch
    public static final float VEHICLE_DOOR_SWING_SECONDS = 0.5f;
    public static final float VEHICLE_GEAR_FOLD_SECONDS = 1.5f;
    public static final float VEHICLE_GEAR_LET_DOWN_HEIGHT = 16f;

    // Vehicle Sound Branch
    public static final String SOUND_CUE_SHIP_HULL = "ships/Hull";
    public static final String SOUND_CUE_SHIP_WAKE = "ships/Wake";
    public static final String SOUND_CUE_SHIP_SAILS = "ships/Sails";
    public static final String SOUND_CUE_SHIP_RIGGING = "ships/Rigging";
    public static final String SOUND_CUE_SAIL_HOIST = "ships/SailHoist";
    public static final String SOUND_CUE_SAIL_SET = "ships/SailSet";
    public static final String SOUND_CUE_ANCHOR = "ships/Anchor";
    public static final String SOUND_CUE_HELM = "ships/Helm";
    public static final String SOUND_CUE_SHIP_DOOR = "ships/Door";
    public static final String SOUND_CUE_SHIP_GROUND = "ships/Ground";
    public static final float SOUND_SHIP_HEARING_DISTANCE = 96f;
    public static final float SOUND_SHIP_WIND_FULL = 12f;
    public static final float SOUND_SHIP_SPEED_FULL = 8f;
    public static final float SOUND_SHIP_TURN_FULL = 0.35f;
    public static final float SOUND_SHIP_HULL_REST = 0.25f;
    public static final float SOUND_SHIP_GROUND_SPEED_MIN = 1.5f;
    public static final float SOUND_SHIP_GROUND_SECONDS = 1.2f;
    public static final float SOUND_SHIP_GROUND_SPEED_LOUD = 6f;

    // Vehicle Rider System
    public static final float VEHICLE_CLIMB_NONE = -Float.MAX_VALUE;
    public static final float VEHICLE_CLIMB_CREST_HEIGHT = 0.5f;
    public static final float VEHICLE_CLIMB_SIDESTEP_SHARE = 0.4f;
    public static final float VEHICLE_CLIMB_SPEED = 2.4f;
    public static final float VEHICLE_RIDER_UNSTICK_LIMIT = 0.5f;
    public static final float VEHICLE_RIDER_REACH = 2f;
    public static final float VEHICLE_RIDER_GRIP_UP = 0.8f;
    public static final float VEHICLE_DRIFT_SPEED = 1.5f;
    public static final int VEHICLE_RAMP_TREADS = 12;

    // Vehicle Control System
    public static final float VEHICLE_HELM_SLACK = 1f;

    // Vehicle Cargo System
    public static final int VEHICLE_RENDER_CHUNK_RADIUS = 12;

    // Vehicle Render System
    public static final String VEHICLE_ITEM_MATERIAL = "items/VehicleItemMaterial";
    public static final String VEHICLE_CABLE_TEXTURE = "items/standard/Rope";

    // Vehicle Category
    public static final String VEHICLE_CATEGORY_TITLE_SHIP = "Ships";
    public static final String VEHICLE_CATEGORY_NAME_SHIP = "Ship";
    public static final String VEHICLE_CATEGORY_TITLE_AIRSHIP = "Airships";
    public static final String VEHICLE_CATEGORY_NAME_AIRSHIP = "Airship";
    public static final String VEHICLE_CATEGORY_TITLE_SPACESHIP = "Spaceships";
    public static final String VEHICLE_CATEGORY_NAME_SPACESHIP = "Spaceship";

    // Save Library
    public static final String VEHICLE_SAVE_DIRECTORY = "Vehicles";

    // Shipwright Render System
    public static final String VEHICLE_MATERIAL_ICON = "items/InventoryVehicleMaterial";

    // Vehicle Hull Mask System
    public static final int VEHICLE_HULL_MASK_ROW_Z = 2;
    public static final int VEHICLE_HULL_MASK_ROW_SHAPE = 3;
}
