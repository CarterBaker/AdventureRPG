package application.bootstrap.imagepipeline.imagelayer;

import application.bootstrap.imagepipeline.imagedocument.ImageDocumentInstance;
import engine.assets.image.Pixmap;
import engine.root.InstancePackage;
import it.unimi.dsi.fastutil.booleans.BooleanArrayList;
import it.unimi.dsi.fastutil.floats.FloatArrayList;
import it.unimi.dsi.fastutil.objects.ObjectArrayList;

public class ImageLayerStackInstance extends InstancePackage {

    /*
     * A layered image, the one model every editor that paints an image works
     * on, as a painting tool's document is: its size, its layers bottom
     * first, each an image document so every stroke is an undo step, with
     * its name, opacity and whether it is shown, the layer painted, and the
     * flattened result ImageManager lays the layers into. Where the base
     * keeps its own alpha, as a texture map's does, the layers above it only
     * colour it; otherwise every layer is laid over the one below by its
     * alpha, the base included. The layer revision moves whenever the stack,
     * its pick or its eyes do.
     */

    // Size
    private int width;
    private int height;
    private boolean baseAlphaKept;

    // Layers
    private ObjectArrayList<ImageDocumentInstance> layers;
    private ObjectArrayList<String> layerNames;
    private FloatArrayList opacities;
    private BooleanArrayList visibilities;
    private int activeLayer;
    private int nextLayerNumber;
    private boolean layersChanged;
    private int layerRevision;

    // Composite
    private Pixmap composite;

    // Internal \\

    @Override
    protected void create() {

        // Layers
        this.layers = new ObjectArrayList<>();
        this.layerNames = new ObjectArrayList<>();
        this.opacities = new FloatArrayList();
        this.visibilities = new BooleanArrayList();
    }

    // Constructor \\

    public void constructor(int width, int height, boolean baseAlphaKept) {

        // Size
        this.width = width;
        this.height = height;
        this.baseAlphaKept = baseAlphaKept;

        // Composite
        this.composite = new Pixmap(width, height, Pixmap.Format.RGBA8888);
    }

    // Layers \\

    public void addLayer(ImageDocumentInstance imageDocumentInstance, String layerName, float opacity) {
        addLayer(imageDocumentInstance, layerName, opacity, true);
    }

    public void addLayer(
            ImageDocumentInstance imageDocumentInstance,
            String layerName,
            float opacity,
            boolean visible) {

        layers.add(imageDocumentInstance);
        layerNames.add(layerName);
        opacities.add(opacity);
        visibilities.add(visible);
        nextLayerNumber++;
        layerRevision++;
    }

    public ImageDocumentInstance removeLayer(int layerIndex) {

        opacities.removeFloat(layerIndex);
        visibilities.removeBoolean(layerIndex);
        layerNames.remove(layerIndex);
        layerRevision++;

        return layers.remove(layerIndex);
    }

    public void moveLayer(int layerIndex, int targetIndex) {

        layers.add(targetIndex, layers.remove(layerIndex));
        layerNames.add(targetIndex, layerNames.remove(layerIndex));
        opacities.add(targetIndex, opacities.removeFloat(layerIndex));
        visibilities.add(targetIndex, visibilities.removeBoolean(layerIndex));
        this.activeLayer = targetIndex;
        layerRevision++;
    }

    public void setOpacity(int layerIndex, float opacity) {
        opacities.set(layerIndex, opacity);
    }

    public void setLayerName(int layerIndex, String layerName) {

        layerNames.set(layerIndex, layerName);
        layerRevision++;
    }

    public void setActiveLayer(int activeLayer) {

        this.activeLayer = activeLayer;
        layerRevision++;
    }

    public void setLayerVisible(int layerIndex, boolean visible) {

        visibilities.set(layerIndex, visible);
        layerRevision++;
    }

    public void setNextLayerNumber(int nextLayerNumber) {
        this.nextLayerNumber = nextLayerNumber;
    }

    public void markLayersChanged(boolean layersChanged) {
        this.layersChanged = layersChanged;
    }

    public boolean isDirty() {

        if (layersChanged)
            return true;

        for (int i = 0; i < layers.size(); i++)
            if (layers.get(i).isDirty())
                return true;

        return false;
    }

    // Accessible \\

    public int getWidth() {
        return width;
    }

    public int getHeight() {
        return height;
    }

    public boolean isBaseAlphaKept() {
        return baseAlphaKept;
    }

    public int getLayerCount() {
        return layers.size();
    }

    public ImageDocumentInstance getLayer(int layerIndex) {
        return layers.get(layerIndex);
    }

    public String getLayerName(int layerIndex) {
        return layerNames.get(layerIndex);
    }

    public float getOpacity(int layerIndex) {
        return opacities.getFloat(layerIndex);
    }

    public boolean isLayerVisible(int layerIndex) {
        return visibilities.getBoolean(layerIndex);
    }

    public int getLayerRevision() {
        return layerRevision;
    }

    public int getActiveLayer() {
        return activeLayer;
    }

    public int getNextLayerNumber() {
        return nextLayerNumber;
    }

    public Pixmap getComposite() {
        return composite;
    }
}
