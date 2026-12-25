package application.bootstrap.worldpipeline.settlementmanager;

import application.bootstrap.worldpipeline.WorldSetting;
import application.bootstrap.worldpipeline.construct.ConstructHandle;
import application.bootstrap.worldpipeline.construct.ConstructType;
import application.bootstrap.worldpipeline.constructmanager.ConstructManager;
import application.bootstrap.worldpipeline.layout.LayoutLotStruct;
import application.bootstrap.worldpipeline.layout.LayoutStepStruct;
import application.bootstrap.worldpipeline.layoutmanager.LayoutManager;
import engine.root.BranchPackage;

class SettlementDungeonStartBranch extends BranchPackage implements SettlementStep {

    /*
     * Async — the dungeon start part: the piece its role draws stands on the
     * ground at the site's centre, turned at random, and every exit it has
     * is opened for the growth after it.
     */

    // Internal
    private ConstructManager constructManager;
    private LayoutManager layoutManager;
    private SettlementDungeonBranch settlementDungeonBranch;

    // Internal \\

    @Override
    protected void get() {

        this.constructManager = get(ConstructManager.class);
        this.layoutManager = get(LayoutManager.class);
        this.settlementDungeonBranch = get(SettlementDungeonBranch.class);
    }

    // Start \\

    @Override
    public void run(SettlementPlanAsyncContainer scratch, LayoutStepStruct layoutStepStruct) {

        ConstructHandle constructHandle = constructManager.drawConstruct(
                ConstructType.PARTIAL, layoutStepStruct.getRole(),
                scratch.layoutDraftStruct.getArchitectureHandle(), scratch.layoutRandomStruct.next());

        if (constructHandle == null)
            return;

        LayoutLotStruct layoutLotStruct = layoutManager.placeLotAt(
                scratch.layoutDraftStruct, constructHandle,
                scratch.layoutRandomStruct.nextInt(0, WorldSetting.CONSTRUCT_QUARTER_TURN_COUNT - 1),
                scratch.settlementSiteStruct.getCenterX(), scratch.settlementSiteStruct.getCenterZ(), scratch.hubY);

        if (layoutLotStruct != null)
            settlementDungeonBranch.openExits(scratch, layoutLotStruct, 0, 1f);
    }
}
