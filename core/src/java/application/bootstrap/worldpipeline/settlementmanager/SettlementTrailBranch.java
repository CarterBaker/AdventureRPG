package application.bootstrap.worldpipeline.settlementmanager;

import application.bootstrap.worldpipeline.WorldSetting;
import application.bootstrap.worldpipeline.architecture.ArchitectureHandle;
import application.bootstrap.worldpipeline.construct.ConstructHandle;
import application.bootstrap.worldpipeline.construct.ConstructRoadStruct;
import application.bootstrap.worldpipeline.construct.ConstructType;
import application.bootstrap.worldpipeline.constructmanager.ConstructManager;
import application.bootstrap.worldpipeline.layout.LayoutDraftStruct;
import application.bootstrap.worldpipeline.layout.LayoutRandomStruct;
import application.bootstrap.worldpipeline.layout.LayoutRoadKind;
import application.bootstrap.worldpipeline.layoutmanager.LayoutManager;
import application.bootstrap.worldpipeline.road.RoadPathStruct;
import application.bootstrap.worldpipeline.road.RoadQueryStruct;
import application.bootstrap.worldpipeline.roadmanager.RoadManager;
import application.bootstrap.worldpipeline.util.RoadPathUtility;
import engine.root.BranchPackage;

class SettlementTrailBranch extends BranchPackage {

    /*
     * Async — what settlement planning and the roads between settlements lay
     * alike. A road laid into a draft is also kept clear of by every lot
     * after it, by its half width, shoulder and a gap. A trail sets out from
     * a point along a heading as a bending path and either ends in an
     * outpost, a farm, tower or the like turned to face it, or simply runs
     * out as a dead end. A role draws one of the simple constructs tagged
     * with it, whatever architecture builds the settlement, or none when no
     * construct carries the tag.
     */

    // Internal
    private RoadManager roadManager;
    private LayoutManager layoutManager;
    private ConstructManager constructManager;

    // Internal \\

    @Override
    protected void get() {

        this.roadManager = get(RoadManager.class);
        this.layoutManager = get(LayoutManager.class);
        this.constructManager = get(ConstructManager.class);
    }

    // Roads \\

    void addRoad(LayoutDraftStruct layoutDraftStruct, RoadPathStruct roadPathStruct) {

        layoutDraftStruct.addPath(roadPathStruct);
        layoutDraftStruct.addObstacle(roadPathStruct, resolveClearance(roadPathStruct.getConstructHandle()));
    }

    double resolveClearance(ConstructHandle constructHandle) {

        ConstructRoadStruct constructRoadStruct = constructHandle.getRoad();

        return constructRoadStruct.getHalfWidthBlocks() + constructRoadStruct.getShoulderWidthBlocks()
                + WorldSetting.LAYOUT_LOT_ROAD_GAP_BLOCKS;
    }

    // Trails \\

    void layTrail(
            LayoutDraftStruct layoutDraftStruct,
            SettlementPlanAsyncContainer scratch,
            ArchitectureHandle architectureHandle,
            LayoutRandomStruct layoutRandomStruct,
            double startX,
            double startZ,
            float startY,
            double headingX,
            double headingZ,
            int lengthBlocks,
            float outpostChance) {

        if (lengthBlocks <= 0)
            return;

        ConstructHandle pathRoadConstructHandle = constructManager.resolveRoad(LayoutRoadKind.PATH, architectureHandle);

        RoadPathUtility.buildCurve(
                startX, startZ,
                startX + headingX * lengthBlocks, startZ + headingZ * lengthBlocks,
                WorldSetting.SETTLEMENT_TRAIL_BEND, layoutRandomStruct.nextSeed(),
                scratch.pointX, scratch.pointZ);

        RoadPathStruct roadPathStruct = roadManager.planPath(
                layoutDraftStruct.getWorldHandle(), pathRoadConstructHandle, architectureHandle, scratch.pointX,
                scratch.pointZ,
                startY, WorldSetting.ROAD_HEIGHT_FREE);

        addRoad(layoutDraftStruct, roadPathStruct);

        if (layoutRandomStruct.next() >= outpostChance)
            return;

        ConstructHandle outpostConstructHandle = drawRole(WorldSetting.SETTLEMENT_ROLE_OUTPOST, layoutRandomStruct);

        if (outpostConstructHandle == null)
            return;

        RoadQueryStruct roadQueryStruct = scratch.roadQueryStruct;

        RoadPathUtility.sampleAlong(roadPathStruct, roadPathStruct.getLength(), roadQueryStruct);

        layoutManager.placeLotFacing(
                layoutDraftStruct, outpostConstructHandle, roadQueryStruct.getCenterX(), roadQueryStruct.getCenterZ(),
                roadQueryStruct.getSurfaceY(),
                roadQueryStruct.getHeadingZ(), -roadQueryStruct.getHeadingX(), 1,
                resolveClearance(pathRoadConstructHandle) + WorldSetting.LAYOUT_LOT_GAP_BLOCKS);
    }

    // Roles \\

    ConstructHandle drawRole(String role, LayoutRandomStruct layoutRandomStruct) {
        return constructManager.drawConstruct(ConstructType.SIMPLE, role, layoutRandomStruct.next());
    }
}
