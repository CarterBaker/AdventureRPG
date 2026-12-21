package editor.bootstrap.recorderpipeline.recordermanager;

import application.bootstrap.musicpipeline.MusicSetting;
import application.bootstrap.musicpipeline.instrument.InstrumentHandle;
import application.bootstrap.musicpipeline.instrumentmanager.InstrumentManager;
import application.bootstrap.musicpipeline.sampler.SamplerPcmStruct;
import application.bootstrap.musicpipeline.song.SongClipKind;
import application.bootstrap.musicpipeline.song.SongCursorStruct;
import application.bootstrap.musicpipeline.util.SamplerMixUtility;
import application.bootstrap.musicpipeline.util.SongFlattenUtility;
import application.bootstrap.soundpipeline.SoundSetting;
import application.bootstrap.soundpipeline.sound.SoundPcmStruct;
import application.bootstrap.soundpipeline.soundmanager.SoundManager;
import application.bootstrap.soundpipeline.util.SoundDecodeUtility;
import editor.bootstrap.recorderpipeline.RecorderSetting;
import editor.bootstrap.recorderpipeline.recording.RecorderChannel;
import editor.bootstrap.recorderpipeline.recording.RecordingClipInstance;
import editor.bootstrap.recorderpipeline.recording.RecordingInstance;
import editor.bootstrap.recorderpipeline.recording.RecordingSoundTrackStruct;
import engine.root.BranchPackage;
import engine.root.EngineSetting;
import it.unimi.dsi.fastutil.objects.Object2ObjectOpenHashMap;
import it.unimi.dsi.fastutil.objects.ObjectArrayList;

class RecordingMixBranch extends BranchPackage {

    /*
     * Mixes a recording's sounds into the stereo sound of its export. Before
     * the export begins every sound a clip plays within its range is decoded
     * once at the export's rate, and every sample the songs and notes clips
     * within it can sound; then each video frame's stretch of sound is mixed
     * from every unmuted clip holding the sound channel, at its lane's mix —
     * sounds add up,
     * whatever their lanes — walking down into every nested recording at the
     * moment mapped into it, its sounds heard only within the nested clip's
     * span and faded by every transition around it. A take's sound is read
     * from the moment it began, at its pitch, looping when its sound loops,
     * cut where its clip ends, as loud and from the side it reached the
     * camera when it was recorded, and faded in and out across its clip's
     * transitions; a song or a notes clip is laid out flat and rendered
     * through SamplerMixUtility, the one offline sampler, heard from the
     * middle. A mono sound is spread over both sides by equal power, a stereo
     * one balanced. A sound the game no longer has is left silent. The
     * decoded sounds are let go once the export ends.
     */

    // Internal
    private SoundManager soundManager;
    private InstrumentManager instrumentManager;
    private RecordingTransitionBranch recordingTransitionBranch;

    // Samples
    private Object2ObjectOpenHashMap<String, SamplerPcmStruct> soundName2Sample;
    private int sampleRate;

    // Scratch
    private float[] mixScratch;
    private ObjectArrayList<SongCursorStruct> cursors;
    private ObjectArrayList<String> soundNames;

    // Internal \\

    @Override
    protected void create() {

        // Samples
        this.soundName2Sample = new Object2ObjectOpenHashMap<>();

        // Scratch
        this.mixScratch = new float[0];
        this.cursors = new ObjectArrayList<>();
        this.soundNames = new ObjectArrayList<>();
    }

    @Override
    protected void get() {

        this.soundManager = get(SoundManager.class);
        this.instrumentManager = get(InstrumentManager.class);
        this.recordingTransitionBranch = get(RecordingTransitionBranch.class);
    }

    // Prepare \\

    boolean prepare(RecordingInstance recordingInstance, float from, float to, int sampleRate) {

        clear();
        this.sampleRate = sampleRate;
        soundNames.clear();
        collectRecording(recordingInstance, from, to);

        for (int i = 0; i < soundNames.size(); i++)
            decode(soundNames.get(i));

        soundNames.clear();

        return !soundName2Sample.isEmpty();
    }

    private void collectRecording(RecordingInstance recordingInstance, float from, float to) {

        ObjectArrayList<RecordingClipInstance> clips = recordingInstance.getClips();

        for (int i = 0; i < clips.size(); i++) {

            RecordingClipInstance recordingClipInstance = clips.get(i);

            if (!isSounding(recordingClipInstance, from, to))
                continue;

            float clipFrom = Math.max(from, recordingClipInstance.getStart());
            float clipTo = Math.min(to, recordingClipInstance.getEnd());

            if (recordingClipInstance.getTake() != null)
                collectTake(recordingClipInstance, recordingClipInstance.getTake().getSoundTrack(), clipFrom, clipTo);

            if (recordingClipInstance.getChild() != null)
                collectRecording(
                        recordingClipInstance.getChild(), recordingClipInstance.toChildTime(clipFrom),
                        recordingClipInstance.toChildTime(clipTo));

            if (recordingClipInstance.getSong() != null)
                collectSong(recordingClipInstance);
        }
    }

    private void collectTake(
            RecordingClipInstance recordingClipInstance,
            RecordingSoundTrackStruct recordingSoundTrackStruct,
            float from,
            float to) {
        for (int event = 0; event < recordingSoundTrackStruct.size(); event++)
            if (recordingClipInstance.toTimelineTime(recordingSoundTrackStruct.getTime(event)) < to
                    && resolveEnd(recordingClipInstance, recordingSoundTrackStruct, event) > from)
                addName(recordingSoundTrackStruct.getSoundName(event));
    }

    private void collectSong(RecordingClipInstance recordingClipInstance) {

        int count = SongFlattenUtility.flatten(recordingClipInstance.getSong(), MusicSetting.SONG_LANE_ALL, cursors);

        for (int i = 0; i < count; i++) {

            SongCursorStruct songCursorStruct = cursors.get(i);

            SamplerMixUtility.collectSamples(songCursorStruct, resolveInstrument(songCursorStruct), soundNames);
        }
    }

    private void addName(String soundName) {
        if (!soundNames.contains(soundName))
            soundNames.add(soundName);
    }

    private void decode(String soundName) {

        int soundID = soundManager.findSoundID(soundName);

        if (soundID == EngineSetting.INDEX_NOT_FOUND || soundName2Sample.containsKey(soundName))
            return;

        soundName2Sample.put(soundName, new SamplerPcmStruct(
                soundManager.getSoundHandleFromSoundID(soundID), soundManager.decodeSound(soundID, sampleRate)));
    }

    void clear() {

        soundName2Sample.clear();
        this.mixScratch = new float[0];
    }

    // Mix \\

    void mix(RecordingInstance recordingInstance, float time, short[] samples, int frameCount) {

        int sampleCount = frameCount * RecorderSetting.RECORDER_AUDIO_CHANNELS;

        if (mixScratch.length < sampleCount)
            this.mixScratch = new float[sampleCount];

        for (int i = 0; i < sampleCount; i++)
            mixScratch[i] = 0f;

        mixRecording(recordingInstance, time, 1f, 0, frameCount);

        for (int i = 0; i < sampleCount; i++)
            samples[i] = SoundDecodeUtility.toSample(mixScratch[i] / SoundSetting.SOUND_SAMPLE_SCALE);
    }

    private void mixRecording(
            RecordingInstance recordingInstance,
            float time,
            float fade,
            int firstFrame,
            int endFrame) {

        ObjectArrayList<RecordingClipInstance> clips = recordingInstance.getClips();
        float from = time + (float) firstFrame / sampleRate;
        float to = time + (float) endFrame / sampleRate;

        for (int i = 0; i < clips.size(); i++) {

            RecordingClipInstance recordingClipInstance = clips.get(i);

            if (!isSounding(recordingClipInstance, from, to))
                continue;

            int clipFirst = Math.max(firstFrame, toFrame(recordingClipInstance.getStart() - time));
            int clipEnd = Math.min(endFrame, toFrame(recordingClipInstance.getEnd() - time));

            if (clipEnd <= clipFirst)
                continue;

            float childTime = recordingClipInstance.toChildTime(time);
            float laneFade = fade * recordingInstance.resolveLaneGain(recordingClipInstance.getLane());
            float middleFade = laneFade * recordingTransitionBranch.resolveGain(recordingClipInstance,
                    time + (float) ((clipFirst + clipEnd) >>> 1) / sampleRate);

            if (recordingClipInstance.getTake() != null)
                mixTake(
                        recordingClipInstance, recordingClipInstance.getTake().getSoundTrack(), time, laneFade,
                        clipFirst,
                        clipEnd);

            if (recordingClipInstance.getChild() != null)
                mixRecording(recordingClipInstance.getChild(), childTime, middleFade, clipFirst, clipEnd);

            if (recordingClipInstance.getSong() != null)
                mixSong(recordingClipInstance, childTime, middleFade, clipFirst, clipEnd);
        }
    }

    private void mixTake(
            RecordingClipInstance recordingClipInstance,
            RecordingSoundTrackStruct recordingSoundTrackStruct,
            float time,
            float fade,
            int firstFrame,
            int endFrame) {

        float takeTo = recordingClipInstance.toChildTime(time + (float) endFrame / sampleRate);

        for (int event = recordingSoundTrackStruct.findFirstSounding(
                recordingClipInstance.toChildTime(time + (float) firstFrame / sampleRate));
                event < recordingSoundTrackStruct.size() && recordingSoundTrackStruct.getTime(event) < takeTo; event++)
            mixEvent(recordingClipInstance, recordingSoundTrackStruct, event, time, fade, firstFrame, endFrame);
    }

    private void mixEvent(
            RecordingClipInstance recordingClipInstance,
            RecordingSoundTrackStruct recordingSoundTrackStruct,
            int event,
            float time,
            float fade,
            int windowFirst,
            int windowEnd) {

        SamplerPcmStruct sampleSamplerPcmStruct = soundName2Sample.get(recordingSoundTrackStruct.getSoundName(event));

        if (sampleSamplerPcmStruct == null)
            return;

        SoundPcmStruct soundPcmStruct = sampleSamplerPcmStruct.getPcm();
        float began = recordingClipInstance.toTimelineTime(recordingSoundTrackStruct.getTime(event));
        float from = Math.max(Math.max(began, recordingClipInstance.getStart()), time);
        float until = resolveEnd(recordingClipInstance, recordingSoundTrackStruct, event);
        int firstFrame = Math.max(windowFirst, toFrame(from - time));
        int endFrame = Math.min(windowEnd, toFrame(until - time));

        if (endFrame <= firstFrame)
            return;

        short[] source = soundPcmStruct.getSamples();
        int channels = soundPcmStruct.getChannels();
        int sourceFrames = soundPcmStruct.getFrameCount();
        boolean loop = sampleSamplerPcmStruct.isLooping();
        double step = recordingSoundTrackStruct.getPitch(event) * sampleSamplerPcmStruct.getPitch();
        double position = ((time - began) * sampleRate + firstFrame) * step;
        float gain = recordingSoundTrackStruct.getHeardGain(event) * fade;
        float pan = recordingSoundTrackStruct.getHeardPan(event);
        float leftGain = resolveLeftGain(channels, gain, pan);
        float rightGain = resolveRightGain(channels, gain, pan);
        boolean faded = recordingClipInstance.hasTransitions();

        for (int frame = firstFrame; frame < endFrame; frame++, position += step) {

            double read = loop ? position % sourceFrames : position;

            if (!loop && read >= sourceFrames - 1)
                break;

            int first = (int) read;
            int second = loop ? (first + 1) % sourceFrames : first + 1;
            float blend = (float) (read - first);
            int out = frame * RecorderSetting.RECORDER_AUDIO_CHANNELS;
            float left = readBlended(source, channels, first, second, 0, blend);
            float right = channels == SoundSetting.SOUND_MONO_CHANNELS
                    ? left
                    : readBlended(source, channels, first, second, 1, blend);

            float transitionFade = faded
                    ? recordingTransitionBranch.resolveGain(recordingClipInstance, time + (float) frame / sampleRate)
                    : 1f;

            mixScratch[out] += left * leftGain * transitionFade;
            mixScratch[out + 1] += right * rightGain * transitionFade;
        }
    }

    private void mixSong(
            RecordingClipInstance recordingClipInstance,
            float childTime,
            float fade,
            int firstFrame,
            int endFrame) {

        int count = SongFlattenUtility.flatten(recordingClipInstance.getSong(), MusicSetting.SONG_LANE_ALL, cursors);
        float leftGain = resolveLeftGain(SoundSetting.SOUND_MONO_CHANNELS, fade, 0f);
        float rightGain = resolveRightGain(SoundSetting.SOUND_MONO_CHANNELS, fade, 0f);

        for (int i = 0; i < count; i++) {

            SongCursorStruct songCursorStruct = cursors.get(i);

            SamplerMixUtility.mixCursor(
                    songCursorStruct,
                    resolveInstrument(songCursorStruct),
                    recordingClipInstance.getSong().getTempo(),
                    recordingClipInstance.resolveSongTickOffset(),
                    recordingClipInstance.toSongSeconds(childTime),
                    soundName2Sample,
                    leftGain,
                    rightGain,
                    mixScratch,
                    firstFrame,
                    endFrame,
                    sampleRate);
        }
    }

    private float readBlended(short[] source, int channels, int first, int second, int channel, float blend) {

        float a = source[first * channels + channel];
        float b = source[second * channels + channel];

        return a + (b - a) * blend;
    }

    private float resolveLeftGain(int channels, float gain, float pan) {
        return channels == SoundSetting.SOUND_MONO_CHANNELS
                ? gain * (float) Math.cos((pan + 1f) * RecorderSetting.RECORDER_AUDIO_PAN_EIGHTH_TURN)
                : gain * Math.min(1f, 1f - pan);
    }

    private float resolveRightGain(int channels, float gain, float pan) {
        return channels == SoundSetting.SOUND_MONO_CHANNELS
                ? gain * (float) Math.sin((pan + 1f) * RecorderSetting.RECORDER_AUDIO_PAN_EIGHTH_TURN)
                : gain * Math.min(1f, 1f + pan);
    }

    // Utility \\

    private boolean isSounding(RecordingClipInstance recordingClipInstance, float from, float to) {
        return !recordingClipInstance.isMuted() && recordingClipInstance.holds(RecorderChannel.SOUND)
                && recordingClipInstance.overlaps(from, to);
    }

    private float resolveEnd(
            RecordingClipInstance recordingClipInstance,
            RecordingSoundTrackStruct recordingSoundTrackStruct,
            int event) {
        return Math.min(
                recordingClipInstance.toTimelineTime(
                        recordingSoundTrackStruct.getTime(event) + recordingSoundTrackStruct.getDuration(event)),
                recordingClipInstance.getEnd());
    }

    private int toFrame(float seconds) {
        return (int) Math.ceil(seconds * sampleRate);
    }

    private InstrumentHandle resolveInstrument(SongCursorStruct songCursorStruct) {
        return songCursorStruct.getKind() == SongClipKind.NOTES
                ? instrumentManager.getInstrumentHandleFromInstrumentID(songCursorStruct.getInstrumentID())
                : null;
    }
}
