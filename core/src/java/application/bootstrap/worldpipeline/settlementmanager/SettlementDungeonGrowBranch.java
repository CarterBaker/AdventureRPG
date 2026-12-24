package application.bootstrap.worldpipeline.settlementmanager;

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

        int target = scratch.layoutRandomStruct.nextInt(layoutStepStruct.getCount().getMin(),
                layoutStepStruct.getCount().getMax());

        for (int placed = 0; placed < target && !scratch.openLots.isEmpty(); ) {

            int index = scratch.layoutRandomStruct.nextInt(0, scratch.openLots.size() - 1);
            LayoutLotStruct layoutLotStruct = scratch.openLots.get(index);
            int connector = scratch.openConnectors.getInt(index);
            int depth = scratch.openDepths.getInt(index);

            settlementDungeonBranch.removeOpen(scratch, index);

            LayoutLotStruct joinedLayoutLotStruct = settlementDungeonBranch.join(
                    scratch, layoutLotStruct, connector, layoutStepStruct.getFill());

            if (joinedLayoutLotStruct == null) {
                settlementDungeonBranch.addClosed(scratch, layoutLotStruct, connector, depth);
                continue;
            }

            settlementDungeonBranch.openExits(scratch, joinedLayoutLotStruct, depth + 1, layoutStepStruct.getChance());
            placed++;
        }

        settlementDungeonBranch.closeOpen(scratch);
    }
}
