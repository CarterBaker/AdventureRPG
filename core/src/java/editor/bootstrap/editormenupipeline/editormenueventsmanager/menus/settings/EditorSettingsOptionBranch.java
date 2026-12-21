package editor.bootstrap.editormenupipeline.editormenueventsmanager.menus.settings;

import application.bootstrap.menupipeline.MenuSetting;
import application.bootstrap.menupipeline.element.ElementInstance;
import application.bootstrap.menupipeline.element.MenuColorStruct;
import application.bootstrap.menupipeline.element.ThemeColor;
import application.bootstrap.menupipeline.menueventsmanager.menus.settings.SettingsBinding;
import application.bootstrap.menupipeline.menueventsmanager.menus.settings.SettingsOption;
import application.bootstrap.menupipeline.menueventsmanager.menus.settings.SettingsSlider;
import application.bootstrap.menupipeline.menueventsmanager.menus.settings.SettingsValueUtility;
import application.bootstrap.settingspipeline.settingssystem.SettingsSystem;
import application.kernel.windowpipeline.window.WindowInstance;
import editor.bootstrap.editormenupipeline.EditorMenuSetting;
import engine.input.Input;
import engine.input.InputCode;
import engine.input.InputNameUtility;
import engine.input.Keys;
import engine.root.BranchPackage;

public class EditorSettingsOptionBranch extends BranchPackage {

    /*
     * Fills the settings dialog's General page and its Preview pages, and
     * writes each change into Settings through SettingsValueUtility, the
     * model the game's own settings menu shares, so a setting behaves the
     * same wherever it is changed. General sets the editor's own window; the
     * Preview pages set what every Preview tab runs with. A
     * world setting only marks the dialog, which applies it once on closing.
     * Clicking a control row waits for the next key or mouse button pressed;
     * Escape cancels the wait, and an action given a key another holds swaps
     * keys with it.
     */

    // Internal
    private SettingsSystem settingsSystem;
    private EditorSettingsBranch editorSettingsBranch;

    // Colors
    private MenuColorStruct menuColorStruct;

    // Capture
    private SettingsBinding capturingBinding;

    // Internal \\

    @Override
    protected void create() {

        // Colors
        this.menuColorStruct = new MenuColorStruct(ThemeColor.ACCENT, EditorMenuSetting.SETTINGS_CAPTURE_ALPHA);
    }

    @Override
    protected void get() {

        this.settingsSystem = get(SettingsSystem.class);
        this.editorSettingsBranch = get(EditorSettingsBranch.class);
    }

    // Populate \\

    void populateGeneral() {

        editorSettingsBranch.injectSectionHeader(MenuSetting.SETTINGS_SECTION_WINDOW);
        injectOptionRow(SettingsOption.FULLSCREEN);
        injectOptionRow(SettingsOption.VSYNC);
        editorSettingsBranch.injectNote(EditorMenuSetting.SETTINGS_NOTE_WINDOW);
        editorSettingsBranch.injectSectionHeader(MenuSetting.SETTINGS_SECTION_INTERFACE);
        injectOptionRow(SettingsOption.MIN_TEXT_SIZE);
        editorSettingsBranch.injectNote(EditorMenuSetting.SETTINGS_NOTE_SAVED);
    }

    void populateGraphics() {

        editorSettingsBranch.injectNote(EditorMenuSetting.SETTINGS_NOTE_PREVIEW);

        editorSettingsBranch.injectSectionHeader(MenuSetting.SETTINGS_SECTION_VIEW);
        injectOptionRow(SettingsOption.FIELD_OF_VIEW);

        editorSettingsBranch.injectSectionHeader(MenuSetting.SETTINGS_SECTION_WORLD);
        injectOptionRow(SettingsOption.RENDER_DISTANCE);
        injectOptionRow(SettingsOption.TERRAIN_DETAIL);
        injectOptionRow(SettingsOption.TREE_DETAIL);
        injectOptionRow(SettingsOption.TREE_MODEL_DISTANCE);
        injectOptionRow(SettingsOption.TREE_SHARED_LEVEL);
        injectOptionRow(SettingsOption.CHARACTER_DETAIL);
        injectOptionRow(SettingsOption.MACRO_TERRAIN);
        editorSettingsBranch.injectNote(MenuSetting.SETTINGS_NOTE_MACRO_TERRAIN);
        editorSettingsBranch.injectNote(EditorMenuSetting.SETTINGS_NOTE_WORLD_APPLY);

        editorSettingsBranch.injectSectionHeader(EditorMenuSetting.SETTINGS_SECTION_PREVIEW_WORLD);
        injectOptionRow(SettingsOption.MENU_CHUNK_STREAMING);
        injectOptionRow(SettingsOption.MENU_RENDER_DISTANCE);
        injectOptionRow(SettingsOption.MENU_TREE_DETAIL);
        injectOptionRow(SettingsOption.MENU_MACRO_TERRAIN);
        editorSettingsBranch.injectNote(MenuSetting.SETTINGS_NOTE_MENU_WORLD);
        editorSettingsBranch.injectNote(EditorMenuSetting.SETTINGS_NOTE_WORLD_APPLY);
    }

    void populateEffects() {

        editorSettingsBranch.injectNote(EditorMenuSetting.SETTINGS_NOTE_PREVIEW);

        editorSettingsBranch.injectSectionHeader(MenuSetting.SETTINGS_SECTION_OUTLINES);
        injectOptionRow(SettingsOption.OUTLINES);
        injectOptionRow(SettingsOption.OUTLINE_THICKNESS);
        injectSlider(SettingsSlider.OUTLINE_STRENGTH);

        editorSettingsBranch.injectSectionHeader(MenuSetting.SETTINGS_SECTION_DEPTH_OF_FIELD);
        injectOptionRow(SettingsOption.DEPTH_OF_FIELD);
        injectSlider(SettingsSlider.DEPTH_OF_FIELD_STRENGTH);
        injectSlider(SettingsSlider.DEPTH_OF_FIELD_BLUR);
        editorSettingsBranch.injectNote(MenuSetting.SETTINGS_NOTE_AUTO_FOCUS);
        injectOptionRow(SettingsOption.DEPTH_OF_FIELD_THIRD_PERSON);
        injectSlider(SettingsSlider.DEPTH_OF_FIELD_THIRD_PERSON_STRENGTH);
        editorSettingsBranch.injectNote(MenuSetting.SETTINGS_NOTE_THIRD_PERSON_FOCUS);

        editorSettingsBranch.injectSectionHeader(MenuSetting.SETTINGS_SECTION_IMAGE);
        injectOptionRow(SettingsOption.ANTI_ALIASING);
        injectOptionRow(SettingsOption.TEXTURE_QUALITY);
        injectOptionRow(SettingsOption.TEXTURE_ANISOTROPY);
        injectOptionRow(SettingsOption.BLOOM);
        injectSlider(SettingsSlider.BLOOM_INTENSITY);

        editorSettingsBranch.injectSectionHeader(MenuSetting.SETTINGS_SECTION_COLOR);
        injectSlider(SettingsSlider.BRIGHTNESS);
        injectSlider(SettingsSlider.CONTRAST);
        injectSlider(SettingsSlider.SATURATION);

        editorSettingsBranch.injectSectionHeader(MenuSetting.SETTINGS_SECTION_LENS);
        injectSlider(SettingsSlider.VIGNETTE);
        injectSlider(SettingsSlider.CHROMATIC_ABERRATION);
        injectSlider(SettingsSlider.FILM_GRAIN);
    }

    void populateGameplay() {

        editorSettingsBranch.injectNote(EditorMenuSetting.SETTINGS_NOTE_PREVIEW);

        editorSettingsBranch.injectSectionHeader(MenuSetting.SETTINGS_SECTION_CAMERA);
        injectOptionRow(SettingsOption.CAMERA_SHAKE);
        injectSlider(SettingsSlider.CAMERA_SHAKE_INTENSITY);
        injectOptionRow(SettingsOption.HEAD_BOB);
        editorSettingsBranch.injectNote(MenuSetting.SETTINGS_NOTE_HEAD_BOB);

        editorSettingsBranch.injectSectionHeader(MenuSetting.SETTINGS_SECTION_MOUSE);
        injectSlider(SettingsSlider.MOUSE_SENSITIVITY);
    }

    void populateControls() {

        editorSettingsBranch.injectNote(EditorMenuSetting.SETTINGS_NOTE_PREVIEW);

        String section = null;

        for (SettingsBinding settingsBinding : SettingsBinding.VALUES) {

            if (!settingsBinding.getSection().equals(section)) {
                section = settingsBinding.getSection();
                editorSettingsBranch.injectSectionHeader(section);
            }

            injectBindingRow(settingsBinding);
        }

        editorSettingsBranch.injectNote(EditorMenuSetting.SETTINGS_NOTE_CONTROLS);
        editorSettingsBranch.injectActionRow(
                EditorSettingsAction.RESET_CONTROLS,
                MenuSetting.SETTINGS_ACTION_RESET_BINDINGS);
    }

    // Options \\

    private void injectOptionRow(SettingsOption option) {
        editorSettingsBranch.injectRow(
                EditorMenuSetting.MENU_EDITOR_SETTINGS_OPTION_ROW,
                row -> {
                    row.findChildById(EditorMenuSetting.ELEMENT_SETTINGS_ROW_LABEL).setFontText(option.getLabel());
                    row.findChildById(EditorMenuSetting.ELEMENT_SETTINGS_ROW_VALUE)
                            .setFontText(SettingsValueUtility.formatOption(settings, option));
                    row.findChildById(EditorMenuSetting.ELEMENT_SETTINGS_ROW_PREVIOUS).setActionArgOverride(
                            option.name());
                    row.findChildById(EditorMenuSetting.ELEMENT_SETTINGS_ROW_NEXT).setActionArgOverride(option.name());
                });
    }

    public void previousOption(String optionName) {
        stepOption(SettingsOption.valueOf(optionName), -1);
    }

    public void nextOption(String optionName) {
        stepOption(SettingsOption.valueOf(optionName), 1);
    }

    private void stepOption(SettingsOption option, int step) {

        if (!editorSettingsBranch.isOpen())
            return;

        SettingsValueUtility.stepOption(settingsSystem, settings, option, step);

        if (option.isWorldSetting())
            editorSettingsBranch.markWorldSettingsChanged();

        editorSettingsBranch.refreshOptions();
    }

    // Sliders \\

    private void injectSlider(SettingsSlider slider) {
        editorSettingsBranch.injectRow(
                EditorMenuSetting.MENU_EDITOR_SETTINGS_SLIDER_ROW,
                row -> {
                    ElementInstance elementInstance =
                            row.findChildById(EditorMenuSetting.ELEMENT_SETTINGS_SLIDER_TRACK);

                    elementInstance.setOnDragArgOverride(slider.name());
                    row.findChildById(EditorMenuSetting.ELEMENT_SETTINGS_ROW_LABEL).setFontText(slider.getLabel());
                    refreshSlider(elementInstance, slider);
                });
    }

    public void dragSlider(String sliderName, WindowInstance windowInstance, ElementInstance elementInstance) {

        if (!editorSettingsBranch.isOpen())
            return;

        SettingsSlider slider = SettingsSlider.valueOf(sliderName);

        SettingsValueUtility.setSliderFraction(
                settingsSystem,
                settings,
                slider,
                editorSettingsBranch.resolveTrackFraction(windowInstance, elementInstance));

        if (editorSettingsBranch.placeKnob(elementInstance, SettingsValueUtility.getSliderFraction(settings, slider)))
            elementInstance.findChildById(EditorMenuSetting.ELEMENT_SETTINGS_SLIDER_VALUE)
                    .setFontText(SettingsValueUtility.formatSlider(settings, slider));
    }

    private void refreshSlider(ElementInstance elementInstance, SettingsSlider slider) {

        editorSettingsBranch.placeKnob(elementInstance, SettingsValueUtility.getSliderFraction(settings, slider));
        elementInstance.findChildById(EditorMenuSetting.ELEMENT_SETTINGS_SLIDER_VALUE)
                .setFontText(SettingsValueUtility.formatSlider(settings, slider));
    }

    // Bindings \\

    private void injectBindingRow(SettingsBinding settingsBinding) {

        boolean capturing = capturingBinding == settingsBinding;

        editorSettingsBranch.injectRow(
                EditorMenuSetting.MENU_EDITOR_SETTINGS_BINDING_ROW,
                row -> {
                    row.setActionArgOverride(settingsBinding.name());
                    row.findChildById(EditorMenuSetting.ELEMENT_SETTINGS_ROW_LABEL).setFontText(
                            settingsBinding.getLabel());
                    row.findChildById(EditorMenuSetting.ELEMENT_SETTINGS_ROW_VALUE).setFontText(capturing
                            ? MenuSetting.SETTINGS_BINDING_CAPTURE_PROMPT
                            : InputNameUtility.getName(settingsBinding.getBinding()));

                    if (capturing)
                        row.setColorOverride(menuColorStruct);
                });
    }

    public void selectBinding(String bindingName) {

        if (!editorSettingsBranch.isOpen())
            return;

        this.capturingBinding = SettingsBinding.valueOf(bindingName);
        editorSettingsBranch.setStatus(EditorMenuSetting.SETTINGS_STATUS_CAPTURE_BINDING);
        editorSettingsBranch.refreshOptions();
    }

    void resetBindings() {

        settingsSystem.resetBindings();
        this.capturingBinding = null;

        editorSettingsBranch.setStatus(EditorMenuSetting.SETTINGS_STATUS_CONTROLS_RESET);
        editorSettingsBranch.refreshOptions();
    }

    // Capture \\

    boolean updateCapture(Input rawInput) {

        if (capturingBinding == null)
            return false;

        if (rawInput.isKeyClicked(Keys.ESCAPE)) {
            cancelCapture();
            editorSettingsBranch.setStatus(EditorMenuSetting.SETTINGS_STATUS_NONE);
            editorSettingsBranch.refreshOptions();
            return true;
        }

        InputCode pressed = SettingsValueUtility.resolvePressedCode(rawInput);

        if (pressed == null)
            return true;

        SettingsValueUtility.rebind(capturingBinding, pressed);
        cancelCapture();

        editorSettingsBranch.setStatus(EditorMenuSetting.SETTINGS_STATUS_NONE);
        editorSettingsBranch.refreshOptions();

        return true;
    }

    void cancelCapture() {
        this.capturingBinding = null;
    }
}
