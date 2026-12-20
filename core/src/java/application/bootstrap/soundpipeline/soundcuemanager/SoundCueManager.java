package application.bootstrap.soundpipeline.soundcuemanager;

import java.util.SplittableRandom;

import application.bootstrap.soundpipeline.SoundSetting;
import application.bootstrap.soundpipeline.sound.SoundHandle;
import application.bootstrap.soundpipeline.soundcue.SoundCueHandle;
import application.bootstrap.soundpipeline.soundcue.SoundSurfaceStruct;
import application.bootstrap.soundpipeline.soundmanager.SoundManager;
import application.bootstrap.worldpipeline.world.WorldHandle;
import application.bootstrap.worldpipeline.world.WorldPositionStruct;
import engine.root.EngineSetting;
import engine.root.ManagerPackage;
import engine.util.mathematics.vectors.Vector3;
import engine.util.registry.RegistryUtility;
import it.unimi.dsi.fastutil.ints.IntArrayList;
import it.unimi.dsi.fastutil.objects.Object2IntOpenHashMap;
import it.unimi.dsi.fastutil.objects.Object2ObjectOpenHashMap;
import it.unimi.dsi.fastutil.objects.ObjectArrayList;

public class SoundCueManager extends ManagerPackage {

    /*
     * Owns the palette of sound cues — what the game plays for each kind of moment — and plays them through
     * SoundManager, so a system names the moment and the data decides how it sounds. Each play picks one of the cue's
     * sounds at random, never the one it played last while it has another, and strays from the cue's volume and pitch
     * by up to their variances. A cue's sounds resolve to IDs the first time it plays, each asked for then and decoded
     * in the background, and a play whose sound has not landed yet is skipped; a sound not in the project yet is left
     * out, and a cue left with none plays nothing and says so once, so the game runs whole while its sounds are still
     * being gathered. A system resolves a cue's name to its ID once and plays by ID; SoundLoopInstance holds a cue as a
     * loop that fades with its intensity. A sound placed farther from the camera than it carries is not begun, so
     * distant footsteps never take a voice from what is heard. A surface — what a block or covering is made of — names
     * four cues under one folder, resolved once and shared by everything made of it.
     */

    // Internal
    private SoundManager soundManager;

    // Palette
    private Object2IntOpenHashMap<String> cueName2CueID;
    private ObjectArrayList<SoundCueHandle> cueID2CueHandle;

    // Surfaces
    private Object2ObjectOpenHashMap<String, SoundSurfaceStruct> surfaceName2SurfaceStruct;

    // Random
    private SplittableRandom random;

    // Scratch
    private IntArrayList resolveScratch;

    // Internal \\

    @Override
    protected void create() {

        // Palette
        this.cueName2CueID = RegistryUtility.createNameIndex();
        this.cueID2CueHandle = RegistryUtility.createPalette();

        // Surfaces
        this.surfaceName2SurfaceStruct = new Object2ObjectOpenHashMap<>();

        // Random
        this.random = new SplittableRandom(SoundSetting.SOUND_CUE_RANDOM_SEED);

        // Scratch
        this.resolveScratch = new IntArrayList();

        create(SoundCueLoader.class);
    }

    @Override
    protected void get() {
        this.soundManager = get(SoundManager.class);
    }

    // Management \\

    int registerCueName(String cueName) {
        return RegistryUtility.registerID(
                cueName2CueID, cueID2CueHandle, cueName, EngineSetting.REGISTRY_INT_ID_COUNT);
    }

    void addCue(SoundCueHandle soundCueHandle) {

        if (cueID2CueHandle.get(soundCueHandle.getCueID()) != null)
            throwException("Duplicate sound cue name: '" + soundCueHandle.getCueName()
                    + "' was registered more than once");

        cueID2CueHandle.set(soundCueHandle.getCueID(), soundCueHandle);
    }

    // On-Demand \\

    public void request(String cueName) {
        ((SoundCueLoader) internalLoader).request(cueName);
    }

    // Play \\

    public int playCue(int cueID) {
        return playCue(cueID, 1f);
    }

    public int playCue(int cueID, float volumeScale) {
        return start(cueID, volumeScale, null, 0L, 0f, 0f, 0f);
    }

    public int playCueAt(int cueID, WorldHandle worldHandle, WorldPositionStruct placeWorldPositionStruct) {
        return playCueAt(cueID, 1f, worldHandle, placeWorldPositionStruct);
    }

    public int playCueAt(
            int cueID,
            float volumeScale,
            WorldHandle worldHandle,
            WorldPositionStruct placeWorldPositionStruct) {

        Vector3 position = placeWorldPositionStruct.getPosition();

        return start(cueID, volumeScale, worldHandle, placeWorldPositionStruct.getChunkCoordinate(),
                position.x, position.y, position.z);
    }

    public int playCueAt(
            int cueID,
            float volumeScale,
            WorldHandle worldHandle,
            long chunkCoordinate,
            float x,
            float y,
            float z) {
        return start(cueID, volumeScale, worldHandle, chunkCoordinate, x, y, z);
    }

    private int start(
            int cueID,
            float volumeScale,
            WorldHandle worldHandle,
            long chunkCoordinate,
            float x,
            float y,
            float z) {

        if (cueID == EngineSetting.INDEX_NOT_FOUND)
            return EngineSetting.INDEX_NOT_FOUND;

        SoundCueHandle soundCueHandle = getCueHandleFromCueID(cueID);
        int soundID = pickSound(soundCueHandle);

        if (soundID == EngineSetting.INDEX_NOT_FOUND || volumeScale <= 0f || !soundManager.isSoundLoaded(soundID)
                || worldHandle != null && isBeyondHearing(soundID, worldHandle, chunkCoordinate, x, y, z))
            return EngineSetting.INDEX_NOT_FOUND;

        float volume =
                Math
                .clamp(soundCueHandle.getVolume() * volumeScale * stray(soundCueHandle.getVolumeVariance()), 0f, 1f);
        float pitch = soundCueHandle.getPitch() * stray(soundCueHandle.getPitchVariance());

        return worldHandle != null
                ? soundManager.playSoundAt(soundID, volume, pitch, 0f, worldHandle, chunkCoordinate, x, y, z)
                : soundManager.playSound(soundID, volume, pitch, 0f);
    }

    private int pickSound(SoundCueHandle soundCueHandle) {

        if (!soundCueHandle.isResolved())
            resolve(soundCueHandle);

        int[] soundIDs = soundCueHandle.getSoundIDs();

        if (soundIDs.length == 0)
            return EngineSetting.INDEX_NOT_FOUND;

        int last = soundCueHandle.getLastVariant();
        int variant = soundIDs.length == 1 ? 0
                : last < 0 ? random.nextInt(soundIDs.length)
                        : random.nextInt(soundIDs.length - 1);

        if (soundIDs.length > 1 && last >= 0 && variant >= last)
            variant++;

        soundCueHandle.setLastVariant(variant);

        return soundIDs[variant];
    }

    private void resolve(SoundCueHandle soundCueHandle) {

        String[] soundNames = soundCueHandle.getSoundNames();

        resolveScratch.clear();

        for (int i = 0; i < soundNames.length; i++) {

            int soundID = soundManager.requestSoundAsync(soundNames[i]);

            if (soundID != EngineSetting.INDEX_NOT_FOUND)
                resolveScratch.add(soundID);
        }

        soundCueHandle.resolve(resolveScratch.toIntArray());

        if (resolveScratch.isEmpty())
            log("Sound cue '" + soundCueHandle.getCueName() + "' plays nothing yet: none of its sounds is under '"
                    + EngineSetting.SOUND_PATH + "'.");
    }

    private boolean isBeyondHearing(
            int soundID,
            WorldHandle worldHandle,
            long chunkCoordinate,
            float x,
            float y,
            float z) {

        SoundHandle soundHandle = soundManager.getSoundHandleFromSoundID(soundID);
        float distance = soundManager.getListenerDistance(worldHandle, chunkCoordinate, x, y, z);

        return soundHandle.isSpatial() && distance > soundHandle.getMaxDistance();
    }

    private float stray(float variance) {
        return variance > 0f ? 1f + (float) ((random.nextDouble() * EngineSetting.SIGNED_UNIT_SPAN - 1.0) * variance)
                : 1f;
    }

    // Surfaces \\

    public SoundSurfaceStruct getSurfaceStruct(String surfaceName) {

        if (surfaceName.equals(SoundSetting.SOUND_SURFACE_NONE))
            return null;

        SoundSurfaceStruct soundSurfaceStruct = surfaceName2SurfaceStruct.get(surfaceName);

        if (soundSurfaceStruct == null) {

            String folder = SoundSetting.SOUND_SURFACE_CUE_PATH + surfaceName;

            soundSurfaceStruct = new SoundSurfaceStruct(
                    getCueIDFromCueName(folder + SoundSetting.SOUND_SURFACE_STEP_CUE),
                    getCueIDFromCueName(folder + SoundSetting.SOUND_SURFACE_DIG_CUE),
                    getCueIDFromCueName(folder + SoundSetting.SOUND_SURFACE_BREAK_CUE),
                    getCueIDFromCueName(folder + SoundSetting.SOUND_SURFACE_PLACE_CUE));
            surfaceName2SurfaceStruct.put(surfaceName, soundSurfaceStruct);
        }

        return soundSurfaceStruct;
    }

    // Accessible \\

    public boolean hasCue(String cueName) {
        return RegistryUtility.getHandle(cueName2CueID, cueID2CueHandle, cueName) != null;
    }

    public int getCueIDFromCueName(String cueName) {

        if (!hasCue(cueName) && internalLoader != null)
            request(cueName);

        if (!hasCue(cueName))
            throwException("Sound cue \"" + cueName + "\" was not found under '" + SoundSetting.SOUND_CUE_PATH
                    + "' — check the name matches the file's path below it, without its extension.");

        return cueName2CueID.getInt(cueName);
    }

    public SoundCueHandle getCueHandleFromCueID(int cueID) {

        SoundCueHandle soundCueHandle = RegistryUtility.getHandle(cueID2CueHandle, cueID);

        if (soundCueHandle == null)
            throwException("No handle registered for sound cue ID: " + cueID);

        return soundCueHandle;
    }
}
