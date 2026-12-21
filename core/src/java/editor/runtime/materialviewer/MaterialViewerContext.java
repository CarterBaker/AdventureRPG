package editor.runtime.materialviewer;

import editor.bootstrap.charactereditorpipeline.charactereditor.CharacterViewRowSource;
import editor.bootstrap.charactereditorpipeline.charactereditor.CharacterViewRowStruct;
import editor.bootstrap.charactereditorpipeline.charactereditor.CharacterViewTemplateStruct;
import editor.bootstrap.filemenupipeline.filemenu.FileMenuProvider;
import editor.bootstrap.filemenupipeline.filemenu.FileMenuTableStruct;
import editor.bootstrap.filemenupipeline.filemenumanager.FileMenuSourceSystem;
import editor.bootstrap.materialspipeline.MaterialsSetting;
import editor.bootstrap.materialspipeline.materialsmanager.MaterialViewerFrameSystem;
import editor.bootstrap.materialspipeline.materialsmanager.MaterialViewerLightSystem;
import editor.bootstrap.materialspipeline.materialsmanager.MaterialViewerMenuSystem;
import editor.bootstrap.materialspipeline.materialsmanager.MaterialViewerRenderSystem;
import editor.bootstrap.materialspipeline.materialsmanager.MaterialsManager;
import editor.bootstrap.propertiespipeline.properties.PropertiesProvider;
import editor.bootstrap.propertiespipeline.propertiesmanager.PropertiesSourceSystem;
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
import engine.root.ContextPackage;
import it.unimi.dsi.fastutil.objects.ObjectArrayList;

public class MaterialViewerContext extends ContextPackage
        implements ViewCameraProvider, ToolCanvasProvider, PropertiesProvider, CharacterViewRowSource,
        FileMenuProvider {

    /*
     * Editor tab showing the material chosen in the Materials tab on a shape,
     * as a material editor's preview does: a sphere, a cube, a cylinder or a
     * plane, picked by the Tools tab's Shape option, every map read from the
     * texture it is taken from and shaped by the material's parameters, lit
     * by one light the Light tool turns when dragged from the shape. The
     * orbit button turns the view, the pan button slides it and scrolling
     * zooms. While it was worked in last the Properties tab holds the
     * material's maps and parameters and the File menu makes, saves, exports and
     * imports materials of the workspace. All state lives in MaterialsManager;
     * this tab only shows it.
     */

    // Internal
    private MaterialsManager materialsManager;
    private MaterialViewerFrameSystem materialViewerFrameSystem;
    private ViewCameraSystem viewCameraSystem;

    // Internal \\

    @Override
    protected void create() {

        create(EditorInputSystem.class);
        this.materialViewerFrameSystem = create(MaterialViewerFrameSystem.class);
        this.viewCameraSystem = create(ViewCameraSystem.class);
        create(MaterialViewerLightSystem.class);
        create(MaterialViewerRenderSystem.class);
        create(MaterialViewerMenuSystem.class);
        create(ViewGizmoSystem.class);
        create(ToolCanvasSystem.class);
        create(PropertiesSourceSystem.class);
        create(FileMenuSourceSystem.class);
    }

    @Override
    protected void get() {
        this.materialsManager = get(MaterialsManager.class);
    }

    @Override
    protected void awake() {
        getWindow().setCaptureEligible(false);
    }

    // Camera \\

    @Override
    public ViewCameraSubject getViewCameraSubject() {
        return materialViewerFrameSystem;
    }

    @Override
    public String getViewCameraShare() {
        return MaterialsSetting.VIEW_CAMERA_SHARE_MATERIAL;
    }

    @Override
    public ViewCameraStateStruct getViewCameraState() {
        return viewCameraSystem.getViewCameraState();
    }

    // Tools \\

    @Override
    public ToolCanvas getToolCanvas() {
        return ToolCanvas.MATERIAL_VIEWER;
    }

    // Properties \\

    @Override
    public PropertiesContent getPropertiesContent() {
        return PropertiesContent.ROWS;
    }

    @Override
    public int getRowRevision() {
        return materialsManager.getRevision() + materialsManager.getValueRevision();
    }

    @Override
    public String getRowTitle() {
        return MaterialsSetting.MATERIALS_PROPERTIES_TITLE;
    }

    @Override
    public void buildRows(ObjectArrayList<CharacterViewRowStruct> rows) {
        materialsManager.buildRows(rows);
    }

    @Override
    public CharacterViewTemplateStruct getRowTemplates() {
        return MaterialsSetting.MATERIALS_ROW_TEMPLATES;
    }

    @Override
    public void stepRow(String key, int steps) {
        materialsManager.stepRow(key, steps);
    }

    // File Menu \\

    @Override
    public FileMenuTableStruct getFileMenuTable() {
        return MaterialsSetting.FILE_MENU_MATERIALS;
    }
}
