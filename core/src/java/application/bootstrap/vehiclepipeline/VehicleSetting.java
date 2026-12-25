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
    public static final int VEHICLE_LADDER_REACH_SUB_VOXELS = 8;

    // Vehicle Motion Branch
    public static final float VEHICLE_MAX_SPEED = 30f;
    public static final float VEHICLE_MAX_SPIN = 3f;

    // Vehicle Star Drive Branch
    public static final float STAR_DRIVE_TURN_EASE = 3f;
    public static final float STAR_DRIVE_TURN_RATE = 0.6f;
    public static final float STAR_DRIVE_LEVEL_RATE = 1f;
    public static final float STAR_DRIVE_LOW_SPEED = 40f;
    public static final float STAR_DRIVE_HIGH_SPEED = 400f;
    public static final float STAR_DRIVE_LOW_CLIMB = 25f;
    public static final float STAR_DRIVE_HIGH_CLIMB = 400f;
    public static final float STAR_DRIVE_RESPONSE = 2f;
    public static final float STAR_DRIVE_MAX_ACCELERATION = 40f;
    public static final float STAR_DRIVE_SETTLE_SPEED = 2f;
    public static final float STAR_DRIVE_SETTLE_RESPONSE = 10f;
    public static final float STAR_DRIVE_NEAR_RADII = 1f;
    public static final float STAR_DRIVE_FAR_RADII = 3f;
    public static final double STAR_DRIVE_CLOSING_SECONDS = 4.0;
    public static final double STAR_DRIVE_PITCH_RATE = 0.6;
    public static final double STAR_DRIVE_STAR_CLEARANCE = 1.5;
    public static final double STAR_DRIVE_SKY_FLOOR_SHARE = 0.98;
    public static final double STAR_DRIVE_LEVEL_LEAST_SINE = 1.0e-9;
    public static final double STAR_DRIVE_SPACE_LEVEL = 2.0;

    // Vehicle Hull Branch
    public static final float VEHICLE_DRAG_LINEAR_SPEED = 0.5f;
    public static final float VEHICLE_SWAMP_SHARE = 0.5f;
    public static final float VEHICLE_DOWNFLOOD_UPRIGHTNESS = 0.75f;
    public static final float VEHICLE_PUMP_UPRIGHTNESS = 0.85f;

    // Vehicle Rig Branch
    public static final float VEHICLE_PROPELLED_HOIST = 0.05f;
    public static final float VEHICLE_PROPELLED_INFLATION = 0.05f;
    public static final float VEHICLE_FREE_RUDDER_GAIN = 0.1f;
    public static final float VEHICLE_THROTTLE_RATE = 0.5f;
    public static final float VEHICLE_MOTOR_ASTERN_SHARE = 0.5f;
    public static final float VEHICLE_MOTOR_SPIN_RATE = 30f;
    public static final float VEHICLE_FULL_TURN = (float) (Math.PI * 2.0);
    public static final float VEHICLE_INFLATION_RATE = 0.1f;
    public static final int VEHICLE_BRACE_SAMPLES = 13;
    public static final float VEHICLE_AIR_SCALE_HEIGHT = 64f;
    public static final float VEHICLE_AIR_DENSITY = 0.001225f;
    public static final float VEHICLE_ENVELOPE_DRAG = 0.5f;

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

    // Vehicle Control System
    public static final float VEHICLE_HELM_SLACK = 1f;

    // Vehicle Cargo System
    public static final int VEHICLE_RENDER_CHUNK_RADIUS = 12;

    // Vehicle Render System
    public static final String VEHICLE_ITEM_MATERIAL = "items/VehicleItemMaterial";
    public static final String VEHICLE_CABLE_TEXTURE = "items/standard/Rope";

    // Vehicle Category
    public static final String VEHICLE_CATEGORY_TITLE_SHIP = "Ships";

    // Save Library
    public static final String VEHICLE_SAVE_DIRECTORY = "Vehicles";

    // Shipwright Render System
    public static final String VEHICLE_MATERIAL_ICON = "items/InventoryVehicleMaterial";

    // Vehicle Hull Mask System
    public static final int VEHICLE_HULL_MASK_ROW_Z = 2;
    public static final int VEHICLE_HULL_MASK_ROW_SHAPE = 3;
}
