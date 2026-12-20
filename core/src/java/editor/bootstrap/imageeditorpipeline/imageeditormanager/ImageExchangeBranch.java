package editor.bootstrap.imageeditorpipeline.imageeditormanager;

import java.awt.image.BufferedImage;
import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.StandardCopyOption;

import application.bootstrap.imagepipeline.imagedocument.ImageDocumentInstance;
import application.bootstrap.imagepipeline.imagemanager.ImageManager;
import application.bootstrap.imagepipeline.util.ImageMap;
import application.bootstrap.shaderpipeline.ShaderSetting;
import application.bootstrap.shaderpipeline.texture.TextureBakeStruct;
import application.bootstrap.shaderpipeline.texture.TextureSourceStruct;
import application.bootstrap.shaderpipeline.texturemanager.AliasLibraryStruct;
import application.bootstrap.shaderpipeline.texturemanager.AliasStruct;
import application.bootstrap.shaderpipeline.texturemanager.TextureBakeUtility;
import application.bootstrap.shaderpipeline.texturemanager.TextureCompressionScratchStruct;
import application.bootstrap.shaderpipeline.texturemanager.TextureManager;
import editor.bootstrap.filemenupipeline.util.WorkspaceUtility;
import editor.bootstrap.imageeditorpipeline.ImageEditorSetting;
import editor.bootstrap.imageeditorpipeline.imageproject.ImageProjectInstance;
import editor.runtime.EditorSetting;
import engine.root.BranchPackage;
import engine.root.EngineSetting;
import engine.util.io.FileUtility;
import it.unimi.dsi.fastutil.objects.ObjectArrayList;

class ImageExchangeBranch extends BranchPackage {

    /*
     * Moves an image between the workspace and the game, the way a texturing
     * tool exports its channels and an engine imports them. Export writes
     * every map the image holds, the albedo its layers flattened and each
     * map once generated, as one PNG apiece in the workspace's Exports
     * folder, named for the image and the map's suffix. Import takes those
     * PNGs whose suffix names a texture alias into the game's textures, as
     * the tile asked for in the pack asked for, its old images there
     * replaced, bakes the tile's streamed files from them, live where the
     * tile already plays, and clears the PNGs it took from the workspace; the
     * image's own file stays there to be worked and imported again. Any
     * folder of exported maps imports the same way, so a material's exports
     * go through this one path.
     */

    // Internal
    private ImageManager imageManager;
    private TextureManager textureManager;

    // Directory
    private File exportRoot;
    private File textureRoot;
    private File bakeRoot;

    // Scratch
    private TextureCompressionScratchStruct textureCompressionScratchStruct;
    private ObjectArrayList<File> fileScratch;

    // Internal \\

    @Override
    protected void create() {

        // Directory
        this.exportRoot = WorkspaceUtility.resolveFolder(internal.path, ImageEditorSetting.IMAGE_EXPORT_DIRECTORY);
        this.textureRoot = new File(EngineSetting.BLOCK_TEXTURE_PATH);
        this.bakeRoot = new File(ShaderSetting.BAKED_TEXTURE_PATH);

        // Scratch
        this.textureCompressionScratchStruct = new TextureCompressionScratchStruct();
        this.fileScratch = new ObjectArrayList<>();
    }

    @Override
    protected void get() {

        this.imageManager = get(ImageManager.class);
        this.textureManager = get(TextureManager.class);
    }

    // Export \\

    int export(ImageProjectInstance imageProjectInstance) {

        File folder = resolveExportFolder(imageProjectInstance.getImageName());

        clearExports(folder);
        folder.mkdirs();

        int written = 0;

        for (ImageMap map : ImageMap.VALUES) {

            ImageDocumentInstance imageDocumentInstance =
                    map == ImageMap.ALBEDO ? imageProjectInstance.getComposite() : imageProjectInstance.getMap(map);

            if (imageDocumentInstance == null)
                continue;

            if (!imageManager
                    .writeImage(resolveExportFile(folder, imageProjectInstance.getImageName(), map),
                    imageDocumentInstance.getPixmap()))
                return EngineSetting.INDEX_NOT_FOUND;

            written++;
        }

        return written;
    }

    // Import \\

    boolean hasExports(String imageName) {
        return hasMaps(resolveExportFolder(imageName));
    }

    boolean hasMaps(File folder) {

        collectExports(folder, fileScratch);

        return !fileScratch.isEmpty();
    }

    boolean isPack(String packName) {
        return !packName.isEmpty() && new File(textureRoot, packName).isDirectory();
    }

    boolean isTileName(String tileName) {
        return FileUtility.isValidFileName(tileName, EditorSetting.NAME_INPUT_MAX_LENGTH)
                && !tileName.contains(ImageEditorSetting.IMAGE_IMPORT_ALIAS_SEPARATOR);
    }

    String importMaps(File folder, String packName, String tileName) {

        File packFolder = new File(textureRoot, packName);
        AliasLibraryStruct aliasLibraryStruct = textureManager.getAliasLibrary();

        collectExports(folder, fileScratch);
        clearTileSources(packFolder, tileName);

        try {
            for (int i = 0; i < fileScratch.size(); i++) {

                File file = fileScratch.get(i);
                String suffix = toSuffix(file);

                if (aliasLibraryStruct.findAlias(suffix) != null)
                    Files.copy(file.toPath(), new File(packFolder, toFileName(tileName, suffix)).toPath(),
                            StandardCopyOption.REPLACE_EXISTING);
            }
        } catch (IOException e) {
            return ImageEditorSetting.IMAGE_IMPORT_MESSAGE_NOT_COPIED + e.getMessage();
        }

        String textureName = TextureBakeUtility.toTileName(packName, tileName);
        TextureSourceStruct textureSourceStruct =
                TextureBakeUtility.collectTileSource(textureRoot, textureName, aliasLibraryStruct);

        if (textureSourceStruct.getSourceCount() == 0)
            return ImageEditorSetting.IMAGE_IMPORT_MESSAGE_NO_MAPS;

        bake(textureName, textureSourceStruct, aliasLibraryStruct);
        clearExports(folder);

        return null;
    }

    private void bake(
            String textureName,
            TextureSourceStruct textureSourceStruct,
            AliasLibraryStruct aliasLibraryStruct) {

        BufferedImage[] images = new BufferedImage[textureSourceStruct.getSourceCount()];
        AliasStruct[] aliases = new AliasStruct[textureSourceStruct.getSourceCount()];

        for (int i = 0; i < images.length; i++) {
            images[i] = TextureBakeUtility.readImage(textureSourceStruct.getFile(i));
            aliases[i] = textureSourceStruct.getAlias(i);
        }

        TextureBakeStruct textureBakeStruct = TextureBakeUtility.bakeImages(
                textureName,
                images,
                aliases,
                aliasLibraryStruct,
                TextureBakeUtility.computeChecksum(textureSourceStruct),
                textureCompressionScratchStruct);

        TextureBakeUtility.writeBake(bakeRoot, textureBakeStruct);
        textureManager.applyTileBake(textureBakeStruct);
    }

    // Files \\

    private File resolveExportFolder(String imageName) {
        return new File(exportRoot, imageName);
    }

    private File resolveExportFile(File folder, String imageName, ImageMap map) {
        return new File(folder, toFileName(FileUtility.getFileName(imageName), map.getExportSuffix()));
    }

    private static String toFileName(String stem, String suffix) {
        return stem + ImageEditorSetting.IMAGE_IMPORT_ALIAS_SEPARATOR + suffix
                + ImageEditorSetting.IMAGE_EXPORT_EXTENSION;
    }

    private static String toSuffix(File file) {

        String name = FileUtility.getFileName(file);

        return name.substring(name.lastIndexOf(ImageEditorSetting.IMAGE_IMPORT_ALIAS_SEPARATOR) + 1);
    }

    private void collectExports(File folder, ObjectArrayList<File> out) {

        out.clear();

        if (folder.isDirectory())
            out.addAll(FileUtility.collectFilesShallow(folder, EngineSetting.TEXTURE_FILE_EXTENSIONS));
    }

    private void clearExports(File folder) {

        collectExports(folder, fileScratch);

        for (int i = 0; i < fileScratch.size(); i++)
            fileScratch.get(i).delete();

        String[] left = folder.list();

        if (left != null && left.length == 0)
            folder.delete();
    }

    private void clearTileSources(File packFolder, String tileName) {

        ObjectArrayList<File> files = FileUtility.collectFilesShallow(
                packFolder,
                EngineSetting.TEXTURE_FILE_EXTENSIONS);

        for (int i = 0; i < files.size(); i++)
            if (FileUtility.splitFileNameByUnderscore(FileUtility.getFileName(files.get(i)))[0].equals(tileName))
                files.get(i).delete();
    }

    // Accessible \\

    File getExportFolder(String imageName) {
        return resolveExportFolder(imageName);
    }
}
