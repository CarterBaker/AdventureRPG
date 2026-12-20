package editor.runtime.dialoguetrainer;

import editor.bootstrap.tabpipeline.TabSetting;
import editor.runtime.characterview.panel.CharacterViewTemplateStruct;

public class DialogueTrainerSetting {

    /*
     * Constants used only by DialogueTrainerContext — its menu's entry points,
     * the templates its panel and the shared tabs' rows are filled from and
     * their elements, the icon a verdict naming none shows, the title the
     * Layers tab gives it, and every word the panel shows.
     */

    // Entry Points
    public static final int ENTRY_STATUS = 0;
    public static final int ENTRY_PLAY_ICON = 1;
    public static final int ENTRY_DETECT_ICON = 2;
    public static final int ENTRY_ROWS = 3;

    // Templates — the panel's rows
    public static final String TEMPLATE_SECTION_ROW = "editor/DialogueTrainer/dialogue_trainer_section_row";
    public static final String TEMPLATE_TEXT_LINE = "editor/DialogueTrainer/dialogue_trainer_text_line";
    public static final String TEMPLATE_VERDICT_ROW = "editor/DialogueTrainer/dialogue_trainer_verdict_row";
    public static final String TEMPLATE_QUESTION_ROW = "editor/DialogueTrainer/dialogue_trainer_question_row";
    public static final String TEMPLATE_OPTION_BUTTON = "editor/DialogueTrainer/dialogue_trainer_option_button";
    public static final String TEMPLATE_OPTION_BUTTON_SELECTED =
            "editor/DialogueTrainer/dialogue_trainer_option_button_selected";
    public static final String TEMPLATE_SEND_ROW = "editor/DialogueTrainer/dialogue_trainer_send_row";

    // Elements
    public static final String ELEMENT_SECTION_LABEL = "dialogue_trainer_section_label";
    public static final String ELEMENT_LINE_LABEL = "dialogue_trainer_line_label";
    public static final String ELEMENT_VERDICT_ICON = "dialogue_trainer_verdict_icon";
    public static final String ELEMENT_VERDICT_NAME = "dialogue_trainer_verdict_name";
    public static final String ELEMENT_VERDICT_DESCRIPTION = "dialogue_trainer_verdict_description";
    public static final String ELEMENT_QUESTION_WORD = "dialogue_trainer_question_word";
    public static final String ELEMENT_QUESTION_OPTIONS = "dialogue_trainer_question_options";
    public static final String ELEMENT_OPTION_LABEL = "dialogue_trainer_option_label";

    // Icons — the icon of a verdict that names none
    public static final String ICON_VERDICT_DEFAULT = "menus/dialoguetrainer/Verdict";

    // Rows — the templates of the trainer's menu the Palette and Properties tabs list its rows with
    public static final String TEMPLATE_HEADER_ROW = "editor/DialogueTrainer/dialogue_trainer_header_row";
    public static final String TEMPLATE_ITEM_ROW = "editor/DialogueTrainer/dialogue_trainer_item_row";
    public static final String TEMPLATE_ITEM_ROW_SELECTED = "editor/DialogueTrainer/dialogue_trainer_item_row_selected";
    public static final String TEMPLATE_TEXT_ROW = "editor/DialogueTrainer/dialogue_trainer_text_row";
    public static final String TEMPLATE_CHOICE_ROW = "editor/DialogueTrainer/dialogue_trainer_choice_row";
    public static final String ELEMENT_ROW_LABEL = "dialogue_trainer_row_label";
    public static final String ELEMENT_ROW_VALUE = "dialogue_trainer_row_value";
    public static final String ELEMENT_ROW_DECREASE = "dialogue_trainer_row_decrease";
    public static final String ELEMENT_ROW_INCREASE = "dialogue_trainer_row_increase";
    public static final CharacterViewTemplateStruct ROW_TEMPLATES = new CharacterViewTemplateStruct(
            TEMPLATE_HEADER_ROW,
            TEMPLATE_ITEM_ROW,
            TEMPLATE_ITEM_ROW_SELECTED,
            null,
            TEMPLATE_TEXT_ROW,
            TEMPLATE_CHOICE_ROW,
            null,
            null,
            ELEMENT_ROW_LABEL,
            ELEMENT_ROW_VALUE,
            null,
            ELEMENT_ROW_DECREASE,
            ELEMENT_ROW_INCREASE,
            null,
            null,
            null,
            null,
            null);

    // Layers — the title the Layers tab gives the talk picked
    public static final String LAYER_TITLE = TabSetting.TAB_TITLE_DIALOGUE_TRAINER;

    // Text
    public static final String TEXT_SECTION_ACCEPT = "Accept the answer";
    public static final String TEXT_SECTION_REJECT = "Turn it down";
    public static final String TEXT_SECTION_WORDS = "Swap words for tags";
    public static final String TEXT_LINE_PREFIX = "Line: ";
    public static final String TEXT_HINT_IDLE = "Pick a talk in the Palette to see its turns in the Layers tab";
    public static final String TEXT_HINT_TAGS =
            "Click a tag in the Palette, or drag it into the Preview, to type it into the line";
    public static final String TEXT_HINT_TALKING = "Type in the Preview and press Enter; Stop ends the talk";
    public static final String TEXT_HINT_DETECTING =
            "Words the dictionary tags are asked about before each line is said";
}
