package editor.runtime.worldeditor;

import editor.bootstrap.filemenupipeline.filemenu.FileMenuProvider;
import editor.bootstrap.filemenupipeline.filemenu.FileMenuTableStruct;
import editor.bootstrap.filemenupipeline.filemenumanager.FileMenuSourceSystem;
import editor.bootstrap.layerspipeline.layers.LayerNodeStruct;
import editor.bootstrap.layerspipeline.layers.LayersProvider;
import editor.bootstrap.layerspipeline.layersmanager.LayersSourceSystem;
import editor.bootstrap.propertiespipeline.properties.BiomePaletteSource;
import editor.bootstrap.propertiespipeline.properties.PaletteProvider;
import editor.bootstrap.propertiespipeline.properties.PropertyRowProvider;
import editor.bootstrap.propertiespipeline.properties.PropertyRowSource;
import editor.bootstrap.propertiespipeline.propertiesmanager.PropertiesSourceSystem;
import editor.bootstrap.propertiespipeline.util.PaletteContent;
import editor.bootstrap.propertiespipeline.util.PropertiesContent;
import editor.bootstrap.tabpipeline.TabSetting;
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
import editor.bootstrap.worldeditorpipeline.WorldEditorSetting;
import editor.bootstrap.worldeditorpipeline.worldbiome.WorldBiomeEntryStruct;
import editor.bootstrap.worldeditorpipeline.worldeditor.WorldEditorLayer;
import editor.bootstrap.worldeditorpipeline.worldeditor.WorldEditorLayerProvider;
import editor.bootstrap.worldeditorpipeline.worldeditormanager.GlobeSpaceRenderSystem;
import editor.bootstrap.worldeditorpipeline.worldeditormanager.PlacementIconSystem;
import editor.bootstrap.worldeditorpipeline.worldeditormanager.WorldEditorLayerSystem;
import editor.bootstrap.worldeditorpipeline.worldeditormanager.WorldEditorManager;
import editor.bootstrap.worldeditorpipeline.worldeditormanager.WorldEditorMenuSystem;
import editor.bootstrap.worldeditorpipeline.worldeditormanager.WorldEditorRenderSystem;
import editor.bootstrap.worldeditorpipeline.worldeditormanager.WorldEditorToolSystem;
import editor.bootstrap.worldeditorpipeline.worldeditormanager.WorldEditorViewSystem;
import engine.root.ContextPackage;
import it.unimi.dsi.fastutil.objects.ObjectArrayList;

public class WorldEditorContext extends ContextPackage
        implements ToolCanvasProvider, ToolActionProvider, WorldEditorLayerProvider, LayersProvider,
        PropertyRowProvider, PaletteProvider, BiomePaletteSource, FileMenuProvider, ViewCameraProvider {

    /*
     * Editor tab for the world's images, one image pixel per biome cell of
     * the world, worked as a stack of layers in the Layers tab: Biomes, the
     * biome canvas, which also places settlements, constructs and cameras,
     * and Heights over it, drawn as its black and white heightmap, where the
     * Brush builds the ground up, or wears it down while Ctrl is held, Smooth
     * evens it, Flatten levels it, Swirl twists it, Scatter roughens it and
     * Erase returns it to the ground as generated. Reads input, pans and zooms the view, turns the pointer into
     * image pixels for the tool chosen for the layer picked, draws every
     * layer shown with the brush or the design's footprint and an icon for
     * every hand placement, and shows the toolbar and status line, with every
     * player's marker when shown. A design dragged from the Settlement
     * Planner is stood where it is dropped. The tools, brushes and design are
     * chosen in their own tabs, the biome painted in the Palette tab while
     * the Biomes layer is picked, its fields in the Properties tab, or the
     * placement's while settlements, constructs or cameras are worked on; the
     * images, their history and
     * every live update live in the editor and engine. The tab is a tool
     * canvas for as long as it is open, working on the layer picked. A
     * globe world is shown on its globe, orbited and zoomed by the shared view
     * camera with its axis gizmo, and gains the Cube layer, the block grid's
     * cube inside the globe, picked and turned there, and the space layers,
     * its stars, sun, moon and atmosphere (GlobeSpaceRenderSystem).
     */

    // Internal
    private WorldEditorManager worldEditorManager;
    private WorldEditorLayerSystem worldEditorLayerSystem;
    private WorldEditorViewSystem worldEditorViewSystem;
    private WorldEditorToolSystem worldEditorToolSystem;

    // View Camera
    private ViewCameraSystem viewCameraSystem;

    // Internal \\

    @Override
    protected void create() {

        create(EditorInputSystem.class);
        this.worldEditorLayerSystem = create(WorldEditorLayerSystem.class);
        this.worldEditorViewSystem = create(WorldEditorViewSystem.class);
        this.worldEditorToolSystem = create(WorldEditorToolSystem.class);
        create(PlacementIconSystem.class);
        create(GlobeSpaceRenderSystem.class);
        create(WorldEditorRenderSystem.class);
        create(WorldEditorMenuSystem.class);
        this.viewCameraSystem = create(ViewCameraSystem.class);
        create(ViewGizmoSystem.class);
        create(ToolCanvasSystem.class);
        create(PropertiesSourceSystem.class);
        create(FileMenuSourceSystem.class);
        create(LayersSourceSystem.class);
    }

    @Override
    protected void get() {
        this.worldEditorManager = get(WorldEditorManager.class);
    }

    @Override
    protected void awake() {
        getWindow().setCaptureEligible(false);
    }

    // Management \\

    public void dropDesign() {
        worldEditorToolSystem.drop();
    }

    // Tools \\

    @Override
    public ToolCanvas getToolCanvas() {
        return worldEditorManager.getToolCanvas(worldEditorLayerSystem.getLayer());
    }

    @Override
    public void runToolAction(String actionKey) {
        worldEditorManager.runPlacementAction(actionKey, getWindow());
    }

    // Layers \\

    @Override
    public WorldEditorLayer getWorldEditorLayer() {
        return worldEditorLayerSystem.getLayer();
    }

    @Override
    public int getLayerRevision() {
        return worldEditorLayerSystem.getRevision();
    }

    @Override
    public String getLayerTitle() {
        return TabSetting.TAB_TITLE_WORLD_EDITOR;
    }

    @Override
    public void buildLayers(ObjectArrayList<LayerNodeStruct> roots) {
        worldEditorLayerSystem.buildLayers(roots);
    }

    @Override
    public void selectLayer(String layerKey) {
        worldEditorLayerSystem.select(layerKey);
    }

    @Override
    public void toggleLayerVisible(String layerKey) {
        worldEditorLayerSystem.toggleShown(layerKey);
    }

    // Properties \\

    @Override
    public PropertiesContent getPropertiesContent() {
        return worldEditorManager.isPainting(worldEditorLayerSystem.getLayer())
                ? PropertiesContent.INFO
                : PropertiesContent.ROWS;
    }

    @Override
    public PropertyRowSource getPropertyRows() {
        return worldEditorManager.getPlacementRows();
    }

    // Palette \\

    @Override
    public PaletteContent getPaletteContent() {
        return worldEditorLayerSystem.getLayer().getPaletteContent();
    }

    @Override
    public ObjectArrayList<WorldBiomeEntryStruct> getBiomePalette() {
        return worldEditorManager.getPalette();
    }

    @Override
    public int getBiomePaletteRevision() {
        return worldEditorManager.getPaletteRevision();
    }

    @Override
    public String getChosenBiomeName() {
        return worldEditorManager.getSelectedBiomeName();
    }

    @Override
    public void chooseBiome(String biomeName) {
        worldEditorManager.selectBiome(biomeName);
    }

    @Override
    public void showChosenBiome() {
        worldEditorManager.showChosenBiome();
    }

    // View Camera \\

    @Override
    public ViewCameraSubject getViewCameraSubject() {
        return worldEditorViewSystem;
    }

    @Override
    public String getViewCameraShare() {
        return WorldEditorSetting.VIEW_CAMERA_SHARE_WORLD;
    }

    @Override
    public ViewCameraStateStruct getViewCameraState() {
        return viewCameraSystem.getViewCameraState();
    }

    // File Menu \\

    @Override
    public FileMenuTableStruct getFileMenuTable() {
        return WorldEditorSetting.FILE_MENU_WORLD;
    }
}
