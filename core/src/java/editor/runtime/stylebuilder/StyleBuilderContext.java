package editor.runtime.stylebuilder;

import editor.bootstrap.filemenupipeline.filemenu.FileMenuProvider;
import editor.bootstrap.filemenupipeline.filemenu.FileMenuTableStruct;
import editor.bootstrap.layerspipeline.layers.LayerNodeStruct;
import editor.bootstrap.layerspipeline.layers.LayersProvider;
import editor.bootstrap.materialspipeline.materials.MaterialDropProvider;
import editor.bootstrap.propertiespipeline.properties.PaletteRowSource;
import editor.bootstrap.propertiespipeline.properties.PropertiesProvider;
import editor.bootstrap.propertiespipeline.util.PaletteContent;
import editor.bootstrap.propertiespipeline.util.PropertiesContent;
import editor.bootstrap.stylebuilderpipeline.stylebuildermanager.StyleBuilderManager;
import editor.runtime.EditorSetting;
import editor.runtime.characterview.panel.CharacterViewRowStruct;
import editor.runtime.characterview.panel.CharacterViewTemplateStruct;
import editor.runtime.filemenusource.FileMenuSourceSystem;
import editor.runtime.input.EditorInputSystem;
import editor.runtime.layerssource.LayersSourceSystem;
import editor.runtime.propertiessource.PropertiesSourceSystem;
import editor.runtime.stylebuilder.menu.StyleBuilderMenuSystem;
import editor.runtime.stylebuilder.view.StyleBuilderViewSystem;
import editor.runtime.viewcamera.ViewCameraProvider;
import editor.runtime.viewcamera.ViewCameraStateStruct;
import editor.runtime.viewcamera.ViewCameraSubject;
import editor.runtime.viewcamera.ViewCameraSystem;
import editor.runtime.viewcamera.ViewGizmoSystem;
import editor.runtime.voxelpreview.VoxelPreviewRenderSystem;
import editor.runtime.voxelpreview.VoxelPreviewSystem;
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
    private EditorInputSystem editorInputSystem;
    private VoxelPreviewSystem voxelPreviewSystem;
    private StyleBuilderViewSystem styleBuilderViewSystem;
    private StyleBuilderMenuSystem styleBuilderMenuSystem;
    private PropertiesSourceSystem propertiesSourceSystem;
    private LayersSourceSystem layersSourceSystem;
    private FileMenuSourceSystem fileMenuSourceSystem;

    // View Camera
    private ViewCameraSystem viewCameraSystem;

    // Internal \\

    @Override
    protected void create() {
        this.editorInputSystem = create(EditorInputSystem.class);
        this.voxelPreviewSystem = create(VoxelPreviewSystem.class);
        this.styleBuilderViewSystem = create(StyleBuilderViewSystem.class);
        this.viewCameraSystem = create(ViewCameraSystem.class);
        create(VoxelPreviewRenderSystem.class);
        this.styleBuilderMenuSystem = create(StyleBuilderMenuSystem.class);
        create(ViewGizmoSystem.class);
        this.propertiesSourceSystem = create(PropertiesSourceSystem.class);
        this.layersSourceSystem = create(LayersSourceSystem.class);
        this.fileMenuSourceSystem = create(FileMenuSourceSystem.class);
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

    // Stacked with the other voxel previews, it shares their view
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

    // No slot can be hidden
    @Override
    public void toggleLayerVisible(String layerKey) {
    }

    // A style's slots are fixed, so the stack takes no new layers
    @Override
    public String getAddLayerKey() {
        return "";
    }

    @Override
    public String getRemoveLayerKey() {
        return "";
    }

    // Palette \\

    // Every style, then the slot picked left as built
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

    // The palette holds no numbers to step
    @Override
    public void stepPaletteRow(String key, int steps) {
    }

    // Properties \\

    // The style's whole entry, selected in the Hierarchy, shown in the Properties tab for editing
    @Override
    public PropertiesContent getPropertiesContent() {
        return PropertiesContent.INFO;
    }

    // Drop \\

    // A material from the Materials tab paints the slot picked
    @Override
    public boolean dropMaterial(String materialName) {
        return styleBuilderManager.dropMaterial(materialName);
    }

    // File Menu \\

    @Override
    public FileMenuTableStruct getFileMenuTable() {
        return EditorSetting.FILE_MENU_SHIP_STYLES;
    }
}
