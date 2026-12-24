package application.bootstrap.worldpipeline.settlementmanager;

import application.bootstrap.worldpipeline.WorldSetting;
import application.bootstrap.worldpipeline.layout.LayoutRandomStruct;
import application.bootstrap.worldpipeline.layout.LayoutStepStruct;
import application.bootstrap.worldpipeline.road.RoadPathStruct;
import engine.root.BranchPackage;
import engine.root.EngineSetting;

class SettlementGridBranch extends BranchPackage implements SettlementStep {

    /*
     * Async — the grid part: two crossing sets of parallel streets around the
     * hub, turned together to a heading drawn at random, as many to a set as
     * its count draws, its spacing apart, each as long as its length draws
     * and centred on the hub, barely bending, as a planned town is laid out
     * in blocks. Both ends of each set's middle street are exits.
     */

    // Internal
    private SettlementTrailBranch settlementTrailBranch;

    // Internal \\

    @Override
    protected void get() {
        this.settlementTrailBranch = get(SettlementTrailBranch.class);
    }

    // Grid \\

    @Override
    public void run(SettlementPlanAsyncContainer scratch, LayoutStepStruct layoutStepStruct) {

        LayoutRandomStruct layoutRandomStruct = scratch.layoutRandomStruct;
        double angle = layoutRandomStruct.next() * EngineSetting.FULL_TURN_RADIANS_DOUBLE;
        int count = Math.max(1, layoutRandomStruct.nextInt(layoutStepStruct.getCount().getMin(),
                layoutStepStruct.getCount().getMax()));
        double half = layoutRandomStruct.nextInt(layoutStepStruct.getLengthBlocks().getMin(),
                layoutStepStruct.getLengthBlocks().getMax()) * EngineSetting.HALF_DOUBLE;
        int spacing = layoutStepStruct.getSpacingBlocks();

        for (int set = 0; set < WorldSetting.SETTLEMENT_GRID_SETS; set++) {

            double headingX = Math.cos(angle + set * EngineSetting.QUARTER_TURN_RADIANS_DOUBLE);
            double headingZ = Math.sin(angle + set * EngineSetting.QUARTER_TURN_RADIANS_DOUBLE);

            for (int street = 0; street < count; street++) {

                double offset = (street - (count - 1) * EngineSetting.HALF_DOUBLE) * spacing;
                double middleX = scratch.hubX - headingZ * offset;
                double middleZ = scratch.hubZ + headingX * offset;
                RoadPathStruct roadPathStruct = settlementTrailBranch.layStreet(
                        scratch,
                        middleX - headingX * half, middleZ - headingZ * half,
                        middleX + headingX * half, middleZ + headingZ * half,
                        WorldSetting.SETTLEMENT_GRID_BEND, WorldSetting.ROAD_HEIGHT_FREE,
                        WorldSetting.ROAD_HEIGHT_FREE, false);

                if (street != count / EngineSetting.HALVES_PER_WHOLE)
                    continue;

                settlementTrailBranch.addExit(scratch, roadPathStruct, true);
                settlementTrailBranch.addExit(scratch, roadPathStruct, false);
            }
        }
    }
}
