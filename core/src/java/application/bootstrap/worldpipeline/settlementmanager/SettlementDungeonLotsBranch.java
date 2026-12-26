package application.bootstrap.worldpipeline.settlementmanager;

import application.bootstrap.worldpipeline.WorldSetting;
import application.bootstrap.worldpipeline.construct.ConstructHandle;
import application.bootstrap.worldpipeline.layout.LayoutRandomStruct;
import application.bootstrap.worldpipeline.layout.LayoutStepStruct;
import application.bootstrap.worldpipeline.layoutmanager.LayoutManager;
import application.bootstrap.worldpipeline.passage.PassageStandStruct;
import application.bootstrap.worldpipeline.util.ConstructPlacementUtility;
import engine.root.BranchPackage;
import engine.root.EngineSetting;
import it.unimi.dsi.fastutil.objects.ObjectArrayList;

class SettlementDungeonLotsBranch extends BranchPackage implements SettlementStep {

    /*
     * Async — the dungeon lots part: stands constructs in the places the dungeon's passages leave for them, those of
     * the one kind the step names, met in a drawn order. Each place is used at the part's chance and takes what its
     * leading roles still ask for before its fill role, its front turned the way the place looks out, until the lot
     * limit is met.
     */

    // Internal
    private LayoutManager layoutManager;
    private SettlementTrailBranch settlementTrailBranch;
    private SettlementLotsBranch settlementLotsBranch;

    // Internal \\

    @Override
    protected void get() {

        this.layoutManager = get(LayoutManager.class);
        this.settlementTrailBranch = get(SettlementTrailBranch.class);
        this.settlementLotsBranch = get(SettlementLotsBranch.class);
    }

    // Lots \\

    @Override
    public void run(SettlementPlanAsyncContainer scratch, LayoutStepStruct layoutStepStruct) {

        LayoutRandomStruct layoutRandomStruct = scratch.layoutRandomStruct;
        ObjectArrayList<PassageStandStruct> stands = scratch.stands;
        int queued = 0;

        settlementLotsBranch.queueRoles(scratch, layoutStepStruct);

        for (int i = 0; i < stands.size() && queued < scratch.roleQueue.size(); i++) {

            int drawn = layoutRandomStruct.nextInt(i, stands.size() - 1);
            PassageStandStruct passageStandStruct = stands.get(drawn);

            stands.set(drawn, stands.get(i));
            stands.set(i, passageStandStruct);

            if (passageStandStruct.getKind() == layoutStepStruct.getStand()
                    && layoutRandomStruct.next() < layoutStepStruct.getChance()
                    && stand(scratch, scratch.roleQueue.get(queued), passageStandStruct))
                queued++;
        }
    }

    private boolean stand(SettlementPlanAsyncContainer scratch, String role, PassageStandStruct passageStandStruct) {

        for (int attempt = 0; attempt < WorldSetting.DUNGEON_PIECE_ATTEMPTS; attempt++) {

            ConstructHandle constructHandle = settlementTrailBranch.drawRole(
                    role, scratch.layoutDraftStruct.getArchitectureHandle(), scratch.layoutRandomStruct);

            if (constructHandle == null)
                return false;

            int quarterTurns = ConstructPlacementUtility.resolveQuarterTurns(constructHandle.getFront(),
                    passageStandStruct.getHeadingX(), passageStandStruct.getHeadingZ());
            int middleX = Math.floorDiv(ConstructPlacementUtility.resolveTurnedMinX(constructHandle, quarterTurns)
                    + ConstructPlacementUtility.resolveTurnedMaxX(constructHandle, quarterTurns),
                    EngineSetting.HALVES_PER_WHOLE);
            int middleZ = Math.floorDiv(ConstructPlacementUtility.resolveTurnedMinZ(constructHandle, quarterTurns)
                    + ConstructPlacementUtility.resolveTurnedMaxZ(constructHandle, quarterTurns),
                    EngineSetting.HALVES_PER_WHOLE);

            if (layoutManager.placeLotBuried(scratch.layoutDraftStruct, constructHandle, quarterTurns,
                    (long) Math.floor(passageStandStruct.getX()) - middleX,
                    (long) Math.floor(passageStandStruct.getZ()) - middleZ,
                    passageStandStruct.getFloorY()) != null)
                return true;
        }

        return false;
    }
}
