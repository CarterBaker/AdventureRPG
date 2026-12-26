package application.bootstrap.entitypipeline.pathfindingmanager;

import application.bootstrap.entitypipeline.EntitySetting;
import application.bootstrap.entitypipeline.pathfinding.PathGait;
import application.bootstrap.entitypipeline.pathfinding.PathStruct;
import application.bootstrap.physicspipeline.util.SubBlockSampleUtility;
import application.bootstrap.worldpipeline.world.WorldHandle;
import application.bootstrap.worldpipeline.worlditem.WorldItemInstance;
import engine.root.BranchPackage;
import engine.util.mathematics.extras.Coordinate3Long;
import engine.util.mathematics.extras.Direction2Vector;
import it.unimi.dsi.fastutil.longs.Long2IntOpenHashMap;
import it.unimi.dsi.fastutil.longs.LongArrayList;

class PathSearchBranch extends BranchPackage {

    /*
     * A* over PathTerrainBranch's columns for PathfindingManager. A node is a column and the layer a body stands on
     * there; from each it steps into the eight columns around it, onto whatever floor it can climb to or drop onto,
     * and cuts a corner only on level ground with both sides of the corner open to it. A step costs its length, more
     * for every layer it climbs and a little for every layer it drops, and the search leans toward its goal by
     * PATH_HEURISTIC_WEIGHT, trading a slightly longer way for far fewer nodes. It opens at most PATH_NODE_LIMIT nodes
     * within PATH_SEARCH_RADIUS_BLOCKS of the start; a search that runs out first keeps the way to the node that came
     * nearest the goal, so a far goal is walked toward a stretch at a time. The way is written into the PathStruct
     * without the waypoints along a straight level run, leaving only where it turns, climbs, drops or goes through a
     * door. collect() spreads over the same steps from any number of columns with no goal at all, the shortest walk
     * first, and lists every column within reach that a body can stand on with no furniture in it. Every node array,
     * the heap and the node index are kept and reused, so a search allocates nothing.
     */

    // Internal
    private PathTerrainBranch pathTerrainBranch;

    // Nodes
    private int[] nodeX;
    private int[] nodeLayer;
    private int[] nodeZ;
    private int[] nodeParent;
    private float[] nodeCost;
    private float[] nodeEstimate;
    private boolean[] nodeClosed;
    private int[] nodeHeapIndex;
    private int nodeCount;
    private Long2IntOpenHashMap key2Node;

    // Heap
    private int[] heap;
    private int heapSize;

    // Chain
    private int[] chain;

    // Steps
    private int[] stepFloors;

    // Goal
    private int goalX;
    private int goalLayer;
    private int goalZ;
    private float heuristicWeight;
    private int goalRadius;
    private int goalLayers;

    // Start
    private int startX;
    private int startZ;
    private int searchRadius;
    private int dropLayers;

    // Internal \\

    @Override
    protected void create() {

        int capacity = EntitySetting.PATH_NODE_CAPACITY;

        // Nodes
        this.nodeX = new int[capacity];
        this.nodeLayer = new int[capacity];
        this.nodeZ = new int[capacity];
        this.nodeParent = new int[capacity];
        this.nodeCost = new float[capacity];
        this.nodeEstimate = new float[capacity];
        this.nodeClosed = new boolean[capacity];
        this.nodeHeapIndex = new int[capacity];
        this.key2Node = new Long2IntOpenHashMap(capacity);
        this.key2Node.defaultReturnValue(EntitySetting.PATH_NODE_NONE);

        // Heap
        this.heap = new int[capacity];

        // Chain
        this.chain = new int[capacity];

        // Steps
        this.stepFloors = new int[Direction2Vector.LENGTH];
    }

    @Override
    protected void get() {

        // Internal
        this.pathTerrainBranch = get(PathTerrainBranch.class);
    }

    // Search \\

    boolean search(
            WorldHandle worldHandle,
            float height,
            long frameChunkCoordinate,
            float startPositionX,
            float startPositionY,
            float startPositionZ,
            float goalPositionX,
            float goalPositionY,
            float goalPositionZ,
            int radius,
            int layers,
            int nodeLimit,
            boolean squeezing,
            PathStruct pathStruct) {

        startX = (int) Math.floor(startPositionX);
        startZ = (int) Math.floor(startPositionZ);
        searchRadius = squeezing ? EntitySetting.PATH_SQUEEZE_RADIUS_BLOCKS : EntitySetting.PATH_SEARCH_RADIUS_BLOCKS;
        dropLayers = EntitySetting.PATH_SCRAMBLE_LAYERS;
        heuristicWeight = EntitySetting.PATH_HEURISTIC_WEIGHT;
        goalX = (int) Math.floor(goalPositionX);
        goalLayer = toLayer(goalPositionY);
        goalZ = (int) Math.floor(goalPositionZ);
        goalRadius = radius;
        goalLayers = layers;

        int startLayer = toLayer(startPositionY);

        pathStruct.begin(frameChunkCoordinate, goalPositionX, goalPositionZ);
        pathTerrainBranch.begin(worldHandle, height, frameChunkCoordinate, startX, startLayer, startZ, searchRadius,
                squeezing ? PathGait.SQUEEZING : PathGait.WALKING);
        reset();

        int best = open(startX, startLayer, startZ, EntitySetting.PATH_NODE_NONE, 0f);
        float bestHeuristic = heuristic(startX, startLayer, startZ);
        int reached = EntitySetting.PATH_NODE_NONE;
        int expanded = 0;

        while (heapSize > 0 && expanded < nodeLimit) {

            int node = pop();

            nodeClosed[node] = true;
            expanded++;

            if (isGoal(node)) {
                reached = node;
                break;
            }

            float nodeHeuristic = heuristic(nodeX[node], nodeLayer[node], nodeZ[node]);

            if (nodeHeuristic < bestHeuristic) {
                best = node;
                bestHeuristic = nodeHeuristic;
            }

            expand(node);
        }

        boolean reachedGoal = reached != EntitySetting.PATH_NODE_NONE;
        boolean written = write(pathStruct, reachedGoal ? reached : best);

        pathStruct.finish(reachedGoal && written);

        return pathTerrainBranch.isReady();
    }

    boolean collect(
            WorldHandle worldHandle,
            float height,
            long frameChunkCoordinate,
            LongArrayList starts,
            int reach,
            LongArrayList columns) {

        frameStarts(starts, reach);
        dropLayers = EntitySetting.PATH_CLIMB_LAYERS;
        heuristicWeight = 0f;

        pathTerrainBranch.begin(worldHandle, height, frameChunkCoordinate, startX, goalLayer, startZ, searchRadius,
                PathGait.LOOKING);
        reset();
        columns.clear();

        for (int i = 0; i < starts.size(); i++)
            openStart(starts.getLong(i), 0, 0);

        for (int i = 0; heapSize == 0 && i < Direction2Vector.LENGTH; i++)
            openStart(starts.getLong(0), Direction2Vector.VALUES[i].x, Direction2Vector.VALUES[i].y);

        while (heapSize > 0 && nodeCount < EntitySetting.PATH_NODE_LIMIT) {

            int node = pop();

            nodeClosed[node] = true;

            if (nodeCost[node] > reach)
                break;

            if (!pathTerrainBranch.isFurnished(nodeX[node], nodeLayer[node], nodeZ[node]))
                columns.add(Coordinate3Long.pack(nodeX[node], nodeLayer[node], nodeZ[node]));

            expand(node);
        }

        return pathTerrainBranch.isReady();
    }

    private void frameStarts(LongArrayList starts, int reach) {

        int minX = Integer.MAX_VALUE;
        int minLayer = Integer.MAX_VALUE;
        int minZ = Integer.MAX_VALUE;
        int maxX = Integer.MIN_VALUE;
        int maxLayer = Integer.MIN_VALUE;
        int maxZ = Integer.MIN_VALUE;

        for (int i = 0; i < starts.size(); i++) {

            long start = starts.getLong(i);

            minX = Math.min(minX, Coordinate3Long.unpackX(start));
            minLayer = Math.min(minLayer, Coordinate3Long.unpackY(start));
            minZ = Math.min(minZ, Coordinate3Long.unpackZ(start));
            maxX = Math.max(maxX, Coordinate3Long.unpackX(start));
            maxLayer = Math.max(maxLayer, Coordinate3Long.unpackY(start));
            maxZ = Math.max(maxZ, Coordinate3Long.unpackZ(start));
        }

        startX = (minX + maxX) >> 1;
        startZ = (minZ + maxZ) >> 1;
        goalX = startX;
        goalLayer = (minLayer + maxLayer) >> 1;
        goalZ = startZ;
        searchRadius = (Math.max(maxX - minX, maxZ - minZ) + 1 >> 1) + reach;
    }

    private void openStart(long start, int stepX, int stepZ) {

        int x = Coordinate3Long.unpackX(start) + stepX;
        int z = Coordinate3Long.unpackZ(start) + stepZ;
        int floor = pathTerrainBranch.resolveGround(x, z, Coordinate3Long.unpackY(start));

        if (floor != EntitySetting.PATH_LAYER_NONE
                && !key2Node.containsKey(Coordinate3Long.pack(x, floor, z)))
            open(x, floor, z, EntitySetting.PATH_NODE_NONE, 0f);
    }

    private void reset() {

        nodeCount = 0;
        heapSize = 0;
        key2Node.clear();
    }

    static int toLayer(float feetY) {
        return SubBlockSampleUtility.toSub(feetY + EntitySetting.PATH_FEET_LIFT_BLOCKS);
    }

    // Expand \\

    private void expand(int node) {

        int x = nodeX[node];
        int layer = nodeLayer[node];
        int z = nodeZ[node];
        Direction2Vector[] directions = Direction2Vector.VALUES;
        int count = Direction2Vector.LENGTH;

        for (int i = 0; i < count; i++)
            stepFloors[i] = isDiagonal(directions[i]) ? EntitySetting.PATH_LAYER_NONE
                    : resolveStep(x, layer, z, directions[i]);

        for (int i = 0; i < count; i++) {

            Direction2Vector direction = directions[i];

            if (!isDiagonal(direction))
                continue;

            if (stepFloors[(i + count - 1) % count] != layer || stepFloors[(i + 1) % count] != layer)
                continue;

            if (resolveStep(x, layer, z, direction) == layer)
                stepFloors[i] = layer;
        }

        for (int i = 0; i < count; i++) {

            int floor = stepFloors[i];

            if (floor == EntitySetting.PATH_LAYER_NONE)
                continue;

            relax(node, x + directions[i].x, floor, z + directions[i].y, resolveStepCost(directions[i], layer, floor));
        }
    }

    private int resolveStep(int x, int layer, int z, Direction2Vector direction) {

        int nextX = x + direction.x;
        int nextZ = z + direction.y;

        if (Math.abs(nextX - startX) > searchRadius || Math.abs(nextZ - startZ) > searchRadius)
            return EntitySetting.PATH_LAYER_NONE;

        int floor = pathTerrainBranch.resolveFloor(nextX, nextZ, layer);

        if (layer - floor > dropLayers)
            return EntitySetting.PATH_LAYER_NONE;

        if (floor > layer && !pathTerrainBranch.canRise(x, z, layer, floor))
            return EntitySetting.PATH_LAYER_NONE;

        return floor;
    }

    private float resolveStepCost(Direction2Vector direction, int fromLayer, int toLayer) {

        float cost = isDiagonal(direction) ? EntitySetting.PATH_DIAGONAL_COST : EntitySetting.PATH_STRAIGHT_COST;

        if (toLayer > fromLayer)
            return cost + (toLayer - fromLayer) * EntitySetting.PATH_CLIMB_COST_PER_LAYER;

        return cost + (fromLayer - toLayer) * EntitySetting.PATH_DROP_COST_PER_LAYER;
    }

    private boolean isDiagonal(Direction2Vector direction) {
        return direction.x != 0 && direction.y != 0;
    }

    // Nodes \\

    private void relax(int parent, int x, int layer, int z, float stepCost) {

        long key = Coordinate3Long.pack(x, layer, z);
        int node = key2Node.get(key);
        float cost = nodeCost[parent] + stepCost;

        if (node == EntitySetting.PATH_NODE_NONE) {
            open(x, layer, z, parent, cost);
            return;
        }

        if (nodeClosed[node] || cost >= nodeCost[node])
            return;

        nodeParent[node] = parent;
        nodeCost[node] = cost;
        nodeEstimate[node] = cost + heuristic(x, layer, z) * heuristicWeight;
        siftUp(nodeHeapIndex[node]);
    }

    private int open(int x, int layer, int z, int parent, float cost) {

        if (nodeCount >= nodeX.length)
            return EntitySetting.PATH_NODE_NONE;

        int node = nodeCount++;

        nodeX[node] = x;
        nodeLayer[node] = layer;
        nodeZ[node] = z;
        nodeParent[node] = parent;
        nodeCost[node] = cost;
        nodeEstimate[node] = cost + heuristic(x, layer, z) * heuristicWeight;
        nodeClosed[node] = false;
        key2Node.put(Coordinate3Long.pack(x, layer, z), node);
        push(node);

        return node;
    }

    private float heuristic(int x, int layer, int z) {

        int distanceX = Math.abs(x - goalX);
        int distanceZ = Math.abs(z - goalZ);
        int diagonal = Math.min(distanceX, distanceZ);
        int straight = Math.max(distanceX, distanceZ) - diagonal;

        return straight * EntitySetting.PATH_STRAIGHT_COST
                + diagonal * EntitySetting.PATH_DIAGONAL_COST
                + Math.abs(layer - goalLayer) * EntitySetting.PATH_DROP_COST_PER_LAYER;
    }

    private boolean isGoal(int node) {
        return Math.abs(nodeX[node] - goalX) <= goalRadius
                && Math.abs(nodeZ[node] - goalZ) <= goalRadius
                && Math.abs(nodeLayer[node] - goalLayer) <= goalLayers;
    }

    // Heap \\

    private void push(int node) {

        heap[heapSize] = node;
        nodeHeapIndex[node] = heapSize;
        heapSize++;
        siftUp(heapSize - 1);
    }

    private int pop() {

        int top = heap[0];

        heapSize--;

        if (heapSize > 0) {
            place(heap[heapSize], 0);
            siftDown(0);
        }

        return top;
    }

    private void siftUp(int index) {

        int node = heap[index];
        float estimate = nodeEstimate[node];

        while (index > 0) {

            int parentIndex = (index - 1) >> 1;
            int parent = heap[parentIndex];

            if (nodeEstimate[parent] <= estimate)
                break;

            place(parent, index);
            index = parentIndex;
        }

        place(node, index);
    }

    private void siftDown(int index) {

        int node = heap[index];
        float estimate = nodeEstimate[node];

        while (true) {

            int child = (index << 1) + 1;

            if (child >= heapSize)
                break;

            if (child + 1 < heapSize && nodeEstimate[heap[child + 1]] < nodeEstimate[heap[child]])
                child++;

            if (nodeEstimate[heap[child]] >= estimate)
                break;

            place(heap[child], index);
            index = child;
        }

        place(node, index);
    }

    private void place(int node, int index) {

        heap[index] = node;
        nodeHeapIndex[node] = index;
    }

    // Write \\

    private boolean write(PathStruct pathStruct, int end) {

        int length = 0;

        for (int node = end; node != EntitySetting.PATH_NODE_NONE; node = nodeParent[node])
            chain[length++] = node;

        int startIndex = length - 1;

        for (int i = startIndex - 1; i >= 0; i--) {

            int node = chain[i];
            WorldItemInstance doorWorldItemInstance = pathTerrainBranch.getDoor(
                    nodeX[node], nodeLayer[node], nodeZ[node]);

            if (i > 0 && doorWorldItemInstance == null && isStraight(chain[i + 1], node, chain[i - 1]))
                continue;

            if (!pathStruct.addWaypoint(nodeX[node], nodeLayer[node], nodeZ[node], doorWorldItemInstance))
                return false;
        }

        return true;
    }

    private boolean isStraight(int previous, int node, int next) {
        return nodeLayer[previous] == nodeLayer[node]
                && nodeLayer[node] == nodeLayer[next]
                && nodeX[node] - nodeX[previous] == nodeX[next] - nodeX[node]
                && nodeZ[node] - nodeZ[previous] == nodeZ[next] - nodeZ[node];
    }
}
