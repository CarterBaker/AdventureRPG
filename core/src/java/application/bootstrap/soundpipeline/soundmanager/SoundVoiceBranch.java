package application.bootstrap.soundpipeline.soundmanager;

import application.bootstrap.soundpipeline.SoundSetting;
import application.bootstrap.soundpipeline.sound.SoundCategory;
import application.bootstrap.soundpipeline.sound.SoundHandle;
import application.bootstrap.soundpipeline.sound.SoundVoiceStruct;
import application.bootstrap.worldpipeline.util.WorldWrapUtility;
import application.bootstrap.worldpipeline.world.WorldHandle;
import engine.root.BranchPackage;
import engine.root.EngineContext;
import engine.root.EngineSetting;
import engine.util.mathematics.extras.Coordinate2Long;
import engine.util.mathematics.vectors.Vector3;

class SoundVoiceBranch extends BranchPackage {

    /*
     * Plays sounds through a fixed pool of voices, one audio source each, made once the device opens. A sound takes a
     * free voice, else the oldest voice that does not loop, else the oldest of all. A voice answers only to the handle
     * it was given, so a handle kept after its sound ended does nothing. The listener always stands at the origin of
     * the audio scene facing the way the listening camera faces, and a placed voice stands at its offset from the
     * camera through the world's wrap, worked out again whenever the camera or the voice moves; a voice placed in
     * another world than the camera's is silent. A voice's loudness is its own volume times its sound's, its category's
     * and the master volume, the last two read from the player's settings and set again on every voice the frame they
     * change. What a voice sounds like from where the camera stands — how loud once its distance fades it, and how far
     * to the left or the right — is worked out the way the device does, so a recording can mix it again. Each frame a
     * voice whose sound has run out is let go.
     */

    // Pool
    private SoundVoiceStruct[] voices;
    private boolean audible;
    private long nextSerial;
    private float masterVolume;
    private float[] categoryVolumes;

    // Listener
    private WorldHandle listenerWorldHandle;
    private long listenerChunk;
    private Vector3 listenerPosition;
    private Vector3 listenerDirection;
    private Vector3 listenerUp;
    private float[] listenerOrientation;
    private boolean listenerSilenced;

    // Scratch
    private Vector3 offsetScratch;

    // Internal \\

    @Override
    protected void create() {

        // Pool
        this.voices = new SoundVoiceStruct[0];

        // Volume
        this.categoryVolumes = new float[SoundCategory.VALUES.length];
        readVolumes();

        // Listener
        this.listenerPosition = new Vector3();
        this.listenerDirection = new Vector3(0f, 0f, SoundSetting.SOUND_LISTENER_FALLBACK_FORWARD_Z);
        this.listenerUp = new Vector3(0f, SoundSetting.SOUND_LISTENER_FALLBACK_UP_Y, 0f);
        this.listenerOrientation = new float[SoundSetting.SOUND_LISTENER_ORIENTATION_FLOATS];

        // Scratch
        this.offsetScratch = new Vector3();
    }

    // Device \\

    void open() {

        this.voices = new SoundVoiceStruct[SoundSetting.SOUND_VOICE_COUNT];

        for (int i = 0; i < voices.length; i++)
            voices[i] = new SoundVoiceStruct(EngineContext.audio.alGenSource(), i);

        EngineContext.audio.alDistanceModel(EngineSetting.AL_INVERSE_DISTANCE_CLAMPED);
        EngineContext.audio.alListener3f(EngineSetting.AL_POSITION, 0f, 0f, 0f);
        orientListener();
        this.audible = true;
    }

    void close() {

        for (int i = 0; i < voices.length; i++) {
            EngineContext.audio.alSourceStop(voices[i].getSource());
            EngineContext.audio.alDeleteSource(voices[i].getSource());
        }

        this.voices = new SoundVoiceStruct[0];
        this.audible = false;
    }

    // Update \\

    @Override
    protected void update() {

        if (haveVolumesChanged()) {
            readVolumes();
            applyGains();
        }

        for (int i = 0; i < voices.length; i++) {

            SoundVoiceStruct soundVoiceStruct = voices[i];

            if (soundVoiceStruct.isActive() && !soundVoiceStruct.isPaused() && EngineContext.audio.alGetSourcei(
                    soundVoiceStruct.getSource(), EngineSetting.AL_SOURCE_STATE) != EngineSetting.AL_PLAYING)
                soundVoiceStruct.end();
        }
    }

    // Start \\

    int start(
            SoundHandle soundHandle,
            int ownerWindowID,
            float volume,
            float pitch,
            float offsetSeconds,
            boolean looping,
            WorldHandle worldHandle,
            long chunkCoordinate,
            float x,
            float y,
            float z) {

        if (!audible)
            return EngineSetting.INDEX_NOT_FOUND;

        SoundVoiceStruct soundVoiceStruct = acquire();
        int source = soundVoiceStruct.getSource();
        int handle = soundVoiceStruct.begin(soundHandle, ownerWindowID, volume, pitch, looping,
                internal.getTime(), nextSerial++);

        if (worldHandle != null)
            soundVoiceStruct.place(worldHandle, chunkCoordinate, x, y, z);

        EngineContext.audio.alSourceStop(source);
        EngineContext.audio.alSourcei(source, EngineSetting.AL_BUFFER, soundHandle.getBuffer());
        EngineContext.audio.alSourcei(source, EngineSetting.AL_LOOPING, looping
                ? EngineSetting.AL_TRUE
                : EngineSetting.AL_FALSE);
        EngineContext.audio.alSourcef(source, EngineSetting.AL_PITCH, soundHandle.getPitch() * pitch);
        EngineContext.audio.alSourcef(source, EngineSetting.AL_REFERENCE_DISTANCE, soundHandle.getReferenceDistance());
        EngineContext.audio.alSourcef(source, EngineSetting.AL_MAX_DISTANCE, soundHandle.getMaxDistance());
        EngineContext.audio.alSourcef(source, EngineSetting.AL_ROLLOFF_FACTOR, soundVoiceStruct.isSpatial()
                ? soundHandle.getRolloff()
                : 0f);
        EngineContext.audio.alSourcei(source, EngineSetting.AL_SOURCE_RELATIVE, soundVoiceStruct.isSpatial()
                ? EngineSetting.AL_FALSE
                : EngineSetting.AL_TRUE);
        placeVoice(soundVoiceStruct);
        applyGain(soundVoiceStruct);
        EngineContext.audio.alSourcef(source, EngineSetting.AL_SEC_OFFSET,
                Math.clamp(offsetSeconds, 0f, soundHandle.getLength()));
        EngineContext.audio.alSourcePlay(source);

        return handle;
    }

    private SoundVoiceStruct acquire() {

        SoundVoiceStruct oldestOnceSoundVoiceStruct = null;
        SoundVoiceStruct oldestSoundVoiceStruct = null;

        for (int i = 0; i < voices.length; i++) {

            SoundVoiceStruct soundVoiceStruct = voices[i];

            if (!soundVoiceStruct.isActive())
                return soundVoiceStruct;

            if (oldestSoundVoiceStruct == null || soundVoiceStruct.getSerial() < oldestSoundVoiceStruct.getSerial())
                oldestSoundVoiceStruct = soundVoiceStruct;

            if (!soundVoiceStruct.isLooping()
                    && (oldestOnceSoundVoiceStruct == null
                    || soundVoiceStruct.getSerial() < oldestOnceSoundVoiceStruct.getSerial()))
                oldestOnceSoundVoiceStruct = soundVoiceStruct;
        }

        SoundVoiceStruct takenSoundVoiceStruct =
                oldestOnceSoundVoiceStruct != null ? oldestOnceSoundVoiceStruct : oldestSoundVoiceStruct;

        EngineContext.audio.alSourceStop(takenSoundVoiceStruct.getSource());
        takenSoundVoiceStruct.end();

        return takenSoundVoiceStruct;
    }

    // Control \\

    void stop(int handle) {

        SoundVoiceStruct soundVoiceStruct = resolve(handle);

        if (soundVoiceStruct == null)
            return;

        EngineContext.audio.alSourceStop(soundVoiceStruct.getSource());
        soundVoiceStruct.end();
    }

    void pause(int handle) {

        SoundVoiceStruct soundVoiceStruct = resolve(handle);

        if (soundVoiceStruct == null || soundVoiceStruct.isPaused())
            return;

        EngineContext.audio.alSourcePause(soundVoiceStruct.getSource());
        soundVoiceStruct.setPaused(true);
    }

    void resume(int handle) {

        SoundVoiceStruct soundVoiceStruct = resolve(handle);

        if (soundVoiceStruct == null || !soundVoiceStruct.isPaused())
            return;

        EngineContext.audio.alSourcePlay(soundVoiceStruct.getSource());
        soundVoiceStruct.setPaused(false);
    }

    void setOffset(int handle, float offsetSeconds) {

        SoundVoiceStruct soundVoiceStruct = resolve(handle);

        if (soundVoiceStruct != null)
            EngineContext.audio.alSourcef(soundVoiceStruct.getSource(), EngineSetting.AL_SEC_OFFSET,
                    Math.clamp(offsetSeconds, 0f, soundVoiceStruct.getSoundHandle().getLength()));
    }

    void setVolume(int handle, float volume) {

        SoundVoiceStruct soundVoiceStruct = resolve(handle);

        if (soundVoiceStruct == null)
            return;

        soundVoiceStruct.setVolume(volume);
        applyGain(soundVoiceStruct);
    }

    void setPitch(int handle, float pitch) {

        SoundVoiceStruct soundVoiceStruct = resolve(handle);

        if (soundVoiceStruct == null)
            return;

        soundVoiceStruct.setPitch(pitch);
        EngineContext.audio.alSourcef(soundVoiceStruct.getSource(), EngineSetting.AL_PITCH,
                soundVoiceStruct.getSoundHandle().getPitch() * pitch);
    }

    void setLooping(int handle, boolean looping) {

        SoundVoiceStruct soundVoiceStruct = resolve(handle);

        if (soundVoiceStruct == null)
            return;

        soundVoiceStruct.setLooping(looping);
        EngineContext.audio.alSourcei(soundVoiceStruct.getSource(), EngineSetting.AL_LOOPING, looping
                ? EngineSetting.AL_TRUE
                : EngineSetting.AL_FALSE);
    }

    void move(int handle, WorldHandle worldHandle, long chunkCoordinate, float x, float y, float z) {

        SoundVoiceStruct soundVoiceStruct = resolve(handle);

        if (soundVoiceStruct == null || !soundVoiceStruct.isSpatial())
            return;

        soundVoiceStruct.place(worldHandle, chunkCoordinate, x, y, z);
        placeVoice(soundVoiceStruct);
        applyGain(soundVoiceStruct);
    }

    float getOffset(int handle) {

        SoundVoiceStruct soundVoiceStruct = resolve(handle);

        return soundVoiceStruct != null
                ? EngineContext.audio.alGetSourcef(soundVoiceStruct.getSource(), EngineSetting.AL_SEC_OFFSET)
                : 0f;
    }

    SoundVoiceStruct resolve(int handle) {

        int slot = handle & SoundSetting.SOUND_VOICE_SLOT_MASK;

        if (handle < 0 || slot >= voices.length || !voices[slot].answers(handle))
            return null;

        return voices[slot];
    }

    // Volume \\

    private boolean haveVolumesChanged() {

        if (settings.masterVolume != masterVolume)
            return true;

        for (int i = 0; i < categoryVolumes.length; i++)
            if (resolveSettingsVolume(SoundCategory.VALUES[i]) != categoryVolumes[i])
                return true;

        return false;
    }

    private void readVolumes() {

        this.masterVolume = settings.masterVolume;

        for (int i = 0; i < categoryVolumes.length; i++)
            categoryVolumes[i] = resolveSettingsVolume(SoundCategory.VALUES[i]);
    }

    private float resolveSettingsVolume(SoundCategory category) {
        return switch (category) {
            case MUSIC -> settings.musicVolume;
            case EFFECT -> settings.effectVolume;
            case AMBIENT -> settings.ambientVolume;
            case INTERFACE -> settings.interfaceVolume;
            case VOICE -> settings.voiceVolume;
        };
    }

    float getMasterVolume() {
        return masterVolume;
    }

    float getCategoryVolume(SoundCategory category) {
        return categoryVolumes[category.ordinal()];
    }

    private void applyGains() {
        for (int i = 0; i < voices.length; i++)
            if (voices[i].isActive())
                applyGain(voices[i]);
    }

    private void applyGain(SoundVoiceStruct soundVoiceStruct) {

        SoundHandle soundHandle = soundVoiceStruct.getSoundHandle();
        boolean elsewhere = soundVoiceStruct.isSpatial() && soundVoiceStruct.getWorldHandle() != listenerWorldHandle;

        EngineContext.audio.alSourcef(soundVoiceStruct.getSource(), EngineSetting.AL_GAIN, elsewhere ? 0f
                : soundVoiceStruct.getVolume() * soundHandle.getVolume()
                        * categoryVolumes[soundHandle.getCategory().ordinal()] * masterVolume);
    }

    // Listener \\

    void setListenerSilenced(boolean silenced) {

        if (silenced == listenerSilenced)
            return;

        this.listenerSilenced = silenced;
        EngineContext.audio.alListenerf(EngineSetting.AL_GAIN, silenced ? 0f : 1f);
    }

    void placeListener(
            WorldHandle worldHandle,
            long chunkCoordinate,
            Vector3 position,
            Vector3 direction,
            Vector3 up) {

        boolean worldChanged = worldHandle != listenerWorldHandle;

        this.listenerWorldHandle = worldHandle;
        this.listenerChunk = chunkCoordinate;
        listenerPosition.set(position);
        listenerDirection.set(direction);
        listenerUp.set(up);

        if (!audible)
            return;

        orientListener();

        for (int i = 0; i < voices.length; i++) {

            SoundVoiceStruct soundVoiceStruct = voices[i];

            if (!soundVoiceStruct.isActive() || !soundVoiceStruct.isSpatial())
                continue;

            placeVoice(soundVoiceStruct);

            if (worldChanged)
                applyGain(soundVoiceStruct);
        }
    }

    private void orientListener() {

        listenerOrientation[EngineSetting.AXIS_X] = listenerDirection.x;
        listenerOrientation[EngineSetting.AXIS_Y] = listenerDirection.y;
        listenerOrientation[EngineSetting.AXIS_Z] = listenerDirection.z;
        listenerOrientation[SoundSetting.SOUND_LISTENER_UP_OFFSET + EngineSetting.AXIS_X] = listenerUp.x;
        listenerOrientation[SoundSetting.SOUND_LISTENER_UP_OFFSET + EngineSetting.AXIS_Y] = listenerUp.y;
        listenerOrientation[SoundSetting.SOUND_LISTENER_UP_OFFSET + EngineSetting.AXIS_Z] = listenerUp.z;
        EngineContext.audio.alListenerfv(EngineSetting.AL_ORIENTATION, listenerOrientation);
    }

    private void placeVoice(SoundVoiceStruct soundVoiceStruct) {

        if (!soundVoiceStruct.isSpatial() || soundVoiceStruct.getWorldHandle() != listenerWorldHandle) {
            EngineContext.audio.alSource3f(soundVoiceStruct.getSource(), EngineSetting.AL_POSITION, 0f, 0f, 0f);
            return;
        }

        resolveOffset(soundVoiceStruct, offsetScratch);
        EngineContext.audio.alSource3f(soundVoiceStruct.getSource(), EngineSetting.AL_POSITION,
                offsetScratch.x, offsetScratch.y, offsetScratch.z);
    }

    private Vector3 resolveOffset(SoundVoiceStruct soundVoiceStruct, Vector3 out) {

        Vector3 position = soundVoiceStruct.getPosition();

        return resolveOffset(soundVoiceStruct.getChunkCoordinate(), position.x, position.y, position.z, out);
    }

    private Vector3 resolveOffset(long chunkCoordinate, float x, float y, float z, Vector3 out) {

        long delta = WorldWrapUtility.unwrapToGridCoordinate(listenerWorldHandle, listenerChunk, chunkCoordinate);

        return out.set(
                Coordinate2Long.unpackX(delta) * EngineSetting.CHUNK_SIZE + x - listenerPosition.x,
                y - listenerPosition.y,
                Coordinate2Long.unpackY(delta) * EngineSetting.CHUNK_SIZE + z - listenerPosition.z);
    }

    float resolveListenerDistance(WorldHandle worldHandle, long chunkCoordinate, float x, float y, float z) {

        if (worldHandle == null || worldHandle != listenerWorldHandle)
            return Float.MAX_VALUE;

        return resolveOffset(chunkCoordinate, x, y, z, offsetScratch).length();
    }

    // Heard \\

    float resolveHeardGain(SoundVoiceStruct soundVoiceStruct) {

        SoundHandle soundHandle = soundVoiceStruct.getSoundHandle();
        float gain = soundVoiceStruct.getVolume() * soundHandle.getVolume();

        if (!soundVoiceStruct.isSpatial())
            return gain;

        if (soundVoiceStruct.getWorldHandle() != listenerWorldHandle)
            return 0f;

        float reference = soundHandle.getReferenceDistance();
        float distance = Math.clamp(resolveOffset(soundVoiceStruct, offsetScratch).length(),
                reference, soundHandle.getMaxDistance());

        return gain * reference / (reference + soundHandle.getRolloff() * (distance - reference));
    }

    float resolveHeardPan(SoundVoiceStruct soundVoiceStruct) {

        if (!soundVoiceStruct.isSpatial() || soundVoiceStruct.getWorldHandle() != listenerWorldHandle)
            return 0f;

        Vector3 offset = resolveOffset(soundVoiceStruct, offsetScratch);
        float distance = offset.length();
        float rightX = listenerDirection.y * listenerUp.z - listenerDirection.z * listenerUp.y;
        float rightY = listenerDirection.z * listenerUp.x - listenerDirection.x * listenerUp.z;
        float rightZ = listenerDirection.x * listenerUp.y - listenerDirection.y * listenerUp.x;
        float rightLength = (float) Math.sqrt(rightX * rightX + rightY * rightY + rightZ * rightZ);

        if (distance <= 0f || rightLength <= 0f)
            return 0f;

        return Math.clamp((offset.x * rightX + offset.y * rightY + offset.z * rightZ) / (distance * rightLength),
                -1f, 1f);
    }

    // Accessible \\

    boolean isAudible() {
        return audible;
    }

    SoundVoiceStruct[] getVoices() {
        return voices;
    }
}
