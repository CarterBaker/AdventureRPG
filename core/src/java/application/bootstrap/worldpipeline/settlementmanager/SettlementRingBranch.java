package application.bootstrap.worldpipeline.settlementmanager;

import application.bootstrap.worldpipeline.WorldSetting;
import application.bootstrap.worldpipeline.layout.LayoutStepStruct;
import application.bootstrap.worldpipeline.road.RoadPathStruct;
import application.bootstrap.worldpipeline.roadmanager.RoadManager;
import application.bootstrap.worldpipeline.util.RoadPathUtility;
import engine.root.BranchPackage;

class SettlementRingBranch extends BranchPackage implements SettlementStep {

    /*
     * Async — the ring part: a round street laid around the anchor just
     * clear of its centre construct, wobbling a little, level with the
     * anchor's ground and planned against the land like any street. Spokes
     * laid after it set out from it.
     */

    // Internal
    private RoadManager roadManager;
    private SettlementTrailBranch settlementTrailBranch;

    // Internal \\

    @Override
    protected void get() {

        this.roadManager = get(RoadManager.class);
        this.settlementTrailBranch = get(SettlementTrailBranch.class);
    }

    // Ring \\

    @Override
    public void run(SettlementPlanAsyncContainer scratch, LayoutStepStruct layoutStepStruct) {

        RoadPathUtility.buildRing(
                scratch.anchorX, scratch.anchorZ, scratch.anchorClear, WorldSetting.SETTLEMENT_RING_WOBBLE,
                scratch.layoutRandomStruct.nextSeed(), scratch.pointX, scratch.pointZ);

        RoadPathStruct roadPathStruct = roadManager.planPath(
                scratch.layoutDraftStruct.getWorldHandle(), settlementTrailBranch.resolveStreet(scratch),
                scratch.layoutDraftStruct.getArchitectureHandle(), scratch.pointX, scratch.pointZ,
                scratch.anchorY, scratch.anchorY);

        settlementTrailBranch.addRoad(scratch.layoutDraftStruct, roadPathStruct);
        scratch.streets.add(roadPathStruct);
        scratch.ringRoadPathStruct = roadPathStruct;
    }
}
