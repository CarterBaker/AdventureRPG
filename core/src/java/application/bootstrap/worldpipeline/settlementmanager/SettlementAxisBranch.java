package application.bootstrap.worldpipeline.settlementmanager;

import application.bootstrap.worldpipeline.WorldSetting;
import application.bootstrap.worldpipeline.layout.LayoutRandomStruct;
import application.bootstrap.worldpipeline.layout.LayoutStepStruct;
import application.bootstrap.worldpipeline.road.RoadPathStruct;
import engine.root.BranchPackage;
import engine.root.EngineSetting;

class SettlementAxisBranch extends BranchPackage implements SettlementStep {

    /*
     * Async — the axis part: one main street straight through the hub along
     * a heading drawn at random, as long as its length draws, half to either
     * side and bending as it goes, as a street village strings itself along
     * its one road. Both its ends are exits.
     */

    // Internal
    private SettlementTrailBranch settlementTrailBranch;

    // Internal \\

    @Override
    protected void get() {
        this.settlementTrailBranch = get(SettlementTrailBranch.class);
    }

    // Axis \\

    @Override
    public void run(SettlementPlanAsyncContainer scratch, LayoutStepStruct layoutStepStruct) {

        LayoutRandomStruct layoutRandomStruct = scratch.layoutRandomStruct;
        double angle = layoutRandomStruct.next() * EngineSetting.FULL_TURN_RADIANS_DOUBLE;
        double half = layoutRandomStruct.nextInt(layoutStepStruct.getLengthBlocks().getMin(),
                layoutStepStruct.getLengthBlocks().getMax()) * EngineSetting.HALF_DOUBLE;
        double reachX = Math.cos(angle) * half;
        double reachZ = Math.sin(angle) * half;
        RoadPathStruct roadPathStruct = settlementTrailBranch.layStreet(
                scratch, scratch.hubX - reachX, scratch.hubZ - reachZ, scratch.hubX + reachX, scratch.hubZ + reachZ,
                layoutStepStruct.getBend(), WorldSetting.ROAD_HEIGHT_FREE, WorldSetting.ROAD_HEIGHT_FREE, true);

        scratch.spokes.add(roadPathStruct);
        settlementTrailBranch.addExit(scratch, roadPathStruct, true);
        settlementTrailBranch.addExit(scratch, roadPathStruct, false);
    }
}
