package editor.bootstrap.recorderpipeline.recording;

import application.bootstrap.musicpipeline.MusicSetting;
import application.bootstrap.musicpipeline.song.SongTempoStruct;
import application.bootstrap.musicpipeline.song.NoteScale;
import editor.bootstrap.recorderpipeline.RecorderSetting;
import engine.root.EngineSetting;
import engine.root.InstancePackage;
import engine.util.arpg.ArpgObjectStruct;
import it.unimi.dsi.fastutil.objects.ObjectArrayList;

public class RecordingInstance extends InstancePackage {

    /*
     * One media file open in the recorder, or laid inside another: its name,
     * the world it was made in, its tempo map and meter — which time its
     * notes clips and the music grid of its timeline — its key, its
     * SONG_LANE_COUNT lanes, each heard at its volume, none while muted or
     * while another is soloed, of which the timeline shows a few and one
     * more each time the highest shown takes a clip, its bin of takes in
     * the order they were recorded, the clips laid on its timeline, and how
     * it exports. It is a video while any clip of it shows a picture, and
     * music otherwise. An animation clip opened on the timeline is one too:
     * it names the clip, keeps the clip's ARPG as it was read, every field
     * the timeline does not show held as it stands, and holds the one take
     * of the clip's bones laid once from its start. It runs as long as its last clip reaches. For each channel
     * the clip on the highest lane covering a moment is the one that plays
     * it, the later laid of two on the same lane; a nested recording is
     * walked down into at the moment mapped into it, by the same rule at
     * every depth, and one that plays nothing there gives way to the clip
     * below it. A transition also asks what plays with one clip set aside and
     * its neighbour carried on past its own span, at whatever depth the two
     * lie.
     */

    // Identity
    private String recordingName;
    private String displayName;
    private String worldName;

    // Time
    private SongTempoStruct songTempoStruct;
    private int beatsPerBar;
    private int beatUnit;

    // Key
    private int keyRoot;
    private NoteScale keyScale;

    // Lanes
    private RecordingLaneStruct[] lanes;

    // Bin
    private ObjectArrayList<RecordingTakeStruct> takes;

    // Timeline
    private ObjectArrayList<RecordingClipInstance> clips;

    // Export
    private RecordingExportStruct recordingExportStruct;

    // Animation
    private String animationName;
    private ArpgObjectStruct animationArpg;

    // Internal \\

    @Override
    protected void create() {

        // Bin
        this.takes = new ObjectArrayList<>();

        // Timeline
        this.clips = new ObjectArrayList<>();
    }

    // Constructor \\

    public void constructor(
            String recordingName,
            String worldName,
            SongTempoStruct songTempoStruct,
            int beatsPerBar,
            int beatUnit,
            int keyRoot,
            NoteScale keyScale,
            RecordingExportStruct recordingExportStruct) {

        // Identity
        this.recordingName = recordingName;
        this.displayName = MusicSetting.SONG_DISPLAY_NAME_NONE;
        this.worldName = worldName;

        // Time
        this.songTempoStruct = songTempoStruct;
        this.beatsPerBar = beatsPerBar;
        this.beatUnit = beatUnit;

        // Key
        this.keyRoot = keyRoot;
        this.keyScale = keyScale;

        // Lanes
        this.lanes = new RecordingLaneStruct[MusicSetting.SONG_LANE_COUNT];

        for (int i = 0; i < lanes.length; i++)
            lanes[i] = new RecordingLaneStruct();

        // Export
        this.recordingExportStruct = recordingExportStruct;
    }

    // Takes \\

    public void addTake(RecordingTakeStruct recordingTakeStruct) {
        takes.add(recordingTakeStruct);
    }

    public void removeTake(int index) {

        RecordingTakeStruct recordingTakeStruct = takes.remove(index);

        for (int i = clips.size() - 1; i >= 0; i--)
            if (clips.get(i).getTake() == recordingTakeStruct)
                clips.remove(i);
    }

    public boolean hasTakeName(String takeName) {

        for (int i = 0; i < takes.size(); i++)
            if (takes.get(i).getName().equals(takeName))
                return true;

        return false;
    }

    // Clips \\

    public int addClip(RecordingClipInstance recordingClipInstance) {

        clips.add(recordingClipInstance);

        return clips.size() - 1;
    }

    public void removeClip(int index) {
        clips.remove(index);
    }

    public int resolveChannelMask() {

        int channelMask = RecorderSetting.RECORDER_CHANNEL_MASK_NONE;

        for (int i = 0; i < clips.size(); i++)
            if (!clips.get(i).isMuted())
                channelMask |= clips.get(i).getChannelMask();

        return channelMask;
    }

    public boolean hasPicture() {

        for (int i = 0; i < clips.size(); i++)
            if ((clips.get(i).getChannelMask() & RecorderSetting.RECORDER_CHANNEL_MASK_PICTURE) != 0)
                return true;

        return false;
    }

    public RecordingPlayingStruct findPlaying(
            RecorderChannel channel,
            float time,
            RecordingClipInstance withoutRecordingClipInstance,
            RecordingClipInstance carriedRecordingClipInstance,
            RecordingPlayingStruct recordingPlayingStruct) {

        int boundLane = Integer.MAX_VALUE;
        int boundIndex = Integer.MAX_VALUE;

        while (true) {

            int found = findCandidate(
                    channel, time, withoutRecordingClipInstance, carriedRecordingClipInstance, boundLane,
                    boundIndex);

            if (found == EngineSetting.INDEX_NOT_FOUND)
                return null;

            RecordingClipInstance recordingClipInstance = clips.get(found);
            float childTime = recordingClipInstance.toChildTime(time);

            if (recordingClipInstance.getTake() != null) {
                recordingPlayingStruct.set(recordingClipInstance, childTime);
                filterBy(recordingClipInstance, time, recordingPlayingStruct);
                return recordingPlayingStruct;
            }

            if (recordingClipInstance.getChild() != null
                    && recordingClipInstance.getChild().findPlaying(
                            channel, childTime, withoutRecordingClipInstance, carriedRecordingClipInstance,
                            recordingPlayingStruct) != null) {
                filterBy(recordingClipInstance, time, recordingPlayingStruct);
                return recordingPlayingStruct;
            }

            boundLane = recordingClipInstance.getLane();
            boundIndex = found;
        }
    }

    private void filterBy(
            RecordingClipInstance recordingClipInstance,
            float time,
            RecordingPlayingStruct recordingPlayingStruct) {
        if (recordingClipInstance.hasFilter())
            recordingPlayingStruct.filterBy(recordingClipInstance, time);
    }

    private int findCandidate(
            RecorderChannel channel,
            float time,
            RecordingClipInstance withoutRecordingClipInstance,
            RecordingClipInstance carriedRecordingClipInstance,
            int boundLane,
            int boundIndex) {

        int found = EngineSetting.INDEX_NOT_FOUND;
        int foundLane = Integer.MIN_VALUE;

        for (int i = 0; i < clips.size(); i++) {

            RecordingClipInstance recordingClipInstance = clips.get(i);
            int lane = recordingClipInstance.getLane();
            boolean covering = recordingClipInstance == carriedRecordingClipInstance
                    ? !recordingClipInstance.isMuted() && recordingClipInstance.holds(channel)
                    : recordingClipInstance.covers(channel, time);

            if (recordingClipInstance == withoutRecordingClipInstance || !covering || lane > boundLane
                    || lane == boundLane && i >= boundIndex)
                continue;

            if (lane >= foundLane) {
                found = i;
                foundLane = lane;
            }
        }

        return found;
    }

    public RecordingClipInstance findAdjoiningClip(RecordingClipInstance recordingClipInstance, boolean before) {

        float edge = before ? recordingClipInstance.getStart() : recordingClipInstance.getEnd();

        for (int i = 0; i < clips.size(); i++) {

            RecordingClipInstance otherRecordingClipInstance = clips.get(i);
            float otherEdge = before ? otherRecordingClipInstance.getEnd() : otherRecordingClipInstance.getStart();

            if (otherRecordingClipInstance != recordingClipInstance
                    && otherRecordingClipInstance.getLane() == recordingClipInstance.getLane()
                    && Math.abs(otherEdge - edge) <= RecorderSetting.RECORDER_ADJOIN_SECONDS)
                return otherRecordingClipInstance;
        }

        return null;
    }

    public boolean showsPictureWithout(float time, RecordingClipInstance withoutRecordingClipInstance) {

        for (int i = 0; i < clips.size(); i++) {

            RecordingClipInstance recordingClipInstance = clips.get(i);

            if (recordingClipInstance == withoutRecordingClipInstance || !recordingClipInstance.showsPictureAt(time))
                continue;

            if (recordingClipInstance.getChild() == null
                    || recordingClipInstance.getChild().showsPictureWithout(
                            recordingClipInstance.toChildTime(time), withoutRecordingClipInstance))
                return true;
        }

        return false;
    }

    public int findClipAt(float time, int lane) {

        for (int i = clips.size() - 1; i >= 0; i--) {

            RecordingClipInstance recordingClipInstance = clips.get(i);

            if (recordingClipInstance.getLane() == lane && time >= recordingClipInstance.getStart()
                    && time <= recordingClipInstance.getEnd())
                return i;
        }

        return EngineSetting.INDEX_NOT_FOUND;
    }

    // Mix \\

    public float resolveLaneGain(int lane) {

        RecordingLaneStruct mixedRecordingLaneStruct = lanes[Math.clamp(lane, 0, lanes.length - 1)];

        if (mixedRecordingLaneStruct.isMuted() || !mixedRecordingLaneStruct.isSolo() && isSoloed())
            return 0f;

        return mixedRecordingLaneStruct.getVolume();
    }

    private boolean isSoloed() {

        for (int i = 0; i < lanes.length; i++)
            if (lanes[i].isSolo())
                return true;

        return false;
    }

    // Grid \\

    public int getBeatTicks() {
        return MusicSetting.SONG_TICKS_PER_BEAT * RecorderSetting.RECORDER_QUARTERS_PER_WHOLE / beatUnit;
    }

    public int getBarTicks() {
        return getBeatTicks() * beatsPerBar;
    }

    public float snapToGrid(float time, int gridTicks) {

        double ticks = songTempoStruct.toTicks(Math.max(0f, time));

        return (float) songTempoStruct.toSeconds(Math.round(ticks / gridTicks) * (double) gridTicks);
    }

    // Accessible \\

    public int getLaneCount() {
        return lanes.length;
    }

    public int getShownLaneCount() {

        int shown = RecorderSetting.RECORDER_SHOWN_LANES;

        for (int i = 0; i < clips.size(); i++)
            shown = Math.max(shown, clips.get(i).getLane() + RecorderSetting.RECORDER_SHOWN_LANES_PAST_HIGHEST);

        for (int lane = 0; lane < lanes.length; lane++)
            if (!lanes[lane].getName().isEmpty())
                shown = Math.max(shown, lane + 1);

        return Math.min(shown, lanes.length);
    }

    public RecordingLaneStruct getLane(int lane) {
        return lanes[lane];
    }

    public void setTempo(SongTempoStruct songTempoStruct) {
        this.songTempoStruct = songTempoStruct;
    }

    public void setMeter(int beatsPerBar, int beatUnit) {

        this.beatsPerBar = beatsPerBar;
        this.beatUnit = beatUnit;
    }

    public int getKeyRoot() {
        return keyRoot;
    }

    public NoteScale getKeyScale() {
        return keyScale;
    }

    public void setKey(int keyRoot, NoteScale keyScale) {

        this.keyRoot = keyRoot;
        this.keyScale = keyScale;
    }

    public String getRecordingName() {
        return recordingName;
    }

    public String getDisplayName() {
        return displayName;
    }

    public void setDisplayName(String displayName) {
        this.displayName = displayName;
    }

    public String getWorldName() {
        return worldName;
    }

    public SongTempoStruct getTempo() {
        return songTempoStruct;
    }

    public int getBeatsPerBar() {
        return beatsPerBar;
    }

    public int getBeatUnit() {
        return beatUnit;
    }

    public ObjectArrayList<RecordingTakeStruct> getTakes() {
        return takes;
    }

    public ObjectArrayList<RecordingClipInstance> getClips() {
        return clips;
    }

    public RecordingExportStruct getExportStruct() {
        return recordingExportStruct;
    }

    public void setAnimation(String animationName, ArpgObjectStruct animationArpg) {

        this.animationName = animationName;
        this.animationArpg = animationArpg;
    }

    public boolean isAnimation() {
        return animationName != null;
    }

    public String getAnimationName() {
        return animationName;
    }

    public ArpgObjectStruct getAnimationArpg() {
        return animationArpg;
    }

    public float getDuration() {

        float duration = 0f;

        for (int i = 0; i < clips.size(); i++)
            duration = Math.max(duration, clips.get(i).getEnd());

        return duration;
    }
}
