package application.bootstrap.worldpipeline.roadmanager;

import application.bootstrap.worldpipeline.WorldSetting;
import application.bootstrap.worldpipeline.construct.ConstructRoadStruct;
import application.bootstrap.worldpipeline.util.PathLineUtility;
import application.bootstrap.worldpipeline.util.TerrainShapeUtility;
import application.bootstrap.worldpipeline.util.WorldWrapUtility;
import application.bootstrap.worldpipeline.world.WorldHandle;
import application.bootstrap.worldpipeline.worldgenerationmanager.TerrainSurfaceSampleStruct;
import application.bootstrap.worldpipeline.worldgenerationmanager.WorldGenerationManager;
import engine.root.BranchPackage;
import engine.root.EngineSetting;
import it.unimi.dsi.fastutil.doubles.DoubleArrayList;

class RoadRouteBranch extends BranchPackage {

    /*
     * Async — finds the way a road takes between two points over the land,
     * as a surveyor would rather than as a ruler does. The ground between
     * them is laid out as a grid of cells within a margin either side, its
     * cells growing coarser over a long way so the grid stays bounded, and
     * the cheapest route across it is searched for, each step costing its
     * length, more the steeper it climbs, far more once it climbs past the
     * road's grade and more again over water. So a road follows the contours
     * around a hill, winds up a slope in switchbacks where it must climb, and
     * only goes straight over a ridge, to tunnel through it, when no way
     * round is cheaper. The cells are read from the bare land, its sea and
     * lakes, only as the search reaches them; rivers are left to the plan,
     * which bridges them where the route crosses. The route is rounded and laid out at the road's point
     * spacing, ending exactly at both points; with no route found, or both
     * points in one cell, it runs straight.
     */

    // Internal
    private WorldGenerationManager worldGenerationManager;
    private RoadRouteAsyncContainer routeContainer;

    // Internal \\

    @Override
    protected void create() {
        this.routeContainer = create(RoadRouteAsyncContainer.class);
    }

    @Override
    protected void get() {
        this.worldGenerationManager = get(WorldGenerationManager.class);
    }

    // Route \\

    void route(
            WorldHandle worldHandle,
            ConstructRoadStruct constructRoadStruct,
            double startX,
            double startZ,
            double endX,
            double endZ,
            DoubleArrayList outX,
            DoubleArrayList outZ) {

        RoadRouteAsyncContainer scratch = routeContainer.getInstance();

        try {

            layGrid(scratch, startX, startZ, endX, endZ);
            scratch.prepare(scratch.gridWidth * scratch.gridHeight);

            int start = toCell(scratch, startX, startZ);
            int goal = toCell(scratch, endX, endZ);
            boolean found = start != goal
                    && search(scratch, worldHandle, constructRoadStruct.getMaxGrade(), start, goal);

            scratch.routeX.add(startX);
            scratch.routeZ.add(startZ);

            if (found)
                traceBack(scratch, start, goal);

            scratch.routeX.add(endX);
            scratch.routeZ.add(endZ);

            for (int pass = 0; pass < WorldSetting.ROAD_ROUTE_SMOOTHING_PASSES; pass++) {
                PathLineUtility.smooth(scratch.routeX, scratch.routeZ, scratch.swapX, scratch.swapZ);
                swap(scratch);
            }

            PathLineUtility.resample(scratch.routeX, scratch.routeZ, outX, outZ,
                    WorldSetting.ROAD_POINT_SPACING_BLOCKS);
        } finally {
            scratch.reset();
        }
    }

    private void layGrid(RoadRouteAsyncContainer scratch, double startX, double startZ, double endX, double endZ) {

        double length = Math.hypot(endX - startX, endZ - startZ);
        double margin = Math.max(WorldSetting.ROAD_ROUTE_MIN_MARGIN_BLOCKS,
                length * WorldSetting.ROAD_ROUTE_MARGIN_SHARE);
        double minX = Math.min(startX, endX) - margin;
        double minZ = Math.min(startZ, endZ) - margin;
        double spanX = Math.abs(endX - startX) + margin * EngineSetting.HALVES_PER_WHOLE;
        double spanZ = Math.abs(endZ - startZ) + margin * EngineSetting.HALVES_PER_WHOLE;

        scratch.gridOriginX = minX;
        scratch.gridOriginZ = minZ;
        scratch.gridCellBlocks = WorldSetting.ROAD_ROUTE_CELL_BLOCKS;

        do {
            scratch.gridWidth = (int) Math.ceil(spanX / scratch.gridCellBlocks) + 1;
            scratch.gridHeight = (int) Math.ceil(spanZ / scratch.gridCellBlocks) + 1;

            if ((long) scratch.gridWidth * scratch.gridHeight <= WorldSetting.ROAD_ROUTE_MAX_CELLS)
                return;

            scratch.gridCellBlocks *= EngineSetting.HALVES_PER_WHOLE;
        } while (true);
    }

    // Search \\

    private boolean search(
            RoadRouteAsyncContainer scratch,
            WorldHandle worldHandle,
            float maxGrade,
            int start,
            int goal) {

        int gridWidth = scratch.gridWidth;
        int gridHeight = scratch.gridHeight;
        double gridCellBlocks = scratch.gridCellBlocks;
        int goalX = goal % gridWidth;
        int goalZ = goal / gridWidth;

        scratch.costs[start] = 0f;
        push(scratch, start, 0f);

        while (!scratch.heapCells.isEmpty()) {

            int cell = pop(scratch);

            if (scratch.settled[cell])
                continue;

            if (cell == goal)
                return true;

            scratch.settled[cell] = true;

            int cellX = cell % gridWidth;
            int cellZ = cell / gridWidth;
            float cellHeight = readHeight(scratch, worldHandle, cell);

            for (int k = 0; k < WorldSetting.ROAD_ROUTE_STEP_X.length; k++) {

                int nextX = cellX + WorldSetting.ROAD_ROUTE_STEP_X[k];
                int nextZ = cellZ + WorldSetting.ROAD_ROUTE_STEP_Z[k];

                if (nextX < 0 || nextZ < 0 || nextX >= gridWidth || nextZ >= gridHeight)
                    continue;

                int next = nextX + nextZ * gridWidth;

                if (scratch.settled[next])
                    continue;

                float stepBlocks = (float) (gridCellBlocks * WorldSetting.ROAD_ROUTE_STEP_LENGTH[k]);
                float nextHeight = readHeight(scratch, worldHandle, next);
                float cost = scratch.costs[cell]
                        + resolveStepCost(stepBlocks, Math.abs(nextHeight - cellHeight) / stepBlocks, maxGrade,
                        scratch.wet[next]);

                if (cost >= scratch.costs[next])
                    continue;

                scratch.costs[next] = cost;
                scratch.parents[next] = cell;
                push(scratch, next, cost + (float) (Math.hypot(goalX - nextX, goalZ - nextZ) * gridCellBlocks));
            }
        }

        return false;
    }

    private float resolveStepCost(float stepBlocks, float grade, float maxGrade, boolean wet) {

        float share = grade / maxGrade;
        float cost = stepBlocks * (1f + WorldSetting.ROAD_ROUTE_GRADE_WEIGHT * share);

        if (share > 1f)
            cost += stepBlocks * WorldSetting.ROAD_ROUTE_STEEP_WEIGHT * (share - 1f) * (share - 1f);

        if (wet)
            cost += stepBlocks * WorldSetting.ROAD_ROUTE_WATER_WEIGHT;

        return cost;
    }

    private float readHeight(RoadRouteAsyncContainer scratch, WorldHandle worldHandle, int cell) {

        if (!Float.isNaN(scratch.heights[cell]))
            return scratch.heights[cell];

        TerrainSurfaceSampleStruct terrainSurfaceSampleStruct = scratch.terrainSurfaceSampleStruct;

        worldGenerationManager.sampleLand(
                worldHandle,
                WorldWrapUtility.wrapBlockX(worldHandle,
                        scratch.gridOriginX + (cell % scratch.gridWidth) * scratch.gridCellBlocks),
                WorldWrapUtility.wrapBlockZ(worldHandle,
                        scratch.gridOriginZ + (cell / scratch.gridWidth) * scratch.gridCellBlocks),
                terrainSurfaceSampleStruct);

        boolean wet = terrainSurfaceSampleStruct.isOpenWater() || terrainSurfaceSampleStruct.isLakeWater();
        float ground =
                TerrainShapeUtility.finalizeGroundHeightBlocks(terrainSurfaceSampleStruct.getGroundHeightBlocks());

        scratch.wet[cell] = wet;
        scratch.heights[cell] = wet ? Math.max(ground, terrainSurfaceSampleStruct.getWaterSurfaceBlocks()) : ground;

        return scratch.heights[cell];
    }

    // Heap \\

    private void push(RoadRouteAsyncContainer scratch, int cell, float key) {

        int index = scratch.heapCells.size();

        scratch.heapCells.add(cell);
        scratch.heapKeys.add(key);

        while (index > 0) {

            int parent = (index - 1) / EngineSetting.HALVES_PER_WHOLE;

            if (scratch.heapKeys.getFloat(parent) <= key)
                break;

            scratch.heapCells.set(index, scratch.heapCells.getInt(parent));
            scratch.heapKeys.set(index, scratch.heapKeys.getFloat(parent));
            index = parent;
        }

        scratch.heapCells.set(index, cell);
        scratch.heapKeys.set(index, key);
    }

    private int pop(RoadRouteAsyncContainer scratch) {

        int top = scratch.heapCells.getInt(0);
        int last = scratch.heapCells.size() - 1;
        int cell = scratch.heapCells.getInt(last);
        float key = scratch.heapKeys.getFloat(last);
        int index = 0;

        scratch.heapCells.removeInt(last);
        scratch.heapKeys.removeFloat(last);

        if (last == 0)
            return top;

        while (true) {

            int child = index * EngineSetting.HALVES_PER_WHOLE + 1;

            if (child >= last)
                break;

            if (child + 1 < last && scratch.heapKeys.getFloat(child + 1) < scratch.heapKeys.getFloat(child))
                child++;

            if (scratch.heapKeys.getFloat(child) >= key)
                break;

            scratch.heapCells.set(index, scratch.heapCells.getInt(child));
            scratch.heapKeys.set(index, scratch.heapKeys.getFloat(child));
            index = child;
        }

        scratch.heapCells.set(index, cell);
        scratch.heapKeys.set(index, key);

        return top;
    }

    // Trace \\

    private void traceBack(RoadRouteAsyncContainer scratch, int start, int goal) {

        int first = scratch.routeX.size();

        for (int cell = scratch.parents[goal]; cell != start; cell = scratch.parents[cell]) {
            scratch.routeX.add(scratch.gridOriginX + (cell % scratch.gridWidth) * scratch.gridCellBlocks);
            scratch.routeZ.add(scratch.gridOriginZ + (cell / scratch.gridWidth) * scratch.gridCellBlocks);
        }

        for (int i = first, j = scratch.routeX.size() - 1; i < j; i++, j--) {

            double x = scratch.routeX.getDouble(i);
            double z = scratch.routeZ.getDouble(i);

            scratch.routeX.set(i, scratch.routeX.getDouble(j));
            scratch.routeZ.set(i, scratch.routeZ.getDouble(j));
            scratch.routeX.set(j, x);
            scratch.routeZ.set(j, z);
        }
    }

    // Utility \\

    private int toCell(RoadRouteAsyncContainer scratch, double x, double z) {

        int cellX = Math.clamp((int) Math.round((x - scratch.gridOriginX) / scratch.gridCellBlocks), 0,
                scratch.gridWidth - 1);
        int cellZ = Math.clamp((int) Math.round((z - scratch.gridOriginZ) / scratch.gridCellBlocks), 0,
                scratch.gridHeight - 1);

        return cellX + cellZ * scratch.gridWidth;
    }

    private void swap(RoadRouteAsyncContainer scratch) {

        DoubleArrayList previousX = scratch.routeX;
        DoubleArrayList previousZ = scratch.routeZ;

        scratch.routeX = scratch.swapX;
        scratch.routeZ = scratch.swapZ;
        scratch.swapX = previousX;
        scratch.swapZ = previousZ;
    }
}
