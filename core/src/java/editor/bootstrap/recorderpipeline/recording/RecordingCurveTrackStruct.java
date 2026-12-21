package editor.bootstrap.recorderpipeline.recording;

import engine.root.EngineSetting;
import engine.root.StructPackage;
import it.unimi.dsi.fastutil.floats.FloatArrayList;

public abstract class RecordingCurveTrackStruct extends StructPackage {

    /*
     * Anything in a take whose values a curve can carry: the camera, every
     * character, item and vehicle, the weather and the clock. It names the
     * properties it holds, one slot each, reads what each held at a sample
     * as it was recorded, and keeps a curve for every slot that has been
     * given one, so playback reads that slot from its curve instead of its
     * samples. Positions are read across chunks by RecordingCurveUtility,
     * which knows the world they lie in.
     */

    // Curves
    private RecordingCurveStruct[] curves;

    // Curves \\

    public abstract String getTrackLabel();

    protected abstract RecorderCurveProperty[] getCurveProperties();

    public abstract FloatArrayList getTimes();

    public abstract double readCurveSample(int slot, int sample);

    public int getCurveCount() {
        return getCurveProperties().length;
    }

    public RecorderCurveProperty getCurveProperty(int slot) {
        return getCurveProperties()[slot];
    }

    public int getCurvePart(int slot) {
        return EngineSetting.INDEX_NOT_FOUND;
    }

    public String getCurveLabel(int slot) {
        return getCurveProperty(slot).getLabel();
    }

    public int findCurveSlot(RecorderCurveProperty property, int part) {

        for (int i = 0; i < getCurveCount(); i++)
            if (getCurveProperty(i) == property && getCurvePart(i) == part)
                return i;

        return EngineSetting.INDEX_NOT_FOUND;
    }

    public int findCurveSlot(RecorderCurveProperty property) {
        return findCurveSlot(property, EngineSetting.INDEX_NOT_FOUND);
    }

    public boolean hasCurve(int slot) {
        return curves != null && slot >= 0 && slot < curves.length && curves[slot] != null;
    }

    public RecordingCurveStruct getCurve(int slot) {
        return hasCurve(slot) ? curves[slot] : null;
    }

    public void setCurve(int slot, RecordingCurveStruct recordingCurveStruct) {

        if (curves == null)
            curves = new RecordingCurveStruct[getCurveCount()];

        curves[slot] = recordingCurveStruct;
    }

    public int size() {
        return getTimes().size();
    }

    public boolean isEmpty() {
        return getTimes().isEmpty();
    }

    public boolean isKeyedOnly() {
        return false;
    }
}
