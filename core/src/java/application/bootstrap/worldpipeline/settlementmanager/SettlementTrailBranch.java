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
import application.bootstrap.worldpipeline.layout.LayoutStepStruct;
import application.bootstrap.worldpipeline.layoutmanager.LayoutManager;
import application.bootstrap.worldpipeline.road.RoadPathStruct;
import application.bootstrap.worldpipeline.road.RoadQueryStruct;
import application.bootstrap.worldpipeline.roadmanager.RoadManager;
import application.bootstrap.worldpipeline.util.RoadPathUtility;
import engine.root.BranchPackage;

class SettlementTrailBranch extends BranchPackage implements SettlementStep {

    /*
     * Async — what settlement planning and the roads between settlements lay
     * alike, and the trails part. A road laid into a draft is also kept clear of
     * by every lot after it, by its half width, shoulder and a gap. A street runs
     * between two points either routed over the land, winding round hills and up
     * slopes, or as a bending curve where its shape is the plan's own, planned
     * against the land either way, and an exit is kept where a street runs out,
     * facing along it. A trail sets out from a point along a heading as a path
     * routed over the land and either ends in an outpost, a farm, tower or the
     * like turned to face it, or simply runs out as a dead end; the trails part
     * sends them out from exits drawn at random, turned a little off each. A role
     * draws one of the simple constructs tagged with it, whatever architecture
     * builds the settlement, or none when no construct carries the tag, under the
     * tag the architecture renames it to where it renames it.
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

    // Streets \\

    ConstructHandle resolveStreet(SettlementPlanAsyncContainer scratch) {
        return constructManager.resolveRoad(LayoutRoadKind.STREET, scratch.layoutDraftStruct.getArchitectureHandle());
    }

    RoadPathStruct layStreet(
            SettlementPlanAsyncContainer scratch,
            double startX,
            double startZ,
            double endX,
            double endZ,
            float bend,
            float startY,
            float endY,
            boolean routed) {

        RoadPathStruct roadPathStruct;

        if (routed)
            roadPathStruct = roadManager.routePath(
                    scratch.layoutDraftStruct.getWorldHandle(), resolveStreet(scratch),
                    scratch.layoutDraftStruct.getArchitectureHandle(), startX, startZ, endX, endZ,
                    scratch.pointX, scratch.pointZ, startY, endY);
        else {
            RoadPathUtility.buildCurve(startX, startZ, endX, endZ, bend, scratch.layoutRandomStruct.nextSeed(),
                    scratch.pointX, scratch.pointZ);
            roadPathStruct = roadManager.planPath(
                    scratch.layoutDraftStruct.getWorldHandle(), resolveStreet(scratch),
                    scratch.layoutDraftStruct.getArchitectureHandle(), scratch.pointX, scratch.pointZ, startY, endY);
        }

        addRoad(scratch.layoutDraftStruct, roadPathStruct);
        scratch.streets.add(roadPathStruct);

        return roadPathStruct;
    }

    // Exits \\

    void addExit(SettlementPlanAsyncContainer scratch, RoadPathStruct roadPathStruct, boolean start) {

        RoadQueryStruct roadQueryStruct = scratch.roadQueryStruct;
        float heading = start ? -1f : 1f;

        RoadPathUtility.sampleAlong(roadPathStruct, start ? 0f : roadPathStruct.getLength(), roadQueryStruct);

        scratch.exitX.add(roadQueryStruct.getCenterX());
        scratch.exitZ.add(roadQueryStruct.getCenterZ());
        scratch.exitY.add(roadQueryStruct.getSurfaceY());
        scratch.exitHeadingX.add(roadQueryStruct.getHeadingX() * heading);
        scratch.exitHeadingZ.add(roadQueryStruct.getHeadingZ() * heading);
    }

    // Trails \\

    @Override
    public void run(SettlementPlanAsyncContainer scratch, LayoutStepStruct layoutStepStruct) {

        LayoutRandomStruct layoutRandomStruct = scratch.layoutRandomStruct;
        int count = layoutRandomStruct.nextInt(layoutStepStruct.getCount().getMin(),
                layoutStepStruct.getCount().getMax());

        for (int i = 0; i < count && !scratch.exitX.isEmpty(); i++) {

            int exit = layoutRandomStruct.nextInt(0, scratch.exitX.size() - 1);
            double turn = layoutRandomStruct.nextSigned() * WorldSetting.SETTLEMENT_TRAIL_MAX_TURN_RADIANS;
            double headingX = scratch.exitHeadingX.getDouble(exit);
            double headingZ = scratch.exitHeadingZ.getDouble(exit);

            layTrail(
                    scratch.layoutDraftStruct, scratch, scratch.layoutDraftStruct.getArchitectureHandle(),
                    layoutRandomStruct,
                    scratch.exitX.getDouble(exit), scratch.exitZ.getDouble(exit), scratch.exitY.getFloat(exit),
                    RoadPathUtility.turnHeadingX(headingX, headingZ, turn),
                    RoadPathUtility.turnHeadingZ(headingX, headingZ, turn),
                    layoutRandomStruct.nextInt(layoutStepStruct.getLengthBlocks().getMin(),
                            layoutStepStruct.getLengthBlocks().getMax()),
                    layoutStepStruct.getChance());
        }
    }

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
        RoadPathStruct roadPathStruct = roadManager.routePath(
                layoutDraftStruct.getWorldHandle(), pathRoadConstructHandle, architectureHandle,
                startX, startZ, startX + headingX * lengthBlocks, startZ + headingZ * lengthBlocks,
                scratch.pointX, scratch.pointZ, startY, WorldSetting.ROAD_HEIGHT_FREE);

        addRoad(layoutDraftStruct, roadPathStruct);

        if (layoutRandomStruct.next() >= outpostChance)
            return;

        ConstructHandle outpostConstructHandle = drawRole(WorldSetting.SETTLEMENT_ROLE_OUTPOST, architectureHandle,
                layoutRandomStruct);

        if (outpostConstructHandle == null)
            return;

        RoadQueryStruct roadQueryStruct = scratch.roadQueryStruct;

        RoadPathUtility.sampleAlong(roadPathStruct, roadPathStruct.getLength(), roadQueryStruct);

        layoutManager.placeLotFacing(
                layoutDraftStruct, outpostConstructHandle, roadQueryStruct.getCenterX(), roadQueryStruct.getCenterZ(),
                roadQueryStruct.getSurfaceY(),
                roadQueryStruct.getHeadingZ(), -roadQueryStruct.getHeadingX(), 1,
                resolveClearance(pathRoadConstructHandle) + WorldSetting.LAYOUT_LOT_GAP_BLOCKS, false);
    }

    // Roles \\

    ConstructHandle drawRole(
            String role,
            ArchitectureHandle architectureHandle,
            LayoutRandomStruct layoutRandomStruct) {
        return constructManager.drawConstruct(ConstructType.SIMPLE, architectureHandle.resolveTag(role),
                layoutRandomStruct.next());
    }
}
