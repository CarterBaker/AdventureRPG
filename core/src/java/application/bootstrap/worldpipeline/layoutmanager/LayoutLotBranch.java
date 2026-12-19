package application.bootstrap.worldpipeline.layoutmanager;

import application.bootstrap.worldpipeline.WorldSetting;
import application.bootstrap.worldpipeline.construct.ConstructHandle;
import application.bootstrap.worldpipeline.layout.LayoutDraftStruct;
import application.bootstrap.worldpipeline.layout.LayoutLotStruct;
import application.bootstrap.worldpipeline.layout.LayoutPlanStruct;
import application.bootstrap.worldpipeline.layout.LayoutWallStruct;
import application.bootstrap.worldpipeline.road.RoadPathStruct;
import application.bootstrap.worldpipeline.util.ConstructPlacementUtility;
import application.bootstrap.worldpipeline.util.RoadPathUtility;
import application.bootstrap.worldpipeline.util.TerrainShapeUtility;
import application.bootstrap.worldpipeline.util.WorldWrapUtility;
import application.bootstrap.worldpipeline.world.WorldHandle;
import application.bootstrap.worldpipeline.worldgenerationmanager.TerrainSurfaceSampleStruct;
import application.bootstrap.worldpipeline.worldgenerationmanager.WorldGenerationManager;
import engine.root.BranchPackage;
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
     * every door opens onto the street. A piece joined onto another through
     * their connectors stands exactly where they put it, kept only out of
     * every other lot's volume, so a dungeon's pieces may meet face to face
     * and pass over and under one another, and is buried where its top lies
     * below the ground at its middle.
     */

    // Internal
    private WorldGenerationManager worldGenerationManager;
    private LayoutLotAsyncContainer lotContainer;

    // Base \\

    @Override
    protected void create() {
        this.lotContainer = create(LayoutLotAsyncContainer.class);
    }

    @Override
    protected void get() {
        this.worldGenerationManager = get(WorldGenerationManager.class);
    }

    // Placement \\

    // A construct beside a road point on one side of it, its front turned to face the road across a gap
    LayoutLotStruct placeFacing(
            LayoutDraftStruct draft,
            ConstructHandle constructHandle,
            double pointX,
            double pointZ,
            float roadY,
            double headingX,
            double headingZ,
            int side,
            double frontDistance) {

        double outX = -headingZ * side;
        double outZ = headingX * side;
        int quarterTurns = ConstructPlacementUtility.resolveQuarterTurns(constructHandle.getFront(), -outX, -outZ);
        Direction3Vector facing = ConstructPlacementUtility.rotateDirection(constructHandle.getFront(), quarterTurns);
        double reach = frontDistance + resolveFrontEdge(constructHandle, quarterTurns, facing);

        return tryLot(
                draft, constructHandle, quarterTurns,
                Math.round(pointX - facing.x * reach), Math.round(pointZ - facing.z * reach),
                roadY, true);
    }

    // A construct standing over a road point, turned so its front runs along the road
    LayoutLotStruct placeSpanning(
            LayoutDraftStruct draft,
            ConstructHandle constructHandle,
            double pointX,
            double pointZ,
            float roadY,
            double headingX,
            double headingZ) {

        int quarterTurns = ConstructPlacementUtility.resolveQuarterTurns(
                constructHandle.getFront(), headingX, headingZ);

        return tryLot(
                draft, constructHandle, quarterTurns,
                (long) Math.floor(pointX), (long) Math.floor(pointZ), roadY, false);
    }

    // A construct stood exactly where it is asked, kept only clear of other lots
    LayoutLotStruct placeAt(
            LayoutDraftStruct draft,
            ConstructHandle constructHandle,
            int quarterTurns,
            long planX,
            long planZ,
            float floorY) {

        if (overlapsLots(draft, constructHandle, quarterTurns, planX, planZ))
            return null;

        return addLot(
                draft, constructHandle, quarterTurns, planX, planZ, resolveAnchorY(constructHandle, floorY), false);
    }

    // A piece stood with its origin exactly where its connectors put it, kept only out of other lots' volumes
    LayoutLotStruct placeJoined(
            LayoutDraftStruct draft,
            ConstructHandle constructHandle,
            int quarterTurns,
            long planX,
            int originY,
            long planZ) {

        if (overlapsVolumes(draft, constructHandle, quarterTurns, planX, originY, planZ))
            return null;

        double middleX = planX + 0.5 * (ConstructPlacementUtility.resolveTurnedMinX(constructHandle, quarterTurns)
                + ConstructPlacementUtility.resolveTurnedMaxX(constructHandle, quarterTurns) + 1);
        double middleZ = planZ + 0.5 * (ConstructPlacementUtility.resolveTurnedMinZ(constructHandle, quarterTurns)
                + ConstructPlacementUtility.resolveTurnedMaxZ(constructHandle, quarterTurns) + 1);
        boolean buried = originY + constructHandle.getMaxOffsetY()
                < probeGround(draft.getWorldHandle(), middleX, middleZ);

        return addLot(draft, constructHandle, quarterTurns, planX, planZ, originY, buried);
    }

    // The distance from the anchor to the edge of the footprint the front faces out of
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
            LayoutDraftStruct draft,
            ConstructHandle constructHandle,
            int quarterTurns,
            long planX,
            long planZ,
            float roadY,
            boolean keepClear) {

        if (overlapsLots(draft, constructHandle, quarterTurns, planX, planZ))
            return null;

        if (keepClear && crossesObstacle(draft, constructHandle, quarterTurns, planX, planZ))
            return null;

        if (!standsOnGround(draft, constructHandle, quarterTurns, planX, planZ, roadY))
            return null;

        return addLot(
                draft, constructHandle, quarterTurns, planX, planZ, resolveAnchorY(constructHandle, roadY), false);
    }

    private boolean overlapsLots(
            LayoutDraftStruct draft,
            ConstructHandle constructHandle,
            int quarterTurns,
            long planX,
            long planZ) {

        double gap = WorldSetting.LAYOUT_LOT_GAP_BLOCKS;
        double minX = planX + ConstructPlacementUtility.resolveTurnedMinX(constructHandle, quarterTurns) - gap;
        double maxX = planX + ConstructPlacementUtility.resolveTurnedMaxX(constructHandle, quarterTurns) + 1 + gap;
        double minZ = planZ + ConstructPlacementUtility.resolveTurnedMinZ(constructHandle, quarterTurns) - gap;
        double maxZ = planZ + ConstructPlacementUtility.resolveTurnedMaxZ(constructHandle, quarterTurns) + 1 + gap;

        ObjectArrayList<LayoutLotStruct> lots = draft.getLots();

        for (int i = 0; i < lots.size(); i++) {

            LayoutLotStruct lot = lots.get(i);

            if (maxX > lot.getMinX() && minX < lot.getMaxX() && maxZ > lot.getMinZ() && minZ < lot.getMaxZ())
                return true;
        }

        return false;
    }

    // True when the box a construct fills, turned and stood at an origin, shares any block with another lot's
    private boolean overlapsVolumes(
            LayoutDraftStruct draft,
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
        ObjectArrayList<LayoutLotStruct> lots = draft.getLots();

        for (int i = 0; i < lots.size(); i++) {

            LayoutLotStruct lot = lots.get(i);
            ConstructHandle other = lot.getConstructHandle();

            if (maxX > lot.getMinX() && minX < lot.getMaxX() && maxZ > lot.getMinZ() && minZ < lot.getMaxZ()
                    && maxY > lot.getAnchorY() + other.getMinOffsetY()
                    && minY < lot.getAnchorY() + other.getMaxOffsetY() + 1)
                return true;
        }

        return false;
    }

    // True when any point of the footprint, sampled a short step apart, comes inside a centreline's clearance
    private boolean crossesObstacle(
            LayoutDraftStruct draft,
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

        for (int i = 0; i < draft.getObstacleCount(); i++) {

            RoadPathStruct obstacle = draft.getObstacle(i);
            double clearance = draft.getObstacleClearance(i);

            if (maxX + clearance < obstacle.getMinX() || minX - clearance > obstacle.getMaxX()
                    || maxZ + clearance < obstacle.getMinZ() || minZ - clearance > obstacle.getMaxZ())
                continue;

            for (double z = minZ; z <= maxZ; z = nextSample(z, maxZ, step))
                for (double x = minX; x <= maxX; x = nextSample(x, maxX, step))
                    if (RoadPathUtility.locate(obstacle, x, z, scratch.query) < clearance)
                        return true;
        }

        return false;
    }

    // Steps across a span a sample at a time, always landing on its far edge last
    private double nextSample(double value, double end, double step) {

        if (value >= end)
            return end + step;

        return Math.min(end, value + step);
    }

    // True when the ground under the footprint is dry, level enough, and within a step of the road it faces
    private boolean standsOnGround(
            LayoutDraftStruct draft,
            ConstructHandle constructHandle,
            int quarterTurns,
            long planX,
            long planZ,
            float roadY) {

        WorldHandle worldHandle = draft.getWorldHandle();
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

            long x = planX + switch (corner) {
                case 0, 2 -> minX;
                case 1, 3 -> maxX;
                default -> (minX + maxX) / 2;
            };
            long z = planZ + switch (corner) {
                case 0, 1 -> minZ;
                case 2, 3 -> maxZ;
                default -> (minZ + maxZ) / 2;
            };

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

    // The ground's top block at a column of the layout, LAYOUT_GROUND_FLOODED where water stands over it
    int probeGround(WorldHandle worldHandle, double planX, double planZ) {

        LayoutLotAsyncContainer scratch = lotContainer.getInstance();
        TerrainSurfaceSampleStruct sample = scratch.sample;

        worldGenerationManager.sampleSurface(
                worldHandle,
                WorldWrapUtility.wrapBlockX(worldHandle, planX + WorldSetting.BLOCK_CENTER_OFFSET),
                WorldWrapUtility.wrapBlockZ(worldHandle, planZ + WorldSetting.BLOCK_CENTER_OFFSET),
                sample);

        int ground = TerrainShapeUtility.finalizeGroundHeightBlocks(sample.getGroundHeightBlocks());

        scratch.reset();

        return sample.isOpenWater() || sample.isLakeWater() ? WorldSetting.LAYOUT_GROUND_FLOODED : ground;
    }

    // The height a construct's origin stands at on a floor, raised or sunk by its own offset
    private int resolveAnchorY(ConstructHandle constructHandle, float floorY) {
        return (int) Math.floor(floorY) + 1 + constructHandle.getYOffsetBlocks();
    }

    private LayoutLotStruct addLot(
            LayoutDraftStruct draft,
            ConstructHandle constructHandle,
            int quarterTurns,
            long planX,
            long planZ,
            int anchorY,
            boolean buried) {

        WorldHandle worldHandle = draft.getWorldHandle();
        LayoutLotStruct lot = new LayoutLotStruct(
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

        draft.addLot(lot);

        return lot;
    }

    // Seal \\

    LayoutPlanStruct seal(LayoutDraftStruct draft) {

        double minX = draft.getReferenceX();
        double maxX = draft.getReferenceX();
        double minZ = draft.getReferenceZ();
        double maxZ = draft.getReferenceZ();

        for (int i = 0; i < draft.getPaths().size(); i++) {

            RoadPathStruct path = draft.getPaths().get(i);

            minX = Math.min(minX, path.getMinX());
            maxX = Math.max(maxX, path.getMaxX());
            minZ = Math.min(minZ, path.getMinZ());
            maxZ = Math.max(maxZ, path.getMaxZ());
        }

        for (int i = 0; i < draft.getWalls().size(); i++) {

            LayoutWallStruct wall = draft.getWalls().get(i);
            RoadPathStruct centerline = wall.getCenterline();
            double reach = wall.getWall().getHalfThicknessBlocks() + 1.0;

            minX = Math.min(minX, centerline.getMinX() - reach);
            maxX = Math.max(maxX, centerline.getMaxX() + reach);
            minZ = Math.min(minZ, centerline.getMinZ() - reach);
            maxZ = Math.max(maxZ, centerline.getMaxZ() + reach);
        }

        for (int i = 0; i < draft.getLots().size(); i++) {

            LayoutLotStruct lot = draft.getLots().get(i);

            minX = Math.min(minX, lot.getMinX());
            maxX = Math.max(maxX, lot.getMaxX());
            minZ = Math.min(minZ, lot.getMinZ());
            maxZ = Math.max(maxZ, lot.getMaxZ());
        }

        return new LayoutPlanStruct(
                draft.getReferenceX(),
                draft.getReferenceZ(),
                draft.getLayoutHandle(),
                draft.getArchitectureHandle(),
                draft.getPaths().toArray(new RoadPathStruct[0]),
                draft.getWalls().toArray(new LayoutWallStruct[0]),
                draft.getLots().toArray(new LayoutLotStruct[0]),
                minX, maxX, minZ, maxZ);
    }
}
