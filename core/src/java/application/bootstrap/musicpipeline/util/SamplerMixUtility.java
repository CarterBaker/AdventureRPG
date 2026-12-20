package application.bootstrap.musicpipeline.util;

import application.bootstrap.musicpipeline.MusicSetting;
import application.bootstrap.musicpipeline.instrument.InstrumentHandle;
import application.bootstrap.musicpipeline.noteset.NoteEnvelopeStruct;
import application.bootstrap.musicpipeline.noteset.NoteLoopMode;
import application.bootstrap.musicpipeline.noteset.NoteRegionStruct;
import application.bootstrap.musicpipeline.noteset.NoteSetHandle;
import application.bootstrap.musicpipeline.sampler.SamplerPcmStruct;
import application.bootstrap.musicpipeline.song.SongClipKind;
import application.bootstrap.musicpipeline.song.SongCursorStruct;
import application.bootstrap.musicpipeline.song.SongTempoStruct;
import application.bootstrap.soundpipeline.SoundSetting;
import application.bootstrap.soundpipeline.sound.SoundPcmStruct;
import engine.root.EngineSetting;
import engine.root.EngineUtility;
import it.unimi.dsi.fastutil.objects.Object2ObjectOpenHashMap;
import it.unimi.dsi.fastutil.objects.ObjectArrayList;

public class SamplerMixUtility extends EngineUtility {

    /*
     * The one offline render of the sampler, shared by the recorder's video export and the song render: a song laid out
     * flat into cursors is mixed into a stereo buffer one stretch at a time, every note read from the region it plays —
     * the same region SamplerManager would find, its round robin turned by the note's place in its clip — pitched from
     * the sample's root and tuned, at its region's, velocity's, instrument's and clips' gain, shaped by
     * NoteEnvelopeUtility sample by sample: round its sustain loop while held, and once let go — at its end, or when
     * the same pitch is struck again — round the loop still or on through the rest as its loop mode says, fading over
     * its release unless it plays through. A sound clip plays its sound from as far in as it starts, transposed, round
     * and round when the sound loops. Each stretch is worked out from the notes alone, so stretches may be mixed in any
     * order and nothing is carried between them. The caller decodes every sample collectSamples names once, at the
     * mix's rate. Never held — all methods static.
     */

    // Samples \\

    public static void collectSamples(
            SongCursorStruct songCursorStruct,
            InstrumentHandle instrumentHandle,
            ObjectArrayList<String> soundNames) {

        if (songCursorStruct.getKind() == SongClipKind.SOUND) {
            addName(songCursorStruct.getClip().getSoundName(), soundNames);
            return;
        }

        NoteSetHandle noteSetHandle = instrumentHandle.getNoteSetHandle();

        for (int note = 0; note < songCursorStruct.getClip().getNoteCount(); note++) {

            NoteRegionStruct noteRegionStruct = findRegion(songCursorStruct, instrumentHandle, noteSetHandle, note);

            if (noteRegionStruct != null)
                addName(noteRegionStruct.getSoundName(), soundNames);
        }
    }

    private static void addName(String soundName, ObjectArrayList<String> soundNames) {
        if (!soundNames.contains(soundName))
            soundNames.add(soundName);
    }

    // Mix \\

    public static void mixCursor(
            SongCursorStruct songCursorStruct,
            InstrumentHandle instrumentHandle,
            SongTempoStruct songTempoStruct,
            double tickOffset,
            double startSeconds,
            Object2ObjectOpenHashMap<String, SamplerPcmStruct> samples,
            float leftGain,
            float rightGain,
            float[] mix,
            int firstFrame,
            int endFrame,
            int sampleRate) {

        if (songCursorStruct.getKind() == SongClipKind.SOUND) {
            mixSound(songCursorStruct, songTempoStruct, tickOffset, startSeconds, samples, leftGain, rightGain, mix,
                    firstFrame,
                    endFrame, sampleRate);
            return;
        }

        NoteSetHandle noteSetHandle = instrumentHandle.getNoteSetHandle();
        NoteEnvelopeStruct noteEnvelopeStruct = noteSetHandle.getEnvelope();
        double endSeconds = startSeconds + (double) endFrame / sampleRate;

        for (int note = 0; note < songCursorStruct.getClip().getNoteCount(); note++) {

            if (!songCursorStruct.playsNote(note))
                continue;

            double onSeconds = songTempoStruct.toSeconds(songCursorStruct.getNoteTick(note) + tickOffset);

            if (onSeconds >= endSeconds)
                break;

            NoteRegionStruct noteRegionStruct = findRegion(songCursorStruct, instrumentHandle, noteSetHandle, note);
            SamplerPcmStruct samplerPcmStruct =
                    noteRegionStruct != null ? samples.get(noteRegionStruct.getSoundName()) : null;

            if (samplerPcmStruct == null)
                continue;

            int velocity = songCursorStruct.getClip().getNoteVelocity(note);
            float baseGain = noteRegionStruct.getGain()
                    * NoteUtility.toVelocityGain(velocity, noteSetHandle.getVelocityTracking())
                    * instrumentHandle.getVolume()
                    * songCursorStruct.getGain();

            mixNote(
                    onSeconds,
                    songTempoStruct.toSeconds(resolveLetGoTick(songCursorStruct, note) + tickOffset),
                    noteRegionStruct,
                    noteEnvelopeStruct,
                    baseGain,
                    NoteUtility
                    .toPitchRatio(songCursorStruct.getNotePitch(note), noteRegionStruct.getRoot(),
                    noteRegionStruct.getTune()),
                    samplerPcmStruct,
                    startSeconds,
                    leftGain,
                    rightGain,
                    mix,
                    firstFrame,
                    endFrame,
                    sampleRate);
        }
    }

    private static void mixNote(
            double onSeconds,
            double offSeconds,
            NoteRegionStruct noteRegionStruct,
            NoteEnvelopeStruct noteEnvelopeStruct,
            float baseGain,
            float ratio,
            SamplerPcmStruct samplerPcmStruct,
            double startSeconds,
            float leftGain,
            float rightGain,
            float[] mix,
            int firstFrame,
            int endFrame,
            int sampleRate) {

        NoteLoopMode mode = noteRegionStruct.getLoopMode();
        float levelAtRelease = NoteEnvelopeUtility.gainAt(noteEnvelopeStruct, (float) (offSeconds - onSeconds));
        double heardUntil = mode.releases() ? offSeconds + noteEnvelopeStruct.getRelease() : Double.MAX_VALUE;
        int fromFrame = (int) Math.max(firstFrame, Math.ceil((onSeconds - startSeconds) * sampleRate));
        int toFrame = (int) Math.min(endFrame, Math.ceil((heardUntil - startSeconds) * sampleRate));
        double step = ratio * samplerPcmStruct.getPitch();
        double heldTravel = (offSeconds - onSeconds) * sampleRate * step;

        for (int frame = fromFrame; frame < toFrame; frame++) {

            double time = startSeconds + (double) frame / sampleRate;
            double sinceOn = time - onSeconds;
            double position = resolvePosition(samplerPcmStruct, mode, sinceOn * sampleRate * step, heldTravel);

            if (position < 0.0)
                break;

            float gain = baseGain * (time < offSeconds || !mode.releases()
                    ? NoteEnvelopeUtility.gainAt(noteEnvelopeStruct, (float) sinceOn)
                    : NoteEnvelopeUtility
                            .releaseGainAt(noteEnvelopeStruct, levelAtRelease, (float) (time - offSeconds)));

            addFrame(samplerPcmStruct.getPcm(), position, false, gain * leftGain, gain * rightGain, mix, frame);
        }
    }

    private static double resolvePosition(
            SamplerPcmStruct samplerPcmStruct,
            NoteLoopMode mode,
            double travelled,
            double heldTravel) {

        double position;

        if (!samplerPcmStruct.hasLoop() || !mode.loopsHeld())
            position = travelled;
        else if (travelled < heldTravel || mode.loopsReleased())
            position = wrapLoop(samplerPcmStruct, travelled);
        else
            position = wrapLoop(samplerPcmStruct, heldTravel) + travelled - heldTravel;

        return position < samplerPcmStruct.getPcm().getFrameCount() - 1 ? position : EngineSetting.INDEX_NOT_FOUND;
    }

    private static double wrapLoop(SamplerPcmStruct samplerPcmStruct, double position) {

        int loopStart = samplerPcmStruct.getLoopStartFrame();
        int loopEnd = samplerPcmStruct.getLoopEndFrame();

        return position < loopEnd ? position : loopStart + (position - loopStart) % (loopEnd - loopStart);
    }

    private static void mixSound(
            SongCursorStruct songCursorStruct,
            SongTempoStruct songTempoStruct,
            double tickOffset,
            double startSeconds,
            Object2ObjectOpenHashMap<String, SamplerPcmStruct> samples,
            float leftGain,
            float rightGain,
            float[] mix,
            int firstFrame,
            int endFrame,
            int sampleRate) {

        SamplerPcmStruct samplerPcmStruct = samples.get(songCursorStruct.getClip().getSoundName());

        if (samplerPcmStruct == null)
            return;

        double onSeconds = songTempoStruct.toSeconds(songCursorStruct.getWindowStart() + tickOffset);
        double offSeconds = songTempoStruct.toSeconds(songCursorStruct.getWindowEnd() + tickOffset);
        double offsetSeconds = onSeconds - songTempoStruct.toSeconds(songCursorStruct.toSongTick(0) + tickOffset);
        int fromFrame = (int) Math.max(firstFrame, Math.ceil((onSeconds - startSeconds) * sampleRate));
        int toFrame = (int) Math.min(endFrame, Math.ceil((offSeconds - startSeconds) * sampleRate));
        double step = NoteUtility.toPitchRatio(songCursorStruct.getTranspose(), 0, 0f) * samplerPcmStruct.getPitch();
        int frames = samplerPcmStruct.getPcm().getFrameCount();
        float gain = songCursorStruct.getGain();

        for (int frame = fromFrame; frame < toFrame; frame++) {

            double position = (offsetSeconds + (startSeconds + (double) frame / sampleRate - onSeconds))
                    * sampleRate * step;

            if (!samplerPcmStruct.isLooping() && position >= frames - 1)
                break;

            addFrame(samplerPcmStruct.getPcm(), samplerPcmStruct.isLooping() ? position % frames : position,
                    samplerPcmStruct.isLooping(),
                    gain * leftGain, gain * rightGain, mix, frame);
        }
    }

    private static void addFrame(
            SoundPcmStruct soundPcmStruct,
            double position,
            boolean looping,
            float leftGain,
            float rightGain,
            float[] mix,
            int frame) {

        short[] source = soundPcmStruct.getSamples();
        int channels = soundPcmStruct.getChannels();
        int first = (int) position;
        int second = looping ? (first + 1) % soundPcmStruct.getFrameCount() : first + 1;
        float blend = (float) (position - first);
        float left = readBlended(source, channels, first, second, 0, blend);
        float right = channels == SoundSetting.SOUND_MONO_CHANNELS
                ? left
                : readBlended(source, channels, first, second, 1, blend);
        int out = frame * MusicSetting.SAMPLER_MIX_CHANNELS;

        mix[out] += left * leftGain;
        mix[out + 1] += right * rightGain;
    }

    private static float readBlended(short[] source, int channels, int first, int second, int channel, float blend) {

        float a = source[first * channels + channel];
        float b = source[second * channels + channel];

        return a + (b - a) * blend;
    }

    // Utility \\

    private static NoteRegionStruct findRegion(
            SongCursorStruct songCursorStruct,
            InstrumentHandle instrumentHandle,
            NoteSetHandle noteSetHandle,
            int note) {

        int pitch = songCursorStruct.getNotePitch(note);

        if (!instrumentHandle.plays(pitch))
            return null;

        return noteSetHandle.findRegion(pitch, songCursorStruct.getClip().getNoteVelocity(note), note);
    }

    private static int resolveLetGoTick(SongCursorStruct songCursorStruct, int note) {

        int endTick = songCursorStruct.getNoteEndTick(note);
        int pitch = songCursorStruct.getNotePitch(note);

        for (int next = note + 1; next < songCursorStruct.getClip().getNoteCount(); next++) {

            int tick = songCursorStruct.getNoteTick(next);

            if (tick >= endTick)
                break;

            if (songCursorStruct.getNotePitch(next) == pitch && tick > songCursorStruct.getNoteTick(note))
                return tick;
        }

        return endTick;
    }
}
