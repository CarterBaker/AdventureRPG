package editor.bootstrap.recorderpipeline.recordermanager;

import application.bootstrap.menupipeline.element.DimensionValueStruct;
import application.bootstrap.menupipeline.element.DimensionVector2Struct;
import application.bootstrap.menupipeline.element.ElementInstance;
import application.bootstrap.menupipeline.menu.MenuInstance;
import application.bootstrap.menupipeline.menumanager.MenuManager;
import editor.bootstrap.recorderpipeline.RecorderSetting;
import editor.bootstrap.recorderpipeline.recording.RecorderDragKind;
import editor.bootstrap.recorderpipeline.recording.RecorderMarkPoolStruct;
import editor.bootstrap.recorderpipeline.recording.RecorderNodeKind;
import editor.bootstrap.recorderpipeline.recording.RecorderPlayheadStruct;
import editor.bootstrap.recorderpipeline.recording.RecordingBodyTrackStruct;
import editor.bootstrap.recorderpipeline.recording.RecordingClipInstance;
import editor.bootstrap.recorderpipeline.recording.RecordingCurveStruct;
import editor.bootstrap.recorderpipeline.recording.RecordingCurveTrackStruct;
import editor.bootstrap.recorderpipeline.recording.RecordingDragStruct;
import editor.bootstrap.recorderpipeline.recording.RecordingKeySelectionStruct;
import editor.bootstrap.recorderpipeline.recording.RecordingNodeStruct;
import editor.bootstrap.recorderpipeline.recording.RecordingSoundTrackStruct;
import editor.bootstrap.recorderpipeline.recording.RecordingViewStruct;
import engine.root.EngineSetting;
import engine.root.SystemPackage;
import it.unimi.dsi.fastutil.ints.IntArrayList;
import it.unimi.dsi.fastutil.objects.ObjectArrayList;

public class RecorderKeysSystem extends SystemPackage {

    /*
     * Fills the Keys tab with the layer picked in the Layers tab, of the take
     * the selected clip plays. A track's layer is a row for every value it
     * holds and, for a character, a row of its movement and one of its
     * gestures, every row's strip showing its keys or nodes across the stretch
     * of the timeline in view. An animation clip's layer is a dope sheet, as
     * Blender's lists one: a summary row for every bone and morph it keys,
     * marking every key of any of its values, and under the one picked a row
     * for each of its values, its keys picked one by one; the values are also
     * listed in the Properties tab and the one shown drawn on the Keys Graph.
     * The Sounds layer is a row for each sound it names with a bar for every
     * time it is heard, the selected one marked and following the cursor while
     * it is dragged. Every key selected on any curve is marked, on its value's
     * row and on its summary row, and a box drawn across the rows is drawn
     * over them. The tab is drawn again when the recorder's revision, its keys
     * or its view move; keys being dragged move only the selected marks, a
     * sound carried only its bar, a box only its sides, and the playhead
     * follows every frame from positions built once.
     */

    // Internal
    private MenuManager menuManager;
    private RecorderManager recorderManager;
    private RecorderRowSystem recorderRowSystem;

    // Menus
    private MenuInstance menuInstance;
    private ElementInstance elementInstance;
    private ElementInstance keyAreaElementInstance;
    private RecorderPlayheadStruct recorderPlayheadStruct;

    // Strips
    private boolean[] stepTaken;
    private boolean[] stepSelected;
    private int[] stepSlot;
    private int[] stepKey;

    // Selected
    private ObjectArrayList<ElementInstance> selectedDiamonds;
    private ObjectArrayList<RecordingCurveTrackStruct> selectedDiamondTracks;
    private IntArrayList selectedDiamondSlots;
    private IntArrayList selectedDiamondKeys;
    private ElementInstance selectedSoundBarElementInstance;

    // Box
    private RecorderMarkPoolStruct recorderMarkPoolStruct;

    // State
    private int shownRevision;
    private int shownKeysRevision;
    private int shownViewRevision;
    private int shownCurveRevision;
    private float shownViewStart;
    private float shownViewSpan;

    // Internal \\

    @Override
    protected void create() {

        // Strips
        this.stepTaken = new boolean[RecorderSetting.TIMELINE_STEPS + 1];
        this.stepSelected = new boolean[RecorderSetting.TIMELINE_STEPS + 1];
        this.stepSlot = new int[RecorderSetting.TIMELINE_STEPS + 1];
        this.stepKey = new int[RecorderSetting.TIMELINE_STEPS + 1];

        // Selected
        this.selectedDiamonds = new ObjectArrayList<>();
        this.selectedDiamondTracks = new ObjectArrayList<>();
        this.selectedDiamondSlots = new IntArrayList();
        this.selectedDiamondKeys = new IntArrayList();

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
        this.elementInstance = recorderRowSystem.requireEntryPoint(RecorderSetting.ENTRY_KEYS_TITLE);
        this.recorderPlayheadStruct = new RecorderPlayheadStruct(
                recorderRowSystem.requireEntryPoint(RecorderSetting.ENTRY_KEYS_PLAYHEAD));

        recorderRowSystem.requireEntryPoint(RecorderSetting.RECORDER_ENTRY_KEY_ROWS);
        this.keyAreaElementInstance = recorderRowSystem.requireEntryPoint(RecorderSetting.RECORDER_ENTRY_KEY_STRIPS);

        // Box
        this.recorderMarkPoolStruct =
                new RecorderMarkPoolStruct(RecorderSetting.TEMPLATE_GRAPH_BOX, keyAreaElementInstance);
    }

    // Update \\

    @Override
    protected void update() {

        if (isStale())
            refreshKeys();
        else if (recorderManager.getCurveRevision() != shownCurveRevision)
            refreshCurve();

        recorderRowSystem.placePlayhead(recorderPlayheadStruct);
    }

    private boolean isStale() {

        RecordingViewStruct recordingViewStruct = recorderManager.getView();

        return recorderManager.getRevision() != shownRevision
                || recorderManager.getKeysRevision() != shownKeysRevision
                || recorderManager.getViewRevision() != shownViewRevision
                || recordingViewStruct.getStart() != shownViewStart
                || recordingViewStruct.getSpan() != shownViewSpan;
    }

    // Refresh \\

    private void refreshKeys() {

        RecordingViewStruct recordingViewStruct = recorderManager.getView();

        this.shownRevision = recorderManager.getRevision();
        this.shownKeysRevision = recorderManager.getKeysRevision();
        this.shownViewRevision = recorderManager.getViewRevision();
        this.shownCurveRevision = recorderManager.getCurveRevision();
        this.shownViewStart = recordingViewStruct.getStart();
        this.shownViewSpan = recordingViewStruct.getSpan();
        recorderPlayheadStruct.forget();

        RecordingClipInstance recordingClipInstance = recorderManager.getKeyClip();

        elementInstance.setFontText(recordingClipInstance != null && recordingClipInstance.getTake() != null
                ? String.format(RecorderSetting.FORMAT_KEYS_TITLE, resolveLayerLabel())
                : RecorderSetting.TEXT_KEYS_TITLE);

        refreshRows(recordingClipInstance);
        placeBox();
    }

    private void refreshCurve() {

        this.shownCurveRevision = recorderManager.getCurveRevision();

        moveSelectedDiamonds(recorderManager.getKeyClip());
        moveSelectedSoundBar();
        placeBox();
    }

    private void placeBox() {

        RecordingDragStruct recordingDragStruct = recorderManager.getDrag();
        float width = keyAreaElementInstance.getComputedW();
        float height = keyAreaElementInstance.getComputedH();

        recorderMarkPoolStruct.begin();

        if (recordingDragStruct.getKind() == RecorderDragKind.KEYS_BOX && recordingDragStruct.isMoved() && width > 0f
                && height > 0f) {

            RecordingViewStruct recordingViewStruct = recorderManager.getView();
            float bottom = keyAreaElementInstance.getComputedTop();

            recorderRowSystem.placeBox(recorderMarkPoolStruct,
                    Math.clamp(recordingViewStruct.toFraction(recordingDragStruct.getPressTime()) * width, 0f, width),
                    Math.clamp(recordingDragStruct.getPressY() - bottom, 0f, height),
                    Math.clamp(recordingViewStruct.toFraction(recordingDragStruct.getReachTime()) * width, 0f, width),
                    Math.clamp(recordingDragStruct.getReachY() - bottom, 0f, height));
        }

        recorderRowSystem.setAsideUnused(recorderMarkPoolStruct);
    }

    private String resolveLayerLabel() {

        int layer = recorderManager.getKeyLayer();

        if (layer == RecorderSetting.RECORDER_KEY_TRACK_SOUNDS)
            return RecorderSetting.TEXT_LAYER_SOUNDS;

        return layer >= 0 && layer < recorderManager.getKeyTracks().size()
                ? recorderManager.getKeyTracks().get(layer).getTrackLabel()
                : RecorderSetting.TEXT_LAYER_NONE;
    }

    // Rows \\

    private void refreshRows(RecordingClipInstance recordingClipInstance) {

        menuManager.ejectAll(menuInstance, RecorderSetting.RECORDER_ENTRY_KEY_ROWS);
        selectedDiamonds.clear();
        selectedDiamondTracks.clear();
        selectedDiamondSlots.clear();
        selectedDiamondKeys.clear();
        this.selectedSoundBarElementInstance = null;

        if (recordingClipInstance == null) {
            recorderRowSystem.injectText(RecorderSetting.RECORDER_ENTRY_KEY_ROWS, RecorderSetting.TEXT_KEYS_NO_CLIP);
            return;
        }

        ObjectArrayList<RecordingCurveTrackStruct> tracks = recorderManager.getKeyTracks();
        RecordingSoundTrackStruct recordingSoundTrackStruct = recorderManager.getKeySoundTrack();
        int layer = recorderManager.getKeyLayer();

        if (tracks.isEmpty() && recordingSoundTrackStruct == null) {
            recorderRowSystem.injectText(RecorderSetting.RECORDER_ENTRY_KEY_ROWS, RecorderSetting.TEXT_KEYS_NO_TRACKS);
            return;
        }

        if (layer == RecorderSetting.RECORDER_KEY_TRACK_SOUNDS && recordingSoundTrackStruct != null)
            injectSounds(recordingSoundTrackStruct, recordingClipInstance);
        else if (recorderManager.isDopeSheet())
            injectDopeSheet(tracks, layer, recordingClipInstance);
        else if (layer >= 0 && layer < tracks.size())
            injectTrack(tracks.get(layer), layer, recordingClipInstance);
        else
            recorderRowSystem.injectText(RecorderSetting.RECORDER_ENTRY_KEY_ROWS, RecorderSetting.TEXT_KEYS_PICK_LAYER);
    }

    private void injectTrack(
            RecordingCurveTrackStruct recordingCurveTrackStruct,
            int trackIndex,
            RecordingClipInstance recordingClipInstance) {

        if (recordingCurveTrackStruct instanceof RecordingBodyTrackStruct recordingBodyTrackStruct) {
            injectNodes(injectRow(RecorderSetting.TEMPLATE_KEY_NODE_ROW, RecorderSetting.TEXT_ROW_MOVEMENT,
                    toRowKey(trackIndex, RecorderSetting.RECORDER_KEY_ROW_MOVEMENT)), recordingBodyTrackStruct,
                    RecorderNodeKind.MOVEMENT);
            injectNodes(injectRow(RecorderSetting.TEMPLATE_KEY_NODE_ROW, RecorderSetting.TEXT_ROW_GESTURES,
                    toRowKey(trackIndex, RecorderSetting.RECORDER_KEY_ROW_GESTURES)), recordingBodyTrackStruct,
                    RecorderNodeKind.GESTURE);
        }

        injectCurveRows(recordingCurveTrackStruct, trackIndex, recordingClipInstance, RecorderSetting.FORMAT_CURVE_ROW);
    }

    private void injectCurveRows(
            RecordingCurveTrackStruct recordingCurveTrackStruct,
            int trackIndex,
            RecordingClipInstance recordingClipInstance,
            String labelFormat) {
        for (int slot = 0; slot < recordingCurveTrackStruct.getCurveCount(); slot++) {

            boolean shown =
                    recordingCurveTrackStruct == recorderManager.getSelectedTrack()
                    && slot == recorderManager.getSelectedSlot();
            ElementInstance elementInstance = injectRow(
                    shown ? RecorderSetting.TEMPLATE_KEY_CURVE_ROW_SELECTED : RecorderSetting.TEMPLATE_KEY_CURVE_ROW,
                    String.format(labelFormat, recordingCurveTrackStruct.getCurveLabel(slot)),
                    toRowKey(trackIndex, slot));

            if (recordingCurveTrackStruct.hasCurve(slot))
                injectKeys(elementInstance, recordingClipInstance, recordingCurveTrackStruct, slot);
        }
    }

    private void injectDopeSheet(
            ObjectArrayList<RecordingCurveTrackStruct> tracks,
            int layer,
            RecordingClipInstance recordingClipInstance) {
        for (int i = 0; i < tracks.size(); i++) {

            RecordingCurveTrackStruct recordingCurveTrackStruct = tracks.get(i);
            ElementInstance elementInstance = injectRow(
                    i == layer ? RecorderSetting.TEMPLATE_KEY_CURVE_ROW_SELECTED
                    : RecorderSetting.TEMPLATE_KEY_NODE_ROW,
                    recordingCurveTrackStruct.getTrackLabel(),
                    toRowKey(i, RecorderSetting.RECORDER_KEY_ROW_SUMMARY));

            injectSummaryKeys(elementInstance, recordingClipInstance, recordingCurveTrackStruct);

            if (i == layer)
                injectCurveRows(
                recordingCurveTrackStruct, i, recordingClipInstance, RecorderSetting.FORMAT_CHANNEL_ROW);
        }
    }

    private void injectSummaryKeys(
            ElementInstance elementInstance,
            RecordingClipInstance recordingClipInstance,
            RecordingCurveTrackStruct recordingCurveTrackStruct) {

        RecordingKeySelectionStruct recordingKeySelectionStruct = recorderManager.getKeySelection();

        clearSteps();

        for (int slot = 0; slot < recordingCurveTrackStruct.getCurveCount(); slot++) {

            if (!recordingCurveTrackStruct.hasCurve(slot))
                continue;

            RecordingCurveStruct recordingCurveStruct = recordingCurveTrackStruct.getCurve(slot);
            int selectedEntry = recordingKeySelectionStruct.findFirstOn(recordingCurveTrackStruct, slot);

            for (int i = 0; i < recordingCurveStruct.size(); i++) {

                boolean selected = recordingKeySelectionStruct.isAt(selectedEntry, recordingCurveTrackStruct, slot, i);

                if (selected)
                    selectedEntry++;

                int step = resolveKeyStep(recordingClipInstance, recordingCurveStruct.getTime(i));

                if (step == EngineSetting.INDEX_NOT_FOUND || stepTaken[step] && (!selected || stepSelected[step]))
                    continue;

                stepTaken[step] = true;
                stepSelected[step] = selected;
                stepSlot[step] = slot;
                stepKey[step] = i;
            }
        }

        for (int step = 0; step < stepTaken.length; step++) {

            if (!stepTaken[step])
                continue;

            ElementInstance diamondElementInstance = injectDiamond(elementInstance, stepSelected[step]
                    ? RecorderSetting.TEMPLATE_KEY_DIAMOND_SELECTED
                    : RecorderSetting.TEMPLATE_KEY_DIAMOND, step);

            if (stepSelected[step])
                keepSelectedDiamond(diamondElementInstance, recordingCurveTrackStruct, stepSlot[step], stepKey[step]);
        }
    }

    private void keepSelectedDiamond(
            ElementInstance elementInstance,
            RecordingCurveTrackStruct recordingCurveTrackStruct,
            int slot,
            int key) {

        selectedDiamonds.add(elementInstance);
        selectedDiamondTracks.add(recordingCurveTrackStruct);
        selectedDiamondSlots.add(slot);
        selectedDiamondKeys.add(key);
    }

    private ElementInstance injectRow(String template, String label, String rowKey) {

        ElementInstance elementInstance =
                menuManager.inject(menuInstance, RecorderSetting.RECORDER_ENTRY_KEY_ROWS, template);
        ElementInstance nameElementInstance = elementInstance.findChildById(RecorderSetting.ELEMENT_KEY_NAME);
        ElementInstance stripElementInstance =
                elementInstance.findChildById(RecorderSetting.RECORDER_ELEMENT_KEY_STRIP);

        nameElementInstance.setActionArgOverride(rowKey);
        nameElementInstance.findChildById(RecorderSetting.ELEMENT_ROW_LABEL).setFontText(label);
        stripElementInstance.setOnDragArgOverride(rowKey);

        return stripElementInstance;
    }

    private String toRowKey(int trackIndex, int row) {
        return trackIndex + RecorderSetting.RECORDER_KEY_ROW_SEPARATOR + row;
    }

    private void injectKeys(
            ElementInstance stripElementInstance,
            RecordingClipInstance recordingClipInstance,
            RecordingCurveTrackStruct recordingCurveTrackStruct,
            int slot) {

        RecordingKeySelectionStruct recordingKeySelectionStruct = recorderManager.getKeySelection();
        RecordingCurveStruct recordingCurveStruct = recordingCurveTrackStruct.getCurve(slot);
        int selectedEntry = recordingKeySelectionStruct.findFirstOn(recordingCurveTrackStruct, slot);

        clearSteps();

        for (int i = 0; i < recordingCurveStruct.size(); i++) {

            boolean selected = recordingKeySelectionStruct.isAt(selectedEntry, recordingCurveTrackStruct, slot, i);

            if (selected)
                selectedEntry++;

            int step = resolveKeyStep(recordingClipInstance, recordingCurveStruct.getTime(i));

            if (step == EngineSetting.INDEX_NOT_FOUND || !selected && stepTaken[step])
                continue;

            stepTaken[step] = true;

            ElementInstance elementInstance = injectDiamond(stripElementInstance, selected
                    ? RecorderSetting.TEMPLATE_KEY_DIAMOND_SELECTED
                    : RecorderSetting.TEMPLATE_KEY_DIAMOND, step);

            if (selected)
                keepSelectedDiamond(elementInstance, recordingCurveTrackStruct, slot, i);
        }
    }

    private ElementInstance injectDiamond(ElementInstance elementInstance, String template, int step) {

        DimensionVector2Struct dimensionVector2Struct = recorderRowSystem.getStepPosition(step);

        return menuManager.inject(elementInstance, template, diamond -> {
            diamond.setPositionOverride(dimensionVector2Struct);
            diamond.setRotation(RecorderSetting.KEY_DIAMOND_DEGREES);
        });
    }

    private void moveSelectedDiamonds(RecordingClipInstance recordingClipInstance) {

        if (recordingClipInstance == null)
            return;

        for (int i = 0; i < selectedDiamonds.size(); i++) {

            RecordingCurveTrackStruct recordingCurveTrackStruct = selectedDiamondTracks.get(i);
            int slot = selectedDiamondSlots.getInt(i);
            int key = selectedDiamondKeys.getInt(i);

            if (!recordingCurveTrackStruct.hasCurve(slot) || key >= recordingCurveTrackStruct.getCurve(slot).size())
                continue;

            int step = resolveKeyStep(recordingClipInstance, recordingCurveTrackStruct.getCurve(slot).getTime(key));

            selectedDiamonds.get(i).setPositionOverride(step == EngineSetting.INDEX_NOT_FOUND
                    ? recorderRowSystem.getHiddenPosition()
                    : recorderRowSystem.getStepPosition(step));
        }
    }

    private int resolveKeyStep(RecordingClipInstance recordingClipInstance, float takeTime) {

        float time = recordingClipInstance.toTimelineTime(takeTime);
        RecordingViewStruct recordingViewStruct = recorderManager.getView();

        if (!recordingViewStruct.contains(time))
            return EngineSetting.INDEX_NOT_FOUND;

        return recorderRowSystem.toViewStep(time);
    }

    private void clearSteps() {
        for (int i = 0; i < stepTaken.length; i++) {
            stepTaken[i] = false;
            stepSelected[i] = false;
        }
    }

    private void injectNodes(
            ElementInstance elementInstance,
            RecordingBodyTrackStruct recordingBodyTrackStruct,
            RecorderNodeKind kind) {

        ObjectArrayList<RecordingNodeStruct> nodes = recorderManager.getNodes();
        RecordingViewStruct recordingViewStruct = recorderManager.getView();
        int clipIndex = recorderManager.getSelectedClip();

        for (int i = 0; i < nodes.size(); i++) {

            RecordingNodeStruct recordingNodeStruct = nodes.get(i);

            if (recordingNodeStruct.getClipIndex() != clipIndex
                    || recordingNodeStruct.getTrack() != recordingBodyTrackStruct
                    || recordingNodeStruct.getKind() != kind
                    || recordingNodeStruct.getEnd() <= recordingViewStruct.getStart()
                    || recordingNodeStruct.getStart() >= recordingViewStruct.getEnd())
                continue;

            int fromStep = recorderRowSystem.toViewStep(recordingNodeStruct.getStart());
            int steps = recorderRowSystem.toViewStep(recordingNodeStruct.getEnd()) - fromStep;

            if (steps <= 0)
                continue;

            boolean selected = i == recorderManager.getSelectedNode();
            String template = kind == RecorderNodeKind.MOVEMENT
                    ? selected ? RecorderSetting.TEMPLATE_KEY_MOVEMENT_SELECTED : RecorderSetting.TEMPLATE_KEY_MOVEMENT
                    : selected ? RecorderSetting.TEMPLATE_KEY_GESTURE_SELECTED : RecorderSetting.TEMPLATE_KEY_GESTURE;

            injectBar(elementInstance, template, fromStep, steps, recordingNodeStruct.getLabel());
        }
    }

    private ElementInstance injectBar(
            ElementInstance elementInstance,
            String template,
            int fromStep,
            int steps,
            String label) {

        DimensionVector2Struct dimensionVector2Struct = recorderRowSystem.getStepPosition(fromStep);
        DimensionVector2Struct sizeDimensionVector2Struct = new DimensionVector2Struct(
                DimensionValueStruct.ofPercent(recorderRowSystem.toStepPercent(steps)),
                DimensionValueStruct.ofAbsolute(RecorderSetting.KEY_NODE_PIXELS));
        ElementInstance barElementInstance = menuManager.inject(elementInstance, template, injected -> {
            injected.setPositionOverride(dimensionVector2Struct);
            injected.setSizeOverride(sizeDimensionVector2Struct);
        });

        barElementInstance.findChildById(RecorderSetting.ELEMENT_NODE_LABEL).setFontText(label);

        return barElementInstance;
    }

    // Sounds \\

    private void injectSounds(
            RecordingSoundTrackStruct recordingSoundTrackStruct,
            RecordingClipInstance recordingClipInstance) {
        for (int nameIndex = 0; nameIndex < recordingSoundTrackStruct.getSoundNames().size(); nameIndex++)
            injectSoundRow(recordingSoundTrackStruct, recordingClipInstance, nameIndex);
    }

    private void injectSoundRow(
            RecordingSoundTrackStruct recordingSoundTrackStruct,
            RecordingClipInstance recordingClipInstance,
            int nameIndex) {

        ElementInstance elementInstance = injectRow(
                RecorderSetting.TEMPLATE_KEY_NODE_ROW,
                String.format(RecorderSetting.FORMAT_SOUND_ROW,
                        recordingSoundTrackStruct.getSoundNames().get(nameIndex),
                        recorderManager.countSounds(nameIndex)),
                toRowKey(RecorderSetting.RECORDER_KEY_TRACK_SOUNDS, nameIndex));
        RecordingViewStruct recordingViewStruct = recorderManager.getView();
        int selectedSound = recorderManager.getSelectedSound();
        int coveredStep = EngineSetting.INDEX_NOT_FOUND;

        for (int i = 0; i < recordingSoundTrackStruct.size(); i++) {

            if (recordingSoundTrackStruct.getNameIndex(i) != nameIndex
                    || !recorderManager.isSoundHeardIn(recordingClipInstance, i))
                continue;

            float start =
                    Math.max(
                    recordingClipInstance.toTimelineTime(recordingSoundTrackStruct.getTime(i)),
                    recordingClipInstance.getStart());
            float end =
                    Math.min(
                    recordingClipInstance.toTimelineTime(
                    recordingSoundTrackStruct.getTime(i) + recordingSoundTrackStruct.getDuration(i)),
                    recordingClipInstance.getEnd());

            if (end <= recordingViewStruct.getStart() || start >= recordingViewStruct.getEnd())
                continue;

            int fromStep = Math.min(recorderRowSystem.toViewStep(start), RecorderSetting.TIMELINE_STEPS - 1);
            int toStep = Math.max(fromStep + 1, recorderRowSystem.toViewStep(end));
            boolean selected = i == selectedSound;

            if (!selected && toStep <= coveredStep)
                continue;

            coveredStep = Math.max(coveredStep, toStep);

            ElementInstance barElementInstance = injectBar(elementInstance, selected
                    ? RecorderSetting.TEMPLATE_KEY_GESTURE_SELECTED
                    : RecorderSetting.TEMPLATE_KEY_GESTURE, fromStep, toStep - fromStep, RecorderSetting.TEXT_EMPTY);

            if (selected)
                this.selectedSoundBarElementInstance = barElementInstance;
        }
    }

    private void moveSelectedSoundBar() {

        RecordingDragStruct recordingDragStruct = recorderManager.getDrag();

        if (selectedSoundBarElementInstance == null || recordingDragStruct.getKind() != RecorderDragKind.SOUND_EVENT
                || !recordingDragStruct.isMoved())
            return;

        float landing = recordingDragStruct.getLandingStart();

        selectedSoundBarElementInstance.setPositionOverride(recorderManager.getView().contains(landing)
                ? recorderRowSystem.getStepPosition(
                        Math.min(recorderRowSystem.toViewStep(landing), RecorderSetting.TIMELINE_STEPS - 1))
                : recorderRowSystem.getHiddenPosition());
    }
}
