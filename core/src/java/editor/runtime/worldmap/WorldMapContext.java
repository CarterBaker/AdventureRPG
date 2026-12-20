package editor.runtime.worldmap;

import editor.bootstrap.layerspipeline.layers.LayerNodeStruct;
import editor.bootstrap.layerspipeline.layers.LayersProvider;
import editor.bootstrap.tabpipeline.TabSetting;
import editor.runtime.EditorSetting;
import editor.runtime.globespace.GlobeSpaceRenderSystem;
import editor.runtime.input.EditorInputSystem;
import editor.runtime.layerssource.LayersSourceSystem;
import editor.runtime.placementicon.PlacementIconSystem;
import editor.runtime.viewcamera.ViewCameraProvider;
import editor.runtime.viewcamera.ViewCameraStateStruct;
import editor.runtime.viewcamera.ViewCameraSubject;
import editor.runtime.viewcamera.ViewCameraSystem;
import editor.runtime.viewcamera.ViewGizmoSystem;
import editor.runtime.worldmap.layer.WorldMapLayerSystem;
import editor.runtime.worldmap.menu.WorldMapMenuSystem;
import editor.runtime.worldmap.render.WorldMapRenderSystem;
import editor.runtime.worldmap.view.WorldMapViewSystem;
import engine.root.ContextPackage;
import it.unimi.dsi.fastutil.objects.ObjectArrayList;

public class WorldMapContext extends ContextPackage implements ViewCameraProvider, LayersProvider {

    /*
     * Editor tab showing the whole world from above, like a game's map. It
     * only views and draws: the engine's map streams from a few tiles for the
     * whole world down to single blocks as it zooms, generated on the fly from
     * the terrain, with the real chunks a preview has loaded drawn in once it
     * reaches them. With no preview open it shows the active world. Every
     * hand placement shows as an icon, and the Settlement Planner's design
     * is drawn where it would stand while it is carried over the World
     * Editor. An arrow
     * marks the character's position and facing, and the view follows it
     * until dragged; dragging the arrow itself moves the character to
     * wherever it is dropped. The shared day and night and weather, and the
     * arrow itself, are layers in the Layers tab, each shown or hidden by its
     * eye, and live world and biome edits sharpen into it as they land. A
     * globe world is shown on its globe, orbited and zoomed by the shared
     * view camera with its axis gizmo, standing in space among its stars,
     * sun and moon with its atmosphere about it, each a layer
     * (GlobeSpaceRenderSystem).
     */

    // Internal
    private EditorInputSystem editorInputSystem;
    private WorldMapLayerSystem worldMapLayerSystem;
    private WorldMapViewSystem worldMapViewSystem;
    private PlacementIconSystem placementIconSystem;
    private WorldMapRenderSystem worldMapRenderSystem;
    private WorldMapMenuSystem worldMapMenuSystem;

    // View Camera
    private ViewCameraSystem viewCameraSystem;

    // Internal \\

    @Override
    protected void create() {
        this.editorInputSystem = create(EditorInputSystem.class);
        this.worldMapLayerSystem = create(WorldMapLayerSystem.class);
        this.worldMapViewSystem = create(WorldMapViewSystem.class);
        this.placementIconSystem = create(PlacementIconSystem.class);
        create(GlobeSpaceRenderSystem.class);
        this.worldMapRenderSystem = create(WorldMapRenderSystem.class);
        this.worldMapMenuSystem = create(WorldMapMenuSystem.class);
        this.viewCameraSystem = create(ViewCameraSystem.class);
        create(ViewGizmoSystem.class);
        create(LayersSourceSystem.class);
    }

    @Override
    protected void awake() {
        getWindow().setCaptureEligible(false);
    }

    // View Camera \\

    // The globe the view orbits, shown only while the world is one
    @Override
    public ViewCameraSubject getViewCameraSubject() {
        return worldMapViewSystem;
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

    // Management \\

    public void toggleFollow() {
        worldMapViewSystem.toggleFollow();
    }

    // Layers \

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
