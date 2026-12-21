package editor.bootstrap.recorderpipeline.recording;

import application.bootstrap.musicpipeline.MusicSetting;
import application.bootstrap.musicpipeline.song.SongClipStruct;
import application.bootstrap.musicpipeline.song.SongData;
import application.bootstrap.musicpipeline.util.NoteUtility;
import editor.bootstrap.recorderpipeline.RecorderSetting;
import engine.root.InstancePackage;

public class RecordingClipInstance extends InstancePackage {

    /*
     * One node on a recording's timeline: a span of its source, from its in
     * point to its out point in the source's own seconds, placed on a lane from
     * a moment of the timeline. Its source is a take of the bin, another
     * recording laid inside this one by name, a song by name, or a notes clip
     * of its own, timed by the recording's tempo map where it lies; a recording
     * or a song is bound to what it names once it is resolved, and a notes clip
     * to the song its notes play as. A clip may carry its source as the song
     * codec writes it — a notes clip's instrument and notes — and is then timed
     * by the recording's tempo map where it lies, as a DAW's region is; edits
     * replace that codec clip whole, never change it in place, so a copy keeps
     * its own. A notes clip's notes run as long as the clip is drawn, so it is
     * lengthened as far as its lane allows. What a source holds is read through
     * one method each — the channels it can play, how long it runs and the
     * take, nested recording or song it is looked up in — and nothing else asks
     * which kind it is. The span played is kept as asked and held within the
     * source's current length only when it is read, so a nested recording that
     * grows or shrinks is played as it now stands. It plays whichever of its
     * source's channels it is given, so a take can be laid down for its camera
     * alone, or for everything but its weather. For each channel the clip on
     * the highest lane covering a moment plays it, unless it is muted. Its time
     * ramp is how long each jump of a take's clock is swept through, a cut at
     * zero. Each edge may hold a transition, named with how long it runs inside
     * the clip from that edge; the two never run past each other, so a clip
     * shortened under them plays them shorter. A clip may hold one photo
     * filter, named, laid over everything its picture shows and fading in and
     * out with its transitions. RecordingTimelineBranch makes each clip, one
     * create method to each kind of source.
     */

    // Source
    private RecordingSourceKind sourceKind;
    private RecordingTakeStruct recordingTakeStruct;
    private String sourceName;
    private SongClipStruct songClipStruct;
    private RecordingInstance childRecordingInstance;
    private SongData songData;

    // Span
    private float inPoint;
    private float outPoint;

    // Placement
    private int lane;
    private float start;

    // Playback
    private int channelMask;
    private boolean muted;
    private float timeRampSeconds;

    // Filter
    private String filterName;

    // Transitions
    private String[] transitionNames;
    private float[] transitionSeconds;

    // Internal \\

    @Override
    protected void create() {

        // Transitions
        this.transitionNames = new String[RecorderClipEdge.VALUES.length];
        this.transitionSeconds = new float[RecorderClipEdge.VALUES.length];
    }

    // Constructor \\

    public void constructor(
            RecordingSourceKind sourceKind,
            RecordingTakeStruct recordingTakeStruct,
            String sourceName,
            SongClipStruct songClipStruct,
            float inPoint,
            float outPoint,
            int lane,
            float start,
            int channelMask) {

        // Source
        this.sourceKind = sourceKind;
        this.recordingTakeStruct = recordingTakeStruct;
        this.sourceName = sourceName;
        this.songClipStruct = songClipStruct;

        // Span
        setSpan(inPoint, outPoint);

        // Placement
        this.lane = lane;
        this.start = start;

        // Playback
        this.channelMask = channelMask;
    }

    // Management \\

    public RecordingClipInstance copyTo(int lane, float start) {

        RecordingClipInstance copyRecordingClipInstance = create(RecordingClipInstance.class);

        copyRecordingClipInstance.constructor(
                sourceKind, recordingTakeStruct, sourceName, songClipStruct, inPoint, outPoint, lane, start,
                channelMask);

        copyRecordingClipInstance.bindChild(childRecordingInstance);
        copyRecordingClipInstance.bindSong(songData);
        copyRecordingClipInstance.setMuted(muted);
        copyRecordingClipInstance.setTimeRampSeconds(timeRampSeconds);
        copyRecordingClipInstance.setFilterName(filterName);

        for (int i = 0; i < RecorderClipEdge.VALUES.length; i++)
            if (transitionNames[i] != null)
                copyRecordingClipInstance.setTransition(
                        RecorderClipEdge.VALUES[i], transitionNames[i], transitionSeconds[i]);

        return copyRecordingClipInstance;
    }

    public boolean covers(RecorderChannel channel, float time) {
        return !muted && holds(channel) && time >= start && time <= getEnd();
    }

    public boolean overlaps(float spanStart, float spanEnd) {
        return start < spanEnd && getEnd() > spanStart;
    }

    public boolean holds(RecorderChannel channel) {
        return channel.isIn(getChannelMask());
    }

    public boolean showsPicture() {
        return !muted && (getChannelMask() & RecorderSetting.RECORDER_CHANNEL_MASK_PICTURE) != 0;
    }

    public boolean showsPictureAt(float time) {
        return showsPicture() && time >= start && time <= getEnd();
    }

    public float toChildTime(float time) {
        return inPoint + (time - start);
    }

    public float toTimelineTime(float childTime) {
        return start + (childTime - inPoint);
    }

    public double toSongSeconds(float childTime) {
        return resolveSongOrigin() + childTime;
    }

    public double resolveSongTickOffset() {
        return songData.getTempo().toTicks(resolveSongOrigin());
    }

    public double toSongTick(float childTime) {
        return songData.getTempo().toTicks(toSongSeconds(childTime)) - resolveSongTickOffset();
    }

    private float resolveSongOrigin() {
        return songClipStruct != null ? start - inPoint : 0f;
    }

    public float getOrigin() {
        return start - inPoint;
    }

    public boolean isNoteClip() {
        return sourceKind == RecordingSourceKind.NOTES && songClipStruct.getNoteCount() == 1;
    }

    public String resolveLabelName() {
        return isNoteClip()
                ? sourceName + RecorderSetting.RECORDER_NOTE_LABEL_SEPARATOR + NoteUtility.toNoteName(Math.clamp(
                        songClipStruct.getNotePitch(0) + songClipStruct.getTranspose(),
                        MusicSetting.NOTE_PITCH_MIN,
                        MusicSetting.NOTE_PITCH_MAX))
                : sourceName;
    }

    // Source \\

    public int resolveSourceChannelMask() {
        return switch (sourceKind) {
            case TAKE -> recordingTakeStruct.getChannelMask();
            case RECORDING ->
                    childRecordingInstance != null
                            ? childRecordingInstance.resolveChannelMask()
                            : RecorderSetting.RECORDER_CHANNEL_MASK_NONE;
            case SONG, NOTES ->
                    songData != null ? RecorderChannel.SOUND.getBit() : RecorderSetting.RECORDER_CHANNEL_MASK_NONE;
        };
    }

    public float resolveSourceDuration() {
        return switch (sourceKind) {
            case TAKE -> recordingTakeStruct.getDuration();
            case RECORDING -> childRecordingInstance != null ? childRecordingInstance.getDuration() : outPoint;
            case SONG -> songData != null ? resolveSongDuration() : outPoint;
            case NOTES -> RecorderSetting.RECORDER_NOTES_SOURCE_SECONDS;
        };
    }

    private float resolveSongDuration() {

        double seconds = songData.getTempo().toSeconds(resolveSongTickOffset() + songData.getLength());

        return (float) (seconds - resolveSongOrigin());
    }

    public RecordingTakeStruct getTake() {
        return recordingTakeStruct;
    }

    public RecordingInstance getChild() {
        return childRecordingInstance;
    }

    // The song the clip sounds
    public SongData getSong() {
        return songData;
    }

    public void bindChild(RecordingInstance childRecordingInstance) {
        this.childRecordingInstance = childRecordingInstance;
    }

    public void bindSong(SongData songData) {
        this.songData = songData;
    }

    public RecordingSourceKind getSourceKind() {
        return sourceKind;
    }

    public String getSourceName() {
        return recordingTakeStruct != null ? recordingTakeStruct.getName() : sourceName;
    }

    public String getNestedName() {
        return sourceKind == RecordingSourceKind.RECORDING ? sourceName : null;
    }

    public SongClipStruct getSongClip() {
        return songClipStruct;
    }

    public void setSongClip(SongClipStruct songClipStruct) {

        this.songClipStruct = songClipStruct;
        this.sourceName = sourceKind == RecordingSourceKind.NOTES
                ? songClipStruct.getInstrumentName()
                : songClipStruct.getSongName();
    }

    // Span \\

    public void setSpan(float inPoint, float outPoint) {

        this.inPoint = Math.max(0f, inPoint);
        this.outPoint = Math.max(this.inPoint, outPoint);
    }

    public void setInPoint(float inPoint) {
        setSpan(inPoint, outPoint);
    }

    public void setOutPoint(float outPoint) {
        setSpan(inPoint, outPoint);
    }

    public float getInPoint() {
        return Math.min(inPoint, resolveSourceDuration());
    }

    public float getOutPoint() {
        return Math.clamp(outPoint, getInPoint(), Math.max(getInPoint(), resolveSourceDuration()));
    }

    public float getStoredInPoint() {
        return inPoint;
    }

    public float getStoredOutPoint() {
        return outPoint;
    }

    // Filter \\

    public String getFilterName() {
        return filterName;
    }

    public boolean hasFilter() {
        return filterName != null;
    }

    public void setFilterName(String filterName) {
        this.filterName = filterName;
    }

    // Transitions \\

    public void setTransition(RecorderClipEdge edge, String transitionName, float seconds) {

        transitionNames[edge.ordinal()] = transitionName;
        transitionSeconds[edge.ordinal()] = seconds;
    }

    public void setTransitionSeconds(RecorderClipEdge edge, float seconds) {
        transitionSeconds[edge.ordinal()] = seconds;
    }

    public void clearTransition(RecorderClipEdge edge) {

        transitionNames[edge.ordinal()] = null;
        transitionSeconds[edge.ordinal()] = 0f;
    }

    public boolean hasTransition(RecorderClipEdge edge) {
        return transitionNames[edge.ordinal()] != null;
    }

    public boolean hasTransitions() {
        return hasTransition(RecorderClipEdge.START) || hasTransition(RecorderClipEdge.END);
    }

    public String getTransitionName(RecorderClipEdge edge) {
        return transitionNames[edge.ordinal()];
    }

    public float getTransitionSeconds(RecorderClipEdge edge) {
        return transitionSeconds[edge.ordinal()];
    }

    public float resolveTransitionSeconds(RecorderClipEdge edge) {

        float opening = hasTransition(RecorderClipEdge.START)
                ? Math.min(getTransitionSeconds(RecorderClipEdge.START), getLength())
                : 0f;

        if (edge == RecorderClipEdge.START)
            return opening;

        return hasTransition(RecorderClipEdge.END)
                ? Math.min(getTransitionSeconds(RecorderClipEdge.END), getLength() - opening)
                : 0f;
    }

    public float resolveTransitionStart(RecorderClipEdge edge) {
        return edge == RecorderClipEdge.START ? start : getEnd() - resolveTransitionSeconds(edge);
    }

    public boolean isInTransition(RecorderClipEdge edge, float time) {

        float seconds = resolveTransitionSeconds(edge);
        float from = resolveTransitionStart(edge);

        return seconds > 0f && time >= from && time <= from + seconds;
    }

    // Accessible \\

    public int getLane() {
        return lane;
    }

    public void setLane(int lane) {
        this.lane = lane;
    }

    public float getStart() {
        return start;
    }

    public void setStart(float start) {
        this.start = start;
    }

    public float getEnd() {
        return start + getLength();
    }

    public float getLength() {
        return getOutPoint() - getInPoint();
    }

    public int getChannelMask() {
        return channelMask & resolveSourceChannelMask();
    }

    public int getStoredChannelMask() {
        return channelMask;
    }

    public void setChannelMask(int channelMask) {
        this.channelMask = channelMask;
    }

    public boolean isMuted() {
        return muted;
    }

    public void setMuted(boolean muted) {
        this.muted = muted;
    }

    public float getTimeRampSeconds() {
        return timeRampSeconds;
    }

    public void setTimeRampSeconds(float timeRampSeconds) {
        this.timeRampSeconds = timeRampSeconds;
    }
}
