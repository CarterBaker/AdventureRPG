package editor.runtime.hierarchy;

import editor.bootstrap.filemenupipeline.filemenu.FileMenuProvider;
import editor.bootstrap.filemenupipeline.filemenu.FileMenuTableStruct;
import editor.bootstrap.filemenupipeline.filemenumanager.FileMenuSourceSystem;
import editor.bootstrap.infopipeline.InfoSetting;
import editor.bootstrap.infopipeline.infomanager.HierarchyPanelSystem;
import editor.bootstrap.propertiespipeline.properties.PropertiesProvider;
import editor.bootstrap.propertiespipeline.propertiesmanager.PropertiesSourceSystem;
import editor.bootstrap.propertiespipeline.util.PropertiesContent;
import engine.root.ContextPackage;

public class HierarchyContext extends ContextPackage implements PropertiesProvider, FileMenuProvider {

    /*
     * Editor tab showing a hierarchy panel. The engine's HierarchyManager lays
     * out and drives every tab; this context only hosts the panel.
     */

    // Internal \\

    @Override
    protected void create() {

        create(HierarchyPanelSystem.class);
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
        return InfoSetting.FILE_MENU_INFO;
    }
}
