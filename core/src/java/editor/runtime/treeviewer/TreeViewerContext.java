package editor.runtime.treeviewer;

import editor.bootstrap.charactereditorpipeline.charactereditor.CharacterViewRowStruct;
import editor.bootstrap.charactereditorpipeline.charactereditor.CharacterViewTemplateStruct;
import editor.bootstrap.filemenupipeline.filemenu.FileMenuProvider;
import editor.bootstrap.filemenupipeline.filemenu.FileMenuTableStruct;
import editor.bootstrap.filemenupipeline.filemenumanager.FileMenuSourceSystem;
import editor.bootstrap.layerspipeline.layers.LayerNodeStruct;
import editor.bootstrap.layerspipeline.layers.LayersProvider;
import editor.bootstrap.layerspipeline.layersmanager.LayersSourceSystem;
import editor.bootstrap.propertiespipeline.properties.PaletteRowSource;
import editor.bootstrap.propertiespipeline.properties.PropertiesProvider;
import editor.bootstrap.propertiespipeline.propertiesmanager.PropertiesSourceSystem;
import editor.bootstrap.propertiespipeline.util.PaletteContent;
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
import editor.bootstrap.treeviewerpipeline.TreeViewerSetting;
import editor.bootstrap.treeviewerpipeline.treeviewermanager.TreeViewerFrameSystem;
import editor.bootstrap.treeviewerpipeline.treeviewermanager.TreeViewerLayerSystem;
import editor.bootstrap.treeviewerpipeline.treeviewermanager.TreeViewerManager;
import editor.bootstrap.treeviewerpipeline.treeviewermanager.TreeViewerMenuSystem;
import editor.bootstrap.treeviewerpipeline.treeviewermanager.TreeViewerRenderSystem;
import engine.root.ContextPackage;
import it.unimi.dsi.fastutil.objects.ObjectArrayList;

public class TreeViewerContext extends ContextPackage
        implements ViewCameraProvider, ToolCanvasProvider, ToolActionProvider, PropertiesProvider, PaletteRowSource,
        LayersProvider, FileMenuProvider {

    /*
     * Editor tab showing trees: the species picked in the Palette tab, which
     * lists every tree, or in the Hierarchy, as the world draws it, every
     * field of it, LOD seed included, edited live in the Properties tab. Each
     * LOD level the world draws a tree at is a layer in the Layers tab, and
     * last the shared tree the species' LOD seed grows, all standing on one
     * root, the topmost layer whose eye is open the one drawn. The Tools
     * tab's Preview actions grow the preview from a new seed or to another
     * age, and the File menu makes, saves and reverts species. The orbit
     * button turns the view, the pan button slides it and scrolling zooms.
     * All state lives in TreeViewerManager; this tab only shows it.
     */

    // Internal
    private TreeViewerManager treeViewerManager;
    private TreeViewerFrameSystem treeViewerFrameSystem;
    private ViewCameraSystem viewCameraSystem;
    private TreeViewerLayerSystem treeViewerLayerSystem;

    // Internal \\

    @Override
    protected void create() {

        create(EditorInputSystem.class);
        this.treeViewerFrameSystem = create(TreeViewerFrameSystem.class);
        this.viewCameraSystem = create(ViewCameraSystem.class);
        this.treeViewerLayerSystem = create(TreeViewerLayerSystem.class);
        create(TreeViewerRenderSystem.class);
        create(TreeViewerMenuSystem.class);
        create(ViewGizmoSystem.class);
        create(ToolCanvasSystem.class);
        create(PropertiesSourceSystem.class);
        create(LayersSourceSystem.class);
        create(FileMenuSourceSystem.class);
    }

    @Override
    protected void get() {
        this.treeViewerManager = get(TreeViewerManager.class);
    }

    @Override
    protected void awake() {
        getWindow().setCaptureEligible(false);
    }

    // Camera \\

    @Override
    public ViewCameraSubject getViewCameraSubject() {
        return treeViewerFrameSystem;
    }

    @Override
    public String getViewCameraShare() {
        return TreeViewerSetting.VIEW_CAMERA_SHARE_TREE;
    }

    @Override
    public ViewCameraStateStruct getViewCameraState() {
        return viewCameraSystem.getViewCameraState();
    }

    // Tools \\

    @Override
    public ToolCanvas getToolCanvas() {
        return ToolCanvas.TREE;
    }

    @Override
    public void runToolAction(String actionKey) {
        treeViewerManager.act(actionKey);
    }

    // Layers \\

    @Override
    public int getLayerRevision() {
        return treeViewerLayerSystem.getRevision();
    }

    @Override
    public String getLayerTitle() {
        return TabSetting.TAB_TITLE_TREE_VIEWER;
    }

    @Override
    public void buildLayers(ObjectArrayList<LayerNodeStruct> roots) {
        treeViewerLayerSystem.buildLayers(roots);
    }

    @Override
    public void selectLayer(String layerKey) {
        treeViewerLayerSystem.select(layerKey);
    }

    @Override
    public void toggleLayerVisible(String layerKey) {
        treeViewerLayerSystem.toggleShown(layerKey);
    }

    // Properties \\

    @Override
    public PropertiesContent getPropertiesContent() {
        return PropertiesContent.INFO;
    }

    // Palette \\

    @Override
    public PaletteContent getPaletteContent() {
        return PaletteContent.ROWS;
    }

    @Override
    public int getPaletteRevision() {
        return treeViewerManager.getRevision();
    }

    @Override
    public void buildPaletteRows(ObjectArrayList<CharacterViewRowStruct> rows) {
        treeViewerManager.buildTreeRows(rows);
    }

    @Override
    public CharacterViewTemplateStruct getPaletteTemplates() {
        return TreeViewerSetting.TREE_PLANNER_ROW_TEMPLATES;
    }

    @Override
    public void stepPaletteRow(String key, int steps) {
    }

    // File Menu \\

    @Override
    public FileMenuTableStruct getFileMenuTable() {
        return TreeViewerSetting.FILE_MENU_TREES;
    }
}
