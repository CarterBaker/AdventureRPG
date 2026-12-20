package application.bootstrap.menupipeline.element;

import application.bootstrap.menupipeline.MenuSetting;

public enum TextAlign {

    /*
     * Horizontal alignment hint for label text within its element bounds.
     */

    LEFT, CENTER, RIGHT;

    // Accessible \\

    public static TextAlign fromString(String s) {
        return switch (s.toLowerCase()) {
            case MenuSetting.TEXT_ALIGN_KEY_LEFT -> LEFT;
            case MenuSetting.TEXT_ALIGN_KEY_RIGHT -> RIGHT;
            default -> CENTER;
        };
    }
}