package application.bootstrap.worldpipeline.settlementmanager;

import application.bootstrap.worldpipeline.WorldSetting;
import application.bootstrap.worldpipeline.construct.ConstructHandle;
import application.bootstrap.worldpipeline.layout.LayoutRandomStruct;
import application.bootstrap.worldpipeline.layout.LayoutRoleStruct;
import application.bootstrap.worldpipeline.layout.LayoutStepStruct;
import application.bootstrap.worldpipeline.layoutmanager.LayoutManager;
import application.bootstrap.worldpipeline.road.RoadPathStruct;
import application.bootstrap.worldpipeline.road.RoadQueryStruct;
import application.bootstrap.worldpipeline.road.RoadSpanType;
import application.bootstrap.worldpipeline.util.RoadPathUtility;
import engine.root.BranchPackage;
import engine.root.EngineSetting;
import it.unimi.dsi.fastutil.objects.ObjectArrayList;

class SettlementLotsBranch extends BranchPackage implements SettlementStep {

    /*
     * Async — the lots part: lines every street laid before it with lots, in
     * the order the streets were laid, on both sides, each facing its street
     * across its setback, within the layout's radius of the hub and only
     * where the street runs on the ground. Its leading roles are queued
     * first, each as many times as its count draws, and its fill role after
     * up to its lot limit; a role that finds no ground after many tries is
     * passed over. A terraced step lets each lot stand on its own ground a
     * few blocks off its street's level, so houses step up and down a slope
     * instead of keeping to the street's.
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

    // Lots \\

    @Override
    public void run(SettlementPlanAsyncContainer scratch, LayoutStepStruct layoutStepStruct) {

        LayoutRandomStruct layoutRandomStruct = scratch.layoutRandomStruct;
        int radiusBlocks = scratch.layoutDraftStruct.getLayoutHandle().getRadiusBlocks();
        double frontDistance = settlementTrailBranch.resolveClearance(settlementTrailBranch.resolveStreet(scratch))
                + layoutStepStruct.getSetbackBlocks();
        double radiusSq = (double) radiusBlocks * radiusBlocks;
        RoadQueryStruct roadQueryStruct = scratch.roadQueryStruct;

        scratch.roleQueue.clear();
        queueRoles(scratch, layoutStepStruct, layoutRandomStruct);

        int queued = 0;
        int attempts = 0;

        for (int s = 0; s < scratch.streets.size() && queued < scratch.roleQueue.size(); s++) {

            RoadPathStruct roadPathStruct = scratch.streets.get(s);
            float end = roadPathStruct.getLength() - WorldSetting.SETTLEMENT_LOT_EDGE_BLOCKS;

            for (float along = WorldSetting.SETTLEMENT_LOT_EDGE_BLOCKS; along < end
                    && queued < scratch.roleQueue.size(); along += WorldSetting.SETTLEMENT_LOT_STEP_BLOCKS) {

                RoadPathUtility.sampleAlong(roadPathStruct, along, roadQueryStruct);

                double deltaX = roadQueryStruct.getCenterX() - scratch.hubX;
                double deltaZ = roadQueryStruct.getCenterZ() - scratch.hubZ;

                if (roadQueryStruct.getSpan() != RoadSpanType.GROUND || deltaX * deltaX + deltaZ * deltaZ > radiusSq)
                    continue;

                for (int side = -1; side <= 1 && queued < scratch.roleQueue.size(); side += EngineSetting.SIGN_STEP) {

                    ConstructHandle constructHandle = settlementTrailBranch.drawRole(scratch.roleQueue.get(queued),
                            scratch.layoutDraftStruct.getArchitectureHandle(), layoutRandomStruct);

                    boolean placed = constructHandle != null && layoutManager.placeLotFacing(
                            scratch.layoutDraftStruct, constructHandle, roadQueryStruct.getCenterX(),
                            roadQueryStruct.getCenterZ(), roadQueryStruct.getSurfaceY(),
                            roadQueryStruct.getHeadingX(), roadQueryStruct.getHeadingZ(), side, frontDistance,
                            layoutStepStruct.isTerrace()) != null;

                    if (placed || constructHandle == null || ++attempts >= WorldSetting.SETTLEMENT_ROLE_ATTEMPTS) {
                        queued++;
                        attempts = 0;
                    }
                }
            }
        }
    }

    private void queueRoles(
            SettlementPlanAsyncContainer scratch,
            LayoutStepStruct layoutStepStruct,
            LayoutRandomStruct layoutRandomStruct) {

        ObjectArrayList<LayoutRoleStruct> roles = layoutStepStruct.getRoles();

        for (int i = 0; i < roles.size(); i++) {

            LayoutRoleStruct layoutRoleStruct = roles.get(i);
            int count = layoutRandomStruct.nextInt(layoutRoleStruct.getCount().getMin(),
                    layoutRoleStruct.getCount().getMax());

            for (int j = 0; j < count; j++)
                scratch.roleQueue.add(layoutRoleStruct.getRole());
        }

        while (scratch.roleQueue.size() < layoutStepStruct.getMaxLots())
            scratch.roleQueue.add(layoutStepStruct.getFill());
    }
}
