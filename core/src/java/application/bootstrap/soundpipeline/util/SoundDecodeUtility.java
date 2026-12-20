package application.bootstrap.soundpipeline.util;

import java.io.File;

import application.bootstrap.soundpipeline.SoundSetting;
import application.bootstrap.soundpipeline.sound.SoundPcmStruct;
import engine.root.EngineContext;
import engine.root.EngineSetting;
import engine.root.EngineUtility;

public class SoundDecodeUtility extends EngineUtility {

    /*
     * Decodes an Ogg Vorbis sound file, through the audio backend, into signed 16-bit samples. The samples are then
     * brought to the rate and channels asked for, each frame read between its two nearest source frames, a mono sound
     * spread over both sides and a sound of more channels than wanted averaged down to one or read from its first two.
     * A sound may be held to a length — a long recording kept as a short loop, its tail faded into its head so it loops
     * with no seam — and its file is then decoded no further than that. A file that cannot be read is fatal, naming the
     * file. Never held — all methods static.
     */

    // Decode \\

    public static SoundPcmStruct decode(
            File file,
            int sampleRateCap,
            boolean mono,
            float keepSeconds,
            float loopCrossfadeSeconds) {

        SoundPcmStruct sourceSoundPcmStruct = decodeSource(file, keepSeconds + loopCrossfadeSeconds);
        int channels = mono ? SoundSetting.SOUND_MONO_CHANNELS
                : Math.min(sourceSoundPcmStruct.getChannels(), SoundSetting.SOUND_STEREO_CHANNELS);

        return trim(convert(sourceSoundPcmStruct, Math.min(sourceSoundPcmStruct.getSampleRate(), sampleRateCap),
                channels),
                keepSeconds, loopCrossfadeSeconds);
    }

    public static SoundPcmStruct decodeAt(
            File file,
            int sampleRate,
            int channels,
            float keepSeconds,
            float loopCrossfadeSeconds) {
        return trim(convert(decodeSource(file, keepSeconds + loopCrossfadeSeconds), sampleRate, channels),
                keepSeconds, loopCrossfadeSeconds);
    }

    private static SoundPcmStruct decodeSource(File file, float maxSeconds) {

        int[] format = new int[EngineSetting.SOUND_VORBIS_FORMAT_FIELDS];
        short[] samples = EngineContext.audio.decodeVorbis(file.getAbsolutePath(), maxSeconds, format);
        int channels = format[EngineSetting.SOUND_VORBIS_FORMAT_CHANNELS];
        int sampleRate = format[EngineSetting.SOUND_VORBIS_FORMAT_SAMPLE_RATE];

        if (samples == null || channels <= 0 || sampleRate <= 0)
            throwException("Sound file '" + file.getAbsolutePath() + "' is not a readable Ogg Vorbis file.");

        if (samples.length == 0)
            throwException("Sound file '" + file.getAbsolutePath() + "' holds no samples.");

        return new SoundPcmStruct(samples, channels, sampleRate);
    }

    // Convert \\

    private static SoundPcmStruct convert(SoundPcmStruct sourceSoundPcmStruct, int sampleRate, int channels) {

        if (sourceSoundPcmStruct.getSampleRate() == sampleRate && sourceSoundPcmStruct.getChannels() == channels)
            return sourceSoundPcmStruct;

        short[] input = sourceSoundPcmStruct.getSamples();
        int inputChannels = sourceSoundPcmStruct.getChannels();
        int inputFrames = sourceSoundPcmStruct.getFrameCount();
        int outputFrames = (int) ((long) inputFrames * sampleRate / sourceSoundPcmStruct.getSampleRate());
        double step = (double) sourceSoundPcmStruct.getSampleRate() / sampleRate;
        short[] output = new short[outputFrames * channels];

        for (int frame = 0; frame < outputFrames; frame++) {

            double position = frame * step;
            int first = Math.min((int) position, inputFrames - 1);
            int second = Math.min(first + 1, inputFrames - 1);
            float blend = (float) (position - first);

            for (int channel = 0; channel < channels; channel++) {

                float a = readChannel(input, inputChannels, first, channel, channels);
                float b = readChannel(input, inputChannels, second, channel, channels);

                output[frame * channels + channel] = (short) Math.round(a + (b - a) * blend);
            }
        }

        return new SoundPcmStruct(output, channels, sampleRate);
    }

    private static float readChannel(short[] input, int inputChannels, int frame, int channel, int channels) {

        int base = frame * inputChannels;

        if (channels == SoundSetting.SOUND_MONO_CHANNELS && inputChannels > 1) {

            float sum = 0f;

            for (int i = 0; i < inputChannels; i++)
                sum += input[base + i];

            return sum / inputChannels;
        }

        return input[base + Math.min(channel, inputChannels - 1)];
    }

    // Trim \\

    private static SoundPcmStruct trim(SoundPcmStruct soundPcmStruct, float keepSeconds, float loopCrossfadeSeconds) {

        int frames = soundPcmStruct.getFrameCount();
        int keptFrames = (int) Math.ceil(keepSeconds * soundPcmStruct.getSampleRate());

        if (keepSeconds <= 0f || keptFrames >= frames)
            return soundPcmStruct;

        int channels = soundPcmStruct.getChannels();
        int fadeFrames = Math.min((int) (loopCrossfadeSeconds * soundPcmStruct.getSampleRate()), frames - keptFrames);
        short[] source = soundPcmStruct.getSamples();
        short[] kept = new short[keptFrames * channels];

        System.arraycopy(source, 0, kept, 0, kept.length);

        for (int frame = 0; frame < fadeFrames; frame++) {

            double turn = (double) frame / fadeFrames * EngineSetting.QUARTER_TURN_RADIANS_DOUBLE;
            float rise = (float) Math.sin(turn);
            float fall = (float) Math.cos(turn);

            for (int channel = 0; channel < channels; channel++) {

                int at = frame * channels + channel;

                kept[at] = (short) Math.clamp(Math.round(source[at] * rise
                        + source[(keptFrames + frame) * channels + channel] * fall),
                        Short.MIN_VALUE, Short.MAX_VALUE);
            }
        }

        return new SoundPcmStruct(kept, channels, soundPcmStruct.getSampleRate());
    }

    // Utility \\

    public static short toSample(float value) {
        return (short) Math.round(Math.clamp(value, -1f, 1f) * SoundSetting.SOUND_SAMPLE_SCALE);
    }
}
