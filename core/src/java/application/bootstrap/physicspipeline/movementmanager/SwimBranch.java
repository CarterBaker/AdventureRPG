package application.bootstrap.physicspipeline.movementmanager;

import application.bootstrap.entitypipeline.entity.EntityInputHandle;
import application.bootstrap.entitypipeline.entity.EntityInstance;
import application.bootstrap.entitypipeline.entity.EntityState;
import application.bootstrap.entitypipeline.entity.EntityStateHandle;
import application.bootstrap.geometrypipeline.dynamicgeometrymanager.DynamicGeometryType;
import application.bootstrap.oceanpipeline.tidemanager.TideManager;
import application.bootstrap.oceanpipeline.wavemanager.WaveManager;
import application.bootstrap.vehiclepipeline.vehiclemanager.VehicleManager;
import application.bootstrap.worldpipeline.WorldSetting;
import application.bootstrap.worldpipeline.block.BlockHandle;
import application.bootstrap.worldpipeline.blockmanager.BlockManager;
import application.bootstrap.worldpipeline.chunk.ChunkInstance;
import application.bootstrap.worldpipeline.util.LiquidColumnUtility;
import application.bootstrap.worldpipeline.worldstreammanager.WorldStreamManager;
import engine.root.BranchPackage;
import engine.root.EngineSetting;
import engine.util.mathematics.extras.Direction3Vector;
import engine.util.mathematics.vectors.Vector3;

public class SwimBranch extends BranchPackage {

    /*
     * Owns every liquid interaction for an entity. refresh() caches the water
     * surface, depth and drag under the entity once per move; depth relative to
     * the entity's height then drives wading, jump penalties, the switch to
     * swimming, surface leaps, climbing out, treading, diving and sinking, and
     * the water movement states animation reads. Over the ocean the surface is
     * the live sea WaveManager samples, so a crest covers a wader standing in
     * the open air above the tide line and a trough leaves one dry; a swimmer
     * treads on the moving surface, riding its rise and fall, and carry() lets
     * the waves' orbital current push it back and forth as they pass. Inside
     * the dry hull of a vehicle there is no water at all, however far below
     * the sea it lies.
     */

    // Internal
    private WorldStreamManager worldStreamManager;
    private BlockManager blockManager;
    private WaveManager waveManager;
    private TideManager tideManager;
    private VehicleManager vehicleManager;

    // Settings
    private int chunkSize;

    // Frame
    private boolean submerged;
    private boolean entering;
    private float speedMultiplier;
    private float liquidViscosity;
    private float surfaceY;
    private float depth;
    private float depthFactor;
    private boolean surfaced;
    private Vector3 waterMotion;

    // Column
    private ChunkInstance currentChunk;
    private int currentBlockX;
    private int currentBlockZ;

    // Internal \\

    @Override
    protected void create() {

        // Settings
        this.chunkSize = EngineSetting.CHUNK_SIZE;

        // Frame
        this.waterMotion = new Vector3();
    }

    @Override
    protected void get() {
        this.worldStreamManager = get(WorldStreamManager.class);
        this.blockManager = get(BlockManager.class);
        this.waveManager = get(WaveManager.class);
        this.tideManager = get(TideManager.class);
        this.vehicleManager = get(VehicleManager.class);
    }

    // Refresh \\

    boolean refresh(EntityInstance entity) {

        EntityStateHandle state = entity.getEntityStateHandle();
        boolean wasInLiquid = state.isInLiquid();

        this.submerged = resolveLiquid(entity);
        this.entering = submerged && !wasInLiquid;
        state.setInLiquid(submerged);

        return submerged;
    }

    private boolean resolveLiquid(EntityInstance entity) {

        this.speedMultiplier = 1f;
        this.liquidViscosity = WorldSetting.SWIM_VISCOSITY_REFERENCE;
        this.surfaceY = WorldSetting.LIQUID_NO_SURFACE;
        this.depth = 0f;
        this.depthFactor = 0f;
        this.currentChunk = null;
        this.waterMotion.set(0f, 0f, 0f);

        Vector3 position = entity.getWorldPositionStruct().getPosition();
        long chunkCoordinate = entity.getWorldPositionStruct().getChunkCoordinate();
        ChunkInstance chunk = worldStreamManager.getChunkInstance(chunkCoordinate);

        if (chunk == null)
            return false;

        Vector3 size = entity.getSize();
        float centerX = position.x + size.x * 0.5f;
        float centerZ = position.z + size.z * 0.5f;

        if (vehicleManager.isInsideHull(entity.getWorldHandle(), chunkCoordinate,
                centerX, position.y + EngineSetting.VEHICLE_HULL_PROBE_HEIGHT, centerZ))
            return false;

        int blockX = (int) Math.floor(position.x);
        int blockZ = (int) Math.floor(position.z);
        int feetTotalY = (int) Math.floor(position.y);

        int waterY = LiquidColumnUtility.findWaterY(
                chunk,
                blockManager,
                blockX,
                feetTotalY,
                blockZ,
                tideManager.getSurfaceHeightBlocks());

        if (waterY == EngineSetting.INDEX_NOT_FOUND)
            return false;

        float waterSurfaceY = waveManager.sampleWaterSurface(
                chunk,
                chunkCoordinate,
                blockX,
                waterY,
                blockZ,
                centerX,
                centerZ);

        // A trough, or a shallow fill, has left the feet above the water
        if (position.y >= waterSurfaceY)
            return false;

        BlockHandle touched = LiquidColumnUtility.getBlockAt(chunk, blockManager, blockX, waterY, blockZ);
        float entityHeight = size.y;
        float swimDepth = entityHeight * WorldSetting.SWIM_DEPTH_FRACTION;

        this.liquidViscosity = touched.hasViscosity() ? touched.getViscosity() : WorldSetting.SWIM_VISCOSITY_REFERENCE;
        this.speedMultiplier = calculateSpeedMultiplier(liquidViscosity);
        this.surfaceY = waterSurfaceY;

        int floorLimit = (int) Math.floor(surfaceY - entityHeight);
        float floorY = LiquidColumnUtility.findFloorHeight(
                chunk,
                blockManager,
                blockX,
                waterY,
                blockZ,
                floorLimit);

        this.depth = Math.max(0f, surfaceY - floorY);
        this.depthFactor = Math.min(1f, depth / swimDepth);

        if (LiquidColumnUtility.isTidal(chunk, blockX, waterY, blockZ))
            waveManager.sampleSurfaceMotion(
                    chunkCoordinate,
                    centerX,
                    centerZ,
                    surfaceY - (position.y + entityHeight * 0.5f),
                    waterMotion);

        this.currentChunk = chunk;
        this.currentBlockX = blockX;
        this.currentBlockZ = blockZ;

        return true;
    }

    private float calculateSpeedMultiplier(float viscosity) {

        float overage = Math.max(0f, viscosity - WorldSetting.SWIM_VISCOSITY_REFERENCE);
        float multiplier = 1f / (1f + WorldSetting.SWIM_VISCOSITY_DRAG_SCALE * overage);

        return Math.max(WorldSetting.SWIM_MIN_SPEED_MULTIPLIER, Math.min(1f, multiplier));
    }

    // Accessible \\

    boolean isSwimming() {
        return submerged && depthFactor >= 1f;
    }

    // Whether the water just found closes over the entity's eyes
    boolean isEyeSubmerged(EntityInstance entity) {
        return submerged && calculateGapAboveEye(entity) > 0f;
    }

    float getSpeedMultiplier(EntityInstance entity, boolean swimming) {

        if (swimming)
            return speedMultiplier;

        return speedMultiplier * calculateWadeMultiplier(entity);
    }

    private float calculateWadeMultiplier(EntityInstance entity) {

        float depthDrag = 1f - depthFactor * (1f - WorldSetting.WADE_DEEP_SPEED_MULTIPLIER);

        if (entity.getEntityStateHandle().getMovementState() != EntityState.RUNNING)
            return depthDrag;

        return depthDrag * (1f - depthFactor * (1f - WorldSetting.WADE_RUN_SPEED_MULTIPLIER));
    }

    // Current \\

    // The water's own motion, felt as fully as the entity is in it — the whole orbit once swimming
    void carry(Vector3 movement, EntityInstance entity, boolean swimming) {

        float immersion = swimming ? 1f : depthFactor;
        float carried = WorldSetting.SWIM_WAVE_CURRENT_SCALE * immersion * internal.getDeltaTime();

        movement.x += waterMotion.x * carried;
        movement.z += waterMotion.z * carried;
    }

    // Jump \\

    float resolveJumpHeight(EntityInstance entity) {

        float jumpHeight = entity.getStatisticsHandle().getJumpHeight();

        if (!submerged)
            return jumpHeight;

        float nerfedHeight = jumpHeight * (1f - depthFactor * (1f - WorldSetting.WATER_JUMP_DEEP_MULTIPLIER));
        float minimumHeight = Math.min(jumpHeight, WorldSetting.WATER_JUMP_MIN_HEIGHT);

        return Math.max(nerfedHeight, minimumHeight);
    }

    boolean isEntryLeap(EntityInstance entity) {

        if (!entering || depthFactor < WorldSetting.WATER_ENTRY_LEAP_MIN_DEPTH_FACTOR)
            return false;

        EntityStateHandle state = entity.getEntityStateHandle();

        return state.getMovementState() == EntityState.RUNNING
                && state.getGravityVelocity().y > -WorldSetting.WATER_ENTRY_LEAP_MAX_FALL_SPEED;
    }

    float getEntryLeapHeight(EntityInstance entity) {
        return entity.getStatisticsHandle().getJumpHeight() * WorldSetting.WATER_ENTRY_LEAP_MULTIPLIER * depthFactor;
    }

    boolean isSurfaceLeap(EntityInstance entity) {

        EntityInputHandle input = entity.getEntityInputHandle();

        if (!isSwimming() || !input.isJump() || input.hasHorizontalInput())
            return false;

        Vector3 position = entity.getWorldPositionStruct().getPosition();
        float restY = Math.max(calculateTreadHeight(entity), surfaceY - depth);

        return calculateGapAboveEye(entity) <= WorldSetting.SWIM_DEEP_THRESHOLD
                && position.y <= restY + WorldSetting.SWIM_LEAP_REST_TOLERANCE;
    }

    // State \\

    void resolveMovementState(EntityInstance entity, boolean swimming) {

        if (!submerged)
            return;

        EntityStateHandle state = entity.getEntityStateHandle();
        EntityState resolved = swimming
                ? resolveSwimState(entity)
                : resolveWadeState(state.getMovementState());

        state.setMovementState(resolved);
    }

    private EntityState resolveSwimState(EntityInstance entity) {

        boolean moving = entity.getEntityInputHandle().hasHorizontalInput();

        if (surfaced)
            return moving ? EntityState.SWIMMING : EntityState.TREADING;

        float verticalSpeed = entity.getEntityStateHandle().getGravityVelocity().y;

        if (verticalSpeed < -WorldSetting.SWIM_VERTICAL_STATE_SPEED)
            return EntityState.DIVING;

        if (verticalSpeed > WorldSetting.SWIM_VERTICAL_STATE_SPEED)
            return EntityState.SURFACING;

        return moving ? EntityState.UNDERWATER_SWIMMING : EntityState.UNDERWATER_TREADING;
    }

    private EntityState resolveWadeState(EntityState movementState) {

        boolean shallow = depthFactor < WorldSetting.WADE_SHALLOW_DEPTH_FACTOR;

        return switch (movementState) {
            case IDLE -> shallow ? EntityState.SHALLOW_WADING_IDLE : EntityState.WADING_IDLE;
            case WALKING, MOVING -> shallow ? EntityState.SHALLOW_WADING : EntityState.WADING;
            case RUNNING -> shallow ? EntityState.SHALLOW_WADING_RUNNING : EntityState.WADING_RUNNING;
            case JUMPING -> EntityState.WATER_JUMPING;
            default -> movementState;
        };
    }

    // Vertical \\

    void calculate(Vector3 movement, EntityInstance entity) {

        EntityStateHandle state = entity.getEntityStateHandle();
        EntityInputHandle input = entity.getEntityInputHandle();
        Vector3 vertical = state.getGravityVelocity();
        float delta = internal.getDeltaTime();
        float smoothing = Math.min(1f, delta * WorldSetting.SWIM_VERTICAL_RESPONSIVENESS);
        float surfaceDepth = isAtSurface(state.getMovementState())
                ? WorldSetting.SWIM_SURFACE_HOLD_DEPTH
                : WorldSetting.SWIM_DEEP_THRESHOLD;

        state.setMovementState(EntityState.SWIMMING);

        this.surfaced = calculateGapAboveEye(entity) <= surfaceDepth
                && !isDiving(input)
                && !isPlunging(vertical);

        float target = surfaced
                ? resolveTreadSpeed(entity)
                : resolveUnderwaterSpeed(input);

        vertical.y += (target - vertical.y) * smoothing;
        movement.y += vertical.y * delta;
    }

    // A swimmer already floating stays on the surface until the water closes well over its head, so a passing
    // crest carries it up instead of dropping it under
    private boolean isAtSurface(EntityState movementState) {
        return movementState == EntityState.SWIMMING || movementState == EntityState.TREADING;
    }

    // Surface — ride the surface's own rise and fall, and tread so the eye clears it by SWIM_HEAD_CLEARANCE
    private float resolveTreadSpeed(EntityInstance entity) {

        float diff = calculateTreadHeight(entity) - entity.getWorldPositionStruct().getPosition().y;
        float maxStep = WorldSetting.SWIM_TREAD_SPEED * speedMultiplier;

        return waterMotion.y + Math.max(-maxStep, Math.min(maxStep, diff * WorldSetting.SWIM_TREAD_RESPONSIVENESS));
    }

    // Underwater — jump swims up, walk dives, a stroke follows the facing pitch, and a still swimmer drifts down
    private float resolveUnderwaterSpeed(EntityInputHandle input) {

        if (input.isJump())
            return WorldSetting.SWIM_UP_SPEED * speedMultiplier;

        if (input.isWalk())
            return -WorldSetting.SWIM_DIVE_SPEED * speedMultiplier;

        if (input.getHorizontalZ() != 0)
            return resolveStrokePitch(input) * WorldSetting.SWIM_DIVE_SPEED * speedMultiplier;

        return -WorldSetting.SWIM_SINK_SPEED * speedMultiplier;
    }

    private boolean isDiving(EntityInputHandle input) {
        return input.isWalk() || resolveStrokePitch(input) < -WorldSetting.SWIM_DIVE_PITCH_THRESHOLD;
    }

    // Sinking faster than treading ever moves on the surface means the swimmer arrived from a fall and is still
    // plunging
    private boolean isPlunging(Vector3 vertical) {
        return vertical.y - waterMotion.y < -WorldSetting.SWIM_TREAD_SPEED * speedMultiplier;
    }

    // How steeply the stroke heads up or down — the facing pitch, reversed when swimming backward
    private float resolveStrokePitch(EntityInputHandle input) {

        Vector3 facing = input.getFacingDirection();
        float length = facing.length();

        return length > 0f ? facing.y / length * input.getHorizontalZ() : 0f;
    }

    void postCollision(Vector3 preCollision, Vector3 postCollision, EntityInstance entity) {

        if (preCollision.y != 0f && postCollision.y == 0f)
            entity.getEntityStateHandle().getGravityVelocity().y = 0f;
    }

    private float calculateTreadHeight(EntityInstance entity) {
        return surfaceY + WorldSetting.SWIM_HEAD_CLEARANCE - entity.getEyeHeight();
    }

    private float calculateGapAboveEye(EntityInstance entity) {
        return surfaceY - (entity.getWorldPositionStruct().getPosition().y + entity.getEyeHeight());
    }

    // Climb Out \\

    boolean attemptClimbOut(
            Vector3 preCollision,
            Vector3 postCollision,
            EntityInstance entity,
            boolean swimming) {

        if (!submerged || currentChunk == null)
            return false;

        if (liquidViscosity > WorldSetting.SWIM_CLIMB_OUT_MAX_VISCOSITY)
            return false;

        if (!swimming && !entity.getEntityInputHandle().isJump())
            return false;

        if (preCollision.x != 0f && postCollision.x == 0f) {
            Direction3Vector direction = Direction3Vector.getDirectionX((int) Math.signum(preCollision.x));
            if (tryClimbOut(direction, postCollision, entity))
                return true;
        }

        if (preCollision.z != 0f && postCollision.z == 0f) {
            Direction3Vector direction = Direction3Vector.getDirectionZ((int) Math.signum(preCollision.z));
            if (tryClimbOut(direction, postCollision, entity))
                return true;
        }

        return false;
    }

    private boolean tryClimbOut(Direction3Vector direction, Vector3 postCollision, EntityInstance entity) {

        ChunkInstance neighborChunk = resolveNeighborChunk(currentChunk, currentBlockX, currentBlockZ, direction);

        if (neighborChunk == null)
            return false;

        int neighborBlockX = wrapBlockCoordinate(currentBlockX + direction.x);
        int neighborBlockZ = wrapBlockCoordinate(currentBlockZ + direction.z);

        Vector3 position = entity.getWorldPositionStruct().getPosition();
        float entityHeight = entity.getSize().y;
        float reachY = surfaceY + entityHeight * WorldSetting.SWIM_CLIMB_OUT_HEIGHT_FRACTION;
        float standingY = findClimbOutHeight(
                neighborChunk,
                neighborBlockX,
                neighborBlockZ,
                (int) Math.floor(position.y),
                (int) Math.floor(reachY),
                entityHeight);

        if (Float.isNaN(standingY) || standingY > reachY)
            return false;

        postCollision.y = standingY + WorldSetting.SWIM_CLIMB_OUT_LIFT - position.y;

        EntityStateHandle state = entity.getEntityStateHandle();
        state.getGravityVelocity().set(0, 0, 0);
        state.setMovementState(EntityState.IDLE);

        return true;
    }

    private ChunkInstance resolveNeighborChunk(
            ChunkInstance chunk,
            int blockX,
            int blockZ,
            Direction3Vector direction) {

        boolean crossesEdge = (direction.x < 0 && blockX == 0) || (direction.x > 0 && blockX == chunkSize - 1)
                || (direction.z < 0 && blockZ == 0) || (direction.z > 0 && blockZ == chunkSize - 1);

        if (!crossesEdge)
            return chunk;

        return chunk.getChunkNeighbors().getNeighborChunk(direction.to2D().index);
    }

    private int wrapBlockCoordinate(int value) {

        if (value < 0)
            return value + chunkSize;

        if (value >= chunkSize)
            return value - chunkSize;

        return value;
    }

    private float findClimbOutHeight(
            ChunkInstance chunk,
            int blockX,
            int blockZ,
            int feetTotalY,
            int scanTop,
            float entityHeight) {

        int scanBottom = Math.max(Math.max(0, feetTotalY), scanTop - WorldSetting.SWIM_CLIMB_OUT_SCAN_DEPTH);
        int clearanceBlocks = Math.max(1, (int) Math.ceil(entityHeight));

        for (int y = scanTop; y >= scanBottom; y--) {

            BlockHandle block = LiquidColumnUtility.getBlockAt(chunk, blockManager, blockX, y, blockZ);

            if (block == null)
                return Float.NaN;

            if (isPassable(block))
                continue;

            return hasClearance(chunk, blockX, blockZ, y + 1, clearanceBlocks) ? y + 1 : Float.NaN;
        }

        return Float.NaN;
    }

    private boolean hasClearance(ChunkInstance chunk, int blockX, int blockZ, int fromY, int blockCount) {

        for (int i = 0; i < blockCount; i++) {

            BlockHandle block = LiquidColumnUtility.getBlockAt(chunk, blockManager, blockX, fromY + i, blockZ);

            if (block == null || !isPassable(block))
                return false;
        }

        return true;
    }

    private boolean isPassable(BlockHandle block) {
        return block.getGeometry() == DynamicGeometryType.NONE || LiquidColumnUtility.isLiquid(block);
    }
}
