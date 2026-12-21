package application.bootstrap.menupipeline.menueventsmanager.menus;

import application.bootstrap.entitypipeline.playermanager.PlayerManager;
import application.bootstrap.menupipeline.MenuSetting;
import application.bootstrap.menupipeline.menu.MenuInstance;
import application.bootstrap.menupipeline.menumanager.MenuManager;
import application.bootstrap.savepipeline.savemanager.SaveManager;
import application.bootstrap.settingspipeline.settingssystem.SettingsSystem;
import application.bootstrap.shaderpipeline.texturemanager.TextureManager;
import application.bootstrap.worldpipeline.gridmanager.WorldSystem;
import application.kernel.windowpipeline.window.WindowInstance;
import engine.root.BranchPackage;

public class MainMenuBranch extends BranchPackage {

    /*
     * Handles open and close actions for the main menu. Menus are opened per
     * window/context and close actions are parent-aware so multi-window
     * sessions can close only the clicked menu instance. Continue routes
     * through SaveManager to the most recently played character, then closes
     * the clicked menu so play begins; it does nothing until a character save
     * exists, so the menu stays open. New Game opens the character creator,
     * which CharacterCreatorBranch runs. returnToMainMenu() is the one way out
     * of play back to the menu: the character is saved and released and the
     * main menu opens over the world. Opening the menu points this window's
     * grid at the main menu's range and closing it at the play range, so the
     * world behind the menu streams only as far as its own settings allow,
     * and every texture tier the world around the player wants is filled
     * before play begins; the creator streams the play world its preview
     * stands in. The world
     * behind the menu is seen through one of the world's hand-placed
     * cameras, chosen at random each time it is shown, through PlayerManager.
     */

    // Internal
    private MenuManager menuManager;
    private PlayerManager playerManager;
    private SaveManager saveManager;
    private TextureManager textureManager;
    private SettingsSystem settingsSystem;
    private WorldSystem worldSystem;

    // Internal \\

    @Override
    protected void get() {

        // Internal
        this.menuManager = get(MenuManager.class);
        this.playerManager = get(PlayerManager.class);
        this.saveManager = get(SaveManager.class);
        this.textureManager = get(TextureManager.class);
        this.settingsSystem = get(SettingsSystem.class);
        this.worldSystem = get(WorldSystem.class);
    }

    // Open / Close \\

    public MenuInstance openMenu(WindowInstance windowInstance) {

        streamMenuWorld();

        return menuManager.openMenu(MenuSetting.MENU_MAIN, windowInstance);
    }

    public MenuInstance closeMenu(MenuInstance parentMenuInstance) {

        streamPlayWorld();

        return menuManager.closeMenu(parentMenuInstance);
    }

    // World \\

    public void streamMenuWorld() {

        worldSystem.useRange(settingsSystem.getMenuRange());
        playerManager.beginMenuView(context.getWindow().getWindowID());
    }

    public void streamPlayWorld() {

        playerManager.endMenuView(context.getWindow().getWindowID());
        worldSystem.useRange(settingsSystem.getPlayRange());
        textureManager.completeTextureStreaming();
    }

    // Game \\

    public void continueGame(MenuInstance menuInstance, WindowInstance windowInstance) {
        if (saveManager.continueCharacter(windowInstance))
            closeMenu(menuInstance);
    }

    public void returnToMainMenu(WindowInstance windowInstance) {

        saveManager.closeCharacter(windowInstance);
        openMenu(windowInstance);
    }
}
