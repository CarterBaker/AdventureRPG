package editor.bootstrap.transitionpipeline;

public class TransitionSetting {

    /*
     * Every constant the transition pipeline owns: transition files, kinds, directions and easing, then the Transitions
     * tab's panel system.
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

    // Transitions Panel System
    public static final String TRANSITIONS_MENU = "editor/Transitions/Transitions";
    public static final String TRANSITIONS_TEMPLATE_HEADER_ROW = "editor/Transitions/transitions_header_row";
    public static final String TRANSITIONS_TEMPLATE_TEXT_ROW = "editor/Transitions/transitions_text_row";
    public static final String TRANSITIONS_TEMPLATE_DETAIL_ROW = "editor/Transitions/transitions_detail_row";
    public static final String TRANSITIONS_TEMPLATE_TRANSITION_ROW = "editor/Transitions/transitions_transition_row";
    public static final String TRANSITIONS_TEMPLATE_TRANSITION_ROW_SELECTED =
            "editor/Transitions/transitions_transition_row_selected";
    public static final String TRANSITIONS_ELEMENT_ROW_LABEL = "transitions_row_label";
    public static final String TRANSITIONS_ELEMENT_ROW_VALUE = "transitions_row_value";
    public static final int TRANSITIONS_ENTRY_STATUS = 0;
    public static final int TRANSITIONS_ENTRY_TRANSITIONS = 1;
    public static final int TRANSITIONS_ENTRY_DETAILS = 2;
    public static final int TRANSITIONS_ENTRY_LIST_TITLE = 3;
    public static final String TRANSITIONS_TEXT_NO_TRANSITIONS = "No transitions yet: make one in the Hierarchy";
    public static final String TRANSITIONS_TEXT_KIND = "Kind";
    public static final String TRANSITIONS_TEXT_DIRECTION = "Direction";
    public static final String TRANSITIONS_TEXT_COLOR = "Colour";
    public static final String TRANSITIONS_TEXT_SOFTNESS = "Edge softness";
    public static final String TRANSITIONS_TEXT_EASING = "Pace";
    public static final String TRANSITIONS_TEXT_LENGTH = "First laid for";
    public static final String TRANSITIONS_TEXT_NAME = "Name";
    public static final String TRANSITIONS_TEXT_DRAG_HINT =
            "Drag a transition onto a clip's start or end in a Recorder tab";
    public static final String TRANSITIONS_TEXT_CUT_HINT =
            "Let go on the end of a clip another follows to blend the two";
    public static final String TRANSITIONS_TEXT_EDGE_HINT = "Alone on a clip's edge it fades from or to its colour";
    public static final String TRANSITIONS_TEXT_LENGTH_HINT =
            "Drag a laid transition on the clip to make it run longer or shorter";
    public static final String TRANSITIONS_TEXT_EDIT_HINT = "Edit transitions in the Hierarchy and Info Panel";
    public static final String TRANSITIONS_FORMAT_LIST_TITLE = "Transitions (%d)";
    public static final String TRANSITIONS_FORMAT_SECONDS = "%.2fs";
    public static final String TRANSITIONS_FORMAT_COLOR = "%.2f  %.2f  %.2f";
    public static final String TRANSITIONS_FORMAT_DECIMAL = "%.2f";
}
