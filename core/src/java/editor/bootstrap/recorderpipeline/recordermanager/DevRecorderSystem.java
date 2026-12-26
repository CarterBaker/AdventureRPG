package editor.bootstrap.recorderpipeline.recordermanager;

import application.bootstrap.animationpipeline.animation.AnimationClipHandle;
import application.bootstrap.animationpipeline.animationmanager.AnimationManager;
import application.bootstrap.calendarpipeline.clockmanager.ClockManager;
import application.bootstrap.combatpipeline.CombatSetting;
import application.bootstrap.combatpipeline.projectile.ProjectileInstance;
import application.bootstrap.combatpipeline.projectilemanager.ProjectileManager;
import application.bootstrap.combatpipeline.projectilemanager.ProjectileRenderSystem;
import application.bootstrap.entitypipeline.EntitySetting;
import application.bootstrap.entitypipeline.appearance.AppearanceHandle;
import application.bootstrap.entitypipeline.entity.EntityAction;
import application.bootstrap.entitypipeline.entity.EntityInstance;
import application.bootstrap.entitypipeline.entity.EntityState;
import application.bootstrap.entitypipeline.entity.EntityStateHandle;
import application.bootstrap.entitypipeline.entitymanager.EntityManager;
import application.bootstrap.entitypipeline.entitymanager.EntityRenderSystem;
import application.bootstrap.entitypipeline.inventory.EquipmentBoxStruct;
import application.bootstrap.entitypipeline.inventory.InventoryHandle;
import application.bootstrap.entitypipeline.npc.NpcTableStruct;
import application.bootstrap.entitypipeline.npcmanager.NpcManager;
import application.bootstrap.entitypipeline.playermanager.PlayerManager;
import application.bootstrap.itempipeline.ItemSetting;
import application.bootstrap.itempipeline.itemdefinition.ItemDefinitionHandle;
import application.bootstrap.itempipeline.itemdefinitionmanager.ItemDefinitionManager;
import application.bootstrap.progressionpipeline.gendermanager.GenderManager;
import application.bootstrap.renderpipeline.fbo.FBOInstance;
import application.bootstrap.renderpipeline.photofilter.PhotoFilterHandle;
import application.bootstrap.renderpipeline.postprocessingmanager.PostEffectsSystem;
import application.bootstrap.savepipeline.savemanager.SaveManager;
import application.bootstrap.vehiclepipeline.VehicleSetting;
import application.bootstrap.vehiclepipeline.vehicle.VehicleHandle;
import application.bootstrap.vehiclepipeline.vehicle.VehicleInstance;
import application.bootstrap.vehiclepipeline.vehiclemanager.VehicleManager;
import application.bootstrap.vehiclepipeline.vehiclemanager.VehicleRenderSystem;
import application.bootstrap.weatherpipeline.weathermanager.WeatherManager;
import application.bootstrap.weatherpipeline.windmanager.WindManager;
import application.bootstrap.worldpipeline.gridmanager.WorldSystem;
import application.bootstrap.worldpipeline.util.WorldPositionUtility;
import application.bootstrap.worldpipeline.util.WorldWrapUtility;
import application.bootstrap.worldpipeline.world.WorldHandle;
import application.bootstrap.worldpipeline.world.WorldPositionStruct;
import editor.bootstrap.recorderpipeline.RecorderSetting;
import editor.bootstrap.recorderpipeline.recording.RecorderChannel;
import editor.bootstrap.recorderpipeline.recording.RecorderCurveProperty;
import editor.bootstrap.recorderpipeline.recording.RecordingBodyTrackStruct;
import editor.bootstrap.recorderpipeline.recording.RecordingCameraTrackStruct;
import editor.bootstrap.recorderpipeline.recording.RecordingClipInstance;
import editor.bootstrap.recorderpipeline.recording.RecordingInstance;
import editor.bootstrap.recorderpipeline.recording.RecordingPlayingStruct;
import editor.bootstrap.recorderpipeline.recording.RecordingProjectileTrackStruct;
import editor.bootstrap.recorderpipeline.recording.RecordingTakeStruct;
import editor.bootstrap.recorderpipeline.recording.RecordingVehicleTrackStruct;
import editor.bootstrap.recorderpipeline.recording.RecordingWeatherTrackStruct;
import editor.bootstrap.recorderpipeline.util.RecordingCurveUtility;
import editor.bootstrap.recorderpipeline.util.RecordingSampleUtility;
import editor.runtime.dev.DevContext;
import engine.assets.camera.CameraInstance;
import engine.graphics.color.Color;
import engine.root.EngineSetting;
import engine.root.SystemPackage;
import engine.util.mathematics.extras.Coordinate2Long;
import engine.util.mathematics.quaternions.Quaternion;
import engine.util.mathematics.vectors.Vector3;
import it.unimi.dsi.fastutil.objects.ObjectArrayList;
import it.unimi.dsi.fastutil.objects.Reference2IntOpenHashMap;
import it.unimi.dsi.fastutil.objects.Reference2ObjectOpenHashMap;
import it.unimi.dsi.fastutil.objects.ReferenceOpenHashSet;

public class DevRecorderSystem extends SystemPackage {

    /*
     * Carries out the recorder's session in this Dev window, inside its crash
     * boundary. When a session starts here it notes where the window stood —
     * the player, the camera, free flight, the clock and the wind's gusts —
     * and puts it all back when the session ends. Every frame it plays each
     * channel the session plays from the clip on the timeline's highest lane
     * covering the playhead, walked down through every nested recording by
     * the same rule at the moment mapped into it, read at the moment of the
     * take the clip found plays: the
     * camera flies the window's player along as an unseen anchor, so the world
     * streams and draws around the recorded view; the player and the residents
     * are puppets — entities drawn only, posed sample by sample and dressed in
     * the look they wore — and thrown items and vehicles are drawn where they
     * went; the weather is held where it had drifted; the clock is held to the
     * recording, and a time command used while it plays shifts it from there
     * on. Every value a track has a curve for is read from that curve instead
     * of its samples. While the picture passes through a transition, each
     * frame plays the side of it DevRecorderTransitionSystem picked — the
     * timeline with the transition's clip or without it — and each side's
     * puppets move on from that side's own last frame. The interface plays
     * through DevRecorderOverlaySystem. The photo filter of the clip the
     * picture plays from is laid over the window, faded in and out with that
     * clip's transitions, and let go when none is or the session ends. A
     * take records each live channel after the frame has moved, at the take's
     * own time: the camera, the player, the clock, the weather, and every
     * resident, thrown item and vehicle near the window. Starting a take hands
     * each live channel over from what was playing, so a performance carries
     * on from where the timeline stood. While the session is suspended — the
     * game paused — nothing is recorded, and what plays holds still. While
     * the session holds at the playhead the media file may be edited, undone
     * or redone; once it is another recording standing in its place, every
     * puppet, item and vehicle is let go and made again from it.
     */

    // Internal
    private RecorderManager recorderManager;
    private PlayerManager playerManager;
    private ClockManager clockManager;
    private NpcManager npcManager;
    private ProjectileManager projectileManager;
    private VehicleManager vehicleManager;
    private WeatherManager weatherManager;
    private WindManager windManager;
    private EntityManager entityManager;
    private GenderManager genderManager;
    private AnimationManager animationManager;
    private ItemDefinitionManager itemDefinitionManager;
    private SaveManager saveManager;
    private EntityRenderSystem entityRenderSystem;
    private ProjectileRenderSystem projectileRenderSystem;
    private VehicleRenderSystem vehicleRenderSystem;
    private WorldSystem worldSystem;
    private DevRecorderOverlaySystem devRecorderOverlaySystem;
    private PostEffectsSystem postEffectsSystem;

    // Filter
    private boolean filterShown;

    // Session
    private boolean sessionActive;
    private RecordingInstance recordingInstance;
    private int seenTakeCount;
    private float[] lastPlayheads;

    // Snapshot
    private WorldPositionStruct worldPositionStruct;
    private float snapshotBodyYaw;
    private Vector3 snapshotCameraPosition;
    private Vector3 snapshotCameraDirection;
    private float snapshotFov;
    private boolean snapshotFreeCamera;
    private long snapshotElapsedMillis;
    private float snapshotGustTime;

    // Clock
    private boolean clockHeld;
    private long heldElapsedMillis;
    private long heldAtTime;
    private long liveClockOffsetMillis;

    // Weather
    private boolean weatherHeld;

    // Puppets
    private Reference2ObjectOpenHashMap<RecordingBodyTrackStruct, EntityInstance> track2Puppet;
    private Reference2ObjectOpenHashMap<RecordingBodyTrackStruct, ObjectArrayList<AnimationClipHandle>> track2Clips;
    private Reference2IntOpenHashMap<RecordingBodyTrackStruct> track2AppliedLook;
    private ReferenceOpenHashSet<Object> refusedTracks;
    private ObjectArrayList<EntityInstance> shownPuppets;

    // Thrown Items
    private Reference2ObjectOpenHashMap<RecordingProjectileTrackStruct, ItemDefinitionHandle> track2Item;
    private ObjectArrayList<ItemDefinitionHandle> shownItems;
    private ObjectArrayList<WorldPositionStruct> shownItemPlaces;
    private ObjectArrayList<Quaternion> shownItemOrientations;

    // Vehicles
    private Reference2ObjectOpenHashMap<RecordingVehicleTrackStruct, VehicleInstance> track2Vehicle;
    private ObjectArrayList<VehicleInstance> shownVehicles;

    // Capture
    private Reference2ObjectOpenHashMap<EntityInstance, RecordingBodyTrackStruct> resident2Track;
    private Reference2ObjectOpenHashMap<ProjectileInstance, RecordingProjectileTrackStruct> projectile2Track;
    private Reference2ObjectOpenHashMap<VehicleInstance, RecordingVehicleTrackStruct> vehicle2Track;
    private float lastSampleTime;
    private float lastWorldSampleTime;
    private float lastWeatherSampleTime;

    // Scratch
    private RecordingPlayingStruct recordingPlayingStruct;
    private WorldPositionStruct placeScratchWorldPositionStruct;
    private Vector3 eyeScratch;
    private Vector3 directionScratch;

    // Internal \\

    @Override
    protected void create() {

        // Session
        this.lastPlayheads = new float[RecorderSetting.RECORDER_TRANSITION_SIDES];

        // Snapshot
        this.worldPositionStruct = new WorldPositionStruct();
        this.snapshotCameraPosition = new Vector3();
        this.snapshotCameraDirection = new Vector3();

        // Puppets
        this.track2Puppet = new Reference2ObjectOpenHashMap<>();
        this.track2Clips = new Reference2ObjectOpenHashMap<>();
        this.track2AppliedLook = new Reference2IntOpenHashMap<>();
        this.track2AppliedLook.defaultReturnValue(EngineSetting.INDEX_NOT_FOUND);
        this.refusedTracks = new ReferenceOpenHashSet<>();
        this.shownPuppets = new ObjectArrayList<>();

        // Thrown Items
        this.track2Item = new Reference2ObjectOpenHashMap<>();
        this.shownItems = new ObjectArrayList<>();
        this.shownItemPlaces = new ObjectArrayList<>();
        this.shownItemOrientations = new ObjectArrayList<>();

        // Vehicles
        this.track2Vehicle = new Reference2ObjectOpenHashMap<>();
        this.shownVehicles = new ObjectArrayList<>();

        // Capture
        this.resident2Track = new Reference2ObjectOpenHashMap<>();
        this.projectile2Track = new Reference2ObjectOpenHashMap<>();
        this.vehicle2Track = new Reference2ObjectOpenHashMap<>();

        // Scratch
        this.recordingPlayingStruct = new RecordingPlayingStruct();
        this.placeScratchWorldPositionStruct = new WorldPositionStruct();
        this.eyeScratch = new Vector3();
        this.directionScratch = new Vector3();
    }

    @Override
    protected void get() {

        this.recorderManager = get(RecorderManager.class);
        this.playerManager = get(PlayerManager.class);
        this.clockManager = get(ClockManager.class);
        this.npcManager = get(NpcManager.class);
        this.projectileManager = get(ProjectileManager.class);
        this.vehicleManager = get(VehicleManager.class);
        this.weatherManager = get(WeatherManager.class);
        this.windManager = get(WindManager.class);
        this.entityManager = get(EntityManager.class);
        this.genderManager = get(GenderManager.class);
        this.animationManager = get(AnimationManager.class);
        this.itemDefinitionManager = get(ItemDefinitionManager.class);
        this.saveManager = get(SaveManager.class);
        this.entityRenderSystem = get(EntityRenderSystem.class);
        this.projectileRenderSystem = get(ProjectileRenderSystem.class);
        this.vehicleRenderSystem = get(VehicleRenderSystem.class);
        this.worldSystem = get(WorldSystem.class);
        this.devRecorderOverlaySystem = get(DevRecorderOverlaySystem.class);
        this.postEffectsSystem = get(PostEffectsSystem.class);
    }

    @Override
    protected void dispose() {

        if (sessionActive) {
            clockManager.holdClock(snapshotElapsedMillis);
            releaseWeather();
            releaseFilter();
            releasePuppets();
            this.sessionActive = false;
        }

        recorderManager.releaseSessionHost(context);
    }

    // Update \\

    @Override
    protected void update() {

        boolean session = recorderManager.isSessionFor((DevContext) context);

        if (session && !sessionActive)
            beginSession();

        if (!session && sessionActive)
            endSession();

        if (!sessionActive)
            return;

        if (recorderManager.getRecording() != recordingInstance)
            adoptRecording();

        if (recorderManager.isTaking() && recorderManager.getTakeCount() != seenTakeCount)
            beginTake();

        holdAnchor();
        play();
    }

    @Override
    protected void lateUpdate() {
        if (sessionActive && recorderManager.isTaking() && !recorderManager.isSuspended())
            capture();
    }

    // Session \\

    private void beginSession() {

        int windowID = context.getWindow().getWindowID();
        EntityInstance entityInstance = playerManager.getPlayerForWindow(windowID);
        CameraInstance cameraInstance = playerManager.getCameraForWindow(windowID);

        worldPositionStruct.setPosition(entityInstance.getWorldPositionStruct().getPosition());
        worldPositionStruct.setChunkCoordinate(entityInstance.getWorldPositionStruct().getChunkCoordinate());
        this.snapshotBodyYaw = entityInstance.getEntityStateHandle().getBodyYaw();
        snapshotCameraPosition.set(cameraInstance.getPosition());
        snapshotCameraDirection.set(cameraInstance.getDirection());
        this.snapshotFov = cameraInstance.getFOV();
        this.snapshotFreeCamera = playerManager.isFreeCameraForWindow(windowID);
        this.snapshotElapsedMillis = clockManager.getElapsedMillis();
        this.snapshotGustTime = windManager.getGustTime();

        this.sessionActive = true;
        this.recordingInstance = recorderManager.getRecording();
        lastPlayheads[RecorderSetting.RECORDER_TRANSITION_SIDE_WITH] = recorderManager.getPlayhead();
        lastPlayheads[RecorderSetting.RECORDER_TRANSITION_SIDE_WITHOUT] = recorderManager.getPlayhead();
        this.clockHeld = false;
        this.liveClockOffsetMillis = 0L;
    }

    private void endSession() {

        int windowID = context.getWindow().getWindowID();
        EntityInstance entityInstance = playerManager.getPlayerForWindow(windowID);
        CameraInstance cameraInstance = playerManager.getCameraForWindow(windowID);
        EntityStateHandle entityStateHandle = entityInstance.getEntityStateHandle();

        entityInstance.setLocation(worldPositionStruct.getPosition(), worldPositionStruct.getChunkCoordinate());
        entityStateHandle.getGravityVelocity().set(0f);
        entityStateHandle.getHorizontalVelocity().set(0f);
        entityStateHandle.setBodyYaw(snapshotBodyYaw, 0f);
        cameraInstance.setPosition(snapshotCameraPosition);
        cameraInstance.setDirection(snapshotCameraDirection);
        cameraInstance.setFOV(snapshotFov);
        cameraInstance.setShake(0f, 0f, 0f);

        playerManager.setHeldForWindow(windowID, false);
        playerManager.setFreeCameraForWindow(windowID, snapshotFreeCamera);
        playerManager.pushPlayerPositionForWindow(windowID);
        clockManager.holdClock(snapshotElapsedMillis);
        releaseWeather();
        releaseFilter();

        releasePuppets();
        resident2Track.clear();
        projectile2Track.clear();
        vehicle2Track.clear();
        this.sessionActive = false;
        this.recordingInstance = null;
    }

    private void adoptRecording() {

        this.recordingInstance = recorderManager.getRecording();
        releasePuppets();
        resident2Track.clear();
        projectile2Track.clear();
        vehicle2Track.clear();
    }

    private void releasePuppets() {

        track2Puppet.clear();
        track2Clips.clear();
        track2AppliedLook.clear();
        track2Item.clear();
        track2Vehicle.clear();
        refusedTracks.clear();
        shownPuppets.clear();
        shownItems.clear();
        shownVehicles.clear();
    }

    private void releaseWeather() {

        if (!weatherHeld)
            return;

        weatherManager.releaseFlow();
        windManager.holdGustTime(snapshotGustTime);
        windManager.releaseGustTime();
        this.weatherHeld = false;
    }

    private void holdAnchor() {

        int windowID = context.getWindow().getWindowID();
        int live = recorderManager.getLiveChannels();
        boolean cameraPlayed = RecorderChannel.CAMERA.isIn(recorderManager.getPlayedChannels());

        playerManager.setHeldForWindow(windowID, cameraPlayed);
        playerManager.setFreeCameraForWindow(windowID, cameraPlayed || !RecorderChannel.PLAYER.isIn(live));
    }

    // Take \\

    private void beginTake() {

        this.seenTakeCount = recorderManager.getTakeCount();
        this.lastSampleTime = RecorderSetting.RECORDER_TIME_UNSET;
        this.lastWorldSampleTime = RecorderSetting.RECORDER_TIME_UNSET;
        this.lastWeatherSampleTime = RecorderSetting.RECORDER_TIME_UNSET;
        resident2Track.clear();
        projectile2Track.clear();
        vehicle2Track.clear();

        int live = recorderManager.getLiveChannels();
        float time = recorderManager.getPlayhead();

        if (RecorderChannel.PLAYER.isIn(live))
            handOverPlayer(recorderManager.findPlaying(RecorderChannel.PLAYER, time, recordingPlayingStruct));

        if (RecorderChannel.TIME.isIn(live))
            handOverClock(recorderManager.findPlaying(RecorderChannel.TIME, time, recordingPlayingStruct));

        if (RecorderChannel.WEATHER.isIn(live))
            releaseWeather();

        devRecorderOverlaySystem.beginTake(recorderManager.getTake());
        this.clockHeld = false;
    }

    private void handOverPlayer(RecordingPlayingStruct recordingPlayingStruct) {

        if (recordingPlayingStruct == null || !recordingPlayingStruct.getTake().hasPlayerTrack())
            return;

        RecordingBodyTrackStruct recordingBodyTrackStruct = recordingPlayingStruct.getTake().getPlayerTrack();
        float takeTime = recordingPlayingStruct.getTakeTime();
        int sample = Math.max(0, recordingBodyTrackStruct.findSample(takeTime));
        EntityInstance entityInstance = playerManager.getPlayerForWindow(context.getWindow().getWindowID());

        RecordingCurveUtility.resolvePlace(
                resolveWorld(), recordingBodyTrackStruct, takeTime, sample, 0f, placeScratchWorldPositionStruct);
        entityInstance.setLocation(
                placeScratchWorldPositionStruct.getPosition(), placeScratchWorldPositionStruct.getChunkCoordinate());
        entityInstance.getEntityStateHandle().setBodyYaw(RecordingCurveUtility.resolveFloat(
                recordingBodyTrackStruct, RecorderCurveProperty.FACING, takeTime,
                recordingBodyTrackStruct.getBodyYaws(), sample, 0f), 0f);
    }

    private void handOverClock(RecordingPlayingStruct recordingPlayingStruct) {
        if (recordingPlayingStruct != null)
            clockManager.holdClock(recordingPlayingStruct.getTake().getClockTrack().evaluate(
                    recordingPlayingStruct.getTakeTime(), recordingPlayingStruct.getTimeRampSeconds()));
    }

    // Play \\

    private void play() {

        int played = recorderManager.getPlayedChannels();
        float time = recorderManager.getPlayhead();
        int side = recorderManager.getTransition().isWithoutPlayed()
                ? RecorderSetting.RECORDER_TRANSITION_SIDE_WITHOUT
                : RecorderSetting.RECORDER_TRANSITION_SIDE_WITH;
        float animationDelta = Math.max(0f, time - lastPlayheads[side]);

        lastPlayheads[side] = time;
        shownPuppets.clear();
        shownItems.clear();
        shownVehicles.clear();

        if (RecorderChannel.CAMERA.isIn(played))
            playCamera(recorderManager.findPlaying(RecorderChannel.CAMERA, time, recordingPlayingStruct));

        if (RecorderChannel.PLAYER.isIn(played))
            playPlayer(
            recorderManager.findPlaying(RecorderChannel.PLAYER, time, recordingPlayingStruct), animationDelta);

        if (RecorderChannel.CHARACTERS.isIn(played))
            playCharacters(
            recorderManager.findPlaying(RecorderChannel.CHARACTERS, time, recordingPlayingStruct), animationDelta);

        if (RecorderChannel.ITEMS.isIn(played))
            playItems(recorderManager.findPlaying(RecorderChannel.ITEMS, time, recordingPlayingStruct));

        if (RecorderChannel.VEHICLES.isIn(played))
            playVehicles(recorderManager.findPlaying(RecorderChannel.VEHICLES, time, recordingPlayingStruct));

        if (RecorderChannel.WEATHER.isIn(played))
            playWeather(recorderManager.findPlaying(RecorderChannel.WEATHER, time, recordingPlayingStruct));

        if (RecorderChannel.TIME.isIn(played))
            playClock(recorderManager.findPlaying(RecorderChannel.TIME, time, recordingPlayingStruct));
        else
            this.clockHeld = false;

        playFilter(RecorderChannel.CAMERA.isIn(played)
                ? recorderManager.findPlaying(RecorderChannel.CAMERA, time, recordingPlayingStruct)
                : null);

        playerManager.pushPlayerPositionForWindow(context.getWindow().getWindowID());
    }

    private void playFilter(RecordingPlayingStruct recordingPlayingStruct) {

        RecordingClipInstance recordingClipInstance =
                recordingPlayingStruct != null ? recordingPlayingStruct.getFilterClip() : null;
        PhotoFilterHandle photoFilterHandle = recordingClipInstance != null
                ? recorderManager.resolveFilterHandle(recordingClipInstance.getFilterName())
                : null;

        if (photoFilterHandle == null) {
            releaseFilter();
            return;
        }

        postEffectsSystem.blendPhotoLook(photoFilterHandle,
                recorderManager.resolveClipGain(recordingClipInstance, recordingPlayingStruct.getFilterTime()));
        this.filterShown = true;
    }

    private void releaseFilter() {

        if (!filterShown)
            return;

        postEffectsSystem.clearPhotoLook();
        this.filterShown = false;
    }

    private void playCamera(RecordingPlayingStruct recordingPlayingStruct) {

        if (recordingPlayingStruct == null || recordingPlayingStruct.getTake().getCameraTrack().isEmpty())
            return;

        RecordingCameraTrackStruct recordingCameraTrackStruct = recordingPlayingStruct.getTake().getCameraTrack();
        float takeTime = recordingPlayingStruct.getTakeTime();
        int sample = Math.max(0, recordingCameraTrackStruct.findSample(takeTime));
        float blend = RecordingSampleUtility.resolveBlend(recordingCameraTrackStruct.getTimes(), sample, takeTime);
        int windowID = context.getWindow().getWindowID();
        EntityInstance entityInstance = playerManager.getPlayerForWindow(windowID);
        CameraInstance cameraInstance = playerManager.getCameraForWindow(windowID);
        WorldHandle worldHandle = resolveWorld();
        WorldPositionStruct worldPositionStruct = entityInstance.getWorldPositionStruct();

        RecordingCurveUtility.resolvePlace(
                worldHandle, recordingCameraTrackStruct, takeTime, sample, blend, placeScratchWorldPositionStruct);
        entityInstance.getEyePosition(eyeScratch).subtract(worldPositionStruct.getPosition());

        long cameraChunk = placeScratchWorldPositionStruct.getChunkCoordinate();
        Vector3 cameraPosition = placeScratchWorldPositionStruct.getPosition();

        worldPositionStruct.getPosition().set(
                cameraPosition.x - eyeScratch.x,
                cameraPosition.y - eyeScratch.y,
                cameraPosition.z - eyeScratch.z);
        worldPositionStruct.setChunkCoordinate(cameraChunk);
        WorldPositionUtility.settleChunk(worldHandle, worldPositionStruct);

        long delta = WorldWrapUtility.unwrapToGridCoordinate(
                worldHandle, worldPositionStruct.getChunkCoordinate(), cameraChunk);

        cameraPosition.add(
                Coordinate2Long.unpackX(delta) * EngineSetting.CHUNK_SIZE,
                0f,
                Coordinate2Long.unpackY(delta) * EngineSetting.CHUNK_SIZE);
        cameraInstance.setPosition(cameraPosition);
        cameraInstance.setDirection(
                RecordingCurveUtility.resolveDirection(
                recordingCameraTrackStruct, takeTime, sample, blend, directionScratch));
        cameraInstance.setShake(
                RecordingCurveUtility.resolveFloat(
                        recordingCameraTrackStruct, RecorderCurveProperty.SHAKE_YAW, takeTime,
                        recordingCameraTrackStruct.getShakeYaws(), sample, blend),
                RecordingCurveUtility.resolveFloat(
                        recordingCameraTrackStruct, RecorderCurveProperty.SHAKE_PITCH, takeTime,
                        recordingCameraTrackStruct.getShakePitches(), sample, blend),
                RecordingCurveUtility.resolveFloat(
                        recordingCameraTrackStruct, RecorderCurveProperty.SHAKE_ROLL, takeTime,
                        recordingCameraTrackStruct.getShakeRolls(), sample, blend));
        cameraInstance.setFOV(RecordingCurveUtility.resolveFloat(
                recordingCameraTrackStruct, RecorderCurveProperty.FIELD_OF_VIEW, takeTime,
                recordingCameraTrackStruct.getFovs(), sample, blend));
    }

    private void playPlayer(RecordingPlayingStruct recordingPlayingStruct, float animationDelta) {
        if (recordingPlayingStruct != null && recordingPlayingStruct.getTake().hasPlayerTrack())
            posePuppet(
            recordingPlayingStruct.getTake().getPlayerTrack(), recordingPlayingStruct.getTakeTime(), animationDelta);
    }

    private void playCharacters(RecordingPlayingStruct recordingPlayingStruct, float animationDelta) {

        if (recordingPlayingStruct == null)
            return;

        ObjectArrayList<RecordingBodyTrackStruct> residentTracks = recordingPlayingStruct.getTake().getResidentTracks();
        float takeTime = recordingPlayingStruct.getTakeTime();

        for (int i = 0; i < residentTracks.size(); i++)
            posePuppet(residentTracks.get(i), takeTime, animationDelta);
    }

    private void playItems(RecordingPlayingStruct recordingPlayingStruct) {

        if (recordingPlayingStruct == null)
            return;

        ObjectArrayList<RecordingProjectileTrackStruct> projectileTracks =
                recordingPlayingStruct.getTake().getProjectileTracks();
        float takeTime = recordingPlayingStruct.getTakeTime();

        for (int i = 0; i < projectileTracks.size(); i++)
            placeItem(projectileTracks.get(i), takeTime);
    }

    private void playVehicles(RecordingPlayingStruct recordingPlayingStruct) {

        if (recordingPlayingStruct == null)
            return;

        ObjectArrayList<RecordingVehicleTrackStruct> vehicleTracks =
                recordingPlayingStruct.getTake().getVehicleTracks();
        float takeTime = recordingPlayingStruct.getTakeTime();

        for (int i = 0; i < vehicleTracks.size(); i++)
            poseVehicle(vehicleTracks.get(i), takeTime);
    }

    private void playWeather(RecordingPlayingStruct recordingPlayingStruct) {

        if (recordingPlayingStruct == null || recordingPlayingStruct.getTake().getWeatherTrack().isEmpty()) {
            releaseWeather();
            return;
        }

        RecordingWeatherTrackStruct recordingWeatherTrackStruct = recordingPlayingStruct.getTake().getWeatherTrack();
        float takeTime = recordingPlayingStruct.getTakeTime();
        int sample = recordingWeatherTrackStruct.findSample(takeTime);
        float blend = recordingWeatherTrackStruct.resolveBlend(sample, takeTime);

        weatherManager.holdFlow(
                RecordingSampleUtility.blend(recordingWeatherTrackStruct.getDays(), sample, blend),
                RecordingCurveUtility.resolveDouble(
                        recordingWeatherTrackStruct, RecorderCurveProperty.DRIFT_X, takeTime,
                        recordingWeatherTrackStruct.getFlowsX(), sample, blend),
                RecordingCurveUtility.resolveDouble(
                        recordingWeatherTrackStruct, RecorderCurveProperty.DRIFT_Z, takeTime,
                        recordingWeatherTrackStruct.getFlowsZ(), sample, blend));
        windManager.holdGustTime(RecordingCurveUtility.resolveFloat(
                recordingWeatherTrackStruct, RecorderCurveProperty.GUST, takeTime,
                recordingWeatherTrackStruct.getGustTimes(), sample, blend));
        this.weatherHeld = true;
    }

    private void playClock(RecordingPlayingStruct recordingPlayingStruct) {

        if (recordingPlayingStruct == null) {
            this.clockHeld = false;
            return;
        }

        if (clockHeld && !recorderManager.isSuspended()) {

            long expected = heldElapsedMillis + (internal.getTime() - heldAtTime);
            long moved = clockManager.getElapsedMillis() - expected;

            if (Math.abs(moved) >= RecorderSetting.RECORDER_CLOCK_JUMP_MILLIS)
                liveClockOffsetMillis += moved;
        }

        long elapsed =
                recordingPlayingStruct.getTake().getClockTrack().evaluate(
                recordingPlayingStruct.getTakeTime(), recordingPlayingStruct.getTimeRampSeconds())
                + liveClockOffsetMillis;

        clockManager.holdClock(elapsed);
        this.heldElapsedMillis = elapsed;
        this.heldAtTime = internal.getTime();
        this.clockHeld = true;
    }

    // Puppets \\

    private void posePuppet(RecordingBodyTrackStruct recordingBodyTrackStruct, float takeTime, float animationDelta) {

        int sample = recordingBodyTrackStruct.findSample(takeTime);

        if (!RecordingSampleUtility.isPresent(recordingBodyTrackStruct.getTimes(), sample, takeTime))
            return;

        EntityInstance entityInstance = resolvePuppet(recordingBodyTrackStruct);

        if (entityInstance == null)
            return;

        dressPuppet(recordingBodyTrackStruct, entityInstance, takeTime);

        float blend = RecordingSampleUtility.resolveBlend(recordingBodyTrackStruct.getTimes(), sample, takeTime);
        EntityStateHandle entityStateHandle = entityInstance.getEntityStateHandle();

        RecordingCurveUtility.resolvePlace(
                resolveWorld(), recordingBodyTrackStruct, takeTime, sample, blend, placeScratchWorldPositionStruct);
        entityInstance.setLocation(
                placeScratchWorldPositionStruct.getPosition(), placeScratchWorldPositionStruct.getChunkCoordinate());
        entityStateHandle.setMovementState(EntityState.VALUES[recordingBodyTrackStruct.getStates().getInt(sample)]);
        entityStateHandle.setSpeed(
                RecordingCurveUtility.resolveFloat(
                recordingBodyTrackStruct, RecorderCurveProperty.GROUND_SPEED, takeTime,
                        recordingBodyTrackStruct.getHorizontalSpeeds(), sample, blend),
                RecordingCurveUtility.resolveFloat(recordingBodyTrackStruct, RecorderCurveProperty.RISE_SPEED, takeTime,
                        recordingBodyTrackStruct.getVerticalSpeeds(), sample, blend));
        entityStateHandle.setBodyYaw(
                RecordingCurveUtility.resolveFloat(recordingBodyTrackStruct, RecorderCurveProperty.FACING, takeTime,
                        recordingBodyTrackStruct.getBodyYaws(), sample, blend),
                RecordingCurveUtility.resolveFloat(recordingBodyTrackStruct, RecorderCurveProperty.TURN_RATE, takeTime,
                        recordingBodyTrackStruct.getBodyYawRates(), sample, blend));
        entityStateHandle.setLook(
                RecordingCurveUtility.resolveFloat(recordingBodyTrackStruct, RecorderCurveProperty.LOOK_PITCH, takeTime,
                        recordingBodyTrackStruct.getLookPitches(), sample, blend),
                RecordingCurveUtility.resolveFloat(recordingBodyTrackStruct, RecorderCurveProperty.LOOK_YAW, takeTime,
                        recordingBodyTrackStruct.getLookYaws(), sample, blend));
        entityStateHandle.setGroundOffset(
                RecordingCurveUtility.resolveFloat(
                recordingBodyTrackStruct, RecorderCurveProperty.GROUND_OFFSET, takeTime,
                recordingBodyTrackStruct.getGroundOffsets(), sample, blend));

        int clip = recordingBodyTrackStruct.getClips().getInt(sample);
        boolean sameAction = sample + 1 < recordingBodyTrackStruct.size()
                && recordingBodyTrackStruct.getSequences().getInt(sample + 1)
                == recordingBodyTrackStruct.getSequences().getInt(sample);

        entityInstance.updateAnimation(
                EntityAction.VALUES[recordingBodyTrackStruct.getActions().getInt(sample)],
                clip == RecorderSetting.RECORDER_NO_CLIP ? null : track2Clips.get(recordingBodyTrackStruct).get(clip),
                sameAction
                        ? RecordingSampleUtility.blend(recordingBodyTrackStruct.getPhases(), sample, blend)
                        : recordingBodyTrackStruct.getPhases().getFloat(sample),
                recordingBodyTrackStruct.getSequences().getInt(sample),
                animationDelta);

        shownPuppets.add(entityInstance);
    }

    private EntityInstance resolvePuppet(RecordingBodyTrackStruct recordingBodyTrackStruct) {

        EntityInstance entityInstance = track2Puppet.get(recordingBodyTrackStruct);

        if (entityInstance != null || refusedTracks.contains(recordingBodyTrackStruct))
            return entityInstance;

        try {
            entityInstance = entityManager.createPuppet(
                    entityManager.getEntityHandleFromTemplateName(recordingBodyTrackStruct.getTemplateName()),
                    resolveWorld(),
                    playerManager.getPlayerForWindow(context.getWindow().getWindowID())
                            .getWorldPositionStruct().getChunkCoordinate(),
                    eyeScratch.set(0f, 0f, 0f));
        } catch (InternalException e) {
            errorLog(RecorderSetting.RECORDER_MESSAGE_NO_TEMPLATE + recordingBodyTrackStruct.getTemplateName());
            refusedTracks.add(recordingBodyTrackStruct);
            return null;
        }

        if (genderManager.hasGender(recordingBodyTrackStruct.getGenderName())) {

            short genderID = genderManager.getGenderIDFromGenderName(recordingBodyTrackStruct.getGenderName());

            if (entityInstance.getRaceData().allowsGender(genderID))
                entityInstance.setGenderID(genderID);
        }

        track2Clips.put(recordingBodyTrackStruct, resolveClips(recordingBodyTrackStruct));
        track2Puppet.put(recordingBodyTrackStruct, entityInstance);

        return entityInstance;
    }

    private ObjectArrayList<AnimationClipHandle> resolveClips(RecordingBodyTrackStruct recordingBodyTrackStruct) {

        ObjectArrayList<AnimationClipHandle> clips =
                new ObjectArrayList<>(recordingBodyTrackStruct.getClipNames().size());

        for (int i = 0; i < recordingBodyTrackStruct.getClipNames().size(); i++) {

            try {
                clips.add(animationManager.getClipHandleFromClipName(recordingBodyTrackStruct.getClipNames().get(i)));
            } catch (InternalException e) {
                clips.add(null);
            }
        }

        return clips;
    }

    private void dressPuppet(
            RecordingBodyTrackStruct recordingBodyTrackStruct,
            EntityInstance entityInstance,
            float takeTime) {

        int look = recordingBodyTrackStruct.findLook(takeTime);

        if (look == EngineSetting.INDEX_NOT_FOUND || look == track2AppliedLook.getInt(recordingBodyTrackStruct))
            return;

        track2AppliedLook.put(recordingBodyTrackStruct, look);

        if (!saveManager.applyLook(recordingBodyTrackStruct.getLooks().get(look), entityInstance))
            errorLog(RecorderSetting.RECORDER_MESSAGE_LOOK_REFUSED + recordingBodyTrackStruct.getDisplayName());
    }

    // Thrown Items \\

    private void placeItem(RecordingProjectileTrackStruct recordingProjectileTrackStruct, float takeTime) {

        int sample = recordingProjectileTrackStruct.findSample(takeTime);

        if (!RecordingSampleUtility.isPresent(recordingProjectileTrackStruct.getTimes(), sample, takeTime))
            return;

        ItemDefinitionHandle itemDefinitionHandle = resolveItem(recordingProjectileTrackStruct);

        if (itemDefinitionHandle == null)
            return;

        int slot = shownItems.size();

        if (slot == shownItemPlaces.size()) {
            shownItemPlaces.add(new WorldPositionStruct());
            shownItemOrientations.add(new Quaternion());
        }

        float blend = RecordingSampleUtility.resolveBlend(recordingProjectileTrackStruct.getTimes(), sample, takeTime);

        RecordingCurveUtility.resolvePlace(
                resolveWorld(), recordingProjectileTrackStruct, takeTime, sample, blend, shownItemPlaces.get(slot));
        RecordingCurveUtility.resolveOrientation(
                recordingProjectileTrackStruct,
                takeTime,
                recordingProjectileTrackStruct.getOrientationsW(),
                recordingProjectileTrackStruct.getOrientationsX(),
                recordingProjectileTrackStruct.getOrientationsY(),
                recordingProjectileTrackStruct.getOrientationsZ(),
                sample,
                blend,
                shownItemOrientations.get(slot));
        shownItems.add(itemDefinitionHandle);
    }

    private ItemDefinitionHandle resolveItem(RecordingProjectileTrackStruct recordingProjectileTrackStruct) {

        ItemDefinitionHandle itemDefinitionHandle = track2Item.get(recordingProjectileTrackStruct);

        if (itemDefinitionHandle != null || refusedTracks.contains(recordingProjectileTrackStruct))
            return itemDefinitionHandle;

        if (!itemDefinitionManager.hasItem(recordingProjectileTrackStruct.getItemName())) {
            errorLog(RecorderSetting.RECORDER_MESSAGE_NO_ITEM + recordingProjectileTrackStruct.getItemName());
            refusedTracks.add(recordingProjectileTrackStruct);
            return null;
        }

        itemDefinitionHandle =
                itemDefinitionManager.getItemHandleFromItemName(recordingProjectileTrackStruct.getItemName());
        track2Item.put(recordingProjectileTrackStruct, itemDefinitionHandle);

        return itemDefinitionHandle;
    }

    // Vehicles \\

    private void poseVehicle(RecordingVehicleTrackStruct recordingVehicleTrackStruct, float takeTime) {

        int sample = recordingVehicleTrackStruct.findSample(takeTime);

        if (!RecordingSampleUtility.isPresent(recordingVehicleTrackStruct.getTimes(), sample, takeTime))
            return;

        VehicleInstance vehicleInstance = resolveVehicle(recordingVehicleTrackStruct);

        if (vehicleInstance == null)
            return;

        float blend = RecordingSampleUtility.resolveBlend(recordingVehicleTrackStruct.getTimes(), sample, takeTime);
        VehicleHandle vehicleHandle = vehicleInstance.getVehicleHandle();

        RecordingCurveUtility.resolvePlace(
                resolveWorld(), recordingVehicleTrackStruct, takeTime, sample, blend,
                vehicleInstance.getWorldPositionStruct());
        RecordingCurveUtility.resolveOrientation(
                recordingVehicleTrackStruct,
                takeTime,
                recordingVehicleTrackStruct.getOrientationsW(),
                recordingVehicleTrackStruct.getOrientationsX(),
                recordingVehicleTrackStruct.getOrientationsY(),
                recordingVehicleTrackStruct.getOrientationsZ(),
                sample,
                blend,
                vehicleInstance.getOrientation());
        vehicleInstance.refreshRotation();
        vehicleInstance.setRudderAngle(RecordingCurveUtility.resolveFloat(
                recordingVehicleTrackStruct, RecorderCurveProperty.RUDDER, takeTime,
                recordingVehicleTrackStruct.getRudderAngles(), sample, blend));
        vehicleInstance.setThrottle(RecordingCurveUtility.resolveFloat(
                recordingVehicleTrackStruct, RecorderCurveProperty.THROTTLE, takeTime,
                recordingVehicleTrackStruct.getThrottles(), sample, blend));
        vehicleInstance.setInflation(RecordingCurveUtility.resolveFloat(
                recordingVehicleTrackStruct, RecorderCurveProperty.INFLATION, takeTime,
                recordingVehicleTrackStruct.getInflations(), sample, blend));
        vehicleInstance.setAnchored(recordingVehicleTrackStruct.getAnchored().getInt(sample) != 0);

        for (int i = 0; i < Math.min(recordingVehicleTrackStruct.getMastCount(), vehicleHandle.getMastCount()); i++)
            vehicleInstance.setBraceAngle(
            i, RecordingCurveUtility.resolvePart(recordingVehicleTrackStruct, RecorderCurveProperty.BRACE, i,
                    takeTime, recordingVehicleTrackStruct.getBraceAngles(), recordingVehicleTrackStruct.getMastCount(),
                    sample, blend));

        for (int i = 0; i < Math.min(recordingVehicleTrackStruct.getSailCount(), vehicleHandle.getSailCount()); i++)
            vehicleInstance.setSailHoist(
            i, RecordingCurveUtility.resolvePart(recordingVehicleTrackStruct, RecorderCurveProperty.HOIST, i,
                    takeTime, recordingVehicleTrackStruct.getSailHoists(), recordingVehicleTrackStruct.getSailCount(),
                    sample, blend));

        for (int i = 0; i < Math.min(recordingVehicleTrackStruct.getDoorCount(), vehicleHandle.getDoorCount()); i++)
            vehicleInstance.setDoorOpening(
            i, RecordingCurveUtility.resolvePart(recordingVehicleTrackStruct, RecorderCurveProperty.DOOR, i,
                    takeTime, recordingVehicleTrackStruct.getDoorOpenings(), recordingVehicleTrackStruct.getDoorCount(),
                    sample, blend));

        vehicleManager.animate(vehicleInstance, internal.getDeltaTime());
        shownVehicles.add(vehicleInstance);
    }

    private VehicleInstance resolveVehicle(RecordingVehicleTrackStruct recordingVehicleTrackStruct) {

        VehicleInstance vehicleInstance = track2Vehicle.get(recordingVehicleTrackStruct);

        if (vehicleInstance != null || refusedTracks.contains(recordingVehicleTrackStruct))
            return vehicleInstance;

        try {
            vehicleInstance = vehicleManager.createPuppet(
                    vehicleManager.getVehicleHandleFromVehicleName(recordingVehicleTrackStruct.getVehicleName()),
                    resolveWorld(),
                    recordingVehicleTrackStruct.getChunkCoordinate(0),
                    eyeScratch.set(
                    recordingVehicleTrackStruct.getPositionX(0), recordingVehicleTrackStruct.getPositionY(0),
                    recordingVehicleTrackStruct.getPositionZ(0)),
                    new Quaternion(
                            recordingVehicleTrackStruct.getOrientationsW().getFloat(0),
                            recordingVehicleTrackStruct.getOrientationsX().getFloat(0),
                            recordingVehicleTrackStruct.getOrientationsY().getFloat(0),
                            recordingVehicleTrackStruct.getOrientationsZ().getFloat(0)));
        } catch (InternalException e) {
            errorLog(RecorderSetting.RECORDER_MESSAGE_NO_VEHICLE + recordingVehicleTrackStruct.getVehicleName());
            refusedTracks.add(recordingVehicleTrackStruct);
            return null;
        }

        track2Vehicle.put(recordingVehicleTrackStruct, vehicleInstance);

        return vehicleInstance;
    }

    // Render \\

    @Override
    protected void render() {

        if (!sessionActive)
            return;

        EntityInstance entityInstance = playerManager.getPlayerForWindow(context.getWindow().getWindowID());
        long viewerChunk = entityInstance.getWorldPositionStruct().getChunkCoordinate();
        FBOInstance fboInstance = worldSystem.getWorldFbo();

        for (int i = 0; i < shownPuppets.size(); i++)
            entityRenderSystem.pushCharacter(shownPuppets.get(i), false, viewerChunk, fboInstance, context.getWindow());

        for (int i = 0; i < shownItems.size(); i++)
            projectileRenderSystem.pushItem(
                    shownItems.get(i),
                    ItemSetting.ITEM_LOOK_DEFAULT,
                    entityInstance.getWorldHandle(),
                    viewerChunk,
                    shownItemPlaces.get(i).getChunkCoordinate(),
                    shownItemPlaces.get(i).getPosition(),
                    shownItemOrientations.get(i),
                    fboInstance,
                    context.getWindow());

        for (int i = 0; i < shownVehicles.size(); i++)
            vehicleRenderSystem.pushVehicle(
                    shownVehicles.get(i), entityInstance.getWorldHandle(), viewerChunk, fboInstance,
                    context.getWindow());
    }

    // Capture \\

    private void capture() {

        RecordingTakeStruct recordingTakeStruct = recorderManager.getTake();
        float time = recorderManager.getTakeTime();

        if (isDue(time, lastSampleTime, RecorderSetting.RECORDER_SAMPLE_INTERVAL)) {
            this.lastSampleTime = time;
            captureCamera(recordingTakeStruct, time);
            capturePlayer(recordingTakeStruct, time);
            captureClock(recordingTakeStruct, time);
        }

        if (isDue(time, lastWorldSampleTime, RecorderSetting.RECORDER_WORLD_SAMPLE_INTERVAL)) {
            this.lastWorldSampleTime = time;
            captureResidents(recordingTakeStruct, time);
            captureProjectiles(recordingTakeStruct, time);
            captureVehicles(recordingTakeStruct, time);
        }

        if (isDue(time, lastWeatherSampleTime, RecorderSetting.RECORDER_WEATHER_SAMPLE_INTERVAL)) {
            this.lastWeatherSampleTime = time;
            captureWeather(recordingTakeStruct, time);
        }
    }

    private boolean isDue(float time, float lastTime, float interval) {
        return lastTime < 0f || time - lastTime >= interval - RecorderSetting.RECORDER_SAMPLE_TOLERANCE;
    }

    private void captureCamera(RecordingTakeStruct recordingTakeStruct, float time) {

        if (!recordingTakeStruct.holds(RecorderChannel.CAMERA))
            return;

        int windowID = context.getWindow().getWindowID();

        recordingTakeStruct.getCameraTrack().addSample(
                time,
                playerManager.getPlayerForWindow(windowID).getWorldPositionStruct().getChunkCoordinate(),
                playerManager.getCameraForWindow(windowID));
    }

    private void capturePlayer(RecordingTakeStruct recordingTakeStruct, float time) {

        int windowID = context.getWindow().getWindowID();

        if (!recordingTakeStruct.holds(RecorderChannel.PLAYER) || playerManager.isFreeCameraForWindow(windowID))
            return;

        EntityInstance entityInstance = playerManager.getPlayerForWindow(windowID);

        if (!recordingTakeStruct.hasPlayerTrack())
            recordingTakeStruct.setPlayerTrack(
            createBodyTrack(entityInstance, RecorderSetting.RECORDER_PLAYER_DISPLAY_NAME));

        if (recordingTakeStruct.getPlayerTrack() != null)
            captureBody(recordingTakeStruct.getPlayerTrack(), entityInstance, time);
    }

    private void captureClock(RecordingTakeStruct recordingTakeStruct, float time) {
        if (recordingTakeStruct.holds(RecorderChannel.TIME))
            recordingTakeStruct.getClockTrack().addSample(time, clockManager.getElapsedMillis());
    }

    private void captureWeather(RecordingTakeStruct recordingTakeStruct, float time) {
        if (recordingTakeStruct.holds(RecorderChannel.WEATHER))
            recordingTakeStruct.getWeatherTrack().addSample(
                    time,
                    weatherManager.getWeatherDay(),
                    weatherManager.getFlowOffsetXBlocks(),
                    weatherManager.getFlowOffsetZBlocks(),
                    windManager.getGustTime());
    }

    private void captureResidents(RecordingTakeStruct recordingTakeStruct, float time) {

        if (!recordingTakeStruct.holds(RecorderChannel.CHARACTERS))
            return;

        NpcTableStruct npcTableStruct = npcManager.getResidents();
        EntityInstance entityInstance = playerManager.getPlayerForWindow(context.getWindow().getWindowID());

        for (int i = 0; i < npcTableStruct.getCount(); i++) {

            int resident = npcTableStruct.get(i);
            EntityInstance entityEntityInstance = npcTableStruct.getEntityInstance(resident);

            if (!isNear(
                    entityEntityInstance.getWorldHandle(),
                    entityEntityInstance.getWorldPositionStruct().getChunkCoordinate(), entityInstance,
                    EntitySetting.NPC_RENDER_CHUNK_RADIUS))
                continue;

            RecordingBodyTrackStruct recordingBodyTrackStruct = resident2Track.get(entityEntityInstance);

            if (recordingBodyTrackStruct == null) {

                recordingBodyTrackStruct =
                        createBodyTrack(entityEntityInstance, npcTableStruct.getNpcHandle(resident).getNpcName());

                if (recordingBodyTrackStruct == null)
                    continue;

                resident2Track.put(entityEntityInstance, recordingBodyTrackStruct);
                recordingTakeStruct.getResidentTracks().add(recordingBodyTrackStruct);
            }

            captureBody(recordingBodyTrackStruct, entityEntityInstance, time);
        }
    }

    private void captureProjectiles(RecordingTakeStruct recordingTakeStruct, float time) {

        if (!recordingTakeStruct.holds(RecorderChannel.ITEMS))
            return;

        ObjectArrayList<ProjectileInstance> projectiles = projectileManager.getProjectiles();
        EntityInstance entityInstance = playerManager.getPlayerForWindow(context.getWindow().getWindowID());

        for (int i = 0; i < projectiles.size(); i++) {

            ProjectileInstance projectileInstance = projectiles.get(i);
            WorldPositionStruct worldPositionStruct = projectileInstance.getWorldPositionStruct();

            if (!isNear(projectileInstance.getWorldHandle(), worldPositionStruct.getChunkCoordinate(), entityInstance,
                    CombatSetting.PROJECTILE_RENDER_CHUNK_RADIUS))
                continue;

            RecordingProjectileTrackStruct recordingProjectileTrackStruct = projectile2Track.get(projectileInstance);

            if (recordingProjectileTrackStruct == null) {
                recordingProjectileTrackStruct = new RecordingProjectileTrackStruct(
                        projectileInstance.getItemInstance().getItemDefinitionHandle().getItemName());
                projectile2Track.put(projectileInstance, recordingProjectileTrackStruct);
                recordingTakeStruct.getProjectileTracks().add(recordingProjectileTrackStruct);
            }

            recordingProjectileTrackStruct.addSample(
                    time, worldPositionStruct.getChunkCoordinate(), worldPositionStruct.getPosition(),
                    projectileInstance.getOrientation());
        }
    }

    private void captureVehicles(RecordingTakeStruct recordingTakeStruct, float time) {

        if (!recordingTakeStruct.holds(RecorderChannel.VEHICLES))
            return;

        ObjectArrayList<VehicleInstance> vehicles = vehicleManager.getVehicles();
        EntityInstance entityInstance = playerManager.getPlayerForWindow(context.getWindow().getWindowID());

        for (int i = 0; i < vehicles.size(); i++) {

            VehicleInstance vehicleInstance = vehicles.get(i);

            if (vehicleInstance.isBuilding() || !isNear(
                    vehicleInstance.getWorldHandle(), vehicleInstance.getWorldPositionStruct().getChunkCoordinate(),
                    entityInstance,
                    VehicleSetting.VEHICLE_RENDER_CHUNK_RADIUS))
                continue;

            RecordingVehicleTrackStruct recordingVehicleTrackStruct = vehicle2Track.get(vehicleInstance);

            if (recordingVehicleTrackStruct == null) {

                VehicleHandle vehicleHandle = vehicleInstance.getVehicleHandle();

                recordingVehicleTrackStruct = new RecordingVehicleTrackStruct(
                        vehicleHandle.getVehicleName(),
                        vehicleHandle.getMastCount(),
                        vehicleHandle.getSailCount(),
                        vehicleHandle.getDoorCount());
                vehicle2Track.put(vehicleInstance, recordingVehicleTrackStruct);
                recordingTakeStruct.getVehicleTracks().add(recordingVehicleTrackStruct);
            }

            recordingVehicleTrackStruct.addSample(time, vehicleInstance);
        }
    }

    private RecordingBodyTrackStruct createBodyTrack(EntityInstance entityInstance, String displayName) {

        String templateName = entityManager.getTemplateName(entityInstance.getEntityData());

        if (templateName == null)
            return null;

        return new RecordingBodyTrackStruct(
                templateName,
                genderManager.getGenderHandleFromGenderID(entityInstance.getGenderID()).getGenderName(),
                displayName);
    }

    private void captureBody(
            RecordingBodyTrackStruct recordingBodyTrackStruct,
            EntityInstance entityInstance,
            float time) {

        int lookSignature = resolveLookSignature(entityInstance);

        if (lookSignature != recordingBodyTrackStruct.getLookSignature()) {
            recordingBodyTrackStruct.setLookSignature(lookSignature);
            recordingBodyTrackStruct.addLook(time, saveManager.captureLook(entityInstance));
        }

        recordingBodyTrackStruct.addSample(time, entityInstance);
    }

    private int resolveLookSignature(EntityInstance entityInstance) {

        InventoryHandle inventoryHandle = entityInstance.getInventoryHandle();
        int signature = Float.floatToIntBits(entityInstance.getWeight());

        if (entityInstance.hasAppearance()) {

            AppearanceHandle appearanceHandle = entityInstance.getAppearanceHandle();

            for (int i = 0; i < appearanceHandle.getAppearanceData().getColorCount(); i++)
                signature = mixColor(signature, appearanceHandle.getColor(i));

            for (int i = 0; i < entityInstance.getRaceData().getAppearanceData().getShapeCount(); i++)
                signature = signature * RecorderSetting.RECORDER_LOOK_HASH_PRIME
                        + Float.floatToIntBits(appearanceHandle.getShapeValue(i));
        }

        for (EquipmentBoxStruct equipmentBoxStruct : inventoryHandle.getEquipmentBoxes()) {

            signature = signature * RecorderSetting.RECORDER_LOOK_HASH_PRIME
                    + (inventoryHandle.hasItem(equipmentBoxStruct)
                            ? inventoryHandle.getItem(equipmentBoxStruct).getItemDefinitionHandle().getItemName()
                                    .hashCode()
                            : 0);
            signature = signature * RecorderSetting.RECORDER_LOOK_HASH_PRIME
                    + (inventoryHandle.isHidden(equipmentBoxStruct) ? 1 : 0);
        }

        return signature;
    }

    private int mixColor(int signature, Color color) {

        signature = signature * RecorderSetting.RECORDER_LOOK_HASH_PRIME + Float.floatToIntBits(color.r);
        signature = signature * RecorderSetting.RECORDER_LOOK_HASH_PRIME + Float.floatToIntBits(color.g);

        return signature * RecorderSetting.RECORDER_LOOK_HASH_PRIME + Float.floatToIntBits(color.b);
    }

    // Utility \\

    private boolean isNear(WorldHandle worldHandle, long chunkCoordinate, EntityInstance entityInstance, int radius) {

        if (worldHandle != entityInstance.getWorldHandle())
            return false;

        long delta = WorldWrapUtility.unwrapToGridCoordinate(
                worldHandle, entityInstance.getWorldPositionStruct().getChunkCoordinate(), chunkCoordinate);

        return Math.abs(Coordinate2Long.unpackX(delta)) <= radius && Math.abs(Coordinate2Long.unpackY(delta)) <= radius;
    }

    private WorldHandle resolveWorld() {
        return playerManager.getPlayerForWindow(context.getWindow().getWindowID()).getWorldHandle();
    }
}
