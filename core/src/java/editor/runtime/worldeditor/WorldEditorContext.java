package editor.runtime.worldeditor;

import editor.bootstrap.filemenupipeline.filemenu.FileMenuProvider;
import editor.bootstrap.filemenupipeline.filemenu.FileMenuTableStruct;
import editor.bootstrap.layerspipeline.layers.LayerNodeStruct;
import editor.bootstrap.layerspipeline.layers.LayersProvider;
import editor.bootstrap.propertiespipeline.properties.BiomePaletteSource;
import editor.bootstrap.propertiespipeline.properties.PaletteProvider;
import editor.bootstrap.propertiespipeline.properties.PropertiesProvider;
import editor.bootstrap.propertiespipeline.util.PaletteContent;
import editor.bootstrap.propertiespipeline.util.PropertiesContent;
import editor.bootstrap.tabpipeline.TabSetting;
import editor.bootstrap.toolpipeline.tool.ToolCanvasProvider;
import editor.bootstrap.toolpipeline.util.ToolCanvas;
import editor.bootstrap.worldeditorpipeline.worldbiome.WorldBiomeEntryStruct;
import editor.bootstrap.worldeditorpipeline.worldeditor.WorldEditorLayer;
import editor.bootstrap.worldeditorpipeline.worldeditormanager.WorldEditorManager;
import editor.runtime.EditorSetting;
import editor.runtime.filemenusource.FileMenuSourceSystem;
import editor.runtime.globespace.GlobeSpaceRenderSystem;
import editor.runtime.input.EditorInputSystem;
import editor.runtime.layerssource.LayersSourceSystem;
import editor.runtime.placementicon.PlacementIconSystem;
import editor.runtime.propertiessource.PropertiesSourceSystem;
import editor.runtime.toolcanvas.ToolCanvasSystem;
import editor.runtime.viewcamera.ViewCameraProvider;
import editor.runtime.viewcamera.ViewCameraStateStruct;
import editor.runtime.viewcamera.ViewCameraSubject;
import editor.runtime.viewcamera.ViewCameraSystem;
import editor.runtime.viewcamera.ViewGizmoSystem;
import editor.runtime.worldeditor.layer.WorldEditorLayerSystem;
import editor.runtime.worldeditor.menu.WorldEditorMenuSystem;
import editor.runtime.worldeditor.render.WorldEditorRenderSystem;
import editor.runtime.worldeditor.tool.WorldEditorToolSystem;
import editor.runtime.worldeditor.view.WorldEditorViewSystem;
import engine.root.ContextPackage;
import it.unimi.dsi.fastutil.objects.ObjectArrayList;

public class WorldEditorContext extends ContextPackage
        implements ToolCanvasProvider, WorldEditorLayerProvider, LayersProvider, PropertiesProvider, PaletteProvider,
        BiomePaletteSource, FileMenuProvider, ViewCameraProvider {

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
     * the Biomes layer is picked, its fields in the Properties tab; the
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
    private EditorInputSystem editorInputSystem;
    private WorldEditorLayerSystem worldEditorLayerSystem;
    private WorldEditorViewSystem worldEditorViewSystem;
    private WorldEditorToolSystem worldEditorToolSystem;
    private PlacementIconSystem placementIconSystem;
    private WorldEditorRenderSystem worldEditorRenderSystem;
    private WorldEditorMenuSystem worldEditorMenuSystem;
    private ToolCanvasSystem toolCanvasSystem;
    private PropertiesSourceSystem propertiesSourceSystem;
    private FileMenuSourceSystem fileMenuSourceSystem;
    private LayersSourceSystem layersSourceSystem;

    // View Camera
    private ViewCameraSystem viewCameraSystem;

    // Internal \\

    @Override
    protected void create() {
        this.editorInputSystem = create(EditorInputSystem.class);
        this.worldEditorLayerSystem = create(WorldEditorLayerSystem.class);
        this.worldEditorViewSystem = create(WorldEditorViewSystem.class);
        this.worldEditorToolSystem = create(WorldEditorToolSystem.class);
        this.placementIconSystem = create(PlacementIconSystem.class);
        create(GlobeSpaceRenderSystem.class);
        this.worldEditorRenderSystem = create(WorldEditorRenderSystem.class);
        this.worldEditorMenuSystem = create(WorldEditorMenuSystem.class);
        this.viewCameraSystem = create(ViewCameraSystem.class);
        create(ViewGizmoSystem.class);
        this.toolCanvasSystem = create(ToolCanvasSystem.class);
        this.propertiesSourceSystem = create(PropertiesSourceSystem.class);
        this.fileMenuSourceSystem = create(FileMenuSourceSystem.class);
        this.layersSourceSystem = create(LayersSourceSystem.class);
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

    // The tools of the layer picked, the placing mode's while the biomes place
    @Override
    public ToolCanvas getToolCanvas() {
        return worldEditorManager.getToolCanvas(worldEditorLayerSystem.getLayer());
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

    // The entry selected in the Hierarchy, the biome chosen in the Palette tab among them
    @Override
    public PropertiesContent getPropertiesContent() {
        return PropertiesContent.INFO;
    }

    // Palette \\

    // The layer picked names it: the biomes to paint, or nothing to pick from
    @Override
    public PaletteContent getPaletteContent() {
        return worldEditorLayerSystem.getLayer().getPaletteContent();
    }

    // The biomes the world paints with, the one chosen the brush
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

    // The globe the view orbits, shown only while the world is one
    @Override
    public ViewCameraSubject getViewCameraSubject() {
        return worldEditorViewSystem;
    }

    // Stacked with the World Editor or the World Map, it shares their view, globe or flat
    @Override
    public String getViewCameraShare() {
        return EditorSetting.VIEW_CAMERA_SHARE_WORLD;
    }

    @Override
    public ViewCameraStateStruct getViewCameraState() {
        return viewCameraSystem.getViewCameraState();
    }

    // File Menu \\

    @Override
    public FileMenuTableStruct getFileMenuTable() {
        return EditorSetting.FILE_MENU_WORLD;
    }
}
