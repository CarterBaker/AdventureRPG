package application.bootstrap.worldpipeline.settlementmanager;

import application.bootstrap.worldpipeline.WorldSetting;
import application.bootstrap.worldpipeline.construct.ConstructConnectorRole;
import application.bootstrap.worldpipeline.construct.ConstructConnectorStruct;
import application.bootstrap.worldpipeline.construct.ConstructHandle;
import application.bootstrap.worldpipeline.construct.ConstructJoinStruct;
import application.bootstrap.worldpipeline.construct.ConstructType;
import application.bootstrap.worldpipeline.constructmanager.ConstructManager;
import application.bootstrap.worldpipeline.layout.LayoutLotStruct;
import application.bootstrap.worldpipeline.layoutmanager.LayoutManager;
import application.bootstrap.worldpipeline.settlement.SettlementSiteStruct;
import application.bootstrap.worldpipeline.util.ConstructPlacementUtility;
import engine.root.BranchPackage;

class SettlementDungeonBranch extends BranchPackage {

    /*
     * Async — what the dungeon parts share, as a modular level generator
     * snaps a kit's pieces together. A piece's exits are opened as it is
     * placed: its first always, each further one at the chance its part
     * gives, the rest closed. An exit is followed by joining on a piece drawn
     * for a role, through one of its entrances cut for the same socket,
     * turned so the two doorways face each other; a piece that would leave
     * the layout's radius or meet another piece is drawn again a few times
     * before the join gives up. Exits still open when a part closes the
     * dungeon off are closed. Every draw comes from the plan's draws, so the
     * same site always plans the same dungeon.
     */

    // Internal
    private ConstructManager constructManager;
    private LayoutManager layoutManager;

    // Internal \\

    @Override
    protected void get() {

        this.constructManager = get(ConstructManager.class);
        this.layoutManager = get(LayoutManager.class);
    }

    // Exits \\

    void openExits(SettlementPlanAsyncContainer scratch, LayoutLotStruct layoutLotStruct, int depth, float chance) {

        ConstructConnectorStruct[] connectors = layoutLotStruct.getConstructHandle().getConnectors();
        boolean first = true;

        for (int i = 0; i < connectors.length; i++) {

            if (connectors[i].getRole() != ConstructConnectorRole.EXIT)
                continue;

            if (first || scratch.layoutRandomStruct.next() < chance) {
                scratch.openLots.add(layoutLotStruct);
                scratch.openConnectors.add(i);
                scratch.openDepths.add(depth);
            } else
                addClosed(scratch, layoutLotStruct, i, depth);

            first = false;
        }
    }

    void removeOpen(SettlementPlanAsyncContainer scratch, int index) {

        int last = scratch.openLots.size() - 1;

        scratch.openLots.set(index, scratch.openLots.get(last));
        scratch.openConnectors.set(index, scratch.openConnectors.getInt(last));
        scratch.openDepths.set(index, scratch.openDepths.getInt(last));
        scratch.openLots.remove(last);
        scratch.openConnectors.removeInt(last);
        scratch.openDepths.removeInt(last);
    }

    void addClosed(SettlementPlanAsyncContainer scratch, LayoutLotStruct layoutLotStruct, int connector, int depth) {

        scratch.closedLots.add(layoutLotStruct);
        scratch.closedConnectors.add(connector);
        scratch.closedDepths.add(depth);
    }

    void closeOpen(SettlementPlanAsyncContainer scratch) {

        for (int i = 0; i < scratch.openLots.size(); i++)
            addClosed(scratch, scratch.openLots.get(i), scratch.openConnectors.getInt(i), scratch.openDepths.getInt(i));

        scratch.openLots.clear();
        scratch.openConnectors.clear();
        scratch.openDepths.clear();
    }

    // Joining \\

    LayoutLotStruct join(
            SettlementPlanAsyncContainer scratch,
            LayoutLotStruct layoutLotStruct,
            int connector,
            String role) {

        ConstructConnectorStruct exitConstructConnectorStruct =
                layoutLotStruct.getConstructHandle().getConnectors()[connector];
        ConstructJoinStruct constructJoinStruct = scratch.constructJoinStruct;

        for (int attempt = 0; attempt < WorldSetting.DUNGEON_PIECE_ATTEMPTS; attempt++) {

            ConstructHandle constructHandle = constructManager.drawConstruct(ConstructType.PARTIAL, role,
                    scratch.layoutDraftStruct.getArchitectureHandle(), scratch.layoutRandomStruct.next());

            if (constructHandle == null)
                return null;

            ConstructConnectorStruct[] connectors = constructHandle.getConnectors();

            if (connectors.length == 0)
                continue;

            int first = scratch.layoutRandomStruct.nextInt(0, connectors.length - 1);

            for (int k = 0; k < connectors.length; k++) {

                ConstructConnectorStruct entranceConstructConnectorStruct = connectors[(first + k) % connectors.length];

                if (!exitConstructConnectorStruct.joins(entranceConstructConnectorStruct))
                    continue;

                ConstructPlacementUtility.resolveJoin(
                        layoutLotStruct.getPlanX(), layoutLotStruct.getAnchorY(), layoutLotStruct.getPlanZ(),
                        layoutLotStruct.getQuarterTurns(),
                        exitConstructConnectorStruct, entranceConstructConnectorStruct, constructJoinStruct);

                if (!withinRadius(scratch.settlementSiteStruct, constructHandle, constructJoinStruct))
                    continue;

                LayoutLotStruct joinedLayoutLotStruct = layoutManager.placeLotJoined(
                        scratch.layoutDraftStruct, constructHandle, constructJoinStruct.getQuarterTurns(),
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
}
