package application.bootstrap.worldpipeline.settlementmanager;

import application.bootstrap.worldpipeline.WorldSetting;
import application.bootstrap.worldpipeline.architecture.ArchitectureHandle;
import application.bootstrap.worldpipeline.construct.ConstructHandle;
import application.bootstrap.worldpipeline.constructmanager.ConstructManager;
import application.bootstrap.worldpipeline.layout.LayoutDraftStruct;
import application.bootstrap.worldpipeline.layout.LayoutPlanStruct;
import application.bootstrap.worldpipeline.layout.LayoutRandomStruct;
import application.bootstrap.worldpipeline.layout.LayoutRoadKind;
import application.bootstrap.worldpipeline.layoutmanager.LayoutManager;
import application.bootstrap.worldpipeline.road.RoadPathStruct;
import application.bootstrap.worldpipeline.road.RoadQueryStruct;
import application.bootstrap.worldpipeline.roadmanager.RoadManager;
import application.bootstrap.worldpipeline.settlement.SettlementPlanStruct;
import application.bootstrap.worldpipeline.util.RoadPathUtility;
import application.bootstrap.worldpipeline.world.FrameTransformStruct;
import application.bootstrap.worldpipeline.world.WorldHandle;
import engine.root.BranchPackage;
import engine.root.EngineSetting;

class SettlementLinkBranch extends BranchPackage {

    /*
     * Async — plans the road joining two neighbouring settlements, as a layout
     * of its own measured around the first. It sets out from whichever exit
     * of the first faces the second best and arrives at whichever exit of
     * the second faces back best, routed over the land between, round hills
     * and up slopes in switchbacks, its ends
     * pinned to the heights of the streets it joins so it meets them level.
     * Two settlements that both link by road are joined by their
     * architecture's road, any other pair by its path. Along the way side
     * trails may branch off to a lone farm or tower, or simply run out.
     */

    // Internal
    private RoadManager roadManager;
    private ConstructManager constructManager;
    private LayoutManager layoutManager;
    private SettlementTrailBranch settlementTrailBranch;
    private SettlementPlanAsyncContainer planContainer;

    // Internal \\

    @Override
    protected void create() {
        this.planContainer = create(SettlementPlanAsyncContainer.class);
    }

    @Override
    protected void get() {

        this.roadManager = get(RoadManager.class);
        this.constructManager = get(ConstructManager.class);
        this.layoutManager = get(LayoutManager.class);
        this.settlementTrailBranch = get(SettlementTrailBranch.class);
    }

    // Plan \\

    LayoutPlanStruct plan(
            WorldHandle worldHandle,
            SettlementPlanStruct fromSettlementPlanStruct,
            SettlementPlanStruct toSettlementPlanStruct,
            int side,
            long seed) {

        if (fromSettlementPlanStruct.getExitCount() == 0 || toSettlementPlanStruct.getExitCount() == 0)
            return null;

        SettlementPlanAsyncContainer scratch = planContainer.getInstance();

        try {

            LayoutRandomStruct layoutRandomStruct = new LayoutRandomStruct(seed);
            double fromX = fromSettlementPlanStruct.getLayout().getReferenceX();
            double fromZ = fromSettlementPlanStruct.getLayout().getReferenceZ();
            FrameTransformStruct toFrameTransformStruct = scratch.frameTransformStruct;
            FrameTransformStruct fromFrameTransformStruct = scratch.identityFrameTransformStruct;

            toFrameTransformStruct.setFrames(
                    worldHandle, toSettlementPlanStruct.getLayout().getReferenceX(),
                    toSettlementPlanStruct.getLayout().getReferenceZ(), fromX, fromZ);
            fromFrameTransformStruct.setFrames(worldHandle, fromX, fromZ, fromX, fromZ);

            int fromExit = findExit(fromSettlementPlanStruct, fromFrameTransformStruct,
                    toFrameTransformStruct.mapX(toSettlementPlanStruct.getLayout().getReferenceX(),
                    toSettlementPlanStruct.getLayout().getReferenceZ()),
                    toFrameTransformStruct.mapZ(toSettlementPlanStruct.getLayout().getReferenceX(),
                    toSettlementPlanStruct.getLayout().getReferenceZ()));
            int toExit = findExit(toSettlementPlanStruct, toFrameTransformStruct, fromX, fromZ);

            ArchitectureHandle architectureHandle = fromSettlementPlanStruct.getSite().getArchitectureHandle();
            boolean byRoad = fromSettlementPlanStruct.getSite().getLayoutHandle().getLink() == LayoutRoadKind.ROAD
                    && toSettlementPlanStruct.getSite().getLayoutHandle().getLink() == LayoutRoadKind.ROAD;

            ConstructHandle constructHandle = constructManager.resolveRoad(
                    byRoad ? LayoutRoadKind.ROAD : LayoutRoadKind.PATH, architectureHandle);
            RoadPathStruct roadPathStruct = roadManager.routePath(
                    worldHandle, constructHandle, architectureHandle,
                    fromSettlementPlanStruct.getExitX(fromExit), fromSettlementPlanStruct.getExitZ(fromExit),
                    toFrameTransformStruct.mapX(toSettlementPlanStruct.getExitX(toExit),
                            toSettlementPlanStruct.getExitZ(toExit)),
                    toFrameTransformStruct.mapZ(toSettlementPlanStruct.getExitX(toExit),
                            toSettlementPlanStruct.getExitZ(toExit)),
                    scratch.pointX, scratch.pointZ, fromSettlementPlanStruct.getExitY(fromExit),
                    toSettlementPlanStruct.getExitY(toExit));

            LayoutDraftStruct layoutDraftStruct = new LayoutDraftStruct(
                    fromSettlementPlanStruct.getSite().resolvePlanKey(side), worldHandle, fromX, fromZ, null,
                    architectureHandle);

            settlementTrailBranch.addRoad(layoutDraftStruct, roadPathStruct);
            laySideTrails(layoutDraftStruct, scratch, architectureHandle, layoutRandomStruct, roadPathStruct);
            return layoutManager.seal(layoutDraftStruct);
        } finally {
            scratch.reset();
        }
    }

    private int findExit(
            SettlementPlanStruct settlementPlanStruct,
            FrameTransformStruct frameTransformStruct,
            double targetX,
            double targetZ) {

        int best = 0;
        double bestAlignment = -Double.MAX_VALUE;

        for (int i = 0; i < settlementPlanStruct.getExitCount(); i++) {

            double towardX = targetX
                    - frameTransformStruct.mapX(settlementPlanStruct.getExitX(i), settlementPlanStruct.getExitZ(i));
            double towardZ = targetZ
                    - frameTransformStruct.mapZ(settlementPlanStruct.getExitX(i), settlementPlanStruct.getExitZ(i));
            double length = Math.max(EngineSetting.DIVISION_EPSILON,
                    Math.sqrt(towardX * towardX + towardZ * towardZ));
            double headingX = frameTransformStruct.turnX(settlementPlanStruct.getExitHeadingX(i),
                    settlementPlanStruct.getExitHeadingZ(i));
            double headingZ = frameTransformStruct.turnZ(settlementPlanStruct.getExitHeadingX(i),
                    settlementPlanStruct.getExitHeadingZ(i));
            double alignment = (headingX * towardX + headingZ * towardZ) / length;

            if (alignment <= bestAlignment)
                continue;

            bestAlignment = alignment;
            best = i;
        }

        return best;
    }

    private void laySideTrails(
            LayoutDraftStruct layoutDraftStruct,
            SettlementPlanAsyncContainer scratch,
            ArchitectureHandle architectureHandle,
            LayoutRandomStruct layoutRandomStruct,
            RoadPathStruct roadPathStruct) {

        RoadQueryStruct roadQueryStruct = scratch.roadQueryStruct;
        int count = layoutRandomStruct.nextInt(0, WorldSetting.SETTLEMENT_LINK_MAX_TRAILS);

        for (int i = 0; i < count; i++) {

            float fraction = layoutRandomStruct.nextRange(
                    WorldSetting.SETTLEMENT_LINK_TRAIL_START_FRACTION,
                    WorldSetting.SETTLEMENT_LINK_TRAIL_END_FRACTION);

            RoadPathUtility.sampleAlong(roadPathStruct, roadPathStruct.getLength() * fraction, roadQueryStruct);

            int side = layoutRandomStruct.next() < EngineSetting.HALF ? -1 : 1;
            double tilt = layoutRandomStruct.nextSigned() * WorldSetting.SETTLEMENT_BRANCH_TILT_RADIANS;
            double normalX = -roadQueryStruct.getHeadingZ() * side;
            double normalZ = roadQueryStruct.getHeadingX() * side;
            double startX = roadQueryStruct.getCenterX();
            double startZ = roadQueryStruct.getCenterZ();
            float startY = roadQueryStruct.getSurfaceY();

            settlementTrailBranch.layTrail(
                    layoutDraftStruct, scratch, architectureHandle, layoutRandomStruct, startX, startZ, startY,
                    RoadPathUtility.turnHeadingX(normalX, normalZ, tilt),
                    RoadPathUtility.turnHeadingZ(normalX, normalZ, tilt),
                    layoutRandomStruct.nextInt(WorldSetting.SETTLEMENT_LINK_TRAIL_MIN_BLOCKS,
                            WorldSetting.SETTLEMENT_LINK_TRAIL_MAX_BLOCKS),
                    WorldSetting.SETTLEMENT_LINK_OUTPOST_CHANCE);
        }
    }
}
