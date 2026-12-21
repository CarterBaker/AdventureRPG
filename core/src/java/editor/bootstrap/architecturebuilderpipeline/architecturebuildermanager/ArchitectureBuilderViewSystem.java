package editor.bootstrap.architecturebuilderpipeline.architecturebuildermanager;

import application.bootstrap.itempipeline.ItemSetting;
import application.bootstrap.itempipeline.itemdefinition.ItemDefinitionHandle;
import application.bootstrap.itempipeline.itemdefinition.ItemShapeStruct;
import application.bootstrap.worldpipeline.WorldSetting;
import editor.bootstrap.architecturebuilderpipeline.ArchitectureBuilderSetting;
import editor.bootstrap.constructeditorpipeline.constructeditormanager.VoxelPreviewSystem;
import engine.root.EngineSetting;
import engine.root.SystemPackage;
import it.unimi.dsi.fastutil.objects.ObjectArrayList;

public class ArchitectureBuilderViewSystem extends SystemPackage {

    /*
     * Lays out what the Architecture Builder shows of the layer picked into
     * the window's VoxelPreviewSystem: every slot it takes in, side by side
     * along x a gap apart, a block slot as a square wall of its block's
     * pieces and a furniture slot as the piece of furniture standing there,
     * each stood by the corner of its model grid. A block slot left as
     * authored shows nothing. The layout is made again only when the
     * builder's revision moves.
     */

    // Internal
    private ArchitectureBuilderManager architectureBuilderManager;
    private VoxelPreviewSystem voxelPreviewSystem;

    // Layout
    private ObjectArrayList<String> slotKeys;
    private float cursorX;
    private int shownRevision;

    // Internal \\

    @Override
    protected void create() {

        // Layout
        this.slotKeys = new ObjectArrayList<>();
        this.shownRevision = EngineSetting.INDEX_NOT_FOUND;
    }

    @Override
    protected void get() {

        this.architectureBuilderManager = get(ArchitectureBuilderManager.class);
        this.voxelPreviewSystem = get(VoxelPreviewSystem.class);
    }

    // Update \\

    @Override
    protected void update() {

        int revision = architectureBuilderManager.getRevision();

        if (revision == shownRevision)
            return;

        this.shownRevision = revision;
        layOut();
    }

    private void layOut() {

        voxelPreviewSystem.begin();
        slotKeys.clear();
        this.cursorX = 0f;

        if (architectureBuilderManager.getArchitectureName() != null)
            architectureBuilderManager.collectPreviewSlots(slotKeys);

        for (int i = 0; i < slotKeys.size(); i++) {

            String slotKey = slotKeys.get(i);
            ItemDefinitionHandle itemDefinitionHandle = architectureBuilderManager.resolvePreviewItem(slotKey);

            if (itemDefinitionHandle == null)
                continue;

            float width =
                    architectureBuilderManager.isBlockSlot(slotKey) ? layWall(itemDefinitionHandle)
                    : layItem(itemDefinitionHandle);

            this.cursorX += width + ArchitectureBuilderSetting.PREVIEW_GAP_BLOCKS;
        }

        voxelPreviewSystem.finish();
    }

    private float layWall(ItemDefinitionHandle itemDefinitionHandle) {

        float pieceBlocks = (float) ItemSetting.BLOCK_PIECE_SIZE / EngineSetting.SUB_VOXEL_RESOLUTION;
        int pieces = ArchitectureBuilderSetting.PREVIEW_WALL_PIECES;

        for (int column = 0; column < pieces; column++)
            for (int row = 0; row < pieces; row++)
                voxelPreviewSystem.addItem(
                        itemDefinitionHandle, cursorX + column * pieceBlocks, row * pieceBlocks, 0f,
                        WorldSetting.DEFAULT_BLOCK_ORIENTATION);

        return pieces * pieceBlocks;
    }

    private float layItem(ItemDefinitionHandle itemDefinitionHandle) {

        ItemShapeStruct itemShapeStruct = itemDefinitionHandle.getShape();

        voxelPreviewSystem.addItem(itemDefinitionHandle, cursorX, 0f, 0f, WorldSetting.DEFAULT_BLOCK_ORIENTATION);

        return (itemShapeStruct.getOffsetX() + itemShapeStruct.getSizeX()) / (float) EngineSetting.SUB_VOXEL_RESOLUTION;
    }
}
