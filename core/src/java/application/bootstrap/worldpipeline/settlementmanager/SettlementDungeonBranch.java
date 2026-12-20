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

    // Internal \\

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

    SettlementPlanStruct plan(WorldHandle worldHandle, SettlementSiteStruct settlementSiteStruct) {

        SettlementDungeonAsyncContainer scratch = dungeonContainer.getInstance();

        try {

            LayoutDungeonStruct layoutDungeonStruct = settlementSiteStruct.getLayoutHandle().getDungeon();
            LayoutRandomStruct layoutRandomStruct = new LayoutRandomStruct(settlementSiteStruct.getSeed());
            LayoutDraftStruct layoutDraftStruct = new LayoutDraftStruct(
                    worldHandle,
                    settlementSiteStruct.getCenterX() + WorldSetting.BLOCK_CENTER_OFFSET,
                    settlementSiteStruct.getCenterZ() + WorldSetting.BLOCK_CENTER_OFFSET,
                    settlementSiteStruct.getLayoutHandle(),
                    settlementSiteStruct.getArchitectureHandle());

            if (placeStart(layoutDraftStruct, scratch, settlementSiteStruct, layoutDungeonStruct, layoutRandomStruct)) {
                grow(layoutDraftStruct, scratch, settlementSiteStruct, layoutDungeonStruct, layoutRandomStruct);
                close(layoutDraftStruct, scratch, settlementSiteStruct, layoutDungeonStruct, layoutRandomStruct);
            }

            return new SettlementPlanStruct(
                    settlementSiteStruct, layoutManager.seal(layoutDraftStruct),
                    new double[0], new double[0], new float[0], new double[0], new double[0]);
        } finally {
            scratch.reset();
        }
    }

    // Start \\

    private boolean placeStart(
            LayoutDraftStruct layoutDraftStruct,
            SettlementDungeonAsyncContainer scratch,
            SettlementSiteStruct settlementSiteStruct,
            LayoutDungeonStruct layoutDungeonStruct,
            LayoutRandomStruct layoutRandomStruct) {

        ConstructHandle constructHandle = constructManager.drawConstruct(
                ConstructType.PARTIAL, layoutDungeonStruct.getStartRole(), layoutRandomStruct.next());

        if (constructHandle == null)
            return false;

        int ground = layoutManager.probeGround(layoutDraftStruct.getWorldHandle(), layoutDraftStruct.getReferenceX(),
                layoutDraftStruct.getReferenceZ());
        LayoutLotStruct layoutLotStruct = layoutManager.placeLotAt(
                layoutDraftStruct, constructHandle,
                layoutRandomStruct.nextInt(0, WorldSetting.CONSTRUCT_QUARTER_TURN_COUNT - 1),
                settlementSiteStruct.getCenterX(), settlementSiteStruct.getCenterZ(),
                ground == WorldSetting.LAYOUT_GROUND_FLOODED ? WorldSetting.TERRAIN_SEA_LEVEL_BLOCKS : ground);

        if (layoutLotStruct == null)
            return false;

        openExits(scratch, layoutLotStruct, 0, layoutDungeonStruct, layoutRandomStruct);

        return true;
    }

    // Growth \\

    private void grow(
            LayoutDraftStruct layoutDraftStruct,
            SettlementDungeonAsyncContainer scratch,
            SettlementSiteStruct settlementSiteStruct,
            LayoutDungeonStruct layoutDungeonStruct,
            LayoutRandomStruct layoutRandomStruct) {

        int target = layoutRandomStruct.nextInt(layoutDungeonStruct.getPieces().getMin(),
                layoutDungeonStruct.getPieces().getMax());

        for (int placed = 0; placed < target && !scratch.openLots.isEmpty(); ) {

            int index = layoutRandomStruct.nextInt(0, scratch.openLots.size() - 1);
            LayoutLotStruct layoutLotStruct = scratch.openLots.get(index);
            int connector = scratch.openConnectors.getInt(index);
            int depth = scratch.openDepths.getInt(index);

            removeOpen(scratch, index);

            LayoutLotStruct joinedLayoutLotStruct = join(layoutDraftStruct, scratch, settlementSiteStruct,
                    layoutLotStruct, connector, layoutDungeonStruct.getPieceRole(), layoutRandomStruct);

            if (joinedLayoutLotStruct == null) {
                addClosed(scratch, layoutLotStruct, connector, depth);
                continue;
            }

            openExits(scratch, joinedLayoutLotStruct, depth + 1, layoutDungeonStruct, layoutRandomStruct);
            placed++;
        }

        for (int i = 0; i < scratch.openLots.size(); i++)
            addClosed(scratch, scratch.openLots.get(i), scratch.openConnectors.getInt(i), scratch.openDepths.getInt(i));

        scratch.openLots.clear();
        scratch.openConnectors.clear();
        scratch.openDepths.clear();
    }

    private void openExits(
            SettlementDungeonAsyncContainer scratch,
            LayoutLotStruct layoutLotStruct,
            int depth,
            LayoutDungeonStruct layoutDungeonStruct,
            LayoutRandomStruct layoutRandomStruct) {

        ConstructConnectorStruct[] connectors = layoutLotStruct.getConstructHandle().getConnectors();
        boolean first = true;

        for (int i = 0; i < connectors.length; i++) {

            if (connectors[i].getRole() != ConstructConnectorRole.EXIT)
                continue;

            if (first || layoutRandomStruct.next() < layoutDungeonStruct.getBranchChance()) {
                scratch.openLots.add(layoutLotStruct);
                scratch.openConnectors.add(i);
                scratch.openDepths.add(depth);
            } else
                addClosed(scratch, layoutLotStruct, i, depth);

            first = false;
        }
    }

    // Closing \\

    private void close(
            LayoutDraftStruct layoutDraftStruct,
            SettlementDungeonAsyncContainer scratch,
            SettlementSiteStruct settlementSiteStruct,
            LayoutDungeonStruct layoutDungeonStruct,
            LayoutRandomStruct layoutRandomStruct) {

        if (layoutDungeonStruct.hasEnd())
            placeEnd(layoutDraftStruct, scratch, settlementSiteStruct, layoutDungeonStruct, layoutRandomStruct);

        if (!layoutDungeonStruct.hasCap())
            return;

        for (int i = 0; i < scratch.closedLots.size(); i++)
            join(layoutDraftStruct, scratch, settlementSiteStruct, scratch.closedLots.get(i),
                    scratch.closedConnectors.getInt(i), layoutDungeonStruct.getCapRole(), layoutRandomStruct);
    }

    private void placeEnd(
            LayoutDraftStruct layoutDraftStruct,
            SettlementDungeonAsyncContainer scratch,
            SettlementSiteStruct settlementSiteStruct,
            LayoutDungeonStruct layoutDungeonStruct,
            LayoutRandomStruct layoutRandomStruct) {

        int deepest = 0;

        for (int i = 0; i < scratch.closedDepths.size(); i++)
            deepest = Math.max(deepest, scratch.closedDepths.getInt(i));

        for (int depth = deepest; depth >= 0; depth--)
            for (int i = 0; i < scratch.closedLots.size(); i++) {

                if (scratch.closedDepths.getInt(i) != depth
                        || join(layoutDraftStruct, scratch, settlementSiteStruct, scratch.closedLots.get(i),
                        scratch.closedConnectors.getInt(i),
                                layoutDungeonStruct.getEndRole(), layoutRandomStruct) == null)
                    continue;

                scratch.closedLots.remove(i);
                scratch.closedConnectors.removeInt(i);
                scratch.closedDepths.removeInt(i);
                return;
            }
    }

    // Joining \\

    private LayoutLotStruct join(
            LayoutDraftStruct layoutDraftStruct,
            SettlementDungeonAsyncContainer scratch,
            SettlementSiteStruct settlementSiteStruct,
            LayoutLotStruct layoutLotStruct,
            int connector,
            String role,
            LayoutRandomStruct layoutRandomStruct) {

        ConstructConnectorStruct exitConstructConnectorStruct =
                layoutLotStruct.getConstructHandle().getConnectors()[connector];
        ConstructJoinStruct constructJoinStruct = scratch.constructJoinStruct;

        for (int attempt = 0; attempt < WorldSetting.DUNGEON_PIECE_ATTEMPTS; attempt++) {

            ConstructHandle constructHandle = constructManager.drawConstruct(ConstructType.PARTIAL, role,
                    layoutRandomStruct.next());

            if (constructHandle == null)
                return null;

            ConstructConnectorStruct[] connectors = constructHandle.getConnectors();

            if (connectors.length == 0)
                continue;

            int first = layoutRandomStruct.nextInt(0, connectors.length - 1);

            for (int k = 0; k < connectors.length; k++) {

                ConstructConnectorStruct entranceConstructConnectorStruct = connectors[(first + k) % connectors.length];

                if (!exitConstructConnectorStruct.joins(entranceConstructConnectorStruct))
                    continue;

                ConstructPlacementUtility.resolveJoin(
                        layoutLotStruct.getPlanX(), layoutLotStruct.getAnchorY(), layoutLotStruct.getPlanZ(),
                        layoutLotStruct.getQuarterTurns(),
                        exitConstructConnectorStruct, entranceConstructConnectorStruct, constructJoinStruct);

                if (!withinRadius(settlementSiteStruct, constructHandle, constructJoinStruct))
                    continue;

                LayoutLotStruct joinedLayoutLotStruct = layoutManager.placeLotJoined(
                        layoutDraftStruct, constructHandle, constructJoinStruct.getQuarterTurns(),
                        constructJoinStruct.getX(), constructJoinStruct.getY(), constructJoinStruct.getZ());

                if (joinedLayoutLotStruct != null)
                    return joinedLayoutLotStruct;
            }
        }

        return null;
    }

    private boolean withinRadius(
            SettlementSiteStruct settlementSiteStruct,
            ConstructHandle constructHandle,
            ConstructJoinStruct constructJoinStruct) {

        int radius = settlementSiteStruct.getLayoutHandle().getRadiusBlocks();
        int turns = constructJoinStruct.getQuarterTurns();

        return constructJoinStruct.getX()
                + ConstructPlacementUtility.resolveTurnedMinX(constructHandle,
                turns) >= settlementSiteStruct.getCenterX() - radius
                && constructJoinStruct.getX()
                + ConstructPlacementUtility.resolveTurnedMaxX(constructHandle,
                turns) < settlementSiteStruct.getCenterX() + radius
                && constructJoinStruct.getZ()
                + ConstructPlacementUtility.resolveTurnedMinZ(constructHandle,
                turns) >= settlementSiteStruct.getCenterZ() - radius
                && constructJoinStruct.getZ()
                + ConstructPlacementUtility.resolveTurnedMaxZ(constructHandle,
                turns) < settlementSiteStruct.getCenterZ() + radius;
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

    private void addClosed(
            SettlementDungeonAsyncContainer scratch,
            LayoutLotStruct layoutLotStruct,
            int connector,
            int depth) {

        scratch.closedLots.add(layoutLotStruct);
        scratch.closedConnectors.add(connector);
        scratch.closedDepths.add(depth);
    }
}
