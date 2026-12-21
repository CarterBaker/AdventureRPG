package application.bootstrap.menupipeline.menueventsmanager.menus.settings;

import application.bootstrap.menupipeline.MenuSetting;

public enum SettingsTab {

    /*
     * The sections of the settings menu, in the order their tabs are listed.
     * Each tab is one page of the scrolling option list; a tab with
     * placeholder text is a section still to come and shows that text.
     */

    DISPLAY(MenuSetting.SETTINGS_TAB_DISPLAY, null),
    GRAPHICS(MenuSetting.SETTINGS_TAB_GRAPHICS, null),
    MAIN_MENU(MenuSetting.SETTINGS_TAB_MAIN_MENU, null),
    CONTROLS(MenuSetting.SETTINGS_TAB_CONTROLS, null),
    AUDIO(MenuSetting.SETTINGS_TAB_AUDIO, null),
    GAMEPLAY(MenuSetting.SETTINGS_TAB_GAMEPLAY, null),
    TALK(MenuSetting.SETTINGS_TAB_TALK, null),
    ACCESSIBILITY(MenuSetting.SETTINGS_TAB_ACCESSIBILITY, MenuSetting.SETTINGS_PLACEHOLDER_ACCESSIBILITY);

    // Values
    public static final SettingsTab[] VALUES = values();

    // Internal
    private final String title;
    private final String placeholderText;

    // Constructor \\

    SettingsTab(String title, String placeholderText) {

        this.title = title;
        this.placeholderText = placeholderText;
    }

    // Accessible \\

    public String getTitle() {
        return title;
    }

    public String getPlaceholderText() {
        return placeholderText;
    }
}
