package application.bootstrap.menupipeline.menueventsmanager.menus;

import application.bootstrap.entitypipeline.EntitySetting;
import application.bootstrap.entitypipeline.playermanager.PlayerManager;
import application.bootstrap.menupipeline.MenuSetting;
import application.bootstrap.menupipeline.menu.MenuInstance;
import application.bootstrap.menupipeline.menueventsmanager.menus.dialogue.DialogueBranch;
import application.bootstrap.menupipeline.menueventsmanager.menus.inventory.InventoryBranch;
import application.bootstrap.menupipeline.menumanager.MenuManager;
import application.kernel.windowpipeline.window.WindowInstance;
import engine.input.InputNameUtility;
import engine.root.BranchPackage;
import engine.settings.KeyBindings;

public class HUDBranch extends BranchPackage {

    /*
     * Runs the play HUD for this context's window: a small cursor at the
     * centre of the screen for as long as the player is in play, and under it
     * the activate key cap while the player faces something the activate
     * binding acts on — a container it can open where it lies, as
     * InventoryBranch decides, a resident it can talk to, as DialogueBranch
     * decides, or a vehicle's helm, sails or anchor, or while it holds a helm
     * it can let go. The key cap carries the binding's current
     * name, so a rebound key shows at once. Neither menu ever takes input.
     */

    // Internal
    private MenuManager menuManager;
    private PlayerManager playerManager;
    private InventoryBranch inventoryBranch;
    private DialogueBranch dialogueBranch;

    // State
    private MenuInstance crosshairMenuInstance;
    private MenuInstance activateMenuInstance;
    private String keyName;

    // Internal \\

    @Override
    protected void get() {

        this.menuManager = get(MenuManager.class);
        this.playerManager = get(PlayerManager.class);
        this.inventoryBranch = get(InventoryBranch.class);
        this.dialogueBranch = get(DialogueBranch.class);
    }

    @Override
    protected void update() {

        WindowInstance windowInstance = context.getWindow();
        boolean playing = playerManager.isPlayingForWindow(windowInstance.getWindowID());
        boolean activatable = playing && (inventoryBranch.findOpenableContainer(windowInstance)
                || dialogueBranch.findPartner(windowInstance) != EntitySetting.NPC_TABLE_SLOT_NONE
                || playerManager.isFacingVehicleControlForWindow(windowInstance.getWindowID()));

        this.crosshairMenuInstance =
                showMenu(crosshairMenuInstance, MenuSetting.MENU_HUD_CROSSHAIR, playing, windowInstance);
        this.activateMenuInstance =
                showMenu(activateMenuInstance, MenuSetting.MENU_HUD_ACTIVATE, activatable, windowInstance);

        if (activateMenuInstance == null) {
            this.keyName = null;
            return;
        }

        refreshKey();
    }

    // Open / Close \\

    private MenuInstance showMenu(
            MenuInstance menuInstance,
            String menuName,
            boolean shown,
            WindowInstance windowInstance) {

        if (!shown)
            return menuManager.closeMenu(menuInstance);

        return menuInstance != null ? menuInstance : menuManager.openMenu(menuName, windowInstance);
    }

    // Key \\

    private void refreshKey() {

        String name = InputNameUtility.getName(KeyBindings.ACTIVATE);

        if (name.equals(keyName))
            return;

        this.keyName = name;
        activateMenuInstance.getEntryPoint(MenuSetting.ENTRY_HUD_ACTIVATE_KEY).setFontText(name);
    }
}
