package application.bootstrap.physicspipeline.movementmanager;

import application.bootstrap.combatpipeline.combatmanager.CombatManager;
import application.bootstrap.entitypipeline.entity.EntityInstance;
import application.bootstrap.entitypipeline.entity.EntityStateHandle;
import application.bootstrap.physicspipeline.PhysicsSetting;
import application.bootstrap.physicspipeline.util.SubBlockSampleUtility;
import application.bootstrap.progressionpipeline.damagetypemanager.DamageTypeManager;
import application.bootstrap.progressionpipeline.statmanager.StatManager;
import application.bootstrap.worldpipeline.blockmanager.BlockManager;
import application.bootstrap.worldpipeline.worldstreammanager.WorldStreamManager;
import engine.root.BranchPackage;
import engine.root.EngineSetting;
import engine.util.mathematics.vectors.Vector3;

class HazardBranch extends BranchPackage {

    /*
     * Hurts an entity for what its movement just led it into, through the one
     * damage path every blow takes, each hurt a share of its health with no
     * source: a landing on anything but water, by how fast it fell against
     * the speed of a fall from the safe and the lethal heights, read from the
     * landing MovementSoundBranch is about to hear; and a breath held while
     * the water closes over its eyes or its head lies buried in a solid
     * block, which once spent drowns or smothers it a share each tick. Breath
     * comes back once the head is clear. Every entity moves through here,
     * players and NPCs alike.
     */

    // Internal
    private CombatManager combatManager;
    private DamageTypeManager damageTypeManager;
    private StatManager statManager;
    private WorldStreamManager worldStreamManager;
    private BlockManager blockManager;

    // Cached Vectors
    private Vector3 still;

    // Internal \\

    @Override
    protected void create() {

        // Cached Vectors
        this.still = new Vector3();
    }

    @Override
    protected void get() {

        this.combatManager = get(CombatManager.class);
        this.damageTypeManager = get(DamageTypeManager.class);
        this.statManager = get(StatManager.class);
        this.worldStreamManager = get(WorldStreamManager.class);
        this.blockManager = get(BlockManager.class);
    }

    // Update \\

    void update(
            EntityInstance entityInstance,
            boolean inWater,
            boolean swimming,
            boolean climbing,
            boolean eyeSubmerged) {

        EntityStateHandle entityStateHandle = entityInstance.getEntityStateHandle();
        boolean airborne = !entityStateHandle.isGrounded() && !swimming && !climbing;

        if (!airborne && entityStateHandle.isHeardAirborne() && !inWater)
            land(entityInstance, entityStateHandle.getHeardFallSpeed());

        breathe(entityInstance, entityStateHandle, eyeSubmerged);
    }

    // Fall \\

    private void land(EntityInstance entityInstance, float speed) {

        float pull = PhysicsSetting.FALL_SPEED_SQUARED_FACTOR * PhysicsSetting.GRAVITY_FORCE
                * entityInstance.getWorldHandle().getGravityMultiplier();
        float safe = pull * PhysicsSetting.FALL_SAFE_BLOCKS;
        float lethal = pull * PhysicsSetting.FALL_LETHAL_BLOCKS;
        float energy = speed * speed;

        if (energy <= safe)
            return;

        hurt(entityInstance, (energy - safe) / (lethal - safe), damageTypeManager.getFallDamageTypeID());
    }

    // Breath \\

    private void breathe(EntityInstance entityInstance, EntityStateHandle entityStateHandle, boolean eyeSubmerged) {

        float deltaTime = internal.getDeltaTime();
        boolean buried = !eyeSubmerged && isHeadBuried(entityInstance);

        if (!eyeSubmerged && !buried) {
            entityStateHandle.setBreath(Math.min(1f, entityStateHandle.getBreath()
                    + deltaTime / PhysicsSetting.BREATH_RECOVER_SECONDS));
            entityStateHandle.setBreathTickTime(0f);
            return;
        }

        float breath = Math.max(0f, entityStateHandle.getBreath() - deltaTime / PhysicsSetting.BREATH_HOLD_SECONDS);

        entityStateHandle.setBreath(breath);

        if (breath > 0f)
            return;

        float held = entityStateHandle.getBreathTickTime() + deltaTime;

        if (held >= PhysicsSetting.BREATH_TICK_SECONDS) {
            held -= PhysicsSetting.BREATH_TICK_SECONDS;
            hurt(
                    entityInstance,
                    PhysicsSetting.BREATH_SHARE_PER_TICK,
                    eyeSubmerged
                            ? damageTypeManager.getDrowningDamageTypeID()
                            : damageTypeManager.getAsphyxiationDamageTypeID());
        }

        entityStateHandle.setBreathTickTime(held);
    }

    private boolean isHeadBuried(EntityInstance entityInstance) {

        Vector3 position = entityInstance.getWorldPositionStruct().getPosition();
        Vector3 size = entityInstance.getSize();

        return SubBlockSampleUtility.isSolid(
                worldStreamManager,
                blockManager,
                entityInstance.getWorldPositionStruct().getChunkCoordinate(),
                SubBlockSampleUtility.toSub(position.x + size.x * EngineSetting.HALF),
                SubBlockSampleUtility.toSub(position.y + entityInstance.getEyeHeight()),
                SubBlockSampleUtility.toSub(position.z + size.z * EngineSetting.HALF));
    }

    // Hurt \\

    private void hurt(EntityInstance entityInstance, float share, short damageTypeID) {
        combatManager.damage(
                null,
                entityInstance,
                share * entityInstance.getStat(statManager.getHealthStatID()),
                damageTypeID,
                still);
    }
}
