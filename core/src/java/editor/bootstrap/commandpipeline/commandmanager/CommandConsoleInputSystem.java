package editor.bootstrap.commandpipeline.commandmanager;

import application.bootstrap.menupipeline.MenuSetting;
import application.kernel.inputpipeline.input.RawInputHandle;
import application.kernel.inputpipeline.inputmanager.InputManager;
import editor.bootstrap.commandpipeline.CommandSetting;
import editor.bootstrap.tabpipeline.activewindowmanager.ActiveWindowManager;
import editor.bootstrap.toolpipeline.toolmanager.EditorInputSystem;
import engine.input.Input;
import engine.input.InputListener;
import engine.input.Keys;
import engine.root.EngineSetting;
import engine.root.SystemPackage;
import it.unimi.dsi.fastutil.objects.ObjectArrayList;

public class CommandConsoleInputSystem extends SystemPackage implements InputListener {

    /*
     * The command console's command line. While its window holds focus it
     * takes every character the editor font can draw, Backspace removes the
     * last one, Escape clears the line, and Enter hands it to CommandManager,
     * which routes it to every open Dev window. Up and Down step back and
     * forth through the lines sent before, and Tab completes the command name
     * being typed, or lists every command it could still be. While one of the
     * tree's chunk
     * fields is focused the same keys edit that field instead, and Escape
     * hands typing back to the line. Typed characters are read from whichever
     * OS window the console currently lives in, so the line keeps working
     * after its tab is moved, and a caret blinks at the end of whatever takes
     * the typing while the window is the active one.
     */

    // Internal
    private InputManager inputManager;
    private ActiveWindowManager activeWindowManager;
    private CommandManager commandManager;
    private EditorInputSystem editorInputSystem;
    private CommandConsolePanelSystem commandConsolePanelSystem;
    private CommandConsoleChunkFieldSystem commandConsoleChunkFieldSystem;

    // Text Input
    private Input textInput;
    private StringBuilder stringBuilder;

    // History
    private ObjectArrayList<String> commandHistory;
    private int historyIndex;

    // Caret
    private float caretElapsed;
    private boolean caretVisible;

    // Internal \\

    @Override
    protected void create() {

        // Text Input
        this.stringBuilder = new StringBuilder();

        // History
        this.commandHistory = new ObjectArrayList<>();
        this.historyIndex = 0;
    }

    @Override
    protected void get() {

        this.inputManager = get(InputManager.class);
        this.activeWindowManager = get(ActiveWindowManager.class);
        this.commandManager = get(CommandManager.class);
        this.editorInputSystem = get(EditorInputSystem.class);
        this.commandConsolePanelSystem = get(CommandConsolePanelSystem.class);
        this.commandConsoleChunkFieldSystem = get(CommandConsoleChunkFieldSystem.class);
    }

    @Override
    protected void dispose() {
        releaseTextInput();
    }

    // Update \\

    @Override
    protected void update() {

        bindTextInput();
        updateCommandKeys();
        updateCaret();
    }

    private void updateCommandKeys() {

        RawInputHandle rawInputHandle = editorInputSystem.getRawInputHandle();

        if (rawInputHandle.isKeyClicked(Keys.ENTER)
                || rawInputHandle.isKeyClicked(Keys.NUMPAD_ENTER)) {
            submit();
            return;
        }

        if (rawInputHandle.isKeyClicked(Keys.ESCAPE)) {
            clear();
            return;
        }

        if (rawInputHandle.isKeyClicked(Keys.BACKSPACE)) {
            removeCharacter();
            return;
        }

        if (commandConsoleChunkFieldSystem.hasFocus())
            return;

        if (rawInputHandle.isKeyClicked(CommandSetting.KEY_TAB)) {
            completeCommand();
            return;
        }

        if (rawInputHandle.isKeyClicked(Keys.UP)) {
            recallCommand(-1);
            return;
        }

        if (rawInputHandle.isKeyClicked(Keys.DOWN))
            recallCommand(1);
    }

    private void updateCaret() {

        boolean focused = isActive();

        this.caretElapsed = focused ? caretElapsed + internal.getDeltaTime() : 0f;

        boolean visible =
                focused && (int) (caretElapsed / CommandSetting.COMMAND_CONSOLE_COMMAND_CARET_BLINK_SECONDS)
                        % CommandSetting.COMMAND_CONSOLE_COMMAND_CARET_BLINK_PHASES == 0;

        if (visible == caretVisible)
            return;

        this.caretVisible = visible;
        refreshCommandLabel();
    }

    // Text Input \\

    private void bindTextInput() {

        Input rawInput = inputManager.getRawInput(context.getWindow());

        if (rawInput == textInput)
            return;

        releaseTextInput();
        this.textInput = rawInput;

        if (textInput != null)
            textInput.addListener(this);
    }

    private void releaseTextInput() {

        if (textInput == null)
            return;

        textInput.removeListener(this);
        this.textInput = null;
    }

    @Override
    public void onChar(char character) {

        if (!isActive() || MenuSetting.FONT_DEFAULT_CHARSET.indexOf(character) == EngineSetting.INDEX_NOT_FOUND)
            return;

        if (commandConsoleChunkFieldSystem.hasFocus()) {
            commandConsoleChunkFieldSystem.appendCharacter(character);
            restartCaret();
            return;
        }

        appendCommandCharacter(character);
    }

    // Routing \\

    private void submit() {

        if (commandConsoleChunkFieldSystem.hasFocus()) {
            commandConsoleChunkFieldSystem.submitFocusedField();
            restartCaret();
            return;
        }

        submitCommand();
    }

    private void clear() {

        if (commandConsoleChunkFieldSystem.hasFocus()) {
            commandConsoleChunkFieldSystem.clearFocus();
            restartCaret();
            return;
        }

        clearCommand();
    }

    private void removeCharacter() {

        if (commandConsoleChunkFieldSystem.hasFocus()) {
            commandConsoleChunkFieldSystem.removeCharacter();
            restartCaret();
            return;
        }

        removeCommandCharacter();
    }

    // Command Line \\

    private void submitCommand() {

        String commandLine = stringBuilder.toString();

        recordCommand(commandLine.trim());
        clearCommand();
        commandManager.executeCommand(commandLine);
    }

    private void clearCommand() {

        stringBuilder.setLength(0);
        restartCaret();
    }

    private void appendCommandCharacter(char character) {

        if (stringBuilder.length() >= CommandSetting.COMMAND_CONSOLE_COMMAND_MAX_LENGTH)
            return;

        stringBuilder.append(character);
        restartCaret();
    }

    private void removeCommandCharacter() {

        if (stringBuilder.length() == 0)
            return;

        stringBuilder.deleteCharAt(stringBuilder.length() - 1);
        restartCaret();
    }

    private void replaceCommand(String commandLine) {

        stringBuilder.setLength(0);
        stringBuilder.append(
                commandLine, 0, Math.min(commandLine.length(), CommandSetting.COMMAND_CONSOLE_COMMAND_MAX_LENGTH));
        restartCaret();
    }

    private void completeCommand() {

        if (stringBuilder.indexOf(CommandSetting.COMMAND_TOKEN_SEPARATOR) != EngineSetting.INDEX_NOT_FOUND)
            return;

        replaceCommand(commandManager.completeCommandName(stringBuilder.toString()));
    }

    private void refreshCommandLabel() {

        boolean lineCaretVisible = caretVisible && !commandConsoleChunkFieldSystem.hasFocus();

        commandConsolePanelSystem.setCommandText(lineCaretVisible
                ? stringBuilder + CommandSetting.COMMAND_CONSOLE_COMMAND_CARET
                : stringBuilder.toString());
        commandConsoleChunkFieldSystem.setCaretVisible(caretVisible);
    }

    // History \\

    private void recordCommand(String commandLine) {

        if (!commandLine.isEmpty()
                && (commandHistory.isEmpty() || !commandHistory.get(commandHistory.size() - 1).equals(commandLine)))
            commandHistory.add(commandLine);

        if (commandHistory.size() > CommandSetting.COMMAND_CONSOLE_COMMAND_HISTORY_LIMIT)
            commandHistory.remove(0);

        this.historyIndex = commandHistory.size();
    }

    private void recallCommand(int direction) {

        if (commandHistory.isEmpty())
            return;

        this.historyIndex = Math.max(0, Math.min(commandHistory.size(), historyIndex + direction));

        if (historyIndex == commandHistory.size()) {
            clearCommand();
            return;
        }

        replaceCommand(commandHistory.get(historyIndex));
    }

    // Utility \\

    private boolean isActive() {
        return activeWindowManager.isActive(context.getWindow());
    }

    // Accessible \\

    public void restartCaret() {

        this.caretElapsed = 0f;
        this.caretVisible = isActive();
        refreshCommandLabel();
    }
}
