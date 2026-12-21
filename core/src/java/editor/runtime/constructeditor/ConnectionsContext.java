package editor.runtime.constructeditor;

import application.kernel.windowpipeline.window.WindowInstance;
import editor.bootstrap.charactereditorpipeline.charactereditor.CharacterViewRowStruct;
import editor.bootstrap.charactereditorpipeline.charactereditor.CharacterViewTemplateStruct;
import editor.bootstrap.constructeditorpipeline.ConstructEditorSetting;
import editor.bootstrap.constructeditorpipeline.connections.ConnectionsDropProvider;
import editor.bootstrap.constructeditorpipeline.connectionsmanager.ConnectionsManager;
import editor.bootstrap.constructeditorpipeline.constructeditormanager.ConnectionsMenuSystem;
import editor.bootstrap.constructeditorpipeline.constructeditormanager.ConnectionsViewSystem;
import editor.bootstrap.constructeditorpipeline.constructeditormanager.VoxelPreviewRenderSystem;
import editor.bootstrap.constructeditorpipeline.constructeditormanager.VoxelPreviewSystem;
import editor.bootstrap.filemenupipeline.filemenu.FileMenuProvider;
import editor.bootstrap.filemenupipeline.filemenu.FileMenuTableStruct;
import editor.bootstrap.filemenupipeline.filemenumanager.FileMenuSourceSystem;
import editor.bootstrap.layerspipeline.layers.LayerEdit;
import editor.bootstrap.layerspipeline.layers.LayerEditProvider;
import editor.bootstrap.layerspipeline.layers.LayerNodeStruct;
import editor.bootstrap.layerspipeline.layersmanager.LayersSourceSystem;
import editor.bootstrap.propertiespipeline.properties.PaletteRowSource;
import editor.bootstrap.propertiespipeline.properties.PropertiesProvider;
import editor.bootstrap.propertiespipeline.propertiesmanager.PropertiesSourceSystem;
import editor.bootstrap.propertiespipeline.util.PaletteContent;
import editor.bootstrap.propertiespipeline.util.PropertiesContent;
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
    private VoxelPreviewSystem voxelPreviewSystem;

    // View Camera
    private ViewCameraSystem viewCameraSystem;

    // Internal \\

    @Override
    protected void create() {

        create(EditorInputSystem.class);
        this.voxelPreviewSystem = create(VoxelPreviewSystem.class);
        create(ConnectionsViewSystem.class);
        this.viewCameraSystem = create(ViewCameraSystem.class);
        create(VoxelPreviewRenderSystem.class);
        create(ConnectionsMenuSystem.class);
        create(ViewGizmoSystem.class);
        create(ToolCanvasSystem.class);
        create(PropertiesSourceSystem.class);
        create(LayersSourceSystem.class);
        create(FileMenuSourceSystem.class);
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

    @Override
    public void toggleLayerVisible(String layerKey) {
    }

    @Override
    public boolean takesLayerEdit(LayerEdit edit) {
        return edit == LayerEdit.REMOVE;
    }

    @Override
    public void editLayers(LayerEdit edit, WindowInstance windowInstance) {
        if (edit == LayerEdit.REMOVE)
            connectionsManager.deleteLayer();
    }

    // Drop \\

    @Override
    public boolean dropPiece(String constructName, String layerKey) {
        return connectionsManager.attach(constructName, layerKey);
    }

    // Palette \\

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
        return ConstructEditorSetting.FILE_MENU_CONNECTIONS;
    }
}
