package application.bootstrap.physicspipeline;

import application.bootstrap.geometrypipeline.GeometrySetting;

public class PhysicsSetting {

    /*
     * Every constant the physics pipeline owns: movement, ledges, swimming, hazards, facing and free flight.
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
    public static final float FALL_LETHAL_BLOCKS = 32f;
    public static final float FALL_SAFE_BLOCKS = 7f;

    // Facing
    public static final float FACING_TWIST_LIMIT_DEGREES = 60f;
    public static final float FACING_VELOCITY_EPSILON = 0.01f;
    public static final float TURN_RATE_SMOOTHING = 8f;

    // Flight
    public static final float FREE_CAMERA_FLIGHT_SPEED = 12f;
    public static final float FREE_CAMERA_SPRINT_MULTIPLIER = 4f;
}
