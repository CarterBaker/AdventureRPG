package application.bootstrap.menupipeline.menueventsmanager.menus.settings;

import application.bootstrap.menupipeline.MenuSetting;

public enum SettingsOption {

    /*
     * The settings the menu shows as stepper rows. A toggle flips on either
     * arrow; a stepped value moves one step per arrow within its range. Each
     * option's name rides as its arrows' click argument, so the one step
     * handler knows which setting the row controls. A world setting reshapes
     * how the world streams, so its menu applies it once when it closes.
     */

    FULLSCREEN(MenuSetting.SETTINGS_OPTION_FULLSCREEN, false),
    VSYNC(MenuSetting.SETTINGS_OPTION_VSYNC, false),
    FIELD_OF_VIEW(MenuSetting.SETTINGS_OPTION_FIELD_OF_VIEW, false),
    RENDER_DISTANCE(MenuSetting.SETTINGS_OPTION_RENDER_DISTANCE, true),
    TERRAIN_DETAIL(MenuSetting.SETTINGS_OPTION_TERRAIN_DETAIL, true),
    TREE_DETAIL(MenuSetting.SETTINGS_OPTION_TREE_DETAIL, false),
    TREE_MODEL_DISTANCE(MenuSetting.SETTINGS_OPTION_TREE_MODEL_DISTANCE, false),
    TREE_SHARED_LEVEL(MenuSetting.SETTINGS_OPTION_TREE_SHARED_LEVEL, false),
    CHARACTER_DETAIL(MenuSetting.SETTINGS_OPTION_CHARACTER_DETAIL, false),
    MACRO_TERRAIN(MenuSetting.SETTINGS_OPTION_MACRO_TERRAIN, true),
    MENU_CHUNK_STREAMING(MenuSetting.SETTINGS_OPTION_CHUNK_STREAMING, true),
    MENU_RENDER_DISTANCE(MenuSetting.SETTINGS_OPTION_RENDER_DISTANCE, true),
    MENU_TREE_DETAIL(MenuSetting.SETTINGS_OPTION_TREE_DETAIL, false),
    MENU_MACRO_TERRAIN(MenuSetting.SETTINGS_OPTION_MACRO_TERRAIN, true),
    OUTLINES(MenuSetting.SETTINGS_OPTION_OUTLINES, false),
    OUTLINE_THICKNESS(MenuSetting.SETTINGS_OPTION_OUTLINE_THICKNESS, false),
    DEPTH_OF_FIELD(MenuSetting.SETTINGS_OPTION_DEPTH_OF_FIELD, false),
    DEPTH_OF_FIELD_THIRD_PERSON(MenuSetting.SETTINGS_OPTION_DEPTH_OF_FIELD_THIRD_PERSON, false),
    ANTI_ALIASING(MenuSetting.SETTINGS_OPTION_ANTI_ALIASING, false),
    TEXTURE_QUALITY(MenuSetting.SETTINGS_OPTION_TEXTURE_QUALITY, false),
    TEXTURE_ANISOTROPY(MenuSetting.SETTINGS_OPTION_TEXTURE_ANISOTROPY, false),
    BLOOM(MenuSetting.SETTINGS_OPTION_BLOOM, false),
    CAMERA_SHAKE(MenuSetting.SETTINGS_OPTION_CAMERA_SHAKE, false),
    HEAD_BOB(MenuSetting.SETTINGS_OPTION_HEAD_BOB, false),
    MIN_TEXT_SIZE(MenuSetting.SETTINGS_OPTION_MIN_TEXT_SIZE, false);

    // Internal
    private final String label;
    private final boolean worldSetting;

    // Constructor \\

    SettingsOption(String label, boolean worldSetting) {

        this.label = label;
        this.worldSetting = worldSetting;
    }

    // Accessible \\

    public String getLabel() {
        return label;
    }

    public boolean isWorldSetting() {
        return worldSetting;
    }
}
