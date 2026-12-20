package application.runtime.menueventsmanager.menus.structuretable;

import application.bootstrap.craftingpipeline.CraftingSetting;
import application.bootstrap.craftingpipeline.drafting.DraftLeave;
import application.bootstrap.craftingpipeline.drafting.DraftStorage;
import application.bootstrap.entitypipeline.player.UseTargetStruct;
import application.bootstrap.entitypipeline.playermanager.PlayerManager;
import application.bootstrap.itempipeline.itemdefinition.ItemStation;
import application.bootstrap.worldpipeline.constructdraft.ConstructDraftSessionInstance;
import application.bootstrap.worldpipeline.constructdraft.ConstructDraftTool;
import application.bootstrap.worldpipeline.constructdraftmanager.ConstructDraftManager;
import application.kernel.inputpipeline.inputmanager.InputManager;
import application.kernel.windowpipeline.window.WindowInstance;
import application.runtime.structuretable.StructureTableDialogSystem;
import application.runtime.structuretable.StructureTableSystem;
import engine.root.BranchPackage;
import engine.settings.KeyBindings;
import engine.util.arpg.ArpgUtility;

public class StructureTableBranch extends BranchPackage {

    /*
     * Menu event handlers for the structure drafting table, the same in the
     * game and the editor; every action works on the session of this
     * window's table. In the game, activating an architect's station where it
     * stands opens the table writing to the player's saves, found through the
     * same use target a chest is opened through. Starting, opening and
     * closing go through StructureTableDialogSystem, which asks first over
     * unsaved work, as do its dialogs' own buttons.
     */

    // Internal
    private StructureTableSystem structureTableSystem;
    private StructureTableDialogSystem structureTableDialogSystem;
    private ConstructDraftManager constructDraftManager;
    private PlayerManager playerManager;
    private InputManager inputManager;

    // Use — what the activate binding would use
    private UseTargetStruct useTarget;

    // Base \\

    @Override
    protected void create() {

        // Use
        this.useTarget = new UseTargetStruct();
    }

    @Override
    protected void get() {
        this.structureTableSystem = get(StructureTableSystem.class);
        this.structureTableDialogSystem = get(StructureTableDialogSystem.class);
        this.constructDraftManager = get(ConstructDraftManager.class);
        this.playerManager = get(PlayerManager.class);
        this.inputManager = get(InputManager.class);
    }

    @Override
    protected void update() {

        WindowInstance window = context.getWindow();
        int windowID = window.getWindowID();

        if (structureTableSystem.isOpen()
                || !playerManager.isPlayingForWindow(windowID)
                || !inputManager.bindingClicked(KeyBindings.ACTIVATE, window)
                || !playerManager.findUseTargetForWindow(windowID, useTarget)
                || useTarget.getItemDefinitionHandle().getStation() != ItemStation.ARCHITECT)
            return;

        structureTableSystem.open(DraftStorage.SAVES, playerManager.getPlayerForWindow(windowID));
    }

    // Table \\

    public void closeTable() {
        structureTableDialogSystem.requestLeave(DraftLeave.CLOSE, CraftingSetting.DRAFTING_NAME_NONE);
    }

    // File \\

    public void beginNaming() {
        structureTableSystem.beginNaming();
    }

    public void newStructure() {
        structureTableDialogSystem.requestLeave(DraftLeave.NEW, CraftingSetting.DRAFTING_NAME_NONE);
    }

    public void openStructureList() {
        structureTableDialogSystem.openStructureList();
    }

    // A structure picked by its resource name from the list Open shows
    public void pickStructure(String constructName) {
        structureTableDialogSystem.pickStructure(constructName);
    }

    public void saveStructure() {
        structureTableDialogSystem.save();
    }

    public void undo() {
        constructDraftManager.undo(session());
    }

    public void redo() {
        constructDraftManager.redo(session());
    }

    // Dialogs \\

    public void confirmSave() {
        structureTableDialogSystem.confirmSave();
    }

    public void confirmDiscard() {
        structureTableDialogSystem.confirmDiscard();
    }

    public void closeDialog() {
        structureTableDialogSystem.closeDialog();
    }

    // Tools \\

    public void selectTool(String toolName) {
        constructDraftManager.selectTool(session(), ArpgUtility.toEnum(toolName, ConstructDraftTool.class));
    }

    public void previousOption() {
        constructDraftManager.stepOption(session(), -1);
    }

    public void nextOption() {
        constructDraftManager.stepOption(session(), 1);
    }

    public void turnLeft() {
        constructDraftManager.turn(session(), -1);
    }

    public void turnRight() {
        constructDraftManager.turn(session(), 1);
    }

    public void pitchDown() {
        constructDraftManager.stepRoofPitch(session(), -1);
    }

    public void pitchUp() {
        constructDraftManager.stepRoofPitch(session(), 1);
    }

    // Sheet \\

    public void zoomOut() {
        constructDraftManager.zoom(session(), -1);
    }

    public void zoomIn() {
        constructDraftManager.zoom(session(), 1);
    }

    // Storeys \\

    public void storeyDown() {
        constructDraftManager.stepStorey(session(), -1);
    }

    public void storeyUp() {
        constructDraftManager.stepStorey(session(), 1);
    }

    public void addStorey() {
        constructDraftManager.addStorey(session());
    }

    public void removeStorey() {
        constructDraftManager.removeStorey(session());
    }

    // Utility \\

    private ConstructDraftSessionInstance session() {
        return structureTableSystem.getSession();
    }
}
