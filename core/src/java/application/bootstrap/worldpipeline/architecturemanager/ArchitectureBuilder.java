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
import it.unimi.dsi.fastutil.objects.Object2ObjectOpenHashMap;
import it.unimi.dsi.fastutil.shorts.ShortOpenHashSet;

class ArchitectureBuilder extends BuilderPackage {

    /*
     * Parses one architecture ARPG file into an ArchitectureData and wraps it in
     * an ArchitectureHandle. Its optional "layouts" name the village layouts it
     * grows, and its optional "wall" the block, cap, height and thickness of the
     * curtain wall around walled settlements. Its optional "blocks" fill block
     * slots, each group a map of its places to whole solid blocks, roads' slots as
     * well as buildings', and its optional "furniture" map furnishing tables to
     * the one item standing wherever a construct furnishes from them. Its optional
     * "roles" rename a role a layout draws to a construct tag of its own. Every
     * layout, block, table and item is resolved here, so a malformed architecture
     * fails at boot.
     */

    // Internal
    private ArchitectureManager architectureManager;
    private LayoutManager layoutManager;
    private BlockManager blockManager;
    private FurnishingManager furnishingManager;
    private ItemDefinitionManager itemDefinitionManager;

    // Internal \\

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
                ArpgUtility.getString(arpg, WorldSetting.ARCHITECTURE_KEY_DISPLAY_NAME, architectureName),
                parseLayouts(arpg),
                parseWall(arpg, architectureName),
                parseBlockSlots(arpg, architectureName),
                parseFurniture(arpg),
                parseRoles(arpg));

        ArchitectureHandle architectureHandle = create(ArchitectureHandle.class);

        architectureHandle.constructor(architectureData);

        return architectureHandle;
    }

    // Layouts \\

    private ShortOpenHashSet parseLayouts(ArpgObjectStruct arpg) {

        ShortOpenHashSet layoutIDs = new ShortOpenHashSet();

        if (!ArpgUtility.hasArray(arpg, WorldSetting.ARCHITECTURE_KEY_LAYOUTS))
            return layoutIDs;

        for (ArpgElementStruct element : arpg.getAsArray(WorldSetting.ARCHITECTURE_KEY_LAYOUTS))
            layoutIDs.add(layoutManager.getLayoutIDFromLayoutName(element.getAsString()));

        return layoutIDs;
    }

    // Roles \\

    private Object2ObjectOpenHashMap<String, String> parseRoles(ArpgObjectStruct arpg) {

        Object2ObjectOpenHashMap<String, String> role2Tag = new Object2ObjectOpenHashMap<>();

        if (!ArpgUtility.hasObject(arpg, WorldSetting.ARCHITECTURE_KEY_ROLES))
            return role2Tag;

        ArpgObjectStruct rolesArpg = arpg.getAsObject(WorldSetting.ARCHITECTURE_KEY_ROLES);

        for (String role : rolesArpg.keySet())
            role2Tag.put(role, ArpgUtility.validateString(rolesArpg, role));

        return role2Tag;
    }

    // Wall \\

    private ArchitectureWallStruct parseWall(ArpgObjectStruct arpg, String architectureName) {

        if (!ArpgUtility.hasObject(arpg, WorldSetting.ARCHITECTURE_KEY_WALL))
            return null;

        ArpgObjectStruct wallArpg = arpg.getAsObject(WorldSetting.ARCHITECTURE_KEY_WALL);
        BlockHandle wallBlockHandle = blockManager.getSolidBlockHandleFromBlockName(
                ArpgUtility.validateString(wallArpg, WorldSetting.ARCHITECTURE_KEY_BLOCK), architectureName);
        BlockHandle capBlockHandle = wallArpg.has(WorldSetting.ARCHITECTURE_KEY_CAP_BLOCK)
                ? blockManager.getSolidBlockHandleFromBlockName(
                        wallArpg.get(WorldSetting.ARCHITECTURE_KEY_CAP_BLOCK).getAsString(), architectureName)
                : wallBlockHandle;
        int heightBlocks = ArpgUtility.validateInt(wallArpg, WorldSetting.ARCHITECTURE_KEY_HEIGHT_BLOCKS);
        float thicknessBlocks = ArpgUtility.validateFloat(wallArpg, WorldSetting.ARCHITECTURE_KEY_THICKNESS_BLOCKS);

        if (heightBlocks < 1 || thicknessBlocks < 1f)
            throwException("Architecture \"" + architectureName
                    + "\" wall must stand at least 1 block high and 1 block thick.");

        return new ArchitectureWallStruct(
                wallBlockHandle.getBlockID(),
                capBlockHandle.getBlockID(),
                heightBlocks,
                thicknessBlocks,
                capBlockHandle.getMapColorForFace(Direction3Vector.UP),
                wallBlockHandle.getMapColorForFace(Direction3Vector.NORTH));
    }

    // Slots \\

    private Short2ShortOpenHashMap parseBlockSlots(ArpgObjectStruct arpg, String architectureName) {

        Short2ShortOpenHashMap blockSlotID2BlockID = new Short2ShortOpenHashMap();

        blockSlotID2BlockID.defaultReturnValue(EngineSetting.REGISTRY_RESERVED_ID);

        if (!ArpgUtility.hasObject(arpg, WorldSetting.ARCHITECTURE_KEY_BLOCKS))
            return blockSlotID2BlockID;

        ArpgObjectStruct blocksArpg = arpg.getAsObject(WorldSetting.ARCHITECTURE_KEY_BLOCKS);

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

    private Short2ObjectOpenHashMap<ItemDefinitionHandle> parseFurniture(ArpgObjectStruct arpg) {

        Short2ObjectOpenHashMap<ItemDefinitionHandle> furnishingID2Item = new Short2ObjectOpenHashMap<>();

        if (!ArpgUtility.hasObject(arpg, WorldSetting.ARCHITECTURE_KEY_FURNITURE))
            return furnishingID2Item;

        ArpgObjectStruct furnitureArpg = arpg.getAsObject(WorldSetting.ARCHITECTURE_KEY_FURNITURE);

        for (String furnishingName : furnitureArpg.keySet())
            furnishingID2Item.put(
                    furnishingManager.getFurnishingIDFromFurnishingName(furnishingName),
                    itemDefinitionManager.getItemHandleFromItemName(
                            furnitureArpg.get(furnishingName).getAsString()));

        return furnishingID2Item;
    }
}
