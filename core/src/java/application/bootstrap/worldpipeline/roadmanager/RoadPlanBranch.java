package application.bootstrap.worldpipeline.roadmanager;

import application.bootstrap.worldpipeline.WorldSetting;
import application.bootstrap.worldpipeline.architecture.ArchitectureHandle;
import application.bootstrap.worldpipeline.blockmanager.BlockManager;
import application.bootstrap.worldpipeline.construct.ConstructHandle;
import application.bootstrap.worldpipeline.construct.ConstructRoadStruct;
import application.bootstrap.worldpipeline.road.RoadPathStruct;
import application.bootstrap.worldpipeline.road.RoadSpanType;
import application.bootstrap.worldpipeline.util.ConstructPlacementUtility;
import application.bootstrap.worldpipeline.util.TerrainShapeUtility;
import application.bootstrap.worldpipeline.util.WorldWrapUtility;
import application.bootstrap.worldpipeline.world.WorldHandle;
import application.bootstrap.worldpipeline.worldgenerationmanager.TerrainSurfaceSampleStruct;
import application.bootstrap.worldpipeline.worldgenerationmanager.WorldGenerationManager;
import engine.root.BranchPackage;
import engine.util.mathematics.extras.Direction3Vector;
import it.unimi.dsi.fastutil.doubles.DoubleArrayList;

class RoadPlanBranch extends BranchPackage {

    /*
     * Async — settles a road's centreline against the land once, on whatever
     * thread first needs it. The ground is read at every point, the road
     * aims for it, or a little over the water where water stands, its aim is
     * averaged along the road so it rolls rather than bumps but never rides
     * more than a little over dry ground, so it cuts into a slope rather than
     * ramping up onto it, and its climb is held to the road's grade forward
     * and back, either end pinned where it must meet another road. A road
     * with no tunnel then never sinks more than a short cutting under dry
     * ground, climbing steeper instead of trenching through a hill. Wherever
     * it runs well above the land or over water it takes to a bridge, and
     * well below it to a tunnel, if the road has them; a run too short to be
     * worth one is laid on the ground.
     */

    // Internal
    private WorldGenerationManager worldGenerationManager;
    private BlockManager blockManager;
    private RoadPlanAsyncContainer planContainer;

    // Internal \\

    @Override
    protected void create() {
        this.planContainer = create(RoadPlanAsyncContainer.class);
    }

    @Override
    protected void get() {

        this.worldGenerationManager = get(WorldGenerationManager.class);
        this.blockManager = get(BlockManager.class);
    }

    // Plan \\

    RoadPathStruct plan(
            WorldHandle worldHandle,
            ConstructHandle constructHandle,
            ArchitectureHandle architectureHandle,
            DoubleArrayList pointX,
            DoubleArrayList pointZ,
            float startY,
            float endY) {

        RoadPlanAsyncContainer scratch = planContainer.getInstance();
        ConstructRoadStruct constructRoadStruct = constructHandle.getRoad();

        try {

            int count = pointX.size();
            float[] distances = resolveDistances(pointX, pointZ);

            sampleLand(scratch, worldHandle, pointX, pointZ);
            smoothTarget(scratch, count);

            float[] heights = scratch.smoothed.toFloatArray();

            holdGrade(heights, distances, constructRoadStruct.getMaxGrade(), startY, endY);

            if (!constructRoadStruct.hasTunnel())
                limitCuttings(scratch, heights);

            return new RoadPathStruct(
                    constructHandle,
                    architectureHandle,
                    pointX.toDoubleArray(),
                    pointZ.toDoubleArray(),
                    heights,
                    classifySpans(scratch, constructRoadStruct, heights),
                    distances,
                    min(pointX) - resolveReach(constructRoadStruct),
                    max(pointX) + resolveReach(constructRoadStruct),
                    min(pointZ) - resolveReach(constructRoadStruct),
                    max(pointZ) + resolveReach(constructRoadStruct),
                    resolveColor(architectureHandle, constructRoadStruct, false, Direction3Vector.UP),
                    resolveColor(architectureHandle, constructRoadStruct, false, Direction3Vector.NORTH),
                    resolveColor(architectureHandle, constructRoadStruct, constructRoadStruct.hasBridge(),
                    Direction3Vector.UP));
        } finally {
            scratch.reset();
        }
    }

    // Land \\

    private void sampleLand(
            RoadPlanAsyncContainer scratch,
            WorldHandle worldHandle,
            DoubleArrayList pointX,
            DoubleArrayList pointZ) {

        TerrainSurfaceSampleStruct terrainSurfaceSampleStruct = scratch.terrainSurfaceSampleStruct;

        for (int i = 0; i < pointX.size(); i++) {

            worldGenerationManager.sampleSurface(
                    worldHandle,
                    WorldWrapUtility.wrapBlockX(worldHandle, pointX.getDouble(i)),
                    WorldWrapUtility.wrapBlockZ(worldHandle, pointZ.getDouble(i)),
                    terrainSurfaceSampleStruct);

            float ground =
                    TerrainShapeUtility.finalizeGroundHeightBlocks(terrainSurfaceSampleStruct.getGroundHeightBlocks());
            boolean wet = terrainSurfaceSampleStruct.isOpenWater() || terrainSurfaceSampleStruct.isLakeWater();

            scratch.ground.add(ground);
            scratch.wet.add(wet);
            scratch.target.add(wet
                    ? Math.max(ground, terrainSurfaceSampleStruct.getWaterSurfaceBlocks()
                    + WorldSetting.ROAD_WATER_CLEARANCE_BLOCKS)
                    : ground);
        }
    }

    private void smoothTarget(RoadPlanAsyncContainer scratch, int count) {

        int radius = WorldSetting.ROAD_SMOOTHING_RADIUS_POINTS;

        for (int i = 0; i < count; i++) {

            int first = Math.max(0, i - radius);
            int last = Math.min(count - 1, i + radius);
            float sum = 0f;

            for (int j = first; j <= last; j++)
                sum += scratch.target.getFloat(j);

            float smoothed = sum / (last - first + 1);

            scratch.smoothed.add(scratch.wet.getBoolean(i)
                    ? smoothed
                    : Math.min(smoothed, scratch.ground.getFloat(i) + WorldSetting.ROAD_MAX_FILL_BLOCKS));
        }
    }

    // Grade \\

    private void holdGrade(float[] heights, float[] distances, float maxGrade, float startY, float endY) {

        int last = heights.length - 1;
        boolean pinnedStart = !Float.isNaN(startY);
        boolean pinnedEnd = !Float.isNaN(endY);

        if (pinnedStart)
            heights[0] = startY;

        for (int i = 1; i <= last; i++)
            heights[i] = clampStep(heights[i], heights[i - 1], maxGrade * (distances[i] - distances[i - 1]));

        if (pinnedEnd)
            heights[last] = endY;

        for (int i = last - 1; i >= 0; i--)
            heights[i] = clampStep(heights[i], heights[i + 1], maxGrade * (distances[i + 1] - distances[i]));

        if (pinnedStart)
            heights[0] = startY;
    }

    private void limitCuttings(RoadPlanAsyncContainer scratch, float[] heights) {
        for (int i = 0; i < heights.length; i++)
            if (!scratch.wet.getBoolean(i))
                heights[i] = Math.max(heights[i], scratch.ground.getFloat(i) - WorldSetting.ROAD_MAX_CUT_BLOCKS);
    }

    private float clampStep(float height, float neighbour, float step) {
        return Math.max(neighbour - step, Math.min(neighbour + step, height));
    }

    // Spans \\

    private RoadSpanType[] classifySpans(
            RoadPlanAsyncContainer scratch,
            ConstructRoadStruct constructRoadStruct,
            float[] heights) {

        RoadSpanType[] spans = new RoadSpanType[heights.length];

        for (int i = 0; i < heights.length; i++) {

            float rise = heights[i] - scratch.ground.getFloat(i);

            if (constructRoadStruct.hasBridge()
                    && (scratch.wet.getBoolean(i) || rise >= constructRoadStruct.getBridge().getMinHeightBlocks()))
                spans[i] = RoadSpanType.BRIDGE;
            else if (constructRoadStruct.hasTunnel() && -rise >= constructRoadStruct.getTunnel().getMinDepthBlocks())
                spans[i] = RoadSpanType.TUNNEL;
            else
                spans[i] = RoadSpanType.GROUND;
        }

        settleShortSpans(scratch, spans);

        return spans;
    }

    private void settleShortSpans(RoadPlanAsyncContainer scratch, RoadSpanType[] spans) {

        int start = 0;

        while (start < spans.length) {

            int end = start;

            while (end + 1 < spans.length && spans[end + 1] == spans[start])
                end++;

            if (spans[start] != RoadSpanType.GROUND
                    && end - start + 1 < WorldSetting.ROAD_MIN_SPAN_POINTS
                    && !anyWet(scratch, start, end))
                for (int i = start; i <= end; i++)
                    spans[i] = RoadSpanType.GROUND;

            start = end + 1;
        }
    }

    private boolean anyWet(RoadPlanAsyncContainer scratch, int start, int end) {

        for (int i = start; i <= end; i++)
            if (scratch.wet.getBoolean(i))
                return true;

        return false;
    }

    // Colors \\

    private int resolveColor(
            ArchitectureHandle architectureHandle,
            ConstructRoadStruct constructRoadStruct,
            boolean deck,
            Direction3Vector face) {

        short blockID = deck
                ? ConstructPlacementUtility.resolveBlockID(
                        architectureHandle, constructRoadStruct.getBridge().getDeckSlotID(),
                        constructRoadStruct.getBridge().getDeckBlockID())
                : ConstructPlacementUtility.resolveBlockID(
                        architectureHandle, constructRoadStruct.getSurfaceSlotIDs()[0],
                        constructRoadStruct.getSurfaceBlockIDs()[0]);

        return blockManager.getBlockHandleFromBlockID(blockID).getMapColorForFace(face);
    }

    // Utility \\

    private float[] resolveDistances(DoubleArrayList pointX, DoubleArrayList pointZ) {

        float[] distances = new float[pointX.size()];

        for (int i = 1; i < distances.length; i++) {

            double deltaX = pointX.getDouble(i) - pointX.getDouble(i - 1);
            double deltaZ = pointZ.getDouble(i) - pointZ.getDouble(i - 1);

            distances[i] = distances[i - 1] + (float) Math.sqrt(deltaX * deltaX + deltaZ * deltaZ);
        }

        return distances;
    }

    private double resolveReach(ConstructRoadStruct constructRoadStruct) {
        return constructRoadStruct.getHalfWidthBlocks() + constructRoadStruct.getShoulderWidthBlocks() + 1.0;
    }

    private double min(DoubleArrayList values) {

        double result = Double.MAX_VALUE;

        for (int i = 0; i < values.size(); i++)
            result = Math.min(result, values.getDouble(i));

        return result;
    }

    private double max(DoubleArrayList values) {

        double result = -Double.MAX_VALUE;

        for (int i = 0; i < values.size(); i++)
            result = Math.max(result, values.getDouble(i));

        return result;
    }
}
