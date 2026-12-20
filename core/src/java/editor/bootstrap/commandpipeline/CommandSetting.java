package editor.bootstrap.commandpipeline;

import engine.input.Buttons;

public class CommandSetting {

    /*
     * Every constant the command pipeline owns: command files, tokens, arguments, messages and command drags.
     */

    // Command Manager
    public static final String COMMAND_MESSAGE_NO_DEV_WINDOWS = "No Dev window is open to run the command";
    public static final String COMMAND_MESSAGE_WINDOW_CRASHED = " has crashed and cannot run command: ";
    public static final String COMMAND_TOKEN_SEPARATOR = " ";
    public static final String COMMAND_MESSAGE_MATCHES = "Matching commands: ";
    public static final String COMMAND_MESSAGE_LIST_SEPARATOR = ", ";
    public static final String COMMAND_ECHO_PREFIX = "> ";
    public static final String COMMAND_MESSAGE_UNKNOWN = "Unknown command: ";
    public static final String COMMAND_MESSAGE_USAGE = "Usage: ";
    public static final String COMMAND_TOKEN_SEPARATOR_PATTERN = "\\s+";

    // Command Loader
    public static final String COMMAND_PATH = "commands";

    // Command Builder
    public static final String COMMAND_ARGUMENT_OPEN = " <";
    public static final String COMMAND_ARGUMENT_CLOSE = ">";
    public static final String COMMAND_KEY_COMMANDS = "commands";
    public static final String COMMAND_KEY_NAME = "name";
    public static final String COMMAND_KEY_LABEL = "label";
    public static final String COMMAND_KEY_SHARED = "shared";
    public static final String COMMAND_KEY_TARGET = "target";
    public static final String COMMAND_KEY_ARGUMENTS = "arguments";

    // Command Handle
    public static final String COMMAND_ARGUMENT_ITEM = "item";
    public static final String COMMAND_ARGUMENT_VEHICLE = "vehicle";
    public static final String COMMAND_ARGUMENT_CHUNK_X = "chunkX";
    public static final String COMMAND_ARGUMENT_CHUNK_Y = "chunkY";
    public static final String COMMAND_ARGUMENT_TIME_UNIT = "unit";
    public static final String COMMAND_ARGUMENT_TIME_AMOUNT = "amount";
    public static final int COMMAND_PAIR_ARGUMENT_COUNT = 2;

    // Command Drag Branch
    public static final int COMMAND_DRAG_BUTTON = Buttons.LEFT;
    public static final String MENU_COMMAND_DRAG_GHOST = "editor/CommandConsole/DragGhost";
    public static final int ENTRY_COMMAND_DRAG_GHOST_LABEL = 0;
    public static final float COMMAND_DRAG_GHOST_OFFSET = 14f;
    public static final float COMMAND_DRAG_GHOST_H = 26f;
    public static final float COMMAND_DRAG_GHOST_W = 200f;
}
