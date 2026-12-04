package application.bootstrap.shipwrightpipeline.shipdesignmanager;

import java.awt.image.BufferedImage;
import java.io.File;
import java.io.IOException;

import javax.imageio.ImageIO;

import application.bootstrap.imagepipeline.imagelayer.ImageLayeredInstance;
import application.bootstrap.imagepipeline.imagemanager.ImageManager;
import application.bootstrap.imagepipeline.util.ImageColorUtility;
import application.bootstrap.shaderpipeline.texture.TextureBakeStruct;
import application.bootstrap.shaderpipeline.texture.TextureSourceStruct;
import application.bootstrap.shaderpipeline.texturemanager.AliasStruct;
import application.bootstrap.shaderpipeline.texturemanager.TextureBakeUtility;
import application.bootstrap.shaderpipeline.texturemanager.TextureCompressionScratchStruct;
import application.bootstrap.shaderpipeline.texturemanager.TextureManager;
import application.bootstrap.shipwrightpipeline.shipwright.ShipwrightStorage;
import engine.assets.image.Pixmap;
import engine.root.BranchPackage;
import engine.root.EngineSetting;
import engine.util.arpg.ArpgObjectStruct;
import engine.util.arpg.ArpgUtility;
import engine.util.io.FileUtility;
import it.unimi.dsi.fastutil.objects.ObjectArrayList;

class ShipDesignLibraryBranch extends BranchPackage {

    /*
     * Reads and writes designs where an easel keeps them. The game's own,
     * painted at the editor's easel, are the designs texture pack: each its
     * picture <Name>_A.png under textures/designs, baked as the bake tool
     * bakes every tile into the game's baked textures, and its layers kept
     * in the folder the editor hands over (its workspace), never under the
     * assets. A player's are kept in their saves: <Name>.arpg, the layers,
     * and <Name>.png, the picture, baked as saved/<Name> into the saves' own
     * bake folder. Every picture is written laid over the white ground and
     * held to the design palette, so a design is opaque and of the palette
     * whatever was painted; a picture found in the saves is held to it again
     * as it is baked, baked only when it changed since its last bake. One
     * that cannot be read, or is not SHIP_DESIGN_SIZE texels square, is logged
     * and passed over.
     */

    // Internal
    private TextureManager textureManager;
    private ImageManager imageManager;

    // Directory — the saves' and the assets' pictures and bakes, and the folder the game's own layers are kept in
    private File saveRoot;
    private File saveBakeRoot;
    private File assetPictureRoot;
    private File assetBakeRoot;
    private File assetLayerRoot;

    // Scratch — main thread only
    private TextureCompressionScratchStruct compressionScratch;
    private Pixmap heldScratch;

    // Base \\

    @Override
    protected void create() {

        // Directory
        this.saveRoot = new File(internal.path, EngineSetting.SAVE_DIRECTORY + EngineSetting.PATH_SEPARATOR
                + EngineSetting.SHIP_DESIGN_SAVE_DIRECTORY);
        this.saveBakeRoot = new File(saveRoot, EngineSetting.SHIP_DESIGN_BAKE_DIRECTORY);
        this.assetPictureRoot = new File(EngineSetting.BLOCK_TEXTURE_PATH, EngineSetting.SHIP_DESIGN_PACK);
        this.assetBakeRoot = new File(EngineSetting.BAKED_TEXTURE_PATH);

        // Scratch
        this.compressionScratch = new TextureCompressionScratchStruct();
        this.heldScratch = new Pixmap(
                EngineSetting.SHIP_DESIGN_SIZE, EngineSetting.SHIP_DESIGN_SIZE, Pixmap.Format.RGBA8888);
    }

    @Override
    protected void get() {
        this.textureManager = get(TextureManager.class);
        this.imageManager = get(ImageManager.class);
    }

    // The folder the game's own designs keep their layers in, the editor's workspace
    void setAssetLayerRoot(File assetLayerRoot) {
        this.assetLayerRoot = assetLayerRoot;
    }

    // Names \\

    // The tile a design kept in a storage is drawn by
    String toDesignName(ShipwrightStorage storage, String savedName) {
        return TextureBakeUtility.toTileName(storage == ShipwrightStorage.ASSETS
                ? EngineSetting.SHIP_DESIGN_PACK
                : EngineSetting.SHIP_DESIGN_SAVED_PACK, savedName);
    }

    File resolveFile(ShipwrightStorage storage, String savedName) {
        return ArpgUtility.resolveFile(storage == ShipwrightStorage.ASSETS ? assetLayerRoot : saveRoot, savedName);
    }

    private File resolvePicture(ShipwrightStorage storage, String savedName) {
        return storage == ShipwrightStorage.ASSETS
                ? new File(assetPictureRoot, savedName + EngineSetting.SHIP_DESIGN_PICTURE_SEPARATOR
                        + EngineSetting.SHIP_DESIGN_PICTURE_ALIAS + EngineSetting.IMAGE_FILE_EXTENSION)
                : new File(saveRoot, savedName + EngineSetting.IMAGE_FILE_EXTENSION);
    }

    private File resolveBakeRoot(ShipwrightStorage storage) {
        return storage == ShipwrightStorage.ASSETS ? assetBakeRoot : saveBakeRoot;
    }

    // Every design kept in a storage, by name, sorted: the game's own by their pictures, a player's by their layers
    ObjectArrayList<String> listDesigns(ShipwrightStorage storage) {

        ObjectArrayList<String> savedNames = new ObjectArrayList<>();
        boolean assets = storage == ShipwrightStorage.ASSETS;
        File root = assets ? assetPictureRoot : saveRoot;

        if (!root.isDirectory())
            return savedNames;

        ObjectArrayList<File> files = FileUtility.collectFilesShallow(root,
                assets ? EngineSetting.TEXTURE_FILE_EXTENSIONS : EngineSetting.ARPG_FILE_EXTENSIONS);

        for (int i = 0; i < files.size(); i++)
            savedNames.add(FileUtility.splitFileNameByUnderscore(FileUtility.getFileName(files.get(i)))[0]);

        savedNames.sort(null);

        return savedNames;
    }

    // Load \\

    // Every design kept in the saves read in as a tile, baked first where it changed, its name added to the list
    void loadSavedDesigns(ObjectArrayList<String> designNames) {

        if (!saveRoot.isDirectory())
            return;

        ObjectArrayList<File> files = FileUtility.collectFilesShallow(saveRoot, EngineSetting.TEXTURE_FILE_EXTENSIONS);
        files.sort(null);

        for (int i = 0; i < files.size(); i++) {

            String designName = toDesignName(ShipwrightStorage.SAVES, FileUtility.getFileName(files.get(i)));
            TextureSourceStruct source = createSource(files.get(i), designName);
            long checksum = TextureBakeUtility.computeChecksum(source);

            if (!TextureBakeUtility.isBaked(saveBakeRoot, designName, checksum)
                    && bakeSaved(files.get(i), designName, source, checksum) == null)
                continue;

            textureManager.loadBakedTile(saveBakeRoot, designName);
            designNames.add(designName);
        }
    }

    // A design's layers as written, null when it keeps none or they cannot be read
    ArpgObjectStruct readDesign(ShipwrightStorage storage, String savedName) {

        File file = resolveFile(storage, savedName);

        return file.isFile() ? ArpgUtility.tryLoadObject(file) : null;
    }

    // A design's picture alone, for one of the game's own whose layers are not kept; null when it has none
    Pixmap readPicture(ShipwrightStorage storage, String savedName) {

        File file = resolvePicture(storage, savedName);

        return file.isFile() ? new Pixmap(file) : null;
    }

    // Save \\

    // A design written under a name in a storage, its layers and its picture held to the palette, then baked and
    // shown at once wherever it is drawn; false when it could not be written
    boolean save(ShipwrightStorage storage, ImageLayeredInstance layered, String savedName) {

        ArpgObjectStruct arpg = new ArpgObjectStruct();
        File file = resolveFile(storage, savedName);
        File picture = resolvePicture(storage, savedName);

        file.getParentFile().mkdirs();
        picture.getParentFile().mkdirs();
        holdToPalette(layered.getStack().getComposite(), heldScratch);

        if (!imageManager.writeLayers(layered, arpg)
                || !ArpgUtility.tryWriteObject(file, arpg)
                || !imageManager.writeImage(picture, heldScratch))
            return false;

        String designName = toDesignName(storage, savedName);
        TextureSourceStruct source = createSource(picture, designName);
        TextureBakeStruct bake = storage == ShipwrightStorage.ASSETS
                ? bakeAsset(designName)
                : bakeSaved(picture, designName, source, TextureBakeUtility.computeChecksum(source));

        if (bake == null)
            return false;

        textureManager.applyTileBake(resolveBakeRoot(storage), bake);

        return true;
    }

    // Delete \\

    // A design's layers, picture and bake removed; false when any of them stays
    boolean delete(ShipwrightStorage storage, String savedName) {

        String designName = toDesignName(storage, savedName);
        File bakeRoot = resolveBakeRoot(storage);
        boolean deleted = deleteFile(resolveFile(storage, savedName)) & deleteFile(resolvePicture(storage, savedName))
                & deleteFile(TextureBakeUtility.resolveDefinitionFile(bakeRoot, designName));

        for (int tier = 0; tier < EngineSetting.TEXTURE_TIER_COUNT; tier++)
            deleted &= deleteFile(TextureBakeUtility.resolveTierFile(bakeRoot, designName, tier));

        return deleted;
    }

    private static boolean deleteFile(File file) {
        return !file.isFile() || file.delete();
    }

    // Bake \\

    // One of the game's own baked from its pack as the bake tool bakes every tile, written into the baked textures
    private TextureBakeStruct bakeAsset(String designName) {

        TextureSourceStruct source = TextureBakeUtility.collectTileSource(
                new File(EngineSetting.BLOCK_TEXTURE_PATH), designName, textureManager.getAliasLibrary());
        TextureBakeStruct bake = TextureBakeUtility.bakeSource(
                source, textureManager.getAliasLibrary(), TextureBakeUtility.computeChecksum(source),
                compressionScratch);

        TextureBakeUtility.writeBake(assetBakeRoot, bake);

        return bake;
    }

    private TextureSourceStruct createSource(File picture, String designName) {

        TextureSourceStruct source = new TextureSourceStruct(designName);
        source.addSource(picture, textureManager.getAliasLibrary().findAlias(EngineSetting.SHADER_ALIAS_ALBEDO));

        return source;
    }

    // A player's picture held to the palette and baked into the saves' bake folder; null when it cannot be
    private TextureBakeStruct bakeSaved(File file, String designName, TextureSourceStruct source, long checksum) {

        BufferedImage picture = readSavedPicture(file);

        if (picture == null)
            return null;

        TextureBakeStruct bake = TextureBakeUtility.bakeImages(
                designName,
                new BufferedImage[] { holdToPalette(picture) },
                new AliasStruct[] { source.getAlias(0) },
                textureManager.getAliasLibrary(),
                checksum,
                compressionScratch);

        TextureBakeUtility.writeBake(saveBakeRoot, bake);

        return bake;
    }

    // A picture found in the saves, null and logged when it cannot be read or is not the design size
    private BufferedImage readSavedPicture(File file) {

        try {

            BufferedImage image = ImageIO.read(file);

            if (image == null) {
                errorLog("Saved design was skipped, it is no picture: " + file.getAbsolutePath());
                return null;
            }

            if (image.getWidth() != EngineSetting.SHIP_DESIGN_SIZE
                    || image.getHeight() != EngineSetting.SHIP_DESIGN_SIZE) {
                errorLog("Saved design was skipped, it is " + image.getWidth() + " by " + image.getHeight()
                        + " where a design is " + EngineSetting.SHIP_DESIGN_SIZE + " square: "
                        + file.getAbsolutePath());
                return null;
            }

            return image;
        } catch (IOException e) {
            errorLog("Saved design could not be read: " + file.getAbsolutePath() + ": " + e.getMessage());
            return null;
        }
    }

    // Palette \\

    // Every texel of the pixels given laid into the pixels out as the design holds it
    private static void holdToPalette(Pixmap source, Pixmap out) {

        for (int y = 0; y < source.getHeight(); y++)
            for (int x = 0; x < source.getWidth(); x++)
                out.drawPixel(x, y, toHeldColor(source.getPixel(x, y)));
    }

    // A picture with every texel as the design holds it, whatever kind of image it was read as
    private static BufferedImage holdToPalette(BufferedImage picture) {

        BufferedImage image = new BufferedImage(picture.getWidth(), picture.getHeight(), BufferedImage.TYPE_INT_ARGB);

        for (int y = 0; y < picture.getHeight(); y++)
            for (int x = 0; x < picture.getWidth(); x++)
                image.setRGB(x, y, ImageColorUtility.toARGB(
                        toHeldColor(ImageColorUtility.fromARGB(picture.getRGB(x, y)))));

        return image;
    }

    // A texel laid over the white ground, then as the palette entry nearest it, opaque
    private static int toHeldColor(int rgba) {

        int[] palette = EngineSetting.SHIP_DESIGN_PALETTE;
        int color = ImageColorUtility.over(EngineSetting.SHIP_DESIGN_GROUND, rgba, 1f);

        return ImageColorUtility.toPaletteColor(palette[ImageColorUtility.quantize(color, palette)]);
    }
}
