package application.bootstrap.worldpipeline.settlementmanager;

import application.bootstrap.worldpipeline.WorldSetting;
import application.bootstrap.worldpipeline.biomemanager.BiomeManager;
import application.bootstrap.worldpipeline.constructmanager.ConstructManager;
import application.bootstrap.worldpipeline.layout.LayoutPlanStruct;
import application.bootstrap.worldpipeline.settlement.SettlementPlanStruct;
import application.bootstrap.worldpipeline.settlement.SettlementSiteStruct;
import application.bootstrap.worldpipeline.util.BiomeFieldUtility;
import application.bootstrap.worldpipeline.util.GlobeUtility;
import application.bootstrap.worldpipeline.world.GlobeFrameStruct;
import application.bootstrap.worldpipeline.world.WorldHandle;
import application.bootstrap.worldpipeline.worldmanager.WorldManager;
import engine.root.BranchPackage;
import engine.root.EngineSetting;
import engine.util.mathematics.extras.Coordinate2Long;
import it.unimi.dsi.fastutil.longs.Long2ObjectLinkedOpenHashMap;

class SettlementCacheBranch extends BranchPackage {

    /*
     * Async — every settlement cell settled so far, the least recently used
     * let go once the cache is full, so a site, a plan or a road is worked
     * out once however many chunks, macros and map tiles ask for it. The
     * work itself runs outside the lock, on whatever thread first asks;
     * when two threads race to the same answer the first one stored wins,
     * and both are the same since every answer is a pure function of the
     * world. A change to hand placements, to any biome or to any settlement
     * type raises the revision, so every cell settled before it is settled
     * again. A globe's cells are whole cells of each cube face in canonical
     * coordinates; a cell counted past a face's edge is folded onto the cell
     * it truly is, and the road between two cells is owned by the one of lower
     * key, kept on the side its neighbour lies to in its own face's axes.
     */

    // Internal
    private WorldManager worldManager;
    private BiomeManager biomeManager;
    private SettlementManager settlementManager;
    private ConstructManager constructManager;
    private SettlementSiteBranch settlementSiteBranch;
    private SettlementPlanBranch settlementPlanBranch;
    private SettlementLinkBranch settlementLinkBranch;

    // Cells
    private Long2ObjectLinkedOpenHashMap<SettlementCellStruct> cellKey2Cell;

    // Internal \\

    @Override
    protected void create() {
        this.cellKey2Cell = new Long2ObjectLinkedOpenHashMap<>();
    }

    @Override
    protected void get() {

        this.worldManager = get(WorldManager.class);
        this.biomeManager = get(BiomeManager.class);
        this.settlementManager = get(SettlementManager.class);
        this.constructManager = get(ConstructManager.class);
        this.settlementSiteBranch = get(SettlementSiteBranch.class);
        this.settlementPlanBranch = get(SettlementPlanBranch.class);
        this.settlementLinkBranch = get(SettlementLinkBranch.class);
    }

    // Site \\

    SettlementSiteStruct getSite(WorldHandle worldHandle, int cellX, int cellZ) {
        return acquireCell(worldHandle, cellX, cellZ).getSite();
    }

    // Plan \\

    SettlementPlanStruct getPlan(WorldHandle worldHandle, int cellX, int cellZ) {

        SettlementCellStruct settlementCellStruct = acquireCell(worldHandle, cellX, cellZ);

        if (settlementCellStruct.getSite() == null)
            return null;

        synchronized (cellKey2Cell) {
            if (settlementCellStruct.isPlanned())
                return settlementCellStruct.getPlan();
        }

        SettlementPlanStruct settlementPlanStruct = settlementPlanBranch.plan(worldHandle,
                settlementCellStruct.getSite());

        synchronized (cellKey2Cell) {

            if (!settlementCellStruct.isPlanned())
                settlementCellStruct.setPlan(settlementPlanStruct);

            return settlementCellStruct.getPlan();
        }
    }

    // Links \\

    LayoutPlanStruct getLink(WorldHandle worldHandle, int cellX, int cellZ, int direction) {

        SettlementCellStruct settlementCellStruct = acquireCell(worldHandle, cellX, cellZ);

        synchronized (cellKey2Cell) {
            if (settlementCellStruct.isLinkResolved(direction))
                return settlementCellStruct.getLink(direction);
        }

        LayoutPlanStruct layoutPlanStruct = planLink(worldHandle, settlementCellStruct, cellX, cellZ, direction);

        synchronized (cellKey2Cell) {

            if (!settlementCellStruct.isLinkResolved(direction))
                settlementCellStruct.setLink(direction, layoutPlanStruct);

            return settlementCellStruct.getLink(direction);
        }
    }

    LayoutPlanStruct getGlobeLink(WorldHandle worldHandle, int ownerX, int ownerZ, int side, int otherX, int otherZ) {

        SettlementCellStruct settlementCellStruct = acquireCell(worldHandle, ownerX, ownerZ);

        synchronized (cellKey2Cell) {
            if (settlementCellStruct.isLinkResolved(side))
                return settlementCellStruct.getLink(side);
        }

        long seed = BiomeFieldUtility.hashCell(
                worldHandle.getSeed() ^ WorldSetting.SETTLEMENT_LINK_SALT,
                ownerX * WorldSetting.SETTLEMENT_LINK_SIDES + side, ownerZ);
        LayoutPlanStruct layoutPlanStruct = settlementCellStruct.getSite() == null
                || getSite(worldHandle, otherX, otherZ) == null
                || BiomeFieldUtility.hash01(seed) >= WorldSetting.SETTLEMENT_LINK_CHANCE
                ? null
                : settlementLinkBranch.plan(
                        worldHandle,
                        getPlan(worldHandle, ownerX, ownerZ),
                        getPlan(worldHandle, otherX, otherZ),
                        seed);

        synchronized (cellKey2Cell) {

            if (!settlementCellStruct.isLinkResolved(side))
                settlementCellStruct.setLink(side, layoutPlanStruct);

            return settlementCellStruct.getLink(side);
        }
    }

    private LayoutPlanStruct planLink(
            WorldHandle worldHandle,
            SettlementCellStruct settlementCellStruct,
            int cellX,
            int cellZ,
            int direction) {

        int neighbourX = wrapCellX(worldHandle, cellX + (direction == WorldSetting.SETTLEMENT_LINK_EAST ? 1 : 0));
        int neighbourZ = wrapCellZ(worldHandle, cellZ + (direction == WorldSetting.SETTLEMENT_LINK_SOUTH ? 1 : 0));
        long seed = BiomeFieldUtility.hashCell(
                worldHandle.getSeed() ^ WorldSetting.SETTLEMENT_LINK_SALT,
                cellX * WorldSetting.SETTLEMENT_LINK_DIRECTIONS + direction, cellZ);

        if (settlementCellStruct.getSite() == null
                || getSite(worldHandle, neighbourX, neighbourZ) == null
                || BiomeFieldUtility.hash01(seed) >= WorldSetting.SETTLEMENT_LINK_CHANCE)
            return null;

        return settlementLinkBranch.plan(
                worldHandle,
                getPlan(worldHandle, cellX, cellZ),
                getPlan(worldHandle, neighbourX, neighbourZ),
                seed);
    }

    // Cells \\

    private SettlementCellStruct acquireCell(WorldHandle worldHandle, int cellX, int cellZ) {

        long key = Coordinate2Long.pack(cellX, cellZ);
        long revision = resolveRevision();

        synchronized (cellKey2Cell) {

            SettlementCellStruct settlementCellStruct = cellKey2Cell.getAndMoveToLast(key);

            if (isCurrent(settlementCellStruct, worldHandle, revision))
                return settlementCellStruct;
        }

        SettlementCellStruct settledSettlementCellStruct = new SettlementCellStruct(
                worldHandle, revision, settlementSiteBranch.resolveSite(worldHandle, cellX, cellZ));

        synchronized (cellKey2Cell) {

            SettlementCellStruct settlementCellStruct = cellKey2Cell.get(key);

            if (isCurrent(settlementCellStruct, worldHandle, revision))
                return settlementCellStruct;

            cellKey2Cell.putAndMoveToLast(key, settledSettlementCellStruct);

            while (cellKey2Cell.size() > WorldSetting.SETTLEMENT_CACHE_CAPACITY)
                cellKey2Cell.removeFirst();

            return settledSettlementCellStruct;
        }
    }

    private boolean isCurrent(SettlementCellStruct settlementCellStruct, WorldHandle worldHandle, long revision) {
        return settlementCellStruct != null && settlementCellStruct.getWorldHandle() == worldHandle
                && settlementCellStruct.getRevision() == revision;
    }

    private long resolveRevision() {
        return Coordinate2Long.pack(
                worldManager.getGenerationRevision() + settlementManager.getRevision() + constructManager.getRevision(),
                biomeManager.getRevision());
    }

    // Wrap \\

    long canonicalizeCell(WorldHandle worldHandle, int cellX, int cellZ, GlobeFrameStruct globeFrameStruct) {

        if (!worldHandle.isGlobe()) {
            globeFrameStruct.setFold(0, 0.0, 0.0, 0);
            return Coordinate2Long.pack(wrapCellX(worldHandle, cellX), wrapCellZ(worldHandle, cellZ));
        }

        int span = resolveCellsPerFace(worldHandle);
        int face = GlobeUtility.faceOf(cellX, span);

        GlobeUtility.foldPoint(
                span, face,
                EngineSetting.HALVES_PER_WHOLE_DOUBLE * (cellX - GlobeUtility.faceOriginX(face, span)) + 1.0 - span,
                EngineSetting.HALVES_PER_WHOLE_DOUBLE * cellZ + 1.0 - span,
                0.0, 0.0, 0, globeFrameStruct);

        return Coordinate2Long.pack(
                (int) GlobeUtility.faceOriginX(globeFrameStruct.getFace(), span)
                        + (int) Math.round((globeFrameStruct.getFoldA() - 1.0 + span) * EngineSetting.HALF_DOUBLE),
                (int) Math.round((globeFrameStruct.getFoldB() - 1.0 + span) * EngineSetting.HALF_DOUBLE));
    }

    int resolveCellsPerFace(WorldHandle worldHandle) {
        return GlobeUtility.getFaceBlocks(worldHandle) / WorldSetting.SETTLEMENT_CELL_SIZE_BLOCKS;
    }

    int wrapCellX(WorldHandle worldHandle, int cellX) {
        return Math.floorMod(cellX, resolveCellCountX(worldHandle));
    }

    int wrapCellZ(WorldHandle worldHandle, int cellZ) {
        return Math.floorMod(cellZ, resolveCellCountZ(worldHandle));
    }

    int resolveCellCountX(WorldHandle worldHandle) {

        if (worldHandle.isGlobe())
            return resolveCellsPerFace(worldHandle) * WorldSetting.GLOBE_FACE_STRIDE_SPANS
                    * WorldSetting.GLOBE_FACE_COUNT;

        return worldHandle.getWorldScale().x / WorldSetting.SETTLEMENT_CELL_SIZE_BLOCKS;
    }

    int resolveCellCountZ(WorldHandle worldHandle) {

        if (worldHandle.isGlobe())
            return resolveCellsPerFace(worldHandle);

        return worldHandle.getWorldScale().y / WorldSetting.SETTLEMENT_CELL_SIZE_BLOCKS;
    }
}
