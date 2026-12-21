package editor.bootstrap.layerspipeline.layersmanager;

import application.bootstrap.menupipeline.MenuSetting;
import application.bootstrap.menupipeline.element.DimensionValueStruct;
import application.bootstrap.menupipeline.element.DimensionVector2Struct;
import application.bootstrap.menupipeline.element.ElementInstance;
import application.bootstrap.menupipeline.element.MenuColorStruct;
import application.bootstrap.menupipeline.element.ThemeColor;
import application.bootstrap.menupipeline.menu.MenuInstance;
import application.bootstrap.menupipeline.menumanager.MenuManager;
import application.bootstrap.renderpipeline.RenderSetting;
import application.bootstrap.renderpipeline.fbomanager.FBOManager;
import application.kernel.windowpipeline.window.WindowInstance;
import editor.bootstrap.layerspipeline.LayersSetting;
import editor.bootstrap.layerspipeline.layers.LayerEdit;
import editor.bootstrap.layerspipeline.layers.LayerNodeStruct;
import editor.bootstrap.layerspipeline.layers.LayerViewsProvider;
import editor.bootstrap.layerspipeline.layers.LayersProvider;
import editor.bootstrap.tabpipeline.activewindowmanager.ActiveWindowManager;
import editor.runtime.EditorSetting;
import engine.root.EngineSetting;
import engine.root.SystemPackage;
import it.unimi.dsi.fastutil.objects.ObjectArrayList;

public class LayersPanelSystem extends SystemPackage {

    /*
     * Binds the Layers tab to a UI render target and opens its menu, then
     * lists the layer stack of the window worked in last, named in
     * parentheses after the title: one row per layer and group shown, top
     * first, indented by depth, a group's marker folding or opening it, an
     * eye on every layer that can be hidden, drawn faint while it is, and the
     * layer the window's tools work on highlighted. A folded group holding
     * that layer has its name drawn in the accent color, so the active layer
     * is always found. Every row, marker and eye carries its layer's key; a
     * draggable layer's row is picked up on a press rather than clicked. A
     * window that lists its stack more than one way gets a button for each
     * view at the tab's foot, the one shown marked, and an edit icon there is
     * drawn faint while its stack does not take it. The rows are laid out
     * again only when the window, its stack's revision or the groups folded
     * change. The row under a point is found by its layer's key, so a window
     * can take what is let go over it.
     */

    // Internal
    private MenuManager menuManager;
    private FBOManager fboManager;
    private LayersManager layersManager;
    private ActiveWindowManager activeWindowManager;

    // Menus
    private MenuInstance menuInstance;

    // Colors
    private MenuColorStruct menuColorStruct;
    private MenuColorStruct hiddenColorMenuColorStruct;

    // Rows
    private ObjectArrayList<LayerNodeStruct> roots;
    private ObjectArrayList<ElementInstance> rowElements;
    private ObjectArrayList<String> rowKeys;
    private ObjectArrayList<ElementInstance> viewElements;

    // Shown
    private LayersProvider shownLayersProvider;
    private int shownRevision;
    private int shownFoldRevision;

    // Internal \\

    @Override
    protected void create() {

        // Colors
        this.menuColorStruct = new MenuColorStruct(ThemeColor.ACCENT, EngineSetting.COLOR_CHANNEL_MAX);
        this.hiddenColorMenuColorStruct = new MenuColorStruct(ThemeColor.TEXT, EditorSetting.LAYERS_EYE_HIDDEN_ALPHA);

        // Rows
        this.roots = new ObjectArrayList<>();
        this.rowElements = new ObjectArrayList<>();
        this.rowKeys = new ObjectArrayList<>();
        this.viewElements = new ObjectArrayList<>();

        // Shown
        this.shownRevision = EngineSetting.INDEX_NOT_FOUND;
        this.shownFoldRevision = EngineSetting.INDEX_NOT_FOUND;
    }

    @Override
    protected void get() {

        this.menuManager = get(MenuManager.class);
        this.fboManager = get(FBOManager.class);
        this.layersManager = get(LayersManager.class);
        this.activeWindowManager = get(ActiveWindowManager.class);
    }

    @Override
    protected void awake() {

        WindowInstance windowInstance = context.getWindow();

        menuManager.setMenuTargetFbo(windowInstance, fboManager.cloneFbo(RenderSetting.FBO_UI, windowInstance));
        this.menuInstance = menuManager.openMenu(LayersSetting.MENU_LAYERS, windowInstance);
    }

    // Update \\

    @Override
    protected void update() {

        LayersProvider layersProvider = layersManager.getProvider();
        int revision = layersProvider != null ? layersProvider.getLayerRevision() : EngineSetting.INDEX_NOT_FOUND;

        if (layersProvider == shownLayersProvider && revision == shownRevision
                && layersManager.getRevision() == shownFoldRevision)
            return;

        this.shownLayersProvider = layersProvider;
        this.shownRevision = revision;
        this.shownFoldRevision = layersManager.getRevision();
        layout(layersProvider);
    }

    // Layout \\

    private void layout(LayersProvider layersProvider) {

        for (int i = 0; i < rowElements.size(); i++)
            menuManager.eject(menuInstance, LayersSetting.ENTRY_ROWS, rowElements.get(i));

        for (int i = 0; i < viewElements.size(); i++)
            menuManager.eject(menuInstance, LayersSetting.ENTRY_VIEWS, viewElements.get(i));

        rowElements.clear();
        rowKeys.clear();
        viewElements.clear();
        roots.clear();
        muteEdits();

        setEntryText(LayersSetting.ENTRY_TITLE, layersProvider != null
                ? activeWindowManager.nameContext(layersProvider.getLayerTitle(), layersManager.getProviderWindow())
                : LayersSetting.TITLE_NO_LAYERS);

        if (layersProvider == null)
            return;

        if (layersProvider instanceof LayerViewsProvider views && views.getLayerViewCount() > 1)
            injectViews(views);

        layersProvider.buildLayers(roots);
        injectRows(roots, 0);
    }

    private void muteEdits() {

        LayerEdit[] edits = LayerEdit.values();
        ObjectArrayList<ElementInstance> elements = menuInstance.getElements();

        for (int i = 0; i < edits.length; i++)
            for (int j = 0; j < elements.size(); j++) {

                ElementInstance elementInstance = elements.get(j).findChildById(LayersSetting.ELEMENT_EDIT_ICONS[i]);

                if (elementInstance != null)
                    elementInstance.setColorOverride(
                    layersManager.takesLayerEdit(edits[i]) ? null : hiddenColorMenuColorStruct);
            }
    }

    private void injectViews(LayerViewsProvider layerViewsProvider) {
        for (int view = 0; view < layerViewsProvider.getLayerViewCount(); view++) {

            String label = layerViewsProvider.getLayerViewLabel(view);
            String viewKey = Integer.toString(view);

            viewElements.add(menuManager.inject(
                    menuInstance, LayersSetting.ENTRY_VIEWS,
                    view == layerViewsProvider.getLayerView()
                            ? LayersSetting.TEMPLATE_VIEW_BUTTON_ACTIVE
                            : LayersSetting.TEMPLATE_VIEW_BUTTON,
                    element -> {
                        element.setActionArgOverride(viewKey);
                        setChildText(element, LayersSetting.ELEMENT_VIEW_LABEL, label);
                    }));
        }
    }

    private void injectRows(ObjectArrayList<LayerNodeStruct> nodes, int depth) {
        for (int i = 0; i < nodes.size(); i++) {

            LayerNodeStruct layerNodeStruct = nodes.get(i);
            boolean expanded = layerNodeStruct.isGroup() && layersManager.isExpanded(layerNodeStruct);

            rowElements.add(injectRow(layerNodeStruct, depth, expanded));
            rowKeys.add(layerNodeStruct.getLayerKey());

            if (expanded)
                injectRows(layerNodeStruct.getChildren(), depth + 1);
        }
    }

    private ElementInstance injectRow(LayerNodeStruct layerNodeStruct, int depth, boolean expanded) {

        String template = layerNodeStruct.isDraggable()
                ? layerNodeStruct.isActive() ? LayersSetting.TEMPLATE_LAYER_ROW_DRAG_ACTIVE
                : LayersSetting.TEMPLATE_LAYER_ROW_DRAG
                : layerNodeStruct.isChosen()
                        ? LayersSetting.TEMPLATE_LAYER_ROW_ACTIVE
                        : LayersSetting.TEMPLATE_LAYER_ROW;
        float indent = depth * LayersSetting.INDENT_PIXELS;

        return menuManager.inject(
                menuInstance, LayersSetting.ENTRY_ROWS, template,
                element -> {
                    element.setActionArgOverride(layerNodeStruct.getLayerKey());
                    element.setOnDragArgOverride(layerNodeStruct.getLayerKey());

                    bindChild(
                            element, LayersSetting.ELEMENT_TOGGLE, layerNodeStruct, indent, layerNodeStruct.isGroup());
                    bindChild(
                            element, LayersSetting.ELEMENT_EYE, layerNodeStruct,
                            indent + LayersSetting.TOGGLE_WIDTH_PIXELS, layerNodeStruct.isHideable());
                    setChildText(element, LayersSetting.ELEMENT_TOGGLE_LABEL, resolveMarker(layerNodeStruct, expanded));

                    ElementInstance eyeIconElementInstance = element.findChildById(LayersSetting.ELEMENT_EYE_ICON);

                    if (eyeIconElementInstance != null && !layerNodeStruct.isVisible())
                        eyeIconElementInstance.setColorOverride(hiddenColorMenuColorStruct);

                    ElementInstance labelElementInstance = element.findChildById(LayersSetting.ELEMENT_LABEL);

                    if (labelElementInstance == null)
                        return;

                    labelElementInstance.setPositionOverride(toOffset(
                            indent + LayersSetting.TOGGLE_WIDTH_PIXELS + LayersSetting.EYE_WIDTH_PIXELS));
                    labelElementInstance.setFontText(layerNodeStruct.getLabel());

                    if (layerNodeStruct.isGroup() && layerNodeStruct.isActive() && !layerNodeStruct.isChosen()
                            && !expanded)
                        labelElementInstance.setColorOverride(menuColorStruct);
                });
    }

    private String resolveMarker(LayerNodeStruct layerNodeStruct, boolean expanded) {

        if (!layerNodeStruct.isGroup())
            return MenuSetting.HIERARCHY_LEAF_MARKER;

        return expanded ? MenuSetting.HIERARCHY_EXPANDED_MARKER : MenuSetting.HIERARCHY_COLLAPSED_MARKER;
    }

    // Utility \\

    private void bindChild(
            ElementInstance elementInstance,
            String childId,
            LayerNodeStruct layerNodeStruct,
            float x,
            boolean kept) {

        ElementInstance childElementInstance = elementInstance.findChildById(childId);

        if (childElementInstance == null)
            return;

        if (!kept) {
            menuManager.eject(elementInstance, childElementInstance);
            return;
        }

        childElementInstance.setActionArgOverride(layerNodeStruct.getLayerKey());
        childElementInstance.setPositionOverride(toOffset(x));
    }

    private void setChildText(ElementInstance elementInstance, String childId, String text) {

        ElementInstance childElementInstance = elementInstance.findChildById(childId);

        if (childElementInstance != null)
            childElementInstance.setFontText(text);
    }

    private void setEntryText(int entryPoint, String text) {

        ElementInstance elementInstance = menuInstance.getEntryPoint(entryPoint);

        if (elementInstance != null)
            elementInstance.setFontText(text);
    }

    private DimensionVector2Struct toOffset(float x) {
        return new DimensionVector2Struct(DimensionValueStruct.ofAbsolute(x), DimensionValueStruct.ofAbsolute(0f));
    }

    // Accessible \\

    public String findLayerAt(float x, float y) {

        for (int i = 0; i < rowElements.size(); i++)
            if (rowElements.get(i).containsPoint(x, y))
                return rowKeys.get(i);

        return null;
    }
}
