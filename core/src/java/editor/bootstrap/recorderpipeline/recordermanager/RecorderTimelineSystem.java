package editor.bootstrap.recorderpipeline.recordermanager;

import application.bootstrap.menupipeline.element.DimensionValueStruct;
import application.bootstrap.menupipeline.element.DimensionVector2Struct;
import application.bootstrap.menupipeline.element.ElementInstance;
import application.bootstrap.menupipeline.menu.MenuInstance;
import application.bootstrap.menupipeline.menumanager.MenuManager;
import application.bootstrap.musicpipeline.MusicSetting;
import application.bootstrap.musicpipeline.song.SongTempoStruct;
import editor.bootstrap.recorderpipeline.RecorderSetting;
import editor.bootstrap.recorderpipeline.recording.RecorderChannel;
import editor.bootstrap.recorderpipeline.recording.RecorderClipEdge;
import editor.bootstrap.recorderpipeline.recording.RecorderDragKind;
import editor.bootstrap.recorderpipeline.recording.RecorderNodeKind;
import editor.bootstrap.recorderpipeline.recording.RecordingClipInstance;
import editor.bootstrap.recorderpipeline.recording.RecordingDragStruct;
import editor.bootstrap.recorderpipeline.recording.RecordingExportStruct;
import editor.bootstrap.recorderpipeline.recording.RecordingInstance;
import editor.bootstrap.recorderpipeline.recording.RecordingNodeStruct;
import editor.bootstrap.recorderpipeline.recording.RecordingViewStruct;
import engine.root.EngineSetting;
import engine.root.SystemPackage;
import it.unimi.dsi.fastutil.objects.ObjectArrayList;

public class RecorderTimelineSystem extends SystemPackage {

    /*
     * Shows the Timeline tab: when the recorder's revision moves it redraws the status line, the title naming the
     * recording open and the ones it was opened inside, and the stretch of the timeline in view — its ruler's ticks,
     * its export range, and its clips on their lanes, highest on top, each with what the player does along it — the
     * movement it is in along its lower row and every gesture of its hands along its upper row — and a mark across
     * each transition laid on it, named after the transition; every clip selected is drawn selected, a clip that is
     * only heard — a sound laid from the sound library, a song, a notes clip — is drawn in a shade of its own, and
     * each is named after its source, a nested recording's name in the form its kind gives it. The transport, the
     * Keys and the Keys Graph are their own tabs beside it, and the media files themselves are listed in the Palette
     * tab. Only what lies in view is drawn, cut at the view's edges, and the view's zooming and scrolling redraws
     * the timeline alone. Both playheads follow the playhead every frame from positions built once, hidden while it
     * is out of view, and what is being dragged shows where it would land — a span on the lane it would really take,
     * or a line at the moment an edge, a cut, a node or a transition's far side would move to, or at the clip edge a
     * transition would be laid on — from positions built the first time each is needed, so neither playback nor a
     * drag allocates; the Cut tool shows the same line where it would cut under the pointer. A timeline still
     * growing under a take and a resized timeline refresh a few times a second. It shows the lanes the media file
     * shows, a few at first and one more each time the highest takes a clip, scrolled to the first when a file opens
     * and by the wheel over their names, each with its strip beside it — its number and name, the lane selected
     * marked, ts ... renaming it — and its ruler counts bars and beats while the file is music, seconds once it
     * shows a picture.
     */

    // Internal
    private MenuManager menuManager;
    private RecorderManager recorderManager;
    private RecorderRowSystem recorderRowSystem;

    // Menus
    private MenuInstance menuInstance;
    private ElementInstance elementInstance;
    private ElementInstance titleLabelElementInstance;
    private ElementInstance playheadElementInstance;
    private ElementInstance lanePlayheadElementInstance;
    private ElementInstance rangeStartMarkerElementInstance;
    private ElementInstance rangeEndMarkerElementInstance;
    private ElementInstance dragGhostElementInstance;
    private ElementInstance viewLabelElementInstance;
    private ElementInstance timelineTrackElementInstance;
    private ElementInstance clipLanesElementInstance;
    private ElementInstance mixerRowsElementInstance;
    private ElementInstance laneScrollElementInstance;
    private ElementInstance laneBodyElementInstance;

    // Layout
    private DimensionVector2Struct[] rowPositions;
    private String[] laneKeys;
    private StringBuilder stringBuilder;
    private int shownLaneCount;
    private RecordingInstance shownRecordingInstance;

    // Timeline
    private DimensionVector2Struct[] timelinePositions;
    private DimensionVector2Struct[][] lanePositions;
    private DimensionVector2Struct[] barSizes;
    private DimensionVector2Struct dimensionVector2Struct;
    private DimensionVector2Struct playheadSizeDimensionVector2Struct;
    private DimensionVector2Struct lanePlayheadSizeDimensionVector2Struct;
    private DimensionVector2Struct hiddenSizeDimensionVector2Struct;
    private int shownPlayheadStep;
    private boolean playheadShown;

    // View
    private float shownViewStart;
    private float shownViewSpan;
    private float shownLanesWidth;
    private int shownViewRevision;

    // Ghost
    private DimensionVector2Struct ghostSizeDimensionVector2Struct;
    private DimensionVector2Struct edgeGhostSizeDimensionVector2Struct;
    private float ghostLength;
    private float ghostSpan;
    private int ghostStep;
    private int ghostLane;
    private boolean ghostShown;

    // State
    private int shownRevision;
    private float refreshElapsed;

    // Internal \\

    @Override
    protected void create() {

        // Timeline
        this.timelinePositions = new DimensionVector2Struct[RecorderSetting.TIMELINE_STEPS + 1];

        for (int i = 0; i < timelinePositions.length; i++)
            timelinePositions[i] = new DimensionVector2Struct(
                    DimensionValueStruct.ofPercent(toPercent(i)),
                    DimensionValueStruct.ofAbsolute(0f));

        this.lanePositions = new DimensionVector2Struct[MusicSetting.SONG_LANE_COUNT]
                [RecorderSetting.TIMELINE_STEPS + EngineSetting.RADIUS_SIDES * RecorderSetting.GHOST_OVERHANG_STEPS
                + 1];
        this.barSizes = new DimensionVector2Struct[RecorderSetting.TIMELINE_STEPS + 1];
        this.dimensionVector2Struct = new DimensionVector2Struct(
                DimensionValueStruct.ofAbsolute(RecorderSetting.RANGE_MARKER_WIDTH_PIXELS),
                DimensionValueStruct.ofAbsolute(RecorderSetting.RANGE_MARKER_HEIGHT_PIXELS));
        this.playheadSizeDimensionVector2Struct = new DimensionVector2Struct(
                DimensionValueStruct.ofAbsolute(RecorderSetting.PLAYHEAD_WIDTH_PIXELS),
                DimensionValueStruct.ofAbsolute(RecorderSetting.PLAYHEAD_HEIGHT_PIXELS));
        this.lanePlayheadSizeDimensionVector2Struct = new DimensionVector2Struct(
                DimensionValueStruct.ofAbsolute(RecorderSetting.PLAYHEAD_WIDTH_PIXELS),
                DimensionValueStruct.ofPercent(RecorderSetting.TIMELINE_PERCENT));
        this.hiddenSizeDimensionVector2Struct = new DimensionVector2Struct(
                DimensionValueStruct.ofAbsolute(0f),
                DimensionValueStruct.ofAbsolute(0f));
        this.shownPlayheadStep = EngineSetting.INDEX_NOT_FOUND;
        this.playheadShown = true;

        // View
        this.shownViewRevision = EngineSetting.INDEX_NOT_FOUND;

        // Layout
        this.rowPositions = new DimensionVector2Struct[MusicSetting.SONG_LANE_COUNT];
        this.laneKeys = new String[MusicSetting.SONG_LANE_COUNT];

        for (int i = 0; i < rowPositions.length; i++) {
            rowPositions[i] = new DimensionVector2Struct(
                    DimensionValueStruct.ofAbsolute(0f),
                    DimensionValueStruct.ofAbsolute(-i * RecorderSetting.RECORDER_LANE_PIXELS));
            laneKeys[i] = Integer.toString(i);
        }

        this.stringBuilder = new StringBuilder();
        this.shownLaneCount = EngineSetting.INDEX_NOT_FOUND;

        // Ghost
        this.edgeGhostSizeDimensionVector2Struct = new DimensionVector2Struct(
                DimensionValueStruct.ofAbsolute(RecorderSetting.EDGE_GHOST_WIDTH_PIXELS),
                DimensionValueStruct.ofAbsolute(RecorderSetting.CLIP_BAR_PIXELS));
        this.ghostLength = RecorderSetting.RECORDER_TIME_UNSET;
        this.ghostStep = EngineSetting.INDEX_NOT_FOUND;

        // State
        this.shownRevision = EngineSetting.INDEX_NOT_FOUND;
    }

    @Override
    protected void get() {

        this.menuManager = get(MenuManager.class);
        this.recorderManager = get(RecorderManager.class);
        this.recorderRowSystem = get(RecorderRowSystem.class);
    }

    @Override
    protected void awake() {

        this.menuInstance = recorderRowSystem.getMenu();
        this.elementInstance = recorderRowSystem.requireEntryPoint(RecorderSetting.ENTRY_STATUS);
        this.titleLabelElementInstance = recorderRowSystem.requireEntryPoint(RecorderSetting.ENTRY_TIMELINE_TITLE);
        this.playheadElementInstance = recorderRowSystem.requireEntryPoint(RecorderSetting.ENTRY_PLAYHEAD);
        this.lanePlayheadElementInstance = recorderRowSystem.requireEntryPoint(RecorderSetting.ENTRY_LANE_PLAYHEAD);
        this.rangeStartMarkerElementInstance = recorderRowSystem.requireEntryPoint(RecorderSetting.ENTRY_RANGE_START);
        this.rangeEndMarkerElementInstance = recorderRowSystem.requireEntryPoint(RecorderSetting.ENTRY_RANGE_END);
        this.dragGhostElementInstance = recorderRowSystem.requireEntryPoint(RecorderSetting.ENTRY_DRAG_GHOST);
        this.viewLabelElementInstance = recorderRowSystem.requireEntryPoint(RecorderSetting.ENTRY_VIEW);
        this.timelineTrackElementInstance = recorderRowSystem.requireEntryPoint(RecorderSetting.ENTRY_TIMELINE_TRACK);
        this.mixerRowsElementInstance = recorderRowSystem.requireEntryPoint(RecorderSetting.ENTRY_MIXER_ROWS);
        this.clipLanesElementInstance = recorderRowSystem.requireEntryPoint(RecorderSetting.ENTRY_LANE_AREA);
        this.laneScrollElementInstance = recorderRowSystem.requireEntryPoint(RecorderSetting.ENTRY_LANE_SCROLL);
        this.laneBodyElementInstance = recorderRowSystem.requireEntryPoint(RecorderSetting.ENTRY_LANE_BODY);

        recorderRowSystem.requireEntryPoint(RecorderSetting.ENTRY_LANE_STRIPES);

        recorderRowSystem.requireEntryPoint(RecorderSetting.RECORDER_ENTRY_RULER);
        recorderRowSystem.requireEntryPoint(RecorderSetting.RECORDER_ENTRY_CLIP_LANES);

        applyLayout();
    }

    private void applyLayout() {

        float mixer = RecorderSetting.MIXER_PIXELS;

        timelineTrackElementInstance.setPositionOverride(new DimensionVector2Struct(
                DimensionValueStruct.ofAbsolute(RecorderSetting.TIMELINE_INSET_PIXELS + mixer),
                DimensionValueStruct.ofAbsolute(RecorderSetting.TRACK_TOP_PIXELS)));
        timelineTrackElementInstance.setSizeOverride(new DimensionVector2Struct(
                DimensionValueStruct.ofPercentWithOffset(RecorderSetting.TIMELINE_PERCENT,
                        -EngineSetting.RADIUS_SIDES * RecorderSetting.TIMELINE_INSET_PIXELS - mixer),
                DimensionValueStruct.ofAbsolute(RecorderSetting.TRACK_HEIGHT_PIXELS)));
        clipLanesElementInstance.setPositionOverride(new DimensionVector2Struct(
                DimensionValueStruct.ofAbsolute(mixer), DimensionValueStruct.ofAbsolute(0f)));
        applyLaneCount(RecorderSetting.RECORDER_SHOWN_LANES);
    }

    private void applyLaneCount(int laneCount) {

        if (laneCount == shownLaneCount)
            return;

        float mixer = RecorderSetting.MIXER_PIXELS;
        float height = laneCount * RecorderSetting.RECORDER_LANE_PIXELS;

        this.shownLaneCount = laneCount;
        clipLanesElementInstance.setSizeOverride(new DimensionVector2Struct(
                DimensionValueStruct.ofPercentWithOffset(RecorderSetting.TIMELINE_PERCENT, -mixer),
                DimensionValueStruct.ofAbsolute(height)));
        laneBodyElementInstance.setSizeOverride(new DimensionVector2Struct(
                DimensionValueStruct.ofPercent(RecorderSetting.TIMELINE_PERCENT),
                DimensionValueStruct.ofAbsolute(height)));
        mixerRowsElementInstance.setSizeOverride(new DimensionVector2Struct(
                DimensionValueStruct.ofAbsolute(mixer - RecorderSetting.MIXER_GAP_PIXELS),
                DimensionValueStruct.ofAbsolute(height)));
    }

    // Update \\

    @Override
    protected void update() {

        if (recorderManager.getRevision() != shownRevision) {
            this.shownRevision = recorderManager.getRevision();
            refreshAll();
        } else if (recorderManager.getViewRevision() != shownViewRevision)
            refreshTimeline();

        this.refreshElapsed += internal.getDeltaTime();

        if (refreshElapsed >= RecorderSetting.REFRESH_SECONDS) {
            this.refreshElapsed = 0f;

            if (isTimelineStale())
                refreshTimeline();
        }

        movePlayhead();
        moveGhost();
        showFirstLanes();
    }

    private void showFirstLanes() {

        if (recorderManager.getRecording() == shownRecordingInstance
                || recorderManager.getLaneCount() != shownLaneCount
                || laneScrollElementInstance.getContentH() != shownLaneCount * RecorderSetting.RECORDER_LANE_PIXELS)
            return;

        this.shownRecordingInstance = recorderManager.getRecording();
        laneScrollElementInstance.setScrollY(laneScrollElementInstance.getMaxScrollY());
    }

    private void refreshAll() {

        refreshStatus();
        refreshTitle();
        refreshTimeline();
    }

    // Status \\

    private void refreshStatus() {
        elementInstance.setFontText(recorderManager.getStatusText());
    }

    private void refreshTitle() {
        titleLabelElementInstance.setFontText(recorderManager.hasRecording()
                ? String.format(RecorderSetting.FORMAT_TIMELINE_TITLE, recorderRowSystem.describeOpen())
                : RecorderSetting.TEXT_TIMELINE_TITLE);
    }

    // Timeline \\

    private boolean isTimelineStale() {

        RecordingViewStruct recordingViewStruct = recorderManager.getView();

        return recordingViewStruct.getStart() != shownViewStart
                || recordingViewStruct.getSpan() != shownViewSpan
                || resolveLanesWidth() != shownLanesWidth;
    }

    private void refreshTimeline() {

        menuManager.ejectAll(menuInstance, RecorderSetting.RECORDER_ENTRY_CLIP_LANES);
        menuManager.ejectAll(menuInstance, RecorderSetting.RECORDER_ENTRY_RULER);
        menuManager.ejectAll(menuInstance, RecorderSetting.ENTRY_LANE_STRIPES);
        menuManager.ejectAll(menuInstance, RecorderSetting.ENTRY_MIXER_ROWS);

        RecordingInstance recordingInstance = recorderManager.getRecording();

        applyLaneCount(recorderManager.getLaneCount());
        injectLaneStripes();

        RecordingViewStruct recordingViewStruct = recorderManager.getView();
        float lanesWidth = resolveLanesWidth();

        this.shownViewStart = recordingViewStruct.getStart();
        this.shownViewSpan = recordingViewStruct.getSpan();
        this.shownLanesWidth = lanesWidth;
        this.shownViewRevision = recorderManager.getViewRevision();
        this.shownPlayheadStep = EngineSetting.INDEX_NOT_FOUND;
        this.ghostStep = EngineSetting.INDEX_NOT_FOUND;

        viewLabelElementInstance.setFontText(recordingViewStruct.isFitted()
                ? RecorderSetting.TEXT_VIEW_FIT
                : String.format(
                        RecorderSetting.FORMAT_VIEW,
                        recorderRowSystem.formatTime(recordingViewStruct.getStart()),
                        recorderRowSystem.formatTime(recordingViewStruct.getEnd())));

        if (recordingInstance != null && !recordingInstance.hasPicture())
            injectBeatTicks(recordingInstance, recordingViewStruct, lanesWidth);
        else
            injectRulerTicks(recordingViewStruct, lanesWidth);

        if (recordingInstance == null) {
            rangeStartMarkerElementInstance.setSizeOverride(hiddenSizeDimensionVector2Struct);
            rangeEndMarkerElementInstance.setSizeOverride(hiddenSizeDimensionVector2Struct);
            return;
        }

        ObjectArrayList<RecordingClipInstance> clips = recordingInstance.getClips();

        injectMixerRows(recordingInstance);

        for (int i = 0; i < clips.size(); i++)
            injectClipBar(clips.get(i), i, recordingViewStruct);

        ObjectArrayList<RecordingNodeStruct> nodes = recorderManager.getNodes();

        for (int i = 0; i < nodes.size(); i++)
            injectNode(nodes.get(i), i, recordingInstance, recordingViewStruct, lanesWidth);

        for (int i = 0; i < clips.size(); i++)
            injectTransitionMarks(clips.get(i), recordingViewStruct);

        RecordingExportStruct recordingExportStruct = recordingInstance.getExportStruct();

        placeRangeMarker(
                rangeStartMarkerElementInstance, recordingExportStruct.hasRangeStart(),
                recordingExportStruct.getRangeStart());
        placeRangeMarker(
                rangeEndMarkerElementInstance, recordingExportStruct.hasRangeEnd(),
                recordingExportStruct.getRangeEnd());
    }

    // Layout \\

    private void injectLaneStripes() {
        for (int row = 0; row < shownLaneCount; row++) {

            DimensionVector2Struct dimensionVector2Struct = rowPositions[row];

            String template = row % RecorderSetting.LANE_STRIPE_PERIOD == 0
                    ? RecorderSetting.TEMPLATE_LANE_STRIPE
                    : RecorderSetting.TEMPLATE_LANE_STRIPE_ALTERNATE;

            menuManager.inject(menuInstance, RecorderSetting.ENTRY_LANE_STRIPES, template,
                    injected -> injected.setPositionOverride(dimensionVector2Struct));
        }
    }

    private void injectMixerRows(RecordingInstance recordingInstance) {
        for (int lane = shownLaneCount - 1; lane >= 0; lane--) {

            DimensionVector2Struct dimensionVector2Struct = rowPositions[shownLaneCount - 1 - lane];
            String laneKey = laneKeys[lane];
            ElementInstance elementInstance = menuManager.inject(menuInstance, RecorderSetting.ENTRY_MIXER_ROWS,
                    lane == recorderManager.getSelectedLane()
                            ? RecorderSetting.TEMPLATE_MIXER_ROW_SELECTED
                            : RecorderSetting.TEMPLATE_MIXER_ROW,
                    injected -> {
                        injected.setPositionOverride(dimensionVector2Struct);
                        injected.setActionArgOverride(laneKey);
                    });

            elementInstance.findChildById(RecorderSetting.ELEMENT_MIXER_RENAME).setActionArgOverride(laneKey);
            elementInstance.findChildById(RecorderSetting.ELEMENT_MIXER_NAME).setFontText(
                    describeLane(recordingInstance, lane));
        }
    }

    private String describeLane(RecordingInstance recordingInstance, int lane) {

        String name = recordingInstance.getLane(lane).getName();

        stringBuilder.setLength(0);
        stringBuilder.append(lane + 1);

        if (!name.isEmpty())
            stringBuilder.append(RecorderSetting.TEXT_MIXER_SEPARATOR).append(name);

        return stringBuilder.toString();
    }

    private void injectBeatTicks(
            RecordingInstance recordingInstance,
            RecordingViewStruct recordingViewStruct,
            float lanesWidth) {

        SongTempoStruct songTempoStruct = recordingInstance.getTempo();
        int interval = resolveBeatInterval(recordingInstance, recordingViewStruct, lanesWidth);
        int barTicks = recordingInstance.getBarTicks();
        int beatTicks = recordingInstance.getBeatTicks();
        long first = (long) Math.ceil(songTempoStruct.toTicks(recordingViewStruct.getStart()) / interval);

        for (long tick =
                first * interval; songTempoStruct.toSeconds(tick) <= recordingViewStruct.getEnd(); tick += interval) {

            DimensionVector2Struct dimensionVector2Struct =
                    timelinePositions[toViewStep((float) songTempoStruct.toSeconds(tick))];
            ElementInstance elementInstance = menuManager.inject(
                    menuInstance,
                    RecorderSetting.RECORDER_ENTRY_RULER,
                    RecorderSetting.TEMPLATE_RULER_TICK,
                    injected -> injected.setPositionOverride(dimensionVector2Struct));
            long bar = tick / barTicks + 1;
            long beat = tick % barTicks / beatTicks + 1;

            elementInstance.findChildById(RecorderSetting.ELEMENT_RULER_LABEL).setFontText(tick % barTicks == 0
                    ? Long.toString(bar)
                    : String.format(RecorderSetting.FORMAT_BAR_BEAT, bar, beat));
        }
    }

    private int resolveBeatInterval(
            RecordingInstance recordingInstance,
            RecordingViewStruct recordingViewStruct,
            float lanesWidth) {

        SongTempoStruct songTempoStruct = recordingInstance.getTempo();
        double ticksPerSecond =
                songTempoStruct.toTicks(recordingViewStruct.getStart() + 1f)
                - songTempoStruct.toTicks(recordingViewStruct.getStart());
        double wanted = (lanesWidth > 0f
                ? recordingViewStruct.getSpan() * RecorderSetting.RULER_MIN_TICK_PIXELS / lanesWidth
                : recordingViewStruct.getSpan() / RecorderSetting.RULER_FALLBACK_TICKS) * ticksPerSecond;
        int interval = recordingInstance.getBeatTicks();

        while (interval < wanted && interval * RecorderSetting.RULER_INTERVAL_GROWTH <= recordingInstance.getBarTicks())
            interval *= RecorderSetting.RULER_INTERVAL_GROWTH;

        if (interval < wanted)
            interval = recordingInstance.getBarTicks();

        while (interval < wanted)
            interval *= RecorderSetting.RULER_INTERVAL_GROWTH;

        return interval;
    }

    // Ruler \\

    private void injectRulerTicks(RecordingViewStruct recordingViewStruct, float lanesWidth) {

        float interval = resolveRulerInterval(recordingViewStruct.getSpan(), lanesWidth);

        for (int i =
                (int) Math.ceil(recordingViewStruct.getStart() / interval); i
                * interval <= recordingViewStruct.getEnd(); i++) {

            float time = i * interval;
            DimensionVector2Struct dimensionVector2Struct = timelinePositions[toViewStep(time)];
            ElementInstance elementInstance = menuManager.inject(
                    menuInstance,
                    RecorderSetting.RECORDER_ENTRY_RULER,
                    RecorderSetting.TEMPLATE_RULER_TICK,
                    injected -> injected.setPositionOverride(dimensionVector2Struct));

            elementInstance.findChildById(RecorderSetting.ELEMENT_RULER_LABEL).setFontText(
                    recorderRowSystem.formatTime(time));
        }
    }

    private float resolveRulerInterval(float span, float lanesWidth) {

        float[] intervals = RecorderSetting.RULER_INTERVAL_SECONDS;
        float wanted = lanesWidth > 0f
                ? span * RecorderSetting.RULER_MIN_TICK_PIXELS / lanesWidth
                : span / RecorderSetting.RULER_FALLBACK_TICKS;

        for (int i = 0; i < intervals.length; i++)
            if (intervals[i] >= wanted)
                return intervals[i];

        float longest = intervals[intervals.length - 1];

        return (float) Math.ceil(wanted / longest) * longest;
    }

    private void injectClipBar(
            RecordingClipInstance recordingClipInstance,
            int clipIndex,
            RecordingViewStruct recordingViewStruct) {

        if (!recordingClipInstance.overlaps(recordingViewStruct.getStart(), recordingViewStruct.getEnd()))
            return;

        int fromStep = toViewStep(recordingClipInstance.getStart());
        DimensionVector2Struct dimensionVector2Struct = resolveLanePosition(recordingClipInstance.getLane(), fromStep);
        DimensionVector2Struct sizeDimensionVector2Struct =
                resolveBarSize(toViewStep(recordingClipInstance.getEnd()) - fromStep);
        String template = recorderManager.isClipSelected(clipIndex)
                ? RecorderSetting.TEMPLATE_CLIP_BAR_SELECTED
                : recordingClipInstance.isMuted() ? RecorderSetting.TEMPLATE_CLIP_BAR_MUTED
                        : recordingClipInstance.resolveSourceChannelMask() == RecorderChannel.SOUND.getBit()
                                ? RecorderSetting.TEMPLATE_CLIP_BAR_SOUND
                                : RecorderSetting.TEMPLATE_CLIP_BAR;

        ElementInstance elementInstance =
                menuManager.inject(menuInstance, RecorderSetting.RECORDER_ENTRY_CLIP_LANES, template,
                injected -> {
                    injected.setPositionOverride(dimensionVector2Struct);
                    injected.setSizeOverride(sizeDimensionVector2Struct);
                });

        String label = String.format(
                RecorderSetting.FORMAT_CLIP_LABELS[recordingClipInstance.getSourceKind().ordinal()],
                recordingClipInstance.resolveLabelName());

        elementInstance.findChildById(RecorderSetting.ELEMENT_CLIP_LABEL).setFontText(recordingClipInstance.hasFilter()
                ? String.format(RecorderSetting.FORMAT_CLIP_FILTERED, label,
                        recorderManager.describeFilter(recordingClipInstance.getFilterName()))
                : label);
    }

    private void injectTransitionMarks(
            RecordingClipInstance recordingClipInstance,
            RecordingViewStruct recordingViewStruct) {
        for (int e = 0; e < RecorderClipEdge.VALUES.length; e++) {

            RecorderClipEdge edge = RecorderClipEdge.VALUES[e];

            if (!recordingClipInstance.hasTransition(edge))
                continue;

            float from = recordingClipInstance.resolveTransitionStart(edge);
            float to = from + recordingClipInstance.resolveTransitionSeconds(edge);

            if (to <= recordingViewStruct.getStart() || from >= recordingViewStruct.getEnd())
                continue;

            int fromStep = toViewStep(from);
            int steps = toViewStep(to) - fromStep;

            if (steps <= 0)
                continue;

            DimensionVector2Struct dimensionVector2Struct =
                    resolveLanePosition(recordingClipInstance.getLane(), fromStep);
            DimensionVector2Struct sizeDimensionVector2Struct = resolveBarSize(steps);
            String template = recordingClipInstance == recorderManager.getSelectedTransitionClip()
                    && edge == recorderManager.getSelectedTransitionEdge()
                            ? RecorderSetting.TEMPLATE_TRANSITION_MARK_SELECTED
                            : RecorderSetting.TEMPLATE_TRANSITION_MARK;

            ElementInstance elementInstance =
                    menuManager.inject(menuInstance, RecorderSetting.RECORDER_ENTRY_CLIP_LANES, template,
                    injected -> {
                        injected.setPositionOverride(dimensionVector2Struct);
                        injected.setSizeOverride(sizeDimensionVector2Struct);
                    });

            elementInstance.findChildById(RecorderSetting.ELEMENT_TRANSITION_LABEL).setFontText(
                    recorderManager.resolveTransitionHandle(recordingClipInstance, edge).getDisplayName());
        }
    }

    private void injectNode(
            RecordingNodeStruct recordingNodeStruct,
            int nodeIndex,
            RecordingInstance recordingInstance,
            RecordingViewStruct recordingViewStruct,
            float lanesWidth) {

        RecordingClipInstance recordingClipInstance =
                recordingInstance.getClips().get(recordingNodeStruct.getClipIndex());

        if (recordingClipInstance.getTake() == null
                || recordingNodeStruct.getTrack() != recordingClipInstance.getTake().getPlayerTrack()
                || recordingNodeStruct.getEnd() <= recordingViewStruct.getStart()
                || recordingNodeStruct.getStart() >= recordingViewStruct.getEnd())
            return;

        float shownSeconds =
                Math.min(recordingNodeStruct.getEnd(), recordingViewStruct.getEnd())
                - Math.max(recordingNodeStruct.getStart(), recordingViewStruct.getStart());

        if (lanesWidth > 0f
                && shownSeconds / recordingViewStruct.getSpan() * lanesWidth < RecorderSetting.NODE_MIN_PIXELS)
            return;

        int fromStep = toViewStep(recordingNodeStruct.getStart());
        int steps = toViewStep(recordingNodeStruct.getEnd()) - fromStep;

        if (steps <= 0)
            return;

        DimensionVector2Struct dimensionVector2Struct = resolveLanePosition(recordingClipInstance.getLane(), fromStep);
        DimensionVector2Struct sizeDimensionVector2Struct = resolveBarSize(steps);
        boolean selected = nodeIndex == recorderManager.getSelectedNode();
        String template = recordingNodeStruct.getKind() == RecorderNodeKind.MOVEMENT
                ? selected ? RecorderSetting.TEMPLATE_NODE_MOVEMENT_SELECTED : RecorderSetting.TEMPLATE_NODE_MOVEMENT
                : selected ? RecorderSetting.TEMPLATE_NODE_GESTURE_SELECTED : RecorderSetting.TEMPLATE_NODE_GESTURE;

        ElementInstance elementInstance =
                menuManager.inject(menuInstance, RecorderSetting.RECORDER_ENTRY_CLIP_LANES, template,
                injected -> {
                    injected.setPositionOverride(dimensionVector2Struct);
                    injected.setSizeOverride(sizeDimensionVector2Struct);
                });

        elementInstance.findChildById(RecorderSetting.ELEMENT_NODE_LABEL).setFontText(recordingNodeStruct.getLabel());
    }

    private void placeRangeMarker(ElementInstance elementInstance, boolean set, float time) {

        if (!set || !recorderManager.getView().contains(time)) {
            elementInstance.setSizeOverride(hiddenSizeDimensionVector2Struct);
            return;
        }

        elementInstance.setSizeOverride(dimensionVector2Struct);
        elementInstance.setPositionOverride(timelinePositions[toViewStep(time)]);
    }

    private void movePlayhead() {

        float time = recorderManager.getPlayhead();
        boolean shown = recorderManager.getView().contains(time);

        if (shown != playheadShown) {
            this.playheadShown = shown;
            this.shownPlayheadStep = EngineSetting.INDEX_NOT_FOUND;
            playheadElementInstance.setSizeOverride(
                    shown ? playheadSizeDimensionVector2Struct : hiddenSizeDimensionVector2Struct);
            lanePlayheadElementInstance.setSizeOverride(
                    shown ? lanePlayheadSizeDimensionVector2Struct : hiddenSizeDimensionVector2Struct);
        }

        if (!shown)
            return;

        int step = toViewStep(time);

        if (step == shownPlayheadStep)
            return;

        this.shownPlayheadStep = step;
        playheadElementInstance.setPositionOverride(timelinePositions[step]);
        lanePlayheadElementInstance.setPositionOverride(timelinePositions[step]);
    }

    private void moveGhost() {

        RecordingDragStruct recordingDragStruct = recorderManager.getDrag();
        RecorderDragKind kind = recordingDragStruct.getKind();
        boolean dragShown =
                recordingDragStruct.isActive() && (recordingDragStruct.isMoved() || kind == RecorderDragKind.CUT)
                && ((kind.isSpan() || kind.isAimed()) && recordingDragStruct.isOverLanes() || kind.isMoment());
        int cutClip = recorderManager.getCutHoverClip();
        RecordingInstance recordingInstance = recorderManager.getRecording();
        boolean cutShown = !recordingDragStruct.isActive() && recordingInstance != null
                && cutClip >= 0 && cutClip < recordingInstance.getClips().size();
        boolean shown = dragShown || cutShown;

        if (!shown) {

            if (ghostShown) {
                dragGhostElementInstance.setSizeOverride(hiddenSizeDimensionVector2Struct);
                this.ghostShown = false;
                this.ghostStep = EngineSetting.INDEX_NOT_FOUND;
            }

            return;
        }

        boolean spanShown = dragShown && kind.isSpan();
        float length = spanShown ? recorderManager.resolveDragLength() : RecorderSetting.RECORDER_TIME_UNSET;
        float span = recorderManager.getView().getSpan();

        if (!ghostShown || length != ghostLength || span != ghostSpan) {
            this.ghostLength = length;
            this.ghostSpan = span;
            this.ghostSizeDimensionVector2Struct =
                    spanShown ? resolveGhostSize(length, span) : edgeGhostSizeDimensionVector2Struct;
            dragGhostElementInstance.setSizeOverride(ghostSizeDimensionVector2Struct);
            this.ghostShown = true;
        }

        int step = toGhostStep(dragShown ? recordingDragStruct.getLandingStart() : recorderManager.getCutHoverTime());
        int lane =
                Math.clamp(
                dragShown ? recordingDragStruct.getLandingLane() : recordingInstance.getClips().get(cutClip).getLane(),
                0, shownLaneCount - 1);

        if (step == ghostStep && lane == ghostLane)
            return;

        this.ghostStep = step;
        this.ghostLane = lane;
        dragGhostElementInstance.setPositionOverride(resolveLanePosition(lane, step));
    }

    private DimensionVector2Struct resolveLanePosition(int lane, int step) {

        int row = shownLaneCount - 1 - Math.clamp(lane, 0, shownLaneCount - 1);
        int slot = step + RecorderSetting.GHOST_OVERHANG_STEPS;
        DimensionVector2Struct dimensionVector2Struct = lanePositions[row][slot];

        if (dimensionVector2Struct != null)
            return dimensionVector2Struct;

        dimensionVector2Struct = new DimensionVector2Struct(
                DimensionValueStruct.ofPercent(toPercent(step)),
                DimensionValueStruct.ofAbsolute(-(row * RecorderSetting.RECORDER_LANE_PIXELS
                        + RecorderSetting.RECORDER_CLIP_BAR_INSET_PIXELS)));
        lanePositions[row][slot] = dimensionVector2Struct;

        return dimensionVector2Struct;
    }

    private DimensionVector2Struct resolveBarSize(int steps) {

        DimensionVector2Struct dimensionVector2Struct = barSizes[steps];

        if (dimensionVector2Struct != null)
            return dimensionVector2Struct;

        dimensionVector2Struct = new DimensionVector2Struct(
                DimensionValueStruct.ofPercent(toPercent(steps)),
                DimensionValueStruct.ofAbsolute(RecorderSetting.CLIP_BAR_PIXELS));
        barSizes[steps] = dimensionVector2Struct;

        return dimensionVector2Struct;
    }

    private DimensionVector2Struct resolveGhostSize(float length, float span) {
        return new DimensionVector2Struct(
                DimensionValueStruct.ofPercent(RecorderSetting.TIMELINE_PERCENT * length / span),
                DimensionValueStruct.ofAbsolute(RecorderSetting.CLIP_BAR_PIXELS));
    }

    private float resolveLanesWidth() {
        return menuInstance.getEntryPoint(RecorderSetting.RECORDER_ENTRY_CLIP_LANES).getComputedW();
    }

    private int toViewStep(float time) {

        int step = Math.round(recorderManager.getView().toFraction(time) * RecorderSetting.TIMELINE_STEPS);

        return Math.clamp(step, 0, RecorderSetting.TIMELINE_STEPS);
    }

    private int toGhostStep(float time) {

        int step = Math.round(recorderManager.getView().toFraction(time) * RecorderSetting.TIMELINE_STEPS);

        return Math.clamp(step, -RecorderSetting.GHOST_OVERHANG_STEPS,
                RecorderSetting.TIMELINE_STEPS + RecorderSetting.GHOST_OVERHANG_STEPS);
    }

    private float toPercent(int step) {
        return RecorderSetting.TIMELINE_PERCENT * step / RecorderSetting.TIMELINE_STEPS;
    }
}
