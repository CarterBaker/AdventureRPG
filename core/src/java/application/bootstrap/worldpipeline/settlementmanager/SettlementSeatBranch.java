package application.bootstrap.worldpipeline.settlementmanager;

import application.bootstrap.kingdompipeline.kingdommanager.KingdomManager;
import application.bootstrap.worldpipeline.WorldSetting;
import application.bootstrap.worldpipeline.layoutmanager.LayoutManager;
import application.bootstrap.worldpipeline.place.PlaceHeartStruct;
import application.bootstrap.worldpipeline.placemanager.PlaceManager;
import application.bootstrap.worldpipeline.settlement.SettlementSeatMapStruct;
import application.bootstrap.worldpipeline.settlement.SettlementSiteStruct;
import application.bootstrap.worldpipeline.util.GlobeUtility;
import application.bootstrap.worldpipeline.util.WorldWrapUtility;
import application.bootstrap.worldpipeline.world.WorldHandle;
import application.bootstrap.worldpipeline.world.WorldPlacementKind;
import application.bootstrap.worldpipeline.world.WorldPlacementStruct;
import application.bootstrap.worldpipeline.worldmanager.WorldManager;
import engine.root.BranchPackage;
import engine.root.EngineSetting;
import engine.util.mathematics.extras.Coordinate2Long;

class SettlementSeatBranch extends BranchPackage {

    /*
     * Async — finds the one settlement every province of a globe is ruled from. A settlement placed by hand whose
     * layout is a seat comes first; otherwise the cells about the province's heart are tried in growing rings until the
     * ground of one, still inside the province, bears a seat its people build. A province a kingdom can rise from asks
     * for a seat of power, and takes a lesser one only where no ground bears that. A province too wet or steep for any,
     * or that nobody can live in, has none. Each province is settled once and kept until the world changes.
     */

    // Internal
    private WorldManager worldManager;
    private LayoutManager layoutManager;
    private PlaceManager placeManager;
    private KingdomManager kingdomManager;
    private SettlementSiteBranch settlementSiteBranch;
    private SettlementCacheBranch settlementCacheBranch;

    // Seats
    private volatile SettlementSeatMapStruct settlementSeatMapStruct;

    // Internal \\

    @Override
    protected void get() {

        this.worldManager = get(WorldManager.class);
        this.layoutManager = get(LayoutManager.class);
        this.placeManager = get(PlaceManager.class);
        this.kingdomManager = get(KingdomManager.class);
        this.settlementSiteBranch = get(SettlementSiteBranch.class);
        this.settlementCacheBranch = get(SettlementCacheBranch.class);
    }

    // Seat \\

    SettlementSiteStruct resolveSeat(WorldHandle worldHandle, int cellX, int cellZ) {

        if (!worldHandle.isGlobe())
            return null;

        long provinceID = placeManager.resolveProvince(
                worldHandle, toCellCenter(cellX), toCellCenter(cellZ)).getPlaceID();

        if (getSeatCell(worldHandle, provinceID) != Coordinate2Long.pack(cellX, cellZ))
            return null;

        SettlementSiteStruct settlementSiteStruct = kingdomManager.isSeatOfPower(worldHandle, provinceID)
                ? settlementSiteBranch.resolveNaturalSite(
                        worldHandle, cellX, cellZ, WorldSetting.SETTLEMENT_SEAT_OF_POWER)
                : null;

        return settlementSiteStruct != null
                ? settlementSiteStruct
                : settlementSiteBranch.resolveNaturalSite(
                        worldHandle, cellX, cellZ, WorldSetting.SETTLEMENT_SEAT_ANY);
    }

    long getSeatCell(WorldHandle worldHandle, long provinceID) {

        SettlementSeatMapStruct settlementSeatMapStruct = acquireSeatMap(worldHandle);
        long seatCell = settlementSeatMapStruct.getSeatCell(provinceID);

        if (seatCell != WorldSetting.SETTLEMENT_SEAT_UNSETTLED)
            return seatCell;

        seatCell = findPlacedSeat(worldHandle, provinceID);

        if (seatCell == WorldSetting.SETTLEMENT_CELL_NONE)
            seatCell = findNaturalSeat(worldHandle, provinceID);

        settlementSeatMapStruct.setSeatCell(provinceID, seatCell);

        return seatCell;
    }

    private SettlementSeatMapStruct acquireSeatMap(WorldHandle worldHandle) {

        SettlementSeatMapStruct settlementSeatMapStruct = this.settlementSeatMapStruct;
        long revision = settlementCacheBranch.resolveRevision();

        if (settlementSeatMapStruct != null && settlementSeatMapStruct.isOf(worldHandle, revision))
            return settlementSeatMapStruct;

        settlementSeatMapStruct = new SettlementSeatMapStruct(
                worldHandle, revision, placeManager.countProvincesPerFace(worldHandle));
        this.settlementSeatMapStruct = settlementSeatMapStruct;

        return settlementSeatMapStruct;
    }

    private double toCellCenter(int cell) {
        return (cell + EngineSetting.HALF_DOUBLE) * WorldSetting.SETTLEMENT_CELL_SIZE_BLOCKS;
    }

    // Placed \\

    private long findPlacedSeat(WorldHandle worldHandle, long provinceID) {

        WorldPlacementStruct[] placements = worldManager.getPlacements(worldHandle);

        for (int i = 0; i < placements.length; i++) {

            WorldPlacementStruct worldPlacementStruct = placements[i];

            if (worldPlacementStruct.getKind() != WorldPlacementKind.SETTLEMENT
                    || !layoutManager.hasLayout(worldPlacementStruct.getName())
                    || layoutManager.getLayoutHandleFromLayoutName(worldPlacementStruct.getName())
                            .getSeat() < WorldSetting.SETTLEMENT_SEAT_ANY)
                continue;

            long centerX = WorldWrapUtility.wrapBlockX(worldHandle, worldPlacementStruct.getWorldX());
            long centerZ = WorldWrapUtility.wrapBlockZ(worldHandle, worldPlacementStruct.getWorldZ());

            if (placeManager.resolveProvince(worldHandle, centerX, centerZ).getPlaceID() == provinceID)
                return Coordinate2Long.pack(
                        settlementSiteBranch.resolveCell(centerX), settlementSiteBranch.resolveCell(centerZ));
        }

        return WorldSetting.SETTLEMENT_CELL_NONE;
    }

    // Natural \\

    private long findNaturalSeat(WorldHandle worldHandle, long provinceID) {

        PlaceHeartStruct placeHeartStruct = new PlaceHeartStruct();

        placeManager.locateProvinceHeart(worldHandle, provinceID, placeHeartStruct);

        if (!worldHandle.hasNaturalSettlements() || placeHeartStruct.getBiome().hasOceanWater())
            return WorldSetting.SETTLEMENT_CELL_NONE;

        long seatCell = kingdomManager.isSeatOfPower(worldHandle, provinceID)
                ? searchRings(worldHandle, provinceID, placeHeartStruct, WorldSetting.SETTLEMENT_SEAT_OF_POWER)
                : WorldSetting.SETTLEMENT_CELL_NONE;

        return seatCell == WorldSetting.SETTLEMENT_CELL_NONE
                ? searchRings(worldHandle, provinceID, placeHeartStruct, WorldSetting.SETTLEMENT_SEAT_ANY)
                : seatCell;
    }

    private long searchRings(
            WorldHandle worldHandle,
            long provinceID,
            PlaceHeartStruct placeHeartStruct,
            int leastSeat) {

        int heartCellX = settlementSiteBranch.resolveCell((long) placeHeartStruct.getBlockX());
        int heartCellZ = settlementSiteBranch.resolveCell((long) placeHeartStruct.getBlockZ());

        for (int ring = 0; ring <= WorldSetting.SETTLEMENT_SEAT_RINGS; ring++)
            for (int offsetZ = -ring; offsetZ <= ring; offsetZ++)
                for (int offsetX = -ring; offsetX <= ring; offsetX += Math.abs(offsetZ) == ring ? 1 : ring + ring)
                    if (bearsSeat(
                            worldHandle, provinceID, heartCellX, heartCellX + offsetX, heartCellZ + offsetZ, leastSeat))
                        return Coordinate2Long.pack(heartCellX + offsetX, heartCellZ + offsetZ);

        return WorldSetting.SETTLEMENT_CELL_NONE;
    }

    private boolean bearsSeat(
            WorldHandle worldHandle,
            long provinceID,
            int heartCellX,
            int cellX,
            int cellZ,
            int leastSeat) {

        int cellsPerFace = settlementCacheBranch.resolveCellsPerFace(worldHandle);
        long faceCellX = cellX
                - GlobeUtility.faceOriginX(GlobeUtility.faceOf((long) heartCellX, cellsPerFace), cellsPerFace);

        return faceCellX >= 0 && faceCellX < cellsPerFace && cellZ >= 0 && cellZ < cellsPerFace
                && settlementSiteBranch.findPlacedSettlement(worldHandle, cellX, cellZ) == null
                && placeManager.resolveProvince(
                        worldHandle, toCellCenter(cellX), toCellCenter(cellZ)).getPlaceID() == provinceID
                && settlementSiteBranch.resolveNaturalSite(worldHandle, cellX, cellZ, leastSeat) != null;
    }
}
