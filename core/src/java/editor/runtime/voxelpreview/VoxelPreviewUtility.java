package editor.runtime.voxelpreview;

import application.bootstrap.geometrypipeline.dynamicgeometrymanager.DynamicGeometryType;
import application.bootstrap.geometrypipeline.subvoxelmanager.SubVoxelManager;
import application.bootstrap.worldpipeline.block.BlockHandle;
import engine.root.EngineSetting;
import engine.root.EngineUtility;
import engine.util.mathematics.extras.Direction3Vector;

public final class VoxelPreviewUtility extends EngineUtility {

    /*
     * The one way an editor preview picks the tile a block is drawn with:
     * the block's item texture, the one its pieces and the item shaders take,
     * or its side face's tile where it has none, and none for a block that
     * lays no geometry, as air.
     */

    // Tiles \\

    public static int resolveBlockTile(SubVoxelManager subVoxelManager, BlockHandle blockHandle) {
        return blockHandle.getItemTextureName() != null
                ? subVoxelManager.resolveTile(blockHandle.getItemTextureName())
                : blockHandle.getTextureForFace(Direction3Vector.NORTH);
    }

    // The tile a block laid in a preview is drawn with, INDEX_NOT_FOUND for a block with no geometry
    public static int resolveLaidTile(SubVoxelManager subVoxelManager, BlockHandle blockHandle) {
        return blockHandle.getGeometry() == DynamicGeometryType.NONE
                ? EngineSetting.INDEX_NOT_FOUND
                : resolveBlockTile(subVoxelManager, blockHandle);
    }
}
