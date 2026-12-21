package editor.runtime.constructeditor;

import application.kernel.windowpipeline.window.WindowInstance;
import editor.bootstrap.charactereditorpipeline.charactereditor.CharacterViewRowStruct;
import editor.bootstrap.charactereditorpipeline.charactereditor.CharacterViewTemplateStruct;
import editor.bootstrap.constructeditorpipeline.ConstructEditorSetting;
import editor.bootstrap.constructeditorpipeline.constructeditormanager.ConstructEditorManager;
import editor.bootstrap.constructeditorpipeline.constructeditormanager.ConstructEditorMenuSystem;
import editor.bootstrap.constructeditorpipeline.constructeditormanager.ConstructEditorToolSystem;
import editor.bootstrap.constructeditorpipeline.constructeditormanager.ConstructEditorViewSystem;
import editor.bootstrap.constructeditorpipeline.constructeditormanager.VoxelPreviewRenderSystem;
import editor.bootstrap.constructeditorpipeline.constructeditormanager.VoxelPreviewSystem;
import editor.bootstrap.editormenupipeline.editormenueventsmanager.menus.ConstructEditorBranch;
import editor.bootstrap.filemenupipeline.filemenu.FileMenuProvider;
import editor.bootstrap.filemenupipeline.filemenu.FileMenuTableStruct;
import editor.bootstrap.filemenupipeline.filemenumanager.FileMenuSourceSystem;
import editor.bootstrap.layerspipeline.layers.LayerEdit;
import editor.bootstrap.layerspipeline.layers.LayerEditProvider;
import editor.bootstrap.layerspipeline.layers.LayerNodeStruct;
import editor.bootstrap.layerspipeline.layers.LayersProvider;
import editor.bootstrap.layerspipeline.layersmanager.LayersSourceSystem;
import editor.bootstrap.propertiespipeline.properties.PaletteRowSource;
import editor.bootstrap.propertiespipeline.properties.PropertiesProvider;
import editor.bootstrap.propertiespipeline.propertiesmanager.PropertiesSourceSystem;
import editor.bootstrap.propertiespipeline.util.PaletteContent;
import editor.bootstrap.propertiespipeline.util.PropertiesContent;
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
    private VoxelPreviewSystem voxelPreviewSystem;

    // View Camera
    private ViewCameraSystem viewCameraSystem;

    // Internal \\

    @Override
    protected void create() {

        create(EditorInputSystem.class);
        this.voxelPreviewSystem = create(VoxelPreviewSystem.class);
        create(ConstructEditorViewSystem.class);
        create(ConstructEditorToolSystem.class);
        this.viewCameraSystem = create(ViewCameraSystem.class);
        create(VoxelPreviewRenderSystem.class);
        create(ConstructEditorMenuSystem.class);
        create(ViewGizmoSystem.class);
        create(ToolCanvasSystem.class);
        create(PropertiesSourceSystem.class);
        create(LayersSourceSystem.class);
        create(FileMenuSourceSystem.class);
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

    @Override
    public void toggleLayerVisible(String layerKey) {
        constructEditorManager.toggleLayerShown(layerKey);
    }

    @Override
    public boolean takesLayerEdit(LayerEdit edit) {
        return true;
    }

    @Override
    public void editLayers(LayerEdit edit, WindowInstance windowInstance) {
        constructEditorBranch.editLayers(edit, windowInstance);
    }

    // Palette \\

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

    @Override
    public void stepPaletteRow(String key, int steps) {
    }

    // Properties \\

    @Override
    public PropertiesContent getPropertiesContent() {
        return PropertiesContent.INFO;
    }

    // File Menu \\

    @Override
    public FileMenuTableStruct getFileMenuTable() {
        return ConstructEditorSetting.FILE_MENU_CONSTRUCTS;
    }
}
