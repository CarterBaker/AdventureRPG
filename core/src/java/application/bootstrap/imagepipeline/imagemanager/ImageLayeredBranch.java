package application.bootstrap.imagepipeline.imagemanager;

import application.bootstrap.imagepipeline.ImageSetting;
import application.bootstrap.imagepipeline.imagedocument.ImageDocumentInstance;
import application.bootstrap.imagepipeline.imagelayer.ImageLayerStackInstance;
import application.bootstrap.imagepipeline.imagelayer.ImageLayeredInstance;
import application.bootstrap.imagepipeline.imageregion.ImageRegionStruct;
import engine.assets.image.Pixmap;
import engine.root.BranchPackage;
import engine.root.EngineSetting;
import engine.util.arpg.ArpgArrayStruct;
import engine.util.arpg.ArpgObjectStruct;
import engine.util.arpg.ArpgUtility;
import it.unimi.dsi.fastutil.objects.ObjectArrayList;

class ImageLayeredBranch extends BranchPackage {

    /*
     * The layers of a layered image, as a painting tool keeps them: each an
     * image document laid flat into the image's composite, a rectangle at a
     * time, whenever anything changes it, the composite shown through a
     * document of its own; a new layer is clear and goes on top, any layer
     * may be removed while one remains, hidden, renamed or faded, and the one
     * picked is painted. Every change to the stack lays the whole image flat
     * again and marks it unsaved. Its history steps through the documents
     * painted, newest first, across every layer. Its file keeps its size, the
     * layer picked, the next layer's number and its layers bottom first, each
     * its name, opacity, whether it is shown and its pixels as the bytes of an
     * image file; a file that cannot be read is reported, never fatal.
     */

    // Internal
    private ImageManager imageManager;

    // Scratch
    private ImageRegionStruct scratchImageRegionStruct;

    // Internal \\

    @Override
    protected void create() {
        this.scratchImageRegionStruct = new ImageRegionStruct();
    }

    @Override
    protected void get() {
        this.imageManager = get(ImageManager.class);
    }

    // Open \\

    void openComposite(ImageLayeredInstance imageLayeredInstance) {
        imageLayeredInstance.setComposite(imageManager.openImage(
                toDocumentName(imageLayeredInstance, ImageSetting.IMAGE_DOCUMENT_COMPOSITE),
                imageLayeredInstance.getFile(),
                imageLayeredInstance.getStack().getComposite(),
                false));
    }

    ImageDocumentInstance openLayer(
            ImageLayeredInstance imageLayeredInstance,
            Pixmap pixmap,
            String layerName,
            float opacity,
            boolean visible) {

        ImageLayerStackInstance imageLayerStackInstance = imageLayeredInstance.getStack();
        String imageName = toDocumentName(
                imageLayeredInstance, ImageSetting.IMAGE_DOCUMENT_LAYER + imageLayerStackInstance.getNextLayerNumber());
        ImageDocumentInstance imageDocumentInstance = imageManager.openImage(
                imageName, imageLayeredInstance.getFile(), pixmap, false);

        imageManager.addEditListener(imageName, region -> recomposite(
                imageLayeredInstance, region.getMinX(), region.getMinY(), region.getMaxX(), region.getMaxY()));
        imageLayerStackInstance.addLayer(imageDocumentInstance, layerName, opacity, visible);

        return imageDocumentInstance;
    }

    // Composite \\

    void recomposite(ImageLayeredInstance imageLayeredInstance, int minX, int minY, int maxX, int maxY) {

        imageManager.compositeLayers(imageLayeredInstance.getStack(), minX, minY, maxX, maxY);
        scratchImageRegionStruct.clear();
        scratchImageRegionStruct.include(minX, minY);
        scratchImageRegionStruct.include(maxX, maxY);
        imageLayeredInstance.getComposite().queueUpload(scratchImageRegionStruct);
    }

    void recompositeAll(ImageLayeredInstance imageLayeredInstance) {
        recomposite(
                imageLayeredInstance, 0, 0, imageLayeredInstance.getWidth() - 1, imageLayeredInstance.getHeight() - 1);
    }

    // Layers \\

    boolean addLayer(ImageLayeredInstance imageLayeredInstance) {

        ImageLayerStackInstance imageLayerStackInstance = imageLayeredInstance.getStack();

        if (imageLayerStackInstance.getLayerCount() >= ImageSetting.IMAGE_MAX_LAYERS)
            return false;

        openLayer(imageLayeredInstance, new Pixmap(
                imageLayeredInstance.getWidth(), imageLayeredInstance.getHeight(), Pixmap.Format.RGBA8888),
                ImageSetting.IMAGE_LAYER_NAME + imageLayerStackInstance.getNextLayerNumber(), 1f, true);
        imageLayerStackInstance.setActiveLayer(imageLayerStackInstance.getLayerCount() - 1);
        changed(imageLayeredInstance);

        return true;
    }

    boolean removeLayer(ImageLayeredInstance imageLayeredInstance) {

        ImageLayerStackInstance imageLayerStackInstance = imageLayeredInstance.getStack();
        int layerIndex = imageLayerStackInstance.getActiveLayer();

        if (imageLayerStackInstance.getLayerCount() <= 1)
            return false;

        closeDocument(imageLayeredInstance, imageLayerStackInstance.removeLayer(layerIndex));
        imageLayerStackInstance.setActiveLayer(Math.max(0, layerIndex - 1));
        changed(imageLayeredInstance);

        return true;
    }

    boolean moveLayer(ImageLayeredInstance imageLayeredInstance, int direction) {

        ImageLayerStackInstance imageLayerStackInstance = imageLayeredInstance.getStack();
        int layerIndex = imageLayerStackInstance.getActiveLayer();
        int targetIndex = layerIndex + direction;

        if (targetIndex < 0 || targetIndex >= imageLayerStackInstance.getLayerCount())
            return false;

        imageLayerStackInstance.moveLayer(layerIndex, targetIndex);
        changed(imageLayeredInstance);

        return true;
    }

    boolean selectLayer(ImageLayeredInstance imageLayeredInstance, int layerIndex) {

        if (layerIndex < 0 || layerIndex >= imageLayeredInstance.getStack().getLayerCount())
            return false;

        imageLayeredInstance.getStack().setActiveLayer(layerIndex);

        return true;
    }

    boolean toggleLayerVisible(ImageLayeredInstance imageLayeredInstance, int layerIndex) {

        ImageLayerStackInstance imageLayerStackInstance = imageLayeredInstance.getStack();

        if (layerIndex < 0 || layerIndex >= imageLayerStackInstance.getLayerCount())
            return false;

        imageLayerStackInstance.setLayerVisible(layerIndex, !imageLayerStackInstance.isLayerVisible(layerIndex));
        changed(imageLayeredInstance);

        return true;
    }

    void setOpacity(ImageLayeredInstance imageLayeredInstance, float opacity) {

        ImageLayerStackInstance imageLayerStackInstance = imageLayeredInstance.getStack();

        imageLayerStackInstance.setOpacity(imageLayerStackInstance.getActiveLayer(), Math.clamp(opacity, 0f, 1f));
        changed(imageLayeredInstance);
    }

    void renameLayer(ImageLayeredInstance imageLayeredInstance, String layerName) {

        ImageLayerStackInstance imageLayerStackInstance = imageLayeredInstance.getStack();

        imageLayerStackInstance.setLayerName(imageLayerStackInstance.getActiveLayer(), layerName.strip());
        imageLayerStackInstance.markLayersChanged(true);
    }

    int findLayer(ImageLayeredInstance imageLayeredInstance, String documentName) {

        ImageLayerStackInstance imageLayerStackInstance = imageLayeredInstance.getStack();

        for (int i = 0; i < imageLayerStackInstance.getLayerCount(); i++)
            if (imageLayerStackInstance.getLayer(i).getImageName().equals(documentName))
                return i;

        return EngineSetting.INDEX_NOT_FOUND;
    }

    private void changed(ImageLayeredInstance imageLayeredInstance) {

        imageLayeredInstance.getStack().markLayersChanged(true);
        recompositeAll(imageLayeredInstance);
    }

    // Saved \\

    void markSaved(ImageLayeredInstance imageLayeredInstance) {

        ImageLayerStackInstance imageLayerStackInstance = imageLayeredInstance.getStack();

        for (int i = 0; i < imageLayerStackInstance.getLayerCount(); i++)
            imageLayerStackInstance.getLayer(i).markSaved();

        imageLayerStackInstance.markLayersChanged(false);
    }

    // History \\

    boolean recordStep(
            ImageLayeredInstance imageLayeredInstance,
            ImageDocumentInstance imageDocumentInstance,
            int revisionBefore) {

        if (imageDocumentInstance.getRevision() == revisionBefore)
            return false;

        imageLayeredInstance.getUndoDocuments().add(imageDocumentInstance);
        imageLayeredInstance.getRedoDocuments().clear();

        while (imageLayeredInstance.getUndoDocuments().size() > ImageSetting.IMAGE_HISTORY_MAX_STEPS)
            imageLayeredInstance.getUndoDocuments().remove(0);

        return true;
    }

    boolean stepHistory(ImageLayeredInstance imageLayeredInstance, boolean back) {

        ObjectArrayList<ImageDocumentInstance> from = back ? imageLayeredInstance.getUndoDocuments()
                : imageLayeredInstance.getRedoDocuments();
        ObjectArrayList<ImageDocumentInstance> to = back ? imageLayeredInstance.getRedoDocuments()
                : imageLayeredInstance.getUndoDocuments();

        while (!from.isEmpty()) {

            ImageDocumentInstance imageDocumentInstance = from.pop();

            if (back ? imageManager.undo(imageDocumentInstance) : imageManager.redo(imageDocumentInstance)) {
                to.push(imageDocumentInstance);
                return true;
            }
        }

        return false;
    }

    // Close \\

    void closeDocument(ImageLayeredInstance imageLayeredInstance, ImageDocumentInstance imageDocumentInstance) {

        imageLayeredInstance.getUndoDocuments().removeIf(step -> step == imageDocumentInstance);
        imageLayeredInstance.getRedoDocuments().removeIf(step -> step == imageDocumentInstance);
        imageManager.closeImage(imageDocumentInstance.getImageName());
    }

    void closeLayers(ImageLayeredInstance imageLayeredInstance) {

        ImageLayerStackInstance imageLayerStackInstance = imageLayeredInstance.getStack();

        for (int i = 0; i < imageLayerStackInstance.getLayerCount(); i++)
            imageManager.closeImage(imageLayerStackInstance.getLayer(i).getImageName());

        if (imageLayeredInstance.getComposite() != null)
            imageManager.closeImage(imageLayeredInstance.getComposite().getImageName());
    }

    // File \\

    int readWidth(ArpgObjectStruct arpg) {
        return ArpgUtility.getInt(arpg, ImageSetting.IMAGE_FILE_KEY_WIDTH, 0);
    }

    int readHeight(ArpgObjectStruct arpg) {
        return ArpgUtility.getInt(arpg, ImageSetting.IMAGE_FILE_KEY_HEIGHT, 0);
    }

    boolean readLayers(ImageLayeredInstance imageLayeredInstance, ArpgObjectStruct arpg) {

        ImageLayerStackInstance imageLayerStackInstance = imageLayeredInstance.getStack();
        ArpgArrayStruct layerArray = ArpgUtility.validateArray(arpg, ImageSetting.IMAGE_FILE_KEY_LAYERS);

        for (int i = 0; i < layerArray.size(); i++) {

            ArpgObjectStruct layerArpg = layerArray.get(i).getAsObject();
            Pixmap pixmap = decode(
                    imageLayeredInstance, ArpgUtility.validateBytes(layerArpg, ImageSetting.IMAGE_FILE_KEY_PIXELS));

            if (pixmap == null)
                return false;

            openLayer(
                    imageLayeredInstance,
                    pixmap,
                    ArpgUtility.validateString(layerArpg, ImageSetting.IMAGE_FILE_KEY_NAME),
                    ArpgUtility.validateFloat(layerArpg, ImageSetting.IMAGE_FILE_KEY_OPACITY),
                    ArpgUtility.validateBoolean(layerArpg, ImageSetting.IMAGE_FILE_KEY_VISIBLE));
        }

        if (imageLayerStackInstance.getLayerCount() == 0)
            return false;

        imageLayerStackInstance.setActiveLayer(Math.clamp(
                ArpgUtility.getInt(arpg, ImageSetting.IMAGE_FILE_KEY_ACTIVE_LAYER, 0),
                0,
                imageLayerStackInstance.getLayerCount() - 1));
        imageLayerStackInstance.setNextLayerNumber(Math.max(
                imageLayerStackInstance.getNextLayerNumber(),
                ArpgUtility.getInt(
                        arpg, ImageSetting.IMAGE_FILE_KEY_NEXT_LAYER, imageLayerStackInstance.getNextLayerNumber())));

        return true;
    }

    Pixmap decode(ImageLayeredInstance imageLayeredInstance, byte[] bytes) {

        Pixmap pixmap = imageManager.decodeImage(bytes);

        if (pixmap == null)
            return null;

        if (pixmap.getWidth() == imageLayeredInstance.getWidth()
                && pixmap.getHeight() == imageLayeredInstance.getHeight())
            return pixmap;

        pixmap.dispose();
        errorLog("An image layer does not match its image's size: " + imageLayeredInstance.getFile().getAbsolutePath());

        return null;
    }

    boolean writeLayers(ImageLayeredInstance imageLayeredInstance, ArpgObjectStruct arpg) {

        ImageLayerStackInstance imageLayerStackInstance = imageLayeredInstance.getStack();
        ArpgArrayStruct layerArray = new ArpgArrayStruct();

        arpg.addProperty(ImageSetting.IMAGE_FILE_KEY_WIDTH, imageLayeredInstance.getWidth());
        arpg.addProperty(ImageSetting.IMAGE_FILE_KEY_HEIGHT, imageLayeredInstance.getHeight());
        arpg.addProperty(ImageSetting.IMAGE_FILE_KEY_ACTIVE_LAYER, imageLayerStackInstance.getActiveLayer());
        arpg.addProperty(ImageSetting.IMAGE_FILE_KEY_NEXT_LAYER, imageLayerStackInstance.getNextLayerNumber());

        for (int i = 0; i < imageLayerStackInstance.getLayerCount(); i++) {

            ArpgObjectStruct layerArpg = new ArpgObjectStruct();
            byte[] pixels = imageManager.encodeImage(imageLayerStackInstance.getLayer(i).getPixmap());

            if (pixels == null)
                return false;

            layerArpg.addProperty(ImageSetting.IMAGE_FILE_KEY_NAME, imageLayerStackInstance.getLayerName(i));
            layerArpg.addProperty(ImageSetting.IMAGE_FILE_KEY_OPACITY, imageLayerStackInstance.getOpacity(i));
            layerArpg.addProperty(ImageSetting.IMAGE_FILE_KEY_VISIBLE, imageLayerStackInstance.isLayerVisible(i));
            layerArpg.addProperty(ImageSetting.IMAGE_FILE_KEY_PIXELS, pixels);
            layerArray.add(layerArpg);
        }

        arpg.add(ImageSetting.IMAGE_FILE_KEY_LAYERS, layerArray);

        return true;
    }

    // Utility \\

    String toDocumentName(ImageLayeredInstance imageLayeredInstance, String part) {
        return imageLayeredInstance.getDocumentPrefix() + imageLayeredInstance.getImageName()
                + ImageSetting.IMAGE_DOCUMENT_SEPARATOR + part;
    }
}
