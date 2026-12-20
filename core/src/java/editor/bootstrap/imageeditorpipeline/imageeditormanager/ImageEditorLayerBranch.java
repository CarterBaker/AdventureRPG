package editor.bootstrap.imageeditorpipeline.imageeditormanager;

import editor.bootstrap.imageeditorpipeline.ImageEditorSetting;
import editor.bootstrap.imageeditorpipeline.imageproject.ImageProjectInstance;
import application.bootstrap.imagepipeline.imagedocument.ImageDocumentInstance;
import application.bootstrap.imagepipeline.imagelayer.ImageLayerStackInstance;
import application.bootstrap.imagepipeline.imagemanager.ImageManager;
import engine.assets.image.Pixmap;
import engine.root.BranchPackage;

class ImageEditorLayerBranch extends BranchPackage {

    /*
     * The layers of an image open in the Image Editor, kept as every layered
     * image's are by ImageManager, the game's designs alike: each laid flat
     * into the image's composite whenever anything changes it, a new layer
     * clear and on top, any layer removable while one remains, hidden,
     * renamed or faded, and the one picked painted. This branch adds what the
     * editor says of each change and moves its rows on; closing an image also
     * lets its maps go.
     */

    // Internal
    private ImageEditorManager imageEditorManager;
    private ImageManager imageManager;
    private ImageEditorMapBranch imageEditorMapBranch;

    // Internal \\

    @Override
    protected void get() {

        this.imageEditorManager = get(ImageEditorManager.class);
        this.imageManager = get(ImageManager.class);
        this.imageEditorMapBranch = get(ImageEditorMapBranch.class);
    }

    // Open \\

    void openComposite(ImageProjectInstance imageProjectInstance) {
        imageManager.openComposite(imageProjectInstance);
    }

    ImageDocumentInstance openLayer(
            ImageProjectInstance imageProjectInstance,
            Pixmap pixmap,
            String layerName,
            float opacity,
            boolean visible) {
        return imageManager.openLayer(imageProjectInstance, pixmap, layerName, opacity, visible);
    }

    void recompositeAll(ImageProjectInstance imageProjectInstance) {
        imageManager.recompositeAll(imageProjectInstance);
    }

    // Layers \\

    void addLayer(ImageProjectInstance imageProjectInstance) {

        if (!imageManager.addLayer(imageProjectInstance)) {
            imageEditorManager.setStatusMessage(ImageEditorSetting.IMAGE_EDITOR_MESSAGE_LAYER_FULL);
            return;
        }

        ImageLayerStackInstance imageLayerStackInstance = imageProjectInstance.getStack();

        imageEditorManager.setStatusMessage(
                ImageEditorSetting.IMAGE_EDITOR_MESSAGE_LAYER_ADDED
                + imageLayerStackInstance.getLayerName(imageLayerStackInstance.getActiveLayer()));
    }

    void removeLayer(ImageProjectInstance imageProjectInstance) {

        ImageLayerStackInstance imageLayerStackInstance = imageProjectInstance.getStack();
        String layerName = imageLayerStackInstance.getLayerName(imageLayerStackInstance.getActiveLayer());

        if (!imageManager.removeLayer(imageProjectInstance)) {
            imageEditorManager.setStatusMessage(ImageEditorSetting.IMAGE_EDITOR_MESSAGE_LAYER_LAST);
            return;
        }

        imageEditorManager.setStatusMessage(ImageEditorSetting.IMAGE_EDITOR_MESSAGE_LAYER_REMOVED + layerName);
    }

    void moveLayer(ImageProjectInstance imageProjectInstance, int direction) {

        ImageLayerStackInstance imageLayerStackInstance = imageProjectInstance.getStack();

        if (!imageManager.moveLayer(imageProjectInstance, direction)) {
            imageEditorManager.setStatusMessage(ImageEditorSetting.IMAGE_EDITOR_MESSAGE_LAYER_END);
            return;
        }

        imageEditorManager.setStatusMessage(
                ImageEditorSetting.IMAGE_EDITOR_MESSAGE_LAYER_MOVED
                + imageLayerStackInstance.getLayerName(imageLayerStackInstance.getActiveLayer()));
    }

    void selectLayer(ImageProjectInstance imageProjectInstance, int layerIndex) {
        if (imageManager.selectLayer(imageProjectInstance, layerIndex))
            imageEditorManager.notifyChanged();
    }

    void toggleLayerVisible(ImageProjectInstance imageProjectInstance, int layerIndex) {
        if (imageManager.toggleLayerVisible(imageProjectInstance, layerIndex))
            imageEditorManager.notifyChanged();
    }

    void setOpacity(ImageProjectInstance imageProjectInstance, float opacity) {

        imageManager.setLayerOpacity(imageProjectInstance, opacity);
        imageEditorManager.notifyChanged();
    }

    void renameLayer(ImageProjectInstance imageProjectInstance, String layerName) {

        imageManager.renameLayer(imageProjectInstance, layerName);
        imageEditorManager.notifyChanged();
    }

    int findLayer(ImageProjectInstance imageProjectInstance, String layerKey) {
        return imageManager.findLayer(imageProjectInstance, layerKey);
    }

    // Close \\

    void closeDocument(ImageProjectInstance imageProjectInstance, ImageDocumentInstance imageDocumentInstance) {
        imageManager.closeLayeredDocument(imageProjectInstance, imageDocumentInstance);
    }

    void closeProject(ImageProjectInstance imageProjectInstance) {

        imageManager.closeLayered(imageProjectInstance);
        imageEditorMapBranch.closeMaps(imageProjectInstance);
    }

    // Utility \\

    String toDocumentName(ImageProjectInstance imageProjectInstance, String part) {
        return imageManager.toDocumentName(imageProjectInstance, part);
    }
}
