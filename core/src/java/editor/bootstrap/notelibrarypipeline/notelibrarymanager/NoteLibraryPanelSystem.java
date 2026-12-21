package editor.bootstrap.notelibrarypipeline.notelibrarymanager;

import application.bootstrap.menupipeline.element.ElementInstance;
import application.bootstrap.menupipeline.menu.MenuInstance;
import application.bootstrap.menupipeline.menumanager.MenuManager;
import application.bootstrap.musicpipeline.instrument.InstrumentHandle;
import application.bootstrap.musicpipeline.util.NoteUtility;
import application.bootstrap.renderpipeline.RenderSetting;
import application.bootstrap.renderpipeline.fbomanager.FBOManager;
import application.kernel.windowpipeline.window.WindowInstance;
import editor.bootstrap.notelibrarypipeline.NoteLibrarySetting;
import engine.root.EngineSetting;
import engine.root.SystemPackage;

public class NoteLibraryPanelSystem extends SystemPackage {

    /*
     * Binds this window to a UI render target and shows the note library.
     * When the library's revision moves it refills the list — a head for
     * every octave and beneath it a row for each note the instrument plays,
     * named and numbered, picked up to drag it onto the Timeline, with a
     * button to sound it, the note picked last marked — the instrument's
     * details and the status line. Both lists stay empty until an instrument
     * or a note set is picked.
     */

    // Internal
    private MenuManager menuManager;
    private FBOManager fboManager;
    private NoteLibraryManager noteLibraryManager;

    // Menus
    private MenuInstance menuInstance;
    private ElementInstance elementInstance;
    private ElementInstance listTitleElementInstance;

    // State
    private int shownRevision;

    // Internal \\

    @Override
    protected void create() {

        // State
        this.shownRevision = EngineSetting.INDEX_NOT_FOUND;
    }

    @Override
    protected void get() {

        this.menuManager = get(MenuManager.class);
        this.fboManager = get(FBOManager.class);
        this.noteLibraryManager = get(NoteLibraryManager.class);
    }

    @Override
    protected void awake() {

        WindowInstance windowInstance = context.getWindow();

        menuManager.setMenuTargetFbo(windowInstance, fboManager.cloneFbo(RenderSetting.FBO_UI, windowInstance));
        this.menuInstance = menuManager.openMenu(NoteLibrarySetting.NOTE_LIBRARY_MENU, windowInstance);

        this.elementInstance = requireEntryPoint(NoteLibrarySetting.ENTRY_STATUS);
        this.listTitleElementInstance = requireEntryPoint(NoteLibrarySetting.ENTRY_LIST_TITLE);

        requireEntryPoint(NoteLibrarySetting.ENTRY_NOTES);
        requireEntryPoint(NoteLibrarySetting.ENTRY_DETAILS);
    }

    private ElementInstance requireEntryPoint(int entryPoint) {

        ElementInstance elementInstance = menuInstance.getEntryPoint(entryPoint);

        if (elementInstance == null)
            throwException("Note library menu '" + NoteLibrarySetting.NOTE_LIBRARY_MENU + "' has no entry point "
                    + entryPoint + ".");

        return elementInstance;
    }

    // Update \\

    @Override
    protected void update() {

        if (noteLibraryManager.getRevision() == shownRevision)
            return;

        this.shownRevision = noteLibraryManager.getRevision();
        elementInstance.setFontText(noteLibraryManager.getStatusText());
        refreshNotes();
        refreshDetails();
    }

    // Notes \\

    private void refreshNotes() {

        menuManager.ejectAll(menuInstance, NoteLibrarySetting.ENTRY_NOTES);

        if (!noteLibraryManager.hasInstrument()) {
            listTitleElementInstance.setFontText(NoteLibrarySetting.TEXT_LIST_TITLE);
            return;
        }

        InstrumentHandle instrumentHandle = noteLibraryManager.getInstrument();

        listTitleElementInstance.setFontText(String.format(NoteLibrarySetting.FORMAT_LIST_TITLE,
                instrumentHandle.getDisplayName(), instrumentHandle.getHigh() - instrumentHandle.getLow() + 1));

        for (int pitch = instrumentHandle.getLow(); pitch <= instrumentHandle.getHigh(); pitch++) {

            if (pitch == instrumentHandle.getLow() || pitch % NoteLibrarySetting.NOTES_PER_OCTAVE == 0)
                injectHeader(NoteLibrarySetting.ENTRY_NOTES, String.format(NoteLibrarySetting.FORMAT_OCTAVE,
                        Math.floorDiv(pitch, NoteLibrarySetting.NOTES_PER_OCTAVE) - 1));

            injectNote(pitch);
        }
    }

    private void injectNote(int pitch) {

        String pitchText = Integer.toString(pitch);
        ElementInstance elementInstance = menuManager.inject(
                menuInstance,
                NoteLibrarySetting.ENTRY_NOTES,
                pitch == noteLibraryManager.getSelectedPitch()
                        ? NoteLibrarySetting.TEMPLATE_NOTE_ROW_SELECTED
                        : NoteLibrarySetting.TEMPLATE_NOTE_ROW);

        elementInstance.findChildById(NoteLibrarySetting.ELEMENT_ROW_SELECT).setOnDragArgOverride(pitchText);
        elementInstance.findChildById(NoteLibrarySetting.ELEMENT_ROW_PLAY).setActionArgOverride(pitchText);
        elementInstance.findChildById(NoteLibrarySetting.ELEMENT_ROW_LABEL).setFontText(NoteUtility.toNoteName(pitch));
        elementInstance.findChildById(NoteLibrarySetting.ELEMENT_ROW_VALUE).setFontText(pitchText);
    }

    // Details \\

    private void refreshDetails() {

        menuManager.ejectAll(menuInstance, NoteLibrarySetting.ENTRY_DETAILS);

        if (!noteLibraryManager.hasInstrument())
            return;

        InstrumentHandle instrumentHandle = noteLibraryManager.getInstrument();

        injectHeader(NoteLibrarySetting.ENTRY_DETAILS, instrumentHandle.getDisplayName());
        injectDetail(NoteLibrarySetting.TEXT_INSTRUMENT, instrumentHandle.getInstrumentName());
        injectDetail(NoteLibrarySetting.TEXT_NOTE_SET, instrumentHandle.getNoteSetHandle().getNoteSetName());
        injectDetail(NoteLibrarySetting.TEXT_RANGE, String.format(NoteLibrarySetting.FORMAT_RANGE,
                NoteUtility.toNoteName(instrumentHandle.getLow()), NoteUtility.toNoteName(instrumentHandle.getHigh())));
        injectDetail(NoteLibrarySetting.TEXT_POLYPHONY, Integer.toString(instrumentHandle.getPolyphony()));
        injectDetail(NoteLibrarySetting.TEXT_PERCUSSION,
                instrumentHandle.isPercussion() ? NoteLibrarySetting.TEXT_YES : NoteLibrarySetting.TEXT_NO);
        injectText(NoteLibrarySetting.ENTRY_DETAILS, NoteLibrarySetting.TEXT_DRAG_HINT);
        injectText(NoteLibrarySetting.ENTRY_DETAILS, NoteLibrarySetting.TEXT_CHORD_HINT);
    }

    private void injectDetail(String label, String value) {

        ElementInstance elementInstance = menuManager.inject(
                menuInstance, NoteLibrarySetting.ENTRY_DETAILS, NoteLibrarySetting.TEMPLATE_DETAIL_ROW);

        elementInstance.findChildById(NoteLibrarySetting.ELEMENT_ROW_LABEL).setFontText(label);
        elementInstance.findChildById(NoteLibrarySetting.ELEMENT_ROW_VALUE).setFontText(value);
    }

    // Utility \\

    private void injectHeader(int entryPoint, String text) {
        menuManager.inject(menuInstance, entryPoint, NoteLibrarySetting.TEMPLATE_HEADER_ROW)
                .findChildById(NoteLibrarySetting.ELEMENT_ROW_LABEL).setFontText(text);
    }

    private void injectText(int entryPoint, String text) {
        menuManager.inject(menuInstance, entryPoint, NoteLibrarySetting.TEMPLATE_TEXT_ROW)
                .findChildById(NoteLibrarySetting.ELEMENT_ROW_LABEL).setFontText(text);
    }
}
