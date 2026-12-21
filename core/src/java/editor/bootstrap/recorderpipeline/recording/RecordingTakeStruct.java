package editor.bootstrap.recorderpipeline.recording;

import engine.root.StructPackage;
import it.unimi.dsi.fastutil.objects.ObjectArrayList;

public class RecordingTakeStruct extends StructPackage {

    /*
     * One take in a recording's bin: what was played live from Record to
     * Stop, its own clock running from zero. It knows the channels it
     * recorded, how long it ran, and holds a track for each thing it saw —
     * the camera, the player, every resident, thrown item and vehicle about
     * them, the weather, the clock, the interface and the sounds. The take
     * of an animation clip's layer open on the timeline records nothing and
     * holds a track for every bone the layer keys instead, the clip's own
     * layer its morph curves too. A take
     * dropped from the sound library holds that one sound alone, from its
     * start, and runs as long as it plays. A take is never played
     * by itself: clips placed on the timeline play spans of it, each with
     * whichever of its channels it is given.
     */

    // Take
    private String name;
    private final int channelMask;
    private float duration;

    // Tracks
    private final RecordingCameraTrackStruct recordingCameraTrackStruct;
    private RecordingBodyTrackStruct playerRecordingBodyTrackStruct;
    private final ObjectArrayList<RecordingBodyTrackStruct> residentTracks;
    private final ObjectArrayList<RecordingProjectileTrackStruct> projectileTracks;
    private final ObjectArrayList<RecordingVehicleTrackStruct> vehicleTracks;
    private final RecordingWeatherTrackStruct recordingWeatherTrackStruct;
    private final RecordingClockTrackStruct recordingClockTrackStruct;
    private final RecordingOverlayTrackStruct recordingOverlayTrackStruct;
    private final RecordingSoundTrackStruct recordingSoundTrackStruct;
    private final ObjectArrayList<RecordingBoneTrackStruct> boneTracks;
    private RecordingMorphTrackStruct recordingMorphTrackStruct;

    // Constructor \\

    public RecordingTakeStruct(String name, int channelMask) {

        // Take
        this.name = name;
        this.channelMask = channelMask;

        // Tracks
        this.recordingCameraTrackStruct =
                RecorderChannel.CAMERA.isIn(channelMask) ? new RecordingCameraTrackStruct() : null;
        this.residentTracks = new ObjectArrayList<>();
        this.projectileTracks = new ObjectArrayList<>();
        this.vehicleTracks = new ObjectArrayList<>();
        this.recordingWeatherTrackStruct =
                RecorderChannel.WEATHER.isIn(channelMask) ? new RecordingWeatherTrackStruct() : null;
        this.recordingClockTrackStruct =
                RecorderChannel.TIME.isIn(channelMask) ? new RecordingClockTrackStruct() : null;
        this.recordingOverlayTrackStruct =
                RecorderChannel.INTERFACE.isIn(channelMask) ? new RecordingOverlayTrackStruct() : null;
        this.recordingSoundTrackStruct =
                RecorderChannel.SOUND.isIn(channelMask) ? new RecordingSoundTrackStruct() : null;
        this.boneTracks = new ObjectArrayList<>();
    }

    // Management \\

    public boolean holds(RecorderChannel channel) {
        return channel.isIn(channelMask);
    }

    public boolean isSoundAlone() {
        return channelMask == RecorderChannel.SOUND.getBit();
    }

    public boolean isSoundOf(String soundName) {
        return isSoundAlone() && recordingSoundTrackStruct.isSingle(soundName);
    }

    // Accessible \\

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }

    public int getChannelMask() {
        return channelMask;
    }

    public float getDuration() {
        return duration;
    }

    public void setDuration(float duration) {
        this.duration = duration;
    }

    public RecordingCameraTrackStruct getCameraTrack() {
        return recordingCameraTrackStruct;
    }

    public boolean hasPlayerTrack() {
        return playerRecordingBodyTrackStruct != null;
    }

    public RecordingBodyTrackStruct getPlayerTrack() {
        return playerRecordingBodyTrackStruct;
    }

    public void setPlayerTrack(RecordingBodyTrackStruct playerRecordingBodyTrackStruct) {
        this.playerRecordingBodyTrackStruct = playerRecordingBodyTrackStruct;
    }

    public ObjectArrayList<RecordingBodyTrackStruct> getResidentTracks() {
        return residentTracks;
    }

    public ObjectArrayList<RecordingProjectileTrackStruct> getProjectileTracks() {
        return projectileTracks;
    }

    public ObjectArrayList<RecordingVehicleTrackStruct> getVehicleTracks() {
        return vehicleTracks;
    }

    public RecordingWeatherTrackStruct getWeatherTrack() {
        return recordingWeatherTrackStruct;
    }

    public RecordingClockTrackStruct getClockTrack() {
        return recordingClockTrackStruct;
    }

    public RecordingOverlayTrackStruct getOverlayTrack() {
        return recordingOverlayTrackStruct;
    }

    public RecordingSoundTrackStruct getSoundTrack() {
        return recordingSoundTrackStruct;
    }

    public ObjectArrayList<RecordingBoneTrackStruct> getBoneTracks() {
        return boneTracks;
    }

    public RecordingMorphTrackStruct getMorphTrack() {
        return recordingMorphTrackStruct;
    }

    public void setMorphTrack(RecordingMorphTrackStruct recordingMorphTrackStruct) {
        this.recordingMorphTrackStruct = recordingMorphTrackStruct;
    }
}
