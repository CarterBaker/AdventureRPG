package application.bootstrap.physicspipeline.movementmanager;

import application.bootstrap.combatpipeline.combatmanager.CombatManager;
import application.bootstrap.entitypipeline.entity.EntityInstance;
import application.bootstrap.entitypipeline.entity.EntityStateHandle;
import application.bootstrap.entitypipeline.species.SpeciesHandle;
import application.bootstrap.entitypipeline.species.SpeciesTraceStruct;
import application.bootstrap.physicspipeline.PhysicsSetting;
import application.bootstrap.physicspipeline.util.SubBlockSampleUtility;
import application.bootstrap.progressionpipeline.damagetypemanager.DamageTypeManager;
import application.bootstrap.progressionpipeline.statmanager.StatManager;
import application.bootstrap.vehiclepipeline.vehiclemanager.VehicleRiderSystem;
import application.bootstrap.worldpipeline.blockmanager.BlockManager;
import application.bootstrap.worldpipeline.worldstreammanager.WorldStreamManager;
import engine.root.BranchPackage;
import engine.root.EngineSetting;
import engine.util.mathematics.vectors.Vector3;

class HazardBranch extends BranchPackage {

    /*
     * Hurts an entity for what its movement just led it into, through the one damage path every blow takes, each hurt a
     * share of its health with no source: a landing on anything but water, by how fast it fell against the speed of a
     * fall from the safe and the lethal heights, read from the landing MovementSoundBranch is about to hear; and a
     * breath held while there is nothing its species breathes around its head, for a body with lungs the water closing
     * over its eyes, a solid block round its head or air too poor in what it needs, for one with gills being out of the
     * water, which once spent drowns or smothers it a share each tick. Breath comes back once it can breathe again, and
     * nobody holds theirs who carries air of their own. Every entity moves through here, players and NPCs alike.
     */

    // Internal
    private CombatManager combatManager;
    private DamageTypeManager damageTypeManager;
    private StatManager statManager;
    private VehicleRiderSystem vehicleRiderSystem;
    private WorldStreamManager worldStreamManager;
    private BlockManager blockManager;

    // Internal \\

    @Override
    protected void get() {

        this.combatManager = get(CombatManager.class);
        this.damageTypeManager = get(DamageTypeManager.class);
        this.statManager = get(StatManager.class);
        this.vehicleRiderSystem = get(VehicleRiderSystem.class);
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
                * vehicleRiderSystem.resolveGravityMultiplier(entityInstance);
        float safe = pull * PhysicsSetting.FALL_SAFE_BLOCKS;
        float lethal = pull * PhysicsSetting.FALL_LETHAL_BLOCKS;
        float energy = speed * speed;

        if (energy <= safe)
            return;

        combatManager.damageShare(
                entityInstance, (energy - safe) / (lethal - safe), damageTypeManager.getFallDamageTypeID());
    }

    // Breath \\

    private void breathe(EntityInstance entityInstance, EntityStateHandle entityStateHandle, boolean eyeSubmerged) {

        float deltaTime = internal.getDeltaTime();
        boolean buried = !eyeSubmerged && isHeadBuried(entityInstance);

        if (canBreathe(entityInstance, eyeSubmerged, buried)) {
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
            combatManager.damageShare(
                    entityInstance,
                    PhysicsSetting.BREATH_SHARE_PER_TICK,
                    eyeSubmerged
                            ? damageTypeManager.getDrowningDamageTypeID()
                            : damageTypeManager.getAsphyxiationDamageTypeID());
        }

        entityStateHandle.setBreathTickTime(held);
    }

    private boolean canBreathe(EntityInstance entityInstance, boolean eyeSubmerged, boolean buried) {

        SpeciesHandle speciesHandle = entityInstance.getSpeciesHandle();
        SpeciesTraceStruct breathSpeciesTraceStruct = speciesHandle.getBreathSpeciesTraceStruct();

        if (breathSpeciesTraceStruct == null && !speciesHandle.breathesWater()
                || entityInstance.getStat(statManager.getAirSupplyStatID()) > 0f)
            return true;

        if (eyeSubmerged)
            return speciesHandle.breathesWater();

        if (buried)
            return false;

        return vehicleRiderSystem.isSheltered(entityInstance)
                || breathSpeciesTraceStruct != null
                && entityInstance.getWorldHandle().getAtmosphere().resolvePartialPressure(
                breathSpeciesTraceStruct.getParticleID(), ExposureBranch.resolveAltitude(entityInstance))
                >= breathSpeciesTraceStruct.getPartialPressure();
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
}
