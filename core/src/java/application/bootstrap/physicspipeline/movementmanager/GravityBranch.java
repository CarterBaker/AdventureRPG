package application.bootstrap.physicspipeline.movementmanager;

import application.bootstrap.entitypipeline.behavior.BehaviorHandle;
import application.bootstrap.entitypipeline.entity.EntityInputHandle;
import application.bootstrap.entitypipeline.entity.EntityInstance;
import application.bootstrap.entitypipeline.entity.EntityState;
import application.bootstrap.entitypipeline.entity.EntityStateHandle;
import application.bootstrap.physicspipeline.PhysicsSetting;
import application.bootstrap.vehiclepipeline.vehiclemanager.VehicleRiderSystem;
import application.bootstrap.worldpipeline.world.WorldHandle;
import engine.root.BranchPackage;
import engine.root.EngineSetting;
import engine.util.mathematics.vectors.Vector3;

public class GravityBranch extends BranchPackage {

    /*
     * Applies gravity and jump force along the world's gravity direction, as
     * strong as the world pulls or as a vehicle's gravity drive has it.
     * jump() is the single place a jump impulse starts, with the height already
     * adjusted for water by SwimBranch. Landing settles to IDLE, and a grounded
     * entity only turns FALLING past GROUNDED_FALL_SPEED so stepping down keeps
     * its stride. land() settles an entity that a vehicle's deck caught, whose
     * fall the block grid never saw stop.
     */

    // Internal
    private VehicleRiderSystem vehicleRiderSystem;

    // Settings
    private float gravityForce;
    private float jumpScale;
    private float jumpHoldFraction;
    private float groundedFallSpeed;

    // Internal \\

    @Override
    protected void create() {

        // Settings
        this.gravityForce = PhysicsSetting.GRAVITY_FORCE;
        this.jumpScale = PhysicsSetting.JUMP_SCALE;
        this.jumpHoldFraction = PhysicsSetting.JUMP_HOLD_FRACTION;
        this.groundedFallSpeed = PhysicsSetting.GROUNDED_FALL_SPEED;
    }

    @Override
    protected void get() {
        this.vehicleRiderSystem = get(VehicleRiderSystem.class);
    }

    // Gravity \\

    void calculate(Vector3 movement, EntityInstance entityInstance, float jumpHeight) {

        EntityStateHandle entityStateHandle = entityInstance.getEntityStateHandle();
        BehaviorHandle behaviorHandle = entityInstance.getBehaviorHandle();
        WorldHandle worldHandle = entityInstance.getWorldHandle();
        EntityInputHandle entityInputHandle = entityInstance.getEntityInputHandle();
        Vector3 gravVel = entityStateHandle.getGravityVelocity();
        Vector3 gravDir = worldHandle.getGravityDirection();
        float delta = internal.getDeltaTime();
        float gravMult = vehicleRiderSystem.resolveGravityMultiplier(entityInstance);
        int verticalInput = entityInputHandle.getVertical();
        float gravLen = calculateGravityLength(gravDir);
        float jumpImpulse = calculateJumpImpulse(entityInstance, jumpHeight);

        if (verticalInput == 1 && entityStateHandle.isGrounded())
            jump(entityInstance, jumpHeight, EntityState.JUMPING);

        if (verticalInput == 1 && !entityStateHandle.isGrounded()) {
            float elapsed = (internal.getTime()
                    - entityStateHandle.getJumpStartTime()) / EngineSetting.MILLIS_PER_SECOND_FLOAT;

            if (elapsed < behaviorHandle.getJumpDuration()) {
                float holdForce = (jumpImpulse * jumpHoldFraction) * delta;

                gravVel.x += (-gravDir.x / gravLen) * holdForce;
                gravVel.y += (-gravDir.y / gravLen) * holdForce;
                gravVel.z += (-gravDir.z / gravLen) * holdForce;
            }
        }

        gravVel.x += gravDir.x * gravMult * gravityForce * delta;
        gravVel.y += gravDir.y * gravMult * gravityForce * delta;
        gravVel.z += gravDir.z * gravMult * gravityForce * delta;

        if (!entityStateHandle.isGrounded()) {
            float dot = gravVel.x * gravDir.x
                    + gravVel.y * gravDir.y
                    + gravVel.z * gravDir.z;

            if (dot >= 0f)
                entityStateHandle.setMovementState(EntityState.FALLING);
            else if (!entityStateHandle.isJumping())
                entityStateHandle.setMovementState(EntityState.JUMPING);
        }

        // Write displacement into shared movement vector
        movement.x += gravVel.x * delta;
        movement.y += gravVel.y * delta;
        movement.z += gravVel.z * delta;
    }

    void postCollision(Vector3 pre, Vector3 post, EntityInstance entityInstance) {

        EntityStateHandle entityStateHandle = entityInstance.getEntityStateHandle();
        Vector3 gravDir = entityInstance.getWorldHandle().getGravityDirection();
        Vector3 gravVel = entityStateHandle.getGravityVelocity();

        boolean blocked = false;
        boolean movingWithGravity = false;

        if (gravDir.x != 0f
                && Math.abs(pre.x) > PhysicsSetting.GRAVITY_BLOCK_EPSILON
                && Math.abs(post.x) < PhysicsSetting.GRAVITY_BLOCK_EPSILON) {
            blocked = true;
            movingWithGravity = gravVel.x * gravDir.x > 0f;
            gravVel.x = 0f;
        }

        if (gravDir.y != 0f
                && Math.abs(pre.y) > PhysicsSetting.GRAVITY_BLOCK_EPSILON
                && Math.abs(post.y) < PhysicsSetting.GRAVITY_BLOCK_EPSILON) {
            blocked = true;
            movingWithGravity = gravVel.y * gravDir.y > 0f;
            gravVel.y = 0f;
        }

        if (gravDir.z != 0f
                && Math.abs(pre.z) > PhysicsSetting.GRAVITY_BLOCK_EPSILON
                && Math.abs(post.z) < PhysicsSetting.GRAVITY_BLOCK_EPSILON) {
            blocked = true;
            movingWithGravity = gravVel.z * gravDir.z > 0f;
            gravVel.z = 0f;
        }

        if (!blocked) {
            resolveUnsupported(entityStateHandle, gravVel, gravDir);
            return;
        }

        if (!movingWithGravity)
            entityStateHandle.setMovementState(EntityState.FALLING);
        else if (!entityStateHandle.isGrounded())
            entityStateHandle.setMovementState(EntityState.IDLE);
    }

    void land(EntityInstance entityInstance) {

        EntityStateHandle entityStateHandle = entityInstance.getEntityStateHandle();

        entityStateHandle.getGravityVelocity().set(0f, 0f, 0f);

        if (!entityStateHandle.isGrounded())
            entityStateHandle.setMovementState(EntityState.IDLE);
    }

    private void resolveUnsupported(EntityStateHandle entityStateHandle, Vector3 gravVel, Vector3 gravDir) {

        if (!entityStateHandle.isGrounded())
            return;

        float fallSpeed = (gravVel.x * gravDir.x + gravVel.y * gravDir.y + gravVel.z * gravDir.z)
                / calculateGravityLength(gravDir);

        if (fallSpeed > groundedFallSpeed)
            entityStateHandle.setMovementState(EntityState.FALLING);
    }

    // Jump \\

    void jump(EntityInstance entityInstance, float jumpHeight, EntityState jumpState) {

        EntityStateHandle entityStateHandle = entityInstance.getEntityStateHandle();
        WorldHandle worldHandle = entityInstance.getWorldHandle();
        Vector3 gravVel = entityStateHandle.getGravityVelocity();
        Vector3 gravDir = worldHandle.getGravityDirection();
        float gravLen = calculateGravityLength(gravDir);
        float jumpImpulse = calculateJumpImpulse(entityInstance, jumpHeight);

        gravVel.x = (-gravDir.x / gravLen) * jumpImpulse;
        gravVel.y = (-gravDir.y / gravLen) * jumpImpulse;
        gravVel.z = (-gravDir.z / gravLen) * jumpImpulse;

        entityStateHandle.setJumpStartTime(internal.getTime());
        entityStateHandle.setMovementState(jumpState);
    }

    private float calculateJumpImpulse(EntityInstance entityInstance, float jumpHeight) {
        return (float) Math.sqrt(PhysicsSetting.FALL_SPEED_SQUARED_FACTOR * gravityForce
                * vehicleRiderSystem.resolveGravityMultiplier(entityInstance) * jumpHeight) * jumpScale;
    }

    private float calculateGravityLength(Vector3 gravDir) {

        float gravLen = (float) Math.sqrt(
                gravDir.x * gravDir.x + gravDir.y * gravDir.y + gravDir.z * gravDir.z);

        return gravLen == 0f ? 1f : gravLen;
    }
}