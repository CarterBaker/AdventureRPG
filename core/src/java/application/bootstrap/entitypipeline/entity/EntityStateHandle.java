package application.bootstrap.entitypipeline.entity;

import engine.root.HandlePackage;
import engine.util.mathematics.vectors.Vector2;
import engine.util.mathematics.vectors.Vector3;

public class EntityStateHandle extends HandlePackage {

    /*
     * Per-entity movement state: movement state, gravity and horizontal
     * velocity, jump start, liquid contact, cosmetic ground offset, the speeds
     * actually travelled last frame, body yaw and look angles written by
     * FacingBranch, and what MovementSoundBranch last heard of it — the stride
     * walked since its last step, whether it was in the air and how fast it
     * fell, and whether it was in water. It also keeps the breath left and the
     * time held since the last tick a spent breath cost, for HazardBranch, the
     * time since the planet around it was last felt, for ExposureBranch, and
     * the ledge climb under way, for LedgeBranch: how far it rises and steps
     * onto the ledge, how much of each it has made and how long it has taken.
     * Lives on EntityInstance.
     */

    // State
    private EntityState movementState;

    // Velocity
    private Vector3 gravityVelocity;
    private Vector2 horizontalVelocity;
    private long jumpStartTime;
    private float horizontalSpeed;
    private float verticalSpeed;

    // Facing
    private float bodyYaw;
    private float bodyYawRate;
    private float lookPitch;
    private float lookYaw;

    // Liquid
    private boolean inLiquid;

    // Breath
    private float breath;
    private float breathTickTime;
    private float exposureTickTime;

    // Ground Offset
    private float groundOffset;

    // Ledge
    private float ledgeRise;
    private float ledgeForwardX;
    private float ledgeForwardZ;
    private float ledgeRisen;
    private float ledgeAdvanced;
    private float ledgeTime;

    // Sound
    private float stepStride;
    private boolean rightStep;
    private boolean heardAirborne;
    private float heardFallSpeed;
    private boolean heardInLiquid;

    // Internal \\

    @Override
    protected void create() {

        // State
        this.movementState = EntityState.IDLE;

        // Velocity
        this.gravityVelocity = new Vector3();
        this.horizontalVelocity = new Vector2();
        this.jumpStartTime = 0L;
        this.horizontalSpeed = 0f;
        this.verticalSpeed = 0f;

        // Facing
        this.bodyYaw = 0f;
        this.bodyYawRate = 0f;
        this.lookPitch = 0f;
        this.lookYaw = 0f;

        // Liquid
        this.inLiquid = false;

        // Breath
        this.breath = 1f;
        this.breathTickTime = 0f;
        this.exposureTickTime = 0f;

        // Ground Offset
        this.groundOffset = 0f;

        // Ledge
        this.ledgeRise = 0f;
        this.ledgeForwardX = 0f;
        this.ledgeForwardZ = 0f;
        this.ledgeRisen = 0f;
        this.ledgeAdvanced = 0f;
        this.ledgeTime = 0f;

        // Sound
        this.stepStride = 0f;
        this.rightStep = false;
        this.heardAirborne = false;
        this.heardFallSpeed = 0f;
        this.heardInLiquid = false;
    }

    // Utility \\

    public boolean isGrounded() {
        return !isJumping()
                && !isSwimming()
                && !isLedging()
                && movementState != EntityState.FALLING;
    }

    public boolean isLedging() {
        return movementState == EntityState.CLAMBERING
                || movementState == EntityState.MANTLING;
    }

    public boolean isSwimming() {
        return switch (movementState) {
            case SWIMMING, TREADING, UNDERWATER_SWIMMING, UNDERWATER_TREADING, DIVING, SURFACING -> true;
            default -> false;
        };
    }

    public boolean isJumping() {
        return movementState == EntityState.JUMPING
                || movementState == EntityState.WATER_JUMPING
                || movementState == EntityState.WATER_LEAPING;
    }

    // Accessible \\

    public EntityState getMovementState() {
        return movementState;
    }

    public void setMovementState(EntityState movementState) {
        this.movementState = movementState;
    }

    public Vector3 getGravityVelocity() {
        return gravityVelocity;
    }

    public Vector2 getHorizontalVelocity() {
        return horizontalVelocity;
    }

    public long getJumpStartTime() {
        return jumpStartTime;
    }

    public void setJumpStartTime(long jumpStartTime) {
        this.jumpStartTime = jumpStartTime;
    }

    public float getHorizontalSpeed() {
        return horizontalSpeed;
    }

    public float getVerticalSpeed() {
        return verticalSpeed;
    }

    public void setSpeed(float horizontalSpeed, float verticalSpeed) {

        this.horizontalSpeed = horizontalSpeed;
        this.verticalSpeed = verticalSpeed;
    }

    public float getBodyYaw() {
        return bodyYaw;
    }

    public float getBodyYawRate() {
        return bodyYawRate;
    }

    public void setBodyYaw(float bodyYaw, float bodyYawRate) {

        this.bodyYaw = bodyYaw;
        this.bodyYawRate = bodyYawRate;
    }

    public float getLookPitch() {
        return lookPitch;
    }

    public float getLookYaw() {
        return lookYaw;
    }

    public void setLook(float lookPitch, float lookYaw) {

        this.lookPitch = lookPitch;
        this.lookYaw = lookYaw;
    }

    public boolean isInLiquid() {
        return inLiquid;
    }

    public void setInLiquid(boolean inLiquid) {
        this.inLiquid = inLiquid;
    }

    public float getBreath() {
        return breath;
    }

    public void setBreath(float breath) {
        this.breath = breath;
    }

    public float getBreathTickTime() {
        return breathTickTime;
    }

    public void setBreathTickTime(float breathTickTime) {
        this.breathTickTime = breathTickTime;
    }

    public float getExposureTickTime() {
        return exposureTickTime;
    }

    public void setExposureTickTime(float exposureTickTime) {
        this.exposureTickTime = exposureTickTime;
    }

    public float getGroundOffset() {
        return groundOffset;
    }

    public void setGroundOffset(float groundOffset) {
        this.groundOffset = groundOffset;
    }

    public void startLedge(EntityState ledgeState, float rise, float forwardX, float forwardZ) {

        this.movementState = ledgeState;
        this.ledgeRise = rise;
        this.ledgeForwardX = forwardX;
        this.ledgeForwardZ = forwardZ;
        this.ledgeRisen = 0f;
        this.ledgeAdvanced = 0f;
        this.ledgeTime = 0f;
    }

    public float getLedgeRise() {
        return ledgeRise;
    }

    public float getLedgeForwardX() {
        return ledgeForwardX;
    }

    public float getLedgeForwardZ() {
        return ledgeForwardZ;
    }

    public float getLedgeRisen() {
        return ledgeRisen;
    }

    public float getLedgeAdvanced() {
        return ledgeAdvanced;
    }

    public void setLedgeProgress(float ledgeRisen, float ledgeAdvanced) {

        this.ledgeRisen = ledgeRisen;
        this.ledgeAdvanced = ledgeAdvanced;
    }

    public float getLedgeTime() {
        return ledgeTime;
    }

    public void setLedgeTime(float ledgeTime) {
        this.ledgeTime = ledgeTime;
    }

    public float getStepStride() {
        return stepStride;
    }

    public void setStepStride(float stepStride) {
        this.stepStride = stepStride;
    }

    public boolean isRightStep() {
        return rightStep;
    }

    public void setRightStep(boolean rightStep) {
        this.rightStep = rightStep;
    }

    public boolean isHeardAirborne() {
        return heardAirborne;
    }

    public float getHeardFallSpeed() {
        return heardFallSpeed;
    }

    public boolean isHeardInLiquid() {
        return heardInLiquid;
    }

    public void setHeard(boolean heardAirborne, float heardFallSpeed, boolean heardInLiquid) {

        this.heardAirborne = heardAirborne;
        this.heardFallSpeed = heardFallSpeed;
        this.heardInLiquid = heardInLiquid;
    }
}
