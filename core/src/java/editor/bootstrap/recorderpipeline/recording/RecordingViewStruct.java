package editor.bootstrap.recorderpipeline.recording;

import editor.bootstrap.recorderpipeline.RecorderSetting;
import engine.root.EngineSetting;
import engine.root.StructPackage;

public class RecordingViewStruct extends StructPackage {

    /*
     * The stretch of a recording's timeline the Recorder tab shows: from a
     * moment, for a number of seconds. A fitted view shows the whole timeline
     * and follows it as it grows; zooming in frees it, and zooming back out
     * to the whole timeline fits it again. Every change is kept within the
     * timeline and reports whether it moved the view, so the tab redraws only
     * when it did.
     */

    // View
    private float start;
    private float span;
    private boolean fitted;

    // Constructor \\

    public RecordingViewStruct() {

        this.span = RecorderSetting.RECORDER_MIN_TIMELINE_SECONDS;
        this.fitted = true;
    }

    // Management \\

    public void fit() {
        this.fitted = true;
    }

    public void resolve(float timelineSpan) {

        if (fitted || span >= timelineSpan) {
            this.fitted = true;
            this.start = 0f;
            this.span = timelineSpan;
            return;
        }

        this.start = Math.clamp(start, 0f, timelineSpan - span);
    }

    public boolean zoom(float time, float factor, float timelineSpan) {

        float previousStart = start;
        float previousSpan = span;
        float zoomed = Math.clamp(
                span * factor,
                Math.min(RecorderSetting.RECORDER_MIN_VIEW_SECONDS, timelineSpan),
                timelineSpan);

        this.start = time - (time - start) * zoomed / span;
        this.span = zoomed;
        this.fitted = false;
        resolve(timelineSpan);

        return start != previousStart || span != previousSpan;
    }

    public boolean frame(float from, float to, float timelineSpan) {

        float previousStart = start;
        float previousSpan = span;

        this.span = Math.clamp(
                to - from,
                Math.min(RecorderSetting.RECORDER_MIN_VIEW_SECONDS, timelineSpan),
                timelineSpan);
        this.start = from;
        this.fitted = false;
        resolve(timelineSpan);

        return start != previousStart || span != previousSpan;
    }

    public boolean scrollTo(float start, float timelineSpan) {

        if (fitted)
            return false;

        float previousStart = this.start;

        this.start = start;
        resolve(timelineSpan);

        return this.start != previousStart;
    }

    public boolean reveal(float time, float timelineSpan) {

        if (fitted || contains(time))
            return false;

        return scrollTo(time - span * RecorderSetting.RECORDER_REVEAL_SHARE, timelineSpan);
    }

    public boolean contains(float time) {
        return time >= start && time <= getEnd();
    }

    public float toTime(float fraction) {
        return start + fraction * span;
    }

    public float toFraction(float time) {
        return (time - start) / span;
    }

    // Accessible \\

    public float getStart() {
        return start;
    }

    public float getSpan() {
        return span;
    }

    public float getEnd() {
        return start + span;
    }

    public float getMiddle() {
        return start + span * EngineSetting.HALF;
    }

    public boolean isFitted() {
        return fitted;
    }
}
