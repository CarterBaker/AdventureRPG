package editor.bootstrap.recorderpipeline.recording;

import editor.bootstrap.recorderpipeline.RecorderSetting;
import editor.bootstrap.recorderpipeline.util.RecordingSampleUtility;
import it.unimi.dsi.fastutil.doubles.DoubleArrayList;
import it.unimi.dsi.fastutil.floats.FloatArrayList;

public class RecordingWeatherTrackStruct extends RecordingCurveTrackStruct {

    /*
     * The weather through a take, sample by sample: the day the weather ran on,
     * which every storm follows from, how far the wind had carried the clouds
     * over the world, in blocks along each axis, and how far on the wind's
     * gusts had run. Together with the season the clock gives, these are all
     * the weather is, so playing them back puts every storm, cloud and gust
     * where it was. The day and the drift are kept to the full double the
     * world reads them at, since they run on for as long as the world does.
     * Both drifts and the gusts can each be carried on a curve.
     */

    // Samples
    private final FloatArrayList times;
    private final DoubleArrayList days;
    private final DoubleArrayList flowsX;
    private final DoubleArrayList flowsZ;
    private final FloatArrayList gustTimes;

    // Constructor \\

    public RecordingWeatherTrackStruct() {

        // Samples
        this.times = new FloatArrayList();
        this.days = new DoubleArrayList();
        this.flowsX = new DoubleArrayList();
        this.flowsZ = new DoubleArrayList();
        this.gustTimes = new FloatArrayList();
    }

    // Management \\

    public void addSample(float time, double day, double flowX, double flowZ, float gustTime) {

        times.add(time);
        days.add(day);
        flowsX.add(flowX);
        flowsZ.add(flowZ);
        gustTimes.add(gustTime);
    }

    public int findSample(float time) {
        return Math.max(0, RecordingSampleUtility.findSample(times, time));
    }

    public float resolveBlend(int sample, float time) {
        return RecordingSampleUtility.resolveBlend(times, sample, time);
    }

    // Curves \\

    @Override
    public String getTrackLabel() {
        return RecorderSetting.RECORDER_TRACK_LABEL_WEATHER;
    }

    @Override
    protected RecorderCurveProperty[] getCurveProperties() {
        return RecorderSetting.RECORDER_CURVE_PROPERTIES_WEATHER;
    }

    @Override
    public double readCurveSample(int slot, int sample) {
        return switch (getCurveProperty(slot)) {
            case DRIFT_X -> flowsX.getDouble(sample);
            case DRIFT_Z -> flowsZ.getDouble(sample);
            case GUST -> gustTimes.getFloat(sample);
            default -> throwException("The weather holds no " + getCurveProperty(slot).getLabel() + ".");
        };
    }

    // Accessible \\

    @Override
    public FloatArrayList getTimes() {
        return times;
    }

    public DoubleArrayList getDays() {
        return days;
    }

    public DoubleArrayList getFlowsX() {
        return flowsX;
    }

    public DoubleArrayList getFlowsZ() {
        return flowsZ;
    }

    public FloatArrayList getGustTimes() {
        return gustTimes;
    }
}
