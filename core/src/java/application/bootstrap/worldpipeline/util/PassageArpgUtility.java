package application.bootstrap.worldpipeline.util;

import application.bootstrap.geometrypipeline.dynamicgeometrymanager.DynamicGeometryType;
import application.bootstrap.worldpipeline.WorldSetting;
import application.bootstrap.worldpipeline.architecturemanager.ArchitectureManager;
import application.bootstrap.worldpipeline.block.BlockHandle;
import application.bootstrap.worldpipeline.blockmanager.BlockManager;
import application.bootstrap.worldpipeline.construct.ConstructPassageStruct;
import application.bootstrap.worldpipeline.layout.LayoutRangeStruct;
import application.bootstrap.worldpipeline.passage.PassageArchStruct;
import application.bootstrap.worldpipeline.passage.PassageCliffStruct;
import application.bootstrap.worldpipeline.passage.PassageLedgeStruct;
import application.bootstrap.worldpipeline.passage.PassageRoofStruct;
import application.bootstrap.worldpipeline.passage.PassageStreamStruct;
import application.bootstrap.worldpipeline.passage.PassageTimberStruct;
import engine.root.EngineSetting;
import engine.root.EngineUtility;
import engine.util.arpg.ArpgArrayStruct;
import engine.util.arpg.ArpgObjectStruct;
import engine.util.arpg.ArpgUtility;

public final class PassageArpgUtility extends EngineUtility {

    /*
     * The one reader of a passage construct's "passage": the "width_blocks" of its floor, how steeply it may run, how
     * rough its walls are, how far apart further passages may leave it and the "socket" rooms join its end
     * through, then either a "cliff", which opens it to the sky and lets it carry a "stream", "arches", a "ledge"
     * and "timber", or a "roof", which keeps it under the ground. Every range is two whole numbers, least and
     * most. A malformed passage fails the boot naming its construct.
     */

    // Parse \\

    public static ConstructPassageStruct parse(
            ArpgObjectStruct arpg,
            String constructName,
            BlockManager blockManager,
            ArchitectureManager architectureManager) {

        ArpgObjectStruct passageArpg = ArpgUtility.validateObject(arpg, WorldSetting.CONSTRUCT_KEY_PASSAGE);
        LayoutRangeStruct widthBlocksLayoutRangeStruct = parseRange(
                passageArpg, WorldSetting.CONSTRUCT_KEY_WIDTH_BLOCKS, constructName);
        float maxGrade = ArpgUtility.getFloat(passageArpg, WorldSetting.CONSTRUCT_KEY_MAX_GRADE,
                WorldSetting.DEFAULT_PASSAGE_MAX_GRADE);
        float roughBlocks = ArpgUtility.getFloat(passageArpg, WorldSetting.CONSTRUCT_KEY_ROUGH_BLOCKS,
                WorldSetting.DEFAULT_PASSAGE_ROUGH_BLOCKS);
        int branchSpacingBlocks = ArpgUtility.getInt(
                passageArpg, WorldSetting.CONSTRUCT_KEY_BRANCH_SPACING_BLOCKS, 0);
        boolean open = ArpgUtility.hasObject(passageArpg, WorldSetting.CONSTRUCT_KEY_CLIFF);

        if (widthBlocksLayoutRangeStruct.getMin() < 1
                || widthBlocksLayoutRangeStruct.getMax() > WorldSetting.PASSAGE_MAX_WIDTH_BLOCKS)
            throwException("Construct \"" + constructName + "\" passage \"width_blocks\" must run from at least 1 to "
                    + "at most " + WorldSetting.PASSAGE_MAX_WIDTH_BLOCKS + " blocks.");

        if (maxGrade <= 0f || maxGrade > 1f || roughBlocks < 0f || branchSpacingBlocks < 0)
            throwException("Construct \"" + constructName + "\" passage needs a \"max_grade\" above 0 and at most 1, "
                    + "and \"rough_blocks\" and \"branch_spacing_blocks\" of at least 0.");

        if (open == ArpgUtility.hasObject(passageArpg, WorldSetting.CONSTRUCT_KEY_ROOF))
            throwException("Construct \"" + constructName + "\" passage must name either a \"cliff\", open to the "
                    + "sky, or a \"roof\", under the ground.");

        if (!open)
            for (String key : WorldSetting.CONSTRUCT_KEYS_PASSAGE_OPEN)
                if (passageArpg.has(key))
                    throwException("Construct \"" + constructName + "\" passage names \"" + key
                            + "\", which only a passage with a \"cliff\" has.");

        PassageLedgeStruct passageLedgeStruct = parseLedge(passageArpg, constructName);
        PassageTimberStruct passageTimberStruct = parseTimber(
                passageArpg, constructName, blockManager, architectureManager);

        if (passageTimberStruct != null && passageLedgeStruct == null)
            throwException("Construct \"" + constructName + "\" passage names \"timber\" but no \"ledge\" — its "
                    + "bridges and boardwalks run from ledge to ledge.");

        return new ConstructPassageStruct(
                widthBlocksLayoutRangeStruct,
                maxGrade,
                roughBlocks,
                branchSpacingBlocks,
                ArpgUtility.validateString(passageArpg, WorldSetting.CONSTRUCT_KEY_SOCKET),
                parseCliff(passageArpg, constructName),
                parseStream(passageArpg, constructName, blockManager),
                parseArches(passageArpg, constructName),
                passageLedgeStruct,
                passageTimberStruct,
                parseRoof(passageArpg, constructName, blockManager, architectureManager));
    }

    // Open \\

    private static PassageCliffStruct parseCliff(ArpgObjectStruct passageArpg, String constructName) {

        if (!ArpgUtility.hasObject(passageArpg, WorldSetting.CONSTRUCT_KEY_CLIFF))
            return null;

        ArpgObjectStruct cliffArpg = passageArpg.getAsObject(WorldSetting.CONSTRUCT_KEY_CLIFF);
        float lean = ArpgUtility.validateFloat(cliffArpg, WorldSetting.CONSTRUCT_KEY_LEAN);
        LayoutRangeStruct depthBlocksLayoutRangeStruct = parseRange(
                cliffArpg, WorldSetting.CONSTRUCT_KEY_DEPTH_BLOCKS, constructName);
        LayoutRangeStruct shelfSpacingBlocksLayoutRangeStruct = parseRange(
                cliffArpg, WorldSetting.CONSTRUCT_KEY_SHELF_SPACING_BLOCKS, constructName);

        if (lean < 0f || depthBlocksLayoutRangeStruct.getMin() < 1
                || shelfSpacingBlocksLayoutRangeStruct.getMin() < 1)
            throwException("Construct \"" + constructName + "\" passage \"cliff\" needs a \"lean\" of at least 0 and a "
                    + "depth and shelf spacing of at least 1 block.");

        return new PassageCliffStruct(
                depthBlocksLayoutRangeStruct,
                lean,
                shelfSpacingBlocksLayoutRangeStruct,
                parseRange(cliffArpg, WorldSetting.CONSTRUCT_KEY_SHELF_BLOCKS, constructName));
    }

    private static PassageStreamStruct parseStream(
            ArpgObjectStruct passageArpg,
            String constructName,
            BlockManager blockManager) {

        if (!ArpgUtility.hasObject(passageArpg, WorldSetting.CONSTRUCT_KEY_STREAM))
            return null;

        ArpgObjectStruct streamArpg = passageArpg.getAsObject(WorldSetting.CONSTRUCT_KEY_STREAM);
        BlockHandle blockHandle = blockManager.getBlockHandleFromBlockName(
                ArpgUtility.validateString(streamArpg, WorldSetting.CONSTRUCT_KEY_BLOCK));
        int widthBlocks = ArpgUtility.validateInt(streamArpg, WorldSetting.CONSTRUCT_KEY_WIDTH_BLOCKS);
        int depthBlocks = ArpgUtility.validateInt(streamArpg, WorldSetting.CONSTRUCT_KEY_DEPTH_BLOCKS);

        if (blockHandle.getGeometry() != DynamicGeometryType.LIQUID)
            throwException("Construct \"" + constructName + "\" passage \"stream\" runs with \""
                    + blockHandle.getBlockName() + "\", which is no liquid.");

        if (widthBlocks < 1 || depthBlocks < 1)
            throwException("Construct \"" + constructName + "\" passage \"stream\" must be at least 1 block wide and "
                    + "deep.");

        return new PassageStreamStruct(
                blockHandle.getBlockID(),
                widthBlocks,
                depthBlocks,
                ArpgUtility.validateInt(streamArpg, WorldSetting.CONSTRUCT_KEY_POOL_RADIUS_BLOCKS),
                ArpgUtility.validateInt(streamArpg, WorldSetting.CONSTRUCT_KEY_SOURCE_REACH_BLOCKS));
    }

    private static PassageArchStruct parseArches(ArpgObjectStruct passageArpg, String constructName) {

        if (!ArpgUtility.hasObject(passageArpg, WorldSetting.CONSTRUCT_KEY_ARCHES))
            return null;

        ArpgObjectStruct archesArpg = passageArpg.getAsObject(WorldSetting.CONSTRUCT_KEY_ARCHES);

        return new PassageArchStruct(
                parseSpacing(archesArpg, WorldSetting.CONSTRUCT_KEY_SPACING_BLOCKS, constructName),
                parseRange(archesArpg, WorldSetting.CONSTRUCT_KEY_THICKNESS_BLOCKS, constructName),
                parseRange(archesArpg, WorldSetting.CONSTRUCT_KEY_WIDTH_BLOCKS, constructName));
    }

    private static PassageLedgeStruct parseLedge(ArpgObjectStruct passageArpg, String constructName) {

        if (!ArpgUtility.hasObject(passageArpg, WorldSetting.CONSTRUCT_KEY_LEDGE))
            return null;

        ArpgObjectStruct ledgeArpg = passageArpg.getAsObject(WorldSetting.CONSTRUCT_KEY_LEDGE);

        return new PassageLedgeStruct(
                parseRange(ledgeArpg, WorldSetting.CONSTRUCT_KEY_HEIGHT_BLOCKS, constructName),
                ArpgUtility.validateInt(ledgeArpg, WorldSetting.CONSTRUCT_KEY_WIDTH_BLOCKS),
                parseSpacing(ledgeArpg, WorldSetting.CONSTRUCT_KEY_ALCOVE_SPACING_BLOCKS, constructName),
                parseSpacing(ledgeArpg, WorldSetting.CONSTRUCT_KEY_ALCOVE_LENGTH_BLOCKS, constructName),
                parseRange(ledgeArpg, WorldSetting.CONSTRUCT_KEY_ALCOVE_DEPTH_BLOCKS, constructName),
                parseSpacing(ledgeArpg, WorldSetting.CONSTRUCT_KEY_ALCOVE_HEIGHT_BLOCKS, constructName));
    }

    private static PassageTimberStruct parseTimber(
            ArpgObjectStruct passageArpg,
            String constructName,
            BlockManager blockManager,
            ArchitectureManager architectureManager) {

        if (!ArpgUtility.hasObject(passageArpg, WorldSetting.CONSTRUCT_KEY_TIMBER))
            return null;

        ArpgObjectStruct timberArpg = passageArpg.getAsObject(WorldSetting.CONSTRUCT_KEY_TIMBER);
        BlockHandle deckBlockHandle = parseBlock(
                timberArpg, WorldSetting.CONSTRUCT_KEY_DECK_BLOCK, constructName, blockManager);
        BlockHandle railBlockHandle = parseBlock(
                timberArpg, WorldSetting.CONSTRUCT_KEY_RAIL_BLOCK, constructName, blockManager);
        BlockHandle postBlockHandle = parseBlock(
                timberArpg, WorldSetting.CONSTRUCT_KEY_POST_BLOCK, constructName, blockManager);

        return new PassageTimberStruct(
                deckBlockHandle.getBlockID(),
                parseSlot(timberArpg, WorldSetting.CONSTRUCT_KEY_DECK_SLOT, constructName, architectureManager),
                railBlockHandle.getBlockID(),
                parseSlot(timberArpg, WorldSetting.CONSTRUCT_KEY_RAIL_SLOT, constructName, architectureManager),
                postBlockHandle.getBlockID(),
                parseSlot(timberArpg, WorldSetting.CONSTRUCT_KEY_POST_SLOT, constructName, architectureManager),
                ArpgUtility.validateInt(timberArpg, WorldSetting.CONSTRUCT_KEY_WIDTH_BLOCKS),
                parseSpacing(timberArpg, WorldSetting.CONSTRUCT_KEY_BRIDGE_SPACING_BLOCKS, constructName),
                parseRange(timberArpg, WorldSetting.CONSTRUCT_KEY_BOARDWALKS, constructName));
    }

    // Roofed \\

    private static PassageRoofStruct parseRoof(
            ArpgObjectStruct passageArpg,
            String constructName,
            BlockManager blockManager,
            ArchitectureManager architectureManager) {

        if (!ArpgUtility.hasObject(passageArpg, WorldSetting.CONSTRUCT_KEY_ROOF))
            return null;

        ArpgObjectStruct roofArpg = passageArpg.getAsObject(WorldSetting.CONSTRUCT_KEY_ROOF);
        boolean lined = roofArpg.has(WorldSetting.CONSTRUCT_KEY_LINING_BLOCK);

        return new PassageRoofStruct(
                parseSpacing(roofArpg, WorldSetting.CONSTRUCT_KEY_HEIGHT_BLOCKS, constructName),
                parseRange(roofArpg, WorldSetting.CONSTRUCT_KEY_CHAMBER_RADIUS_BLOCKS, constructName),
                parseRange(roofArpg, WorldSetting.CONSTRUCT_KEY_CHAMBER_HEIGHT_BLOCKS, constructName),
                ArpgUtility.getInt(roofArpg, WorldSetting.CONSTRUCT_KEY_COVER_BLOCKS,
                        WorldSetting.DEFAULT_PASSAGE_COVER_BLOCKS),
                lined ? parseBlock(roofArpg, WorldSetting.CONSTRUCT_KEY_LINING_BLOCK, constructName, blockManager)
                        .getBlockID() : EngineSetting.REGISTRY_RESERVED_ID,
                parseSlot(roofArpg, WorldSetting.CONSTRUCT_KEY_LINING_SLOT, constructName, architectureManager));
    }

    // Values \\

    private static LayoutRangeStruct parseSpacing(ArpgObjectStruct arpg, String key, String constructName) {

        LayoutRangeStruct layoutRangeStruct = parseRange(arpg, key, constructName);

        if (layoutRangeStruct.getMin() < 1)
            throwException("Construct \"" + constructName + "\" passage \"" + key + "\" must be at least 1 block.");

        return layoutRangeStruct;
    }

    private static LayoutRangeStruct parseRange(ArpgObjectStruct arpg, String key, String constructName) {

        ArpgArrayStruct rangeArpg = ArpgUtility.validateArray(arpg, key, EngineSetting.RANGE_ENDS);
        int min = rangeArpg.get(0).getAsInt();
        int max = rangeArpg.get(1).getAsInt();

        if (min < 0 || max < min)
            throwException("Construct \"" + constructName + "\" passage \"" + key + "\" [" + min + ", " + max
                    + "] — a range runs from at least 0 up to no less than its least.");

        return new LayoutRangeStruct(min, max);
    }

    private static BlockHandle parseBlock(
            ArpgObjectStruct arpg,
            String key,
            String constructName,
            BlockManager blockManager) {

        BlockHandle blockHandle = blockManager.getSolidBlockHandleFromBlockName(
                ArpgUtility.validateString(arpg, key), constructName);

        if (blockHandle.getGeometry() != DynamicGeometryType.FULL)
            throwException("Construct \"" + constructName + "\" passage lays \"" + blockHandle.getBlockName()
                    + "\" as its \"" + key + "\" — only a whole block fits every way a passage lays it.");

        return blockHandle;
    }

    private static short parseSlot(
            ArpgObjectStruct arpg,
            String key,
            String constructName,
            ArchitectureManager architectureManager) {
        return arpg.has(key)
                ? architectureManager.registerBlockSlotName(arpg.get(key).getAsString(), constructName)
                : EngineSetting.REGISTRY_RESERVED_ID;
    }
}
