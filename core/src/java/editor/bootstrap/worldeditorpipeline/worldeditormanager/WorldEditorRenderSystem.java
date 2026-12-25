package editor.bootstrap.worldeditorpipeline.worldeditormanager;

import application.bootstrap.brushpipeline.brush.BrushHandle;
import application.bootstrap.brushpipeline.brushmanager.BrushManager;
import application.bootstrap.brushpipeline.util.BrushField;
import application.bootstrap.brushpipeline.util.BrushShape;
import application.bootstrap.geometrypipeline.mesh.MeshHandle;
import application.bootstrap.geometrypipeline.meshmanager.MeshManager;
import application.bootstrap.geometrypipeline.model.ModelInstance;
import application.bootstrap.geometrypipeline.modelmanager.ModelManager;
import application.bootstrap.imagepipeline.imagedocument.ImageDocumentInstance;
import application.bootstrap.imagepipeline.imagemanager.ImageManager;
import application.bootstrap.mappipeline.map.MapMarkerStruct;
import application.bootstrap.mappipeline.mapmanager.MapManager;
import application.bootstrap.renderpipeline.RenderSetting;
import application.bootstrap.renderpipeline.fbo.FBOInstance;
import application.bootstrap.renderpipeline.fbomanager.FBOManager;
import application.bootstrap.renderpipeline.rendermanager.FBORenderSystem;
import application.bootstrap.renderpipeline.rendermanager.RenderManager;
import application.bootstrap.shaderpipeline.material.MaterialInstance;
import application.bootstrap.shaderpipeline.materialmanager.MaterialManager;
import application.bootstrap.worldpipeline.WorldSetting;
import application.bootstrap.worldpipeline.world.GlobeViewStruct;
import application.bootstrap.worldpipeline.world.WorldHandle;
import application.bootstrap.worldpipeline.world.WorldImagePointStruct;
import application.bootstrap.worldpipeline.world.WorldPlacementStruct;
import application.kernel.windowpipeline.window.WindowInstance;
import editor.bootstrap.settlementplannerpipeline.settlementplannermanager.SettlementPlannerManager;
import editor.bootstrap.toolpipeline.util.EditorTool;
import editor.bootstrap.worldeditorpipeline.WorldEditorSetting;
import editor.bootstrap.worldeditorpipeline.worldeditor.WorldEditorLayer;
import editor.bootstrap.worldeditorpipeline.worldeditor.WorldEditorMode;
import editor.runtime.EditorSetting;
import engine.root.EngineSetting;
import engine.root.SystemPackage;
import engine.util.mathematics.matrices.Matrix3Double;
import engine.util.mathematics.vectors.Vector2;
import engine.util.mathematics.vectors.Vector3;
import engine.util.mathematics.vectors.Vector4;
import it.unimi.dsi.fastutil.objects.ObjectArrayList;

public class WorldEditorRenderSystem extends SystemPackage {

    /*
     * Draws every layer shown in the Layers tab into this window's scene
     * target where the view places it, from the GPU textures ImageManager
     * keeps current: the world image, then the height layer over it pixel for
     * pixel as the black and white heightmap it is, partly see-through so
     * every level lines up with the land beneath. Then comes the brush
     * preset's outline, in its own shape, turned and squashed as its tip is,
     * over the pixels a stroke at the pointer would cover, or, while placing
     * or carrying a design from the Settlement Planner, a ring as wide as its
     * design around the column it would stand on, the box the Select tool is
     * dragging and, while the layer picked places, an icon for every
     * hand-placed settlement, construct and camera through
     * PlacementIconSystem, those being moved drawn where they would stand,
     * and, while shown, an arrow for every player at their place and facing. A
     * globe world is drawn instead as one quad over the window whose shader
     * casts the view camera's rays at the ball and reads both layers there,
     * from the pages of the map WorldMapPageBranch keeps for the view, drawing
     * the brush, the footprint, the box and, while the Cube layer is shown,
     * the block grid's cube in the same pass; markers stand where the ball
     * shows their place and hide behind it. Marker quads are pooled with their
     * own materials.
     */

    // Internal
    private MeshManager meshManager;
    private ModelManager modelManager;
    private MaterialManager materialManager;
    private RenderManager renderManager;
    private FBOManager fboManager;
    private FBORenderSystem fboRenderSystem;
    private ImageManager imageManager;
    private MapManager mapManager;
    private WorldEditorManager worldEditorManager;
    private BrushManager brushManager;
    private SettlementPlannerManager settlementPlannerManager;
    private WorldEditorViewSystem worldEditorViewSystem;
    private WorldEditorToolSystem worldEditorToolSystem;
    private WorldEditorLayerSystem worldEditorLayerSystem;
    private PlacementIconSystem placementIconSystem;
    private GlobeSpaceRenderSystem globeSpaceRenderSystem;

    // Render Target
    private FBOInstance fboInstance;

    // Models
    private ModelInstance modelInstance;
    private ModelInstance heightModelInstance;
    private ModelInstance brushModelInstance;
    private ModelInstance footprintModelInstance;
    private ModelInstance boxModelInstance;
    private ModelInstance globeModelInstance;
    private MeshHandle meshHandle;
    private int markerMaterialID;
    private ObjectArrayList<ModelInstance> markerModels;
    private ObjectArrayList<MapMarkerStruct> markers;
    private Vector2 markerCenter;
    private Vector2 markerDirection;
    private Vector2 markerScale;

    // Layout
    private Vector4 viewRect;
    private Vector4 uvRect;
    private Vector4 windowRect;

    // Globe
    private Vector2 brushCenter;
    private Vector2 footprintCenter;
    private Vector4 boxRect;
    private Vector3 cubeAxisX;
    private Vector3 cubeAxisY;
    private Vector3 cubeAxisZ;
    private WorldImagePointStruct worldImagePointStruct;

    // Internal \\

    @Override
    protected void create() {

        // Globe
        this.brushCenter = new Vector2();
        this.footprintCenter = new Vector2();
        this.boxRect = new Vector4();
        this.cubeAxisX = new Vector3();
        this.cubeAxisY = new Vector3();
        this.cubeAxisZ = new Vector3();
        this.worldImagePointStruct = new WorldImagePointStruct();

        this.viewRect = new Vector4();
        this.uvRect = new Vector4(0f, 0f, 1f, 1f);
        this.windowRect = new Vector4(-1f, -1f, 1f, 1f);

        // Models
        this.markerModels = new ObjectArrayList<>();

        // Markers
        this.markers = new ObjectArrayList<>();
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
        this.imageManager = get(ImageManager.class);
        this.mapManager = get(MapManager.class);
        this.worldEditorManager = get(WorldEditorManager.class);
        this.brushManager = get(BrushManager.class);
        this.settlementPlannerManager = get(SettlementPlannerManager.class);
        this.worldEditorViewSystem = get(WorldEditorViewSystem.class);
        this.worldEditorToolSystem = get(WorldEditorToolSystem.class);
        this.worldEditorLayerSystem = get(WorldEditorLayerSystem.class);
        this.placementIconSystem = get(PlacementIconSystem.class);
        this.globeSpaceRenderSystem = get(GlobeSpaceRenderSystem.class);
    }

    @Override
    protected void awake() {

        this.meshHandle = meshManager.getMeshHandleFromMeshName(WorldEditorSetting.MESH_QUAD);
        this.markerMaterialID = materialManager.getMaterialIDFromMaterialName(WorldEditorSetting.MATERIAL_MARKER);

        this.fboInstance = fboManager.cloneFbo(EditorSetting.FBO_EDITOR_SCENE, context.getWindow());
        this.modelInstance = modelManager.createModel(
                meshHandle, materialManager.cloneMaterial(WorldEditorSetting.MATERIAL_IMAGE));
        this.heightModelInstance = modelManager.createModel(
                meshHandle, materialManager.cloneMaterial(WorldEditorSetting.MATERIAL_HEIGHTS));
        this.brushModelInstance = modelManager.createModel(
                meshHandle, materialManager.cloneMaterial(WorldEditorSetting.MATERIAL_BRUSH));
        this.footprintModelInstance = modelManager.createModel(
                meshHandle, materialManager.cloneMaterial(WorldEditorSetting.MATERIAL_BRUSH));
        this.boxModelInstance = modelManager.createModel(
                meshHandle, materialManager.cloneMaterial(WorldEditorSetting.MATERIAL_BRUSH));
        this.globeModelInstance = modelManager.createModel(
                meshHandle, materialManager.cloneMaterial(WorldEditorSetting.MATERIAL_GLOBE));

        fadeHeights();
        outlineBox();
    }

    // Update \\

    @Override
    protected void update() {

        WindowInstance windowInstance = context.getWindow();

        if (windowInstance.getWidth() > 0 && windowInstance.getHeight() > 0) {

            if (worldEditorViewSystem.isShown()) {
                renderGlobe(windowInstance, worldEditorManager.getWorldImage());
                renderMarkers(windowInstance);
            } else if (worldEditorManager.isMapOpen())
                renderPlane(windowInstance, worldEditorManager.getWorldImage());
        }

        fboRenderSystem.pushFbo(fboInstance, RenderSetting.LAYER_WORLD, windowInstance);
    }

    private void renderPlane(WindowInstance windowInstance, ImageDocumentInstance imageDocumentInstance) {

        int texture = imageManager.useTexture(imageDocumentInstance);

        if (texture == 0)
            return;

        renderImage(windowInstance, imageDocumentInstance, texture);
        renderHeights(windowInstance);
        renderBrush(windowInstance);
        renderFootprint(windowInstance);
        renderBox(windowInstance);
        renderMarkers(windowInstance);
    }

    // Image \\

    private void renderImage(WindowInstance windowInstance, ImageDocumentInstance imageDocumentInstance, int texture) {

        setViewRect(windowInstance, 0.0, 0.0, imageDocumentInstance.getWidth(), imageDocumentInstance.getHeight());

        if (!worldEditorLayerSystem.isShown(WorldEditorLayer.BIOMES))
            return;

        MaterialInstance materialInstance = modelInstance.getMaterial();

        materialInstance.setUniform(WorldEditorSetting.UNIFORM_VIEW_RECT, viewRect);
        materialInstance.setUniform(WorldEditorSetting.UNIFORM_UV_RECT, uvRect);
        materialInstance.setUniform(WorldEditorSetting.UNIFORM_TILE_TEXTURE, texture);

        renderManager.pushRenderCall(modelInstance, fboInstance, WorldEditorSetting.DEPTH_IMAGE, windowInstance);
    }

    // Globe \\

    private void renderGlobe(WindowInstance windowInstance, ImageDocumentInstance imageDocumentInstance) {

        MaterialInstance materialInstance = globeModelInstance.getMaterial();
        GlobeViewStruct globeViewStruct = worldEditorViewSystem.getGlobeView();
        WorldMapPageBranch worldMapPageBranch = worldEditorManager.getMapPages();

        worldMapPageBranch.request(
                worldEditorManager.getWorldHandle(), globeViewStruct, windowInstance.getWidth(),
                windowInstance.getHeight());

        if (!worldMapPageBranch.isShowing(worldEditorManager.getWorldHandle()))
            return;

        materialInstance.setUniform(WorldEditorSetting.UNIFORM_VIEW_RECT, windowRect);
        materialInstance.setUniform(WorldEditorSetting.UNIFORM_PAGE_ATLAS, worldMapPageBranch.getAtlasTexture());
        materialInstance.setUniform(WorldEditorSetting.UNIFORM_PAGE_TABLE, worldMapPageBranch.getTableTexture());
        materialInstance.setUniform(WorldEditorSetting.UNIFORM_TOP_LEVEL, (float) worldMapPageBranch.getTopLevel());
        materialInstance.setUniform(WorldEditorSetting.UNIFORM_SHOW_BIOMES,
                toSwitch(worldEditorLayerSystem.isShown(WorldEditorLayer.BIOMES)));
        materialInstance.setUniform(WorldEditorSetting.UNIFORM_SHOW_HEIGHTS,
                toSwitch(worldEditorLayerSystem.isShown(WorldEditorLayer.HEIGHTS)));
        materialInstance.setUniform(WorldEditorSetting.UNIFORM_OVERLAY_ALPHA, WorldEditorSetting.HEIGHT_OVERLAY_ALPHA);
        materialInstance.setUniform(WorldEditorSetting.UNIFORM_FACE_TEXELS, (float) imageDocumentInstance.getHeight());
        materialInstance.setUniform(WorldEditorSetting.UNIFORM_GLOBE_CAMERA, globeViewStruct.getPosition());
        materialInstance.setUniform(WorldEditorSetting.UNIFORM_GLOBE_FORWARD, globeViewStruct.getForward());
        materialInstance.setUniform(WorldEditorSetting.UNIFORM_GLOBE_RIGHT, globeViewStruct.getRight());
        materialInstance.setUniform(WorldEditorSetting.UNIFORM_GLOBE_UP, globeViewStruct.getUp());

        aimGlobeBrush(materialInstance, imageDocumentInstance.getHeight());
        aimGlobeFootprint(materialInstance, imageDocumentInstance.getHeight());
        aimGlobeBox(materialInstance);
        aimGlobeCube(materialInstance);

        renderManager.pushRenderCall(globeModelInstance, fboInstance, WorldEditorSetting.DEPTH_IMAGE, windowInstance);
        globeSpaceRenderSystem.render(
                windowInstance,
                fboInstance,
                WorldEditorSetting.DEPTH_SPACE,
                globeViewStruct,
                worldEditorManager.getWorldHandle(),
                worldEditorLayerSystem.isShown(WorldEditorLayer.STARS),
                worldEditorLayerSystem.isShown(WorldEditorLayer.SUN),
                worldEditorLayerSystem.isShown(WorldEditorLayer.MOON),
                worldEditorLayerSystem.isShown(WorldEditorLayer.ATMOSPHERE));
    }

    private void aimGlobeBrush(MaterialInstance materialInstance, int faceTexels) {

        WorldEditorLayer layer = worldEditorToolSystem.getLayer();
        boolean shown = worldEditorToolSystem.isHovering() && !worldEditorToolSystem.isDropping()
                && worldEditorManager.isPainting(layer) && worldEditorManager.getTool(layer).isStroke();

        if (!shown) {
            materialInstance.setUniform(WorldEditorSetting.UNIFORM_BRUSH_FACE, WorldEditorSetting.GLOBE_NO_FACE);
            return;
        }

        int pixelX = worldEditorToolSystem.getHoveredX();
        int face = Math.floorDiv(pixelX, faceTexels);
        BrushHandle brushHandle = brushManager.getActiveBrush();

        brushCenter.set(
                (float) (pixelX - face * faceTexels + WorldSetting.PIXEL_CENTER_OFFSET),
                (float) (worldEditorToolSystem.getHoveredY() + WorldSetting.PIXEL_CENTER_OFFSET));

        materialInstance.setUniform(WorldEditorSetting.UNIFORM_BRUSH_FACE, (float) face);
        materialInstance.setUniform(WorldEditorSetting.UNIFORM_BRUSH_CENTER, brushCenter);
        materialInstance.setUniform(WorldEditorSetting.UNIFORM_BRUSH_RADIUS,
                (float) (worldEditorManager.getBrushRadius(layer) + WorldSetting.PIXEL_CENTER_OFFSET));
        materialInstance.setUniform(WorldEditorSetting.UNIFORM_BRUSH_SHAPE, (float) brushHandle.getShape().ordinal());
        materialInstance.setUniform(WorldEditorSetting.UNIFORM_BRUSH_RATIO, brushHandle.getValue(BrushField.RATIO));
        materialInstance.setUniform(
                WorldEditorSetting.UNIFORM_BRUSH_ANGLE,
                (float) Math.toRadians(brushHandle.getValue(BrushField.ANGLE)));
    }

    private void aimGlobeFootprint(MaterialInstance materialInstance, int faceTexels) {

        int radiusBlocks = settlementPlannerManager.getFootprintRadiusBlocks();
        boolean shown = worldEditorToolSystem.isHovering() && isStanding() && radiusBlocks > 0;
        double imageX = worldEditorToolSystem.getHoveredImageX();
        int face = Math.floorDiv(worldEditorToolSystem.getHoveredX(), faceTexels);

        footprintCenter.set(
                (float) (imageX - face * (double) faceTexels),
                (float) worldEditorToolSystem.getHoveredImageY());

        materialInstance.setUniform(WorldEditorSetting.UNIFORM_FOOTPRINT_FACE, (float) face);
        materialInstance.setUniform(WorldEditorSetting.UNIFORM_FOOTPRINT_CENTER, footprintCenter);
        materialInstance.setUniform(WorldEditorSetting.UNIFORM_FOOTPRINT_RADIUS,
                shown ? (float) (radiusBlocks / worldEditorManager.getWorldHandle().getBlocksPerPixel()) : 0f);
    }

    private void aimGlobeBox(MaterialInstance materialInstance) {

        boolean boxing = worldEditorToolSystem.isBoxing();
        double pressX = worldEditorToolSystem.getPressImageX();
        double pressY = worldEditorToolSystem.getPressImageY();
        double hoveredX = worldEditorToolSystem.getHoveredImageX();
        double hoveredY = worldEditorToolSystem.getHoveredImageY();

        boxRect.set(
                (float) Math.min(pressX, hoveredX),
                (float) Math.min(pressY, hoveredY),
                (float) Math.max(pressX, hoveredX),
                (float) Math.max(pressY, hoveredY));

        materialInstance.setUniform(WorldEditorSetting.UNIFORM_SHOW_BOX, toSwitch(boxing));
        materialInstance.setUniform(WorldEditorSetting.UNIFORM_BOX_RECT, boxRect);
    }

    private void aimGlobeCube(MaterialInstance materialInstance) {

        Matrix3Double globeFromCube = worldEditorManager.getShownFromCube();

        cubeAxisX.set((float) globeFromCube.getM00(), (float) globeFromCube.getM10(), (float) globeFromCube.getM20());
        cubeAxisY.set((float) globeFromCube.getM01(), (float) globeFromCube.getM11(), (float) globeFromCube.getM21());
        cubeAxisZ.set((float) globeFromCube.getM02(), (float) globeFromCube.getM12(), (float) globeFromCube.getM22());

        materialInstance.setUniform(WorldEditorSetting.UNIFORM_SHOW_CUBE,
                toSwitch(worldEditorLayerSystem.isShown(WorldEditorLayer.CUBE)));
        materialInstance.setUniform(WorldEditorSetting.UNIFORM_CUBE_AXIS_X, cubeAxisX);
        materialInstance.setUniform(WorldEditorSetting.UNIFORM_CUBE_AXIS_Y, cubeAxisY);
        materialInstance.setUniform(WorldEditorSetting.UNIFORM_CUBE_AXIS_Z, cubeAxisZ);
    }

    private static float toSwitch(boolean on) {
        return on ? 1f : 0f;
    }

    // Heights \\

    private void fadeHeights() {
        heightModelInstance.getMaterial().setUniform(
                WorldEditorSetting.UNIFORM_OVERLAY_ALPHA, WorldEditorSetting.HEIGHT_OVERLAY_ALPHA);
    }

    private void renderHeights(WindowInstance windowInstance) {

        if (!worldEditorLayerSystem.isShown(WorldEditorLayer.HEIGHTS))
            return;

        int texture = imageManager.useTexture(worldEditorManager.getHeightImage());

        if (texture == 0)
            return;

        MaterialInstance materialInstance = heightModelInstance.getMaterial();

        materialInstance.setUniform(WorldEditorSetting.UNIFORM_VIEW_RECT, viewRect);
        materialInstance.setUniform(WorldEditorSetting.UNIFORM_UV_RECT, uvRect);
        materialInstance.setUniform(WorldEditorSetting.UNIFORM_TILE_TEXTURE, texture);

        renderManager.pushRenderCall(
                heightModelInstance, fboInstance, WorldEditorSetting.DEPTH_HEIGHTS, windowInstance);
    }

    // Brush \\

    private void renderBrush(WindowInstance windowInstance) {

        WorldEditorLayer layer = worldEditorToolSystem.getLayer();

        if (!worldEditorToolSystem.isHovering() || worldEditorToolSystem.isDropping()
                || !worldEditorManager.isPainting(layer) || !worldEditorManager.getTool(layer).isStroke())
            return;

        int radius = worldEditorManager.getBrushRadius(layer);
        int pixelX = worldEditorToolSystem.getHoveredX();
        int pixelY = worldEditorToolSystem.getHoveredY();
        BrushHandle brushHandle = brushManager.getActiveBrush();
        MaterialInstance materialInstance = brushModelInstance.getMaterial();

        setViewRect(windowInstance, pixelX - radius, pixelY - radius, pixelX + radius + 1, pixelY + radius + 1);
        materialInstance.setUniform(WorldEditorSetting.UNIFORM_VIEW_RECT, viewRect);
        materialInstance.setUniform(WorldEditorSetting.UNIFORM_BRUSH_SHAPE, (float) brushHandle.getShape().ordinal());
        materialInstance.setUniform(WorldEditorSetting.UNIFORM_BRUSH_RATIO, brushHandle.getValue(BrushField.RATIO));
        materialInstance.setUniform(
                WorldEditorSetting.UNIFORM_BRUSH_ANGLE,
                (float) Math.toRadians(brushHandle.getValue(BrushField.ANGLE)));

        renderManager.pushRenderCall(brushModelInstance, fboInstance, WorldEditorSetting.DEPTH_BRUSH, windowInstance);
    }

    // Box \\

    private void outlineBox() {
        boxModelInstance.getMaterial().setUniform(
                WorldEditorSetting.UNIFORM_BRUSH_SHAPE, (float) BrushShape.SQUARE.ordinal());
    }

    private void renderBox(WindowInstance windowInstance) {

        if (!worldEditorToolSystem.isBoxing())
            return;

        double pressX = worldEditorToolSystem.getPressImageX();
        double pressY = worldEditorToolSystem.getPressImageY();
        double hoveredX = worldEditorToolSystem.getHoveredImageX();
        double hoveredY = worldEditorToolSystem.getHoveredImageY();

        setViewRect(
                windowInstance,
                Math.min(pressX, hoveredX),
                Math.min(pressY, hoveredY),
                Math.max(pressX, hoveredX),
                Math.max(pressY, hoveredY));
        boxModelInstance.getMaterial().setUniform(WorldEditorSetting.UNIFORM_VIEW_RECT, viewRect);

        renderManager.pushRenderCall(boxModelInstance, fboInstance, WorldEditorSetting.DEPTH_BRUSH, windowInstance);
    }

    // Footprint \\

    private void renderFootprint(WindowInstance windowInstance) {

        int radiusBlocks = settlementPlannerManager.getFootprintRadiusBlocks();

        if (!worldEditorToolSystem.isHovering() || !isStanding() || radiusBlocks <= 0)
            return;

        double radius = radiusBlocks / worldEditorManager.getWorldHandle().getBlocksPerPixel();
        double pixelX = worldEditorToolSystem.getHoveredImageX();
        double pixelY = worldEditorToolSystem.getHoveredImageY();

        setViewRect(windowInstance, pixelX - radius, pixelY - radius, pixelX + radius, pixelY + radius);
        footprintModelInstance.getMaterial().setUniform(WorldEditorSetting.UNIFORM_VIEW_RECT, viewRect);

        renderManager.pushRenderCall(
                footprintModelInstance, fboInstance, WorldEditorSetting.DEPTH_BRUSH, windowInstance);
    }

    private boolean isStanding() {

        WorldEditorLayer layer = worldEditorToolSystem.getLayer();

        return worldEditorToolSystem.isDropping()
                || layer.isPlacing()
                        && worldEditorManager.getMode() == WorldEditorMode.SETTLEMENTS
                        && worldEditorManager.getTool(layer) == EditorTool.PLACE;
    }

    // Markers \\

    private void renderMarkers(WindowInstance windowInstance) {

        if (!worldEditorToolSystem.getLayer().isPlacing())
            return;

        WorldHandle worldHandle = worldEditorManager.getWorldHandle();

        renderPlacementIcons(windowInstance, worldHandle);

        if (worldEditorLayerSystem.isShown(WorldEditorLayer.PLAYERS))
            renderPlayerMarkers(windowInstance, worldHandle);
    }

    private void renderPlacementIcons(WindowInstance windowInstance, WorldHandle worldHandle) {

        WorldPlacementStruct[] placements = worldEditorManager.getPlacements();
        boolean moving = worldEditorToolSystem.isMoving();
        double moveX = worldEditorToolSystem.getHoveredImageX() - worldEditorToolSystem.getPressImageX();
        double moveY = worldEditorToolSystem.getHoveredImageY() - worldEditorToolSystem.getPressImageY();

        placementIconSystem.begin();

        for (int i = 0; i < placements.length; i++) {

            boolean moved = moving && worldEditorManager.isPlacementSelected(placements[i]);

            worldImagePointStruct.locateImage(worldHandle, placements[i].getWorldX(), placements[i].getWorldZ());

            if (!worldEditorViewSystem.project(
                    worldImagePointStruct.getImageX() + (moved ? moveX : 0.0),
                    worldImagePointStruct.getImageY() + (moved ? moveY : 0.0)))
                continue;

            placementIconSystem.push(
                    windowInstance, fboInstance, WorldEditorSetting.DEPTH_MARKERS,
                    worldEditorViewSystem.getProjectedX(),
                    worldEditorViewSystem.getProjectedY(),
                    placements[i]);
        }
    }

    private void renderPlayerMarkers(WindowInstance windowInstance, WorldHandle worldHandle) {

        int count = mapManager.resolveMarkers(worldHandle, markers);
        int drawn = 0;

        for (int i = 0; i < count; i++) {

            MapMarkerStruct mapMarkerStruct = markers.get(i);

            if (pushMarker(windowInstance, worldHandle, drawn, mapMarkerStruct.getX(), mapMarkerStruct.getZ(),
                    mapMarkerStruct.getHeadingX(), mapMarkerStruct.getHeadingZ()))
                drawn++;
        }
    }

    private boolean pushMarker(
            WindowInstance windowInstance,
            WorldHandle worldHandle,
            int index,
            double worldX,
            double worldZ,
            float headingX,
            float headingZ) {

        float width = windowInstance.getWidth();
        float height = windowInstance.getHeight();
        float size = WorldEditorSetting.MARKER_SIZE_PIXELS;

        worldImagePointStruct.locateImage(worldHandle, worldX, worldZ);

        if (!worldEditorViewSystem.project(worldImagePointStruct.getImageX(), worldImagePointStruct.getImageY()))
            return false;

        float screenX = worldEditorViewSystem.getProjectedX();
        float screenY = worldEditorViewSystem.getProjectedY();

        if (screenX < -size || screenY < -size || screenX > width + size || screenY > height + size)
            return false;

        markerScale.set(size / width * EngineSetting.CLIP_SPACE_SPAN, size / height * EngineSetting.CLIP_SPACE_SPAN);
        markerCenter.set(
                screenX / width * EngineSetting.CLIP_SPACE_SPAN - 1f,
                screenY / height * EngineSetting.CLIP_SPACE_SPAN - 1f);
        markerDirection.set(headingX, -headingZ);

        ModelInstance modelInstance = acquireMarkerModel(index);
        MaterialInstance materialInstance = modelInstance.getMaterial();

        materialInstance.setUniform(WorldEditorSetting.UNIFORM_MARKER_CENTER, markerCenter);
        materialInstance.setUniform(WorldEditorSetting.UNIFORM_MARKER_DIRECTION, markerDirection);
        materialInstance.setUniform(WorldEditorSetting.UNIFORM_MARKER_SCALE, markerScale);

        renderManager.pushRenderCall(modelInstance, fboInstance, WorldEditorSetting.DEPTH_MARKERS, windowInstance);

        return true;
    }

    private ModelInstance acquireMarkerModel(int index) {

        if (index < markerModels.size())
            return markerModels.get(index);

        ModelInstance modelInstance = modelManager.createModel(
                meshHandle, materialManager.cloneMaterial(markerMaterialID));

        markerModels.add(modelInstance);

        return modelInstance;
    }

    // Utility \\

    private void setViewRect(WindowInstance windowInstance, double left, double top, double right, double bottom) {

        float width = windowInstance.getWidth();
        float height = windowInstance.getHeight();

        viewRect.set(
                worldEditorViewSystem.imageToScreenX(left) / width * EngineSetting.CLIP_SPACE_SPAN - 1f,
                worldEditorViewSystem.imageToScreenY(bottom) / height * EngineSetting.CLIP_SPACE_SPAN - 1f,
                worldEditorViewSystem.imageToScreenX(right) / width * EngineSetting.CLIP_SPACE_SPAN - 1f,
                worldEditorViewSystem.imageToScreenY(top) / height * EngineSetting.CLIP_SPACE_SPAN - 1f);
    }
}
