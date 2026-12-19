package application.bootstrap.worldpipeline.cavebiomemanager;

import java.io.File;

import application.bootstrap.contentpipeline.contentmanager.ContentManager;
import application.bootstrap.geometrypipeline.dynamicgeometrymanager.DynamicGeometryType;
import application.bootstrap.worldpipeline.WorldSetting;
import application.bootstrap.worldpipeline.biome.BiomeCoveringStruct;
import application.bootstrap.worldpipeline.biome.BiomeVeinStruct;
import application.bootstrap.worldpipeline.biomemanager.BiomeArpgUtility;
import application.bootstrap.worldpipeline.block.BlockHandle;
import application.bootstrap.worldpipeline.blockmanager.BlockManager;
import application.bootstrap.worldpipeline.cavebiome.CaveBiomeData;
import application.bootstrap.worldpipeline.cavebiome.CaveBiomeHandle;
import application.bootstrap.worldpipeline.cavebiome.CaveSpeleothemStruct;
import application.bootstrap.worldpipeline.covering.CoveringHandle;
import application.bootstrap.worldpipeline.coveringmanager.CoveringManager;
import engine.root.BuilderPackage;
import engine.root.UtilityPackage.InternalException;
import engine.util.arpg.ArpgObjectStruct;
import engine.util.arpg.ArpgUtility;
import it.unimi.dsi.fastutil.objects.ObjectArrayList;

class CaveBiomeBuilder extends BuilderPackage {

    /*
     * Parses cave biome ARPG into CaveBiomeData wrapped in a CaveBiomeHandle,
     * under the ID CaveBiomeManager assigns its name. Floors, ceilings and
     * still water beds fall back to the rock, every block it lays must be a
     * whole FULL-geometry block, every covering must host the block it is
     * laid over, and coverings and veins are read exactly as a biome reads
     * them, every content its veins set loaded on demand. Everything is
     * validated at load, so a malformed cave biome fails the boot.
     */

    // Internal
    private CaveBiomeManager caveBiomeManager;
    private BlockManager blockManager;
    private CoveringManager coveringManager;
    private ContentManager contentManager;

    // Internal \\

    @Override
    protected void get() {

        this.caveBiomeManager = get(CaveBiomeManager.class);
        this.blockManager = get(BlockManager.class);
        this.coveringManager = get(CoveringManager.class);
        this.contentManager = get(ContentManager.class);
    }

    // Build \\

    CaveBiomeHandle build(File file, String caveBiomeName) {

        ArpgObjectStruct arpg = ArpgUtility.loadObject(file);
        short caveBiomeID = caveBiomeManager.registerCaveBiomeName(caveBiomeName);

        String displayName = ArpgUtility.getString(arpg, WorldSetting.CAVE_BIOME_KEY_DISPLAY_NAME, caveBiomeName);

        // Blocks
        String rockBlockName = ArpgUtility.getString(arpg, WorldSetting.CAVE_BIOME_KEY_ROCK_BLOCK,
                WorldSetting.DEFAULT_STONE_BLOCK_NAME);
        String floorBlockName = ArpgUtility.getString(arpg, WorldSetting.CAVE_BIOME_KEY_FLOOR_BLOCK, rockBlockName);
        String ceilingBlockName = ArpgUtility.getString(arpg, WorldSetting.CAVE_BIOME_KEY_CEILING_BLOCK, rockBlockName);
        String bedBlockName = ArpgUtility.getString(arpg, WorldSetting.CAVE_BIOME_KEY_BED_BLOCK, floorBlockName);

        requireWholeBlock(rockBlockName, WorldSetting.CAVE_BIOME_KEY_ROCK_BLOCK, caveBiomeName);
        requireWholeBlock(floorBlockName, WorldSetting.CAVE_BIOME_KEY_FLOOR_BLOCK, caveBiomeName);
        requireWholeBlock(ceilingBlockName, WorldSetting.CAVE_BIOME_KEY_CEILING_BLOCK, caveBiomeName);
        requireWholeBlock(bedBlockName, WorldSetting.CAVE_BIOME_KEY_BED_BLOCK, caveBiomeName);

        int shellBlocks = parseShellBlocks(arpg, caveBiomeName);

        // Coverings
        BiomeCoveringStruct floorBiomeCoveringStruct;
        BiomeCoveringStruct wallBiomeCoveringStruct;
        BiomeCoveringStruct ceilingBiomeCoveringStruct;
        ObjectArrayList<BiomeVeinStruct> veins;

        try {
            floorBiomeCoveringStruct =
                    BiomeArpgUtility.parseCovering(arpg, WorldSetting.CAVE_BIOME_KEY_FLOOR_COVERING, caveBiomeName);
            wallBiomeCoveringStruct =
                    BiomeArpgUtility.parseCovering(arpg, WorldSetting.CAVE_BIOME_KEY_WALL_COVERING, caveBiomeName);
            ceilingBiomeCoveringStruct =
                    BiomeArpgUtility.parseCovering(arpg, WorldSetting.CAVE_BIOME_KEY_CEILING_COVERING, caveBiomeName);
            veins = BiomeArpgUtility.parseVeins(arpg, caveBiomeName, WorldSetting.CAVE_BIOME_MAX_VEINS);
        } catch (InternalException e) {
            return throwException(e.getMessage(), e.getCause());
        }

        requireHost(floorBiomeCoveringStruct, floorBlockName, WorldSetting.CAVE_BIOME_KEY_FLOOR_COVERING,
                caveBiomeName);
        requireHost(wallBiomeCoveringStruct, rockBlockName, WorldSetting.CAVE_BIOME_KEY_WALL_COVERING, caveBiomeName);
        requireHost(ceilingBiomeCoveringStruct, ceilingBlockName, WorldSetting.CAVE_BIOME_KEY_CEILING_COVERING,
                caveBiomeName);

        for (int i = 0; i < veins.size(); i++)
            contentManager.getContentHandleFromContentName(veins.get(i).getContentName());

        // Speleothems
        CaveSpeleothemStruct caveSpeleothemStruct = parseSpeleothems(arpg, caveBiomeName);

        CaveBiomeData caveBiomeData = new CaveBiomeData(
                caveBiomeName,
                displayName,
                caveBiomeID,
                rockBlockName,
                floorBlockName,
                ceilingBlockName,
                bedBlockName,
                shellBlocks,
                floorBiomeCoveringStruct,
                wallBiomeCoveringStruct,
                ceilingBiomeCoveringStruct,
                caveSpeleothemStruct,
                veins);

        CaveBiomeHandle caveBiomeHandle = create(CaveBiomeHandle.class);

        caveBiomeHandle.constructor(caveBiomeData);

        return caveBiomeHandle;
    }

    // Blocks \\

    private void requireWholeBlock(String blockName, String field, String caveBiomeName) {

        BlockHandle blockHandle = blockManager.getBlockHandleFromBlockName(blockName);

        if (blockHandle.getGeometry() != DynamicGeometryType.FULL)
            throwException("Cave biome \"" + caveBiomeName + "\" lays \"" + blockName + "\" as its \"" + field
                    + "\", which is not a FULL-geometry block — caves are lined only with whole blocks.");
    }

    private int parseShellBlocks(ArpgObjectStruct arpg, String caveBiomeName) {

        int shellBlocks = ArpgUtility.getInt(arpg, WorldSetting.CAVE_BIOME_KEY_SHELL_BLOCKS,
                WorldSetting.DEFAULT_CAVE_BIOME_SHELL_BLOCKS);

        if (shellBlocks < 1 || shellBlocks > WorldSetting.CAVE_BIOME_MAX_SHELL_BLOCKS)
            throwException("Cave biome \"" + caveBiomeName + "\" has \"shell_blocks\" " + shellBlocks
                    + " — it must run from 1 to " + WorldSetting.CAVE_BIOME_MAX_SHELL_BLOCKS + ".");

        return shellBlocks;
    }

    // Coverings \\

    private void requireHost(
            BiomeCoveringStruct biomeCoveringStruct,
            String hostBlockName,
            String field,
            String caveBiomeName) {

        if (biomeCoveringStruct == null)
            return;

        short hostBlockID = (short) blockManager.getBlockIDFromBlockName(hostBlockName);

        CoveringHandle coveringHandle = coveringManager.getCoveringHandleFromCoveringName(
                biomeCoveringStruct.getCoveringName());

        if (!coveringHandle.canHost(hostBlockID))
            throwException("Cave biome \"" + caveBiomeName + "\" lays \"" + field + "\" \""
                    + biomeCoveringStruct.getCoveringName() + "\" over \"" + hostBlockName
                    + "\", which the covering does not name among its \"hosts\".");
    }

    // Speleothems \\

    private CaveSpeleothemStruct parseSpeleothems(ArpgObjectStruct arpg, String caveBiomeName) {

        if (!ArpgUtility.hasObject(arpg, WorldSetting.CAVE_BIOME_KEY_SPELEOTHEMS))
            return CaveSpeleothemStruct.NONE;

        ArpgObjectStruct speleothemsArpg = arpg.getAsObject(WorldSetting.CAVE_BIOME_KEY_SPELEOTHEMS);
        String blockName = ArpgUtility.validateString(speleothemsArpg, WorldSetting.CAVE_BIOME_KEY_BLOCK);

        requireWholeBlock(blockName, WorldSetting.CAVE_BIOME_KEY_SPELEOTHEMS, caveBiomeName);

        float stalactites = parseShare(speleothemsArpg, WorldSetting.CAVE_BIOME_KEY_STALACTITES,
                WorldSetting.DEFAULT_SPELEOTHEM_STALACTITES, caveBiomeName);
        float stalagmites = parseShare(speleothemsArpg, WorldSetting.CAVE_BIOME_KEY_STALAGMITES,
                WorldSetting.DEFAULT_SPELEOTHEM_STALAGMITES, caveBiomeName);
        float giants = parseShare(speleothemsArpg, WorldSetting.CAVE_BIOME_KEY_GIANTS,
                WorldSetting.DEFAULT_SPELEOTHEM_GIANTS, caveBiomeName);

        int maxLengthBlocks = ArpgUtility.getInt(
                speleothemsArpg, WorldSetting.CAVE_BIOME_KEY_MAX_LENGTH_BLOCKS,
                WorldSetting.DEFAULT_SPELEOTHEM_MAX_LENGTH_BLOCKS);
        int maxGiantRadiusBlocks = ArpgUtility.getInt(
                speleothemsArpg, WorldSetting.CAVE_BIOME_KEY_MAX_GIANT_RADIUS_BLOCKS,
                WorldSetting.DEFAULT_SPELEOTHEM_MAX_GIANT_RADIUS_BLOCKS);

        if (maxLengthBlocks < 1 || maxLengthBlocks > WorldSetting.SPELEOTHEM_MAX_LENGTH_BLOCKS)
            throwException("Cave biome \"" + caveBiomeName + "\" has speleothem \"max_length_blocks\" "
                    + maxLengthBlocks + " — it must run from 1 to "
                    + WorldSetting.SPELEOTHEM_MAX_LENGTH_BLOCKS + ".");

        if (maxGiantRadiusBlocks < 1 || maxGiantRadiusBlocks > WorldSetting.SPELEOTHEM_GIANT_MAX_RADIUS_BLOCKS)
            throwException("Cave biome \"" + caveBiomeName + "\" has speleothem \"max_giant_radius_blocks\" "
                    + maxGiantRadiusBlocks + " — it must run from 1 to "
                    + WorldSetting.SPELEOTHEM_GIANT_MAX_RADIUS_BLOCKS + ".");

        return new CaveSpeleothemStruct(
                blockName, stalactites, stalagmites, maxLengthBlocks, giants, maxGiantRadiusBlocks);
    }

    private float parseShare(ArpgObjectStruct arpg, String key, float fallback, String caveBiomeName) {

        float share = ArpgUtility.getFloat(arpg, key, fallback);

        if (share < 0f || share > 1f)
            throwException("Cave biome \"" + caveBiomeName + "\" has speleothem \"" + key + "\" " + share
                    + " — it must lie between 0 and 1.");

        return share;
    }
}
