package application.bootstrap.worldpipeline.settlementmanager;

import application.bootstrap.worldpipeline.WorldSetting;
import application.bootstrap.worldpipeline.construct.ConstructHandle;
import application.bootstrap.worldpipeline.layout.LayoutRandomStruct;
import application.bootstrap.worldpipeline.layout.LayoutStepStruct;
import application.bootstrap.worldpipeline.layoutmanager.LayoutManager;
import application.bootstrap.worldpipeline.road.RoadPathStruct;
import application.bootstrap.worldpipeline.road.RoadQueryStruct;
import application.bootstrap.worldpipeline.road.RoadSpanType;
import application.bootstrap.worldpipeline.util.RoadPathUtility;
import engine.root.BranchPackage;

class SettlementOverpassBranch extends BranchPackage implements SettlementStep {

    /*
     * Async — the overpasses part: as many buildings as its count draws
     * bridged over the spokes, each over a spoke drawn at random at a point
     * along its middle stretch where it runs on the ground, turned to run
     * along it.
     */

    // Internal
    private LayoutManager layoutManager;
    private SettlementTrailBranch settlementTrailBranch;

    // Internal \\

    @Override
    protected void get() {

        this.layoutManager = get(LayoutManager.class);
        this.settlementTrailBranch = get(SettlementTrailBranch.class);
    }

    // Overpasses \\

    @Override
    public void run(SettlementPlanAsyncContainer scratch, LayoutStepStruct layoutStepStruct) {

        LayoutRandomStruct layoutRandomStruct = scratch.layoutRandomStruct;
        RoadQueryStruct roadQueryStruct = scratch.roadQueryStruct;
        int count = layoutRandomStruct.nextInt(layoutStepStruct.getCount().getMin(),
                layoutStepStruct.getCount().getMax());

        for (int i = 0; i < count && !scratch.spokes.isEmpty(); i++) {

            RoadPathStruct roadPathStruct = scratch.spokes.get(layoutRandomStruct.nextInt(0, scratch.spokes.size()
                    - 1));
            ConstructHandle constructHandle = settlementTrailBranch.drawRole(WorldSetting.SETTLEMENT_ROLE_OVERPASS,
                    scratch.layoutDraftStruct.getArchitectureHandle(), layoutRandomStruct);

            RoadPathUtility.sampleAlong(roadPathStruct, roadPathStruct.getLength() * layoutRandomStruct.nextRange(
                    WorldSetting.SETTLEMENT_OVERPASS_START_FRACTION, WorldSetting.SETTLEMENT_OVERPASS_END_FRACTION),
                    roadQueryStruct);

            if (constructHandle == null || roadQueryStruct.getSpan() != RoadSpanType.GROUND)
                continue;

            layoutManager.placeLotSpanning(
                    scratch.layoutDraftStruct, constructHandle, roadQueryStruct.getCenterX(),
                    roadQueryStruct.getCenterZ(), roadQueryStruct.getSurfaceY(),
                    roadQueryStruct.getHeadingX(), roadQueryStruct.getHeadingZ());
        }
    }
}
