package editor.bootstrap.recorderpipeline.recording;

import editor.bootstrap.transitionpipeline.transition.TransitionHandle;
import engine.root.StructPackage;

public class RecordingTransitionStruct extends StructPackage {

    /*
     * The transition the timeline's picture is passing through at the
     * playhead, read again each frame: the clip whose edge holds it, which
     * edge, the clip beside it on its lane carried on past its own span to
     * meet it, the transition itself, how far the picture has gone over —
     * eased, zero showing the side it comes from and one the side it goes to
     * — and whether the timeline shows any picture at all with the clip set
     * aside; the side played this frame is set by whoever renders the two.
     * Into a clip, the timeline without it gives way to it; out of a clip,
     * it gives way to the timeline without it.
     */

    // Transition
    private boolean active;
    private RecordingClipInstance recordingClipInstance;
    private RecorderClipEdge edge;
    private RecordingClipInstance carriedRecordingClipInstance;
    private TransitionHandle transitionHandle;
    private float mix;
    private boolean withoutShown;

    // Side
    private boolean withoutPlayed;

    // Management \\

    public void set(
            RecordingClipInstance recordingClipInstance,
            RecorderClipEdge edge,
            RecordingClipInstance carriedRecordingClipInstance,
            TransitionHandle transitionHandle,
            float mix,
            boolean withoutShown) {

        // Transition
        this.active = true;
        this.recordingClipInstance = recordingClipInstance;
        this.edge = edge;
        this.carriedRecordingClipInstance = carriedRecordingClipInstance;
        this.transitionHandle = transitionHandle;
        this.mix = mix;
        this.withoutShown = withoutShown;
    }

    public void clear() {

        this.active = false;
        this.recordingClipInstance = null;
        this.edge = null;
        this.carriedRecordingClipInstance = null;
        this.transitionHandle = null;
        this.mix = 0f;
        this.withoutShown = false;
    }

    // Accessible \\

    public boolean isActive() {
        return active;
    }

    public RecordingClipInstance getClip() {
        return recordingClipInstance;
    }

    public RecorderClipEdge getEdge() {
        return edge;
    }

    public RecordingClipInstance getCarried() {
        return carriedRecordingClipInstance;
    }

    public TransitionHandle getTransitionHandle() {
        return transitionHandle;
    }

    public float getMix() {
        return mix;
    }

    public boolean isWithoutShown() {
        return withoutShown;
    }

    public boolean isFromWithout() {
        return edge == RecorderClipEdge.START;
    }

    public boolean isWithoutPlayed() {
        return active && withoutShown && withoutPlayed;
    }

    public void setWithoutPlayed(boolean withoutPlayed) {
        this.withoutPlayed = withoutPlayed;
    }
}
