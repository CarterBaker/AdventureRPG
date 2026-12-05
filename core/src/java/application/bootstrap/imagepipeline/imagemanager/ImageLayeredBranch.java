package application.bootstrap.imagepipeline.imagemanager;

import application.bootstrap.imagepipeline.imagedocument.ImageDocumentInstance;
import application.bootstrap.imagepipeline.imagelayer.ImageLayerStackStruct;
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
    private ImageRegionStruct regionScratch;

    // Base \\

    @Override
    protected void create() {
        this.regionScratch = new ImageRegionStruct();
    }

    @Override
    protected void get() {
        this.imageManager = get(ImageManager.class);
    }

    // Open \\

    // The document the image's flattened layers are shown through
    void openComposite(ImageLayeredInstance layered) {
        layered.setComposite(imageManager.openImage(
                toDocumentName(layered, EngineSetting.IMAGE_DOCUMENT_COMPOSITE),
                layered.getFile(),
                layered.getStack().getComposite(),
                false));
    }

    // A layer on top of the stack as an image document, laid flat into the composite whenever anything changes it
    ImageDocumentInstance openLayer(
            ImageLayeredInstance layered,
            Pixmap pixmap,
            String layerName,
            float opacity,
            boolean visible) {

        ImageLayerStackStruct stack = layered.getStack();
        String imageName = toDocumentName(layered, EngineSetting.IMAGE_DOCUMENT_LAYER + stack.getNextLayerNumber());
        ImageDocumentInstance layer = imageManager.openImage(imageName, layered.getFile(), pixmap, false);

        imageManager.addEditListener(imageName, region -> recomposite(
                layered, region.getMinX(), region.getMinY(), region.getMaxX(), region.getMaxY()));
        stack.addLayer(layer, layerName, opacity, visible);

        return layer;
    }

    // Composite \\

    void recomposite(ImageLayeredInstance layered, int minX, int minY, int maxX, int maxY) {

        imageManager.compositeLayers(layered.getStack(), minX, minY, maxX, maxY);
        regionScratch.clear();
        regionScratch.include(minX, minY);
        regionScratch.include(maxX, maxY);
        layered.getComposite().queueUpload(regionScratch);
    }

    void recompositeAll(ImageLayeredInstance layered) {
        recomposite(layered, 0, 0, layered.getWidth() - 1, layered.getHeight() - 1);
    }

    // Layers \\

    // A clear layer on top, picked; false when the image holds as many layers as it may
    boolean addLayer(ImageLayeredInstance layered) {

        ImageLayerStackStruct stack = layered.getStack();

        if (stack.getLayerCount() >= EngineSetting.IMAGE_MAX_LAYERS)
            return false;

        openLayer(layered, new Pixmap(layered.getWidth(), layered.getHeight(), Pixmap.Format.RGBA8888),
                EngineSetting.IMAGE_LAYER_NAME + stack.getNextLayerNumber(), 1f, true);
        stack.setActiveLayer(stack.getLayerCount() - 1);
        changed(layered);

        return true;
    }

    // The layer picked removed with its history, the one below it picked next; false for the last layer, which stays
    boolean removeLayer(ImageLayeredInstance layered) {

        ImageLayerStackStruct stack = layered.getStack();
        int layerIndex = stack.getActiveLayer();

        if (stack.getLayerCount() <= 1)
            return false;

        closeDocument(layered, stack.removeLayer(layerIndex));
        stack.setActiveLayer(Math.max(0, layerIndex - 1));
        changed(layered);

        return true;
    }

    // The layer painted moved a place up the stack, or down for a negative step — false at either end
    boolean moveLayer(ImageLayeredInstance layered, int direction) {

        ImageLayerStackStruct stack = layered.getStack();
        int layerIndex = stack.getActiveLayer();
        int targetIndex = layerIndex + direction;

        if (targetIndex < 0 || targetIndex >= stack.getLayerCount())
            return false;

        stack.moveLayer(layerIndex, targetIndex);
        changed(layered);

        return true;
    }

    // False for an index no layer stands at
    boolean selectLayer(ImageLayeredInstance layered, int layerIndex) {

        if (layerIndex < 0 || layerIndex >= layered.getStack().getLayerCount())
            return false;

        layered.getStack().setActiveLayer(layerIndex);

        return true;
    }

    boolean toggleLayerVisible(ImageLayeredInstance layered, int layerIndex) {

        ImageLayerStackStruct stack = layered.getStack();

        if (layerIndex < 0 || layerIndex >= stack.getLayerCount())
            return false;

        stack.setLayerVisible(layerIndex, !stack.isLayerVisible(layerIndex));
        changed(layered);

        return true;
    }

    void setOpacity(ImageLayeredInstance layered, float opacity) {

        ImageLayerStackStruct stack = layered.getStack();

        stack.setOpacity(stack.getActiveLayer(), Math.clamp(opacity, 0f, 1f));
        changed(layered);
    }

    void renameLayer(ImageLayeredInstance layered, String layerName) {

        ImageLayerStackStruct stack = layered.getStack();

        stack.setLayerName(stack.getActiveLayer(), layerName.strip());
        stack.markLayersChanged(true);
    }

    // The layer whose document carries the name given, INDEX_NOT_FOUND for none
    int findLayer(ImageLayeredInstance layered, String documentName) {

        ImageLayerStackStruct stack = layered.getStack();

        for (int i = 0; i < stack.getLayerCount(); i++)
            if (stack.getLayer(i).getImageName().equals(documentName))
                return i;

        return EngineSetting.INDEX_NOT_FOUND;
    }

    // A change to the stack: laid flat again and marked unsaved
    private void changed(ImageLayeredInstance layered) {
        layered.getStack().markLayersChanged(true);
        recompositeAll(layered);
    }

    // Saved \\

    // Every layer and the stack marked as saved
    void markSaved(ImageLayeredInstance layered) {

        ImageLayerStackStruct stack = layered.getStack();

        for (int i = 0; i < stack.getLayerCount(); i++)
            stack.getLayer(i).markSaved();

        stack.markLayersChanged(false);
    }

    // History \\

    // A document painted since its revision stood at the one given becomes the image's newest undo step; false when
    // it was not painted
    boolean recordStep(ImageLayeredInstance layered, ImageDocumentInstance document, int revisionBefore) {

        if (document.getRevision() == revisionBefore)
            return false;

        layered.getUndoDocuments().add(document);
        layered.getRedoDocuments().clear();

        while (layered.getUndoDocuments().size() > EngineSetting.IMAGE_HISTORY_MAX_STEPS)
            layered.getUndoDocuments().remove(0);

        return true;
    }

    // The newest step undone, or the newest undone step redone, across every document; false when none was
    boolean stepHistory(ImageLayeredInstance layered, boolean back) {

        ObjectArrayList<ImageDocumentInstance> from = back ? layered.getUndoDocuments() : layered.getRedoDocuments();
        ObjectArrayList<ImageDocumentInstance> to = back ? layered.getRedoDocuments() : layered.getUndoDocuments();

        while (!from.isEmpty()) {

            ImageDocumentInstance document = from.pop();

            if (back ? imageManager.undo(document) : imageManager.redo(document)) {
                to.push(document);
                return true;
            }
        }

        return false;
    }

    // Close \\

    // A document no longer held, let go with its undo steps
    void closeDocument(ImageLayeredInstance layered, ImageDocumentInstance document) {
        layered.getUndoDocuments().removeIf(step -> step == document);
        layered.getRedoDocuments().removeIf(step -> step == document);
        imageManager.closeImage(document.getImageName());
    }

    // Every layer and the composite let go, as the image closes
    void closeLayers(ImageLayeredInstance layered) {

        ImageLayerStackStruct stack = layered.getStack();

        for (int i = 0; i < stack.getLayerCount(); i++)
            imageManager.closeImage(stack.getLayer(i).getImageName());

        if (layered.getComposite() != null)
            imageManager.closeImage(layered.getComposite().getImageName());
    }

    // File \\

    // The size a file records, zero where it records none
    int readWidth(ArpgObjectStruct arpg) {
        return ArpgUtility.getInt(arpg, EngineSetting.IMAGE_FILE_KEY_WIDTH, 0);
    }

    int readHeight(ArpgObjectStruct arpg) {
        return ArpgUtility.getInt(arpg, EngineSetting.IMAGE_FILE_KEY_HEIGHT, 0);
    }

    // The layers of a file laid into an image made at the file's size; false when a layer will not decode
    boolean readLayers(ImageLayeredInstance layered, ArpgObjectStruct arpg) {

        ImageLayerStackStruct stack = layered.getStack();
        ArpgArrayStruct layerArray = ArpgUtility.validateArray(arpg, EngineSetting.IMAGE_FILE_KEY_LAYERS);

        for (int i = 0; i < layerArray.size(); i++) {

            ArpgObjectStruct layerArpg = layerArray.get(i).getAsObject();
            Pixmap pixmap = decode(layered, ArpgUtility.validateBytes(layerArpg, EngineSetting.IMAGE_FILE_KEY_PIXELS));

            if (pixmap == null)
                return false;

            openLayer(
                    layered,
                    pixmap,
                    ArpgUtility.validateString(layerArpg, EngineSetting.IMAGE_FILE_KEY_NAME),
                    ArpgUtility.validateFloat(layerArpg, EngineSetting.IMAGE_FILE_KEY_OPACITY),
                    ArpgUtility.validateBoolean(layerArpg, EngineSetting.IMAGE_FILE_KEY_VISIBLE));
        }

        if (stack.getLayerCount() == 0)
            return false;

        stack.setActiveLayer(Math.clamp(
                ArpgUtility.getInt(arpg, EngineSetting.IMAGE_FILE_KEY_ACTIVE_LAYER, 0), 0, stack.getLayerCount() - 1));
        stack.setNextLayerNumber(Math.max(
                stack.getNextLayerNumber(),
                ArpgUtility.getInt(arpg, EngineSetting.IMAGE_FILE_KEY_NEXT_LAYER, stack.getNextLayerNumber())));

        return true;
    }

    // A file's image bytes as pixels, refused where they are not an image of the layered image's size
    Pixmap decode(ImageLayeredInstance layered, byte[] bytes) {

        Pixmap pixmap = imageManager.decodeImage(bytes);

        if (pixmap == null)
            return null;

        if (pixmap.getWidth() == layered.getWidth() && pixmap.getHeight() == layered.getHeight())
            return pixmap;

        pixmap.dispose();
        errorLog("An image layer does not match its image's size: " + layered.getFile().getAbsolutePath());
        return null;
    }

    // The size and layers written into a file's object; false when a layer cannot be encoded
    boolean writeLayers(ImageLayeredInstance layered, ArpgObjectStruct arpg) {

        ImageLayerStackStruct stack = layered.getStack();
        ArpgArrayStruct layerArray = new ArpgArrayStruct();

        arpg.addProperty(EngineSetting.IMAGE_FILE_KEY_WIDTH, layered.getWidth());
        arpg.addProperty(EngineSetting.IMAGE_FILE_KEY_HEIGHT, layered.getHeight());
        arpg.addProperty(EngineSetting.IMAGE_FILE_KEY_ACTIVE_LAYER, stack.getActiveLayer());
        arpg.addProperty(EngineSetting.IMAGE_FILE_KEY_NEXT_LAYER, stack.getNextLayerNumber());

        for (int i = 0; i < stack.getLayerCount(); i++) {

            ArpgObjectStruct layerArpg = new ArpgObjectStruct();
            byte[] pixels = imageManager.encodeImage(stack.getLayer(i).getPixmap());

            if (pixels == null)
                return false;

            layerArpg.addProperty(EngineSetting.IMAGE_FILE_KEY_NAME, stack.getLayerName(i));
            layerArpg.addProperty(EngineSetting.IMAGE_FILE_KEY_OPACITY, stack.getOpacity(i));
            layerArpg.addProperty(EngineSetting.IMAGE_FILE_KEY_VISIBLE, stack.isLayerVisible(i));
            layerArpg.addProperty(EngineSetting.IMAGE_FILE_KEY_PIXELS, pixels);
            layerArray.add(layerArpg);
        }

        arpg.add(EngineSetting.IMAGE_FILE_KEY_LAYERS, layerArray);

        return true;
    }

    // Utility \\

    // A document's name in ImageManager, unique to its image: the image's prefix, its name and the part it shows
    String toDocumentName(ImageLayeredInstance layered, String part) {
        return layered.getDocumentPrefix() + layered.getImageName() + EngineSetting.IMAGE_DOCUMENT_SEPARATOR + part;
    }
}
