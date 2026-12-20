package application.bootstrap.soundpipeline.soundmanager;

import java.io.File;

import application.bootstrap.soundpipeline.SoundSetting;
import application.bootstrap.soundpipeline.sound.SoundBuildStruct;
import application.bootstrap.soundpipeline.sound.SoundCategory;
import application.bootstrap.soundpipeline.sound.SoundData;
import application.bootstrap.soundpipeline.sound.SoundHandle;
import application.bootstrap.soundpipeline.sound.SoundPcmStruct;
import application.bootstrap.soundpipeline.util.SoundDecodeUtility;
import engine.root.BuilderPackage;
import engine.root.EngineSetting;
import engine.util.arpg.ArpgObjectStruct;
import engine.util.arpg.ArpgUtility;
import engine.util.io.FileUtility;

class SoundBuilder extends BuilderPackage {

    /*
     * Decodes one sound file and wraps it in a SoundHandle. How it plays is read from the companion ARPG file beside
     * it, when it has one, every field falling back to its SoundSetting default: "category" names what it is, "volume"
     * and "pitch" scale how loud and how high it plays, "loop" plays it again and again until stopped, and "spatial"
     * places it in the world, downmixed to mono so the device can place it, heard at full volume within
     * "referenceDistance" blocks, fading at "rolloff" to no quieter than it is at "maxDistance". "mono" downmixes a
     * sound that is not placed, as a surround or ambisonic recording needs, and "length" keeps only its first seconds —
     * a long recording looped from a short stretch of it, its tail faded into its head across "loopCrossfade" seconds
     * so it loops with no seam. "loopStart" and "loopEnd" mark, in seconds into what is kept, the stretch a held note
     * repeats until it is let go, both 0 for none. A sound is read on the main thread, decoded on any, a sound asked
     * for while the game runs on a worker, and uploaded on the main thread with its loop points; the samples go to the
     * device and are let go at once.
     */

    // Internal
    private SoundManager soundManager;

    // Internal \\

    @Override
    protected void get() {
        this.soundManager = get(SoundManager.class);
    }

    // Build \\

    SoundHandle build(File file, File root) {

        SoundBuildStruct soundBuildStruct = read(file, root);

        decode(soundBuildStruct);

        return finish(soundBuildStruct);
    }

    SoundBuildStruct read(File file, File root) {

        String soundName = FileUtility.getPathWithFileNameWithoutExtension(root, file);
        int soundID = soundManager.registerSoundName(soundName);
        File companion = ArpgUtility.resolveCompanionFile(file);
        ArpgObjectStruct arpg = companion.isFile() ? ArpgUtility.loadObject(companion) : new ArpgObjectStruct();

        SoundCategory category = ArpgUtility.toEnum(
                ArpgUtility.getString(arpg, SoundSetting.SOUND_KEY_CATEGORY, SoundSetting.DEFAULT_SOUND_CATEGORY),
                SoundCategory.class);
        float volume =
                parseRange(arpg, soundName, SoundSetting.SOUND_KEY_VOLUME, SoundSetting.DEFAULT_SOUND_VOLUME, 0f, 1f);
        float pitch = parsePositive(arpg, soundName, SoundSetting.SOUND_KEY_PITCH, SoundSetting.DEFAULT_SOUND_PITCH);
        boolean loop = ArpgUtility.getBoolean(arpg, SoundSetting.SOUND_KEY_LOOP, SoundSetting.DEFAULT_SOUND_LOOP);
        boolean spatial =
                ArpgUtility.getBoolean(arpg, SoundSetting.SOUND_KEY_SPATIAL, SoundSetting.DEFAULT_SOUND_SPATIAL);
        float referenceDistance = parsePositive(
                arpg, soundName, SoundSetting.SOUND_KEY_REFERENCE_DISTANCE,
                SoundSetting.DEFAULT_SOUND_REFERENCE_DISTANCE);
        float maxDistance =
                parsePositive(arpg, soundName, SoundSetting.SOUND_KEY_MAX_DISTANCE,
                SoundSetting.DEFAULT_SOUND_MAX_DISTANCE);
        float rolloff = parseRange(
                arpg, soundName, SoundSetting.SOUND_KEY_ROLLOFF, SoundSetting.DEFAULT_SOUND_ROLLOFF, 0f,
                Float.MAX_VALUE);

        boolean mono = ArpgUtility.getBoolean(arpg, SoundSetting.SOUND_KEY_MONO, SoundSetting.DEFAULT_SOUND_MONO);
        float keepSeconds = parseRange(
                arpg, soundName, SoundSetting.SOUND_KEY_LENGTH, SoundSetting.DEFAULT_SOUND_LENGTH, 0f, Float.MAX_VALUE);
        float loopCrossfadeSeconds = loop ? parseRange(arpg, soundName, SoundSetting.SOUND_KEY_LOOP_CROSSFADE,
                SoundSetting.DEFAULT_SOUND_LOOP_CROSSFADE, 0f, Float.MAX_VALUE) : 0f;
        float loopStartSeconds = parseRange(
                arpg, soundName, SoundSetting.SOUND_KEY_LOOP_START, SoundSetting.DEFAULT_SOUND_LOOP_START, 0f,
                Float.MAX_VALUE);
        float loopEndSeconds = parseRange(
                arpg, soundName, SoundSetting.SOUND_KEY_LOOP_END, SoundSetting.DEFAULT_SOUND_LOOP_END, 0f,
                Float.MAX_VALUE);

        if (maxDistance < referenceDistance)
            throwException("Sound \"" + soundName + "\" field \"maxDistance\" (" + maxDistance
                    + ") must be at least its \"referenceDistance\" (" + referenceDistance + ").");

        if ((loopStartSeconds > 0f || loopEndSeconds > 0f) && loopStartSeconds >= loopEndSeconds)
            throwException("Sound \"" + soundName + "\" field \"loopStart\" (" + loopStartSeconds
                    + ") must come before its \"loopEnd\" (" + loopEndSeconds + ").");

        if (keepSeconds > 0f && loopEndSeconds > keepSeconds)
            throwException("Sound \"" + soundName + "\" field \"loopEnd\" (" + loopEndSeconds
                    + ") lies past the " + keepSeconds + " seconds its \"length\" keeps.");

        return new SoundBuildStruct(
                soundName,
                soundID,
                file,
                category,
                volume,
                pitch,
                loop,
                spatial,
                referenceDistance,
                maxDistance,
                rolloff,
                mono,
                keepSeconds,
                loopCrossfadeSeconds,
                loopStartSeconds,
                loopEndSeconds);
    }

    void decode(SoundBuildStruct soundBuildStruct) {
        soundBuildStruct.setPcm(SoundDecodeUtility.decode(
                soundBuildStruct.getFile(),
                SoundSetting.SOUND_MAX_SAMPLE_RATE,
                soundBuildStruct.isSpatial() || soundBuildStruct.isMono(),
                soundBuildStruct.getKeepSeconds(),
                soundBuildStruct.getLoopCrossfadeSeconds()));
    }

    SoundHandle finish(SoundBuildStruct soundBuildStruct) {

        SoundPcmStruct soundPcmStruct = soundBuildStruct.getPcm();
        float keptSeconds = (float) soundPcmStruct.getFrameCount() / soundPcmStruct.getSampleRate();

        if (soundBuildStruct.getLoopEndSeconds() > keptSeconds)
            throwException("Sound \"" + soundBuildStruct.getSoundName() + "\" field \"loopEnd\" ("
                    + soundBuildStruct.getLoopEndSeconds()
                    + ") lies past the end of its samples, " + keptSeconds + " seconds in.");

        SoundData soundData = new SoundData(
                soundBuildStruct.getSoundName(),
                soundBuildStruct.getSoundID(),
                soundBuildStruct.getFile(),
                soundManager
                .createBuffer(soundPcmStruct, soundBuildStruct.getLoopStartSeconds(),
                soundBuildStruct.getLoopEndSeconds()),
                soundPcmStruct.getChannels(),
                soundPcmStruct.getSampleRate(),
                soundPcmStruct.getFrameCount(),
                soundBuildStruct.getKeepSeconds(),
                soundBuildStruct.getLoopCrossfadeSeconds(),
                soundBuildStruct.getLoopStartSeconds(),
                soundBuildStruct.getLoopEndSeconds(),
                soundBuildStruct.getCategory(),
                soundBuildStruct.getVolume(),
                soundBuildStruct.getPitch(),
                soundBuildStruct.isLoop(),
                soundBuildStruct.isSpatial(),
                soundBuildStruct.getReferenceDistance(),
                soundBuildStruct.getMaxDistance(),
                soundBuildStruct.getRolloff());

        SoundHandle soundHandle = create(SoundHandle.class);

        soundHandle.constructor(soundData);

        return soundHandle;
    }

    // Parsing \\

    private float parseRange(
            ArpgObjectStruct arpg,
            String soundName,
            String field,
            float fallback,
            float minimum,
            float maximum) {

        float value = ArpgUtility.getFloat(arpg, field, fallback);

        if (value < minimum || value > maximum)
            throwException("Sound \"" + soundName + "\" field \"" + field + "\" must be between " + minimum
                    + " and " + maximum + ", got: " + value);

        return value;
    }

    private float parsePositive(ArpgObjectStruct arpg, String soundName, String field, float fallback) {

        float value = ArpgUtility.getFloat(arpg, field, fallback);

        if (value <= 0f)
            throwException("Sound \"" + soundName + "\" field \"" + field + "\" must be greater than 0, got: "
                    + value);

        return value;
    }
}
