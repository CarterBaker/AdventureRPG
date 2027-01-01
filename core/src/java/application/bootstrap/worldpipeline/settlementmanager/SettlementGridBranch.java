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
     * and centred on the hub, or cut to a circle around it when the step has
     * a radius, barely bending, as a planned town is laid out in blocks. A
     * street that would run through the centre construct stops clear of it on
     * either side. Each set's middle street is a main one that runs its whole
     * length, as a spoke does, and both its ends are exits.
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
                boolean leaves = street == count / EngineSetting.HALVES_PER_WHOLE;
                double reach = leaves ? half : clipToCircle(half, offset, layoutStepStruct.getRadiusBlocks());

                if (reach <= 0.0)
                    continue;

                laySplit(
                        scratch, scratch.hubX - headingZ * offset, scratch.hubZ + headingX * offset, headingX,
                        headingZ, reach, leaves);
            }
        }
    }

    private void laySplit(
            SettlementPlanAsyncContainer scratch,
            double middleX,
            double middleZ,
            double headingX,
            double headingZ,
            double reach,
            boolean leaves) {

        double anchorAlong = (scratch.anchorX - middleX) * headingX + (scratch.anchorZ - middleZ) * headingZ;
        double anchorAside = (scratch.anchorX - middleX) * headingZ - (scratch.anchorZ - middleZ) * headingX;
        double gap = scratch.anchored
                ? Math.sqrt(Math.max(0.0, scratch.anchorClear * scratch.anchorClear - anchorAside * anchorAside))
                : 0.0;

        if (gap == 0.0) {
            layPiece(scratch, middleX, middleZ, headingX, headingZ, -reach, reach, leaves, leaves);
            return;
        }

        layPiece(scratch, middleX, middleZ, headingX, headingZ, -reach, Math.min(reach, anchorAlong - gap), leaves,
                false);
        layPiece(scratch, middleX, middleZ, headingX, headingZ, Math.max(-reach, anchorAlong + gap), reach, false,
                leaves);
    }

    private void layPiece(
            SettlementPlanAsyncContainer scratch,
            double middleX,
            double middleZ,
            double headingX,
            double headingZ,
            double from,
            double to,
            boolean leavesStart,
            boolean leavesEnd) {

        if (to - from < WorldSetting.SETTLEMENT_GRID_MIN_STREET_BLOCKS)
            return;

        RoadPathStruct roadPathStruct = settlementTrailBranch.layStreet(
                scratch, middleX + headingX * from, middleZ + headingZ * from, middleX + headingX * to,
                middleZ + headingZ * to, WorldSetting.SETTLEMENT_GRID_BEND, WorldSetting.ROAD_HEIGHT_FREE,
                WorldSetting.ROAD_HEIGHT_FREE, false);

        if (leavesStart || leavesEnd)
            scratch.spokes.add(roadPathStruct);

        if (leavesStart)
            settlementTrailBranch.addExit(scratch, roadPathStruct, true);

        if (leavesEnd)
            settlementTrailBranch.addExit(scratch, roadPathStruct, false);
    }

    private double clipToCircle(double half, double offset, int radiusBlocks) {
        return radiusBlocks == 0
                ? half
                : Math.min(half, Math.sqrt(Math.max(0.0, (double) radiusBlocks * radiusBlocks - offset * offset)));
    }
}
