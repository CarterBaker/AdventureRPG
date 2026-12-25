package editor.bootstrap.materialspipeline.materialsmanager;

import java.awt.Color;
import java.io.File;
import java.io.IOException;
import java.nio.file.Files;

import application.bootstrap.imagepipeline.imagedocument.ImageDocumentInstance;
import application.bootstrap.imagepipeline.imagemanager.ImageManager;
import application.bootstrap.imagepipeline.util.ImageColorUtility;
import application.bootstrap.shaderpipeline.texture.TextureHandle;
import application.bootstrap.shaderpipeline.texture.TextureSourceStruct;
import application.bootstrap.shaderpipeline.texturemanager.AliasLibraryStruct;
import application.bootstrap.shaderpipeline.texturemanager.AliasStruct;
import application.bootstrap.shaderpipeline.texturemanager.TextureBakeUtility;
import application.bootstrap.shaderpipeline.texturemanager.TextureManager;
import editor.bootstrap.charactereditorpipeline.CharacterEditorSetting;
import editor.bootstrap.imageeditorpipeline.ImageEditorSetting;
import editor.bootstrap.materialspipeline.MaterialsSetting;
import editor.bootstrap.materialspipeline.materials.MaterialDocumentInstance;
import engine.assets.image.Pixmap;
import engine.assets.image.PixmapUtility;
import engine.root.BranchPackage;
import engine.root.EngineSetting;
import it.unimi.dsi.fastutil.objects.Object2ObjectOpenHashMap;
import it.unimi.dsi.fastutil.objects.ObjectArrayList;

class MaterialSampleBranch extends BranchPackage {

    /*
     * Reads a material's maps texel by texel, the way a texturing tool lays
     * a material's channels: each map is the image file the material names
     * for it, else the image its texture holds for it, or one texel of the
     * map's default where there is neither, read between texels and
     * repeating beyond its edges, then shaped by the material's parameters —
     * the albedo coloured by the base colour, the normal's slope scaled by
     * its strength, roughness and metallic shifted by their offsets. The
     * images are read on first use and let go as soon as the material laid
     * no longer takes them. The Material Viewer reads the same images, each
     * map's handed on as an editor texture made again only when the image
     * behind it changes, so the viewer and the brush show one material.
     * Export writes every map so read, once across the base texture's size,
     * as a PNG apiece.
     */

    // Internal
    private TextureManager textureManager;
    private ImageManager imageManager;
    private MaterialDocumentBranch materialDocumentBranch;

    // Directory
    private File textureRoot;

    // Maps
    private Object2ObjectOpenHashMap<String, Pixmap[]> textureName2Maps;
    private Object2ObjectOpenHashMap<String, Pixmap> imagePath2Image;

    // Preview
    private ImageDocumentInstance[] previewDocuments;
    private Pixmap[] previewSources;

    // Scratch
    private ObjectArrayList<String> nameScratch;

    // Internal \\

    @Override
    protected void create() {

        // Directory
        this.textureRoot = new File(EngineSetting.BLOCK_TEXTURE_PATH);

        // Maps
        this.textureName2Maps = new Object2ObjectOpenHashMap<>();
        this.imagePath2Image = new Object2ObjectOpenHashMap<>();

        // Preview
        this.previewDocuments = new ImageDocumentInstance[CharacterEditorSetting.CHARACTER_PAINT_MAP_ALIASES.length];
        this.previewSources = new Pixmap[CharacterEditorSetting.CHARACTER_PAINT_MAP_ALIASES.length];

        // Scratch
        this.nameScratch = new ObjectArrayList<>();
    }

    @Override
    protected void get() {

        this.textureManager = get(TextureManager.class);
        this.imageManager = get(ImageManager.class);
        this.materialDocumentBranch = get(MaterialDocumentBranch.class);
    }

    // Maps \\

    private Pixmap resolveSource(MaterialDocumentInstance materialDocumentInstance, String textureName, int map) {

        if (materialDocumentInstance != null && materialDocumentInstance.hasMapImage(map))
            return resolveImage(materialDocumentInstance.getMapImage(map), map);

        return resolveMap(materialDocumentInstance != null ? materialDocumentInstance.resolveMapTexture(map)
                : textureName,
                map);
    }

    private Pixmap resolveMap(String textureName, int map) {

        Pixmap[] maps = textureName2Maps.get(textureName);

        if (maps == null) {
            maps = new Pixmap[CharacterEditorSetting.CHARACTER_PAINT_MAP_ALIASES.length];
            textureName2Maps.put(textureName, maps);
        }

        if (maps[map] == null)
            maps[map] = readMap(textureName, map);

        return maps[map];
    }

    Pixmap readMap(String textureName, int map) {

        AliasLibraryStruct aliasLibraryStruct = textureManager.getAliasLibrary();
        AliasStruct aliasStruct = aliasLibraryStruct.findAlias(CharacterEditorSetting.CHARACTER_PAINT_MAP_ALIASES[map]);
        TextureSourceStruct textureSourceStruct =
                TextureBakeUtility.collectTileSource(textureRoot, textureName, aliasLibraryStruct);

        for (int i = 0; i < textureSourceStruct.getSourceCount(); i++)
            if (textureSourceStruct.getAlias(i) == aliasStruct)
                return new Pixmap(textureSourceStruct.getFile(i));

        return createDefault(map);
    }

    private Pixmap resolveImage(String imagePath, int map) {

        Pixmap image = imagePath2Image.get(imagePath);

        if (image == null) {
            image = readImage(materialDocumentBranch.resolveImageFile(imagePath));
            imagePath2Image.put(imagePath, image != null ? image : createDefault(map));
        }

        return imagePath2Image.get(imagePath);
    }

    Pixmap readImage(File file) {

        if (!file.isFile())
            return null;

        try {
            return imageManager.decodeImage(Files.readAllBytes(file.toPath()));
        } catch (IOException e) {
            return null;
        }
    }

    private Pixmap createDefault(int map) {

        AliasStruct aliasStruct =
                textureManager.getAliasLibrary().findAlias(CharacterEditorSetting.CHARACTER_PAINT_MAP_ALIASES[map]);
        Pixmap blank = new Pixmap(1, 1, Pixmap.Format.RGBA8888);

        blank.drawPixel(0, 0, toRGBA(aliasStruct.getAliasColor()));

        return blank;
    }

    void retain(MaterialDocumentInstance materialDocumentInstance, String textureName) {

        nameScratch.clear();

        for (String readName : textureName2Maps.keySet())
            if (!isTextureTaken(materialDocumentInstance, textureName, readName))
                nameScratch.add(readName);

        for (int i = 0; i < nameScratch.size(); i++)
            release(textureName2Maps.remove(nameScratch.get(i)));

        nameScratch.clear();

        for (String readPath : imagePath2Image.keySet())
            if (!isImageTaken(materialDocumentInstance, readPath))
                nameScratch.add(readPath);

        for (int i = 0; i < nameScratch.size(); i++)
            imagePath2Image.remove(nameScratch.get(i)).dispose();
    }

    private boolean isTextureTaken(
            MaterialDocumentInstance materialDocumentInstance,
            String textureName,
            String readName) {

        if (materialDocumentInstance == null)
            return readName.equals(textureName);

        for (int m = 0; m < CharacterEditorSetting.CHARACTER_PAINT_MAP_ALIASES.length; m++)
            if (!materialDocumentInstance.hasMapImage(m)
                    && materialDocumentInstance.resolveMapTexture(m).equals(readName))
                return true;

        return false;
    }

    private boolean isImageTaken(MaterialDocumentInstance materialDocumentInstance, String readPath) {

        for (int m =
                0; materialDocumentInstance != null
                && m < CharacterEditorSetting.CHARACTER_PAINT_MAP_ALIASES.length; m++)
            if (materialDocumentInstance.getMapImage(m).equals(readPath))
                return true;

        return false;
    }

    void forgetImage(String imagePath) {

        Pixmap image = imagePath2Image.remove(imagePath);

        if (image != null)
            image.dispose();
    }

    private void release(Pixmap[] maps) {
        for (int m = 0; m < maps.length; m++)
            if (maps[m] != null)
                maps[m].dispose();
    }

    // Sample \\

    int sample(MaterialDocumentInstance materialDocumentInstance, String textureName, int map, float u, float v) {

        Pixmap image = resolveSource(materialDocumentInstance, textureName, map);
        int width = image.getWidth();
        int height = image.getHeight();
        float x = (u - (float) Math.floor(u)) * width - EngineSetting.CELL_CENTER_OFFSET;
        float y = ((1f - v) - (float) Math.floor(1f - v)) * height - EngineSetting.CELL_CENTER_OFFSET;
        int x0 = (int) Math.floor(x);
        int y0 = (int) Math.floor(y);
        float fx = x - x0;
        float fy = y - y0;
        int top = ImageColorUtility.mix(
                image.getPixel(Math.floorMod(x0, width), Math.floorMod(y0, height)),
                image.getPixel(Math.floorMod(x0 + 1, width), Math.floorMod(y0, height)),
                fx,
                true);
        int bottom = ImageColorUtility.mix(
                image.getPixel(Math.floorMod(x0, width), Math.floorMod(y0 + 1, height)),
                image.getPixel(Math.floorMod(x0 + 1, width), Math.floorMod(y0 + 1, height)),
                fx,
                true);

        return shape(materialDocumentInstance, map, ImageColorUtility.mix(top, bottom, fy, true));
    }

    // Preview \\

    int usePreviewTexture(MaterialDocumentInstance materialDocumentInstance, String textureName, int map) {

        Pixmap source = resolveSource(materialDocumentInstance, textureName, map);

        if (source != previewSources[map])
            showPreview(map, source);

        return imageManager.useTexture(previewDocuments[map]);
    }

    private void showPreview(int map, Pixmap source) {

        String imageName = MaterialsSetting.MATERIALS_PREVIEW_IMAGE_PREFIX
                + CharacterEditorSetting.CHARACTER_PAINT_MAP_ALIASES[map];
        Pixmap copy = new Pixmap(source.getWidth(), source.getHeight(), Pixmap.Format.RGBA8888);

        if (previewDocuments[map] != null) {
            Pixmap shown = previewDocuments[map].getPixmap();

            imageManager.closeImage(imageName);
            shown.dispose();
        }

        PixmapUtility.copyPixels(source, copy);
        previewDocuments[map] = imageManager.openImage(imageName, (File) null, copy, true);
        previewSources[map] = source;
    }

    // Parameters \\

    private int shape(MaterialDocumentInstance materialDocumentInstance, int map, int texel) {

        if (materialDocumentInstance == null)
            return texel;

        return switch (map) {
            case MaterialsSetting.MATERIALS_MAP_ALBEDO -> colour(materialDocumentInstance, texel);
            case MaterialsSetting.MATERIALS_MAP_NORMAL -> steepen(texel, materialDocumentInstance.getParameter(
                    MaterialsSetting.MATERIALS_PARAMETER_NORMAL_STRENGTH));
            case MaterialsSetting.MATERIALS_MAP_ROUGHNESS -> shift(texel, materialDocumentInstance.getParameter(
                    MaterialsSetting.MATERIALS_PARAMETER_ROUGHNESS));
            case MaterialsSetting.MATERIALS_MAP_METALLIC -> shift(texel, materialDocumentInstance.getParameter(
                    MaterialsSetting.MATERIALS_PARAMETER_METALLIC));
            default -> texel;
        };
    }

    private int colour(MaterialDocumentInstance materialDocumentInstance, int texel) {
        return toRGBA(
                ImageColorUtility.toChannel(texel, EngineSetting.RGBA_RED_OFFSET)
                * materialDocumentInstance.getParameter(MaterialsSetting.MATERIALS_PARAMETER_RED),
                ImageColorUtility.toChannel(texel, EngineSetting.RGBA_GREEN_OFFSET)
                * materialDocumentInstance.getParameter(MaterialsSetting.MATERIALS_PARAMETER_GREEN),
                ImageColorUtility.toChannel(texel, EngineSetting.RGBA_BLUE_OFFSET)
                * materialDocumentInstance.getParameter(MaterialsSetting.MATERIALS_PARAMETER_BLUE),
                ImageColorUtility.toChannel(texel, EngineSetting.RGBA_ALPHA_OFFSET));
    }

    private int steepen(int texel, float strength) {

        float nx = decodeNormal(texel, EngineSetting.AXIS_X) * strength;
        float ny = decodeNormal(texel, EngineSetting.AXIS_Y) * strength;
        float nz = decodeNormal(texel, EngineSetting.AXIS_Z);
        float length = (float) Math.sqrt(nx * nx + ny * ny + nz * nz);
        float scale = length > EngineSetting.DIVISION_EPSILON ? 1f / length : 0f;

        return toRGBA(
                encodeNormal(nx * scale),
                encodeNormal(ny * scale),
                encodeNormal(nz * scale),
                ImageColorUtility.toChannel(texel, EngineSetting.RGBA_ALPHA_OFFSET));
    }

    private float decodeNormal(int texel, int channel) {
        return ImageColorUtility.toChannel(texel, channel) / EngineSetting.COLOR_CHANNEL_BYTE_MAX
                / MaterialsSetting.MATERIALS_NORMAL_MIDDLE - 1f;
    }

    private float encodeNormal(float value) {
        return (value + 1f) * MaterialsSetting.MATERIALS_NORMAL_MIDDLE * EngineSetting.COLOR_CHANNEL_BYTE_MAX;
    }

    private int shift(int texel, float offset) {

        float moved = offset * EngineSetting.COLOR_CHANNEL_BYTE_MAX;

        return toRGBA(
                ImageColorUtility.toChannel(texel, EngineSetting.RGBA_RED_OFFSET) + moved,
                ImageColorUtility.toChannel(texel, EngineSetting.RGBA_GREEN_OFFSET) + moved,
                ImageColorUtility.toChannel(texel, EngineSetting.RGBA_BLUE_OFFSET) + moved,
                ImageColorUtility.toChannel(texel, EngineSetting.RGBA_ALPHA_OFFSET));
    }

    // Export \\

    int export(MaterialDocumentInstance materialDocumentInstance, File folder, String stem) {

        TextureHandle baseTextureHandle =
                textureManager.getTextureHandleFromTextureName(materialDocumentInstance.getBaseTexture());
        int width = baseTextureHandle.getTileWidth();
        int height = baseTextureHandle.getTileHeight();
        Pixmap image = new Pixmap(width, height, Pixmap.Format.RGBA8888);
        int written = 0;

        folder.mkdirs();

        for (int m = 0; m < CharacterEditorSetting.CHARACTER_PAINT_MAP_SUFFIXES.length; m++) {

            for (int y = 0; y < height; y++)
                for (int x = 0; x < width; x++)
                    image.drawPixel(x, y, sample(
                            materialDocumentInstance,
                            materialDocumentInstance.getBaseTexture(),
                            m,
                            (x + EngineSetting.CELL_CENTER_OFFSET) / width,
                            1f - (y + EngineSetting.CELL_CENTER_OFFSET) / height));

            if (!imageManager.writeImage(new File(folder, stem + ImageEditorSetting.IMAGE_IMPORT_ALIAS_SEPARATOR
                    + CharacterEditorSetting.CHARACTER_PAINT_MAP_SUFFIXES[m]
                    + ImageEditorSetting.IMAGE_EXPORT_EXTENSION),
                            image)) {
                image.dispose();
                return EngineSetting.INDEX_NOT_FOUND;
            }

            written++;
        }

        image.dispose();

        return written;
    }

    // Utility \\

    private static int toRGBA(Color color) {
        return toRGBA(color.getRed(), color.getGreen(), color.getBlue(), color.getAlpha());
    }

    private static int toRGBA(float red, float green, float blue, float alpha) {
        return toByte(red) << EngineSetting.RGBA_RED_SHIFT
                | toByte(green) << EngineSetting.RGBA_GREEN_SHIFT
                | toByte(blue) << EngineSetting.RGBA_BLUE_SHIFT
                | toByte(alpha);
    }

    private static int toByte(float value) {
        return Math.clamp(Math.round(value), 0, (int) EngineSetting.COLOR_CHANNEL_BYTE_MAX);
    }
}
