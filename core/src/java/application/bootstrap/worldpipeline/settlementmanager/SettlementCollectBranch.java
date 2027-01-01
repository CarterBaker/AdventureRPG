package application.bootstrap.worldpipeline.settlementmanager;

import application.bootstrap.worldpipeline.WorldSetting;
import application.bootstrap.worldpipeline.layout.LayoutPlanStruct;
import application.bootstrap.worldpipeline.settlement.SettlementPlanStruct;
import application.bootstrap.worldpipeline.settlement.SettlementSiteStruct;
import application.bootstrap.worldpipeline.util.WorldWrapUtility;
import application.bootstrap.worldpipeline.world.FrameTransformStruct;
import application.bootstrap.worldpipeline.world.WorldHandle;
import engine.root.BranchPackage;
import engine.root.EngineSetting;
import engine.util.mathematics.extras.Coordinate2Long;
import it.unimi.dsi.fastutil.objects.ObjectArrayList;

class SettlementCollectBranch extends BranchPackage {

    /*
     * Async — gathers every settlement and every road between settlements that reaches a stretch of the world, from
     * the cells around it. A cell's site is settled first and planned only when it stands near enough to reach the
     * stretch, and a road only when both its ends stand and the straight run between them, widened by how far a road
     * may wander, comes near enough. Roads come before settlements, so a settlement's walls and buildings stand over
     * the roads leading in, and each in the fixed order of its wrapped cell, so every caller lays and sees overlapping
     * layouts alike. On a globe the cells are walked in the stretch's own face frame and folded onto the cells they
     * truly are, and every centre and bound is carried between frames before it is measured. Whoever asks only which
     * town a point stands in is spared the roads.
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

    // Collect \\

    void collect(
            WorldHandle worldHandle,
            double minX,
            double minZ,
            double maxX,
            double maxZ,
            ObjectArrayList<LayoutPlanStruct> out) {
        collect(worldHandle, minX, minZ, maxX, maxZ, true, out);
    }

    private void collect(
            WorldHandle worldHandle,
            double minX,
            double minZ,
            double maxX,
            double maxZ,
            boolean withRoads,
            ObjectArrayList<LayoutPlanStruct> out) {

        out.clear();

        int countX = settlementCacheBranch.resolveCellCountX(worldHandle);
        int countZ = settlementCacheBranch.resolveCellCountZ(worldHandle);

        if (countX <= 0 || countZ <= 0)
            return;

        SettlementCollectAsyncContainer scratch = collectContainer.getInstance();

        try {
            if (withRoads)
                collectLinks(scratch, worldHandle, minX, minZ, maxX, maxZ, countX);

            collectSettlements(scratch, worldHandle, minX, minZ, maxX, maxZ, countX, countZ);
            out.addAll(scratch.orderedLayouts);
        } finally {
            scratch.reset();
        }
    }

    ObjectArrayList<LayoutPlanStruct> collectAround(WorldHandle worldHandle, double x, double z, double margin) {

        SettlementCollectAsyncContainer scratch = collectContainer.getInstance();
        ObjectArrayList<LayoutPlanStruct> layouts = scratch.layouts;

        collect(worldHandle, x - margin, z - margin, x + margin, z + margin, layouts);

        return layouts;
    }

    ObjectArrayList<LayoutPlanStruct> collectTownsAt(WorldHandle worldHandle, double x, double z) {

        SettlementCollectAsyncContainer scratch = collectContainer.getInstance();
        ObjectArrayList<LayoutPlanStruct> layouts = scratch.layouts;

        collect(worldHandle, x, z, x, z, false, layouts);

        return layouts;
    }

    // Links \\

    private void collectLinks(
            SettlementCollectAsyncContainer scratch,
            WorldHandle worldHandle,
            double minX,
            double minZ,
            double maxX,
            double maxZ,
            int countX) {

        int cellSize = WorldSetting.SETTLEMENT_CELL_SIZE_BLOCKS;
        int window = WorldSetting.SETTLEMENT_LINK_WINDOW_CELLS;
        int firstX = (int) Math.floorDiv((long) Math.floor(minX), cellSize) - window;
        int lastX = (int) Math.floorDiv((long) Math.floor(maxX), cellSize) + 1;
        int firstZ = (int) Math.floorDiv((long) Math.floor(minZ), cellSize) - window;
        int lastZ = (int) Math.floorDiv((long) Math.floor(maxZ), cellSize) + 1;
        boolean globe = worldHandle.isGlobe();
        int sides = globe ? WorldSetting.SETTLEMENT_LINK_SIDES : WorldSetting.SETTLEMENT_LINK_DIRECTIONS;

        for (int cellZ = firstZ; cellZ <= lastZ; cellZ++) {

            long from = settlementCacheBranch.canonicalizeCell(worldHandle, firstX, cellZ, scratch.globeFrameStruct);
            int fromTurns = scratch.globeFrameStruct.getTurns();

            for (int cellX = firstX; cellX <= lastX; cellX++) {

                scratch.neighbourCells[WorldSetting.SETTLEMENT_LINK_EAST] = settlementCacheBranch.canonicalizeCell(
                        worldHandle, cellX + 1, cellZ, scratch.globeFrameStruct);
                scratch.neighbourTurns[WorldSetting.SETTLEMENT_LINK_EAST] = scratch.globeFrameStruct.getTurns();
                scratch.neighbourCells[WorldSetting.SETTLEMENT_LINK_SOUTH] = settlementCacheBranch.canonicalizeCell(
                        worldHandle, cellX, cellZ + 1, scratch.globeFrameStruct);
                scratch.neighbourTurns[WorldSetting.SETTLEMENT_LINK_SOUTH] = scratch.globeFrameStruct.getTurns();

                for (int direction = 0; direction < WorldSetting.SETTLEMENT_LINK_DIRECTIONS; direction++) {

                    long to = scratch.neighbourCells[direction];
                    int fromSide = (direction + fromTurns) & EngineSetting.QUARTER_TURN_MASK;
                    int toSide = (direction + EngineSetting.HALF_TURN_QUARTERS + scratch.neighbourTurns[direction])
                            & EngineSetting.QUARTER_TURN_MASK;

                    boolean fromOwns = !globe || from < to;
                    long owner = fromOwns ? from : to;
                    long other = fromOwns ? to : from;
                    int side = globe ? (fromOwns ? fromSide : toSide) : direction;
                    int ownerX = Coordinate2Long.unpackX(owner);
                    int ownerZ = Coordinate2Long.unpackY(owner);
                    int otherX = Coordinate2Long.unpackX(other);
                    int otherZ = Coordinate2Long.unpackY(other);

                    if (!linkMayReach(scratch, worldHandle, ownerX, ownerZ, otherX, otherZ, minX, minZ, maxX, maxZ))
                        continue;

                    LayoutPlanStruct layoutPlanStruct = globe
                            ? settlementCacheBranch.getGlobeLink(worldHandle, ownerX, ownerZ, side, otherX, otherZ)
                            : settlementCacheBranch.getLink(worldHandle, ownerX, ownerZ, side);

                    if (layoutPlanStruct != null
                            && reaches(scratch, worldHandle, layoutPlanStruct, minX, minZ, maxX, maxZ))
                        putOrdered(scratch, ((long) ownerZ * countX + ownerX) * sides + side, layoutPlanStruct);
                }

                from = scratch.neighbourCells[WorldSetting.SETTLEMENT_LINK_EAST];
                fromTurns = scratch.neighbourTurns[WorldSetting.SETTLEMENT_LINK_EAST];
            }
        }
    }

    private boolean linkMayReach(
            SettlementCollectAsyncContainer scratch,
            WorldHandle worldHandle,
            int fromCellX,
            int fromCellZ,
            int toCellX,
            int toCellZ,
            double minX,
            double minZ,
            double maxX,
            double maxZ) {

        SettlementSiteStruct fromSettlementSiteStruct = settlementCacheBranch.getSite(worldHandle, fromCellX,
                fromCellZ);

        if (fromSettlementSiteStruct == null)
            return false;

        SettlementSiteStruct toSettlementSiteStruct = settlementCacheBranch.getSite(worldHandle, toCellX, toCellZ);

        if (toSettlementSiteStruct == null)
            return false;

        double centerX = (minX + maxX) * EngineSetting.HALF_DOUBLE;
        double centerZ = (minZ + maxZ) * EngineSetting.HALF_DOUBLE;
        FrameTransformStruct frameTransformStruct = scratch.frameTransformStruct;

        frameTransformStruct.setFrames(worldHandle, fromSettlementSiteStruct.getCenterX(),
                fromSettlementSiteStruct.getCenterZ(), centerX, centerZ);

        double fromX = frameTransformStruct.mapX(fromSettlementSiteStruct.getCenterX(),
                fromSettlementSiteStruct.getCenterZ());
        double fromZ = frameTransformStruct.mapZ(fromSettlementSiteStruct.getCenterX(),
                fromSettlementSiteStruct.getCenterZ());

        frameTransformStruct.setFrames(worldHandle, toSettlementSiteStruct.getCenterX(),
                toSettlementSiteStruct.getCenterZ(), fromX, fromZ);

        double toX = frameTransformStruct.mapX(toSettlementSiteStruct.getCenterX(),
                toSettlementSiteStruct.getCenterZ());
        double toZ = frameTransformStruct.mapZ(toSettlementSiteStruct.getCenterX(),
                toSettlementSiteStruct.getCenterZ());
        double reach = WorldSetting.SETTLEMENT_LINK_REACH_BLOCKS;

        return Math.max(fromX, toX) + reach >= minX && Math.min(fromX, toX) - reach <= maxX
                && Math.max(fromZ, toZ) + reach >= minZ && Math.min(fromZ, toZ) - reach <= maxZ;
    }

    // Settlements \\

    private void collectSettlements(
            SettlementCollectAsyncContainer scratch,
            WorldHandle worldHandle,
            double minX,
            double minZ,
            double maxX,
            double maxZ,
            int countX,
            int countZ) {

        int cellSize = WorldSetting.SETTLEMENT_CELL_SIZE_BLOCKS;
        int reach = WorldSetting.SETTLEMENT_MAX_REACH_BLOCKS;
        int firstX = (int) Math.floorDiv((long) Math.floor(minX) - reach, cellSize);
        int lastX = (int) Math.floorDiv((long) Math.floor(maxX) + reach, cellSize);
        int firstZ = (int) Math.floorDiv((long) Math.floor(minZ) - reach, cellSize);
        int lastZ = (int) Math.floorDiv((long) Math.floor(maxZ) + reach, cellSize);
        int sides = worldHandle.isGlobe() ? WorldSetting.SETTLEMENT_LINK_SIDES
                : WorldSetting.SETTLEMENT_LINK_DIRECTIONS;
        long settlementOrder = (long) countX * countZ * sides;

        for (int cellZ = firstZ; cellZ <= lastZ; cellZ++) {
            for (int cellX = firstX; cellX <= lastX; cellX++) {

                long cell = settlementCacheBranch.canonicalizeCell(worldHandle, cellX, cellZ, scratch.globeFrameStruct);
                int wrappedX = Coordinate2Long.unpackX(cell);
                int wrappedZ = Coordinate2Long.unpackY(cell);
                SettlementSiteStruct settlementSiteStruct = settlementCacheBranch.getSite(worldHandle, wrappedX,
                        wrappedZ);

                if (settlementSiteStruct == null
                        || !siteMayReach(scratch, worldHandle, settlementSiteStruct, minX, minZ, maxX, maxZ))
                    continue;

                SettlementPlanStruct settlementPlanStruct = settlementCacheBranch.getPlan(worldHandle, wrappedX,
                        wrappedZ);

                if (settlementPlanStruct != null
                        && reaches(scratch, worldHandle, settlementPlanStruct.getLayout(), minX, minZ, maxX, maxZ))
                    putOrdered(scratch, settlementOrder + (long) wrappedZ * countX + wrappedX,
                            settlementPlanStruct.getLayout());
            }
        }
    }

    private boolean siteMayReach(
            SettlementCollectAsyncContainer scratch,
            WorldHandle worldHandle,
            SettlementSiteStruct settlementSiteStruct,
            double minX,
            double minZ,
            double maxX,
            double maxZ) {

        double reach = settlementSiteStruct.getLayoutHandle().getReachBlocks();
        FrameTransformStruct frameTransformStruct = scratch.frameTransformStruct;

        frameTransformStruct.setFrames(
                worldHandle, settlementSiteStruct.getCenterX(), settlementSiteStruct.getCenterZ(), (minX + maxX)
                * EngineSetting.HALF_DOUBLE, (minZ + maxZ) * EngineSetting.HALF_DOUBLE);

        double centerX = frameTransformStruct.mapX(settlementSiteStruct.getCenterX(),
                settlementSiteStruct.getCenterZ());
        double centerZ = frameTransformStruct.mapZ(settlementSiteStruct.getCenterX(),
                settlementSiteStruct.getCenterZ());

        return centerX + reach >= minX && centerX - reach <= maxX
                && centerZ + reach >= minZ && centerZ - reach <= maxZ;
    }

    private boolean reaches(
            SettlementCollectAsyncContainer scratch,
            WorldHandle worldHandle,
            LayoutPlanStruct layoutPlanStruct,
            double minX,
            double minZ,
            double maxX,
            double maxZ) {

        if (!worldHandle.isGlobe()) {

            double rectMinX = WorldWrapUtility.unwrapBlockX(worldHandle, minX, layoutPlanStruct.getReferenceX());
            double rectMinZ = WorldWrapUtility.unwrapBlockZ(worldHandle, minZ, layoutPlanStruct.getReferenceZ());

            return layoutPlanStruct.overlaps(rectMinX, rectMinZ, rectMinX + (maxX - minX), rectMinZ + (maxZ - minZ));
        }

        FrameTransformStruct frameTransformStruct = scratch.frameTransformStruct;

        frameTransformStruct.setFrames(
                worldHandle, (minX + maxX) * EngineSetting.HALF_DOUBLE, (minZ + maxZ) * EngineSetting.HALF_DOUBLE,
                layoutPlanStruct.getReferenceX(), layoutPlanStruct.getReferenceZ());

        double cornerAX = frameTransformStruct.mapX(minX, minZ);
        double cornerAZ = frameTransformStruct.mapZ(minX, minZ);
        double cornerBX = frameTransformStruct.mapX(maxX, maxZ);
        double cornerBZ = frameTransformStruct.mapZ(maxX, maxZ);

        return layoutPlanStruct.overlaps(
                Math.min(cornerAX, cornerBX), Math.min(cornerAZ, cornerBZ),
                Math.max(cornerAX, cornerBX), Math.max(cornerAZ, cornerBZ));
    }

    // Order \\

    private void putOrdered(SettlementCollectAsyncContainer scratch, long order, LayoutPlanStruct layoutPlanStruct) {

        int low = 0;
        int high = scratch.orders.size();

        while (low < high) {

            int middle = (low + high) >>> 1;

            if (scratch.orders.getLong(middle) < order)
                low = middle + 1;
            else
                high = middle;
        }

        if (low < scratch.orders.size() && scratch.orders.getLong(low) == order) {
            scratch.orderedLayouts.set(low, layoutPlanStruct);
            return;
        }

        scratch.orders.add(low, order);
        scratch.orderedLayouts.add(low, layoutPlanStruct);
    }
}
