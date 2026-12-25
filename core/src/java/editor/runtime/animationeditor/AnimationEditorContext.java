package editor.runtime.animationeditor;

import editor.bootstrap.animationeditorpipeline.AnimationEditorSetting;
import editor.bootstrap.animationeditorpipeline.animationeditormanager.AnimationEditorGhostSystem;
import editor.bootstrap.animationeditorpipeline.animationeditormanager.AnimationEditorManager;
import editor.bootstrap.animationeditorpipeline.animationeditormanager.AnimationEditorMenuSystem;
import editor.bootstrap.animationeditorpipeline.animationeditormanager.AnimationEditorPoseSystem;
import editor.bootstrap.animationeditorpipeline.animationeditormanager.AnimationEditorPreviewSystem;
import editor.bootstrap.charactereditorpipeline.charactereditor.CharacterViewRowSource;
import editor.bootstrap.charactereditorpipeline.charactereditor.CharacterViewRowStruct;
import editor.bootstrap.charactereditorpipeline.charactereditor.CharacterViewTemplateStruct;
import editor.bootstrap.charactereditorpipeline.charactereditormanager.CharacterEditorManager;
import editor.bootstrap.charactereditorpipeline.charactereditormanager.CharacterGizmoSystem;
import editor.bootstrap.charactereditorpipeline.charactereditormanager.CharacterViewPoseSystem;
import editor.bootstrap.charactereditorpipeline.charactereditormanager.CharacterViewRenderSystem;
import editor.bootstrap.filemenupipeline.filemenu.FileMenuProvider;
import editor.bootstrap.filemenupipeline.filemenu.FileMenuTableStruct;
import editor.bootstrap.filemenupipeline.filemenumanager.FileMenuSourceSystem;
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

public class AnimationEditorContext extends ContextPackage
        implements ToolCanvasProvider, ToolActionProvider, ViewCameraProvider, PropertiesProvider, PaletteRowSource,
        CharacterViewRowSource, FileMenuProvider {

    /*
     * Editor tab for keyframing animation clips on a character: the
     * character posed at the playhead, its joints picked and its bones
     * turned, moved and scaled straight in the viewport by the pose tools,
     * each drag keyed at the playhead, with its undo. The clip's bones and
     * the timeline are each a window of their own, and the selected bone's
     * key is the Properties tab's while this tab is worked in.
     * All state lives in AnimationEditorManager and every edit in
     * InfoManager; this tab reads input, orbits the camera, poses and draws
     * the character at the playhead, takes the pose tools, and shows the
     * toolbar and status. While a clip plays on a character the tab is a
     * tool canvas, the pose.
     */

    // Internal
    private CharacterViewPoseSystem characterViewPoseSystem;
    private ViewCameraSystem viewCameraSystem;
    private AnimationEditorManager animationEditorManager;
    private CharacterEditorManager characterEditorManager;

    // Internal \\

    @Override
    protected void create() {

        create(EditorInputSystem.class);
        this.characterViewPoseSystem = create(CharacterViewPoseSystem.class);
        this.viewCameraSystem = create(ViewCameraSystem.class);
        create(AnimationEditorGhostSystem.class);
        create(AnimationEditorPreviewSystem.class);
        create(CharacterGizmoSystem.class);
        create(AnimationEditorPoseSystem.class);
        create(CharacterViewRenderSystem.class);
        create(AnimationEditorMenuSystem.class);
        create(ViewGizmoSystem.class);
        create(ToolCanvasSystem.class);
        create(PropertiesSourceSystem.class);
        create(FileMenuSourceSystem.class);
    }

    @Override
    protected void get() {

        this.animationEditorManager = get(AnimationEditorManager.class);
        this.characterEditorManager = get(CharacterEditorManager.class);
    }

    @Override
    protected void awake() {
        getWindow().setCaptureEligible(false);
    }

    // Tools \\

    @Override
    public ToolCanvas getToolCanvas() {
        return animationEditorManager.getToolCanvas();
    }

    @Override
    public void runToolAction(String actionKey) {
        animationEditorManager.act(actionKey);
    }

    // Properties \\

    @Override
    public PropertiesContent getPropertiesContent() {
        return PropertiesContent.ROWS;
    }

    @Override
    public int getRowRevision() {
        return animationEditorManager.getRevision() + characterEditorManager.getBoneDisplayRevision();
    }

    @Override
    public String getRowTitle() {
        return AnimationEditorSetting.ANIMATION_PROPERTIES_TITLE;
    }

    @Override
    public void buildRows(ObjectArrayList<CharacterViewRowStruct> rows) {

        animationEditorManager.buildPropertyRows(rows);
        animationEditorManager.buildClipRows(rows);
        characterEditorManager.buildBoneDisplayRows(rows);
    }

    @Override
    public CharacterViewTemplateStruct getRowTemplates() {
        return AnimationEditorSetting.ANIMATION_EDITOR_ROW_TEMPLATES;
    }

    @Override
    public void stepRow(String key, int steps) {
        animationEditorManager.step(key, steps);
    }

    // Palette \\

    @Override
    public PaletteContent getPaletteContent() {
        return PaletteContent.ROWS;
    }

    @Override
    public int getPaletteRevision() {
        return animationEditorManager.getPaletteRevision();
    }

    @Override
    public void buildPaletteRows(ObjectArrayList<CharacterViewRowStruct> rows) {
        animationEditorManager.buildPickRows(rows);
    }

    @Override
    public CharacterViewTemplateStruct getPaletteTemplates() {
        return AnimationEditorSetting.ANIMATION_EDITOR_ROW_TEMPLATES;
    }

    @Override
    public void stepPaletteRow(String key, int steps) {
        animationEditorManager.step(key, steps);
    }

    // Camera \\

    @Override
    public ViewCameraSubject getViewCameraSubject() {
        return characterViewPoseSystem;
    }

    @Override
    public String getViewCameraShare() {
        return EditorSetting.VIEW_CAMERA_SHARE_CHARACTER;
    }

    @Override
    public ViewCameraStateStruct getViewCameraState() {
        return viewCameraSystem.getViewCameraState();
    }

    // File Menu \\

    @Override
    public FileMenuTableStruct getFileMenuTable() {
        return AnimationEditorSetting.FILE_MENU_ANIMATION;
    }
}
