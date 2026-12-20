package application.bootstrap.soundpipeline.soundmanager;

import application.bootstrap.soundpipeline.SoundSetting;
import application.bootstrap.soundpipeline.sound.SoundCategory;
import application.bootstrap.soundpipeline.sound.SoundHandle;
import application.bootstrap.soundpipeline.sound.SoundPcmStruct;
import application.bootstrap.soundpipeline.sound.SoundVoiceStruct;
import application.bootstrap.soundpipeline.util.SoundDecodeUtility;
import application.bootstrap.worldpipeline.world.WorldHandle;
import application.bootstrap.worldpipeline.world.WorldPositionStruct;
import application.kernel.windowpipeline.window.WindowInstance;
import application.kernel.windowpipeline.windowmanager.WindowManager;
import engine.root.EngineContext;
import engine.root.EngineSetting;
import engine.root.ManagerPackage;
import engine.util.mathematics.vectors.Vector3;
import engine.util.registry.RegistryUtility;
import it.unimi.dsi.fastutil.objects.Object2IntOpenHashMap;
import it.unimi.dsi.fastutil.objects.ObjectArrayList;

public class SoundManager extends ManagerPackage {

    /*
     * Owns the audio device, the palette of every loaded sound, and the voices they play through, so any system can
     * play any sound: get this manager, then playSound(name) for a sound heard as it is, or playSoundAt(name, world,
     * place) for one placed in the world, which grows quieter with distance and is heard from its side when the sound
     * is spatial. A name is resolved once to its ID for anything played often. Every play hands back a voice handle to
     * stop, pause, resume, seek, quieten or move what it started; a handle whose sound has ended does nothing. Each
     * voice remembers the window whose systems asked for it, so a recording can capture one window's sounds alone. The
     * window playing the game places the listener at its camera every frame; one window can be pinned as the one heard
     * whichever has focus, with its own ambience, music and heartbeat quieted when asked, as a recording session does.
     * The master and category volumes of the player's settings scale everything that plays. With no audio device the
     * game runs silent and every play hands back -1. Decoded samples are only ever kept in the device's buffers; a tool
     * that mixes sounds itself decodes them again. Instrument samples load while the game runs, the first time their
     * note set plays, decoded on a worker and uploaded on the main thread.
     */

    // Internal
    private WindowManager windowManager;
    private SoundVoiceBranch soundVoiceBranch;

    // Palette
    private Object2IntOpenHashMap<String> soundName2SoundID;
    private ObjectArrayList<SoundHandle> soundID2SoundHandle;
    private int soundCount;

    // Heard
    private int pinnedWindowID;
    private boolean pinnedQuiet;

    // Internal \\

    @Override
    protected void create() {

        // Palette
        this.soundName2SoundID = RegistryUtility.createNameIndex();
        this.soundID2SoundHandle = RegistryUtility.createPalette();

        // Heard
        this.pinnedWindowID = EngineSetting.INDEX_NOT_FOUND;

        this.soundVoiceBranch = create(SoundVoiceBranch.class);
        create(SoundLoader.class);
    }

    @Override
    protected void get() {
        this.windowManager = get(WindowManager.class);
    }

    @Override
    protected void awake() {
        if (EngineContext.audio.openDevice())
            soundVoiceBranch.open();
        else
            errorLog("No audio device could be opened; the game runs silent.");
    }

    @Override
    protected void dispose() {

        if (!soundVoiceBranch.isAudible())
            return;

        soundVoiceBranch.close();

        for (int i = 0; i < soundID2SoundHandle.size(); i++) {

            SoundHandle soundHandle = soundID2SoundHandle.get(i);

            if (soundHandle != null)
                EngineContext.audio.alDeleteBuffer(soundHandle.getBuffer());
        }

        EngineContext.audio.closeDevice();
    }

    // Management \\

    int registerSoundName(String soundName) {
        return RegistryUtility.registerID(
                soundName2SoundID, soundID2SoundHandle, soundName, EngineSetting.REGISTRY_INT_ID_COUNT);
    }

    void addSound(SoundHandle soundHandle) {

        if (soundID2SoundHandle.get(soundHandle.getSoundID()) != null)
            throwException("Duplicate sound name: '" + soundHandle.getSoundName()
                    + "' was registered more than once — two files share one name under '"
                    + EngineSetting.SOUND_PATH + "'.");

        soundID2SoundHandle.set(soundHandle.getSoundID(), soundHandle);
        this.soundCount++;
    }

    int createBuffer(SoundPcmStruct soundPcmStruct, float loopStartSeconds, float loopEndSeconds) {

        if (!soundVoiceBranch.isAudible())
            return EngineSetting.AL_NONE;

        int buffer = EngineContext.audio.alGenBuffer();

        EngineContext.audio.alBufferData(
                buffer,
                soundPcmStruct.getChannels() == SoundSetting.SOUND_MONO_CHANNELS
                        ? EngineSetting.AL_FORMAT_MONO16
                        : EngineSetting.AL_FORMAT_STEREO16,
                soundPcmStruct.getSamples(),
                soundPcmStruct.getSampleRate());

        if (loopEndSeconds > 0f) {

            int frames = soundPcmStruct.getFrameCount();
            int endFrame = Math.min(Math.round(loopEndSeconds * soundPcmStruct.getSampleRate()), frames);
            int startFrame = Math.min(Math.round(loopStartSeconds * soundPcmStruct.getSampleRate()), endFrame - 1);

            EngineContext.audio.setBufferLoopPoints(buffer, startFrame, endFrame);
        }

        return buffer;
    }

    // On-Demand \\

    public void request(String soundName) {
        ((SoundLoader) internalLoader).request(soundName);
    }

    public int requestSoundAsync(String soundName) {
        return ((SoundLoader) internalLoader).requestAsync(soundName);
    }

    public void requestEverySoundAsync() {
        ((SoundLoader) internalLoader).requestEveryAsync();
    }

    public boolean hasSoundFile(String soundName) {
        return ((SoundLoader) internalLoader).hasFile(soundName);
    }

    public boolean isSoundLoaded(int soundID) {
        return RegistryUtility.getHandle(soundID2SoundHandle, soundID) != null;
    }

    // Play \\

    public int playSound(String soundName) {
        return playSound(getSoundIDFromSoundName(soundName));
    }

    public int playSound(int soundID) {
        return playSound(soundID, SoundSetting.DEFAULT_SOUND_VOLUME, SoundSetting.DEFAULT_SOUND_PITCH, 0f);
    }

    public int playSound(int soundID, float volume, float pitch) {
        return playSound(soundID, volume, pitch, 0f);
    }

    public int playSound(int soundID, float volume, float pitch, float offsetSeconds) {

        SoundHandle soundHandle = getSoundHandleFromSoundID(soundID);

        return soundVoiceBranch.start(soundHandle, resolveOwnerWindowID(), volume, pitch, offsetSeconds,
                soundHandle.isLoop(), null, 0L, 0f, 0f, 0f);
    }

    public int playSoundAt(String soundName, WorldHandle worldHandle, WorldPositionStruct placeWorldPositionStruct) {
        return playSoundAt(getSoundIDFromSoundName(soundName), worldHandle, placeWorldPositionStruct);
    }

    public int playSoundAt(int soundID, WorldHandle worldHandle, WorldPositionStruct placeWorldPositionStruct) {

        Vector3 position = placeWorldPositionStruct.getPosition();

        return playSoundAt(soundID, SoundSetting.DEFAULT_SOUND_VOLUME, SoundSetting.DEFAULT_SOUND_PITCH, 0f,
                worldHandle, placeWorldPositionStruct.getChunkCoordinate(), position.x, position.y, position.z);
    }

    public int playSoundAt(
            int soundID,
            float volume,
            float pitch,
            float offsetSeconds,
            WorldHandle worldHandle,
            long chunkCoordinate,
            float x,
            float y,
            float z) {

        SoundHandle soundHandle = getSoundHandleFromSoundID(soundID);

        return soundVoiceBranch.start(soundHandle, resolveOwnerWindowID(), volume, pitch, offsetSeconds,
                soundHandle.isLoop(), soundHandle.isSpatial() ? worldHandle : null, chunkCoordinate, x, y, z);
    }

    private int resolveOwnerWindowID() {

        WindowInstance windowInstance = windowManager.getContextWindow();

        return windowInstance != null ? windowInstance.getWindowID() : EngineSetting.INDEX_NOT_FOUND;
    }

    // Voices \\

    public void stopVoice(int voice) {
        soundVoiceBranch.stop(voice);
    }

    public void pauseVoice(int voice) {
        soundVoiceBranch.pause(voice);
    }

    public void resumeVoice(int voice) {
        soundVoiceBranch.resume(voice);
    }

    public void setVoiceOffset(int voice, float offsetSeconds) {
        soundVoiceBranch.setOffset(voice, offsetSeconds);
    }

    public void setVoiceVolume(int voice, float volume) {
        soundVoiceBranch.setVolume(voice, volume);
    }

    public void setVoiceLooping(int voice, boolean looping) {
        soundVoiceBranch.setLooping(voice, looping);
    }

    public void moveVoice(int voice, WorldHandle worldHandle, WorldPositionStruct placeWorldPositionStruct) {

        Vector3 position = placeWorldPositionStruct.getPosition();

        moveVoice(voice, worldHandle, placeWorldPositionStruct.getChunkCoordinate(), position.x, position.y,
                position.z);
    }

    public void moveVoice(int voice, WorldHandle worldHandle, long chunkCoordinate, float x, float y, float z) {
        soundVoiceBranch.move(voice, worldHandle, chunkCoordinate, x, y, z);
    }

    public boolean isVoicePlaying(int voice) {

        SoundVoiceStruct soundVoiceStruct = soundVoiceBranch.resolve(voice);

        return soundVoiceStruct != null && !soundVoiceStruct.isPaused();
    }

    public boolean isVoicePaused(int voice) {

        SoundVoiceStruct soundVoiceStruct = soundVoiceBranch.resolve(voice);

        return soundVoiceStruct != null && soundVoiceStruct.isPaused();
    }

    public float getVoiceOffset(int voice) {
        return soundVoiceBranch.getOffset(voice);
    }

    public int getVoiceCount() {
        return soundVoiceBranch.getVoices().length;
    }

    public SoundVoiceStruct getVoice(int slot) {
        return soundVoiceBranch.getVoices()[slot];
    }

    public float resolveHeardGain(SoundVoiceStruct soundVoiceStruct) {
        return soundVoiceBranch.resolveHeardGain(soundVoiceStruct);
    }

    public float resolveHeardPan(SoundVoiceStruct soundVoiceStruct) {
        return soundVoiceBranch.resolveHeardPan(soundVoiceStruct);
    }

    // Heard \\

    public void pinHeardWindow(int windowID, boolean quiet) {

        this.pinnedWindowID = windowID;
        this.pinnedQuiet = quiet;
    }

    public void setListenerSilenced(boolean silenced) {
        soundVoiceBranch.setListenerSilenced(silenced);
    }

    // Every window heard by focus again
    public void unpinHeardWindow() {

        this.pinnedWindowID = EngineSetting.INDEX_NOT_FOUND;
        this.pinnedQuiet = false;
    }

    public int getPinnedWindowID() {
        return pinnedWindowID;
    }

    public boolean isPinnedQuiet() {
        return pinnedQuiet;
    }

    // Listener \\

    public void placeListener(
            WorldHandle worldHandle,
            long chunkCoordinate,
            Vector3 position,
            Vector3 direction,
            Vector3 up) {
        soundVoiceBranch.placeListener(worldHandle, chunkCoordinate, position, direction, up);
    }

    public float getListenerDistance(WorldHandle worldHandle, long chunkCoordinate, float x, float y, float z) {
        return soundVoiceBranch.resolveListenerDistance(worldHandle, chunkCoordinate, x, y, z);
    }

    public float getListenerDistance(WorldHandle worldHandle, WorldPositionStruct placeWorldPositionStruct) {

        Vector3 position = placeWorldPositionStruct.getPosition();

        return getListenerDistance(worldHandle, placeWorldPositionStruct.getChunkCoordinate(), position.x, position.y,
                position.z);
    }

    // Volume \\

    public float getMasterVolume() {
        return soundVoiceBranch.getMasterVolume();
    }

    public float getCategoryVolume(SoundCategory category) {
        return soundVoiceBranch.getCategoryVolume(category);
    }

    // Decode \\

    public SoundPcmStruct decodeSound(int soundID, int sampleRate) {

        SoundHandle soundHandle = getSoundHandleFromSoundID(soundID);

        return SoundDecodeUtility.decodeAt(soundHandle.getFile(), sampleRate, soundHandle.getChannels(),
                soundHandle.getKeepSeconds(), soundHandle.getLoopCrossfadeSeconds());
    }

    // Accessible \\

    public boolean isAudible() {
        return soundVoiceBranch.isAudible();
    }

    public boolean hasSound(String soundName) {
        return RegistryUtility.getHandle(soundName2SoundID, soundID2SoundHandle, soundName) != null;
    }

    public int findSoundID(String soundName) {

        if (!hasSound(soundName) && hasSoundFile(soundName))
            request(soundName);

        return hasSound(soundName) ? soundName2SoundID.getInt(soundName) : EngineSetting.INDEX_NOT_FOUND;
    }

    public int getSoundIDFromSoundName(String soundName) {

        if (!hasSound(soundName))
            request(soundName);

        if (!hasSound(soundName))
            throwException("Sound \"" + soundName + "\" was not found under '" + EngineSetting.SOUND_PATH
                    + "' — check the name matches the file's path below it, without its extension.");

        return soundName2SoundID.getInt(soundName);
    }

    public SoundHandle getSoundHandleFromSoundID(int soundID) {

        SoundHandle soundHandle = RegistryUtility.getHandle(soundID2SoundHandle, soundID);

        if (soundHandle == null)
            throwException("No handle registered for sound ID: " + soundID);

        return soundHandle;
    }

    public SoundHandle getSoundHandleFromSoundName(String soundName) {
        return getSoundHandleFromSoundID(getSoundIDFromSoundName(soundName));
    }

    public int getSoundCount() {
        return soundCount;
    }

    public ObjectArrayList<SoundHandle> collectSoundHandles(ObjectArrayList<SoundHandle> out) {

        for (int i = 0; i < soundID2SoundHandle.size(); i++) {

            SoundHandle soundHandle = soundID2SoundHandle.get(i);

            if (soundHandle != null)
                out.add(soundHandle);
        }

        return out;
    }
}
