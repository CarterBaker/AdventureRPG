package application.bootstrap.entitypipeline.pathfindingmanager;

import application.bootstrap.entitypipeline.EntitySetting;
import application.bootstrap.entitypipeline.pathfinding.PathGait;
import application.bootstrap.entitypipeline.pathfinding.PathLayer;
import application.bootstrap.geometrypipeline.GeometrySetting;
import application.bootstrap.physicspipeline.PhysicsSetting;
import application.bootstrap.worldpipeline.block.BlockHandle;
import application.bootstrap.worldpipeline.blockmanager.BlockManager;
import application.bootstrap.worldpipeline.chunk.ChunkData;
import application.bootstrap.worldpipeline.chunk.ChunkInstance;
import application.bootstrap.worldpipeline.subchunk.SubChunkInstance;
import application.bootstrap.worldpipeline.treemanager.TreeManager;
import application.bootstrap.worldpipeline.util.SubBlockUtility;
import application.bootstrap.worldpipeline.util.WorldWrapUtility;
import application.bootstrap.worldpipeline.world.WorldHandle;
import application.bootstrap.worldpipeline.worlditemmanager.WorldItemSpaceSystem;
import application.bootstrap.worldpipeline.worldstreammanager.WorldStreamManager;
import application.bootstrap.worldpipeline.worlditem.WorldItemInstance;
import engine.root.BranchPackage;
import engine.root.EngineSetting;
import engine.util.mathematics.extras.Coordinate2Long;
import engine.util.mathematics.extras.Coordinate3Int;
import engine.util.mathematics.extras.Coordinate3Long;
import it.unimi.dsi.fastutil.floats.FloatArrayList;
import it.unimi.dsi.fastutil.longs.Long2IntOpenHashMap;
import it.unimi.dsi.fastutil.longs.LongOpenHashSet;
import it.unimi.dsi.fastutil.objects.ObjectArrayList;

class PathTerrainBranch extends BranchPackage {

    /*
     * Reads the world for PathSearchBranch as block columns of sub-block layers, X and Z measured from the corner of
     * the chunk a search begins in and free to run into its neighbors across the world's wrap, layers counted up from
     * the bottom of the world. A layer is SOLID when anything solid fills one of its four sub-cells, LIQUID when water
     * does, and OPEN otherwise. begin() fixes the frame and the body's height in layers, and gathers every solid item
     * box and tree wood box within the search's reach once, marking each layer they fill as solid, exactly as
     * collision stops a body on them, but for what is low enough to step over or slight enough to step round, such as
     * whatever people carry off. The PathGait of the search says what else is let by: one squeezing or looking passes
     * furniture, one looking keeps which layers it fills (isFurnished()), and one squeezing scrambles up and down a
     * bank too high for others. A door is in nobody's way, and getDoor() names the one a column lies in, for whoever
     * goes through it to open. resolveFloor() is the one place that decides where a body stepping into a column comes
     * to stand, each column resolved once a search from each layer it is stepped into from, resolveGround() finds the
     * floor a search begins on, and canRise() says whether a climb has room above the column it leaves, which only one
     * walking needs for a single block. A chunk whose ground or whose items are not in the world yet reads as solid,
     * so no way is found through what is not there, and isReady() says whether a search read any such. The last chunk
     * and the last block cell read are kept, as a search reads the same few over and over.
     */

    // Internal
    private WorldStreamManager worldStreamManager;
    private BlockManager blockManager;
    private WorldItemSpaceSystem worldItemSpaceSystem;
    private TreeManager treeManager;

    // Settings
    private int divisions;
    private float subBlockSize;
    private int worldTopLayer;
    private int[] layerMasks;

    // Frame
    private WorldHandle worldHandle;
    private long frameChunkCoordinate;
    private int clearance;
    private PathGait pathGait;
    private int dropLayers;
    private boolean ready;
    private int radius;

    // Chunk Cache
    private boolean chunkCached;
    private int cachedChunkX;
    private int cachedChunkZ;
    private ChunkInstance cachedChunkInstance;

    // Cell Cache
    private boolean cellCached;
    private int cachedCellX;
    private int cachedCellY;
    private int cachedCellZ;
    private int cachedSolidMask;
    private int cachedLiquidMask;

    // Obstacles
    private FloatArrayList obstacleBoxes;
    private LongOpenHashSet obstacleLayers;
    private LongOpenHashSet furnishedLayers;
    private int boxStride;

    // Doors
    private ObjectArrayList<WorldItemInstance> doors;
    private FloatArrayList doorBoxes;
    private Long2IntOpenHashMap column2Door;

    // Floors
    private Long2IntOpenHashMap step2Floor;

    // Internal \\

    @Override
    protected void create() {

        // Settings
        this.divisions = EngineSetting.SUB_BLOCK_DIVISIONS;
        this.subBlockSize = GeometrySetting.SUB_BLOCK_SIZE;
        this.worldTopLayer = EngineSetting.WORLD_HEIGHT * EngineSetting.CHUNK_SIZE * EngineSetting.SUB_BLOCK_DIVISIONS;
        this.layerMasks = new int[EngineSetting.SUB_BLOCK_DIVISIONS];

        for (int octantY = 0; octantY < EngineSetting.SUB_BLOCK_DIVISIONS; octantY++)
            layerMasks[octantY] = SubBlockUtility.layerMask(octantY);

        // Obstacles
        this.obstacleBoxes = new FloatArrayList();
        this.obstacleLayers = new LongOpenHashSet(EntitySetting.PATH_OBSTACLE_CAPACITY);
        this.furnishedLayers = new LongOpenHashSet(EntitySetting.PATH_OBSTACLE_CAPACITY);
        this.boxStride = EngineSetting.AXIS_COUNT * EngineSetting.RANGE_ENDS;

        // Doors
        this.doors = new ObjectArrayList<>();
        this.doorBoxes = new FloatArrayList();
        this.column2Door = new Long2IntOpenHashMap();
        this.column2Door.defaultReturnValue(EngineSetting.INDEX_NOT_FOUND);

        // Floors
        this.step2Floor = new Long2IntOpenHashMap(EntitySetting.PATH_NODE_CAPACITY);
        this.step2Floor.defaultReturnValue(EntitySetting.PATH_FLOOR_UNRESOLVED);
    }

    @Override
    protected void get() {

        // Internal
        this.worldStreamManager = get(WorldStreamManager.class);
        this.blockManager = get(BlockManager.class);
        this.worldItemSpaceSystem = get(WorldItemSpaceSystem.class);
        this.treeManager = get(TreeManager.class);
    }

    // Frame \\

    void begin(
            WorldHandle worldHandle,
            float height,
            long frameChunkCoordinate,
            int startX,
            int startLayer,
            int startZ,
            int radius,
            PathGait pathGait) {

        this.worldHandle = worldHandle;
        this.frameChunkCoordinate = frameChunkCoordinate;
        this.clearance = Math.max(1, (int) Math.ceil(height / subBlockSize - EntitySetting.PATH_CLEARANCE_EPSILON));
        this.pathGait = pathGait;
        this.dropLayers = pathGait == PathGait.SQUEEZING
                ? EntitySetting.PATH_SCRAMBLE_LAYERS
                : EntitySetting.PATH_DROP_LAYERS;
        this.radius = radius;
        this.ready = true;
        this.chunkCached = false;
        this.cellCached = false;

        step2Floor.clear();
        gatherObstacles(startX, startLayer, startZ);
    }

    private void gatherObstacles(int startX, int startLayer, int startZ) {

        int span = EntitySetting.PATH_SEARCH_HEIGHT_LAYERS;
        float minX = startX - radius;
        float minZ = startZ - radius;
        float maxX = startX + radius + 1;
        float maxZ = startZ + radius + 1;
        float minY = Math.max(0, startLayer - span) * subBlockSize;
        float maxY = (startLayer + span + 1) * subBlockSize;

        worldItemSpaceSystem.collectWalkBoxes(
                worldHandle, frameChunkCoordinate, minX, minY, minZ, maxX, maxY, maxZ, obstacleBoxes, doors, doorBoxes);

        obstacleLayers.clear();
        furnishedLayers.clear();
        column2Door.clear();

        if (pathGait == PathGait.LOOKING)
            fillObstacles(furnishedLayers, minX, minY, minZ, maxX, maxY, maxZ);

        if (pathGait != PathGait.WALKING)
            obstacleBoxes.clear();

        treeManager.collectWoodBoxes(
                worldHandle, frameChunkCoordinate, minX, minY, minZ, maxX, maxY, maxZ, obstacleBoxes);

        fillObstacles(obstacleLayers, minX, minY, minZ, maxX, maxY, maxZ);

        for (int door = 0; door < doors.size(); door++)
            fillLayers(doorBoxes, door * boxStride, minX, minY, minZ, maxX, maxY, maxZ, null, door);

        obstacleBoxes.clear();
        doorBoxes.clear();
    }

    private void fillObstacles(
            LongOpenHashSet layers,
            float minX,
            float minY,
            float minZ,
            float maxX,
            float maxY,
            float maxZ) {
        for (int box = 0; box < obstacleBoxes.size(); box += boxStride)
            if (isInTheWay(box))
                fillLayers(obstacleBoxes, box, minX, minY, minZ, maxX, maxY, maxZ, layers,
                        EngineSetting.INDEX_NOT_FOUND);
    }

    private boolean isInTheWay(int box) {
        return resolveSpan(box, EngineSetting.AXIS_Y) > EntitySetting.PATH_STEP_OVER_BLOCKS
                && Math.max(resolveSpan(box, EngineSetting.AXIS_X), resolveSpan(box, EngineSetting.AXIS_Z))
                        > EntitySetting.PATH_STEP_ROUND_BLOCKS;
    }

    private float resolveSpan(int box, int axis) {
        return obstacleBoxes.getFloat(box + EngineSetting.AXIS_COUNT + axis) - obstacleBoxes.getFloat(box + axis);
    }

    private void fillLayers(
            FloatArrayList boxes,
            int box,
            float minX,
            float minY,
            float minZ,
            float maxX,
            float maxY,
            float maxZ,
            LongOpenHashSet layers,
            int door) {

        float skin = PhysicsSetting.COLLISION_SKIN_BLOCKS;
        int max = box + EngineSetting.AXIS_COUNT;
        int firstX = (int) Math.floor(Math.max(minX, boxes.getFloat(box + EngineSetting.AXIS_X) + skin));
        int lastX = (int) Math.floor(Math.min(maxX - skin, boxes.getFloat(max + EngineSetting.AXIS_X) - skin));
        int firstLayer = (int) Math.floor(
                Math.max(minY, boxes.getFloat(box + EngineSetting.AXIS_Y) + skin) / subBlockSize);
        int lastLayer = (int) Math.floor(
                Math.min(maxY - skin, boxes.getFloat(max + EngineSetting.AXIS_Y) - skin) / subBlockSize);
        int firstZ = (int) Math.floor(Math.max(minZ, boxes.getFloat(box + EngineSetting.AXIS_Z) + skin));
        int lastZ = (int) Math.floor(Math.min(maxZ - skin, boxes.getFloat(max + EngineSetting.AXIS_Z) - skin));

        for (int x = firstX; x <= lastX; x++)
            for (int z = firstZ; z <= lastZ; z++)
                for (int layer = firstLayer; layer <= lastLayer; layer++)
                    if (door == EngineSetting.INDEX_NOT_FOUND)
                        layers.add(Coordinate3Long.pack(x, layer, z));
                    else
                        column2Door.put(Coordinate3Long.pack(x, layer, z), door);
    }

    WorldItemInstance getDoor(int x, int layer, int z) {

        int door = column2Door.isEmpty() ? EngineSetting.INDEX_NOT_FOUND
                : column2Door.get(Coordinate3Long.pack(x, layer, z));

        return door == EngineSetting.INDEX_NOT_FOUND ? null : doors.get(door);
    }

    boolean isFurnished(int x, int floor, int z) {

        for (int layer = floor; layer < floor + clearance; layer++)
            if (furnishedLayers.contains(Coordinate3Long.pack(x, layer, z)))
                return true;

        return false;
    }

    // Floor \\

    int resolveFloor(int x, int z, int fromLayer) {

        long step = Coordinate3Long.pack(x, fromLayer, z);
        int floor = step2Floor.get(step);

        if (floor == EntitySetting.PATH_FLOOR_UNRESOLVED) {
            floor = pathGait == PathGait.SQUEEZING ? resolveGround(x, z, fromLayer)
                    : scanFloor(x, z, fromLayer, EntitySetting.PATH_CLIMB_LAYERS);
            step2Floor.put(step, floor);
        }

        return floor;
    }

    int resolveGround(int x, int z, int fromLayer) {

        int floor = scanFloor(x, z, fromLayer, EntitySetting.PATH_CLIMB_LAYERS);

        return floor != EntitySetting.PATH_LAYER_NONE ? floor
                : scanFloor(x, z, fromLayer, EntitySetting.PATH_SCRAMBLE_LAYERS);
    }

    private int scanFloor(int x, int z, int fromLayer, int climbLayers) {

        int climbTop = fromLayer + climbLayers;
        int bottom = fromLayer - dropLayers - 1;
        int run = 0;

        for (int layer = climbTop + clearance - 1; layer >= bottom; layer--) {

            PathLayer sample = sample(x, layer, z);

            if (sample == PathLayer.OPEN) {
                run++;
                continue;
            }

            if (sample == PathLayer.LIQUID)
                return EntitySetting.PATH_LAYER_NONE;

            int floor = layer + 1;

            if (floor <= climbTop && run >= Math.max(clearance, fromLayer + clearance - floor))
                return floor;

            run = 0;
        }

        return EntitySetting.PATH_LAYER_NONE;
    }

    boolean canRise(int x, int z, int fromLayer, int toLayer) {

        if (pathGait != PathGait.WALKING && toLayer - fromLayer <= EntitySetting.PATH_CLIMB_LAYERS)
            return true;

        for (int layer = fromLayer + clearance; layer < toLayer + clearance; layer++)
            if (sample(x, layer, z) != PathLayer.OPEN)
                return false;

        return true;
    }

    boolean isReady() {
        return ready;
    }

    // Sample \\

    private PathLayer sample(int x, int layer, int z) {

        if (layer < 0)
            return PathLayer.SOLID;

        if (layer >= worldTopLayer)
            return PathLayer.OPEN;

        if (!obstacleLayers.isEmpty() && obstacleLayers.contains(Coordinate3Long.pack(x, layer, z)))
            return PathLayer.SOLID;

        readCell(x, layer / divisions, z);

        int layerMask = layerMasks[layer % divisions];

        if ((cachedSolidMask & layerMask) != GeometrySetting.SUB_BLOCK_MASK_EMPTY)
            return PathLayer.SOLID;

        if ((cachedLiquidMask & layerMask) != GeometrySetting.SUB_BLOCK_MASK_EMPTY)
            return PathLayer.LIQUID;

        return PathLayer.OPEN;
    }

    private void readCell(int cellX, int cellY, int cellZ) {

        if (cellCached && cellX == cachedCellX && cellY == cachedCellY && cellZ == cachedCellZ)
            return;

        cellCached = true;
        cachedCellX = cellX;
        cachedCellY = cellY;
        cachedCellZ = cellZ;
        cachedSolidMask = GeometrySetting.SUB_BLOCK_MASK_EMPTY;
        cachedLiquidMask = GeometrySetting.SUB_BLOCK_MASK_EMPTY;

        int chunkSize = EngineSetting.CHUNK_SIZE;
        ChunkInstance chunkInstance = resolveChunk(Math.floorDiv(cellX, chunkSize), Math.floorDiv(cellZ, chunkSize));

        if (chunkInstance == null) {
            cachedSolidMask = GeometrySetting.SUB_BLOCK_MASK_FULL;
            return;
        }

        SubChunkInstance subChunkInstance = chunkInstance.getSubChunk(cellY / chunkSize);
        int cellXYZ = Coordinate3Int.pack(
                Math.floorMod(cellX, chunkSize),
                cellY % chunkSize,
                Math.floorMod(cellZ, chunkSize));
        int mask = subChunkInstance.getSubBlockMask(cellXYZ);

        if (mask == GeometrySetting.SUB_BLOCK_MASK_EMPTY)
            return;

        BlockHandle blockHandle = blockManager.getBlockHandleFromBlockID(subChunkInstance.getBlock(cellXYZ));

        switch (blockHandle.getGeometry()) {
            case NONE -> {
            }
            case LIQUID -> cachedLiquidMask = mask;
            default -> cachedSolidMask = mask;
        }
    }

    private ChunkInstance resolveChunk(int offsetX, int offsetZ) {

        if (chunkCached && offsetX == cachedChunkX && offsetZ == cachedChunkZ)
            return cachedChunkInstance;

        long chunkCoordinate = WorldWrapUtility.wrapAroundWorld(
                worldHandle,
                Coordinate2Long.add(frameChunkCoordinate, offsetX, offsetZ));
        ChunkInstance chunkInstance = worldStreamManager.getChunkInstance(chunkCoordinate);

        chunkCached = true;
        cachedChunkX = offsetX;
        cachedChunkZ = offsetZ;
        cachedChunkInstance = chunkInstance != null
                && chunkInstance.getChunkDataSyncContainer().hasData(ChunkData.ITEM_STAND_DATA)
                ? chunkInstance
                : null;
        ready &= cachedChunkInstance != null;

        return cachedChunkInstance;
    }
}
