package editor.bootstrap.worldeditorpipeline.worldeditormanager;

import application.bootstrap.calendarpipeline.clockmanager.ClockManager;
import application.bootstrap.geometrypipeline.mesh.MeshHandle;
import application.bootstrap.geometrypipeline.meshmanager.MeshManager;
import application.bootstrap.geometrypipeline.model.ModelInstance;
import application.bootstrap.geometrypipeline.modelmanager.ModelManager;
import application.bootstrap.mappipeline.map.MapDrawStruct;
import application.bootstrap.mappipeline.map.MapViewStruct;
import application.bootstrap.mappipeline.mapmanager.MapManager;
import application.bootstrap.renderpipeline.RenderSetting;
import application.bootstrap.renderpipeline.fbo.FBOInstance;
import application.bootstrap.renderpipeline.fbomanager.FBOManager;
import application.bootstrap.renderpipeline.rendermanager.FBORenderSystem;
import application.bootstrap.renderpipeline.rendermanager.RenderManager;
import application.bootstrap.shaderpipeline.material.MaterialInstance;
import application.bootstrap.shaderpipeline.materialmanager.MaterialManager;
import application.bootstrap.weatherpipeline.cloudmanager.CloudManager;
import application.bootstrap.worldpipeline.util.GlobeUtility;
import application.bootstrap.worldpipeline.util.WorldWrapUtility;
import application.bootstrap.worldpipeline.world.GlobeViewStruct;
import application.bootstrap.worldpipeline.world.WorldHandle;
import application.bootstrap.worldpipeline.world.WorldPlacementStruct;
import application.bootstrap.worldpipeline.worldmanager.WorldManager;
import application.kernel.windowpipeline.window.WindowInstance;
import editor.bootstrap.worldeditorpipeline.WorldEditorSetting;
import editor.bootstrap.worldeditorpipeline.worldeditor.WorldMapLayer;
import editor.runtime.EditorSetting;
import engine.root.EngineSetting;
import engine.root.SystemPackage;
import engine.util.mathematics.matrices.Matrix3Double;
import engine.util.mathematics.vectors.Vector2;
import engine.util.mathematics.vectors.Vector3;
import engine.util.mathematics.vectors.Vector3Double;
import engine.util.mathematics.vectors.Vector4;
import it.unimi.dsi.fastutil.objects.ObjectArrayList;

public class WorldMapRenderSystem extends SystemPackage {

    /*
     * Draws the world map into this window's scene target: one quad per draw the engine's map resolved for this view
     * this frame, each showing its part of a map tile texture, then an icon for every hand placement of the world
     * through PlacementIconSystem, then the arrow marking the character, at the copy of its position nearest the view's
     * centre and turned to its facing, or under the pointer while it is being dragged. Each tile carries the world
     * region it covers and the shared overlay textures, so its shader can shade day and night and weather over it when
     * the view shows them. Tile quads are pooled with their own materials and grow only to the most tiles a frame has
     * needed. On a globe each tile is a quad over the window rectangle it shows in, whose shader casts the view's rays
     * at the ball and keeps only what lands on the tile's square of its block face, darkening it by the sun's own
     * direction from that planet, coloring its land by the kingdom that holds it and laying its weather over it, the
     * clouds drifting with the weather's own flow; icons and the arrow stand where the ball shows their place, hidden
     * on its far side. Zoomed out to the star system, StarMapRenderSystem draws it in place of the world and the arrow
     * stands where the player is among the planets, or over the one they are on.
     */

    // Internal
    private MeshManager meshManager;
    private ModelManager modelManager;
    private MaterialManager materialManager;
    private RenderManager renderManager;
    private FBOManager fboManager;
    private FBORenderSystem fboRenderSystem;
    private MapManager mapManager;
    private ClockManager clockManager;
    private CloudManager cloudManager;
    private WorldManager worldManager;
    private WorldMapViewSystem worldMapViewSystem;
    private PlacementIconSystem placementIconSystem;
    private WorldMapLayerSystem worldMapLayerSystem;
    private GlobeSpaceRenderSystem globeSpaceRenderSystem;
    private StarMapSystem starMapSystem;
    private StarMapRenderSystem starMapRenderSystem;

    // Render Target
    private FBOInstance fboInstance;

    // Models
    private MeshHandle meshHandle;
    private int tileMaterialID;
    private ObjectArrayList<ModelInstance> tileModels;
    private int globeTileMaterialID;
    private ObjectArrayList<ModelInstance> globeTileModels;
    private ModelInstance modelInstance;

    // Tiles
    private Vector4 viewRect;
    private Vector4 uvRect;
    private Vector4 worldRect;

    // Overlays
    private Vector2 weatherTurn;
    private Vector3 sunDirection;
    private float showDayNight;
    private float showWeather;

    // Marker
    private Vector2 markerCenter;
    private Vector2 markerDirection;
    private Vector2 markerScale;

    // Globe
    private Vector4 faceRect;
    private Vector3 cubeAxisX;
    private Vector3 cubeAxisY;
    private Vector3 cubeAxisZ;
    private Vector3Double globeDirection;

    // Internal \\

    @Override
    protected void create() {

        // Globe
        this.faceRect = new Vector4();
        this.cubeAxisX = new Vector3();
        this.cubeAxisY = new Vector3();
        this.cubeAxisZ = new Vector3();
        this.globeDirection = new Vector3Double();

        // Models
        this.tileModels = new ObjectArrayList<>();
        this.globeTileModels = new ObjectArrayList<>();

        // Tiles
        this.viewRect = new Vector4();
        this.uvRect = new Vector4();
        this.worldRect = new Vector4();

        // Overlays
        this.weatherTurn = new Vector2();
        this.sunDirection = new Vector3();

        // Marker
        this.markerCenter = new Vector2();
        this.markerDirection = new Vector2();
        this.markerScale = new Vector2();
    }

    @Override
    protected void get() {

        this.meshManager = get(MeshManager.class);
        this.modelManager = get(ModelManager.class);
        this.materialManager = get(MaterialManager.class);
        this.renderManager = get(RenderManager.class);
        this.fboManager = get(FBOManager.class);
        this.fboRenderSystem = get(FBORenderSystem.class);
        this.mapManager = get(MapManager.class);
        this.clockManager = get(ClockManager.class);
        this.cloudManager = get(CloudManager.class);
        this.worldManager = get(WorldManager.class);
        this.worldMapViewSystem = get(WorldMapViewSystem.class);
        this.placementIconSystem = get(PlacementIconSystem.class);
        this.worldMapLayerSystem = get(WorldMapLayerSystem.class);
        this.globeSpaceRenderSystem = get(GlobeSpaceRenderSystem.class);
        this.starMapSystem = get(StarMapSystem.class);
        this.starMapRenderSystem = get(StarMapRenderSystem.class);
    }

    @Override
    protected void awake() {

        this.fboInstance = fboManager.cloneFbo(EditorSetting.FBO_EDITOR_SCENE, context.getWindow());
        this.meshHandle = meshManager.getMeshHandleFromMeshName(WorldEditorSetting.WORLD_MAP_MESH_QUAD);
        this.tileMaterialID = materialManager.getMaterialIDFromMaterialName(WorldEditorSetting.WORLD_MAP_MATERIAL_TILE);
        this.globeTileMaterialID = materialManager.getMaterialIDFromMaterialName(
                WorldEditorSetting.WORLD_MAP_MATERIAL_GLOBE_TILE);
        this.modelInstance = modelManager.createModel(
                meshHandle,
                materialManager.cloneMaterial(WorldEditorSetting.WORLD_MAP_MATERIAL_MARKER));
    }

    // Update \\

    @Override
    protected void update() {

        WindowInstance windowInstance = context.getWindow();

        if (worldMapViewSystem.hasWorld() && windowInstance.getWidth() > 0 && windowInstance.getHeight() > 0) {

            if (starMapSystem.isShown())
                renderStarMap(windowInstance);
            else
                renderWorld(windowInstance);

            renderMarker(windowInstance);
        }

        fboRenderSystem.pushFbo(fboInstance, RenderSetting.LAYER_WORLD, windowInstance);
    }

    private void renderStarMap(WindowInstance windowInstance) {
        starMapRenderSystem.render(
                windowInstance,
                fboInstance,
                WorldEditorSetting.WORLD_MAP_DEPTH_TILES,
                worldMapViewSystem.getMapView().getGlobeView(),
                worldMapLayerSystem.isShown(WorldMapLayer.STARS),
                worldMapLayerSystem.isShown(WorldMapLayer.SUN));
    }

    private void renderWorld(WindowInstance windowInstance) {

        resolveOverlays();

        if (worldMapViewSystem.isShown())
            renderGlobeTiles(windowInstance);
        else
            renderTiles(windowInstance);

        renderPlacementIcons(windowInstance);
    }

    // Tiles \\

    private void renderTiles(WindowInstance windowInstance) {

        MapViewStruct mapViewStruct = worldMapViewSystem.getMapView();
        float width = windowInstance.getWidth();
        float height = windowInstance.getHeight();

        for (int i = 0; i < mapViewStruct.getDrawCount(); i++) {

            MapDrawStruct mapDrawStruct = mapViewStruct.getDraw(i);
            ModelInstance modelInstance = acquireTileModel(i);
            MaterialInstance materialInstance = modelInstance.getMaterial();

            viewRect.set(
                    mapDrawStruct.getLeft() / width * EngineSetting.CLIP_SPACE_SPAN - 1f,
                    mapDrawStruct.getBottom() / height * EngineSetting.CLIP_SPACE_SPAN - 1f,
                    mapDrawStruct.getRight() / width * EngineSetting.CLIP_SPACE_SPAN - 1f,
                    mapDrawStruct.getTop() / height * EngineSetting.CLIP_SPACE_SPAN - 1f);
            uvRect.set(mapDrawStruct.getU0(), mapDrawStruct.getV0(), mapDrawStruct.getU1(), mapDrawStruct.getV1());
            worldRect.set(
                    mapDrawStruct.getWorldU0(), mapDrawStruct.getWorldV0(), mapDrawStruct.getWorldU1(),
                    mapDrawStruct.getWorldV1());

            materialInstance.setUniform(WorldEditorSetting.WORLD_MAP_UNIFORM_VIEW_RECT, viewRect);
            materialInstance.setUniform(WorldEditorSetting.WORLD_MAP_UNIFORM_UV_RECT, uvRect);
            materialInstance.setUniform(WorldEditorSetting.WORLD_MAP_UNIFORM_TILE_TEXTURE, mapDrawStruct.getTexture());
            materialInstance.setUniform(WorldEditorSetting.WORLD_MAP_UNIFORM_WORLD_RECT, worldRect);
            materialInstance.setUniform(
                    WorldEditorSetting.WORLD_MAP_UNIFORM_DAYLIGHT_TEXTURE, mapManager.getDaylightTexture());
            applyOverlays(materialInstance);

            renderManager.pushRenderCall(
                    modelInstance, fboInstance, WorldEditorSetting.WORLD_MAP_DEPTH_TILES, windowInstance);
        }
    }

    // Overlays \\

    private void resolveOverlays() {

        MapViewStruct mapViewStruct = worldMapViewSystem.getMapView();

        this.showDayNight = mapViewStruct.isShowingDayNight() && mapManager.hasDaylight() ? 1f : 0f;
        this.showWeather = mapViewStruct.isShowingWeather() && mapManager.hasWeather() ? 1f : 0f;

        if (showWeather > 0f)
            mapManager.resolveWeatherTurn(weatherTurn);

        if (showDayNight > 0f && worldMapViewSystem.isShown())
            clockManager.resolveGlobeSunDirection(worldMapViewSystem.getWorldHandle(), sunDirection);
    }

    private void applyOverlays(MaterialInstance materialInstance) {

        materialInstance.setUniform(WorldEditorSetting.WORLD_MAP_UNIFORM_SHOW_DAY_NIGHT, showDayNight);
        materialInstance.setUniform(WorldEditorSetting.WORLD_MAP_UNIFORM_SHOW_WEATHER, showWeather);

        if (showWeather > 0f) {
            materialInstance.setUniform(
                    WorldEditorSetting.WORLD_MAP_UNIFORM_WEATHER_TEXTURE, mapManager.getWeatherTexture());
            materialInstance.setUniform(
                    WorldEditorSetting.WORLD_MAP_UNIFORM_WEATHER_TABLE, mapManager.getWeatherTableTexture());
            materialInstance.setUniform(
                    WorldEditorSetting.WORLD_MAP_UNIFORM_CLOUD_NOISE, cloudManager.getCloudNoiseTexture());
            materialInstance.setUniform(WorldEditorSetting.WORLD_MAP_UNIFORM_WEATHER_TURN, weatherTurn);
        }
    }

    private ModelInstance acquireTileModel(int index) {
        return acquireModel(tileModels, tileMaterialID, index);
    }

    private ModelInstance acquireModel(ObjectArrayList<ModelInstance> models, int materialID, int index) {

        if (index < models.size())
            return models.get(index);

        ModelInstance modelInstance = modelManager.createModel(meshHandle, materialManager.cloneMaterial(materialID));

        models.add(modelInstance);

        return modelInstance;
    }

    // Globe \\

    private void renderGlobeTiles(WindowInstance windowInstance) {

        MapViewStruct mapViewStruct = worldMapViewSystem.getMapView();
        GlobeViewStruct globeViewStruct = mapViewStruct.getGlobeView();
        Matrix3Double globeFromCube = worldMapViewSystem.getWorldHandle().getGlobeFromCube();
        float width = windowInstance.getWidth();
        float height = windowInstance.getHeight();

        cubeAxisX.set((float) globeFromCube.getM00(), (float) globeFromCube.getM10(), (float) globeFromCube.getM20());
        cubeAxisY.set((float) globeFromCube.getM01(), (float) globeFromCube.getM11(), (float) globeFromCube.getM21());
        cubeAxisZ.set((float) globeFromCube.getM02(), (float) globeFromCube.getM12(), (float) globeFromCube.getM22());

        for (int i = 0; i < mapViewStruct.getDrawCount(); i++) {

            MapDrawStruct mapDrawStruct = mapViewStruct.getDraw(i);
            ModelInstance modelInstance = acquireModel(globeTileModels, globeTileMaterialID, i);
            MaterialInstance materialInstance = modelInstance.getMaterial();

            viewRect.set(
                    mapDrawStruct.getLeft() / width * EngineSetting.CLIP_SPACE_SPAN - 1f,
                    mapDrawStruct.getBottom() / height * EngineSetting.CLIP_SPACE_SPAN - 1f,
                    mapDrawStruct.getRight() / width * EngineSetting.CLIP_SPACE_SPAN - 1f,
                    mapDrawStruct.getTop() / height * EngineSetting.CLIP_SPACE_SPAN - 1f);
            uvRect.set(mapDrawStruct.getU0(), mapDrawStruct.getV0(), mapDrawStruct.getU1(), mapDrawStruct.getV1());
            faceRect.set(
                    mapDrawStruct.getWorldU0(), mapDrawStruct.getWorldV0(), mapDrawStruct.getWorldU1(),
                    mapDrawStruct.getWorldV1());

            materialInstance.setUniform(WorldEditorSetting.WORLD_MAP_UNIFORM_VIEW_RECT, viewRect);
            materialInstance.setUniform(WorldEditorSetting.WORLD_MAP_UNIFORM_UV_RECT, uvRect);
            materialInstance.setUniform(WorldEditorSetting.WORLD_MAP_UNIFORM_TILE_TEXTURE, mapDrawStruct.getTexture());
            materialInstance.setUniform(WorldEditorSetting.WORLD_MAP_UNIFORM_FACE, (float) mapDrawStruct.getFace());
            materialInstance.setUniform(WorldEditorSetting.WORLD_MAP_UNIFORM_FACE_RECT, faceRect);
            materialInstance.setUniform(
                    WorldEditorSetting.WORLD_MAP_UNIFORM_GLOBE_CAMERA, globeViewStruct.getPosition());
            materialInstance.setUniform(
                    WorldEditorSetting.WORLD_MAP_UNIFORM_GLOBE_FORWARD, globeViewStruct.getForward());
            materialInstance.setUniform(WorldEditorSetting.WORLD_MAP_UNIFORM_GLOBE_RIGHT, globeViewStruct.getRight());
            materialInstance.setUniform(WorldEditorSetting.WORLD_MAP_UNIFORM_GLOBE_UP, globeViewStruct.getUp());
            materialInstance.setUniform(WorldEditorSetting.WORLD_MAP_UNIFORM_CUBE_AXIS_X, cubeAxisX);
            materialInstance.setUniform(WorldEditorSetting.WORLD_MAP_UNIFORM_CUBE_AXIS_Y, cubeAxisY);
            materialInstance.setUniform(WorldEditorSetting.WORLD_MAP_UNIFORM_CUBE_AXIS_Z, cubeAxisZ);
            materialInstance.setUniform(WorldEditorSetting.WORLD_MAP_UNIFORM_SUN_DIRECTION, sunDirection);
            applyKingdoms(materialInstance);
            applyOverlays(materialInstance);

            renderManager.pushRenderCall(
                    modelInstance, fboInstance, WorldEditorSetting.WORLD_MAP_DEPTH_TILES, windowInstance);
        }

        globeSpaceRenderSystem.render(
                windowInstance,
                fboInstance,
                WorldEditorSetting.WORLD_MAP_DEPTH_SPACE,
                globeViewStruct,
                worldMapViewSystem.getWorldHandle(),
                worldMapLayerSystem.isShown(WorldMapLayer.STARS),
                worldMapLayerSystem.isShown(WorldMapLayer.SUN),
                worldMapLayerSystem.isShown(WorldMapLayer.MOON),
                worldMapLayerSystem.isShown(WorldMapLayer.ATMOSPHERE));
    }

    private void applyKingdoms(MaterialInstance materialInstance) {

        boolean showing = worldMapViewSystem.getMapView().isShowingKingdoms() && mapManager.hasKingdoms();

        materialInstance.setUniform(WorldEditorSetting.WORLD_MAP_UNIFORM_SHOW_KINGDOMS, showing ? 1f : 0f);

        if (!showing)
            return;

        materialInstance.setUniform(
                WorldEditorSetting.WORLD_MAP_UNIFORM_PROVINCE_TEXTURE, mapManager.getProvinceTexture());
        materialInstance.setUniform(
                WorldEditorSetting.WORLD_MAP_UNIFORM_HOLDER_TEXTURE, mapManager.getProvinceHolderTexture());
    }

    private boolean projectGlobe(WindowInstance windowInstance, double worldX, double worldZ) {

        GlobeUtility.resolveDirection(worldMapViewSystem.getWorldHandle(), worldX, worldZ, globeDirection);

        return worldMapViewSystem.getMapView().getGlobeView().projectSurface(
                globeDirection.x, globeDirection.y, globeDirection.z, windowInstance.getWidth(),
                windowInstance.getHeight());
    }

    // Placements \\

    private void renderPlacementIcons(WindowInstance windowInstance) {

        WorldHandle worldHandle = worldMapViewSystem.getWorldHandle();
        WorldPlacementStruct[] placements = worldManager.getPlacements(worldHandle);
        double blocksPerPixel = worldMapViewSystem.getBlocksPerPixel();
        double halfWidth = windowInstance.getWidth() * EngineSetting.HALF_DOUBLE;
        double halfHeight = windowInstance.getHeight() * EngineSetting.HALF_DOUBLE;

        placementIconSystem.begin();

        if (worldMapViewSystem.isShown()) {

            GlobeViewStruct globeViewStruct = worldMapViewSystem.getMapView().getGlobeView();

            for (int i = 0; i < placements.length; i++)
                if (projectGlobe(windowInstance, placements[i].getWorldX(), placements[i].getWorldZ()))
                    placementIconSystem.push(
                            windowInstance, fboInstance, WorldEditorSetting.WORLD_MAP_DEPTH_PLACEMENTS,
                            globeViewStruct.getProjectedX(), globeViewStruct.getProjectedY(), placements[i]);

            return;
        }

        for (int i = 0; i < placements.length; i++)
            placementIconSystem.push(
                    windowInstance, fboInstance, WorldEditorSetting.WORLD_MAP_DEPTH_PLACEMENTS,
                    (float) (halfWidth + WorldWrapUtility.wrappedDelta(
                            placements[i].getWorldX(), worldMapViewSystem.getCenterX(),
                            worldHandle.getWorldScale().x) / blocksPerPixel),
                    (float) (halfHeight - WorldWrapUtility.wrappedDelta(
                            placements[i].getWorldZ(), worldMapViewSystem.getCenterZ(),
                            worldHandle.getWorldScale().y) / blocksPerPixel),
                    placements[i]);
    }

    // Marker \\

    private boolean placeStarMapMarker() {

        GlobeViewStruct globeViewStruct = worldMapViewSystem.getMapView().getGlobeView();

        if (!starMapSystem.isPlayerInSpace()) {

            if (!starMapSystem.project(starMapSystem.getPlayer(), globeViewStruct))
                return false;

            markerCenter.set(
                    globeViewStruct.getProjectedX(),
                    globeViewStruct.getProjectedY() + WorldEditorSetting.WORLD_MAP_MARKER_SIZE_PIXELS
                            + starMapSystem.resolvePixels(starMapSystem.getPlayer(), globeViewStruct));
            markerDirection.set(0f, -1f);
            return true;
        }

        if (!starMapSystem.project(starMapSystem.getPlayerAhead(), globeViewStruct))
            return false;

        float aheadX = globeViewStruct.getProjectedX();
        float aheadY = globeViewStruct.getProjectedY();

        if (!starMapSystem.project(starMapSystem.getPlayer(), globeViewStruct))
            return false;

        markerCenter.set(globeViewStruct.getProjectedX(), globeViewStruct.getProjectedY());
        markerDirection.set(aheadX - markerCenter.x, aheadY - markerCenter.y).normalize();

        return true;
    }

    private boolean placeMarker(WindowInstance windowInstance) {

        if (starMapSystem.isShown())
            return placeStarMapMarker();

        WorldHandle worldHandle = worldMapViewSystem.getWorldHandle();
        double markerX = worldMapViewSystem.getMarkerX();
        double markerZ = worldMapViewSystem.getMarkerZ();

        if (!worldMapViewSystem.isShown()) {

            double blocksPerPixel = worldMapViewSystem.getBlocksPerPixel();
            double deltaX = WorldWrapUtility.wrappedDelta(
                    markerX, worldMapViewSystem.getCenterX(), worldHandle.getWorldScale().x);
            double deltaZ = WorldWrapUtility.wrappedDelta(
                    markerZ, worldMapViewSystem.getCenterZ(), worldHandle.getWorldScale().y);

            markerCenter.set(
                    (float) (windowInstance.getWidth() * EngineSetting.HALF_DOUBLE + deltaX / blocksPerPixel),
                    (float) (windowInstance.getHeight() * EngineSetting.HALF_DOUBLE - deltaZ / blocksPerPixel));
            markerDirection.set(worldMapViewSystem.getHeadingX(), -worldMapViewSystem.getHeadingZ());
            return true;
        }

        GlobeViewStruct globeViewStruct = worldMapViewSystem.getMapView().getGlobeView();
        double step = WorldEditorSetting.WORLD_MAP_GLOBE_HEADING_STEP_BLOCKS;

        if (!projectGlobe(windowInstance, markerX + worldMapViewSystem.getHeadingX() * step,
                markerZ + worldMapViewSystem.getHeadingZ() * step))
            return false;

        float aheadX = globeViewStruct.getProjectedX();
        float aheadY = globeViewStruct.getProjectedY();

        if (!projectGlobe(windowInstance, markerX, markerZ))
            return false;

        markerCenter.set(globeViewStruct.getProjectedX(), globeViewStruct.getProjectedY());
        markerDirection.set(aheadX - markerCenter.x, aheadY - markerCenter.y).normalize();

        return true;
    }

    private void renderMarker(WindowInstance windowInstance) {

        if (!worldMapViewSystem.isShowingPlayer())
            return;

        float width = windowInstance.getWidth();
        float height = windowInstance.getHeight();
        float margin = WorldEditorSetting.WORLD_MAP_MARKER_SIZE_PIXELS;

        if (!placeMarker(windowInstance))
            return;

        float screenX = markerCenter.x;
        float screenY = markerCenter.y;

        if (screenX < -margin || screenY < -margin || screenX > width + margin || screenY > height + margin)
            return;

        markerCenter.set(
                screenX / width * EngineSetting.CLIP_SPACE_SPAN - 1f,
                screenY / height * EngineSetting.CLIP_SPACE_SPAN - 1f);
        markerScale.set(
                margin / width * EngineSetting.CLIP_SPACE_SPAN, margin / height * EngineSetting.CLIP_SPACE_SPAN);

        MaterialInstance materialInstance = modelInstance.getMaterial();

        materialInstance.setUniform(WorldEditorSetting.WORLD_MAP_UNIFORM_MARKER_CENTER, markerCenter);
        materialInstance.setUniform(WorldEditorSetting.WORLD_MAP_UNIFORM_MARKER_DIRECTION, markerDirection);
        materialInstance.setUniform(WorldEditorSetting.WORLD_MAP_UNIFORM_MARKER_SCALE, markerScale);

        renderManager.pushRenderCall(
                modelInstance, fboInstance, WorldEditorSetting.WORLD_MAP_DEPTH_MARKER, windowInstance);
    }
}
