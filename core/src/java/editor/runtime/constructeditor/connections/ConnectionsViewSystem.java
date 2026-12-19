package editor.runtime.constructeditor.connections;

import application.bootstrap.geometrypipeline.GeometrySetting;
import application.bootstrap.geometrypipeline.subvoxelmanager.SubVoxelManager;
import application.bootstrap.worldpipeline.blockmanager.BlockManager;
import application.bootstrap.worldpipeline.construct.ConstructConnectorRole;
import application.bootstrap.worldpipeline.construct.ConstructConnectorStruct;
import application.bootstrap.worldpipeline.construct.ConstructHandle;
import application.bootstrap.worldpipeline.util.ConstructPlacementUtility;
import editor.bootstrap.constructeditorpipeline.connections.ConnectionsPieceStruct;
import editor.bootstrap.constructeditorpipeline.connectionsmanager.ConnectionsManager;
import editor.runtime.EditorSetting;
import editor.runtime.voxelpreview.VoxelPreviewSystem;
import editor.runtime.voxelpreview.VoxelPreviewUtility;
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

    // Base \\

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

    // Every piece, its connectors and its highlight, from the assembly's lowest corner
    private void layOut() {

        voxelPreviewSystem.begin();

        ObjectArrayList<ConnectionsPieceStruct> pieces = connectionsManager.getPieces();
        ConnectionsPieceStruct picked = connectionsManager.getPickedPiece();
        ConstructHandle pickedHandle = picked != null
                ? connectionsManager.resolveHandle(picked.getConstructName())
                : null;

        resolveShift(pieces);

        for (int i = 0; i < pieces.size(); i++) {

            ConnectionsPieceStruct piece = pieces.get(i);
            ConstructHandle handle = connectionsManager.resolveHandle(piece.getConstructName());
            boolean highlighted = pickedHandle != null && piece != picked
                    && ConnectionsManager.connects(pickedHandle, handle);

            layPiece(piece, handle, highlighted);
            layConnectors(piece, handle);
        }

        voxelPreviewSystem.finish();
    }

    // The least corner any piece or connector reaches, so the assembly is laid from zero
    private void resolveShift(ObjectArrayList<ConnectionsPieceStruct> pieces) {

        this.shiftX = 0L;
        this.shiftY = 0;
        this.shiftZ = 0L;

        for (int i = 0; i < pieces.size(); i++) {

            ConnectionsPieceStruct piece = pieces.get(i);
            ConstructHandle handle = connectionsManager.resolveHandle(piece.getConstructName());
            int turns = piece.getQuarterTurns();
            ConstructConnectorStruct[] connectors = handle.getConnectors();

            shiftX = Math.min(shiftX, piece.getX() + ConstructPlacementUtility.resolveTurnedMinX(handle, turns));
            shiftY = Math.min(shiftY, piece.getY() + handle.getMinOffsetY());
            shiftZ = Math.min(shiftZ, piece.getZ() + ConstructPlacementUtility.resolveTurnedMinZ(handle, turns));

            for (int j = 0; j < connectors.length; j++) {

                ConstructConnectorStruct connector = connectors[j];

                shiftX = Math.min(shiftX, piece.getX()
                        + ConstructPlacementUtility.rotateX(connector.getOffsetX(), connector.getOffsetZ(), turns));
                shiftY = Math.min(shiftY, piece.getY() + connector.getOffsetY());
                shiftZ = Math.min(shiftZ, piece.getZ()
                        + ConstructPlacementUtility.rotateZ(connector.getOffsetX(), connector.getOffsetZ(), turns));
            }
        }
    }

    // Every block a piece lays as authored, turned as it stands, and again in the highlight overlay when it joins
    // the piece picked
    private void layPiece(ConnectionsPieceStruct piece, ConstructHandle handle, boolean highlighted) {

        int[] offsetX = handle.getBlockOffsetX();
        int[] offsetY = handle.getBlockOffsetY();
        int[] offsetZ = handle.getBlockOffsetZ();
        short[] blockIDs = handle.getBlockIDs();
        byte[] blockMasks = handle.getBlockMasks();
        int turns = piece.getQuarterTurns();

        for (int i = 0; i < blockIDs.length; i++) {

            int tile = VoxelPreviewUtility.resolveLaidTile(
                    subVoxelManager, blockManager.getBlockHandleFromBlockID(blockIDs[i]));

            if (tile == EngineSetting.INDEX_NOT_FOUND)
                continue;

            int x = (int) (piece.getX() - shiftX + ConstructPlacementUtility.rotateX(offsetX[i], offsetZ[i], turns));
            int y = piece.getY() - shiftY + offsetY[i];
            int z = (int) (piece.getZ() - shiftZ + ConstructPlacementUtility.rotateZ(offsetX[i], offsetZ[i], turns));

            voxelPreviewSystem.layBlock(x, y, z, tile,
                    ConstructPlacementUtility.rotateMask(blockMasks[i] & GeometrySetting.SUB_BLOCK_MASK_FULL, turns));

            if (highlighted)
                voxelPreviewSystem.layOverlayBlock(EditorSetting.VOXEL_PREVIEW_OVERLAY_HIGHLIGHT, x, y, z);
        }
    }

    // Every connector's cell, an entrance's and an exit's each in its own overlay
    private void layConnectors(ConnectionsPieceStruct piece, ConstructHandle handle) {

        ConstructConnectorStruct[] connectors = handle.getConnectors();
        int turns = piece.getQuarterTurns();

        for (int i = 0; i < connectors.length; i++) {

            ConstructConnectorStruct connector = connectors[i];
            int overlay = connector.getRole() == ConstructConnectorRole.ENTRANCE
                    ? EditorSetting.VOXEL_PREVIEW_OVERLAY_ENTRANCE
                    : EditorSetting.VOXEL_PREVIEW_OVERLAY_EXIT;

            voxelPreviewSystem.layOverlayBlock(
                    overlay,
                    (int) (piece.getX() - shiftX
                            + ConstructPlacementUtility.rotateX(connector.getOffsetX(), connector.getOffsetZ(), turns)),
                    piece.getY() - shiftY + connector.getOffsetY(),
                    (int) (piece.getZ() - shiftZ
                            + ConstructPlacementUtility.rotateZ(connector.getOffsetX(), connector.getOffsetZ(), turns)));
        }
    }
}
