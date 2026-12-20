package editor.bootstrap.sceneassetspipeline.sceneassetsmanager;

import application.bootstrap.physicspipeline.util.BlockCastStruct;
import application.bootstrap.shaderpipeline.material.MaterialHandle;
import application.bootstrap.shaderpipeline.materialmanager.MaterialManager;
import application.bootstrap.shaderpipeline.texture.TextureHandle;
import application.bootstrap.shaderpipeline.texturemanager.TextureManager;
import application.bootstrap.worldpipeline.biome.BiomeHandle;
import application.bootstrap.worldpipeline.biomemanager.BiomeManager;
import application.bootstrap.worldpipeline.block.BlockHandle;
import application.bootstrap.worldpipeline.blockmanager.BlockManager;
import editor.bootstrap.infopipeline.InfoSetting;
import editor.bootstrap.sceneassetspipeline.SceneAssetsSetting;
import editor.bootstrap.sceneassetspipeline.sceneassets.SceneAssetKind;
import editor.bootstrap.sceneassetspipeline.sceneassets.SceneAssetRowStruct;
import editor.bootstrap.sceneassetspipeline.sceneassets.SceneAssetSectionStruct;
import engine.root.BranchPackage;
import engine.root.EngineSetting;
import engine.util.arpg.ArpgUtility;
import engine.util.mathematics.extras.Coordinate2Long;
import engine.util.mathematics.extras.Direction3Vector;
import it.unimi.dsi.fastutil.ints.Int2IntOpenHashMap;
import it.unimi.dsi.fastutil.ints.Int2ObjectOpenHashMap;
import it.unimi.dsi.fastutil.ints.IntOpenHashSet;
import it.unimi.dsi.fastutil.shorts.ShortIterator;
import it.unimi.dsi.fastutil.shorts.ShortOpenHashSet;

class SceneAssetsRowBranch extends BranchPackage {

    /*
     * Turns what the Dev window shows into the Scene Assets tab's rows. The
     * block pointed at is told in full: the block, the biome its chunk lies
     * in, the face the ray hit with its texture, every face's texture and
     * the pack it comes from, the block's material and that material's
     * shader, and the cell it stands in. What a scan saw is told section by
     * section in name order: each block with its material, each biome, each
     * texture its blocks' faces use with its pack and the first block using
     * it, each material with its shader, and each shader with how many of
     * those materials it draws. A block, biome, material or shader row names
     * its content so the Info Panel can open it; a block's file is the part
     * of its name before its own.
     */

    // Internal
    private BlockManager blockManager;
    private BiomeManager biomeManager;
    private TextureManager textureManager;
    private MaterialManager materialManager;

    // Scratch
    private Int2ObjectOpenHashMap<String> tileID2FirstBlock;
    private Int2IntOpenHashMap tileID2BlockCount;
    private IntOpenHashSet materialIDs;
    private Int2IntOpenHashMap shaderID2MaterialCount;
    private Int2ObjectOpenHashMap<String> shaderID2ShaderName;

    // Internal \\

    @Override
    protected void create() {

        // Scratch
        this.tileID2FirstBlock = new Int2ObjectOpenHashMap<>();
        this.tileID2BlockCount = new Int2IntOpenHashMap();
        this.materialIDs = new IntOpenHashSet();
        this.shaderID2MaterialCount = new Int2IntOpenHashMap();
        this.shaderID2ShaderName = new Int2ObjectOpenHashMap<>();
    }

    @Override
    protected void get() {

        this.blockManager = get(BlockManager.class);
        this.biomeManager = get(BiomeManager.class);
        this.textureManager = get(TextureManager.class);
        this.materialManager = get(MaterialManager.class);
    }

    // Pointed \\

    void describePointed(
            SceneAssetSectionStruct sceneAssetSectionStruct,
            BlockCastStruct blockCastStruct,
            BiomeHandle biomeHandle) {

        BlockHandle blockHandle = blockCastStruct.getBlock();
        Direction3Vector face = blockCastStruct.getHitFace();

        sceneAssetSectionStruct.clear();
        sceneAssetSectionStruct.add(blockRow(SceneAssetsSetting.SCENE_ASSETS_ROW_BLOCK, blockHandle));
        sceneAssetSectionStruct.add(biomeRow(SceneAssetsSetting.SCENE_ASSETS_ROW_BIOME, biomeHandle));
        sceneAssetSectionStruct.add(textRow(SceneAssetsSetting.SCENE_ASSETS_ROW_FACE, String.format(
                SceneAssetsSetting.SCENE_ASSETS_FORMAT_FACE, ArpgUtility.toEnumName(face),
                describeTile(blockHandle, face))));

        for (int i = 0; i < Direction3Vector.VALUES.length; i++) {

            Direction3Vector each = Direction3Vector.VALUES[i];

            sceneAssetSectionStruct.add(textRow(String.format(SceneAssetsSetting.SCENE_ASSETS_FORMAT_FACE_TEXTURE,
                    ArpgUtility.toEnumName(each)), describeTile(blockHandle, each)));
        }

        if (blockHandle.getMaterialID() != EngineSetting.INDEX_NOT_FOUND) {

            MaterialHandle materialHandle =
                    materialManager.getMaterialHandleFromMaterialID(blockHandle.getMaterialID());

            sceneAssetSectionStruct.add(materialRow(SceneAssetsSetting.SCENE_ASSETS_ROW_MATERIAL, materialHandle));
            sceneAssetSectionStruct
                    .add(shaderRow(SceneAssetsSetting.SCENE_ASSETS_ROW_SHADER,
                    materialHandle.getShaderHandle().getShaderName(),
                    materialHandle.getShaderHandle().getShaderName()));
        }

        sceneAssetSectionStruct
                .add(textRow(SceneAssetsSetting.SCENE_ASSETS_ROW_CELL,
                String.format(SceneAssetsSetting.SCENE_ASSETS_FORMAT_CELL,
                Coordinate2Long.unpackX(blockCastStruct.getChunkCoordinate()) * EngineSetting.CHUNK_SIZE
                + blockCastStruct.getBlockX(),
                blockCastStruct.getSubChunkY() * EngineSetting.CHUNK_SIZE + blockCastStruct.getBlockY(),
                Coordinate2Long.unpackY(blockCastStruct.getChunkCoordinate()) * EngineSetting.CHUNK_SIZE
                + blockCastStruct.getBlockZ())));
    }

    // The ray met nothing within reach
    void describeNothing(SceneAssetSectionStruct sceneAssetSectionStruct) {

        sceneAssetSectionStruct.clear();
        sceneAssetSectionStruct
                .add(textRow(SceneAssetsSetting.SCENE_ASSETS_TEXT_NOTHING_POINTED,
                SceneAssetsSetting.SCENE_ASSETS_TEXT_EMPTY));
    }

    // Seen \\

    void describeSeen(SceneAssetSectionStruct[] sections, ShortOpenHashSet blockIDs, ShortOpenHashSet biomeIDs) {

        SceneAssetSectionStruct blocksSceneAssetSectionStruct = sections[SceneAssetKind.BLOCKS.ordinal()];
        SceneAssetSectionStruct biomesSceneAssetSectionStruct = sections[SceneAssetKind.BIOMES.ordinal()];

        blocksSceneAssetSectionStruct.clear();
        biomesSceneAssetSectionStruct.clear();
        tileID2FirstBlock.clear();
        tileID2BlockCount.clear();
        materialIDs.clear();

        for (ShortIterator it = blockIDs.iterator(); it.hasNext(); ) {

            BlockHandle blockHandle = blockManager.getBlockHandleFromBlockID(it.nextShort());

            blocksSceneAssetSectionStruct.add(blockRow(blockHandle.getBlockName(), blockHandle));
            gatherBlock(blockHandle);
        }

        for (ShortIterator it = biomeIDs.iterator(); it.hasNext(); ) {

            BiomeHandle biomeHandle = biomeManager.getBiomeHandleFromBiomeID(it.nextShort());

            biomesSceneAssetSectionStruct.add(biomeRow(biomeHandle.getBiomeName(), biomeHandle));
        }

        describeTextures(sections[SceneAssetKind.TEXTURES.ordinal()]);
        describeMaterials(sections[SceneAssetKind.MATERIALS.ordinal()], sections[SceneAssetKind.SHADERS.ordinal()]);

        for (int i = 0; i < sections.length; i++)
            if (sections[i].getKind() != SceneAssetKind.POINTED)
                sections[i].sort();
    }

    private void gatherBlock(BlockHandle blockHandle) {

        for (int i = 0; i < Direction3Vector.VALUES.length; i++) {

            int tileID = blockHandle.getTextureForFace(Direction3Vector.VALUES[i]);

            if (tileID == EngineSetting.INDEX_NOT_FOUND || isTileOnEarlierFace(blockHandle, i, tileID))
                continue;

            tileID2FirstBlock.putIfAbsent(tileID, blockHandle.getBlockName());
            tileID2BlockCount.addTo(tileID, 1);
        }

        if (blockHandle.getMaterialID() != EngineSetting.INDEX_NOT_FOUND)
            materialIDs.add(blockHandle.getMaterialID());
    }

    private boolean isTileOnEarlierFace(BlockHandle blockHandle, int face, int tileID) {

        for (int i = 0; i < face; i++)
            if (blockHandle.getTextureForFace(Direction3Vector.VALUES[i]) == tileID)
                return true;

        return false;
    }

    private void describeTextures(SceneAssetSectionStruct texturesSceneAssetSectionStruct) {

        texturesSceneAssetSectionStruct.clear();

        for (Int2IntOpenHashMap.Entry entry : tileID2BlockCount.int2IntEntrySet()) {

            TextureHandle textureHandle = textureManager.getTextureHandleFromTileID(entry.getIntKey());
            String firstBlock = tileID2FirstBlock.get(entry.getIntKey());
            int count = entry.getIntValue();

            texturesSceneAssetSectionStruct.add(textRow(textureHandle.getTileName(), count > 1
                    ? String.format(SceneAssetsSetting.SCENE_ASSETS_FORMAT_TEXTURE_BLOCKS,
                            textureHandle.getArrayName(), firstBlock, count - 1)
                    : String.format(SceneAssetsSetting.SCENE_ASSETS_FORMAT_TEXTURE_BLOCK,
                            textureHandle.getArrayName(), firstBlock)));
        }
    }

    private void describeMaterials(
            SceneAssetSectionStruct materialsSceneAssetSectionStruct,
            SceneAssetSectionStruct shadersSceneAssetSectionStruct) {

        materialsSceneAssetSectionStruct.clear();
        shadersSceneAssetSectionStruct.clear();
        shaderID2MaterialCount.clear();
        shaderID2ShaderName.clear();

        for (int materialID : materialIDs) {

            MaterialHandle materialHandle = materialManager.getMaterialHandleFromMaterialID(materialID);
            int shaderID = materialHandle.getShaderHandle().getShaderID();

            materialsSceneAssetSectionStruct.add(materialRow(materialHandle.getMaterialName(), materialHandle));
            shaderID2MaterialCount.addTo(shaderID, 1);
            shaderID2ShaderName.put(shaderID, materialHandle.getShaderHandle().getShaderName());
        }

        for (Int2IntOpenHashMap.Entry entry : shaderID2MaterialCount.int2IntEntrySet())
            shadersSceneAssetSectionStruct
                    .add(shaderRow(shaderID2ShaderName.get(entry.getIntKey()), shaderID2ShaderName.get(
                    entry.getIntKey()), String.format(SceneAssetsSetting.SCENE_ASSETS_FORMAT_SHADER_MATERIALS,
                    entry.getIntValue())));
    }

    // Rows \\

    private String describeTile(BlockHandle blockHandle, Direction3Vector face) {

        int tileID = blockHandle.getTextureForFace(face);

        if (tileID == EngineSetting.INDEX_NOT_FOUND)
            return SceneAssetsSetting.SCENE_ASSETS_TEXT_NO_TEXTURE;

        TextureHandle textureHandle = textureManager.getTextureHandleFromTileID(tileID);

        return String
                .format(SceneAssetsSetting.SCENE_ASSETS_FORMAT_TILE, textureHandle.getTileName(),
                textureHandle.getArrayName());
    }

    private SceneAssetRowStruct blockRow(String label, BlockHandle blockHandle) {

        String blockName = blockHandle.getBlockName();
        int separator = blockName.lastIndexOf(EngineSetting.PATH_SEPARATOR);

        return new SceneAssetRowStruct(
                label,
                label.equals(blockName) ? describeMaterial(blockHandle) : blockName,
                InfoSetting.INFO_SCHEMA_BLOCKS,
                separator < 0 ? blockName : blockName.substring(0, separator),
                blockHandle.getLocalName());
    }

    private String describeMaterial(BlockHandle blockHandle) {
        return blockHandle.getMaterialID() != EngineSetting.INDEX_NOT_FOUND
                ? materialManager.getMaterialHandleFromMaterialID(blockHandle.getMaterialID()).getMaterialName()
                : SceneAssetsSetting.SCENE_ASSETS_TEXT_EMPTY;
    }

    private SceneAssetRowStruct biomeRow(String label, BiomeHandle biomeHandle) {
        return new SceneAssetRowStruct(
                label,
                label.equals(biomeHandle.getBiomeName()) ? SceneAssetsSetting.SCENE_ASSETS_TEXT_EMPTY
                : biomeHandle.getBiomeName(),
                InfoSetting.INFO_SCHEMA_BIOMES,
                biomeHandle.getBiomeName(),
                biomeHandle.getBiomeName());
    }

    private SceneAssetRowStruct materialRow(String label, MaterialHandle materialHandle) {
        return new SceneAssetRowStruct(
                label,
                label.equals(materialHandle.getMaterialName())
                        ? materialHandle.getShaderHandle().getShaderName()
                        : materialHandle.getMaterialName(),
                InfoSetting.INFO_SCHEMA_MATERIALS,
                materialHandle.getMaterialName(),
                materialHandle.getMaterialName());
    }

    private SceneAssetRowStruct shaderRow(String label, String shaderName, String value) {
        return new SceneAssetRowStruct(label, value, InfoSetting.INFO_SCHEMA_SHADERS, shaderName, shaderName);
    }

    private SceneAssetRowStruct textRow(String label, String value) {
        return new SceneAssetRowStruct(label, value, null, null, null);
    }
}
