package application.bootstrap.entitypipeline.playermanager;

import application.bootstrap.animationpipeline.animation.AnimationClipHandle;
import application.bootstrap.combatpipeline.CombatSetting;
import application.bootstrap.combatpipeline.combatmanager.CombatManager;
import application.bootstrap.entitypipeline.EntitySetting;
import application.bootstrap.entitypipeline.animationtree.AnimationStateHandle;
import application.bootstrap.entitypipeline.entity.EntityInputHandle;
import application.bootstrap.entitypipeline.entity.EntityInstance;
import application.bootstrap.entitypipeline.entity.EntityState;
import application.bootstrap.entitypipeline.entity.EntityStateHandle;
import application.bootstrap.entitypipeline.entitymanager.EntityManager;
import application.bootstrap.entitypipeline.placement.PlacementPreviewStruct;
import application.bootstrap.entitypipeline.placementmanager.PlacementManager;
import application.bootstrap.entitypipeline.player.MenuViewInstance;
import application.bootstrap.entitypipeline.player.PlayerCameraInstance;
import application.bootstrap.entitypipeline.player.PlayerPhotoInstance;
import application.bootstrap.entitypipeline.player.UseTargetStruct;
import application.bootstrap.entitypipeline.remains.RemainsInstance;
import application.bootstrap.entitypipeline.remainsmanager.RemainsManager;
import application.bootstrap.physicspipeline.movementmanager.MovementManager;
import application.bootstrap.renderpipeline.RenderSetting;
import application.bootstrap.renderpipeline.rendermanager.RenderManager;
import application.bootstrap.shaderpipeline.texturemanager.TextureManager;
import application.bootstrap.vehiclepipeline.vehiclemanager.VehicleCargoSystem;
import application.bootstrap.vehiclepipeline.vehiclemanager.VehicleControlSystem;
import application.bootstrap.vehiclepipeline.vehiclemanager.VehicleManager;
import application.bootstrap.vehiclepipeline.vehiclemanager.VehicleRiderSystem;
import application.bootstrap.worldpipeline.blockmanager.BlockManager;
import application.bootstrap.worldpipeline.chunk.ChunkData;
import application.bootstrap.worldpipeline.chunk.ChunkInstance;
import application.bootstrap.worldpipeline.util.WorldPositionUtility;
import application.bootstrap.worldpipeline.util.WorldWrapUtility;
import application.bootstrap.worldpipeline.world.WorldHandle;
import application.bootstrap.worldpipeline.world.WorldPlacementStruct;
import application.bootstrap.worldpipeline.world.WorldPositionStruct;
import application.bootstrap.worldpipeline.worlditem.WorldItemInstance;
import application.bootstrap.worldpipeline.worldmanager.WorldManager;
import application.bootstrap.worldpipeline.worldstreammanager.WorldStreamManager;
import application.kernel.inputpipeline.input.RawInputHandle;
import application.kernel.windowpipeline.window.WindowInstance;
import application.kernel.windowpipeline.windowmanager.WindowManager;
import engine.assets.camera.CameraInstance;
import engine.input.Keys;
import engine.root.EngineSetting;
import engine.root.ManagerPackage;
import engine.util.mathematics.curves.CurveUtility;
import engine.util.mathematics.extras.Coordinate2Long;
import engine.util.mathematics.matrices.Matrix4;
import engine.util.mathematics.vectors.Vector2;
import engine.util.mathematics.vectors.Vector3;
import it.unimi.dsi.fastutil.ints.Int2BooleanOpenHashMap;
import it.unimi.dsi.fastutil.ints.Int2FloatOpenHashMap;
import it.unimi.dsi.fastutil.ints.Int2ObjectOpenHashMap;
import it.unimi.dsi.fastutil.ints.IntArrayList;
import it.unimi.dsi.fastutil.objects.ReferenceOpenHashSet;

public class PlayerManager extends ManagerPackage {

    /*
     * Owns and drives each window's player entity and camera. The camera
     * trails the eye at a smoothed third-person distance that scroll and the
     * first-person toggle adjust, FollowCameraBranch holding it in front of any
     * ground or wall in the way; gameplay always aims from the eye. Closing
     * in, FirstPersonBranch seats the camera at the posed head's eyes and
     * bends and twists the chest after the look, the feet staying planted
     * while a still player looks around, and CameraShakeBranch shakes the view
     * with the jolts the player takes while it is in play. Only the hovered
     * window's player updates, gated on its menu lock. Also handles
     * free-camera flight, rerolls, spawn verification, standing the player
     * before somebody to talk to through PlayerStandBranch, and
     * character-creator previews, and advances the player's animation after movement each frame.
     * despawnPlayer() mirrors spawnPlayer(), forgetting every per-window entry
     * and taking the player out of the world when its window closes. After
     * movement the player's input reaches the world through PlacementManager
     * and its fighting — attacks, aiming and blocking — through CombatManager,
     * the side of each read from the player's step by PlayerGestureSystem; a
     * raised guard or a stagger holds the player to a walk and an attack keeps
     * it from sprinting. Behind a raised guard the view turns slower. Aboard a
     * vehicle the view turns with the deck, a player at the helm steers with
     * its sideways input, and the activate binding works the vehicle control
     * the player faces before it reaches PlacementManager. A teleported player
     * lets go of any vehicle and is dropped onto the ground of the column it
     * was sent to, by the same check that verifies a spawn. A held window's
     * player and camera are left exactly as something else places them — a
     * recording playing back — until the hold is let go. While a window's main
     * menu looks out over the world, hovered or not, MenuViewBranch seats its
     * camera at one of the world's hand-placed cameras, the player carried to
     * that camera's column and dropped onto its ground by the same check, so
     * the world streams around the view and the camera never starts inside the
     * ground. Each window's player position reaches its draw through a window
     * draw step added to RenderManager. Players are carried between planets by
     * PlayerTravelBranch. A performing window's player stands still with its
     * hands held from the world, its input cleared each frame, while it still
     * falls, animates and looks around; it is not in play, so nothing else
     * reads its bindings.
     */

    // Internal
    private MovementManager movementManager;
    private EntityManager entityManager;
    private BlockManager blockManager;
    private WorldManager worldManager;
    private WorldStreamManager worldStreamManager;
    private WindowManager windowManager;
    private RenderManager renderManager;

    // Systems
    private PlayerInputSystem playerInputSystem;
    private PlayerBufferSystem playerBufferSystem;
    private FirstPersonBranch firstPersonBranch;
    private FollowCameraBranch followCameraBranch;
    private PlayerStandBranch playerStandBranch;
    private CameraShakeBranch cameraShakeBranch;
    private MenuViewBranch menuViewBranch;
    private PhotoCameraBranch photoCameraBranch;
    private PlayerTravelBranch playerTravelBranch;
    private PlacementManager placementManager;
    private CombatManager combatManager;
    private RemainsManager remainsManager;
    private VehicleControlSystem vehicleControlSystem;
    private VehicleRiderSystem vehicleRiderSystem;
    private VehicleManager vehicleManager;
    private VehicleCargoSystem vehicleCargoSystem;
    private TextureManager textureManager;

    // Per-window
    private Int2ObjectOpenHashMap<EntityInstance> windowID2Player;
    private ReferenceOpenHashSet<EntityInstance> players;
    private Int2ObjectOpenHashMap<CameraInstance> windowID2Camera;
    private Int2ObjectOpenHashMap<RawInputHandle> windowID2RawInput;
    private Int2ObjectOpenHashMap<WindowInstance> windowID2Window;
    private Int2ObjectOpenHashMap<PlayerCameraInstance> windowID2CameraState;
    private Int2BooleanOpenHashMap windowID2VerifyPlayerPosition;
    private Int2BooleanOpenHashMap windowID2FreeCamera;
    private Int2BooleanOpenHashMap windowID2Held;
    private Int2BooleanOpenHashMap windowID2Performing;

    // Photo
    private Int2ObjectOpenHashMap<PlayerPhotoInstance> windowID2Photo;

    // Per-window zoom
    private Int2FloatOpenHashMap windowID2ZoomDistance;
    private Int2FloatOpenHashMap windowID2ZoomTarget;

    // First Person
    private Int2BooleanOpenHashMap windowID2FirstPersonToggled;
    private Int2FloatOpenHashMap windowID2PreFirstPersonZoomTarget;

    // Character Preview
    private Int2BooleanOpenHashMap windowID2CharacterPreview;
    private Int2FloatOpenHashMap windowID2CharacterPreviewYaw;
    private Int2FloatOpenHashMap windowID2CharacterPreviewOrbit;

    // Preview Camera
    private Int2ObjectOpenHashMap<int[]> windowID2PreviewFocus;
    private Int2FloatOpenHashMap windowID2PreviewZoom;
    private Int2FloatOpenHashMap windowID2PreviewTurnSeconds;

    // Framing
    private Int2ObjectOpenHashMap<Vector3> windowID2PreviewFraming;

    // Menu View
    private Int2ObjectOpenHashMap<MenuViewInstance> windowID2MenuView;
    private IntArrayList menuViewWindowIDs;

    // Scratch
    private Vector3 cameraPosition;
    private Vector3 cameraOffset;
    private Vector3 eyePosition;
    private Vector3 facingDirection;
    private Vector3 viewDirection;
    private Vector3 focusCenter;
    private Vector3 focusPoint;
    private Vector3 focusCamera;
    private Vector2 turnScratch;

    // Internal \\

    @Override
    protected void create() {

        this.playerInputSystem = create(PlayerInputSystem.class);
        create(PlayerGestureSystem.class);
        this.playerBufferSystem = create(PlayerBufferSystem.class);
        this.firstPersonBranch = create(FirstPersonBranch.class);
        this.followCameraBranch = create(FollowCameraBranch.class);
        this.playerStandBranch = create(PlayerStandBranch.class);
        this.cameraShakeBranch = create(CameraShakeBranch.class);
        this.menuViewBranch = create(MenuViewBranch.class);
        this.photoCameraBranch = create(PhotoCameraBranch.class);
        this.playerTravelBranch = create(PlayerTravelBranch.class);
        this.placementManager = create(PlacementManager.class);

        this.windowID2Player = new Int2ObjectOpenHashMap<>();
        this.players = new ReferenceOpenHashSet<>();
        this.windowID2Camera = new Int2ObjectOpenHashMap<>();
        this.windowID2RawInput = new Int2ObjectOpenHashMap<>();
        this.windowID2Window = new Int2ObjectOpenHashMap<>();
        this.windowID2CameraState = new Int2ObjectOpenHashMap<>();
        this.windowID2VerifyPlayerPosition = new Int2BooleanOpenHashMap();
        this.windowID2FreeCamera = new Int2BooleanOpenHashMap();
        this.windowID2Held = new Int2BooleanOpenHashMap();
        this.windowID2Performing = new Int2BooleanOpenHashMap();
        this.windowID2Photo = new Int2ObjectOpenHashMap<>();

        this.windowID2ZoomDistance = new Int2FloatOpenHashMap();
        this.windowID2ZoomTarget = new Int2FloatOpenHashMap();

        this.windowID2FirstPersonToggled = new Int2BooleanOpenHashMap();
        this.windowID2PreFirstPersonZoomTarget = new Int2FloatOpenHashMap();

        this.windowID2CharacterPreview = new Int2BooleanOpenHashMap();
        this.windowID2CharacterPreviewYaw = new Int2FloatOpenHashMap();
        this.windowID2CharacterPreviewOrbit = new Int2FloatOpenHashMap();
        this.windowID2PreviewFocus = new Int2ObjectOpenHashMap<>();
        this.windowID2PreviewZoom = new Int2FloatOpenHashMap();
        this.windowID2PreviewTurnSeconds = new Int2FloatOpenHashMap();
        this.windowID2PreviewFraming = new Int2ObjectOpenHashMap<>();

        this.windowID2MenuView = new Int2ObjectOpenHashMap<>();
        this.menuViewWindowIDs = new IntArrayList();

        this.cameraPosition = new Vector3();
        this.cameraOffset = new Vector3();
        this.eyePosition = new Vector3();
        this.facingDirection = new Vector3();
        this.viewDirection = new Vector3();
        this.focusCenter = new Vector3();
        this.focusPoint = new Vector3();
        this.focusCamera = new Vector3();
        this.turnScratch = new Vector2();
    }

    @Override
    protected void get() {

        this.movementManager = get(MovementManager.class);
        this.entityManager = get(EntityManager.class);
        this.blockManager = get(BlockManager.class);
        this.worldManager = get(WorldManager.class);
        this.worldStreamManager = get(WorldStreamManager.class);
        this.windowManager = get(WindowManager.class);
        this.renderManager = get(RenderManager.class);
        this.combatManager = get(CombatManager.class);
        this.remainsManager = get(RemainsManager.class);
        this.vehicleControlSystem = get(VehicleControlSystem.class);
        this.vehicleRiderSystem = get(VehicleRiderSystem.class);
        this.vehicleManager = get(VehicleManager.class);
        this.vehicleCargoSystem = get(VehicleCargoSystem.class);
        this.textureManager = get(TextureManager.class);
    }

    @Override
    protected void awake() {
        renderManager.addWindowDrawStep(this::pushPlayerPositionForWindow);
    }

    @Override
    protected void update() {

        if (windowID2Player.isEmpty())
            return;

        playerTravelBranch.keepMaps(windowID2Player);
        playerTravelBranch.advance();
        pushStreamViewer();
        updateMenuViews();

        WindowInstance windowInstance = windowManager.getHoveredWindow();

        if (windowInstance == null)
            return;

        int windowID = windowInstance.getWindowID();
        EntityInstance entityInstance = windowID2Player.get(windowID);
        CameraInstance cameraInstance = windowID2Camera.get(windowID);
        RawInputHandle rawInputHandle = windowID2RawInput.get(windowID);

        if (entityInstance == null || cameraInstance == null || rawInputHandle == null || windowID2Held.get(windowID)
                || windowID2MenuView.containsKey(windowID))
            return;

        calculatePlayerPosition(windowID, entityInstance, cameraInstance, rawInputHandle);
    }

    // Streaming \\

    private void pushStreamViewer() {

        WindowInstance windowInstance = windowManager.getMainWindow();

        if (windowInstance == null)
            return;

        int windowID = windowInstance.getWindowID();
        EntityInstance entityInstance = windowID2Player.get(windowID);
        CameraInstance cameraInstance = windowID2Camera.get(windowID);

        if (entityInstance == null || cameraInstance == null)
            return;

        WorldPositionStruct worldPositionStruct = entityInstance.getWorldPositionStruct();
        long chunkCoordinate = worldPositionStruct.getChunkCoordinate();
        Vector2 velocity = entityInstance.getEntityStateHandle().getHorizontalVelocity();
        float viewerX = Coordinate2Long.unpackX(chunkCoordinate) * EngineSetting.CHUNK_SIZE
                + worldPositionStruct.getPosition().x;
        float viewerZ = Coordinate2Long.unpackY(chunkCoordinate) * EngineSetting.CHUNK_SIZE
                + worldPositionStruct.getPosition().z;

        textureManager.pushTextureStreamViewer(
                viewerX,
                viewerZ,
                velocity.x,
                velocity.y,
                cameraInstance.getFOV(),
                windowInstance.getHeight());
    }

    // Spawn \\

    public EntityInstance spawnPlayer(
            WindowInstance windowInstance,
            RawInputHandle rawInputHandle,
            WorldHandle worldHandle) {

        worldManager.openMap(worldHandle);

        EntityInstance entityInstance = entityManager.spawnEntity(EntitySetting.DEFAULT_PLAYER_RACE, worldHandle);
        int windowID = windowInstance.getWindowID();
        PlayerCameraInstance playerCameraInstance = create(PlayerCameraInstance.class);

        playerCameraInstance.constructor();
        windowID2Player.put(windowID, entityInstance);
        players.add(entityInstance);
        windowID2Camera.put(windowID, windowInstance.getActiveCamera());
        windowID2RawInput.put(windowID, rawInputHandle);
        windowID2Window.put(windowID, windowInstance);
        windowID2CameraState.put(windowID, playerCameraInstance);
        windowID2VerifyPlayerPosition.put(windowID, true);
        windowID2FreeCamera.put(windowID, false);
        windowID2Held.put(windowID, false);
        windowID2Performing.put(windowID, false);
        windowID2ZoomDistance.put(windowID, EntitySetting.CAMERA_ZOOM_DEFAULT);
        windowID2ZoomTarget.put(windowID, EntitySetting.CAMERA_ZOOM_DEFAULT);
        windowID2FirstPersonToggled.put(windowID, false);
        windowID2PreFirstPersonZoomTarget.put(windowID, EntitySetting.CAMERA_ZOOM_DEFAULT);
        windowID2CharacterPreview.put(windowID, false);
        windowID2CharacterPreviewYaw.put(windowID, 0f);
        windowID2CharacterPreviewOrbit.put(windowID, 0f);
        windowID2PreviewZoom.put(windowID, 0f);
        windowID2PreviewTurnSeconds.put(windowID, EntitySetting.CHARACTER_PREVIEW_RELEASE_SECONDS);

        return entityInstance;
    }

    public void despawnPlayer(WindowInstance windowInstance) {

        int windowID = windowInstance.getWindowID();
        EntityInstance entityInstance = windowID2Player.remove(windowID);

        players.remove(entityInstance);
        windowID2Camera.remove(windowID);
        windowID2RawInput.remove(windowID);
        windowID2Window.remove(windowID);
        windowID2CameraState.remove(windowID);
        windowID2VerifyPlayerPosition.remove(windowID);
        windowID2FreeCamera.remove(windowID);
        windowID2Held.remove(windowID);
        windowID2Performing.remove(windowID);
        windowID2Photo.remove(windowID);
        windowID2ZoomDistance.remove(windowID);
        windowID2ZoomTarget.remove(windowID);
        windowID2FirstPersonToggled.remove(windowID);
        windowID2PreFirstPersonZoomTarget.remove(windowID);
        windowID2CharacterPreview.remove(windowID);
        windowID2CharacterPreviewYaw.remove(windowID);
        windowID2CharacterPreviewOrbit.remove(windowID);
        windowID2PreviewFocus.remove(windowID);
        windowID2PreviewZoom.remove(windowID);
        windowID2PreviewTurnSeconds.remove(windowID);
        windowID2PreviewFraming.remove(windowID);
        endMenuView(windowID);

        if (entityInstance != null) {
            remainsManager.release(entityInstance);
            entityManager.despawnEntity(entityInstance);
        }
    }

    // Character \\

    public void rerollPlayerForWindow(int windowID) {

        EntityInstance entityInstance = windowID2Player.get(windowID);

        entityManager.rerollEntity(entityInstance);
        worldStreamManager.restartChartFor(entityInstance);
        verifyPlayerPositionForWindow(windowID);
    }

    public void verifyPlayerPositionForWindow(int windowID) {
        windowID2VerifyPlayerPosition.put(windowID, true);
    }

    public void setFreeCameraForWindow(int windowID, boolean freeCamera) {

        if (windowID2FreeCamera.get(windowID) == freeCamera)
            return;

        windowID2FreeCamera.put(windowID, freeCamera);

        if (!freeCamera)
            verifyPlayerPositionForWindow(windowID);
    }

    // Photo Mode \\

    public void beginPhotoMode(int windowID) {

        CameraInstance cameraInstance = windowID2Camera.get(windowID);

        if (cameraInstance == null || windowID2Photo.containsKey(windowID))
            return;

        PlayerPhotoInstance playerPhotoInstance = create(PlayerPhotoInstance.class);

        playerPhotoInstance.constructor(cameraInstance.getPosition());
        windowID2Photo.put(windowID, playerPhotoInstance);
    }

    public void endPhotoMode(int windowID) {
        windowID2Photo.remove(windowID);
    }

    public boolean isPhotoModeForWindow(int windowID) {
        return windowID2Photo.containsKey(windowID);
    }

    public void setPhotoPose(int windowID, AnimationClipHandle animationClipHandle) {

        PlayerPhotoInstance playerPhotoInstance = windowID2Photo.get(windowID);
        EntityInstance entityInstance = windowID2Player.get(windowID);

        if (playerPhotoInstance == null || entityInstance == null)
            return;

        playerPhotoInstance.setPose(animationClipHandle != null
                && animationClipHandle.getRigHandle() == entityInstance.getAnimationStateHandle().getRigHandle()
                ? animationClipHandle
                : null);
    }

    public void setPhotoPlayerHidden(int windowID, boolean hidden) {

        PlayerPhotoInstance playerPhotoInstance = windowID2Photo.get(windowID);

        if (playerPhotoInstance != null)
            playerPhotoInstance.setPlayerHidden(hidden);
    }

    public boolean isPhotoPlayerHiddenForWindow(int windowID) {

        PlayerPhotoInstance playerPhotoInstance = windowID2Photo.get(windowID);

        return playerPhotoInstance != null && playerPhotoInstance.isPlayerHidden();
    }

    private void strikePhotoPose(EntityInstance entityInstance, AnimationClipHandle animationClipHandle) {

        entityInstance.getAnimationStateHandle().poseClip(animationClipHandle, 0f);

        if (entityInstance.getAppearanceHandle() != null)
            entityInstance.getAppearanceHandle().followPose(0f);
    }

    private void updatePhoto(
            PlayerPhotoInstance playerPhotoInstance,
            EntityInstance entityInstance,
            CameraInstance cameraInstance,
            RawInputHandle rawInputHandle,
            boolean inputLocked) {

        if (playerPhotoInstance.getPose() != null)
            strikePhotoPose(entityInstance, playerPhotoInstance.getPose());
        else
            entityInstance.updateAnimation(0f);

        resolveEyePosition(entityInstance);

        if (inputLocked) {
            entityInstance.getEntityInputHandle().clear();
            return;
        }

        playerInputSystem.translate(rawInputHandle, entityInstance.getEntityInputHandle());
        photoCameraBranch.fly(entityInstance, playerPhotoInstance, eyePosition, cameraInstance);
    }

    // Hold \\

    public void setHeldForWindow(int windowID, boolean held) {
        windowID2Held.put(windowID, held);
    }

    // Perform \\

    public void setPerformingForWindow(int windowID, boolean performing) {
        windowID2Performing.put(windowID, performing);
    }

    public boolean isPerformingForWindow(int windowID) {
        return windowID2Performing.get(windowID);
    }

    // Teleport \\

    public void teleportPlayerForWindow(int windowID, long chunkCoordinate, int blockX, int blockZ) {

        EntityInstance entityInstance = windowID2Player.get(windowID);

        if (entityInstance == null)
            return;

        WorldPositionStruct worldPositionStruct = entityInstance.getWorldPositionStruct();
        EntityStateHandle entityStateHandle = entityInstance.getEntityStateHandle();

        vehicleManager.releaseEntity(entityInstance);
        worldPositionStruct.getPosition().set(
                blockX,
                EngineSetting.WORLD_HEIGHT * EngineSetting.CHUNK_SIZE - 1,
                blockZ);
        worldPositionStruct.setChunkCoordinate(
                WorldWrapUtility.wrapAroundWorld(entityInstance.getWorldHandle(), chunkCoordinate));
        worldStreamManager.restartChartFor(entityInstance);
        entityStateHandle.getGravityVelocity().set(0f);
        entityStateHandle.getHorizontalVelocity().set(0f);

        verifyPlayerPositionForWindow(windowID);
        playerBufferSystem.updatePlayerPosition(worldPositionStruct);
    }

    public void teleportPlayerToColumn(int windowID, long blockX, long blockZ) {
        teleportPlayerForWindow(
                windowID,
                Coordinate2Long.pack(
                        (int) Math.floorDiv(blockX, EngineSetting.CHUNK_SIZE),
                        (int) Math.floorDiv(blockZ, EngineSetting.CHUNK_SIZE)),
                (int) Math.floorMod(blockX, EngineSetting.CHUNK_SIZE),
                (int) Math.floorMod(blockZ, EngineSetting.CHUNK_SIZE));
    }

    public void standPlayerBefore(int windowID, EntityInstance entityInstance) {

        EntityInstance playerEntityInstance = windowID2Player.get(windowID);
        CameraInstance cameraInstance = windowID2Camera.get(windowID);

        vehicleManager.releaseEntity(playerEntityInstance);
        playerStandBranch.standBefore(playerEntityInstance, entityInstance, cameraInstance);
        windowID2VerifyPlayerPosition.put(windowID, false);
        holdFirstPerson(windowID);
        seatCamera(
                playerEntityInstance, cameraInstance, windowID2CameraState.get(windowID),
                EntitySetting.CAMERA_ZOOM_MIN);
        playerBufferSystem.updatePlayerPosition(playerEntityInstance.getWorldPositionStruct());
    }

    // Travel \\

    public void sendPlayerForWindow(int windowID, WorldHandle worldHandle) {
        playerTravelBranch.send(windowID, worldHandle);
    }

    public void enterWorld(EntityInstance entityInstance, WorldHandle worldHandle) {
        playerTravelBranch.enterWorld(entityInstance, worldHandle);
    }

    public void crossTo(EntityInstance entityInstance, WorldHandle worldHandle) {
        playerTravelBranch.crossTo(entityInstance, worldHandle);
    }

    // Menu View \\

    public void beginMenuView(int windowID) {

        EntityInstance entityInstance = windowID2Player.get(windowID);

        if (entityInstance == null || windowID2MenuView.containsKey(windowID))
            return;

        MenuViewInstance menuViewInstance = create(MenuViewInstance.class);

        menuViewInstance.constructor(menuViewBranch.chooseCamera(entityInstance));
        windowID2MenuView.put(windowID, menuViewInstance);
        menuViewWindowIDs.add(windowID);
    }

    public void endMenuView(int windowID) {
        if (windowID2MenuView.remove(windowID) != null)
            menuViewWindowIDs.rem(windowID);
    }

    public void pinMenuCamera(WorldPlacementStruct worldPlacementStruct) {
        menuViewBranch.pin(worldPlacementStruct);
    }

    public boolean isMenuViewForWindow(int windowID) {
        return windowID2MenuView.containsKey(windowID);
    }

    private void updateMenuViews() {
        for (int i = 0; i < menuViewWindowIDs.size(); i++)
            updateMenuView(menuViewWindowIDs.getInt(i));
    }

    private void updateMenuView(int windowID) {

        if (windowID2Held.get(windowID))
            return;

        EntityInstance entityInstance = windowID2Player.get(windowID);
        CameraInstance cameraInstance = windowID2Camera.get(windowID);
        MenuViewInstance menuViewInstance = windowID2MenuView.get(windowID);
        WorldPlacementStruct worldPlacementStruct = menuViewBranch.resolveCamera(menuViewInstance);

        if (!menuViewInstance.isAnchoredAt(worldPlacementStruct.getWorldX(), worldPlacementStruct.getWorldZ())) {
            teleportPlayerToColumn(windowID, worldPlacementStruct.getWorldX(), worldPlacementStruct.getWorldZ());
            menuViewInstance.anchor(worldPlacementStruct.getWorldX(), worldPlacementStruct.getWorldZ());
        }

        cameraShakeBranch.calm(cameraInstance, windowID2CameraState.get(windowID));

        if (windowID2VerifyPlayerPosition.get(windowID))
            windowID2VerifyPlayerPosition.put(
                    windowID,
                    verifyPlayerPosition(entityInstance, entityInstance.getWorldPositionStruct()));

        menuViewBranch.seat(entityInstance, cameraInstance, worldPlacementStruct);
    }

    // Player \\

    private void calculatePlayerPosition(
            int windowID,
            EntityInstance entityInstance,
            CameraInstance cameraInstance,
            RawInputHandle rawInputHandle) {

        WorldPositionStruct worldPositionStruct = entityInstance.getWorldPositionStruct();
        PlayerCameraInstance playerCameraInstance = windowID2CameraState.get(windowID);
        boolean verifyPlayerPosition = windowID2VerifyPlayerPosition.get(windowID);

        if (verifyPlayerPosition) {
            cameraShakeBranch.calm(cameraInstance, playerCameraInstance);
            verifyPlayerPosition = verifyPlayerPosition(entityInstance, worldPositionStruct);
            windowID2VerifyPlayerPosition.put(windowID, verifyPlayerPosition);
            return;
        }

        if (windowID2CharacterPreview.get(windowID)) {
            cameraShakeBranch.calm(cameraInstance, playerCameraInstance);
            updateCharacterPreview(windowID, entityInstance, cameraInstance);
            return;
        }

        PlayerPhotoInstance playerPhotoInstance = windowID2Photo.get(windowID);

        if (playerPhotoInstance != null) {
            cameraShakeBranch.calm(cameraInstance, playerCameraInstance);
            updatePhoto(playerPhotoInstance, entityInstance, cameraInstance, rawInputHandle,
                    windowID2Window.get(windowID).getMenuListHandle().isInputLocked());
            return;
        }

        turnWithDeck(entityInstance, cameraInstance);

        if (windowID2Window.get(windowID).getMenuListHandle().isInputLocked()) {
            cameraShakeBranch.calm(cameraInstance, playerCameraInstance);
            return;
        }

        EntityInputHandle entityInputHandle = entityInstance.getEntityInputHandle();
        boolean firstPerson = isFirstPerson(windowID);

        if (windowID2Performing.get(windowID))
            entityInputHandle.clear();
        else
            playerInputSystem.translate(rawInputHandle, entityInputHandle);

        entityInputHandle.setStrafe(firstPerson);
        entityInputHandle.setTwist(firstPerson && !combatManager.isEngaged(entityInstance));

        if (windowID2FreeCamera.get(windowID)) {
            cameraShakeBranch.calm(cameraInstance, playerCameraInstance);
            calculateFreeCameraPosition(entityInstance, cameraInstance);
            return;
        }

        vehicleControlSystem.steer(entityInstance);
        movementManager.writeMovementState(
                entityInstance,
                combatManager.isSlowed(entityInstance) || remainsManager.isDragSlowed(entityInstance),
                combatManager.isAttacking(entityInstance));
        movementManager.move(entityInstance);

        float zoomDistance = updateZoom(windowID, rawInputHandle);

        seatCamera(entityInstance, cameraInstance, playerCameraInstance, zoomDistance);
        cameraShakeBranch.update(entityInstance, cameraInstance, playerCameraInstance);

        boolean activated = entityInputHandle.isActivateAction()
                && vehicleControlSystem.activate(entityInstance, eyePosition, cameraInstance.getDirection());

        vehicleControlSystem.fire(entityInstance, eyePosition, cameraInstance.getDirection());
        placementManager.update(
                entityInstance,
                eyePosition,
                cameraInstance.getDirection(),
                entityInputHandle.isPrimaryAction(),
                entityInputHandle.isActivateAction() && !activated);
        combatManager.control(entityInstance);

        if (entityInputHandle.isDragAction())
            remainsManager.drag(entityInstance, eyePosition, cameraInstance.getDirection());

        playerBufferSystem.updatePlayerPosition(worldPositionStruct);
    }

    private void seatCamera(
            EntityInstance entityInstance,
            CameraInstance cameraInstance,
            PlayerCameraInstance playerCameraInstance,
            float zoomDistance) {

        float eyeBlend = firstPersonBranch.resolveEyeBlend(
                followCameraBranch.resolveShownDistance(playerCameraInstance, zoomDistance));

        firstPersonBranch.pose(entityInstance, eyeBlend);
        entityInstance.updateAnimation(internal.getDeltaTime());

        resolveEyePosition(entityInstance);

        firstPersonBranch.resolveCameraOrigin(entityInstance, eyeBlend, eyePosition, cameraPosition);
        followCameraBranch.trail(entityInstance, cameraInstance, playerCameraInstance, cameraPosition, zoomDistance);
    }

    private void calculateFreeCameraPosition(EntityInstance entityInstance, CameraInstance cameraInstance) {

        movementManager.fly(entityInstance);

        resolveEyePosition(entityInstance);
        cameraInstance.setPosition(eyePosition);

        playerBufferSystem.updatePlayerPosition(entityInstance.getWorldPositionStruct());
    }

    private void resolveEyePosition(EntityInstance entityInstance) {
        entityInstance.getEyePosition(eyePosition);
    }

    private void turnWithDeck(EntityInstance entityInstance, CameraInstance cameraInstance) {

        float turn = vehicleRiderSystem.takeTurn(entityInstance);

        if (turn != 0f)
            cameraInstance.setRotation(turnScratch.set(-(float) Math.toDegrees(turn), 0f));
    }

    // Character Preview \\

    public void beginCharacterPreview(int windowID) {

        Vector3 direction = windowID2Camera.get(windowID).getDirection();

        windowID2CharacterPreviewYaw.put(windowID, (float) Math.atan2(-direction.x, -direction.z));
        windowID2CharacterPreviewOrbit.put(windowID, 0f);
        windowID2PreviewFocus.remove(windowID);
        windowID2PreviewZoom.put(windowID, 0f);
        windowID2PreviewTurnSeconds.put(windowID, EntitySetting.CHARACTER_PREVIEW_RELEASE_SECONDS);
        windowID2CharacterPreview.put(windowID, true);
    }

    public void endCharacterPreview(int windowID) {

        if (!windowID2CharacterPreview.get(windowID))
            return;

        windowID2CharacterPreview.put(windowID, false);
        windowID2PreviewFraming.remove(windowID);
        windowID2PreviewFocus.remove(windowID);
        windowID2Camera.get(windowID).setDirection(resolvePreviewFacing(windowID));
    }

    public void frameCharacterPreview(int windowID, float centerX, float centerY, float heightShare) {

        Vector3 framing = windowID2PreviewFraming.get(windowID);

        if (framing == null) {
            framing = new Vector3();
            windowID2PreviewFraming.put(windowID, framing);
        }

        framing.set(centerX, centerY, heightShare);
    }

    public boolean isCharacterPreview(int windowID) {
        return windowID2CharacterPreview.get(windowID);
    }

    public void rotateCharacterPreview(int windowID, float degrees) {

        windowID2CharacterPreviewOrbit.put(
                windowID,
                windowID2CharacterPreviewOrbit.get(windowID) + (float) Math.toRadians(degrees));
        windowID2PreviewTurnSeconds.put(windowID, 0f);
    }

    public void focusCharacterPreview(int windowID, int[] bones) {
        if (bones == null || bones.length == 0)
            windowID2PreviewFocus.remove(windowID);
        else
            windowID2PreviewFocus.put(windowID, bones);
    }

    private Vector3 resolvePreviewFacing(int windowID) {

        float yaw = windowID2CharacterPreviewYaw.get(windowID);

        return facingDirection.set((float) Math.sin(yaw), 0f, (float) Math.cos(yaw));
    }

    private Vector3 resolvePreviewView(int windowID) {

        float yaw = windowID2CharacterPreviewYaw.get(windowID) + windowID2CharacterPreviewOrbit.get(windowID);

        return viewDirection.set((float) Math.sin(yaw), 0f, (float) Math.cos(yaw));
    }

    private void updateCharacterPreview(int windowID, EntityInstance entityInstance, CameraInstance cameraInstance) {

        easePreviewZoom(windowID, internal.getDeltaTime());

        Vector3 facing = resolvePreviewFacing(windowID);
        Vector3 view = resolvePreviewView(windowID);
        EntityStateHandle entityStateHandle = entityInstance.getEntityStateHandle();
        EntityInputHandle entityInputHandle = entityInstance.getEntityInputHandle();

        entityStateHandle.setMovementState(EntityState.IDLE);
        entityStateHandle.setSpeed(0f, 0f);
        entityInputHandle.setFacingDirection(facing.x, 0f, facing.z);
        entityInputHandle.setStrafe(true);
        entityInputHandle.setTwist(false);

        movementManager.face(entityInstance);
        firstPersonBranch.pose(entityInstance, 0f);
        entityInstance.updateAnimation(internal.getDeltaTime());

        Vector3 framing = windowID2PreviewFraming.get(windowID);

        if (framing != null) {
            placePreviewCamera(windowID, entityInstance, cameraInstance, view,
                    placeFramedPreviewCamera(entityInstance, cameraInstance, view, framing));
            playerBufferSystem.updatePlayerPosition(entityInstance.getWorldPositionStruct());
            return;
        }

        Vector3 size = entityInstance.getSize();
        float lateral = EntitySetting.CHARACTER_PREVIEW_LATERAL_OFFSET;
        float distance = EntitySetting.CHARACTER_PREVIEW_DISTANCE;
        float lift = EntitySetting.CHARACTER_PREVIEW_LIFT;

        cameraPosition.set(entityInstance.getWorldPositionStruct().getPosition());
        cameraPosition.add(
                size.x * EngineSetting.HALF - view.z * lateral,
                size.y * EntitySetting.CHARACTER_PREVIEW_FOCUS_HEIGHT,
                size.z * EngineSetting.HALF + view.x * lateral);
        cameraPosition.add(view.x * distance, lift, view.z * distance);

        cameraOffset.set(-view.x * distance, -lift, -view.z * distance);

        placePreviewCamera(windowID, entityInstance, cameraInstance, view, lateral / distance);
        playerBufferSystem.updatePlayerPosition(entityInstance.getWorldPositionStruct());
    }

    private void placePreviewCamera(
            int windowID,
            EntityInstance entityInstance,
            CameraInstance cameraInstance,
            Vector3 view,
            float lateralShare) {

        int[] bones = windowID2PreviewFocus.get(windowID);
        float zoom = windowID2PreviewZoom.get(windowID);

        if (bones != null && zoom > 0f) {

            float distance = resolveFocus(entityInstance,
                    bones) / (float) Math.sin(Math.toRadians(cameraInstance.getFOV()) * EngineSetting.HALF_DOUBLE);
            float lateral = lateralShare * distance;
            float blend = CurveUtility.smoothstep(zoom);

            focusPoint.set(focusCenter).add(-view.z * lateral, 0f, view.x * lateral);
            focusCamera.set(focusPoint).add(view.x * distance, 0f, view.z * distance);

            cameraOffset.add(cameraPosition);
            cameraOffset.add(
                    (focusPoint.x - cameraOffset.x) * blend,
                    (focusPoint.y - cameraOffset.y) * blend,
                    (focusPoint.z - cameraOffset.z) * blend);
            cameraPosition.add(
                    (focusCamera.x - cameraPosition.x) * blend,
                    (focusCamera.y - cameraPosition.y) * blend,
                    (focusCamera.z - cameraPosition.z) * blend);
            cameraOffset.subtract(cameraPosition);
        }

        cameraInstance.setPosition(cameraPosition);
        cameraInstance.setDirection(cameraOffset);
    }

    private float resolveFocus(EntityInstance entityInstance, int[] bones) {

        AnimationStateHandle animationStateHandle = entityInstance.getAnimationStateHandle();

        focusCenter.set(0f, 0f, 0f);

        for (int i = 0; i < bones.length; i++) {
            resolveBonePoint(entityInstance, animationStateHandle, bones[i], focusPoint);
            focusCenter.add(focusPoint);
        }

        focusCenter.multiply(1f / bones.length);

        float radius = 0f;

        for (int i = 0; i < bones.length; i++) {
            resolveBonePoint(entityInstance, animationStateHandle, bones[i], focusPoint);
            radius = Math.max(radius, focusPoint.subtract(focusCenter).length());
        }

        return Math.max(
                EntitySetting.CHARACTER_PREVIEW_ZOOM_RADIUS_MIN,
                radius + EntitySetting.CHARACTER_PREVIEW_ZOOM_MARGIN);
    }

    private void resolveBonePoint(
            EntityInstance entityInstance,
            AnimationStateHandle animationStateHandle,
            int bone,
            Vector3 out) {

        Matrix4 world = animationStateHandle.getWorldMatrix(bone);

        entityInstance.getModelPoint(world.getM03(), world.getM13(), world.getM23(), out);
    }

    private void easePreviewZoom(int windowID, float deltaTime) {

        float seconds = windowID2PreviewTurnSeconds.get(windowID) + deltaTime;
        boolean turning = seconds < EntitySetting.CHARACTER_PREVIEW_RELEASE_SECONDS;
        boolean focused = windowID2PreviewFocus.containsKey(windowID);
        float zoom = windowID2PreviewZoom.get(windowID);
        float target = focused && !turning ? 1f : 0f;

        windowID2PreviewTurnSeconds.put(windowID, seconds);
        windowID2PreviewZoom.put(windowID, zoom + (target - zoom)
                * (1f - (float) Math.exp(-EntitySetting.CHARACTER_PREVIEW_ZOOM_RATE * deltaTime)));

        if (!focused || turning)
            return;

        float orbit = (float) Math.IEEEremainder(windowID2CharacterPreviewOrbit.get(windowID),
                EngineSetting.FULL_TURN_RADIANS_DOUBLE);

        windowID2CharacterPreviewOrbit.put(
                windowID,
                orbit * (float) Math.exp(-EntitySetting.CHARACTER_PREVIEW_RETURN_RATE * deltaTime));
    }

    private float placeFramedPreviewCamera(
            EntityInstance entityInstance,
            CameraInstance cameraInstance,
            Vector3 view,
            Vector3 framing) {

        Vector3 size = entityInstance.getSize();
        float tanHalfFov = (float) Math.tan(Math.toRadians(cameraInstance.getFOV()) * EngineSetting.HALF_DOUBLE);
        float aspect = cameraInstance.getViewport().x / Math.max(1f, cameraInstance.getViewport().y);
        float distance = size.y / (framing.z * EngineSetting.HALVES_PER_WHOLE * tanHalfFov);
        float lateral = framing.x * distance * tanHalfFov * aspect;
        float vertical = framing.y * distance * tanHalfFov;

        cameraPosition.set(entityInstance.getWorldPositionStruct().getPosition());
        cameraPosition.add(
                size.x * EngineSetting.HALF - view.z * lateral,
                size.y * RenderSetting.CHARACTER_PREVIEW_CENTER_HEIGHT - vertical,
                size.z * EngineSetting.HALF + view.x * lateral);
        cameraPosition.add(view.x * distance, 0f, view.z * distance);

        cameraOffset.set(-view.x * distance, 0f, -view.z * distance);

        return lateral / distance;
    }

    // Placement \\

    public void previewPlacementForWindow(int windowID, PlacementPreviewStruct placementPreviewStruct) {

        EntityInstance entityInstance = windowID2Player.get(windowID);
        CameraInstance cameraInstance = windowID2Camera.get(windowID);

        if (entityInstance == null || cameraInstance == null) {
            placementPreviewStruct.clear();
            return;
        }

        resolveEyePosition(entityInstance);
        placementManager.previewPlacement(entityInstance, eyePosition, cameraInstance.getDirection(),
                placementPreviewStruct);
    }

    public boolean isFacingVehicleControlForWindow(int windowID) {

        EntityInstance entityInstance = windowID2Player.get(windowID);
        CameraInstance cameraInstance = windowID2Camera.get(windowID);

        if (entityInstance == null || cameraInstance == null)
            return false;

        resolveEyePosition(entityInstance);

        return vehicleControlSystem.isSteering(entityInstance)
                || vehicleControlSystem.findControl(entityInstance, eyePosition, cameraInstance.getDirection());
    }

    public boolean isAimingAtVehicleForWindow(int windowID) {

        EntityInstance entityInstance = windowID2Player.get(windowID);
        CameraInstance cameraInstance = windowID2Camera.get(windowID);

        if (entityInstance == null || cameraInstance == null)
            return false;

        resolveEyePosition(entityInstance);

        return placementManager.findTargetVehicle(entityInstance, eyePosition, cameraInstance.getDirection());
    }

    public boolean findUseTargetForWindow(int windowID, UseTargetStruct useTargetStruct) {

        useTargetStruct.clear();

        if (isAimingAtVehicleForWindow(windowID)) {

            if (vehicleCargoSystem.isCargoHit())
                useTargetStruct.setCargo(vehicleCargoSystem.getCastVehicle(), vehicleCargoSystem.getCastCargo());

            return useTargetStruct.hasTarget();
        }

        RemainsInstance remainsInstance = getTargetRemainsForWindow(windowID);

        if (remainsInstance != null) {
            useTargetStruct.setRemains(remainsInstance);
            return true;
        }

        WorldItemInstance worldItemInstance = getTargetItemForWindow(windowID);

        if (worldItemInstance != null)
            useTargetStruct.setWorldItem(worldItemInstance);

        return useTargetStruct.hasTarget();
    }

    public RemainsInstance getTargetRemainsForWindow(int windowID) {

        EntityInstance entityInstance = windowID2Player.get(windowID);
        CameraInstance cameraInstance = windowID2Camera.get(windowID);

        if (entityInstance == null || cameraInstance == null)
            return null;

        resolveEyePosition(entityInstance);

        return placementManager.findTargetRemains(entityInstance, eyePosition, cameraInstance.getDirection());
    }

    public WorldItemInstance getTargetItemForWindow(int windowID) {

        EntityInstance entityInstance = windowID2Player.get(windowID);
        CameraInstance cameraInstance = windowID2Camera.get(windowID);

        if (entityInstance == null || cameraInstance == null)
            return null;

        resolveEyePosition(entityInstance);

        return placementManager.findTargetItem(entityInstance, eyePosition, cameraInstance.getDirection());
    }

    public EntityInstance findFacedEntityForWindow(int windowID, float reach) {

        EntityInstance entityInstance = windowID2Player.get(windowID);
        CameraInstance cameraInstance = windowID2Camera.get(windowID);

        if (entityInstance == null || cameraInstance == null)
            return null;

        resolveEyePosition(entityInstance);

        return combatManager.findTarget(
                entityInstance,
                entityInstance.getWorldPositionStruct().getChunkCoordinate(),
                eyePosition,
                cameraInstance.getDirection(),
                reach);
    }

    // Zoom \\

    private float updateZoom(int windowID, RawInputHandle rawInputHandle) {

        float target = windowID2ZoomTarget.get(windowID);

        target -= rawInputHandle.getScrollY() * EntitySetting.CAMERA_ZOOM_SCROLL_SPEED;
        target = Math.max(EntitySetting.CAMERA_ZOOM_MIN, Math.min(EntitySetting.CAMERA_ZOOM_MAX, target));

        if (rawInputHandle.isKeyClicked(Keys.F5))
            target = toggleFirstPerson(windowID, target);

        windowID2ZoomTarget.put(windowID, target);

        float current = windowID2ZoomDistance.get(windowID);
        float smoothing = Math.min(1f, internal.getDeltaTime() * EntitySetting.CAMERA_ZOOM_SMOOTHING);

        current += (target - current) * smoothing;

        windowID2ZoomDistance.put(windowID, current);

        return current;
    }

    private float toggleFirstPerson(int windowID, float currentTarget) {

        boolean firstPersonToggled = windowID2FirstPersonToggled.get(windowID);

        if (!firstPersonToggled) {
            windowID2PreFirstPersonZoomTarget.put(windowID, currentTarget);
            windowID2FirstPersonToggled.put(windowID, true);
            return EntitySetting.CAMERA_ZOOM_MIN;
        }

        windowID2FirstPersonToggled.put(windowID, false);

        return windowID2PreFirstPersonZoomTarget.get(windowID);
    }

    private void holdFirstPerson(int windowID) {

        if (!windowID2FirstPersonToggled.get(windowID))
            toggleFirstPerson(windowID, windowID2ZoomTarget.get(windowID));

        windowID2ZoomTarget.put(windowID, EntitySetting.CAMERA_ZOOM_MIN);
        windowID2ZoomDistance.put(windowID, EntitySetting.CAMERA_ZOOM_MIN);
    }

    public boolean isFirstPerson(int windowID) {
        return !windowID2CharacterPreview.get(windowID)
                && windowID2ZoomDistance.get(windowID) <= EntitySetting.CAMERA_FIRST_PERSON_THRESHOLD;
    }

    public boolean isHeadHiddenForWindow(int windowID) {
        return !windowID2CharacterPreview.get(windowID)
                && !windowID2Photo.containsKey(windowID)
                && followCameraBranch.isInsideHead(
                        windowID2CameraState.get(windowID), windowID2ZoomDistance.get(windowID));
    }

    // Spawn Verification \\

    private boolean verifyPlayerPosition(EntityInstance entityInstance, WorldPositionStruct worldPositionStruct) {

        ChunkInstance activeChunkInstance = worldStreamManager.getChunkInstance(
                worldPositionStruct.getChunkCoordinate());

        if (activeChunkInstance == null || activeChunkInstance.getWorldHandle() != entityInstance.getWorldHandle())
            return true;

        if (!activeChunkInstance.getChunkDataSyncContainer().hasData(ChunkData.GENERATION_DATA))
            return true;

        Vector3 position = worldPositionStruct.getPosition();
        int blockX = (int) position.x;
        int totalY = (int) position.y;
        int blockZ = (int) position.z;

        int safeY = WorldPositionUtility.findSafeSpawnHeight(
                activeChunkInstance, blockManager, blockX, totalY, blockZ);

        if (safeY == -1)
            return true;

        if (safeY == totalY)
            return false;

        position.x = blockX;
        position.y = safeY;
        position.z = blockZ;

        return false;
    }

    // Accessible \\

    public EntityInstance getPlayerForWindow(int windowID) {
        return windowID2Player.get(windowID);
    }

    public boolean hasPlayerForWindow(int windowID) {
        return windowID2Player.containsKey(windowID);
    }

    public boolean isPlayer(EntityInstance entityInstance) {
        return players.contains(entityInstance);
    }

    public boolean isFreeCameraForWindow(int windowID) {
        return windowID2FreeCamera.get(windowID);
    }

    public boolean isPlayerPositionVerifiedForWindow(int windowID) {
        return !windowID2VerifyPlayerPosition.get(windowID);
    }

    public boolean isPlayingForWindow(int windowID) {

        WindowInstance windowInstance = windowID2Window.get(windowID);

        return windowInstance != null
                && !windowID2FreeCamera.get(windowID)
                && !windowID2Held.get(windowID)
                && !windowID2Performing.get(windowID)
                && !windowID2CharacterPreview.get(windowID)
                && !windowID2Photo.containsKey(windowID)
                && !windowInstance.getMenuListHandle().isInputLocked();
    }

    public CameraInstance getCameraForWindow(int windowID) {
        return windowID2Camera.get(windowID);
    }

    public float getLookScaleForWindow(int windowID) {

        EntityInstance entityInstance = windowID2Player.get(windowID);

        if (entityInstance == null)
            return CombatSetting.LOOK_SCALE_FULL;

        return combatManager.isGuarding(entityInstance) ? CombatSetting.GUARD_LOOK_SCALE
                : CombatSetting.LOOK_SCALE_FULL;
    }

    public WorldPositionStruct getPlayerPositionForWindow(int windowID) {

        EntityInstance entityInstance = windowID2Player.get(windowID);

        return entityInstance == null ? null : entityInstance.getWorldPositionStruct();
    }

    public void pushPlayerPositionForWindow(int windowID) {

        WorldPositionStruct worldPositionStruct = getPlayerPositionForWindow(windowID);

        if (worldPositionStruct == null)
            return;

        playerBufferSystem.updatePlayerPosition(worldPositionStruct);
    }

    public void setInputLocked(boolean locked) {
        playerInputSystem.setInputLocked(locked);
    }
}
