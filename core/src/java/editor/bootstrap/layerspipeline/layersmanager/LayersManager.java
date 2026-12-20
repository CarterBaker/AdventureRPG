package editor.bootstrap.layerspipeline.layersmanager;

import application.kernel.inputpipeline.inputmanager.InputManager;
import application.kernel.windowpipeline.window.WindowInstance;
import application.kernel.windowpipeline.windowmanager.WindowManager;
import editor.bootstrap.layerspipeline.layers.LayerDragProvider;
import editor.bootstrap.layerspipeline.layers.LayerEdit;
import editor.bootstrap.layerspipeline.layers.LayerEditProvider;
import editor.bootstrap.layerspipeline.layers.LayerNodeStruct;
import editor.bootstrap.layerspipeline.layers.LayerViewsProvider;
import editor.bootstrap.layerspipeline.layers.LayersProvider;
import editor.bootstrap.tabpipeline.activewindowmanager.ActiveWindowManager;
import editor.runtime.layers.LayersContext;
import engine.root.EngineSetting;
import engine.root.ManagerPackage;
import it.unimi.dsi.fastutil.objects.Object2ObjectOpenHashMap;
import it.unimi.dsi.fastutil.objects.ObjectArrayList;
import it.unimi.dsi.fastutil.objects.ObjectOpenHashSet;

public class LayersManager extends ManagerPackage {

    /*
     * Resolves which window the Layers tab shows: the window
     * ActiveWindowManager names worked in last among those that work on
     * layers, so activating one that works on none, the Layers tab itself
     * among them, keeps the target and a layer can be picked there for the
     * window it belongs to. Every window that works on layers opens itself
     * here for as long as it lives, through openWindow() and closeWindow(),
     * the one pair that owns them, and keeps here the groups turned from how
     * they start, so every Layers tab folds alike. Picking, showing and
     * hiding a layer go to the target window, and so do the edits of the
     * tab's foot (New, Delete, Move Up, Move Down and Rename), and the view
     * its stack is listed in when it lists it more than one way, and the
     * arrow keys, which pick the layer listed above or below the one picked;
     * the revision moves whenever a group is folded or opened. What a window
     * carries out of another tab and lets go over a Layers tab listing its
     * stack lands on the row under the pointer (findDropLayer).
     */

    // Internal
    private ActiveWindowManager activeWindowManager;
    private WindowManager windowManager;
    private InputManager inputManager;

    // Windows
    private Object2ObjectOpenHashMap<WindowInstance, LayersProvider> window2Provider;
    private Object2ObjectOpenHashMap<WindowInstance, ObjectOpenHashSet<String>> window2ToggledKeys;

    // Revision
    private int revision;

    // Scratch
    private ObjectArrayList<LayerNodeStruct> rootScratch;
    private ObjectArrayList<LayerNodeStruct> rowScratch;

    // Internal \\

    @Override
    protected void create() {

        // Windows
        this.window2Provider = new Object2ObjectOpenHashMap<>();
        this.window2ToggledKeys = new Object2ObjectOpenHashMap<>();

        // Scratch
        this.rootScratch = new ObjectArrayList<>();
        this.rowScratch = new ObjectArrayList<>();
    }

    @Override
    protected void get() {

        this.activeWindowManager = get(ActiveWindowManager.class);
        this.windowManager = get(WindowManager.class);
        this.inputManager = get(InputManager.class);
    }

    // Windows \\

    public void openWindow(WindowInstance windowInstance, LayersProvider provider) {

        window2Provider.put(windowInstance, provider);
        window2ToggledKeys.put(windowInstance, new ObjectOpenHashSet<>());
    }

    public void closeWindow(WindowInstance windowInstance) {

        window2Provider.remove(windowInstance);
        window2ToggledKeys.remove(windowInstance);
    }

    // Layers \\

    public void selectLayer(String layerKey) {

        LayersProvider provider = getProvider();

        if (provider != null)
            provider.selectLayer(layerKey);
    }

    public void stepLayer(int direction) {

        LayersProvider provider = getProvider();

        if (provider == null)
            return;

        rootScratch.clear();
        rowScratch.clear();
        provider.buildLayers(rootScratch);

        for (int i = 0; i < rootScratch.size(); i++)
            collectRows(rootScratch.get(i));

        int picked = EngineSetting.INDEX_NOT_FOUND;

        for (int i = 0; i < rowScratch.size(); i++)
            if (rowScratch.get(i).isActive())
                picked = i;

        int next = picked == EngineSetting.INDEX_NOT_FOUND ? 0 : picked + direction;

        if (next >= 0 && next < rowScratch.size())
            provider.selectLayer(rowScratch.get(next).getLayerKey());

        rootScratch.clear();
        rowScratch.clear();
    }

    private void collectRows(LayerNodeStruct layerNodeStruct) {

        rowScratch.add(layerNodeStruct);

        if (!layerNodeStruct.isGroup() || !isExpanded(layerNodeStruct))
            return;

        ObjectArrayList<LayerNodeStruct> children = layerNodeStruct.getChildren();

        for (int i = 0; i < children.size(); i++)
            collectRows(children.get(i));
    }

    public void toggleLayerVisible(String layerKey) {

        LayersProvider provider = getProvider();

        if (provider != null)
            provider.toggleLayerVisible(layerKey);
    }

    public void dragLayer(String layerKey, WindowInstance windowInstance) {
        if (getProvider() instanceof LayerDragProvider drags)
            drags.dragLayer(layerKey, windowInstance);
    }

    public String findDropLayer(LayersProvider provider) {

        WindowInstance hoveredWindowInstance = windowManager.getHoveredWindow();

        if (provider == null || getProvider() != provider || hoveredWindowInstance == null
                || !hoveredWindowInstance.hasContext()
                || !(hoveredWindowInstance.getContext() instanceof LayersContext layersContext))
            return null;

        return layersContext
                .findLayerAt(inputManager.getHoverMouseX(hoveredWindowInstance),
                inputManager.getHoverMouseY(hoveredWindowInstance));
    }

    public void showLayerView(int view) {
        if (getProvider() instanceof LayerViewsProvider views)
            views.showLayerView(view);
    }

    public void editLayers(LayerEdit edit, WindowInstance windowInstance) {
        if (takesLayerEdit(edit))
            ((LayerEditProvider) getProvider()).editLayers(edit, windowInstance);
    }

    public boolean takesLayerEdit(LayerEdit edit) {
        return getProvider() instanceof LayerEditProvider edits && edits.takesLayerEdit(edit);
    }

    // Groups \\

    public void toggleExpanded(String layerKey) {

        WindowInstance targetWindowInstance = getTargetWindow();

        if (targetWindowInstance == null)
            return;

        ObjectOpenHashSet<String> toggledKeys = window2ToggledKeys.get(targetWindowInstance);

        if (!toggledKeys.remove(layerKey))
            toggledKeys.add(layerKey);

        revision++;
    }

    public boolean isExpanded(LayerNodeStruct layerNodeStruct) {

        WindowInstance targetWindowInstance = getTargetWindow();

        return targetWindowInstance != null
                && window2ToggledKeys.get(targetWindowInstance).contains(layerNodeStruct.getLayerKey());
    }

    // Accessible \\

    private WindowInstance getTargetWindow() {
        return activeWindowManager.findRecent(window2Provider);
    }

    public WindowInstance getProviderWindow() {
        return getTargetWindow();
    }

    public LayersProvider getProvider() {

        WindowInstance targetWindowInstance = getTargetWindow();

        return targetWindowInstance != null ? window2Provider.get(targetWindowInstance) : null;
    }

    public int getRevision() {
        return revision;
    }
}
