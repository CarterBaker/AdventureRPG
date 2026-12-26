package application.bootstrap.worldpipeline.settlementmanager;

import application.bootstrap.worldpipeline.layout.LayoutExitStruct;
import application.bootstrap.worldpipeline.layout.LayoutLotStruct;
import application.bootstrap.worldpipeline.layout.LayoutStepStruct;
import engine.root.BranchPackage;

class SettlementDungeonGrowBranch extends BranchPackage implements SettlementStep {

    /*
     * Async — the dungeon growth part: follows open exits drawn at random,
     * joining on a piece drawn for its fill role at each, until as many have
     * joined as its count draws or no exit is open. A joined piece opens its
     * own exits at its chance; an exit no piece fits is closed, and every
     * exit still open when growth ends is closed too.
     */

    // Internal
    private SettlementDungeonBranch settlementDungeonBranch;

    // Internal \\

    @Override
    protected void get() {
        this.settlementDungeonBranch = get(SettlementDungeonBranch.class);
    }

    // Growth \\

    @Override
    public void run(SettlementPlanAsyncContainer scratch, LayoutStepStruct layoutStepStruct) {

        settlementDungeonBranch.openClosed(scratch);

        int target = scratch.layoutRandomStruct.nextInt(layoutStepStruct.getCount().getMin(),
                layoutStepStruct.getCount().getMax());

        for (int placed = 0; placed < target; ) {

            LayoutExitStruct layoutExitStruct = settlementDungeonBranch.takeJoinable(scratch);

            if (layoutExitStruct == null)
                break;

            LayoutLotStruct layoutLotStruct = settlementDungeonBranch.join(
                    scratch, layoutExitStruct, layoutStepStruct.getFill());

            if (layoutLotStruct == null) {
                scratch.closedExits.add(layoutExitStruct);
                continue;
            }

            settlementDungeonBranch.openExits(
                    scratch, layoutLotStruct, layoutExitStruct.getDepth() + 1, layoutStepStruct.getChance());
            placed++;
        }

        settlementDungeonBranch.closeOpen(scratch);
    }
}
