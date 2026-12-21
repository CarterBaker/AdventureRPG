package editor.runtime.stylebuilder;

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
import editor.bootstrap.materialspipeline.materials.MaterialDropProvider;
import editor.bootstrap.propertiespipeline.properties.PaletteRowSource;
import editor.bootstrap.propertiespipeline.properties.PropertiesProvider;
import editor.bootstrap.propertiespipeline.propertiesmanager.PropertiesSourceSystem;
import editor.bootstrap.propertiespipeline.util.PaletteContent;
import editor.bootstrap.propertiespipeline.util.PropertiesContent;
import editor.bootstrap.stylebuilderpipeline.StyleBuilderSetting;
import editor.bootstrap.stylebuilderpipeline.stylebuildermanager.StyleBuilderManager;
import editor.bootstrap.stylebuilderpipeline.stylebuildermanager.StyleBuilderMenuSystem;
import editor.bootstrap.stylebuilderpipeline.stylebuildermanager.StyleBuilderViewSystem;
import editor.bootstrap.toolpipeline.tool.ViewCameraProvider;
import editor.bootstrap.toolpipeline.tool.ViewCameraStateStruct;
import editor.bootstrap.toolpipeline.tool.ViewCameraSubject;
import editor.bootstrap.toolpipeline.toolmanager.EditorInputSystem;
import editor.bootstrap.toolpipeline.toolmanager.ViewCameraSystem;
import editor.bootstrap.toolpipeline.toolmanager.ViewGizmoSystem;
import editor.runtime.EditorSetting;
import engine.root.ContextPackage;
import it.unimi.dsi.fastutil.objects.ObjectArrayList;

public class StyleBuilderContext extends ContextPackage
        implements ViewCameraProvider, LayersProvider, PaletteRowSource, PropertiesProvider, FileMenuProvider,
        MaterialDropProvider {

    /*
     * Editor tab for building ship styles, the material every piece of a ship
     * is painted with. The style's slots are its layers in the Layers tab,
     * the hull's four bands under the Hull from the keel up, then the decks,
     * walls, rails, roofs, spars, sails, flag, rigging, glass and iron, each
     * labelled with what paints it; the viewport shows every slot as a cube of
     * its material, the one picked standing taller. A material carried out of
     * the Materials tab and let go over the tab paints the slot picked; the
     * Palette tab lists every style to work on, then the slot picked's choice
     * to be left as built; the Properties tab holds the style's whole entry,
     * and the File menu makes, saves and reverts styles. All state lives in
     * StyleBuilderManager; this tab only shows it.
     */

    // Internal
    private StyleBuilderManager styleBuilderManager;
    private VoxelPreviewSystem voxelPreviewSystem;

    // View Camera
    private ViewCameraSystem viewCameraSystem;

    // Internal \\

    @Override
    protected void create() {

        create(EditorInputSystem.class);
        this.voxelPreviewSystem = create(VoxelPreviewSystem.class);
        create(StyleBuilderViewSystem.class);
        this.viewCameraSystem = create(ViewCameraSystem.class);
        create(VoxelPreviewRenderSystem.class);
        create(StyleBuilderMenuSystem.class);
        create(ViewGizmoSystem.class);
        create(PropertiesSourceSystem.class);
        create(LayersSourceSystem.class);
        create(FileMenuSourceSystem.class);
    }

    @Override
    protected void get() {
        this.styleBuilderManager = get(StyleBuilderManager.class);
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
        return styleBuilderManager.getRevision();
    }

    @Override
    public String getLayerTitle() {
        return StyleBuilderSetting.LAYER_TITLE;
    }

    @Override
    public void buildLayers(ObjectArrayList<LayerNodeStruct> roots) {
        styleBuilderManager.buildLayers(roots);
    }

    @Override
    public void selectLayer(String layerKey) {
        styleBuilderManager.selectLayer(layerKey);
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
        return styleBuilderManager.getRevision();
    }

    @Override
    public void buildPaletteRows(ObjectArrayList<CharacterViewRowStruct> rows) {
        styleBuilderManager.buildPaletteRows(rows);
    }

    @Override
    public CharacterViewTemplateStruct getPaletteTemplates() {
        return StyleBuilderSetting.ROW_TEMPLATES;
    }

    @Override
    public void stepPaletteRow(String key, int steps) {
    }

    // Properties \\

    @Override
    public PropertiesContent getPropertiesContent() {
        return PropertiesContent.INFO;
    }

    // Drop \\

    @Override
    public boolean dropMaterial(String materialName) {
        return styleBuilderManager.dropMaterial(materialName);
    }

    // File Menu \\

    @Override
    public FileMenuTableStruct getFileMenuTable() {
        return StyleBuilderSetting.FILE_MENU_SHIP_STYLES;
    }
}
