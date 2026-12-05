package editor.bootstrap.imageeditorpipeline.imageeditormanager;

import editor.bootstrap.imageeditorpipeline.imageproject.ImageProjectInstance;
import application.bootstrap.imagepipeline.imagedocument.ImageDocumentInstance;
import application.bootstrap.imagepipeline.imagelayer.ImageLayerStackStruct;
import application.bootstrap.imagepipeline.imagemanager.ImageManager;
import editor.runtime.EditorSetting;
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

    // Base \\

    @Override
    protected void get() {
        this.imageEditorManager = get(ImageEditorManager.class);
        this.imageManager = get(ImageManager.class);
        this.imageEditorMapBranch = get(ImageEditorMapBranch.class);
    }

    // Open \\

    // The document the image's flattened layers are shown through
    void openComposite(ImageProjectInstance project) {
        imageManager.openComposite(project);
    }

    // A layer on top of the stack as an image document, laid flat into the composite whenever anything changes it
    ImageDocumentInstance openLayer(
            ImageProjectInstance project,
            Pixmap pixmap,
            String layerName,
            float opacity,
            boolean visible) {
        return imageManager.openLayer(project, pixmap, layerName, opacity, visible);
    }

    void recompositeAll(ImageProjectInstance project) {
        imageManager.recompositeAll(project);
    }

    // Layers \\

    void addLayer(ImageProjectInstance project) {

        if (!imageManager.addLayer(project)) {
            imageEditorManager.setStatusMessage(EditorSetting.IMAGE_EDITOR_MESSAGE_LAYER_FULL);
            return;
        }

        ImageLayerStackStruct stack = project.getStack();

        imageEditorManager.setStatusMessage(
                EditorSetting.IMAGE_EDITOR_MESSAGE_LAYER_ADDED + stack.getLayerName(stack.getActiveLayer()));
    }

    // The layer painted removed with its history, the one below it painted next; the last layer stays
    void removeLayer(ImageProjectInstance project) {

        ImageLayerStackStruct stack = project.getStack();
        String layerName = stack.getLayerName(stack.getActiveLayer());

        if (!imageManager.removeLayer(project)) {
            imageEditorManager.setStatusMessage(EditorSetting.IMAGE_EDITOR_MESSAGE_LAYER_LAST);
            return;
        }

        imageEditorManager.setStatusMessage(EditorSetting.IMAGE_EDITOR_MESSAGE_LAYER_REMOVED + layerName);
    }

    // The layer painted moved a place up the stack, or down for a negative step, staying the one painted
    void moveLayer(ImageProjectInstance project, int direction) {

        ImageLayerStackStruct stack = project.getStack();

        if (!imageManager.moveLayer(project, direction)) {
            imageEditorManager.setStatusMessage(EditorSetting.IMAGE_EDITOR_MESSAGE_LAYER_END);
            return;
        }

        imageEditorManager.setStatusMessage(
                EditorSetting.IMAGE_EDITOR_MESSAGE_LAYER_MOVED + stack.getLayerName(stack.getActiveLayer()));
    }

    void selectLayer(ImageProjectInstance project, int layerIndex) {
        if (imageManager.selectLayer(project, layerIndex))
            imageEditorManager.notifyChanged();
    }

    void toggleLayerVisible(ImageProjectInstance project, int layerIndex) {
        if (imageManager.toggleLayerVisible(project, layerIndex))
            imageEditorManager.notifyChanged();
    }

    void setOpacity(ImageProjectInstance project, float opacity) {
        imageManager.setLayerOpacity(project, opacity);
        imageEditorManager.notifyChanged();
    }

    void renameLayer(ImageProjectInstance project, String layerName) {
        imageManager.renameLayer(project, layerName);
        imageEditorManager.notifyChanged();
    }

    // The layer whose document carries the key the Layers tab hands back, or none
    int findLayer(ImageProjectInstance project, String layerKey) {
        return imageManager.findLayer(project, layerKey);
    }

    // Close \\

    // A layer or map no longer held, let go with its undo steps
    void closeDocument(ImageProjectInstance project, ImageDocumentInstance document) {
        imageManager.closeLayeredDocument(project, document);
    }

    // Every document of an image let go, as it closes
    void closeProject(ImageProjectInstance project) {
        imageManager.closeLayered(project);
        imageEditorMapBranch.closeMaps(project);
    }

    // Utility \\

    // A document's name in ImageManager, unique to its image
    String toDocumentName(ImageProjectInstance project, String part) {
        return imageManager.toDocumentName(project, part);
    }
}
