package editor.bootstrap.editormenupipeline.editormenueventsmanager.menus;

import application.bootstrap.menupipeline.MenuSetting;
import application.bootstrap.menupipeline.element.ElementInstance;
import application.bootstrap.menupipeline.menu.MenuInstance;
import application.bootstrap.soundpipeline.soundmanager.SoundManager;
import application.kernel.inputpipeline.inputmanager.InputManager;
import application.kernel.windowpipeline.window.WindowInstance;
import application.kernel.windowpipeline.windowmanager.WindowManager;
import editor.bootstrap.editormenupipeline.EditorMenuSetting;
import editor.bootstrap.recorderpipeline.RecorderSetting;
import editor.bootstrap.recorderpipeline.recordermanager.RecorderManager;
import editor.bootstrap.recorderpipeline.recording.RecorderClipEdge;
import editor.bootstrap.recorderpipeline.recording.RecorderDragKind;
import editor.bootstrap.recorderpipeline.recording.RecordingDragStruct;
import editor.bootstrap.shortcutpipeline.shortcutmanager.ShortcutManager;
import editor.bootstrap.soundlibrarypipeline.soundlibrarymanager.SoundLibraryManager;
import editor.bootstrap.transitionpipeline.transitionmanager.TransitionManager;
import engine.input.Buttons;
import engine.input.Input;
import engine.root.BranchPackage;
import engine.root.EngineSetting;
import it.unimi.dsi.fastutil.objects.ObjectArrayList;

public class RecorderBranch extends BranchPackage {

    /*
     * Menu event handlers for the Recorder tabs — the transport, the Timeline, the Keys and the Keys Graph — and the
     * Tools tab's actions on them, each the same key its shortcut runs. Every action works on the one recorder all tabs
     * share. The File menu makes a media file of the name typed, copies the open one under another and deletes it once
     * its name is typed back; a media file pressed in the Palette tab is picked up and laid nested in the open one when
     * let go over the Timeline's lanes, or opened when let go where it was pressed. The lane strips select, mute and
     * solo their lanes, the Properties rows step, cycle and take typed values, and the File menu's Export sends a video
     * through the export dialog and exports music at once; Export MIDI writes the music among the player's songs. Play
     * loops round the range while the Loop switch is on. The range's ends are set at the playhead, and Back returns to
     * the recording the open one was opened inside. A note pressed in the Note Library is picked up and laid as a note
     * clip the same way. Nest Selection names its new recording through the name dialog. Takes are named through the
     * text dialog, and deleting a take asks for its name to be typed back. Dragging along the ruler moves the playhead
     * to the moment under the cursor. A take pressed in the Palette tab is picked up, and letting go over the lanes
     * lays it there, or where it was pressed picks it; the take picked is laid at the playhead, renamed or deleted by
     * the take actions. A sound pressed in the sound library is picked up and laid as a take of its own over the lanes
     * of whichever Recorder tab the cursor is let go above, in any window, or let go over the rows of a Keys tab is
     * added to the take shown there at the moment under the cursor; a transition pressed in the transitions tool is
     * picked up the same way and laid on the clip edge of whichever Recorder tab's lanes it is let go over. A press on
     * the lanes is handed to the recorder once, where it began, to take hold of a clip's edge, a node, a clip or the
     * empty lanes; letting go trims, retimes, moves or scrolls, and a press that never travels selects instead, or on
     * an empty lane moves the playhead there. Holding Shift lets a drag go free of the timeline's edges. Every modifier
     * a drag or the wheel reads is a held shortcut, resolved once from its name, so each is bound in the Recorder's
     * shortcut file. While the Cut tool is chosen, the recorder is told every frame where it would cut with the pointer
     * over the lanes. The wheel over the lanes, the ruler, the Keys rows' strips or the Keys graph zooms about the
     * pointer, and with Shift, or scrolled sideways, moves the view along; with Ctrl on the graph it zooms the graph's
     * values, and over the Keys rows' names it scrolls the rows. On the Keys tab a name selects its curve, a press on a
     * row's strip or on the graph is handed to the recorder once to take hold of a key, a handle or a node, or on
     * nothing to scroll the view as it travels; a press on nothing boxes keys across every row or the graph, with Shift
     * to add them, with Ctrl to take them away, and the pan button drags the rows' or the graph's view along; a sound's
     * bar on the Sounds layer is selected and dragged along its row to retime it, and its volume, pitch and length are
     * typed in the text dialog, while the Sound Library's selection is what a sound is added from or replaced with; a
     * selected transition's length is typed the same way, and the transitions tool's selection is what one is laid from
     * or replaced with. The value under the cursor on the graph is read from the span of values it shows. On the Assets
     * pane a section's head opens or closes it. The drag is read from the window the press began in until the button is
     * let go. Rows hand back the index of the take they show, Keys rows their track's place and what they show, section
     * heads their section, and setting rows the key of what they change. Exporting goes through the export dialog,
     * which holds the editor until the video is finished. Deleting removes whatever is selected, keys before a sound
     * before a transition before a node before a clip.
     */

    // Internal
    private RecorderManager recorderManager;
    private NameDialogBranch nameDialogBranch;
    private ExportDialogBranch exportDialogBranch;
    private InputManager inputManager;
    private WindowManager windowManager;
    private ShortcutManager shortcutManager;
    private SoundManager soundManager;
    private SoundLibraryManager soundLibraryManager;
    private TransitionManager transitionManager;

    // Shortcuts
    private int freeDragShortcutID;
    private int scrollViewShortcutID;
    private int zoomValuesShortcutID;
    private int extendSelectionShortcutID;
    private int subtractSelectionShortcutID;

    // Scroll
    private ElementInstance elementInstance;
    private ElementInstance laneScrollElementInstance;
    private float pressScroll;

    // Internal \\

    @Override
    protected void get() {

        this.recorderManager = get(RecorderManager.class);
        this.nameDialogBranch = get(NameDialogBranch.class);
        this.exportDialogBranch = get(ExportDialogBranch.class);
        this.inputManager = get(InputManager.class);
        this.windowManager = get(WindowManager.class);
        this.shortcutManager = get(ShortcutManager.class);
        this.soundManager = get(SoundManager.class);
        this.soundLibraryManager = get(SoundLibraryManager.class);
        this.transitionManager = get(TransitionManager.class);
    }

    @Override
    protected void start() {

        // Shortcuts
        this.freeDragShortcutID = shortcutManager.getShortcutIDFromShortcutName(
                EditorMenuSetting.RECORDER_SHORTCUT_FREE_DRAG);
        this.scrollViewShortcutID = shortcutManager.getShortcutIDFromShortcutName(
                EditorMenuSetting.RECORDER_SHORTCUT_SCROLL_VIEW);
        this.zoomValuesShortcutID = shortcutManager.getShortcutIDFromShortcutName(
                EditorMenuSetting.RECORDER_SHORTCUT_ZOOM_VALUES);
        this.extendSelectionShortcutID = shortcutManager.getShortcutIDFromShortcutName(
                EditorMenuSetting.RECORDER_SHORTCUT_EXTEND_SELECTION);
        this.subtractSelectionShortcutID = shortcutManager.getShortcutIDFromShortcutName(
                EditorMenuSetting.RECORDER_SHORTCUT_SUBTRACT_SELECTION);
    }

    @Override
    protected void update() {

        updateDrag();
        hoverCut();
        scrollTimeline();
        panTimeline();
    }

    private void updateDrag() {

        RecordingDragStruct recordingDragStruct = recorderManager.getDrag();

        if (!recordingDragStruct.isActive())
            return;

        if (!windowManager.getWindows().contains(recordingDragStruct.getWindow())) {
            recorderManager.cancelDrag();
            return;
        }

        int button = recordingDragStruct.getKind().isPanned() ? EditorMenuSetting.RECORDER_BUTTON_PAN : Buttons.LEFT;

        if (!inputManager.getRawInput(recordingDragStruct.getWindow()).isMouseDown(button))
            recorderManager.endDrag();
    }

    private void hoverCut() {

        if (!recorderManager.isCutting())
            return;

        WindowInstance windowInstance = windowManager.getHoveredWindow();
        MenuInstance menuInstance =
                windowInstance != null ? findMenu(windowInstance, RecorderSetting.RECORDER_TIMELINE_MENU) : null;
        ElementInstance elementInstance =
                menuInstance != null ? menuInstance.getEntryPoint(RecorderSetting.RECORDER_ENTRY_CLIP_LANES) : null;

        if (recorderManager.getDrag().isActive() || !recorderManager.hasRecording() || elementInstance == null
                || elementInstance.getComputedW() <= 0f || elementInstance.getComputedH() <= 0f
                || !isUnderCursor(windowInstance, elementInstance)) {
            recorderManager.clearCutHover();
            return;
        }

        recorderManager.hoverCut(
                resolveTime(windowInstance, elementInstance),
                resolveLane(windowInstance, elementInstance),
                resolveSecondsPerPixel(elementInstance),
                isSnapping(windowInstance));
    }

    private void scrollTimeline() {

        WindowInstance windowInstance = windowManager.getHoveredWindow();

        if (windowInstance == null)
            return;

        Input rawInput = inputManager.getRawInput(windowInstance);
        float wheel = rawInput.getScrollY();
        float sideways = rawInput.getScrollX();

        if (wheel == 0f && sideways == 0f)
            return;

        MenuInstance menuInstance = findMenu(windowInstance, RecorderSetting.RECORDER_TIMELINE_MENU);
        MenuInstance keysMenuInstance = findMenu(windowInstance, RecorderSetting.RECORDER_KEYS_MENU);
        MenuInstance graphMenuInstance = findMenu(windowInstance, RecorderSetting.RECORDER_KEY_GRAPH_MENU);

        if (menuInstance == null && keysMenuInstance == null && graphMenuInstance == null)
            return;

        ElementInstance elementInstance = findEntry(menuInstance, RecorderSetting.RECORDER_ENTRY_CLIP_LANES);
        ElementInstance rulerElementInstance = findEntry(menuInstance, RecorderSetting.RECORDER_ENTRY_RULER);
        ElementInstance graphElementInstance = findEntry(graphMenuInstance, RecorderSetting.RECORDER_ENTRY_KEY_GRAPH);
        ElementInstance keyRowsElementInstance = findEntry(keysMenuInstance, RecorderSetting.RECORDER_ENTRY_KEY_ROWS);
        ElementInstance keyStripsElementInstance =
                findEntry(keysMenuInstance, RecorderSetting.RECORDER_ENTRY_KEY_STRIPS);
        boolean overGraph = isUnderCursor(windowInstance, graphElementInstance);
        boolean overStrips = isUnderCursor(windowInstance, keyStripsElementInstance);

        if (!overStrips && isUnderCursor(windowInstance, keyRowsElementInstance)) {
            keyRowsElementInstance.setScrollY(
                    keyRowsElementInstance.getScrollY() - wheel * MenuSetting.MENU_SCROLL_PIXELS);
            return;
        }

        if (isUnderCursor(windowInstance, findEntry(menuInstance, RecorderSetting.ENTRY_MIXER_ROWS))) {

            ElementInstance laneScrollElementInstance = findEntry(menuInstance, RecorderSetting.ENTRY_LANE_SCROLL);

            laneScrollElementInstance.setScrollY(
                    laneScrollElementInstance.getScrollY() - wheel * MenuSetting.MENU_SCROLL_PIXELS);
            return;
        }

        ElementInstance hoveredElementInstance = isUnderCursor(windowInstance, elementInstance) ? elementInstance
                : isUnderCursor(windowInstance, rulerElementInstance) ? rulerElementInstance
                        : overGraph ? graphElementInstance
                                : overStrips ? keyStripsElementInstance : null;

        if (hoveredElementInstance == null)
            return;

        if (sideways != 0f)
            recorderManager.scrollView(sideways * EditorMenuSetting.RECORDER_SCROLL_SHARE);

        if (wheel == 0f)
            return;

        float factor = (float) Math.pow(EditorMenuSetting.RECORDER_ZOOM_STEP, -wheel);

        if (shortcutManager.isHeld(scrollViewShortcutID, windowInstance))
            recorderManager.scrollView(-wheel * EditorMenuSetting.RECORDER_SCROLL_SHARE);
        else if (overGraph && shortcutManager.isHeld(zoomValuesShortcutID, windowInstance))
            recorderManager.zoomGraph(resolveValue(windowInstance, graphElementInstance), factor);
        else
            recorderManager.zoomView(resolveTime(windowInstance, hoveredElementInstance), factor);
    }

    private void panTimeline() {

        RecordingDragStruct recordingDragStruct = recorderManager.getDrag();

        if (recordingDragStruct.isActive()) {

            WindowInstance windowInstance = recordingDragStruct.getWindow();

            if (recordingDragStruct.getKind() == RecorderDragKind.SCROLL) {

                if (laneScrollElementInstance != null)
                    laneScrollElementInstance.setScrollY(
                            pressScroll + inputManager.getHoverMouseY(windowInstance)
                                    - recordingDragStruct.getPressY());

                recorderManager.dragTo(
                        inputManager.getHoverMouseX(windowInstance),
                        inputManager.getHoverMouseY(windowInstance),
                        false,
                        0f,
                        0,
                        resolveSecondsPerPixel(elementInstance),
                        false);
            } else if (recordingDragStruct.getKind() == RecorderDragKind.GRAPH_PAN
                    && elementInstance.getComputedH() > 0f)
                recorderManager.dragKeysTo(
                        inputManager.getHoverMouseX(windowInstance),
                        inputManager.getHoverMouseY(windowInstance),
                        resolveTime(windowInstance, elementInstance),
                        resolveValue(windowInstance, elementInstance),
                        resolveSecondsPerPixel(elementInstance),
                        0.0,
                        false);

            return;
        }

        WindowInstance windowInstance = windowManager.getHoveredWindow();

        if (windowInstance == null
                || !inputManager.getRawInput(windowInstance).isMouseClicked(EditorMenuSetting.RECORDER_BUTTON_PAN))
            return;

        MenuInstance menuInstance = findMenu(windowInstance, RecorderSetting.RECORDER_TIMELINE_MENU);
        ElementInstance lanesElementInstance = findEntry(menuInstance, RecorderSetting.RECORDER_ENTRY_CLIP_LANES);
        ElementInstance rulerElementInstance = findEntry(menuInstance, RecorderSetting.RECORDER_ENTRY_RULER);
        ElementInstance keyStripsElementInstance = findEntry(
                findMenu(windowInstance, RecorderSetting.RECORDER_KEYS_MENU),
                RecorderSetting.RECORDER_ENTRY_KEY_STRIPS);
        ElementInstance graphElementInstance = findEntry(
                findMenu(windowInstance, RecorderSetting.RECORDER_KEY_GRAPH_MENU),
                RecorderSetting.RECORDER_ENTRY_KEY_GRAPH);
        ElementInstance stripElementInstance =
                isUnderCursor(windowInstance, lanesElementInstance) ? lanesElementInstance
                : isUnderCursor(windowInstance, rulerElementInstance) ? rulerElementInstance
                        : isUnderCursor(windowInstance, keyStripsElementInstance) ? keyStripsElementInstance
                                : isUnderCursor(windowInstance, graphElementInstance) ? graphElementInstance : null;

        if (stripElementInstance == null || stripElementInstance.getComputedW() <= 0f)
            return;

        this.elementInstance = stripElementInstance;
        this.laneScrollElementInstance = findEntry(menuInstance, RecorderSetting.ENTRY_LANE_SCROLL);
        this.pressScroll = laneScrollElementInstance != null ? laneScrollElementInstance.getScrollY() : 0f;

        if (stripElementInstance == graphElementInstance)
            recorderManager.pressGraphPan(
                    resolveTime(windowInstance, graphElementInstance),
                    resolveValue(windowInstance, graphElementInstance),
                    windowInstance,
                    inputManager.getHoverMouseX(windowInstance),
                    inputManager.getHoverMouseY(windowInstance));
        else
            recorderManager.pressViewScroll(
                    windowInstance,
                    inputManager.getHoverMouseX(windowInstance),
                    inputManager.getHoverMouseY(windowInstance));
    }

    // Recordings \\

    public void newRecording(WindowInstance windowInstance) {
        nameDialogBranch.open(
                windowInstance,
                EditorMenuSetting.DIALOG_TITLE_NEW_RECORDING,
                recorderManager::isRecordingNameAvailable,
                recorderManager::createRecording);
    }

    public void duplicateRecording(WindowInstance windowInstance) {

        if (!recorderManager.hasRecording())
            return;

        nameDialogBranch.open(
                windowInstance,
                EditorMenuSetting.DIALOG_TITLE_DUPLICATE_RECORDING,
                recorderManager::isRecordingNameAvailable,
                recorderManager::duplicateRecording);
    }

    public void deleteRecording(WindowInstance windowInstance) {

        if (!recorderManager.hasRecording())
            return;

        String recordingName = recorderManager.getRecording().getRecordingName();

        nameDialogBranch.open(
                windowInstance,
                EditorMenuSetting.DIALOG_TITLE_DELETE_PREFIX + recordingName
                + EditorMenuSetting.DIALOG_TITLE_DELETE_SUFFIX,
                recordingName::equals,
                confirmedName -> recorderManager.deleteRecording());
    }

    public void saveRecording() {
        recorderManager.saveRecording();
    }

    public void undo() {
        recorderManager.undo();
    }

    public void redo() {
        recorderManager.redo();
    }

    // Transport \\

    public void record() {
        recorderManager.record();
    }

    public void play() {
        recorderManager.play();
    }

    public void pause() {
        recorderManager.pause();
    }

    public void togglePlayback() {
        recorderManager.togglePlayback();
    }

    public void toggleLoop() {
        recorderManager.toggleLoop();
    }

    public void stop() {
        recorderManager.stop();
    }

    public void toStart() {
        recorderManager.toStart();
    }

    public void toEnd() {
        recorderManager.toEnd();
    }

    public void setRangeStart() {
        recorderManager.setRangeStart();
    }

    public void setRangeEnd() {
        recorderManager.setRangeEnd();
    }

    public void backToParent() {
        recorderManager.backToParent();
    }

    public void scrubTimeline(WindowInstance windowInstance, ElementInstance elementInstance) {
        if (elementInstance.getComputedW() > 0f)
            recorderManager.scrub(resolveFraction(windowInstance, elementInstance));
    }

    // View \\

    public void zoomIn() {
        recorderManager.zoomViewIn();
    }

    public void zoomOut() {
        recorderManager.zoomViewOut();
    }

    public void zoomFit() {
        recorderManager.fitView();
    }

    // Keys \\

    public void frameKeys() {
        recorderManager.frameKeys();
    }

    public void selectAllKeys() {
        recorderManager.selectAllKeys();
    }

    public void deleteSelection() {
        recorderManager.deleteSelection();
    }

    public void pressKeyName(String rowKey) {

        int row = resolveKeyRow(rowKey);

        if (row >= 0)
            recorderManager.selectCurve(resolveKeyTrack(rowKey), row);
        else if (row == RecorderSetting.RECORDER_KEY_ROW_SUMMARY)
            recorderManager.selectKeyLayer(resolveKeyTrack(rowKey));
    }

    public void dragKeyStrip(String rowKey, WindowInstance windowInstance, ElementInstance elementInstance) {

        if (elementInstance.getComputedW() <= 0f)
            return;

        if (!recorderManager.getDrag().isActive())
            recorderManager.pressKeyRow(
                    resolveKeyTrack(rowKey),
                    resolveKeyRow(rowKey),
                    resolveTime(windowInstance, elementInstance),
                    resolveSecondsPerPixel(elementInstance),
                    shortcutManager.isHeld(extendSelectionShortcutID, windowInstance),
                    shortcutManager.isHeld(subtractSelectionShortcutID, windowInstance),
                    windowInstance,
                    inputManager.getHoverMouseX(windowInstance),
                    inputManager.getHoverMouseY(windowInstance));

        recorderManager.dragKeysTo(
                inputManager.getHoverMouseX(windowInstance),
                inputManager.getHoverMouseY(windowInstance),
                resolveTime(windowInstance, elementInstance),
                0.0,
                resolveSecondsPerPixel(elementInstance),
                0.0,
                isSnapping(windowInstance));

        if (recorderManager.getDrag().getKind() == RecorderDragKind.KEYS_BOX)
            reachBoxRows(windowInstance);
    }

    private void reachBoxRows(WindowInstance windowInstance) {

        RecordingDragStruct recordingDragStruct = recorderManager.getDrag();
        ElementInstance rowsElementInstance = findEntry(findMenu(windowInstance, RecorderSetting.RECORDER_KEYS_MENU),
                RecorderSetting.RECORDER_ENTRY_KEY_ROWS);

        if (rowsElementInstance == null)
            return;

        float low = Math.min(recordingDragStruct.getPressY(), recordingDragStruct.getReachY());
        float high = Math.max(recordingDragStruct.getPressY(), recordingDragStruct.getReachY());
        ObjectArrayList<ElementInstance> children = rowsElementInstance.getChildren();

        recorderManager.clearBoxRows();

        for (int i = 0; i < children.size(); i++) {

            ElementInstance stripElementInstance =
                    children.get(i).findChildById(RecorderSetting.RECORDER_ELEMENT_KEY_STRIP);
            String rowKey = stripElementInstance != null ? stripElementInstance.getEffectiveOnDragArg() : null;

            if (rowKey == null || stripElementInstance.getComputedTop() > high
                    || stripElementInstance.getComputedTop() + stripElementInstance.getComputedH() < low)
                continue;

            recorderManager.addBoxRow(resolveKeyTrack(rowKey), resolveKeyRow(rowKey));
        }
    }

    public void dragGraph(WindowInstance windowInstance, ElementInstance elementInstance) {

        if (elementInstance.getComputedW() <= 0f || elementInstance.getComputedH() <= 0f)
            return;

        double valuePerPixel = (recorderManager.getGraphMaximum() - recorderManager.getGraphMinimum())
                / elementInstance.getComputedH();

        if (!recorderManager.getDrag().isActive())
            recorderManager.pressGraph(
                    resolveTime(windowInstance, elementInstance),
                    resolveValue(windowInstance, elementInstance),
                    resolveSecondsPerPixel(elementInstance),
                    valuePerPixel,
                    shortcutManager.isHeld(extendSelectionShortcutID, windowInstance),
                    shortcutManager.isHeld(subtractSelectionShortcutID, windowInstance),
                    windowInstance,
                    inputManager.getHoverMouseX(windowInstance),
                    inputManager.getHoverMouseY(windowInstance));

        recorderManager.dragKeysTo(
                inputManager.getHoverMouseX(windowInstance),
                inputManager.getHoverMouseY(windowInstance),
                resolveTime(windowInstance, elementInstance),
                resolveValue(windowInstance, elementInstance),
                resolveSecondsPerPixel(elementInstance),
                valuePerPixel,
                isSnapping(windowInstance));
    }

    private double resolveValue(WindowInstance windowInstance, ElementInstance elementInstance) {

        double minimum = recorderManager.getGraphMinimum();
        float height = Math.clamp(
                (inputManager.getHoverMouseY(windowInstance) - elementInstance.getComputedTop())
                / elementInstance.getComputedH(), 0f, 1f);

        return minimum + (recorderManager.getGraphMaximum() - minimum) * height;
    }

    private int resolveKeyTrack(String rowKey) {
        return Integer.parseInt(rowKey.substring(0, rowKey.indexOf(RecorderSetting.RECORDER_KEY_ROW_SEPARATOR)));
    }

    private int resolveKeyRow(String rowKey) {

        int separator = rowKey.indexOf(RecorderSetting.RECORDER_KEY_ROW_SEPARATOR);

        return Integer.parseInt(rowKey.substring(separator + RecorderSetting.RECORDER_KEY_ROW_SEPARATOR.length()));
    }

    private void openKeyValue(WindowInstance windowInstance) {

        if (recorderManager.getSelectedCurve() == null || recorderManager.getSelectedKey() < 0)
            return;

        nameDialogBranch.openText(
                windowInstance,
                EditorMenuSetting.DIALOG_TITLE_KEY_VALUE,
                recorderManager.formatKeyValueInput(),
                recorderManager::isKeyValueValid,
                recorderManager::setKeyValue);
    }

    // Sounds \\

    private void replaceSound() {
        recorderManager.replaceSound(soundLibraryManager.getSelectedSoundID());
    }

    private void addSound() {
        recorderManager.addSoundAtPlayhead(soundLibraryManager.getSelectedSoundID());
    }

    private void openSoundVolume(WindowInstance windowInstance) {

        if (recorderManager.getSelectedSound() < 0)
            return;

        nameDialogBranch.openText(
                windowInstance,
                EditorMenuSetting.DIALOG_TITLE_SOUND_VOLUME,
                recorderManager.formatSoundVolumeInput(),
                recorderManager::isSoundVolumeValid,
                recorderManager::setSoundVolume);
    }

    private void openSoundPitch(WindowInstance windowInstance) {

        if (recorderManager.getSelectedSound() < 0)
            return;

        nameDialogBranch.openText(
                windowInstance,
                EditorMenuSetting.DIALOG_TITLE_SOUND_PITCH,
                recorderManager.formatSoundPitchInput(),
                recorderManager::isSoundPitchValid,
                recorderManager::setSoundPitch);
    }

    private void openSoundLength(WindowInstance windowInstance) {

        if (recorderManager.getSelectedSound() < 0)
            return;

        nameDialogBranch.openText(
                windowInstance,
                EditorMenuSetting.DIALOG_TITLE_SOUND_LENGTH,
                recorderManager.formatSoundLengthInput(),
                recorderManager::isSoundLengthValid,
                recorderManager::setSoundLength);
    }

    private void openTransitionLength(WindowInstance windowInstance) {

        if (recorderManager.getSelectedTransitionClip() == null)
            return;

        nameDialogBranch.openText(
                windowInstance,
                EditorMenuSetting.DIALOG_TITLE_TRANSITION_LENGTH,
                recorderManager.formatTransitionLengthInput(),
                recorderManager::isTransitionLengthValid,
                recorderManager::setTransitionLength);
    }

    // Takes \\

    public void dragPaletteRow(String rowKey, WindowInstance windowInstance) {

        String recordingName = recorderManager.findMediaRow(rowKey);

        if (recordingName != null) {
            dragRecording(recordingName, windowInstance);
            return;
        }

        int takeIndex = recorderManager.findTakeRow(rowKey);

        if (takeIndex == EngineSetting.INDEX_NOT_FOUND)
            return;

        if (!recorderManager.getDrag().isActive())
            recorderManager.beginTakeDrag(
                    takeIndex,
                    windowInstance,
                    inputManager.getHoverMouseX(windowInstance),
                    inputManager.getHoverMouseY(windowInstance));

        WindowInstance hoveredWindowInstance = windowManager.getHoveredWindow();

        dragOver(
                windowInstance, hoveredWindowInstance, hoveredWindowInstance != null ? findLanes(hoveredWindowInstance)
                : null);
    }

    public void dragSound(String soundName, WindowInstance windowInstance) {

        if (!recorderManager.getDrag().isActive())
            recorderManager.beginSoundDrag(
                    soundManager.getSoundIDFromSoundName(soundName),
                    windowInstance,
                    inputManager.getHoverMouseX(windowInstance),
                    inputManager.getHoverMouseY(windowInstance));

        WindowInstance hoveredWindowInstance = windowManager.getHoveredWindow();
        ElementInstance elementInstance = hoveredWindowInstance != null ? findKeyStrips(hoveredWindowInstance) : null;

        if (elementInstance != null) {
            recorderManager.dragSoundOverKeys(
                    inputManager.getHoverMouseX(windowInstance),
                    inputManager.getHoverMouseY(windowInstance),
                    resolveTime(hoveredWindowInstance, elementInstance));
            return;
        }

        dragOver(
                windowInstance, hoveredWindowInstance, hoveredWindowInstance != null ? findLanes(hoveredWindowInstance)
                : null);
    }

    private void dragRecording(String recordingName, WindowInstance windowInstance) {

        if (!recorderManager.getDrag().isActive())
            recorderManager.beginRecordingDrag(
                    recordingName,
                    windowInstance,
                    inputManager.getHoverMouseX(windowInstance),
                    inputManager.getHoverMouseY(windowInstance));

        WindowInstance hoveredWindowInstance = windowManager.getHoveredWindow();

        dragOver(
                windowInstance, hoveredWindowInstance, hoveredWindowInstance != null ? findLanes(hoveredWindowInstance)
                : null);
    }

    public void dragNote(String instrumentName, int pitch, WindowInstance windowInstance) {

        if (!recorderManager.getDrag().isActive())
            recorderManager.beginNoteDrag(
                    instrumentName,
                    pitch,
                    windowInstance,
                    inputManager.getHoverMouseX(windowInstance),
                    inputManager.getHoverMouseY(windowInstance));

        WindowInstance hoveredWindowInstance = windowManager.getHoveredWindow();

        dragOver(
                windowInstance, hoveredWindowInstance, hoveredWindowInstance != null ? findLanes(hoveredWindowInstance)
                : null);
    }

    private void openNestSelection(WindowInstance windowInstance) {

        if (recorderManager.getSelectedClip() < 0)
            return;

        nameDialogBranch.open(
                windowInstance,
                EditorMenuSetting.DIALOG_TITLE_NEST_SELECTION,
                recorderManager::isRecordingNameAvailable,
                recorderManager::nestSelection);
    }

    public void dragTransition(String transitionName, WindowInstance windowInstance) {

        if (!recorderManager.getDrag().isActive())
            recorderManager.beginTransitionDrag(
                    transitionManager.getTransitionHandleFromTransitionName(transitionName).getTransitionID(),
                    windowInstance,
                    inputManager.getHoverMouseX(windowInstance),
                    inputManager.getHoverMouseY(windowInstance));

        WindowInstance hoveredWindowInstance = windowManager.getHoveredWindow();

        dragOver(
                windowInstance, hoveredWindowInstance, hoveredWindowInstance != null ? findLanes(hoveredWindowInstance)
                : null);
    }

    public void dragFilter(String filterName, WindowInstance windowInstance) {

        if (!recorderManager.getDrag().isActive())
            recorderManager.beginFilterDrag(
                    filterName,
                    windowInstance,
                    inputManager.getHoverMouseX(windowInstance),
                    inputManager.getHoverMouseY(windowInstance));

        WindowInstance hoveredWindowInstance = windowManager.getHoveredWindow();

        dragOver(
                windowInstance, hoveredWindowInstance, hoveredWindowInstance != null ? findLanes(hoveredWindowInstance)
                : null);
    }

    private ElementInstance findKeyStrips(WindowInstance windowInstance) {

        MenuInstance menuInstance = findMenu(windowInstance, RecorderSetting.RECORDER_KEYS_MENU);
        ElementInstance elementInstance = findEntry(menuInstance, RecorderSetting.RECORDER_ENTRY_KEY_STRIPS);

        return isUnderCursor(windowInstance, elementInstance) && elementInstance.getComputedW() > 0f ? elementInstance
                : null;
    }

    private void placeTake() {

        int takeIndex = recorderManager.requireSelectedTake();

        if (takeIndex != EngineSetting.INDEX_NOT_FOUND)
            recorderManager.placeTakeAtPlayhead(takeIndex);
    }

    private void renameTake(WindowInstance windowInstance) {

        int takeIndex = recorderManager.requireSelectedTake();

        if (takeIndex == EngineSetting.INDEX_NOT_FOUND)
            return;

        nameDialogBranch.openText(
                windowInstance,
                EditorMenuSetting.DIALOG_TITLE_RENAME_TAKE,
                recorderManager.getRecording().getTakes().get(takeIndex).getName(),
                recorderManager::isLabelValid,
                takeName -> recorderManager.renameTake(takeIndex, takeName));
    }

    private void deleteTake(WindowInstance windowInstance) {

        int takeIndex = recorderManager.requireSelectedTake();

        if (takeIndex == EngineSetting.INDEX_NOT_FOUND)
            return;

        String takeName = recorderManager.getRecording().getTakes().get(takeIndex).getName();

        nameDialogBranch.openText(
                windowInstance,
                EditorMenuSetting.DIALOG_TITLE_DELETE_PREFIX + takeName + EditorMenuSetting.DIALOG_TITLE_DELETE_SUFFIX,
                "",
                takeName::equals,
                confirmedName -> recorderManager.deleteTake(takeIndex));
    }

    // Timeline \\

    public void dragLanes(WindowInstance windowInstance, ElementInstance elementInstance) {

        if (elementInstance.getComputedW() <= 0f || elementInstance.getComputedH() <= 0f)
            return;

        if (!recorderManager.getDrag().isActive())
            recorderManager.pressLanes(
                    resolveTime(windowInstance, elementInstance),
                    resolveLane(windowInstance, elementInstance),
                    isNameRow(windowInstance, elementInstance),
                    shortcutManager.isHeld(extendSelectionShortcutID, windowInstance),
                    resolveSecondsPerPixel(elementInstance),
                    windowInstance,
                    inputManager.getHoverMouseX(windowInstance),
                    inputManager.getHoverMouseY(windowInstance));

        dragOver(windowInstance, windowInstance, elementInstance);
    }

    private void dragOver(
            WindowInstance windowInstance,
            WindowInstance lanesWindowInstance,
            ElementInstance elementInstance) {

        float x = inputManager.getHoverMouseX(windowInstance);
        float y = inputManager.getHoverMouseY(windowInstance);

        if (elementInstance == null || elementInstance.getComputedW() <= 0f || elementInstance.getComputedH() <= 0f) {
            recorderManager.dragTo(x, y, false, 0f, 0, 0f, false);
            return;
        }

        recorderManager.dragTo(
                x,
                y,
                isUnderCursor(lanesWindowInstance, elementInstance),
                resolveTime(lanesWindowInstance, elementInstance),
                resolveLane(lanesWindowInstance, elementInstance),
                resolveSecondsPerPixel(elementInstance),
                isSnapping(lanesWindowInstance));
    }

    private float resolveFraction(WindowInstance windowInstance, ElementInstance elementInstance) {
        return Math.clamp(
                (inputManager.getHoverMouseX(windowInstance) - elementInstance.getComputedLeft())
                / elementInstance.getComputedW(), 0f, 1f);
    }

    private float resolveTime(WindowInstance windowInstance, ElementInstance elementInstance) {
        return recorderManager.getView().toTime(resolveFraction(windowInstance, elementInstance));
    }

    private float resolveSecondsPerPixel(ElementInstance elementInstance) {
        return recorderManager.getView().getSpan() / elementInstance.getComputedW();
    }

    private int resolveLane(WindowInstance windowInstance, ElementInstance elementInstance) {
        return recorderManager.getLaneCount() - 1 - resolveRow(windowInstance, elementInstance);
    }

    private int resolveRow(WindowInstance windowInstance, ElementInstance elementInstance) {

        float laneHeight = elementInstance.getComputedH() / recorderManager.getLaneCount();
        int row = (int) Math.floor(resolveDepth(windowInstance, elementInstance) / laneHeight);

        return Math.clamp(row, 0, recorderManager.getLaneCount() - 1);
    }

    private float resolveDepth(WindowInstance windowInstance, ElementInstance elementInstance) {
        return elementInstance.getComputedTop() + elementInstance.getComputedH()
                - inputManager.getHoverMouseY(windowInstance);
    }

    private boolean isNameRow(WindowInstance windowInstance, ElementInstance elementInstance) {

        float laneHeight = elementInstance.getComputedH() / recorderManager.getLaneCount();
        float within =
                resolveDepth(windowInstance, elementInstance)
                - resolveRow(windowInstance, elementInstance) * laneHeight;

        return within < laneHeight
                * (RecorderSetting.RECORDER_CLIP_BAR_INSET_PIXELS + EditorMenuSetting.RECORDER_CLIP_NAME_ROW_PIXELS)
                / RecorderSetting.RECORDER_LANE_PIXELS;
    }

    private boolean isUnderCursor(WindowInstance windowInstance, ElementInstance elementInstance) {

        if (elementInstance == null)
            return false;

        float x = inputManager.getHoverMouseX(windowInstance);
        float y = inputManager.getHoverMouseY(windowInstance);

        return x >= elementInstance.getComputedLeft()
                && x <= elementInstance.getComputedLeft() + elementInstance.getComputedW()
                && y >= elementInstance.getComputedTop()
                && y <= elementInstance.getComputedTop() + elementInstance.getComputedH();
    }

    private boolean isSnapping(WindowInstance windowInstance) {
        return !shortcutManager.isHeld(freeDragShortcutID, windowInstance);
    }

    private ElementInstance findLanes(WindowInstance windowInstance) {
        return findEntry(
                findMenu(windowInstance, RecorderSetting.RECORDER_TIMELINE_MENU),
                RecorderSetting.RECORDER_ENTRY_CLIP_LANES);
    }

    private MenuInstance findMenu(WindowInstance windowInstance, String menuName) {

        ObjectArrayList<MenuInstance> menus = windowInstance.getMenuListHandle().getMenus();

        for (int i = 0; i < menus.size(); i++)
            if (menus.get(i).getMenuData().getName().equals(menuName))
                return menus.get(i);

        return null;
    }

    private ElementInstance findEntry(MenuInstance menuInstance, int entryPoint) {
        return menuInstance != null ? menuInstance.getEntryPoint(entryPoint) : null;
    }

    // Music \\

    public void exportMedia(WindowInstance windowInstance) {
        if (recorderManager.hasPicture())
            exportDialogBranch.export(windowInstance);
        else
            recorderManager.exportMusic();
    }

    public void selectLane(String laneKey) {
        recorderManager.selectLane(Integer.parseInt(laneKey));
    }

    public void renameLane(String laneKey, WindowInstance windowInstance) {

        int lane = Integer.parseInt(laneKey);

        recorderManager.selectLane(lane);

        if (recorderManager.getSelectedLane() != lane)
            return;

        nameDialogBranch.openText(
                windowInstance,
                EditorMenuSetting.DIALOG_TITLE_LANE_NAME,
                recorderManager.formatLaneNameInput(),
                recorderManager::isLaneNameValid,
                recorderManager::setSelectedLaneName);
    }

    // Rows \\

    public void decreaseRow(String key) {
        recorderManager.stepRow(key, -1);
    }

    public void increaseRow(String key) {
        recorderManager.stepRow(key, 1);
    }

    public void previousRow(String key) {
        recorderManager.cycleRow(key, -1);
    }

    public void nextRow(String key) {
        recorderManager.cycleRow(key, 1);
    }

    public void editRow(String key, WindowInstance windowInstance) {
        nameDialogBranch.openText(
                windowInstance,
                EditorMenuSetting.DIALOG_TITLE_EDIT_VALUE,
                recorderManager.getRowValueText(key),
                text -> recorderManager.isRowValueValid(key, text),
                text -> recorderManager.setRowValue(key, text));
    }

    // Settings \\

    public void actSetting(String settingKey, WindowInstance windowInstance) {

        if (settingKey.startsWith(RecorderSetting.RECORDER_KEY_TRANSITION_PREFIX)) {
            recorderManager.applyTransition(resolveEdge(settingKey));
            return;
        }

        switch (settingKey) {
            case RecorderSetting.RECORDER_KEY_TAKE_PLACE -> placeTake();
            case RecorderSetting.RECORDER_KEY_TAKE_RENAME -> renameTake(windowInstance);
            case RecorderSetting.RECORDER_KEY_TAKE_DELETE -> deleteTake(windowInstance);
            case RecorderSetting.RECORDER_KEY_CLIP_TRIM_START -> recorderManager.trimClipStart();
            case RecorderSetting.RECORDER_KEY_CLIP_TRIM_END -> recorderManager.trimClipEnd();
            case RecorderSetting.RECORDER_KEY_CLIP_SPLIT -> recorderManager.splitClip();
            case RecorderSetting.RECORDER_KEY_CLIP_STAMP -> recorderManager.stampClip();
            case RecorderSetting.RECORDER_KEY_CLIP_REMOVE -> recorderManager.removeClip();
            case RecorderSetting.RECORDER_KEY_CLIP_NEST -> openNestSelection(windowInstance);
            case RecorderSetting.RECORDER_KEY_CLIP_OPEN -> recorderManager.openNested(
                    recorderManager.getSelectedClip());
            case RecorderSetting.RECORDER_KEY_NODE_NEXT -> recorderManager.nextNodeState();
            case RecorderSetting.RECORDER_KEY_NODE_PREVIOUS -> recorderManager.previousNodeState();
            case RecorderSetting.RECORDER_KEY_NODE_REMOVE -> recorderManager.removeNode();
            case RecorderSetting.RECORDER_KEY_KEY_ADD -> recorderManager.addKeyAtPlayhead();
            case RecorderSetting.RECORDER_KEY_KEY_DELETE -> recorderManager.deleteKeys();
            case RecorderSetting.RECORDER_KEY_KEY_COPY -> recorderManager.copyKeys();
            case RecorderSetting.RECORDER_KEY_KEY_PASTE -> recorderManager.pasteKeys();
            case RecorderSetting.RECORDER_KEY_KEY_MODE -> recorderManager.cycleKeyMode();
            case RecorderSetting.RECORDER_KEY_KEY_VALUE -> openKeyValue(windowInstance);
            case RecorderSetting.RECORDER_KEY_FRAME_KEYS -> recorderManager.frameKeys();
            case RecorderSetting.RECORDER_KEY_CURVE_REFIT -> recorderManager.refitCurve();
            case RecorderSetting.RECORDER_KEY_TAKE_REFIT -> recorderManager.refitTake();
            case RecorderSetting.RECORDER_KEY_SOUND_VOLUME -> openSoundVolume(windowInstance);
            case RecorderSetting.RECORDER_KEY_SOUND_PITCH -> openSoundPitch(windowInstance);
            case RecorderSetting.RECORDER_KEY_SOUND_LENGTH -> openSoundLength(windowInstance);
            case RecorderSetting.RECORDER_KEY_SOUND_REPLACE -> replaceSound();
            case RecorderSetting.RECORDER_KEY_SOUND_COPY -> recorderManager.copySoundToPlayhead();
            case RecorderSetting.RECORDER_KEY_SOUND_ADD -> addSound();
            case RecorderSetting.RECORDER_KEY_SOUND_SEEK -> recorderManager.seekSound();
            case RecorderSetting.RECORDER_KEY_SOUND_REMOVE -> recorderManager.removeSound();
            case RecorderSetting.RECORDER_KEY_SOUND_REMOVE_ALL -> recorderManager.removeEverySound();
            case RecorderSetting.RECORDER_KEY_TRANSITION_LENGTH -> openTransitionLength(windowInstance);
            case RecorderSetting.RECORDER_KEY_TRANSITION_REPLACE -> recorderManager.replaceTransition();
            case RecorderSetting.RECORDER_KEY_TRANSITION_REMOVE -> recorderManager.removeTransition();
            case RecorderSetting.RECORDER_KEY_FILTER_APPLY -> recorderManager.applyFilter();
            case RecorderSetting.RECORDER_KEY_FILTER_REMOVE -> recorderManager.removeFilter();
            case RecorderSetting.RECORDER_KEY_EXPORT_MIDI -> recorderManager.exportMidi();
            default -> throwException("Unknown recorder setting: " + settingKey);
        }
    }

    private RecorderClipEdge resolveEdge(String settingKey) {

        RecorderClipEdge edge = RecorderClipEdge.findByKey(
                settingKey.substring(RecorderSetting.RECORDER_KEY_TRANSITION_PREFIX.length()));

        if (edge == null)
            throwException("Unknown recorder clip edge: " + settingKey);

        return edge;
    }
}
