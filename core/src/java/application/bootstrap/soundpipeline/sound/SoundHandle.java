package application.bootstrap.soundpipeline.sound;

import java.io.File;

import engine.root.HandlePackage;

public class SoundHandle extends HandlePackage {

    /*
     * Persistent reference to one loaded sound. Every accessor delegates to the wrapped SoundData. Its length is the
     * time its samples take at their own rate; it plays for that long divided by its pitch.
     */

    // Internal
    private SoundData soundData;

    // Constructor \\

    public void constructor(SoundData soundData) {
        this.soundData = soundData;
    }

    // Accessible \\

    public String getSoundName() {
        return soundData.getSoundName();
    }

    public int getSoundID() {
        return soundData.getSoundID();
    }

    public File getFile() {
        return soundData.getFile();
    }

    public int getBuffer() {
        return soundData.getBuffer();
    }

    public int getChannels() {
        return soundData.getChannels();
    }

    public int getSampleRate() {
        return soundData.getSampleRate();
    }

    public int getFrameCount() {
        return soundData.getFrameCount();
    }

    public float getKeepSeconds() {
        return soundData.getKeepSeconds();
    }

    public float getLoopCrossfadeSeconds() {
        return soundData.getLoopCrossfadeSeconds();
    }

    public float getLoopStartSeconds() {
        return soundData.getLoopStartSeconds();
    }

    public float getLoopEndSeconds() {
        return soundData.getLoopEndSeconds();
    }

    public boolean hasLoopPoints() {
        return soundData.hasLoopPoints();
    }

    public SoundCategory getCategory() {
        return soundData.getCategory();
    }

    public float getVolume() {
        return soundData.getVolume();
    }

    public float getPitch() {
        return soundData.getPitch();
    }

    public boolean isLoop() {
        return soundData.isLoop();
    }

    public boolean isSpatial() {
        return soundData.isSpatial();
    }

    public float getReferenceDistance() {
        return soundData.getReferenceDistance();
    }

    public float getMaxDistance() {
        return soundData.getMaxDistance();
    }

    public float getRolloff() {
        return soundData.getRolloff();
    }

    public float getLength() {
        return (float) soundData.getFrameCount() / soundData.getSampleRate();
    }

    public float getPlayedLength() {
        return getLength() / soundData.getPitch();
    }
}
