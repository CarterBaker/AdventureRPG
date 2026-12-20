package application.bootstrap.vehiclepipeline.vehiclemanager;

import application.bootstrap.soundpipeline.soundcue.SoundLoopInstance;
import application.bootstrap.soundpipeline.soundcuemanager.SoundCueManager;
import application.bootstrap.soundpipeline.soundmanager.SoundManager;
import application.bootstrap.vehiclepipeline.VehicleSetting;
import application.bootstrap.vehiclepipeline.vehicle.VehicleHandle;
import application.bootstrap.vehiclepipeline.vehicle.VehicleInstance;
import application.bootstrap.vehiclepipeline.vehicle.VehicleSoundInstance;
import application.bootstrap.worldpipeline.world.WorldHandle;
import application.bootstrap.worldpipeline.world.WorldPositionStruct;
import engine.root.BranchPackage;
import engine.util.mathematics.vectors.Vector3;
import it.unimi.dsi.fastutil.objects.Object2ObjectOpenHashMap;

class VehicleSoundBranch extends BranchPackage {

    /*
     * Sounds every vehicle in the world. Each holds four loops from the moment it is spawned until it leaves: its hull
     * creaking always while it floats and harder as it moves or turns, its wake rushing with its speed, its sails
     * luffing by how far they are set and how hard the wind blows, and its rigging straining in that wind. A vehicle
     * beyond the reach of any of them holds them silent, giving their voices back. Its sails being hoisted or set, its
     * anchor, its helm, its doors and its hull striking the ground each sound once where it floats, the ground no more
     * often than its cooldown allows.
     */

    // Internal
    private SoundManager soundManager;
    private SoundCueManager soundCueManager;
    private VehicleRigBranch vehicleRigBranch;

    // Cues
    private int hullCueID;
    private int wakeCueID;
    private int sailsCueID;
    private int riggingCueID;
    private int sailHoistCueID;
    private int sailSetCueID;
    private int anchorCueID;
    private int helmCueID;
    private int doorCueID;
    private int groundCueID;

    // Vehicles
    private Object2ObjectOpenHashMap<VehicleInstance, VehicleSoundInstance> vehicle2VehicleSound;

    // Internal \\

    @Override
    protected void create() {

        // Vehicles
        this.vehicle2VehicleSound = new Object2ObjectOpenHashMap<>();
    }

    @Override
    protected void get() {

        this.soundManager = get(SoundManager.class);
        this.soundCueManager = get(SoundCueManager.class);
        this.vehicleRigBranch = get(VehicleRigBranch.class);
    }

    @Override
    protected void awake() {

        // Cues
        this.hullCueID = soundCueManager.getCueIDFromCueName(VehicleSetting.SOUND_CUE_SHIP_HULL);
        this.wakeCueID = soundCueManager.getCueIDFromCueName(VehicleSetting.SOUND_CUE_SHIP_WAKE);
        this.sailsCueID = soundCueManager.getCueIDFromCueName(VehicleSetting.SOUND_CUE_SHIP_SAILS);
        this.riggingCueID = soundCueManager.getCueIDFromCueName(VehicleSetting.SOUND_CUE_SHIP_RIGGING);
        this.sailHoistCueID = soundCueManager.getCueIDFromCueName(VehicleSetting.SOUND_CUE_SAIL_HOIST);
        this.sailSetCueID = soundCueManager.getCueIDFromCueName(VehicleSetting.SOUND_CUE_SAIL_SET);
        this.anchorCueID = soundCueManager.getCueIDFromCueName(VehicleSetting.SOUND_CUE_ANCHOR);
        this.helmCueID = soundCueManager.getCueIDFromCueName(VehicleSetting.SOUND_CUE_HELM);
        this.doorCueID = soundCueManager.getCueIDFromCueName(VehicleSetting.SOUND_CUE_SHIP_DOOR);
        this.groundCueID = soundCueManager.getCueIDFromCueName(VehicleSetting.SOUND_CUE_SHIP_GROUND);
    }

    // Management \\

    void attach(VehicleInstance vehicleInstance) {

        VehicleSoundInstance vehicleSoundInstance = create(VehicleSoundInstance.class);

        vehicleSoundInstance.constructor(
                createLoop(hullCueID),
                createLoop(wakeCueID),
                createLoop(sailsCueID),
                createLoop(riggingCueID));
        vehicle2VehicleSound.put(vehicleInstance, vehicleSoundInstance);
    }

    void detach(VehicleInstance vehicleInstance) {

        VehicleSoundInstance vehicleSoundInstance = vehicle2VehicleSound.remove(vehicleInstance);

        if (vehicleSoundInstance == null)
            return;

        vehicleSoundInstance.getHullLoop().stop();
        vehicleSoundInstance.getWakeLoop().stop();
        vehicleSoundInstance.getSailLoop().stop();
        vehicleSoundInstance.getRiggingLoop().stop();
    }

    private SoundLoopInstance createLoop(int cueID) {

        SoundLoopInstance soundLoopInstance = create(SoundLoopInstance.class);

        soundLoopInstance.constructor(cueID);

        return soundLoopInstance;
    }

    // Update \\

    void update(VehicleInstance vehicleInstance, boolean moving) {

        VehicleSoundInstance vehicleSoundInstance = vehicle2VehicleSound.get(vehicleInstance);

        if (vehicleSoundInstance == null)
            return;

        vehicleSoundInstance.setGroundCooldown(Math.max(0f,
                vehicleSoundInstance.getGroundCooldown() - internal.getDeltaTime()));

        WorldHandle worldHandle = vehicleInstance.getWorldHandle();
        WorldPositionStruct placeWorldPositionStruct = vehicleInstance.getWorldPositionStruct();
        boolean heard = moving
                && soundManager.getListenerDistance(worldHandle,
                        placeWorldPositionStruct) <= VehicleSetting.SOUND_SHIP_HEARING_DISTANCE;
        Vector3 velocity = vehicleInstance.getVelocity();
        float speed = (float) Math.sqrt(velocity.x * velocity.x + velocity.z * velocity.z);
        float wind = Math.min(1f,
                vehicleRigBranch.resolveWindSpeed(vehicleInstance) / VehicleSetting.SOUND_SHIP_WIND_FULL);
        float motion = Math.min(1f, Math.max(
                speed / VehicleSetting.SOUND_SHIP_SPEED_FULL,
                vehicleInstance.getAngularVelocity().length() / VehicleSetting.SOUND_SHIP_TURN_FULL));

        hold(vehicleSoundInstance.getHullLoop(), heard,
                VehicleSetting.SOUND_SHIP_HULL_REST + (1f - VehicleSetting.SOUND_SHIP_HULL_REST) * motion,
                worldHandle, placeWorldPositionStruct);
        hold(vehicleSoundInstance.getWakeLoop(), heard, Math.min(1f, speed / VehicleSetting.SOUND_SHIP_SPEED_FULL),
                worldHandle, placeWorldPositionStruct);
        hold(vehicleSoundInstance.getSailLoop(), heard, resolveSetShare(vehicleInstance) * wind, worldHandle,
                placeWorldPositionStruct);
        hold(vehicleSoundInstance.getRiggingLoop(), heard, wind, worldHandle, placeWorldPositionStruct);
    }

    private void hold(
            SoundLoopInstance soundLoopInstance,
            boolean heard,
            float intensity,
            WorldHandle worldHandle,
            WorldPositionStruct placeWorldPositionStruct) {
        soundLoopInstance.holdAt(heard ? intensity : 0f, worldHandle, placeWorldPositionStruct);
    }

    private float resolveSetShare(VehicleInstance vehicleInstance) {

        VehicleHandle vehicleHandle = vehicleInstance.getVehicleHandle();
        int sailCount = vehicleHandle.getSailCount();

        if (sailCount == 0)
            return 0f;

        float hoisted = 0f;

        for (int sailIndex = 0; sailIndex < sailCount; sailIndex++)
            hoisted += vehicleInstance.getSailHoist(sailIndex);

        return hoisted / sailCount;
    }

    // Moments \\

    void hoist(VehicleInstance vehicleInstance, boolean set) {

        play(sailHoistCueID, 1f, vehicleInstance);

        if (set)
            play(sailSetCueID, 1f, vehicleInstance);
    }

    void anchor(VehicleInstance vehicleInstance) {
        play(anchorCueID, 1f, vehicleInstance);
    }

    void helm(VehicleInstance vehicleInstance) {
        play(helmCueID, 1f, vehicleInstance);
    }

    void door(VehicleInstance vehicleInstance) {
        play(doorCueID, 1f, vehicleInstance);
    }

    void ground(VehicleInstance vehicleInstance, float impactSpeed) {

        VehicleSoundInstance vehicleSoundInstance = vehicle2VehicleSound.get(vehicleInstance);

        if (vehicleSoundInstance == null || vehicleSoundInstance.getGroundCooldown() > 0f
                || impactSpeed < VehicleSetting.SOUND_SHIP_GROUND_SPEED_MIN)
            return;

        vehicleSoundInstance.setGroundCooldown(VehicleSetting.SOUND_SHIP_GROUND_SECONDS);
        play(groundCueID, Math.min(1f, impactSpeed / VehicleSetting.SOUND_SHIP_GROUND_SPEED_LOUD), vehicleInstance);
    }

    private void play(int cueID, float volumeScale, VehicleInstance vehicleInstance) {
        soundCueManager.playCueAt(cueID, volumeScale, vehicleInstance.getWorldHandle(),
                vehicleInstance.getWorldPositionStruct());
    }
}
