package application.bootstrap.combatpipeline.projectilemanager;

import application.bootstrap.combatpipeline.CombatSetting;
import application.bootstrap.combatpipeline.combat.BlowOutcome;
import application.bootstrap.combatpipeline.combat.BlowStruct;
import application.bootstrap.combatpipeline.combatmanager.CombatManager;
import application.bootstrap.combatpipeline.projectile.ProjectileInstance;
import application.bootstrap.entitypipeline.entity.EntityInstance;
import application.bootstrap.geometrypipeline.dynamicgeometrymanager.DynamicGeometryType;
import application.bootstrap.itempipeline.item.ItemInstance;
import application.bootstrap.physicspipeline.PhysicsSetting;
import application.bootstrap.physicspipeline.raycastmanager.RaycastManager;
import application.bootstrap.physicspipeline.util.BlockCastStruct;
import application.bootstrap.physicspipeline.util.SubBlockSampleUtility;
import application.bootstrap.progressionpipeline.ProgressionSetting;
import application.bootstrap.progressionpipeline.damagetypemanager.DamageTypeManager;
import application.bootstrap.progressionpipeline.progressionmanager.ProgressionManager;
import application.bootstrap.progressionpipeline.skillmanager.SkillManager;
import application.bootstrap.progressionpipeline.statmanager.StatManager;
import application.bootstrap.soundpipeline.soundcuemanager.SoundCueManager;
import application.bootstrap.vehiclepipeline.util.VehicleSpaceUtility;
import application.bootstrap.vehiclepipeline.vehicle.VehicleCastStruct;
import application.bootstrap.vehiclepipeline.vehicle.VehicleInstance;
import application.bootstrap.vehiclepipeline.vehiclemanager.VehicleCargoSystem;
import application.bootstrap.vehiclepipeline.vehiclemanager.VehicleManager;
import application.bootstrap.weatherpipeline.snow.SnowHandle;
import application.bootstrap.weatherpipeline.snowmanager.SnowManager;
import application.bootstrap.worldpipeline.block.BlockHandle;
import application.bootstrap.worldpipeline.blockmanager.BlockManager;
import application.bootstrap.worldpipeline.particlemanager.PuffManager;
import application.bootstrap.worldpipeline.tree.TreeCastStruct;
import application.bootstrap.worldpipeline.treemanager.TreeManager;
import application.bootstrap.worldpipeline.util.WorldPositionUtility;
import application.bootstrap.worldpipeline.world.WorldPositionStruct;
import application.bootstrap.worldpipeline.worldstreammanager.WorldStreamManager;
import engine.root.BranchPackage;
import engine.root.EngineSetting;
import engine.util.mathematics.extras.Direction3Vector;
import engine.util.mathematics.quaternions.Quaternion;
import engine.util.mathematics.vectors.Vector3;

class ProjectileFlightBranch extends BranchPackage {

    /*
     * Flies a projectile one fixed step with real physics: gravity, air drag — far heavier in liquid — and a tumble
     * about its spin axis. Its path is swept against solid sub-blocks, against the wood and leaves of every tree,
     * against the solid sub-voxels and cargo of every vehicle, and against every entity but its thrower. Whatever it
     * meets takes its blow through CombatManager.land() exactly as a swing lands — the item's own damage read at the
     * thrower's level, plus the momentum its weight carries at its speed, as a blunt blow from no side in particular.
     * The first entity in reach takes it once, is knocked back and trains the thrower's thrown skill. A leaf it knocks
     * off lets it fly on; wood takes the blow, cutting only for the right tool, and reflects it; a block takes it by
     * the one rule every blow breaks by, and one it breaks lets it fly on, slowed by the share the break took, while
     * one that holds reflects it with restitution and friction, and a slow enough fall onto the top of a block brings
     * it to rest there. One only let fall loose lands no blow and passes through trees. A vehicle's face does the same
     * as the vehicle moves under it, and a slow enough fall onto its deck rests it on that vehicle, but a raised shield
     * it comes at from outside bursts it. A projectile still airborne past the flight limit rests where it is. Its
     * chunk must stay loaded; while it is not, the projectile waits.
     */

    // Internal
    private WorldStreamManager worldStreamManager;
    private BlockManager blockManager;
    private RaycastManager raycastManager;
    private CombatManager combatManager;
    private TreeManager treeManager;
    private VehicleManager vehicleManager;
    private VehicleCargoSystem vehicleCargoSystem;
    private ProgressionManager progressionManager;
    private StatManager statManager;
    private SkillManager skillManager;
    private DamageTypeManager damageTypeManager;
    private SoundCueManager soundCueManager;
    private SnowManager snowManager;
    private PuffManager puffManager;

    // Cues
    private int bounceCueID;

    // Skills
    private short thrownSkillID;

    // Scratch
    private BlowStruct blowStruct;
    private BlockCastStruct blockCastStruct;
    private TreeCastStruct treeCastStruct;
    private VehicleCastStruct vehicleCastStruct;
    private Vector3 direction;
    private Vector3 normalScratch;
    private Vector3 modelScratch;
    private Quaternion spinScratch;

    // Internal \\

    @Override
    protected void create() {

        // Scratch
        this.blowStruct = new BlowStruct();
        this.blockCastStruct = new BlockCastStruct();
        this.treeCastStruct = new TreeCastStruct();
        this.vehicleCastStruct = new VehicleCastStruct();
        this.direction = new Vector3();
        this.normalScratch = new Vector3();
        this.modelScratch = new Vector3();
        this.spinScratch = new Quaternion();
    }

    @Override
    protected void get() {

        // Internal
        this.worldStreamManager = get(WorldStreamManager.class);
        this.blockManager = get(BlockManager.class);
        this.raycastManager = get(RaycastManager.class);
        this.combatManager = get(CombatManager.class);
        this.treeManager = get(TreeManager.class);
        this.vehicleManager = get(VehicleManager.class);
        this.vehicleCargoSystem = get(VehicleCargoSystem.class);
        this.progressionManager = get(ProgressionManager.class);
        this.statManager = get(StatManager.class);
        this.skillManager = get(SkillManager.class);
        this.damageTypeManager = get(DamageTypeManager.class);
        this.soundCueManager = get(SoundCueManager.class);
        this.snowManager = get(SnowManager.class);
        this.puffManager = get(PuffManager.class);
    }

    @Override
    protected void awake() {

        // Cues
        this.bounceCueID = soundCueManager.getCueIDFromCueName(CombatSetting.SOUND_CUE_PROJECTILE_BOUNCE);

        // Skills
        this.thrownSkillID = skillManager.getSkillIDFromSkillName(ProgressionSetting.SKILL_THROWN);
    }

    // Step \\

    void step(ProjectileInstance projectileInstance, float timeStep) {

        WorldPositionStruct worldPositionStruct = projectileInstance.getWorldPositionStruct();

        if (worldStreamManager.getChunkInstance(worldPositionStruct.getChunkCoordinate()) == null)
            return;

        projectileInstance.advanceFlightTime(timeStep);

        applyForces(projectileInstance, timeStep);
        spin(projectileInstance, timeStep);
        travel(projectileInstance, timeStep);

        WorldPositionUtility.settleChunk(projectileInstance.getWorldHandle(), worldPositionStruct);

        if (!projectileInstance.isResting()
                && projectileInstance.getFlightTime() >= CombatSetting.PROJECTILE_MAX_FLIGHT_SECONDS)
            projectileInstance.rest(worldPositionStruct.getPosition().y);
    }

    // Forces \\

    private void applyForces(ProjectileInstance projectileInstance, float timeStep) {

        Vector3 velocity = projectileInstance.getVelocity();
        float drag = isInLiquid(projectileInstance) ? CombatSetting.PROJECTILE_LIQUID_DRAG
                : CombatSetting.PROJECTILE_AIR_DRAG;

        velocity.y -= PhysicsSetting.GRAVITY_FORCE * timeStep;
        velocity.multiply((float) Math.exp(-drag * timeStep));
    }

    private boolean isInLiquid(ProjectileInstance projectileInstance) {

        WorldPositionStruct worldPositionStruct = projectileInstance.getWorldPositionStruct();
        Vector3 position = worldPositionStruct.getPosition();
        BlockHandle blockHandle = SubBlockSampleUtility.getSubBlockAt(
                worldStreamManager,
                blockManager,
                worldPositionStruct.getChunkCoordinate(),
                SubBlockSampleUtility.toSub(position.x),
                SubBlockSampleUtility.toSub(position.y),
                SubBlockSampleUtility.toSub(position.z));

        return blockHandle != null && blockHandle.getGeometry() == DynamicGeometryType.LIQUID;
    }

    private void spin(ProjectileInstance projectileInstance, float timeStep) {

        if (projectileInstance.getSpinRate() == 0f)
            return;

        Vector3 axis = projectileInstance.getSpinAxis();
        Quaternion orientation = projectileInstance.getOrientation();

        spinScratch.setFromAxisAngle(axis.x, axis.y, axis.z, projectileInstance.getSpinRate() * timeStep);
        orientation.set(spinScratch.multiply(orientation)).normalize();
    }

    // Travel \\

    private void travel(ProjectileInstance projectileInstance, float timeStep) {

        WorldPositionStruct worldPositionStruct = projectileInstance.getWorldPositionStruct();
        Vector3 position = worldPositionStruct.getPosition();
        Vector3 velocity = projectileInstance.getVelocity();
        float speed = velocity.length();

        if (speed <= 0f)
            return;

        float distance = speed * timeStep;

        direction.set(velocity).divide(speed);

        raycastManager.castSolidBlock(
                worldPositionStruct.getChunkCoordinate(),
                position,
                direction,
                distance,
                blockCastStruct);

        float reach = blockCastStruct.isHit() ? blockCastStruct.getDistance() : distance;
        boolean vehicleHit = vehicleCargoSystem.castStrike(
                projectileInstance.getWorldHandle(),
                worldPositionStruct.getChunkCoordinate(),
                position,
                direction,
                reach,
                vehicleCastStruct) && vehicleCastStruct.isFaceHit();

        if (vehicleHit || vehicleCastStruct.isShieldHit())
            reach = vehicleCastStruct.getDistance();

        boolean treeHit = castTree(projectileInstance, reach);

        if (treeHit && treeCastStruct.isWood())
            reach = treeCastStruct.getDistance();

        boolean struck = !projectileInstance.hasStruck() && strikeEntity(projectileInstance, reach);

        if (vehicleCastStruct.isShieldHit() && !struck && !(treeHit && treeCastStruct.isWood())) {
            burst(projectileInstance, reach);
            return;
        }

        if (projectileInstance.getItemInstance().getItemDefinitionHandle().shatters()
                && (struck || vehicleHit || blockCastStruct.isHit() || treeHit && treeCastStruct.isWood())) {
            shatter(projectileInstance, reach);
            return;
        }

        if (treeHit && meetTree(projectileInstance, reach))
            return;

        if (vehicleHit) {
            meetVehicle(projectileInstance, reach);
            return;
        }

        if (!blockCastStruct.isHit()) {
            position.add(direction.x * distance, direction.y * distance, direction.z * distance);
            return;
        }

        if (breakBlock(projectileInstance)) {
            position.add(direction.x * reach, direction.y * reach, direction.z * reach);
            return;
        }

        Direction3Vector face = blockCastStruct.getHitFace();
        float offset = CombatSetting.PROJECTILE_SURFACE_OFFSET;

        position.add(
                direction.x * reach + face.x * offset,
                direction.y * reach + face.y * offset,
                direction.z * reach + face.z * offset);

        bounce(projectileInstance, face, position.y - face.y * offset);
    }

    private void shatter(ProjectileInstance projectileInstance, float reach) {

        SnowHandle snowHandle = snowManager.getSnowHandleFromSnowName(
                projectileInstance.getItemInstance().getItemDefinitionHandle().getShattersIntoName());
        WorldPositionStruct worldPositionStruct = projectileInstance.getWorldPositionStruct();
        Vector3 position = worldPositionStruct.getPosition();

        position.add(direction.x * reach, direction.y * reach, direction.z * reach);
        puffManager.puff(
                projectileInstance.getWorldHandle(), snowHandle.getPuffStyle(),
                worldPositionStruct.getChunkCoordinate(),
                position.x, position.y, position.z,
                CombatSetting.PROJECTILE_SHATTER_FLAKES, CombatSetting.PROJECTILE_SHATTER_FLAKE_SPEED);
        soundCueManager.playCueAt(
                snowHandle.getSoundSurface().getBreakCueID(), 1f, projectileInstance.getWorldHandle(),
                worldPositionStruct);
        projectileInstance.shatter();
    }

    private void bounce(ProjectileInstance projectileInstance, Direction3Vector face, float faceY) {

        Vector3 velocity = projectileInstance.getVelocity();
        float normalSpeed = velocity.x * face.x + velocity.y * face.y + velocity.z * face.z;

        if (face == Direction3Vector.UP && normalSpeed < 0f && -normalSpeed < CombatSetting.PROJECTILE_LAND_SPEED) {
            projectileInstance.rest(faceY);
            return;
        }

        soundCueManager.playCueAt(
                bounceCueID,
                Math.min(1f, Math.abs(normalSpeed) / CombatSetting.SOUND_PROJECTILE_SPEED_LOUD),
                projectileInstance.getWorldHandle(),
                projectileInstance.getWorldPositionStruct());
        reflect(projectileInstance, face);
    }

    private void reflect(ProjectileInstance projectileInstance, Direction3Vector face) {

        Vector3 velocity = projectileInstance.getVelocity();
        float normalSpeed = velocity.x * face.x + velocity.y * face.y + velocity.z * face.z;

        if (normalSpeed >= 0f)
            return;

        float tangentX = velocity.x - normalSpeed * face.x;
        float tangentY = velocity.y - normalSpeed * face.y;
        float tangentZ = velocity.z - normalSpeed * face.z;
        float friction = CombatSetting.PROJECTILE_BOUNCE_FRICTION;
        float rebound = -normalSpeed * CombatSetting.PROJECTILE_BOUNCE_RESTITUTION;

        velocity.set(
                tangentX * friction + face.x * rebound,
                tangentY * friction + face.y * rebound,
                tangentZ * friction + face.z * rebound);

        projectileInstance.setSpinRate(projectileInstance.getSpinRate() * CombatSetting.PROJECTILE_BOUNCE_SPIN_DAMPING);
    }

    // Vehicle \\

    private void burst(ProjectileInstance projectileInstance, float reach) {

        WorldPositionStruct worldPositionStruct = projectileInstance.getWorldPositionStruct();
        Vector3 position = worldPositionStruct.getPosition();

        position.add(direction.x * reach, direction.y * reach, direction.z * reach);
        fill(projectileInstance);
        vehicleManager.strikeShield(vehicleCastStruct.getVehicleInstance(), worldPositionStruct.getChunkCoordinate(),
                position, blowStruct.getDamage());
        projectileInstance.shatter();
    }

    private void meetVehicle(ProjectileInstance projectileInstance, float reach) {

        WorldPositionStruct worldPositionStruct = projectileInstance.getWorldPositionStruct();
        Vector3 position = worldPositionStruct.getPosition();
        VehicleInstance vehicleInstance = vehicleCastStruct.getVehicleInstance();
        Direction3Vector face = vehicleCastStruct.getHitFace();
        Vector3 normal = VehicleSpaceUtility.toWorldDirection(vehicleInstance, face.x, face.y, face.z, normalScratch);
        Vector3 deckVelocity = vehicleInstance.getVelocity();
        Vector3 velocity = projectileInstance.getVelocity();
        float offset = CombatSetting.PROJECTILE_SURFACE_OFFSET;

        position.add(direction.x * reach, direction.y * reach, direction.z * reach);
        VehicleSpaceUtility.toModel(
                vehicleInstance, worldPositionStruct.getChunkCoordinate(), position.x, position.y, position.z,
                modelScratch);
        position.add(normal.x * offset, normal.y * offset, normal.z * offset);

        float relativeX = velocity.x - deckVelocity.x;
        float relativeY = velocity.y - deckVelocity.y;
        float relativeZ = velocity.z - deckVelocity.z;
        float normalSpeed = relativeX * normal.x + relativeY * normal.y + relativeZ * normal.z;

        if (normalSpeed >= 0f)
            return;

        if (face == Direction3Vector.UP && normal.y > 0f && -normalSpeed < CombatSetting.PROJECTILE_LAND_SPEED) {
            projectileInstance.restOn(vehicleInstance, modelScratch.x, modelScratch.y, modelScratch.z);
            return;
        }

        float friction = CombatSetting.PROJECTILE_BOUNCE_FRICTION;
        float rebound = -normalSpeed * CombatSetting.PROJECTILE_BOUNCE_RESTITUTION;

        velocity.set(
                deckVelocity.x + (relativeX - normalSpeed * normal.x) * friction + normal.x * rebound,
                deckVelocity.y + (relativeY - normalSpeed * normal.y) * friction + normal.y * rebound,
                deckVelocity.z + (relativeZ - normalSpeed * normal.z) * friction + normal.z * rebound);

        projectileInstance.setSpinRate(projectileInstance.getSpinRate() * CombatSetting.PROJECTILE_BOUNCE_SPIN_DAMPING);
    }

    // Blow \\

    private void fill(ProjectileInstance projectileInstance) {

        ItemInstance itemInstance = projectileInstance.getItemInstance();
        EntityInstance entityInstance = projectileInstance.getThrower();
        int level = entityInstance != null ? entityInstance.getLevel() : itemInstance.getLevel();

        blowStruct.set(
                entityInstance,
                itemInstance,
                projectileInstance,
                itemInstance.getTotalWeight(),
                projectileInstance.getVelocity(),
                progressionManager.getItemStat(itemInstance, statManager.getDamageStatID(), level),
                1f,
                damageTypeManager.getBluntDamageTypeID(),
                null);
    }

    // Strike \\

    private boolean strikeEntity(ProjectileInstance projectileInstance, float reach) {

        WorldPositionStruct worldPositionStruct = projectileInstance.getWorldPositionStruct();
        EntityInstance targetEntityInstance = combatManager.findTarget(
                projectileInstance.getThrower(),
                worldPositionStruct.getChunkCoordinate(),
                worldPositionStruct.getPosition(),
                direction,
                reach);

        if (targetEntityInstance == null)
            return false;

        EntityInstance throwerEntityInstance = projectileInstance.getThrower();

        fill(projectileInstance);
        combatManager.land(blowStruct, targetEntityInstance);
        projectileInstance.markStruck();

        if (throwerEntityInstance != null)
            progressionManager.practiceSkill(throwerEntityInstance, thrownSkillID,
                    ProgressionSetting.SKILL_PRACTICE_PER_THROW);

        Vector3 velocity = projectileInstance.getVelocity();

        velocity.set(
                -velocity.x * CombatSetting.PROJECTILE_STRIKE_REBOUND,
                velocity.y,
                -velocity.z * CombatSetting.PROJECTILE_STRIKE_REBOUND);

        return true;
    }

    // Tree \\

    private boolean castTree(ProjectileInstance projectileInstance, float reach) {

        if (projectileInstance.isLoose())
            return false;

        WorldPositionStruct worldPositionStruct = projectileInstance.getWorldPositionStruct();

        treeManager.castTree(
                projectileInstance.getWorldHandle(),
                worldPositionStruct.getChunkCoordinate(),
                worldPositionStruct.getPosition(),
                direction,
                reach,
                treeCastStruct);

        return treeCastStruct.isHit();
    }

    private boolean meetTree(ProjectileInstance projectileInstance, float reach) {

        fill(projectileInstance);
        combatManager.land(blowStruct, treeCastStruct);

        if (!treeCastStruct.isWood())
            return false;

        Direction3Vector face = resolveTreeFace();
        Vector3 position = projectileInstance.getWorldPositionStruct().getPosition();
        float offset = CombatSetting.PROJECTILE_SURFACE_OFFSET;

        position.add(
                direction.x * reach + face.x * offset,
                direction.y * reach + face.y * offset,
                direction.z * reach + face.z * offset);

        reflect(projectileInstance, face);

        return true;
    }

    private Direction3Vector resolveTreeFace() {

        int sign = treeCastStruct.isFacePositive() ? 1 : -1;
        int axis = treeCastStruct.getFaceAxis();

        return Direction3Vector.getDirection(
                axis == EngineSetting.AXIS_X ? sign : 0,
                axis == EngineSetting.AXIS_Y ? sign : 0,
                axis == EngineSetting.AXIS_Z ? sign : 0);
    }

    // Block \\

    private boolean breakBlock(ProjectileInstance projectileInstance) {

        if (projectileInstance.isLoose())
            return false;

        fill(projectileInstance);

        if (combatManager.land(blowStruct, blockCastStruct) != BlowOutcome.BROKEN)
            return false;

        projectileInstance.getVelocity().multiply(blowStruct.getRemaining());

        return true;
    }
}
