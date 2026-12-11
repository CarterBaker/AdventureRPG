package application.runtime.menueventsmanager.menus;

import application.bootstrap.calendarpipeline.clockmanager.ClockManager;
import application.bootstrap.entitypipeline.playermanager.PlayerManager;
import application.bootstrap.menupipeline.menu.MenuInstance;
import application.bootstrap.menupipeline.menumanager.MenuManager;
import application.bootstrap.worldpipeline.awaylife.AwayLifeHandle;
import application.bootstrap.worldpipeline.awaylifemanager.AwayLifeManager;
import application.kernel.inputpipeline.inputmanager.InputManager;
import application.kernel.windowpipeline.window.WindowInstance;
import application.runtime.RuntimeSetting;
import application.runtime.menueventsmanager.util.SpeechLineUtility;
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
    private MenuInstance pauseMenu;
    private MenuInstance warningMenu;
    private boolean closeArmed;

    // Base \\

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

        WindowInstance window = context.getWindow();
        boolean pausePressed = inputManager.bindingClicked(KeyBindings.PAUSE, window);

        if (pauseMenu == null) {

            if (pausePressed && canPause(window))
                openMenu(window);

            return;
        }

        if (pausePressed && warningMenu != null) {
            stay();
            return;
        }

        if (pausePressed && closeArmed) {
            closeMenu();
            return;
        }

        this.closeArmed = pauseMenu.isVisible();
    }

    @Override
    protected void dispose() {
        if (pauseMenu != null)
            clockManager.setPausedForWindow(context.getWindow().getWindowID(), false);
    }

    // Open / Close \\

    private boolean canPause(WindowInstance window) {
        return playerManager.hasPlayerForWindow(window.getWindowID())
                && !playerManager.isPerformingForWindow(window.getWindowID())
                && !playerManager.isPhotoModeForWindow(window.getWindowID())
                && !window.getMenuListHandle().isInputLocked();
    }

    private void openMenu(WindowInstance window) {
        this.pauseMenu = menuManager.openMenu(RuntimeSetting.MENU_PAUSE, window);
        this.closeArmed = false;
        clockManager.setPausedForWindow(window.getWindowID(), true);
    }

    // Photo mode takes the view: the menu goes, the world staying paused behind it
    public void handOver() {
        this.pauseMenu = menuManager.closeMenu(pauseMenu);
    }

    // Photo mode gives the view back to the menu, the world still paused
    public void reopen(WindowInstance window) {
        openMenu(window);
    }

    public void closeMenu() {

        stay();

        if (pauseMenu == null)
            return;

        clockManager.setPausedForWindow(pauseMenu.getWindowID(), false);
        this.pauseMenu = menuManager.closeMenu(pauseMenu);
    }

    // Quit \\

    // The character saved and released, once warned when staying away from where it stands may kill it
    public void quitToMainMenu(WindowInstance window) {

        AwayLifeHandle awayLife = resolvePerilousLife(window);

        if (awayLife == null || warningMenu != null) {
            leaveAnyway(window);
            return;
        }

        this.warningMenu = menuManager.openMenu(RuntimeSetting.MENU_QUIT_WARNING, window);
        SpeechLineUtility.showLines(
                warningMenu,
                RuntimeSetting.ENTRY_QUIT_WARNING_LINE,
                RuntimeSetting.QUIT_WARNING_LINES,
                RuntimeSetting.QUIT_WARNING_LINE_LENGTH,
                awayLife.getWarning());
    }

    // The warning taken back, the pause menu left as it stood
    public void stay() {

        if (warningMenu != null)
            this.warningMenu = menuManager.closeMenu(warningMenu);
    }

    public void leaveAnyway(WindowInstance window) {
        closeMenu();
        mainMenuBranch.returnToMainMenu(window);
    }

    // The away life where the window's player stands when a day away there may be its last, none otherwise
    private AwayLifeHandle resolvePerilousLife(WindowInstance window) {

        if (!playerManager.hasPlayerForWindow(window.getWindowID()))
            return null;

        AwayLifeHandle awayLife = awayLifeManager.getAwayLifeAt(
                playerManager.getPlayerForWindow(window.getWindowID()));

        return awayLife.isPerilous() ? awayLife : null;
    }

    public boolean isOpen() {
        return pauseMenu != null;
    }
}
