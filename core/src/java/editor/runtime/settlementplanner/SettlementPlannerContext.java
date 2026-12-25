package editor.runtime.settlementplanner;

import editor.bootstrap.propertiespipeline.properties.PropertyRowProvider;
import editor.bootstrap.propertiespipeline.properties.PropertyRowSource;
import editor.bootstrap.propertiespipeline.propertiesmanager.PropertiesSourceSystem;
import editor.bootstrap.propertiespipeline.util.PropertiesContent;
import editor.bootstrap.settlementplannerpipeline.settlementplannermanager.SettlementPlannerManager;
import editor.bootstrap.settlementplannerpipeline.settlementplannermanager.SettlementPlannerMenuSystem;
import editor.bootstrap.toolpipeline.tool.ToolActionProvider;
import editor.bootstrap.toolpipeline.tool.ToolCanvasProvider;
import editor.bootstrap.toolpipeline.toolmanager.ToolCanvasSystem;
import editor.bootstrap.toolpipeline.util.ToolCanvas;
import engine.root.ContextPackage;

public class SettlementPlannerContext extends ContextPackage
        implements ToolCanvasProvider, ToolActionProvider, PropertyRowProvider {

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

    // Internal
    private SettlementPlannerManager settlementPlannerManager;

    // Internal \\

    @Override
    protected void create() {

        create(SettlementPlannerMenuSystem.class);
        create(ToolCanvasSystem.class);
        create(PropertiesSourceSystem.class);
    }

    @Override
    protected void get() {
        this.settlementPlannerManager = get(SettlementPlannerManager.class);
    }

    @Override
    protected void awake() {
        getWindow().setCaptureEligible(false);
    }

    // Tools \\

    @Override
    public ToolCanvas getToolCanvas() {
        return ToolCanvas.SETTLEMENTS;
    }

    @Override
    public void runToolAction(String actionKey) {
        settlementPlannerManager.runAction(actionKey, getWindow());
    }

    // Properties \\

    @Override
    public PropertiesContent getPropertiesContent() {
        return PropertiesContent.ROWS;
    }

    @Override
    public PropertyRowSource getPropertyRows() {
        return settlementPlannerManager.getRows();
    }
}
