package application.bootstrap.worldpipeline.settlementmanager;

import application.bootstrap.worldpipeline.layout.LayoutExitStruct;
import application.bootstrap.worldpipeline.layout.LayoutStepStruct;
import engine.root.BranchPackage;
import it.unimi.dsi.fastutil.objects.ObjectArrayList;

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

        ObjectArrayList<LayoutExitStruct> closedExits = scratch.closedExits;
        int deepest = 0;

        for (int i = 0; i < closedExits.size(); i++)
            deepest = Math.max(deepest, closedExits.get(i).getDepth());

        for (int depth = deepest; depth >= 0; depth--)
            for (int i = 0; i < closedExits.size(); i++) {

                LayoutExitStruct layoutExitStruct = closedExits.get(i);

                if (layoutExitStruct.getDepth() != depth || !layoutExitStruct.takesPieces()
                        || settlementDungeonBranch.join(scratch, layoutExitStruct, layoutStepStruct.getRole()) == null)
                    continue;

                closedExits.remove(i);
                return;
            }
    }
}
