package editor.runtime.charactereditor;

import application.kernel.windowpipeline.window.WindowInstance;
import editor.bootstrap.charactereditorpipeline.charactereditor.CharacterEditorMode;
import editor.bootstrap.charactereditorpipeline.charactereditormanager.CharacterEditorManager;
import editor.bootstrap.filemenupipeline.filemenu.FileMenuProvider;
import editor.bootstrap.filemenupipeline.filemenu.FileMenuTableStruct;
import editor.bootstrap.layerspipeline.layers.LayerEdit;
import editor.bootstrap.layerspipeline.layers.LayerEditProvider;
import editor.bootstrap.layerspipeline.layers.LayerNodeStruct;
import editor.bootstrap.layerspipeline.layers.LayersProvider;
import editor.bootstrap.materialspipeline.materialsmanager.MaterialsManager;
import editor.bootstrap.propertiespipeline.properties.PaletteRowSource;
import editor.bootstrap.propertiespipeline.properties.PropertiesProvider;
import editor.bootstrap.propertiespipeline.util.PaletteContent;
import editor.bootstrap.propertiespipeline.util.PropertiesContent;
import editor.bootstrap.toolpipeline.tool.ToolActionProvider;
import editor.bootstrap.toolpipeline.tool.ToolCanvasProvider;
import editor.bootstrap.toolpipeline.util.ToolCanvas;
import editor.runtime.EditorSetting;
import editor.runtime.charactereditor.bone.CharacterEditorBoneSystem;
import editor.runtime.charactereditor.edge.CharacterEditorEdgeSystem;
import editor.runtime.charactereditor.groom.CharacterEditorGroomSystem;
import editor.runtime.charactereditor.menu.CharacterEditorMenuSystem;
import editor.runtime.charactereditor.meshview.CharacterEditorMeshViewSystem;
import editor.runtime.charactereditor.mode.CharacterEditorModeSystem;
import editor.runtime.charactereditor.mode.CharacterModeProvider;
import editor.runtime.charactereditor.overlay.CharacterEditorOverlaySystem;
import editor.runtime.charactereditor.paint.CharacterEditorPaintSystem;
import editor.runtime.charactereditor.preview.CharacterEditorPreviewSystem;
import editor.runtime.charactereditor.region.CharacterRegionFrameSystem;
import editor.runtime.charactereditor.region.CharacterRegionIsolationSystem;
import editor.runtime.charactereditor.rig.CharacterEditorRigSystem;
import editor.runtime.charactereditor.sculpt.CharacterEditorSculptSystem;
import editor.runtime.charactereditor.stamp.CharacterEditorStampSystem;
import editor.runtime.characterview.gizmo.CharacterGizmoSystem;
import editor.runtime.characterview.panel.CharacterViewRowSource;
import editor.runtime.characterview.panel.CharacterViewRowStruct;
import editor.runtime.characterview.panel.CharacterViewTemplateStruct;
import editor.runtime.characterview.pose.CharacterViewPoseSystem;
import editor.runtime.characterview.render.CharacterViewRenderSystem;
import editor.runtime.filemenusource.FileMenuSourceSystem;
import editor.runtime.input.EditorInputSystem;
import editor.runtime.layerssource.LayersSourceSystem;
import editor.runtime.menueventsmanager.menus.CharacterEditorBranch;
import editor.runtime.propertiessource.PropertiesSourceSystem;
import editor.runtime.toolcanvas.ToolCanvasSystem;
import editor.runtime.viewcamera.ViewCameraProvider;
import editor.runtime.viewcamera.ViewCameraStateStruct;
import editor.runtime.viewcamera.ViewCameraSubject;
import editor.runtime.viewcamera.ViewCameraSystem;
import editor.runtime.viewcamera.ViewGizmoSystem;
import engine.root.ContextPackage;
import it.unimi.dsi.fastutil.objects.ObjectArrayList;

public abstract class CharacterToolContext extends ContextPackage
        implements ToolCanvasProvider, ToolActionProvider, ViewCameraProvider,
        PropertiesProvider, PaletteRowSource, CharacterViewRowSource, FileMenuProvider, LayersProvider,
        LayerEditProvider, CharacterModeProvider {

    /*
     * The base of every character tool tab, each working the character in the
     * one mode it names, so the owner lays the tools out as they wish:
     * Appearance and Equipment shape how it looks on the live preview, the
     * Properties tab holding every slider the creator offers with the
     * build; Mesh, Topology, Sculpt, Weights, Rig and UV model the meshes it wears and
     * the rig it is built on in the region picked in the Layers tab, shared
     * by all of them, framed and shown alone, every pick, box, stroke and
     * mirror held to it; Paint paints the maps of the part open, its paint
     * layers listed in the Layers tab; Hair grooms the strands of hair grown
     * over it; Stamp joins the parts chosen in the
     * Stamps tab to the body. Each tool tab is a tool canvas worked
     * with the Tools and Brushes tabs, its actions listed in the Tools tab
     * and its values and those of what is picked in the Properties tab while
     * the tab is worked in, what its tools pick from in the Palette tab (the
     * gear, parts or bones, and under the colour wheel the maps of the part's
     * texture for the tabs that paint);
     * the File and Edit menus act on the character.
     * All state lives in CharacterEditorManager, the region, the bone and the
     * vertices selected shared by every tab; a tab keeps its mode, reads
     * input, orbits the camera, poses and draws the preview, and shows the
     * status bar. Modelling tabs stacked in one dock share one view, so
     * switching between them keeps the same part in sight; in separate docks,
     * and for the look tabs, each view is its own.
     */

    // Internal
    private CharacterEditorManager characterEditorManager;
    private CharacterEditorBranch characterEditorBranch;
    private MaterialsManager materialsManager;
    private EditorInputSystem editorInputSystem;
    private CharacterViewPoseSystem characterViewPoseSystem;
    private ViewCameraSystem viewCameraSystem;
    private CharacterEditorModeSystem characterEditorModeSystem;
    private CharacterEditorPreviewSystem characterEditorPreviewSystem;
    private CharacterRegionFrameSystem characterRegionFrameSystem;
    private CharacterRegionIsolationSystem characterRegionIsolationSystem;
    private CharacterEditorMeshViewSystem characterEditorMeshViewSystem;
    private CharacterEditorSculptSystem characterEditorSculptSystem;
    private CharacterEditorRigSystem characterEditorRigSystem;
    private CharacterEditorBoneSystem characterEditorBoneSystem;
    private CharacterEditorEdgeSystem characterEditorEdgeSystem;
    private CharacterEditorGroomSystem characterEditorGroomSystem;
    private CharacterEditorPaintSystem characterEditorPaintSystem;
    private CharacterEditorStampSystem characterEditorStampSystem;
    private CharacterEditorOverlaySystem characterEditorOverlaySystem;
    private CharacterViewRenderSystem characterViewRenderSystem;
    private CharacterEditorMenuSystem characterEditorMenuSystem;
    private ToolCanvasSystem toolCanvasSystem;
    private PropertiesSourceSystem propertiesSourceSystem;
    private FileMenuSourceSystem fileMenuSourceSystem;
    private LayersSourceSystem layersSourceSystem;

    // Internal \\

    @Override
    protected void create() {
        this.editorInputSystem = create(EditorInputSystem.class);
        this.characterViewPoseSystem = create(CharacterViewPoseSystem.class);
        this.viewCameraSystem = create(ViewCameraSystem.class);
        this.characterEditorModeSystem = create(CharacterEditorModeSystem.class);
        this.characterEditorPreviewSystem = create(CharacterEditorPreviewSystem.class);
        this.characterRegionFrameSystem = create(CharacterRegionFrameSystem.class);
        this.characterRegionIsolationSystem = create(CharacterRegionIsolationSystem.class);
        this.characterEditorMeshViewSystem = create(CharacterEditorMeshViewSystem.class);
        create(CharacterGizmoSystem.class);
        this.characterEditorSculptSystem = create(CharacterEditorSculptSystem.class);
        this.characterEditorRigSystem = create(CharacterEditorRigSystem.class);
        this.characterEditorBoneSystem = create(CharacterEditorBoneSystem.class);
        this.characterEditorEdgeSystem = create(CharacterEditorEdgeSystem.class);
        this.characterEditorGroomSystem = create(CharacterEditorGroomSystem.class);
        this.characterEditorPaintSystem = create(CharacterEditorPaintSystem.class);
        this.characterEditorStampSystem = create(CharacterEditorStampSystem.class);
        this.characterEditorOverlaySystem = create(CharacterEditorOverlaySystem.class);
        this.characterViewRenderSystem = create(CharacterViewRenderSystem.class);
        this.characterEditorMenuSystem = create(CharacterEditorMenuSystem.class);
        create(ViewGizmoSystem.class);
        this.toolCanvasSystem = create(ToolCanvasSystem.class);
        this.propertiesSourceSystem = create(PropertiesSourceSystem.class);
        this.fileMenuSourceSystem = create(FileMenuSourceSystem.class);

        if (getMode().listsLayers())
            this.layersSourceSystem = create(LayersSourceSystem.class);
    }

    @Override
    protected void get() {
        this.characterEditorManager = get(CharacterEditorManager.class);
        this.characterEditorBranch = get(CharacterEditorBranch.class);
        this.materialsManager = get(MaterialsManager.class);
    }

    @Override
    protected void awake() {
        getWindow().setCaptureEligible(false);
    }

    // Tool \\

    // The one mode this tab works the character in
    @Override
    public abstract CharacterEditorMode getMode();

    // The tab's title, naming the tool at the Layers tab's head
    protected abstract String getTabTitle();

    // Layers \\

    @Override
    public int getLayerRevision() {
        return characterEditorModeSystem.getRevision();
    }

    @Override
    public String getLayerTitle() {
        return getTabTitle();
    }

    @Override
    public void buildLayers(ObjectArrayList<LayerNodeStruct> roots) {
        characterEditorModeSystem.buildLayers(roots);
    }

    @Override
    public void selectLayer(String layerKey) {
        characterEditorModeSystem.select(layerKey);
    }

    @Override
    public void toggleLayerVisible(String layerKey) {
        characterEditorModeSystem.toggleVisible(layerKey);
    }

    // Only Paint's stack is edited from the Layers tab: its layers over the base are added, deleted, reordered and
    // renamed as Photoshop's are
    @Override
    public boolean takesLayerEdit(LayerEdit edit) {
        return getMode().paintsMaps();
    }

    @Override
    public void editLayers(LayerEdit edit, WindowInstance window) {
        characterEditorModeSystem.adopt();
        characterEditorBranch.editPaintLayers(edit, window);
    }

    // Tools \\

    @Override
    public ToolCanvas getToolCanvas() {
        return characterEditorModeSystem.getMode().getToolCanvas();
    }

    // The tab's actions run exactly as their keys and panel rows run them, in this window's region and mode
    @Override
    public void runToolAction(String actionKey) {
        characterEditorModeSystem.adopt();
        characterEditorManager.act(actionKey);
    }

    // Properties \\

    @Override
    public PropertiesContent getPropertiesContent() {
        return PropertiesContent.ROWS;
    }

    // The rows move with the character and with the material chosen, which the Hair tab's rows name; what the
    // tool picks from is listed first, the values of what is picked after it
    @Override
    public int getRowRevision() {
        return characterEditorManager.getRevision() + materialsManager.getRevision()
                + characterEditorManager.getBoneDisplayRevision();
    }

    // The tab's own title follows in parentheses, naming the mode
    @Override
    public String getRowTitle() {
        return EditorSetting.CHARACTER_PROPERTIES_TITLE;
    }

    @Override
    public void buildRows(ObjectArrayList<CharacterViewRowStruct> rows) {

        characterEditorManager.buildSettingRows(rows);
        characterEditorManager.buildPropertyRows(rows);

        if (getMode().drawsBones())
            characterEditorManager.buildBoneDisplayRows(rows);
    }

    @Override
    public CharacterViewTemplateStruct getRowTemplates() {
        return EditorSetting.CHARACTER_EDITOR_ROW_TEMPLATES;
    }

    @Override
    public void stepRow(String key, int steps) {
        characterEditorManager.step(key, steps);
    }

    // Palette \\

    // The mode names it: the colour wheel over what is painted, the list its tools pick from, or nothing
    @Override
    public PaletteContent getPaletteContent() {
        return getMode().getPaletteContent();
    }

    @Override
    public int getPaletteRevision() {
        return getRowRevision();
    }

    // What the mode's tools pick from, then the maps of the part's texture where the tab paints
    @Override
    public void buildPaletteRows(ObjectArrayList<CharacterViewRowStruct> rows) {

        characterEditorManager.buildPickRows(rows);

        if (getPaletteContent() == PaletteContent.IMAGE)
            characterEditorManager.buildMapRows(rows);
    }

    @Override
    public CharacterViewTemplateStruct getPaletteTemplates() {
        return getRowTemplates();
    }

    @Override
    public void stepPaletteRow(String key, int steps) {
        stepRow(key, steps);
    }

    // Camera \\

    @Override
    public ViewCameraSubject getViewCameraSubject() {
        return characterRegionFrameSystem;
    }

    // A modelling tab shares its view with the modelling tabs stacked with it; a look tab keeps its own
    @Override
    public String getViewCameraShare() {
        return getMode().sharesView()
                ? EditorSetting.VIEW_CAMERA_SHARE_CHARACTER
                : EditorSetting.VIEW_CAMERA_SHARE_NONE;
    }

    @Override
    public ViewCameraStateStruct getViewCameraState() {
        return viewCameraSystem.getViewCameraState();
    }

    // File Menu \\

    @Override
    public FileMenuTableStruct getFileMenuTable() {
        return EditorSetting.FILE_MENU_CHARACTER;
    }
}
