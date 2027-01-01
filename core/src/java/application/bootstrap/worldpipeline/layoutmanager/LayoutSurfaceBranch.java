package application.bootstrap.worldpipeline.layoutmanager;

import application.bootstrap.worldpipeline.WorldSetting;
import application.bootstrap.worldpipeline.architecture.ArchitectureWallStruct;
import application.bootstrap.worldpipeline.construct.ConstructHandle;
import application.bootstrap.worldpipeline.construct.ConstructRoadStruct;
import application.bootstrap.worldpipeline.layout.LayoutLotStruct;
import application.bootstrap.worldpipeline.layout.LayoutPlanStruct;
import application.bootstrap.worldpipeline.layout.LayoutSurfaceKind;
import application.bootstrap.worldpipeline.layout.LayoutSurfaceStruct;
import application.bootstrap.worldpipeline.layout.LayoutVisitStruct;
import application.bootstrap.worldpipeline.layout.LayoutWallStruct;
import application.bootstrap.worldpipeline.passage.PassagePathStruct;
import application.bootstrap.worldpipeline.road.RoadPathStruct;
import application.bootstrap.worldpipeline.road.RoadQueryStruct;
import application.bootstrap.worldpipeline.road.RoadSpanType;
import application.bootstrap.worldpipeline.util.ConstructPlacementUtility;
import application.bootstrap.worldpipeline.util.PassageProfileUtility;
import application.bootstrap.worldpipeline.util.RoadPathUtility;
import application.bootstrap.worldpipeline.world.WorldHandle;
import engine.root.BranchPackage;
import engine.root.EngineSetting;
import it.unimi.dsi.fastutil.objects.ObjectArrayList;

class LayoutSurfaceBranch extends BranchPackage {

    /*
     * Async — what planned layouts show at a point, and what ground they claim. Seen from afar a construct rises to the
     * top of its footprint's column in that column's colors, a wall to its capped top, a bridge to its deck, a road on
     * the land only recolors it, and a passage open to the sky sinks it to the shelf or floor that lies there; a
     * tolerance widens every road, wall and lot so the coarse lattice of distant terrain still catches them, and a
     * buried lot shows only the ground over it. A point is claimed when a lot, a road with its shoulder, an open
     * passage or a wall comes within a margin of it, so trees and self-placing constructs stay off a settlement's
     * ground. A point is visiting a lot when it stands within the box of the lot's construct, as a being walks into a
     * building. It stands in a town when it is within the radius of a layout that lays streets, and in a layout without
     * any only inside what it built or cut.
     */

    // Internal
    private LayoutQueryAsyncContainer queryContainer;

    // Internal \\

    @Override
    protected void create() {
        this.queryContainer = create(LayoutQueryAsyncContainer.class);
    }

    // Surface \\

    void sampleSurface(
            WorldHandle worldHandle,
            ObjectArrayList<LayoutPlanStruct> plans,
            double worldX,
            double worldZ,
            double toleranceBlocks,
            LayoutSurfaceStruct layoutSurfaceStruct) {

        layoutSurfaceStruct.clear();

        LayoutQueryAsyncContainer scratch = queryContainer.getInstance();
        RoadQueryStruct roadQueryStruct = scratch.roadQueryStruct;

        for (int p = 0; p < plans.size(); p++) {

            LayoutPlanStruct layoutPlanStruct = plans.get(p);

            scratch.frameTransformStruct.setFrames(worldHandle, worldX, worldZ, layoutPlanStruct.getReferenceX(),
                    layoutPlanStruct.getReferenceZ());

            double x = scratch.frameTransformStruct.mapX(worldX, worldZ);
            double z = scratch.frameTransformStruct.mapZ(worldX, worldZ);

            if (!layoutPlanStruct.overlaps(x - toleranceBlocks, z - toleranceBlocks, x + toleranceBlocks, z
                    + toleranceBlocks))
                continue;

            sampleLots(layoutPlanStruct, x, z, toleranceBlocks, layoutSurfaceStruct);
            sampleWalls(layoutPlanStruct, x, z, toleranceBlocks, roadQueryStruct, layoutSurfaceStruct);
            samplePaths(layoutPlanStruct, x, z, toleranceBlocks, roadQueryStruct, layoutSurfaceStruct);
            samplePassages(layoutPlanStruct, x, z, roadQueryStruct, layoutSurfaceStruct);
        }
    }

    private void sampleLots(
            LayoutPlanStruct layoutPlanStruct,
            double x,
            double z,
            double toleranceBlocks,
            LayoutSurfaceStruct layoutSurfaceStruct) {

        LayoutLotStruct[] lots = layoutPlanStruct.getLots();

        for (int i = 0; i < lots.length; i++) {

            LayoutLotStruct layoutLotStruct = lots[i];

            if (layoutLotStruct.isBuried() || !layoutLotStruct.covers(x, z, toleranceBlocks))
                continue;

            ConstructHandle constructHandle = layoutLotStruct.getConstructHandle();
            double clampedX = Math.max(layoutLotStruct.getMinX(), Math.min(layoutLotStruct.getMaxX() - 1.0, x));
            double clampedZ = Math.max(layoutLotStruct.getMinZ(), Math.min(layoutLotStruct.getMaxZ() - 1.0, z));
            int column = ConstructPlacementUtility.resolveFootprintColumn(
                    constructHandle, layoutLotStruct.getQuarterTurns(),
                    (int) (Math.floor(clampedX) - layoutLotStruct.getPlanX()),
                    (int) (Math.floor(clampedZ) - layoutLotStruct.getPlanZ()));

            if (column == EngineSetting.INDEX_NOT_FOUND)
                continue;

            int topOffsetY = constructHandle.getFootprintTopOffsetY()[column];

            if (topOffsetY == WorldSetting.CONSTRUCT_FOOTPRINT_EMPTY)
                continue;

            layoutSurfaceStruct.offer(
                    LayoutSurfaceKind.RAISED,
                    layoutLotStruct.getAnchorY() + topOffsetY + 1f,
                    constructHandle.getFootprintTopColors()[column],
                    constructHandle.getFootprintSideColors()[column]);
        }
    }

    private void sampleWalls(
            LayoutPlanStruct layoutPlanStruct,
            double x,
            double z,
            double toleranceBlocks,
            RoadQueryStruct roadQueryStruct,
            LayoutSurfaceStruct layoutSurfaceStruct) {

        LayoutWallStruct[] walls = layoutPlanStruct.getWalls();

        for (int i = 0; i < walls.length; i++) {

            ArchitectureWallStruct architectureWallStruct = walls[i].getWall();
            RoadPathStruct roadPathStruct = walls[i].getCenterline();
            double reach = architectureWallStruct.getHalfThicknessBlocks() + toleranceBlocks;

            if (!RoadPathUtility.reaches(roadPathStruct, x, z, reach)
                    || RoadPathUtility.locate(roadPathStruct, x, z, roadQueryStruct) > reach
                    || walls[i].isGate(roadQueryStruct.getAlong()))
                continue;

            layoutSurfaceStruct.offer(
                    LayoutSurfaceKind.RAISED,
                    (float) Math.floor(roadQueryStruct.getSurfaceY()) + architectureWallStruct.getHeightBlocks() + 1f,
                    architectureWallStruct.getTopColor(),
                    architectureWallStruct.getSideColor());
        }
    }

    private void samplePaths(
            LayoutPlanStruct layoutPlanStruct,
            double x,
            double z,
            double toleranceBlocks,
            RoadQueryStruct roadQueryStruct,
            LayoutSurfaceStruct layoutSurfaceStruct) {

        RoadPathStruct[] paths = layoutPlanStruct.getPaths();

        for (int i = 0; i < paths.length; i++) {

            RoadPathStruct roadPathStruct = paths[i];
            double reach = roadPathStruct.getRoad().getHalfWidthBlocks() + toleranceBlocks;

            if (!RoadPathUtility.reaches(roadPathStruct, x, z, toleranceBlocks)
                    || RoadPathUtility.locate(roadPathStruct, x, z, roadQueryStruct) > reach
                    || roadQueryStruct.getSpan() == RoadSpanType.TUNNEL)
                continue;

            float surfaceY = (float) Math.floor(roadQueryStruct.getSurfaceY()) + 1f;

            if (roadQueryStruct.getSpan() == RoadSpanType.BRIDGE)
                layoutSurfaceStruct.offer(LayoutSurfaceKind.RAISED, surfaceY, roadPathStruct.getDeckColor(),
                        roadPathStruct.getDeckColor());
            else
                layoutSurfaceStruct.offer(LayoutSurfaceKind.GROUND, surfaceY, roadPathStruct.getSurfaceColor(),
                roadPathStruct.getSideColor());
        }
    }

    private void samplePassages(
            LayoutPlanStruct layoutPlanStruct,
            double x,
            double z,
            RoadQueryStruct roadQueryStruct,
            LayoutSurfaceStruct layoutSurfaceStruct) {

        PassagePathStruct[] passages = layoutPlanStruct.getPassages();

        for (int i = 0; i < passages.length; i++) {

            if (!passages[i].getPassage().isOpenToSky() || !passages[i].overlaps(x, z, x, z))
                continue;

            double distance = RoadPathUtility.locate(passages[i].getCenterline(), x, z, roadQueryStruct);
            int side = PassageProfileUtility.resolveSide(PassageProfileUtility.resolveOffset(roadQueryStruct, x, z));
            int openY = PassageProfileUtility.resolveOpenY(passages[i], side,
                    (int) Math.floor(roadQueryStruct.getSurfaceY()),
                    distance - roadQueryStruct.sample(passages[i].getHalfWidthBlocks()));

            if (openY != Integer.MAX_VALUE)
                layoutSurfaceStruct.sink(openY);
        }
    }

    // Claims \\

    boolean isClaimed(
            WorldHandle worldHandle,
            ObjectArrayList<LayoutPlanStruct> plans,
            double worldX,
            double worldZ,
            double marginBlocks) {

        LayoutQueryAsyncContainer scratch = queryContainer.getInstance();
        RoadQueryStruct roadQueryStruct = scratch.roadQueryStruct;

        for (int p = 0; p < plans.size(); p++) {

            LayoutPlanStruct layoutPlanStruct = plans.get(p);

            scratch.frameTransformStruct.setFrames(worldHandle, worldX, worldZ, layoutPlanStruct.getReferenceX(),
                    layoutPlanStruct.getReferenceZ());

            double x = scratch.frameTransformStruct.mapX(worldX, worldZ);
            double z = scratch.frameTransformStruct.mapZ(worldX, worldZ);

            if (!layoutPlanStruct.overlaps(x - marginBlocks, z - marginBlocks, x + marginBlocks, z + marginBlocks))
                continue;

            if (claimsLot(layoutPlanStruct, x, z, marginBlocks)
                    || claimsWall(layoutPlanStruct, x, z, marginBlocks, roadQueryStruct)
                    || claimsPassage(layoutPlanStruct, x, z, marginBlocks, roadQueryStruct)
                    || claimsPath(layoutPlanStruct, x, z, marginBlocks, roadQueryStruct))
                return true;
        }

        return false;
    }

    private boolean claimsLot(LayoutPlanStruct layoutPlanStruct, double x, double z, double marginBlocks) {

        LayoutLotStruct[] lots = layoutPlanStruct.getLots();

        for (int i = 0; i < lots.length; i++)
            if (lots[i].covers(x, z, marginBlocks))
                return true;

        return false;
    }

    private boolean claimsWall(
            LayoutPlanStruct layoutPlanStruct,
            double x,
            double z,
            double marginBlocks,
            RoadQueryStruct roadQueryStruct) {

        LayoutWallStruct[] walls = layoutPlanStruct.getWalls();

        for (int i = 0; i < walls.length; i++) {

            RoadPathStruct roadPathStruct = walls[i].getCenterline();
            double reach = walls[i].getWall().getHalfThicknessBlocks() + marginBlocks;

            if (RoadPathUtility.reaches(roadPathStruct, x, z, reach)
                    && RoadPathUtility.locate(roadPathStruct, x, z, roadQueryStruct) <= reach)
                return true;
        }

        return false;
    }

    private boolean claimsPath(
            LayoutPlanStruct layoutPlanStruct,
            double x,
            double z,
            double marginBlocks,
            RoadQueryStruct roadQueryStruct) {

        RoadPathStruct[] paths = layoutPlanStruct.getPaths();

        for (int i = 0; i < paths.length; i++) {

            ConstructRoadStruct constructRoadStruct = paths[i].getRoad();
            double reach = constructRoadStruct.getHalfWidthBlocks() + constructRoadStruct.getShoulderWidthBlocks()
                    + marginBlocks;

            if (RoadPathUtility.reaches(paths[i], x, z, marginBlocks)
                    && RoadPathUtility.locate(paths[i], x, z, roadQueryStruct) <= reach)
                return true;
        }

        return false;
    }

    private boolean claimsPassage(
            LayoutPlanStruct layoutPlanStruct,
            double x,
            double z,
            double marginBlocks,
            RoadQueryStruct roadQueryStruct) {

        PassagePathStruct[] passages = layoutPlanStruct.getPassages();

        for (int i = 0; i < passages.length; i++) {

            if (!passages[i].getPassage().isOpenToSky()
                    || !passages[i].overlaps(x - marginBlocks, z - marginBlocks, x + marginBlocks, z + marginBlocks))
                continue;

            double distance = RoadPathUtility.locate(passages[i].getCenterline(), x, z, roadQueryStruct);
            int side = PassageProfileUtility.resolveSide(PassageProfileUtility.resolveOffset(roadQueryStruct, x, z));

            if (distance <= PassageProfileUtility.resolveReach(passages[i], roadQueryStruct, side)
                    + passages[i].getPassage().getRoughBlocks() + marginBlocks)
                return true;
        }

        return false;
    }

    // Visit \\

    void findVisit(
            WorldHandle worldHandle,
            ObjectArrayList<LayoutPlanStruct> plans,
            double worldX,
            double worldY,
            double worldZ,
            LayoutVisitStruct layoutVisitStruct) {

        LayoutQueryAsyncContainer scratch = queryContainer.getInstance();

        layoutVisitStruct.clear();

        for (int p = 0; p < plans.size(); p++) {

            LayoutPlanStruct layoutPlanStruct = plans.get(p);

            scratch.frameTransformStruct.setFrames(worldHandle, worldX, worldZ, layoutPlanStruct.getReferenceX(),
                    layoutPlanStruct.getReferenceZ());

            double x = scratch.frameTransformStruct.mapX(worldX, worldZ);
            double z = scratch.frameTransformStruct.mapZ(worldX, worldZ);

            if (!layoutPlanStruct.overlaps(x, z, x, z))
                continue;

            LayoutLotStruct layoutLotStruct = findLot(layoutPlanStruct, x, worldY, z);

            if (layoutLotStruct != null) {
                layoutVisitStruct.set(layoutPlanStruct, layoutLotStruct);
                return;
            }
        }
    }

    // Town \\

    LayoutPlanStruct findTown(
            WorldHandle worldHandle,
            ObjectArrayList<LayoutPlanStruct> plans,
            double worldX,
            double worldY,
            double worldZ) {

        LayoutQueryAsyncContainer scratch = queryContainer.getInstance();

        for (int i = 0; i < plans.size(); i++) {

            LayoutPlanStruct layoutPlanStruct = plans.get(i);

            if (layoutPlanStruct.getLayoutHandle() == null || !layoutPlanStruct.getLayoutHandle().hasNaming())
                continue;

            scratch.frameTransformStruct.setFrames(worldHandle, worldX, worldZ, layoutPlanStruct.getReferenceX(),
                    layoutPlanStruct.getReferenceZ());

            double x = scratch.frameTransformStruct.mapX(worldX, worldZ);
            double z = scratch.frameTransformStruct.mapZ(worldX, worldZ);

            if (isInStreets(layoutPlanStruct, x, z)
                    || findLot(layoutPlanStruct, x, worldY, z) != null
                    || isInPassage(layoutPlanStruct, x, worldY, z, scratch.roadQueryStruct))
                return layoutPlanStruct;
        }

        return null;
    }

    private boolean isInStreets(LayoutPlanStruct layoutPlanStruct, double x, double z) {
        return layoutPlanStruct.getPaths().length > 0
                && Math.hypot(x - layoutPlanStruct.getReferenceX(), z - layoutPlanStruct.getReferenceZ())
                        <= layoutPlanStruct.getLayoutHandle().getRadiusBlocks();
    }

    private LayoutLotStruct findLot(LayoutPlanStruct layoutPlanStruct, double x, double y, double z) {

        LayoutLotStruct[] lots = layoutPlanStruct.getLots();

        for (int i = 0; i < lots.length; i++)
            if (lots[i].holds(x, y, z))
                return lots[i];

        return null;
    }

    private boolean isInPassage(
            LayoutPlanStruct layoutPlanStruct,
            double x,
            double y,
            double z,
            RoadQueryStruct roadQueryStruct) {

        PassagePathStruct[] passages = layoutPlanStruct.getPassages();
        int blockY = (int) Math.floor(y);

        for (int i = 0; i < passages.length; i++)
            if (PassageProfileUtility.isHollow(passages[i], x, z, blockY, blockY + 1, roadQueryStruct))
                return true;

        return false;
    }
}
