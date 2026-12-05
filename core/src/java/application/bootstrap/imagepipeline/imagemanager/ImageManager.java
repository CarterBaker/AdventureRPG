package application.bootstrap.imagepipeline.imagemanager;

import java.io.File;
import java.util.function.Consumer;

import application.bootstrap.imagepipeline.imagebrush.ImageBrushStruct;
import application.bootstrap.imagepipeline.imagedocument.ImageDocumentInstance;
import application.bootstrap.imagepipeline.imagelayer.ImageLayerStackStruct;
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
    private ImageRegionStruct editRegion;

    // Base \\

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
        this.editRegion = new ImageRegionStruct();
    }

    @Override
    protected void dispose() {
        for (ImageDocumentInstance document : imageName2ImageDocument.values())
            imageTextureBranch.delete(document);
    }

    // Update \\

    @Override
    protected void update() {
        for (ImageDocumentInstance document : imageName2ImageDocument.values())
            imageTextureBranch.upload(document);
    }

    // Management \\

    public ImageDocumentInstance openImage(String imageName, File file, Pixmap pixmap, boolean wrapping) {

        ImageDocumentInstance document = imageName2ImageDocument.get(imageName);

        if (document != null)
            return document;

        document = create(ImageDocumentInstance.class);
        document.constructor(imageName, file, pixmap, wrapping);
        imageName2ImageDocument.put(imageName, document);

        return document;
    }

    public void addEditListener(String imageName, Consumer<ImageRegionStruct> listener) {
        imageName2EditListeners.computeIfAbsent(imageName, name -> new ObjectArrayList<>()).add(listener);
    }

    // Strokes \\

    public void beginStroke(ImageDocumentInstance document, int x, int y, ImageBrushStruct brush) {

        endStroke(document);
        imageHistoryBranch.beginStep(document);
        document.beginStroke(x, y);

        editRegion.clear();
        imageEditBranch.stamp(document, x, y, brush, editRegion);
        notifyEdited(document, editRegion);
    }

    public void continueStroke(ImageDocumentInstance document, int x, int y, ImageBrushStruct brush) {

        if (!document.isStroking() || (x == document.getStrokeX() && y == document.getStrokeY()))
            return;

        editRegion.clear();
        imageEditBranch.stroke(document, x, y, brush, editRegion);
        notifyEdited(document, editRegion);
    }

    public void endStroke(ImageDocumentInstance document) {

        if (!document.isStroking())
            return;

        document.endStroke();
        imageHistoryBranch.commitStep(document);
    }

    public void fill(ImageDocumentInstance document, int x, int y, int color) {

        endStroke(document);
        imageHistoryBranch.beginStep(document);

        editRegion.clear();
        imageEditBranch.fill(document, x, y, color, editRegion);
        imageHistoryBranch.commitStep(document);
        notifyEdited(document, editRegion);
    }

    // A picture pressed onto the document as one undo step, centred at the point, sized and turned
    public void press(
            ImageDocumentInstance document,
            Pixmap picture,
            int x,
            int y,
            float scale,
            float turnDegrees) {

        endStroke(document);
        imageHistoryBranch.beginStep(document);

        editRegion.clear();
        imageEditBranch.press(document, picture, x, y, scale, turnDegrees, editRegion);
        imageHistoryBranch.commitStep(document);
        notifyEdited(document, editRegion);
    }

    // A stroke whose tool works out every pixel itself, one undo step however many stamps it lays
    public void beginPaint(ImageDocumentInstance document) {

        endStroke(document);
        imageHistoryBranch.beginStep(document);
        document.beginStroke(0, 0);
        editRegion.clear();
    }

    public void paintPixel(ImageDocumentInstance document, int x, int y, int color) {
        imageEditBranch.writePixel(document, x, y, color, editRegion);
    }

    // The pixels painted since the last flush handed on, as a stamp of a stroke is shown
    public void flushPaint(ImageDocumentInstance document) {

        notifyEdited(document, editRegion);
        editRegion.clear();
    }

    public int pickColor(ImageDocumentInstance document, int x, int y) {
        return imageEditBranch.readPixel(document, x, y);
    }

    // History \\

    public boolean undo(ImageDocumentInstance document) {

        endStroke(document);

        ImageRegionStruct region = imageHistoryBranch.undo(document);

        if (region == null)
            return false;

        notifyEdited(document, region);
        return true;
    }

    public boolean redo(ImageDocumentInstance document) {

        endStroke(document);

        ImageRegionStruct region = imageHistoryBranch.redo(document);

        if (region == null)
            return false;

        notifyEdited(document, region);
        return true;
    }

    // Disk \\

    public boolean saveImage(ImageDocumentInstance document) {

        endStroke(document);

        if (!imageLibraryBranch.save(document))
            return false;

        document.markSaved();
        return true;
    }

    public boolean reloadImage(ImageDocumentInstance document) {

        endStroke(document);

        if (!imageLibraryBranch.reload(document))
            return false;

        imageHistoryBranch.clear(document);

        editRegion.clear();
        editRegion.include(0, 0);
        editRegion.include(document.getWidth() - 1, document.getHeight() - 1);
        notifyEdited(document, editRegion);

        document.markSaved();
        return true;
    }

    // Pixels flattened by their owner written to a file, as an image saves
    public boolean writeImage(File file, Pixmap pixmap) {
        return imageLibraryBranch.write(file, pixmap);
    }

    // Pixels as the bytes of an image file, for a file that holds images inside it; null when they cannot be
    public byte[] encodeImage(Pixmap pixmap) {
        return imageLibraryBranch.encode(pixmap);
    }

    // The pixels of an image file's bytes, RGBA8888; null when they are not an image
    public Pixmap decodeImage(byte[] bytes) {
        return imageLibraryBranch.decode(bytes);
    }

    // A document no tool edits any longer let go, with its texture and listeners
    public void closeImage(String imageName) {

        ImageDocumentInstance document = imageName2ImageDocument.remove(imageName);

        imageName2EditListeners.remove(imageName);

        if (document != null)
            imageTextureBranch.delete(document);
    }

    // Layers \\

    // A rectangle of a layered image laid flat into its composite
    public void compositeLayers(ImageLayerStackStruct stack, int minX, int minY, int maxX, int maxY) {
        imageLayerBranch.composite(stack, minX, minY, maxX, maxY);
    }

    public void compositeLayers(ImageLayerStackStruct stack) {
        imageLayerBranch.composite(stack, 0, 0, stack.getWidth() - 1, stack.getHeight() - 1);
    }

    // Layered \\

    // A layered image made at a size, its composite open and no layer yet
    public ImageLayeredInstance createLayered(String imageName, File file, String documentPrefix, int width, int height) {

        ImageLayeredInstance layered = create(ImageLayeredInstance.class);

        layered.constructor(imageName, file, documentPrefix, width, height);
        imageLayeredBranch.openComposite(layered);

        return layered;
    }

    // The document a layered image made by its owner, as the Image Editor makes its own, is shown through
    public void openComposite(ImageLayeredInstance layered) {
        imageLayeredBranch.openComposite(layered);
    }

    public ImageDocumentInstance openLayer(
            ImageLayeredInstance layered,
            Pixmap pixmap,
            String layerName,
            float opacity,
            boolean visible) {
        return imageLayeredBranch.openLayer(layered, pixmap, layerName, opacity, visible);
    }

    public void recompositeAll(ImageLayeredInstance layered) {
        imageLayeredBranch.recompositeAll(layered);
    }

    public boolean addLayer(ImageLayeredInstance layered) {
        return imageLayeredBranch.addLayer(layered);
    }

    public boolean removeLayer(ImageLayeredInstance layered) {
        return imageLayeredBranch.removeLayer(layered);
    }

    public boolean moveLayer(ImageLayeredInstance layered, int direction) {
        return imageLayeredBranch.moveLayer(layered, direction);
    }

    public boolean selectLayer(ImageLayeredInstance layered, int layerIndex) {
        return imageLayeredBranch.selectLayer(layered, layerIndex);
    }

    public boolean toggleLayerVisible(ImageLayeredInstance layered, int layerIndex) {
        return imageLayeredBranch.toggleLayerVisible(layered, layerIndex);
    }

    public void setLayerOpacity(ImageLayeredInstance layered, float opacity) {
        imageLayeredBranch.setOpacity(layered, opacity);
    }

    public void renameLayer(ImageLayeredInstance layered, String layerName) {
        imageLayeredBranch.renameLayer(layered, layerName);
    }

    public int findLayer(ImageLayeredInstance layered, String documentName) {
        return imageLayeredBranch.findLayer(layered, documentName);
    }

    public void markLayeredSaved(ImageLayeredInstance layered) {
        imageLayeredBranch.markSaved(layered);
    }

    public boolean recordStep(ImageLayeredInstance layered, ImageDocumentInstance document, int revisionBefore) {
        return imageLayeredBranch.recordStep(layered, document, revisionBefore);
    }

    public boolean stepHistory(ImageLayeredInstance layered, boolean back) {
        return imageLayeredBranch.stepHistory(layered, back);
    }

    public void closeLayeredDocument(ImageLayeredInstance layered, ImageDocumentInstance document) {
        imageLayeredBranch.closeDocument(layered, document);
    }

    public void closeLayered(ImageLayeredInstance layered) {
        imageLayeredBranch.closeLayers(layered);
    }

    public String toDocumentName(ImageLayeredInstance layered, String part) {
        return imageLayeredBranch.toDocumentName(layered, part);
    }

    public int readLayeredWidth(ArpgObjectStruct arpg) {
        return imageLayeredBranch.readWidth(arpg);
    }

    public int readLayeredHeight(ArpgObjectStruct arpg) {
        return imageLayeredBranch.readHeight(arpg);
    }

    public boolean readLayers(ImageLayeredInstance layered, ArpgObjectStruct arpg) {
        return imageLayeredBranch.readLayers(layered, arpg);
    }

    public Pixmap decodeLayer(ImageLayeredInstance layered, byte[] bytes) {
        return imageLayeredBranch.decode(layered, bytes);
    }

    public boolean writeLayers(ImageLayeredInstance layered, ArpgObjectStruct arpg) {
        return imageLayeredBranch.writeLayers(layered, arpg);
    }

    // Maps \\

    // A map worked out of an image by the map's settings, RGBA8888 rows top first, the image's size
    public void generateMap(ImageMap map, Pixmap source, float[] settings, int[] out) {
        imageMapBranch.generate(map, source, settings, out);
    }

    // Texture \\

    // The texture is made and kept current only once a view asks for it; zero until its first upload
    public int useTexture(ImageDocumentInstance document) {

        document.requestTexture();
        return document.getTexture();
    }

    // Utility \\

    private void notifyEdited(ImageDocumentInstance document, ImageRegionStruct region) {

        if (region.isEmpty())
            return;

        document.markEdited();
        document.queueUpload(region);

        ObjectArrayList<Consumer<ImageRegionStruct>> listeners = imageName2EditListeners.get(
                document.getImageName());

        if (listeners != null)
            for (int i = 0; i < listeners.size(); i++)
                listeners.get(i).accept(region);
    }

    // Accessible \\

    public boolean hasImage(String imageName) {
        return imageName2ImageDocument.containsKey(imageName);
    }

    public ImageDocumentInstance getImage(String imageName) {

        ImageDocumentInstance document = imageName2ImageDocument.get(imageName);

        if (document == null)
            throwException("No image named '" + imageName + "' is open.");

        return document;
    }
}
