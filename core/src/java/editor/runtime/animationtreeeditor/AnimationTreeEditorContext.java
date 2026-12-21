package editor.runtime.animationtreeeditor;

import editor.bootstrap.animationtreeeditorpipeline.AnimationTreeEditorSetting;
import editor.bootstrap.animationtreeeditorpipeline.animationtreeeditormanager.AnimationTreeEditorManager;
import editor.bootstrap.filemenupipeline.filemenu.FileMenuProvider;
import editor.bootstrap.filemenupipeline.filemenu.FileMenuTableStruct;
import editor.bootstrap.propertiespipeline.properties.PaletteRowSource;
import editor.bootstrap.propertiespipeline.properties.PropertiesProvider;
import editor.bootstrap.propertiespipeline.util.PaletteContent;
import editor.bootstrap.propertiespipeline.util.PropertiesContent;
import editor.runtime.EditorSetting;
import editor.runtime.animationtreeeditor.menu.AnimationTreeEditorMenuSystem;
import editor.runtime.animationtreeeditor.preview.AnimationTreeEditorPreviewSystem;
import editor.runtime.characterview.panel.CharacterViewRowSource;
import editor.runtime.characterview.panel.CharacterViewRowStruct;
import editor.runtime.characterview.panel.CharacterViewTemplateStruct;
import editor.runtime.characterview.pose.CharacterViewPoseSystem;
import editor.runtime.characterview.render.CharacterViewRenderSystem;
import editor.runtime.filemenusource.FileMenuSourceSystem;
import editor.runtime.input.EditorInputSystem;
import editor.runtime.propertiessource.PropertiesSourceSystem;
import editor.runtime.viewcamera.ViewCameraProvider;
import editor.runtime.viewcamera.ViewCameraStateStruct;
import editor.runtime.viewcamera.ViewCameraSubject;
import editor.runtime.viewcamera.ViewCameraSystem;
import editor.runtime.viewcamera.ViewGizmoSystem;
import engine.root.ContextPackage;
import it.unimi.dsi.fastutil.objects.ObjectArrayList;

public class AnimationTreeEditorContext extends ContextPackage
        implements ViewCameraProvider, PropertiesProvider, CharacterViewRowSource, PaletteRowSource, FileMenuProvider {

    /*
     * Editor tab playing the animation tree the Blend Tree builds, live, on
     * a character it simulates in any state, at any parameter, through any
     * action. The Palette tab lists every entity whose race moves by a tree,
     * one picked opening its tree and playing on it; the Properties tab holds
     * how the character is simulated, then the values of the card or layer
     * picked in the Blend Tree. All state lives in AnimationTreeEditorManager
     * and every edit in InfoManager; this tab reads input, orbits the camera,
     * plays and draws the character, and shows the status line.
     */

    // Internal
    private AnimationTreeEditorManager animationTreeEditorManager;
    private EditorInputSystem editorInputSystem;
    private CharacterViewPoseSystem characterViewPoseSystem;
    private ViewCameraSystem viewCameraSystem;
    private AnimationTreeEditorPreviewSystem animationTreeEditorPreviewSystem;
    private CharacterViewRenderSystem characterViewRenderSystem;
    private AnimationTreeEditorMenuSystem animationTreeEditorMenuSystem;
    private PropertiesSourceSystem propertiesSourceSystem;
    private FileMenuSourceSystem fileMenuSourceSystem;

    // Internal \\

    @Override
    protected void create() {
        this.editorInputSystem = create(EditorInputSystem.class);
        this.characterViewPoseSystem = create(CharacterViewPoseSystem.class);
        this.viewCameraSystem = create(ViewCameraSystem.class);
        this.animationTreeEditorPreviewSystem = create(AnimationTreeEditorPreviewSystem.class);
        this.characterViewRenderSystem = create(CharacterViewRenderSystem.class);
        this.animationTreeEditorMenuSystem = create(AnimationTreeEditorMenuSystem.class);
        create(ViewGizmoSystem.class);
        this.propertiesSourceSystem = create(PropertiesSourceSystem.class);
        this.fileMenuSourceSystem = create(FileMenuSourceSystem.class);
    }

    @Override
    protected void get() {
        this.animationTreeEditorManager = get(AnimationTreeEditorManager.class);
    }

    @Override
    protected void awake() {
        getWindow().setCaptureEligible(false);
    }

    // Rows \\

    @Override
    public int getRowRevision() {
        return animationTreeEditorManager.getRevision();
    }

    @Override
    public String getRowTitle() {
        return AnimationTreeEditorSetting.PROPERTIES_TITLE;
    }

    @Override
    public void buildRows(ObjectArrayList<CharacterViewRowStruct> rows) {
        animationTreeEditorManager.buildSimulationRows(rows);
        animationTreeEditorManager.buildPropertyRows(rows);
    }

    @Override
    public CharacterViewTemplateStruct getRowTemplates() {
        return AnimationTreeEditorSetting.ROW_TEMPLATES;
    }

    @Override
    public void stepRow(String key, int steps) {
        animationTreeEditorManager.step(key, steps);
    }

    // Palette \\

    // Every entity whose race moves by a tree, to play its tree on
    @Override
    public PaletteContent getPaletteContent() {
        return PaletteContent.ROWS;
    }

    @Override
    public int getPaletteRevision() {
        return animationTreeEditorManager.getRevision();
    }

    @Override
    public void buildPaletteRows(ObjectArrayList<CharacterViewRowStruct> rows) {
        animationTreeEditorManager.buildEntityRows(rows);
    }

    @Override
    public CharacterViewTemplateStruct getPaletteTemplates() {
        return AnimationTreeEditorSetting.ROW_TEMPLATES;
    }

    @Override
    public void stepPaletteRow(String key, int steps) {
        animationTreeEditorManager.step(key, steps);
    }

    // Camera \\

    @Override
    public ViewCameraSubject getViewCameraSubject() {
        return characterViewPoseSystem;
    }

    // Stacked with the modelling and animation tabs, it shares their view
    @Override
    public String getViewCameraShare() {
        return EditorSetting.VIEW_CAMERA_SHARE_CHARACTER;
    }

    @Override
    public ViewCameraStateStruct getViewCameraState() {
        return viewCameraSystem.getViewCameraState();
    }

    // Properties \\

    // How the character is simulated, then the values of the card or layer picked in the Blend Tree
    @Override
    public PropertiesContent getPropertiesContent() {
        return PropertiesContent.ROWS;
    }

    // File Menu \\

    @Override
    public FileMenuTableStruct getFileMenuTable() {
        return EditorSetting.FILE_MENU_ANIMATION_TREE;
    }
}
