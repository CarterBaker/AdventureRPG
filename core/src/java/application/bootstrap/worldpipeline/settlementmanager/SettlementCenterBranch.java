package application.bootstrap.worldpipeline.settlementmanager;

import application.bootstrap.worldpipeline.WorldSetting;
import application.bootstrap.worldpipeline.construct.ConstructHandle;
import application.bootstrap.worldpipeline.layout.LayoutDraftStruct;
import application.bootstrap.worldpipeline.layout.LayoutLotStruct;
import application.bootstrap.worldpipeline.layout.LayoutSite;
import application.bootstrap.worldpipeline.layout.LayoutStepStruct;
import application.bootstrap.worldpipeline.layoutmanager.LayoutManager;
import engine.root.BranchPackage;
import engine.root.EngineSetting;

class SettlementCenterBranch extends BranchPackage implements SettlementStep {

    /*
     * Async — the centre part: places the construct its role draws, a keep,
     * castle, well or the like, turned at random, at the spot its site rule
     * picks among a ring of spots around the hub, out to a share of the
     * layout's radius. The middle rule keeps it on the hub; high ground takes
     * the highest dry spot; a hillside the dry spot nearest halfway between
     * the hub's height and the highest; the waterside the nearest dry spot
     * with water a few blocks off; the edge the outermost dry spot most level
     * with the hub. A spot whose construct will not stand falls back to the
     * hub. Where it stands becomes the plan's anchor, with how far its
     * construct reaches past a street's clearance, held within the ring's
     * bounds, so a ring or approach laid after it keeps clear of it.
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

    // Centre \\

    @Override
    public void run(SettlementPlanAsyncContainer scratch, LayoutStepStruct layoutStepStruct) {

        LayoutDraftStruct layoutDraftStruct = scratch.layoutDraftStruct;
        ConstructHandle constructHandle =
                settlementTrailBranch.drawRole(layoutStepStruct.getRole(),
                        scratch.layoutDraftStruct.getArchitectureHandle(), scratch.layoutRandomStruct);
        int quarterTurns = scratch.layoutRandomStruct.nextInt(0, WorldSetting.CONSTRUCT_QUARTER_TURN_COUNT - 1);

        scratch.anchorX = scratch.hubX;
        scratch.anchorZ = scratch.hubZ;
        scratch.anchorY = scratch.hubY;
        scratch.anchorClear = WorldSetting.SETTLEMENT_RING_MIN_RADIUS_BLOCKS;

        if (layoutStepStruct.getSite() != LayoutSite.MIDDLE)
            pickSpot(scratch, layoutStepStruct.getSite());

        if (constructHandle == null)
            return;

        LayoutLotStruct layoutLotStruct = placeAtAnchor(layoutDraftStruct, scratch, constructHandle, quarterTurns);

        if (layoutLotStruct == null && (scratch.anchorX != scratch.hubX || scratch.anchorZ != scratch.hubZ)) {

            scratch.anchorX = scratch.hubX;
            scratch.anchorZ = scratch.hubZ;
            scratch.anchorY = scratch.hubY;
            layoutLotStruct = placeAtAnchor(layoutDraftStruct, scratch, constructHandle, quarterTurns);
        }

        if (layoutLotStruct == null)
            return;

        double reachX = Math.max(Math.abs(layoutLotStruct.getMinX() - scratch.anchorX),
                Math.abs(layoutLotStruct.getMaxX() - scratch.anchorX));
        double reachZ = Math.max(Math.abs(layoutLotStruct.getMinZ() - scratch.anchorZ),
                Math.abs(layoutLotStruct.getMaxZ() - scratch.anchorZ));
        double clear = Math.sqrt(reachX * reachX + reachZ * reachZ)
                + settlementTrailBranch.resolveClearance(settlementTrailBranch.resolveStreet(scratch));

        scratch.anchored = true;
        scratch.anchorClear = Math.min(WorldSetting.SETTLEMENT_RING_MAX_RADIUS_BLOCKS,
                Math.max(WorldSetting.SETTLEMENT_RING_MIN_RADIUS_BLOCKS, clear));
    }

    private LayoutLotStruct placeAtAnchor(
            LayoutDraftStruct layoutDraftStruct,
            SettlementPlanAsyncContainer scratch,
            ConstructHandle constructHandle,
            int quarterTurns) {
        return layoutManager.placeLotAt(
                layoutDraftStruct, constructHandle, quarterTurns,
                (long) Math.floor(scratch.anchorX), (long) Math.floor(scratch.anchorZ), scratch.anchorY);
    }

    // Site \\

    private void pickSpot(SettlementPlanAsyncContainer scratch, LayoutSite layoutSite) {

        double[] spots = scratch.siteSpots;
        int radiusBlocks = scratch.layoutDraftStruct.getLayoutHandle().getRadiusBlocks();
        float highest = -Float.MAX_VALUE;

        for (int ring = 0; ring < WorldSetting.SETTLEMENT_SITE_RINGS; ring++) {

            double distance = radiusBlocks * WorldSetting.LAYOUT_CENTER_SITE_MAX_FRACTION
                    * (ring + 1) / WorldSetting.SETTLEMENT_SITE_RINGS;

            for (int angle = 0; angle < WorldSetting.SETTLEMENT_SITE_ANGLES; angle++) {

                double turn = EngineSetting.FULL_TURN_RADIANS_DOUBLE * angle / WorldSetting.SETTLEMENT_SITE_ANGLES;
                int spot = (ring * WorldSetting.SETTLEMENT_SITE_ANGLES + angle)
                        * WorldSetting.SETTLEMENT_SITE_SPOT_FIELDS;
                double x = scratch.hubX + Math.cos(turn) * distance;
                double z = scratch.hubZ + Math.sin(turn) * distance;
                int ground = layoutManager.probeGround(scratch.layoutDraftStruct.getWorldHandle(), x, z);

                spots[spot + WorldSetting.SETTLEMENT_SITE_FIELD_X] = x;
                spots[spot + WorldSetting.SETTLEMENT_SITE_FIELD_Z] = z;
                spots[spot + WorldSetting.SETTLEMENT_SITE_FIELD_GROUND] = ground;
                spots[spot + WorldSetting.SETTLEMENT_SITE_FIELD_DISTANCE] = distance;

                if (ground != WorldSetting.LAYOUT_GROUND_FLOODED)
                    highest = Math.max(highest, ground);
            }
        }

        double bestScore = -Double.MAX_VALUE;

        for (int i = 0; i < WorldSetting.SETTLEMENT_SITE_SPOT_COUNT; i++) {

            int spot = i * WorldSetting.SETTLEMENT_SITE_SPOT_FIELDS;
            float ground = (float) spots[spot + WorldSetting.SETTLEMENT_SITE_FIELD_GROUND];

            if (ground == WorldSetting.LAYOUT_GROUND_FLOODED)
                continue;

            double score = scoreSpot(scratch, layoutSite, spots, spot, ground, highest);

            if (score <= bestScore)
                continue;

            bestScore = score;
            scratch.anchorX = spots[spot + WorldSetting.SETTLEMENT_SITE_FIELD_X];
            scratch.anchorZ = spots[spot + WorldSetting.SETTLEMENT_SITE_FIELD_Z];
            scratch.anchorY = ground;
        }
    }

    private double scoreSpot(
            SettlementPlanAsyncContainer scratch,
            LayoutSite layoutSite,
            double[] spots,
            int spot,
            float ground,
            float highest) {

        double distance = spots[spot + WorldSetting.SETTLEMENT_SITE_FIELD_DISTANCE];

        return switch (layoutSite) {
            case HIGH_GROUND -> ground;
            case HILLSIDE -> -Math.abs(ground - (scratch.hubY + highest) * EngineSetting.HALF_DOUBLE);
            case WATERSIDE -> nearsWater(scratch, spots[spot + WorldSetting.SETTLEMENT_SITE_FIELD_X],
                    spots[spot + WorldSetting.SETTLEMENT_SITE_FIELD_Z]) ? -distance : -Double.MAX_VALUE;
            case EDGE -> distance * WorldSetting.SETTLEMENT_SITE_EDGE_DISTANCE_WEIGHT
                    - Math.abs(ground - scratch.hubY);
            default -> -distance;
        };
    }

    private boolean nearsWater(SettlementPlanAsyncContainer scratch, double x, double z) {

        double reach = WorldSetting.SETTLEMENT_SITE_WATER_REACH_BLOCKS;

        for (int turn = 0; turn < WorldSetting.CONSTRUCT_QUARTER_TURN_COUNT; turn++)
            if (layoutManager.probeGround(scratch.layoutDraftStruct.getWorldHandle(),
                    x + WorldSetting.CONSTRUCT_DRAWING_TURN_STEP_X[turn] * reach,
                    z + WorldSetting.CONSTRUCT_DRAWING_TURN_STEP_Z[turn] * reach)
                    == WorldSetting.LAYOUT_GROUND_FLOODED)
                return true;

        return false;
    }
}
