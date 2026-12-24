package application.bootstrap.worldpipeline.settlementmanager;

import application.bootstrap.worldpipeline.layout.LayoutStepStruct;
import engine.root.BranchPackage;

class SettlementDungeonCapBranch extends BranchPackage implements SettlementStep {

    /*
     * Async — the dungeon cap part: the piece its role draws, a wall or
     * collapsed passage, joins at every closed exit, so no doorway opens onto
     * nothing.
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

        for (int i = 0; i < scratch.closedLots.size(); i++)
            settlementDungeonBranch.join(scratch, scratch.closedLots.get(i), scratch.closedConnectors.getInt(i),
                    layoutStepStruct.getRole());
    }
}
