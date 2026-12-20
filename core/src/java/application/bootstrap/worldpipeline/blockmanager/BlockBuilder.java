package application.bootstrap.worldpipeline.blockmanager;

import java.io.File;

import application.bootstrap.geometrypipeline.dynamicgeometrymanager.DynamicGeometryType;
import application.bootstrap.itempipeline.ItemSetting;
import application.bootstrap.itempipeline.tooltypemanager.ToolTypeManager;
import application.bootstrap.shaderpipeline.materialmanager.MaterialManager;
import application.bootstrap.shaderpipeline.texturemanager.TextureManager;
import application.bootstrap.soundpipeline.SoundSetting;
import application.bootstrap.soundpipeline.soundcue.SoundSurfaceStruct;
import application.bootstrap.soundpipeline.soundcuemanager.SoundCueManager;
import application.bootstrap.worldpipeline.WorldSetting;
import application.bootstrap.worldpipeline.block.BlockData;
import application.bootstrap.worldpipeline.block.BlockHandle;
import application.bootstrap.worldpipeline.block.BlockRotationType;
import engine.root.BuilderPackage;
import engine.root.EngineSetting;
import engine.util.arpg.ArpgArrayStruct;
import engine.util.arpg.ArpgObjectStruct;
import engine.util.arpg.ArpgUtility;
import engine.util.io.FileUtility;
import engine.util.mathematics.extras.Direction3Vector;
import it.unimi.dsi.fastutil.objects.ObjectArrayList;

class BlockBuilder extends BuilderPackage {

    /*
     * Parses block ARPG into BlockData wrapped in a BlockHandle, validating
     * geometry type, textures, durability, tooling and, for liquids, viscosity.
     * Each face's map color is its texture's average albedo, and undefined on
     * an untextured face.
     * Every breakable solid block must name the tool that breaks it and the
     * item texture its block piece is drawn with, since breaking it hands
     * those pieces out. "sound" names the surface it sounds with when stepped
     * on, worked, broken and set down, none when it is left out. Bootstrap
     * only.
     */

    // Internal
    private BlockManager blockManager;
    private TextureManager textureManager;
    private MaterialManager materialManager;
    private ToolTypeManager toolTypeManager;
    private SoundCueManager soundCueManager;

    // Internal \\

    @Override
    protected void get() {

        this.blockManager = get(BlockManager.class);
        this.textureManager = get(TextureManager.class);
        this.materialManager = get(MaterialManager.class);
        this.toolTypeManager = get(ToolTypeManager.class);
        this.soundCueManager = get(SoundCueManager.class);
    }

    // Build \\

    ObjectArrayList<BlockHandle> build(File file, File root) {

        String pathPrefix = FileUtility.getPathWithFileNameWithoutExtension(root, file);
        ArpgObjectStruct rootArpg = ArpgUtility.loadObject(file);
        ArpgArrayStruct blocksArpg = ArpgUtility.validateArray(rootArpg, WorldSetting.BLOCK_KEY_BLOCKS);

        ObjectArrayList<BlockHandle> blocks = new ObjectArrayList<>();

        for (int i = 0; i < blocksArpg.size(); i++) {
            ArpgObjectStruct blockArpg = blocksArpg.get(i).getAsObject();
            BlockHandle blockHandle = parseBlock(blockArpg, pathPrefix);

            if (blockHandle != null)
                blocks.add(blockHandle);
        }

        return blocks;
    }

    // Parse \\

    private BlockHandle parseBlock(ArpgObjectStruct blockArpg, String pathPrefix) {

        // Identity
        String localName = ArpgUtility.validateString(blockArpg, WorldSetting.BLOCK_KEY_NAME);
        String blockName = pathPrefix + EngineSetting.PATH_SEPARATOR + localName;
        short blockID = blockManager.registerBlockName(blockName);

        // Geometry
        DynamicGeometryType dynamicGeometryType = ArpgUtility.getEnum(
                blockArpg, WorldSetting.BLOCK_KEY_TYPE, DynamicGeometryType.class, DynamicGeometryType.FULL);

        if (dynamicGeometryType == DynamicGeometryType.PARTIAL)
            throwException("Block \"" + blockName + "\" is PARTIAL, which is reserved for cells subdivided into "
                    + "sub-blocks: declare the block FULL and subdivide it in the world instead.");

        // Rotation
        BlockRotationType blockRotationType = ArpgUtility.getEnum(
                blockArpg, WorldSetting.BLOCK_KEY_ROTATION, BlockRotationType.class, BlockRotationType.NONE);

        // Natural
        boolean natural = ArpgUtility.getBoolean(blockArpg, WorldSetting.BLOCK_KEY_NATURAL, false);

        // Material
        int materialID = WorldSetting.BLOCK_MATERIAL_NONE;

        if (blockArpg.has(WorldSetting.BLOCK_KEY_MATERIAL))
            materialID = materialManager.getMaterialIDFromMaterialName(
                    ArpgUtility.validateString(blockArpg, WorldSetting.BLOCK_KEY_MATERIAL));

        // Textures
        int[] textures = new int[Direction3Vector.LENGTH];
        int sharedTileID = WorldSetting.BLOCK_TEXTURE_UNDEFINED;

        if (blockArpg.has(WorldSetting.BLOCK_KEY_TEXTURE))
            sharedTileID = textureManager.getTextureHandleFromTextureName(
                    ArpgUtility.validateString(blockArpg, WorldSetting.BLOCK_KEY_TEXTURE)).getTileID();

        for (Direction3Vector direction3Vector : Direction3Vector.VALUES) {

            String faceKey = WorldSetting.BLOCK_KEY_FACE_TEXTURES[direction3Vector.ordinal()];

            textures[direction3Vector.ordinal()] = blockArpg.has(faceKey)
                    ? textureManager.getTextureHandleFromTextureName(
                            ArpgUtility.validateString(blockArpg, faceKey)).getTileID()
                    : sharedTileID;
        }

        fillUndefinedFaces(textures);

        // Map Colors
        int[] faceMapColors = resolveFaceMapColors(textures);

        // Breaking
        int breakTier = ArpgUtility.getInt(blockArpg, WorldSetting.BLOCK_KEY_BREAK_TIER, 0);
        int durability = ArpgUtility.getInt(blockArpg, WorldSetting.BLOCK_KEY_DURABILITY, 1);

        short requiredToolTypeID = ItemSetting.TOOL_NONE;

        if (blockArpg.has(WorldSetting.BLOCK_KEY_REQUIRED_TOOL))
            requiredToolTypeID = toolTypeManager.getToolTypeIDFromToolTypeName(
                    ArpgUtility.validateString(blockArpg, WorldSetting.BLOCK_KEY_REQUIRED_TOOL));

        String itemTextureName = ArpgUtility.getString(
                blockArpg, WorldSetting.BLOCK_KEY_ITEM_TEXTURE, ItemSetting.BLOCK_ITEM_TEXTURE_NONE);

        if (isBreakableSolid(dynamicGeometryType, breakTier))
            validatePieceSource(blockName, requiredToolTypeID, itemTextureName);
        else if (!itemTextureName.isEmpty())
            throwException("Block \"" + blockName + "\" names an \"item_texture\" but cannot be broken into pieces.");

        // Physics
        float viscosity = WorldSetting.BLOCK_VISCOSITY_UNDEFINED;

        if (dynamicGeometryType == DynamicGeometryType.LIQUID)
            viscosity = ArpgUtility.validateFloat(blockArpg, WorldSetting.BLOCK_KEY_VISCOSITY);
        else
            viscosity = ArpgUtility.getFloat(blockArpg, WorldSetting.BLOCK_KEY_VISCOSITY, viscosity);

        // Sound
        SoundSurfaceStruct soundSurfaceStruct = soundCueManager.getSurfaceStruct(
                ArpgUtility.getString(blockArpg, WorldSetting.BLOCK_KEY_SOUND, SoundSetting.SOUND_SURFACE_NONE));

        // Construct
        BlockData blockData = new BlockData(
                blockName, localName, blockID,
                dynamicGeometryType, blockRotationType, natural,
                materialID,
                textures[Direction3Vector.NORTH.ordinal()],
                textures[Direction3Vector.EAST.ordinal()],
                textures[Direction3Vector.SOUTH.ordinal()],
                textures[Direction3Vector.WEST.ordinal()],
                textures[Direction3Vector.UP.ordinal()],
                textures[Direction3Vector.DOWN.ordinal()],
                faceMapColors,
                breakTier, requiredToolTypeID, durability,
                itemTextureName,
                viscosity,
                soundSurfaceStruct);

        BlockHandle blockHandle = create(BlockHandle.class);

        blockHandle.constructor(blockData);

        return blockHandle;
    }

    // Map Colors \\

    private int[] resolveFaceMapColors(int[] textures) {

        int[] faceMapColors = new int[Direction3Vector.LENGTH];

        for (int i = 0; i < Direction3Vector.LENGTH; i++)
            faceMapColors[i] = textures[i] != WorldSetting.BLOCK_TEXTURE_UNDEFINED
                    ? textureManager.getTextureHandleFromTileID(textures[i]).getAverageColor()
                    : WorldSetting.BLOCK_MAP_COLOR_UNDEFINED;

        return faceMapColors;
    }

    // Breaking \\

    private boolean isBreakableSolid(DynamicGeometryType dynamicGeometryType, int breakTier) {
        return breakTier >= 0
                && dynamicGeometryType != DynamicGeometryType.NONE
                && dynamicGeometryType != DynamicGeometryType.LIQUID;
    }

    private void validatePieceSource(String blockName, short requiredToolTypeID, String itemTextureName) {

        if (requiredToolTypeID == ItemSetting.TOOL_NONE)
            throwException("Breakable block \"" + blockName + "\" must name the \"required_tool\" that breaks it.");

        if (itemTextureName.isEmpty())
            throwException("Breakable block \"" + blockName + "\" must name the \"item_texture\" its block piece "
                    + "is drawn with — a texture from the item texture array.");

        textureManager.getTileIDFromTextureName(itemTextureName);
    }

    // Utility \\

    private void fillUndefinedFaces(int[] textures) {

        int lastDefined = WorldSetting.BLOCK_TEXTURE_UNDEFINED;

        for (int i = 0; i < textures.length && lastDefined == WorldSetting.BLOCK_TEXTURE_UNDEFINED; i++)
            lastDefined = textures[i];

        if (lastDefined == WorldSetting.BLOCK_TEXTURE_UNDEFINED)
            return;

        for (int i = 0; i < textures.length; i++) {

            if (textures[i] == WorldSetting.BLOCK_TEXTURE_UNDEFINED)
                textures[i] = lastDefined;
            else
                lastDefined = textures[i];
        }
    }
}