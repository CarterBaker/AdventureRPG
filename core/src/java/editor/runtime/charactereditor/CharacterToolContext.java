package editor.runtime.charactereditor;

import application.kernel.windowpipeline.window.WindowInstance;
import editor.bootstrap.charactereditorpipeline.CharacterEditorSetting;
import editor.bootstrap.charactereditorpipeline.charactereditor.CharacterEditorMode;
import editor.bootstrap.charactereditorpipeline.charactereditor.CharacterModeProvider;
import editor.bootstrap.charactereditorpipeline.charactereditor.CharacterViewRowSource;
import editor.bootstrap.charactereditorpipeline.charactereditor.CharacterViewRowStruct;
import editor.bootstrap.charactereditorpipeline.charactereditor.CharacterViewTemplateStruct;
import editor.bootstrap.charactereditorpipeline.charactereditormanager.CharacterEditorBoneSystem;
import editor.bootstrap.charactereditorpipeline.charactereditormanager.CharacterEditorEdgeSystem;
import editor.bootstrap.charactereditorpipeline.charactereditormanager.CharacterEditorGroomSystem;
import editor.bootstrap.charactereditorpipeline.charactereditormanager.CharacterEditorManager;
import editor.bootstrap.charactereditorpipeline.charactereditormanager.CharacterEditorMenuSystem;
import editor.bootstrap.charactereditorpipeline.charactereditormanager.CharacterEditorMeshViewSystem;
import editor.bootstrap.charactereditorpipeline.charactereditormanager.CharacterEditorModeSystem;
import editor.bootstrap.charactereditorpipeline.charactereditormanager.CharacterEditorOverlaySystem;
import editor.bootstrap.charactereditorpipeline.charactereditormanager.CharacterEditorPaintSystem;
import editor.bootstrap.charactereditorpipeline.charactereditormanager.CharacterEditorPreviewSystem;
import editor.bootstrap.charactereditorpipeline.charactereditormanager.CharacterEditorRigSystem;
import editor.bootstrap.charactereditorpipeline.charactereditormanager.CharacterEditorSculptSystem;
import editor.bootstrap.charactereditorpipeline.charactereditormanager.CharacterEditorStampSystem;
import editor.bootstrap.charactereditorpipeline.charactereditormanager.CharacterGizmoSystem;
import editor.bootstrap.charactereditorpipeline.charactereditormanager.CharacterRegionFrameSystem;
import editor.bootstrap.charactereditorpipeline.charactereditormanager.CharacterRegionIsolationSystem;
import editor.bootstrap.charactereditorpipeline.charactereditormanager.CharacterViewPoseSystem;
import editor.bootstrap.charactereditorpipeline.charactereditormanager.CharacterViewRenderSystem;
import editor.bootstrap.editormenupipeline.editormenueventsmanager.menus.CharacterEditorBranch;
import editor.bootstrap.filemenupipeline.filemenu.FileMenuProvider;
import editor.bootstrap.filemenupipeline.filemenu.FileMenuTableStruct;
import editor.bootstrap.filemenupipeline.filemenumanager.FileMenuSourceSystem;
import editor.bootstrap.layerspipeline.layers.LayerEdit;
import editor.bootstrap.layerspipeline.layers.LayerEditProvider;
import editor.bootstrap.layerspipeline.layers.LayerNodeStruct;
import editor.bootstrap.layerspipeline.layers.LayersProvider;
import editor.bootstrap.layerspipeline.layersmanager.LayersSourceSystem;
import editor.bootstrap.materialspipeline.materialsmanager.MaterialsManager;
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
    private ViewCameraSystem viewCameraSystem;
    private CharacterEditorModeSystem characterEditorModeSystem;
    private CharacterRegionFrameSystem characterRegionFrameSystem;

    // Internal \\

    @Override
    protected void create() {

        create(EditorInputSystem.class);
        create(CharacterViewPoseSystem.class);
        this.viewCameraSystem = create(ViewCameraSystem.class);
        this.characterEditorModeSystem = create(CharacterEditorModeSystem.class);
        create(CharacterEditorPreviewSystem.class);
        this.characterRegionFrameSystem = create(CharacterRegionFrameSystem.class);
        create(CharacterRegionIsolationSystem.class);
        create(CharacterEditorMeshViewSystem.class);
        create(CharacterGizmoSystem.class);
        create(CharacterEditorSculptSystem.class);
        create(CharacterEditorRigSystem.class);
        create(CharacterEditorBoneSystem.class);
        create(CharacterEditorEdgeSystem.class);
        create(CharacterEditorGroomSystem.class);
        create(CharacterEditorPaintSystem.class);
        create(CharacterEditorStampSystem.class);
        create(CharacterEditorOverlaySystem.class);
        create(CharacterViewRenderSystem.class);
        create(CharacterEditorMenuSystem.class);
        create(ViewGizmoSystem.class);
        create(ToolCanvasSystem.class);
        create(PropertiesSourceSystem.class);
        create(FileMenuSourceSystem.class);

        if (getMode().listsLayers())
            create(LayersSourceSystem.class);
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

    @Override
    public abstract CharacterEditorMode getMode();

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

    @Override
    public boolean takesLayerEdit(LayerEdit edit) {
        return getMode().paintsMaps();
    }

    @Override
    public void editLayers(LayerEdit edit, WindowInstance windowInstance) {

        characterEditorModeSystem.adopt();
        characterEditorBranch.editPaintLayers(edit, windowInstance);
    }

    // Tools \\

    @Override
    public ToolCanvas getToolCanvas() {
        return characterEditorModeSystem.getMode().getToolCanvas();
    }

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

    @Override
    public int getRowRevision() {
        return characterEditorManager.getRevision() + materialsManager.getRevision()
                + characterEditorManager.getBoneDisplayRevision();
    }

    @Override
    public String getRowTitle() {
        return CharacterEditorSetting.CHARACTER_PROPERTIES_TITLE;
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
        return CharacterEditorSetting.CHARACTER_EDITOR_ROW_TEMPLATES;
    }

    @Override
    public void stepRow(String key, int steps) {
        characterEditorManager.step(key, steps);
    }

    // Palette \\

    @Override
    public PaletteContent getPaletteContent() {
        return getMode().getPaletteContent();
    }

    @Override
    public int getPaletteRevision() {
        return getRowRevision();
    }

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

    @Override
    public String getViewCameraShare() {
        return getMode().sharesView()
                ? EditorSetting.VIEW_CAMERA_SHARE_CHARACTER
                : CharacterEditorSetting.VIEW_CAMERA_SHARE_NONE;
    }

    @Override
    public ViewCameraStateStruct getViewCameraState() {
        return viewCameraSystem.getViewCameraState();
    }

    // File Menu \\

    @Override
    public FileMenuTableStruct getFileMenuTable() {
        return CharacterEditorSetting.FILE_MENU_CHARACTER;
    }
}
