package editor.runtime.layoutplanner;

import editor.bootstrap.charactereditorpipeline.charactereditor.CharacterViewRowSource;
import editor.bootstrap.charactereditorpipeline.charactereditor.CharacterViewRowStruct;
import editor.bootstrap.charactereditorpipeline.charactereditor.CharacterViewTemplateStruct;
import editor.bootstrap.constructeditorpipeline.constructeditormanager.VoxelPreviewRenderSystem;
import editor.bootstrap.constructeditorpipeline.constructeditormanager.VoxelPreviewSystem;
import editor.bootstrap.filemenupipeline.filemenu.FileMenuProvider;
import editor.bootstrap.filemenupipeline.filemenu.FileMenuTableStruct;
import editor.bootstrap.filemenupipeline.filemenumanager.FileMenuSourceSystem;
import editor.bootstrap.layerspipeline.layers.LayerNodeStruct;
import editor.bootstrap.layerspipeline.layers.LayersProvider;
import editor.bootstrap.layerspipeline.layersmanager.LayersSourceSystem;
import editor.bootstrap.layoutplannerpipeline.LayoutPlannerSetting;
import editor.bootstrap.layoutplannerpipeline.layoutplannermanager.LayoutPlannerManager;
import editor.bootstrap.layoutplannerpipeline.layoutplannermanager.LayoutPlannerMenuSystem;
import editor.bootstrap.layoutplannerpipeline.layoutplannermanager.LayoutPlannerViewSystem;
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

public class LayoutPlannerContext extends ContextPackage
        implements ViewCameraProvider, ToolCanvasProvider, ToolActionProvider, LayersProvider, PropertiesProvider,
        CharacterViewRowSource, PaletteRowSource, FileMenuProvider {

    /*
     * Editor tab for designing how a layout lays itself out, the way the Tree
     * Planner is for trees: the layout as nodes in the Layers tab, Layout the
     * root and its stages under it (Ground, Streets, Roads, Lots, Overpasses,
     * Wall, Outposts), each labelled with what its fields say; a node picked
     * opens its numbers and ranges in the Properties tab, each with a slider
     * and a typed value, the Roads node those of the road construct the
     * preview draws for the kind of road picked, and the eyes of Streets,
     * Lots and Wall hide what they lay in the preview. The viewport shows the
     * layout as generation plans it, at a place the world names, in the
     * architecture the Palette tab picks below every layout; the Tools tab's
     * Preview actions plan the next variant or site, and the File menu makes
     * layouts and saves and reverts what the node picked edits. Roles and the
     * names a layout builds with stay the Info Panel's. All state lives in
     * LayoutPlannerManager; this tab only shows it.
     */

    // Internal
    private LayoutPlannerManager layoutPlannerManager;
    private LayoutPlannerViewSystem layoutPlannerViewSystem;
    private VoxelPreviewSystem voxelPreviewSystem;

    // View Camera
    private ViewCameraSystem viewCameraSystem;

    // Internal \\

    @Override
    protected void create() {

        create(EditorInputSystem.class);
        this.voxelPreviewSystem = create(VoxelPreviewSystem.class);
        this.layoutPlannerViewSystem = create(LayoutPlannerViewSystem.class);
        this.viewCameraSystem = create(ViewCameraSystem.class);
        create(VoxelPreviewRenderSystem.class);
        create(LayoutPlannerMenuSystem.class);
        create(ViewGizmoSystem.class);
        create(ToolCanvasSystem.class);
        create(PropertiesSourceSystem.class);
        create(LayersSourceSystem.class);
        create(FileMenuSourceSystem.class);
    }

    @Override
    protected void get() {
        this.layoutPlannerManager = get(LayoutPlannerManager.class);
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
        return ToolCanvas.LAYOUT;
    }

    @Override
    public void runToolAction(String actionKey) {
        layoutPlannerManager.act(actionKey);
    }

    // Layers \\

    @Override
    public int getLayerRevision() {
        return layoutPlannerManager.getRevision() + layoutPlannerViewSystem.getRevision();
    }

    @Override
    public String getLayerTitle() {
        return LayoutPlannerSetting.LAYER_TITLE;
    }

    @Override
    public void buildLayers(ObjectArrayList<LayerNodeStruct> roots) {
        layoutPlannerManager.buildLayers(roots);
    }

    @Override
    public void selectLayer(String layerKey) {
        layoutPlannerManager.selectLayer(layerKey);
    }

    @Override
    public void toggleLayerVisible(String layerKey) {
        layoutPlannerManager.toggleLayerShown(layerKey);
    }

    // Properties \\

    @Override
    public PropertiesContent getPropertiesContent() {
        return PropertiesContent.ROWS;
    }

    @Override
    public int getRowRevision() {
        return layoutPlannerManager.getRevision() + layoutPlannerViewSystem.getRevision();
    }

    @Override
    public String getRowTitle() {
        return LayoutPlannerSetting.PROPERTIES_TITLE;
    }

    @Override
    public void buildRows(ObjectArrayList<CharacterViewRowStruct> rows) {
        layoutPlannerManager.buildFieldRows(rows);
    }

    @Override
    public CharacterViewTemplateStruct getRowTemplates() {
        return LayoutPlannerSetting.ROW_TEMPLATES;
    }

    @Override
    public void stepRow(String key, int steps) {
        layoutPlannerManager.stepField(key, steps);
    }

    // Palette \\

    @Override
    public PaletteContent getPaletteContent() {
        return PaletteContent.ROWS;
    }

    @Override
    public int getPaletteRevision() {
        return layoutPlannerManager.getRevision();
    }

    @Override
    public void buildPaletteRows(ObjectArrayList<CharacterViewRowStruct> rows) {
        layoutPlannerManager.buildPaletteRows(rows);
    }

    @Override
    public CharacterViewTemplateStruct getPaletteTemplates() {
        return LayoutPlannerSetting.ROW_TEMPLATES;
    }

    @Override
    public void stepPaletteRow(String key, int steps) {
    }

    // File Menu \\

    @Override
    public FileMenuTableStruct getFileMenuTable() {
        return LayoutPlannerSetting.FILE_MENU_LAYOUTS;
    }
}
