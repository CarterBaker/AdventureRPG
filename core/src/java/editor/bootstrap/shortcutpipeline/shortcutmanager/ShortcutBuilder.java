package editor.bootstrap.shortcutpipeline.shortcutmanager;

import java.io.File;

import editor.bootstrap.shortcutpipeline.ShortcutSetting;
import editor.bootstrap.shortcutpipeline.shortcut.ShortcutData;
import editor.bootstrap.shortcutpipeline.shortcut.ShortcutHandle;
import editor.bootstrap.shortcutpipeline.util.ShortcutModifier;
import editor.bootstrap.toolpipeline.util.EditorTool;
import editor.bootstrap.toolpipeline.util.ToolCanvas;
import engine.input.InputNameUtility;
import engine.root.BuilderPackage;
import engine.root.ContextPackage;
import engine.root.EngineSetting;
import engine.util.arpg.ArpgArrayStruct;
import engine.util.arpg.ArpgObjectStruct;
import engine.util.arpg.ArpgUtility;
import it.unimi.dsi.fastutil.objects.ObjectArrayList;

class ShortcutBuilder extends BuilderPackage {

    /*
     * Parses one shortcut ARPG file into a ShortcutHandle per entry of its
     * "pressed" and "held". The file names the tool context its shortcuts
     * work in by its class, and "shared" makes them work in every window
     * that takes the tools too. Every shortcut needs a name, qualified by the
     * file's own; "key" names a key as the editor reads it out, ignoring
     * case, and "modifiers" the modifiers held with it. A pressed shortcut
     * needs a key and the "class" and "method" it runs, with "arg" as the
     * argument a menu button would hand over; a held one runs nothing and
     * needs a key or a modifier to hold. Either kind may carry a "hint", the
     * words the hint bar shows beside its keys, kept to the "canvases" and
     * "tools" it names when it names any.
     */

    // Internal
    private ShortcutManager shortcutManager;

    // Internal \\

    @Override
    protected void get() {
        this.shortcutManager = get(ShortcutManager.class);
    }

    // Build \\

    ObjectArrayList<ShortcutHandle> build(File file, String setName) {

        ArpgObjectStruct arpg = ArpgUtility.loadObject(file);
        Class<? extends ContextPackage> contextClass = parseContextClass(
                ArpgUtility.validateString(arpg, ShortcutSetting.SHORTCUT_KEY_CONTEXT), setName);
        ObjectArrayList<ShortcutHandle> shortcutHandles = new ObjectArrayList<>();

        if (ArpgUtility.getBoolean(arpg, ShortcutSetting.SHORTCUT_KEY_SHARED, false))
            shortcutManager.shareContext(contextClass);

        if (ArpgUtility.hasArray(arpg, ShortcutSetting.SHORTCUT_KEY_PRESSED)) {

            ArpgArrayStruct pressedArpg = ArpgUtility.validateArray(arpg, ShortcutSetting.SHORTCUT_KEY_PRESSED);

            for (int i = 0; i < pressedArpg.size(); i++)
                shortcutHandles.add(buildPressed(pressedArpg.get(i).getAsObject(), setName, contextClass));
        }

        if (ArpgUtility.hasArray(arpg, ShortcutSetting.SHORTCUT_KEY_HELD)) {

            ArpgArrayStruct heldArpg = ArpgUtility.validateArray(arpg, ShortcutSetting.SHORTCUT_KEY_HELD);

            for (int i = 0; i < heldArpg.size(); i++)
                shortcutHandles.add(buildHeld(heldArpg.get(i).getAsObject(), setName, contextClass));
        }

        return shortcutHandles;
    }

    private ShortcutHandle buildPressed(
            ArpgObjectStruct shortcutArpg,
            String setName,
            Class<? extends ContextPackage> contextClass) {

        String shortcutName = parseShortcutName(shortcutArpg, setName);

        return createShortcut(
                shortcutName,
                contextClass,
                parseKey(ArpgUtility.validateString(shortcutArpg, ShortcutSetting.SHORTCUT_KEY_KEY), shortcutName),
                parseModifiers(shortcutArpg),
                ArpgUtility.validateString(shortcutArpg, ShortcutSetting.SHORTCUT_KEY_CLASS),
                ArpgUtility.validateString(shortcutArpg, ShortcutSetting.SHORTCUT_KEY_METHOD),
                ArpgUtility.getString(shortcutArpg, ShortcutSetting.SHORTCUT_KEY_ARG, null),
                ArpgUtility.getBoolean(shortcutArpg, ShortcutSetting.SHORTCUT_KEY_REPEAT, false),
                shortcutArpg);
    }

    private ShortcutHandle buildHeld(
            ArpgObjectStruct shortcutArpg,
            String setName,
            Class<? extends ContextPackage> contextClass) {

        String shortcutName = parseShortcutName(shortcutArpg, setName);
        int key = ArpgUtility.hasString(shortcutArpg, ShortcutSetting.SHORTCUT_KEY_KEY)
                ? parseKey(ArpgUtility.validateString(shortcutArpg, ShortcutSetting.SHORTCUT_KEY_KEY), shortcutName)
                : EngineSetting.INDEX_NOT_FOUND;
        int modifiers = parseModifiers(shortcutArpg);

        if (key == EngineSetting.INDEX_NOT_FOUND && modifiers == ShortcutSetting.SHORTCUT_MODIFIERS_NONE)
            throwException("Shortcut '" + shortcutName + "' is held, so it needs a key or a modifier to hold.");

        return createShortcut(
                shortcutName, contextClass, key, modifiers, null, null, null, false, shortcutArpg);
    }

    private ShortcutHandle createShortcut(
            String shortcutName,
            Class<? extends ContextPackage> contextClass,
            int key,
            int modifiers,
            String actionClass,
            String actionMethod,
            String actionArg,
            boolean repeat,
            ArpgObjectStruct shortcutArpg) {

        ShortcutData shortcutData = new ShortcutData(
                shortcutName,
                shortcutManager.registerShortcutName(shortcutName),
                contextClass,
                key,
                modifiers,
                actionClass,
                actionMethod,
                actionArg,
                repeat,
                parseHint(shortcutArpg),
                parseMask(shortcutArpg, ShortcutSetting.SHORTCUT_KEY_CANVASES, ToolCanvas.class),
                parseMask(shortcutArpg, ShortcutSetting.SHORTCUT_KEY_TOOLS, EditorTool.class));

        ShortcutHandle shortcutHandle = create(ShortcutHandle.class);

        shortcutHandle.constructor(shortcutData);

        return shortcutHandle;
    }

    // Parse \\

    private Class<? extends ContextPackage> parseContextClass(String contextClassName, String setName) {
        try {
            Class<?> type = Class.forName(contextClassName);

            if (!ContextPackage.class.isAssignableFrom(type))
                throwException("Shortcut file '" + setName + "' names context '" + contextClassName
                        + "', which is not a context.");

            return type.asSubclass(ContextPackage.class);
        } catch (ClassNotFoundException e) {
            return throwException("Shortcut file '" + setName + "' names context class not found: "
                    + contextClassName, e);
        }
    }

    private String parseShortcutName(ArpgObjectStruct shortcutArpg, String setName) {
        return setName + ShortcutSetting.SHORTCUT_NAME_SEPARATOR
                + ArpgUtility.validateString(shortcutArpg, ShortcutSetting.SHORTCUT_KEY_NAME);
    }

    private int parseKey(String keyName, String shortcutName) {

        int key = InputNameUtility.findKey(keyName);

        if (key == EngineSetting.INDEX_NOT_FOUND)
            throwException("Shortcut '" + shortcutName + "' names unknown key '" + keyName + "'.");

        return key;
    }

    private int parseModifiers(ArpgObjectStruct shortcutArpg) {

        if (!ArpgUtility.hasArray(shortcutArpg, ShortcutSetting.SHORTCUT_KEY_MODIFIERS))
            return ShortcutSetting.SHORTCUT_MODIFIERS_NONE;

        ArpgArrayStruct modifiersArpg = ArpgUtility.validateArray(shortcutArpg, ShortcutSetting.SHORTCUT_KEY_MODIFIERS);
        int modifiers = ShortcutSetting.SHORTCUT_MODIFIERS_NONE;

        for (int i = 0; i < modifiersArpg.size(); i++)
            modifiers |= ArpgUtility.toEnum(modifiersArpg.get(i).getAsString(), ShortcutModifier.class).getBit();

        return modifiers;
    }

    private String parseHint(ArpgObjectStruct shortcutArpg) {

        String hint = ArpgUtility.getString(shortcutArpg, ShortcutSetting.SHORTCUT_KEY_HINT, "");

        return hint.isEmpty() ? null : hint;
    }

    private <T extends Enum<T>> long parseMask(ArpgObjectStruct shortcutArpg, String key, Class<T> type) {

        if (!ArpgUtility.hasArray(shortcutArpg, key))
            return 0L;

        ArpgArrayStruct namesArpg = ArpgUtility.validateArray(shortcutArpg, key);
        long mask = 0L;

        for (int i = 0; i < namesArpg.size(); i++)
            mask |= 1L << ArpgUtility.toEnum(namesArpg.get(i).getAsString(), type).ordinal();

        return mask;
    }
}
