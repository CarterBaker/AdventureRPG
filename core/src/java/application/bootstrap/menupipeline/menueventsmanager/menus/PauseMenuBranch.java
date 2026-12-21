package application.bootstrap.menupipeline.menueventsmanager.menus;

import application.bootstrap.calendarpipeline.clockmanager.ClockManager;
import application.bootstrap.entitypipeline.playermanager.PlayerManager;
import application.bootstrap.menupipeline.MenuSetting;
import application.bootstrap.menupipeline.menu.MenuInstance;
import application.bootstrap.menupipeline.menumanager.MenuManager;
import application.bootstrap.menupipeline.util.SpeechLineUtility;
import application.bootstrap.worldpipeline.awaylife.AwayLifeHandle;
import application.bootstrap.worldpipeline.awaylifemanager.AwayLifeManager;
import application.kernel.inputpipeline.inputmanager.InputManager;
import application.kernel.windowpipeline.window.WindowInstance;
import engine.root.BranchPackage;
import engine.settings.KeyBindings;

public class PauseMenuBranch extends BranchPackage {

    /*
     * Runs the pause menu for this context's window. Opens on Pause while
     * playing, never while the player performs, whose own leave binding the
     * same key may be, nor while photo mode holds the view; closes on Pause or
     * Continue, opens Settings over itself, hands over to photo mode
     * (handOver(), the world kept paused) and takes back from it (reopen()),
     * and on Quit saves and releases the character and returns to the main
     * menu — unless the land the player stands in may kill one who stays away
     * from the game, when the warning its away life gives is shown first, Stay
     * (or Pause) taking it back and Leave Anyway quitting. Pause closes it
     * only after it has shown a full frame. While it is
     * open the game is paused through ClockManager, so the world and everything
     * in it waits behind the menu, and a window leaving with it open lets go.
     */

    // Internal
    private MenuManager menuManager;
    private InputManager inputManager;
    private PlayerManager playerManager;
    private ClockManager clockManager;
    private AwayLifeManager awayLifeManager;
    private MainMenuBranch mainMenuBranch;

    // State
    private MenuInstance pauseMenuInstance;
    private MenuInstance warningMenuInstance;
    private boolean closeArmed;

    // Internal \\

    @Override
    protected void get() {

        this.menuManager = get(MenuManager.class);
        this.inputManager = get(InputManager.class);
        this.playerManager = get(PlayerManager.class);
        this.clockManager = get(ClockManager.class);
        this.awayLifeManager = get(AwayLifeManager.class);
        this.mainMenuBranch = get(MainMenuBranch.class);
    }

    @Override
    protected void update() {

        WindowInstance windowInstance = context.getWindow();
        boolean pausePressed = inputManager.bindingClicked(KeyBindings.PAUSE, windowInstance);

        if (pauseMenuInstance == null) {

            if (pausePressed && canPause(windowInstance))
                openMenu(windowInstance);

            return;
        }

        if (pausePressed && warningMenuInstance != null) {
            stay();
            return;
        }

        if (pausePressed && closeArmed) {
            closeMenu();
            return;
        }

        this.closeArmed = pauseMenuInstance.isVisible();
    }

    @Override
    protected void dispose() {
        if (pauseMenuInstance != null)
            clockManager.setPausedForWindow(context.getWindow().getWindowID(), false);
    }

    // Open / Close \\

    private boolean canPause(WindowInstance windowInstance) {
        return playerManager.hasPlayerForWindow(windowInstance.getWindowID())
                && !playerManager.isPerformingForWindow(windowInstance.getWindowID())
                && !playerManager.isPhotoModeForWindow(windowInstance.getWindowID())
                && !windowInstance.getMenuListHandle().isInputLocked();
    }

    private void openMenu(WindowInstance windowInstance) {

        this.pauseMenuInstance = menuManager.openMenu(MenuSetting.MENU_PAUSE, windowInstance);
        this.closeArmed = false;
        clockManager.setPausedForWindow(windowInstance.getWindowID(), true);
    }

    public void handOver() {
        this.pauseMenuInstance = menuManager.closeMenu(pauseMenuInstance);
    }

    public void reopen(WindowInstance windowInstance) {
        openMenu(windowInstance);
    }

    public void closeMenu() {

        stay();

        if (pauseMenuInstance == null)
            return;

        clockManager.setPausedForWindow(pauseMenuInstance.getWindowID(), false);
        this.pauseMenuInstance = menuManager.closeMenu(pauseMenuInstance);
    }

    // Quit \\

    public void quitToMainMenu(WindowInstance windowInstance) {

        AwayLifeHandle awayLifeHandle = resolvePerilousLife(windowInstance);

        if (awayLifeHandle == null || warningMenuInstance != null) {
            leaveAnyway(windowInstance);
            return;
        }

        this.warningMenuInstance = menuManager.openMenu(MenuSetting.MENU_QUIT_WARNING, windowInstance);
        SpeechLineUtility.showLines(
                warningMenuInstance,
                MenuSetting.ENTRY_QUIT_WARNING_LINE,
                MenuSetting.QUIT_WARNING_LINES,
                MenuSetting.QUIT_WARNING_LINE_LENGTH,
                awayLifeHandle.getWarning());
    }

    public void stay() {
        if (warningMenuInstance != null)
            this.warningMenuInstance = menuManager.closeMenu(warningMenuInstance);
    }

    public void leaveAnyway(WindowInstance windowInstance) {

        closeMenu();
        mainMenuBranch.returnToMainMenu(windowInstance);
    }

    private AwayLifeHandle resolvePerilousLife(WindowInstance windowInstance) {

        if (!playerManager.hasPlayerForWindow(windowInstance.getWindowID()))
            return null;

        AwayLifeHandle awayLifeHandle = awayLifeManager.getAwayLifeAt(
                playerManager.getPlayerForWindow(windowInstance.getWindowID()));

        return awayLifeHandle.isPerilous() ? awayLifeHandle : null;
    }

    public boolean isOpen() {
        return pauseMenuInstance != null;
    }
}
