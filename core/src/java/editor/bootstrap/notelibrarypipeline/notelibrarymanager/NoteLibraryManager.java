package editor.bootstrap.notelibrarypipeline.notelibrarymanager;

import application.bootstrap.musicpipeline.MusicSetting;
import application.bootstrap.musicpipeline.instrument.InstrumentHandle;
import application.bootstrap.musicpipeline.instrumentmanager.InstrumentManager;
import application.bootstrap.musicpipeline.notesetmanager.NoteSetManager;
import application.bootstrap.musicpipeline.samplermanager.SamplerManager;
import application.bootstrap.musicpipeline.util.NoteUtility;
import editor.bootstrap.infopipeline.InfoSetting;
import editor.bootstrap.infopipeline.infomanager.InfoManager;
import editor.bootstrap.notelibrarypipeline.NoteLibrarySetting;
import editor.bootstrap.recorderpipeline.RecorderSetting;
import editor.bootstrap.tabpipeline.editormessagemanager.EditorMessageManager;
import engine.root.EngineSetting;
import engine.root.ManagerPackage;

public class NoteLibraryManager extends ManagerPackage {

    /*
     * Owns the note library every Note Library tab shows: the instrument
     * picked in the Hierarchy, or the instrument a note set picked there is
     * played as, every note it plays from its lowest to its highest, the
     * note picked last, and the one preview that sounds it. Nothing is
     * listed until one is picked.
     * Picking an instrument loads its samples, so its notes sound at once
     * when previewed or laid; a note previewed sounds for a moment through
     * the sampler and is then let go, fading as the instrument fades. Notes
     * are dragged onto the Timeline through the recorder itself. Each change
     * moves the revision the tab redraws on.
     */

    // Internal
    private InstrumentManager instrumentManager;
    private NoteSetManager noteSetManager;
    private SamplerManager samplerManager;
    private InfoManager infoManager;
    private EditorMessageManager editorMessageManager;

    // Selection
    private short instrumentID;
    private int selectedPitch;

    // Preview
    private int previewHandle;
    private float previewLeft;

    // Status
    private int revision;
    private String statusText;

    // Internal \\

    @Override
    protected void create() {

        // Selection
        this.instrumentID = MusicSetting.INSTRUMENT_NONE;
        this.selectedPitch = EngineSetting.INDEX_NOT_FOUND;

        // Preview
        this.previewHandle = EngineSetting.INDEX_NOT_FOUND;

        // Status
        this.statusText = NoteLibrarySetting.NOTE_LIBRARY_STATUS_READY;
    }

    @Override
    protected void get() {

        this.instrumentManager = get(InstrumentManager.class);
        this.noteSetManager = get(NoteSetManager.class);
        this.samplerManager = get(SamplerManager.class);
        this.infoManager = get(InfoManager.class);
        this.editorMessageManager = get(EditorMessageManager.class);
    }

    @Override
    protected void awake() {

        infoManager.addSelectionListener(
                InfoSetting.INFO_SCHEMA_INSTRUMENTS, entry -> selectInstrument(entry.getEntryName()));
        infoManager.addSelectionListener(
                InfoSetting.INFO_SCHEMA_NOTE_SETS, entry -> selectNoteSet(entry.getEntryName()));
    }

    // Update \\

    @Override
    protected void update() {

        if (previewHandle == EngineSetting.INDEX_NOT_FOUND)
            return;

        this.previewLeft -= internal.getDeltaTime();

        if (previewLeft > 0f)
            return;

        letGoPreview();
    }

    // Selection \\

    public void selectInstrument(String instrumentName) {

        short chosenID;

        try {
            chosenID = instrumentManager.getInstrumentIDFromInstrumentName(instrumentName);
        } catch (InternalException e) {
            setStatus(NoteLibrarySetting.NOTE_LIBRARY_STATUS_REFUSED + e.getMessage());
            return;
        }

        choose(chosenID);
    }

    public void selectNoteSet(String noteSetName) {

        short chosenID = instrumentManager.getInstrumentIDFromNoteSetName(noteSetName);

        if (chosenID == MusicSetting.INSTRUMENT_NONE) {
            setStatus(NoteLibrarySetting.NOTE_LIBRARY_STATUS_UNPLAYED + noteSetName);
            return;
        }

        choose(chosenID);
    }

    private void choose(short chosenID) {

        if (chosenID == instrumentID)
            return;

        letGoPreview();
        this.instrumentID = chosenID;
        this.selectedPitch = EngineSetting.INDEX_NOT_FOUND;
        noteSetManager.prepare(getInstrument().getNoteSetID());
        setStatus(NoteLibrarySetting.NOTE_LIBRARY_STATUS_SELECTED + getInstrument().getDisplayName());
    }

    public void previewNote(int pitch) {

        if (!hasInstrument() || !getInstrument().plays(pitch))
            return;

        letGoPreview();
        this.selectedPitch = pitch;
        this.previewHandle = samplerManager.noteOn(instrumentID, pitch, RecorderSetting.RECORDER_NOTE_VELOCITY);
        this.previewLeft = NoteLibrarySetting.NOTE_LIBRARY_PREVIEW_SECONDS;
        setStatus(NoteLibrarySetting.NOTE_LIBRARY_STATUS_PLAYING + NoteUtility.toNoteName(pitch));
    }

    private void letGoPreview() {

        if (previewHandle == EngineSetting.INDEX_NOT_FOUND)
            return;

        samplerManager.noteOff(previewHandle);
        this.previewHandle = EngineSetting.INDEX_NOT_FOUND;
    }

    // Utility \\

    private void setStatus(String statusText) {

        this.statusText = statusText;
        editorMessageManager.report(statusText);
        revision++;
    }

    // Accessible \\

    public boolean hasInstrument() {
        return instrumentID != MusicSetting.INSTRUMENT_NONE;
    }

    public InstrumentHandle getInstrument() {
        return instrumentManager.getInstrumentHandleFromInstrumentID(instrumentID);
    }

    public int getSelectedPitch() {
        return selectedPitch;
    }

    public int getRevision() {
        return revision;
    }

    public String getStatusText() {
        return statusText;
    }
}
