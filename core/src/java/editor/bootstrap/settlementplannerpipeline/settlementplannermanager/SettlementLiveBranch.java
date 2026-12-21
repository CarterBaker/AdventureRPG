package editor.bootstrap.settlementplannerpipeline.settlementplannermanager;

import application.bootstrap.worldpipeline.settlementmanager.SettlementManager;
import application.bootstrap.worldpipeline.world.WorldPlacementKind;
import editor.bootstrap.infopipeline.InfoSetting;
import editor.bootstrap.infopipeline.infoentry.InfoEntryStruct;
import editor.bootstrap.infopipeline.infomanager.InfoManager;
import editor.bootstrap.settlementplannerpipeline.SettlementPlannerSetting;
import editor.bootstrap.worldeditorpipeline.worldeditormanager.WorldEditorManager;
import engine.root.BranchPackage;
import engine.root.UtilityPackage.InternalException;

class SettlementLiveBranch extends BranchPackage {

    /*
     * Carries layout edits from the Info Panel into the engine as they are
     * made, saved or not: an edited or reverted layout is rebuilt live, every
     * settlement of the world is settled and planned again, the maps and
     * preview terrain restream, and the planner shows its design anew. An
     * edit the engine refuses leaves the layout as it was and reports why, in
     * the planner's status and the log. The planner's Edit Type opens the
     * designed settlement or construct in the hierarchy, where it is edited,
     * and one selected there becomes the planner's design.
     */

    // Internal
    private InfoManager infoManager;
    private SettlementManager settlementManager;
    private WorldEditorManager worldEditorManager;
    private SettlementPlannerManager settlementPlannerManager;

    // Internal \\

    @Override
    protected void get() {

        this.infoManager = get(InfoManager.class);
        this.settlementManager = get(SettlementManager.class);
        this.worldEditorManager = get(WorldEditorManager.class);
        this.settlementPlannerManager = get(SettlementPlannerManager.class);
    }

    @Override
    protected void awake() {

        infoManager.addChangeListener(InfoSetting.INFO_SCHEMA_LAYOUTS, this::rebuildLayout);
        infoManager.addSelectionListener(
                InfoSetting.INFO_SCHEMA_LAYOUTS,
                entry -> settlementPlannerManager.selectEntryByName(
                        WorldPlacementKind.SETTLEMENT, entry.getEntryName()));
        infoManager.addSelectionListener(
                InfoSetting.INFO_SCHEMA_CONSTRUCTS,
                entry -> settlementPlannerManager.selectEntryByName(
                        WorldPlacementKind.CONSTRUCT, entry.getEntryName()));
    }

    // Selection \\

    void selectInHierarchy(String schemaName, String entryName) {
        infoManager.selectEntry(schemaName, entryName, entryName);
    }

    // Live Edit \\

    private void rebuildLayout(InfoEntryStruct infoEntryStruct) {

        try {
            settlementManager.rebuildLayout(infoEntryStruct.getEntryName(), infoEntryStruct.getArpg());
        } catch (InternalException e) {
            errorLog(e.getMessage());
            settlementPlannerManager.setStatusMessage(
                    SettlementPlannerSetting.SETTLEMENT_PLANNER_MESSAGE_TYPE_REFUSED + e.getMessage());
            return;
        }

        if (settlementPlannerManager.getWorldHandle() != null)
            worldEditorManager.restreamWorld(settlementPlannerManager.getWorldHandle());

        settlementPlannerManager.refreshCatalogue();
        settlementPlannerManager.setStatusMessage(
                SettlementPlannerSetting.SETTLEMENT_PLANNER_MESSAGE_TYPE_LIVE + infoEntryStruct.getEntryName());
    }
}
