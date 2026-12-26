package application.bootstrap.worldpipeline.blockmanager;

import java.io.File;

import application.bootstrap.geometrypipeline.dynamicgeometrymanager.DynamicGeometryType;
import application.bootstrap.itempipeline.ItemSetting;
import application.bootstrap.itempipeline.tooltypemanager.ToolTypeManager;
import application.bootstrap.progressionpipeline.util.ValueMapStruct;
import application.bootstrap.shaderpipeline.materialmanager.MaterialManager;
import application.bootstrap.shaderpipeline.texturemanager.TextureManager;
import application.bootstrap.soundpipeline.SoundSetting;
import application.bootstrap.soundpipeline.soundcue.SoundSurfaceStruct;
import application.bootstrap.soundpipeline.soundcuemanager.SoundCueManager;
import application.bootstrap.universepipeline.UniverseSetting;
import application.bootstrap.universepipeline.substancemanager.SubstanceManager;
import application.bootstrap.worldpipeline.WorldSetting;
import application.bootstrap.worldpipeline.block.BlockData;
import application.bootstrap.worldpipeline.block.BlockHandle;
import application.bootstrap.worldpipeline.block.BlockRotationType;
import application.bootstrap.worldpipeline.block.BlockSide;
import engine.root.BuilderPackage;
import engine.root.EngineSetting;
import engine.util.arpg.ArpgArrayStruct;
import engine.util.arpg.ArpgObjectStruct;
import engine.util.arpg.ArpgUtility;
import engine.util.io.FileUtility;
import engine.util.mathematics.extras.Direction3Vector;
import it.unimi.dsi.fastutil.objects.Object2ObjectOpenHashMap;
import it.unimi.dsi.fastutil.objects.ObjectArrayList;

class BlockBuilder extends BuilderPackage {

    /*
     * Parses block ARPG into BlockData wrapped in a BlockHandle, validating
     * geometry type, textures, durability, tooling and, for liquids, viscosity.
     * Each face's map color is its texture's average albedo, and undefined on
     * an untextured face.
     * Every breakable solid block must name the tool that breaks it, the item
     * texture its block piece is drawn with and the substances it is made of,
     * since breaking it hands those pieces out. "sound" names the surface it sounds with when stepped
     * on, worked, broken and set down, none when it is left out. An entry
     * naming "outside" and "inside" finishes is a two-sided block kind: it is
     * built after the file's plain blocks into one block for every pairing of
     * an outside finish with an inside one, each finish a plain block of the
     * same file. Each face shows the texture of the finish its "faces" name
     * for it, and the pairing breaks, sounds and drops as its outside finish
     * does. Bootstrap only.
     */

    // Internal
    private BlockManager blockManager;
    private TextureManager textureManager;
    private MaterialManager materialManager;
    private ToolTypeManager toolTypeManager;
    private SoundCueManager soundCueManager;
    private SubstanceManager substanceManager;

    // Internal \\

    @Override
    protected void get() {

        this.blockManager = get(BlockManager.class);
        this.textureManager = get(TextureManager.class);
        this.materialManager = get(MaterialManager.class);
        this.toolTypeManager = get(ToolTypeManager.class);
        this.soundCueManager = get(SoundCueManager.class);
        this.substanceManager = get(SubstanceManager.class);
    }

    // Build \\

    ObjectArrayList<BlockHandle> build(File file, File root) {

        String pathPrefix = FileUtility.getPathWithFileNameWithoutExtension(root, file);
        ArpgObjectStruct rootArpg = ArpgUtility.loadObject(file);
        ArpgArrayStruct blocksArpg = ArpgUtility.validateArray(rootArpg, WorldSetting.BLOCK_KEY_BLOCKS);

        ObjectArrayList<BlockHandle> blocks = new ObjectArrayList<>();
        Object2ObjectOpenHashMap<String, BlockHandle> blockName2BlockHandle = new Object2ObjectOpenHashMap<>();

        for (int i = 0; i < blocksArpg.size(); i++) {

            ArpgObjectStruct blockArpg = blocksArpg.get(i).getAsObject();

            if (blockArpg.has(WorldSetting.BLOCK_KEY_OUTSIDE))
                continue;

            BlockHandle blockHandle = parseBlock(blockArpg, pathPrefix);

            blocks.add(blockHandle);
            blockName2BlockHandle.put(blockHandle.getBlockName(), blockHandle);
        }

        for (int i = 0; i < blocksArpg.size(); i++) {

            ArpgObjectStruct blockArpg = blocksArpg.get(i).getAsObject();

            if (blockArpg.has(WorldSetting.BLOCK_KEY_OUTSIDE))
                parseSidedBlocks(blockArpg, pathPrefix, blockName2BlockHandle, blocks);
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
        ValueMapStruct makeupValueMapStruct = ValueMapStruct.EMPTY;

        if (isBreakableSolid(dynamicGeometryType, breakTier)) {
            validatePieceSource(blockName, requiredToolTypeID, itemTextureName);
            makeupValueMapStruct = substanceManager.parseMakeup(blockArpg, "Block \"" + blockName + "\" makeup");
        } else if (!itemTextureName.isEmpty() || blockArpg.has(UniverseSetting.MAKEUP_KEY_MADE_OF))
            throwException("Block \"" + blockName + "\" names an \"item_texture\" or what it is \"made_of\" but "
                    + "cannot be broken into pieces.");

        // Physics
        float viscosity = WorldSetting.BLOCK_VISCOSITY_UNDEFINED;

        if (dynamicGeometryType == DynamicGeometryType.LIQUID)
            viscosity = ArpgUtility.validateFloat(blockArpg, WorldSetting.BLOCK_KEY_VISCOSITY);
        else
            viscosity = ArpgUtility.getFloat(blockArpg, WorldSetting.BLOCK_KEY_VISCOSITY, viscosity);

        // Melting
        float meltTemperature = 0f;
        float meltRate = 0f;

        if (blockArpg.has(WorldSetting.BLOCK_KEY_MELTS)) {

            ArpgObjectStruct meltsArpg = ArpgUtility.validateObject(blockArpg, WorldSetting.BLOCK_KEY_MELTS);

            meltTemperature = ArpgUtility.validateFloat(meltsArpg, WorldSetting.BLOCK_KEY_MELTS_TEMPERATURE);
            meltRate = ArpgUtility.validateFloat(meltsArpg, WorldSetting.BLOCK_KEY_MELTS_RATE);
        }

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
                makeupValueMapStruct,
                viscosity,
                meltTemperature, meltRate,
                soundSurfaceStruct);

        BlockHandle blockHandle = create(BlockHandle.class);

        blockHandle.constructor(blockData);

        return blockHandle;
    }

    // Sided \\

    private void parseSidedBlocks(
            ArpgObjectStruct kindArpg,
            String pathPrefix,
            Object2ObjectOpenHashMap<String, BlockHandle> blockName2BlockHandle,
            ObjectArrayList<BlockHandle> blocks) {

        String kindName = ArpgUtility.validateString(kindArpg, WorldSetting.BLOCK_KEY_NAME);
        BlockRotationType blockRotationType = ArpgUtility.getEnum(
                kindArpg, WorldSetting.BLOCK_KEY_ROTATION, BlockRotationType.class, BlockRotationType.NONE);
        int materialID = kindArpg.has(WorldSetting.BLOCK_KEY_MATERIAL)
                ? materialManager.getMaterialIDFromMaterialName(
                        ArpgUtility.validateString(kindArpg, WorldSetting.BLOCK_KEY_MATERIAL))
                : WorldSetting.BLOCK_MATERIAL_NONE;
        BlockSide[] blockSides = parseFaces(
                ArpgUtility.validateObject(kindArpg, WorldSetting.BLOCK_KEY_FACES), kindName);
        ArpgArrayStruct outsidesArpg = ArpgUtility.validateArray(kindArpg, WorldSetting.BLOCK_KEY_OUTSIDE);
        ArpgArrayStruct insidesArpg = ArpgUtility.validateArray(kindArpg, WorldSetting.BLOCK_KEY_INSIDE);

        for (int i = 0; i < outsidesArpg.size(); i++) {

            BlockHandle outsideBlockHandle =
                    resolveFinish(outsidesArpg.get(i).getAsString(), kindName, blockName2BlockHandle);

            for (int j = 0; j < insidesArpg.size(); j++)
                blocks.add(buildSidedBlock(
                        pathPrefix, kindName, blockRotationType, materialID, blockSides,
                        outsideBlockHandle,
                        resolveFinish(insidesArpg.get(j).getAsString(), kindName, blockName2BlockHandle)));
        }
    }

    private BlockSide[] parseFaces(ArpgObjectStruct facesArpg, String kindName) {

        BlockSide[] blockSides = new BlockSide[Direction3Vector.LENGTH];

        for (Direction3Vector direction3Vector : Direction3Vector.VALUES) {

            String faceKey = WorldSetting.BLOCK_KEY_SIDED_FACES[direction3Vector.ordinal()];

            if (!facesArpg.has(faceKey))
                throwException("Sided block \"" + kindName + "\" names no finish for its \"" + faceKey
                        + "\" face — every face of a sided block shows its outside or its inside.");

            blockSides[direction3Vector.ordinal()] =
                    ArpgUtility.toEnum(ArpgUtility.validateString(facesArpg, faceKey), BlockSide.class);
        }

        return blockSides;
    }

    private BlockHandle resolveFinish(
            String finishName,
            String kindName,
            Object2ObjectOpenHashMap<String, BlockHandle> blockName2BlockHandle) {

        BlockHandle blockHandle = blockName2BlockHandle.get(finishName);

        if (blockHandle == null)
            throwException("Sided block \"" + kindName + "\" names the finish \"" + finishName
                    + "\", which is no plain block of its own file.");

        return blockHandle;
    }

    private BlockHandle buildSidedBlock(
            String pathPrefix,
            String kindName,
            BlockRotationType blockRotationType,
            int materialID,
            BlockSide[] blockSides,
            BlockHandle outsideBlockHandle,
            BlockHandle insideBlockHandle) {

        String localName = outsideBlockHandle.getLocalName() + WorldSetting.BLOCK_SIDED_NAME_SEPARATOR + kindName
                + WorldSetting.BLOCK_SIDED_LINING_SEPARATOR + insideBlockHandle.getLocalName();
        String blockName = pathPrefix + EngineSetting.PATH_SEPARATOR + localName;
        short blockID = blockManager.registerBlockName(blockName);
        int[] textures = new int[Direction3Vector.LENGTH];

        for (Direction3Vector direction3Vector : Direction3Vector.VALUES)
            textures[direction3Vector.ordinal()] = (blockSides[direction3Vector.ordinal()] == BlockSide.OUTSIDE
                    ? outsideBlockHandle
                    : insideBlockHandle).getTextureForFace(direction3Vector);

        BlockData blockData = new BlockData(
                blockName, localName, blockID,
                DynamicGeometryType.FULL, blockRotationType, false,
                materialID,
                textures[Direction3Vector.NORTH.ordinal()],
                textures[Direction3Vector.EAST.ordinal()],
                textures[Direction3Vector.SOUTH.ordinal()],
                textures[Direction3Vector.WEST.ordinal()],
                textures[Direction3Vector.UP.ordinal()],
                textures[Direction3Vector.DOWN.ordinal()],
                resolveFaceMapColors(textures),
                outsideBlockHandle.getBreakTier(),
                outsideBlockHandle.getRequiredToolTypeID(),
                outsideBlockHandle.getDurability(),
                outsideBlockHandle.getItemTextureName(),
                outsideBlockHandle.getMakeup(),
                WorldSetting.BLOCK_VISCOSITY_UNDEFINED,
                outsideBlockHandle.getMeltTemperature(),
                outsideBlockHandle.getMeltRate(),
                outsideBlockHandle.getSoundSurface());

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