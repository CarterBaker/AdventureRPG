package application.bootstrap.shipwrightpipeline.shipdesignmanager;

import java.awt.image.BufferedImage;
import java.io.File;
import java.io.IOException;
import javax.imageio.ImageIO;

import application.bootstrap.craftingpipeline.drafting.DraftStorage;
import application.bootstrap.imagepipeline.imagelayer.ImageLayeredInstance;
import application.bootstrap.imagepipeline.imagemanager.ImageManager;
import application.bootstrap.imagepipeline.util.ImageColorUtility;
import application.bootstrap.renderpipeline.RenderSetting;
import application.bootstrap.savepipeline.library.SaveLibrary;
import application.bootstrap.savepipeline.savemanager.SaveManager;
import application.bootstrap.shaderpipeline.ShaderSetting;
import application.bootstrap.shaderpipeline.texture.TextureBakeStruct;
import application.bootstrap.shaderpipeline.texture.TextureSourceStruct;
import application.bootstrap.shaderpipeline.texturemanager.AliasStruct;
import application.bootstrap.shaderpipeline.texturemanager.TextureBakeUtility;
import application.bootstrap.shaderpipeline.texturemanager.TextureCompressionScratchStruct;
import application.bootstrap.shaderpipeline.texturemanager.TextureManager;
import application.bootstrap.shipwrightpipeline.ShipwrightSetting;
import engine.assets.image.Pixmap;
import engine.root.BranchPackage;
import engine.root.EngineSetting;
import engine.util.arpg.ArpgObjectStruct;
import engine.util.arpg.ArpgUtility;
import engine.util.io.FileUtility;
import it.unimi.dsi.fastutil.objects.ObjectArrayList;

class ShipDesignLibraryBranch extends BranchPackage {

    /*
     * Reads and writes designs where an easel keeps them. The game's own, painted at the editor's easel, are the
     * designs texture pack: each its picture <Name>_A.png under textures/designs, baked as the bake tool bakes every
     * tile into the game's baked textures, and its layers kept in the folder the editor hands over (its workspace),
     * never under the assets. A player's are kept in their saves' design library, through SaveManager: <Name>.arpg, the
     * layers, and beside it <Name>.png, the picture, baked as saved/<Name> into the library's own bake folder. Every
     * picture is written laid over the white ground and held to the design palette, so a design is opaque and of the
     * palette whatever was painted; a picture found in the saves is held to it again as it is baked, baked only when it
     * changed since its last bake. One that cannot be read, or is not SHIP_DESIGN_SIZE texels square, is logged and
     * passed over.
     */

    // Internal
    private TextureManager textureManager;
    private ImageManager imageManager;
    private SaveManager saveManager;

    // Asset Folders
    private File assetPictureRoot;
    private File assetBakeRoot;
    private File assetLayerRoot;

    // Scratch
    private TextureCompressionScratchStruct textureCompressionScratchStruct;
    private Pixmap heldScratch;

    // Internal \\

    @Override
    protected void create() {

        // Directory
        this.assetPictureRoot = new File(EngineSetting.BLOCK_TEXTURE_PATH, ShipwrightSetting.SHIP_DESIGN_PACK);
        this.assetBakeRoot = new File(ShaderSetting.BAKED_TEXTURE_PATH);

        // Scratch
        this.textureCompressionScratchStruct = new TextureCompressionScratchStruct();
        this.heldScratch = new Pixmap(
                ShipwrightSetting.SHIP_DESIGN_SIZE, ShipwrightSetting.SHIP_DESIGN_SIZE, Pixmap.Format.RGBA8888);
    }

    @Override
    protected void get() {

        this.textureManager = get(TextureManager.class);
        this.imageManager = get(ImageManager.class);
        this.saveManager = get(SaveManager.class);
    }

    void setAssetLayerRoot(File assetLayerRoot) {
        this.assetLayerRoot = assetLayerRoot;
    }

    // Load \\

    void loadSavedDesigns(ObjectArrayList<String> designNames) {

        File saveRoot = getSaveRoot();
        File saveBakeRoot = resolveBakeRoot(DraftStorage.SAVES);

        if (!saveRoot.isDirectory())
            return;

        ObjectArrayList<File> files = FileUtility.collectFilesShallow(saveRoot, EngineSetting.TEXTURE_FILE_EXTENSIONS);

        files.sort(null);

        for (int i = 0; i < files.size(); i++) {

            String designName = toDesignName(DraftStorage.SAVES, FileUtility.getFileName(files.get(i)));
            TextureSourceStruct textureSourceStruct = createSource(files.get(i), designName);
            long checksum = TextureBakeUtility.computeChecksum(textureSourceStruct);

            if (!TextureBakeUtility.isBaked(saveBakeRoot, designName, checksum)
                    && bakeSaved(files.get(i), designName, textureSourceStruct, checksum) == null)
                continue;

            textureManager.loadBakedTile(saveBakeRoot, designName);
            designNames.add(designName);
        }
    }

    ArpgObjectStruct readDesign(DraftStorage storage, String savedName) {

        if (storage == DraftStorage.SAVES)
            return saveManager.readLibraryEntry(SaveLibrary.DESIGNS, savedName);

        File file = resolveFile(storage, savedName);

        return file.isFile() ? ArpgUtility.tryLoadObject(file) : null;
    }

    Pixmap readPicture(DraftStorage storage, String savedName) {

        File file = resolvePicture(storage, savedName);

        return file.isFile() ? new Pixmap(file) : null;
    }

    // Names \\

    String toDesignName(DraftStorage storage, String savedName) {
        return TextureBakeUtility.toTileName(storage == DraftStorage.ASSETS
                ? ShipwrightSetting.SHIP_DESIGN_PACK
                : ShipwrightSetting.SHIP_DESIGN_SAVED_PACK, savedName);
    }

    File resolveFile(DraftStorage storage, String savedName) {
        return storage == DraftStorage.ASSETS
                ? ArpgUtility.resolveFile(assetLayerRoot, savedName)
                : saveManager.resolveLibraryFile(SaveLibrary.DESIGNS, savedName);
    }

    private File resolvePicture(DraftStorage storage, String savedName) {
        return storage == DraftStorage.ASSETS
                ? new File(assetPictureRoot, savedName + ShipwrightSetting.SHIP_DESIGN_PICTURE_SEPARATOR
                        + ShipwrightSetting.SHIP_DESIGN_PICTURE_ALIAS + ShipwrightSetting.IMAGE_FILE_EXTENSION)
                : new File(getSaveRoot(), savedName + ShipwrightSetting.IMAGE_FILE_EXTENSION);
    }

    private File resolveBakeRoot(DraftStorage storage) {
        return storage == DraftStorage.ASSETS
                ? assetBakeRoot
                : new File(getSaveRoot(), ShipwrightSetting.SHIP_DESIGN_BAKE_DIRECTORY);
    }

    private File getSaveRoot() {
        return saveManager.resolveLibraryDirectory(SaveLibrary.DESIGNS);
    }

    ObjectArrayList<String> listDesigns(DraftStorage storage) {

        if (storage == DraftStorage.SAVES)
            return saveManager.listLibrary(SaveLibrary.DESIGNS);

        ObjectArrayList<String> savedNames = new ObjectArrayList<>();

        if (!assetPictureRoot.isDirectory())
            return savedNames;

        ObjectArrayList<File> files = FileUtility.collectFilesShallow(assetPictureRoot,
                EngineSetting.TEXTURE_FILE_EXTENSIONS);

        for (int i = 0; i < files.size(); i++)
            savedNames.add(FileUtility.splitFileNameByUnderscore(FileUtility.getFileName(files.get(i)))[0]);

        savedNames.sort(null);

        return savedNames;
    }

    // Save \\

    boolean save(DraftStorage storage, ImageLayeredInstance imageLayeredInstance, String savedName) {

        ArpgObjectStruct arpg = new ArpgObjectStruct();
        File picture = resolvePicture(storage, savedName);

        holdToPalette(imageLayeredInstance.getStack().getComposite(), heldScratch);

        if (!imageManager.writeLayers(imageLayeredInstance, arpg)
                || !writeLayers(storage, savedName, arpg)
                || !writePicture(picture))
            return false;

        String designName = toDesignName(storage, savedName);
        TextureSourceStruct textureSourceStruct = createSource(picture, designName);
        TextureBakeStruct textureBakeStruct = storage == DraftStorage.ASSETS
                ? bakeAsset(designName)
                : bakeSaved(picture, designName, textureSourceStruct,
                        TextureBakeUtility.computeChecksum(textureSourceStruct));

        if (textureBakeStruct == null)
            return false;

        textureManager.applyTileBake(resolveBakeRoot(storage), textureBakeStruct);

        return true;
    }

    private boolean writeLayers(DraftStorage storage, String savedName, ArpgObjectStruct arpg) {

        if (storage == DraftStorage.SAVES)
            return saveManager.writeLibraryEntry(SaveLibrary.DESIGNS, savedName, arpg);

        File file = resolveFile(storage, savedName);

        file.getParentFile().mkdirs();

        return ArpgUtility.tryWriteObject(file, arpg);
    }

    private boolean writePicture(File picture) {

        picture.getParentFile().mkdirs();

        return imageManager.writeImage(picture, heldScratch);
    }

    // Delete \\

    boolean delete(DraftStorage storage, String savedName) {

        String designName = toDesignName(storage, savedName);
        File bakeRoot = resolveBakeRoot(storage);
        boolean deleted = deleteLayers(storage, savedName) & deleteFile(resolvePicture(storage, savedName))
                & deleteFile(TextureBakeUtility.resolveDefinitionFile(bakeRoot, designName));

        for (int tier = 0; tier < ShaderSetting.TEXTURE_TIER_COUNT; tier++)
            deleted &= deleteFile(TextureBakeUtility.resolveTierFile(bakeRoot, designName, tier));

        return deleted;
    }

    private boolean deleteLayers(DraftStorage storage, String savedName) {
        return storage == DraftStorage.SAVES
                ? saveManager.deleteLibraryEntry(SaveLibrary.DESIGNS, savedName)
                : deleteFile(resolveFile(storage, savedName));
    }

    private static boolean deleteFile(File file) {
        return !file.isFile() || file.delete();
    }

    // Bake \\

    private TextureBakeStruct bakeAsset(String designName) {

        TextureSourceStruct textureSourceStruct = TextureBakeUtility.collectTileSource(
                new File(EngineSetting.BLOCK_TEXTURE_PATH), designName, textureManager.getAliasLibrary());
        TextureBakeStruct textureBakeStruct = TextureBakeUtility.bakeSource(
                textureSourceStruct, textureManager.getAliasLibrary(),
                TextureBakeUtility.computeChecksum(textureSourceStruct),
                textureCompressionScratchStruct);

        TextureBakeUtility.writeBake(assetBakeRoot, textureBakeStruct);

        return textureBakeStruct;
    }

    private TextureSourceStruct createSource(File picture, String designName) {

        TextureSourceStruct textureSourceStruct = new TextureSourceStruct(designName);

        textureSourceStruct.addSource(picture,
                textureManager.getAliasLibrary().findAlias(RenderSetting.SHADER_ALIAS_ALBEDO));

        return textureSourceStruct;
    }

    private TextureBakeStruct bakeSaved(
            File file,
            String designName,
            TextureSourceStruct textureSourceStruct,
            long checksum) {

        BufferedImage picture = readSavedPicture(file);

        if (picture == null)
            return null;

        TextureBakeStruct textureBakeStruct = TextureBakeUtility.bakeImages(
                designName,
                new BufferedImage[] { holdToPalette(picture) },
                new AliasStruct[] { textureSourceStruct.getAlias(0) },
                textureManager.getAliasLibrary(),
                checksum,
                textureCompressionScratchStruct);

        TextureBakeUtility.writeBake(resolveBakeRoot(DraftStorage.SAVES), textureBakeStruct);

        return textureBakeStruct;
    }

    private BufferedImage readSavedPicture(File file) {
        try {

            BufferedImage image = ImageIO.read(file);

            if (image == null) {
                errorLog("Saved design was skipped, it is no picture: " + file.getAbsolutePath());
                return null;
            }

            if (image.getWidth() != ShipwrightSetting.SHIP_DESIGN_SIZE
                    || image.getHeight() != ShipwrightSetting.SHIP_DESIGN_SIZE) {
                errorLog("Saved design was skipped, it is " + image.getWidth() + " by " + image.getHeight()
                        + " where a design is " + ShipwrightSetting.SHIP_DESIGN_SIZE + " square: "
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

    private static void holdToPalette(Pixmap source, Pixmap out) {
        for (int y = 0; y < source.getHeight(); y++)
            for (int x = 0; x < source.getWidth(); x++)
                out.drawPixel(x, y, toHeldColor(source.getPixel(x, y)));
    }

    private static BufferedImage holdToPalette(BufferedImage picture) {

        BufferedImage image = new BufferedImage(picture.getWidth(), picture.getHeight(), BufferedImage.TYPE_INT_ARGB);

        for (int y = 0; y < picture.getHeight(); y++)
            for (int x = 0; x < picture.getWidth(); x++)
                image.setRGB(x, y, ImageColorUtility.toARGB(
                        toHeldColor(ImageColorUtility.fromARGB(picture.getRGB(x, y)))));

        return image;
    }

    private static int toHeldColor(int rgba) {

        int[] palette = ShipwrightSetting.SHIP_DESIGN_PALETTE;
        int color = ImageColorUtility.over(ShipwrightSetting.SHIP_DESIGN_GROUND, rgba, 1f);

        return ImageColorUtility.toPaletteColor(palette[ImageColorUtility.quantize(color, palette)]);
    }
}
