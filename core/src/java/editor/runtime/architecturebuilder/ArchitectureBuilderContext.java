package editor.runtime.architecturebuilder;

import editor.bootstrap.architecturebuilderpipeline.ArchitectureBuilderSetting;
import editor.bootstrap.architecturebuilderpipeline.architecturebuildermanager.ArchitectureBuilderManager;
import editor.bootstrap.architecturebuilderpipeline.architecturebuildermanager.ArchitectureBuilderMenuSystem;
import editor.bootstrap.architecturebuilderpipeline.architecturebuildermanager.ArchitectureBuilderViewSystem;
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
import editor.bootstrap.propertiespipeline.properties.PaletteRowSource;
import editor.bootstrap.propertiespipeline.properties.PropertiesProvider;
import editor.bootstrap.propertiespipeline.propertiesmanager.PropertiesSourceSystem;
import editor.bootstrap.propertiespipeline.util.PaletteContent;
import editor.bootstrap.propertiespipeline.util.PropertiesContent;
import editor.bootstrap.toolpipeline.tool.ViewCameraProvider;
import editor.bootstrap.toolpipeline.tool.ViewCameraStateStruct;
import editor.bootstrap.toolpipeline.tool.ViewCameraSubject;
import editor.bootstrap.toolpipeline.toolmanager.EditorInputSystem;
import editor.bootstrap.toolpipeline.toolmanager.ViewCameraSystem;
import editor.bootstrap.toolpipeline.toolmanager.ViewGizmoSystem;
import editor.runtime.EditorSetting;
import engine.root.ContextPackage;
import it.unimi.dsi.fastutil.objects.ObjectArrayList;

public class ArchitectureBuilderContext extends ContextPackage
        implements ViewCameraProvider, LayersProvider, PaletteRowSource, PropertiesProvider, FileMenuProvider {

    /*
     * Editor tab for building architectures, the style blueprints every
     * settlement's constructs are built in: the blocks each block slot is
     * laid with (Siding Wall, Roof Cover, Floor Boards...) and the furniture
     * each furnishing table stands as (Beds Parents, Beds Kids Bunk...). The
     * slots are its layers in the Layers tab, grouped as constructs name
     * them; the one picked is shown in the viewport, a block slot as a wall
     * of its block and a furniture slot as its piece, and a group or a kind
     * as every slot it holds side by side. The Palette tab lists every
     * architecture to work on, then what the slot picked may be filled with,
     * a row chosen filling it; the Properties tab holds the architecture's
     * whole entry, and the File menu makes, saves and reverts architectures.
     * All state lives in ArchitectureBuilderManager; this tab only shows it.
     */

    // Internal
    private ArchitectureBuilderManager architectureBuilderManager;
    private VoxelPreviewSystem voxelPreviewSystem;

    // View Camera
    private ViewCameraSystem viewCameraSystem;

    // Internal \\

    @Override
    protected void create() {

        create(EditorInputSystem.class);
        this.voxelPreviewSystem = create(VoxelPreviewSystem.class);
        create(ArchitectureBuilderViewSystem.class);
        this.viewCameraSystem = create(ViewCameraSystem.class);
        create(VoxelPreviewRenderSystem.class);
        create(ArchitectureBuilderMenuSystem.class);
        create(ViewGizmoSystem.class);
        create(PropertiesSourceSystem.class);
        create(LayersSourceSystem.class);
        create(FileMenuSourceSystem.class);
    }

    @Override
    protected void get() {
        this.architectureBuilderManager = get(ArchitectureBuilderManager.class);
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

    // Layers \\

    @Override
    public int getLayerRevision() {
        return architectureBuilderManager.getRevision();
    }

    @Override
    public String getLayerTitle() {
        return ArchitectureBuilderSetting.LAYER_TITLE;
    }

    @Override
    public void buildLayers(ObjectArrayList<LayerNodeStruct> roots) {
        architectureBuilderManager.buildLayers(roots);
    }

    @Override
    public void selectLayer(String layerKey) {
        architectureBuilderManager.selectLayer(layerKey);
    }

    @Override
    public void toggleLayerVisible(String layerKey) {
    }

    // Palette \\

    @Override
    public PaletteContent getPaletteContent() {
        return PaletteContent.ROWS;
    }

    @Override
    public int getPaletteRevision() {
        return architectureBuilderManager.getRevision();
    }

    @Override
    public void buildPaletteRows(ObjectArrayList<CharacterViewRowStruct> rows) {
        architectureBuilderManager.buildPaletteRows(rows);
    }

    @Override
    public CharacterViewTemplateStruct getPaletteTemplates() {
        return ArchitectureBuilderSetting.ROW_TEMPLATES;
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
        return ArchitectureBuilderSetting.FILE_MENU_ARCHITECTURES;
    }
}
