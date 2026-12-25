package editor.bootstrap.constructeditorpipeline.constructeditormanager;

import application.bootstrap.geometrypipeline.GeometrySetting;
import application.bootstrap.geometrypipeline.subvoxelmanager.SubVoxelManager;
import application.bootstrap.worldpipeline.blockmanager.BlockManager;
import application.bootstrap.worldpipeline.construct.ConstructConnectorRole;
import application.bootstrap.worldpipeline.construct.ConstructConnectorStruct;
import application.bootstrap.worldpipeline.construct.ConstructHandle;
import application.bootstrap.worldpipeline.util.ConstructPlacementUtility;
import editor.bootstrap.constructeditorpipeline.ConstructEditorSetting;
import editor.bootstrap.constructeditorpipeline.connections.ConnectionsPieceStruct;
import editor.bootstrap.constructeditorpipeline.connectionsmanager.ConnectionsManager;
import editor.bootstrap.constructeditorpipeline.util.VoxelPreviewUtility;
import engine.root.EngineSetting;
import engine.root.SystemPackage;
import it.unimi.dsi.fastutil.objects.ObjectArrayList;

public class ConnectionsViewSystem extends SystemPackage {

    /*
     * Lays out what the Connections tab shows into the window's
     * VoxelPreviewSystem: every piece of the assembly built as authored,
     * standing and turned where its connectors put it, every entrance's and
     * exit's cell in its own overlay, and every piece that joins the one
     * picked, either way, laid again in the highlight overlay. The whole
     * assembly is shifted so nothing lies below zero. The layout is made
     * again only when the tab's revision moves.
     */

    // Internal
    private ConnectionsManager connectionsManager;
    private VoxelPreviewSystem voxelPreviewSystem;
    private SubVoxelManager subVoxelManager;
    private BlockManager blockManager;

    // Layout
    private int shownRevision;
    private long shiftX;
    private int shiftY;
    private long shiftZ;

    // Internal \\

    @Override
    protected void create() {

        // Layout
        this.shownRevision = EngineSetting.INDEX_NOT_FOUND;
    }

    @Override
    protected void get() {

        this.connectionsManager = get(ConnectionsManager.class);
        this.voxelPreviewSystem = get(VoxelPreviewSystem.class);
        this.subVoxelManager = get(SubVoxelManager.class);
        this.blockManager = get(BlockManager.class);
    }

    // Update \\

    @Override
    protected void update() {

        int revision = connectionsManager.getRevision();

        if (revision == shownRevision)
            return;

        this.shownRevision = revision;
        layOut();
    }

    private void layOut() {

        voxelPreviewSystem.begin();

        ObjectArrayList<ConnectionsPieceStruct> pieces = connectionsManager.getPieces();
        ConnectionsPieceStruct connectionsPieceStruct = connectionsManager.getPickedPiece();
        ConstructHandle constructHandle = connectionsPieceStruct != null
                ? connectionsManager.resolveHandle(connectionsPieceStruct.getConstructName())
                : null;

        resolveShift(pieces);

        for (int i = 0; i < pieces.size(); i++) {

            ConnectionsPieceStruct pieceConnectionsPieceStruct = pieces.get(i);
            ConstructHandle handleConstructHandle =
                    connectionsManager.resolveHandle(pieceConnectionsPieceStruct.getConstructName());
            boolean highlighted = constructHandle != null && pieceConnectionsPieceStruct != connectionsPieceStruct
                    && ConnectionsManager.connects(constructHandle, handleConstructHandle);

            layPiece(pieceConnectionsPieceStruct, handleConstructHandle, highlighted);
            layConnectors(pieceConnectionsPieceStruct, handleConstructHandle);
        }

        voxelPreviewSystem.finish();
    }

    private void resolveShift(ObjectArrayList<ConnectionsPieceStruct> pieces) {

        this.shiftX = 0L;
        this.shiftY = 0;
        this.shiftZ = 0L;

        for (int i = 0; i < pieces.size(); i++) {

            ConnectionsPieceStruct connectionsPieceStruct = pieces.get(i);
            ConstructHandle constructHandle =
                    connectionsManager.resolveHandle(connectionsPieceStruct.getConstructName());
            int turns = connectionsPieceStruct.getQuarterTurns();
            ConstructConnectorStruct[] connectors = constructHandle.getConnectors();

            shiftX =
                    Math.min(
                    shiftX,
                    connectionsPieceStruct.getX()
                    + ConstructPlacementUtility.resolveTurnedMinX(constructHandle, turns));
            shiftY = Math.min(shiftY, connectionsPieceStruct.getY() + constructHandle.getMinOffsetY());
            shiftZ =
                    Math.min(
                    shiftZ,
                    connectionsPieceStruct.getZ()
                    + ConstructPlacementUtility.resolveTurnedMinZ(constructHandle, turns));

            for (int j = 0; j < connectors.length; j++) {

                ConstructConnectorStruct constructConnectorStruct = connectors[j];

                shiftX = Math.min(shiftX, connectionsPieceStruct.getX()
                        + ConstructPlacementUtility.rotateX(
                        constructConnectorStruct.getOffsetX(), constructConnectorStruct.getOffsetZ(), turns));
                shiftY = Math.min(shiftY, connectionsPieceStruct.getY() + constructConnectorStruct.getOffsetY());
                shiftZ = Math.min(shiftZ, connectionsPieceStruct.getZ()
                        + ConstructPlacementUtility.rotateZ(
                        constructConnectorStruct.getOffsetX(), constructConnectorStruct.getOffsetZ(), turns));
            }
        }
    }

    private void layPiece(
            ConnectionsPieceStruct connectionsPieceStruct,
            ConstructHandle constructHandle,
            boolean highlighted) {

        int[] offsetX = constructHandle.getBlockOffsetX();
        int[] offsetY = constructHandle.getBlockOffsetY();
        int[] offsetZ = constructHandle.getBlockOffsetZ();
        short[] blockIDs = constructHandle.getBlockIDs();
        byte[] blockMasks = constructHandle.getBlockMasks();
        int turns = connectionsPieceStruct.getQuarterTurns();

        for (int i = 0; i < constructHandle.getCertainBlockCount(); i++) {

            int tile = VoxelPreviewUtility.resolveLaidTile(
                    subVoxelManager, blockManager.getBlockHandleFromBlockID(blockIDs[i]));

            if (tile == EngineSetting.INDEX_NOT_FOUND)
                continue;

            int x =
                    (int) (
                    connectionsPieceStruct.getX() - shiftX
                    + ConstructPlacementUtility.rotateX(offsetX[i], offsetZ[i], turns));
            int y = connectionsPieceStruct.getY() - shiftY + offsetY[i];
            int z =
                    (int) (
                    connectionsPieceStruct.getZ() - shiftZ
                    + ConstructPlacementUtility.rotateZ(offsetX[i], offsetZ[i], turns));

            voxelPreviewSystem.layBlock(x, y, z, tile,
                    ConstructPlacementUtility.rotateMask(blockMasks[i] & GeometrySetting.SUB_BLOCK_MASK_FULL, turns));

            if (highlighted)
                voxelPreviewSystem.layOverlayBlock(ConstructEditorSetting.VOXEL_PREVIEW_OVERLAY_HIGHLIGHT, x, y, z);
        }
    }

    private void layConnectors(ConnectionsPieceStruct connectionsPieceStruct, ConstructHandle constructHandle) {

        ConstructConnectorStruct[] connectors = constructHandle.getConnectors();
        int turns = connectionsPieceStruct.getQuarterTurns();

        for (int i = 0; i < connectors.length; i++) {

            ConstructConnectorStruct constructConnectorStruct = connectors[i];
            int overlay = constructConnectorStruct.getRole() == ConstructConnectorRole.ENTRANCE
                    ? ConstructEditorSetting.VOXEL_PREVIEW_OVERLAY_ENTRANCE
                    : ConstructEditorSetting.VOXEL_PREVIEW_OVERLAY_EXIT;

            voxelPreviewSystem.layOverlayBlock(
                    overlay,
                    (int) (connectionsPieceStruct.getX() - shiftX
                            + ConstructPlacementUtility.rotateX(
                            constructConnectorStruct.getOffsetX(), constructConnectorStruct.getOffsetZ(), turns)),
                    connectionsPieceStruct.getY() - shiftY + constructConnectorStruct.getOffsetY(),
                    (int) (connectionsPieceStruct.getZ() - shiftZ
                            + ConstructPlacementUtility.rotateZ(
                            constructConnectorStruct.getOffsetX(), constructConnectorStruct.getOffsetZ(), turns)));
        }
    }
}
