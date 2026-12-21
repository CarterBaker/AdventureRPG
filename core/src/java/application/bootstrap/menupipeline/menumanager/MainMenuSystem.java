package application.bootstrap.menupipeline.menumanager;

import application.bootstrap.menupipeline.menu.MenuInstance;
import application.bootstrap.menupipeline.menueventsmanager.menus.MainMenuBranch;
import engine.root.SystemPackage;

public class MainMenuSystem extends SystemPackage {

    /*
     * Opens the main menu at runtime startup and keeps the menu it opened, so a context that plays without it, the
     * flight benchmark, closes it before its first frame. Kept apart from MenuSystem so a context can bind its UI
     * render target without showing the main menu.
     */

    // Internal
    private MainMenuBranch mainMenuBranch;

    // Menus
    private MenuInstance menuInstance;

    // Internal \\

    @Override
    protected void get() {
        this.mainMenuBranch = get(MainMenuBranch.class);
    }

    @Override
    protected void awake() {
        this.menuInstance = mainMenuBranch.openMenu(context.getWindow());
    }

    // Accessible \\

    public void closeMenu() {
        mainMenuBranch.closeMenu(menuInstance);
    }
}
