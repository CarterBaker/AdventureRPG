package editor.bootstrap.worldeditorpipeline.worldeditormanager;

import application.bootstrap.entitypipeline.playermanager.PlayerManager;
import application.bootstrap.mappipeline.map.MapMarkerStruct;
import application.bootstrap.mappipeline.map.MapViewStruct;
import application.bootstrap.mappipeline.mapmanager.MapManager;
import application.bootstrap.universepipeline.space.SpaceBodyStruct;
import application.bootstrap.universepipeline.space.SpaceFrameStruct;
import application.bootstrap.vehiclepipeline.vehiclemanager.VehicleManager;
import application.bootstrap.worldpipeline.grid.GridInstance;
import application.bootstrap.worldpipeline.util.GlobeUtility;
import application.bootstrap.worldpipeline.util.WorldWrapUtility;
import application.bootstrap.worldpipeline.world.GlobeTexelStruct;
import application.bootstrap.worldpipeline.world.GlobeViewStruct;
import application.bootstrap.worldpipeline.world.WorldHandle;
import application.bootstrap.worldpipeline.worldmanager.WorldManager;
import application.kernel.inputpipeline.input.RawInputHandle;
import application.kernel.windowpipeline.window.WindowInstance;
import editor.bootstrap.toolpipeline.tool.ViewCameraStateStruct;
import editor.bootstrap.toolpipeline.tool.ViewCameraSubject;
import editor.bootstrap.toolpipeline.toolmanager.EditorInputSystem;
import editor.bootstrap.toolpipeline.toolmanager.ViewCameraSystem;
import editor.bootstrap.worldeditorpipeline.WorldEditorSetting;
import editor.bootstrap.worldeditorpipeline.worldeditor.WorldMapLayer;
import engine.input.Input;
import engine.root.EngineSetting;
import engine.root.SystemPackage;
import engine.util.mathematics.extras.Coordinate2Long;
import engine.util.mathematics.vectors.Vector3;
import engine.util.mathematics.vectors.Vector3Double;

public class WorldMapViewSystem extends SystemPackage implements ViewCameraSubject {

    /*
     * Where the world map looks and what it follows. While the game is being played the map shows the planet the player
     * stands on and follows them, their position and facing read every frame through the engine's map markers,
     * whichever planet is picked in the hierarchy; picking another planet there shows that one instead and lets go of
     * the player, and so does dragging the map, which stays on the ground it shows. With no game it shows the planet
     * last picked, and Follow Player in the Properties tab snaps it back. A followed player who flies off into space is
     * shown among the planets on StarMapSystem's map of the star system, which zooming out past the globe opens too; a
     * click on a planet there shows its globe. The shared overlays, day and night and weather, and the character's
     * arrow show as the map's layers say. Scrolling zooms about the pointer, from a few pixels per block out to the
     * whole world, and dragging pans; panning lets go of the character, and following snaps the view back onto it. A
     * press on the character's arrow, while shown, picks it up instead, and dropping it anywhere else moves that
     * window's character to the block column under it. A click that does not drag selects the biome under the pointer
     * in the hierarchy. The settled view is handed to the engine's map each frame, which answers with the tiles to
     * draw. Positions are world blocks, wrapped like the world itself, and screen positions are window pixels with y
     * up. The flat view is shared with the tabs stacked with it through the view camera's plane: one handed to it is
     * taken, letting go of the character, and every move of its own is handed on. A globe world is shown on its globe
     * instead, a ball of unit radius the shared view camera orbits and closes on from its surface, anchored as the
     * World Editor's globe is, so it stays in the middle of the view and either button turns it, the two tabs sharing
     * one view unless this one is following or showing the star system; following turns the view to look straight down
     * on the character, orbiting lets go of it, a press is read where its pick ray strikes the ball, at the world's own
     * position there, and the view's centre is the ground under the window's middle.
     */

    // Internal
    private EditorInputSystem editorInputSystem;
    private WorldManager worldManager;
    private VehicleManager vehicleManager;
    private MapManager mapManager;
    private WorldEditorManager worldEditorManager;
    private PlayerManager playerManager;

    // World
    private WorldHandle pickedWorldHandle;
    private WorldHandle playedWorldHandle;
    private WorldHandle shownWorldHandle;
    private GridInstance gridInstance;
    private SpaceFrameStruct voyageSpaceFrameStruct;
    private WorldHandle worldHandle;

    // View
    private MapViewStruct mapViewStruct;
    private double centerX;
    private double centerZ;
    private double blocksPerPixel;
    private boolean following;

    // Handed
    private double handedX;
    private double handedZ;
    private double handedBlocksPerPixel;

    // Layers
    private WorldMapLayerSystem worldMapLayerSystem;

    // Star Map
    private StarMapSystem starMapSystem;

    // Pan
    private boolean panning;
    private float lastMouseX;
    private float lastMouseY;
    private float pressMouseX;
    private float pressMouseY;

    // Marker Drag
    private boolean draggingMarker;
    private double dragX;
    private double dragZ;

    // Player
    private boolean hasPlayer;
    private MapMarkerStruct mapMarkerStruct;

    // Globe
    private ViewCameraSystem viewCameraSystem;
    private Vector3Double globeDirection;
    private GlobeTexelStruct globeTexelStruct;
    private Vector3 aimScratch;
    private boolean globePressed;
    private Vector3Double dragPosition;
    private Vector3Double pointerPosition;

    // Internal \\

    @Override
    protected void create() {

        // Globe
        this.globeDirection = new Vector3Double();
        this.globeTexelStruct = new GlobeTexelStruct();
        this.aimScratch = new Vector3();
        this.dragPosition = new Vector3Double();
        this.pointerPosition = new Vector3Double();

        this.mapViewStruct = new MapViewStruct();
        this.blocksPerPixel = WorldEditorSetting.WORLD_MAP_DEFAULT_BLOCKS_PER_PIXEL;
        this.following = true;
        this.mapMarkerStruct = new MapMarkerStruct();
    }

    @Override
    protected void get() {

        this.editorInputSystem = get(EditorInputSystem.class);
        this.worldMapLayerSystem = get(WorldMapLayerSystem.class);
        this.worldManager = get(WorldManager.class);
        this.vehicleManager = get(VehicleManager.class);
        this.mapManager = get(MapManager.class);
        this.worldEditorManager = get(WorldEditorManager.class);
        this.playerManager = get(PlayerManager.class);
        this.viewCameraSystem = get(ViewCameraSystem.class);
        this.starMapSystem = get(StarMapSystem.class);
    }

    // Update \\

    @Override
    protected void update() {

        resolveGrid();

        if (isShown())
            starMapSystem.follow(worldHandle, voyageSpaceFrameStruct, following);

        resolvePlayer();

        if (worldHandle == null)
            return;

        if (isShown()) {
            if (starMapSystem.isShown())
                updateStarMap();
            else
                updateGlobe();

            return;
        }

        ViewCameraStateStruct viewCameraStateStruct = viewCameraSystem.getViewCameraState();

        if (viewCameraStateStruct.isPlaneMovedFrom(handedX, handedZ, handedBlocksPerPixel))
            takePlane(viewCameraStateStruct);

        double lastX = centerX;
        double lastZ = centerZ;
        double lastZoom = blocksPerPixel;

        syncMapView();
        handleZoom();
        handlePress();
        handleMarkerDrag();
        handlePan();

        if (following && hasPlayer) {
            centerX = mapMarkerStruct.getX();
            centerZ = mapMarkerStruct.getZ();
        }

        centerX = WorldWrapUtility.wrapBlockX(worldHandle, centerX);
        centerZ = WorldWrapUtility.wrapBlockZ(worldHandle, centerZ);
        blocksPerPixel = clampZoom(blocksPerPixel);

        if (!viewCameraStateStruct.hasPlane() || centerX != lastX || centerZ != lastZ || blocksPerPixel != lastZoom)
            handPlane(viewCameraStateStruct);

        syncMapView();

        WindowInstance windowInstance = context.getWindow();

        if (windowInstance.getWidth() > 0 && windowInstance.getHeight() > 0)
            mapManager.resolveView(mapViewStruct);
    }

    private void takePlane(ViewCameraStateStruct viewCameraStateStruct) {

        centerX = viewCameraStateStruct.getPlaneX();
        centerZ = viewCameraStateStruct.getPlaneZ();
        blocksPerPixel = clampZoom(viewCameraStateStruct.getPlaneBlocksPerPixel());
        this.following = false;
        notePlane(viewCameraStateStruct);
    }

    private void handPlane(ViewCameraStateStruct viewCameraStateStruct) {

        viewCameraStateStruct.setPlane(centerX, centerZ, blocksPerPixel);
        notePlane(viewCameraStateStruct);
    }

    private void notePlane(ViewCameraStateStruct viewCameraStateStruct) {

        this.handedX = viewCameraStateStruct.getPlaneX();
        this.handedZ = viewCameraStateStruct.getPlaneZ();
        this.handedBlocksPerPixel = viewCameraStateStruct.getPlaneBlocksPerPixel();
    }

    private void syncMapView() {

        WindowInstance windowInstance = context.getWindow();

        mapViewStruct.set(
                worldHandle, centerX, centerZ, blocksPerPixel, windowInstance.getWidth(), windowInstance.getHeight());
        mapViewStruct.setOverlays(
                isShowingDayNight(), isShowingWeather(), worldMapLayerSystem.isShown(WorldMapLayer.KINGDOMS));
    }

    // Globe \\

    private void updateGlobe() {

        WindowInstance windowInstance = context.getWindow();

        if (viewCameraSystem.isDragging())
            following = false;

        if (following && hasPlayer)
            aimAtPlayer();

        syncMapView();
        mapViewStruct.getGlobeView().resolveCamera(windowInstance.getActiveCamera());

        if (strikeWorld(
                windowInstance.getWidth() * EngineSetting.HALF, windowInstance.getHeight() * EngineSetting.HALF,
                dragPosition)) {
            centerX = dragPosition.x;
            centerZ = dragPosition.z;
        }

        handleGlobePress();
        handleGlobeMarkerDrag();

        if (windowInstance.getWidth() > 0 && windowInstance.getHeight() > 0)
            mapManager.resolveView(mapViewStruct);
    }

    private void aimAtPlayer() {

        GlobeUtility.resolveDirection(worldHandle, mapMarkerStruct.getX(), mapMarkerStruct.getZ(), globeDirection);

        aimScratch.set((float) -globeDirection.x, (float) -globeDirection.y, (float) -globeDirection.z);
        viewCameraSystem.getViewCameraState().aim(aimScratch);
        viewCameraSystem.getViewCameraState().getPan().set(0f, 0f, 0f);
    }

    private void handleGlobePress() {

        RawInputHandle rawInputHandle = editorInputSystem.getRawInputHandle();
        float mouseX = rawInputHandle.getMouseX();
        float mouseY = rawInputHandle.getMouseY();

        notePress();

        if (editorInputSystem.isClicked(WorldEditorSetting.WORLD_MAP_BUTTON_PAN)
                && isOverGlobeMarker(mouseX, mouseY)) {
            editorInputSystem.claim(WorldEditorSetting.WORLD_MAP_BUTTON_PAN);
            draggingMarker = true;
            globePressed = false;
        }

        if (releasesClick() && strikeWorld(mouseX, mouseY, dragPosition))
            worldEditorManager.selectBiomeAt(worldHandle, dragPosition.x, dragPosition.z);
    }

    private void handleGlobeMarkerDrag() {

        if (!draggingMarker)
            return;

        RawInputHandle rawInputHandle = editorInputSystem.getRawInputHandle();
        float mouseX = rawInputHandle.getMouseX();
        float mouseY = rawInputHandle.getMouseY();

        if (strikeWorld(mouseX, mouseY, dragPosition)) {
            this.dragX = dragPosition.x;
            this.dragZ = dragPosition.z;
        }

        if (rawInputHandle.isButtonHeld(WorldEditorSetting.WORLD_MAP_BUTTON_PAN))
            return;

        draggingMarker = false;

        if (!isClick(mouseX, mouseY))
            dropMarker();
    }

    private boolean strikeWorld(float screenX, float screenY, Vector3Double out) {

        WindowInstance windowInstance = context.getWindow();

        if (!mapViewStruct.getGlobeView().strike(
                screenX / windowInstance.getWidth() * EngineSetting.CLIP_SPACE_SPAN - 1f,
                screenY / windowInstance.getHeight() * EngineSetting.CLIP_SPACE_SPAN - 1f,
                globeDirection))
            return false;

        GlobeUtility.locateBlock(worldHandle, globeDirection.x, globeDirection.y, globeDirection.z, globeTexelStruct);

        out.set(
                GlobeUtility.faceOriginX(globeTexelStruct.getFace(), GlobeUtility.getFaceBlocks(worldHandle))
                        + globeTexelStruct.getX(),
                0.0,
                globeTexelStruct.getY());

        return true;
    }

    private boolean isOverGlobeMarker(float screenX, float screenY) {

        WindowInstance windowInstance = context.getWindow();

        if (!isShowingPlayer())
            return false;

        GlobeUtility.resolveDirection(worldHandle, mapMarkerStruct.getX(), mapMarkerStruct.getZ(), globeDirection);

        if (!mapViewStruct.getGlobeView().projectSurface(
                globeDirection.x, globeDirection.y, globeDirection.z, windowInstance.getWidth(),
                windowInstance.getHeight()))
            return false;

        float deltaX = screenX - mapViewStruct.getGlobeView().getProjectedX();
        float deltaY = screenY - mapViewStruct.getGlobeView().getProjectedY();
        float radius = WorldEditorSetting.WORLD_MAP_MARKER_GRAB_RADIUS_PIXELS;

        return deltaX * deltaX + deltaY * deltaY <= radius * radius;
    }

    // Pointer \\

    public boolean locatePointer(float screenX, float screenY) {

        if (isShown())
            return strikeWorld(screenX, screenY, pointerPosition);

        pointerPosition.set(screenToWorldX(screenX), 0.0, screenToWorldZ(screenY));

        return true;
    }

    public double getPointerX() {
        return pointerPosition.x;
    }

    public double getPointerZ() {
        return pointerPosition.z;
    }

    public double getPointerLatitude() {
        return GlobeUtility.resolveLatitudeFactor(globeDirection) * EngineSetting.QUARTER_TURN_DEGREES;
    }

    public double getPointerLongitude() {
        return GlobeUtility.resolveLongitudeFraction(globeDirection) * EngineSetting.DEGREES_PER_FULL_ROTATION;
    }

    // View Camera Subject \\

    @Override
    public boolean isShown() {
        return worldHandle != null && worldHandle.isGlobe();
    }

    @Override
    public float getCenter(int axis) {
        return 0f;
    }

    @Override
    public float getBoundingRadius() {
        return WorldEditorSetting.WORLD_MAP_GLOBE_RADIUS;
    }

    @Override
    public float getSurfaceRadius() {
        return starMapSystem.isShown()
                ? WorldEditorSetting.STAR_MAP_SURFACE_RADIUS
                : WorldEditorSetting.WORLD_MAP_GLOBE_RADIUS;
    }

    @Override
    public boolean isAnchored() {
        return true;
    }

    @Override
    public boolean isAimed() {
        return starMapSystem.isShown() || following && hasPlayer;
    }

    // World \\

    private void resolveGrid() {

        GridInstance playingGridInstance = worldEditorManager.findPlayingGrid();
        WorldHandle lastPickedWorldHandle = pickedWorldHandle;

        this.pickedWorldHandle = worldEditorManager.getWorldHandle();
        this.playedWorldHandle = playingGridInstance != null ? playingGridInstance.getWorldHandle() : null;

        if (pickedWorldHandle != lastPickedWorldHandle)
            showPlanet(pickedWorldHandle);

        if (following && playedWorldHandle != null)
            this.shownWorldHandle = playedWorldHandle;

        this.worldHandle = shownWorldHandle != null && worldManager.requestMap(shownWorldHandle)
                ? shownWorldHandle
                : null;
        this.gridInstance = playedWorldHandle != null && playedWorldHandle == worldHandle ? playingGridInstance : null;
        this.voyageSpaceFrameStruct = gridInstance != null
                ? vehicleManager.findVoyageFrame(gridInstance.getFocalEntity())
                : null;
    }

    private void showPlanet(WorldHandle planetWorldHandle) {

        this.shownWorldHandle = planetWorldHandle;
        this.following = following && (playedWorldHandle == null || playedWorldHandle == planetWorldHandle);
        starMapSystem.close();
    }

    private void resolvePlayer() {

        hasPlayer = gridInstance != null && (voyageSpaceFrameStruct == null || starMapSystem.isShown());

        if (hasPlayer)
            mapManager.resolveMarker(gridInstance, mapMarkerStruct);
    }

    // Star Map \\

    private void updateStarMap() {

        GlobeViewStruct globeViewStruct = mapViewStruct.getGlobeView();

        this.draggingMarker = false;
        globeViewStruct.resolveCamera(context.getWindow().getActiveCamera());
        starMapSystem.place(globeViewStruct);
        notePress();

        if (!releasesClick())
            return;

        SpaceBodyStruct pointedSpaceBodyStruct = starMapSystem.findPointed(globeViewStruct);

        if (pointedSpaceBodyStruct == null)
            return;

        this.following = false;
        showPlanet(pointedSpaceBodyStruct.getWorldHandle());
        worldEditorManager.selectPlanet(pointedSpaceBodyStruct.getWorldHandle());
    }

    private void notePress() {

        if (!editorInputSystem.isClicked(WorldEditorSetting.WORLD_MAP_BUTTON_PAN))
            return;

        this.globePressed = true;
        this.pressMouseX = editorInputSystem.getRawInputHandle().getMouseX();
        this.pressMouseY = editorInputSystem.getRawInputHandle().getMouseY();
    }

    private boolean releasesClick() {

        RawInputHandle rawInputHandle = editorInputSystem.getRawInputHandle();

        if (!globePressed || rawInputHandle.isButtonHeld(WorldEditorSetting.WORLD_MAP_BUTTON_PAN))
            return false;

        this.globePressed = false;

        return isClick(rawInputHandle.getMouseX(), rawInputHandle.getMouseY());
    }

    // Input \\

    private void handleZoom() {

        if (!editorInputSystem.isPointerOver())
            return;

        RawInputHandle rawInputHandle = editorInputSystem.getRawInputHandle();
        float scroll = rawInputHandle.getScrollY();

        if (scroll == 0f)
            return;

        double zoomed = clampZoom(blocksPerPixel * Math.pow(WorldEditorSetting.WORLD_MAP_ZOOM_STEP, -scroll));

        if (!following) {
            double pointerX = screenToWorldX(rawInputHandle.getMouseX());
            double pointerZ = screenToWorldZ(rawInputHandle.getMouseY());

            centerX = pointerX + (centerX - pointerX) * zoomed / blocksPerPixel;
            centerZ = pointerZ + (centerZ - pointerZ) * zoomed / blocksPerPixel;
        }

        blocksPerPixel = zoomed;
    }

    private void handlePress() {

        if (!editorInputSystem.isClicked(WorldEditorSetting.WORLD_MAP_BUTTON_PAN))
            return;

        RawInputHandle rawInputHandle = editorInputSystem.getRawInputHandle();

        pressMouseX = rawInputHandle.getMouseX();
        pressMouseY = rawInputHandle.getMouseY();

        if (isOverMarker(pressMouseX, pressMouseY))
            draggingMarker = true;
        else
            panning = true;
    }

    private void handleMarkerDrag() {

        if (!draggingMarker)
            return;

        RawInputHandle rawInputHandle = editorInputSystem.getRawInputHandle();
        float mouseX = rawInputHandle.getMouseX();
        float mouseY = rawInputHandle.getMouseY();

        dragX = WorldWrapUtility.wrapBlockX(worldHandle, screenToWorldX(mouseX));
        dragZ = WorldWrapUtility.wrapBlockZ(worldHandle, screenToWorldZ(mouseY));

        if (rawInputHandle.isButtonHeld(WorldEditorSetting.WORLD_MAP_BUTTON_PAN))
            return;

        draggingMarker = false;

        if (!isClick(mouseX, mouseY))
            dropMarker();
    }

    private void handlePan() {

        RawInputHandle rawInputHandle = editorInputSystem.getRawInputHandle();
        float mouseX = rawInputHandle.getMouseX();
        float mouseY = rawInputHandle.getMouseY();

        if (panning && !rawInputHandle.isButtonHeld(WorldEditorSetting.WORLD_MAP_BUTTON_PAN)) {

            panning = false;

            if (isClick(mouseX, mouseY))
                worldEditorManager.selectBiomeAt(worldHandle, screenToWorldX(mouseX), screenToWorldZ(mouseY));
        }

        if (panning && (mouseX != lastMouseX || mouseY != lastMouseY)) {
            following = false;
            centerX -= (mouseX - lastMouseX) * blocksPerPixel;
            centerZ += (mouseY - lastMouseY) * blocksPerPixel;
        }

        lastMouseX = mouseX;
        lastMouseY = mouseY;
    }

    private boolean isClick(float mouseX, float mouseY) {
        return Math.abs(mouseX - pressMouseX) <= WorldEditorSetting.WORLD_MAP_CLICK_SLOP_PIXELS
                && Math.abs(mouseY - pressMouseY) <= WorldEditorSetting.WORLD_MAP_CLICK_SLOP_PIXELS;
    }

    private double clampZoom(double zoom) {

        WindowInstance windowInstance = context.getWindow();
        double maxBlocksPerPixel = Math.max(
                worldHandle.getWorldScale().x / (double) Math.max(windowInstance.getWidth(), 1),
                worldHandle.getWorldScale().y / (double) Math.max(windowInstance.getHeight(), 1));

        return Math.max(WorldEditorSetting.WORLD_MAP_MIN_BLOCKS_PER_PIXEL, Math.min(maxBlocksPerPixel, zoom));
    }

    // Marker \\

    private boolean isOverMarker(float screenX, float screenY) {

        if (!isShowingPlayer())
            return false;

        float deltaX = screenX - mapViewStruct.worldToScreenX(centerX + WorldWrapUtility.wrappedDelta(
                mapMarkerStruct.getX(), centerX, worldHandle.getWorldScale().x));
        float deltaY = screenY - mapViewStruct.worldToScreenY(centerZ + WorldWrapUtility.wrappedDelta(
                mapMarkerStruct.getZ(), centerZ, worldHandle.getWorldScale().y));
        float radius = WorldEditorSetting.WORLD_MAP_MARKER_GRAB_RADIUS_PIXELS;

        return deltaX * deltaX + deltaY * deltaY <= radius * radius;
    }

    private void dropMarker() {

        WindowInstance windowInstance = gridInstance != null ? gridInstance.getWindowInstance() : null;

        if (windowInstance == null)
            return;

        long blockX = (long) Math.floor(dragX);
        long blockZ = (long) Math.floor(dragZ);

        playerManager.teleportPlayerForWindow(
                windowInstance.getWindowID(),
                Coordinate2Long.pack(
                        (int) Math.floorDiv(blockX, EngineSetting.CHUNK_SIZE),
                        (int) Math.floorDiv(blockZ, EngineSetting.CHUNK_SIZE)),
                (int) Math.floorMod(blockX, EngineSetting.CHUNK_SIZE),
                (int) Math.floorMod(blockZ, EngineSetting.CHUNK_SIZE));
    }

    // Conversion — window pixels, y up, to world blocks and back \\

    public double screenToWorldX(float screenX) {
        return mapViewStruct.screenToWorldX(screenX);
    }

    public double screenToWorldZ(float screenY) {
        return mapViewStruct.screenToWorldZ(screenY);
    }

    // Accessible \\

    public void toggleFollow() {
        following = !following;
    }

    public MapViewStruct getMapView() {
        return mapViewStruct;
    }

    public boolean hasWorld() {
        return worldHandle != null;
    }

    public WorldHandle getWorldHandle() {
        return worldHandle;
    }

    public double getCenterX() {
        return centerX;
    }

    public double getCenterZ() {
        return centerZ;
    }

    public double getBlocksPerPixel() {
        return blocksPerPixel;
    }

    public boolean isFollowing() {
        return following;
    }

    public boolean isShowingDayNight() {
        return worldMapLayerSystem.isShown(WorldMapLayer.DAY_NIGHT);
    }

    public boolean isShowingWeather() {
        return worldMapLayerSystem.isShown(WorldMapLayer.WEATHER);
    }

    public boolean isShowingPlayer() {
        return hasPlayer && worldMapLayerSystem.isShown(WorldMapLayer.PLAYER);
    }

    public boolean hasPlayer() {
        return hasPlayer;
    }

    public double getMarkerX() {
        return draggingMarker ? dragX : mapMarkerStruct.getX();
    }

    public double getMarkerZ() {
        return draggingMarker ? dragZ : mapMarkerStruct.getZ();
    }

    public float getHeadingX() {
        return mapMarkerStruct.getHeadingX();
    }

    public float getHeadingZ() {
        return mapMarkerStruct.getHeadingZ();
    }
}
