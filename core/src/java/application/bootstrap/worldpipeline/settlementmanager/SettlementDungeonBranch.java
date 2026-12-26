package application.bootstrap.worldpipeline.settlementmanager;

import application.bootstrap.worldpipeline.WorldSetting;
import application.bootstrap.worldpipeline.construct.ConstructConnectorRole;
import application.bootstrap.worldpipeline.construct.ConstructConnectorStruct;
import application.bootstrap.worldpipeline.construct.ConstructHandle;
import application.bootstrap.worldpipeline.construct.ConstructJoinStruct;
import application.bootstrap.worldpipeline.construct.ConstructType;
import application.bootstrap.worldpipeline.constructmanager.ConstructManager;
import application.bootstrap.worldpipeline.layout.LayoutExitStruct;
import application.bootstrap.worldpipeline.layout.LayoutLotStruct;
import application.bootstrap.worldpipeline.layoutmanager.LayoutManager;
import application.bootstrap.worldpipeline.settlement.SettlementSiteStruct;
import application.bootstrap.worldpipeline.util.ConstructPlacementUtility;
import engine.root.BranchPackage;
import engine.util.mathematics.extras.Direction3Vector;

class SettlementDungeonBranch extends BranchPackage {

    /*
     * Async — what the dungeon parts share, as a modular level generator
     * snaps a kit's pieces together. A piece's exits are opened as it is
     * placed: its first always, each further one at the chance its part
     * gives, the rest closed. An exit is followed by joining on a piece drawn
     * for a role, through one of its entrances cut for the same socket,
     * turned so the two doorways face each other; a piece that would leave
     * the layout's radius or meet another piece is drawn again a few times
     * before the join gives up. An exit only a passage may leave by takes no
     * piece. Each part that grows the dungeon opens again what the parts
     * before it closed, and what is still open when it ends is closed. Every draw comes from the plan's draws, so the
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

            LayoutExitStruct layoutExitStruct = toExit(layoutLotStruct, connectors[i], depth);

            if (first || scratch.layoutRandomStruct.next() < chance)
                scratch.openExits.add(layoutExitStruct);
            else
                scratch.closedExits.add(layoutExitStruct);

            first = false;
        }
    }

    private LayoutExitStruct toExit(
            LayoutLotStruct layoutLotStruct,
            ConstructConnectorStruct constructConnectorStruct,
            int depth) {

        int quarterTurns = layoutLotStruct.getQuarterTurns();
        int offsetX = constructConnectorStruct.getOffsetX();
        int offsetZ = constructConnectorStruct.getOffsetZ();
        Direction3Vector outward = ConstructPlacementUtility.rotateDirection(
                constructConnectorStruct.getFacing(), quarterTurns);

        return new LayoutExitStruct(
                layoutLotStruct.getPlanX() + ConstructPlacementUtility.rotateX(offsetX, offsetZ, quarterTurns)
                        + outward.x + WorldSetting.BLOCK_CENTER_OFFSET,
                layoutLotStruct.getPlanZ() + ConstructPlacementUtility.rotateZ(offsetX, offsetZ, quarterTurns)
                        + outward.z + WorldSetting.BLOCK_CENTER_OFFSET,
                layoutLotStruct.getAnchorY() + constructConnectorStruct.getOffsetY() - 1,
                outward.x, outward.z, constructConnectorStruct,
                layoutLotStruct.getPlanX(), layoutLotStruct.getAnchorY(), layoutLotStruct.getPlanZ(), quarterTurns,
                true, depth);
    }

    LayoutExitStruct takeJoinable(SettlementPlanAsyncContainer scratch) {

        int count = scratch.openExits.size();
        int first = count == 0 ? 0 : scratch.layoutRandomStruct.nextInt(0, count - 1);

        for (int i = 0; i < count; i++) {

            int index = (first + i) % count;

            if (scratch.openExits.get(index).takesPieces())
                return removeOpen(scratch, index);
        }

        return null;
    }

    LayoutExitStruct removeOpen(SettlementPlanAsyncContainer scratch, int index) {

        LayoutExitStruct layoutExitStruct = scratch.openExits.get(index);
        LayoutExitStruct lastLayoutExitStruct = scratch.openExits.pop();

        if (index < scratch.openExits.size())
            scratch.openExits.set(index, lastLayoutExitStruct);

        return layoutExitStruct;
    }

    void closeOpen(SettlementPlanAsyncContainer scratch) {

        scratch.closedExits.addAll(scratch.openExits);
        scratch.openExits.clear();
    }

    void openClosed(SettlementPlanAsyncContainer scratch) {

        scratch.openExits.addAll(scratch.closedExits);
        scratch.closedExits.clear();
    }

    // Joining \\

    LayoutLotStruct join(SettlementPlanAsyncContainer scratch, LayoutExitStruct layoutExitStruct, String role) {

        ConstructConnectorStruct exitConstructConnectorStruct = layoutExitStruct.getConnector();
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
                        layoutExitStruct.getPlanX(), layoutExitStruct.getPlanY(), layoutExitStruct.getPlanZ(),
                        layoutExitStruct.getQuarterTurns(),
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
