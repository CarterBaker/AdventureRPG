package editor.bootstrap.editormenupipeline.editormenueventsmanager.menus;

import application.bootstrap.menupipeline.element.ElementInstance;
import application.kernel.windowpipeline.window.WindowInstance;
import editor.bootstrap.commandpipeline.commandmanager.CommandManager;
import editor.runtime.commandconsole.CommandConsoleContext;
import engine.root.BranchPackage;

public class CommandConsoleBranch extends BranchPackage {

    /*
     * Menu event handlers for the command console tab. A command picked from
     * the command tree runs exactly as if it had been typed; a group or
     * category toggles, an item or vehicle tile is picked up, a chunk field is
     * focused or its command run, and a time dial is turned or stepped, in the
     * command console paired with the window it was pressed in.
     */

    // Internal
    private CommandManager commandManager;

    // Internal \\

    @Override
    protected void get() {
        this.commandManager = get(CommandManager.class);
    }

    // Command Operations \\

    public void runCommand(String commandName) {
        commandManager.executeCommand(commandName);
    }

    public void toggleTreeNode(String nodeKey, WindowInstance windowInstance) {
        if (windowInstance.getContext() instanceof CommandConsoleContext commandConsoleContext)
            commandConsoleContext.toggleTreeNode(nodeKey);
    }

    public void dragTile(WindowInstance windowInstance, ElementInstance elementInstance) {
        if (windowInstance.getContext() instanceof CommandConsoleContext commandConsoleContext)
            commandConsoleContext.dragTile(elementInstance, windowInstance);
    }

    public void focusChunkField(String fieldKey, WindowInstance windowInstance) {
        if (windowInstance.getContext() instanceof CommandConsoleContext commandConsoleContext)
            commandConsoleContext.focusChunkField(fieldKey);
    }

    public void runChunkCommand(String commandName, WindowInstance windowInstance) {
        if (windowInstance.getContext() instanceof CommandConsoleContext commandConsoleContext)
            commandConsoleContext.runChunkCommand(commandName);
    }

    public void turnDial(WindowInstance windowInstance, ElementInstance elementInstance) {
        if (windowInstance.getContext() instanceof CommandConsoleContext commandConsoleContext)
            commandConsoleContext.turnDial(elementInstance);
    }

    public void decreaseDial(String unitName, WindowInstance windowInstance) {
        if (windowInstance.getContext() instanceof CommandConsoleContext commandConsoleContext)
            commandConsoleContext.decreaseDial(unitName);
    }

    public void increaseDial(String unitName, WindowInstance windowInstance) {
        if (windowInstance.getContext() instanceof CommandConsoleContext commandConsoleContext)
            commandConsoleContext.increaseDial(unitName);
    }
}
