package application.bootstrap.worldpipeline.settlementmanager;

import application.bootstrap.worldpipeline.WorldSetting;
import application.bootstrap.worldpipeline.layout.LayoutRandomStruct;
import application.bootstrap.worldpipeline.layout.LayoutStepStruct;
import application.bootstrap.worldpipeline.road.RoadPathStruct;
import engine.root.BranchPackage;
import engine.root.EngineSetting;

class SettlementSpokesBranch extends BranchPackage implements SettlementStep {

    /*
     * Async — the spokes part: streets running out from the heart, as many
     * as its count draws, each as long as its length draws and bending as it
     * goes. They fan evenly around a full turn, or across the share of one
     * its spread names, all leaving to one side, each jittered off its even
     * heading. A spoke sets out from the ring where one is laid, at the
     * point of it farthest along its heading; from the edge of a centre
     * construct standing on the hub; or else from the hub itself. Each
     * spoke's far end is an exit.
     */

    // Internal
    private SettlementTrailBranch settlementTrailBranch;

    // Internal \\

    @Override
    protected void get() {
        this.settlementTrailBranch = get(SettlementTrailBranch.class);
    }

    // Spokes \\

    @Override
    public void run(SettlementPlanAsyncContainer scratch, LayoutStepStruct layoutStepStruct) {

        LayoutRandomStruct layoutRandomStruct = scratch.layoutRandomStruct;
        int count = layoutRandomStruct.nextInt(layoutStepStruct.getCount().getMin(),
                layoutStepStruct.getCount().getMax());
        double spread = Math.toRadians(Math.min(layoutStepStruct.getSpreadDegrees(),
                EngineSetting.DEGREES_PER_FULL_ROTATION));
        boolean full = spread >= EngineSetting.FULL_TURN_RADIANS_DOUBLE;
        double baseAngle = layoutRandomStruct.next() * EngineSetting.FULL_TURN_RADIANS_DOUBLE;

        for (int spoke = 0; spoke < count; spoke++) {

            double even = full
                    ? spread * spoke / count
                    : spread * (spoke + EngineSetting.HALF_DOUBLE) / count - spread * EngineSetting.HALF_DOUBLE;
            double angle = baseAngle + even
                    + layoutRandomStruct.nextSigned() * WorldSetting.SETTLEMENT_SPOKE_JITTER * spread
                    * EngineSetting.HALF_DOUBLE / count;

            laySpoke(scratch, layoutStepStruct, Math.cos(angle), Math.sin(angle));
        }
    }

    private void laySpoke(
            SettlementPlanAsyncContainer scratch,
            LayoutStepStruct layoutStepStruct,
            double headingX,
            double headingZ) {

        double startX;
        double startZ;
        float startY;

        if (scratch.ringRoadPathStruct != null) {

            RoadPathStruct ringRoadPathStruct = scratch.ringRoadPathStruct;
            int start = findRingPoint(ringRoadPathStruct, scratch.anchorX, scratch.anchorZ, headingX, headingZ);

            startX = ringRoadPathStruct.getPointX(start);
            startZ = ringRoadPathStruct.getPointZ(start);
            startY = ringRoadPathStruct.getPointY(start);
        } else {

            double offset = scratch.anchored && scratch.anchorX == scratch.hubX && scratch.anchorZ == scratch.hubZ
                    ? scratch.anchorClear
                    : 0.0;

            startX = scratch.hubX + headingX * offset;
            startZ = scratch.hubZ + headingZ * offset;
            startY = scratch.hubY;
        }

        int length = scratch.layoutRandomStruct.nextInt(layoutStepStruct.getLengthBlocks().getMin(),
                layoutStepStruct.getLengthBlocks().getMax());
        RoadPathStruct roadPathStruct = settlementTrailBranch.layStreet(
                scratch, startX, startZ, startX + headingX * length, startZ + headingZ * length,
                layoutStepStruct.getBend(), startY, WorldSetting.ROAD_HEIGHT_FREE, !layoutStepStruct.isStraight());

        scratch.spokes.add(roadPathStruct);
        settlementTrailBranch.addExit(scratch, roadPathStruct, false);
    }

    private int findRingPoint(
            RoadPathStruct roadPathStruct,
            double centerX,
            double centerZ,
            double headingX,
            double headingZ) {

        int best = 0;
        double bestAlignment = -Double.MAX_VALUE;

        for (int i = 0; i < roadPathStruct.getPointCount(); i++) {

            double alignment = (roadPathStruct.getPointX(i) - centerX) * headingX
                    + (roadPathStruct.getPointZ(i) - centerZ) * headingZ;

            if (alignment <= bestAlignment)
                continue;

            bestAlignment = alignment;
            best = i;
        }

        return best;
    }
}
