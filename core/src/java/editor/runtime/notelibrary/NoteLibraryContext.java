package editor.runtime.notelibrary;

import editor.bootstrap.notelibrarypipeline.notelibrarymanager.NoteLibraryPanelSystem;
import editor.bootstrap.propertiespipeline.properties.PropertiesProvider;
import editor.bootstrap.propertiespipeline.propertiesmanager.PropertiesSourceSystem;
import editor.bootstrap.propertiespipeline.util.PropertiesContent;
import engine.root.ContextPackage;

public class NoteLibraryContext extends ContextPackage implements PropertiesProvider {

    /*
     * Editor tab for the notes of the instrument picked in the Hierarchy:
     * every note it plays, octave by octave, each with a button that sounds
     * it, and the instrument's details. A note is picked up from its row and
     * let go over the Timeline to lay it there as a note clip, stretched
     * like any clip to hold the note longer. All state lives in
     * NoteLibraryManager; this tab only shows it and hands clicks and drags
     * to NoteLibraryBranch.
     */

    // Internal \\

    @Override
    protected void create() {

        create(NoteLibraryPanelSystem.class);
        create(PropertiesSourceSystem.class);
    }

    @Override
    protected void awake() {
        getWindow().setCaptureEligible(false);
    }

    // Properties \\

    @Override
    public PropertiesContent getPropertiesContent() {
        return PropertiesContent.INFO;
    }
}
