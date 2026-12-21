package editor.bootstrap.recorderpipeline.recordermanager;

import application.bootstrap.musicpipeline.song.SongClipStruct;
import editor.bootstrap.recorderpipeline.RecorderSetting;
import editor.bootstrap.recorderpipeline.recording.RecorderChannel;
import editor.bootstrap.recorderpipeline.recording.RecorderClipEdge;
import editor.bootstrap.recorderpipeline.recording.RecordingClipInstance;
import editor.bootstrap.recorderpipeline.recording.RecordingInstance;
import editor.bootstrap.recorderpipeline.recording.RecordingSourceKind;
import editor.bootstrap.recorderpipeline.recording.RecordingTakeStruct;
import engine.root.BranchPackage;
import engine.root.EngineSetting;
import it.unimi.dsi.fastutil.objects.ObjectArrayList;

class RecordingTimelineBranch extends BranchPackage {

    /*
     * Lays clips on a recording's timeline and edits them. A clip asked onto a
     * lane where it would cover another lands on the nearest clear lane above,
     * then below, and only when every lane is taken on the one asked for; a
     * take, a nested recording, a song or a notes clip is laid the same way. A
     * take just recorded lands above every clip it was recorded over, so it
     * plays over them. Cutting a clip in two at a moment lays a copy of it
     * where it lies and trims the clip's end and the copy's start to the
     * moment, trimming moves one end of a clip to a moment, and stamping lays
     * a copy of it at a moment; a cut being placed snaps as a drag does and
     * keeps inside its clip. A clip's edges are found near a press, a dragged
     * edge reaches no further than its source or the clips beside it on its
     * lane, and what is dragged snaps to the nearest edge of the timeline —
     * its start, the playhead or another clip's end — within a tolerance, and
     * on music's timeline, a media file showing no picture, to the nearest
     * beat of its grid whenever no edge lies nearer.
     * Nothing here marks the recording changed; RecorderManager does, once,
     * for each edit it makes through here.
     */

    // Lanes \\

    int resolveLane(
            RecordingInstance recordingInstance,
            float start,
            float end,
            int lane,
            RecordingClipInstance ignoredRecordingClipInstance) {

        int laneCount = recordingInstance.getLaneCount();
        int asked = Math.clamp(lane, 0, laneCount - 1);

        for (int distance = 0; distance < laneCount; distance++) {

            if (asked + distance < laneCount
                    && isClear(recordingInstance, start, end, asked + distance, ignoredRecordingClipInstance))
                return asked + distance;

            if (asked - distance >= 0
                    && isClear(recordingInstance, start, end, asked - distance, ignoredRecordingClipInstance))
                return asked - distance;
        }

        return asked;
    }

    int resolveTopLane(RecordingInstance recordingInstance, float start, float end) {

        ObjectArrayList<RecordingClipInstance> clips = recordingInstance.getClips();
        int lane = 0;

        for (int i = 0; i < clips.size(); i++)
            if (clips.get(i).overlaps(start, end))
                lane = Math.max(lane, clips.get(i).getLane() + 1);

        return resolveLane(recordingInstance, start, end, lane, null);
    }

    private boolean isClear(
            RecordingInstance recordingInstance,
            float start,
            float end,
            int lane,
            RecordingClipInstance ignoredRecordingClipInstance) {

        ObjectArrayList<RecordingClipInstance> clips = recordingInstance.getClips();

        for (int i = 0; i < clips.size(); i++) {

            RecordingClipInstance recordingClipInstance = clips.get(i);

            if (recordingClipInstance != ignoredRecordingClipInstance && recordingClipInstance.getLane() == lane
                    && recordingClipInstance.overlaps(start, end))
                return false;
        }

        return true;
    }

    // Place \\

    int placeTake(RecordingInstance recordingInstance, RecordingTakeStruct recordingTakeStruct, float start, int lane) {
        return placeClip(
                recordingInstance,
                createTakeClip(
                        recordingTakeStruct, 0f, recordingTakeStruct.getDuration(), lane, Math.max(0f, start),
                        recordingTakeStruct.getChannelMask()));
    }

    int placeRecordedTake(RecordingInstance recordingInstance, RecordingTakeStruct recordingTakeStruct, float start) {
        return recordingInstance.addClip(
                createTakeClip(
                        recordingTakeStruct, 0f, recordingTakeStruct.getDuration(),
                        resolveTopLane(recordingInstance, start, start + recordingTakeStruct.getDuration()), start,
                        recordingTakeStruct.getChannelMask()));
    }

    int placeClip(RecordingInstance recordingInstance, RecordingClipInstance recordingClipInstance) {

        recordingClipInstance.setStart(Math.max(0f, recordingClipInstance.getStart()));
        recordingInstance.addClip(recordingClipInstance);
        recordingClipInstance.setLane(
                resolveLane(
                        recordingInstance, recordingClipInstance.getStart(), recordingClipInstance.getEnd(),
                        recordingClipInstance.getLane(), recordingClipInstance));

        return recordingInstance.getClips().size() - 1;
    }

    // Clips \\

    RecordingClipInstance createTakeClip(
            RecordingTakeStruct recordingTakeStruct,
            float inPoint,
            float outPoint,
            int lane,
            float start,
            int channelMask) {
        return createClip(RecordingSourceKind.TAKE, recordingTakeStruct, recordingTakeStruct.getName(), null, inPoint,
                outPoint, lane, start, channelMask);
    }

    RecordingClipInstance createRecordingClip(
            String recordingName,
            float inPoint,
            float outPoint,
            int lane,
            float start,
            int channelMask) {
        return createClip(RecordingSourceKind.RECORDING, null, recordingName, null, inPoint, outPoint, lane, start,
                channelMask);
    }

    RecordingClipInstance createSongClip(String songName, float inPoint, float outPoint, int lane, float start) {
        return createClip(RecordingSourceKind.SONG, null, songName, null, inPoint, outPoint, lane, start,
                RecorderChannel.SOUND.getBit());
    }

    RecordingClipInstance createNotesClip(
            SongClipStruct notesSongClipStruct,
            float inPoint,
            float outPoint,
            int lane,
            float start) {
        return createClip(RecordingSourceKind.NOTES, null, notesSongClipStruct.getInstrumentName(),
                notesSongClipStruct, inPoint, outPoint, lane, start, RecorderChannel.SOUND.getBit());
    }

    private RecordingClipInstance createClip(
            RecordingSourceKind sourceKind,
            RecordingTakeStruct recordingTakeStruct,
            String sourceName,
            SongClipStruct songClipStruct,
            float inPoint,
            float outPoint,
            int lane,
            float start,
            int channelMask) {

        RecordingClipInstance recordingClipInstance = create(RecordingClipInstance.class);

        recordingClipInstance.constructor(
                sourceKind, recordingTakeStruct, sourceName, songClipStruct, inPoint, outPoint,
                lane, start, channelMask);

        return recordingClipInstance;
    }

    // Edges \\

    int findStartEdge(RecordingInstance recordingInstance, float time, int lane, float tolerance) {

        ObjectArrayList<RecordingClipInstance> clips = recordingInstance.getClips();
        int found = EngineSetting.INDEX_NOT_FOUND;
        float nearest = Float.MAX_VALUE;

        for (int i = 0; i < clips.size(); i++) {

            RecordingClipInstance recordingClipInstance = clips.get(i);
            float distance = recordingClipInstance.getStart() - time;

            if (recordingClipInstance.getLane() == lane && distance <= tolerance
                    && -distance <= resolveEdgeZone(recordingClipInstance, tolerance) && Math.abs(distance) < nearest) {
                found = i;
                nearest = Math.abs(distance);
            }
        }

        return found;
    }

    int findEndEdge(RecordingInstance recordingInstance, float time, int lane, float tolerance) {

        ObjectArrayList<RecordingClipInstance> clips = recordingInstance.getClips();
        int found = EngineSetting.INDEX_NOT_FOUND;
        float nearest = Float.MAX_VALUE;

        for (int i = 0; i < clips.size(); i++) {

            RecordingClipInstance recordingClipInstance = clips.get(i);
            float distance = time - recordingClipInstance.getEnd();

            if (recordingClipInstance.getLane() == lane && distance <= tolerance
                    && -distance <= resolveEdgeZone(recordingClipInstance, tolerance) && Math.abs(distance) < nearest) {
                found = i;
                nearest = Math.abs(distance);
            }
        }

        return found;
    }

    private float resolveEdgeZone(RecordingClipInstance recordingClipInstance, float tolerance) {
        return Math.min(tolerance, recordingClipInstance.getLength() * RecorderSetting.RECORDER_EDGE_GRAB_SHARE);
    }

    // Snap \\

    float snapTime(
            RecordingInstance recordingInstance,
            float time,
            float playhead,
            float tolerance,
            RecordingClipInstance ignoredRecordingClipInstance) {

        float snapped = time;
        float nearest = tolerance;

        if (!recordingInstance.hasPicture() && tolerance > 0f) {
            snapped = recordingInstance.snapToGrid(time, recordingInstance.getBeatTicks());
            nearest = Math.abs(snapped - time);
        }

        if (Math.abs(time) <= nearest) {
            snapped = 0f;
            nearest = Math.abs(time);
        }

        if (Math.abs(playhead - time) <= nearest) {
            snapped = playhead;
            nearest = Math.abs(playhead - time);
        }

        ObjectArrayList<RecordingClipInstance> clips = recordingInstance.getClips();

        for (int i = 0; i < clips.size(); i++) {

            RecordingClipInstance recordingClipInstance = clips.get(i);

            if (recordingClipInstance == ignoredRecordingClipInstance)
                continue;

            if (Math.abs(recordingClipInstance.getStart() - time) <= nearest) {
                snapped = recordingClipInstance.getStart();
                nearest = Math.abs(recordingClipInstance.getStart() - time);
            }

            if (Math.abs(recordingClipInstance.getEnd() - time) <= nearest) {
                snapped = recordingClipInstance.getEnd();
                nearest = Math.abs(recordingClipInstance.getEnd() - time);
            }
        }

        return snapped;
    }

    float snapSpan(
            RecordingInstance recordingInstance,
            float start,
            float length,
            float playhead,
            float tolerance,
            RecordingClipInstance ignoredRecordingClipInstance) {

        float startShift =
                snapTime(recordingInstance, start, playhead, tolerance, ignoredRecordingClipInstance) - start;
        float endShift =
                snapTime(recordingInstance, start + length, playhead, tolerance, ignoredRecordingClipInstance)
                        - (start + length);

        if (startShift == 0f)
            return start + endShift;

        if (endShift == 0f || Math.abs(startShift) <= Math.abs(endShift))
            return start + startShift;

        return start + endShift;
    }

    // Trim \\

    float resolveTrimStart(
            RecordingInstance recordingInstance,
            RecordingClipInstance recordingClipInstance,
            float time) {

        ObjectArrayList<RecordingClipInstance> clips = recordingInstance.getClips();
        float earliest = Math.max(0f, recordingClipInstance.toTimelineTime(0f));

        for (int i = 0; i < clips.size(); i++) {

            RecordingClipInstance otherRecordingClipInstance = clips.get(i);

            if (otherRecordingClipInstance != recordingClipInstance
                    && otherRecordingClipInstance.getLane() == recordingClipInstance.getLane()
                    && otherRecordingClipInstance.getStart() < recordingClipInstance.getStart())
                earliest = Math.max(earliest, otherRecordingClipInstance.getEnd());
        }

        earliest = Math.min(earliest, recordingClipInstance.getStart());

        return Math.clamp(
                time, earliest,
                Math.max(earliest, recordingClipInstance.getEnd() - RecorderSetting.RECORDER_MIN_TAKE_SECONDS));
    }

    float resolveTrimEnd(RecordingInstance recordingInstance, RecordingClipInstance recordingClipInstance, float time) {

        ObjectArrayList<RecordingClipInstance> clips = recordingInstance.getClips();
        float latest = recordingClipInstance.toTimelineTime(recordingClipInstance.resolveSourceDuration());

        for (int i = 0; i < clips.size(); i++) {

            RecordingClipInstance otherRecordingClipInstance = clips.get(i);

            if (otherRecordingClipInstance != recordingClipInstance
                    && otherRecordingClipInstance.getLane() == recordingClipInstance.getLane()
                    && otherRecordingClipInstance.getStart() > recordingClipInstance.getStart())
                latest = Math.min(latest, otherRecordingClipInstance.getStart());
        }

        latest = Math.max(latest, recordingClipInstance.getEnd());

        return Math.clamp(
                time, Math.min(latest, recordingClipInstance.getStart() + RecorderSetting.RECORDER_MIN_TAKE_SECONDS),
                latest);
    }

    void trimStartTo(RecordingClipInstance recordingClipInstance, float time) {

        recordingClipInstance.setInPoint(recordingClipInstance.toChildTime(time));
        recordingClipInstance.setStart(time);
    }

    void trimEndTo(RecordingClipInstance recordingClipInstance, float time) {
        recordingClipInstance.setOutPoint(recordingClipInstance.toChildTime(time));
    }

    // Edit \\

    void moveClip(
            RecordingInstance recordingInstance,
            RecordingClipInstance recordingClipInstance,
            float start,
            int lane) {

        float clampedStart = Math.max(0f, start);

        recordingClipInstance.setLane(
                resolveLane(
                        recordingInstance, clampedStart, clampedStart + recordingClipInstance.getLength(), lane,
                        recordingClipInstance));
        recordingClipInstance.setStart(clampedStart);
    }

    int splitClip(RecordingInstance recordingInstance, RecordingClipInstance recordingClipInstance, float time) {

        if (!isInside(recordingClipInstance, time))
            return EngineSetting.INDEX_NOT_FOUND;

        RecordingClipInstance secondRecordingClipInstance =
                recordingClipInstance.copyTo(recordingClipInstance.getLane(), recordingClipInstance.getStart());

        trimEndTo(recordingClipInstance, time);
        trimStartTo(secondRecordingClipInstance, time);
        recordingClipInstance.clearTransition(RecorderClipEdge.END);
        secondRecordingClipInstance.clearTransition(RecorderClipEdge.START);

        return recordingInstance.addClip(secondRecordingClipInstance);
    }

    float resolveCut(
            RecordingInstance recordingInstance,
            RecordingClipInstance recordingClipInstance,
            float time,
            float playhead,
            float tolerance) {

        float snapped = snapTime(recordingInstance, time, playhead, tolerance, recordingClipInstance);
        float earliest = recordingClipInstance.getStart() + RecorderSetting.RECORDER_MIN_TAKE_SECONDS;
        float latest = recordingClipInstance.getEnd() - RecorderSetting.RECORDER_MIN_TAKE_SECONDS;

        return earliest <= latest ? Math.clamp(snapped, earliest, latest) : snapped;
    }

    boolean trimStart(RecordingClipInstance recordingClipInstance, float time) {

        if (!isInside(recordingClipInstance, time))
            return false;

        trimStartTo(recordingClipInstance, time);

        return true;
    }

    boolean trimEnd(RecordingClipInstance recordingClipInstance, float time) {

        if (!isInside(recordingClipInstance, time))
            return false;

        trimEndTo(recordingClipInstance, time);

        return true;
    }

    int stampClip(RecordingInstance recordingInstance, RecordingClipInstance recordingClipInstance, float time) {

        float start = Math.max(0f, time);
        int lane = resolveLane(
                recordingInstance, start, start + recordingClipInstance.getLength(),
                recordingClipInstance.getLane(), null);

        return recordingInstance.addClip(recordingClipInstance.copyTo(lane, start));
    }

    private boolean isInside(RecordingClipInstance recordingClipInstance, float time) {
        return time >= recordingClipInstance.getStart() + RecorderSetting.RECORDER_MIN_TAKE_SECONDS
                && time <= recordingClipInstance.getEnd() - RecorderSetting.RECORDER_MIN_TAKE_SECONDS;
    }
}
