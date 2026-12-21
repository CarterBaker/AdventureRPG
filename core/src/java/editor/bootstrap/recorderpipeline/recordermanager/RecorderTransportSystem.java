package editor.bootstrap.recorderpipeline.recordermanager;

import application.bootstrap.menupipeline.element.ElementInstance;
import application.bootstrap.menupipeline.element.MenuColorStruct;
import application.bootstrap.menupipeline.element.ThemeColor;
import editor.bootstrap.recorderpipeline.RecorderSetting;
import editor.bootstrap.recorderpipeline.recording.RecorderState;
import engine.root.EngineSetting;
import engine.root.SystemPackage;

public class RecorderTransportSystem extends SystemPackage {

    /*
     * Shows beside the Recorder tab's buttons what the transport is doing:
     * the status line, redrawn when the recorder's revision moves, so a
     * Record or Play that cannot start says why where it was pressed; the
     * loop button's icon drawn in the accent color while playing loops, and
     * the record button's in the danger color while a take or an animation's
     * keys are recording; and
     * the clock, the playhead against the media file's length, or the frames
     * an export has written, refreshed a few times a second.
     */

    // Internal
    private RecorderManager recorderManager;
    private RecorderRowSystem recorderRowSystem;

    // Menus
    private ElementInstance elementInstance;
    private ElementInstance clockLabelElementInstance;
    private ElementInstance loopIconElementInstance;
    private ElementInstance recordIconElementInstance;

    // Colors
    private MenuColorStruct menuColorStruct;
    private MenuColorStruct recordingColorMenuColorStruct;

    // State
    private int shownRevision;
    private float refreshElapsed;

    // Internal \\

    @Override
    protected void create() {

        // Colors
        this.menuColorStruct = new MenuColorStruct(ThemeColor.ACCENT, EngineSetting.COLOR_CHANNEL_MAX);
        this.recordingColorMenuColorStruct = new MenuColorStruct(ThemeColor.DANGER, EngineSetting.COLOR_CHANNEL_MAX);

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

        this.elementInstance = recorderRowSystem.requireEntryPoint(RecorderSetting.ENTRY_TRANSPORT_STATUS);
        this.clockLabelElementInstance = recorderRowSystem.requireEntryPoint(RecorderSetting.ENTRY_TRANSPORT_CLOCK);
        this.loopIconElementInstance = recorderRowSystem.requireEntryPoint(RecorderSetting.ENTRY_TRANSPORT_LOOP_ICON);
        this.recordIconElementInstance =
                recorderRowSystem.requireEntryPoint(RecorderSetting.ENTRY_TRANSPORT_RECORD_ICON);
    }

    // Update \\

    @Override
    protected void update() {

        if (recorderManager.getRevision() != shownRevision) {
            this.shownRevision = recorderManager.getRevision();
            elementInstance.setFontText(recorderManager.getStatusText());
            loopIconElementInstance.setColorOverride(recorderManager.isLooping() ? menuColorStruct : null);
            recordIconElementInstance.setColorOverride(
                    recorderManager.isRecordLit() ? recordingColorMenuColorStruct : null);
            refreshClock();
        }

        this.refreshElapsed += internal.getDeltaTime();

        if (refreshElapsed < RecorderSetting.REFRESH_SECONDS)
            return;

        this.refreshElapsed = 0f;
        refreshClock();
    }

    private void refreshClock() {

        if (!recorderManager.hasRecording()) {
            clockLabelElementInstance.setFontText(RecorderSetting.TEXT_EMPTY);
            return;
        }

        if (recorderManager.getState() == RecorderState.EXPORTING) {
            clockLabelElementInstance.setFontText(String.format(
                    RecorderSetting.FORMAT_PROGRESS,
                    recorderManager.getExportedFrames(),
                    recorderManager.getExportFrameCount()));
            return;
        }

        clockLabelElementInstance.setFontText(String.format(
                RecorderSetting.FORMAT_CLOCK,
                recorderRowSystem.formatTime(recorderManager.getPlayhead()),
                recorderRowSystem.formatTime(recorderManager.resolveLength())));
    }
}
