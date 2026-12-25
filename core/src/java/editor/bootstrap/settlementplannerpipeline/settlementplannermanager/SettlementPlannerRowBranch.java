package editor.bootstrap.settlementplannerpipeline.settlementplannermanager;

import application.bootstrap.worldpipeline.WorldSetting;
import editor.bootstrap.charactereditorpipeline.charactereditor.CharacterViewRowStruct;
import editor.bootstrap.propertiespipeline.properties.PropertyRowSource;
import editor.bootstrap.settlementplannerpipeline.SettlementPlannerSetting;
import engine.root.BranchPackage;
import it.unimi.dsi.fastutil.objects.ObjectArrayList;

public class SettlementPlannerRowBranch extends BranchPackage implements PropertyRowSource {

    /*
     * Lists the placement being edited in the Properties tab, or the next one to be stood while none is: what it is, a
     * settlement's architecture and layout or a construct's turns, and once it stands, where, and what it plans to.
     */

    // Internal
    private SettlementPlannerManager settlementPlannerManager;

    // Internal \\

    @Override
    protected void get() {
        this.settlementPlannerManager = get(SettlementPlannerManager.class);
    }

    // Rows \\

    @Override
    public int getRowRevision() {
        return settlementPlannerManager.getRevision();
    }

    @Override
    public String getRowTitle() {
        return settlementPlannerManager.isEditing()
                ? SettlementPlannerSetting.SETTLEMENT_PLANNER_ROWS_TITLE
                : SettlementPlannerSetting.SETTLEMENT_PLANNER_ROWS_TITLE_NEXT;
    }

    @Override
    public void buildRows(ObjectArrayList<CharacterViewRowStruct> rows) {

        if (settlementPlannerManager.getSelectedEntry() == null)
            return;

        rows.add(CharacterViewRowStruct.choice(
                SettlementPlannerSetting.SETTLEMENT_PLANNER_KEY_ENTRY,
                SettlementPlannerSetting.SETTLEMENT_PLANNER_LABEL_ENTRY,
                settlementPlannerManager.getSelectedEntry().getDisplayName()));

        if (settlementPlannerManager.isDesigningSettlement())
            buildSettlementRows(rows);
        else
            rows.add(CharacterViewRowStruct.choice(
                    SettlementPlannerSetting.SETTLEMENT_PLANNER_KEY_TURN,
                    SettlementPlannerSetting.SETTLEMENT_PLANNER_LABEL_TURN,
                    Integer.toString(settlementPlannerManager.getQuarterTurns())));

        if (settlementPlannerManager.isEditing())
            buildPlacedRows(rows);
    }

    private void buildSettlementRows(ObjectArrayList<CharacterViewRowStruct> rows) {

        rows.add(CharacterViewRowStruct.choice(
                SettlementPlannerSetting.SETTLEMENT_PLANNER_KEY_ARCHITECTURE,
                SettlementPlannerSetting.SETTLEMENT_PLANNER_LABEL_ARCHITECTURE,
                settlementPlannerManager.describeArchitecture()));
        rows.add(CharacterViewRowStruct.ranged(
                SettlementPlannerSetting.SETTLEMENT_PLANNER_KEY_LAYOUT,
                SettlementPlannerSetting.SETTLEMENT_PLANNER_LABEL_LAYOUT,
                Integer.toString(settlementPlannerManager.getLayout()),
                settlementPlannerManager.getLayout(),
                WorldSetting.WORLD_PLACEMENT_LAYOUT_CELL,
                WorldSetting.WORLD_PLACEMENT_LAYOUT_MAX,
                1f));
    }

    private void buildPlacedRows(ObjectArrayList<CharacterViewRowStruct> rows) {

        rows.add(CharacterViewRowStruct.number(
                SettlementPlannerSetting.SETTLEMENT_PLANNER_KEY_X,
                SettlementPlannerSetting.SETTLEMENT_PLANNER_LABEL_X,
                settlementPlannerManager.formatEditedX()));
        rows.add(CharacterViewRowStruct.number(
                SettlementPlannerSetting.SETTLEMENT_PLANNER_KEY_Z,
                SettlementPlannerSetting.SETTLEMENT_PLANNER_LABEL_Z,
                settlementPlannerManager.formatEditedZ()));
        rows.add(CharacterViewRowStruct.item(
                SettlementPlannerSetting.SETTLEMENT_PLANNER_KEY_PLAN,
                settlementPlannerManager.describePlan(),
                false));
    }

    @Override
    public void stepRow(String key, int steps) {
        switch (key) {
            case SettlementPlannerSetting.SETTLEMENT_PLANNER_KEY_ENTRY -> settlementPlannerManager.cycleEntry(steps);
            case SettlementPlannerSetting.SETTLEMENT_PLANNER_KEY_ARCHITECTURE ->
                    settlementPlannerManager.cycleArchitecture(steps);
            case SettlementPlannerSetting.SETTLEMENT_PLANNER_KEY_LAYOUT -> settlementPlannerManager.stepLayout(steps);
            case SettlementPlannerSetting.SETTLEMENT_PLANNER_KEY_TURN -> settlementPlannerManager.turn(steps);
            case SettlementPlannerSetting.SETTLEMENT_PLANNER_KEY_X -> settlementPlannerManager.stepEdited(steps, 0);
            case SettlementPlannerSetting.SETTLEMENT_PLANNER_KEY_Z -> settlementPlannerManager.stepEdited(0, steps);
            default -> throwException("The settlement planner has no value to step: \"" + key + "\"");
        }
    }

    // Text \\

    @Override
    public String getRowText(String key) {
        return switch (key) {
            case SettlementPlannerSetting.SETTLEMENT_PLANNER_KEY_LAYOUT ->
                    Integer.toString(settlementPlannerManager.getLayout());
            case SettlementPlannerSetting.SETTLEMENT_PLANNER_KEY_X -> settlementPlannerManager.formatEditedX();
            case SettlementPlannerSetting.SETTLEMENT_PLANNER_KEY_Z -> settlementPlannerManager.formatEditedZ();
            default -> "";
        };
    }

    @Override
    public boolean isRowTextValid(String key, String text) {
        return key.equals(SettlementPlannerSetting.SETTLEMENT_PLANNER_KEY_LAYOUT)
                ? settlementPlannerManager.isLayoutValid(text)
                : settlementPlannerManager.isCoordinateValid(text);
    }

    @Override
    public void setRowText(String key, String text) {
        switch (key) {
            case SettlementPlannerSetting.SETTLEMENT_PLANNER_KEY_LAYOUT -> settlementPlannerManager.setLayout(text);
            case SettlementPlannerSetting.SETTLEMENT_PLANNER_KEY_X -> settlementPlannerManager.setEditedX(text);
            case SettlementPlannerSetting.SETTLEMENT_PLANNER_KEY_Z -> settlementPlannerManager.setEditedZ(text);
            default -> throwException("The settlement planner has no value to type: \"" + key + "\"");
        }
    }
}
