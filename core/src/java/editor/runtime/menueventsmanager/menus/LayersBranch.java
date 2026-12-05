package editor.runtime.menueventsmanager.menus;

import application.kernel.windowpipeline.window.WindowInstance;
import editor.bootstrap.layerspipeline.layers.LayerEdit;
import editor.bootstrap.layerspipeline.layersmanager.LayersManager;
import engine.root.BranchPackage;

public class LayersBranch extends BranchPackage {

    /*
     * Menu event handlers for the Layers tab's rows. Each hands back the key
     * of the layer it shows: a row picks its layer for the window worked in
     * last, or a draggable layer's row carries it out of the tab, a group's marker folds or opens it, and a layer's eye shows or
     * hides it; the footer's icons add a layer, delete, move up, move down or
     * rename the one picked, each also a key of the tab's own, and its view
     * buttons hand back the view they show. The Up and Down keys pick the
     * layer listed above or below the one picked.
     */

    // Internal
    private LayersManager layersManager;

    // Base \\

    @Override
    protected void get() {
        this.layersManager = get(LayersManager.class);
    }

    // Layers \\

    public void selectLayer(String layerKey) {
        layersManager.selectLayer(layerKey);
    }

    public void selectPrevious() {
        layersManager.stepLayer(-1);
    }

    public void selectNext() {
        layersManager.stepLayer(1);
    }

    public void dragLayer(String layerKey, WindowInstance window) {
        layersManager.dragLayer(layerKey, window);
    }

    public void toggleLayer(String layerKey) {
        layersManager.toggleExpanded(layerKey);
    }

    public void toggleVisible(String layerKey) {
        layersManager.toggleLayerVisible(layerKey);
    }

    // Edits \\

    public void addLayer(WindowInstance window) {
        layersManager.editLayers(LayerEdit.ADD, window);
    }

    public void removeLayer(WindowInstance window) {
        layersManager.editLayers(LayerEdit.REMOVE, window);
    }

    public void moveLayerUp(WindowInstance window) {
        layersManager.editLayers(LayerEdit.MOVE_UP, window);
    }

    public void moveLayerDown(WindowInstance window) {
        layersManager.editLayers(LayerEdit.MOVE_DOWN, window);
    }

    public void renameLayer(WindowInstance window) {
        layersManager.editLayers(LayerEdit.RENAME, window);
    }

    // Views \\

    public void showView(String view) {
        layersManager.showLayerView(Integer.parseInt(view));
    }
}
