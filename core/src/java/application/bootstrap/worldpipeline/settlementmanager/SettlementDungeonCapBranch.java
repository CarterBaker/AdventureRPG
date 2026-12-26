package application.bootstrap.worldpipeline.settlementmanager;

import application.bootstrap.worldpipeline.layout.LayoutStepStruct;
import engine.root.BranchPackage;

class SettlementDungeonCapBranch extends BranchPackage implements SettlementStep {

    /*
     * Async — the dungeon cap part: the piece its role draws, a wall or
     * collapsed passage, joins at every doorway still closed, so none opens
     * onto nothing.
     */

    // Internal
    private SettlementDungeonBranch settlementDungeonBranch;

    // Internal \\

    @Override
    protected void get() {
        this.settlementDungeonBranch = get(SettlementDungeonBranch.class);
    }

    // Cap \\

    @Override
    public void run(SettlementPlanAsyncContainer scratch, LayoutStepStruct layoutStepStruct) {

        settlementDungeonBranch.closeOpen(scratch);

        for (int i = 0; i < scratch.closedExits.size(); i++)
            if (scratch.closedExits.get(i).isDoorway())
                settlementDungeonBranch.join(scratch, scratch.closedExits.get(i), layoutStepStruct.getRole());
    }
}
