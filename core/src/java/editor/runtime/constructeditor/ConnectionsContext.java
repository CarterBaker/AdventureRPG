package editor.runtime.constructeditor;

import application.kernel.windowpipeline.window.WindowInstance;
import editor.bootstrap.constructeditorpipeline.ConstructEditorSetting;
import editor.bootstrap.constructeditorpipeline.connections.ConnectionsDropProvider;
import editor.bootstrap.constructeditorpipeline.connectionsmanager.ConnectionsManager;
import editor.bootstrap.filemenupipeline.filemenu.FileMenuProvider;
import editor.bootstrap.filemenupipeline.filemenu.FileMenuTableStruct;
import editor.bootstrap.layerspipeline.layers.LayerEdit;
import editor.bootstrap.layerspipeline.layers.LayerEditProvider;
import editor.bootstrap.layerspipeline.layers.LayerNodeStruct;
import editor.bootstrap.propertiespipeline.properties.PaletteRowSource;
import editor.bootstrap.propertiespipeline.properties.PropertiesProvider;
import editor.bootstrap.propertiespipeline.util.PaletteContent;
import editor.bootstrap.propertiespipeline.util.PropertiesContent;
import editor.bootstrap.toolpipeline.tool.ToolActionProvider;
import editor.bootstrap.toolpipeline.tool.ToolCanvasProvider;
import editor.bootstrap.toolpipeline.util.ToolCanvas;
import editor.runtime.EditorSetting;
import editor.runtime.characterview.panel.CharacterViewRowStruct;
import editor.runtime.characterview.panel.CharacterViewTemplateStruct;
import editor.runtime.constructeditor.connections.ConnectionsMenuSystem;
import editor.runtime.constructeditor.connections.ConnectionsViewSystem;
import editor.runtime.filemenusource.FileMenuSourceSystem;
import editor.runtime.input.EditorInputSystem;
import editor.runtime.layerssource.LayersSourceSystem;
import editor.runtime.propertiessource.PropertiesSourceSystem;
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

public class ConnectionsContext extends ContextPackage
        implements ViewCameraProvider, ToolCanvasProvider, ToolActionProvider, ConnectionsDropProvider,
        LayerEditProvider, PaletteRowSource, PropertiesProvider, FileMenuProvider {

    /*
     * Editor tab, opened beside the Construct Editor, for joining partial
     * constructs by their connectors as the dungeon formula joins them. The
     * Palette tab lists every partial construct, those that join the piece
     * picked told apart; one clicked joins at the layer picked, and one
     * carried out and let go over this tab or over a row of the Layers tab
     * joins there. The Layers tab lists the assembly, each piece holding its
     * connectors and each exit the piece joined at it, with where it stands
     * and how far it is turned; Delete there takes a piece away or a
     * connector off its construct. The Tools tab adds entrances and exits to
     * the piece picked and steps which entrance it joins by; the Properties
     * tab holds its construct's whole entry, its connectors' offsets and
     * facings among it. The viewport shows every piece as it stands, its
     * entrances and exits in their own colors and the pieces that join the
     * one picked highlighted. All state lives in ConnectionsManager; this tab
     * only shows it.
     */

    // Internal
    private ConnectionsManager connectionsManager;
    private EditorInputSystem editorInputSystem;
    private VoxelPreviewSystem voxelPreviewSystem;
    private ConnectionsViewSystem connectionsViewSystem;
    private ConnectionsMenuSystem connectionsMenuSystem;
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
        this.connectionsViewSystem = create(ConnectionsViewSystem.class);
        this.viewCameraSystem = create(ViewCameraSystem.class);
        create(VoxelPreviewRenderSystem.class);
        this.connectionsMenuSystem = create(ConnectionsMenuSystem.class);
        create(ViewGizmoSystem.class);
        this.toolCanvasSystem = create(ToolCanvasSystem.class);
        this.propertiesSourceSystem = create(PropertiesSourceSystem.class);
        this.layersSourceSystem = create(LayersSourceSystem.class);
        this.fileMenuSourceSystem = create(FileMenuSourceSystem.class);
    }

    @Override
    protected void get() {
        this.connectionsManager = get(ConnectionsManager.class);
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

    // Stacked with the other voxel previews, it shares their view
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
        return ToolCanvas.CONNECTIONS;
    }

    @Override
    public void runToolAction(String actionKey) {
        connectionsManager.act(actionKey);
    }

    // Layers \\

    @Override
    public int getLayerRevision() {
        return connectionsManager.getRevision();
    }

    @Override
    public String getLayerTitle() {
        return ConstructEditorSetting.CONNECTIONS_LAYER_TITLE;
    }

    @Override
    public void buildLayers(ObjectArrayList<LayerNodeStruct> roots) {
        connectionsManager.buildLayers(roots);
    }

    @Override
    public void selectLayer(String layerKey) {
        connectionsManager.selectLayer(layerKey);
    }

    // No piece can be hidden
    @Override
    public void toggleLayerVisible(String layerKey) {
    }

    // Only Delete: pieces stand where their connectors put them, and connectors are added from the Tools tab
    @Override
    public boolean takesLayerEdit(LayerEdit edit) {
        return edit == LayerEdit.REMOVE;
    }

    @Override
    public void editLayers(LayerEdit edit, WindowInstance window) {
        if (edit == LayerEdit.REMOVE)
            connectionsManager.deleteLayer();
    }

    // Drop \\

    // A piece carried out of the Palette tab joins at a layer, the one picked when none is named
    @Override
    public boolean dropPiece(String constructName, String layerKey) {
        return connectionsManager.attach(constructName, layerKey);
    }

    // Palette \\

    // Every partial construct, those that join the piece picked told apart
    @Override
    public PaletteContent getPaletteContent() {
        return PaletteContent.ROWS;
    }

    @Override
    public int getPaletteRevision() {
        return connectionsManager.getRevision();
    }

    @Override
    public void buildPaletteRows(ObjectArrayList<CharacterViewRowStruct> rows) {
        connectionsManager.buildPaletteRows(rows);
    }

    @Override
    public CharacterViewTemplateStruct getPaletteTemplates() {
        return ConstructEditorSetting.CONNECTIONS_ROW_TEMPLATES;
    }

    // The palette holds no numbers to step
    @Override
    public void stepPaletteRow(String key, int steps) {
    }

    // Properties \\

    // The piece picked's construct, selected in the Hierarchy, shown in the Properties tab for editing
    @Override
    public PropertiesContent getPropertiesContent() {
        return PropertiesContent.INFO;
    }

    // File Menu \\

    @Override
    public FileMenuTableStruct getFileMenuTable() {
        return EditorSetting.FILE_MENU_CONNECTIONS;
    }
}
