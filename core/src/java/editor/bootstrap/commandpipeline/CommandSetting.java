package editor.bootstrap.commandpipeline;

import engine.input.Buttons;

public class CommandSetting {

    /*
     * Every constant the command pipeline owns, labelled by class in the order the pipeline creates and runs them:
     * command files, tokens, arguments and drags, then the systems the Command Console, Console, Profiler and Dev
     * windows create, the dev commands among them.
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
    public static final String COMMAND_ARGUMENT_PLANET = "planet";
    public static final String COMMAND_ARGUMENT_SPECIES = "species";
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

    // Command Console Input System
    public static final int KEY_TAB = 258;
    public static final int COMMAND_CONSOLE_COMMAND_MAX_LENGTH = 256;
    public static final int COMMAND_CONSOLE_COMMAND_HISTORY_LIMIT = 64;
    public static final float COMMAND_CONSOLE_COMMAND_CARET_BLINK_SECONDS = 0.5f;
    public static final int COMMAND_CONSOLE_COMMAND_CARET_BLINK_PHASES = 2;

    // Dev Command System
    public static final String COMMAND_MESSAGE_NO_ACTION = " has no action for command: ";
    public static final String COMMAND_FLY = "fly";
    public static final String COMMAND_GIVE = "give";
    public static final String COMMAND_SPAWN_VEHICLE = "spawnvehicle";
    public static final String COMMAND_REMOVE_VEHICLE = "removevehicle";
    public static final String COMMAND_TELEPORT = "teleport";
    public static final String COMMAND_TRAVEL = "travel";
    public static final String COMMAND_SPECIES = "species";
    public static final String COMMAND_TIME = "time";
    public static final String COMMAND_DAWN = "dawn";
    public static final String COMMAND_NOON = "noon";
    public static final String COMMAND_DUSK = "dusk";
    public static final String COMMAND_MIDNIGHT = "midnight";
    public static final double COMMAND_TIME_RAW_MIDNIGHT = 0.0;
    public static final String COMMAND_RECORD = "record";
    public static final String COMMAND_PLAY = "play";
    public static final String COMMAND_STOP = "stop";

    // Free Camera System
    public static final String COMMAND_MESSAGE_FREE_CAMERA_ON = ": free flying";
    public static final String COMMAND_MESSAGE_FREE_CAMERA_OFF = ": back on foot";

    // Dev Item System
    public static final String COMMAND_MESSAGE_ITEM_UNKNOWN = ": no item is named ";
    public static final String COMMAND_MESSAGE_ITEM_GIVEN = ": given ";
    public static final String COMMAND_MESSAGE_ITEM_NO_ROOM = ": no room in the backpack or hands for ";
    public static final String COMMAND_MESSAGE_ITEM_NO_CHARACTER = ": free flying, so there is no character to give ";

    // Dev Vehicle System
    public static final String COMMAND_MESSAGE_VEHICLE_UNKNOWN = ": no vehicle is named ";
    public static final String COMMAND_MESSAGE_VEHICLE_SPAWNED = ": spawned ";
    public static final String COMMAND_MESSAGE_VEHICLE_REMOVED = ": removed ";
    public static final String COMMAND_MESSAGE_VEHICLE_NONE_NEAR = ": no vehicle lies near enough to remove";
    public static final String COMMAND_MESSAGE_VEHICLE_NO_CHARACTER = ": free flying, so there is no character"
            + " to spawn beside: ";
    public static final float DEV_VEHICLE_REMOVE_REACH = 24f;

    // Dev Teleport System
    public static final String COMMAND_MESSAGE_TELEPORT_INVALID = ": a chunk coordinate must be a whole number, not ";
    public static final String COMMAND_MESSAGE_TELEPORT_NO_PLAYER = ": no player to move";
    public static final String COMMAND_MESSAGE_TELEPORT_MOVED = ": moved to chunk ";
    public static final String COMMAND_MESSAGE_TELEPORT_SEPARATOR = ", ";
    public static final String COMMAND_MESSAGE_TRAVEL_UNKNOWN = ": the universe has no planet to land on named ";
    public static final String COMMAND_MESSAGE_TRAVEL_SENT = ": on the way to ";

    // Dev Species System
    public static final String COMMAND_MESSAGE_SPECIES_NO_PLAYER = ": no player to change";
    public static final String COMMAND_MESSAGE_SPECIES_UNKNOWN = ": no species is named ";
    public static final String COMMAND_MESSAGE_SPECIES_CHANGED = ": the player now breathes and bears as ";

    // Dev Time System
    public static final String COMMAND_MESSAGE_TIME_UNKNOWN_UNIT = ": no time unit is named ";
    public static final String COMMAND_MESSAGE_TIME_UNIT_HINT = ", use one of: ";
    public static final String COMMAND_MESSAGE_TIME_UNAVAILABLE = ": this world's calendar has no ";
    public static final String COMMAND_MESSAGE_TIME_INVALID = ": time moves by a whole number, such as 3 or -3, not ";
    public static final String COMMAND_MESSAGE_TIME_BEFORE_CALENDAR = ": cannot move the clock before the first day"
            + " of the calendar's starting age";
    public static final String COMMAND_MESSAGE_TIME_AFTER_CALENDAR =
            ": cannot move the clock past the last day of age ";
    public static final String COMMAND_MESSAGE_TIME_MOVED = ": the clock now reads ";

    // Dev Time Unit
    public static final String DEV_TIME_UNIT_HOUR = "hour";
    public static final String DEV_TIME_UNIT_MINUTE = "minute";
    public static final String DEV_TIME_UNIT_WEEKDAY = "weekday";
    public static final String DEV_TIME_UNIT_DAY = "day";
    public static final String DEV_TIME_UNIT_MONTH = "month";
    public static final String DEV_TIME_UNIT_SEASON = "season";
    public static final String DEV_TIME_UNIT_YEAR = "year";
    public static final String DEV_TIME_UNIT_AGE = "age";
    public static final String DEV_TIME_UNIT_MOON = "moon";
    public static final String DEV_TIME_TITLE_HOUR = "Hour";
    public static final String DEV_TIME_TITLE_MINUTE = "Minute";
    public static final String DEV_TIME_TITLE_WEEKDAY = "Weekday";
    public static final String DEV_TIME_TITLE_DAY = "Day";
    public static final String DEV_TIME_TITLE_MONTH = "Month";
    public static final String DEV_TIME_TITLE_SEASON = "Season";
    public static final String DEV_TIME_TITLE_YEAR = "Year";
    public static final String DEV_TIME_TITLE_AGE = "Age";
    public static final String DEV_TIME_TITLE_MOON = "Moon";
    public static final String DEV_TIME_GROUP_TIME_OF_DAY = "Time of Day";
    public static final String DEV_TIME_GROUP_CALENDAR = "Calendar";
    public static final String DEV_TIME_GROUP_YEARS = "Years";
    public static final String DEV_TIME_GROUP_MOON = "Moon";

    // Dev Time Utility
    public static final int DEV_TIME_AGE_SPAN = 999;
    public static final String DEV_TIME_MINUTE_FORMAT = "%02d";
    public static final String DEV_TIME_CLOCK_SEPARATOR = ":";
    public static final String DEV_TIME_DATE_SEPARATOR = ", ";
    public static final String DEV_TIME_WORD_SEPARATOR = " ";
    public static final String DEV_TIME_YEAR_PREFIX = "year ";
    public static final String DEV_TIME_AGE_PREFIX = " of age ";
    public static final String DEV_TIME_MOON_SUFFIX = " moon";
    public static final String[] DEV_TIME_MOON_PHASES = {
            "New", "Waxing Crescent", "First Quarter", "Waxing Gibbous",
            "Full", "Waning Gibbous", "Last Quarter", "Waning Crescent" };

    // Command Console Panel System
    public static final String COMMAND_CONSOLE_MENU_COMMAND_CONSOLE = "editor/CommandConsole/CommandConsole";
    public static final int COMMAND_CONSOLE_ENTRY_COMMAND_LINE = 0;
    public static final int COMMAND_CONSOLE_ENTRY_COMMAND_TREE = 1;

    // Command Console Tree System
    public static final String COMMAND_CONSOLE_MENU_COMMAND_GROUP = "editor/CommandConsole/command_group";
    public static final String COMMAND_CONSOLE_MENU_COMMAND_ENTRY = "editor/CommandConsole/command_entry";
    public static final String COMMAND_CONSOLE_MENU_TILE_HEADER = "editor/CommandConsole/command_tile_header";
    public static final String COMMAND_CONSOLE_MENU_TILE_CATEGORY = "editor/CommandConsole/command_tile_category";
    public static final String COMMAND_CONSOLE_MENU_TILE_GRID = "editor/CommandConsole/command_tile_grid";
    public static final String COMMAND_CONSOLE_MENU_CHUNK_ENTRY = "editor/CommandConsole/command_chunk_entry";
    public static final String COMMAND_CONSOLE_MENU_DIAL_HEADER = "editor/CommandConsole/command_dial_header";
    public static final String COMMAND_CONSOLE_MENU_DIAL_ROW = "editor/CommandConsole/command_dial_row";
    public static final String COMMAND_CONSOLE_ELEMENT_GROUP_MARKER = "command_group_marker";
    public static final String COMMAND_CONSOLE_ELEMENT_GROUP_LABEL = "command_group_label";
    public static final String COMMAND_CONSOLE_ELEMENT_COMMAND_LABEL = "command_entry_label";
    public static final String COMMAND_CONSOLE_CATEGORY_KEY_SEPARATOR = ":";
    public static final String COMMAND_CONSOLE_ELEMENT_TILE_HEADER_LABEL = "command_tile_header_label";
    public static final String COMMAND_CONSOLE_ELEMENT_TILE_CATEGORY_MARKER = "command_tile_category_marker";
    public static final String COMMAND_CONSOLE_ELEMENT_TILE_CATEGORY_LABEL = "command_tile_category_label";
    public static final String COMMAND_CONSOLE_TILE_CATEGORY_BLOCKS = "Blocks";
    public static final String COMMAND_CONSOLE_ELEMENT_CHUNK_LABEL = "command_chunk_label";
    public static final String COMMAND_CONSOLE_ELEMENT_DIAL_HEADER_LABEL = "command_dial_header_label";

    // Command Console Tile Grid System
    public static final String COMMAND_CONSOLE_MENU_TILE_ROW = "editor/CommandConsole/command_tile_row";
    public static final String COMMAND_CONSOLE_MENU_TILE = "editor/CommandConsole/command_tile";
    public static final String COMMAND_CONSOLE_ELEMENT_TILE_ICON = "command_tile_icon";
    public static final String COMMAND_CONSOLE_ELEMENT_TILE_LABEL = "command_tile_label";
    public static final int COMMAND_CONSOLE_TILE_GRID_MIN_COLUMNS = 1;

    // Command Console Dial System
    public static final String COMMAND_CONSOLE_MENU_DIAL = "editor/CommandConsole/command_dial";
    public static final String COMMAND_CONSOLE_ELEMENT_DIAL_LABEL = "command_dial_label";
    public static final String COMMAND_CONSOLE_ELEMENT_DIAL_FACE = "command_dial_face";
    public static final String COMMAND_CONSOLE_ELEMENT_DIAL_NEEDLE = "command_dial_needle";
    public static final String COMMAND_CONSOLE_ELEMENT_DIAL_VALUE = "command_dial_value";
    public static final String COMMAND_CONSOLE_ELEMENT_DIAL_DECREASE = "command_dial_decrease";
    public static final String COMMAND_CONSOLE_ELEMENT_DIAL_INCREASE = "command_dial_increase";
    public static final int COMMAND_CONSOLE_DIAL_OPEN_STEPS_PER_TURN = 12;
    public static final float COMMAND_CONSOLE_DIAL_DEAD_ZONE = 0.2f;
    public static final float COMMAND_CONSOLE_DIAL_FULL_TURN_DEGREES = 360f;
    public static final float COMMAND_CONSOLE_DIAL_HALF_TURN_DEGREES = 180f;

    // Command Console Tile Render System
    public static final int COMMAND_CONSOLE_DEPTH_TILE_ICON = 0;

    // Command Console Chunk Field System
    public static final String COMMAND_CONSOLE_ELEMENT_CHUNK_FIELD_X = "command_chunk_field_x";
    public static final String COMMAND_CONSOLE_ELEMENT_CHUNK_FIELD_Y = "command_chunk_field_y";
    public static final String COMMAND_CONSOLE_ELEMENT_CHUNK_FIELD_X_TEXT = "command_chunk_field_x_text";
    public static final String COMMAND_CONSOLE_ELEMENT_CHUNK_FIELD_Y_TEXT = "command_chunk_field_y_text";
    public static final String COMMAND_CONSOLE_ELEMENT_CHUNK_GO = "command_chunk_go";
    public static final String COMMAND_CONSOLE_CHUNK_FIELD_KEY_SEPARATOR = ":";
    public static final String COMMAND_CONSOLE_CHUNK_FIELD_CHARACTERS = "-0123456789";
    public static final int COMMAND_CONSOLE_CHUNK_FIELD_COUNT = 2;
    public static final int COMMAND_CONSOLE_CHUNK_FIELD_MAX_LENGTH = 11;
    public static final String COMMAND_CONSOLE_COMMAND_CARET = "|";

    // Command Console Context
    public static final int COMMAND_CONSOLE_DIAL_STEP = 1;

    // Console Panel System
    public static final String CONSOLE_MENU_CONSOLE = "editor/Console/Console";
    public static final String CONSOLE_MENU_LINE = "editor/Console/console_line";
    public static final String CONSOLE_MENU_LINE_ERROR = "editor/Console/console_line_error";
    public static final int CONSOLE_ENTRY_LINES = 0;
    public static final int CONSOLE_MAX_LINES = 200;
    public static final String CONSOLE_TAB_CHARACTER = "\t";
    public static final String CONSOLE_TAB_REPLACEMENT = "    ";

    // Profiler Panel System
    public static final String PROFILER_MENU_PROFILER = "editor/Profiler/Profiler";
    public static final String PROFILER_MENU_ROW = "editor/Profiler/profiler_row";
    public static final String PROFILER_MENU_BAR = "editor/Profiler/profiler_bar";
    public static final String PROFILER_ELEMENT_COLUMN_NAME = "profiler_column_name";
    public static final String PROFILER_ELEMENT_COLUMN_A = "profiler_column_a";
    public static final String PROFILER_ELEMENT_COLUMN_B = "profiler_column_b";
    public static final String PROFILER_ELEMENT_COLUMN_C = "profiler_column_c";
    public static final String PROFILER_ELEMENT_COLUMN_D = "profiler_column_d";
    public static final int PROFILER_COLUMN_NAME = 0;
    public static final int PROFILER_COLUMN_A = 1;
    public static final int PROFILER_COLUMN_B = 2;
    public static final int PROFILER_COLUMN_C = 3;
    public static final int PROFILER_COLUMN_D = 4;
    public static final String PROFILER_ELEMENT_BAR_FILL = "profiler_bar_fill";
    public static final int PROFILER_ENTRY_GRAPH = 0;
    public static final int PROFILER_ENTRY_ROWS = 1;
    public static final int PROFILER_ENTRY_HEADER = 2;
    public static final int PROFILER_ENTRY_STATUS = 3;
    public static final int PROFILER_ENTRY_PAUSE_LABEL = 4;
    public static final int PROFILER_ENTRY_GRAPH_LABEL = 5;
    public static final int PROFILER_GRAPH_BAR_COUNT = 120;
    public static final float PROFILER_GRAPH_SCALE_BUDGETS = 2f;
    public static final float PROFILER_GRAPH_BAR_WIDTH_PERCENT = 70f;
    public static final int PROFILER_GRAPH_HEIGHT_STEPS = 100;
    public static final int PROFILER_ROW_COUNT = 60;
    public static final float PROFILER_REFRESH_SECONDS = 0.25f;
    public static final String PROFILER_TEXT_EMPTY = "";
    public static final String PROFILER_TEXT_PAUSE = "Pause";
    public static final String PROFILER_TEXT_RESUME = "Resume";
    public static final String PROFILER_TEXT_STATUS_LIVE = "Live  |  %s";
    public static final String PROFILER_TEXT_STATUS_PAUSED = "Paused  |  %s";
    public static final String PROFILER_TEXT_STATUS_CAPTURING = "Capturing  |  %d frames left";
    public static final String PROFILER_TEXT_STATUS_REPORT = "Last report: ";
    public static final String PROFILER_TEXT_STATUS_NO_REPORT = "Capture writes a report to the Profiler folder";
    public static final String PROFILER_TEXT_GRAPH = "Frame time  |  scale %.1f ms  |  budget %.1f ms";
    public static final String PROFILER_FORMAT_MILLIS = "%.3f";
    public static final String PROFILER_FORMAT_PERCENT = "%.1f%%";
    public static final String PROFILER_FORMAT_COUNT = "%.0f";
    public static final String PROFILER_FORMAT_DECIMAL = "%.2f";
    public static final String PROFILER_FORMAT_FPS = "%.1f";
    public static final String PROFILER_OVERVIEW_FPS = "Frames per second";
    public static final String PROFILER_OVERVIEW_FRAME = "Frame time (ms)";
    public static final String PROFILER_OVERVIEW_PHASE_PREFIX = "  ";
    public static final String PROFILER_OVERVIEW_PHASE_SUFFIX = " (ms)";
    public static final String PROFILER_OVERVIEW_CPU_SECTION = "CPU phases";
    public static final String PROFILER_OVERVIEW_GPU_SECTION = "GPU";
    public static final String PROFILER_OVERVIEW_MEMORY_SECTION = "Memory";
    public static final String PROFILER_OVERVIEW_COUNTER_SECTION = "Counters";

    // Profiler View
    public static final String[] PROFILER_COLUMNS_OVERVIEW = { "Metric", "Average", "P95", "Peak", "Last" };
    public static final String[] PROFILER_COLUMNS_SYSTEMS =
            { "System (self time)", "Avg ms", "Peak ms", "Frame", "Group" };
    public static final String[] PROFILER_COLUMNS_GROUPS = { "Pipeline / Context", "Avg ms", "Peak ms", "Frame", "" };
    public static final String[] PROFILER_COLUMNS_GPU = { "GPU scope", "Avg ms", "Peak ms", "Draws", "Triangles" };
    public static final String[] PROFILER_COLUMNS_THREADS = { "Thread pool", "Busy ms", "Load", "Tasks", "In flight" };
}
