package editor.bootstrap.editormenupipeline.editormenueventsmanager.menus;

import application.bootstrap.menupipeline.element.DimensionValueStruct;
import application.bootstrap.menupipeline.element.DimensionVector2Struct;
import application.bootstrap.menupipeline.element.ElementInstance;
import application.bootstrap.menupipeline.menu.MenuInstance;
import application.bootstrap.menupipeline.menumanager.MenuManager;
import application.kernel.inputpipeline.inputmanager.InputManager;
import application.kernel.windowpipeline.window.WindowInstance;
import editor.bootstrap.editormenupipeline.EditorMenuSetting;
import editor.bootstrap.recorderpipeline.RecorderSetting;
import editor.bootstrap.recorderpipeline.recordermanager.RecorderManager;
import editor.bootstrap.recorderpipeline.recording.RecorderExportResult;
import editor.bootstrap.recorderpipeline.recording.RecordingExportStruct;
import engine.input.Input;
import engine.input.Keys;
import engine.root.BranchPackage;
import engine.root.EngineSetting;

public class ExportDialogBranch extends BranchPackage {

    /*
     * The editor's export dialog. Asking for an export opens it over the
     * whole window the request came from, holding every other control there
     * until the video is finished. While the export renders it shows the
     * video being made, a bar filling as frames are encoded, the frame it has
     * reached, and the real time spent and left, estimated from the frames
     * made so far, or that it waits on a pause menu opened under it; its one
     * button cancels. Once the export ends, or if it was refused, it says how
     * — where the video was saved, or why there is none — and the button,
     * Enter or Escape closes it. It follows its window's size for as long as
     * it is open.
     */

    // Internal
    private RecorderManager recorderManager;
    private MenuManager menuManager;
    private InputManager inputManager;

    // Dialog
    private MenuInstance menuInstance;
    private ElementInstance elementInstance;
    private ElementInstance fileLabelElementInstance;
    private ElementInstance progressFillElementInstance;
    private ElementInstance framesLabelElementInstance;
    private ElementInstance timeLabelElementInstance;
    private ElementInstance messageLabelElementInstance;
    private ElementInstance buttonLabelElementInstance;

    // Progress
    private DimensionVector2Struct[] fillSizes;
    private int shownStep;
    private boolean running;
    private long startNanos;
    private long firstFrameNanos;
    private long refreshedNanos;

    // Internal \\

    @Override
    protected void create() {

        // Progress
        this.fillSizes = new DimensionVector2Struct[EditorMenuSetting.EXPORT_DIALOG_FILL_STEPS + 1];

        for (int i = 0; i < fillSizes.length; i++)
            fillSizes[i] = new DimensionVector2Struct(
                    DimensionValueStruct.ofPercent(
                            EngineSetting.PERCENT_MAX * i / EditorMenuSetting.EXPORT_DIALOG_FILL_STEPS),
                    DimensionValueStruct.ofPercent(EngineSetting.PERCENT_MAX));
    }

    @Override
    protected void get() {

        this.recorderManager = get(RecorderManager.class);
        this.menuManager = get(MenuManager.class);
        this.inputManager = get(InputManager.class);
    }

    @Override
    protected void update() {

        if (menuInstance == null)
            return;

        WindowInstance windowInstance = menuInstance.getWindow();

        if (!windowInstance.hasCompositeTarget()) {
            close();
            return;
        }

        fitToWindow(windowInstance);

        if (running) {
            updateRunning();
            return;
        }

        updateKeys(windowInstance);
    }

    // Management \\

    public void export(WindowInstance windowInstance) {

        if (menuInstance != null)
            return;

        recorderManager.export();
        open(windowInstance);
    }

    public boolean isOpen() {
        return menuInstance != null;
    }

    // Dialog Events \\

    public void press() {

        if (menuInstance == null)
            return;

        if (running) {
            recorderManager.stop();
            return;
        }

        close();
    }

    private void open(WindowInstance windowInstance) {

        this.menuInstance =
                menuManager.openMenuWindow(EditorMenuSetting.MENU_EDITOR_EXPORT_DIALOG, windowInstance.getGLWindow());

        this.elementInstance = requireEntryPoint(EditorMenuSetting.ENTRY_EXPORT_DIALOG_TITLE);
        this.fileLabelElementInstance = requireEntryPoint(EditorMenuSetting.ENTRY_EXPORT_DIALOG_FILE);
        this.progressFillElementInstance = requireEntryPoint(EditorMenuSetting.ENTRY_EXPORT_DIALOG_FILL);
        this.framesLabelElementInstance = requireEntryPoint(EditorMenuSetting.ENTRY_EXPORT_DIALOG_FRAMES);
        this.timeLabelElementInstance = requireEntryPoint(EditorMenuSetting.ENTRY_EXPORT_DIALOG_TIME);
        this.messageLabelElementInstance = requireEntryPoint(EditorMenuSetting.ENTRY_EXPORT_DIALOG_MESSAGE);
        this.buttonLabelElementInstance = requireEntryPoint(EditorMenuSetting.ENTRY_EXPORT_DIALOG_BUTTON);

        this.shownStep = EngineSetting.INDEX_NOT_FOUND;
        this.startNanos = System.nanoTime();
        this.firstFrameNanos = EditorMenuSetting.EXPORT_DIALOG_TIME_UNSET;
        this.refreshedNanos = startNanos;
        this.running = recorderManager.getExportResult() == RecorderExportResult.EXPORTING;

        showFill(0);

        if (!running) {
            showResult();
            return;
        }

        elementInstance.setFontText(EditorMenuSetting.EXPORT_DIALOG_TITLE_EXPORTING);
        fileLabelElementInstance.setFontText(describeExport());
        buttonLabelElementInstance.setFontText(EditorMenuSetting.EXPORT_DIALOG_BUTTON_CANCEL);
        refreshProgress(startNanos);
    }

    private void close() {

        if (menuInstance == null)
            return;

        menuManager.closeMenuWindow(menuInstance);
        this.menuInstance = null;
        this.elementInstance = null;
        this.fileLabelElementInstance = null;
        this.progressFillElementInstance = null;
        this.framesLabelElementInstance = null;
        this.timeLabelElementInstance = null;
        this.messageLabelElementInstance = null;
        this.buttonLabelElementInstance = null;
        this.running = false;
    }

    private ElementInstance requireEntryPoint(int entryPoint) {

        ElementInstance elementInstance = menuInstance.getEntryPoint(entryPoint);

        if (elementInstance == null)
            throwException("Export dialog '" + EditorMenuSetting.MENU_EDITOR_EXPORT_DIALOG + "' has no entry point "
                    + entryPoint + ".");

        return elementInstance;
    }

    // Update \\

    private void fitToWindow(WindowInstance windowInstance) {

        WindowInstance osWindowInstance = windowInstance.getGLWindow();

        if (!windowInstance.isPlacedAt(0f, 0f, osWindowInstance.getWidth(), osWindowInstance.getHeight()))
            windowInstance.place(0f, 0f, osWindowInstance.getWidth(), osWindowInstance.getHeight());
    }

    private void updateRunning() {

        if (recorderManager.getExportResult() != RecorderExportResult.EXPORTING) {
            showResult();
            return;
        }

        long now = System.nanoTime();

        if (now - refreshedNanos < EditorMenuSetting.EXPORT_DIALOG_REFRESH_NANOS)
            return;

        this.refreshedNanos = now;
        refreshProgress(now);
    }

    private void updateKeys(WindowInstance windowInstance) {

        Input rawInput = inputManager.getRawInput(windowInstance);

        if (rawInput.isKeyClicked(Keys.ESCAPE)
                || rawInput.isKeyClicked(Keys.ENTER)
                || rawInput.isKeyClicked(Keys.NUMPAD_ENTER))
            close();
    }

    // Progress \\

    private void refreshProgress(long now) {

        int exported = recorderManager.getExportedFrames();
        int total = recorderManager.getExportFrameCount();

        if (exported > 0 && firstFrameNanos == EditorMenuSetting.EXPORT_DIALOG_TIME_UNSET)
            this.firstFrameNanos = now;

        showFill((int) ((long) exported * EditorMenuSetting.EXPORT_DIALOG_FILL_STEPS / total));
        messageLabelElementInstance.setFontText(recorderManager.isSuspended()
                ? RecorderSetting.RECORDER_STATUS_SUSPENDED
                : EditorMenuSetting.EXPORT_DIALOG_TEXT_WAIT);

        if (exported == 0) {
            framesLabelElementInstance.setFontText(EditorMenuSetting.EXPORT_DIALOG_TEXT_PREPARING);
            timeLabelElementInstance.setFontText(String.format(
                    EditorMenuSetting.EXPORT_DIALOG_FORMAT_TIME,
                    formatDuration(now - startNanos),
                    EditorMenuSetting.EXPORT_DIALOG_TEXT_ESTIMATING));
            return;
        }

        framesLabelElementInstance.setFontText(String.format(
                EditorMenuSetting.EXPORT_DIALOG_FORMAT_FRAMES,
                exported,
                total,
                (int) ((long) exported * (long) EngineSetting.PERCENT_MAX / total)));
        timeLabelElementInstance.setFontText(String.format(
                EditorMenuSetting.EXPORT_DIALOG_FORMAT_TIME,
                formatDuration(now - startNanos),
                exported >= EditorMenuSetting.EXPORT_DIALOG_ESTIMATE_FRAMES
                        ? formatDuration((now - firstFrameNanos) / (exported - 1) * (total - exported))
                        : EditorMenuSetting.EXPORT_DIALOG_TEXT_ESTIMATING));
    }

    private void showResult() {

        RecorderExportResult result = recorderManager.getExportResult();
        boolean exported = result == RecorderExportResult.EXPORTED;

        this.running = false;

        elementInstance.setFontText(switch (result) {
            case EXPORTED -> EditorMenuSetting.EXPORT_DIALOG_TITLE_EXPORTED;
            case FAILED -> EditorMenuSetting.EXPORT_DIALOG_TITLE_FAILED;
            case CANCELLED -> EditorMenuSetting.EXPORT_DIALOG_TITLE_CANCELLED;
            default -> EditorMenuSetting.EXPORT_DIALOG_TITLE_REFUSED;
        });

        buttonLabelElementInstance.setFontText(EditorMenuSetting.EXPORT_DIALOG_BUTTON_CLOSE);

        if (!exported) {
            framesLabelElementInstance.setFontText(EditorMenuSetting.EXPORT_DIALOG_TEXT_EMPTY);
            timeLabelElementInstance.setFontText(EditorMenuSetting.EXPORT_DIALOG_TEXT_EMPTY);
            messageLabelElementInstance.setFontText(recorderManager.getStatusText());
            return;
        }

        showFill(EditorMenuSetting.EXPORT_DIALOG_FILL_STEPS);
        fileLabelElementInstance.setFontText(recorderManager.getExportFile().getName());
        framesLabelElementInstance.setFontText(String.format(
                EditorMenuSetting.EXPORT_DIALOG_FORMAT_FRAMES_DONE, recorderManager.getExportFrameCount()));
        timeLabelElementInstance.setFontText(String.format(
                EditorMenuSetting.EXPORT_DIALOG_FORMAT_TOOK, formatDuration(System.nanoTime() - startNanos)));
        messageLabelElementInstance.setFontText(EditorMenuSetting.EXPORT_DIALOG_TEXT_SAVED_IN
                + recorderManager.getExportFile().getParentFile().getAbsolutePath());
    }

    private void showFill(int step) {

        if (step == shownStep)
            return;

        this.shownStep = step;
        progressFillElementInstance.setSizeOverride(
                fillSizes[Math.clamp(step, 0, EditorMenuSetting.EXPORT_DIALOG_FILL_STEPS)]);
    }

    // Utility \\

    private String describeExport() {

        RecordingExportStruct recordingExportStruct = recorderManager.getRecording().getExportStruct();

        return String.format(
                EditorMenuSetting.EXPORT_DIALOG_FORMAT_FILE,
                recorderManager.getExportFile().getName(),
                recordingExportStruct.getWidth(),
                recordingExportStruct.getHeight(),
                recordingExportStruct.getFrameRate(),
                recordingExportStruct.getFormat().getLabel());
    }

    private String formatDuration(long nanos) {

        long seconds = Math.max(0L, nanos / EngineSetting.NANOS_PER_SECOND);
        long hours = seconds / EditorMenuSetting.EXPORT_DIALOG_SECONDS_PER_HOUR;
        long minutes = seconds % EditorMenuSetting.EXPORT_DIALOG_SECONDS_PER_HOUR
                / EditorMenuSetting.EXPORT_DIALOG_SECONDS_PER_MINUTE;
        long remainder = seconds % EditorMenuSetting.EXPORT_DIALOG_SECONDS_PER_MINUTE;

        return hours > 0
                ? String.format(EditorMenuSetting.EXPORT_DIALOG_FORMAT_HOURS, hours, minutes, remainder)
                : String.format(EditorMenuSetting.EXPORT_DIALOG_FORMAT_MINUTES, minutes, remainder);
    }
}
