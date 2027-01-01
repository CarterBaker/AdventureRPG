package application.bootstrap.worldpipeline.layoutmanager;

import application.bootstrap.worldpipeline.WorldSetting;
import application.bootstrap.worldpipeline.construct.ConstructHandle;
import application.bootstrap.worldpipeline.layout.LayoutDraftStruct;
import application.bootstrap.worldpipeline.layout.LayoutLotStruct;
import application.bootstrap.worldpipeline.layout.LayoutPlanStruct;
import application.bootstrap.worldpipeline.layout.LayoutWallStruct;
import application.bootstrap.worldpipeline.passage.PassagePathStruct;
import application.bootstrap.worldpipeline.road.RoadPathStruct;
import application.bootstrap.worldpipeline.road.RoadQueryStruct;
import application.bootstrap.worldpipeline.util.ConstructPlacementUtility;
import application.bootstrap.worldpipeline.util.PassageProfileUtility;
import application.bootstrap.worldpipeline.util.RoadPathUtility;
import application.bootstrap.worldpipeline.util.TerrainShapeUtility;
import application.bootstrap.worldpipeline.util.WorldWrapUtility;
import application.bootstrap.worldpipeline.world.WorldHandle;
import application.bootstrap.worldpipeline.worldgenerationmanager.TerrainSurfaceSampleStruct;
import application.bootstrap.worldpipeline.worldgenerationmanager.WorldGenerationManager;
import engine.root.BranchPackage;
import engine.root.EngineSetting;
import engine.util.mathematics.extras.Direction3Vector;
import it.unimi.dsi.fastutil.objects.ObjectArrayList;

class LayoutLotBranch extends BranchPackage {

    /*
     * Async — fits constructs onto a layout while it is planned, and seals
     * the finished draft. A lot beside a road is turned so its front faces
     * the road and set back from it; a lot that spans a road, an overpass
     * or a gatehouse, is turned to run along it and stands over it. A lot
     * takes only ground it can stand on: clear of every other lot, of every
     * centreline it must keep clear of unless it spans one, dry, and level
     * enough across its corners, its floor no further from the road it
     * faces than a small step. Its floor is set level with that road, so
     * every door opens onto the street, unless it is terraced, when its floor
     * stands on its own ground a block or two above or below the road at most, as
     * far as the yard between them can climb in half steps.
     * A piece joined onto another through their connectors stands exactly where they put it, kept only out of
     * every other lot's volume, so a dungeon's pieces may meet face to face
     * and pass over and under one another, and is buried where its top lies
     * below the ground at its middle. Where the layout cuts passages it also
     * keeps out of every one but the end it joins, and under the land.
     */

    // Internal
    private WorldGenerationManager worldGenerationManager;
    private LayoutLotAsyncContainer lotContainer;

    // Internal \\

    @Override
    protected void create() {
        this.lotContainer = create(LayoutLotAsyncContainer.class);
    }

    @Override
    protected void get() {
        this.worldGenerationManager = get(WorldGenerationManager.class);
    }

    // Placement \\

    LayoutLotStruct placeFacing(
            LayoutDraftStruct layoutDraftStruct,
            ConstructHandle constructHandle,
            double pointX,
            double pointZ,
            float roadY,
            double headingX,
            double headingZ,
            int side,
            double frontDistance,
            boolean terrace) {

        double outX = -headingZ * side;
        double outZ = headingX * side;
        int quarterTurns = ConstructPlacementUtility.resolveQuarterTurns(constructHandle.getFront(), -outX, -outZ);
        Direction3Vector facing = ConstructPlacementUtility.rotateDirection(constructHandle.getFront(), quarterTurns);
        double reach = frontDistance + resolveFrontEdge(constructHandle, quarterTurns, facing);
        long planX = Math.round(pointX - facing.x * reach);
        long planZ = Math.round(pointZ - facing.z * reach);

        return tryLot(
                layoutDraftStruct, constructHandle, quarterTurns, planX, planZ,
                terrace ? resolveTerraceY(layoutDraftStruct, constructHandle, quarterTurns, planX, planZ, roadY)
                        : roadY,
                true);
    }

    private float resolveTerraceY(
            LayoutDraftStruct layoutDraftStruct,
            ConstructHandle constructHandle,
            int quarterTurns,
            long planX,
            long planZ,
            float roadY) {

        int ground = probeGround(layoutDraftStruct.getWorldHandle(),
                planX + (ConstructPlacementUtility.resolveTurnedMinX(constructHandle, quarterTurns)
                        + ConstructPlacementUtility.resolveTurnedMaxX(constructHandle, quarterTurns))
                        / EngineSetting.HALVES_PER_WHOLE,
                planZ + (ConstructPlacementUtility.resolveTurnedMinZ(constructHandle, quarterTurns)
                        + ConstructPlacementUtility.resolveTurnedMaxZ(constructHandle, quarterTurns))
                        / EngineSetting.HALVES_PER_WHOLE);

        if (ground == WorldSetting.LAYOUT_GROUND_FLOODED)
            return roadY;

        return Math.clamp(ground, roadY - WorldSetting.LAYOUT_LOT_TERRACE_BLOCKS,
                roadY + WorldSetting.LAYOUT_LOT_TERRACE_BLOCKS);
    }

    LayoutLotStruct placeSpanning(
            LayoutDraftStruct layoutDraftStruct,
            ConstructHandle constructHandle,
            double pointX,
            double pointZ,
            float roadY,
            double headingX,
            double headingZ) {

        int quarterTurns = ConstructPlacementUtility.resolveQuarterTurns(
                constructHandle.getFront(), headingX, headingZ);

        return tryLot(
                layoutDraftStruct, constructHandle, quarterTurns,
                (long) Math.floor(pointX), (long) Math.floor(pointZ), roadY, false);
    }

    LayoutLotStruct placeAt(
            LayoutDraftStruct layoutDraftStruct,
            ConstructHandle constructHandle,
            int quarterTurns,
            long planX,
            long planZ,
            float floorY,
            boolean buried) {

        if (overlapsLots(layoutDraftStruct, constructHandle, quarterTurns, planX, planZ))
            return null;

        return addLot(
                layoutDraftStruct, constructHandle, quarterTurns, planX, planZ, resolveAnchorY(constructHandle, floorY),
                buried);
    }

    LayoutLotStruct placeJoined(
            LayoutDraftStruct layoutDraftStruct,
            ConstructHandle constructHandle,
            int quarterTurns,
            long planX,
            int originY,
            long planZ) {

        if (overlapsVolumes(layoutDraftStruct, constructHandle, quarterTurns, planX, originY, planZ))
            return null;

        if (!layoutDraftStruct.getPassages().isEmpty()
                && (!liesUnderLand(layoutDraftStruct, constructHandle, quarterTurns, planX, originY, planZ)
                || crossesPassage(layoutDraftStruct, constructHandle, quarterTurns, planX, originY, planZ)))
            return null;

        double middleX = planX + EngineSetting.HALF_DOUBLE
                * (ConstructPlacementUtility.resolveTurnedMinX(constructHandle, quarterTurns)
                + ConstructPlacementUtility.resolveTurnedMaxX(constructHandle, quarterTurns) + 1);
        double middleZ = planZ + EngineSetting.HALF_DOUBLE
                * (ConstructPlacementUtility.resolveTurnedMinZ(constructHandle, quarterTurns)
                + ConstructPlacementUtility.resolveTurnedMaxZ(constructHandle, quarterTurns) + 1);
        boolean buried = originY + constructHandle.getMaxOffsetY()
                < probeGround(layoutDraftStruct.getWorldHandle(), middleX, middleZ);

        return addLot(layoutDraftStruct, constructHandle, quarterTurns, planX, planZ, originY, buried);
    }

    private int resolveFrontEdge(ConstructHandle constructHandle, int quarterTurns, Direction3Vector facing) {

        if (facing.x > 0)
            return ConstructPlacementUtility.resolveTurnedMaxX(constructHandle, quarterTurns) + 1;

        if (facing.x < 0)
            return -ConstructPlacementUtility.resolveTurnedMinX(constructHandle, quarterTurns);

        if (facing.z > 0)
            return ConstructPlacementUtility.resolveTurnedMaxZ(constructHandle, quarterTurns) + 1;

        return -ConstructPlacementUtility.resolveTurnedMinZ(constructHandle, quarterTurns);
    }

    // Fit \\

    private LayoutLotStruct tryLot(
            LayoutDraftStruct layoutDraftStruct,
            ConstructHandle constructHandle,
            int quarterTurns,
            long planX,
            long planZ,
            float roadY,
            boolean keepClear) {

        if (overlapsLots(layoutDraftStruct, constructHandle, quarterTurns, planX, planZ))
            return null;

        if (keepClear && crossesObstacle(layoutDraftStruct, constructHandle, quarterTurns, planX, planZ))
            return null;

        if (!standsOnGround(layoutDraftStruct, constructHandle, quarterTurns, planX, planZ, roadY))
            return null;

        return addLot(
                layoutDraftStruct, constructHandle, quarterTurns, planX, planZ, resolveAnchorY(constructHandle, roadY),
                false);
    }

    private boolean overlapsLots(
            LayoutDraftStruct layoutDraftStruct,
            ConstructHandle constructHandle,
            int quarterTurns,
            long planX,
            long planZ) {

        double gap = WorldSetting.LAYOUT_LOT_GAP_BLOCKS;
        double minX = planX + ConstructPlacementUtility.resolveTurnedMinX(constructHandle, quarterTurns) - gap;
        double maxX = planX + ConstructPlacementUtility.resolveTurnedMaxX(constructHandle, quarterTurns) + 1 + gap;
        double minZ = planZ + ConstructPlacementUtility.resolveTurnedMinZ(constructHandle, quarterTurns) - gap;
        double maxZ = planZ + ConstructPlacementUtility.resolveTurnedMaxZ(constructHandle, quarterTurns) + 1 + gap;

        ObjectArrayList<LayoutLotStruct> lots = layoutDraftStruct.getLots();

        for (int i = 0; i < lots.size(); i++) {

            LayoutLotStruct layoutLotStruct = lots.get(i);

            if (maxX > layoutLotStruct.getMinX() && minX < layoutLotStruct.getMaxX() && maxZ > layoutLotStruct.getMinZ()
                    && minZ < layoutLotStruct.getMaxZ())
                return true;
        }

        return false;
    }

    private boolean overlapsVolumes(
            LayoutDraftStruct layoutDraftStruct,
            ConstructHandle constructHandle,
            int quarterTurns,
            long planX,
            int originY,
            long planZ) {

        double minX = planX + ConstructPlacementUtility.resolveTurnedMinX(constructHandle, quarterTurns);
        double maxX = planX + ConstructPlacementUtility.resolveTurnedMaxX(constructHandle, quarterTurns) + 1;
        double minZ = planZ + ConstructPlacementUtility.resolveTurnedMinZ(constructHandle, quarterTurns);
        double maxZ = planZ + ConstructPlacementUtility.resolveTurnedMaxZ(constructHandle, quarterTurns) + 1;
        int minY = originY + constructHandle.getMinOffsetY();
        int maxY = originY + constructHandle.getMaxOffsetY() + 1;
        ObjectArrayList<LayoutLotStruct> lots = layoutDraftStruct.getLots();

        for (int i = 0; i < lots.size(); i++) {

            LayoutLotStruct layoutLotStruct = lots.get(i);
            ConstructHandle otherConstructHandle = layoutLotStruct.getConstructHandle();

            if (maxX > layoutLotStruct.getMinX() && minX < layoutLotStruct.getMaxX() && maxZ > layoutLotStruct.getMinZ()
                    && minZ < layoutLotStruct.getMaxZ()
                    && maxY > layoutLotStruct.getAnchorY() + otherConstructHandle.getMinOffsetY()
                    && minY < layoutLotStruct.getAnchorY() + otherConstructHandle.getMaxOffsetY() + 1)
                return true;
        }

        return false;
    }

    private boolean liesUnderLand(
            LayoutDraftStruct layoutDraftStruct,
            ConstructHandle constructHandle,
            int quarterTurns,
            long planX,
            int originY,
            long planZ) {

        long minX = planX + ConstructPlacementUtility.resolveTurnedMinX(constructHandle, quarterTurns);
        long maxX = planX + ConstructPlacementUtility.resolveTurnedMaxX(constructHandle, quarterTurns);
        long minZ = planZ + ConstructPlacementUtility.resolveTurnedMinZ(constructHandle, quarterTurns);
        long maxZ = planZ + ConstructPlacementUtility.resolveTurnedMaxZ(constructHandle, quarterTurns);
        int lowest = originY + constructHandle.getMaxOffsetY() + WorldSetting.LAYOUT_LOT_COVER_BLOCKS;

        for (int i = 0; i < WorldSetting.LAYOUT_LOT_CENTER_SAMPLE; i++)
            if (probeGround(layoutDraftStruct.getWorldHandle(),
                    (i & WorldSetting.LAYOUT_LOT_CORNER_BIT_X) == 0 ? minX : maxX,
                    (i & WorldSetting.LAYOUT_LOT_CORNER_BIT_Z) == 0 ? minZ : maxZ) < lowest)
                return false;

        return true;
    }

    private boolean crossesPassage(
            LayoutDraftStruct layoutDraftStruct,
            ConstructHandle constructHandle,
            int quarterTurns,
            long planX,
            int originY,
            long planZ) {

        RoadQueryStruct roadQueryStruct = lotContainer.<LayoutLotAsyncContainer>getInstance().roadQueryStruct;
        double minX = planX + ConstructPlacementUtility.resolveTurnedMinX(constructHandle, quarterTurns);
        double maxX = planX + ConstructPlacementUtility.resolveTurnedMaxX(constructHandle, quarterTurns) + 1;
        double minZ = planZ + ConstructPlacementUtility.resolveTurnedMinZ(constructHandle, quarterTurns);
        double maxZ = planZ + ConstructPlacementUtility.resolveTurnedMaxZ(constructHandle, quarterTurns) + 1;
        int minY = originY + constructHandle.getMinOffsetY();
        int maxY = originY + constructHandle.getMaxOffsetY();
        double step = WorldSetting.LAYOUT_LOT_SAMPLE_STEP_BLOCKS;
        ObjectArrayList<PassagePathStruct> passages = layoutDraftStruct.getPassages();

        for (int i = 0; i < passages.size(); i++) {

            PassagePathStruct passagePathStruct = passages.get(i);

            if (!passagePathStruct.overlaps(minX, minZ, maxX, maxZ))
                continue;

            boolean joined = joinsEnd(passagePathStruct, minX, maxX, minZ, maxZ);

            for (double z = minZ; z <= maxZ; z = nextSample(z, maxZ, step))
                for (double x = minX; x <= maxX; x = nextSample(x, maxX, step))
                    if (PassageProfileUtility.isHollow(passagePathStruct, x, z, minY, maxY, roadQueryStruct)
                            && !(joined && roadQueryStruct.getAlong() >= passagePathStruct.getCenterline().getLength()
                                    - step))
                        return true;
        }

        return false;
    }

    private boolean joinsEnd(
            PassagePathStruct passagePathStruct,
            double minX,
            double maxX,
            double minZ,
            double maxZ) {

        RoadPathStruct centerlineRoadPathStruct = passagePathStruct.getCenterline();
        int last = centerlineRoadPathStruct.getPointCount() - 1;
        double reach = passagePathStruct.getHalfWidthBlocks()[last] + WorldSetting.LAYOUT_LOT_SAMPLE_STEP_BLOCKS;
        double endX = centerlineRoadPathStruct.getPointX(last);
        double endZ = centerlineRoadPathStruct.getPointZ(last);

        return endX >= minX - reach && endX <= maxX + reach && endZ >= minZ - reach && endZ <= maxZ + reach;
    }

    private boolean crossesObstacle(
            LayoutDraftStruct layoutDraftStruct,
            ConstructHandle constructHandle,
            int quarterTurns,
            long planX,
            long planZ) {

        LayoutLotAsyncContainer scratch = lotContainer.getInstance();
        double minX = planX + ConstructPlacementUtility.resolveTurnedMinX(constructHandle, quarterTurns);
        double maxX = planX + ConstructPlacementUtility.resolveTurnedMaxX(constructHandle, quarterTurns) + 1;
        double minZ = planZ + ConstructPlacementUtility.resolveTurnedMinZ(constructHandle, quarterTurns);
        double maxZ = planZ + ConstructPlacementUtility.resolveTurnedMaxZ(constructHandle, quarterTurns) + 1;
        double step = WorldSetting.LAYOUT_LOT_SAMPLE_STEP_BLOCKS;

        for (int i = 0; i < layoutDraftStruct.getObstacleCount(); i++) {

            RoadPathStruct roadPathStruct = layoutDraftStruct.getObstacle(i);
            double clearance = layoutDraftStruct.getObstacleClearance(i);

            if (maxX + clearance < roadPathStruct.getMinX() || minX - clearance > roadPathStruct.getMaxX()
                    || maxZ + clearance < roadPathStruct.getMinZ() || minZ - clearance > roadPathStruct.getMaxZ())
                continue;

            for (double z = minZ; z <= maxZ; z = nextSample(z, maxZ, step))
                for (double x = minX; x <= maxX; x = nextSample(x, maxX, step))
                    if (RoadPathUtility.locate(roadPathStruct, x, z, scratch.roadQueryStruct) < clearance)
                        return true;
        }

        return false;
    }

    private double nextSample(double value, double end, double step) {

        if (value >= end)
            return end + step;

        return Math.min(end, value + step);
    }

    private boolean standsOnGround(
            LayoutDraftStruct layoutDraftStruct,
            ConstructHandle constructHandle,
            int quarterTurns,
            long planX,
            long planZ,
            float roadY) {

        WorldHandle worldHandle = layoutDraftStruct.getWorldHandle();
        int minX = ConstructPlacementUtility.resolveTurnedMinX(constructHandle, quarterTurns);
        int maxX = ConstructPlacementUtility.resolveTurnedMaxX(constructHandle, quarterTurns);
        int minZ = ConstructPlacementUtility.resolveTurnedMinZ(constructHandle, quarterTurns);
        int maxZ = ConstructPlacementUtility.resolveTurnedMaxZ(constructHandle, quarterTurns);
        int floorY = (int) Math.floor(roadY);
        int slopeLimit = constructHandle.getRules().isSlopeLimited()
                ? constructHandle.getRules().getMaxSlopeBlocks()
                : WorldSetting.LAYOUT_LOT_MAX_SLOPE_BLOCKS;

        int lowest = Integer.MAX_VALUE;
        int highest = Integer.MIN_VALUE;

        for (int corner = 0; corner < WorldSetting.LAYOUT_LOT_GROUND_SAMPLES; corner++) {

            boolean center = corner == WorldSetting.LAYOUT_LOT_CENTER_SAMPLE;
            long x = planX + (center ? (minX + maxX) / EngineSetting.HALVES_PER_WHOLE
                    : (corner & WorldSetting.LAYOUT_LOT_CORNER_BIT_X) == 0 ? minX : maxX);
            long z = planZ + (center ? (minZ + maxZ) / EngineSetting.HALVES_PER_WHOLE
                    : (corner & WorldSetting.LAYOUT_LOT_CORNER_BIT_Z) == 0 ? minZ : maxZ);

            int ground = probeGround(worldHandle, x, z);

            if (ground == WorldSetting.LAYOUT_GROUND_FLOODED)
                return false;

            lowest = Math.min(lowest, ground);
            highest = Math.max(highest, ground);
        }

        return highest - lowest <= slopeLimit
                && highest - floorY <= WorldSetting.LAYOUT_LOT_MAX_STEP_BLOCKS
                && floorY - lowest <= WorldSetting.LAYOUT_LOT_MAX_STEP_BLOCKS;
    }

    int probeGround(WorldHandle worldHandle, double planX, double planZ) {

        LayoutLotAsyncContainer scratch = lotContainer.getInstance();
        TerrainSurfaceSampleStruct terrainSurfaceSampleStruct = scratch.terrainSurfaceSampleStruct;

        worldGenerationManager.sampleSurface(
                worldHandle,
                WorldWrapUtility.wrapBlockX(worldHandle, planX + WorldSetting.BLOCK_CENTER_OFFSET),
                WorldWrapUtility.wrapBlockZ(worldHandle, planZ + WorldSetting.BLOCK_CENTER_OFFSET),
                terrainSurfaceSampleStruct);

        int ground = TerrainShapeUtility.finalizeGroundHeightBlocks(terrainSurfaceSampleStruct.getGroundHeightBlocks());

        scratch.reset();

        return terrainSurfaceSampleStruct.isOpenWater() || terrainSurfaceSampleStruct.isLakeWater()
                ? WorldSetting.LAYOUT_GROUND_FLOODED : ground;
    }

    private int resolveAnchorY(ConstructHandle constructHandle, float floorY) {
        return (int) Math.floor(floorY) + 1 + constructHandle.getYOffsetBlocks();
    }

    private LayoutLotStruct addLot(
            LayoutDraftStruct layoutDraftStruct,
            ConstructHandle constructHandle,
            int quarterTurns,
            long planX,
            long planZ,
            int anchorY,
            boolean buried) {

        WorldHandle worldHandle = layoutDraftStruct.getWorldHandle();
        LayoutLotStruct layoutLotStruct = new LayoutLotStruct(
                constructHandle,
                quarterTurns,
                WorldWrapUtility.wrapBlockX(worldHandle, planX),
                WorldWrapUtility.wrapBlockZ(worldHandle, planZ),
                anchorY,
                planX,
                planZ,
                planX + ConstructPlacementUtility.resolveTurnedMinX(constructHandle, quarterTurns),
                planX + ConstructPlacementUtility.resolveTurnedMaxX(constructHandle, quarterTurns) + 1,
                planZ + ConstructPlacementUtility.resolveTurnedMinZ(constructHandle, quarterTurns),
                planZ + ConstructPlacementUtility.resolveTurnedMaxZ(constructHandle, quarterTurns) + 1,
                buried);

        layoutDraftStruct.addLot(layoutLotStruct);

        return layoutLotStruct;
    }

    // Seal \\

    LayoutPlanStruct seal(LayoutDraftStruct layoutDraftStruct) {

        double minX = layoutDraftStruct.getReferenceX();
        double maxX = layoutDraftStruct.getReferenceX();
        double minZ = layoutDraftStruct.getReferenceZ();
        double maxZ = layoutDraftStruct.getReferenceZ();

        for (int i = 0; i < layoutDraftStruct.getPaths().size(); i++) {

            RoadPathStruct roadPathStruct = layoutDraftStruct.getPaths().get(i);

            minX = Math.min(minX, roadPathStruct.getMinX());
            maxX = Math.max(maxX, roadPathStruct.getMaxX());
            minZ = Math.min(minZ, roadPathStruct.getMinZ());
            maxZ = Math.max(maxZ, roadPathStruct.getMaxZ());
        }

        for (int i = 0; i < layoutDraftStruct.getPassages().size(); i++) {

            PassagePathStruct passagePathStruct = layoutDraftStruct.getPassages().get(i);

            minX = Math.min(minX, passagePathStruct.getMinX());
            maxX = Math.max(maxX, passagePathStruct.getMaxX());
            minZ = Math.min(minZ, passagePathStruct.getMinZ());
            maxZ = Math.max(maxZ, passagePathStruct.getMaxZ());
        }

        for (int i = 0; i < layoutDraftStruct.getWalls().size(); i++) {

            LayoutWallStruct layoutWallStruct = layoutDraftStruct.getWalls().get(i);
            RoadPathStruct centerlineRoadPathStruct = layoutWallStruct.getCenterline();
            double reach = layoutWallStruct.getWall().getHalfThicknessBlocks() + 1.0;

            minX = Math.min(minX, centerlineRoadPathStruct.getMinX() - reach);
            maxX = Math.max(maxX, centerlineRoadPathStruct.getMaxX() + reach);
            minZ = Math.min(minZ, centerlineRoadPathStruct.getMinZ() - reach);
            maxZ = Math.max(maxZ, centerlineRoadPathStruct.getMaxZ() + reach);
        }

        for (int i = 0; i < layoutDraftStruct.getLots().size(); i++) {

            LayoutLotStruct layoutLotStruct = layoutDraftStruct.getLots().get(i);

            minX = Math.min(minX, layoutLotStruct.getMinX());
            maxX = Math.max(maxX, layoutLotStruct.getMaxX());
            minZ = Math.min(minZ, layoutLotStruct.getMinZ());
            maxZ = Math.max(maxZ, layoutLotStruct.getMaxZ());
        }

        return new LayoutPlanStruct(
                layoutDraftStruct.getPlanKey(),
                layoutDraftStruct.getReferenceX(),
                layoutDraftStruct.getReferenceZ(),
                layoutDraftStruct.getLayoutHandle(),
                layoutDraftStruct.getArchitectureHandle(),
                layoutDraftStruct.getPaths().toArray(new RoadPathStruct[0]),
                layoutDraftStruct.getPassages().toArray(new PassagePathStruct[0]),
                layoutDraftStruct.getWalls().toArray(new LayoutWallStruct[0]),
                layoutDraftStruct.getLots().toArray(new LayoutLotStruct[0]),
                minX, maxX, minZ, maxZ);
    }
}
