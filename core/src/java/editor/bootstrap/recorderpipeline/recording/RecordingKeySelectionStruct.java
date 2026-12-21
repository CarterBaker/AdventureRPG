package editor.bootstrap.recorderpipeline.recording;

import engine.root.EngineSetting;
import engine.root.StructPackage;
import it.unimi.dsi.fastutil.doubles.DoubleArrayList;
import it.unimi.dsi.fastutil.floats.FloatArrayList;
import it.unimi.dsi.fastutil.ints.IntArrayList;
import it.unimi.dsi.fastutil.objects.ObjectArrayList;

public class RecordingKeySelectionStruct extends StructPackage {

    /*
     * Keys selected across any number of curves, as a dope sheet holds them:
     * each by the track it belongs to, the slot of its curve and its place on
     * that curve, every curve's keys kept together and in order, so moving
     * them all walks each curve from the far end first and deleting walks it
     * from the last key back. Where every key stood is anchored once as a
     * drag or a typed shift begins, so they all move by the same amount from
     * there however far they travel.
     */

    // Keys
    private final ObjectArrayList<RecordingCurveTrackStruct> tracks;
    private final IntArrayList slots;
    private final IntArrayList keys;

    // Anchors
    private final FloatArrayList anchorTimes;
    private final DoubleArrayList anchorValues;

    // Constructor \\

    public RecordingKeySelectionStruct() {

        // Keys
        this.tracks = new ObjectArrayList<>();
        this.slots = new IntArrayList();
        this.keys = new IntArrayList();

        // Anchors
        this.anchorTimes = new FloatArrayList();
        this.anchorValues = new DoubleArrayList();
    }

    // Management \\

    public boolean add(RecordingCurveTrackStruct recordingCurveTrackStruct, int slot, int key) {

        int at = tracks.size();

        for (int i = 0; i < tracks.size(); i++) {

            if (tracks.get(i) != recordingCurveTrackStruct || slots.getInt(i) != slot)
                continue;

            if (keys.getInt(i) == key)
                return false;

            if (keys.getInt(i) > key) {
                at = i;
                break;
            }

            at = i + 1;
        }

        tracks.add(at, recordingCurveTrackStruct);
        slots.add(at, slot);
        keys.add(at, key);

        return true;
    }

    public boolean remove(RecordingCurveTrackStruct recordingCurveTrackStruct, int slot, int key) {

        int index = indexOf(recordingCurveTrackStruct, slot, key);

        if (index == EngineSetting.INDEX_NOT_FOUND)
            return false;

        tracks.remove(index);
        slots.removeInt(index);
        keys.removeInt(index);

        return true;
    }

    public void clear() {

        tracks.clear();
        slots.clear();
        keys.clear();
    }

    public void anchor() {

        anchorTimes.clear();
        anchorValues.clear();

        for (int i = 0; i < keys.size(); i++) {

            RecordingCurveStruct recordingCurveStruct = getCurve(i);

            anchorTimes.add(recordingCurveStruct.getTime(keys.getInt(i)));
            anchorValues.add(recordingCurveStruct.getValue(keys.getInt(i)));
        }
    }

    public void moveAnchored(
            float shift,
            double rise,
            RecordingCurveTrackStruct riseRecordingCurveTrackStruct,
            int riseSlot,
            float earliest,
            float latest) {

        int count = keys.size();

        if (count == 0 || anchorTimes.size() != count)
            return;

        float first = Float.POSITIVE_INFINITY;
        float last = Float.NEGATIVE_INFINITY;

        for (int i = 0; i < count; i++) {
            first = Math.min(first, anchorTimes.getFloat(i));
            last = Math.max(last, anchorTimes.getFloat(i));
        }

        float held = Math.clamp(shift, Math.min(0f, earliest - first), Math.max(0f, latest - last));

        for (int i = 0; i < count; i++) {

            int index = held > 0f ? count - 1 - i : i;
            boolean rising = tracks.get(index) == riseRecordingCurveTrackStruct && slots.getInt(index) == riseSlot;

            getCurve(index).moveKey(keys.getInt(index), anchorTimes.getFloat(index) + held,
                    anchorValues.getDouble(index) + (rising ? rise : 0.0));
        }
    }

    // Accessible \\

    public int indexOf(RecordingCurveTrackStruct recordingCurveTrackStruct, int slot, int key) {

        for (int i = 0; i < tracks.size(); i++)
            if (tracks.get(i) == recordingCurveTrackStruct && slots.getInt(i) == slot && keys.getInt(i) == key)
                return i;

        return EngineSetting.INDEX_NOT_FOUND;
    }

    public boolean contains(RecordingCurveTrackStruct recordingCurveTrackStruct, int slot, int key) {
        return indexOf(recordingCurveTrackStruct, slot, key) != EngineSetting.INDEX_NOT_FOUND;
    }

    public int findFirstOn(RecordingCurveTrackStruct recordingCurveTrackStruct, int slot) {

        for (int i = 0; i < tracks.size(); i++)
            if (tracks.get(i) == recordingCurveTrackStruct && slots.getInt(i) == slot)
                return i;

        return EngineSetting.INDEX_NOT_FOUND;
    }

    public boolean isAt(int index, RecordingCurveTrackStruct recordingCurveTrackStruct, int slot, int key) {
        return index >= 0 && index < keys.size() && tracks.get(index) == recordingCurveTrackStruct
                && slots.getInt(index) == slot && keys.getInt(index) == key;
    }

    public boolean containsAll(RecordingKeySelectionStruct otherRecordingKeySelectionStruct) {

        for (int i = 0; i < otherRecordingKeySelectionStruct.size(); i++)
            if (!contains(
                    otherRecordingKeySelectionStruct.getTrack(i), otherRecordingKeySelectionStruct.getSlot(i),
                    otherRecordingKeySelectionStruct.getKey(i)))
                return false;

        return true;
    }

    public int countOn(RecordingCurveTrackStruct recordingCurveTrackStruct, int slot) {

        int count = 0;

        for (int i = 0; i < tracks.size(); i++)
            if (tracks.get(i) == recordingCurveTrackStruct && slots.getInt(i) == slot)
                count++;

        return count;
    }

    public int findLastOn(RecordingCurveTrackStruct recordingCurveTrackStruct, int slot) {

        int found = EngineSetting.INDEX_NOT_FOUND;

        for (int i = 0; i < tracks.size(); i++)
            if (tracks.get(i) == recordingCurveTrackStruct && slots.getInt(i) == slot)
                found = keys.getInt(i);

        return found;
    }

    public int size() {
        return keys.size();
    }

    public boolean isEmpty() {
        return keys.isEmpty();
    }

    public RecordingCurveTrackStruct getTrack(int index) {
        return tracks.get(index);
    }

    public int getSlot(int index) {
        return slots.getInt(index);
    }

    public int getKey(int index) {
        return keys.getInt(index);
    }

    public RecordingCurveStruct getCurve(int index) {
        return tracks.get(index).getCurve(slots.getInt(index));
    }
}
