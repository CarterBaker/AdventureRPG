package editor.bootstrap.shortcutpipeline;

public class ShortcutSetting {

    /*
     * Every constant the shortcut pipeline owns: the shortcut file, modifiers and the hint bar.
     */

    // Shortcut Manager
    public static final String HINT_BAR_ENTRY_SEPARATOR = "     ";
    public static final String HINT_BAR_KEY_SEPARATOR = ": ";

    // Shortcut Modifier
    public static final int SHORTCUT_MODIFIERS_NONE = 0;
    public static final String SHORTCUT_MODIFIER_CONTROL = "Ctrl";
    public static final String SHORTCUT_MODIFIER_SHIFT = "Shift";
    public static final String SHORTCUT_MODIFIER_ALT = "Alt";

    // Shortcut Loader
    public static final String SHORTCUT_PATH = "shortcuts";

    // Shortcut Builder
    public static final String SHORTCUT_NAME_SEPARATOR = "/";
    public static final String SHORTCUT_KEY_CONTEXT = "context";
    public static final String SHORTCUT_KEY_SHARED = "shared";
    public static final String SHORTCUT_KEY_PRESSED = "pressed";
    public static final String SHORTCUT_KEY_HELD = "held";
    public static final String SHORTCUT_KEY_KEY = "key";
    public static final String SHORTCUT_KEY_CLASS = "class";
    public static final String SHORTCUT_KEY_METHOD = "method";
    public static final String SHORTCUT_KEY_ARG = "arg";
    public static final String SHORTCUT_KEY_REPEAT = "repeat";
    public static final String SHORTCUT_KEY_CANVASES = "canvases";
    public static final String SHORTCUT_KEY_TOOLS = "tools";
    public static final String SHORTCUT_KEY_NAME = "name";
    public static final String SHORTCUT_KEY_MODIFIERS = "modifiers";
    public static final String SHORTCUT_KEY_HINT = "hint";
}
