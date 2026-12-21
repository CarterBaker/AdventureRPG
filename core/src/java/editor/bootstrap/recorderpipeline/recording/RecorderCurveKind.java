package editor.bootstrap.recorderpipeline.recording;

import editor.bootstrap.recorderpipeline.RecorderSetting;

public enum RecorderCurveKind {

    /*
     * How a curve's values read: a distance in blocks, an angle in degrees
     * that turns round and is played the short way, degrees that never turn
     * round, a plain amount, or the world's clock in milliseconds from its
     * epoch. Each kind knows how near a curve fitted to a take must keep to
     * what was recorded, and the least span of values a graph of it shows.
     */

    DISTANCE(RecorderSetting.RECORDER_CURVE_DISTANCE_TOLERANCE, RecorderSetting.RECORDER_CURVE_DISTANCE_SPAN),
    ANGLE(RecorderSetting.RECORDER_CURVE_ANGLE_TOLERANCE, RecorderSetting.RECORDER_CURVE_ANGLE_SPAN),
    DEGREES(RecorderSetting.RECORDER_CURVE_ANGLE_TOLERANCE, RecorderSetting.RECORDER_CURVE_ANGLE_SPAN),
    SCALAR(RecorderSetting.RECORDER_CURVE_SCALAR_TOLERANCE, RecorderSetting.RECORDER_CURVE_SCALAR_SPAN),
    CLOCK(RecorderSetting.RECORDER_CURVE_CLOCK_TOLERANCE, RecorderSetting.RECORDER_CURVE_CLOCK_SPAN);

    // Internal
    private final double tolerance;
    private final double minimumSpan;

    // Constructor \\

    RecorderCurveKind(double tolerance, double minimumSpan) {

        this.tolerance = tolerance;
        this.minimumSpan = minimumSpan;
    }

    // Accessible \\

    public double getTolerance() {
        return tolerance;
    }

    public double getMinimumSpan() {
        return minimumSpan;
    }

    public boolean isWrapping() {
        return this == ANGLE;
    }
}
