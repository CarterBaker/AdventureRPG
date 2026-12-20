package application.bootstrap.physicspipeline.movementmanager;

import application.bootstrap.entitypipeline.entity.EntityInputHandle;
import application.bootstrap.entitypipeline.entity.EntityInstance;
import application.bootstrap.entitypipeline.entity.EntityState;
import application.bootstrap.entitypipeline.entity.EntityStateHandle;
import application.bootstrap.entitypipeline.statistics.StatisticsHandle;
import application.bootstrap.physicspipeline.PhysicsSetting;
import application.bootstrap.progressionpipeline.statmanager.StatManager;
import engine.root.BranchPackage;
import engine.util.mathematics.vectors.Vector2;
import engine.util.mathematics.vectors.Vector3;

public class MovementBranch extends BranchPackage {

    /*
     * Computes horizontal movement displacement each frame from the entity's
     * EntityInputHandle. Smoothly accelerates toward target velocity via lerp.
     * Y axis is not touched — owned by GravityBranch on land/air and by
     * SwimBranch once genuinely submerged (see MovementManager).
     * dragMultiplier scales the *target* speed rather than the resulting
     * displacement, so accel/decel still ramps smoothly, just toward a lower
     * terminal speed — see SwimBranch for how that multiplier is derived from
     * viscosity. Every speed is scaled by the entity's move speed stat.
     */

    // Internal
    private StatManager statManager;

    // Settings
    private float movementAcceleration;
    private float movementScale;

    // Cached Vectors
    private Vector3 forward;
    private Vector3 right;

    // Internal \\

    @Override
    protected void create() {

        // Settings
        this.movementAcceleration = PhysicsSetting.MOVEMENT_ACCELERATION;
        this.movementScale = PhysicsSetting.MOVEMENT_SCALE;

        // Cached Vectors
        this.forward = new Vector3();
        this.right = new Vector3();
    }

    @Override
    protected void get() {

        // Internal
        this.statManager = get(StatManager.class);
    }

    // Movement \\

    void calculate(Vector3 movement, EntityInstance entityInstance, float dragMultiplier, boolean swimming) {

        EntityStateHandle entityStateHandle = entityInstance.getEntityStateHandle();
        StatisticsHandle statisticsHandle = entityInstance.getStatisticsHandle();
        EntityInputHandle entityInputHandle = entityInstance.getEntityInputHandle();
        Vector2 vel = entityStateHandle.getHorizontalVelocity();
        Vector3 facing = entityInputHandle.getFacingDirection();
        float delta = internal.getDeltaTime();

        forward.x = facing.x;
        forward.y = 0f;
        forward.z = facing.z;
        forward.normalize();

        right.x = -forward.z;
        right.y = 0f;
        right.z = forward.x;

        int inputX = entityInputHandle.getHorizontalX();
        int inputZ = entityInputHandle.getHorizontalZ();

        // Target direction from input
        float targetX = forward.x * inputZ + right.x * inputX;
        float targetZ = forward.z * inputZ + right.z * inputX;

        // Normalize target direction
        float len = (float) Math.sqrt(targetX * targetX + targetZ * targetZ);

        if (len > 0f) {
            targetX /= len;
            targetZ /= len;
        }

        float speed = selectSpeed(swimming, entityStateHandle.getMovementState(), statisticsHandle)
                * Math.max(0f, entityInstance.getStat(statManager.getMoveSpeedStatID()))
                * movementScale
                * dragMultiplier;

        targetX *= speed;
        targetZ *= speed;

        float lerpFactor = Math.min(1f, delta * movementAcceleration);

        vel.x += (targetX - vel.x) * lerpFactor;
        vel.y += (targetZ - vel.y) * lerpFactor;

        movement.x = vel.x * delta;
        movement.z = vel.y * delta;
    }

    // Speed \\

    private float selectSpeed(boolean swimming, EntityState state, StatisticsHandle statisticsHandle) {

        if (swimming)
            return statisticsHandle.getSwimSpeed();

        return switch (state) {
            case WALKING -> statisticsHandle.getWalkSpeed();
            case MOVING -> statisticsHandle.getMovementSpeed();
            case RUNNING -> statisticsHandle.getSprintSpeed();
            case JUMPING, FALLING -> statisticsHandle.getMovementSpeed();
            default -> statisticsHandle.getMovementSpeed();
        };
    }
}