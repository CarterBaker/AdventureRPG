package editor.bootstrap.recorderpipeline.recording;

import engine.root.StructPackage;

public class RecordingPlayingStruct extends StructPackage {

    /*
     * What plays a channel at a moment, found by walking down through every
     * nested recording on the way: the clip of a take that speaks for it at
     * whatever depth it lies, and the moment of that take it plays, the
     * moment mapped into each nested recording in turn, and the outermost
     * clip on the way down holding a photo filter with the moment of its own
     * timeline, whose filter is laid over what plays. Each system that asks
     * keeps one and has it filled again each time, so finding what plays
     * allocates nothing.
     */

    // Playing
    private RecordingClipInstance recordingClipInstance;
    private float takeTime;

    // Filter
    private RecordingClipInstance filterRecordingClipInstance;
    private float filterTime;

    // Management \\

    public void set(RecordingClipInstance recordingClipInstance, float takeTime) {

        this.recordingClipInstance = recordingClipInstance;
        this.takeTime = takeTime;
        this.filterRecordingClipInstance = null;
    }

    public void filterBy(RecordingClipInstance filteredRecordingClipInstance, float time) {

        this.filterRecordingClipInstance = filteredRecordingClipInstance;
        this.filterTime = time;
    }

    // Accessible \\

    public RecordingClipInstance getClip() {
        return recordingClipInstance;
    }

    public RecordingTakeStruct getTake() {
        return recordingClipInstance.getTake();
    }

    public float getTakeTime() {
        return takeTime;
    }

    public float getTimeRampSeconds() {
        return recordingClipInstance.getTimeRampSeconds();
    }

    public RecordingClipInstance getFilterClip() {
        return filterRecordingClipInstance;
    }

    public float getFilterTime() {
        return filterTime;
    }
}
