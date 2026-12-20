package application.bootstrap.menupipeline.element;

import application.bootstrap.menupipeline.MenuSetting;

public enum StackDirection {

    /*
     * Controls how child elements are laid out inside a container. NONE uses anchor/pivot positioning. VERTICAL and
     * HORIZONTAL stack children sequentially along the given axis.
     */

    NONE,
    VERTICAL,
    HORIZONTAL;

    // Accessible \\

    public static StackDirection fromString(String s) {
        return switch (s.toLowerCase()) {
            case MenuSetting.STACK_DIRECTION_KEY_VERTICAL -> VERTICAL;
            case MenuSetting.STACK_DIRECTION_KEY_HORIZONTAL -> HORIZONTAL;
            default -> NONE;
        };
    }
}