package editor.bootstrap.transitionpipeline;

public class TransitionSetting {

    /*
     * Every constant the transition pipeline owns: transition files, kinds, directions and easing.
     */

    // Transition Manager
    public static final String TRANSITION_DEFAULT = "Crossfade";
    public static final String TRANSITION_MESSAGE_REFUSED = "Transition not applied: ";

    // Transition Loader
    public static final String TRANSITION_PATH = "transitions";

    // Transition Builder
    public static final float TRANSITION_DEFAULT_SOFTNESS = 0.05f;
    public static final float TRANSITION_DEFAULT_SECONDS = 1f;
    public static final float TRANSITION_MIN_SECONDS = 0.05f;
    public static final float TRANSITION_MAX_SECONDS = 10f;
    public static final String TRANSITION_KEY_DISPLAY_NAME = "display_name";
    public static final String TRANSITION_KEY_KIND = "kind";
    public static final String TRANSITION_KEY_DIRECTION = "direction";
    public static final String TRANSITION_KEY_SOFTNESS = "softness";
    public static final String TRANSITION_KEY_EASING = "easing";
    public static final String TRANSITION_KEY_SECONDS = "seconds";
    public static final String TRANSITION_KEY_COLOR = "color";

    // Transition Direction
    public static final String TRANSITION_DIRECTION_LEFT = "Left";
    public static final String TRANSITION_DIRECTION_RIGHT = "Right";
    public static final String TRANSITION_DIRECTION_UP = "Up";
    public static final String TRANSITION_DIRECTION_DOWN = "Down";

    // Transition Easing
    public static final String TRANSITION_EASING_LINEAR = "Even";
    public static final String TRANSITION_EASING_EASE_IN = "Slow start";
    public static final String TRANSITION_EASING_EASE_OUT = "Slow finish";
    public static final String TRANSITION_EASING_EASE_IN_OUT = "Slow start and finish";

    // Transition Kind
    public static final String TRANSITION_KIND_DISSOLVE = "Dissolve";
    public static final String TRANSITION_KIND_DIP = "Dip through colour";
    public static final String TRANSITION_KIND_WIPE = "Wipe";
    public static final String TRANSITION_KIND_PUSH = "Push";
    public static final String TRANSITION_KIND_IRIS = "Iris";
}
