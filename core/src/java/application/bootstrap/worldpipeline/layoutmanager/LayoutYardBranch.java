package application.bootstrap.worldpipeline.layoutmanager;

import application.bootstrap.geometrypipeline.GeometrySetting;
import application.bootstrap.worldpipeline.WorldSetting;
import application.bootstrap.worldpipeline.construct.ConstructRoadStruct;
import application.bootstrap.worldpipeline.layout.LayoutLotStruct;
import application.bootstrap.worldpipeline.layout.LayoutPlanStruct;
import application.bootstrap.worldpipeline.layout.LayoutWallStruct;
import application.bootstrap.worldpipeline.road.RoadPathStruct;
import application.bootstrap.worldpipeline.road.RoadQueryStruct;
import application.bootstrap.worldpipeline.road.RoadSpanType;
import application.bootstrap.worldpipeline.subchunk.SubChunkInstance;
import application.bootstrap.worldpipeline.util.ChunkWriteUtility;
import application.bootstrap.worldpipeline.util.RoadPathUtility;
import application.bootstrap.worldpipeline.util.SubBlockUtility;
import application.bootstrap.worldpipeline.world.FrameTransformStruct;
import application.bootstrap.worldpipeline.world.SurfacePointStruct;
import application.bootstrap.worldpipeline.worldgenerationmanager.WorldGenerationManager;
import engine.root.BranchPackage;
import engine.root.EngineSetting;
import engine.util.mathematics.extras.Coordinate2Long;
import it.unimi.dsi.fastutil.objects.ObjectArrayList;

class LayoutYardBranch extends BranchPackage {

    /*
     * Async — levels the ground every lot of the layouts reaching a chunk stands on, before their roads, walls and
     * constructs are laid, so a door is never under the ground outside it nor hanging over it. The land inside a lot's
     * box is cut and filled level with its construct's ground, and out from the box it may rise or fall no steeper than
     * a half step every half block, until it meets the land as it was or the yard ends. Beside a road it keeps to that
     * same grade from the road's surface, so whoever walks a street can turn off it to any door. Between two lots the
     * nearer one is followed. Ground a road or a wall is laid on, and ground under water, stays as it is. Everything is
     * worked out per quarter of a block column in half-block layers, the finest ground there is, and dressed in the
     * land's own surface. A construct that does not clear its terrain, and a buried one, has no yard.
     */

    // Internal
    private WorldGenerationManager worldGenerationManager;
    private LayoutYardAsyncContainer yardContainer;

    // Settings
    private int chunkSize;
    private int divisions;
    private double quarterCenterOffset;

    // Internal \\

    @Override
    protected void create() {

        // Internal
        this.yardContainer = create(LayoutYardAsyncContainer.class);

        // Settings
        this.chunkSize = EngineSetting.CHUNK_SIZE;
        this.divisions = EngineSetting.SUB_BLOCK_DIVISIONS;
        this.quarterCenterOffset = GeometrySetting.SUB_BLOCK_SIZE * EngineSetting.HALF_DOUBLE;
    }

    @Override
    protected void get() {
        this.worldGenerationManager = get(WorldGenerationManager.class);
    }

    // Level \\

    void level(
            long chunkCoordinate,
            SubChunkInstance[] subChunks,
            ObjectArrayList<LayoutPlanStruct> layouts,
            SurfacePointStruct surfacePointStruct) {

        if (layouts.isEmpty())
            return;

        LayoutYardAsyncContainer scratch = yardContainer.getInstance();
        double originX = (double) Coordinate2Long.unpackX(chunkCoordinate) * chunkSize;
        double originZ = (double) Coordinate2Long.unpackY(chunkCoordinate) * chunkSize;
        boolean levelled = false;

        scratch.reset();

        for (int i = 0; i < layouts.size(); i++) {

            LayoutPlanStruct layoutPlanStruct = layouts.get(i);

            if (layoutPlanStruct.getLots().length == 0)
                continue;

            setFrame(scratch, surfacePointStruct, layoutPlanStruct, originX, originZ);
            levelled |= gatherLots(scratch, layoutPlanStruct.getLots(), originX, originZ);
        }

        if (!levelled)
            return;

        for (int i = 0; i < layouts.size(); i++) {

            LayoutPlanStruct layoutPlanStruct = layouts.get(i);

            setFrame(scratch, surfacePointStruct, layoutPlanStruct, originX, originZ);
            gatherRoads(scratch, layoutPlanStruct.getPaths(), originX, originZ);
            holdWalls(scratch, layoutPlanStruct.getWalls(), originX, originZ);
        }

        for (int localZ = 0; localZ < chunkSize; localZ++)
            for (int localX = 0; localX < chunkSize; localX++) {

                int column = localZ * chunkSize + localX;

                if (scratch.columnInYard[column] && !scratch.columnHeld[column]
                        && !worldGenerationManager.isColumnFlooded(chunkCoordinate, localX, localZ)
                        && resolveLayers(scratch, chunkCoordinate, localX, localZ))
                    layColumn(scratch, chunkCoordinate, subChunks, localX, localZ);
            }
    }

    private void setFrame(
            LayoutYardAsyncContainer scratch,
            SurfacePointStruct surfacePointStruct,
            LayoutPlanStruct layoutPlanStruct,
            double originX,
            double originZ) {

        double half = chunkSize * EngineSetting.HALF_DOUBLE;

        scratch.frameTransformStruct.setChartToFrame(
                surfacePointStruct, originX + half, originZ + half, layoutPlanStruct.getReferenceX(),
                layoutPlanStruct.getReferenceZ());
    }

    // Lots \\

    private boolean gatherLots(
            LayoutYardAsyncContainer scratch,
            LayoutLotStruct[] lots,
            double originX,
            double originZ) {

        FrameTransformStruct frameTransformStruct = scratch.frameTransformStruct;
        double half = chunkSize * EngineSetting.HALF_DOUBLE;
        double centerX = frameTransformStruct.mapX(originX + half, originZ + half);
        double centerZ = frameTransformStruct.mapZ(originX + half, originZ + half);
        boolean gathered = false;

        for (int i = 0; i < lots.length; i++) {

            LayoutLotStruct layoutLotStruct = lots[i];

            if (!layoutLotStruct.hasYard()
                    || !layoutLotStruct.covers(centerX, centerZ, half + WorldSetting.LAYOUT_YARD_REACH_BLOCKS))
                continue;

            gatherLot(scratch, layoutLotStruct, originX, originZ);
            gathered = true;
        }

        return gathered;
    }

    private void gatherLot(
            LayoutYardAsyncContainer scratch,
            LayoutLotStruct layoutLotStruct,
            double originX,
            double originZ) {

        FrameTransformStruct frameTransformStruct = scratch.frameTransformStruct;
        double reachSquared = WorldSetting.LAYOUT_YARD_REACH_BLOCKS * WorldSetting.LAYOUT_YARD_REACH_BLOCKS;
        int groundLayer = (layoutLotStruct.getGroundY() + 1) * divisions;

        for (int localZ = 0; localZ < chunkSize; localZ++)
            for (int localX = 0; localX < chunkSize; localX++) {

                int column = localZ * chunkSize + localX;

                for (int quarter = 0; quarter < WorldSetting.LAYOUT_YARD_COLUMN_QUARTER_COUNT; quarter++) {

                    double quarterX = originX + localX + resolveQuarterOffset(quarter % divisions);
                    double quarterZ = originZ + localZ + resolveQuarterOffset(quarter / divisions);
                    double distanceSquared = layoutLotStruct.distanceSquared(
                            frameTransformStruct.mapX(quarterX, quarterZ),
                            frameTransformStruct.mapZ(quarterX, quarterZ));
                    int index = column * WorldSetting.LAYOUT_YARD_COLUMN_QUARTER_COUNT + quarter;

                    if (distanceSquared > reachSquared || distanceSquared >= scratch.quarterDistanceSquared[index])
                        continue;

                    scratch.quarterDistanceSquared[index] = distanceSquared;
                    scratch.quarterGroundLayer[index] = groundLayer;
                    scratch.columnInYard[column] = true;
                }
            }
    }

    // Roads \\

    private void gatherRoads(
            LayoutYardAsyncContainer scratch,
            RoadPathStruct[] paths,
            double originX,
            double originZ) {

        FrameTransformStruct frameTransformStruct = scratch.frameTransformStruct;

        for (int i = 0; i < paths.length; i++) {

            if (!reachesChunk(frameTransformStruct, paths[i], originX, originZ))
                continue;

            for (int localZ = 0; localZ < chunkSize; localZ++)
                for (int localX = 0; localX < chunkSize; localX++) {

                    int column = localZ * chunkSize + localX;

                    if (!scratch.columnInYard[column] || scratch.columnHeld[column])
                        continue;

                    double columnX = originX + localX + WorldSetting.BLOCK_CENTER_OFFSET;
                    double columnZ = originZ + localZ + WorldSetting.BLOCK_CENTER_OFFSET;

                    gatherRoad(
                            scratch, paths[i], column, frameTransformStruct.mapX(columnX, columnZ),
                            frameTransformStruct.mapZ(columnX, columnZ));
                }
        }
    }

    private void gatherRoad(
            LayoutYardAsyncContainer scratch,
            RoadPathStruct roadPathStruct,
            int column,
            double x,
            double z) {

        if (!RoadPathUtility.reaches(roadPathStruct, x, z, WorldSetting.LAYOUT_YARD_REACH_BLOCKS))
            return;

        RoadQueryStruct roadQueryStruct = scratch.roadQueryStruct;
        ConstructRoadStruct constructRoadStruct = roadPathStruct.getRoad();
        double distance = RoadPathUtility.locate(roadPathStruct, x, z, roadQueryStruct);
        double halfWidth = constructRoadStruct.getHalfWidthBlocks();

        if (distance <= halfWidth) {
            scratch.columnHeld[column] = true;
            return;
        }

        if (distance > halfWidth + WorldSetting.LAYOUT_YARD_REACH_BLOCKS
                || roadQueryStruct.getSpan() != RoadSpanType.GROUND)
            return;

        int roadLayer = resolveRoadLayer(constructRoadStruct, roadQueryStruct.getSurfaceY());
        double outX = (x - roadQueryStruct.getCenterX()) / distance;
        double outZ = (z - roadQueryStruct.getCenterZ()) / distance;
        FrameTransformStruct frameTransformStruct = scratch.frameTransformStruct;

        for (int quarter = 0; quarter < WorldSetting.LAYOUT_YARD_COLUMN_QUARTER_COUNT; quarter++) {

            double offsetX = resolveQuarterOffset(quarter % divisions) - WorldSetting.BLOCK_CENTER_OFFSET;
            double offsetZ = resolveQuarterOffset(quarter / divisions) - WorldSetting.BLOCK_CENTER_OFFSET;
            double beyond = distance - halfWidth
                    + frameTransformStruct.turnX(offsetX, offsetZ) * outX
                    + frameTransformStruct.turnZ(offsetX, offsetZ) * outZ;
            int rise = (int) Math.ceil(Math.max(beyond, 0.0) * divisions);
            int index = column * WorldSetting.LAYOUT_YARD_COLUMN_QUARTER_COUNT + quarter;

            scratch.quarterLowestLayer[index] = Math.max(scratch.quarterLowestLayer[index], roadLayer - rise);
            scratch.quarterHighestLayer[index] = Math.min(scratch.quarterHighestLayer[index], roadLayer + rise);
        }
    }

    private int resolveRoadLayer(ConstructRoadStruct constructRoadStruct, float surfaceY) {

        int surfaceTop = (int) Math.floor(surfaceY);
        boolean halfStep = constructRoadStruct.hasSmoothSlopes()
                && surfaceY - surfaceTop >= WorldSetting.ROAD_HALF_STEP_FRACTION;

        return (surfaceTop + 1) * divisions + (halfStep ? 1 : 0);
    }

    // Walls \\

    private void holdWalls(
            LayoutYardAsyncContainer scratch,
            LayoutWallStruct[] walls,
            double originX,
            double originZ) {

        FrameTransformStruct frameTransformStruct = scratch.frameTransformStruct;

        for (int i = 0; i < walls.length; i++) {

            RoadPathStruct centerlineRoadPathStruct = walls[i].getCenterline();
            double halfThickness = walls[i].getWall().getHalfThicknessBlocks();

            if (!reachesChunk(frameTransformStruct, centerlineRoadPathStruct, originX, originZ))
                continue;

            for (int localZ = 0; localZ < chunkSize; localZ++)
                for (int localX = 0; localX < chunkSize; localX++) {

                    int column = localZ * chunkSize + localX;

                    if (!scratch.columnInYard[column] || scratch.columnHeld[column])
                        continue;

                    double columnX = originX + localX + WorldSetting.BLOCK_CENTER_OFFSET;
                    double columnZ = originZ + localZ + WorldSetting.BLOCK_CENTER_OFFSET;
                    double x = frameTransformStruct.mapX(columnX, columnZ);
                    double z = frameTransformStruct.mapZ(columnX, columnZ);

                    scratch.columnHeld[column] = RoadPathUtility.reaches(centerlineRoadPathStruct, x, z, halfThickness)
                            && RoadPathUtility.locate(centerlineRoadPathStruct, x, z, scratch.roadQueryStruct)
                                    <= halfThickness;
                }
        }
    }

    // Column \\

    private boolean resolveLayers(LayoutYardAsyncContainer scratch, long chunkCoordinate, int localX, int localZ) {

        int column = localZ * chunkSize + localX;
        boolean changed = false;

        for (int quarter = 0; quarter < WorldSetting.LAYOUT_YARD_COLUMN_QUARTER_COUNT; quarter++) {

            int index = column * WorldSetting.LAYOUT_YARD_COLUMN_QUARTER_COUNT + quarter;
            int naturalLayer = worldGenerationManager.getColumnTopLayer(
                    chunkCoordinate, localX, localZ, quarter % divisions, quarter / divisions);
            int levelledLayer = naturalLayer;

            if (scratch.quarterDistanceSquared[index] != Double.MAX_VALUE) {

                int groundLayer = scratch.quarterGroundLayer[index];
                int rise = (int) Math.floor(Math.sqrt(scratch.quarterDistanceSquared[index]) * divisions);

                levelledLayer = Math.min(
                        Math.max(levelledLayer, scratch.quarterLowestLayer[index]),
                        scratch.quarterHighestLayer[index]);
                levelledLayer = Math.clamp(levelledLayer, groundLayer - rise, groundLayer + rise);
            }

            scratch.levelledLayers[quarter] = levelledLayer;
            changed |= levelledLayer != naturalLayer;
        }

        return changed;
    }

    private void layColumn(
            LayoutYardAsyncContainer scratch,
            long chunkCoordinate,
            SubChunkInstance[] subChunks,
            int localX,
            int localZ) {

        int lowestLayer = Integer.MAX_VALUE;
        int highestLayer = Integer.MIN_VALUE;

        for (int quarter = 0; quarter < WorldSetting.LAYOUT_YARD_COLUMN_QUARTER_COUNT; quarter++) {
            lowestLayer = Math.min(lowestLayer, scratch.levelledLayers[quarter]);
            highestLayer = Math.max(highestLayer, scratch.levelledLayers[quarter]);
        }

        int lowestTopY = (lowestLayer - 1) / divisions;
        int endY = Math.ceilDiv(highestLayer, divisions);
        short topBlockID = worldGenerationManager.getColumnTopBlockID(chunkCoordinate, localX, localZ);
        short topCoverage = worldGenerationManager.getColumnTopCoverage(chunkCoordinate, localX, localZ);
        short fillBlockID = worldGenerationManager.getColumnFillBlockID(chunkCoordinate, localX, localZ);
        int groundHeight = worldGenerationManager.getColumnGroundHeight(chunkCoordinate, localX, localZ);

        for (int worldY = groundHeight; worldY < lowestTopY; worldY++)
            ChunkWriteUtility.writeSolid(subChunks, localX, worldY, localZ, fillBlockID);

        for (int worldY = lowestTopY; worldY < endY; worldY++) {
            ChunkWriteUtility.writeBlock(
                    subChunks, localX, worldY, localZ, topBlockID, WorldSetting.DEFAULT_BLOCK_ORIENTATION,
                    resolveMask(scratch, worldY), false);
            ChunkWriteUtility.writeCoverage(subChunks, localX, worldY, localZ, topCoverage);
        }

        ChunkWriteUtility.clearColumn(
                subChunks, localX, endY,
                worldGenerationManager.getColumnSurfaceTopY(chunkCoordinate, localX, localZ), localZ);
    }

    private int resolveMask(LayoutYardAsyncContainer scratch, int worldY) {

        int mask = GeometrySetting.SUB_BLOCK_MASK_EMPTY;

        for (int quarter = 0; quarter < WorldSetting.LAYOUT_YARD_COLUMN_QUARTER_COUNT; quarter++)
            for (int octantY = 0; octantY < divisions; octantY++)
                if (worldY * divisions + octantY < scratch.levelledLayers[quarter])
                    mask |= SubBlockUtility.getOctantBit(
                            SubBlockUtility.getOctant(quarter % divisions, octantY, quarter / divisions));

        return mask;
    }

    // Utility \\

    private boolean reachesChunk(
            FrameTransformStruct frameTransformStruct,
            RoadPathStruct roadPathStruct,
            double originX,
            double originZ) {

        double half = chunkSize * EngineSetting.HALF_DOUBLE;

        return RoadPathUtility.reaches(
                roadPathStruct, frameTransformStruct.mapX(originX + half, originZ + half),
                frameTransformStruct.mapZ(originX + half, originZ + half),
                half + WorldSetting.LAYOUT_YARD_REACH_BLOCKS);
    }

    private double resolveQuarterOffset(int quadrant) {
        return quarterCenterOffset + quadrant * GeometrySetting.SUB_BLOCK_SIZE;
    }
}
