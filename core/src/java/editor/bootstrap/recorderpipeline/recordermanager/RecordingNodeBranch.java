package editor.bootstrap.recorderpipeline.recordermanager;

import application.bootstrap.entitypipeline.entity.EntityAction;
import application.bootstrap.entitypipeline.entity.EntityState;
import editor.bootstrap.recorderpipeline.RecorderSetting;
import editor.bootstrap.recorderpipeline.recording.RecorderChannel;
import editor.bootstrap.recorderpipeline.recording.RecorderNodeKind;
import editor.bootstrap.recorderpipeline.recording.RecordingBodyTrackStruct;
import editor.bootstrap.recorderpipeline.recording.RecordingClipInstance;
import editor.bootstrap.recorderpipeline.recording.RecordingInstance;
import editor.bootstrap.recorderpipeline.recording.RecordingNodeStruct;
import editor.bootstrap.recorderpipeline.recording.RecordingTakeStruct;
import editor.bootstrap.recorderpipeline.util.RecordingSampleUtility;
import engine.root.BranchPackage;
import engine.root.EngineSetting;
import it.unimi.dsi.fastutil.floats.FloatArrayList;
import it.unimi.dsi.fastutil.ints.IntArrayList;
import it.unimi.dsi.fastutil.objects.ObjectArrayList;

class RecordingNodeBranch extends BranchPackage {

    /*
     * Reads what every character is doing in every clip that plays it — the
     * player in a clip playing the player, each resident in a clip playing
     * the characters — and edits it. A movement node opens where a movement
     * state
     * changes and runs to the next change; a gesture node is one action of
     * its hands, from its first sample to its last. Nodes are rebuilt from
     * the takes into structs kept from one rebuild to the next. A movement is
     * retimed by moving the change that opens it, given another state, or
     * removed so what came before carries on; a gesture is moved whole,
     * sample by sample, or removed so the hands are free. Every edit changes
     * the take, so every clip of it shows the change. Nothing here marks the
     * recording changed; RecorderManager does, once, for each edit.
     */

    // Labels
    private String[] stateLabels;
    private String[] actionLabels;

    // Pool
    private ObjectArrayList<RecordingNodeStruct> nodePool;

    // Scratch
    private FloatArrayList gestureTimes;
    private IntArrayList gestureActions;
    private IntArrayList gestureClips;
    private FloatArrayList gesturePhases;
    private IntArrayList gestureSequences;

    // Internal \\

    @Override
    protected void create() {

        // Labels
        this.stateLabels = new String[EntityState.VALUES.length];
        this.actionLabels = new String[EntityAction.VALUES.length];

        for (int i = 0; i < stateLabels.length; i++)
            stateLabels[i] = toLabel(EntityState.VALUES[i].name());

        for (int i = 0; i < actionLabels.length; i++)
            actionLabels[i] = toLabel(EntityAction.VALUES[i].name());

        // Pool
        this.nodePool = new ObjectArrayList<>();

        // Scratch
        this.gestureTimes = new FloatArrayList();
        this.gestureActions = new IntArrayList();
        this.gestureClips = new IntArrayList();
        this.gesturePhases = new FloatArrayList();
        this.gestureSequences = new IntArrayList();
    }

    private String toLabel(String constantName) {

        String words = constantName.toLowerCase().replace(
                RecorderSetting.RECORDER_NODE_NAME_SEPARATOR,
                RecorderSetting.RECORDER_NODE_WORD_SEPARATOR);

        return Character.toUpperCase(words.charAt(0)) + words.substring(1);
    }

    // Collect \\

    void collectNodes(RecordingInstance recordingInstance, ObjectArrayList<RecordingNodeStruct> nodes) {

        for (int i = 0; i < nodes.size(); i++)
            nodePool.add(nodes.get(i));

        nodes.clear();

        if (recordingInstance == null)
            return;

        ObjectArrayList<RecordingClipInstance> clips = recordingInstance.getClips();

        for (int i = 0; i < clips.size(); i++) {

            RecordingClipInstance recordingClipInstance = clips.get(i);
            RecordingTakeStruct recordingTakeStruct = recordingClipInstance.getTake();

            if (recordingTakeStruct == null || recordingClipInstance.getLength() <= 0f)
                continue;

            if (recordingClipInstance.holds(RecorderChannel.PLAYER) && recordingTakeStruct.hasPlayerTrack())
                collectTrack(recordingClipInstance, i, recordingTakeStruct.getPlayerTrack(), nodes);

            if (!recordingClipInstance.holds(RecorderChannel.CHARACTERS))
                continue;

            ObjectArrayList<RecordingBodyTrackStruct> residentTracks = recordingTakeStruct.getResidentTracks();

            for (int j = 0; j < residentTracks.size(); j++)
                collectTrack(recordingClipInstance, i, residentTracks.get(j), nodes);
        }
    }

    private void collectTrack(
            RecordingClipInstance recordingClipInstance,
            int clipIndex,
            RecordingBodyTrackStruct recordingBodyTrackStruct,
            ObjectArrayList<RecordingNodeStruct> nodes) {

        if (recordingBodyTrackStruct.isEmpty())
            return;

        collectMovements(recordingClipInstance, clipIndex, recordingBodyTrackStruct, nodes);
        collectGestures(recordingClipInstance, clipIndex, recordingBodyTrackStruct, nodes);
    }

    private void collectMovements(
            RecordingClipInstance recordingClipInstance,
            int clipIndex,
            RecordingBodyTrackStruct recordingBodyTrackStruct,
            ObjectArrayList<RecordingNodeStruct> nodes) {

        IntArrayList states = recordingBodyTrackStruct.getStates();
        int run = findRunStart(
                states, Math.max(0, recordingBodyTrackStruct.findSample(recordingClipInstance.getInPoint())));
        int previousValue = run > 0 ? states.getInt(run - 1) : EngineSetting.INDEX_NOT_FOUND;
        int previousRun = run > 0 ? findRunStart(states, run - 1) : EngineSetting.INDEX_NOT_FOUND;

        while (run < recordingBodyTrackStruct.size()
                && recordingBodyTrackStruct.getTime(run) < recordingClipInstance.getOutPoint()) {

            int value = states.getInt(run);
            int end = findRunEnd(states, run);
            float takeStart = recordingBodyTrackStruct.getTime(run);
            RecordingNodeStruct recordingNodeStruct = nextNode(nodes);

            recordingNodeStruct.set(
                    clipIndex, recordingBodyTrackStruct, RecorderNodeKind.MOVEMENT, value, stateLabels[value], run, end,
                    takeStart, resolveRunEnd(
                            recordingClipInstance,
                            recordingBodyTrackStruct,
                            end), recordingClipInstance);
            recordingNodeStruct.setEditing(
                    previousValue,
                    previousRun != EngineSetting.INDEX_NOT_FOUND
                            ? Math.max(
                                    recordingClipInstance.getInPoint(),
                                    recordingBodyTrackStruct.getTime(previousRun + 1))
                            : takeStart,
                    Math.min(recordingClipInstance.getOutPoint(), recordingBodyTrackStruct.getTime(end - 1)),
                    previousRun != EngineSetting.INDEX_NOT_FOUND && takeStart > recordingClipInstance.getInPoint());

            previousValue = value;
            previousRun = run;
            run = end;
        }
    }

    private void collectGestures(
            RecordingClipInstance recordingClipInstance,
            int clipIndex,
            RecordingBodyTrackStruct recordingBodyTrackStruct,
            ObjectArrayList<RecordingNodeStruct> nodes) {

        IntArrayList actions = recordingBodyTrackStruct.getActions();
        int sample = findGestureStart(
                recordingBodyTrackStruct,
                Math.max(0, recordingBodyTrackStruct.findSample(recordingClipInstance.getInPoint())));
        float previousEnd = recordingClipInstance.getInPoint();
        RecordingNodeStruct previousRecordingNodeStruct = null;

        while (sample < recordingBodyTrackStruct.size()
                && recordingBodyTrackStruct.getTime(sample) < recordingClipInstance.getOutPoint()) {

            int action = actions.getInt(sample);

            if (action == EntityAction.NONE.ordinal()) {
                sample++;
                continue;
            }

            int end = findGestureEnd(recordingBodyTrackStruct, sample);
            float takeStart = recordingBodyTrackStruct.getTime(sample);
            float takeEnd = resolveRunEnd(recordingClipInstance, recordingBodyTrackStruct, end);
            RecordingNodeStruct recordingNodeStruct = nextNode(nodes);

            recordingNodeStruct.set(
                    clipIndex, recordingBodyTrackStruct, RecorderNodeKind.GESTURE, action, actionLabels[action], sample,
                    end, takeStart, takeEnd, recordingClipInstance);
            recordingNodeStruct.setEditing(
                    EngineSetting.INDEX_NOT_FOUND,
                    previousEnd,
                    recordingClipInstance.getOutPoint() - recordingNodeStruct.getTakeLength(),
                    takeStart >= recordingClipInstance.getInPoint() && takeEnd <= recordingClipInstance.getOutPoint());

            if (previousRecordingNodeStruct != null)
                previousRecordingNodeStruct.setLatestStart(
                        Math.min(
                                previousRecordingNodeStruct.getLatestStart(),
                                takeStart - previousRecordingNodeStruct.getTakeLength()));

            previousEnd = Math.max(previousEnd, takeEnd);
            previousRecordingNodeStruct = recordingNodeStruct;
            sample = end;
        }
    }

    private float resolveRunEnd(
            RecordingClipInstance recordingClipInstance,
            RecordingBodyTrackStruct recordingBodyTrackStruct,
            int end) {
        return end < recordingBodyTrackStruct.size()
                ? recordingBodyTrackStruct.getTime(end)
                : Math.max(recordingBodyTrackStruct.getEndTime(), recordingClipInstance.getTake().getDuration());
    }

    private int findRunStart(IntArrayList column, int sample) {

        int start = sample;

        while (start > 0 && column.getInt(start - 1) == column.getInt(sample))
            start--;

        return start;
    }

    private int findRunEnd(IntArrayList column, int sample) {

        int end = sample + 1;

        while (end < column.size() && column.getInt(end) == column.getInt(sample))
            end++;

        return end;
    }

    private int findGestureStart(RecordingBodyTrackStruct recordingBodyTrackStruct, int sample) {

        if (recordingBodyTrackStruct.getActions().getInt(sample) == EntityAction.NONE.ordinal())
            return sample;

        int start = sample;

        while (start > 0 && isSameGesture(recordingBodyTrackStruct, start - 1, sample))
            start--;

        return start;
    }

    private int findGestureEnd(RecordingBodyTrackStruct recordingBodyTrackStruct, int sample) {

        int end = sample + 1;

        while (end < recordingBodyTrackStruct.size() && isSameGesture(recordingBodyTrackStruct, end, sample))
            end++;

        return end;
    }

    private boolean isSameGesture(RecordingBodyTrackStruct recordingBodyTrackStruct, int sample, int other) {
        return recordingBodyTrackStruct.getActions().getInt(
                sample) == recordingBodyTrackStruct.getActions().getInt(other)
                && recordingBodyTrackStruct.getSequences().getInt(
                        sample) == recordingBodyTrackStruct.getSequences().getInt(other);
    }

    private RecordingNodeStruct nextNode(ObjectArrayList<RecordingNodeStruct> nodes) {

        RecordingNodeStruct recordingNodeStruct = nodePool.isEmpty()
                ? new RecordingNodeStruct()
                : nodePool.remove(nodePool.size() - 1);

        nodes.add(recordingNodeStruct);

        return recordingNodeStruct;
    }

    // Find \\

    int findNodeAt(
            ObjectArrayList<RecordingNodeStruct> nodes,
            int clipIndex,
            RecordingBodyTrackStruct recordingBodyTrackStruct,
            float time,
            boolean nameRow,
            float tolerance) {

        int found = EngineSetting.INDEX_NOT_FOUND;

        for (int i = 0; i < nodes.size(); i++) {

            RecordingNodeStruct recordingNodeStruct = nodes.get(i);

            if (recordingNodeStruct.getClipIndex() != clipIndex
                    || recordingNodeStruct.getTrack() != recordingBodyTrackStruct)
                continue;

            if (nameRow) {

                if (recordingNodeStruct.getKind() == RecorderNodeKind.GESTURE
                        && time >= recordingNodeStruct.getStart() - tolerance
                        && time <= recordingNodeStruct.getEnd() + tolerance)
                    return i;

                continue;
            }

            if (recordingNodeStruct.getKind() != RecorderNodeKind.MOVEMENT)
                continue;

            if (isOnNotch(recordingNodeStruct, time, tolerance))
                return i;

            if (found == EngineSetting.INDEX_NOT_FOUND && recordingNodeStruct.contains(time))
                found = i;
        }

        return found;
    }

    boolean isOnNotch(RecordingNodeStruct recordingNodeStruct, float time, float tolerance) {
        return recordingNodeStruct.getKind() == RecorderNodeKind.MOVEMENT
                && recordingNodeStruct.isMovable()
                && Math.abs(time - recordingNodeStruct.getStart()) <= tolerance;
    }

    int findNode(
            ObjectArrayList<RecordingNodeStruct> nodes,
            int clipIndex,
            RecordingBodyTrackStruct recordingBodyTrackStruct,
            RecorderNodeKind kind,
            float takeTime) {

        for (int i = 0; i < nodes.size(); i++) {

            RecordingNodeStruct recordingNodeStruct = nodes.get(i);

            if (recordingNodeStruct.getClipIndex() == clipIndex
                    && recordingNodeStruct.getTrack() == recordingBodyTrackStruct
                    && recordingNodeStruct.getKind() == kind && takeTime >= recordingNodeStruct.getTakeStart()
                    && takeTime < recordingNodeStruct.getTakeEnd())
                return i;
        }

        return EngineSetting.INDEX_NOT_FOUND;
    }

    float resolveLanding(
            RecordingNodeStruct recordingNodeStruct,
            RecordingClipInstance recordingClipInstance,
            float time) {
        return recordingClipInstance.toTimelineTime(
                Math.clamp(
                        recordingClipInstance.toChildTime(time), recordingNodeStruct.getEarliestStart(),
                        recordingNodeStruct.getLatestStart()));
    }

    // Movement \\

    void stepState(
            RecordingBodyTrackStruct recordingBodyTrackStruct,
            RecordingNodeStruct recordingNodeStruct,
            int step) {

        recordingBodyTrackStruct.markEdited();
        fill(
                recordingBodyTrackStruct.getStates(), recordingNodeStruct.getFirstSample(),
                recordingNodeStruct.getEndSample(),
                Math.floorMod(recordingNodeStruct.getValue() + step, EntityState.VALUES.length));
    }

    boolean removeMovement(RecordingBodyTrackStruct recordingBodyTrackStruct, RecordingNodeStruct recordingNodeStruct) {

        IntArrayList states = recordingBodyTrackStruct.getStates();
        int replacement = recordingNodeStruct.getPreviousValue() != EngineSetting.INDEX_NOT_FOUND
                ? recordingNodeStruct.getPreviousValue()
                : recordingNodeStruct.getEndSample() < recordingBodyTrackStruct.size()
                        ? states.getInt(recordingNodeStruct.getEndSample())
                        : EngineSetting.INDEX_NOT_FOUND;

        if (replacement == EngineSetting.INDEX_NOT_FOUND)
            return false;

        recordingBodyTrackStruct.markEdited();
        fill(states, recordingNodeStruct.getFirstSample(), recordingNodeStruct.getEndSample(), replacement);

        return true;
    }

    void retimeMovement(
            RecordingBodyTrackStruct recordingBodyTrackStruct,
            RecordingNodeStruct recordingNodeStruct,
            float takeTime) {

        IntArrayList states = recordingBodyTrackStruct.getStates();
        int boundary = findSampleFrom(recordingBodyTrackStruct, takeTime);

        recordingBodyTrackStruct.markEdited();

        if (boundary < recordingNodeStruct.getFirstSample())
            fill(states, boundary, recordingNodeStruct.getFirstSample(), recordingNodeStruct.getValue());
        else
            fill(states, recordingNodeStruct.getFirstSample(), boundary, recordingNodeStruct.getPreviousValue());
    }

    // Gesture \\

    void removeGesture(RecordingBodyTrackStruct recordingBodyTrackStruct, RecordingNodeStruct recordingNodeStruct) {

        recordingBodyTrackStruct.markEdited();
        clearGesture(
                recordingBodyTrackStruct, recordingNodeStruct.getFirstSample(), recordingNodeStruct.getEndSample());
    }

    void moveGesture(
            RecordingBodyTrackStruct recordingBodyTrackStruct,
            RecordingNodeStruct recordingNodeStruct,
            float takeStart) {

        float shift = takeStart - recordingNodeStruct.getTakeStart();
        float takeEnd = recordingNodeStruct.getTakeEnd() + shift;

        recordingBodyTrackStruct.markEdited();
        copyGesture(recordingBodyTrackStruct, recordingNodeStruct.getFirstSample(), recordingNodeStruct.getEndSample());
        clearGesture(
                recordingBodyTrackStruct, recordingNodeStruct.getFirstSample(), recordingNodeStruct.getEndSample());

        for (int sample = findSampleFrom(recordingBodyTrackStruct, takeStart);
                sample < recordingBodyTrackStruct.size() && recordingBodyTrackStruct.getTime(sample) < takeEnd;
                sample++) {

            float sourceTime = recordingBodyTrackStruct.getTime(sample) - shift;
            int source = Math.max(0, RecordingSampleUtility.findSample(gestureTimes, sourceTime));

            recordingBodyTrackStruct.getActions().set(sample, gestureActions.getInt(source));
            recordingBodyTrackStruct.getClips().set(sample, gestureClips.getInt(source));
            recordingBodyTrackStruct.getPhases().set(sample, RecordingSampleUtility.blend(
                    gesturePhases, source, RecordingSampleUtility.resolveBlend(gestureTimes, source, sourceTime)));
            recordingBodyTrackStruct.getSequences().set(sample, gestureSequences.getInt(source));
        }
    }

    private void copyGesture(RecordingBodyTrackStruct recordingBodyTrackStruct, int firstSample, int endSample) {

        gestureTimes.clear();
        gestureActions.clear();
        gestureClips.clear();
        gesturePhases.clear();
        gestureSequences.clear();

        for (int sample = firstSample; sample < endSample; sample++) {
            gestureTimes.add(recordingBodyTrackStruct.getTime(sample));
            gestureActions.add(recordingBodyTrackStruct.getActions().getInt(sample));
            gestureClips.add(recordingBodyTrackStruct.getClips().getInt(sample));
            gesturePhases.add(recordingBodyTrackStruct.getPhases().getFloat(sample));
            gestureSequences.add(recordingBodyTrackStruct.getSequences().getInt(sample));
        }
    }

    private void clearGesture(RecordingBodyTrackStruct recordingBodyTrackStruct, int firstSample, int endSample) {

        fill(recordingBodyTrackStruct.getActions(), firstSample, endSample, EntityAction.NONE.ordinal());
        fill(recordingBodyTrackStruct.getClips(), firstSample, endSample, RecorderSetting.RECORDER_NO_CLIP);

        for (int sample = firstSample; sample < endSample; sample++)
            recordingBodyTrackStruct.getPhases().set(sample, 0f);
    }

    // Utility \\

    private int findSampleFrom(RecordingBodyTrackStruct recordingBodyTrackStruct, float takeTime) {

        int sample = recordingBodyTrackStruct.findSample(takeTime);

        if (sample < 0)
            return 0;

        return recordingBodyTrackStruct.getTime(sample) < takeTime ? sample + 1 : sample;
    }

    private void fill(IntArrayList column, int firstSample, int endSample, int value) {
        for (int sample = firstSample; sample < endSample; sample++)
            column.set(sample, value);
    }
}
