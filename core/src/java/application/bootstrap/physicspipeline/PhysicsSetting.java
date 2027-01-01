package application.bootstrap.physicspipeline;

import application.bootstrap.geometrypipeline.GeometrySetting;

public class PhysicsSetting {

    /*
     * Every constant the physics pipeline owns: movement, ledges, swimming, hazards, facing, free flight, rays and
     * ragdolls.
     */

    // Physics & Movement
    public static final float COLLISION_SKIN_BLOCKS = 0.001f;
    public static final float GRAVITY_FORCE = 9.8f;
    public static final float FALL_SPEED_SQUARED_FACTOR = 2f;
    public static final float GRAVITY_BLOCK_EPSILON = 0.0001f;
    public static final float GROUNDED_FALL_SPEED = 5.0f;
    public static final float JUMP_HOLD_FRACTION = 0.4f;
    public static final float JUMP_SCALE = 1.8f;
    public static final float MOVEMENT_ACCELERATION = 8.0f;
    public static final float MOVEMENT_SCALE = 1.5f;
    public static final float REACH_SCALE = 4.0f;
    public static final float STEP_UP_HEIGHT_BLOCKS = GeometrySetting.SUB_BLOCK_SIZE;

    // Ledges
    public static final float LEDGE_ARM_REACH_BLOCKS = 0.6f;
    public static final float LEDGE_BLOCKED_SHARE = 0.5f;
    public static final float LEDGE_CLAMBER_HEIGHT_BLOCKS = 1.1f;
    public static final float LEDGE_CLAMBER_DURATION = 0.6f;
    public static final float LEDGE_CLAMBER_RISE_START = 0f;
    public static final float LEDGE_CLAMBER_RISE_END = 0.55f;
    public static final float LEDGE_CLAMBER_FORWARD_START = 0.45f;
    public static final float LEDGE_CLAMBER_FORWARD_END = 1f;
    public static final float LEDGE_CLEARANCE_BLOCKS = 0.02f;
    public static final float LEDGE_FORWARD_BLOCKS = 0.6f;
    public static final float LEDGE_MANTLE_DURATION = 1f;
    public static final float LEDGE_MANTLE_RISE_START = 0.1f;
    public static final float LEDGE_MANTLE_RISE_END = 0.7f;
    public static final float LEDGE_MANTLE_FORWARD_START = 0.6f;
    public static final float LEDGE_MANTLE_FORWARD_END = 0.95f;
    public static final float LEDGE_STALL_SHARE = 0.5f;

    // Hazards
    public static final float BREATH_HOLD_SECONDS = 30f;
    public static final float BREATH_RECOVER_SECONDS = 4f;
    public static final float BREATH_TICK_SECONDS = 1f;
    public static final float BREATH_SHARE_PER_TICK = 0.1f;

    // Exposure Branch
    public static final float EXPOSURE_TICK_SECONDS = 1f;
    public static final float EXPOSURE_WARNING_DEGREES = 12f;
    public static final float EXPOSURE_STRESS_SECONDS = 40f;
    public static final float EXPOSURE_RELIEF_SECONDS = 12f;
    public static final float EXPOSURE_STRESS_LIMIT = 1.5f;
    public static final float EXPOSURE_SEALED = 1f;
    public static final float WATER_FREEZING_CELSIUS = 0f;
    public static final float WATER_BOILING_CELSIUS = 100f;
    public static final float EXPOSURE_WORST_DEGREES = 200f;
    public static final float EXPOSURE_LEAST_SHARE_PER_TICK = 0.01f;
    public static final float EXPOSURE_WORST_SHARE_PER_TICK = 0.12f;
    public static final float FALL_LETHAL_BLOCKS = 32f;
    public static final float FALL_SAFE_BLOCKS = 7f;

    // Facing
    public static final float FACING_TWIST_LIMIT_DEGREES = 60f;
    public static final float FACING_VELOCITY_EPSILON = 0.01f;
    public static final float TURN_RATE_SMOOTHING = 8f;

    // Flight
    public static final float FREE_CAMERA_FLIGHT_SPEED = 12f;
    public static final float FREE_CAMERA_SPRINT_MULTIPLIER = 4f;

    // Swim Branch
    public static final float VEHICLE_HULL_PROBE_HEIGHT = 0.25f;

    // Snow Tread Branch
    public static final int SNOW_STEP_FLAKES = 5;
    public static final float SNOW_STEP_FLAKE_SPEED = 0.8f;
    public static final float SNOW_STEP_FLAKE_SPEED_SHARE = 0.25f;
    public static final float SNOW_WADE_HEIGHT_SHARE = 0.45f;
    public static final float SNOW_WADE_SPEED_MULTIPLIER = 0.4f;
    public static final float SNOW_TRENCH_HEIGHT_SHARE = 0.14f;
    public static final float SNOW_TRENCH_WIDTH_SHARE = 0.34f;
    public static final float SNOW_FOOT_LENGTH_SHARE = 0.08f;
    public static final float SNOW_FOOT_WIDTH_SHARE = 0.55f;
    public static final float SNOW_FOOT_SPREAD_SHARE = 0.2f;

    // Movement Sound Branch
    public static final String SOUND_CUE_JUMP = "movement/Jump";
    public static final String SOUND_CUE_LAND = "movement/Land";
    public static final String SOUND_CUE_LAND_HARD = "movement/LandHard";
    public static final String SOUND_CUE_WADE = "movement/Wade";
    public static final String SOUND_CUE_SWIM = "movement/Swim";
    public static final String SOUND_CUE_SPLASH = "movement/Splash";
    public static final String SOUND_CUE_SPLASH_BIG = "movement/SplashBig";
    public static final String SOUND_CUE_CLIMB = "movement/Climb";
    public static final String SOUND_SURFACE_DECK = "wood";
    public static final float SOUND_SPLASH_SPEED_BIG = 9f;
    public static final float SOUND_LAND_SPEED_MIN = 3f;
    public static final float SOUND_LAND_SPEED_HARD = 11f;
    public static final float SOUND_SWIM_STRIDE = 1.6f;
    public static final float SOUND_STEP_STRIDE = 1.1f;
    public static final float SOUND_STEP_STRIDE_PER_SPEED = 0.12f;
    public static final float SOUND_STEP_SPEED_MIN = 0.4f;
    public static final float SOUND_STEP_FIRST_SHARE = 0.6f;
    public static final float SOUND_STEP_SPEED_LOUD = 7f;
    public static final float SOUND_STEP_VOLUME_MIN = 0.45f;

    // Block Probe Branch
    public static final float PROBE_STEP_METERS = 0.25f;
    public static final int PROBE_HALVINGS = 5;

    // Ragdoll Cast Branch
    public static final int RAGDOLL_TURN_X = 1;
    public static final int RAGDOLL_TURN_Y = 2;
    public static final int RAGDOLL_TURN_Z = 3;
    public static final float RAGDOLL_HALF_ANGLES = 2f;
    public static final int RAGDOLL_CAST_BALLS = 4;

    // Ragdoll
    public static final float RAGDOLL_INERTIA_SHARE = 0.4f;
    public static final float RAGDOLL_SLEEP_SECONDS = 0.6f;

    // Ragdoll Step Branch
    public static final int RAGDOLL_SUBSTEPS = 10;
    public static final int RAGDOLL_GROUND_PROBE_CELLS = 3;
    public static final float RAGDOLL_BOUNDS_MARGIN_METERS = 0.75f;
    public static final float RAGDOLL_SUPPORT_MARGIN_METERS = 0.05f;
    public static final float RAGDOLL_GAP_EPSILON_METERS = 0.00001f;
    public static final float RAGDOLL_LIFT_MAX_METERS = 0.02f;
    public static final float RAGDOLL_DRAG = 0.4f;
    public static final float RAGDOLL_SPIN_DRAG = 3f;
    public static final float RAGDOLL_WET_DRAG = 3f;
    public static final float RAGDOLL_WET_WEIGHT_SHARE = 0.15f;
    public static final float RAGDOLL_SPEED_MAX = 20f;
    public static final float RAGDOLL_FRICTION = 0.7f;
    public static final float RAGDOLL_BEND_STIFFNESS = 0.5f;
    public static final float RAGDOLL_HOLD_SPEED = 5f;
    public static final float RAGDOLL_STILL_SPEED = 0.08f;
    public static final float RAGDOLL_STILL_SPIN = 0.6f;
}
