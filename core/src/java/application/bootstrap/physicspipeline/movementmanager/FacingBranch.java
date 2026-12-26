package application.bootstrap.physicspipeline.movementmanager;

import application.bootstrap.entitypipeline.entity.EntityInputHandle;
import application.bootstrap.entitypipeline.entity.EntityInstance;
import application.bootstrap.entitypipeline.entity.EntityStateHandle;
import application.bootstrap.physicspipeline.PhysicsSetting;
import engine.root.BranchPackage;
import engine.root.EngineSetting;
import engine.util.mathematics.vectors.Vector2;
import engine.util.mathematics.vectors.Vector3;

public class FacingBranch extends BranchPackage {

    /*
     * Turns an entity's body smoothly toward its travel direction, or its
     * facing while strafing, at the behavior's turn responsiveness, and records
     * a smoothed turn rate. A twisting entity standing still keeps its feet
     * planted while it looks around, turning only far enough to hold its look
     * within the twist limit. Resolves look pitch and yaw relative to the body
     * in degrees, using the render yaw convention.
     */

    // Update \\

    void update(EntityInstance entityInstance) {

        EntityStateHandle entityStateHandle = entityInstance.getEntityStateHandle();
        EntityInputHandle entityInputHandle = entityInstance.getEntityInputHandle();
        Vector3 facing = entityInputHandle.getFacingDirection();
        float delta = internal.getDeltaTime();

        float facingYaw = toYaw(facing.x, facing.z);
        float bodyYaw = entityStateHandle.getBodyYaw();
        float targetYaw = resolveTargetYaw(entityStateHandle, entityInputHandle, facingYaw, bodyYaw);
        float smoothing = Math.min(1f, delta * entityInstance.getBehaviorHandle().getTurnResponsiveness());
        float step = wrapDegrees(targetYaw - bodyYaw) * smoothing;
        float nextYaw = wrapDegrees(bodyYaw + step);

        entityStateHandle.setBodyYaw(nextYaw, resolveTurnRate(entityStateHandle, step, delta));
        entityStateHandle.setLook(toPitch(facing), wrapDegrees(facingYaw - nextYaw));
    }

    void turn(EntityInstance entityInstance) {

        Vector3 facing = entityInstance.getEntityInputHandle().getFacingDirection();

        entityInstance.getEntityStateHandle().setBodyYaw(toYaw(facing.x, facing.z), 0f);
        entityInstance.getEntityStateHandle().setLook(toPitch(facing), 0f);
    }

    private float resolveTargetYaw(
            EntityStateHandle entityStateHandle,
            EntityInputHandle entityInputHandle,
            float facingYaw,
            float bodyYaw) {

        if (entityInputHandle.isStrafe())
            return entityInputHandle.isTwist() && !entityInputHandle.hasHorizontalInput()
                    ? resolveTwistYaw(facingYaw, bodyYaw)
                    : facingYaw;

        Vector2 velocity = entityStateHandle.getHorizontalVelocity();
        float speed = (float) Math.sqrt(velocity.x * velocity.x + velocity.y * velocity.y);

        if (!entityInputHandle.hasHorizontalInput() || speed < PhysicsSetting.FACING_VELOCITY_EPSILON)
            return bodyYaw;

        return toYaw(velocity.x, velocity.y);
    }

    private float resolveTwistYaw(float facingYaw, float bodyYaw) {

        float twist = wrapDegrees(facingYaw - bodyYaw);
        float limit = PhysicsSetting.FACING_TWIST_LIMIT_DEGREES;

        if (Math.abs(twist) <= limit)
            return bodyYaw;

        return wrapDegrees(facingYaw - Math.copySign(limit, twist));
    }

    private float resolveTurnRate(EntityStateHandle entityStateHandle, float step, float delta) {

        if (delta <= 0f)
            return entityStateHandle.getBodyYawRate();

        float previous = entityStateHandle.getBodyYawRate();
        float smoothing = Math.min(1f, delta * PhysicsSetting.TURN_RATE_SMOOTHING);

        return previous + (step / delta - previous) * smoothing;
    }

    // Utility \\

    private static float toYaw(float x, float z) {
        return (float) Math.toDegrees(Math.atan2(x, z));
    }

    private static float toPitch(Vector3 facing) {

        float length = facing.length();

        if (length <= 0f)
            return 0f;

        return (float) Math.toDegrees(Math.asin(Math.max(-1f, Math.min(1f, facing.y / length))));
    }

    private static float wrapDegrees(float degrees) {

        float turn = (float) EngineSetting.DEGREES_PER_FULL_ROTATION;
        float halfTurn = turn / EngineSetting.HALVES_PER_WHOLE_FLOAT;
        float wrapped = degrees % turn;

        if (wrapped > halfTurn)
            return wrapped - turn;

        if (wrapped < -halfTurn)
            return wrapped + turn;

        return wrapped;
    }
}
