package application.bootstrap.worldpipeline.settlementmanager;

import application.bootstrap.worldpipeline.layout.LayoutStepStruct;
import engine.root.BranchPackage;

class SettlementDungeonEndBranch extends BranchPackage implements SettlementStep {

    /*
     * Async — the dungeon end part: the piece its role draws, a boss room or
     * treasure vault, joins at the deepest closed exit that takes it, the
     * exit it fills no longer closed.
     */

    // Internal
    private SettlementDungeonBranch settlementDungeonBranch;

    // Internal \\

    @Override
    protected void get() {
        this.settlementDungeonBranch = get(SettlementDungeonBranch.class);
    }

    // End \\

    @Override
    public void run(SettlementPlanAsyncContainer scratch, LayoutStepStruct layoutStepStruct) {

        settlementDungeonBranch.closeOpen(scratch);

        int deepest = 0;

        for (int i = 0; i < scratch.closedDepths.size(); i++)
            deepest = Math.max(deepest, scratch.closedDepths.getInt(i));

        for (int depth = deepest; depth >= 0; depth--)
            for (int i = 0; i < scratch.closedLots.size(); i++) {

                if (scratch.closedDepths.getInt(i) != depth || settlementDungeonBranch.join(
                        scratch, scratch.closedLots.get(i), scratch.closedConnectors.getInt(i),
                        layoutStepStruct.getRole()) == null)
                    continue;

                scratch.closedLots.remove(i);
                scratch.closedConnectors.removeInt(i);
                scratch.closedDepths.removeInt(i);
                return;
            }
    }
}
