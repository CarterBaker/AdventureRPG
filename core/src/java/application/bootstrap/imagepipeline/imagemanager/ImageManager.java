package application.bootstrap.imagepipeline.imagemanager;

import java.io.File;
import java.util.function.Consumer;

import application.bootstrap.imagepipeline.imagebrush.ImageBrushStruct;
import application.bootstrap.imagepipeline.imagedocument.ImageDocumentInstance;
import application.bootstrap.imagepipeline.imagelayer.ImageLayerStackInstance;
import application.bootstrap.imagepipeline.imagelayer.ImageLayeredInstance;
import application.bootstrap.imagepipeline.imageregion.ImageRegionStruct;
import application.bootstrap.imagepipeline.util.ImageMap;
import engine.assets.image.Pixmap;
import engine.root.ManagerPackage;
import engine.util.arpg.ArpgObjectStruct;
import it.unimi.dsi.fastutil.objects.Object2ObjectOpenHashMap;
import it.unimi.dsi.fastutil.objects.ObjectArrayList;

public class ImageManager extends ManagerPackage {

    /*
     * Owns every image open for editing, shared by every editor tool and
     * window that edits one — the framework image tools build on. A document
     * edits its owner's own pixels in place, so whatever samples them sees a
     * change the moment it is made. Every change goes through notifyEdited(),
     * which marks the document, queues its region for the GPU texture views
     * draw, and hands the region to the image's edit listeners. Strokes and
     * fills each make one undo step, and so does a paint, whose tool writes
     * its pixels one by one and hands them over a stamp at a time. Edits,
     * history, disk access and the texture each live in their own branch,
     * and so do the things every layered image shares: laying its layers
     * flat, keeping its layers, history and file, and working its maps out
     * of it.
     */

    // Internal
    private ImageEditBranch imageEditBranch;
    private ImageHistoryBranch imageHistoryBranch;
    private ImageLibraryBranch imageLibraryBranch;
    private ImageTextureBranch imageTextureBranch;
    private ImageLayerBranch imageLayerBranch;
    private ImageLayeredBranch imageLayeredBranch;
    private ImageMapBranch imageMapBranch;

    // Palette
    private Object2ObjectOpenHashMap<String, ImageDocumentInstance> imageName2ImageDocument;
    private Object2ObjectOpenHashMap<String, ObjectArrayList<Consumer<ImageRegionStruct>>> imageName2EditListeners;

    // Scratch
    private ImageRegionStruct editImageRegionStruct;

    // Internal \\

    @Override
    protected void create() {

        // Internal
        this.imageEditBranch = create(ImageEditBranch.class);
        this.imageHistoryBranch = create(ImageHistoryBranch.class);
        this.imageLibraryBranch = create(ImageLibraryBranch.class);
        this.imageTextureBranch = create(ImageTextureBranch.class);
        this.imageLayerBranch = create(ImageLayerBranch.class);
        this.imageLayeredBranch = create(ImageLayeredBranch.class);
        this.imageMapBranch = create(ImageMapBranch.class);

        // Palette
        this.imageName2ImageDocument = new Object2ObjectOpenHashMap<>();
        this.imageName2EditListeners = new Object2ObjectOpenHashMap<>();

        // Scratch
        this.editImageRegionStruct = new ImageRegionStruct();
    }

    @Override
    protected void dispose() {
        for (ImageDocumentInstance document : imageName2ImageDocument.values())
            imageTextureBranch.delete(document);
    }

    // Management \\

    public ImageDocumentInstance openImage(String imageName, File file, Pixmap pixmap, boolean wrapping) {
        return openImage(imageName, new File[] { file }, pixmap, wrapping);
    }

    public ImageDocumentInstance openImage(String imageName, File[] files, Pixmap pixmap, boolean wrapping) {

        ImageDocumentInstance imageDocumentInstance = imageName2ImageDocument.get(imageName);

        if (imageDocumentInstance != null)
            return imageDocumentInstance;

        imageDocumentInstance = create(ImageDocumentInstance.class);
        imageDocumentInstance.constructor(imageName, files, pixmap, wrapping);
        imageName2ImageDocument.put(imageName, imageDocumentInstance);

        return imageDocumentInstance;
    }

    public void addEditListener(String imageName, Consumer<ImageRegionStruct> listener) {
        imageName2EditListeners.computeIfAbsent(imageName, name -> new ObjectArrayList<>()).add(listener);
    }

    // Update \\

    @Override
    protected void update() {
        for (ImageDocumentInstance document : imageName2ImageDocument.values())
            imageTextureBranch.upload(document);
    }

    // Strokes \\

    public void beginStroke(
            ImageDocumentInstance imageDocumentInstance,
            int x,
            int y,
            ImageBrushStruct imageBrushStruct) {

        endStroke(imageDocumentInstance);
        imageHistoryBranch.beginStep(imageDocumentInstance);
        imageDocumentInstance.beginStroke(x, y);

        editImageRegionStruct.clear();
        imageEditBranch.stamp(imageDocumentInstance, x, y, imageBrushStruct, editImageRegionStruct);
        notifyEdited(imageDocumentInstance, editImageRegionStruct);
    }

    public void continueStroke(
            ImageDocumentInstance imageDocumentInstance,
            int x,
            int y,
            ImageBrushStruct imageBrushStruct) {

        if (!imageDocumentInstance.isStroking()
                || (x == imageDocumentInstance.getStrokeX() && y == imageDocumentInstance.getStrokeY()))
            return;

        editImageRegionStruct.clear();
        imageEditBranch.stroke(imageDocumentInstance, x, y, imageBrushStruct, editImageRegionStruct);
        notifyEdited(imageDocumentInstance, editImageRegionStruct);
    }

    public void endStroke(ImageDocumentInstance imageDocumentInstance) {

        if (!imageDocumentInstance.isStroking())
            return;

        imageDocumentInstance.endStroke();
        imageHistoryBranch.commitStep(imageDocumentInstance);
    }

    public void fill(ImageDocumentInstance imageDocumentInstance, int x, int y, int color) {

        endStroke(imageDocumentInstance);
        imageHistoryBranch.beginStep(imageDocumentInstance);

        editImageRegionStruct.clear();
        imageEditBranch.fill(imageDocumentInstance, x, y, color, editImageRegionStruct);
        imageHistoryBranch.commitStep(imageDocumentInstance);
        notifyEdited(imageDocumentInstance, editImageRegionStruct);
    }

    public void replaceColor(ImageDocumentInstance imageDocumentInstance, int color, int replacementColor) {

        endStroke(imageDocumentInstance);
        imageHistoryBranch.beginStep(imageDocumentInstance);

        editImageRegionStruct.clear();
        imageEditBranch.replaceColor(imageDocumentInstance, color, replacementColor, editImageRegionStruct);
        imageHistoryBranch.commitStep(imageDocumentInstance);
        notifyEdited(imageDocumentInstance, editImageRegionStruct);
    }

    public void press(
            ImageDocumentInstance imageDocumentInstance,
            Pixmap picture,
            int x,
            int y,
            float scale,
            float turnDegrees) {

        endStroke(imageDocumentInstance);
        imageHistoryBranch.beginStep(imageDocumentInstance);

        editImageRegionStruct.clear();
        imageEditBranch.press(imageDocumentInstance, picture, x, y, scale, turnDegrees, editImageRegionStruct);
        imageHistoryBranch.commitStep(imageDocumentInstance);
        notifyEdited(imageDocumentInstance, editImageRegionStruct);
    }

    public void beginPaint(ImageDocumentInstance imageDocumentInstance) {

        endStroke(imageDocumentInstance);
        imageHistoryBranch.beginStep(imageDocumentInstance);
        imageDocumentInstance.beginStroke(0, 0);
        editImageRegionStruct.clear();
    }

    public void paintPixel(ImageDocumentInstance imageDocumentInstance, int x, int y, int color) {
        imageEditBranch.writePixel(imageDocumentInstance, x, y, color, editImageRegionStruct);
    }

    public void flushPaint(ImageDocumentInstance imageDocumentInstance) {

        notifyEdited(imageDocumentInstance, editImageRegionStruct);
        editImageRegionStruct.clear();
    }

    public int pickColor(ImageDocumentInstance imageDocumentInstance, int x, int y) {
        return imageEditBranch.readPixel(imageDocumentInstance, x, y);
    }

    // History \\

    public boolean undo(ImageDocumentInstance imageDocumentInstance) {

        endStroke(imageDocumentInstance);

        ImageRegionStruct imageRegionStruct = imageHistoryBranch.undo(imageDocumentInstance);

        if (imageRegionStruct == null)
            return false;

        notifyEdited(imageDocumentInstance, imageRegionStruct);

        return true;
    }

    public boolean redo(ImageDocumentInstance imageDocumentInstance) {

        endStroke(imageDocumentInstance);

        ImageRegionStruct imageRegionStruct = imageHistoryBranch.redo(imageDocumentInstance);

        if (imageRegionStruct == null)
            return false;

        notifyEdited(imageDocumentInstance, imageRegionStruct);

        return true;
    }

    // Disk \\

    public boolean saveImage(ImageDocumentInstance imageDocumentInstance) {

        endStroke(imageDocumentInstance);

        if (!imageLibraryBranch.save(imageDocumentInstance))
            return false;

        imageDocumentInstance.markSaved();

        return true;
    }

    public boolean reloadImage(ImageDocumentInstance imageDocumentInstance) {

        endStroke(imageDocumentInstance);

        if (!imageLibraryBranch.reload(imageDocumentInstance))
            return false;

        imageHistoryBranch.clear(imageDocumentInstance);

        editImageRegionStruct.clear();
        editImageRegionStruct.include(0, 0);
        editImageRegionStruct.include(imageDocumentInstance.getWidth() - 1, imageDocumentInstance.getHeight() - 1);
        notifyEdited(imageDocumentInstance, editImageRegionStruct);

        imageDocumentInstance.markSaved();

        return true;
    }

    public boolean writeImage(File file, Pixmap pixmap) {
        return imageLibraryBranch.write(file, pixmap);
    }

    public byte[] encodeImage(Pixmap pixmap) {
        return imageLibraryBranch.encode(pixmap);
    }

    public Pixmap decodeImage(byte[] bytes) {
        return imageLibraryBranch.decode(bytes);
    }

    public void closeImage(String imageName) {

        ImageDocumentInstance imageDocumentInstance = imageName2ImageDocument.remove(imageName);

        imageName2EditListeners.remove(imageName);

        if (imageDocumentInstance != null)
            imageTextureBranch.delete(imageDocumentInstance);
    }

    // Layers \\

    public void compositeLayers(
            ImageLayerStackInstance imageLayerStackInstance,
            int minX,
            int minY,
            int maxX,
            int maxY) {
        imageLayerBranch.composite(imageLayerStackInstance, minX, minY, maxX, maxY);
    }

    public void compositeLayers(ImageLayerStackInstance imageLayerStackInstance) {
        imageLayerBranch.composite(
                imageLayerStackInstance,
                0,
                0,
                imageLayerStackInstance.getWidth() - 1,
                imageLayerStackInstance.getHeight() - 1);
    }

    // Layered \\

    public ImageLayeredInstance createLayered(
            String imageName,
            File file,
            String documentPrefix,
            int width,
            int height) {

        ImageLayeredInstance imageLayeredInstance = create(ImageLayeredInstance.class);

        imageLayeredInstance.constructor(imageName, file, documentPrefix, width, height);
        imageLayeredBranch.openComposite(imageLayeredInstance);

        return imageLayeredInstance;
    }

    public void openComposite(ImageLayeredInstance imageLayeredInstance) {
        imageLayeredBranch.openComposite(imageLayeredInstance);
    }

    public ImageDocumentInstance openLayer(
            ImageLayeredInstance imageLayeredInstance,
            Pixmap pixmap,
            String layerName,
            float opacity,
            boolean visible) {
        return imageLayeredBranch.openLayer(imageLayeredInstance, pixmap, layerName, opacity, visible);
    }

    public void recompositeAll(ImageLayeredInstance imageLayeredInstance) {
        imageLayeredBranch.recompositeAll(imageLayeredInstance);
    }

    public boolean addLayer(ImageLayeredInstance imageLayeredInstance) {
        return imageLayeredBranch.addLayer(imageLayeredInstance);
    }

    public boolean removeLayer(ImageLayeredInstance imageLayeredInstance) {
        return imageLayeredBranch.removeLayer(imageLayeredInstance);
    }

    public boolean moveLayer(ImageLayeredInstance imageLayeredInstance, int direction) {
        return imageLayeredBranch.moveLayer(imageLayeredInstance, direction);
    }

    public boolean selectLayer(ImageLayeredInstance imageLayeredInstance, int layerIndex) {
        return imageLayeredBranch.selectLayer(imageLayeredInstance, layerIndex);
    }

    public boolean toggleLayerVisible(ImageLayeredInstance imageLayeredInstance, int layerIndex) {
        return imageLayeredBranch.toggleLayerVisible(imageLayeredInstance, layerIndex);
    }

    public void setLayerOpacity(ImageLayeredInstance imageLayeredInstance, float opacity) {
        imageLayeredBranch.setOpacity(imageLayeredInstance, opacity);
    }

    public void renameLayer(ImageLayeredInstance imageLayeredInstance, String layerName) {
        imageLayeredBranch.renameLayer(imageLayeredInstance, layerName);
    }

    public int findLayer(ImageLayeredInstance imageLayeredInstance, String documentName) {
        return imageLayeredBranch.findLayer(imageLayeredInstance, documentName);
    }

    public void markLayeredSaved(ImageLayeredInstance imageLayeredInstance) {
        imageLayeredBranch.markSaved(imageLayeredInstance);
    }

    public boolean recordStep(
            ImageLayeredInstance imageLayeredInstance,
            ImageDocumentInstance imageDocumentInstance,
            int revisionBefore) {
        return imageLayeredBranch.recordStep(imageLayeredInstance, imageDocumentInstance, revisionBefore);
    }

    public boolean stepHistory(ImageLayeredInstance imageLayeredInstance, boolean back) {
        return imageLayeredBranch.stepHistory(imageLayeredInstance, back);
    }

    public void closeLayeredDocument(
            ImageLayeredInstance imageLayeredInstance,
            ImageDocumentInstance imageDocumentInstance) {
        imageLayeredBranch.closeDocument(imageLayeredInstance, imageDocumentInstance);
    }

    public void closeLayered(ImageLayeredInstance imageLayeredInstance) {
        imageLayeredBranch.closeLayers(imageLayeredInstance);
    }

    public String toDocumentName(ImageLayeredInstance imageLayeredInstance, String part) {
        return imageLayeredBranch.toDocumentName(imageLayeredInstance, part);
    }

    public int readLayeredWidth(ArpgObjectStruct arpg) {
        return imageLayeredBranch.readWidth(arpg);
    }

    public int readLayeredHeight(ArpgObjectStruct arpg) {
        return imageLayeredBranch.readHeight(arpg);
    }

    public boolean readLayers(ImageLayeredInstance imageLayeredInstance, ArpgObjectStruct arpg) {
        return imageLayeredBranch.readLayers(imageLayeredInstance, arpg);
    }

    public Pixmap decodeLayer(ImageLayeredInstance imageLayeredInstance, byte[] bytes) {
        return imageLayeredBranch.decode(imageLayeredInstance, bytes);
    }

    public boolean writeLayers(ImageLayeredInstance imageLayeredInstance, ArpgObjectStruct arpg) {
        return imageLayeredBranch.writeLayers(imageLayeredInstance, arpg);
    }

    // Maps \\

    public void generateMap(ImageMap map, Pixmap source, float[] settings, int[] out) {
        imageMapBranch.generate(map, source, settings, out);
    }

    // Texture \\

    public int useTexture(ImageDocumentInstance imageDocumentInstance) {

        imageDocumentInstance.requestTexture();

        return imageDocumentInstance.getTexture();
    }

    // Utility \\

    private void notifyEdited(ImageDocumentInstance imageDocumentInstance, ImageRegionStruct imageRegionStruct) {

        if (imageRegionStruct.isEmpty())
            return;

        imageDocumentInstance.markEdited(imageRegionStruct);
        imageDocumentInstance.queueUpload(imageRegionStruct);

        ObjectArrayList<Consumer<ImageRegionStruct>> listeners = imageName2EditListeners.get(
                imageDocumentInstance.getImageName());

        if (listeners != null)
            for (int i = 0; i < listeners.size(); i++)
                listeners.get(i).accept(imageRegionStruct);
    }

    // Accessible \\

    public boolean hasImage(String imageName) {
        return imageName2ImageDocument.containsKey(imageName);
    }

    public ImageDocumentInstance getImage(String imageName) {

        ImageDocumentInstance imageDocumentInstance = imageName2ImageDocument.get(imageName);

        if (imageDocumentInstance == null)
            throwException("No image named '" + imageName + "' is open.");

        return imageDocumentInstance;
    }
}
