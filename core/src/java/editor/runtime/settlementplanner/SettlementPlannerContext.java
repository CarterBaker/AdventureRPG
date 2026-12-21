package editor.runtime.settlementplanner;

import editor.bootstrap.propertiespipeline.properties.PropertiesProvider;
import editor.bootstrap.propertiespipeline.propertiesmanager.PropertiesSourceSystem;
import editor.bootstrap.propertiespipeline.util.PropertiesContent;
import editor.bootstrap.settlementplannerpipeline.settlementplannermanager.SettlementPlannerMenuSystem;
import engine.root.ContextPackage;

public class SettlementPlannerContext extends ContextPackage implements PropertiesProvider {

    /*
     * Editor tab for choosing what the World Editor places, the way a brush
     * panel chooses a brush: the catalogue of village layouts and
     * constructs, the architectures the chosen settlement can be built in,
     * its layout or a construct's turns, and the placements standing in the
     * pixel last selected, with the edited one's exact coordinates. It is all
     * words; a catalogue row dragged onto a World Editor stands the design
     * where it is dropped. The design, its placements and their live edits
     * live in the editor.
     */

    // Internal \\

    @Override
    protected void create() {

        create(SettlementPlannerMenuSystem.class);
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
