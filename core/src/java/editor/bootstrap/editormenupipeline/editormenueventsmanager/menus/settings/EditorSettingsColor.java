package editor.bootstrap.editormenupipeline.editormenueventsmanager.menus.settings;

import application.bootstrap.menupipeline.element.ThemeColor;
import editor.bootstrap.editormenupipeline.EditorMenuSetting;
import engine.settings.Settings;

public enum EditorSettingsColor {

    /*
     * The editor's color scheme as the Colors page lists it: every theme
     * slot the editor's menus shade from, in the order listed and grouped
     * under its section, the frame every editor window draws in place of the
     * OS one included, with the tint of the active and the hovered tab. A
     * slot's color lives in Settings, so an edit shows on every open menu
     * from the next frame.
     */

    BACKGROUND(EditorMenuSetting.SETTINGS_SECTION_SURFACES, EditorMenuSetting.SETTINGS_COLOR_BACKGROUND,
            ThemeColor.BACKGROUND),
    PANEL(EditorMenuSetting.SETTINGS_SECTION_SURFACES, EditorMenuSetting.SETTINGS_COLOR_PANEL,
            ThemeColor.PANEL),
    HEADER(EditorMenuSetting.SETTINGS_SECTION_SURFACES, EditorMenuSetting.SETTINGS_COLOR_HEADER,
            ThemeColor.HEADER),
    OUTLINE(EditorMenuSetting.SETTINGS_SECTION_SURFACES, EditorMenuSetting.SETTINGS_COLOR_OUTLINE,
            ThemeColor.OUTLINE),
    SHADOW(EditorMenuSetting.SETTINGS_SECTION_SURFACES, EditorMenuSetting.SETTINGS_COLOR_SHADOW,
            ThemeColor.SHADOW),
    CONTROL(EditorMenuSetting.SETTINGS_SECTION_CONTROLS, EditorMenuSetting.SETTINGS_COLOR_CONTROL,
            ThemeColor.CONTROL),
    CONTROL_HOVER(EditorMenuSetting.SETTINGS_SECTION_CONTROLS, EditorMenuSetting.SETTINGS_COLOR_CONTROL_HOVER,
            ThemeColor.CONTROL_HOVER),
    ACCENT(EditorMenuSetting.SETTINGS_SECTION_CONTROLS, EditorMenuSetting.SETTINGS_COLOR_ACCENT,
            ThemeColor.ACCENT),
    ACCENT_HOVER(EditorMenuSetting.SETTINGS_SECTION_CONTROLS, EditorMenuSetting.SETTINGS_COLOR_ACCENT_HOVER,
            ThemeColor.ACCENT_HOVER),
    DANGER(EditorMenuSetting.SETTINGS_SECTION_CONTROLS, EditorMenuSetting.SETTINGS_COLOR_DANGER,
            ThemeColor.DANGER),
    TEXT(EditorMenuSetting.SETTINGS_SECTION_TEXT, EditorMenuSetting.SETTINGS_COLOR_TEXT,
            ThemeColor.TEXT),
    TEXT_MUTED(EditorMenuSetting.SETTINGS_SECTION_TEXT, EditorMenuSetting.SETTINGS_COLOR_TEXT_MUTED,
            ThemeColor.TEXT_MUTED),
    TEXT_ON_ACCENT(EditorMenuSetting.SETTINGS_SECTION_TEXT, EditorMenuSetting.SETTINGS_COLOR_TEXT_ON_ACCENT,
            ThemeColor.TEXT_ON_ACCENT),
    FRAME(EditorMenuSetting.SETTINGS_SECTION_FRAME, EditorMenuSetting.SETTINGS_COLOR_FRAME,
            ThemeColor.FRAME),
    FRAME_OUTLINE(EditorMenuSetting.SETTINGS_SECTION_FRAME, EditorMenuSetting.SETTINGS_COLOR_FRAME_OUTLINE,
            ThemeColor.FRAME_OUTLINE),
    WINDOW_ACTIVE(EditorMenuSetting.SETTINGS_SECTION_FRAME, EditorMenuSetting.SETTINGS_COLOR_WINDOW_ACTIVE,
            ThemeColor.WINDOW_ACTIVE),
    WINDOW_HOVER(EditorMenuSetting.SETTINGS_SECTION_FRAME, EditorMenuSetting.SETTINGS_COLOR_WINDOW_HOVER,
            ThemeColor.WINDOW_HOVER);

    // Values
    public static final EditorSettingsColor[] VALUES = values();

    // Internal
    private final String section;
    private final String label;
    private final ThemeColor themeColor;

    // Constructor \\

    EditorSettingsColor(String section, String label, ThemeColor themeColor) {

        this.section = section;
        this.label = label;
        this.themeColor = themeColor;
    }

    // Accessible \\

    public String getSection() {
        return section;
    }

    public String getLabel() {
        return label;
    }

    public ThemeColor getThemeColor() {
        return themeColor;
    }

    public float[] resolve(Settings settings) {
        return themeColor.resolve(settings);
    }
}
