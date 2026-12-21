package application.bootstrap.menupipeline.menueventsmanager.menus.shipdesign;

import application.bootstrap.craftingpipeline.drafting.DraftLeave;
import application.bootstrap.craftingpipeline.drafting.DraftStorage;
import application.bootstrap.entitypipeline.player.UseTargetStruct;
import application.bootstrap.entitypipeline.playermanager.PlayerManager;
import application.bootstrap.itempipeline.itemdefinition.ItemStation;
import application.bootstrap.shipwrightpipeline.ShipwrightSetting;
import application.bootstrap.shipwrightpipeline.shipdesign.ShipDesignSessionInstance;
import application.bootstrap.shipwrightpipeline.shipdesign.ShipDesignTool;
import application.bootstrap.shipwrightpipeline.shipdesignmanager.ShipDesignDialogSystem;
import application.bootstrap.shipwrightpipeline.shipdesignmanager.ShipDesignManager;
import application.bootstrap.shipwrightpipeline.shipdesignmanager.ShipDesignSystem;
import application.kernel.inputpipeline.inputmanager.InputManager;
import application.kernel.windowpipeline.window.WindowInstance;
import engine.root.BranchPackage;
import engine.settings.KeyBindings;
import engine.util.arpg.ArpgUtility;

public class ShipDesignBranch extends BranchPackage {

    /*
     * Menu event handlers for the painter's easel, the same in the game and
     * the editor; every action works on the session of this window's easel. Activating a painter's easel where it
     * stands, in the world or aboard a vehicle, opens it, found through the
     * same use target a chest is opened through. Starting, opening and
     * walking away go through ShipDesignDialogSystem, which asks first over
     * unsaved work, as do its dialogs' own buttons.
     */

    // Internal
    private ShipDesignSystem shipDesignSystem;
    private ShipDesignDialogSystem shipDesignDialogSystem;
    private ShipDesignManager shipDesignManager;
    private PlayerManager playerManager;
    private InputManager inputManager;

    // Use
    private UseTargetStruct useTargetStruct;

    // Internal \\

    @Override
    protected void create() {

        // Use
        this.useTargetStruct = new UseTargetStruct();
    }

    @Override
    protected void get() {

        this.shipDesignSystem = get(ShipDesignSystem.class);
        this.shipDesignDialogSystem = get(ShipDesignDialogSystem.class);
        this.shipDesignManager = get(ShipDesignManager.class);
        this.playerManager = get(PlayerManager.class);
        this.inputManager = get(InputManager.class);
    }

    @Override
    protected void update() {

        WindowInstance windowInstance = context.getWindow();
        int windowID = windowInstance.getWindowID();

        if (shipDesignSystem.isOpen()
                || !playerManager.isPlayingForWindow(windowID)
                || !inputManager.bindingClicked(KeyBindings.ACTIVATE, windowInstance)
                || !playerManager.findUseTargetForWindow(windowID, useTargetStruct)
                || useTargetStruct.getItemDefinitionHandle().getStation() != ItemStation.PAINTER)
            return;

        shipDesignSystem.open(DraftStorage.SAVES);
    }

    // Easel \\

    public void closeEasel() {
        shipDesignDialogSystem.requestLeave(DraftLeave.CLOSE, ShipwrightSetting.SHIP_NAME_NONE);
    }

    // File \\

    public void beginNaming() {
        shipDesignSystem.beginNaming();
    }

    public void newDesign() {
        shipDesignDialogSystem.requestLeave(DraftLeave.NEW, ShipwrightSetting.SHIP_NAME_NONE);
    }

    public void openDesignList() {
        shipDesignDialogSystem.openDesignList();
    }

    public void pickDesign(String designName) {
        shipDesignDialogSystem.pickDesign(designName);
    }

    public void saveDesign() {
        shipDesignDialogSystem.save();
    }

    public void deleteDesign() {
        shipDesignManager.deleteDesign(session());
    }

    public void undo() {
        shipDesignManager.undo(session());
    }

    public void redo() {
        shipDesignManager.redo(session());
    }

    // Dialogs \\

    public void confirmSave() {
        shipDesignDialogSystem.confirmSave();
    }

    public void confirmDiscard() {
        shipDesignDialogSystem.confirmDiscard();
    }

    public void closeDialog() {
        shipDesignDialogSystem.closeDialog();
    }

    // Tools \\

    public void pickTool(String toolName) {
        shipDesignManager.setTool(session(), ArpgUtility.toEnum(toolName, ShipDesignTool.class));
    }

    public void pickColor(String colorIndex) {
        shipDesignManager.setColor(session(), Integer.parseInt(colorIndex));
    }

    public void previousBrush() {
        shipDesignManager.cycleBrush(session(), -1);
    }

    public void nextBrush() {
        shipDesignManager.cycleBrush(session(), 1);
    }

    public void smallerBrush() {
        shipDesignManager.stepBrushSize(session(), -1);
    }

    public void largerBrush() {
        shipDesignManager.stepBrushSize(session(), 1);
    }

    // Layers \\

    public void addLayer() {
        shipDesignManager.addLayer(session());
    }

    public void removeLayer() {
        shipDesignManager.removeLayer(session());
    }

    public void pickLayer(String layerIndex) {
        shipDesignManager.selectLayer(session(), Integer.parseInt(layerIndex));
    }

    public void toggleLayer(String layerIndex) {
        shipDesignManager.toggleLayer(session(), Integer.parseInt(layerIndex));
    }

    // Utility \\

    private ShipDesignSessionInstance session() {
        return shipDesignSystem.getSession();
    }
}
