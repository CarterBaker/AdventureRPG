package application.bootstrap.worldpipeline.architecturemanager;

import java.io.File;

import application.bootstrap.furnishingpipeline.furnishingmanager.FurnishingManager;
import application.bootstrap.geometrypipeline.dynamicgeometrymanager.DynamicGeometryType;
import application.bootstrap.itempipeline.itemdefinition.ItemDefinitionHandle;
import application.bootstrap.itempipeline.itemdefinitionmanager.ItemDefinitionManager;
import application.bootstrap.worldpipeline.WorldSetting;
import application.bootstrap.worldpipeline.architecture.ArchitectureData;
import application.bootstrap.worldpipeline.architecture.ArchitectureHandle;
import application.bootstrap.worldpipeline.architecture.ArchitectureWallStruct;
import application.bootstrap.worldpipeline.block.BlockHandle;
import application.bootstrap.worldpipeline.blockmanager.BlockManager;
import application.bootstrap.worldpipeline.layoutmanager.LayoutManager;
import engine.root.BuilderPackage;
import engine.root.EngineSetting;
import engine.util.arpg.ArpgElementStruct;
import engine.util.arpg.ArpgObjectStruct;
import engine.util.arpg.ArpgUtility;
import engine.util.mathematics.extras.Direction3Vector;
import engine.util.registry.RegistryUtility;
import it.unimi.dsi.fastutil.shorts.Short2ObjectOpenHashMap;
import it.unimi.dsi.fastutil.shorts.Short2ShortOpenHashMap;
import it.unimi.dsi.fastutil.shorts.ShortOpenHashSet;

class ArchitectureBuilder extends BuilderPackage {

    /*
     * Parses one architecture ARPG file into an ArchitectureData and wraps it
     * in an ArchitectureHandle. Its optional "layouts" name the village
     * layouts it grows, and its optional "wall" the block, cap, height and
     * thickness of the curtain wall around walled settlements. Its optional
     * "blocks" fill block slots, each group a map of its places to whole
     * solid blocks, roads' slots as well as buildings', and its optional
     * "furniture" map furnishing tables to the one item standing wherever a
     * construct furnishes from them. Every layout, block, table and item is
     * resolved here, so a malformed architecture fails at boot.
     */

    // Internal
    private ArchitectureManager architectureManager;
    private LayoutManager layoutManager;
    private BlockManager blockManager;
    private FurnishingManager furnishingManager;
    private ItemDefinitionManager itemDefinitionManager;

    // Base \\

    @Override
    protected void get() {
        this.architectureManager = get(ArchitectureManager.class);
        this.layoutManager = get(LayoutManager.class);
        this.blockManager = get(BlockManager.class);
        this.furnishingManager = get(FurnishingManager.class);
        this.itemDefinitionManager = get(ItemDefinitionManager.class);
    }

    // Build \\

    ArchitectureHandle build(File file, String architectureName) {

        short architectureID = architectureManager.registerArchitectureName(architectureName);
        ArpgObjectStruct arpg = ArpgUtility.loadObject(file);

        ArchitectureData architectureData = new ArchitectureData(
                architectureName,
                architectureID,
                RegistryUtility.toNameSeed(architectureName),
                ArpgUtility.getString(arpg, "display_name", architectureName),
                parseLayouts(arpg),
                parseWall(arpg, architectureName),
                parseBlockSlots(arpg, architectureName),
                parseFurniture(arpg));

        ArchitectureHandle architectureHandle = create(ArchitectureHandle.class);
        architectureHandle.constructor(architectureData);

        return architectureHandle;
    }

    // Layouts \\

    private ShortOpenHashSet parseLayouts(ArpgObjectStruct arpg) {

        ShortOpenHashSet layoutIDs = new ShortOpenHashSet();

        if (!ArpgUtility.hasArray(arpg, "layouts"))
            return layoutIDs;

        for (ArpgElementStruct element : arpg.getAsArray("layouts"))
            layoutIDs.add(layoutManager.getLayoutIDFromLayoutName(element.getAsString()));

        return layoutIDs;
    }

    // Wall \\

    private ArchitectureWallStruct parseWall(ArpgObjectStruct arpg, String architectureName) {

        if (!ArpgUtility.hasObject(arpg, "wall"))
            return null;

        ArpgObjectStruct wallArpg = arpg.getAsObject("wall");
        BlockHandle wallBlock = blockManager.getSolidBlockHandleFromBlockName(
                ArpgUtility.validateString(wallArpg, "block"), architectureName);
        BlockHandle capBlock = wallArpg.has("cap_block")
                ? blockManager.getSolidBlockHandleFromBlockName(
                        wallArpg.get("cap_block").getAsString(), architectureName)
                : wallBlock;
        int heightBlocks = ArpgUtility.validateInt(wallArpg, "height_blocks");
        float thicknessBlocks = ArpgUtility.validateFloat(wallArpg, "thickness_blocks");

        if (heightBlocks < 1 || thicknessBlocks < 1f)
            throwException("Architecture \"" + architectureName
                    + "\" wall must stand at least 1 block high and 1 block thick.");

        return new ArchitectureWallStruct(
                wallBlock.getBlockID(),
                capBlock.getBlockID(),
                heightBlocks,
                thicknessBlocks,
                capBlock.getMapColorForFace(Direction3Vector.UP),
                wallBlock.getMapColorForFace(Direction3Vector.NORTH));
    }

    // Slots \\

    // Every place of every group a whole solid block fills, keyed by the slot's ID
    private Short2ShortOpenHashMap parseBlockSlots(ArpgObjectStruct arpg, String architectureName) {

        Short2ShortOpenHashMap blockSlotID2BlockID = new Short2ShortOpenHashMap();
        blockSlotID2BlockID.defaultReturnValue(EngineSetting.REGISTRY_RESERVED_ID);

        if (!ArpgUtility.hasObject(arpg, "blocks"))
            return blockSlotID2BlockID;

        ArpgObjectStruct blocksArpg = arpg.getAsObject("blocks");

        for (String group : blocksArpg.keySet()) {

            ArpgObjectStruct groupArpg = blocksArpg.getAsObject(group);

            for (String place : groupArpg.keySet()) {

                short blockSlotID = architectureManager.registerBlockSlotName(
                        group + WorldSetting.ARCHITECTURE_SLOT_SEPARATOR + place, architectureName);
                BlockHandle blockHandle = blockManager.getSolidBlockHandleFromBlockName(
                        groupArpg.get(place).getAsString(), architectureName);

                if (blockHandle.getGeometry() != DynamicGeometryType.FULL)
                    throwException("Architecture \"" + architectureName + "\" fills block slot \"" + group
                            + WorldSetting.ARCHITECTURE_SLOT_SEPARATOR + place + "\" with \""
                            + blockHandle.getBlockName() + "\" — a block slot takes a whole block, so the "
                            + "shapes a construct lays it in still hold.");

                blockSlotID2BlockID.put(blockSlotID, blockHandle.getBlockID());
            }
        }

        return blockSlotID2BlockID;
    }

    // Every furnishing table this fills with one item of its own, keyed by the table's ID
    private Short2ObjectOpenHashMap<ItemDefinitionHandle> parseFurniture(ArpgObjectStruct arpg) {

        Short2ObjectOpenHashMap<ItemDefinitionHandle> furnishingID2Item = new Short2ObjectOpenHashMap<>();

        if (!ArpgUtility.hasObject(arpg, "furniture"))
            return furnishingID2Item;

        ArpgObjectStruct furnitureArpg = arpg.getAsObject("furniture");

        for (String furnishingName : furnitureArpg.keySet())
            furnishingID2Item.put(
                    furnishingManager.getFurnishingIDFromFurnishingName(furnishingName),
                    itemDefinitionManager.getItemHandleFromItemName(
                            furnitureArpg.get(furnishingName).getAsString()));

        return furnishingID2Item;
    }
}
