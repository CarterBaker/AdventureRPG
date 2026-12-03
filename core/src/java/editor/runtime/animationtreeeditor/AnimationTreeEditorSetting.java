package editor.runtime.animationtreeeditor;

import editor.runtime.characterview.panel.CharacterViewTemplateStruct;

public class AnimationTreeEditorSetting {

    /*
     * Constants used by the Blend Preview and the Blend Tree — the preview's
     * status bar and the row templates their rows are filled from in the
     * Palette and Properties tabs.
     */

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

    // Rows — the templates and elements every row of the tree is filled through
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

    // Properties — the title the Properties tab gives the tree's rows
    public static final String PROPERTIES_TITLE = "Blend Tree";
}
