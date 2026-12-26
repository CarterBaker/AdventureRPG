package application.bootstrap.physicspipeline.movementmanager;

import application.bootstrap.entitypipeline.entity.EntityInputHandle;
import application.bootstrap.entitypipeline.entity.EntityInstance;
import application.bootstrap.entitypipeline.entity.EntityState;
import application.bootstrap.entitypipeline.entity.EntityStateHandle;
import application.bootstrap.vehiclepipeline.vehiclemanager.VehicleRiderSystem;
import application.bootstrap.worldpipeline.util.WorldPositionUtility;
import application.bootstrap.worldpipeline.world.WorldPositionStruct;
import engine.root.ManagerPackage;
import engine.util.mathematics.vectors.Vector3;

public class MovementManager extends ManagerPackage {

    /*
     * Drives the full movement pipeline for any entity in a fixed order: liquid contact and ladders, leaps, horizontal
     * movement and the waves carrying it, swimming, climbing or gravity, collision against vehicles and then the world,
     * correction, water state, position, boarding, ground offset, facing, the hazards it met (a hard landing, a held
     * breath), the sound of it all and the marks it leaves in the snow, which slowed its stride. A wall that held the
     * stride back may start a ledge climb through LedgeBranch, and a climb under way moves the entity along its own
     * path in place of every stroke, fall and wave until it stands on the ledge. Vehicles are reached through
     * VehicleRiderSystem, which sweeps every move through their decks and keeps whoever rides them. fly() is the
     * physics-free path for free cameras, and face() turns a body without moving it, turn() all at once. carry() moves
     * a body on its feet by a step already known to be clear, as whoever follows a way laid beforehand takes: nothing
     * is swept, falls or drags, while its stride, its sound and its marks in the snow stay those of any walker.
     * writeMovementState() is the one
     * place an entity's input decides how it moves on the ground, whoever drives it.
     */

    // Internal
    private VehicleRiderSystem vehicleRiderSystem;

    // Branches
    private MovementBranch movementBranch;
    private GravityBranch gravityBranch;
    private BlockCollisionBranch blockCollisionBranch;
    private SwimBranch swimBranch;
    private NaturalGroundOffsetBranch naturalGroundOffsetBranch;
    private FlightBranch flightBranch;
    private FacingBranch facingBranch;
    private LedgeBranch ledgeBranch;
    private HazardBranch hazardBranch;
    private ExposureBranch exposureBranch;
    private MovementSoundBranch movementSoundBranch;
    private SnowTreadBranch snowTreadBranch;

    // Cached Vectors
    private Vector3 movement;
    private Vector3 preCollisionSnapshot;

    // Internal \\

    @Override
    protected void create() {

        // Branches
        this.movementBranch = create(MovementBranch.class);
        this.gravityBranch = create(GravityBranch.class);
        this.blockCollisionBranch = create(BlockCollisionBranch.class);
        this.swimBranch = create(SwimBranch.class);
        this.naturalGroundOffsetBranch = create(NaturalGroundOffsetBranch.class);
        this.flightBranch = create(FlightBranch.class);
        this.facingBranch = create(FacingBranch.class);
        this.ledgeBranch = create(LedgeBranch.class);
        this.hazardBranch = create(HazardBranch.class);
        this.exposureBranch = create(ExposureBranch.class);
        this.movementSoundBranch = create(MovementSoundBranch.class);
        this.snowTreadBranch = create(SnowTreadBranch.class);

        // Cached Vectors
        this.movement = new Vector3();
        this.preCollisionSnapshot = new Vector3();
    }

    @Override
    protected void get() {
        this.vehicleRiderSystem = get(VehicleRiderSystem.class);
    }

    // Movement State \\

    public void writeMovementState(EntityInstance entityInstance, boolean slowed, boolean attacking) {

        EntityStateHandle entityStateHandle = entityInstance.getEntityStateHandle();
        EntityInputHandle entityInputHandle = entityInstance.getEntityInputHandle();

        if (!entityStateHandle.isGrounded())
            return;

        if (!entityInputHandle.hasHorizontalInput()) {
            entityStateHandle.setMovementState(EntityState.IDLE);
            return;
        }

        if (entityInputHandle.isWalk() || slowed)
            entityStateHandle.setMovementState(EntityState.WALKING);
        else if (entityInputHandle.isSprint() && !attacking)
            entityStateHandle.setMovementState(EntityState.RUNNING);
        else
            entityStateHandle.setMovementState(EntityState.MOVING);
    }

    // Movement \\

    public void move(EntityInstance entityInstance) {

        Vector3 position = entityInstance.getWorldPositionStruct().getPosition();
        EntityStateHandle entityStateHandle = entityInstance.getEntityStateHandle();

        movement.set(0, 0, 0);

        if (entityStateHandle.isLedging()) {
            climbLedge(position, entityInstance);
            return;
        }

        boolean touchingLiquid = swimBranch.refresh(entityInstance);
        float jumpHeight = swimBranch.resolveJumpHeight(entityInstance);
        boolean climbing = vehicleRiderSystem.refreshClimb(entityInstance, touchingLiquid);
        boolean inWater = touchingLiquid && !climbing;

        if (inWater && swimBranch.isEntryLeap(entityInstance))
            gravityBranch.jump(entityInstance, swimBranch.getEntryLeapHeight(entityInstance),
                    EntityState.WATER_LEAPING);
        else if (inWater && swimBranch.isSurfaceLeap(entityInstance))
            gravityBranch.jump(entityInstance, jumpHeight, EntityState.WATER_JUMPING);

        boolean swimming = inWater && swimBranch.isSwimming() && !entityStateHandle.isJumping();
        boolean heardAirborne = entityStateHandle.isHeardAirborne();
        float snowMultiplier = snowTreadBranch.sense(entityInstance);
        float dragMultiplier = inWater ? swimBranch.getSpeedMultiplier(entityInstance, swimming) : snowMultiplier;

        movementBranch.calculate(movement, entityInstance, dragMultiplier, swimming);

        if (inWater)
            swimBranch.carry(movement, entityInstance, swimming);

        if (swimming)
            swimBranch.calculate(movement, entityInstance);
        else if (climbing)
            vehicleRiderSystem.climb(movement, entityInstance);
        else if (vehicleRiderSystem.isWeightless(entityInstance))
            vehicleRiderSystem.drift(movement, entityInstance);
        else
            gravityBranch.calculate(movement, entityInstance, jumpHeight);

        preCollisionSnapshot.set(movement.x, movement.y, movement.z);

        boolean onDeck = vehicleRiderSystem.collide(movement, entityInstance);

        blockCollisionBranch.calculate(position, movement, entityInstance);

        boolean climbedOut = inWater
                && swimBranch.attemptClimbOut(preCollisionSnapshot, movement, entityInstance, swimming);

        if (!climbedOut && !swimming && onDeck)
            gravityBranch.land(entityInstance);
        else if (!climbedOut && !swimming && !climbing)
            gravityBranch.postCollision(preCollisionSnapshot, movement, entityInstance);
        else if (!climbedOut && swimming)
            swimBranch.postCollision(preCollisionSnapshot, movement, entityInstance);

        if (!inWater && !swimming && !climbing && !onDeck)
            ledgeBranch.tryStart(position, preCollisionSnapshot, movement, entityInstance);

        if (inWater && !climbedOut)
            swimBranch.resolveMovementState(entityInstance, swimming);

        applyMovement(entityInstance);

        vehicleRiderSystem.record(entityInstance, swimming);

        float snowRise = onDeck || inWater ? 0f : snowTreadBranch.getRise();

        naturalGroundOffsetBranch.update(entityInstance, snowRise);

        facingBranch.update(entityInstance);

        boolean eyeSubmerged = touchingLiquid && swimBranch.isEyeSubmerged(entityInstance);

        hazardBranch.update(entityInstance, inWater, swimming, climbing, eyeSubmerged);
        exposureBranch.update(entityInstance, inWater, eyeSubmerged);

        boolean stepped = movementSoundBranch.update(entityInstance, inWater, swimming, climbing, onDeck);

        if (!onDeck && !inWater)
            snowTreadBranch.update(entityInstance, stepped, heardAirborne);
    }

    private void climbLedge(Vector3 position, EntityInstance entityInstance) {

        ledgeBranch.advance(movement, entityInstance);
        preCollisionSnapshot.set(movement.x, movement.y, movement.z);

        blockCollisionBranch.calculate(position, movement, entityInstance);
        ledgeBranch.settle(preCollisionSnapshot, movement, entityInstance);

        applyMovement(entityInstance);
        naturalGroundOffsetBranch.update(entityInstance, 0f);
        facingBranch.update(entityInstance);
        hazardBranch.update(entityInstance, false, false, true, false);
        exposureBranch.update(entityInstance, false, false);
        movementSoundBranch.update(entityInstance, false, false, true, false);
    }

    public boolean isUnderwater(EntityInstance entityInstance) {
        return swimBranch.refresh(entityInstance) && swimBranch.isEyeSubmerged(entityInstance);
    }

    public void fly(EntityInstance entityInstance) {

        movement.set(0, 0, 0);

        flightBranch.calculate(movement, entityInstance);

        applyMovement(entityInstance);
    }

    public void face(EntityInstance entityInstance) {
        facingBranch.update(entityInstance);
    }

    public void turn(EntityInstance entityInstance) {
        facingBranch.turn(entityInstance);
    }

    public void carry(EntityInstance entityInstance, Vector3 step) {

        EntityStateHandle entityStateHandle = entityInstance.getEntityStateHandle();
        boolean heardAirborne = entityStateHandle.isHeardAirborne();
        float deltaTime = internal.getDeltaTime();

        movement.set(step);
        gravityBranch.land(entityInstance);
        writeMovementState(entityInstance, false, false);
        snowTreadBranch.sense(entityInstance);

        if (deltaTime > 0f)
            entityStateHandle.getHorizontalVelocity().set(step.x / deltaTime, step.z / deltaTime);

        applyMovement(entityInstance);
        naturalGroundOffsetBranch.update(entityInstance, snowTreadBranch.getRise());
        facingBranch.update(entityInstance);
        snowTreadBranch.update(
                entityInstance, movementSoundBranch.update(entityInstance, false, false, false, false), heardAirborne);
    }

    public void resolveFlight(EntityInstance entityInstance, Vector3 out) {

        out.set(0f, 0f, 0f);
        flightBranch.calculate(out, entityInstance);
    }

    // Apply \\

    private void applyMovement(EntityInstance entityInstance) {

        WorldPositionStruct worldPositionStruct = entityInstance.getWorldPositionStruct();

        // Speed
        recordSpeed(entityInstance);

        // Apply
        worldPositionStruct.getPosition().add(movement);

        // Chunk update and world wrap
        WorldPositionUtility.settleChunk(entityInstance.getWorldHandle(), worldPositionStruct);
    }

    private void recordSpeed(EntityInstance entityInstance) {

        float delta = internal.getDeltaTime();

        if (delta <= 0f)
            return;

        float horizontal = (float) Math.sqrt(movement.x * movement.x + movement.z * movement.z);

        entityInstance.getEntityStateHandle().setSpeed(horizontal / delta, movement.y / delta);
    }
}
