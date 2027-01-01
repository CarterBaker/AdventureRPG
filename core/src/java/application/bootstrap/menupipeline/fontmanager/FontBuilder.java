package application.bootstrap.menupipeline.fontmanager;

import java.awt.Graphics2D;
import java.awt.image.BufferedImage;
import java.io.File;

import application.bootstrap.menupipeline.MenuSetting;
import application.bootstrap.menupipeline.font.FontHandle;
import application.bootstrap.menupipeline.font.FontTileData;
import application.bootstrap.menupipeline.font.GlyphMetricStruct;
import application.bootstrap.shaderpipeline.ShaderSetting;
import application.bootstrap.shaderpipeline.materialmanager.MaterialManager;
import application.bootstrap.shaderpipeline.texture.TextureArrayStruct;
import application.bootstrap.shaderpipeline.texture.TextureAtlasStruct;
import application.bootstrap.shaderpipeline.texture.TextureHandle;
import application.bootstrap.shaderpipeline.texture.TextureTileStruct;
import application.bootstrap.shaderpipeline.texturemanager.TextureManager;
import engine.assets.atlas.AtlasUtility;
import engine.root.BuilderPackage;
import it.unimi.dsi.fastutil.ints.Int2ObjectOpenHashMap;
import it.unimi.dsi.fastutil.objects.ObjectArrayList;

class FontBuilder extends BuilderPackage {

    /*
     * Builds FontHandles straight from TTF and OTF files using MenuSetting defaults: rasterizes glyphs, packs them
     * into an atlas, uploads it as a single-layer texture array registered with TextureManager, and builds the glyph
     * metric table. An italic file shares the font's atlas, its glyphs set apart by FONT_ITALIC_GLYPHS, so a line may
     * change between the two and still be one draw.
     */

    // Internal
    private MaterialManager materialManager;
    private TextureManager textureManager;

    // Internal \\

    @Override
    protected void get() {

        this.materialManager = get(MaterialManager.class);
        this.textureManager = get(TextureManager.class);
    }

    // Build \\

    FontHandle build(String name, File fontFile, File italicFile) {

        int size = MenuSetting.FONT_RASTER_SIZE;
        String charset = MenuSetting.FONT_DEFAULT_CHARSET;

        ObjectArrayList<FontTileData> tiles = new ObjectArrayList<>();

        FontRasterizerUtility.rasterize(fontFile, size, charset, 0, this, tiles);

        if (italicFile != null)
            FontRasterizerUtility.rasterize(
                    italicFile, size, charset, MenuSetting.FONT_ITALIC_GLYPHS, this, tiles);

        if (tiles.isEmpty())
            throwException("[FontManager] No glyphs rasterized for font: " + name);

        ObjectArrayList<TextureTileStruct> tileStructs = buildTileStructs(tiles, name);

        int atlasPixelSize = AtlasUtility.pack(tileStructs, MenuSetting.FONT_ATLAS_GUTTER_PIXELS);
        TextureArrayStruct textureArrayStruct = buildArrayStruct(name, atlasPixelSize, tileStructs, tiles);

        int gpuHandle = FontGLSLUtility.pushTextureArray(textureArrayStruct.getRawImageArray());

        textureManager.register(textureArrayStruct, gpuHandle);

        textureArrayStruct.clearAtlases();

        for (int i = 0; i < tileStructs.size(); i++)
            tileStructs.get(i).clearImages();

        int materialID = materialManager.getMaterialIDFromMaterialName(
                MenuSetting.FONT_DEFAULT_MATERIAL);

        Int2ObjectOpenHashMap<GlyphMetricStruct> glyphs = new Int2ObjectOpenHashMap<>(tiles.size());
        Int2ObjectOpenHashMap<TextureHandle> glyphHandles = new Int2ObjectOpenHashMap<>(tiles.size());

        for (int i = 0; i < tiles.size(); i++) {

            FontTileData fontTileData = tiles.get(i);
            String tileName =
                    name + ShaderSetting.TEXTURE_TILE_NAME_SEPARATOR
                    + new String(Character.toChars(fontTileData.getCodepoint()));
            TextureHandle glyphTextureHandle = textureManager.getTextureHandleFromTextureName(tileName);

            glyphs.put(fontTileData.getCodepoint(), new GlyphMetricStruct(
                    fontTileData.getTileWidth(), fontTileData.getTileHeight(),
                    fontTileData.getBearingX(), fontTileData.getBearingY(),
                    fontTileData.getAdvance()));

            glyphHandles.put(fontTileData.getCodepoint(), glyphTextureHandle);

            fontTileData.clearImage();
        }

        TextureHandle atlasTextureHandle = textureManager.getTextureHandleFromArrayName(name);

        FontHandle fontHandle = create(FontHandle.class);

        fontHandle.constructor(name, atlasTextureHandle, materialID, atlasPixelSize, size, glyphs, glyphHandles);

        return fontHandle;
    }

    // Tiles \\

    private ObjectArrayList<TextureTileStruct> buildTileStructs(
            ObjectArrayList<FontTileData> tiles,
            String fontName) {

        ObjectArrayList<TextureTileStruct> structs = new ObjectArrayList<>(tiles.size());

        for (int i = 0; i < tiles.size(); i++) {

            FontTileData fontTileData = tiles.get(i);
            String tileName =
                    fontName + ShaderSetting.TEXTURE_TILE_NAME_SEPARATOR
                    + new String(Character.toChars(fontTileData.getCodepoint()));

            TextureTileStruct textureTileStruct = new TextureTileStruct(
                    tileName,
                    fontName,
                    1);

            textureTileStruct.setImage(fontTileData.getImage(), 0);
            structs.add(textureTileStruct);
        }

        return structs;
    }

    // Arrays \\

    private TextureArrayStruct buildArrayStruct(
            String name,
            int atlasPixelSize,
            ObjectArrayList<TextureTileStruct> tileStructs,
            ObjectArrayList<FontTileData> tiles) {

        BufferedImage canvas = new BufferedImage(
                atlasPixelSize, atlasPixelSize, BufferedImage.TYPE_INT_ARGB);
        Graphics2D g = canvas.createGraphics();

        for (int i = 0; i < tileStructs.size(); i++) {

            TextureTileStruct textureTileStruct = tileStructs.get(i);
            BufferedImage img = textureTileStruct.getImage(0);

            g.drawImage(
                    img,
                    textureTileStruct.getAtlasX(), textureTileStruct.getAtlasY(),
                    textureTileStruct.getAtlasX() + textureTileStruct.getTileWidth(),
                    textureTileStruct.getAtlasY() + textureTileStruct.getTileHeight(),
                    0, 0, img.getWidth(), img.getHeight(),
                    null);
        }

        g.dispose();

        TextureAtlasStruct atlasLayerTextureAtlasStruct = new TextureAtlasStruct(atlasPixelSize, canvas);
        TextureArrayStruct textureArrayStruct = new TextureArrayStruct(
                name,
                atlasPixelSize,
                new TextureAtlasStruct[] { atlasLayerTextureAtlasStruct });

        for (int i = 0; i < tileStructs.size(); i++)
            textureArrayStruct.registerTile(tileStructs.get(i));

        return textureArrayStruct;
    }

    // Utility \\

    FontTileData createFontTile() {
        return new FontTileData();
    }
}