package application.runtime.menueventsmanager.menus.structurebench;

import application.bootstrap.entitypipeline.player.UseTargetStruct;
import application.bootstrap.entitypipeline.playermanager.PlayerManager;
import application.bootstrap.itempipeline.itemdefinition.ItemStation;
import application.bootstrap.worldpipeline.constructdraftmanager.ConstructDraftManager;
import application.kernel.inputpipeline.inputmanager.InputManager;
import application.kernel.windowpipeline.window.WindowInstance;
import application.runtime.structurebench.StructureBenchSystem;
import engine.root.BranchPackage;
import engine.settings.KeyBindings;

public class StructureBenchBranch extends BranchPackage {

    /*
     * Menu event handlers for the builder's bench; every action works on the
     * site of this window's bench. Activating a builder's station where it
     * stands opens the bench about the player, found through the same use
     * target a chest is opened through.
     */

    // Internal
    private StructureBenchSystem structureBenchSystem;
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
        this.structureBenchSystem = get(StructureBenchSystem.class);
        this.constructDraftManager = get(ConstructDraftManager.class);
        this.playerManager = get(PlayerManager.class);
        this.inputManager = get(InputManager.class);
    }

    @Override
    protected void update() {

        WindowInstance window = context.getWindow();
        int windowID = window.getWindowID();

        if (structureBenchSystem.isOpen()
                || !playerManager.isPlayingForWindow(windowID)
                || !inputManager.bindingClicked(KeyBindings.ACTIVATE, window)
                || !playerManager.findUseTargetForWindow(windowID, useTarget)
                || useTarget.getItemDefinitionHandle().getStation() != ItemStation.BUILDER)
            return;

        structureBenchSystem.open(playerManager.getPlayerForWindow(windowID));
    }

    // Bench \\

    public void closeBench() {
        structureBenchSystem.close();
    }

    // A structure picked by its resource name from the list
    public void chooseStructure(String constructName) {
        constructDraftManager.chooseSite(structureBenchSystem.getSite(), constructName);
    }

    public void previousStructure() {
        constructDraftManager.stepSite(structureBenchSystem.getSite(), -1);
    }

    public void nextStructure() {
        constructDraftManager.stepSite(structureBenchSystem.getSite(), 1);
    }

    public void turnLeft() {
        constructDraftManager.turnSite(structureBenchSystem.getSite(), -1);
    }

    public void turnRight() {
        constructDraftManager.turnSite(structureBenchSystem.getSite(), 1);
    }

    public void storeyDown() {
        constructDraftManager.stepSiteLevel(structureBenchSystem.getSite(), -1);
    }

    public void storeyUp() {
        constructDraftManager.stepSiteLevel(structureBenchSystem.getSite(), 1);
    }

    public void placeStructure() {
        constructDraftManager.placeSite(structureBenchSystem.getSite());
    }

    public void pickUpStructure() {
        constructDraftManager.pickUpSite(structureBenchSystem.getSite());
    }

    public void takeDownStructure() {
        constructDraftManager.removeSite(structureBenchSystem.getSite());
    }
}
