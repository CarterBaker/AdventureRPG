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
     * Async — the lots part: lines every street laid before it with lots, in the order the streets were laid, on both
     * sides, each facing its street across its setback, within its band of distances from the hub, out to the layout's
     * radius unless it names less, and only where the street runs on the ground. Each leading role goes down the
     * streets from the start first, as many times as its count draws, or from a street drawn at random where the band
     * leaves the heart out, so a city's quarters each have their own tavern and chapel, and its fill role goes down
     * them last, up to its lot limit, so ground too tight or steep for an inn still takes a smithy or a house; a fill
     * role that finds no ground after many tries is passed over, while a leading role is tried on every street of its
     * band. A terraced step lets each lot stand on its own ground a few blocks off its street's level, so houses step
     * up and down a slope instead of keeping to the street's.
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

        int leading = queueRoles(scratch, layoutStepStruct);

        for (int role = 0; role < leading; role++)
            lineStreets(scratch, layoutStepStruct, leading, role, role + 1);

        lineStreets(scratch, layoutStepStruct, leading, leading, scratch.roleQueue.size());
    }

    private void lineStreets(
            SettlementPlanAsyncContainer scratch,
            LayoutStepStruct layoutStepStruct,
            int leading,
            int firstRole,
            int endRole) {

        LayoutRandomStruct layoutRandomStruct = scratch.layoutRandomStruct;
        double frontDistance = settlementTrailBranch.resolveClearance(settlementTrailBranch.resolveStreet(scratch))
                + layoutStepStruct.getSetbackBlocks();
        double fromSq = (double) layoutStepStruct.getFromBlocks() * layoutStepStruct.getFromBlocks();
        double toSq = (double) layoutStepStruct.getToBlocks() * layoutStepStruct.getToBlocks();
        RoadQueryStruct roadQueryStruct = scratch.roadQueryStruct;

        int queued = firstRole;
        int attempts = 0;

        int streetCount = scratch.streets.size();
        int firstStreet = layoutStepStruct.getFromBlocks() > 0 && firstRole < leading
                ? layoutRandomStruct.nextInt(0, streetCount - 1)
                : 0;

        for (int s = 0; s < streetCount && queued < endRole; s++) {

            RoadPathStruct roadPathStruct = scratch.streets.get((firstStreet + s) % streetCount);
            float end = roadPathStruct.getLength() - WorldSetting.SETTLEMENT_LOT_EDGE_BLOCKS;

            for (float along = WorldSetting.SETTLEMENT_LOT_EDGE_BLOCKS; along < end
                    && queued < endRole; along += WorldSetting.SETTLEMENT_LOT_STEP_BLOCKS) {

                RoadPathUtility.sampleAlong(roadPathStruct, along, roadQueryStruct);

                double deltaX = roadQueryStruct.getCenterX() - scratch.hubX;
                double deltaZ = roadQueryStruct.getCenterZ() - scratch.hubZ;
                double distanceSq = deltaX * deltaX + deltaZ * deltaZ;

                if (roadQueryStruct.getSpan() != RoadSpanType.GROUND || distanceSq < fromSq || distanceSq > toSq)
                    continue;

                for (int side = -1; side <= 1 && queued < endRole; side += EngineSetting.SIGN_STEP) {

                    ConstructHandle constructHandle = settlementTrailBranch.drawRole(scratch.roleQueue.get(queued),
                            scratch.layoutDraftStruct.getArchitectureHandle(), layoutRandomStruct);

                    boolean placed = constructHandle != null && layoutManager.placeLotFacing(
                            scratch.layoutDraftStruct, constructHandle, roadQueryStruct.getCenterX(),
                            roadQueryStruct.getCenterZ(), roadQueryStruct.getSurfaceY(),
                            roadQueryStruct.getHeadingX(), roadQueryStruct.getHeadingZ(), side, frontDistance,
                            layoutStepStruct.isTerrace()) != null;

                    if (placed || constructHandle == null
                            || firstRole >= leading && ++attempts >= WorldSetting.SETTLEMENT_ROLE_ATTEMPTS) {
                        queued++;
                        attempts = 0;
                    }
                }
            }
        }
    }

    int queueRoles(SettlementPlanAsyncContainer scratch, LayoutStepStruct layoutStepStruct) {

        ObjectArrayList<LayoutRoleStruct> roles = layoutStepStruct.getRoles();

        scratch.roleQueue.clear();

        for (int i = 0; i < roles.size(); i++) {

            LayoutRoleStruct layoutRoleStruct = roles.get(i);
            int count = scratch.layoutRandomStruct.nextInt(layoutRoleStruct.getCount().getMin(),
                    layoutRoleStruct.getCount().getMax());

            for (int j = 0; j < count; j++)
                scratch.roleQueue.add(layoutRoleStruct.getRole());
        }

        int leading = scratch.roleQueue.size();

        while (scratch.roleQueue.size() < layoutStepStruct.getMaxLots())
            scratch.roleQueue.add(layoutStepStruct.getFill());

        return leading;
    }
}
