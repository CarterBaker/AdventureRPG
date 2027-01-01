package application.bootstrap.worldpipeline.settlementmanager;

import application.bootstrap.worldpipeline.WorldSetting;
import application.bootstrap.worldpipeline.layout.LayoutPlanStruct;
import application.bootstrap.worldpipeline.settlement.SettlementPlanStruct;
import application.bootstrap.worldpipeline.world.WorldHandle;
import engine.root.BranchPackage;
import engine.root.EngineSetting;
import engine.util.mathematics.extras.Coordinate2Long;

class SettlementTravelBranch extends BranchPackage {

    /*
     * Async — leads from town to town along the roads between them, each town known by its settlement cell and each way
     * out of it by the side of the cell it leaves by, a quarter turn apart from east toward south, in the axes of the
     * cell's own cube face. findNextTown() says which town a road leads to on a side, from the two sites alone and so
     * without planning either; getTown() and getRoad() plan what they are asked for. findNearestTown() plans the first
     * town it comes to, walking the cells in rings about one; with none near it goes on in strides that double, as
     * across a sea, so that a far town costs few more looks than a near one. A road is owned by one of its two towns,
     * as SettlementCacheBranch keeps it, whichever of them it is asked from.
     */

    // Internal
    private SettlementCacheBranch settlementCacheBranch;
    private SettlementCollectAsyncContainer collectContainer;

    // Internal \\

    @Override
    protected void create() {
        this.collectContainer = create(SettlementCollectAsyncContainer.class);
    }

    @Override
    protected void get() {
        this.settlementCacheBranch = get(SettlementCacheBranch.class);
    }

    // Towns \\

    LayoutPlanStruct getTown(WorldHandle worldHandle, long cell) {

        SettlementPlanStruct settlementPlanStruct = settlementCacheBranch.getPlan(
                worldHandle, Coordinate2Long.unpackX(cell), Coordinate2Long.unpackY(cell));

        return settlementPlanStruct != null ? settlementPlanStruct.getLayout() : null;
    }

    long findNextTown(WorldHandle worldHandle, long cell, int side) {

        SettlementCollectAsyncContainer scratch = collectContainer.getInstance();
        long next = stepAcross(scratch, worldHandle, cell, side);
        boolean owning = owns(worldHandle, cell, next, side);
        long owner = owning ? cell : next;
        long other = owning ? next : cell;

        return next != cell && settlementCacheBranch.isLinked(
                worldHandle, Coordinate2Long.unpackX(owner), Coordinate2Long.unpackY(owner),
                resolveOwnerSide(scratch, worldHandle, owning, side), Coordinate2Long.unpackX(other),
                Coordinate2Long.unpackY(other))
                ? next : WorldSetting.SETTLEMENT_CELL_NONE;
    }

    LayoutPlanStruct findNearestTown(WorldHandle worldHandle, long cell) {

        int reach = worldHandle.isGlobe()
                ? settlementCacheBranch.resolveCellsPerFace(worldHandle)
                : WorldSetting.SETTLEMENT_NEAREST_REACH_CELLS;
        int firstRing = 0;

        for (int stride = 1; stride <= reach; stride += stride) {

            for (int ring = firstRing; ring <= WorldSetting.SETTLEMENT_NEAREST_RINGS
                    && ring * stride <= reach; ring++) {

                LayoutPlanStruct layoutPlanStruct = findTownInRing(worldHandle, cell, ring, stride);

                if (layoutPlanStruct != null)
                    return layoutPlanStruct;
            }

            firstRing = WorldSetting.SETTLEMENT_NEAREST_OUTER_RING;
        }

        return null;
    }

    private LayoutPlanStruct findTownInRing(WorldHandle worldHandle, long cell, int ring, int stride) {

        SettlementCollectAsyncContainer scratch = collectContainer.getInstance();

        for (int offsetZ = -ring; offsetZ <= ring; offsetZ++) {

            int step = Math.abs(offsetZ) == ring ? 1 : Math.max(1, ring + ring);

            for (int offsetX = -ring; offsetX <= ring; offsetX += step) {

                LayoutPlanStruct layoutPlanStruct = getTown(worldHandle, settlementCacheBranch.canonicalizeCell(
                        worldHandle,
                        Coordinate2Long.unpackX(cell) + offsetX * stride,
                        Coordinate2Long.unpackY(cell) + offsetZ * stride,
                        scratch.globeFrameStruct));

                if (layoutPlanStruct != null)
                    return layoutPlanStruct;
            }
        }

        return null;
    }

    // Roads \\

    LayoutPlanStruct getRoad(WorldHandle worldHandle, long cell, int side) {

        SettlementCollectAsyncContainer scratch = collectContainer.getInstance();
        long next = stepAcross(scratch, worldHandle, cell, side);
        boolean owning = owns(worldHandle, cell, next, side);
        long owner = owning ? cell : next;
        long other = owning ? next : cell;
        int ownerSide = resolveOwnerSide(scratch, worldHandle, owning, side);
        int ownerX = Coordinate2Long.unpackX(owner);
        int ownerZ = Coordinate2Long.unpackY(owner);

        return worldHandle.isGlobe()
                ? settlementCacheBranch.getGlobeLink(worldHandle, ownerX, ownerZ, ownerSide,
                        Coordinate2Long.unpackX(other), Coordinate2Long.unpackY(other))
                : settlementCacheBranch.getLink(worldHandle, ownerX, ownerZ, ownerSide);
    }

    // Utility \\

    private long stepAcross(
            SettlementCollectAsyncContainer scratch,
            WorldHandle worldHandle,
            long cell,
            int side) {

        int ahead = (side & EngineSetting.HALF_TURN_QUARTERS) == 0 ? 1 : -1;
        boolean alongX = (side & 1) == WorldSetting.SETTLEMENT_LINK_EAST;

        return settlementCacheBranch.canonicalizeCell(
                worldHandle,
                Coordinate2Long.unpackX(cell) + (alongX ? ahead : 0),
                Coordinate2Long.unpackY(cell) + (alongX ? 0 : ahead),
                scratch.globeFrameStruct);
    }

    private static boolean owns(WorldHandle worldHandle, long cell, long next, int side) {
        return worldHandle.isGlobe() ? cell < next : side < WorldSetting.SETTLEMENT_LINK_DIRECTIONS;
    }

    private static int resolveOwnerSide(
            SettlementCollectAsyncContainer scratch,
            WorldHandle worldHandle,
            boolean owning,
            int side) {
        return owning ? side : (side + EngineSetting.HALF_TURN_QUARTERS + scratch.globeFrameStruct.getTurns())
                & EngineSetting.QUARTER_TURN_MASK;
    }
}
