package editor.bootstrap.imageeditorpipeline.imageeditormanager;

import java.io.File;

import application.bootstrap.imagepipeline.ImageSetting;
import application.bootstrap.imagepipeline.imagedocument.ImageDocumentInstance;
import application.bootstrap.imagepipeline.imagemanager.ImageManager;
import application.bootstrap.imagepipeline.util.ImageMap;
import application.bootstrap.imagepipeline.util.MapGenerateOption;
import editor.bootstrap.filemenupipeline.util.WorkspaceUtility;
import editor.bootstrap.imageeditorpipeline.ImageEditorSetting;
import editor.bootstrap.imageeditorpipeline.imageproject.ImageProjectInstance;
import engine.assets.image.Pixmap;
import engine.root.BranchPackage;
import engine.util.arpg.ArpgElementStruct;
import engine.util.arpg.ArpgObjectStruct;
import engine.util.arpg.ArpgUtility;
import engine.util.io.FileUtility;
import it.unimi.dsi.fastutil.objects.ObjectArrayList;

class ImageProjectBranch extends BranchPackage {

    /*
     * Reads and writes the Image Editor's images, one .arpg file each in the
     * workspace's Images folder beside the player's saves, as a painting
     * tool keeps its layered project file: the layered image as every one is
     * kept (ImageManager.writeLayers: its size, the layer painted and its
     * layers bottom first), then per map its own settings and, once
     * generated, its pixels. A file that cannot be read is reported, never
     * fatal.
     */

    // Internal
    private ImageManager imageManager;
    private ImageEditorMapBranch imageEditorMapBranch;

    // Directory
    private File imageRoot;

    // Internal \\

    @Override
    protected void create() {
        this.imageRoot = WorkspaceUtility.resolveFolder(internal.path, ImageEditorSetting.IMAGE_EDITOR_USER_DIRECTORY);
    }

    @Override
    protected void get() {

        this.imageManager = get(ImageManager.class);
        this.imageEditorMapBranch = get(ImageEditorMapBranch.class);
    }

    // Files \\

    File getFolder() {
        return imageRoot;
    }

    File resolveFile(String imageName) {
        return ArpgUtility.resolveFile(imageRoot, imageName);
    }

    boolean hasFile(String imageName) {
        return resolveFile(imageName).isFile();
    }

    void collectImageNames(ObjectArrayList<String> out) {

        File[] files = imageRoot.listFiles();

        if (files == null)
            return;

        for (File file : files)
            if (file.isFile() && ArpgUtility.isArpgFile(file))
                out.add(FileUtility.getFileName(file));

        out.sort(null);
    }

    // Read \\

    ArpgObjectStruct readFile(String imageName) {
        return ArpgUtility.tryLoadObject(resolveFile(imageName));
    }

    int readWidth(ArpgObjectStruct arpg) {
        return imageManager.readLayeredWidth(arpg);
    }

    int readHeight(ArpgObjectStruct arpg) {
        return imageManager.readLayeredHeight(arpg);
    }

    boolean load(ImageProjectInstance imageProjectInstance, ArpgObjectStruct arpg) {

        if (!imageManager.readLayers(imageProjectInstance, arpg))
            return false;

        return !ArpgUtility.hasObject(arpg, ImageEditorSetting.IMAGE_FILE_KEY_MAPS)
                || loadMaps(imageProjectInstance, arpg.getAsObject(ImageEditorSetting.IMAGE_FILE_KEY_MAPS));
    }

    private boolean loadMaps(ImageProjectInstance imageProjectInstance, ArpgObjectStruct mapsArpg) {

        for (ImageMap map : ImageMap.VALUES) {

            String mapKey = ArpgUtility.toEnumName(map);

            if (!map.isGenerated() || !ArpgUtility.hasObject(mapsArpg, mapKey))
                continue;

            ArpgObjectStruct mapArpg = mapsArpg.getAsObject(mapKey);
            float[] settings = imageProjectInstance.getMapSettings(map);

            if (ArpgUtility.hasObject(mapArpg, ImageEditorSetting.IMAGE_FILE_KEY_SETTINGS)) {

                ArpgObjectStruct settingsArpg = mapArpg.getAsObject(ImageEditorSetting.IMAGE_FILE_KEY_SETTINGS);

                for (MapGenerateOption option : map.getOptions())
                    settings[option.ordinal()] = option.clamp(ArpgUtility.getFloat(
                            settingsArpg, ArpgUtility.toEnumName(option), option.get(settings)));
            }

            if (!ArpgUtility.hasBytes(mapArpg, ImageSetting.IMAGE_FILE_KEY_PIXELS))
                continue;

            Pixmap pixmap = imageManager.decodeLayer(
                    imageProjectInstance, ArpgUtility.validateBytes(mapArpg, ImageSetting.IMAGE_FILE_KEY_PIXELS));

            if (pixmap == null)
                return false;

            imageEditorMapBranch.openMap(imageProjectInstance, map, pixmap);
        }

        return true;
    }

    // Write \\

    boolean write(ImageProjectInstance imageProjectInstance, File file) {

        ArpgObjectStruct arpg = new ArpgObjectStruct();
        ArpgObjectStruct mapsArpg = new ArpgObjectStruct();

        if (!imageManager.writeLayers(imageProjectInstance, arpg))
            return false;

        for (ImageMap map : ImageMap.VALUES) {

            if (!map.isGenerated())
                continue;

            ArpgElementStruct mapArpg = writeMap(imageProjectInstance, map);

            if (mapArpg == null)
                return false;

            mapsArpg.add(ArpgUtility.toEnumName(map), mapArpg);
        }

        arpg.add(ImageEditorSetting.IMAGE_FILE_KEY_MAPS, mapsArpg);
        imageRoot.mkdirs();

        return ArpgUtility.tryWriteObject(file, arpg);
    }

    private ArpgObjectStruct writeMap(ImageProjectInstance imageProjectInstance, ImageMap map) {

        ArpgObjectStruct mapArpg = new ArpgObjectStruct();
        ArpgObjectStruct settingsArpg = new ArpgObjectStruct();
        float[] settings = imageProjectInstance.getMapSettings(map);
        ImageDocumentInstance imageDocumentInstance = imageProjectInstance.getMap(map);

        for (MapGenerateOption option : map.getOptions())
            settingsArpg.addProperty(ArpgUtility.toEnumName(option), option.get(settings));

        mapArpg.add(ImageEditorSetting.IMAGE_FILE_KEY_SETTINGS, settingsArpg);

        if (imageDocumentInstance == null)
            return mapArpg;

        byte[] pixels = imageManager.encodeImage(imageDocumentInstance.getPixmap());

        if (pixels == null)
            return null;

        mapArpg.addProperty(ImageSetting.IMAGE_FILE_KEY_PIXELS, pixels);

        return mapArpg;
    }

    // Delete \\

    boolean delete(ImageProjectInstance imageProjectInstance) {

        File file = imageProjectInstance.getFile();

        return !file.isFile() || file.delete();
    }
}
