package editor.bootstrap.recorderpipeline.recordermanager;

import application.bootstrap.musicpipeline.MusicSetting;
import application.bootstrap.musicpipeline.instrumentmanager.InstrumentManager;
import application.bootstrap.musicpipeline.song.NoteScale;
import application.bootstrap.musicpipeline.song.SongClipStruct;
import application.bootstrap.musicpipeline.util.NoteUtility;
import editor.bootstrap.charactereditorpipeline.charactereditor.CharacterViewRowStruct;
import editor.bootstrap.charactereditorpipeline.util.CharacterViewUtility;
import editor.bootstrap.recorderpipeline.RecorderSetting;
import editor.bootstrap.recorderpipeline.recording.RecorderChannel;
import editor.bootstrap.recorderpipeline.recording.RecordingClipInstance;
import editor.bootstrap.recorderpipeline.recording.RecordingCurveStruct;
import editor.bootstrap.recorderpipeline.recording.RecordingCurveTrackStruct;
import editor.bootstrap.recorderpipeline.recording.RecordingExportStruct;
import editor.bootstrap.recorderpipeline.recording.RecordingInstance;
import editor.bootstrap.recorderpipeline.recording.RecordingLaneStruct;
import editor.bootstrap.recorderpipeline.recording.RecordingSourceKind;
import editor.bootstrap.recorderpipeline.recording.VideoFormat;
import engine.root.BranchPackage;
import engine.root.EngineSetting;
import engine.util.mathematics.curves.CurveKeyMode;
import it.unimi.dsi.fastutil.objects.ObjectArrayList;

class RecordingRowBranch extends BranchPackage {

    /*
     * The Properties tab's rows for a media file while a Recorder tab is worked
     * in, its settings listed first. The Recorder tab's are its tempo, the
     * beats of its bar and the note value of a beat, its key's root and scale;
     * the Timeline tab's the mix of the lane selected — its name, volume, pan,
     * mute and solo — and the clip selected's channels, mute, time ramp and,
     * for a clip with a picture, its photo filter,
     * with a notes clip's instrument, volume and transpose. The settings are
     * the recording's export: its size, frame rate, format, motion blur,
     * supersampling and range (the channels armed for the next take are the
     * Recorder's layers in the Layers tab); while the
     * Keys or Keys Graph tab is worked in, the keys selected on the curve
     * picked instead: their moment and value, moved together, and their mode.
     * An animation clip has no mix: its Timeline rows name the layer picked,
     * and its Keys rows list every value of the bone or morph picked at the
     * playhead — each keyed there when it is changed, and shown on the graph —
     * with the one the graph shows chosen among them, before its selected keys.
     * Every row is read and changed here by its key: a number stepped, slid
     * across its range or typed, a choice stepped through every value it may
     * take or typed, and every change made through the one RecorderManager
     * method that owns it.
     */

    // Internal
    private RecorderManager recorderManager;
    private InstrumentManager instrumentManager;

    // Scratch
    private ObjectArrayList<String> instrumentNames;

    // Internal \\

    @Override
    protected void create() {

        // Scratch
        this.instrumentNames = new ObjectArrayList<>();
    }

    @Override
    protected void get() {

        this.recorderManager = get(RecorderManager.class);
        this.instrumentManager = get(InstrumentManager.class);
    }

    // Build \\

    void buildTransportRows(ObjectArrayList<CharacterViewRowStruct> rows) {

        RecordingInstance recordingInstance = recorderManager.getRecording();

        if (recordingInstance == null) {
            rows.add(CharacterViewRowStruct.header(RecorderSetting.RECORDER_ROWS_NO_MUSIC));
            return;
        }

        float bpm = recordingInstance.getTempo().getBpm(0);

        rows.add(CharacterViewRowStruct.header(RecorderSetting.RECORDER_ROWS_HEADER_TIME));
        rows.add(
                CharacterViewRowStruct.ranged(
                        RecorderSetting.RECORDER_ROW_TEMPO, RecorderSetting.RECORDER_ROW_LABEL_TEMPO,
                        getValueText(RecorderSetting.RECORDER_ROW_TEMPO), bpm, MusicSetting.SONG_BPM_MIN,
                        MusicSetting.SONG_BPM_MAX, 1f));
        rows.add(CharacterViewRowStruct.ranged(RecorderSetting.RECORDER_ROW_BEATS_PER_BAR,
                RecorderSetting.RECORDER_ROW_LABEL_BEATS_PER_BAR,
                getValueText(RecorderSetting.RECORDER_ROW_BEATS_PER_BAR), recordingInstance.getBeatsPerBar(), 1f,
                MusicSetting.SONG_BEATS_PER_BAR_MAX, 1f));
        rows.add(CharacterViewRowStruct.choice(RecorderSetting.RECORDER_ROW_BEAT_UNIT,
                RecorderSetting.RECORDER_ROW_LABEL_BEAT_UNIT, getValueText(RecorderSetting.RECORDER_ROW_BEAT_UNIT)));
        rows.add(CharacterViewRowStruct.header(RecorderSetting.RECORDER_ROWS_HEADER_KEY));
        rows.add(CharacterViewRowStruct.choice(RecorderSetting.RECORDER_ROW_KEY_ROOT,
                RecorderSetting.RECORDER_ROW_LABEL_KEY_ROOT, getValueText(RecorderSetting.RECORDER_ROW_KEY_ROOT)));
        rows.add(CharacterViewRowStruct.choice(RecorderSetting.RECORDER_ROW_KEY_SCALE,
                RecorderSetting.RECORDER_ROW_LABEL_KEY_SCALE, getValueText(RecorderSetting.RECORDER_ROW_KEY_SCALE)));
    }

    void buildTimelineRows(ObjectArrayList<CharacterViewRowStruct> rows) {

        RecordingInstance recordingInstance = recorderManager.getRecording();

        if (recordingInstance == null) {
            rows.add(CharacterViewRowStruct.header(RecorderSetting.RECORDER_ROWS_NO_MUSIC));
            return;
        }

        RecordingLaneStruct recordingLaneStruct =
                recordingInstance.getLane(Math.max(0, recorderManager.getSelectedLane()));

        if (recordingInstance.isAnimation()) {
            rows.add(CharacterViewRowStruct.header(String.format(
                    RecorderSetting.RECORDER_ROWS_HEADER_ANIMATION_LAYER_FORMAT, recordingLaneStruct.getName())));
            return;
        }

        rows.add(CharacterViewRowStruct.header(String.format(RecorderSetting.RECORDER_ROWS_HEADER_LANE_FORMAT,
                Math.max(0, recorderManager.getSelectedLane()) + 1)));
        rows.add(CharacterViewRowStruct.text(RecorderSetting.RECORDER_ROW_LANE_NAME,
                RecorderSetting.RECORDER_ROW_LABEL_LANE_NAME, recordingLaneStruct.getName()));
        rows.add(CharacterViewRowStruct.ranged(RecorderSetting.RECORDER_ROW_LANE_VOLUME,
                RecorderSetting.RECORDER_ROW_LABEL_VOLUME, getValueText(RecorderSetting.RECORDER_ROW_LANE_VOLUME),
                recordingLaneStruct.getVolume(), 0f, 1f, RecorderSetting.RECORDER_ROW_MIX_STEP));
        rows.add(CharacterViewRowStruct.ranged(RecorderSetting.RECORDER_ROW_LANE_PAN,
                RecorderSetting.RECORDER_ROW_LABEL_PAN, getValueText(RecorderSetting.RECORDER_ROW_LANE_PAN),
                recordingLaneStruct.getPan(), -1f, 1f, RecorderSetting.RECORDER_ROW_MIX_STEP));
        rows.add(CharacterViewRowStruct.choice(RecorderSetting.RECORDER_ROW_LANE_MUTED,
                RecorderSetting.RECORDER_ROW_LABEL_MUTED, getValueText(RecorderSetting.RECORDER_ROW_LANE_MUTED)));
        rows.add(CharacterViewRowStruct.choice(RecorderSetting.RECORDER_ROW_LANE_SOLO,
                RecorderSetting.RECORDER_ROW_LABEL_SOLO, getValueText(RecorderSetting.RECORDER_ROW_LANE_SOLO)));

        RecordingClipInstance selectedRecordingClipInstance = findSelectedClip();

        if (selectedRecordingClipInstance == null)
            return;

        rows.add(CharacterViewRowStruct.header(String.format(RecorderSetting.RECORDER_ROWS_HEADER_CLIP_FORMAT,
                selectedRecordingClipInstance.resolveLabelName())));

        int sourceChannels = selectedRecordingClipInstance.resolveSourceChannelMask();

        for (RecorderChannel channel : RecorderChannel.VALUES)
            if (channel.isIn(sourceChannels))
                addChoice(
                        rows, RecorderSetting.RECORDER_KEY_CLIP_CHANNEL_PREFIX + channel.getKey(), channel.getLabel());

        addChoice(rows, RecorderSetting.RECORDER_KEY_CLIP_MUTE, RecorderSetting.RECORDER_ROW_LABEL_MUTED);
        addChoice(rows, RecorderSetting.RECORDER_KEY_CLIP_RAMP, RecorderSetting.RECORDER_ROW_LABEL_TIME_RAMP);

        if (selectedRecordingClipInstance.showsPicture() || selectedRecordingClipInstance.hasFilter())
            addChoice(rows, RecorderSetting.RECORDER_KEY_CLIP_FILTER, RecorderSetting.RECORDER_ROW_LABEL_FILTER);

        RecordingClipInstance recordingClipInstance = findMusicClip();

        if (recordingClipInstance == null)
            return;

        SongClipStruct codecSongClipStruct = recordingClipInstance.getSongClip();

        if (recordingClipInstance.getSourceKind() == RecordingSourceKind.NOTES)
            rows.add(CharacterViewRowStruct.choice(RecorderSetting.RECORDER_ROW_CLIP_INSTRUMENT,
                    RecorderSetting.RECORDER_ROW_LABEL_INSTRUMENT,
                    getValueText(RecorderSetting.RECORDER_ROW_CLIP_INSTRUMENT)));

        rows.add(CharacterViewRowStruct.ranged(RecorderSetting.RECORDER_ROW_CLIP_VOLUME,
                RecorderSetting.RECORDER_ROW_LABEL_VOLUME, getValueText(RecorderSetting.RECORDER_ROW_CLIP_VOLUME),
                codecSongClipStruct.getVolume(), 0f, 1f, RecorderSetting.RECORDER_ROW_MIX_STEP));
        rows.add(
                CharacterViewRowStruct.ranged(
                        RecorderSetting.RECORDER_ROW_CLIP_TRANSPOSE, RecorderSetting.RECORDER_ROW_LABEL_TRANSPOSE,
                        getValueText(RecorderSetting.RECORDER_ROW_CLIP_TRANSPOSE), codecSongClipStruct.getTranspose(),
                        -MusicSetting.SONG_CLIP_MAX_TRANSPOSE, MusicSetting.SONG_CLIP_MAX_TRANSPOSE, 1f));
    }

    void buildSettingsRows(ObjectArrayList<CharacterViewRowStruct> rows) {

        if (recorderManager.getRecording() == null) {
            rows.add(CharacterViewRowStruct.header(RecorderSetting.RECORDER_ROWS_NO_EXPORT));
            return;
        }

        rows.add(CharacterViewRowStruct.header(RecorderSetting.RECORDER_ROWS_HEADER_EXPORT));
        addChoice(rows, RecorderSetting.RECORDER_KEY_RESOLUTION, RecorderSetting.RECORDER_ROW_LABEL_RESOLUTION);
        addChoice(rows, RecorderSetting.RECORDER_KEY_FRAME_RATE, RecorderSetting.RECORDER_ROW_LABEL_FRAME_RATE);
        addChoice(rows, RecorderSetting.RECORDER_KEY_FORMAT, RecorderSetting.RECORDER_ROW_LABEL_FORMAT);
        addChoice(rows, RecorderSetting.RECORDER_KEY_MOTION_BLUR, RecorderSetting.RECORDER_ROW_LABEL_MOTION_BLUR);
        addChoice(rows, RecorderSetting.RECORDER_KEY_SUPERSAMPLE, RecorderSetting.RECORDER_ROW_LABEL_SUPERSAMPLE);
        addChoice(rows, RecorderSetting.RECORDER_KEY_RANGE_START, RecorderSetting.RECORDER_ROW_LABEL_RANGE_START);
        addChoice(rows, RecorderSetting.RECORDER_KEY_RANGE_END, RecorderSetting.RECORDER_ROW_LABEL_RANGE_END);
    }

    void buildKeyRows(ObjectArrayList<CharacterViewRowStruct> rows) {

        RecordingCurveTrackStruct recordingCurveTrackStruct = recorderManager.getSelectedTrack();
        int slot = recorderManager.getSelectedSlot();
        RecordingCurveStruct recordingCurveStruct = recorderManager.getSelectedCurve();
        RecordingInstance recordingInstance = recorderManager.getRecording();
        boolean animation = recordingInstance != null && recordingInstance.isAnimation();

        if (recordingCurveTrackStruct == null || slot < 0 || recordingCurveStruct == null) {
            rows.add(CharacterViewRowStruct.header(animation
                    ? RecorderSetting.RECORDER_ROWS_NO_BONE
                    : RecorderSetting.RECORDER_ROWS_NO_CURVE));
            return;
        }

        if (animation)
            buildValueRows(rows, recordingCurveTrackStruct);

        rows.add(CharacterViewRowStruct.header(String.format(RecorderSetting.RECORDER_ROWS_HEADER_CURVE_FORMAT,
                recordingCurveTrackStruct.getTrackLabel(), recordingCurveTrackStruct.getCurveLabel(slot))));

        int count = recorderManager.getKeySelection().size();

        if (count == 0 || recorderManager.resolveKeyTime() < 0f) {
            rows.add(CharacterViewRowStruct.header(RecorderSetting.RECORDER_ROWS_NO_KEY));
            return;
        }

        rows.add(CharacterViewRowStruct.header(count == 1
                ? RecorderSetting.RECORDER_ROWS_HEADER_KEY_ONE
                : String.format(RecorderSetting.RECORDER_ROWS_HEADER_KEYS_FORMAT, count)));
        rows.add(CharacterViewRowStruct.number(RecorderSetting.RECORDER_ROW_KEYS_TIME,
                RecorderSetting.RECORDER_ROW_LABEL_KEYS_TIME, getValueText(RecorderSetting.RECORDER_ROW_KEYS_TIME)));
        rows.add(CharacterViewRowStruct.number(RecorderSetting.RECORDER_ROW_KEYS_VALUE,
                RecorderSetting.RECORDER_ROW_LABEL_KEYS_VALUE, getValueText(RecorderSetting.RECORDER_ROW_KEYS_VALUE)));
        addChoice(rows, RecorderSetting.RECORDER_ROW_KEYS_MODE, RecorderSetting.RECORDER_ROW_LABEL_KEYS_MODE);
    }

    private void buildValueRows(
            ObjectArrayList<CharacterViewRowStruct> rows,
            RecordingCurveTrackStruct recordingCurveTrackStruct) {

        rows.add(CharacterViewRowStruct.header(recordingCurveTrackStruct.getTrackLabel()));
        rows.add(CharacterViewRowStruct.header(RecorderSetting.RECORDER_ROWS_HEADER_VALUES));

        for (int slot = 0; slot < recordingCurveTrackStruct.getCurveCount(); slot++) {

            String key = RecorderSetting.RECORDER_KEY_CURVE_PREFIX + slot;

            rows.add(
                    CharacterViewRowStruct.number(
                            key, recordingCurveTrackStruct.getCurveLabel(slot), getValueText(key)));
        }

        addChoice(rows, RecorderSetting.RECORDER_ROW_KEYS_GRAPH, RecorderSetting.RECORDER_ROW_LABEL_KEYS_GRAPH);
    }

    private int resolveCurveSlot(String key) {

        if (!key.startsWith(RecorderSetting.RECORDER_KEY_CURVE_PREFIX))
            return EngineSetting.INDEX_NOT_FOUND;

        return Integer.parseInt(key.substring(RecorderSetting.RECORDER_KEY_CURVE_PREFIX.length()));
    }

    private void addChoice(ObjectArrayList<CharacterViewRowStruct> rows, String key, String label) {
        rows.add(CharacterViewRowStruct.choice(key, label, getValueText(key)));
    }

    private RecordingClipInstance findSelectedClip() {

        RecordingInstance recordingInstance = recorderManager.getRecording();
        int selected = recorderManager.getSelectedClip();

        if (recordingInstance == null || selected < 0 || selected >= recordingInstance.getClips().size())
            return null;

        return recordingInstance.getClips().get(selected);
    }

    private RecordingClipInstance findMusicClip() {

        RecordingClipInstance recordingClipInstance = findSelectedClip();

        return recordingClipInstance != null && recordingClipInstance.getSongClip() != null ? recordingClipInstance
                : null;
    }

    // Values \\

    String getValueText(String key) {

        int curveSlot = resolveCurveSlot(key);

        if (curveSlot != EngineSetting.INDEX_NOT_FOUND)
            return recorderManager.formatCurveAtPlayhead(curveSlot);

        if (key.equals(RecorderSetting.RECORDER_ROW_KEYS_GRAPH))
            return recorderManager.getSelectedTrack() != null
                    ? recorderManager.getSelectedTrack().getCurveLabel(recorderManager.getSelectedSlot())
                    : RecorderSetting.RECORDER_ROW_VALUE_NONE;

        RecordingInstance recordingInstance = recorderManager.getRecording();

        if (recordingInstance == null)
            return RecorderSetting.RECORDER_ROW_VALUE_NONE;

        if (key.startsWith(RecorderSetting.RECORDER_KEY_CLIP_CHANNEL_PREFIX)) {

            RecordingClipInstance selectedRecordingClipInstance = findSelectedClip();

            return selectedRecordingClipInstance != null
                    ? toOnOff(
                            selectedRecordingClipInstance.holds(
                                    resolveChannel(key, RecorderSetting.RECORDER_KEY_CLIP_CHANNEL_PREFIX)))
                    : RecorderSetting.RECORDER_ROW_VALUE_NONE;
        }

        String exportText = getExportValueText(key, recordingInstance.getExportStruct());

        if (exportText != null)
            return exportText;

        String keyText = getKeyValueText(key);

        if (keyText != null)
            return keyText;

        RecordingLaneStruct recordingLaneStruct =
                recordingInstance.getLane(Math.max(0, recorderManager.getSelectedLane()));
        RecordingClipInstance recordingClipInstance = findMusicClip();

        return switch (key) {
            case RecorderSetting.RECORDER_ROW_TEMPO ->
                    CharacterViewUtility.formatNumber(recordingInstance.getTempo().getBpm(0));
            case RecorderSetting.RECORDER_ROW_BEATS_PER_BAR -> Integer.toString(recordingInstance.getBeatsPerBar());
            case RecorderSetting.RECORDER_ROW_BEAT_UNIT -> Integer.toString(recordingInstance.getBeatUnit());
            case RecorderSetting.RECORDER_ROW_KEY_ROOT -> MusicSetting.NOTE_NAMES[recordingInstance.getKeyRoot()];
            case RecorderSetting.RECORDER_ROW_KEY_SCALE -> CharacterViewUtility.toResourceLabel(
                    toWords(recordingInstance.getKeyScale()));
            case RecorderSetting.RECORDER_ROW_LANE_NAME -> recordingLaneStruct.getName();
            case RecorderSetting.RECORDER_ROW_LANE_VOLUME ->
                    CharacterViewUtility.formatNumber(recordingLaneStruct.getVolume());
            case RecorderSetting.RECORDER_ROW_LANE_PAN ->
                    CharacterViewUtility.formatNumber(recordingLaneStruct.getPan());
            case RecorderSetting.RECORDER_ROW_LANE_MUTED -> toOnOff(recordingLaneStruct.isMuted());
            case RecorderSetting.RECORDER_ROW_LANE_SOLO -> toOnOff(recordingLaneStruct.isSolo());
            case RecorderSetting.RECORDER_ROW_CLIP_INSTRUMENT -> recordingClipInstance != null
                    ? CharacterViewUtility.toResourceLabel(recordingClipInstance.getSongClip().getInstrumentName())
                    : RecorderSetting.RECORDER_ROW_VALUE_NONE;
            case RecorderSetting.RECORDER_ROW_CLIP_VOLUME -> recordingClipInstance != null
                    ? CharacterViewUtility.formatNumber(recordingClipInstance.getSongClip().getVolume())
                    : RecorderSetting.RECORDER_ROW_VALUE_NONE;
            case RecorderSetting.RECORDER_ROW_CLIP_TRANSPOSE -> recordingClipInstance != null
                    ? Integer.toString(recordingClipInstance.getSongClip().getTranspose())
                    : RecorderSetting.RECORDER_ROW_VALUE_NONE;
            case RecorderSetting.RECORDER_KEY_CLIP_MUTE -> findSelectedClip() != null
                    ? toOnOff(findSelectedClip().isMuted())
                    : RecorderSetting.RECORDER_ROW_VALUE_NONE;
            case RecorderSetting.RECORDER_KEY_CLIP_FILTER -> findSelectedClip() != null
                    ? recorderManager.describeFilter(findSelectedClip().getFilterName())
                    : RecorderSetting.RECORDER_ROW_VALUE_NONE;
            case RecorderSetting.RECORDER_KEY_CLIP_RAMP -> findSelectedClip() != null
                    ? formatRamp(findSelectedClip().getTimeRampSeconds())
                    : RecorderSetting.RECORDER_ROW_VALUE_NONE;
            default -> RecorderSetting.RECORDER_ROW_VALUE_NONE;
        };
    }

    private String getExportValueText(String key, RecordingExportStruct recordingExportStruct) {
        return switch (key) {
            case RecorderSetting.RECORDER_KEY_RESOLUTION ->
                    String.format(
                            RecorderSetting.RECORDER_ROW_FORMAT_RESOLUTION, recordingExportStruct.getWidth(),
                            recordingExportStruct.getHeight());
            case RecorderSetting.RECORDER_KEY_FRAME_RATE ->
                    String.format(RecorderSetting.RECORDER_ROW_FORMAT_FRAME_RATE, recordingExportStruct.getFrameRate());
            case RecorderSetting.RECORDER_KEY_FORMAT -> recordingExportStruct.getFormat().getLabel();
            case RecorderSetting.RECORDER_KEY_MOTION_BLUR ->
                    recordingExportStruct.getMotionBlurSamples() > 1
                            ? String.format(
                                    RecorderSetting.RECORDER_ROW_FORMAT_MOTION_BLUR,
                                    recordingExportStruct.getMotionBlurSamples())
                            : RecorderSetting.RECORDER_ROW_VALUE_OFF;
            case RecorderSetting.RECORDER_KEY_SUPERSAMPLE -> toOnOff(recordingExportStruct.isSupersampled());
            case RecorderSetting.RECORDER_KEY_RANGE_START -> recordingExportStruct.hasRangeStart()
                    ? String.format(RecorderSetting.RECORDER_ROW_FORMAT_SECONDS, recordingExportStruct.getRangeStart())
                    : RecorderSetting.RECORDER_ROW_VALUE_RANGE_START;
            case RecorderSetting.RECORDER_KEY_RANGE_END -> recordingExportStruct.hasRangeEnd()
                    ? String.format(RecorderSetting.RECORDER_ROW_FORMAT_SECONDS, recordingExportStruct.getRangeEnd())
                    : RecorderSetting.RECORDER_ROW_VALUE_RANGE_END;
            default -> null;
        };
    }

    private String getKeyValueText(String key) {

        RecordingCurveStruct recordingCurveStruct = recorderManager.getSelectedCurve();
        int shownKey = recorderManager.getSelectedKey();
        boolean shown = recordingCurveStruct != null && shownKey >= 0 && shownKey < recordingCurveStruct.size();

        return switch (key) {
            case RecorderSetting.RECORDER_ROW_KEYS_TIME -> shown
                    ? String.format(RecorderSetting.RECORDER_ROW_FORMAT_SECONDS, recorderManager.resolveKeyTime())
                    : RecorderSetting.RECORDER_ROW_VALUE_NONE;
            case RecorderSetting.RECORDER_ROW_KEYS_VALUE ->
                    shown
                            ? recorderManager.formatValue(
                                    recordingCurveStruct.getProperty().getKind(),
                                    recordingCurveStruct.getValue(shownKey))
                            : RecorderSetting.RECORDER_ROW_VALUE_NONE;
            case RecorderSetting.RECORDER_ROW_KEYS_MODE -> shown
                    ? RecorderSetting.RECORDER_KEY_MODE_LABELS[recordingCurveStruct.getMode(shownKey).ordinal()]
                    : RecorderSetting.RECORDER_ROW_VALUE_NONE;
            default -> null;
        };
    }

    private String formatRamp(float seconds) {
        return seconds > 0f
                ? String.format(RecorderSetting.RECORDER_ROW_FORMAT_RAMP, seconds)
                : RecorderSetting.RECORDER_ROW_VALUE_RAMP_CUT;
    }

    private RecorderChannel resolveChannel(String key, String prefix) {

        RecorderChannel channel = RecorderChannel.findByKey(key.substring(prefix.length()));

        if (channel == null)
            throwException("Unknown recorder channel: " + key);

        return channel;
    }

    private String toWords(NoteScale scale) {

        String[] parts = scale.name().split(RecorderSetting.RECORDER_ROW_ENUM_SEPARATOR);
        StringBuilder wordsStringBuilder = new StringBuilder();

        for (int i = 0; i < parts.length; i++)
            wordsStringBuilder.append(parts[i].charAt(0)).append(parts[i].substring(1).toLowerCase());

        return wordsStringBuilder.toString();
    }

    private String toOnOff(boolean on) {
        return on ? RecorderSetting.RECORDER_ROW_VALUE_ON : RecorderSetting.RECORDER_ROW_VALUE_OFF;
    }

    private int findGraphSlot(String text) {

        RecordingCurveTrackStruct recordingCurveTrackStruct = recorderManager.getSelectedTrack();

        if (recordingCurveTrackStruct == null)
            return EngineSetting.INDEX_NOT_FOUND;

        for (int slot = 0; slot < recordingCurveTrackStruct.getCurveCount(); slot++)
            if (recordingCurveTrackStruct.getCurveLabel(slot).equalsIgnoreCase(text.trim()))
                return slot;

        return EngineSetting.INDEX_NOT_FOUND;
    }

    // Step \\

    void step(String key, int steps) {

        int curveSlot = resolveCurveSlot(key);

        if (curveSlot != EngineSetting.INDEX_NOT_FOUND) {
            recorderManager.stepCurveAtPlayhead(curveSlot, steps);
            return;
        }

        RecordingInstance recordingInstance = recorderManager.getRecording();

        if (recordingInstance == null)
            return;

        int laneIndex = Math.max(0, recorderManager.getSelectedLane());
        RecordingLaneStruct recordingLaneStruct = recordingInstance.getLane(laneIndex);
        RecordingClipInstance recordingClipInstance = findMusicClip();

        switch (key) {
            case RecorderSetting.RECORDER_ROW_TEMPO ->
                    recorderManager.setTempo(recordingInstance.getTempo().getBpm(0) + steps);
            case RecorderSetting.RECORDER_ROW_BEATS_PER_BAR -> recorderManager.setMeter(
                    Math.clamp(recordingInstance.getBeatsPerBar() + steps, 1, MusicSetting.SONG_BEATS_PER_BAR_MAX),
                    recordingInstance.getBeatUnit());
            case RecorderSetting.RECORDER_ROW_LANE_VOLUME -> recorderManager.setLaneVolume(laneIndex,
                    recordingLaneStruct.getVolume() + steps * RecorderSetting.RECORDER_ROW_MIX_STEP);
            case RecorderSetting.RECORDER_ROW_LANE_PAN -> recorderManager.setLanePan(laneIndex,
                    recordingLaneStruct.getPan() + steps * RecorderSetting.RECORDER_ROW_MIX_STEP);
            case RecorderSetting.RECORDER_ROW_CLIP_VOLUME -> {
                if (recordingClipInstance != null)
                    replaceClip(
                            recordingClipInstance, recordingClipInstance.getSongClip().getInstrumentName(),
                            recordingClipInstance.getSongClip().getVolume()
                                    + steps * RecorderSetting.RECORDER_ROW_MIX_STEP,
                            recordingClipInstance.getSongClip().getTranspose());
            }
            case RecorderSetting.RECORDER_ROW_CLIP_TRANSPOSE -> {
                if (recordingClipInstance != null)
                    replaceClip(
                            recordingClipInstance, recordingClipInstance.getSongClip().getInstrumentName(),
                            recordingClipInstance.getSongClip().getVolume(),
                            recordingClipInstance.getSongClip().getTranspose() + steps);
            }
            case RecorderSetting.RECORDER_ROW_KEYS_TIME -> recorderManager.shiftKeys(
                    steps * RecorderSetting.RECORDER_ROW_KEYS_TIME_STEP, 0.0);
            case RecorderSetting.RECORDER_ROW_KEYS_VALUE -> recorderManager.shiftKeys(
                    0f, steps * recorderManager.resolveKeyValueStep());
            default -> cycle(key, Integer.signum(steps));
        }
    }

    void cycle(String key, int direction) {

        if (direction == 0)
            return;

        RecordingInstance recordingInstance = recorderManager.getRecording();

        if (recordingInstance == null)
            return;

        if (key.startsWith(RecorderSetting.RECORDER_KEY_CLIP_CHANNEL_PREFIX)) {
            recorderManager.toggleClipChannel(resolveChannel(key, RecorderSetting.RECORDER_KEY_CLIP_CHANNEL_PREFIX));
            return;
        }

        int laneIndex = Math.max(0, recorderManager.getSelectedLane());
        RecordingClipInstance recordingClipInstance = findMusicClip();

        switch (key) {
            case RecorderSetting.RECORDER_ROW_BEAT_UNIT -> recorderManager.setMeter(recordingInstance.getBeatsPerBar(),
                    cycleBeatUnit(recordingInstance.getBeatUnit(), direction));
            case RecorderSetting.RECORDER_ROW_KEY_ROOT ->
                    recorderManager.setKey(recordingInstance.getKeyRoot() + direction, recordingInstance.getKeyScale());
            case RecorderSetting.RECORDER_ROW_KEY_SCALE -> recorderManager.setKey(recordingInstance.getKeyRoot(),
                    NoteScale.VALUES[Math.floorMod(recordingInstance.getKeyScale().ordinal() + direction,
                            NoteScale.VALUES.length)]);
            case RecorderSetting.RECORDER_ROW_LANE_MUTED -> recorderManager.toggleLaneMute(laneIndex);
            case RecorderSetting.RECORDER_ROW_LANE_SOLO -> recorderManager.toggleLaneSolo(laneIndex);
            case RecorderSetting.RECORDER_ROW_CLIP_INSTRUMENT -> {
                if (recordingClipInstance != null)
                    replaceClip(
                            recordingClipInstance,
                            cycleInstrument(recordingClipInstance.getSongClip().getInstrumentName(), direction),
                            recordingClipInstance.getSongClip().getVolume(),
                            recordingClipInstance.getSongClip().getTranspose());
            }
            case RecorderSetting.RECORDER_KEY_CLIP_MUTE -> recorderManager.toggleClipMute();
            case RecorderSetting.RECORDER_KEY_CLIP_RAMP -> recorderManager.cycleClipTimeRamp(direction);
            case RecorderSetting.RECORDER_KEY_CLIP_FILTER -> recorderManager.cycleClipFilter(direction);
            case RecorderSetting.RECORDER_KEY_RESOLUTION -> recorderManager.cycleResolution(direction);
            case RecorderSetting.RECORDER_KEY_FRAME_RATE -> recorderManager.cycleFrameRate(direction);
            case RecorderSetting.RECORDER_KEY_FORMAT -> recorderManager.cycleFormat(direction);
            case RecorderSetting.RECORDER_KEY_MOTION_BLUR -> recorderManager.cycleMotionBlur(direction);
            case RecorderSetting.RECORDER_KEY_SUPERSAMPLE -> recorderManager.toggleSupersample();
            case RecorderSetting.RECORDER_KEY_RANGE_START -> recorderManager.setRangeStart();
            case RecorderSetting.RECORDER_KEY_RANGE_END -> recorderManager.setRangeEnd();
            case RecorderSetting.RECORDER_ROW_KEYS_MODE -> recorderManager.cycleKeyMode(direction);
            case RecorderSetting.RECORDER_ROW_KEYS_GRAPH -> recorderManager.cycleGraphCurve(direction);
            default -> {
            }
        }
    }

    private int cycleBeatUnit(int beatUnit, int direction) {

        int steps = Integer.numberOfTrailingZeros(MusicSetting.SONG_BEAT_UNIT_MAX) + 1;

        return 1 << Math.floorMod(Integer.numberOfTrailingZeros(beatUnit) + direction, steps);
    }

    private String cycleInstrument(String instrumentName, int direction) {

        instrumentNames.clear();
        instrumentManager.collectInstrumentNames(instrumentNames);

        if (instrumentNames.isEmpty())
            return instrumentName;

        int at = instrumentNames.indexOf(instrumentName);

        return instrumentNames.get(Math.floorMod(at + direction, instrumentNames.size()));
    }

    // Typed \\

    boolean isValueValid(String key, String text) {

        int curveSlot = resolveCurveSlot(key);

        if (curveSlot != EngineSetting.INDEX_NOT_FOUND)
            return recorderManager.isCurveValueValid(curveSlot, text);

        if (key.equals(RecorderSetting.RECORDER_ROW_KEYS_GRAPH))
            return findGraphSlot(text) != EngineSetting.INDEX_NOT_FOUND;

        if (key.startsWith(RecorderSetting.RECORDER_KEY_CLIP_CHANNEL_PREFIX))
            return isOnOff(text);

        return switch (key) {
            case RecorderSetting.RECORDER_KEY_CLIP_MUTE, RecorderSetting.RECORDER_KEY_SUPERSAMPLE -> isOnOff(text);
            case RecorderSetting.RECORDER_KEY_FORMAT -> findFormat(text) != null;
            case RecorderSetting.RECORDER_KEY_RESOLUTION -> findIndex(RecorderSetting.RECORDER_EXPORT_HEIGHTS, text)
                    != EngineSetting.INDEX_NOT_FOUND;
            case RecorderSetting.RECORDER_KEY_FRAME_RATE -> findIndex(RecorderSetting.RECORDER_EXPORT_FRAME_RATES, text)
                    != EngineSetting.INDEX_NOT_FOUND;
            case RecorderSetting.RECORDER_KEY_MOTION_BLUR -> findIndex(
                    RecorderSetting.RECORDER_EXPORT_MOTION_BLUR_SAMPLES, text) != EngineSetting.INDEX_NOT_FOUND;
            case RecorderSetting.RECORDER_KEY_CLIP_RAMP -> findRamp(text) != EngineSetting.INDEX_NOT_FOUND;
            case RecorderSetting.RECORDER_KEY_CLIP_FILTER -> recorderManager.isClipFilterValid(text);
            case RecorderSetting.RECORDER_ROW_LANE_NAME -> text.length() <= RecorderSetting.RECORDER_LABEL_MAX_LENGTH;
            case RecorderSetting.RECORDER_ROW_KEY_ROOT -> NoteUtility.parseNoteName(
                    text.trim() + RecorderSetting.RECORDER_ROW_KEY_OCTAVE) != EngineSetting.INDEX_NOT_FOUND;
            case RecorderSetting.RECORDER_ROW_KEY_SCALE -> findScale(text) != null;
            case RecorderSetting.RECORDER_ROW_CLIP_INSTRUMENT -> findInstrument(text) != null;
            case RecorderSetting.RECORDER_ROW_LANE_MUTED, RecorderSetting.RECORDER_ROW_LANE_SOLO -> isOnOff(text);
            case RecorderSetting.RECORDER_ROW_KEYS_VALUE -> recorderManager.isKeyValueValid(text);
            case RecorderSetting.RECORDER_ROW_KEYS_MODE -> findKeyMode(text) != null;
            default -> CharacterViewUtility.isNumber(text);
        };
    }

    void setValue(String key, String text) {

        if (!isValueValid(key, text))
            return;

        int curveSlot = resolveCurveSlot(key);

        if (curveSlot != EngineSetting.INDEX_NOT_FOUND) {
            recorderManager.setCurveAtPlayhead(curveSlot, text);
            return;
        }

        if (key.equals(RecorderSetting.RECORDER_ROW_KEYS_GRAPH)) {
            recorderManager.cycleGraphCurve(findGraphSlot(text) - recorderManager.getSelectedSlot());
            return;
        }

        if (key.startsWith(RecorderSetting.RECORDER_KEY_CLIP_CHANNEL_PREFIX)) {

            if (!getValueText(key).equalsIgnoreCase(text.trim()))
                cycle(key, 1);

            return;
        }

        RecordingInstance recordingInstance = recorderManager.getRecording();

        if (recordingInstance == null)
            return;

        if (setExportValue(key, text, recordingInstance.getExportStruct()))
            return;

        int laneIndex = Math.max(0, recorderManager.getSelectedLane());
        RecordingLaneStruct recordingLaneStruct = recordingInstance.getLane(laneIndex);
        RecordingClipInstance recordingClipInstance = findMusicClip();
        float number = CharacterViewUtility.parseNumber(text);

        switch (key) {
            case RecorderSetting.RECORDER_ROW_TEMPO -> recorderManager.setTempo(number);
            case RecorderSetting.RECORDER_ROW_BEATS_PER_BAR -> recorderManager.setMeter(Math.round(number),
                    recordingInstance.getBeatUnit());
            case RecorderSetting.RECORDER_ROW_BEAT_UNIT -> recorderManager.setMeter(recordingInstance.getBeatsPerBar(),
                    Math.round(number));
            case RecorderSetting.RECORDER_ROW_KEY_ROOT -> recorderManager.setKey(NoteUtility.parseNoteName(
                    text.trim() + RecorderSetting.RECORDER_ROW_KEY_OCTAVE), recordingInstance.getKeyScale());
            case RecorderSetting.RECORDER_ROW_KEY_SCALE -> recorderManager.setKey(recordingInstance.getKeyRoot(),
                    findScale(text));
            case RecorderSetting.RECORDER_ROW_LANE_NAME -> recorderManager.setLaneName(laneIndex, text.trim());
            case RecorderSetting.RECORDER_ROW_LANE_VOLUME -> recorderManager.setLaneVolume(laneIndex, number);
            case RecorderSetting.RECORDER_ROW_LANE_PAN -> recorderManager.setLanePan(laneIndex, number);
            case RecorderSetting.RECORDER_ROW_LANE_MUTED -> {
                if (isOn(text) != recordingLaneStruct.isMuted())
                    recorderManager.toggleLaneMute(laneIndex);
            }
            case RecorderSetting.RECORDER_ROW_LANE_SOLO -> {
                if (isOn(text) != recordingLaneStruct.isSolo())
                    recorderManager.toggleLaneSolo(laneIndex);
            }
            case RecorderSetting.RECORDER_ROW_CLIP_INSTRUMENT -> {
                if (recordingClipInstance != null)
                    replaceClip(
                            recordingClipInstance, findInstrument(text),
                            recordingClipInstance.getSongClip().getVolume(),
                            recordingClipInstance.getSongClip().getTranspose());
            }
            case RecorderSetting.RECORDER_ROW_CLIP_VOLUME -> {
                if (recordingClipInstance != null)
                    replaceClip(recordingClipInstance, recordingClipInstance.getSongClip().getInstrumentName(), number,
                            recordingClipInstance.getSongClip().getTranspose());
            }
            case RecorderSetting.RECORDER_ROW_CLIP_TRANSPOSE -> {
                if (recordingClipInstance != null)
                    replaceClip(
                            recordingClipInstance, recordingClipInstance.getSongClip().getInstrumentName(),
                            recordingClipInstance.getSongClip().getVolume(), Math.round(number));
            }
            case RecorderSetting.RECORDER_ROW_KEYS_TIME -> recorderManager.setKeyTime(number);
            case RecorderSetting.RECORDER_ROW_KEYS_VALUE -> recorderManager.setKeyValue(text);
            case RecorderSetting.RECORDER_ROW_KEYS_MODE -> recorderManager.setKeyMode(findKeyMode(text));
            default -> {
            }
        }
    }

    private boolean setExportValue(String key, String text, RecordingExportStruct recordingExportStruct) {

        float number = CharacterViewUtility.isNumber(text) ? CharacterViewUtility.parseNumber(text) : 0f;

        switch (key) {
            case RecorderSetting.RECORDER_KEY_CLIP_MUTE, RecorderSetting.RECORDER_KEY_SUPERSAMPLE -> {
                if (!getValueText(key).equalsIgnoreCase(text.trim()))
                    cycle(key, 1);
            }
            case RecorderSetting.RECORDER_KEY_FORMAT -> recorderManager.cycleFormat(
                    findFormat(text).ordinal() - recordingExportStruct.getFormat().ordinal());
            case RecorderSetting.RECORDER_KEY_RESOLUTION -> recorderManager.cycleResolution(
                    findIndex(RecorderSetting.RECORDER_EXPORT_HEIGHTS, text)
                            - findIndex(RecorderSetting.RECORDER_EXPORT_HEIGHTS, recordingExportStruct.getHeight()));
            case RecorderSetting.RECORDER_KEY_FRAME_RATE ->
                    recorderManager.cycleFrameRate(
                            findIndex(RecorderSetting.RECORDER_EXPORT_FRAME_RATES, text)
                                    - findIndex(
                                            RecorderSetting.RECORDER_EXPORT_FRAME_RATES,
                                            recordingExportStruct.getFrameRate()));
            case RecorderSetting.RECORDER_KEY_MOTION_BLUR -> recorderManager.cycleMotionBlur(
                    findIndex(RecorderSetting.RECORDER_EXPORT_MOTION_BLUR_SAMPLES, text)
                            - findIndex(RecorderSetting.RECORDER_EXPORT_MOTION_BLUR_SAMPLES,
                                    recordingExportStruct.getMotionBlurSamples()));
            case RecorderSetting.RECORDER_KEY_CLIP_RAMP -> {
                RecordingClipInstance selectedRecordingClipInstance = findSelectedClip();

                if (selectedRecordingClipInstance != null)
                    recorderManager.cycleClipTimeRamp(
                            findRamp(text) - findRamp(selectedRecordingClipInstance.getTimeRampSeconds()));
            }
            case RecorderSetting.RECORDER_KEY_CLIP_FILTER -> recorderManager.setClipFilter(text);
            case RecorderSetting.RECORDER_KEY_RANGE_START -> recorderManager.setRangeStartAt(number);
            case RecorderSetting.RECORDER_KEY_RANGE_END -> recorderManager.setRangeEndAt(number);
            default -> {
                return false;
            }
        }

        return true;
    }

    private int findIndex(int[] values, String text) {
        return CharacterViewUtility.isNumber(text)
                ? findIndex(values, Math.round(CharacterViewUtility.parseNumber(text)))
                : EngineSetting.INDEX_NOT_FOUND;
    }

    private int findIndex(int[] values, int value) {

        for (int i = 0; i < values.length; i++)
            if (values[i] == value)
                return i;

        return EngineSetting.INDEX_NOT_FOUND;
    }

    private int findRamp(String text) {
        return CharacterViewUtility.isNumber(text)
                ? findRamp(CharacterViewUtility.parseNumber(text))
                : EngineSetting.INDEX_NOT_FOUND;
    }

    private int findRamp(float seconds) {

        float[] ramps = RecorderSetting.RECORDER_TIME_RAMP_SECONDS;

        for (int i = 0; i < ramps.length; i++)
            if (ramps[i] == seconds)
                return i;

        return EngineSetting.INDEX_NOT_FOUND;
    }

    private VideoFormat findFormat(String text) {

        for (int i = 0; i < VideoFormat.VALUES.length; i++)
            if (VideoFormat.VALUES[i].getLabel().equalsIgnoreCase(text.trim()))
                return VideoFormat.VALUES[i];

        return null;
    }

    private CurveKeyMode findKeyMode(String text) {

        for (int i = 0; i < CurveKeyMode.VALUES.length; i++)
            if (RecorderSetting.RECORDER_KEY_MODE_LABELS[i].equalsIgnoreCase(text.trim()))
                return CurveKeyMode.VALUES[i];

        return null;
    }

    private NoteScale findScale(String text) {

        String wanted = text.replace(RecorderSetting.RECORDER_ROW_WORD_SEPARATOR, "").trim();

        for (int i = 0; i < NoteScale.VALUES.length; i++)
            if (toWords(NoteScale.VALUES[i]).equalsIgnoreCase(wanted))
                return NoteScale.VALUES[i];

        return null;
    }

    private String findInstrument(String text) {

        instrumentNames.clear();
        instrumentManager.collectInstrumentNames(instrumentNames);

        String wanted = text.trim();

        for (int i = 0; i < instrumentNames.size(); i++)
            if (instrumentNames.get(i).equalsIgnoreCase(wanted)
                    || CharacterViewUtility.toResourceLabel(instrumentNames.get(i)).equalsIgnoreCase(wanted))
                return instrumentNames.get(i);

        return null;
    }

    private boolean isOnOff(String text) {
        return text.trim().equalsIgnoreCase(RecorderSetting.RECORDER_ROW_VALUE_ON)
                || text.trim().equalsIgnoreCase(RecorderSetting.RECORDER_ROW_VALUE_OFF);
    }

    private boolean isOn(String text) {
        return text.trim().equalsIgnoreCase(RecorderSetting.RECORDER_ROW_VALUE_ON);
    }

    // Clip \\

    private void replaceClip(
            RecordingClipInstance recordingClipInstance,
            String instrumentName,
            float volume,
            int transpose) {

        SongClipStruct codecSongClipStruct = recordingClipInstance.getSongClip();

        recorderManager.replaceSongClip(recordingClipInstance, new SongClipStruct(
                codecSongClipStruct.getKind(),
                codecSongClipStruct.getLane(),
                codecSongClipStruct.getStart(),
                codecSongClipStruct.getLength(),
                codecSongClipStruct.getOffset(),
                codecSongClipStruct.isMuted(),
                Math.clamp(CharacterViewUtility.round(volume), 0f, 1f),
                Math.clamp(transpose, -MusicSetting.SONG_CLIP_MAX_TRANSPOSE, MusicSetting.SONG_CLIP_MAX_TRANSPOSE),
                instrumentName,
                codecSongClipStruct.getNotes(),
                codecSongClipStruct.getSongName(),
                codecSongClipStruct.getSoundName()));
    }
}
