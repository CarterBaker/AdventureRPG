package editor.runtime.commandconsole;

import application.bootstrap.menupipeline.element.ElementInstance;
import application.kernel.windowpipeline.window.WindowInstance;
import editor.bootstrap.commandpipeline.CommandSetting;
import editor.bootstrap.commandpipeline.commandmanager.CommandConsoleChunkFieldSystem;
import editor.bootstrap.commandpipeline.commandmanager.CommandConsoleDialSystem;
import editor.bootstrap.commandpipeline.commandmanager.CommandConsoleInputSystem;
import editor.bootstrap.commandpipeline.commandmanager.CommandConsolePanelSystem;
import editor.bootstrap.commandpipeline.commandmanager.CommandConsoleTileGridSystem;
import editor.bootstrap.commandpipeline.commandmanager.CommandConsoleTileRenderSystem;
import editor.bootstrap.commandpipeline.commandmanager.CommandConsoleTreeSystem;
import editor.bootstrap.toolpipeline.toolmanager.EditorInputSystem;
import engine.root.ContextPackage;

public class CommandConsoleContext extends ContextPackage {

    /*
     * Editor tab for sending commands to every open Dev window. Its command
     * line sends whatever is typed into it, and its command tree sends any
     * command that needs no arguments with a single click and any command
     * that takes an item or a vehicle from tiles grouped by category — clicked
     * for every Dev window, or dragged onto one Dev window to run there alone —
     * any command that takes a chunk from X and Y fields typed into, and the
     * time command from a round dial per unit of the clock, turned by
     * dragging around it or stepped by its minus and plus buttons. The
     * command line recalls what was sent with Up and Down and completes a
     * command's name with Tab. Its tree turns to whatever was worked in
     * last: the character tabs' commands (the Mirror commands) while a
     * character tab was, the game's while a Dev window was. A command whose
     * target is another editor tool runs there. What each command reports
     * lands in the log, shown by the Console tab.
     */

    // Internal
    private CommandConsoleInputSystem commandConsoleInputSystem;
    private CommandConsoleTreeSystem commandConsoleTreeSystem;
    private CommandConsoleTileGridSystem commandConsoleTileGridSystem;
    private CommandConsoleChunkFieldSystem commandConsoleChunkFieldSystem;
    private CommandConsoleDialSystem commandConsoleDialSystem;

    // Internal \\

    @Override
    protected void create() {

        create(EditorInputSystem.class);
        create(CommandConsolePanelSystem.class);
        this.commandConsoleInputSystem = create(CommandConsoleInputSystem.class);
        this.commandConsoleTreeSystem = create(CommandConsoleTreeSystem.class);
        this.commandConsoleTileGridSystem = create(CommandConsoleTileGridSystem.class);
        create(CommandConsoleTileRenderSystem.class);
        this.commandConsoleChunkFieldSystem = create(CommandConsoleChunkFieldSystem.class);
        this.commandConsoleDialSystem = create(CommandConsoleDialSystem.class);
    }

    @Override
    protected void awake() {
        getWindow().setCaptureEligible(false);
    }

    // Management \\

    public void toggleTreeNode(String nodeKey) {
        commandConsoleTreeSystem.toggleTreeNode(nodeKey);
    }

    public void dragTile(ElementInstance elementInstance, WindowInstance windowInstance) {
        commandConsoleTileGridSystem.dragTile(elementInstance, windowInstance);
    }

    public void focusChunkField(String fieldKey) {

        commandConsoleChunkFieldSystem.focusField(fieldKey);
        commandConsoleInputSystem.restartCaret();
    }

    public void runChunkCommand(String commandName) {

        commandConsoleChunkFieldSystem.runCommand(commandName);
        commandConsoleInputSystem.restartCaret();
    }

    public void turnDial(ElementInstance elementInstance) {
        commandConsoleDialSystem.turnDial(elementInstance);
    }

    public void decreaseDial(String unitName) {
        commandConsoleDialSystem.stepDial(unitName, -CommandSetting.COMMAND_CONSOLE_DIAL_STEP);
    }

    public void increaseDial(String unitName) {
        commandConsoleDialSystem.stepDial(unitName, CommandSetting.COMMAND_CONSOLE_DIAL_STEP);
    }
}
