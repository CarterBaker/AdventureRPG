package editor.runtime.filters;

import editor.bootstrap.propertiespipeline.properties.PropertiesProvider;
import editor.bootstrap.propertiespipeline.propertiesmanager.PropertiesSourceSystem;
import editor.bootstrap.propertiespipeline.util.PropertiesContent;
import editor.bootstrap.recorderpipeline.recordermanager.FiltersPanelSystem;
import engine.root.ContextPackage;

public class FiltersContext extends ContextPackage implements PropertiesProvider {

    /*
     * Editor tab for the filters, beside the transitions and listed as they
     * are: every look photo mode offers by name, the one picked marked with
     * what it does to the picture. A filter is picked up from its row and let
     * go over a clip on a Recorder tab's timeline to lay it over everything
     * the clip shows, or laid on the selected clip by the Tools tab's Apply
     * Filter. Filters are content, made and changed in the Hierarchy and Info
     * Panel. All state lives in RecorderManager; this tab only shows it and
     * hands drags to RecorderBranch.
     */

    // Internal \\

    @Override
    protected void create() {

        create(FiltersPanelSystem.class);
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
