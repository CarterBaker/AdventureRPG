package editor.runtime.loreeditor;

import editor.bootstrap.filemenupipeline.filemenu.FileMenuProvider;
import editor.bootstrap.filemenupipeline.filemenu.FileMenuTableStruct;
import editor.bootstrap.filemenupipeline.filemenumanager.FileMenuSourceSystem;
import editor.bootstrap.loreeditorpipeline.LoreEditorSetting;
import editor.bootstrap.loreeditorpipeline.loreeditormanager.LoreEditorPanelSystem;
import editor.bootstrap.propertiespipeline.properties.PropertiesProvider;
import editor.bootstrap.propertiespipeline.propertiesmanager.PropertiesSourceSystem;
import editor.bootstrap.propertiespipeline.util.PropertiesContent;
import engine.root.ContextPackage;

public class LoreEditorContext extends ContextPackage implements PropertiesProvider, FileMenuProvider {

    /*
     * Editor tab, the Dialogue menu's, listing the lore written by hand: what happened, the great secrets among it, and
     * how the world works. The entry picked is changed in Properties; File makes, copies, saves and deletes entries.
     * All state lives in LoreEditorManager and InfoManager; this tab only shows it.
     */

    // Internal \\

    @Override
    protected void create() {

        create(LoreEditorPanelSystem.class);
        create(PropertiesSourceSystem.class);
        create(FileMenuSourceSystem.class);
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

    // File Menu \\

    @Override
    public FileMenuTableStruct getFileMenuTable() {
        return LoreEditorSetting.FILE_MENU_LORE_EDITOR;
    }
}
