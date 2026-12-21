package editor.bootstrap.commandpipeline.commandmanager;

import application.bootstrap.menupipeline.element.ElementInstance;
import application.bootstrap.menupipeline.menu.MenuInstance;
import application.bootstrap.menupipeline.menumanager.MenuManager;
import application.bootstrap.renderpipeline.RenderSetting;
import application.bootstrap.renderpipeline.fbomanager.FBOManager;
import application.kernel.windowpipeline.window.WindowInstance;
import editor.bootstrap.commandpipeline.CommandSetting;
import engine.root.SystemPackage;

public class CommandConsolePanelSystem extends SystemPackage {

    /*
     * Binds this window to a UI render target and hosts the command console
     * menu for the context's lifetime. The command line shows whatever text
     * CommandConsoleInputSystem hands it, and the menu itself is shared with
     * CommandConsoleTreeSystem, which fills the command tree.
     */

    // Internal
    private MenuManager menuManager;
    private FBOManager fboManager;

    // Menus
    private MenuInstance menuInstance;
    private ElementInstance elementInstance;

    // Internal \\

    @Override
    protected void get() {

        this.menuManager = get(MenuManager.class);
        this.fboManager = get(FBOManager.class);
    }

    @Override
    protected void awake() {

        WindowInstance windowInstance = context.getWindow();

        menuManager.setMenuTargetFbo(windowInstance, fboManager.cloneFbo(RenderSetting.FBO_UI, windowInstance));
        this.menuInstance = menuManager.openMenu(CommandSetting.COMMAND_CONSOLE_MENU_COMMAND_CONSOLE, windowInstance);
        this.elementInstance = menuInstance.getEntryPoint(CommandSetting.COMMAND_CONSOLE_ENTRY_COMMAND_LINE);

        if (elementInstance == null)
            throwException("Command console menu '" + CommandSetting.COMMAND_CONSOLE_MENU_COMMAND_CONSOLE
                    + "' has no command line entry point.");

        if (menuInstance.getEntryPoint(CommandSetting.COMMAND_CONSOLE_ENTRY_COMMAND_TREE) == null)
            throwException("Command console menu '" + CommandSetting.COMMAND_CONSOLE_MENU_COMMAND_CONSOLE
                    + "' has no command tree entry point.");
    }

    // Management \\

    public void setCommandText(String text) {
        elementInstance.setFontText(text);
    }

    // Accessible \\

    public MenuInstance getCommandConsoleMenu() {
        return menuInstance;
    }
}
