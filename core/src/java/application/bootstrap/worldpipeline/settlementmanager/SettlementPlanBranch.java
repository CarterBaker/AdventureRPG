package application.bootstrap.worldpipeline.settlementmanager;

import application.bootstrap.worldpipeline.WorldSetting;
import application.bootstrap.worldpipeline.layout.LayoutDraftStruct;
import application.bootstrap.worldpipeline.layout.LayoutHandle;
import application.bootstrap.worldpipeline.layout.LayoutPart;
import application.bootstrap.worldpipeline.layout.LayoutRandomStruct;
import application.bootstrap.worldpipeline.layout.LayoutStepStruct;
import application.bootstrap.worldpipeline.layoutmanager.LayoutManager;
import application.bootstrap.worldpipeline.settlement.SettlementPlanStruct;
import application.bootstrap.worldpipeline.settlement.SettlementSiteStruct;
import application.bootstrap.worldpipeline.world.WorldHandle;
import engine.root.BranchPackage;
import it.unimi.dsi.fastutil.objects.ObjectArrayList;

class SettlementPlanBranch extends BranchPackage {

    /*
     * Async — plans one settlement from its site, on whatever thread first
     * needs it, by running its layout's steps in order, each through the
     * branch of its part, every one drawing from the site's seed, so the same
     * site always plans the same settlement. A step whose odds fall short is
     * passed over, which is how one layout grows ringed and unringed, walled
     * and open settlements alike. The hub every part gathers at is the site's
     * centre, standing on its ground or on the sea where it is flooded, and
     * the exits its streets leave by are where roads join it to its
     * neighbours.
     */

    // Internal
    private LayoutManager layoutManager;
    private SettlementPlanAsyncContainer planContainer;

    // Steps
    private SettlementStep[] part2Step;

    // Internal \\

    @Override
    protected void create() {
        this.planContainer = create(SettlementPlanAsyncContainer.class);
    }

    @Override
    protected void get() {

        // Internal
        this.layoutManager = get(LayoutManager.class);

        // Steps
        this.part2Step = new SettlementStep[LayoutPart.VALUES.length];
        this.part2Step[LayoutPart.CENTER.ordinal()] = get(SettlementCenterBranch.class);
        this.part2Step[LayoutPart.RING.ordinal()] = get(SettlementRingBranch.class);
        this.part2Step[LayoutPart.SPOKES.ordinal()] = get(SettlementSpokesBranch.class);
        this.part2Step[LayoutPart.AXIS.ordinal()] = get(SettlementAxisBranch.class);
        this.part2Step[LayoutPart.GRID.ordinal()] = get(SettlementGridBranch.class);
        this.part2Step[LayoutPart.LANES.ordinal()] = get(SettlementLanesBranch.class);
        this.part2Step[LayoutPart.APPROACH.ordinal()] = get(SettlementApproachBranch.class);
        this.part2Step[LayoutPart.WALL.ordinal()] = get(SettlementWallBranch.class);
        this.part2Step[LayoutPart.OVERPASSES.ordinal()] = get(SettlementOverpassBranch.class);
        this.part2Step[LayoutPart.LOTS.ordinal()] = get(SettlementLotsBranch.class);
        this.part2Step[LayoutPart.TRAILS.ordinal()] = get(SettlementTrailBranch.class);
        this.part2Step[LayoutPart.DUNGEON_START.ordinal()] = get(SettlementDungeonStartBranch.class);
        this.part2Step[LayoutPart.DUNGEON_PASSAGE.ordinal()] = get(SettlementDungeonPassageBranch.class);
        this.part2Step[LayoutPart.DUNGEON_GROW.ordinal()] = get(SettlementDungeonGrowBranch.class);
        this.part2Step[LayoutPart.DUNGEON_END.ordinal()] = get(SettlementDungeonEndBranch.class);
        this.part2Step[LayoutPart.DUNGEON_CAP.ordinal()] = get(SettlementDungeonCapBranch.class);
        this.part2Step[LayoutPart.DUNGEON_LOTS.ordinal()] = get(SettlementDungeonLotsBranch.class);
    }

    // Plan \\

    SettlementPlanStruct plan(WorldHandle worldHandle, SettlementSiteStruct settlementSiteStruct) {

        SettlementPlanAsyncContainer scratch = planContainer.getInstance();

        try {

            LayoutHandle layoutHandle = settlementSiteStruct.getLayoutHandle();

            begin(scratch, worldHandle, settlementSiteStruct);

            ObjectArrayList<LayoutStepStruct> steps = layoutHandle.getSteps();

            for (int i = 0; i < steps.size(); i++) {

                LayoutStepStruct layoutStepStruct = steps.get(i);

                if (layoutStepStruct.getOdds() < 1f && scratch.layoutRandomStruct.next() >= layoutStepStruct.getOdds())
                    continue;

                part2Step[layoutStepStruct.getPart().ordinal()].run(scratch, layoutStepStruct);
            }

            scratch.layoutDraftStruct.orderLots();
            return new SettlementPlanStruct(
                    settlementSiteStruct,
                    layoutManager.seal(scratch.layoutDraftStruct),
                    scratch.exitX.toDoubleArray(),
                    scratch.exitZ.toDoubleArray(),
                    scratch.exitY.toFloatArray(),
                    scratch.exitHeadingX.toDoubleArray(),
                    scratch.exitHeadingZ.toDoubleArray());
        } finally {
            scratch.reset();
        }
    }

    private void begin(
            SettlementPlanAsyncContainer scratch,
            WorldHandle worldHandle,
            SettlementSiteStruct settlementSiteStruct) {

        double hubX = settlementSiteStruct.getCenterX() + WorldSetting.BLOCK_CENTER_OFFSET;
        double hubZ = settlementSiteStruct.getCenterZ() + WorldSetting.BLOCK_CENTER_OFFSET;
        int ground = layoutManager.probeGround(worldHandle, hubX, hubZ);

        scratch.settlementSiteStruct = settlementSiteStruct;
        scratch.layoutRandomStruct = new LayoutRandomStruct(settlementSiteStruct.getSeed());
        scratch.layoutDraftStruct = new LayoutDraftStruct(
                settlementSiteStruct.resolvePlanKey(WorldSetting.SETTLEMENT_PLAN_OWN), worldHandle, hubX, hubZ,
                settlementSiteStruct.getLayoutHandle(), settlementSiteStruct.getArchitectureHandle());
        scratch.hubX = hubX;
        scratch.hubZ = hubZ;
        scratch.hubY = ground == WorldSetting.LAYOUT_GROUND_FLOODED ? WorldSetting.TERRAIN_SEA_LEVEL_BLOCKS : ground;
        scratch.anchorX = hubX;
        scratch.anchorZ = hubZ;
        scratch.anchorY = scratch.hubY;
        scratch.anchorClear = WorldSetting.SETTLEMENT_RING_MIN_RADIUS_BLOCKS;
    }
}
