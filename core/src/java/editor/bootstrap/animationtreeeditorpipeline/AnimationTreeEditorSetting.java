package editor.bootstrap.animationtreeeditorpipeline;

import editor.bootstrap.charactereditorpipeline.charactereditor.CharacterViewTemplateStruct;
import editor.bootstrap.filemenupipeline.filemenu.FileMenuTableStruct;
import editor.bootstrap.filemenupipeline.util.FileMenuAction;

public class AnimationTreeEditorSetting {

    /*
     * Every constant the animation tree editor pipeline owns, the window it runs in included:
     * its manager and branches first, then its runtime context.
     */

    // Animation Tree Editor Manager
    public static final String ANIMATION_TREE_EDITOR_FIELD_RIG = "rig";
    public static final String ANIMATION_TREE_EDITOR_FIELD_NAME = "name";
    public static final String ANIMATION_TREE_EDITOR_BASE_LAYER = "base";
    public static final String ANIMATION_TREE_EDITOR_FIELD_NODES = "nodes";
    public static final String ANIMATION_TREE_EDITOR_FIELD_LAYERS = "layers";
    public static final String ANIMATION_TREE_EDITOR_MESSAGE_CREATED = "Created ";
    public static final String ANIMATION_TREE_EDITOR_MESSAGE_SAVED = "Saved ";
    public static final String ANIMATION_TREE_EDITOR_MESSAGE_REVERTED = "Reverted ";
    public static final String ANIMATION_TREE_EDITOR_MESSAGE_DELETED = "Deleted ";
    public static final String ANIMATION_TREE_EDITOR_MESSAGE_NO_ACTION = "No layer plays the action ";
    public static final String ANIMATION_TREE_EDITOR_KEY_ENTITY = "entity";
    public static final String ANIMATION_TREE_EDITOR_STATUS_NO_TREE = "No tree open."
            + " Pick an animation tree in the Hierarchy or press New.";
    public static final String ANIMATION_TREE_EDITOR_STATUS_NO_RIG = "This tree names no rig the engine knows";
    public static final String ANIMATION_TREE_EDITOR_STATUS_NO_CHARACTER = "No character is built on this tree's rig";

    // Animation Tree Edit Branch
    public static final String ANIMATION_TREE_EDITOR_FIELD_MODE = "mode";
    public static final String ANIMATION_TREE_EDITOR_FIELD_DEFAULT = "default";
    public static final String ANIMATION_TREE_EDITOR_FIELD_CLIP = "clip";
    public static final String ANIMATION_TREE_EDITOR_FIELD_PARAMETER = "parameter";
    public static final String ANIMATION_TREE_EDITOR_FIELD_CLIPS = "clips";
    public static final String ANIMATION_TREE_EDITOR_FIELD_RATE_SCALE = "rate_scale";
    public static final String ANIMATION_TREE_EDITOR_FIELD_VALUE = "value";
    public static final String ANIMATION_TREE_EDITOR_FIELD_MASK = "mask";
    public static final float ANIMATION_TREE_EDITOR_WEIGHT_FULL = 1f;
    public static final String ANIMATION_TREE_EDITOR_FIELD_FROM = "from";
    public static final String ANIMATION_TREE_EDITOR_FIELD_TO = "to";
    public static final String ANIMATION_TREE_EDITOR_FIELD_BLEND = "blend";
    public static final String ANIMATION_TREE_EDITOR_FIELD_TRANSITIONS = "transitions";
    public static final String ANIMATION_TREE_EDITOR_FIELD_STATES = "states";
    public static final String ANIMATION_TREE_EDITOR_FIELD_ACTIONS = "actions";

    // Animation Tree Property Branch
    public static final String ANIMATION_TREE_EDITOR_KEY_LAYER = "layer";
    public static final String ANIMATION_TREE_EDITOR_KEY_LAYER_NODE = "layer_node";
    public static final String ANIMATION_TREE_EDITOR_KEY_NODE = "node";
    public static final String ANIMATION_TREE_EDITOR_KEY_PARAMETER = "parameter";
    public static final String ANIMATION_TREE_EDITOR_KEY_LAYER_WEIGHT = "layer_weight";
    public static final String ANIMATION_TREE_EDITOR_KEY_LAYER_BLEND = "layer_blend";
    public static final String ANIMATION_TREE_EDITOR_KEY_NODE_RATE = "node_rate";
    public static final String ANIMATION_TREE_EDITOR_KEY_NODE_BLEND = "node_blend";
    public static final String ANIMATION_TREE_EDITOR_KEY_NODE_DELAY = "node_delay";
    public static final String ANIMATION_TREE_EDITOR_KEY_SPACE_VALUE = "space_value";
    public static final String ANIMATION_TREE_EDITOR_KEY_MASK = "mask";
    public static final String ANIMATION_TREE_EDITOR_KEY_TRANSITION_BLEND = "transition_blend";
    public static final String ANIMATION_TREE_EDITOR_FIELD_WEIGHT = "weight";
    public static final String ANIMATION_TREE_EDITOR_FIELD_RATE = "rate";
    public static final float ANIMATION_TREE_EDITOR_RATE_MIN = 0.05f;
    public static final String ANIMATION_TREE_EDITOR_FIELD_DELAY = "delay";
    public static final float ANIMATION_TREE_EDITOR_LOOK_PITCH_LIMIT = 90f;
    public static final float ANIMATION_TREE_EDITOR_LOOK_YAW_LIMIT = 180f;
    public static final float[] ANIMATION_TREE_EDITOR_PARAMETER_STEPS = { 0.5f, 0.5f, 30f, 10f, 15f, 0.5f, 0.5f };
    public static final float ANIMATION_TREE_EDITOR_WEIGHT_STEP = 0.05f;
    public static final float ANIMATION_TREE_EDITOR_RATE_STEP = 0.05f;
    public static final float ANIMATION_TREE_EDITOR_BLEND_STEP = 0.02f;
    public static final String ANIMATION_TREE_EDITOR_KEY_CHARACTER = "character";
    public static final String ANIMATION_TREE_EDITOR_KEY_SIMULATED_STATE = "simulated_state";
    public static final String ANIMATION_TREE_EDITOR_KEY_SIMULATED_ACTION = "simulated_action";
    public static final String ANIMATION_TREE_EDITOR_KEY_LAYER_MODE = "layer_mode";
    public static final String ANIMATION_TREE_EDITOR_KEY_LAYER_DEFAULT = "layer_default";
    public static final String ANIMATION_TREE_EDITOR_KEY_NODE_KIND = "node_kind";
    public static final String ANIMATION_TREE_EDITOR_KEY_NODE_CLIP = "node_clip";
    public static final String ANIMATION_TREE_EDITOR_KEY_NODE_PARAMETER = "node_parameter";
    public static final String ANIMATION_TREE_EDITOR_KEY_NODE_RATE_SCALE = "node_rate_scale";
    public static final String ANIMATION_TREE_EDITOR_KEY_SPACE_CLIP = "space_clip";
    public static final String ANIMATION_TREE_EDITOR_KEY_STATE = "state";
    public static final String ANIMATION_TREE_EDITOR_KEY_ACTION = "action";
    public static final String ANIMATION_TREE_EDITOR_KEY_TRANSITION_FROM = "transition_from";
    public static final String ANIMATION_TREE_EDITOR_KEY_TRANSITION_TO = "transition_to";
    public static final String ANIMATION_TREE_EDITOR_KIND_BLEND_SPACE = "Blend Space";
    public static final String ANIMATION_TREE_EDITOR_KIND_SINGLE = "Single Clip";
    public static final String ANIMATION_TREE_EDITOR_KEY_PLAY_ACTION = "play_action";
    public static final String ANIMATION_TREE_EDITOR_KEY_REMOVE_LAYER = "remove_layer";
    public static final String ANIMATION_TREE_EDITOR_KEY_LAYER_UP = "layer_up";
    public static final String ANIMATION_TREE_EDITOR_KEY_LAYER_DOWN = "layer_down";
    public static final String ANIMATION_TREE_EDITOR_KEY_REMOVE_NODE = "remove_node";
    public static final String ANIMATION_TREE_EDITOR_KEY_ADD_SPACE_CLIP = "add_space_clip";
    public static final String ANIMATION_TREE_EDITOR_KEY_REMOVE_SPACE_CLIP = "remove_space_clip";
    public static final String ANIMATION_TREE_EDITOR_KEY_CLEAR_MASK = "clear_mask";
    public static final String ANIMATION_TREE_EDITOR_KEY_ADD_TRANSITION = "add_transition";
    public static final String ANIMATION_TREE_EDITOR_KEY_REMOVE_TRANSITION = "remove_transition";
    public static final String ANIMATION_TREE_EDITOR_MESSAGE_LAST_LAYER = "A tree needs at least its base layer";
    public static final int ANIMATION_TREE_TRANSITION_MIN_NODES = 2;

    // Animation Tree Row Branch
    public static final String ANIMATION_TREE_EDITOR_HEADER_ENTITIES = "Entities";
    public static final String ANIMATION_TREE_EDITOR_HEADER_SIMULATE = "Simulate";
    public static final String ANIMATION_TREE_EDITOR_LABEL_STATE = "State";
    public static final String ANIMATION_TREE_EDITOR_LABEL_ACTION = "Action";
    public static final String ANIMATION_TREE_EDITOR_LABEL_PLAY_ACTION = "Play Action";
    public static final String ANIMATION_EDITOR_KEY_COUNT_OPEN = "  (";
    public static final String ANIMATION_EDITOR_KEY_COUNT_CLOSE = ")";
    public static final String ANIMATION_TREE_EDITOR_LABEL_BASE = "base";
    public static final String ANIMATION_TREE_EDITOR_LABEL_OVERRIDE = "override";
    public static final String ANIMATION_TREE_EDITOR_KEY_ADD_LAYER = "add_layer";
    public static final String ANIMATION_TREE_EDITOR_LABEL_ADD_LAYER = "Add Layer";
    public static final String ANIMATION_TREE_EDITOR_KEY_RENAME_LAYER = "rename_layer";
    public static final String ANIMATION_TREE_EDITOR_LABEL_RENAME_LAYER = "Rename Layer";
    public static final String ANIMATION_TREE_EDITOR_LABEL_REMOVE_LAYER = "Remove Layer";
    public static final String ANIMATION_TREE_EDITOR_LABEL_LAYER_UP = "Move Layer Up";
    public static final String ANIMATION_TREE_EDITOR_LABEL_LAYER_DOWN = "Move Layer Down";
    public static final String ANIMATION_TREE_EDITOR_HEADER_BLEND = "Blend";
    public static final String ANIMATION_TREE_EDITOR_LABEL_MODE = "Mode";
    public static final String ANIMATION_TREE_EDITOR_LABEL_WEIGHT = "Weight";
    public static final String ANIMATION_TREE_EDITOR_LABEL_BLEND = "Blend";
    public static final String ANIMATION_TREE_EDITOR_LABEL_DEFAULT = "Default Node";
    public static final String ANIMATION_TREE_EDITOR_KEY_ADD_NODE = "add_node";
    public static final String ANIMATION_TREE_EDITOR_LABEL_ADD_NODE = "Add Node";
    public static final String ANIMATION_TREE_EDITOR_KEY_RENAME_NODE = "rename_node";
    public static final String ANIMATION_TREE_EDITOR_LABEL_RENAME_NODE = "Rename Node";
    public static final String ANIMATION_TREE_EDITOR_LABEL_REMOVE_NODE = "Remove Node";
    public static final String ANIMATION_TREE_EDITOR_LABEL_KIND = "Kind";
    public static final String ANIMATION_TREE_EDITOR_LABEL_CLIP = "Clip";
    public static final String ANIMATION_TREE_EDITOR_HEADER_PLAYBACK = "Playback";
    public static final String ANIMATION_TREE_EDITOR_LABEL_RATE = "Rate";
    public static final String ANIMATION_TREE_EDITOR_LABEL_DELAY = "Delay";
    public static final String ANIMATION_TREE_EDITOR_LABEL_PARAMETER = "Parameter";
    public static final String ANIMATION_TREE_EDITOR_LABEL_RATE_SCALE = "Rate Scale";
    public static final String ANIMATION_TREE_EDITOR_HEADER_SPACE_CLIP = "Blend Clip ";
    public static final String ANIMATION_TREE_EDITOR_LABEL_VALUE = "Value";
    public static final String ANIMATION_TREE_EDITOR_LABEL_REMOVE_SPACE_CLIP = "Remove Blend Clip";
    public static final String ANIMATION_TREE_EDITOR_LABEL_ADD_SPACE_CLIP = "Add Blend Clip";
    public static final String ANIMATION_TREE_EDITOR_HEADER_STATES = "Movement States";
    public static final String ANIMATION_TREE_EDITOR_HEADER_ACTIONS = "Actions";
    public static final String ANIMATION_TREE_EDITOR_HEADER_BASE_MASK = "The base layer always moves the whole body";
    public static final String ANIMATION_TREE_EDITOR_HEADER_MASK = "Bone Weights";
    public static final String ANIMATION_TREE_EDITOR_HEADER_NO_MASK = "Bone Weights (no mask: whole body)";
    public static final String ANIMATION_TREE_EDITOR_LABEL_CLEAR_MASK = "Clear Mask";
    public static final String ANIMATION_TREE_EDITOR_LABEL_ADD_TRANSITION = "Add Transition";
    public static final String ANIMATION_TREE_EDITOR_HEADER_TRANSITION = "Transition ";
    public static final String ANIMATION_TREE_EDITOR_LABEL_FROM = "From";
    public static final String ANIMATION_TREE_EDITOR_LABEL_TO = "To";
    public static final String ANIMATION_TREE_EDITOR_LABEL_REMOVE_TRANSITION = "Remove Transition";

    // Animation Tree Graph Branch
    public static final String ANIMATION_TREE_GRAPH_KEY_ENTRY = "entry";
    public static final String ANIMATION_TREE_GRAPH_TITLE_ENTRY = "Entry";
    public static final String ANIMATION_TREE_GRAPH_KEY_OUTPUT = "output";
    public static final String ANIMATION_TREE_GRAPH_KEY_MASK = "mask";
    public static final String ANIMATION_TREE_GRAPH_TITLE_MASK = "Bone Mask";
    public static final String ANIMATION_TREE_GRAPH_LINE_OPEN = " (";
    public static final String ANIMATION_TREE_GRAPH_LINE_CLOSE = ")";
    public static final String ANIMATION_TREE_GRAPH_LINE_AT = "  at ";
    public static final String ANIMATION_TREE_GRAPH_KEY_TRANSITIONS = "transitions";
    public static final String ANIMATION_TREE_GRAPH_TITLE_TRANSITIONS = "Transitions";
    public static final String ANIMATION_TREE_GRAPH_LINE_ARROW = "  >  ";
    public static final String ANIMATION_TREE_GRAPH_LINE_VALUE = "  ";
    public static final String ANIMATION_TREE_GRAPH_MASK_WHOLE_BODY = "Whole body";
    public static final String ANIMATION_TREE_GRAPH_MASK_BONES = " bones weighted";

    // Animation Tree Editor View
    public static final String ANIMATION_TREE_EDITOR_VIEW_LAYER = "Layer";
    public static final String ANIMATION_TREE_EDITOR_VIEW_NODE = "Node";
    public static final String ANIMATION_TREE_EDITOR_VIEW_STATES = "States";
    public static final String ANIMATION_TREE_EDITOR_VIEW_MASK = "Mask";
    public static final String ANIMATION_TREE_EDITOR_VIEW_TRANSITIONS = "Transitions";

    // Menus
    public static final String MENU_TOOLBAR = "editor/AnimationTreeEditor/Toolbar";
    public static final int ENTRY_STATUS = 0;

    // Templates
    public static final String TEMPLATE_HEADER_ROW = "editor/AnimationTreeEditor/animation_tree_editor_header_row";
    public static final String TEMPLATE_ITEM_ROW = "editor/AnimationTreeEditor/animation_tree_editor_item_row";
    public static final String TEMPLATE_ITEM_ROW_SELECTED =
            "editor/AnimationTreeEditor/animation_tree_editor_item_row_selected";
    public static final String TEMPLATE_NUMBER_ROW = "editor/AnimationTreeEditor/animation_tree_editor_number_row";
    public static final String TEMPLATE_CHOICE_ROW = "editor/AnimationTreeEditor/animation_tree_editor_choice_row";
    public static final String TEMPLATE_ACTION_ROW = "editor/AnimationTreeEditor/animation_tree_editor_action_row";

    // Elements
    public static final String ELEMENT_ROW_LABEL = "animation_tree_editor_row_label";
    public static final String ELEMENT_ROW_VALUE = "animation_tree_editor_row_value";
    public static final String ELEMENT_ROW_VALUE_BUTTON = "animation_tree_editor_row_value_button";
    public static final String ELEMENT_ROW_DECREASE = "animation_tree_editor_row_decrease";
    public static final String ELEMENT_ROW_INCREASE = "animation_tree_editor_row_increase";
    public static final String ELEMENT_ROW_TRACK = "animation_tree_editor_row_track";
    public static final String ELEMENT_ROW_KNOB = "animation_tree_editor_row_knob";

    // Rows
    public static final CharacterViewTemplateStruct ROW_TEMPLATES = new CharacterViewTemplateStruct(
            TEMPLATE_HEADER_ROW,
            TEMPLATE_ITEM_ROW,
            TEMPLATE_ITEM_ROW_SELECTED,
            TEMPLATE_NUMBER_ROW,
            null,
            TEMPLATE_CHOICE_ROW,
            TEMPLATE_ACTION_ROW,
            null,
            ELEMENT_ROW_LABEL,
            ELEMENT_ROW_VALUE,
            ELEMENT_ROW_VALUE_BUTTON,
            ELEMENT_ROW_DECREASE,
            ELEMENT_ROW_INCREASE,
            ELEMENT_ROW_TRACK,
            ELEMENT_ROW_KNOB,
            null,
            null,
            null);

    // Properties
    public static final String PROPERTIES_TITLE = "Blend Tree";

    // Animation Tree Editor Context
    public static final FileMenuTableStruct FILE_MENU_ANIMATION_TREE = new FileMenuTableStruct(
            "editor.bootstrap.editormenupipeline.editormenueventsmanager.menus.AnimationTreeEditorBranch")
            .with(FileMenuAction.NEW, "newTree")
            .with(FileMenuAction.SAVE, "saveTree")
            .with(FileMenuAction.REVERT, "revertTree")
            .with(FileMenuAction.DELETE, "deleteTree");
}
