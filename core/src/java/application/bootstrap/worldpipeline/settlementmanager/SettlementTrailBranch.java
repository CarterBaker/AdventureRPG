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

    // Base \\

    @Override
    protected void get() {
        this.roadManager = get(RoadManager.class);
        this.layoutManager = get(LayoutManager.class);
        this.constructManager = get(ConstructManager.class);
    }

    // Roads \\

    // A planned road laid into the draft, every later lot kept clear of it
    void addRoad(LayoutDraftStruct draft, RoadPathStruct path) {
        draft.addPath(path);
        draft.addObstacle(path, resolveClearance(path.getConstructHandle()));
    }

    // How near a lot may come to a road construct's centreline
    double resolveClearance(ConstructHandle roadConstruct) {

        ConstructRoadStruct road = roadConstruct.getRoad();

        return road.getHalfWidthBlocks() + road.getShoulderWidthBlocks() + WorldSetting.LAYOUT_LOT_ROAD_GAP_BLOCKS;
    }

    // Trails \\

    // A path from a point along a heading, ending in an outpost by its chance or else in nothing at all
    void layTrail(
            LayoutDraftStruct draft,
            SettlementPlanAsyncContainer scratch,
            ArchitectureHandle architectureHandle,
            LayoutRandomStruct random,
            double startX,
            double startZ,
            float startY,
            double headingX,
            double headingZ,
            int lengthBlocks,
            float outpostChance) {

        if (lengthBlocks <= 0)
            return;

        ConstructHandle pathRoad = constructManager.resolveRoad(LayoutRoadKind.PATH, architectureHandle);

        RoadPathUtility.buildCurve(
                startX, startZ,
                startX + headingX * lengthBlocks, startZ + headingZ * lengthBlocks,
                WorldSetting.SETTLEMENT_TRAIL_BEND, random.nextSeed(),
                scratch.pointX, scratch.pointZ);

        RoadPathStruct trail = roadManager.planPath(
                draft.getWorldHandle(), pathRoad, architectureHandle, scratch.pointX, scratch.pointZ,
                startY, WorldSetting.ROAD_HEIGHT_FREE);

        addRoad(draft, trail);

        if (random.next() >= outpostChance)
            return;

        ConstructHandle outpost = drawRole(WorldSetting.SETTLEMENT_ROLE_OUTPOST, random);

        if (outpost == null)
            return;

        RoadQueryStruct query = scratch.query;

        RoadPathUtility.sampleAlong(trail, trail.getLength(), query);

        layoutManager.placeLotFacing(
                draft, outpost, query.getCenterX(), query.getCenterZ(), query.getSurfaceY(),
                query.getHeadingZ(), -query.getHeadingX(), 1,
                resolveClearance(pathRoad) + WorldSetting.LAYOUT_LOT_GAP_BLOCKS);
    }

    // Roles \\

    // One of the simple constructs tagged with a role, null when none carries the tag
    ConstructHandle drawRole(String role, LayoutRandomStruct random) {
        return constructManager.drawConstruct(ConstructType.SIMPLE, role, random.next());
    }
}
