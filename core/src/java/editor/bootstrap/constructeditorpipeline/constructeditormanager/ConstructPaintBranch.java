package editor.bootstrap.constructeditorpipeline.constructeditormanager;

import application.bootstrap.contentpipeline.contentmanager.ContentManager;
import application.bootstrap.geometrypipeline.GeometrySetting;
import application.bootstrap.geometrypipeline.dynamicgeometrymanager.DynamicGeometryType;
import application.bootstrap.worldpipeline.WorldSetting;
import application.bootstrap.worldpipeline.block.BlockHandle;
import application.bootstrap.worldpipeline.block.SubBlockShape;
import application.bootstrap.worldpipeline.blockmanager.BlockManager;
import application.bootstrap.worldpipeline.coveringmanager.CoveringManager;
import editor.bootstrap.constructeditorpipeline.constructeditor.ConstructEditorLayer;
import engine.root.BranchPackage;
import engine.util.arpg.ArpgObjectStruct;
import engine.util.arpg.ArpgUtility;

class ConstructPaintBranch extends BranchPackage {

    /*
     * Paints one cell of a construct on the Coverage or Contents layer, the
     * rules ConstructBuilder holds a construct to applied here, so a cell is
     * only ever painted with what the game will load. A covering grows only
     * over a block it names among its hosts, at the level the Brush's
     * Strength gives; a content fills only a whole block it may be held by.
     * A cell laid in an architecture block slot takes neither, since the
     * block an architecture lays there may host neither. A painted cell is a
     * new entry; one that cannot take the choice is handed back unchanged.
     * It also gives a block entry the octants a partial block fills, by the
     * same rule: only a block of whole-cube geometry is ever laid partial.
     */

    // Internal
    private BlockManager blockManager;
    private CoveringManager coveringManager;
    private ContentManager contentManager;

    // Internal \\

    @Override
    protected void get() {

        this.blockManager = get(BlockManager.class);
        this.coveringManager = get(CoveringManager.class);
        this.contentManager = get(ContentManager.class);
    }

    // Paint \\

    ArpgObjectStruct paint(ConstructEditorLayer layer, ArpgObjectStruct entry, String choice, int level) {

        if (choice.isEmpty())
            return clear(layer, entry);

        if (!canTake(layer, entry, choice))
            return entry;

        ArpgObjectStruct painted = entry.deepCopy();

        painted.addProperty(layer.field, choice);

        if (layer == ConstructEditorLayer.COVERAGE)
            painted.addProperty(WorldSetting.CONSTRUCT_KEY_COVERAGE, (long) level);

        return painted;
    }

    ArpgObjectStruct clear(ConstructEditorLayer layer, ArpgObjectStruct entry) {

        if (!entry.has(layer.field))
            return entry;

        ArpgObjectStruct cleared = entry.deepCopy();

        cleared.remove(layer.field);

        if (layer == ConstructEditorLayer.COVERAGE)
            cleared.remove(WorldSetting.CONSTRUCT_KEY_COVERAGE);

        return cleared;
    }

    boolean canTake(ConstructEditorLayer layer, ArpgObjectStruct entry, String choice) {

        BlockHandle blockHandle = resolveBlock(entry);

        if (blockHandle == null || entry.has(WorldSetting.CONSTRUCT_KEY_SLOT)
                || blockHandle.getGeometry() != DynamicGeometryType.FULL)
            return false;

        short blockID = blockHandle.getBlockID();

        if (layer == ConstructEditorLayer.COVERAGE)
            return coveringManager.hasCovering(choice)
                    && coveringManager.getCoveringHandleFromCoveringName(choice).canHost(blockID);

        return resolveMask(entry) == GeometrySetting.SUB_BLOCK_MASK_FULL
                && contentManager.hasContent(choice)
                && contentManager.getContentHandleFromContentName(choice).canHost(blockID);
    }

    // Pieces \\

    ArpgObjectStruct withMask(ArpgObjectStruct entry, int mask) {

        ArpgObjectStruct masked = entry.deepCopy();

        masked.remove(WorldSetting.CONSTRUCT_KEY_SHAPE);
        masked.remove(WorldSetting.CONSTRUCT_KEY_MASK);

        if (mask != GeometrySetting.SUB_BLOCK_MASK_FULL)
            masked.addProperty(WorldSetting.CONSTRUCT_KEY_MASK, (long) mask);

        return masked;
    }

    boolean isSameBlock(ArpgObjectStruct entry, ArpgObjectStruct other) {
        return ArpgUtility.formatCompactText(withMask(entry, GeometrySetting.SUB_BLOCK_MASK_FULL))
                .equals(ArpgUtility.formatCompactText(withMask(other, GeometrySetting.SUB_BLOCK_MASK_FULL)));
    }

    boolean takesOctants(ArpgObjectStruct entry) {

        BlockHandle blockHandle = resolveBlock(entry);

        return blockHandle != null && blockHandle.getGeometry() == DynamicGeometryType.FULL;
    }

    // Utility \\

    BlockHandle resolveBlock(ArpgObjectStruct entry) {

        String blockName = ArpgUtility.getString(entry, WorldSetting.CONSTRUCT_KEY_BLOCK, "");

        return blockManager.hasBlock(blockName) ? blockManager.getBlockHandleFromBlockName(blockName) : null;
    }

    int resolveMask(ArpgObjectStruct entry) {

        if (entry.has(WorldSetting.CONSTRUCT_KEY_SHAPE))
            return ArpgUtility.getEnum(
                    entry, WorldSetting.CONSTRUCT_KEY_SHAPE, SubBlockShape.class, SubBlockShape.FULL).getMask();

        return ArpgUtility.getInt(entry, WorldSetting.CONSTRUCT_KEY_MASK, GeometrySetting.SUB_BLOCK_MASK_FULL);
    }
}
