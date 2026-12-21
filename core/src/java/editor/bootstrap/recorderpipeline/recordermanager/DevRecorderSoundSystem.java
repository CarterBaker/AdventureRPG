package editor.bootstrap.recorderpipeline.recordermanager;

import application.bootstrap.entitypipeline.playermanager.PlayerManager;
import application.bootstrap.musicpipeline.samplermanager.SamplerManager;
import application.bootstrap.musicpipeline.song.SongPlaybackInstance;
import application.bootstrap.soundpipeline.SoundSetting;
import application.bootstrap.soundpipeline.sound.SoundHandle;
import application.bootstrap.soundpipeline.sound.SoundVoiceStruct;
import application.bootstrap.soundpipeline.soundmanager.SoundManager;
import application.bootstrap.worldpipeline.world.WorldHandle;
import editor.bootstrap.recorderpipeline.RecorderSetting;
import editor.bootstrap.recorderpipeline.recording.RecorderChannel;
import editor.bootstrap.recorderpipeline.recording.RecordingClipInstance;
import editor.bootstrap.recorderpipeline.recording.RecordingInstance;
import editor.bootstrap.recorderpipeline.recording.RecordingSoundTrackStruct;
import editor.bootstrap.recorderpipeline.recording.RecordingTakeStruct;
import engine.root.EngineSetting;
import engine.root.SystemPackage;
import it.unimi.dsi.fastutil.ints.IntArrayList;
import it.unimi.dsi.fastutil.objects.ObjectArrayList;

public class DevRecorderSoundSystem extends SystemPackage {

    /*
     * Carries the recorder's sound in this Dev window, or in the Recorder tab
     * a media file with no picture plays through while no Dev window is
     * open, where every sound plays unplaced. While the timeline's
     * sounds are heard, every unmuted clip holding the sound channel sounds
     * every sound of its take that spans the playhead, all together whatever
     * their lanes, walking down into every nested recording at the moment
     * mapped into it, so a sound laid twice through two nested clips plays
     * twice, each followed along the path of clips it was reached by; a song
     * or a notes clip follows the playhead through the sampler, from wherever
     * the playhead first finds it, each from a fixed pool of song playbacks,
     * and its notes are never captured back into a take. Each sound is started where the playhead stands within it, at
     * its volume and pitch and, when it was placed, where it was placed, and
     * stopped once the playhead leaves it or its clip; across its clip's
     * transitions its volume fades in and out, set again whenever the fade
     * moves it. A jump of the playhead
     * — a seek, a pause, the playhead running back — stops every sound so
     * each starts again from where the playhead now stands, and so does any
     * change made to a sound on the timeline. While a take records sound live,
     * every sound this window's own systems play, every sound the shared world
     * plays within this window's world and every one it plays for no world at
     * all is captured onto the take from the moment it began — never one this
     * system started, nor one begun while the take was suspended. A sound
     * already playing when the take begins is captured too: a loop from the
     * take's start, any other from before it, as far in as it had played. Its
     * length is the sound's own unless it is cut short or loops, when it runs
     * until it stops; finishing the take ends every sound still running at the
     * take's end. Nothing here allocates once its lists have grown to the most
     * sounds heard at once.
     */

    // Internal
    private RecorderManager recorderManager;
    private SoundManager soundManager;
    private SamplerManager samplerManager;
    private PlayerManager playerManager;

    // Playback
    private ObjectArrayList<RecordingClipInstance> playingClips;
    private long[] playingPaths;
    private int[] playingEvents;
    private int[] playingVoices;
    private float[] playingFades;
    private boolean[] playingSeen;
    private int playingCount;
    private float lastPlayhead;
    private boolean sounding;
    private int shownSoundRevision;

    // Music
    private SongPlaybackInstance[] musicPlaybacks;
    private ObjectArrayList<RecordingClipInstance> musicClips;
    private long[] musicPaths;
    private boolean[] musicSeen;
    private int musicCount;
    private IntArrayList musicVoices;

    // Capture
    private int[] capturedVoices;
    private int[] capturedEvents;
    private boolean[] capturedLoops;
    private long[] capturedStartMillis;
    private boolean capturing;
    private boolean takeBegun;
    private long capturingSinceMillis;

    // Internal \\

    @Override
    protected void create() {

        // Playback
        this.playingClips = new ObjectArrayList<>();
        this.playingPaths = new long[SoundSetting.SOUND_VOICE_COUNT];
        this.playingEvents = new int[SoundSetting.SOUND_VOICE_COUNT];
        this.playingVoices = new int[SoundSetting.SOUND_VOICE_COUNT];
        this.playingFades = new float[SoundSetting.SOUND_VOICE_COUNT];
        this.playingSeen = new boolean[SoundSetting.SOUND_VOICE_COUNT];

        // Music
        this.musicPlaybacks = new SongPlaybackInstance[RecorderSetting.RECORDER_MUSIC_PLAYBACK_COUNT];
        this.musicClips = new ObjectArrayList<>();
        this.musicPaths = new long[RecorderSetting.RECORDER_MUSIC_PLAYBACK_COUNT];
        this.musicSeen = new boolean[RecorderSetting.RECORDER_MUSIC_PLAYBACK_COUNT];
        this.musicVoices = new IntArrayList();

        for (int i = 0; i < musicPlaybacks.length; i++) {
            musicPlaybacks[i] = create(SongPlaybackInstance.class);
            musicClips.add(null);
        }

        // Capture
        this.capturedVoices = new int[SoundSetting.SOUND_VOICE_COUNT];
        this.capturedEvents = new int[SoundSetting.SOUND_VOICE_COUNT];
        this.capturedLoops = new boolean[SoundSetting.SOUND_VOICE_COUNT];
        this.capturedStartMillis = new long[SoundSetting.SOUND_VOICE_COUNT];
        clearCapture();
    }

    @Override
    protected void get() {

        this.recorderManager = get(RecorderManager.class);
        this.soundManager = get(SoundManager.class);
        this.samplerManager = get(SamplerManager.class);
        this.playerManager = get(PlayerManager.class);
    }

    @Override
    protected void dispose() {

        stopAll();
        recorderManager.releaseSessionHost(context);
    }

    // Update \\

    @Override
    protected void update() {

        boolean wanted = recorderManager.isSoundHost(context) && recorderManager.isSoundPlayed();
        float time = recorderManager.getPlayhead();

        if (!wanted || !sounding || isJump(time) || recorderManager.getSoundRevision() != shownSoundRevision)
            stopAll();

        this.sounding = wanted;
        this.lastPlayhead = time;
        this.shownSoundRevision = recorderManager.getSoundRevision();

        if (wanted)
            play(recorderManager.getRecording(), time);
    }

    private boolean isJump(float time) {
        return time < lastPlayhead || time - lastPlayhead > RecorderSetting.RECORDER_SOUND_JUMP_SECONDS;
    }

    @Override
    protected void lateUpdate() {

        boolean recording = recorderManager.isSoundHost(context)
                && recorderManager.isTaking()
                && RecorderChannel.SOUND.isIn(recorderManager.getLiveChannels());

        if (!recording) {
            clearCapture();
            this.capturing = false;
            this.takeBegun = false;
            return;
        }

        if (recorderManager.isSuspended()) {
            this.capturing = false;
            return;
        }

        if (!capturing) {
            this.capturing = true;
            this.capturingSinceMillis = takeBegun ? internal.getTime() : Long.MIN_VALUE;
            this.takeBegun = true;
        }

        capture(recorderManager.getTake(), recorderManager.getTakeTime());
    }

    // Playback \\

    private void play(RecordingInstance recordingInstance, float time) {

        for (int i = 0; i < playingCount; i++)
            playingSeen[i] = false;

        for (int i = 0; i < musicCount; i++)
            musicSeen[i] = false;

        playRecording(recordingInstance, time, 1f, RecorderSetting.RECORDER_PATH_ROOT);

        for (int i = playingCount - 1; i >= 0; i--)
            if (!playingSeen[i])
                release(i);

        for (int i = musicCount - 1; i >= 0; i--)
            if (!musicSeen[i])
                releaseMusic(i);

        collectMusicVoices();
    }

    private void playRecording(RecordingInstance recordingInstance, float time, float fade, long path) {

        ObjectArrayList<RecordingClipInstance> clips = recordingInstance.getClips();

        for (int i = 0; i < clips.size(); i++) {

            RecordingClipInstance recordingClipInstance = clips.get(i);

            if (!recordingClipInstance.covers(RecorderChannel.SOUND, time))
                continue;

            long clipPath = path * RecorderSetting.RECORDER_PATH_RADIX + i + 1;
            float clipFade = fade * recordingInstance.resolveLaneGain(recordingClipInstance.getLane())
                    * recorderManager.resolveClipGain(recordingClipInstance, time);
            float childTime = recordingClipInstance.toChildTime(time);

            if (recordingClipInstance.getTake() != null)
                soundTake(
                recordingClipInstance, clipPath, recordingClipInstance.getTake().getSoundTrack(), childTime, clipFade);

            if (recordingClipInstance.getChild() != null)
                playRecording(recordingClipInstance.getChild(), childTime, clipFade, clipPath);

            if (recordingClipInstance.getSong() != null)
                followSong(recordingClipInstance, clipPath, childTime, clipFade);
        }
    }

    private void soundTake(
            RecordingClipInstance recordingClipInstance,
            long path,
            RecordingSoundTrackStruct recordingSoundTrackStruct,
            float takeTime,
            float fade) {
        for (int event = recordingSoundTrackStruct.findFirstSounding(takeTime);
                event < recordingSoundTrackStruct.size()
                        && recordingSoundTrackStruct.getTime(event) <= takeTime; event++)
            if (takeTime < recordingSoundTrackStruct.getTime(event) + recordingSoundTrackStruct.getDuration(event))
                sound(recordingClipInstance, path, recordingSoundTrackStruct, event, takeTime, fade);
    }

    private void sound(
            RecordingClipInstance recordingClipInstance,
            long path,
            RecordingSoundTrackStruct recordingSoundTrackStruct,
            int event,
            float takeTime,
            float fade) {

        int playing = findPlaying(recordingClipInstance, path, event);

        if (playing != EngineSetting.INDEX_NOT_FOUND) {

            playingSeen[playing] = true;

            if (playingFades[playing] != fade) {
                playingFades[playing] = fade;
                soundManager.setVoiceVolume(playingVoices[playing], recordingSoundTrackStruct.getVolume(event) * fade);
            }

            return;
        }

        String soundName = recordingSoundTrackStruct.getSoundName(event);

        if (!soundManager.hasSound(soundName) || playingCount == playingVoices.length)
            return;

        int soundID = soundManager.getSoundIDFromSoundName(soundName);
        SoundHandle soundHandle = soundManager.getSoundHandleFromSoundID(soundID);
        float pitch = recordingSoundTrackStruct.getPitch(event);
        float offset =
                resolveOffset(
                soundHandle, (takeTime - recordingSoundTrackStruct.getTime(event)) * pitch * soundHandle.getPitch());
        int voice = recordingSoundTrackStruct.isSpatial(event) && isPlaced()
                ? soundManager.playSoundAt(
                soundID, recordingSoundTrackStruct.getVolume(event) * fade, pitch, offset, resolveWorld(),
                        recordingSoundTrackStruct.getChunkCoordinate(event),
                        recordingSoundTrackStruct.getPositionX(event), recordingSoundTrackStruct.getPositionY(event),
                        recordingSoundTrackStruct.getPositionZ(event))
                : soundManager.playSound(soundID, recordingSoundTrackStruct.getVolume(event) * fade, pitch, offset);

        if (voice == EngineSetting.INDEX_NOT_FOUND)
            return;

        if (playingClips.size() == playingCount)
            playingClips.add(recordingClipInstance);
        else
            playingClips.set(playingCount, recordingClipInstance);

        playingPaths[playingCount] = path;
        playingEvents[playingCount] = event;
        playingVoices[playingCount] = voice;
        playingFades[playingCount] = fade;
        playingSeen[playingCount] = true;
        this.playingCount++;
    }

    private float resolveOffset(SoundHandle soundHandle, float offset) {
        return soundHandle.isLoop() ? offset % soundHandle.getLength() : offset;
    }

    private int findPlaying(RecordingClipInstance recordingClipInstance, long path, int event) {

        for (int i = 0; i < playingCount; i++)
            if (playingClips.get(i) == recordingClipInstance && playingPaths[i] == path && playingEvents[i] == event)
                return i;

        return EngineSetting.INDEX_NOT_FOUND;
    }

    private void release(int playing) {

        soundManager.stopVoice(playingVoices[playing]);

        int last = playingCount - 1;

        playingClips.set(playing, playingClips.get(last));
        playingPaths[playing] = playingPaths[last];
        playingEvents[playing] = playingEvents[last];
        playingVoices[playing] = playingVoices[last];
        playingFades[playing] = playingFades[last];
        playingSeen[playing] = playingSeen[last];
        playingClips.set(last, null);
        this.playingCount--;
    }

    private void stopAll() {

        while (playingCount > 0)
            release(playingCount - 1);

        while (musicCount > 0)
            releaseMusic(musicCount - 1);
    }

    private boolean isPlayedHere(int voice) {

        for (int i = 0; i < playingCount; i++)
            if (playingVoices[i] == voice)
                return true;

        return musicVoices.contains(voice);
    }

    // Music \\

    private void followSong(RecordingClipInstance recordingClipInstance, long path, float childTime, float fade) {

        int slot = findMusic(recordingClipInstance, path);

        if (slot == EngineSetting.INDEX_NOT_FOUND) {

            if (musicCount == musicPlaybacks.length)
                return;

            slot = musicCount++;
            musicClips.set(slot, recordingClipInstance);
            musicPaths[slot] = path;
            musicPlaybacks[slot].follow(recordingClipInstance.getSong(), fade);
        }

        musicSeen[slot] = true;
        musicPlaybacks[slot].setVolume(fade);
        musicPlaybacks[slot].followTo(recordingClipInstance.toSongTick(childTime));
    }

    private int findMusic(RecordingClipInstance recordingClipInstance, long path) {

        for (int i = 0; i < musicCount; i++)
            if (musicClips.get(i) == recordingClipInstance && musicPaths[i] == path)
                return i;

        return EngineSetting.INDEX_NOT_FOUND;
    }

    private void releaseMusic(int slot) {

        SongPlaybackInstance songPlaybackInstance = musicPlaybacks[slot];
        int last = musicCount - 1;

        songPlaybackInstance.stop();
        musicPlaybacks[slot] = musicPlaybacks[last];
        musicPlaybacks[last] = songPlaybackInstance;
        musicClips.set(slot, musicClips.get(last));
        musicClips.set(last, null);
        musicPaths[slot] = musicPaths[last];
        musicSeen[slot] = musicSeen[last];
        this.musicCount--;
    }

    private void collectMusicVoices() {

        for (int i = musicVoices.size() - 1; i >= 0; i--)
            if (!soundManager.isVoicePlaying(musicVoices.getInt(i)))
                musicVoices.removeInt(i);

        for (int i = 0; i < musicCount; i++) {

            SongPlaybackInstance songPlaybackInstance = musicPlaybacks[i];

            for (int held = 0; held < songPlaybackInstance.getHeldCount(); held++) {

                int voice = samplerManager.getNoteVoice(songPlaybackInstance.getHeldNote(held));

                if (voice != EngineSetting.INDEX_NOT_FOUND && !musicVoices.contains(voice))
                    musicVoices.add(voice);
            }
        }
    }

    // Take \\

    public void finishTake() {

        RecordingTakeStruct recordingTakeStruct = recorderManager.getTake();

        if (recordingTakeStruct.holds(RecorderChannel.SOUND))
            for (int slot = 0; slot < capturedVoices.length; slot++)
                if (capturedVoices[slot] != EngineSetting.INDEX_NOT_FOUND)
                    endCapture(recordingTakeStruct.getSoundTrack(), slot, recorderManager.getTakeTime());

        clearCapture();
    }

    // Capture \\

    private void capture(RecordingTakeStruct recordingTakeStruct, float takeTime) {

        RecordingSoundTrackStruct recordingSoundTrackStruct = recordingTakeStruct.getSoundTrack();
        int windowID = context.getWindow().getWindowID();
        WorldHandle worldHandle = resolveWorld();

        for (int slot = 0; slot < soundManager.getVoiceCount(); slot++) {

            SoundVoiceStruct soundVoiceStruct = soundManager.getVoice(slot);
            boolean live = soundVoiceStruct.isActive() && isHeardHere(soundVoiceStruct, windowID, worldHandle)
                    && !isPlayedHere(soundVoiceStruct.getHandle());

            if (capturedVoices[slot] != EngineSetting.INDEX_NOT_FOUND
                    && (!live || soundVoiceStruct.getHandle() != capturedVoices[slot]))
                endCapture(recordingSoundTrackStruct, slot, takeTime);

            if (!live)
                continue;

            boolean followed = capturedVoices[slot] != EngineSetting.INDEX_NOT_FOUND;

            if (!followed && soundVoiceStruct.getStartMillis() >= capturingSinceMillis)
                beginCapture(recordingSoundTrackStruct, slot, soundVoiceStruct, takeTime);
            else if (followed && soundVoiceStruct.isLooping())
                recordingSoundTrackStruct.setDuration(
                capturedEvents[slot], takeTime - recordingSoundTrackStruct.getTime(capturedEvents[slot]));
        }
    }

    private void beginCapture(
            RecordingSoundTrackStruct recordingSoundTrackStruct,
            int slot,
            SoundVoiceStruct soundVoiceStruct,
            float takeTime) {

        SoundHandle soundHandle = soundVoiceStruct.getSoundHandle();
        float began =
                takeTime
                - (internal.getTime() - soundVoiceStruct.getStartMillis()) * SoundSetting.SOUND_SECONDS_PER_MILLI;

        if (soundVoiceStruct.isLooping())
            began = Math.max(0f, began);

        float length = soundVoiceStruct.isLooping() ? 0f : soundHandle.getPlayedLength() / soundVoiceStruct.getPitch();

        capturedVoices[slot] = soundVoiceStruct.getHandle();
        capturedLoops[slot] = soundVoiceStruct.isLooping();
        capturedStartMillis[slot] = soundVoiceStruct.getStartMillis();
        capturedEvents[slot] = recordingSoundTrackStruct.addEvent(
                began,
                length,
                soundHandle.getSoundName(),
                soundVoiceStruct.getVolume(),
                soundVoiceStruct.getPitch(),
                soundVoiceStruct.isSpatial(),
                soundVoiceStruct.getChunkCoordinate(),
                soundVoiceStruct.getPosition().x,
                soundVoiceStruct.getPosition().y,
                soundVoiceStruct.getPosition().z,
                soundManager.resolveHeardGain(soundVoiceStruct),
                soundManager.resolveHeardPan(soundVoiceStruct));

        for (int other = 0; other < capturedEvents.length; other++)
            if (other != slot && capturedVoices[other] != EngineSetting.INDEX_NOT_FOUND
                    && capturedEvents[other] >= capturedEvents[slot])
                capturedEvents[other]++;
    }

    private void endCapture(RecordingSoundTrackStruct recordingSoundTrackStruct, int slot, float takeTime) {

        int event = capturedEvents[slot];
        float ran = Math.max(0f, takeTime - recordingSoundTrackStruct.getTime(event));
        float played = (internal.getTime() - capturedStartMillis[slot]) * SoundSetting.SOUND_SECONDS_PER_MILLI;

        if (capturedLoops[slot] || played < recordingSoundTrackStruct.getDuration(event))
            recordingSoundTrackStruct.setDuration(
            event, capturedLoops[slot] ? ran : Math.min(recordingSoundTrackStruct.getDuration(event), ran));

        capturedVoices[slot] = EngineSetting.INDEX_NOT_FOUND;
    }

    private void clearCapture() {
        for (int slot = 0; slot < capturedVoices.length; slot++)
            capturedVoices[slot] = EngineSetting.INDEX_NOT_FOUND;
    }

    // Utility \\

    private boolean isHeardHere(SoundVoiceStruct soundVoiceStruct, int windowID, WorldHandle worldHandle) {
        return soundVoiceStruct.getOwnerWindowID() == windowID
                || soundVoiceStruct.getOwnerWindowID() == EngineSetting.INDEX_NOT_FOUND
                        && (!soundVoiceStruct.isSpatial() || soundVoiceStruct.getWorldHandle() == worldHandle);
    }

    private boolean isPlaced() {
        return playerManager.hasPlayerForWindow(context.getWindow().getWindowID());
    }

    private WorldHandle resolveWorld() {
        return playerManager.getPlayerForWindow(context.getWindow().getWindowID()).getWorldHandle();
    }
}
