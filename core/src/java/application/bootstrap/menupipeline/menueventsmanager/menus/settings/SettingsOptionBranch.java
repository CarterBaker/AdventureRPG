package application.bootstrap.menupipeline.menueventsmanager.menus.settings;

import application.bootstrap.menupipeline.MenuSetting;
import application.bootstrap.menupipeline.element.DimensionValueStruct;
import application.bootstrap.menupipeline.element.DimensionVector2Struct;
import application.bootstrap.menupipeline.element.ElementInstance;
import application.bootstrap.menupipeline.menumanager.MenuManager;
import application.bootstrap.settingspipeline.settingssystem.SettingsSystem;
import application.kernel.inputpipeline.inputmanager.InputManager;
import application.kernel.windowpipeline.window.WindowInstance;
import engine.root.BranchPackage;

public class SettingsOptionBranch extends BranchPackage {

    /*
     * Fills the Display, Graphics, Main Menu, Audio and Gameplay tabs and the
     * Controls tab's mouse section, and writes each change into Settings
     * through SettingsValueUtility, the model every settings menu shares.
     * Display, field of view, both tree detail distances and every
     * post-processing effect take effect at once through SettingsSystem, the
     * trees redrawing only those crossing the line, and sensitivity is read
     * live by InputManager, as is the third person depth of field by
     * AutoFocusSystem, the camera's shake and head bob by PlayerManager, and
     * every volume by SoundManager, so a sound playing changes as it moves.
     * Render distance, terrain detail, distant terrain and the main menu's
     * world reshape how the world streams and shades — a distance change
     * reloads every chunk — so they only mark the session, and
     * SettingsMenuBranch applies them once when the menu closes.
     */

    // Internal
    private MenuManager menuManager;
    private InputManager inputManager;
    private SettingsSystem settingsSystem;
    private SettingsMenuBranch settingsMenuBranch;

    // Internal \\

    @Override
    protected void get() {

        this.menuManager = get(MenuManager.class);
        this.inputManager = get(InputManager.class);
        this.settingsSystem = get(SettingsSystem.class);
        this.settingsMenuBranch = get(SettingsMenuBranch.class);
    }

    // Populate \\

    void populateDisplay(SettingsSessionInstance settingsSessionInstance) {

        settingsMenuBranch.injectSectionHeader(settingsSessionInstance, MenuSetting.SETTINGS_SECTION_WINDOW);
        injectOptionRow(settingsSessionInstance, SettingsOption.FULLSCREEN);
        injectOptionRow(settingsSessionInstance, SettingsOption.VSYNC);
    }

    void populateGraphics(SettingsSessionInstance settingsSessionInstance) {

        settingsMenuBranch.injectSectionHeader(settingsSessionInstance, MenuSetting.SETTINGS_SECTION_VIEW);
        injectOptionRow(settingsSessionInstance, SettingsOption.FIELD_OF_VIEW);

        settingsMenuBranch.injectSectionHeader(settingsSessionInstance, MenuSetting.SETTINGS_SECTION_WORLD);
        injectOptionRow(settingsSessionInstance, SettingsOption.RENDER_DISTANCE);
        injectOptionRow(settingsSessionInstance, SettingsOption.TERRAIN_DETAIL);
        injectOptionRow(settingsSessionInstance, SettingsOption.TREE_DETAIL);
        injectOptionRow(settingsSessionInstance, SettingsOption.TREE_MODEL_DISTANCE);
        injectOptionRow(settingsSessionInstance, SettingsOption.TREE_SHARED_LEVEL);
        injectOptionRow(settingsSessionInstance, SettingsOption.CHARACTER_DETAIL);
        injectOptionRow(settingsSessionInstance, SettingsOption.MACRO_TERRAIN);
        settingsMenuBranch.injectNote(settingsSessionInstance, MenuSetting.SETTINGS_NOTE_MACRO_TERRAIN);
        settingsMenuBranch.injectNote(settingsSessionInstance, MenuSetting.SETTINGS_NOTE_WORLD_APPLY);

        populateEffects(settingsSessionInstance);
    }

    void populateMainMenu(SettingsSessionInstance settingsSessionInstance) {

        settingsMenuBranch.injectSectionHeader(settingsSessionInstance, MenuSetting.SETTINGS_SECTION_MENU_WORLD);
        injectOptionRow(settingsSessionInstance, SettingsOption.MENU_CHUNK_STREAMING);
        injectOptionRow(settingsSessionInstance, SettingsOption.MENU_RENDER_DISTANCE);
        injectOptionRow(settingsSessionInstance, SettingsOption.MENU_TREE_DETAIL);
        injectOptionRow(settingsSessionInstance, SettingsOption.MENU_MACRO_TERRAIN);
        settingsMenuBranch.injectNote(settingsSessionInstance, MenuSetting.SETTINGS_NOTE_MENU_WORLD);
        settingsMenuBranch.injectNote(settingsSessionInstance, MenuSetting.SETTINGS_NOTE_WORLD_APPLY);
    }

    private void populateEffects(SettingsSessionInstance settingsSessionInstance) {

        settingsMenuBranch.injectSectionHeader(settingsSessionInstance, MenuSetting.SETTINGS_SECTION_OUTLINES);
        injectOptionRow(settingsSessionInstance, SettingsOption.OUTLINES);
        injectOptionRow(settingsSessionInstance, SettingsOption.OUTLINE_THICKNESS);
        injectSlider(settingsSessionInstance, SettingsSlider.OUTLINE_STRENGTH);

        settingsMenuBranch.injectSectionHeader(settingsSessionInstance, MenuSetting.SETTINGS_SECTION_DEPTH_OF_FIELD);
        injectOptionRow(settingsSessionInstance, SettingsOption.DEPTH_OF_FIELD);
        injectSlider(settingsSessionInstance, SettingsSlider.DEPTH_OF_FIELD_STRENGTH);
        injectSlider(settingsSessionInstance, SettingsSlider.DEPTH_OF_FIELD_BLUR);
        settingsMenuBranch.injectNote(settingsSessionInstance, MenuSetting.SETTINGS_NOTE_AUTO_FOCUS);
        injectOptionRow(settingsSessionInstance, SettingsOption.DEPTH_OF_FIELD_THIRD_PERSON);
        injectSlider(settingsSessionInstance, SettingsSlider.DEPTH_OF_FIELD_THIRD_PERSON_STRENGTH);
        settingsMenuBranch.injectNote(settingsSessionInstance, MenuSetting.SETTINGS_NOTE_THIRD_PERSON_FOCUS);

        settingsMenuBranch.injectSectionHeader(settingsSessionInstance, MenuSetting.SETTINGS_SECTION_IMAGE);
        injectOptionRow(settingsSessionInstance, SettingsOption.ANTI_ALIASING);
        injectOptionRow(settingsSessionInstance, SettingsOption.TEXTURE_QUALITY);
        injectOptionRow(settingsSessionInstance, SettingsOption.TEXTURE_ANISOTROPY);
        injectOptionRow(settingsSessionInstance, SettingsOption.BLOOM);
        injectSlider(settingsSessionInstance, SettingsSlider.BLOOM_INTENSITY);

        settingsMenuBranch.injectSectionHeader(settingsSessionInstance, MenuSetting.SETTINGS_SECTION_COLOR);
        injectSlider(settingsSessionInstance, SettingsSlider.BRIGHTNESS);
        injectSlider(settingsSessionInstance, SettingsSlider.CONTRAST);
        injectSlider(settingsSessionInstance, SettingsSlider.SATURATION);

        settingsMenuBranch.injectSectionHeader(settingsSessionInstance, MenuSetting.SETTINGS_SECTION_LENS);
        injectSlider(settingsSessionInstance, SettingsSlider.VIGNETTE);
        injectSlider(settingsSessionInstance, SettingsSlider.CHROMATIC_ABERRATION);
        injectSlider(settingsSessionInstance, SettingsSlider.FILM_GRAIN);
    }

    void populateMouse(SettingsSessionInstance settingsSessionInstance) {

        settingsMenuBranch.injectSectionHeader(settingsSessionInstance, MenuSetting.SETTINGS_SECTION_MOUSE);
        injectSlider(settingsSessionInstance, SettingsSlider.MOUSE_SENSITIVITY);
    }

    void populateAudio(SettingsSessionInstance settingsSessionInstance) {

        settingsMenuBranch.injectSectionHeader(settingsSessionInstance, MenuSetting.SETTINGS_SECTION_VOLUME);
        injectSlider(settingsSessionInstance, SettingsSlider.MASTER_VOLUME);
        injectSlider(settingsSessionInstance, SettingsSlider.MUSIC_VOLUME);
        injectSlider(settingsSessionInstance, SettingsSlider.EFFECT_VOLUME);
        injectSlider(settingsSessionInstance, SettingsSlider.AMBIENT_VOLUME);
        injectSlider(settingsSessionInstance, SettingsSlider.INTERFACE_VOLUME);
        injectSlider(settingsSessionInstance, SettingsSlider.VOICE_VOLUME);
    }

    void populateGameplay(SettingsSessionInstance settingsSessionInstance) {

        settingsMenuBranch.injectSectionHeader(settingsSessionInstance, MenuSetting.SETTINGS_SECTION_CAMERA);
        injectOptionRow(settingsSessionInstance, SettingsOption.CAMERA_SHAKE);
        injectSlider(settingsSessionInstance, SettingsSlider.CAMERA_SHAKE_INTENSITY);
        injectOptionRow(settingsSessionInstance, SettingsOption.HEAD_BOB);
        settingsMenuBranch.injectNote(settingsSessionInstance, MenuSetting.SETTINGS_NOTE_HEAD_BOB);
    }

    // Options \\

    private void injectOptionRow(SettingsSessionInstance settingsSessionInstance, SettingsOption option) {
        menuManager.inject(
                settingsSessionInstance.getSettingsMenu(), MenuSetting.ENTRY_SETTINGS_OPTIONS,
                MenuSetting.MENU_SETTINGS_OPTION_ROW,
                row -> {
                    row.findChildById(MenuSetting.ELEMENT_SETTINGS_ROW_LABEL).setFontText(option.getLabel());
                    row.findChildById(MenuSetting.ELEMENT_SETTINGS_ROW_VALUE)
                            .setFontText(SettingsValueUtility.formatOption(settings, option));
                    row.findChildById(MenuSetting.ELEMENT_SETTINGS_ROW_PREVIOUS).setActionArgOverride(option.name());
                    row.findChildById(MenuSetting.ELEMENT_SETTINGS_ROW_NEXT).setActionArgOverride(option.name());
                });
    }

    public void previousOption(String optionName, WindowInstance windowInstance) {
        stepOption(windowInstance, SettingsOption.valueOf(optionName), -1);
    }

    public void nextOption(String optionName, WindowInstance windowInstance) {
        stepOption(windowInstance, SettingsOption.valueOf(optionName), 1);
    }

    private void stepOption(WindowInstance windowInstance, SettingsOption option, int step) {

        SettingsSessionInstance settingsSessionInstance = settingsMenuBranch.getSession(windowInstance);

        if (settingsSessionInstance == null)
            return;

        SettingsValueUtility.stepOption(settingsSystem, settings, option, step);

        if (option.isWorldSetting())
            settingsSessionInstance.markRenderSettingsChanged();

        settingsMenuBranch.refreshOptions(settingsSessionInstance);
    }

    // Sliders \\

    private void injectSlider(SettingsSessionInstance settingsSessionInstance, SettingsSlider slider) {
        menuManager.inject(
                settingsSessionInstance.getSettingsMenu(), MenuSetting.ENTRY_SETTINGS_OPTIONS,
                MenuSetting.MENU_SETTINGS_SLIDER_ROW,
                row -> {
                    ElementInstance trackElementInstance =
                            row.findChildById(MenuSetting.ELEMENT_SETTINGS_SLIDER_TRACK);

                    trackElementInstance.setOnDragArgOverride(slider.name());
                    trackElementInstance.findChildById(
                            MenuSetting.ELEMENT_SETTINGS_SLIDER_LABEL).setFontText(slider.getLabel());
                    refreshSlider(trackElementInstance, slider);
                });
    }

    public void dragSlider(String sliderName, WindowInstance windowInstance, ElementInstance trackElementInstance) {

        if (settingsMenuBranch.getSession(windowInstance) == null)
            return;

        SettingsSlider slider = SettingsSlider.valueOf(sliderName);
        float fraction = (
                inputManager.getHoverMouseX(windowInstance)
                        - trackElementInstance.getComputedLeft()) / trackElementInstance.getComputedW();

        SettingsValueUtility.setSliderFraction(settingsSystem, settings, slider, fraction);
        refreshSlider(trackElementInstance, slider);
    }

    private void refreshSlider(ElementInstance trackElementInstance, SettingsSlider slider) {

        float fraction = SettingsValueUtility.getSliderFraction(settings, slider);

        trackElementInstance.findChildById(
                MenuSetting.ELEMENT_SETTINGS_SLIDER_KNOB).setPositionOverride(new DimensionVector2Struct(
                        DimensionValueStruct.ofPercent(fraction * MenuSetting.SETTINGS_SLIDER_PERCENT_SCALE),
                        DimensionValueStruct.ofAbsolute(0f)));
        trackElementInstance.findChildById(MenuSetting.ELEMENT_SETTINGS_SLIDER_VALUE)
                .setFontText(SettingsValueUtility.formatSlider(settings, slider));
    }
}
