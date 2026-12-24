package application.bootstrap.worldpipeline.settlementmanager;

import application.bootstrap.worldpipeline.layout.LayoutStepStruct;
import application.bootstrap.worldpipeline.road.RoadPathStruct;
import application.bootstrap.worldpipeline.road.RoadQueryStruct;
import application.bootstrap.worldpipeline.util.RoadPathUtility;
import engine.root.BranchPackage;

class SettlementApproachBranch extends BranchPackage implements SettlementStep {

    /*
     * Async — the approach part: where the centre construct stands apart
     * from the streets, on a hill above them or out at the edge, a street
     * winds to it from the nearest point of every street laid before it,
     * bending as it goes and planned against the land, so it climbs the way
     * a road does rather than cutting straight up. It ends at the edge of the
     * construct's clearance, level with its ground. A centre ringed by its
     * own street needs none.
     */

    // Internal
    private SettlementTrailBranch settlementTrailBranch;

    // Internal \\

    @Override
    protected void get() {
        this.settlementTrailBranch = get(SettlementTrailBranch.class);
    }

    // Approach \\

    @Override
    public void run(SettlementPlanAsyncContainer scratch, LayoutStepStruct layoutStepStruct) {

        if (!scratch.anchored || scratch.ringRoadPathStruct != null || scratch.streets.isEmpty())
            return;

        RoadQueryStruct roadQueryStruct = scratch.roadQueryStruct;
        double nearest = Double.MAX_VALUE;
        double startX = scratch.hubX;
        double startZ = scratch.hubZ;
        float startY = scratch.hubY;

        for (int i = 0; i < scratch.streets.size(); i++) {

            RoadPathStruct roadPathStruct = scratch.streets.get(i);
            double distance = RoadPathUtility.locate(roadPathStruct, scratch.anchorX, scratch.anchorZ,
                    roadQueryStruct);

            if (distance >= nearest)
                continue;

            nearest = distance;
            startX = roadQueryStruct.getCenterX();
            startZ = roadQueryStruct.getCenterZ();
            startY = roadQueryStruct.getSurfaceY();
        }

        double reach = nearest - scratch.anchorClear;

        if (reach <= 0.0)
            return;

        double towardX = (scratch.anchorX - startX) / nearest;
        double towardZ = (scratch.anchorZ - startZ) / nearest;

        settlementTrailBranch.layStreet(scratch, startX, startZ, startX + towardX * reach, startZ + towardZ * reach,
                layoutStepStruct.getBend(), startY, scratch.anchorY, true);
    }
}
