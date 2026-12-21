package editor.bootstrap.editormenupipeline.editormenueventsmanager.menus.settings;

import editor.bootstrap.editormenupipeline.EditorMenuSetting;

public enum EditorSettingsTab {

    /*
     * The pages of the editor's settings dialog, in the order their tabs are
     * listed, each under the group it belongs to. The editor's own pages set
     * its window, its shortcuts and its colors; the Preview pages set what
     * every Preview tab runs with, exactly as the game's own settings menu
     * would.
     */

    GENERAL(EditorMenuSetting.SETTINGS_GROUP_EDITOR, EditorMenuSetting.SETTINGS_TAB_GENERAL),
    SHORTCUTS(EditorMenuSetting.SETTINGS_GROUP_EDITOR, EditorMenuSetting.SETTINGS_TAB_SHORTCUTS),
    COLORS(EditorMenuSetting.SETTINGS_GROUP_EDITOR, EditorMenuSetting.SETTINGS_TAB_COLORS),
    GRAPHICS(EditorMenuSetting.SETTINGS_GROUP_PREVIEW, EditorMenuSetting.SETTINGS_TAB_GRAPHICS),
    EFFECTS(EditorMenuSetting.SETTINGS_GROUP_PREVIEW, EditorMenuSetting.SETTINGS_TAB_EFFECTS),
    GAMEPLAY(EditorMenuSetting.SETTINGS_GROUP_PREVIEW, EditorMenuSetting.SETTINGS_TAB_GAMEPLAY),
    CONTROLS(EditorMenuSetting.SETTINGS_GROUP_PREVIEW, EditorMenuSetting.SETTINGS_TAB_CONTROLS);

    // Values
    public static final EditorSettingsTab[] VALUES = values();

    // Internal
    private final String group;
    private final String title;

    // Constructor \\

    EditorSettingsTab(String group, String title) {

        this.group = group;
        this.title = title;
    }

    // Accessible \\

    public String getGroup() {
        return group;
    }

    public String getTitle() {
        return title;
    }
}
