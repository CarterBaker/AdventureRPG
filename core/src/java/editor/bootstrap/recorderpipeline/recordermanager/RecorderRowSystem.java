package editor.bootstrap.recorderpipeline.recordermanager;

import application.bootstrap.menupipeline.element.DimensionValueStruct;
import application.bootstrap.menupipeline.element.DimensionVector2Struct;
import application.bootstrap.menupipeline.element.ElementInstance;
import application.bootstrap.menupipeline.menu.MenuInstance;
import application.bootstrap.menupipeline.menumanager.MenuManager;
import application.bootstrap.renderpipeline.RenderSetting;
import application.bootstrap.renderpipeline.fbomanager.FBOManager;
import application.kernel.windowpipeline.window.WindowInstance;
import editor.bootstrap.recorderpipeline.RecorderSetting;
import editor.bootstrap.recorderpipeline.recording.RecorderMarkPoolStruct;
import editor.bootstrap.recorderpipeline.recording.RecorderPane;
import editor.bootstrap.recorderpipeline.recording.RecorderPlayheadStruct;
import editor.bootstrap.recorderpipeline.recording.RecorderTabProvider;
import editor.bootstrap.recorderpipeline.recording.RecordingInstance;
import editor.bootstrap.tabpipeline.activewindowmanager.ActiveWindowManager;
import engine.root.EngineSetting;
import engine.root.SystemPackage;
import it.unimi.dsi.fastutil.objects.ObjectArrayList;

public class RecorderRowSystem extends SystemPackage {

    /*
     * Binds one Recorder tab to a UI render target and opens the menu its
     * context names, and holds what every Recorder tab fills its panels
     * with: header and text rows on any of the menu's entry points, the steps
     * across the view the strips, the graph and their playheads stand on, the
     * pooled marks they draw lines, points and boxes with, and the times and
     * the way down to the recording open they show. While a
     * pane tab is the active window, it is the pane the recorder's keys and
     * deletes act on. Created first in every Recorder tab, so the menu is open
     * before any panel looks for it.
     */

    // Internal
    private MenuManager menuManager;
    private FBOManager fboManager;
    private ActiveWindowManager activeWindowManager;
    private RecorderManager recorderManager;

    // Tab
    private String menuName;
    private RecorderPane pane;

    // Menus
    private MenuInstance menuInstance;

    // Steps
    private DimensionVector2Struct[] stepPositions;

    // Marks
    private DimensionVector2Struct dimensionVector2Struct;

    // Scratch
    private StringBuilder stringBuilder;

    // Internal \\

    @Override
    protected void create() {

        // Steps
        this.stepPositions = new DimensionVector2Struct[RecorderSetting.TIMELINE_STEPS + 1];

        for (int i = 0; i < stepPositions.length; i++)
            stepPositions[i] = new DimensionVector2Struct(
                    DimensionValueStruct.ofPercent(toStepPercent(i)),
                    DimensionValueStruct.ofAbsolute(0f));

        // Marks
        this.dimensionVector2Struct = new DimensionVector2Struct(
                DimensionValueStruct.ofAbsolute(RecorderSetting.HIDDEN_PANEL_PIXELS),
                DimensionValueStruct.ofAbsolute(0f));

        // Scratch
        this.stringBuilder = new StringBuilder();
    }

    @Override
    protected void get() {

        this.menuManager = get(MenuManager.class);
        this.fboManager = get(FBOManager.class);
        this.activeWindowManager = get(ActiveWindowManager.class);
        this.recorderManager = get(RecorderManager.class);
    }

    @Override
    protected void awake() {

        if (!(context instanceof RecorderTabProvider))
            throwException("A Recorder tab's context must name the menu it shows.");

        RecorderTabProvider recorderTabProvider = (RecorderTabProvider) context;
        WindowInstance windowInstance = context.getWindow();

        this.menuName = recorderTabProvider.getRecorderMenu();
        this.pane = recorderTabProvider.getRecorderPane();

        menuManager.setMenuTargetFbo(windowInstance, fboManager.cloneFbo(RenderSetting.FBO_UI, windowInstance));
        this.menuInstance = menuManager.openMenu(menuName, windowInstance);
    }

    // Update \\

    @Override
    protected void update() {
        if (pane != null && pane != recorderManager.getPane() && activeWindowManager.isActive(context.getWindow()))
            recorderManager.showPane(pane);
    }

    // Menu \\

    public MenuInstance getMenu() {
        return menuInstance;
    }

    public ElementInstance requireEntryPoint(int entryPoint) {

        ElementInstance elementInstance = menuInstance.getEntryPoint(entryPoint);

        if (elementInstance == null)
            throwException("Recorder menu '" + menuName + "' has no entry point " + entryPoint + ".");

        return elementInstance;
    }

    public ElementInstance requireChild(ElementInstance elementInstance, String childId) {

        ElementInstance elementElementInstance = elementInstance.findChildById(childId);

        if (elementElementInstance == null)
            throwException("Recorder menu '" + menuName + "' has no element '" + childId + "'.");

        return elementElementInstance;
    }

    // Rows \\

    public ElementInstance injectHeader(int entryPoint, String text) {

        ElementInstance elementInstance =
                menuManager.inject(menuInstance, entryPoint, RecorderSetting.TEMPLATE_HEADER_ROW)
                .findChildById(RecorderSetting.ELEMENT_ROW_LABEL);

        elementInstance.setFontText(text);

        return elementInstance;
    }

    public ElementInstance injectText(int entryPoint, String text) {

        ElementInstance elementInstance =
                menuManager.inject(menuInstance, entryPoint, RecorderSetting.TEMPLATE_TEXT_ROW)
                .findChildById(RecorderSetting.ELEMENT_ROW_LABEL);

        elementInstance.setFontText(text);

        return elementInstance;
    }

    // Steps \\

    public DimensionVector2Struct getStepPosition(int step) {
        return stepPositions[step];
    }

    public int toViewStep(float time) {

        int step = Math.round(recorderManager.getView().toFraction(time) * RecorderSetting.TIMELINE_STEPS);

        return Math.clamp(step, 0, RecorderSetting.TIMELINE_STEPS);
    }

    public float toStepPercent(int step) {
        return RecorderSetting.TIMELINE_PERCENT * step / RecorderSetting.TIMELINE_STEPS;
    }

    public void placePlayhead(RecorderPlayheadStruct recorderPlayheadStruct) {

        float time = recorderManager.getPlayhead();
        boolean inView = recorderManager.getView().contains(time);
        int step = inView ? toViewStep(time) : EngineSetting.INDEX_NOT_FOUND;

        recorderPlayheadStruct.place(inView, step, inView ? stepPositions[step] : null);
    }

    // Marks \\

    public DimensionVector2Struct getHiddenPosition() {
        return dimensionVector2Struct;
    }

    public void placeLine(
            RecorderMarkPoolStruct recorderMarkPoolStruct,
            float fromX,
            float fromY,
            float toX,
            float toY,
            float thickness) {

        float length = (float) Math.hypot(toX - fromX, toY - fromY);

        if (length <= 0f)
            return;

        float degrees = (float) Math.toDegrees(Math.atan2(toY - fromY, toX - fromX));
        int index = takeMark(recorderMarkPoolStruct);

        if (recorderMarkPoolStruct.isPlaced(index, fromX, fromY, length, degrees))
            return;

        ElementInstance elementInstance = recorderMarkPoolStruct.get(index);

        elementInstance.setPositionOverride(new DimensionVector2Struct(
                DimensionValueStruct.ofAbsolute(fromX),
                DimensionValueStruct.ofAbsolute(fromY)));
        elementInstance.setSizeOverride(new DimensionVector2Struct(
                DimensionValueStruct.ofAbsolute(length),
                DimensionValueStruct.ofAbsolute(thickness)));
        elementInstance.setRotation(degrees);
    }

    public void placeBox(
            RecorderMarkPoolStruct recorderMarkPoolStruct,
            float left,
            float bottom,
            float right,
            float top) {

        placeLine(recorderMarkPoolStruct, left, bottom, right, bottom, RecorderSetting.GRAPH_BOX_LINE_PIXELS);
        placeLine(recorderMarkPoolStruct, right, bottom, right, top, RecorderSetting.GRAPH_BOX_LINE_PIXELS);
        placeLine(recorderMarkPoolStruct, right, top, left, top, RecorderSetting.GRAPH_BOX_LINE_PIXELS);
        placeLine(recorderMarkPoolStruct, left, top, left, bottom, RecorderSetting.GRAPH_BOX_LINE_PIXELS);
    }

    public void placePoint(RecorderMarkPoolStruct recorderMarkPoolStruct, float x, float y) {

        int index = takeMark(recorderMarkPoolStruct);

        if (recorderMarkPoolStruct.isPlaced(index, x, y, 0f, RecorderSetting.KEY_DIAMOND_DEGREES))
            return;

        ElementInstance elementInstance = recorderMarkPoolStruct.get(index);

        elementInstance.setPositionOverride(new DimensionVector2Struct(
                DimensionValueStruct.ofAbsolute(x),
                DimensionValueStruct.ofAbsolute(y)));
        elementInstance.setRotation(RecorderSetting.KEY_DIAMOND_DEGREES);
    }

    private int takeMark(RecorderMarkPoolStruct recorderMarkPoolStruct) {

        if (recorderMarkPoolStruct.isExhausted())
            recorderMarkPoolStruct.add(
            menuManager.inject(recorderMarkPoolStruct.getContainer(), recorderMarkPoolStruct.getTemplate(), null));

        return recorderMarkPoolStruct.next();
    }

    public void setAsideUnused(RecorderMarkPoolStruct recorderMarkPoolStruct) {

        for (int i = recorderMarkPoolStruct.getUsed(); i < recorderMarkPoolStruct.getShown(); i++) {
            recorderMarkPoolStruct.get(i).setPositionOverride(dimensionVector2Struct);
            recorderMarkPoolStruct.forget(i);
        }

        recorderMarkPoolStruct.setShown(recorderMarkPoolStruct.getUsed());
    }

    // Text \\

    public String formatTime(float seconds) {

        int minutes = (int) (seconds / RecorderSetting.SECONDS_PER_MINUTE);

        return String.format(
                RecorderSetting.FORMAT_TIME, minutes, seconds - minutes * RecorderSetting.SECONDS_PER_MINUTE);
    }

    public String describeOpen() {

        RecordingInstance recordingInstance = recorderManager.getRecording();

        if (recordingInstance == null)
            return RecorderSetting.TEXT_NO_RECORDING;

        ObjectArrayList<String> parentNames = recorderManager.getParentNames();

        stringBuilder.setLength(0);

        for (int i = 0; i < parentNames.size(); i++)
            stringBuilder.append(parentNames.get(i)).append(RecorderSetting.TEXT_BREADCRUMB_SEPARATOR);

        stringBuilder.append(recordingInstance.getRecordingName());

        if (recorderManager.isUnsaved())
            stringBuilder.append(RecorderSetting.TEXT_UNSAVED_SUFFIX);

        return stringBuilder.toString();
    }
}
