package editor.bootstrap.imageeditorpipeline.imageeditormanager;

import application.bootstrap.imagepipeline.imagedocument.ImageDocumentInstance;
import application.bootstrap.imagepipeline.imagemanager.ImageManager;
import application.bootstrap.imagepipeline.util.ImageMap;
import application.bootstrap.imagepipeline.util.MapGenerateOption;
import editor.bootstrap.imageeditorpipeline.ImageEditorSetting;
import editor.bootstrap.imageeditorpipeline.imageproject.ImageProjectInstance;
import editor.bootstrap.imageeditorpipeline.util.MapRowUtility;
import engine.assets.image.Pixmap;
import engine.root.BranchPackage;

class ImageEditorMapBranch extends BranchPackage {

    /*
     * The maps of an image open in the Image Editor, each a special layer the
     * Layers tab never lists: a map picked in the Maps tab is the one shown
     * and painted, and is not there until Generate works it out of the
     * image's layers as they stand by the map's own settings, through the one
     * generator every editor shares; generating again paints over it as one
     * undo step, and Clear erases it, so it is gone until generated again.
     * The albedo is the layers themselves.
     */

    // Internal
    private ImageEditorManager imageEditorManager;
    private ImageEditorLayerBranch imageEditorLayerBranch;
    private ImageManager imageManager;

    // Internal \\

    @Override
    protected void get() {

        this.imageEditorManager = get(ImageEditorManager.class);
        this.imageEditorLayerBranch = get(ImageEditorLayerBranch.class);
        this.imageManager = get(ImageManager.class);
    }

    // Open \\

    ImageDocumentInstance openMap(ImageProjectInstance imageProjectInstance, ImageMap map, Pixmap pixmap) {

        ImageDocumentInstance imageDocumentInstance = imageManager.openImage(
                imageEditorLayerBranch.toDocumentName(imageProjectInstance, map.name()),
                imageProjectInstance.getFile(),
                pixmap,
                false);

        imageProjectInstance.setMap(map, imageDocumentInstance);

        return imageDocumentInstance;
    }

    // Maps \\

    void showMap(ImageProjectInstance imageProjectInstance, ImageMap map) {

        imageProjectInstance.setShownMap(map);
        imageEditorManager.notifyChanged();
    }

    void setValue(ImageProjectInstance imageProjectInstance, MapGenerateOption option, float value) {

        imageProjectInstance.getMapSettings(imageProjectInstance.getShownMap())[option.ordinal()] = option.clamp(value);
        imageProjectInstance.markMapsChanged(true);
        imageEditorManager.notifyChanged();
    }

    void generate(ImageProjectInstance imageProjectInstance) {

        ImageMap map = imageProjectInstance.getShownMap();

        if (!map.isGenerated()) {
            imageEditorManager.setStatusMessage(ImageEditorSetting.MAPS_MESSAGE_ALBEDO);
            return;
        }

        int width = imageProjectInstance.getWidth();
        int[] pixels = new int[width * imageProjectInstance.getHeight()];
        ImageDocumentInstance imageDocumentInstance = imageProjectInstance.getMap(map);

        imageManager
                .generateMap(map, imageProjectInstance.getStack().getComposite(),
                imageProjectInstance.getMapSettings(map), pixels);

        if (imageDocumentInstance == null) {
            imageDocumentInstance =
                    openMap(imageProjectInstance, map,
                    new Pixmap(width, imageProjectInstance.getHeight(), Pixmap.Format.RGBA8888));
            imageProjectInstance.markMapsChanged(true);
        }

        int revision = imageDocumentInstance.getRevision();

        imageManager.beginPaint(imageDocumentInstance);

        for (int y = 0; y < imageProjectInstance.getHeight(); y++)
            for (int x = 0; x < width; x++)
                imageManager.paintPixel(imageDocumentInstance, x, y, pixels[y * width + x]);

        imageManager.flushPaint(imageDocumentInstance);
        imageManager.endStroke(imageDocumentInstance);
        imageEditorManager.recordStep(imageProjectInstance, imageDocumentInstance, revision);
        imageEditorManager.setStatusMessage(ImageEditorSetting.MAPS_MESSAGE_GENERATED + map.getLabel());
    }

    void clear(ImageProjectInstance imageProjectInstance) {

        ImageMap map = imageProjectInstance.getShownMap();
        ImageDocumentInstance imageDocumentInstance = imageProjectInstance.getMap(map);

        if (imageDocumentInstance == null) {
            imageEditorManager.setStatusMessage(map.isGenerated()
                    ? ImageEditorSetting.MAPS_MESSAGE_NOT_GENERATED
                    : ImageEditorSetting.MAPS_MESSAGE_ALBEDO);
            return;
        }

        imageEditorLayerBranch.closeDocument(imageProjectInstance, imageDocumentInstance);
        imageProjectInstance.setMap(map, null);
        imageProjectInstance.markMapsChanged(true);
        imageEditorManager.setStatusMessage(ImageEditorSetting.MAPS_MESSAGE_CLEARED + map.getLabel());
    }

    void closeMaps(ImageProjectInstance imageProjectInstance) {
        for (ImageMap map : ImageMap.VALUES) {

            ImageDocumentInstance imageDocumentInstance = imageProjectInstance.getMap(map);

            if (imageDocumentInstance != null)
                imageManager.closeImage(imageDocumentInstance.getImageName());
        }
    }

    // Accessible \\

    long getGeneratedMask(ImageProjectInstance imageProjectInstance) {

        long mask = 0L;

        for (ImageMap map : ImageMap.VALUES)
            if (imageProjectInstance.getMap(map) != null)
                mask |= MapRowUtility.toBit(map);

        return mask;
    }
}
