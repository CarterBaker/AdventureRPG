package application.bootstrap.physicspipeline.movementmanager;

import application.bootstrap.entitypipeline.entity.EntityInputHandle;
import application.bootstrap.entitypipeline.entity.EntityInstance;
import application.bootstrap.entitypipeline.entity.EntityState;
import application.bootstrap.entitypipeline.entity.EntityStateHandle;
import application.bootstrap.geometrypipeline.dynamicgeometrymanager.DynamicGeometryType;
import application.bootstrap.oceanpipeline.tidemanager.TideManager;
import application.bootstrap.oceanpipeline.wavemanager.WaveManager;
import application.bootstrap.physicspipeline.PhysicsSetting;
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
    private ChunkInstance currentChunkInstance;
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

    boolean refresh(EntityInstance entityInstance) {

        EntityStateHandle entityStateHandle = entityInstance.getEntityStateHandle();
        boolean wasInLiquid = entityStateHandle.isInLiquid();

        this.submerged = resolveLiquid(entityInstance);
        this.entering = submerged && !wasInLiquid;
        entityStateHandle.setInLiquid(submerged);

        return submerged;
    }

    private boolean resolveLiquid(EntityInstance entityInstance) {

        this.speedMultiplier = 1f;
        this.liquidViscosity = WorldSetting.SWIM_VISCOSITY_REFERENCE;
        this.surfaceY = WorldSetting.LIQUID_NO_SURFACE;
        this.depth = 0f;
        this.depthFactor = 0f;
        this.currentChunkInstance = null;
        this.waterMotion.set(0f, 0f, 0f);

        Vector3 position = entityInstance.getWorldPositionStruct().getPosition();
        long chunkCoordinate = entityInstance.getWorldPositionStruct().getChunkCoordinate();
        ChunkInstance chunkInstance = worldStreamManager.getChunkInstance(chunkCoordinate);

        if (chunkInstance == null)
            return false;

        Vector3 size = entityInstance.getSize();
        float centerX = position.x + size.x * EngineSetting.HALF;
        float centerZ = position.z + size.z * EngineSetting.HALF;

        if (vehicleManager.isInsideHull(entityInstance.getWorldHandle(), chunkCoordinate,
                centerX, position.y + PhysicsSetting.VEHICLE_HULL_PROBE_HEIGHT, centerZ))
            return false;

        int blockX = (int) Math.floor(position.x);
        int blockZ = (int) Math.floor(position.z);
        int feetTotalY = (int) Math.floor(position.y);

        int waterY = LiquidColumnUtility.findWaterY(
                chunkInstance,
                blockManager,
                blockX,
                feetTotalY,
                blockZ,
                tideManager.getSurfaceHeightBlocks());

        if (waterY == EngineSetting.INDEX_NOT_FOUND)
            return false;

        float waterSurfaceY = waveManager.sampleWaterSurface(
                chunkInstance,
                chunkCoordinate,
                blockX,
                waterY,
                blockZ,
                centerX,
                centerZ);

        if (position.y >= waterSurfaceY)
            return false;

        BlockHandle blockHandle = LiquidColumnUtility.getBlockAt(chunkInstance, blockManager, blockX, waterY, blockZ);
        float entityHeight = size.y;
        float swimDepth = entityHeight * WorldSetting.SWIM_DEPTH_FRACTION;

        this.liquidViscosity = blockHandle.hasViscosity() ? blockHandle.getViscosity()
                : WorldSetting.SWIM_VISCOSITY_REFERENCE;
        this.speedMultiplier = calculateSpeedMultiplier(liquidViscosity);
        this.surfaceY = waterSurfaceY;

        int floorLimit = (int) Math.floor(surfaceY - entityHeight);
        float floorY = LiquidColumnUtility.findFloorHeight(
                chunkInstance,
                blockManager,
                blockX,
                waterY,
                blockZ,
                floorLimit);

        this.depth = Math.max(0f, surfaceY - floorY);
        this.depthFactor = Math.min(1f, depth / swimDepth);

        if (LiquidColumnUtility.isTidal(chunkInstance, blockX, waterY, blockZ))
            waveManager.sampleSurfaceMotion(
                    chunkCoordinate,
                    centerX,
                    centerZ,
                    surfaceY - (position.y + entityHeight * EngineSetting.HALF),
                    waterMotion);

        this.currentChunkInstance = chunkInstance;
        this.currentBlockX = blockX;
        this.currentBlockZ = blockZ;

        return true;
    }

    private float calculateSpeedMultiplier(float viscosity) {

        float overage = Math.max(0f, viscosity - WorldSetting.SWIM_VISCOSITY_REFERENCE);
        float multiplier = 1f / (1f + WorldSetting.SWIM_VISCOSITY_DRAG_SCALE * overage);

        return Math.max(WorldSetting.SWIM_MIN_SPEED_MULTIPLIER, Math.min(1f, multiplier));
    }

    // Current \\

    void carry(Vector3 movement, EntityInstance entityInstance, boolean swimming) {

        float immersion = swimming ? 1f : depthFactor;
        float carried = WorldSetting.SWIM_WAVE_CURRENT_SCALE * immersion * internal.getDeltaTime();

        movement.x += waterMotion.x * carried;
        movement.z += waterMotion.z * carried;
    }

    // Jump \\

    float resolveJumpHeight(EntityInstance entityInstance) {

        float jumpHeight = entityInstance.getStatisticsHandle().getJumpHeight();

        if (!submerged)
            return jumpHeight;

        float nerfedHeight = jumpHeight * (1f - depthFactor * (1f - WorldSetting.WATER_JUMP_DEEP_MULTIPLIER));
        float minimumHeight = Math.min(jumpHeight, WorldSetting.WATER_JUMP_MIN_HEIGHT);

        return Math.max(nerfedHeight, minimumHeight);
    }

    boolean isEntryLeap(EntityInstance entityInstance) {

        if (!entering || depthFactor < WorldSetting.WATER_ENTRY_LEAP_MIN_DEPTH_FACTOR)
            return false;

        EntityStateHandle entityStateHandle = entityInstance.getEntityStateHandle();

        return entityStateHandle.getMovementState() == EntityState.RUNNING
                && entityStateHandle.getGravityVelocity().y > -WorldSetting.WATER_ENTRY_LEAP_MAX_FALL_SPEED;
    }

    float getEntryLeapHeight(EntityInstance entityInstance) {
        return entityInstance.getStatisticsHandle().getJumpHeight() * WorldSetting.WATER_ENTRY_LEAP_MULTIPLIER
                * depthFactor;
    }

    boolean isSurfaceLeap(EntityInstance entityInstance) {

        EntityInputHandle entityInputHandle = entityInstance.getEntityInputHandle();

        if (!isSwimming() || !entityInputHandle.isJump() || entityInputHandle.hasHorizontalInput())
            return false;

        Vector3 position = entityInstance.getWorldPositionStruct().getPosition();
        float restY = Math.max(calculateTreadHeight(entityInstance), surfaceY - depth);

        return calculateGapAboveEye(entityInstance) <= WorldSetting.SWIM_DEEP_THRESHOLD
                && position.y <= restY + WorldSetting.SWIM_LEAP_REST_TOLERANCE;
    }

    // State \\

    void resolveMovementState(EntityInstance entityInstance, boolean swimming) {

        if (!submerged)
            return;

        EntityStateHandle entityStateHandle = entityInstance.getEntityStateHandle();
        EntityState resolved = swimming
                ? resolveSwimState(entityInstance)
                : resolveWadeState(entityStateHandle.getMovementState());

        entityStateHandle.setMovementState(resolved);
    }

    private EntityState resolveSwimState(EntityInstance entityInstance) {

        boolean moving = entityInstance.getEntityInputHandle().hasHorizontalInput();

        if (surfaced)
            return moving ? EntityState.SWIMMING : EntityState.TREADING;

        float verticalSpeed = entityInstance.getEntityStateHandle().getGravityVelocity().y;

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

    void calculate(Vector3 movement, EntityInstance entityInstance) {

        EntityStateHandle entityStateHandle = entityInstance.getEntityStateHandle();
        EntityInputHandle entityInputHandle = entityInstance.getEntityInputHandle();
        Vector3 vertical = entityStateHandle.getGravityVelocity();
        float delta = internal.getDeltaTime();
        float smoothing = Math.min(1f, delta * WorldSetting.SWIM_VERTICAL_RESPONSIVENESS);
        float surfaceDepth = isAtSurface(entityStateHandle.getMovementState())
                ? WorldSetting.SWIM_SURFACE_HOLD_DEPTH
                : WorldSetting.SWIM_DEEP_THRESHOLD;

        entityStateHandle.setMovementState(EntityState.SWIMMING);

        this.surfaced = calculateGapAboveEye(entityInstance) <= surfaceDepth
                && !isDiving(entityInputHandle)
                && !isPlunging(vertical);

        float target = surfaced
                ? resolveTreadSpeed(entityInstance)
                : resolveUnderwaterSpeed(entityInputHandle);

        vertical.y += (target - vertical.y) * smoothing;
        movement.y += vertical.y * delta;
    }

    private boolean isAtSurface(EntityState movementState) {
        return movementState == EntityState.SWIMMING || movementState == EntityState.TREADING;
    }

    private float resolveTreadSpeed(EntityInstance entityInstance) {

        float diff = calculateTreadHeight(entityInstance) - entityInstance.getWorldPositionStruct().getPosition().y;
        float maxStep = WorldSetting.SWIM_TREAD_SPEED * speedMultiplier;

        return waterMotion.y + Math.max(-maxStep, Math.min(maxStep, diff * WorldSetting.SWIM_TREAD_RESPONSIVENESS));
    }

    private float resolveUnderwaterSpeed(EntityInputHandle entityInputHandle) {

        if (entityInputHandle.isJump())
            return WorldSetting.SWIM_UP_SPEED * speedMultiplier;

        if (entityInputHandle.isWalk())
            return -WorldSetting.SWIM_DIVE_SPEED * speedMultiplier;

        if (entityInputHandle.getHorizontalZ() != 0)
            return resolveStrokePitch(entityInputHandle) * WorldSetting.SWIM_DIVE_SPEED * speedMultiplier;

        return -WorldSetting.SWIM_SINK_SPEED * speedMultiplier;
    }

    private boolean isDiving(EntityInputHandle entityInputHandle) {
        return entityInputHandle.isWalk()
                || resolveStrokePitch(entityInputHandle) < -WorldSetting.SWIM_DIVE_PITCH_THRESHOLD;
    }

    private boolean isPlunging(Vector3 vertical) {
        return vertical.y - waterMotion.y < -WorldSetting.SWIM_TREAD_SPEED * speedMultiplier;
    }

    private float resolveStrokePitch(EntityInputHandle entityInputHandle) {

        Vector3 facing = entityInputHandle.getFacingDirection();
        float length = facing.length();

        return length > 0f ? facing.y / length * entityInputHandle.getHorizontalZ() : 0f;
    }

    void postCollision(Vector3 preCollision, Vector3 postCollision, EntityInstance entityInstance) {
        if (preCollision.y != 0f && postCollision.y == 0f)
            entityInstance.getEntityStateHandle().getGravityVelocity().y = 0f;
    }

    private float calculateTreadHeight(EntityInstance entityInstance) {
        return surfaceY + WorldSetting.SWIM_HEAD_CLEARANCE - entityInstance.getEyeHeight();
    }

    private float calculateGapAboveEye(EntityInstance entityInstance) {
        return surfaceY - (entityInstance.getWorldPositionStruct().getPosition().y + entityInstance.getEyeHeight());
    }

    // Climb Out \\

    boolean attemptClimbOut(
            Vector3 preCollision,
            Vector3 postCollision,
            EntityInstance entityInstance,
            boolean swimming) {

        if (!submerged || currentChunkInstance == null)
            return false;

        if (liquidViscosity > WorldSetting.SWIM_CLIMB_OUT_MAX_VISCOSITY)
            return false;

        if (!swimming && !entityInstance.getEntityInputHandle().isJump())
            return false;

        if (preCollision.x != 0f && postCollision.x == 0f) {
            Direction3Vector direction = Direction3Vector.getDirectionX((int) Math.signum(preCollision.x));

            if (tryClimbOut(direction, postCollision, entityInstance))
                return true;
        }

        if (preCollision.z != 0f && postCollision.z == 0f) {
            Direction3Vector direction = Direction3Vector.getDirectionZ((int) Math.signum(preCollision.z));

            if (tryClimbOut(direction, postCollision, entityInstance))
                return true;
        }

        return false;
    }

    private boolean tryClimbOut(Direction3Vector direction, Vector3 postCollision, EntityInstance entityInstance) {

        ChunkInstance chunkInstance = resolveNeighborChunk(currentChunkInstance, currentBlockX, currentBlockZ,
                direction);

        if (chunkInstance == null)
            return false;

        int neighborBlockX = wrapBlockCoordinate(currentBlockX + direction.x);
        int neighborBlockZ = wrapBlockCoordinate(currentBlockZ + direction.z);

        Vector3 position = entityInstance.getWorldPositionStruct().getPosition();
        float entityHeight = entityInstance.getSize().y;
        float reachY = surfaceY + entityHeight * WorldSetting.SWIM_CLIMB_OUT_HEIGHT_FRACTION;
        float standingY = findClimbOutHeight(
                chunkInstance,
                neighborBlockX,
                neighborBlockZ,
                (int) Math.floor(position.y),
                (int) Math.floor(reachY),
                entityHeight);

        if (Float.isNaN(standingY) || standingY > reachY)
            return false;

        postCollision.y = standingY + WorldSetting.SWIM_CLIMB_OUT_LIFT - position.y;

        EntityStateHandle entityStateHandle = entityInstance.getEntityStateHandle();

        entityStateHandle.getGravityVelocity().set(0, 0, 0);
        entityStateHandle.setMovementState(EntityState.IDLE);

        return true;
    }

    private ChunkInstance resolveNeighborChunk(
            ChunkInstance chunkInstance,
            int blockX,
            int blockZ,
            Direction3Vector direction) {

        boolean crossesEdge = (direction.x < 0 && blockX == 0) || (direction.x > 0 && blockX == chunkSize - 1)
                || (direction.z < 0 && blockZ == 0) || (direction.z > 0 && blockZ == chunkSize - 1);

        if (!crossesEdge)
            return chunkInstance;

        return chunkInstance.getChunkNeighbors().getNeighborChunk(direction.to2D().index);
    }

    private int wrapBlockCoordinate(int value) {

        if (value < 0)
            return value + chunkSize;

        if (value >= chunkSize)
            return value - chunkSize;

        return value;
    }

    private float findClimbOutHeight(
            ChunkInstance chunkInstance,
            int blockX,
            int blockZ,
            int feetTotalY,
            int scanTop,
            float entityHeight) {

        int scanBottom = Math.max(Math.max(0, feetTotalY), scanTop - WorldSetting.SWIM_CLIMB_OUT_SCAN_DEPTH);
        int clearanceBlocks = Math.max(1, (int) Math.ceil(entityHeight));

        for (int y = scanTop; y >= scanBottom; y--) {

            BlockHandle blockHandle = LiquidColumnUtility.getBlockAt(chunkInstance, blockManager, blockX, y, blockZ);

            if (blockHandle == null)
                return Float.NaN;

            if (isPassable(blockHandle))
                continue;

            return hasClearance(chunkInstance, blockX, blockZ, y + 1, clearanceBlocks) ? y + 1 : Float.NaN;
        }

        return Float.NaN;
    }

    private boolean hasClearance(ChunkInstance chunkInstance, int blockX, int blockZ, int fromY, int blockCount) {

        for (int i = 0; i < blockCount; i++) {

            BlockHandle blockHandle = LiquidColumnUtility.getBlockAt(chunkInstance, blockManager, blockX, fromY + i,
                    blockZ);

            if (blockHandle == null || !isPassable(blockHandle))
                return false;
        }

        return true;
    }

    private boolean isPassable(BlockHandle blockHandle) {
        return blockHandle.getGeometry() == DynamicGeometryType.NONE || LiquidColumnUtility.isLiquid(blockHandle);
    }

    // Accessible \\

    boolean isSwimming() {
        return submerged && depthFactor >= 1f;
    }

    boolean isEyeSubmerged(EntityInstance entityInstance) {
        return submerged && calculateGapAboveEye(entityInstance) > 0f;
    }

    float getSpeedMultiplier(EntityInstance entityInstance, boolean swimming) {

        if (swimming)
            return speedMultiplier;

        return speedMultiplier * calculateWadeMultiplier(entityInstance);
    }

    private float calculateWadeMultiplier(EntityInstance entityInstance) {

        float depthDrag = 1f - depthFactor * (1f - WorldSetting.WADE_DEEP_SPEED_MULTIPLIER);

        if (entityInstance.getEntityStateHandle().getMovementState() != EntityState.RUNNING)
            return depthDrag;

        return depthDrag * (1f - depthFactor * (1f - WorldSetting.WADE_RUN_SPEED_MULTIPLIER));
    }
}
