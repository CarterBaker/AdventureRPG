package application.bootstrap.physicspipeline.movementmanager;

import application.bootstrap.entitypipeline.entity.EntityInstance;
import application.bootstrap.entitypipeline.entity.EntityState;
import application.bootstrap.entitypipeline.entity.EntityStateHandle;
import application.bootstrap.physicspipeline.PhysicsSetting;
import engine.root.BranchPackage;
import engine.util.mathematics.curves.CurveUtility;
import engine.util.mathematics.vectors.Vector3;

public class LedgeBranch extends BranchPackage {

    /*
     * Climbs ledges a stair step cannot. An entity on the ground that walks
     * into a ledge above a stair step but no higher than the clamber height
     * clambers up it with its hands; one in the air, jumping or falling, that
     * meets a wall whose ledge its arms reach above its head grabs the edge
     * and mantles up, lower ledges met in the air clambered as from the
     * ground. tryStart() finds the ledge through BlockCollisionBranch, which
     * sweeps the rise and the step onto it clear before the climb begins, and
     * starts it in its state with its fall forgotten, so a grab never lands
     * as a fall, rising a hair past the ledge so the step onto it never
     * catches its edge. advance() lays the climb's movement for the frame: the rise
     * eased over its span of the duration, then the step onto the ledge over
     * its own, each written as what is left of its target so a step a corner
     * held back is made up once the body clears it. settle() records what the
     * collision let through, drops the entity into a fall when its rise
     * stalls against something set in its way, and stands it on the ledge
     * once the duration has run. The animation tree plays the state's clip
     * for exactly that duration.
     */

    // Internal
    private BlockCollisionBranch blockCollisionBranch;

    // Settings
    private float stepHeight;
    private float clamberHeight;
    private float armReach;
    private float forwardBlocks;
    private float blockedShare;
    private float stallShare;
    private float clearance;

    // Scratch
    private Vector3 probePosition;

    // Internal \\

    @Override
    protected void create() {

        // Settings
        this.stepHeight = PhysicsSetting.STEP_UP_HEIGHT_BLOCKS;
        this.clamberHeight = PhysicsSetting.LEDGE_CLAMBER_HEIGHT_BLOCKS;
        this.armReach = PhysicsSetting.LEDGE_ARM_REACH_BLOCKS;
        this.forwardBlocks = PhysicsSetting.LEDGE_FORWARD_BLOCKS;
        this.blockedShare = PhysicsSetting.LEDGE_BLOCKED_SHARE;
        this.stallShare = PhysicsSetting.LEDGE_STALL_SHARE;
        this.clearance = PhysicsSetting.LEDGE_CLEARANCE_BLOCKS;

        // Scratch
        this.probePosition = new Vector3();
    }

    @Override
    protected void get() {
        this.blockCollisionBranch = get(BlockCollisionBranch.class);
    }

    // Start \\

    boolean tryStart(Vector3 position, Vector3 intended, Vector3 moved, EntityInstance entityInstance) {

        EntityStateHandle entityStateHandle = entityInstance.getEntityStateHandle();

        if (!entityInstance.getEntityInputHandle().hasHorizontalInput())
            return false;

        float intendedDistance = horizontalDistance(intended.x, intended.z);

        if (intendedDistance <= 0f
                || horizontalDistance(moved.x, moved.z) > intendedDistance * blockedShare)
            return false;

        boolean grounded = entityStateHandle.isGrounded();
        float maxRise = grounded ? clamberHeight : entityInstance.getSize().y + armReach;
        float forwardX = intended.x / intendedDistance * forwardBlocks;
        float forwardZ = intended.z / intendedDistance * forwardBlocks;

        probePosition.set(position).add(moved);

        float rise = blockCollisionBranch.resolveLedge(probePosition, entityInstance, forwardX, forwardZ, maxRise);

        if (rise <= stepHeight)
            return false;

        EntityState ledgeState = rise <= clamberHeight ? EntityState.CLAMBERING : EntityState.MANTLING;

        entityStateHandle.startLedge(ledgeState, rise + clearance, forwardX, forwardZ);
        entityStateHandle.getGravityVelocity().set(0f, 0f, 0f);
        entityStateHandle.getHorizontalVelocity().set(0f, 0f);
        entityStateHandle.setHeard(false, 0f, entityStateHandle.isHeardInLiquid());

        return true;
    }

    // Climb \\

    void advance(Vector3 movement, EntityInstance entityInstance) {

        EntityStateHandle entityStateHandle = entityInstance.getEntityStateHandle();
        boolean mantling = entityStateHandle.getMovementState() == EntityState.MANTLING;
        float time = entityStateHandle.getLedgeTime() + internal.getDeltaTime();
        float share = Math.min(time / resolveDuration(mantling), 1f);

        entityStateHandle.setLedgeTime(time);

        float rise = mantling
                ? ease(share, PhysicsSetting.LEDGE_MANTLE_RISE_START, PhysicsSetting.LEDGE_MANTLE_RISE_END)
                : ease(share, PhysicsSetting.LEDGE_CLAMBER_RISE_START, PhysicsSetting.LEDGE_CLAMBER_RISE_END);
        float forward = mantling
                ? ease(share, PhysicsSetting.LEDGE_MANTLE_FORWARD_START, PhysicsSetting.LEDGE_MANTLE_FORWARD_END)
                : ease(share, PhysicsSetting.LEDGE_CLAMBER_FORWARD_START, PhysicsSetting.LEDGE_CLAMBER_FORWARD_END);
        float stepShare = forward - entityStateHandle.getLedgeAdvanced();

        movement.set(
                entityStateHandle.getLedgeForwardX() * stepShare,
                entityStateHandle.getLedgeRise() * (rise - entityStateHandle.getLedgeRisen()),
                entityStateHandle.getLedgeForwardZ() * stepShare);
    }

    void settle(Vector3 intended, Vector3 moved, EntityInstance entityInstance) {

        EntityStateHandle entityStateHandle = entityInstance.getEntityStateHandle();
        float rise = entityStateHandle.getLedgeRise();
        float forward = horizontalDistance(entityStateHandle.getLedgeForwardX(), entityStateHandle.getLedgeForwardZ());

        if (intended.y > 0f && moved.y < intended.y * stallShare) {
            entityStateHandle.setMovementState(EntityState.FALLING);
            return;
        }

        float risen = entityStateHandle.getLedgeRisen() + moved.y / rise;
        float advanced = entityStateHandle.getLedgeAdvanced() + horizontalDistance(moved.x, moved.z) / forward;

        entityStateHandle.setLedgeProgress(risen, advanced);

        boolean mantling = entityStateHandle.getMovementState() == EntityState.MANTLING;

        if (entityStateHandle.getLedgeTime() >= resolveDuration(mantling))
            entityStateHandle.setMovementState(EntityState.IDLE);
    }

    // Utility \\

    private float resolveDuration(boolean mantling) {
        return mantling ? PhysicsSetting.LEDGE_MANTLE_DURATION : PhysicsSetting.LEDGE_CLAMBER_DURATION;
    }

    private float ease(float share, float start, float end) {
        return CurveUtility.smoothstepClamped((share - start) / (end - start));
    }

    private float horizontalDistance(float x, float z) {
        return (float) Math.sqrt(x * x + z * z);
    }
}
