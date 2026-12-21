package editor.bootstrap.editormenupipeline.editormenueventsmanager.menus.settings;

import application.bootstrap.menupipeline.MenuSetting;
import application.bootstrap.menupipeline.element.ElementInstance;
import application.bootstrap.menupipeline.element.MenuColorStruct;
import application.bootstrap.menupipeline.element.ThemeColor;
import application.kernel.windowpipeline.window.WindowInstance;
import editor.bootstrap.editormenupipeline.EditorMenuSetting;
import editor.bootstrap.editormenupipeline.editormenueventsmanager.menus.NameDialogBranch;
import engine.root.BranchPackage;
import engine.root.EngineSetting;
import engine.settings.Settings;

public class EditorSettingsColorBranch extends BranchPackage {

    /*
     * Fills the settings dialog's Colors page with the editor's color scheme
     * and edits it. Every slot is listed with a swatch shaded from the slot
     * itself and its value as hex. Clicking a slot opens its editor under
     * it: a slider for each channel, an exact hex value typed in the text
     * dialog, and a reset to its default; a second click closes it. A color
     * is edited in place in Settings, so every open menu takes it from the
     * next frame, and it is saved with the rest of the editor's settings.
     */

    // Internal
    private NameDialogBranch nameDialogBranch;
    private EditorSettingsBranch editorSettingsBranch;

    // Defaults
    private Settings defaults;

    // Colors
    private MenuColorStruct[] swatchColors;
    private MenuColorStruct menuColorStruct;

    // Channels
    private String[] channelArgs;

    // Selection
    private EditorSettingsColor selectedColor;
    private ElementInstance elementInstance;

    // Scratch
    private float[] parsedColor;

    // Internal \\

    @Override
    protected void create() {

        // Defaults
        this.defaults = new Settings();

        // Colors
        this.swatchColors = new MenuColorStruct[EditorSettingsColor.VALUES.length];

        for (int i = 0; i < swatchColors.length; i++)
            swatchColors[i] = new MenuColorStruct(
                    EditorSettingsColor.VALUES[i].getThemeColor(),
                    MenuSetting.MENU_THEME_ALPHA_DEFAULT);

        this.menuColorStruct = new MenuColorStruct(ThemeColor.ACCENT, EditorMenuSetting.SETTINGS_TAB_ACTIVE_ALPHA);

        // Channels
        this.channelArgs = new String[EngineSetting.COLOR_CHANNEL_COUNT];

        for (int i = 0; i < channelArgs.length; i++)
            channelArgs[i] = Integer.toString(i);

        // Scratch
        this.parsedColor = new float[EngineSetting.COLOR_CHANNEL_COUNT];
    }

    @Override
    protected void get() {

        this.nameDialogBranch = get(NameDialogBranch.class);
        this.editorSettingsBranch = get(EditorSettingsBranch.class);
    }

    // Populate \\

    void populateColors() {

        this.elementInstance = null;
        editorSettingsBranch.injectNote(EditorMenuSetting.SETTINGS_NOTE_COLORS);

        String section = null;

        for (EditorSettingsColor color : EditorSettingsColor.VALUES) {

            if (!color.getSection().equals(section)) {
                section = color.getSection();
                editorSettingsBranch.injectSectionHeader(section);
            }

            injectColorRow(color);

            if (color == selectedColor)
                injectColorEditor(color);
        }

        editorSettingsBranch.injectActionRow(
                EditorSettingsAction.RESET_COLORS,
                EditorMenuSetting.SETTINGS_ACTION_RESET_COLORS);
    }

    private void injectColorRow(EditorSettingsColor editorSettingsColor) {

        boolean selected = editorSettingsColor == selectedColor;

        editorSettingsBranch.injectRow(
                EditorMenuSetting.MENU_EDITOR_SETTINGS_COLOR_ROW,
                row -> {
                    ElementInstance hexLabelElementInstance =
                            row.findChildById(EditorMenuSetting.ELEMENT_SETTINGS_ROW_VALUE);

                    row.setActionArgOverride(editorSettingsColor.name());
                    row.findChildById(EditorMenuSetting.ELEMENT_SETTINGS_ROW_LABEL).setFontText(
                            editorSettingsColor.getLabel());
                    row.findChildById(EditorMenuSetting.ELEMENT_SETTINGS_COLOR_SWATCH)
                            .setColorOverride(swatchColors[editorSettingsColor.ordinal()]);
                    hexLabelElementInstance.setFontText(formatHex(editorSettingsColor.resolve(settings)));

                    if (!selected)
                        return;

                    row.setColorOverride(menuColorStruct);
                    this.elementInstance = hexLabelElementInstance;
                });
    }

    private void injectColorEditor(EditorSettingsColor editorSettingsColor) {

        float[] rgba = editorSettingsColor.resolve(settings);

        for (int channel = 0; channel < EngineSetting.COLOR_CHANNEL_COUNT; channel++)
            injectChannel(channel, rgba[channel]);

        editorSettingsBranch.injectActionRow(
                EditorSettingsAction.ENTER_HEX,
                EditorMenuSetting.SETTINGS_ACTION_ENTER_HEX);
        editorSettingsBranch.injectActionRow(
                EditorSettingsAction.RESET_COLOR,
                EditorMenuSetting.SETTINGS_ACTION_RESET_COLOR);
    }

    private void injectChannel(int channel, float value) {
        editorSettingsBranch.injectRow(
                EditorMenuSetting.MENU_EDITOR_SETTINGS_CHANNEL_ROW,
                row -> {
                    ElementInstance elementInstance =
                            row.findChildById(EditorMenuSetting.ELEMENT_SETTINGS_SLIDER_TRACK);

                    elementInstance.setOnDragArgOverride(channelArgs[channel]);
                    row.findChildById(EditorMenuSetting.ELEMENT_SETTINGS_ROW_LABEL)
                            .setFontText(EditorMenuSetting.SETTINGS_COLOR_CHANNEL_LABELS[channel]);
                    refreshChannel(elementInstance, value);
                });
    }

    // Selection \\

    public void selectColor(String colorName) {

        if (!editorSettingsBranch.isOpen())
            return;

        EditorSettingsColor color = EditorSettingsColor.valueOf(colorName);

        this.selectedColor = color == selectedColor ? null : color;
        editorSettingsBranch.refreshOptions();
    }

    // Channels \\

    public void dragChannel(String channelArg, WindowInstance windowInstance, ElementInstance trackElementInstance) {

        if (!editorSettingsBranch.isOpen() || selectedColor == null)
            return;

        float[] rgba = selectedColor.resolve(settings);
        int channel = Integer.parseInt(channelArg);
        float value = editorSettingsBranch.resolveTrackFraction(windowInstance, trackElementInstance);

        rgba[channel] = value;

        if (!editorSettingsBranch.placeKnob(trackElementInstance, value))
            return;

        trackElementInstance.findChildById(EditorMenuSetting.ELEMENT_SETTINGS_SLIDER_VALUE).setFontText(
                formatChannel(value));

        if (elementInstance != null)
            elementInstance.setFontText(formatHex(rgba));
    }

    private void refreshChannel(ElementInstance elementInstance, float value) {

        editorSettingsBranch.placeKnob(elementInstance, value);
        elementInstance.findChildById(EditorMenuSetting.ELEMENT_SETTINGS_SLIDER_VALUE).setFontText(
                formatChannel(value));
    }

    // Hex \\

    void openHexDialog(WindowInstance windowInstance) {

        if (selectedColor == null)
            return;

        nameDialogBranch.openText(
                windowInstance,
                EditorMenuSetting.SETTINGS_DIALOG_TITLE_HEX_PREFIX + selectedColor.getLabel(),
                formatHex(selectedColor.resolve(settings)),
                this::parseHex,
                this::applyHex);
    }

    private void applyHex(String text) {

        if (selectedColor == null || !editorSettingsBranch.isOpen() || !parseHex(text))
            return;

        System.arraycopy(parsedColor, 0, selectedColor.resolve(settings), 0, EngineSetting.COLOR_CHANNEL_COUNT);
        editorSettingsBranch.refreshOptions();
    }

    private boolean parseHex(String text) {

        String digits = text.startsWith(EditorMenuSetting.SETTINGS_HEX_PREFIX)
                ? text.substring(EditorMenuSetting.SETTINGS_HEX_PREFIX.length())
                : text;
        int channels = digits.length() / EditorMenuSetting.SETTINGS_HEX_DIGITS_PER_CHANNEL;

        if (digits.length() % EditorMenuSetting.SETTINGS_HEX_DIGITS_PER_CHANNEL != 0
                || channels < EngineSetting.COLOR_CHANNEL_COUNT - 1
                || channels > EngineSetting.COLOR_CHANNEL_COUNT)
            return false;

        parsedColor[EngineSetting.COLOR_CHANNEL_COUNT - 1] = EngineSetting.COLOR_CHANNEL_MAX;

        for (int channel = 0; channel < channels; channel++) {

            int high = Character.digit(
                    digits.charAt(channel * EditorMenuSetting.SETTINGS_HEX_DIGITS_PER_CHANNEL),
                    EditorMenuSetting.SETTINGS_HEX_RADIX);
            int low = Character.digit(
                    digits.charAt(channel * EditorMenuSetting.SETTINGS_HEX_DIGITS_PER_CHANNEL + 1),
                    EditorMenuSetting.SETTINGS_HEX_RADIX);

            if (high < 0 || low < 0)
                return false;

            parsedColor[channel] = (high * EditorMenuSetting.SETTINGS_HEX_RADIX + low)
                    / EngineSetting.COLOR_CHANNEL_BYTE_MAX;
        }

        return true;
    }

    // Reset \\

    void resetSelectedColor() {

        if (selectedColor == null)
            return;

        resetColor(selectedColor);
        editorSettingsBranch.setStatus(selectedColor.getLabel() + EditorMenuSetting.SETTINGS_STATUS_COLOR_RESET_SUFFIX);
        editorSettingsBranch.refreshOptions();
    }

    void resetColors() {

        for (EditorSettingsColor color : EditorSettingsColor.VALUES)
            resetColor(color);

        editorSettingsBranch.setStatus(EditorMenuSetting.SETTINGS_STATUS_COLORS_RESET);
        editorSettingsBranch.refreshOptions();
    }

    private void resetColor(EditorSettingsColor editorSettingsColor) {
        System.arraycopy(
                editorSettingsColor.resolve(defaults), 0,
                editorSettingsColor.resolve(settings), 0,
                EngineSetting.COLOR_CHANNEL_COUNT);
    }

    // Text \\

    private String formatChannel(float value) {
        return Integer.toString(Math.round(value * EngineSetting.COLOR_CHANNEL_BYTE_MAX));
    }

    private String formatHex(float[] rgba) {
        return String.format(
                EditorMenuSetting.SETTINGS_FORMAT_HEX,
                Math.round(rgba[EngineSetting.RGBA_RED_OFFSET] * EngineSetting.COLOR_CHANNEL_BYTE_MAX),
                Math.round(rgba[EngineSetting.RGBA_GREEN_OFFSET] * EngineSetting.COLOR_CHANNEL_BYTE_MAX),
                Math.round(rgba[EngineSetting.RGBA_BLUE_OFFSET] * EngineSetting.COLOR_CHANNEL_BYTE_MAX),
                Math.round(rgba[EngineSetting.RGBA_ALPHA_OFFSET] * EngineSetting.COLOR_CHANNEL_BYTE_MAX));
    }
}
