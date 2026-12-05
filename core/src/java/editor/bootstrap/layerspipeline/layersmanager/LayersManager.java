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

    // Scratch — the target's stack and its rows as the tab lists them, top first
    private ObjectArrayList<LayerNodeStruct> rootScratch;
    private ObjectArrayList<LayerNodeStruct> rowScratch;

    // Base \\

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

    public void openWindow(WindowInstance window, LayersProvider provider) {
        window2Provider.put(window, provider);
        window2ToggledKeys.put(window, new ObjectOpenHashSet<>());
    }

    public void closeWindow(WindowInstance window) {
        window2Provider.remove(window);
        window2ToggledKeys.remove(window);
    }

    // Layers \\

    public void selectLayer(String layerKey) {

        LayersProvider provider = getProvider();

        if (provider != null)
            provider.selectLayer(layerKey);
    }

    // The layer listed a number of rows below the one picked, or above it for a negative step, as the tab shows the
    // stack with its groups folded or open; a group's own row counts as one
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

    // A node and, while its group is open, everything it holds, in the order the tab lists them
    private void collectRows(LayerNodeStruct node) {

        rowScratch.add(node);

        if (!node.isGroup() || !isExpanded(node))
            return;

        ObjectArrayList<LayerNodeStruct> children = node.getChildren();

        for (int i = 0; i < children.size(); i++)
            collectRows(children.get(i));
    }

    public void toggleLayerVisible(String layerKey) {

        LayersProvider provider = getProvider();

        if (provider != null)
            provider.toggleLayerVisible(layerKey);
    }

    // A draggable layer held, carried by the target window from the Layers tab's window
    public void dragLayer(String layerKey, WindowInstance window) {
        if (getProvider() instanceof LayerDragProvider drags)
            drags.dragLayer(layerKey, window);
    }

    // The key of the layer under the pointer in the Layers tab hovered, when it lists a window's stack; null when the
    // pointer is over no such tab or over none of its rows
    public String findDropLayer(LayersProvider provider) {

        WindowInstance hovered = windowManager.getHoveredWindow();

        if (provider == null || getProvider() != provider || hovered == null || !hovered.hasContext()
                || !(hovered.getContext() instanceof LayersContext layers))
            return null;

        return layers.findLayerAt(inputManager.getHoverMouseX(hovered), inputManager.getHoverMouseY(hovered));
    }

    // The view the target window lists its stack in, where it lists it more than one way
    public void showLayerView(int view) {
        if (getProvider() instanceof LayerViewsProvider views)
            views.showLayerView(view);
    }

    // A New, Delete, Move Up, Move Down or Rename run on the target window's stack, where it takes that edit; a
    // rename opens its dialog over the window it was run from
    public void editLayers(LayerEdit edit, WindowInstance window) {
        if (takesLayerEdit(edit))
            ((LayerEditProvider) getProvider()).editLayers(edit, window);
    }

    // Whether the target window's stack takes an edit, so the tab offers its icon
    public boolean takesLayerEdit(LayerEdit edit) {
        return getProvider() instanceof LayerEditProvider edits && edits.takesLayerEdit(edit);
    }

    // Groups \\

    public void toggleExpanded(String layerKey) {

        WindowInstance targetWindow = getTargetWindow();

        if (targetWindow == null)
            return;

        ObjectOpenHashSet<String> toggledKeys = window2ToggledKeys.get(targetWindow);

        if (!toggledKeys.remove(layerKey))
            toggledKeys.add(layerKey);

        revision++;
    }

    // Whether a group of the target window lists what it holds: folded as it starts, until it is opened
    public boolean isExpanded(LayerNodeStruct node) {

        WindowInstance targetWindow = getTargetWindow();

        return targetWindow != null && window2ToggledKeys.get(targetWindow).contains(node.getLayerKey());
    }

    // Accessible \\

    // The window worked in last among those that work on layers, null before any is worked in
    private WindowInstance getTargetWindow() {
        return activeWindowManager.findRecent(window2Provider);
    }

    // The window the Layers tab shows, null before any is worked in
    public WindowInstance getProviderWindow() {
        return getTargetWindow();
    }

    // What the window worked in last shows in the Layers tab, null before any is worked in
    public LayersProvider getProvider() {

        WindowInstance targetWindow = getTargetWindow();

        return targetWindow != null ? window2Provider.get(targetWindow) : null;
    }

    public int getRevision() {
        return revision;
    }
}
