package editor.bootstrap.recorderpipeline.recordermanager;

import application.bootstrap.menupipeline.element.ElementInstance;
import editor.bootstrap.recorderpipeline.RecorderSetting;
import editor.bootstrap.recorderpipeline.recording.RecorderDragKind;
import editor.bootstrap.recorderpipeline.recording.RecorderMarkPoolStruct;
import editor.bootstrap.recorderpipeline.recording.RecorderPlayheadStruct;
import editor.bootstrap.recorderpipeline.recording.RecordingClipInstance;
import editor.bootstrap.recorderpipeline.recording.RecordingCurveStruct;
import editor.bootstrap.recorderpipeline.recording.RecordingCurveTrackStruct;
import editor.bootstrap.recorderpipeline.recording.RecordingDragStruct;
import editor.bootstrap.recorderpipeline.recording.RecordingKeySelectionStruct;
import editor.bootstrap.recorderpipeline.recording.RecordingViewStruct;
import engine.root.EngineSetting;
import engine.root.SystemPackage;
import engine.util.mathematics.curves.CurveKeyMode;

public class RecorderKeyGraphSystem extends SystemPackage {

    /*
     * Fills the Keys Graph tab: the curve shown from the Keys tab drawn
     * across the stretch of the timeline in view, between the least and
     * greatest values framed, with its keys — every one of them among the
     * keys selected on any curve marked — the
     * handles of the key shown and the box a selection is being drawn with,
     * from marks made once and placed again, so a mark that has not moved is
     * left alone. Its title names the curve, and the line beneath it the
     * value at the playhead, how many keys the curve holds and the key shown
     * with its moment, value and mode. Everything is drawn again when the
     * recorder's revision, its keys or its view move or the graph is resized;
     * keys or a handle being dragged move only the marks that changed and the
     * key's line, and the playhead follows every frame.
     */

    // Internal
    private RecorderManager recorderManager;
    private RecorderRowSystem recorderRowSystem;

    // Menus
    private ElementInstance elementInstance;
    private ElementInstance graphDetailElementInstance;
    private ElementInstance keyGraphElementInstance;
    private ElementInstance graphTopElementInstance;
    private ElementInstance graphBottomElementInstance;
    private RecorderPlayheadStruct recorderPlayheadStruct;

    // Marks
    private RecorderMarkPoolStruct recorderMarkPoolStruct;
    private RecorderMarkPoolStruct handleLinePoolRecorderMarkPoolStruct;
    private RecorderMarkPoolStruct keyPoolRecorderMarkPoolStruct;
    private RecorderMarkPoolStruct selectedKeyPoolRecorderMarkPoolStruct;
    private RecorderMarkPoolStruct handlePoolRecorderMarkPoolStruct;
    private RecorderMarkPoolStruct boxPoolRecorderMarkPoolStruct;
    private RecorderMarkPoolStruct[] pools;

    // State
    private int shownRevision;
    private int shownKeysRevision;
    private int shownViewRevision;
    private int shownCurveRevision;
    private float shownViewStart;
    private float shownViewSpan;
    private float shownGraphWidth;
    private float shownGraphHeight;
    private float refreshElapsed;

    // Internal \\

    @Override
    protected void create() {

        // State
        this.shownRevision = EngineSetting.INDEX_NOT_FOUND;
    }

    @Override
    protected void get() {

        this.recorderManager = get(RecorderManager.class);
        this.recorderRowSystem = get(RecorderRowSystem.class);
    }

    @Override
    protected void awake() {

        this.elementInstance = recorderRowSystem.requireEntryPoint(RecorderSetting.ENTRY_GRAPH_TITLE);
        this.graphDetailElementInstance = recorderRowSystem.requireEntryPoint(RecorderSetting.ENTRY_GRAPH_DETAIL);
        this.keyGraphElementInstance = recorderRowSystem.requireEntryPoint(RecorderSetting.RECORDER_ENTRY_KEY_GRAPH);
        this.graphTopElementInstance = recorderRowSystem.requireEntryPoint(RecorderSetting.ENTRY_GRAPH_TOP);
        this.graphBottomElementInstance = recorderRowSystem.requireEntryPoint(RecorderSetting.ENTRY_GRAPH_BOTTOM);
        this.recorderPlayheadStruct = new RecorderPlayheadStruct(
                recorderRowSystem.requireEntryPoint(RecorderSetting.ENTRY_GRAPH_PLAYHEAD));

        ElementInstance elementInstance = recorderRowSystem.requireEntryPoint(RecorderSetting.ENTRY_GRAPH_MARKS);
        ElementInstance graphLinesElementInstance =
                recorderRowSystem.requireChild(elementInstance, RecorderSetting.ELEMENT_GRAPH_LINES);
        ElementInstance graphPointsElementInstance =
                recorderRowSystem.requireChild(elementInstance, RecorderSetting.ELEMENT_GRAPH_POINTS);

        this.recorderMarkPoolStruct =
                new RecorderMarkPoolStruct(RecorderSetting.TEMPLATE_GRAPH_SEGMENT, graphLinesElementInstance);
        this.handleLinePoolRecorderMarkPoolStruct =
                new RecorderMarkPoolStruct(RecorderSetting.TEMPLATE_GRAPH_HANDLE_LINE, graphLinesElementInstance);
        this.keyPoolRecorderMarkPoolStruct =
                new RecorderMarkPoolStruct(RecorderSetting.TEMPLATE_GRAPH_KEY, graphPointsElementInstance);
        this.selectedKeyPoolRecorderMarkPoolStruct =
                new RecorderMarkPoolStruct(RecorderSetting.TEMPLATE_GRAPH_KEY_SELECTED, graphPointsElementInstance);
        this.handlePoolRecorderMarkPoolStruct =
                new RecorderMarkPoolStruct(RecorderSetting.TEMPLATE_GRAPH_HANDLE, graphPointsElementInstance);
        this.boxPoolRecorderMarkPoolStruct =
                new RecorderMarkPoolStruct(RecorderSetting.TEMPLATE_GRAPH_BOX, graphPointsElementInstance);
        this.pools = new RecorderMarkPoolStruct[] {
                recorderMarkPoolStruct, handleLinePoolRecorderMarkPoolStruct, keyPoolRecorderMarkPoolStruct,
                        selectedKeyPoolRecorderMarkPoolStruct, handlePoolRecorderMarkPoolStruct,
                        boxPoolRecorderMarkPoolStruct };
    }

    // Update \\

    @Override
    protected void update() {

        if (isStale())
            refreshGraph();
        else if (recorderManager.getCurveRevision() != shownCurveRevision)
            refreshCurve();

        this.refreshElapsed += internal.getDeltaTime();

        if (refreshElapsed >= RecorderSetting.REFRESH_SECONDS) {
            this.refreshElapsed = 0f;
            refreshDetail();
        }

        recorderRowSystem.placePlayhead(recorderPlayheadStruct);
    }

    private boolean isStale() {

        RecordingViewStruct recordingViewStruct = recorderManager.getView();

        return recorderManager.getRevision() != shownRevision
                || recorderManager.getKeysRevision() != shownKeysRevision
                || recorderManager.getViewRevision() != shownViewRevision
                || recordingViewStruct.getStart() != shownViewStart
                || recordingViewStruct.getSpan() != shownViewSpan
                || keyGraphElementInstance.getComputedW() != shownGraphWidth
                || keyGraphElementInstance.getComputedH() != shownGraphHeight;
    }

    // Refresh \\

    private void refreshGraph() {

        RecordingViewStruct recordingViewStruct = recorderManager.getView();

        this.shownRevision = recorderManager.getRevision();
        this.shownKeysRevision = recorderManager.getKeysRevision();
        this.shownViewRevision = recorderManager.getViewRevision();
        this.shownCurveRevision = recorderManager.getCurveRevision();
        this.shownViewStart = recordingViewStruct.getStart();
        this.shownViewSpan = recordingViewStruct.getSpan();
        this.shownGraphWidth = keyGraphElementInstance.getComputedW();
        this.shownGraphHeight = keyGraphElementInstance.getComputedH();
        recorderPlayheadStruct.forget();

        RecordingClipInstance recordingClipInstance = recorderManager.getKeyClip();

        refreshTitle();
        refreshLabels(recordingClipInstance);
        placeMarks(recordingClipInstance);
        refreshDetail();
    }

    private void refreshCurve() {

        this.shownCurveRevision = recorderManager.getCurveRevision();
        placeMarks(recorderManager.getKeyClip());
        refreshDetail();
    }

    private void refreshTitle() {

        RecordingCurveTrackStruct recordingCurveTrackStruct = recorderManager.getSelectedTrack();
        int slot = recorderManager.getSelectedSlot();

        elementInstance.setFontText(recordingCurveTrackStruct != null && slot >= 0
                ? String.format(
                RecorderSetting.FORMAT_CURVE_HEADER, recordingCurveTrackStruct.getTrackLabel(),
                recordingCurveTrackStruct.getCurveLabel(slot))
                : RecorderSetting.TEXT_GRAPH_TITLE);
    }

    private void refreshLabels(RecordingClipInstance recordingClipInstance) {

        RecordingCurveStruct recordingCurveStruct = recorderManager.getSelectedCurve();

        if (recordingClipInstance == null || recordingCurveStruct == null) {
            graphTopElementInstance.setFontText(RecorderSetting.TEXT_GRAPH_EMPTY);
            graphBottomElementInstance.setFontText(RecorderSetting.TEXT_EMPTY);
            return;
        }

        graphTopElementInstance.setFontText(recorderManager.formatValue(
                recordingCurveStruct.getProperty().getKind(), recorderManager.getGraphMaximum()));
        graphBottomElementInstance.setFontText(recorderManager.formatValue(
                recordingCurveStruct.getProperty().getKind(), recorderManager.getGraphMinimum()));
    }

    private void refreshDetail() {

        RecordingClipInstance recordingClipInstance = recorderManager.getKeyClip();
        RecordingCurveStruct recordingCurveStruct = recorderManager.getSelectedCurve();

        if (recordingClipInstance == null || recordingCurveStruct == null) {
            graphDetailElementInstance.setFontText(recorderManager.getSelectedTrack() != null
                    ? RecorderSetting.TEXT_CURVE_UNLAID
                    : RecorderSetting.TEXT_EMPTY);
            return;
        }

        String now = recorderManager.formatValue(
                recordingCurveStruct.getProperty().getKind(),
                recordingCurveStruct.evaluate(recordingClipInstance.toChildTime(recorderManager.getPlayhead())));
        int key = recorderManager.getSelectedKey();

        if (key < 0 || key >= recordingCurveStruct.size()) {
            graphDetailElementInstance.setFontText(
                    String.format(RecorderSetting.FORMAT_GRAPH_NOW, now, recordingCurveStruct.size()));
            return;
        }

        graphDetailElementInstance.setFontText(String.format(RecorderSetting.FORMAT_GRAPH_KEY,
                now,
                recordingCurveStruct.size(),
                recorderRowSystem.formatTime(recordingClipInstance.toTimelineTime(recordingCurveStruct.getTime(key))),
                recorderManager.formatValue(
                recordingCurveStruct.getProperty().getKind(), recordingCurveStruct.getValue(key)),
                RecorderSetting.RECORDER_KEY_MODE_LABELS[recordingCurveStruct.getMode(key).ordinal()]));
    }

    // Marks \\

    private void placeMarks(RecordingClipInstance recordingClipInstance) {

        for (int i = 0; i < pools.length; i++)
            pools[i].begin();

        RecordingCurveStruct recordingCurveStruct = recorderManager.getSelectedCurve();
        float width = keyGraphElementInstance.getComputedW();
        float height = keyGraphElementInstance.getComputedH();

        if (recordingClipInstance != null && recordingCurveStruct != null && width > 0f && height > 0f) {
            placeCurve(recordingClipInstance, recordingCurveStruct, width, height);
            placeBox(width, height);
        }

        for (int i = 0; i < pools.length; i++)
            recorderRowSystem.setAsideUnused(pools[i]);
    }

    private void placeCurve(
            RecordingClipInstance recordingClipInstance,
            RecordingCurveStruct recordingCurveStruct,
            float width,
            float height) {

        placeCurveLine(recordingClipInstance, recordingCurveStruct, width, height);

        RecordingKeySelectionStruct recordingKeySelectionStruct = recorderManager.getKeySelection();
        RecordingCurveTrackStruct recordingCurveTrackStruct = recorderManager.getSelectedTrack();
        int slot = recorderManager.getSelectedSlot();
        int shownKey = recorderManager.getSelectedKey();
        int selectedEntry = recordingKeySelectionStruct.findFirstOn(recordingCurveTrackStruct, slot);
        float lastX = Float.NEGATIVE_INFINITY;

        for (int i = 0; i < recordingCurveStruct.size(); i++) {

            boolean selected = recordingKeySelectionStruct.isAt(selectedEntry, recordingCurveTrackStruct, slot, i);

            if (selected)
                selectedEntry++;

            float time = recordingClipInstance.toTimelineTime(recordingCurveStruct.getTime(i));

            if (!recorderManager.getView().contains(time))
                continue;

            float x = toGraphX(time, width);
            float y = toGraphY(recordingCurveStruct.getValue(i), height);

            if (!selected && x - lastX < RecorderSetting.GRAPH_KEY_SPACING_PIXELS)
                continue;

            lastX = x;

            if (i == shownKey && recordingCurveStruct.getMode(i) != CurveKeyMode.CONSTANT) {

                if (i > 0)
                    placeHandle(
                    x, y,
                    toGraphX(
                    recordingClipInstance.toTimelineTime(
                    recordingCurveStruct.getTime(i) + recordingCurveStruct.getInTime(i)), width),
                            toGraphY(recordingCurveStruct.getValue(i) + recordingCurveStruct.getInValue(i), height));

                if (i < recordingCurveStruct.size() - 1)
                    placeHandle(
                    x, y,
                    toGraphX(
                    recordingClipInstance.toTimelineTime(
                    recordingCurveStruct.getTime(i) + recordingCurveStruct.getOutTime(i)), width),
                            toGraphY(recordingCurveStruct.getValue(i) + recordingCurveStruct.getOutValue(i), height));
            }

            recorderRowSystem.placePoint(
                    selected ? selectedKeyPoolRecorderMarkPoolStruct : keyPoolRecorderMarkPoolStruct, x, y);
        }
    }

    private void placeBox(float width, float height) {

        RecordingDragStruct recordingDragStruct = recorderManager.getDrag();

        if (!recordingDragStruct.getKind().isBox() || !recordingDragStruct.isMoved())
            return;

        boolean valued = recordingDragStruct.getKind() == RecorderDragKind.GRAPH_BOX;
        float left = Math.clamp(toGraphX(recordingDragStruct.getPressTime(), width), 0f, width);
        float right = Math.clamp(toGraphX(recordingDragStruct.getReachTime(), width), 0f, width);
        float bottom = valued ? Math.clamp(toGraphY(recordingDragStruct.getPressValue(), height), 0f, height) : 0f;
        float top = valued ? Math.clamp(toGraphY(recordingDragStruct.getReachValue(), height), 0f, height) : height;

        recorderRowSystem.placeBox(boxPoolRecorderMarkPoolStruct, left, bottom, right, top);
    }

    private void placeCurveLine(
            RecordingClipInstance recordingClipInstance,
            RecordingCurveStruct recordingCurveStruct,
            float width,
            float height) {

        if (recordingCurveStruct.isEmpty())
            return;

        RecordingViewStruct recordingViewStruct = recorderManager.getView();
        float reachStart = recordingClipInstance.toTimelineTime(Math.min(0f, recordingCurveStruct.getTime(0)));
        float reachEnd =
                recordingClipInstance.toTimelineTime(
                Math.max(
                recordingClipInstance.getTake().getDuration(),
                recordingCurveStruct.getTime(recordingCurveStruct.size() - 1)));
        float from = Math.max(recordingViewStruct.getStart(), reachStart);
        float to = Math.min(recordingViewStruct.getEnd(), reachEnd);

        if (to <= from)
            return;

        int segments = Math.max(1, (int) Math.ceil(
                (to - from) / recordingViewStruct.getSpan() * width / RecorderSetting.GRAPH_SEGMENT_PIXELS));
        float lastX = toGraphX(from, width);
        float lastY = toGraphY(recordingCurveStruct.evaluate(recordingClipInstance.toChildTime(from)), height);

        for (int i = 1; i <= segments; i++) {

            float time = from + (to - from) * i / segments;
            float x = toGraphX(time, width);
            float y = toGraphY(recordingCurveStruct.evaluate(recordingClipInstance.toChildTime(time)), height);

            recorderRowSystem.placeLine(recorderMarkPoolStruct, lastX, lastY, x, y, RecorderSetting.GRAPH_LINE_PIXELS);
            lastX = x;
            lastY = y;
        }
    }

    private void placeHandle(float keyX, float keyY, float handleX, float handleY) {

        recorderRowSystem.placeLine(
                handleLinePoolRecorderMarkPoolStruct, keyX, keyY, handleX, handleY,
                RecorderSetting.GRAPH_HANDLE_LINE_PIXELS);
        recorderRowSystem.placePoint(handlePoolRecorderMarkPoolStruct, handleX, handleY);
    }

    // Utility \\

    private float toGraphX(float time, float width) {
        return recorderManager.getView().toFraction(time) * width;
    }

    private float toGraphY(double value, float height) {

        double minimum = recorderManager.getGraphMinimum();

        return (float) ((value - minimum) / (recorderManager.getGraphMaximum() - minimum) * height);
    }
}
