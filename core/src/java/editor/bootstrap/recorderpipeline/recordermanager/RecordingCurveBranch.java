package editor.bootstrap.recorderpipeline.recordermanager;

import application.bootstrap.worldpipeline.world.WorldHandle;
import editor.bootstrap.recorderpipeline.RecorderSetting;
import editor.bootstrap.recorderpipeline.recording.RecorderCurveKind;
import editor.bootstrap.recorderpipeline.recording.RecordingCurveStruct;
import editor.bootstrap.recorderpipeline.recording.RecordingCurveTrackStruct;
import editor.bootstrap.recorderpipeline.util.RecordingCurveUtility;
import engine.root.BranchPackage;
import engine.root.EngineSetting;
import engine.util.mathematics.curves.CurveKeyMode;
import engine.util.mathematics.curves.CurveUtility;
import it.unimi.dsi.fastutil.doubles.DoubleArrayList;
import it.unimi.dsi.fastutil.floats.FloatArrayList;
import it.unimi.dsi.fastutil.ints.IntArrayList;

class RecordingCurveBranch extends BranchPackage {

    /*
     * Lays curves on a take's tracks from what they recorded, with as few
     * keys as keep each curve within its kind's tolerance. A track's samples
     * are read every so often, an angle unwound so it never jumps a whole
     * turn. A curve begins as a key at the first sample and one at the last;
     * each pass lays the keys chosen so far with aligned handles whose slopes
     * follow the samples best — one least-squares solve across the whole
     * curve, so every key bends smoothly through — then makes a key of the
     * sample furthest out in every span that strays past the tolerance and
     * further than either span beside it, until no span strays or the curve
     * holds as many keys as one of its length may. It also frames a curve for
     * a graph: the least and greatest value it reaches across a stretch of
     * the take, keys and handles included.
     */

    // Scratch
    private FloatArrayList fitTimes;
    private DoubleArrayList fitValues;
    private IntArrayList keySamples;
    private DoubleArrayList spanErrors;
    private IntArrayList spanWorst;
    private DoubleArrayList diagonals;
    private DoubleArrayList uppers;
    private DoubleArrayList targets;
    private DoubleArrayList slopes;

    // Internal \\

    @Override
    protected void create() {

        // Scratch
        this.fitTimes = new FloatArrayList();
        this.fitValues = new DoubleArrayList();
        this.keySamples = new IntArrayList();
        this.spanErrors = new DoubleArrayList();
        this.spanWorst = new IntArrayList();
        this.diagonals = new DoubleArrayList();
        this.uppers = new DoubleArrayList();
        this.targets = new DoubleArrayList();
        this.slopes = new DoubleArrayList();
    }

    // Fit \\

    boolean ensureCurve(RecordingCurveTrackStruct recordingCurveTrackStruct, int slot, WorldHandle worldHandle) {

        if (recordingCurveTrackStruct.hasCurve(slot))
            return true;

        if (recordingCurveTrackStruct.isEmpty())
            return false;

        recordingCurveTrackStruct.setCurve(slot, fitCurve(recordingCurveTrackStruct, slot, worldHandle));

        return true;
    }

    void refitCurve(RecordingCurveTrackStruct recordingCurveTrackStruct, int slot, WorldHandle worldHandle) {
        if (!recordingCurveTrackStruct.isEmpty())
            recordingCurveTrackStruct.setCurve(slot, fitCurve(recordingCurveTrackStruct, slot, worldHandle));
    }

    private RecordingCurveStruct fitCurve(
            RecordingCurveTrackStruct recordingCurveTrackStruct,
            int slot,
            WorldHandle worldHandle) {

        RecorderCurveKind kind = recordingCurveTrackStruct.getCurveProperty(slot).getKind();
        RecordingCurveStruct recordingCurveStruct = new RecordingCurveStruct(
                recordingCurveTrackStruct.getCurveProperty(slot), recordingCurveTrackStruct.getCurvePart(slot));

        readSamples(recordingCurveTrackStruct, slot, worldHandle, kind.isWrapping());

        int last = fitTimes.size() - 1;
        int keyLimit = Math.max(RecorderSetting.RECORDER_CURVE_MAX_KEYS, (int) Math.ceil(
                (fitTimes.getFloat(last) - fitTimes.getFloat(0)) * RecorderSetting.RECORDER_CURVE_MAX_KEYS_PER_SECOND));

        keySamples.clear();
        keySamples.add(0);

        if (last > 0)
            keySamples.add(last);

        do {
            layKeys(recordingCurveStruct);
            measureSpans(recordingCurveStruct);
        } while (splitSpans(kind.getTolerance(), keyLimit));

        return recordingCurveStruct;
    }

    private void layKeys(RecordingCurveStruct recordingCurveStruct) {

        int count = keySamples.size();

        solveSlopes();
        recordingCurveStruct.clear();

        for (int i = 0; i < count; i++) {

            float time = fitTimes.getFloat(keySamples.getInt(i));
            float before = i > 0 ? time - fitTimes.getFloat(keySamples.getInt(i - 1)) : 0f;
            float after = i < count - 1 ? fitTimes.getFloat(keySamples.getInt(i + 1)) - time : 0f;
            double slope = slopes.getDouble(i);

            recordingCurveStruct.appendKey(time, fitValues.getDouble(keySamples.getInt(i)), CurveKeyMode.ALIGNED,
                    CurveUtility.toHandleOffset(-before), CurveUtility.toHandleOffset(-slope * before),
                    CurveUtility.toHandleOffset(after), CurveUtility.toHandleOffset(slope * after));
        }

        recordingCurveStruct.resolveHandles();
    }

    private void solveSlopes() {

        int count = keySamples.size();

        diagonals.clear();
        uppers.clear();
        targets.clear();
        slopes.clear();

        for (int i = 0; i < count; i++) {
            diagonals.add(0.0);
            uppers.add(0.0);
            targets.add(0.0);
            slopes.add(0.0);
        }

        if (count < RecorderSetting.RECORDER_CURVE_FIT_MIN_KEYS)
            return;

        for (int span = 0; span < count - 1; span++)
            accumulateSpan(span);

        for (int i = 0; i < count; i++) {

            int from = keySamples.getInt(Math.max(0, i - 1));
            int to = keySamples.getInt(Math.min(count - 1, i + 1));
            double reach = fitTimes.getFloat(to) - fitTimes.getFloat(from);
            double steadiness = RecorderSetting.RECORDER_CURVE_FIT_STEADINESS * reach * reach;

            diagonals.set(i, diagonals.getDouble(i) + steadiness);
            targets.set(i, targets.getDouble(i)
                    + steadiness * (fitValues.getDouble(to) - fitValues.getDouble(from)) / reach);
        }

        for (int i = 1; i < count; i++) {

            double factor = uppers.getDouble(i - 1) / diagonals.getDouble(i - 1);

            diagonals.set(i, diagonals.getDouble(i) - factor * uppers.getDouble(i - 1));
            targets.set(i, targets.getDouble(i) - factor * targets.getDouble(i - 1));
        }

        int last = count - 1;

        slopes.set(last, targets.getDouble(last) / diagonals.getDouble(last));

        for (int i = last - 1; i >= 0; i--)
            slopes.set(i, (targets.getDouble(i) - uppers.getDouble(i) * slopes.getDouble(i + 1))
                    / diagonals.getDouble(i));
    }

    private void accumulateSpan(int span) {

        int from = keySamples.getInt(span);
        int to = keySamples.getInt(span + 1);
        float startTime = fitTimes.getFloat(from);
        double length = fitTimes.getFloat(to) - startTime;
        double startValue = fitValues.getDouble(from);
        double endValue = fitValues.getDouble(to);

        for (int sample = from + 1; sample < to; sample++) {

            double share = (fitTimes.getFloat(sample) - startTime) / length;
            double startPull = length * CurveUtility.hermiteStartTangentWeight(share);
            double endPull = length * CurveUtility.hermiteEndTangentWeight(share);
            double rest = fitValues.getDouble(sample)
                    - CurveUtility.hermiteStartWeight(share) * startValue
                    - CurveUtility.hermiteEndWeight(share) * endValue;

            diagonals.set(span, diagonals.getDouble(span) + startPull * startPull);
            uppers.set(span, uppers.getDouble(span) + startPull * endPull);
            diagonals.set(span + 1, diagonals.getDouble(span + 1) + endPull * endPull);
            targets.set(span, targets.getDouble(span) + startPull * rest);
            targets.set(span + 1, targets.getDouble(span + 1) + endPull * rest);
        }
    }

    private void measureSpans(RecordingCurveStruct recordingCurveStruct) {

        spanErrors.clear();
        spanWorst.clear();

        for (int span = 0; span < keySamples.size() - 1; span++) {
            spanErrors.add(0.0);
            spanWorst.add(EngineSetting.INDEX_NOT_FOUND);
            measureSpan(recordingCurveStruct, span);
        }
    }

    private boolean splitSpans(double tolerance, int keyLimit) {

        boolean split = false;
        int spans = spanErrors.size();

        for (int span = spans - 1; span >= 0 && keySamples.size() < keyLimit; span--) {

            double error = spanErrors.getDouble(span);

            if (spanWorst.getInt(span) == EngineSetting.INDEX_NOT_FOUND || error <= tolerance
                    || span > 0 && spanErrors.getDouble(span - 1) > error
                    || span < spans - 1 && spanErrors.getDouble(span + 1) > error)
                continue;

            keySamples.add(span + 1, spanWorst.getInt(span));
            split = true;
        }

        return split;
    }

    private void readSamples(
            RecordingCurveTrackStruct recordingCurveTrackStruct,
            int slot,
            WorldHandle worldHandle,
            boolean wrapping) {

        FloatArrayList times = recordingCurveTrackStruct.getTimes();
        float lastTime = Float.NEGATIVE_INFINITY;

        fitTimes.clear();
        fitValues.clear();

        for (int sample = 0; sample < times.size(); sample++) {

            float time = times.getFloat(sample);

            if (sample != times.size() - 1 && time - lastTime < RecorderSetting.RECORDER_CURVE_FIT_INTERVAL)
                continue;

            double value = RecordingCurveUtility.readSample(recordingCurveTrackStruct, slot, sample, worldHandle);

            if (wrapping && !fitValues.isEmpty()) {
                double previous = fitValues.getDouble(fitValues.size() - 1);

                value = previous + RecordingCurveUtility.wrapDegrees(value - previous);
            }

            fitTimes.add(time);
            fitValues.add(value);
            lastTime = time;
        }
    }

    private void measureSpan(RecordingCurveStruct recordingCurveStruct, int span) {

        double worstError = 0.0;
        int worst = EngineSetting.INDEX_NOT_FOUND;

        for (int sample = keySamples.getInt(span) + 1; sample < keySamples.getInt(span + 1); sample++) {

            double error =
                    Math.abs(recordingCurveStruct.evaluate(fitTimes.getFloat(sample)) - fitValues.getDouble(sample));

            if (error > worstError) {
                worstError = error;
                worst = sample;
            }
        }

        spanErrors.set(span, worstError);
        spanWorst.set(span, worst);
    }

    // Frame \\

    double resolveMinimum(RecordingCurveStruct recordingCurveStruct, float from, float to) {
        return resolveExtreme(recordingCurveStruct, from, to, false);
    }

    double resolveMaximum(RecordingCurveStruct recordingCurveStruct, float from, float to) {
        return resolveExtreme(recordingCurveStruct, from, to, true);
    }

    private double resolveExtreme(RecordingCurveStruct recordingCurveStruct, float from, float to, boolean greatest) {

        double extreme = recordingCurveStruct.evaluate(from);

        for (int i = 1; i <= RecorderSetting.RECORDER_GRAPH_FRAME_SAMPLES; i++)
            extreme = pick(
                    extreme,
                    recordingCurveStruct.evaluate(
                            from + (to - from) * i / RecorderSetting.RECORDER_GRAPH_FRAME_SAMPLES),
                    greatest);

        for (int i = 0; i < recordingCurveStruct.size(); i++) {

            if (recordingCurveStruct.getTime(i) < from || recordingCurveStruct.getTime(i) > to)
                continue;

            extreme = pick(extreme, recordingCurveStruct.getValue(i), greatest);
            extreme = pick(extreme, recordingCurveStruct.getValue(i) + recordingCurveStruct.getInValue(i), greatest);
            extreme = pick(extreme, recordingCurveStruct.getValue(i) + recordingCurveStruct.getOutValue(i), greatest);
        }

        return extreme;
    }

    private double pick(double extreme, double value, boolean greatest) {
        return greatest ? Math.max(extreme, value) : Math.min(extreme, value);
    }
}
