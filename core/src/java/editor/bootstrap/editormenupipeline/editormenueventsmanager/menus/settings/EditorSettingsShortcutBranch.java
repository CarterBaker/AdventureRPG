package editor.bootstrap.editormenupipeline.editormenueventsmanager.menus.settings;

import application.bootstrap.menupipeline.element.MenuColorStruct;
import application.bootstrap.menupipeline.element.ThemeColor;
import editor.bootstrap.editormenupipeline.EditorMenuSetting;
import editor.bootstrap.infopipeline.InfoSetting;
import editor.bootstrap.infopipeline.infoentry.InfoEntryStruct;
import editor.bootstrap.infopipeline.infomanager.InfoManager;
import editor.bootstrap.shortcutpipeline.ShortcutSetting;
import editor.bootstrap.shortcutpipeline.shortcut.ShortcutHandle;
import editor.bootstrap.shortcutpipeline.shortcutmanager.ShortcutManager;
import editor.bootstrap.shortcutpipeline.util.ShortcutModifier;
import editor.bootstrap.shortcutpipeline.util.ShortcutUtility;
import engine.input.Input;
import engine.input.InputCode;
import engine.input.InputNameUtility;
import engine.input.Keys;
import engine.root.BranchPackage;
import engine.root.EngineSetting;
import engine.util.arpg.ArpgArrayStruct;
import engine.util.arpg.ArpgElementStruct;
import engine.util.arpg.ArpgObjectStruct;
import engine.util.arpg.ArpgUtility;
import it.unimi.dsi.fastutil.objects.ObjectArrayList;

public class EditorSettingsShortcutBranch extends BranchPackage {

    /*
     * Fills the settings dialog's Shortcuts page with every tool's shortcuts,
     * grouped under the file that declares them in alphabetical order, and
     * rebinds them. Clicking a
     * shortcut waits for its new keys: a key pressed with whatever modifiers
     * are held, or, for a held shortcut, modifiers alone once they are let
     * go; Escape cancels. Keys another pressed shortcut of the same tool
     * already uses are refused, naming it. A rebind is written into its
     * shortcut file through the Info Panel's own save, with every check that
     * save makes, and takes effect at once; a file with unsaved Info Panel
     * edits is left alone until they are saved or reverted.
     */

    // Internal
    private ShortcutManager shortcutManager;
    private InfoManager infoManager;
    private EditorSettingsBranch editorSettingsBranch;

    // Colors
    private MenuColorStruct menuColorStruct;

    // Capture
    private ShortcutHandle shortcutHandle;
    private int capturedModifiers;

    // Scratch
    private ObjectArrayList<String> setNames;
    private StringBuilder stringBuilder;

    // Internal \\

    @Override
    protected void create() {

        // Colors
        this.menuColorStruct = new MenuColorStruct(ThemeColor.ACCENT, EditorMenuSetting.SETTINGS_CAPTURE_ALPHA);

        // Scratch
        this.setNames = new ObjectArrayList<>();
        this.stringBuilder = new StringBuilder();
    }

    @Override
    protected void get() {

        this.shortcutManager = get(ShortcutManager.class);
        this.infoManager = get(InfoManager.class);
        this.editorSettingsBranch = get(EditorSettingsBranch.class);
    }

    // Populate \\

    void populateShortcuts() {

        editorSettingsBranch.injectNote(EditorMenuSetting.SETTINGS_NOTE_SHORTCUTS);
        collectSetNames();

        for (int i = 0; i < setNames.size(); i++) {

            String setName = setNames.get(i);

            editorSettingsBranch.injectSectionHeader(toWords(setName));

            for (int shortcutID = EngineSetting.REGISTRY_RESERVED_ID + 1;
                    shortcutID < shortcutManager.getShortcutIDCount();
                    shortcutID++) {

                ShortcutHandle shortcutHandle = shortcutManager.getShortcutHandleFromShortcutID(shortcutID);

                if (resolveSetName(shortcutHandle).equals(setName))
                    injectShortcutRow(shortcutHandle);
            }
        }
    }

    private void collectSetNames() {

        setNames.clear();

        for (int shortcutID = EngineSetting.REGISTRY_RESERVED_ID + 1;
                shortcutID < shortcutManager.getShortcutIDCount();
                shortcutID++) {

            String setName = resolveSetName(shortcutManager.getShortcutHandleFromShortcutID(shortcutID));

            if (!setNames.contains(setName))
                setNames.add(setName);
        }

        setNames.sort(String.CASE_INSENSITIVE_ORDER);
    }

    private void injectShortcutRow(ShortcutHandle shortcutShortcutHandle) {

        boolean capturing = shortcutHandle == shortcutShortcutHandle;

        editorSettingsBranch.injectRow(
                EditorMenuSetting.MENU_EDITOR_SETTINGS_SHORTCUT_ROW,
                row -> {
                    row.setActionArgOverride(shortcutShortcutHandle.getShortcutName());
                    row.findChildById(EditorMenuSetting.ELEMENT_SETTINGS_ROW_LABEL).setFontText(
                            describeShortcut(shortcutShortcutHandle));
                    row.findChildById(EditorMenuSetting.ELEMENT_SETTINGS_ROW_VALUE).setFontText(capturing
                            ? EditorMenuSetting.SETTINGS_SHORTCUT_CAPTURE_PROMPT
                            : formatChord(shortcutShortcutHandle.getKey(), shortcutShortcutHandle.getModifiers()));

                    if (capturing)
                        row.setColorOverride(menuColorStruct);
                });
    }

    // Selection \\

    public void selectShortcut(String shortcutName) {

        if (!editorSettingsBranch.isOpen())
            return;

        ShortcutHandle shortcutShortcutHandle = shortcutManager.getShortcutHandleFromShortcutID(
                shortcutManager.getShortcutIDFromShortcutName(shortcutName));
        String setName = resolveSetName(shortcutShortcutHandle);

        if (infoManager.isDocumentDirty(InfoSetting.INFO_SCHEMA_SHORTCUTS, setName)) {
            editorSettingsBranch.setStatus(String.format(EditorMenuSetting.SETTINGS_SHORTCUT_FORMAT_UNSAVED, setName));
            return;
        }

        this.shortcutHandle = shortcutShortcutHandle;
        this.capturedModifiers = ShortcutSetting.SHORTCUT_MODIFIERS_NONE;

        editorSettingsBranch.setStatus(shortcutShortcutHandle.hasAction()
                ? EditorMenuSetting.SETTINGS_STATUS_CAPTURE_PRESSED
                : EditorMenuSetting.SETTINGS_STATUS_CAPTURE_HELD);
        editorSettingsBranch.refreshOptions();
    }

    // Capture \\

    boolean updateCapture(Input rawInput) {

        if (shortcutHandle == null)
            return false;

        if (rawInput.isKeyClicked(Keys.ESCAPE)) {
            cancelCapture();
            editorSettingsBranch.setStatus(EditorMenuSetting.SETTINGS_STATUS_NONE);
            editorSettingsBranch.refreshOptions();
            return true;
        }

        int heldModifiers = ShortcutModifier.resolveHeld(rawInput);
        int key = resolvePressedKey(rawInput);

        if (key != EngineSetting.INDEX_NOT_FOUND) {
            rebind(key, heldModifiers);
            return true;
        }

        if (shortcutHandle.hasAction())
            return true;

        this.capturedModifiers |= heldModifiers;

        if (heldModifiers == ShortcutSetting.SHORTCUT_MODIFIERS_NONE
                && capturedModifiers != ShortcutSetting.SHORTCUT_MODIFIERS_NONE)
            rebind(EngineSetting.INDEX_NOT_FOUND, capturedModifiers);

        return true;
    }

    private int resolvePressedKey(Input rawInput) {

        for (int key = 0; key < EngineSetting.INPUT_KEY_CODE_COUNT; key++)
            if (rawInput.isKeyClicked(key)
                    && key != Keys.ESCAPE
                    && !ShortcutModifier.isModifierKey(key)
                    && InputNameUtility.hasName(InputCode.key(key)))
                return key;

        return EngineSetting.INDEX_NOT_FOUND;
    }

    void cancelCapture() {

        this.shortcutHandle = null;
        this.capturedModifiers = ShortcutSetting.SHORTCUT_MODIFIERS_NONE;
    }

    // Rebind \\

    private void rebind(int key, int modifiers) {

        ShortcutHandle shortcutShortcutHandle = shortcutHandle;
        ShortcutHandle shortcutHandle = shortcutManager.findPressedClash(shortcutShortcutHandle, key, modifiers);

        cancelCapture();

        if (shortcutHandle != null)
            editorSettingsBranch.setStatus(String.format(
                    EditorMenuSetting.SETTINGS_SHORTCUT_FORMAT_CLASH,
                    formatChord(key, modifiers),
                    toWords(resolveLocalName(shortcutHandle))));
        else if (key == shortcutShortcutHandle.getKey() && modifiers == shortcutShortcutHandle.getModifiers())
            editorSettingsBranch.setStatus(EditorMenuSetting.SETTINGS_STATUS_NONE);
        else if (writeChord(shortcutShortcutHandle, key, modifiers)) {
            shortcutManager.rebindShortcut(shortcutShortcutHandle.getShortcutID(), key, modifiers);
            editorSettingsBranch.setStatus(String.format(
                    EditorMenuSetting.SETTINGS_SHORTCUT_FORMAT_SAVED,
                    toWords(resolveLocalName(shortcutShortcutHandle)),
                    formatChord(key, modifiers)));
        }

        editorSettingsBranch.refreshOptions();
    }

    private boolean writeChord(ShortcutHandle shortcutHandle, int key, int modifiers) {

        String setName = resolveSetName(shortcutHandle);
        String localName = resolveLocalName(shortcutHandle);
        InfoEntryStruct infoEntryStruct = infoManager.findEntry(InfoSetting.INFO_SCHEMA_SHORTCUTS, setName, setName);

        if (infoManager.isDocumentDirty(InfoSetting.INFO_SCHEMA_SHORTCUTS, setName)) {
            editorSettingsBranch.setStatus(String.format(EditorMenuSetting.SETTINGS_SHORTCUT_FORMAT_UNSAVED, setName));
            return false;
        }

        if (infoEntryStruct == null || findShortcutArpg(infoEntryStruct.getArpg(), localName) == null) {
            editorSettingsBranch.setStatus(String.format(
                    EditorMenuSetting.SETTINGS_SHORTCUT_FORMAT_MISSING,
                    localName,
                    setName));
            return false;
        }

        infoManager.editEntry(
                InfoSetting.INFO_SCHEMA_SHORTCUTS, setName, setName,
                arpg -> writeChordArpg(findShortcutArpg(arpg, localName), key, modifiers));

        if (infoManager.saveDocument(InfoSetting.INFO_SCHEMA_SHORTCUTS, setName))
            return true;

        String refusal = infoManager.getRefusal();

        infoManager.revertDocument(InfoSetting.INFO_SCHEMA_SHORTCUTS, setName);
        editorSettingsBranch.setStatus(EditorMenuSetting.SETTINGS_SHORTCUT_REFUSED_PREFIX + refusal);

        return false;
    }

    private ArpgObjectStruct findShortcutArpg(ArpgObjectStruct arpg, String localName) {

        ArpgObjectStruct shortcutArpg = findShortcutArpg(arpg, "pressed", localName);

        return shortcutArpg != null ? shortcutArpg : findShortcutArpg(arpg, "held", localName);
    }

    private ArpgObjectStruct findShortcutArpg(ArpgObjectStruct arpg, String listKey, String localName) {

        if (!ArpgUtility.hasArray(arpg, listKey))
            return null;

        ArpgArrayStruct shortcutsArpg = arpg.getAsArray(listKey);

        for (int i = 0; i < shortcutsArpg.size(); i++) {

            ArpgObjectStruct shortcutArpg = shortcutsArpg.get(i).getAsObject();

            if (localName.equals(ArpgUtility.getString(shortcutArpg, "name", null)))
                return shortcutArpg;
        }

        return null;
    }

    private void writeChordArpg(ArpgObjectStruct shortcutArpg, int key, int modifiers) {

        ObjectArrayList<String> trailingKeys = new ObjectArrayList<>();
        ObjectArrayList<ArpgElementStruct> trailingElements = new ObjectArrayList<>();

        for (String fieldKey : shortcutArpg.keySet())
            if (!fieldKey.equals("name") && !fieldKey.equals("key") && !fieldKey.equals("modifiers")) {
                trailingKeys.add(fieldKey);
                trailingElements.add(shortcutArpg.get(fieldKey));
            }

        shortcutArpg.remove("key");
        shortcutArpg.remove("modifiers");

        for (int i = 0; i < trailingKeys.size(); i++)
            shortcutArpg.remove(trailingKeys.get(i));

        if (key != EngineSetting.INDEX_NOT_FOUND)
            shortcutArpg.addProperty("key", InputNameUtility.getName(InputCode.key(key)));

        if (modifiers != ShortcutSetting.SHORTCUT_MODIFIERS_NONE)
            shortcutArpg.add("modifiers", writeModifiersArpg(modifiers));

        for (int i = 0; i < trailingKeys.size(); i++)
            shortcutArpg.add(trailingKeys.get(i), trailingElements.get(i));
    }

    private ArpgArrayStruct writeModifiersArpg(int modifiers) {

        ArpgArrayStruct modifiersArpg = new ArpgArrayStruct();

        for (ShortcutModifier modifier : ShortcutModifier.VALUES)
            if ((modifiers & modifier.getBit()) != 0)
                modifiersArpg.add(ArpgUtility.toEnumName(modifier));

        return modifiersArpg;
    }

    // Text \\

    private String formatChord(int key, int modifiers) {

        stringBuilder.setLength(0);
        ShortcutUtility.appendChord(stringBuilder, key, modifiers);

        return stringBuilder.toString();
    }

    private String describeShortcut(ShortcutHandle shortcutHandle) {

        String label = toWords(resolveLocalName(shortcutHandle));

        return shortcutHandle.hasAction() ? label : label + EditorMenuSetting.SETTINGS_SHORTCUT_HELD_SUFFIX;
    }

    private String toWords(String name) {

        stringBuilder.setLength(0);

        for (int i = 0; i < name.length(); i++) {

            char character = name.charAt(i);

            if (i > 0 && Character.isUpperCase(character) && Character.isLetterOrDigit(name.charAt(i - 1))
                    && !Character.isUpperCase(name.charAt(i - 1)))
                stringBuilder.append(EngineSetting.INPUT_NAME_WORD_SEPARATOR);

            stringBuilder.append(character);
        }

        return stringBuilder.toString();
    }

    // Utility \\

    private String resolveSetName(ShortcutHandle shortcutHandle) {

        String shortcutName = shortcutHandle.getShortcutName();

        return shortcutName.substring(0, shortcutName.lastIndexOf(ShortcutSetting.SHORTCUT_NAME_SEPARATOR));
    }

    private String resolveLocalName(ShortcutHandle shortcutHandle) {

        String shortcutName = shortcutHandle.getShortcutName();

        return shortcutName.substring(
                shortcutName.lastIndexOf(ShortcutSetting.SHORTCUT_NAME_SEPARATOR)
                        + ShortcutSetting.SHORTCUT_NAME_SEPARATOR.length());
    }
}
