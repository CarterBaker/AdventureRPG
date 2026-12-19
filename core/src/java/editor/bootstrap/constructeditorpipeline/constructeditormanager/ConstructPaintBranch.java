package editor.bootstrap.constructeditorpipeline.constructeditormanager;

import application.bootstrap.contentpipeline.contentmanager.ContentManager;
import application.bootstrap.geometrypipeline.GeometrySetting;
import application.bootstrap.geometrypipeline.dynamicgeometrymanager.DynamicGeometryType;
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

    // Base \\

    @Override
    protected void get() {
        this.blockManager = get(BlockManager.class);
        this.coveringManager = get(CoveringManager.class);
        this.contentManager = get(ContentManager.class);
    }

    // Paint \\

    // A cell painted with a covering or a content, emptied of it when the choice is none
    ArpgObjectStruct paint(ConstructEditorLayer layer, ArpgObjectStruct entry, String choice, int level) {

        if (choice.isEmpty())
            return clear(layer, entry);

        if (!canTake(layer, entry, choice))
            return entry;

        ArpgObjectStruct painted = entry.deepCopy();
        painted.addProperty(layer.field, choice);

        if (layer == ConstructEditorLayer.COVERAGE)
            painted.addProperty("coverage", (long) level);

        return painted;
    }

    // A cell emptied of its covering or its content
    ArpgObjectStruct clear(ConstructEditorLayer layer, ArpgObjectStruct entry) {

        if (!entry.has(layer.field))
            return entry;

        ArpgObjectStruct cleared = entry.deepCopy();
        cleared.remove(layer.field);

        if (layer == ConstructEditorLayer.COVERAGE)
            cleared.remove("coverage");

        return cleared;
    }

    // Whether a cell's block may take a covering or a content as the game lays them
    boolean canTake(ConstructEditorLayer layer, ArpgObjectStruct entry, String choice) {

        BlockHandle blockHandle = resolveBlock(entry);

        if (blockHandle == null || entry.has("slot") || blockHandle.getGeometry() != DynamicGeometryType.FULL)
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

    // A copy of a block entry filling the octants given, its mask left out where it fills the whole cell
    ArpgObjectStruct withMask(ArpgObjectStruct entry, int mask) {

        ArpgObjectStruct masked = entry.deepCopy();

        masked.remove("shape");
        masked.remove("mask");

        if (mask != GeometrySetting.SUB_BLOCK_MASK_FULL)
            masked.addProperty("mask", (long) mask);

        return masked;
    }

    // Whether two block entries lay the same block alike, whatever octants each fills
    boolean isSameBlock(ArpgObjectStruct entry, ArpgObjectStruct other) {
        return ArpgUtility.formatCompactText(withMask(entry, GeometrySetting.SUB_BLOCK_MASK_FULL))
                .equals(ArpgUtility.formatCompactText(withMask(other, GeometrySetting.SUB_BLOCK_MASK_FULL)));
    }

    // Whether a block entry may be laid as a partial block: only a block of whole-cube geometry is
    boolean takesOctants(ArpgObjectStruct entry) {

        BlockHandle blockHandle = resolveBlock(entry);

        return blockHandle != null && blockHandle.getGeometry() == DynamicGeometryType.FULL;
    }

    // Utility \\

    // The block a cell is laid with as authored, null when its name is not a block
    BlockHandle resolveBlock(ArpgObjectStruct entry) {

        String blockName = ArpgUtility.getString(entry, "block", "");

        return blockManager.hasBlock(blockName) ? blockManager.getBlockHandleFromBlockName(blockName) : null;
    }

    // The octants a cell fills: its named shape, its raw mask or the whole cell
    int resolveMask(ArpgObjectStruct entry) {

        if (entry.has("shape"))
            return ArpgUtility.getEnum(entry, "shape", SubBlockShape.class, SubBlockShape.FULL).getMask();

        return ArpgUtility.getInt(entry, "mask", GeometrySetting.SUB_BLOCK_MASK_FULL);
    }
}
