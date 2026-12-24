package application.bootstrap.worldpipeline.settlementmanager;

import application.bootstrap.worldpipeline.WorldSetting;
import application.bootstrap.worldpipeline.layout.LayoutRandomStruct;
import application.bootstrap.worldpipeline.layout.LayoutStepStruct;
import application.bootstrap.worldpipeline.road.RoadPathStruct;
import application.bootstrap.worldpipeline.road.RoadQueryStruct;
import application.bootstrap.worldpipeline.util.RoadPathUtility;
import engine.root.BranchPackage;
import engine.root.EngineSetting;

class SettlementLanesBranch extends BranchPackage implements SettlementStep {

    /*
     * Async — the lanes part: lanes branching off the spokes, or off every
     * street laid before it where no spoke is, as many to a street as its
     * count draws. Each leaves from a point drawn along the middle stretch of
     * its street, to either side, square to it but tilted a little, as long
     * as its length draws and bending as it goes, level with the street it
     * leaves.
     */

    // Internal
    private SettlementTrailBranch settlementTrailBranch;

    // Internal \\

    @Override
    protected void get() {
        this.settlementTrailBranch = get(SettlementTrailBranch.class);
    }

    // Lanes \\

    @Override
    public void run(SettlementPlanAsyncContainer scratch, LayoutStepStruct layoutStepStruct) {

        boolean fromSpokes = !scratch.spokes.isEmpty();
        int parentCount = fromSpokes ? scratch.spokes.size() : scratch.streets.size();

        for (int i = 0; i < parentCount; i++)
            layLanes(scratch, layoutStepStruct, fromSpokes ? scratch.spokes.get(i) : scratch.streets.get(i));
    }

    private void layLanes(
            SettlementPlanAsyncContainer scratch,
            LayoutStepStruct layoutStepStruct,
            RoadPathStruct parentRoadPathStruct) {

        LayoutRandomStruct layoutRandomStruct = scratch.layoutRandomStruct;
        RoadQueryStruct roadQueryStruct = scratch.roadQueryStruct;
        int count = layoutRandomStruct.nextInt(layoutStepStruct.getCount().getMin(),
                layoutStepStruct.getCount().getMax());

        for (int lane = 0; lane < count; lane++) {

            RoadPathUtility.sampleAlong(parentRoadPathStruct, parentRoadPathStruct.getLength()
                    * layoutRandomStruct.nextRange(
                    WorldSetting.SETTLEMENT_BRANCH_START_FRACTION, WorldSetting.SETTLEMENT_BRANCH_END_FRACTION),
                    roadQueryStruct);

            int side = layoutRandomStruct.next() < EngineSetting.HALF ? -1 : 1;
            double tilt = layoutRandomStruct.nextSigned() * WorldSetting.SETTLEMENT_BRANCH_TILT_RADIANS;
            double headingX = RoadPathUtility.turnHeadingX(-roadQueryStruct.getHeadingZ() * side,
                    roadQueryStruct.getHeadingX() * side, tilt);
            double headingZ = RoadPathUtility.turnHeadingZ(-roadQueryStruct.getHeadingZ() * side,
                    roadQueryStruct.getHeadingX() * side, tilt);
            int length = layoutRandomStruct.nextInt(layoutStepStruct.getLengthBlocks().getMin(),
                    layoutStepStruct.getLengthBlocks().getMax());
            double startX = roadQueryStruct.getCenterX();
            double startZ = roadQueryStruct.getCenterZ();
            float startY = roadQueryStruct.getSurfaceY();

            if (length <= 0)
                continue;

            settlementTrailBranch.layStreet(scratch, startX, startZ, startX + headingX * length,
                    startZ + headingZ * length, layoutStepStruct.getBend(), startY, WorldSetting.ROAD_HEIGHT_FREE,
                    false);
        }
    }
}
