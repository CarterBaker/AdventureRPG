package editor.bootstrap.recorderpipeline.recordermanager;

import editor.bootstrap.recorderpipeline.RecorderSetting;
import editor.bootstrap.recorderpipeline.recording.RecorderClipEdge;
import editor.bootstrap.recorderpipeline.recording.RecordingClipInstance;
import editor.bootstrap.recorderpipeline.recording.RecordingInstance;
import editor.bootstrap.recorderpipeline.recording.RecordingTransitionStruct;
import editor.bootstrap.transitionpipeline.TransitionSetting;
import editor.bootstrap.transitionpipeline.transition.TransitionHandle;
import editor.bootstrap.transitionpipeline.transitionmanager.TransitionManager;
import engine.root.BranchPackage;
import engine.root.EngineSetting;
import it.unimi.dsi.fastutil.objects.ObjectArrayList;

class RecordingTransitionBranch extends BranchPackage {

    /*
     * Reads and edits the transitions laid on a recording's clips. A
     * transition runs inside its clip from the edge it lies on. At a moment
     * the picture passes through the transition of the highest clip showing
     * a picture whose edge's transition runs across it — and where none does,
     * the one inside the nested recording the picture is drawn from, at any
     * depth, at the moment mapped into it: into a clip, the
     * timeline as it plays without the clip gives way to it — the clip that
     * ends just where it begins on its lane carried on past its own end — and
     * out of a clip it gives way to the timeline without it, the clip that
     * begins just where it ends started early. Each clip's own sounds fade in
     * and out with its transitions. A transition dropped on the timeline
     * lands on the nearer edge of the clip under it, and one dropped on the
     * end of a clip another follows on its lane lands on the start of the one
     * following, so a cut between two clips is one transition. A clip edge is
     * named by one number, the clip's place and its edge together. Nothing
     * here marks the recording changed; RecorderManager does, once, for each
     * edit.
     */

    // Internal
    private TransitionManager transitionManager;

    // Internal \\

    @Override
    protected void get() {
        this.transitionManager = get(TransitionManager.class);
    }

    // Resolve \\

    void resolve(RecordingInstance recordingInstance, float time, RecordingTransitionStruct recordingTransitionStruct) {

        recordingTransitionStruct.clear();

        if (recordingInstance != null)
            resolveWithin(recordingInstance, recordingInstance, time, time, recordingTransitionStruct);
    }

    private void resolveWithin(
            RecordingInstance timelineRecordingInstance,
            RecordingInstance recordingInstance,
            float timelineTime,
            float time,
            RecordingTransitionStruct recordingTransitionStruct) {

        ObjectArrayList<RecordingClipInstance> clips = recordingInstance.getClips();
        RecordingClipInstance foundRecordingClipInstance = null;
        RecorderClipEdge foundEdge = null;
        RecordingClipInstance shownRecordingClipInstance = null;

        for (int i = 0; i < clips.size(); i++) {

            RecordingClipInstance recordingClipInstance = clips.get(i);

            if (!recordingClipInstance.showsPictureAt(time))
                continue;

            if (shownRecordingClipInstance == null
                    || recordingClipInstance.getLane() >= shownRecordingClipInstance.getLane())
                shownRecordingClipInstance = recordingClipInstance;

            if (foundRecordingClipInstance != null
                    && recordingClipInstance.getLane() < foundRecordingClipInstance.getLane())
                continue;

            for (int e = 0; e < RecorderClipEdge.VALUES.length; e++) {

                RecorderClipEdge edge = RecorderClipEdge.VALUES[e];

                if (recordingClipInstance.isInTransition(edge, time)) {
                    foundRecordingClipInstance = recordingClipInstance;
                    foundEdge = edge;
                }
            }
        }

        if (foundRecordingClipInstance == null) {

            if (shownRecordingClipInstance != null && shownRecordingClipInstance.getChild() != null)
                resolveWithin(
                        timelineRecordingInstance, shownRecordingClipInstance.getChild(), timelineTime,
                        shownRecordingClipInstance.toChildTime(time), recordingTransitionStruct);

            return;
        }

        RecordingClipInstance carriedRecordingClipInstance =
                recordingInstance.findAdjoiningClip(foundRecordingClipInstance, foundEdge == RecorderClipEdge.START);

        if (carriedRecordingClipInstance != null && !carriedRecordingClipInstance.showsPicture())
            carriedRecordingClipInstance = null;

        recordingTransitionStruct.set(
                foundRecordingClipInstance, foundEdge, carriedRecordingClipInstance,
                resolveHandle(foundRecordingClipInstance, foundEdge),
                resolveMix(foundRecordingClipInstance, foundEdge, time),
                carriedRecordingClipInstance != null
                        || timelineRecordingInstance.showsPictureWithout(timelineTime, foundRecordingClipInstance));
    }

    float resolveMix(RecordingClipInstance recordingClipInstance, RecorderClipEdge edge, float time) {

        float seconds = recordingClipInstance.resolveTransitionSeconds(edge);
        float progress =
                seconds > 0f
                        ? Math.clamp((time - recordingClipInstance.resolveTransitionStart(edge)) / seconds, 0f, 1f)
                        : 1f;

        return resolveHandle(recordingClipInstance, edge).getEasing().apply(progress);
    }

    TransitionHandle resolveHandle(RecordingClipInstance recordingClipInstance, RecorderClipEdge edge) {
        return transitionManager.resolveTransition(recordingClipInstance.getTransitionName(edge));
    }

    float resolveGain(RecordingClipInstance recordingClipInstance, float time) {

        float gain = 1f;

        if (recordingClipInstance.isInTransition(RecorderClipEdge.START, time))
            gain *= resolveMix(recordingClipInstance, RecorderClipEdge.START, time);

        if (recordingClipInstance.isInTransition(RecorderClipEdge.END, time))
            gain *= 1f - resolveMix(recordingClipInstance, RecorderClipEdge.END, time);

        return gain;
    }

    // Edit \\

    void setTransition(
            RecordingClipInstance recordingClipInstance,
            RecorderClipEdge edge,
            TransitionHandle transitionHandle,
            float seconds) {
        recordingClipInstance.setTransition(
                edge, transitionHandle.getTransitionName(), clampSeconds(recordingClipInstance, edge, seconds));
    }

    void setSeconds(RecordingClipInstance recordingClipInstance, RecorderClipEdge edge, float seconds) {
        recordingClipInstance.setTransitionSeconds(edge, clampSeconds(recordingClipInstance, edge, seconds));
    }

    float clampSeconds(RecordingClipInstance recordingClipInstance, RecorderClipEdge edge, float seconds) {

        RecorderClipEdge other = edge == RecorderClipEdge.START ? RecorderClipEdge.END : RecorderClipEdge.START;
        float room =
                recordingClipInstance.getLength()
                        - (
                                recordingClipInstance.hasTransition(other)
                                        ? recordingClipInstance.getTransitionSeconds(other)
                                        : 0f);

        return Math.clamp(seconds, TransitionSetting.TRANSITION_MIN_SECONDS,
                Math
                .max(TransitionSetting.TRANSITION_MIN_SECONDS,
                Math.min(room, TransitionSetting.TRANSITION_MAX_SECONDS)));
    }

    float resolveSecondsTo(RecordingClipInstance recordingClipInstance, RecorderClipEdge edge, float time) {
        return clampSeconds(
                recordingClipInstance, edge,
                edge == RecorderClipEdge.START
                        ? time - recordingClipInstance.getStart()
                        : recordingClipInstance.getEnd() - time);
    }

    float resolveFarSide(RecordingClipInstance recordingClipInstance, RecorderClipEdge edge, float seconds) {
        return edge == RecorderClipEdge.START
                ? recordingClipInstance.getStart() + seconds
                : recordingClipInstance.getEnd() - seconds;
    }

    // Find \\

    int findDropTarget(RecordingInstance recordingInstance, float time, int lane, float tolerance) {

        ObjectArrayList<RecordingClipInstance> clips = recordingInstance.getClips();
        int clipIndex = recordingInstance.findClipAt(time, lane);

        for (int i = 0; i < clips.size() && clipIndex == EngineSetting.INDEX_NOT_FOUND; i++) {

            RecordingClipInstance recordingClipInstance = clips.get(i);

            if (recordingClipInstance.getLane() == lane && time >= recordingClipInstance.getStart() - tolerance
                    && time <= recordingClipInstance.getEnd() + tolerance)
                clipIndex = i;
        }

        if (clipIndex == EngineSetting.INDEX_NOT_FOUND)
            return EngineSetting.INDEX_NOT_FOUND;

        RecordingClipInstance recordingClipInstance = clips.get(clipIndex);

        return resolveEdgeTarget(
                recordingInstance, clipIndex,
                time < recordingClipInstance.getStart()
                        + recordingClipInstance.getLength() * RecorderSetting.RECORDER_TRANSITION_EDGE_SHARE
                        ? RecorderClipEdge.START
                        : RecorderClipEdge.END);
    }

    int resolveEdgeTarget(RecordingInstance recordingInstance, int clipIndex, RecorderClipEdge edge) {

        RecordingClipInstance followingRecordingClipInstance = edge == RecorderClipEdge.END
                ? recordingInstance.findAdjoiningClip(recordingInstance.getClips().get(clipIndex), false)
                : null;

        return followingRecordingClipInstance != null
                ? toTarget(recordingInstance.getClips().indexOf(followingRecordingClipInstance), RecorderClipEdge.START)
                : toTarget(clipIndex, edge);
    }

    int findTransitionAt(RecordingInstance recordingInstance, float time, int lane, float tolerance) {

        ObjectArrayList<RecordingClipInstance> clips = recordingInstance.getClips();

        for (int i = clips.size() - 1; i >= 0; i--) {

            RecordingClipInstance recordingClipInstance = clips.get(i);

            if (recordingClipInstance.getLane() != lane)
                continue;

            for (int e = 0; e < RecorderClipEdge.VALUES.length; e++) {

                RecorderClipEdge edge = RecorderClipEdge.VALUES[e];
                float from = recordingClipInstance.resolveTransitionStart(edge);
                float seconds = recordingClipInstance.resolveTransitionSeconds(edge);

                if (recordingClipInstance.hasTransition(edge) && time >= from - tolerance
                        && time <= from + seconds + tolerance)
                    return toTarget(i, edge);
            }
        }

        return EngineSetting.INDEX_NOT_FOUND;
    }

    float resolveEdgeTime(RecordingClipInstance recordingClipInstance, RecorderClipEdge edge) {
        return edge == RecorderClipEdge.START ? recordingClipInstance.getStart() : recordingClipInstance.getEnd();
    }

    // Targets \\

    int toTarget(int clipIndex, RecorderClipEdge edge) {
        return clipIndex * RecorderClipEdge.VALUES.length + edge.ordinal();
    }

    int toClipIndex(int target) {
        return target / RecorderClipEdge.VALUES.length;
    }

    RecorderClipEdge toEdge(int target) {
        return RecorderClipEdge.VALUES[target % RecorderClipEdge.VALUES.length];
    }

    float parseSeconds(String text) {
        try {
            float value = Float.parseFloat(text.trim());
            return value >= TransitionSetting.TRANSITION_MIN_SECONDS
                    && value <= TransitionSetting.TRANSITION_MAX_SECONDS
                    ? value
                    : Float.NaN;
        } catch (NumberFormatException e) {
            return Float.NaN;
        }
    }
}
