package editor.runtime.itemeditor;

import application.kernel.windowpipeline.window.WindowInstance;
import editor.bootstrap.editormenupipeline.editormenueventsmanager.menus.ItemEditorBranch;
import editor.bootstrap.filemenupipeline.filemenu.FileMenuProvider;
import editor.bootstrap.filemenupipeline.filemenu.FileMenuTableStruct;
import editor.bootstrap.filemenupipeline.filemenumanager.FileMenuSourceSystem;
import editor.bootstrap.itemeditorpipeline.ItemEditorSetting;
import editor.bootstrap.itemeditorpipeline.itemeditormanager.ItemEditorFrameSystem;
import editor.bootstrap.itemeditorpipeline.itemeditormanager.ItemEditorManager;
import editor.bootstrap.itemeditorpipeline.itemeditormanager.ItemEditorMenuSystem;
import editor.bootstrap.itemeditorpipeline.itemeditormanager.ItemEditorRenderSystem;
import editor.bootstrap.itemeditorpipeline.itemeditormanager.ItemEditorToolSystem;
import editor.bootstrap.layerspipeline.layers.LayerEdit;
import editor.bootstrap.layerspipeline.layers.LayerEditProvider;
import editor.bootstrap.layerspipeline.layers.LayerNodeStruct;
import editor.bootstrap.layerspipeline.layers.LayersProvider;
import editor.bootstrap.layerspipeline.layersmanager.LayersSourceSystem;
import editor.bootstrap.materialspipeline.materials.MaterialDropProvider;
import editor.bootstrap.propertiespipeline.properties.PropertiesProvider;
import editor.bootstrap.propertiespipeline.propertiesmanager.PropertiesSourceSystem;
import editor.bootstrap.propertiespipeline.util.PropertiesContent;
import editor.bootstrap.tabpipeline.TabSetting;
import editor.bootstrap.toolpipeline.tool.ToolActionProvider;
import editor.bootstrap.toolpipeline.tool.ToolCanvasProvider;
import editor.bootstrap.toolpipeline.tool.ViewCameraProvider;
import editor.bootstrap.toolpipeline.tool.ViewCameraStateStruct;
import editor.bootstrap.toolpipeline.tool.ViewCameraSubject;
import editor.bootstrap.toolpipeline.toolmanager.EditorInputSystem;
import editor.bootstrap.toolpipeline.toolmanager.ToolCanvasSystem;
import editor.bootstrap.toolpipeline.toolmanager.ViewCameraSystem;
import editor.bootstrap.toolpipeline.toolmanager.ViewGizmoSystem;
import editor.bootstrap.toolpipeline.util.ToolCanvas;
import editor.runtime.EditorSetting;
import engine.root.ContextPackage;
import it.unimi.dsi.fastutil.objects.ObjectArrayList;

public class ItemEditorContext extends ContextPackage
        implements ToolCanvasProvider, ToolActionProvider, ViewCameraProvider, LayersProvider, LayerEditProvider,
        PropertiesProvider, FileMenuProvider, MaterialDropProvider {

    /*
     * Editor tab for building items from sub-voxel cubes. Reads input, orbits
     * the camera, casts the pointer, draws the active item and the stamp the
     * tools would lay, and shows the status bar — all state and cube logic
     * live in the editor and engine. The item's parts are its layers in the
     * Layers tab, each one material, added, deleted and renamed by the tab's
     * own icons, the one picked laid by the tools; a material
     * dropped here from the Materials tab colours the part under the pointer.
     * The tab is a tool canvas, the item, for as long as it is open.
     */

    // Internal
    private ItemEditorManager itemEditorManager;
    private ItemEditorBranch itemEditorBranch;
    private ItemEditorFrameSystem itemEditorFrameSystem;
    private ViewCameraSystem viewCameraSystem;
    private ItemEditorToolSystem itemEditorToolSystem;

    // Internal \\

    @Override
    protected void create() {

        create(EditorInputSystem.class);
        this.itemEditorFrameSystem = create(ItemEditorFrameSystem.class);
        this.viewCameraSystem = create(ViewCameraSystem.class);
        this.itemEditorToolSystem = create(ItemEditorToolSystem.class);
        create(ItemEditorRenderSystem.class);
        create(ItemEditorMenuSystem.class);
        create(ViewGizmoSystem.class);
        create(ToolCanvasSystem.class);
        create(PropertiesSourceSystem.class);
        create(FileMenuSourceSystem.class);
        create(LayersSourceSystem.class);
    }

    @Override
    protected void get() {

        this.itemEditorManager = get(ItemEditorManager.class);
        this.itemEditorBranch = get(ItemEditorBranch.class);
    }

    @Override
    protected void awake() {
        getWindow().setCaptureEligible(false);
    }

    // Tools \\

    @Override
    public ToolCanvas getToolCanvas() {
        return ToolCanvas.ITEM;
    }

    @Override
    public void runToolAction(String actionKey) {
        itemEditorManager.act(actionKey, getWindow().getGLWindow());
    }

    // Camera \\

    @Override
    public ViewCameraSubject getViewCameraSubject() {
        return itemEditorFrameSystem;
    }

    @Override
    public String getViewCameraShare() {
        return EditorSetting.VIEW_CAMERA_SHARE_CHARACTER;
    }

    @Override
    public ViewCameraStateStruct getViewCameraState() {
        return viewCameraSystem.getViewCameraState();
    }

    // Layers \\

    @Override
    public int getLayerRevision() {
        return itemEditorManager.getRevision();
    }

    @Override
    public String getLayerTitle() {
        return TabSetting.TAB_TITLE_ITEM_EDITOR;
    }

    @Override
    public void buildLayers(ObjectArrayList<LayerNodeStruct> roots) {
        itemEditorManager.buildLayers(roots);
    }

    @Override
    public void selectLayer(String layerKey) {
        itemEditorManager.selectLayer(layerKey);
    }

    @Override
    public void toggleLayerVisible(String layerKey) {
    }

    @Override
    public boolean takesLayerEdit(LayerEdit edit) {
        return edit != LayerEdit.MOVE_UP && edit != LayerEdit.MOVE_DOWN;
    }

    @Override
    public void editLayers(LayerEdit edit, WindowInstance windowInstance) {
        switch (edit) {
            case ADD -> itemEditorManager.addPart();
            case REMOVE -> itemEditorManager.removeSelectedPart();
            case RENAME -> itemEditorBranch.renamePart(windowInstance);
            default -> {
            }
        }
    }

    // Materials \\

    @Override
    public boolean dropMaterial(String materialName) {
        return itemEditorToolSystem.dropMaterial(materialName);
    }

    // Properties \\

    @Override
    public PropertiesContent getPropertiesContent() {
        return PropertiesContent.INFO;
    }

    // File Menu \\

    @Override
    public FileMenuTableStruct getFileMenuTable() {
        return ItemEditorSetting.FILE_MENU_ITEM;
    }
}
