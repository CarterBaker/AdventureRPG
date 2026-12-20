package application.bootstrap.entitypipeline.npcmanager;

import application.bootstrap.entitypipeline.EntitySetting;
import application.bootstrap.entitypipeline.entity.EntityInputHandle;
import application.bootstrap.entitypipeline.entity.EntityInstance;
import application.bootstrap.entitypipeline.npc.NpcTableStruct;
import application.bootstrap.entitypipeline.pathfinding.PathStruct;
import application.bootstrap.entitypipeline.pathfindingmanager.PathfindingManager;
import application.bootstrap.physicspipeline.util.SubBlockSampleUtility;
import application.bootstrap.worldpipeline.blockmanager.BlockManager;
import application.bootstrap.worldpipeline.chunk.ChunkData;
import application.bootstrap.worldpipeline.chunk.ChunkInstance;
import application.bootstrap.worldpipeline.util.ColumnHeightUtility;
import application.bootstrap.worldpipeline.util.WorldPositionUtility;
import application.bootstrap.worldpipeline.util.WorldWrapUtility;
import application.bootstrap.worldpipeline.world.WorldHandle;
import application.bootstrap.worldpipeline.world.WorldPositionStruct;
import application.bootstrap.worldpipeline.worldstreammanager.WorldStreamManager;
import engine.root.BranchPackage;
import engine.root.EngineSetting;
import engine.util.mathematics.extras.Coordinate2Long;
import engine.util.mathematics.vectors.Vector3;

class NpcSteerBranch extends BranchPackage {

    /*
     * The legs of an NPC's minds for NpcManager. steer() walks a resident
     * toward a goal on the ground of a chunk by writing what it wants into its
     * EntityInputHandle exactly as the player's keys would, never moving it
     * itself: it follows the path PathfindingManager found it, waypoint by
     * waypoint, jumping where the next stands a full block or more above its
     * feet, and goes straight for the goal once the path is walked. It
     * searches again once the goal has drifted from where the path was found
     * to lead, once a path that fell short of the goal is walked, or once it
     * has gone too long without coming nearer where it heads, and never more
     * often than PATH_REPATH_SECONDS, so a goal it cannot reach is not searched
     * every frame. Until its first search is granted it heads straight for the
     * goal. resolveOffset() is the one measure of where a point lies from an
     * NPC, across the world's wrap, and findGround() the one way a point an
     * NPC is stood at is set on the ground the world generated there.
     */

    // Internal
    private NpcTableStruct npcTableStruct;
    private PathfindingManager pathfindingManager;
    private WorldStreamManager worldStreamManager;
    private BlockManager blockManager;

    // Scratch
    private Vector3 goalScratch;
    private Vector3 headingScratch;

    // Internal \\

    @Override
    protected void create() {

        // Scratch
        this.goalScratch = new Vector3();
        this.headingScratch = new Vector3();
    }

    @Override
    protected void get() {

        // Internal
        this.npcTableStruct = get(NpcManager.class).getResidents();
        this.pathfindingManager = get(PathfindingManager.class);
        this.worldStreamManager = get(WorldStreamManager.class);
        this.blockManager = get(BlockManager.class);
    }

    // Steer \\

    boolean steer(
            int resident,
            long goalChunkCoordinate,
            float goalX,
            float goalY,
            float goalZ,
            float arriveDistance,
            float deltaTime) {

        EntityInstance entityInstance = npcTableStruct.getEntityInstance(resident);
        PathStruct pathStruct = npcTableStruct.getPathStruct(resident);
        Vector3 goal = resolveOffset(entityInstance, goalChunkCoordinate, goalX, goalY, goalZ, goalScratch);

        pathStruct.advanceClock(deltaTime);

        if (goal.x * goal.x + goal.z * goal.z <= arriveDistance * arriveDistance)
            return false;

        if (isSearchDue(entityInstance, pathStruct, goalChunkCoordinate, goalX, goalZ))
            pathfindingManager.findPath(entityInstance, goalChunkCoordinate, goalX, goalY, goalZ, pathStruct);

        Vector3 heading = resolveHeading(entityInstance, pathStruct, goal, deltaTime);
        EntityInputHandle entityInputHandle = entityInstance.getEntityInputHandle();

        entityInputHandle.setFacingDirection(heading.x, 0f, heading.z);
        entityInputHandle.setForward(true);

        return true;
    }

    private boolean isSearchDue(
            EntityInstance entityInstance,
            PathStruct pathStruct,
            long goalChunkCoordinate,
            float goalX,
            float goalZ) {

        if (!pathStruct.isDue())
            return false;

        if (!pathStruct.isSearched() || pathStruct.isStuck())
            return true;

        if (!pathStruct.hasWaypoint() && !pathStruct.isComplete())
            return true;

        long delta = WorldWrapUtility.unwrapToGridCoordinate(
                entityInstance.getWorldHandle(),
                pathStruct.getFrameChunkCoordinate(),
                goalChunkCoordinate);
        float driftX = Coordinate2Long.unpackX(delta) * EngineSetting.CHUNK_SIZE + goalX - pathStruct.getGoalX();
        float driftZ = Coordinate2Long.unpackY(delta) * EngineSetting.CHUNK_SIZE + goalZ - pathStruct.getGoalZ();
        float drift = EntitySetting.PATH_GOAL_DRIFT_BLOCKS;

        return driftX * driftX + driftZ * driftZ > drift * drift;
    }

    private Vector3 resolveHeading(
            EntityInstance entityInstance,
            PathStruct pathStruct,
            Vector3 goal,
            float deltaTime) {

        long frameChunkCoordinate = pathStruct.getFrameChunkCoordinate();
        int feetLayer = SubBlockSampleUtility.toSub(
                entityInstance.getWorldPositionStruct().getPosition().y + EntitySetting.PATH_FEET_LIFT_BLOCKS);

        while (pathStruct.hasWaypoint()) {

            Vector3 waypoint = resolveOffset(
                    entityInstance,
                    frameChunkCoordinate,
                    pathStruct.getWaypointX() + EntitySetting.PATH_COLUMN_CENTER,
                    0f,
                    pathStruct.getWaypointZ() + EntitySetting.PATH_COLUMN_CENTER,
                    headingScratch);
            float distance = (float) Math.sqrt(waypoint.x * waypoint.x + waypoint.z * waypoint.z);
            int rise = pathStruct.getWaypointLayer() - feetLayer;

            if (distance <= EntitySetting.PATH_WAYPOINT_REACH_BLOCKS && rise < EntitySetting.PATH_JUMP_LAYERS) {
                pathStruct.advance();
                continue;
            }

            boolean stuck = pathStruct.track(distance, deltaTime);

            if (stuck || (rise >= EntitySetting.PATH_JUMP_LAYERS && distance <= EntitySetting.PATH_JUMP_REACH_BLOCKS))
                entityInstance.getEntityInputHandle().setJump(true);

            return waypoint;
        }

        if (pathStruct.track((float) Math.sqrt(goal.x * goal.x + goal.z * goal.z), deltaTime))
            entityInstance.getEntityInputHandle().setJump(true);

        return headingScratch.set(goal);
    }

    // Face \\

    void face(EntityInstance entityInstance, EntityInstance otherEntityInstance) {

        Vector3 position = otherEntityInstance.getWorldPositionStruct().getPosition();
        Vector3 size = otherEntityInstance.getSize();

        face(
                entityInstance,
                otherEntityInstance.getWorldPositionStruct().getChunkCoordinate(),
                position.x + size.x * EngineSetting.HALF,
                position.y,
                position.z + size.z * EngineSetting.HALF);
    }

    void face(EntityInstance entityInstance, long chunkCoordinate, float x, float y, float z) {

        Vector3 offset = resolveOffset(entityInstance, chunkCoordinate, x, y, z, headingScratch);
        float distance = (float) Math.sqrt(offset.x * offset.x + offset.z * offset.z);

        if (distance > EngineSetting.DIVISION_EPSILON)
            entityInstance.getEntityInputHandle().setFacingDirection(offset.x / distance, 0f, offset.z / distance);
    }

    // Ground \\

    int findGround(WorldHandle worldHandle, long chunkCoordinate, float x, float y, float z) {

        int columnX = Coordinate2Long.unpackX(chunkCoordinate) * EngineSetting.CHUNK_SIZE + (int) Math.floor(x);
        int columnZ = Coordinate2Long.unpackY(chunkCoordinate) * EngineSetting.CHUNK_SIZE + (int) Math.floor(z);
        ChunkInstance chunkInstance = worldStreamManager.getChunkInstance(
                ColumnHeightUtility.resolveColumnChunk(worldHandle, columnX, columnZ));

        if (chunkInstance == null || !chunkInstance.getChunkDataSyncContainer().hasData(ChunkData.GENERATION_DATA))
            return EngineSetting.INDEX_NOT_FOUND;

        return WorldPositionUtility.findStandingHeight(
                chunkInstance,
                blockManager,
                Math.floorMod(columnX, EngineSetting.CHUNK_SIZE),
                (int) Math.floor(y),
                Math.floorMod(columnZ, EngineSetting.CHUNK_SIZE),
                EntitySetting.NPC_GROUND_REACH_BLOCKS);
    }

    // Offset \\

    Vector3 resolveOffset(EntityInstance entityInstance, long chunkCoordinate, float x, float y, float z, Vector3 out) {

        WorldPositionStruct worldPositionStruct = entityInstance.getWorldPositionStruct();
        long delta = WorldWrapUtility.unwrapToGridCoordinate(
                entityInstance.getWorldHandle(),
                chunkCoordinate,
                worldPositionStruct.getChunkCoordinate());
        Vector3 position = worldPositionStruct.getPosition();
        Vector3 size = entityInstance.getSize();

        return out.set(
                x - (Coordinate2Long.unpackX(delta) * EngineSetting.CHUNK_SIZE + position.x + size.x
                * EngineSetting.HALF),
                y - position.y,
                z - (Coordinate2Long.unpackY(delta) * EngineSetting.CHUNK_SIZE + position.z + size.z
                * EngineSetting.HALF));
    }
}
