package editor.runtime.worldmap;

import editor.bootstrap.layerspipeline.layers.LayerNodeStruct;
import editor.bootstrap.layerspipeline.layers.LayersProvider;
import editor.bootstrap.layerspipeline.layersmanager.LayersSourceSystem;
import editor.bootstrap.propertiespipeline.properties.PropertyRowProvider;
import editor.bootstrap.propertiespipeline.properties.PropertyRowSource;
import editor.bootstrap.propertiespipeline.propertiesmanager.PropertiesSourceSystem;
import editor.bootstrap.propertiespipeline.util.PropertiesContent;
import editor.bootstrap.tabpipeline.TabSetting;
import editor.bootstrap.toolpipeline.tool.ViewCameraProvider;
import editor.bootstrap.toolpipeline.tool.ViewCameraStateStruct;
import editor.bootstrap.toolpipeline.tool.ViewCameraSubject;
import editor.bootstrap.toolpipeline.toolmanager.EditorInputSystem;
import editor.bootstrap.toolpipeline.toolmanager.ViewCameraSystem;
import editor.bootstrap.toolpipeline.toolmanager.ViewGizmoSystem;
import editor.bootstrap.worldeditorpipeline.WorldEditorSetting;
import editor.bootstrap.worldeditorpipeline.worldeditormanager.GlobeSpaceRenderSystem;
import editor.bootstrap.worldeditorpipeline.worldeditormanager.PlacementIconSystem;
import editor.bootstrap.worldeditorpipeline.worldeditormanager.StarMapLabelSystem;
import editor.bootstrap.worldeditorpipeline.worldeditormanager.StarMapRenderSystem;
import editor.bootstrap.worldeditorpipeline.worldeditormanager.StarMapSystem;
import editor.bootstrap.worldeditorpipeline.worldeditormanager.WorldMapLayerSystem;
import editor.bootstrap.worldeditorpipeline.worldeditormanager.WorldMapMenuSystem;
import editor.bootstrap.worldeditorpipeline.worldeditormanager.WorldMapRenderSystem;
import editor.bootstrap.worldeditorpipeline.worldeditormanager.WorldMapRowSystem;
import editor.bootstrap.worldeditorpipeline.worldeditormanager.WorldMapViewSystem;
import engine.root.ContextPackage;
import it.unimi.dsi.fastutil.objects.ObjectArrayList;

public class WorldMapContext extends ContextPackage
        implements ViewCameraProvider, LayersProvider, PropertyRowProvider {

    /*
     * Editor tab showing the whole world from above, like a game's map. It
     * only views and draws: the engine's map streams from a few tiles for the
     * whole world down to single blocks as it zooms, generated on the fly from
     * the terrain, with the real chunks a preview has loaded drawn in once it
     * reaches them. While the game is played it shows the planet being played
     * on and follows the player, out to the star system in space or zoomed
     * out past the globe (StarMapSystem); otherwise the planet picked. Every
     * hand placement shows as an icon, and the Settlement Planner's design
     * is drawn where it would stand while it is carried over the World
     * Editor. An arrow
     * marks the character's position and facing, and the view follows it
     * until dragged, or as Follow Player in the Properties tab says; dragging the arrow itself moves the character to
     * wherever it is dropped. The shared day and night and weather, and the
     * arrow itself, are layers in the Layers tab, each shown or hidden by its
     * eye, and live world and biome edits sharpen into it as they land. A
     * globe world is shown on its globe, orbited and zoomed by the shared
     * view camera with its axis gizmo, standing in space among its stars,
     * sun and moon with its atmosphere about it, each a layer
     * (GlobeSpaceRenderSystem).
     */

    // Internal
    private WorldMapLayerSystem worldMapLayerSystem;
    private WorldMapViewSystem worldMapViewSystem;
    private WorldMapRowSystem worldMapRowSystem;

    // View Camera
    private ViewCameraSystem viewCameraSystem;

    // Internal \\

    @Override
    protected void create() {

        create(EditorInputSystem.class);
        this.worldMapLayerSystem = create(WorldMapLayerSystem.class);
        this.worldMapViewSystem = create(WorldMapViewSystem.class);
        create(StarMapSystem.class);
        create(PlacementIconSystem.class);
        create(GlobeSpaceRenderSystem.class);
        create(StarMapRenderSystem.class);
        create(WorldMapRenderSystem.class);
        create(WorldMapMenuSystem.class);
        create(StarMapLabelSystem.class);
        this.worldMapRowSystem = create(WorldMapRowSystem.class);
        this.viewCameraSystem = create(ViewCameraSystem.class);
        create(ViewGizmoSystem.class);
        create(LayersSourceSystem.class);
        create(PropertiesSourceSystem.class);
    }

    @Override
    protected void awake() {
        getWindow().setCaptureEligible(false);
    }

    // View Camera \\

    @Override
    public ViewCameraSubject getViewCameraSubject() {
        return worldMapViewSystem;
    }

    @Override
    public String getViewCameraShare() {
        return worldMapViewSystem.isAimed() ? "" : WorldEditorSetting.VIEW_CAMERA_SHARE_WORLD;
    }

    @Override
    public ViewCameraStateStruct getViewCameraState() {
        return viewCameraSystem.getViewCameraState();
    }

    // Properties \\

    @Override
    public PropertiesContent getPropertiesContent() {
        return PropertiesContent.ROWS;
    }

    @Override
    public PropertyRowSource getPropertyRows() {
        return worldMapRowSystem;
    }

    // Layers \\

    @Override
    public int getLayerRevision() {
        return worldMapLayerSystem.getRevision();
    }

    @Override
    public String getLayerTitle() {
        return TabSetting.TAB_TITLE_WORLD_MAP;
    }

    @Override
    public void buildLayers(ObjectArrayList<LayerNodeStruct> roots) {
        worldMapLayerSystem.buildLayers(roots);
    }

    @Override
    public void selectLayer(String layerKey) {
        worldMapLayerSystem.select(layerKey);
    }

    @Override
    public void toggleLayerVisible(String layerKey) {
        worldMapLayerSystem.toggleShown(layerKey);
    }
}
