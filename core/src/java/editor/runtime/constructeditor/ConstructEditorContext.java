package editor.runtime.constructeditor;

import application.kernel.windowpipeline.window.WindowInstance;
import editor.bootstrap.constructeditorpipeline.ConstructEditorSetting;
import editor.bootstrap.filemenupipeline.filemenu.FileMenuProvider;
import editor.bootstrap.filemenupipeline.filemenu.FileMenuTableStruct;
import editor.bootstrap.layerspipeline.layers.LayerEdit;
import editor.bootstrap.layerspipeline.layers.LayerEditProvider;
import editor.bootstrap.layerspipeline.layers.LayerNodeStruct;
import editor.bootstrap.layerspipeline.layers.LayersProvider;
import editor.bootstrap.propertiespipeline.properties.PaletteRowSource;
import editor.bootstrap.propertiespipeline.properties.PropertiesProvider;
import editor.bootstrap.propertiespipeline.util.PaletteContent;
import editor.bootstrap.propertiespipeline.util.PropertiesContent;
import editor.bootstrap.constructeditorpipeline.constructeditormanager.ConstructEditorManager;
import editor.bootstrap.toolpipeline.tool.ToolCanvasProvider;
import editor.bootstrap.toolpipeline.util.ToolCanvas;
import editor.runtime.EditorSetting;
import editor.runtime.characterview.panel.CharacterViewRowStruct;
import editor.runtime.characterview.panel.CharacterViewTemplateStruct;
import editor.runtime.filemenusource.FileMenuSourceSystem;
import editor.runtime.input.EditorInputSystem;
import editor.runtime.layerssource.LayersSourceSystem;
import editor.runtime.menueventsmanager.menus.ConstructEditorBranch;
import editor.runtime.propertiessource.PropertiesSourceSystem;
import editor.runtime.constructeditor.menu.ConstructEditorMenuSystem;
import editor.runtime.constructeditor.tool.ConstructEditorToolSystem;
import editor.runtime.constructeditor.view.ConstructEditorViewSystem;
import editor.runtime.toolcanvas.ToolCanvasSystem;
import editor.runtime.viewcamera.ViewCameraProvider;
import editor.runtime.viewcamera.ViewCameraStateStruct;
import editor.runtime.viewcamera.ViewCameraSubject;
import editor.runtime.viewcamera.ViewCameraSystem;
import editor.runtime.viewcamera.ViewGizmoSystem;
import editor.runtime.voxelpreview.VoxelPreviewRenderSystem;
import editor.runtime.voxelpreview.VoxelPreviewSystem;
import engine.root.ContextPackage;
import it.unimi.dsi.fastutil.objects.ObjectArrayList;

public class ConstructEditorContext extends ContextPackage
        implements ViewCameraProvider, ToolCanvasProvider, LayersProvider, LayerEditProvider, PaletteRowSource,
        PropertiesProvider, FileMenuProvider {

    /*
     * Editor tab for building constructs as a voxel modeller builds models, in
     * a stack of layers (a floor, a roof, any alteration) the Layers tab
     * lists, each added, deleted, moved, renamed and shown or hidden through
     * that tab's own icons and its eye, and each holding five fixed jobs:
     * Blocks lays and takes away blocks, Coverage paints the coverings grown
     * over them, Contents the contents whole blocks hold, Furniture stands
     * furnishings and Entities places the NPCs who live there, each with the
     * Tools tab's Hand, Brush, Fill and Pick, whole blocks or their octants as
     * its Piece option says, Ctrl turning Brush and Fill to taking away. The
     * Palette tab lists every construct, then what the job picked paints with,
     * each laid only where the game takes it. The Properties tab holds the
     * construct's whole entry (where and how it places, its terrain, rules,
     * biomes, furnishings and spawns), and the File and Edit menus make, save,
     * revert, undo and redo. All state lives in ConstructEditorManager; this
     * tab only shows it.
     */

    // Internal
    private ConstructEditorManager constructEditorManager;
    private ConstructEditorBranch constructEditorBranch;
    private EditorInputSystem editorInputSystem;
    private ConstructEditorViewSystem constructEditorViewSystem;
    private ConstructEditorToolSystem constructEditorToolSystem;
    private VoxelPreviewSystem voxelPreviewSystem;
    private ConstructEditorMenuSystem constructEditorMenuSystem;
    private ToolCanvasSystem toolCanvasSystem;
    private PropertiesSourceSystem propertiesSourceSystem;
    private LayersSourceSystem layersSourceSystem;
    private FileMenuSourceSystem fileMenuSourceSystem;

    // View Camera
    private ViewCameraSystem viewCameraSystem;

    // Internal \\

    @Override
    protected void create() {
        this.editorInputSystem = create(EditorInputSystem.class);
        this.voxelPreviewSystem = create(VoxelPreviewSystem.class);
        this.constructEditorViewSystem = create(ConstructEditorViewSystem.class);
        this.constructEditorToolSystem = create(ConstructEditorToolSystem.class);
        this.viewCameraSystem = create(ViewCameraSystem.class);
        create(VoxelPreviewRenderSystem.class);
        this.constructEditorMenuSystem = create(ConstructEditorMenuSystem.class);
        create(ViewGizmoSystem.class);
        this.toolCanvasSystem = create(ToolCanvasSystem.class);
        this.propertiesSourceSystem = create(PropertiesSourceSystem.class);
        this.layersSourceSystem = create(LayersSourceSystem.class);
        this.fileMenuSourceSystem = create(FileMenuSourceSystem.class);
    }

    @Override
    protected void get() {
        this.constructEditorManager = get(ConstructEditorManager.class);
        this.constructEditorBranch = get(ConstructEditorBranch.class);
    }

    @Override
    protected void awake() {
        getWindow().setCaptureEligible(false);
    }

    // Camera \\

    @Override
    public ViewCameraSubject getViewCameraSubject() {
        return voxelPreviewSystem;
    }

    // Stacked with the other voxel planners, it shares their view
    @Override
    public String getViewCameraShare() {
        return EditorSetting.VIEW_CAMERA_SHARE_VOXEL;
    }

    @Override
    public ViewCameraStateStruct getViewCameraState() {
        return viewCameraSystem.getViewCameraState();
    }

    // Tools \\

    @Override
    public ToolCanvas getToolCanvas() {
        return ToolCanvas.CONSTRUCT;
    }

    // Layers \\

    @Override
    public int getLayerRevision() {
        return constructEditorManager.getListRevision();
    }

    @Override
    public String getLayerTitle() {
        return ConstructEditorSetting.LAYER_TITLE;
    }

    @Override
    public void buildLayers(ObjectArrayList<LayerNodeStruct> roots) {
        constructEditorManager.buildLayers(roots);
    }

    @Override
    public void selectLayer(String layerKey) {
        constructEditorManager.selectLayer(layerKey);
    }

    // A layer's eye shows or hides all it lays, in the editor only
    @Override
    public void toggleLayerVisible(String layerKey) {
        constructEditorManager.toggleLayerShown(layerKey);
    }

    // Every edit of the Layers tab: layers are added, deleted, reordered and renamed as a painting tool's are
    @Override
    public boolean takesLayerEdit(LayerEdit edit) {
        return true;
    }

    @Override
    public void editLayers(LayerEdit edit, WindowInstance window) {
        constructEditorBranch.editLayers(edit, window);
    }

    // Palette \\

    // Every construct, then what the layer picked paints with
    @Override
    public PaletteContent getPaletteContent() {
        return PaletteContent.ROWS;
    }

    @Override
    public int getPaletteRevision() {
        return constructEditorManager.getListRevision();
    }

    @Override
    public void buildPaletteRows(ObjectArrayList<CharacterViewRowStruct> rows) {
        constructEditorManager.buildPaletteRows(rows);
    }

    @Override
    public CharacterViewTemplateStruct getPaletteTemplates() {
        return ConstructEditorSetting.ROW_TEMPLATES;
    }

    // The palette holds no numbers to step
    @Override
    public void stepPaletteRow(String key, int steps) {
    }

    // Properties \\

    // The construct's whole entry, selected in the Hierarchy, shown in the Properties tab for editing
    @Override
    public PropertiesContent getPropertiesContent() {
        return PropertiesContent.INFO;
    }

    // File Menu \\

    @Override
    public FileMenuTableStruct getFileMenuTable() {
        return EditorSetting.FILE_MENU_CONSTRUCTS;
    }
}
