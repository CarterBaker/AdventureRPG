package editor.runtime.imageeditor;

import application.kernel.windowpipeline.window.WindowInstance;
import editor.bootstrap.charactereditorpipeline.charactereditor.CharacterViewRowSource;
import editor.bootstrap.charactereditorpipeline.charactereditor.CharacterViewRowStruct;
import editor.bootstrap.charactereditorpipeline.charactereditor.CharacterViewTemplateStruct;
import editor.bootstrap.charactereditorpipeline.charactereditormanager.UVEditorViewSystem;
import editor.bootstrap.editormenupipeline.editormenueventsmanager.menus.ImageEditorBranch;
import editor.bootstrap.filemenupipeline.filemenu.FileMenuProvider;
import editor.bootstrap.filemenupipeline.filemenu.FileMenuTableStruct;
import editor.bootstrap.filemenupipeline.filemenumanager.FileMenuSourceSystem;
import editor.bootstrap.imageeditorpipeline.ImageEditorSetting;
import editor.bootstrap.imageeditorpipeline.imageeditormanager.ImageEditorManager;
import editor.bootstrap.imageeditorpipeline.imageeditormanager.ImageEditorRenderSystem;
import editor.bootstrap.imageeditorpipeline.imageeditormanager.ImageEditorToolSystem;
import editor.bootstrap.layerspipeline.layers.LayerEdit;
import editor.bootstrap.layerspipeline.layers.LayerEditProvider;
import editor.bootstrap.layerspipeline.layers.LayerNodeStruct;
import editor.bootstrap.layerspipeline.layers.LayersProvider;
import editor.bootstrap.layerspipeline.layersmanager.LayersSourceSystem;
import editor.bootstrap.propertiespipeline.properties.PaletteRowSource;
import editor.bootstrap.propertiespipeline.properties.PropertiesProvider;
import editor.bootstrap.propertiespipeline.propertiesmanager.PropertiesSourceSystem;
import editor.bootstrap.propertiespipeline.util.PaletteContent;
import editor.bootstrap.propertiespipeline.util.PropertiesContent;
import editor.bootstrap.tabpipeline.TabSetting;
import editor.bootstrap.toolpipeline.tool.ToolCanvasProvider;
import editor.bootstrap.toolpipeline.toolmanager.EditorInputSystem;
import editor.bootstrap.toolpipeline.toolmanager.ToolCanvasSystem;
import editor.bootstrap.toolpipeline.util.ToolCanvas;
import engine.root.ContextPackage;
import it.unimi.dsi.fastutil.objects.ObjectArrayList;

public class ImageEditorContext extends ContextPackage
        implements ToolCanvasProvider, LayersProvider, LayerEditProvider, PropertiesProvider, PaletteRowSource,
        CharacterViewRowSource, FileMenuProvider {

    /*
     * The Image Editor, under Textures, worked the way a painting tool such
     * as Krita is: File, New names an image and sets its size and
     * background; its layers are listed in the Layers tab, added, deleted,
     * reordered and renamed by the tab's own icons, the one picked painted
     * with the Tools tab's tools, the Brushes tab's brush and the Palette's
     * colour; its maps are listed in the Palette tab, each a special
     * layer the Layers tab never shows, made by Generate from the map's own
     * settings and erased by Clear, the map picked shown and painted here in
     * place of the layers; the Properties tab steps through the images and
     * names and fades the layer picked; the File and Edit menus save, copy,
     * revert, delete, undo and redo. The view pans and zooms as the UV
     * Editor's does. All state lives in ImageEditorManager; this tab reads
     * input, keeps its view and draws.
     */

    // Internal
    private ImageEditorManager imageEditorManager;
    private ImageEditorBranch imageEditorBranch;

    // Internal \\

    @Override
    protected void create() {

        create(EditorInputSystem.class);
        create(UVEditorViewSystem.class);
        create(ImageEditorToolSystem.class);
        create(ImageEditorRenderSystem.class);
        create(ToolCanvasSystem.class);
        create(PropertiesSourceSystem.class);
        create(FileMenuSourceSystem.class);
        create(LayersSourceSystem.class);
    }

    @Override
    protected void get() {

        this.imageEditorManager = get(ImageEditorManager.class);
        this.imageEditorBranch = get(ImageEditorBranch.class);
    }

    @Override
    protected void awake() {
        getWindow().setCaptureEligible(false);
    }

    // Tools \\

    @Override
    public ToolCanvas getToolCanvas() {
        return ToolCanvas.IMAGE_EDITOR;
    }

    // Layers \\

    @Override
    public int getLayerRevision() {
        return imageEditorManager.getRevision();
    }

    @Override
    public String getLayerTitle() {
        return TabSetting.TAB_TITLE_IMAGE_EDITOR;
    }

    @Override
    public void buildLayers(ObjectArrayList<LayerNodeStruct> roots) {
        imageEditorManager.buildLayers(roots);
    }

    @Override
    public void selectLayer(String layerKey) {
        imageEditorManager.selectLayer(layerKey);
    }

    @Override
    public void toggleLayerVisible(String layerKey) {
        imageEditorManager.toggleLayerVisible(layerKey);
    }

    @Override
    public boolean takesLayerEdit(LayerEdit edit) {
        return true;
    }

    @Override
    public void editLayers(LayerEdit edit, WindowInstance windowInstance) {
        imageEditorBranch.editLayers(edit, windowInstance);
    }

    // Properties \\

    @Override
    public PropertiesContent getPropertiesContent() {
        return PropertiesContent.ROWS;
    }

    @Override
    public int getRowRevision() {
        return imageEditorManager.getRevision();
    }

    @Override
    public String getRowTitle() {
        return TabSetting.TAB_TITLE_IMAGE_EDITOR;
    }

    @Override
    public void buildRows(ObjectArrayList<CharacterViewRowStruct> rows) {
        imageEditorManager.buildPropertyRows(rows);
    }

    @Override
    public CharacterViewTemplateStruct getRowTemplates() {
        return ImageEditorSetting.IMAGE_EDITOR_ROW_TEMPLATES;
    }

    @Override
    public void stepRow(String key, int steps) {
        imageEditorManager.step(key, steps);
    }

    // Palette \\

    @Override
    public PaletteContent getPaletteContent() {
        return PaletteContent.IMAGE;
    }

    @Override
    public int getPaletteRevision() {
        return imageEditorManager.getRevision();
    }

    @Override
    public void buildPaletteRows(ObjectArrayList<CharacterViewRowStruct> rows) {
        imageEditorManager.buildMapRows(rows);
    }

    @Override
    public CharacterViewTemplateStruct getPaletteTemplates() {
        return ImageEditorSetting.IMAGE_EDITOR_ROW_TEMPLATES;
    }

    @Override
    public void stepPaletteRow(String key, int steps) {
        imageEditorManager.step(key, steps);
    }

    // File Menu \\

    @Override
    public FileMenuTableStruct getFileMenuTable() {
        return ImageEditorSetting.FILE_MENU_IMAGE_EDITOR;
    }
}
