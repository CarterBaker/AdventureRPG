package application.bootstrap.entitypipeline.pathfindingmanager;

import application.bootstrap.entitypipeline.EntitySetting;
import application.bootstrap.entitypipeline.entity.EntityInstance;
import application.bootstrap.entitypipeline.pathfinding.PathStruct;
import application.bootstrap.worldpipeline.util.WorldWrapUtility;
import application.bootstrap.worldpipeline.world.WorldHandle;
import application.bootstrap.worldpipeline.world.WorldPositionStruct;
import engine.root.EngineSetting;
import engine.root.ManagerPackage;
import engine.util.mathematics.extras.Coordinate2Long;
import engine.util.mathematics.extras.Coordinate3Long;
import engine.util.mathematics.vectors.Vector3;
import it.unimi.dsi.fastutil.longs.LongArrayList;

public class PathfindingManager extends ManagerPackage {

    /*
     * Finds the way through the block grid for whatever walks it without a player behind it. findPath() is the one
     * place a way is found: it searches from where an entity stands toward a goal on the ground of a chunk and writes
     * the way into that walker's PathStruct. findWay() finds the way between two points instead, whoever is to walk it
     * and wherever they stand now, and collectGround() names every column a body can stand on within a walk's reach of
     * any of several others; both answer the same for the same ground, whenever asked, and say whether all of it was
     * in the world. One who squeezes is let past whatever items stand in the way, and up and down a bank too high for
     * others, and looks further about. PathTerrainBranch reads the world into where a body of the entity's height can
     * stand, climb and drop, and PathSearchBranch runs A* over it, bounded in reach and in the nodes it may open so no
     * search costs more than its share of a frame. At most PATH_SEARCHES_PER_FRAME searches run in a frame; a walker
     * refused one keeps walking what it has and asks again the next, and whoever needs several asks canSearch() first.
     */

    // Branches
    private PathSearchBranch pathSearchBranch;

    // Budget
    private int searchesLeft;

    // Internal \\

    @Override
    protected void create() {

        // Branches
        create(PathTerrainBranch.class);
        this.pathSearchBranch = create(PathSearchBranch.class);
    }

    // Update \\

    @Override
    protected void update() {
        searchesLeft = EntitySetting.PATH_SEARCHES_PER_FRAME;
    }

    // Search \\

    public boolean findPath(
            EntityInstance entityInstance,
            long goalChunkCoordinate,
            float goalX,
            float goalY,
            float goalZ,
            PathStruct pathStruct) {

        if (searchesLeft <= 0)
            return false;

        WorldPositionStruct worldPositionStruct = entityInstance.getWorldPositionStruct();
        long frameChunkCoordinate = worldPositionStruct.getChunkCoordinate();
        long delta = WorldWrapUtility.unwrapToGridCoordinate(
                entityInstance.getWorldHandle(), frameChunkCoordinate, goalChunkCoordinate);
        Vector3 position = worldPositionStruct.getPosition();
        Vector3 size = entityInstance.getSize();

        searchesLeft--;
        pathSearchBranch.search(
                entityInstance.getWorldHandle(),
                size.y,
                frameChunkCoordinate,
                position.x + size.x * EngineSetting.HALF,
                position.y,
                position.z + size.z * EngineSetting.HALF,
                Coordinate2Long.unpackX(delta) * EngineSetting.CHUNK_SIZE + goalX,
                goalY,
                Coordinate2Long.unpackY(delta) * EngineSetting.CHUNK_SIZE + goalZ,
                EntitySetting.PATH_GOAL_RADIUS_BLOCKS,
                EntitySetting.PATH_GOAL_LAYER_TOLERANCE,
                EntitySetting.PATH_NODE_LIMIT, false,
                pathStruct);

        return true;
    }

    public boolean canSearch() {
        return searchesLeft > 0;
    }

    public boolean findWay(
            WorldHandle worldHandle,
            float height,
            long frameChunkCoordinate,
            Vector3 start,
            Vector3 goal,
            boolean squeezing,
            PathStruct pathStruct) {

        searchesLeft--;

        return pathSearchBranch.search(
                worldHandle, height, frameChunkCoordinate, start.x, start.y, start.z, goal.x, goal.y, goal.z, 0,
                squeezing ? EntitySetting.PATH_GOAL_LAYER_TOLERANCE : 0,
                squeezing ? EntitySetting.PATH_NODE_CAPACITY : EntitySetting.PATH_WAY_NODE_LIMIT,
                squeezing, pathStruct);
    }

    public boolean collectGround(
            WorldHandle worldHandle,
            float height,
            long frameChunkCoordinate,
            LongArrayList starts,
            int reach,
            LongArrayList columns) {

        searchesLeft--;

        return pathSearchBranch.collect(worldHandle, height, frameChunkCoordinate, starts, reach, columns);
    }

    public static long toStart(float x, float feetY, float z) {
        return Coordinate3Long.pack((int) Math.floor(x), PathSearchBranch.toLayer(feetY), (int) Math.floor(z));
    }
}
