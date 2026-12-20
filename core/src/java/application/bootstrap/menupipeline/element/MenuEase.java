package application.bootstrap.menupipeline.element;

import application.bootstrap.menupipeline.MenuSetting;
import engine.util.mathematics.curves.CurveUtility;

public enum MenuEase {

    /*
     * Easing curve applied to the segment leading into a menu animation keyframe. Maps linear segment progress in [0,
     * 1] to eased progress. BACK_OUT overshoots past the target before settling, for cartoony pops.
     */

    LINEAR,
    IN,
    OUT,
    IN_OUT,
    BACK_OUT;

    // Accessible \\

    public static MenuEase fromString(String s) {
        return switch (s.toLowerCase()) {
            case MenuSetting.MENU_EASE_KEY_LINEAR -> LINEAR;
            case MenuSetting.MENU_EASE_KEY_IN -> IN;
            case MenuSetting.MENU_EASE_KEY_OUT -> OUT;
            case MenuSetting.MENU_EASE_KEY_IN_OUT -> IN_OUT;
            case MenuSetting.MENU_EASE_KEY_BACK_OUT -> BACK_OUT;
            default -> null;
        };
    }

    public float apply(float t) {
        return switch (this) {
            case LINEAR -> t;
            case IN -> t * t;
            case OUT -> 1f - (1f - t) * (1f - t);
            case IN_OUT -> CurveUtility.smoothstep(t);
            case BACK_OUT -> {
                float c = MenuSetting.MENU_EASE_BACK_OVERSHOOT;
                float u = t - 1f;

                yield 1f + (c + 1f) * u * u * u + c * u * u;
            }
        };
    }
}
