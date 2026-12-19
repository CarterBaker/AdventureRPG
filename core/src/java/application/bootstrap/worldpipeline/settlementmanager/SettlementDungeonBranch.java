package application.bootstrap.worldpipeline.settlementmanager;

import application.bootstrap.worldpipeline.WorldSetting;
import application.bootstrap.worldpipeline.construct.ConstructConnectorRole;
import application.bootstrap.worldpipeline.construct.ConstructConnectorStruct;
import application.bootstrap.worldpipeline.construct.ConstructHandle;
import application.bootstrap.worldpipeline.construct.ConstructJoinStruct;
import application.bootstrap.worldpipeline.construct.ConstructType;
import application.bootstrap.worldpipeline.constructmanager.ConstructManager;
import application.bootstrap.worldpipeline.layout.LayoutDraftStruct;
import application.bootstrap.worldpipeline.layout.LayoutDungeonStruct;
import application.bootstrap.worldpipeline.layout.LayoutLotStruct;
import application.bootstrap.worldpipeline.layout.LayoutRandomStruct;
import application.bootstrap.worldpipeline.layoutmanager.LayoutManager;
import application.bootstrap.worldpipeline.settlement.SettlementPlanStruct;
import application.bootstrap.worldpipeline.settlement.SettlementSiteStruct;
import application.bootstrap.worldpipeline.util.ConstructPlacementUtility;
import application.bootstrap.worldpipeline.world.WorldHandle;
import engine.root.BranchPackage;

class SettlementDungeonBranch extends BranchPackage {

    /*
     * Async — plans one dungeon from its site, as a modular level generator
     * snaps a kit's pieces together. Its start piece stands on the ground at
     * the site's centre, turned at random. Every exit it opens is followed
     * or closed: a piece's first exit always followed, each further one at
     * the layout's branch chance. An exit followed at random joins on a
     * piece drawn for the layout's fill role, through one of its entrances
     * cut for the same socket, turned so the two doorways face each other;
     * a piece that would leave the layout's radius or meet another piece is
     * drawn again a few times before the exit is closed. Growth ends with the
     * layout's piece count or once no exit is open; the end piece is then
     * joined at the deepest closed exit that takes it, and the cap piece at
     * every other. The pieces are built in the site's architecture and the
     * dungeon has no exits of its own, so no road reaches it. Every draw
     * comes from the site's seed, so the same site always plans the same
     * dungeon.
     */

    // Internal
    private ConstructManager constructManager;
    private LayoutManager layoutManager;
    private SettlementDungeonAsyncContainer dungeonContainer;

    // Base \\

    @Override
    protected void create() {
        this.dungeonContainer = create(SettlementDungeonAsyncContainer.class);
    }

    @Override
    protected void get() {
        this.constructManager = get(ConstructManager.class);
        this.layoutManager = get(LayoutManager.class);
    }

    // Plan \\

    SettlementPlanStruct plan(WorldHandle worldHandle, SettlementSiteStruct site) {

        SettlementDungeonAsyncContainer scratch = dungeonContainer.getInstance();

        try {

            LayoutDungeonStruct dungeon = site.getLayoutHandle().getDungeon();
            LayoutRandomStruct random = new LayoutRandomStruct(site.getSeed());
            LayoutDraftStruct draft = new LayoutDraftStruct(
                    worldHandle,
                    site.getCenterX() + WorldSetting.BLOCK_CENTER_OFFSET,
                    site.getCenterZ() + WorldSetting.BLOCK_CENTER_OFFSET,
                    site.getLayoutHandle(),
                    site.getArchitectureHandle());

            if (placeStart(draft, scratch, site, dungeon, random)) {
                grow(draft, scratch, site, dungeon, random);
                close(draft, scratch, site, dungeon, random);
            }

            return new SettlementPlanStruct(
                    site, layoutManager.seal(draft),
                    new double[0], new double[0], new float[0], new double[0], new double[0]);
        } finally {
            scratch.reset();
        }
    }

    // Start \\

    // The start piece stood on the ground at the centre, its exits opened; false when it cannot stand
    private boolean placeStart(
            LayoutDraftStruct draft,
            SettlementDungeonAsyncContainer scratch,
            SettlementSiteStruct site,
            LayoutDungeonStruct dungeon,
            LayoutRandomStruct random) {

        ConstructHandle start = constructManager.drawConstruct(
                ConstructType.PARTIAL, dungeon.getStartRole(), random.next());

        if (start == null)
            return false;

        int ground = layoutManager.probeGround(draft.getWorldHandle(), draft.getReferenceX(), draft.getReferenceZ());
        LayoutLotStruct lot = layoutManager.placeLotAt(
                draft, start, random.nextInt(0, WorldSetting.CONSTRUCT_QUARTER_TURN_COUNT - 1),
                site.getCenterX(), site.getCenterZ(),
                ground == WorldSetting.LAYOUT_GROUND_FLOODED ? WorldSetting.TERRAIN_SEA_LEVEL_BLOCKS : ground);

        if (lot == null)
            return false;

        openExits(scratch, lot, 0, dungeon, random);

        return true;
    }

    // Growth \\

    // Pieces joined onto open exits picked at random until the dungeon holds its count or none is open
    private void grow(
            LayoutDraftStruct draft,
            SettlementDungeonAsyncContainer scratch,
            SettlementSiteStruct site,
            LayoutDungeonStruct dungeon,
            LayoutRandomStruct random) {

        int target = random.nextInt(dungeon.getPieces().getMin(), dungeon.getPieces().getMax());

        for (int placed = 0; placed < target && !scratch.openLots.isEmpty(); ) {

            int index = random.nextInt(0, scratch.openLots.size() - 1);
            LayoutLotStruct lot = scratch.openLots.get(index);
            int connector = scratch.openConnectors.getInt(index);
            int depth = scratch.openDepths.getInt(index);

            removeOpen(scratch, index);

            LayoutLotStruct joined = join(draft, scratch, site, lot, connector, dungeon.getPieceRole(), random);

            if (joined == null) {
                addClosed(scratch, lot, connector, depth);
                continue;
            }

            openExits(scratch, joined, depth + 1, dungeon, random);
            placed++;
        }

        for (int i = 0; i < scratch.openLots.size(); i++)
            addClosed(scratch, scratch.openLots.get(i), scratch.openConnectors.getInt(i), scratch.openDepths.getInt(i));

        scratch.openLots.clear();
        scratch.openConnectors.clear();
        scratch.openDepths.clear();
    }

    // A piece's exits, its first followed and each further one at the branch chance, the rest closed
    private void openExits(
            SettlementDungeonAsyncContainer scratch,
            LayoutLotStruct lot,
            int depth,
            LayoutDungeonStruct dungeon,
            LayoutRandomStruct random) {

        ConstructConnectorStruct[] connectors = lot.getConstructHandle().getConnectors();
        boolean first = true;

        for (int i = 0; i < connectors.length; i++) {

            if (connectors[i].getRole() != ConstructConnectorRole.EXIT)
                continue;

            if (first || random.next() < dungeon.getBranchChance()) {
                scratch.openLots.add(lot);
                scratch.openConnectors.add(i);
                scratch.openDepths.add(depth);
            } else
                addClosed(scratch, lot, i, depth);

            first = false;
        }
    }

    // Closing \\

    // The end piece at the deepest closed exit that takes one, then the cap piece at every other
    private void close(
            LayoutDraftStruct draft,
            SettlementDungeonAsyncContainer scratch,
            SettlementSiteStruct site,
            LayoutDungeonStruct dungeon,
            LayoutRandomStruct random) {

        if (dungeon.hasEnd())
            placeEnd(draft, scratch, site, dungeon, random);

        if (!dungeon.hasCap())
            return;

        for (int i = 0; i < scratch.closedLots.size(); i++)
            join(draft, scratch, site, scratch.closedLots.get(i), scratch.closedConnectors.getInt(i),
                    dungeon.getCapRole(), random);
    }

    // The end piece joined at the deepest closed exit that takes it, that exit then left uncapped
    private void placeEnd(
            LayoutDraftStruct draft,
            SettlementDungeonAsyncContainer scratch,
            SettlementSiteStruct site,
            LayoutDungeonStruct dungeon,
            LayoutRandomStruct random) {

        int deepest = 0;

        for (int i = 0; i < scratch.closedDepths.size(); i++)
            deepest = Math.max(deepest, scratch.closedDepths.getInt(i));

        for (int depth = deepest; depth >= 0; depth--)
            for (int i = 0; i < scratch.closedLots.size(); i++) {

                if (scratch.closedDepths.getInt(i) != depth
                        || join(draft, scratch, site, scratch.closedLots.get(i), scratch.closedConnectors.getInt(i),
                                dungeon.getEndRole(), random) == null)
                    continue;

                scratch.closedLots.remove(i);
                scratch.closedConnectors.removeInt(i);
                scratch.closedDepths.removeInt(i);
                return;
            }
    }

    // Joining \\

    // A piece drawn for a role joined onto an exit through an entrance cut for its socket, drawn again a few times
    // while it would leave the radius or meet another piece; null when none joins
    private LayoutLotStruct join(
            LayoutDraftStruct draft,
            SettlementDungeonAsyncContainer scratch,
            SettlementSiteStruct site,
            LayoutLotStruct lot,
            int connector,
            String role,
            LayoutRandomStruct random) {

        ConstructConnectorStruct exit = lot.getConstructHandle().getConnectors()[connector];
        ConstructJoinStruct join = scratch.join;

        for (int attempt = 0; attempt < WorldSetting.DUNGEON_PIECE_ATTEMPTS; attempt++) {

            ConstructHandle piece = constructManager.drawConstruct(ConstructType.PARTIAL, role, random.next());

            if (piece == null)
                return null;

            ConstructConnectorStruct[] connectors = piece.getConnectors();

            if (connectors.length == 0)
                continue;

            int first = random.nextInt(0, connectors.length - 1);

            for (int k = 0; k < connectors.length; k++) {

                ConstructConnectorStruct entrance = connectors[(first + k) % connectors.length];

                if (!exit.joins(entrance))
                    continue;

                ConstructPlacementUtility.resolveJoin(
                        lot.getPlanX(), lot.getAnchorY(), lot.getPlanZ(), lot.getQuarterTurns(),
                        exit, entrance, join);

                if (!withinRadius(site, piece, join))
                    continue;

                LayoutLotStruct joined = layoutManager.placeLotJoined(
                        draft, piece, join.getQuarterTurns(), join.getX(), join.getY(), join.getZ());

                if (joined != null)
                    return joined;
            }
        }

        return null;
    }

    // True when a joined piece's turned footprint stays inside the square the layout's radius spans about its centre
    private boolean withinRadius(SettlementSiteStruct site, ConstructHandle piece, ConstructJoinStruct join) {

        int radius = site.getLayoutHandle().getRadiusBlocks();
        int turns = join.getQuarterTurns();

        return join.getX() + ConstructPlacementUtility.resolveTurnedMinX(piece, turns) >= site.getCenterX() - radius
                && join.getX() + ConstructPlacementUtility.resolveTurnedMaxX(piece, turns) < site.getCenterX() + radius
                && join.getZ() + ConstructPlacementUtility.resolveTurnedMinZ(piece, turns) >= site.getCenterZ() - radius
                && join.getZ() + ConstructPlacementUtility.resolveTurnedMaxZ(piece, turns) < site.getCenterZ() + radius;
    }

    // Exits \\

    private void removeOpen(SettlementDungeonAsyncContainer scratch, int index) {

        int last = scratch.openLots.size() - 1;

        scratch.openLots.set(index, scratch.openLots.get(last));
        scratch.openConnectors.set(index, scratch.openConnectors.getInt(last));
        scratch.openDepths.set(index, scratch.openDepths.getInt(last));
        scratch.openLots.remove(last);
        scratch.openConnectors.removeInt(last);
        scratch.openDepths.removeInt(last);
    }

    private void addClosed(SettlementDungeonAsyncContainer scratch, LayoutLotStruct lot, int connector, int depth) {
        scratch.closedLots.add(lot);
        scratch.closedConnectors.add(connector);
        scratch.closedDepths.add(depth);
    }
}
