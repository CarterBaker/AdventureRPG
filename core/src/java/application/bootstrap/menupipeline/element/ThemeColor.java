package application.bootstrap.menupipeline.element;

import application.bootstrap.menupipeline.MenuSetting;
import engine.settings.Settings;

public enum ThemeColor {

    /*
     * Named interface color slots. A menu element that names a slot instead of a literal color is shaded from the
     * matching user Settings value each frame, so a palette change applies to every open menu immediately.
     */

    BACKGROUND,
    PANEL,
    HEADER,
    CONTROL,
    CONTROL_HOVER,
    ACCENT,
    ACCENT_HOVER,
    OUTLINE,
    SHADOW,
    TEXT,
    TEXT_MUTED,
    TEXT_ON_ACCENT,
    DANGER,
    FRAME,
    FRAME_OUTLINE,
    WINDOW_ACTIVE,
    WINDOW_HOVER;

    // Accessible \\

    public static ThemeColor fromString(String s) {
        return switch (s.toLowerCase()) {
            case MenuSetting.THEME_COLOR_KEY_BACKGROUND -> BACKGROUND;
            case MenuSetting.THEME_COLOR_KEY_PANEL -> PANEL;
            case MenuSetting.THEME_COLOR_KEY_HEADER -> HEADER;
            case MenuSetting.THEME_COLOR_KEY_CONTROL -> CONTROL;
            case MenuSetting.THEME_COLOR_KEY_CONTROL_HOVER -> CONTROL_HOVER;
            case MenuSetting.THEME_COLOR_KEY_ACCENT -> ACCENT;
            case MenuSetting.THEME_COLOR_KEY_ACCENT_HOVER -> ACCENT_HOVER;
            case MenuSetting.THEME_COLOR_KEY_OUTLINE -> OUTLINE;
            case MenuSetting.THEME_COLOR_KEY_SHADOW -> SHADOW;
            case MenuSetting.THEME_COLOR_KEY_TEXT -> TEXT;
            case MenuSetting.THEME_COLOR_KEY_TEXT_MUTED -> TEXT_MUTED;
            case MenuSetting.THEME_COLOR_KEY_TEXT_ON_ACCENT -> TEXT_ON_ACCENT;
            case MenuSetting.THEME_COLOR_KEY_DANGER -> DANGER;
            case MenuSetting.THEME_COLOR_KEY_FRAME -> FRAME;
            case MenuSetting.THEME_COLOR_KEY_FRAME_OUTLINE -> FRAME_OUTLINE;
            case MenuSetting.THEME_COLOR_KEY_WINDOW_ACTIVE -> WINDOW_ACTIVE;
            case MenuSetting.THEME_COLOR_KEY_WINDOW_HOVER -> WINDOW_HOVER;
            default -> null;
        };
    }

    public float[] resolve(Settings settings) {
        return switch (this) {
            case BACKGROUND -> settings.uiColorBackground;
            case PANEL -> settings.uiColorPanel;
            case HEADER -> settings.uiColorHeader;
            case CONTROL -> settings.uiColorControl;
            case CONTROL_HOVER -> settings.uiColorControlHover;
            case ACCENT -> settings.uiColorAccent;
            case ACCENT_HOVER -> settings.uiColorAccentHover;
            case OUTLINE -> settings.uiColorOutline;
            case SHADOW -> settings.uiColorShadow;
            case TEXT -> settings.uiColorText;
            case TEXT_MUTED -> settings.uiColorTextMuted;
            case TEXT_ON_ACCENT -> settings.uiColorTextOnAccent;
            case DANGER -> settings.uiColorDanger;
            case FRAME -> settings.uiColorFrame;
            case FRAME_OUTLINE -> settings.uiColorFrameOutline;
            case WINDOW_ACTIVE -> settings.uiColorWindowActive;
            case WINDOW_HOVER -> settings.uiColorWindowHover;
        };
    }
}
