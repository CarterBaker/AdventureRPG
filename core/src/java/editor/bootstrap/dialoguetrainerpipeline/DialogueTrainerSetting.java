package editor.bootstrap.dialoguetrainerpipeline;

import application.bootstrap.dialoguepipeline.DialogueSetting;
import editor.bootstrap.charactereditorpipeline.charactereditor.CharacterViewTemplateStruct;
import editor.bootstrap.filemenupipeline.filemenu.FileMenuTableStruct;
import editor.bootstrap.filemenupipeline.util.FileMenuAction;
import editor.bootstrap.tabpipeline.TabSetting;

public class DialogueTrainerSetting {

    /*
     * Every constant the dialogue trainer pipeline owns, the window it runs in included:
     * its manager and branches first, then its runtime context.
     */

    // Dialogue Trainer Manager
    public static final String DIALOGUE_TRAINER_STATUS_IDLE = "Press Play to talk to somebody near in the Preview";
    public static final String DIALOGUE_TRAINER_STATUS_STARTING = "Opening a talk in the Preview worked in last";
    public static final String DIALOGUE_TRAINER_STATUS_TALKING = "Talking to ";
    public static final String DIALOGUE_TRAINER_SITUATION_SEPARATOR = ": ";
    public static final String DIALOGUE_TRAINER_STATUS_ENDED = "The talk is over and its lessons are saved";
    public static final String DIALOGUE_TRAINER_STATUS_SAVE_FAILED = "The lessons could not be written";
    public static final String DIALOGUE_TRAINER_STATUS_ASKING = "Keep each word or swap it for a tag, then Send";
    public static final String DIALOGUE_TRAINER_STATUS_SAID = "Said: waiting for the answer";
    public static final String DIALOGUE_TRAINER_STATUS_AWAITING = "Judge the answer: accept it or turn it down";
    public static final float DIALOGUE_TRAINER_WORTH_CORRECTED = 1f;
    public static final String DIALOGUE_TRAINER_STATUS_REJECTED = "Turned down as ";
    public static final String DIALOGUE_TRAINER_STATUS_ACCEPTED = "Accepted as ";
    public static final String DIALOGUE_TRAINER_STATUS_SAVED = "Lessons saved";
    public static final String DIALOGUE_TRAINER_HEADER_TAGS = "Tags";
    public static final String DIALOGUE_TRAINER_KEY_TAG = "tag:";
    public static final String DIALOGUE_TRAINER_HEADER_TOPIC = "Talks: ";
    public static final String DIALOGUE_TRAINER_KEY_TALK = "talk:";
    public static final String DIALOGUE_TRAINER_FORMAT_TALK = "%s, %d turns";
    public static final String DIALOGUE_TRAINER_FORMAT_TURN = "%d. %s";
    public static final String DIALOGUE_TRAINER_LABEL_AWAITING = "Waiting: ";
    public static final String DIALOGUE_TRAINER_FORMAT_REJECTED = "Turned down (%s): %s";
    public static final String DIALOGUE_TRAINER_FORMAT_STOOD = "Stood (%s): %s";
    public static final String DIALOGUE_TRAINER_HEADER_SESSION = "Session";
    public static final String DIALOGUE_TRAINER_ROW_STATUS = "Status";
    public static final String DIALOGUE_TRAINER_ROW_BEING = "Talking to";
    public static final String DIALOGUE_TRAINER_TEXT_NO_ONE = "no one";
    public static final String DIALOGUE_TRAINER_ROW_LESSONS = "Lessons";
    public static final String DIALOGUE_TRAINER_ROW_DETECTING = "Detect Tags";
    public static final String DIALOGUE_TRAINER_TEXT_ON = "On";
    public static final String DIALOGUE_TRAINER_TEXT_OFF = "Off";
    public static final String DIALOGUE_TRAINER_HEADER_ANSWER = "Answer";
    public static final String DIALOGUE_TRAINER_ROW_HEARD = "Heard";
    public static final String DIALOGUE_TRAINER_ROW_SAID = "Said";
    public static final String DIALOGUE_TRAINER_ROW_BUILT = "Written Line";
    public static final String DIALOGUE_TRAINER_ROW_UNDERSTOOD = "Understood";
    public static final String DIALOGUE_TRAINER_FORMAT_UNDERSTOOD = "%s, %.0f%% sure";
    public static final float DIALOGUE_TRAINER_PERCENT = 100f;
    public static final String DIALOGUE_TRAINER_ROW_REPLY = "Reply";
    public static final String DIALOGUE_TRAINER_ROW_TOPIC = "Topic";
    public static final String DIALOGUE_TRAINER_ROW_VERDICT = "Verdict";
    public static final String DIALOGUE_TRAINER_TEXT_AWAITING = "Waiting for a verdict";
    public static final String DIALOGUE_TRAINER_HEADER_CORRECTIONS = "Corrections";
    public static final String DIALOGUE_TRAINER_KEY_MEANT = "meant";
    public static final String DIALOGUE_TRAINER_ROW_MEANT = "Meant";
    public static final String DIALOGUE_TRAINER_KEY_BETTER = "better";
    public static final String DIALOGUE_TRAINER_ROW_BETTER = "Better Reply";
    public static final String DIALOGUE_TRAINER_TEXT_NONE = "None";
    public static final String DIALOGUE_TRAINER_FORMAT_VERDICT_REJECTED = "%s, turned down";
    public static final String DIALOGUE_TRAINER_FORMAT_VERDICT_STOOD = "%s, stood";
    public static final String DIALOGUE_TRAINER_HEADER_BEING = "Being";
    public static final String DIALOGUE_TRAINER_ROW_PROFESSION = "Profession";
    public static final String DIALOGUE_TRAINER_ROW_TRAITS = "Traits";
    public static final String DIALOGUE_TRAINER_LIST_SEPARATOR = ", ";
    public static final String DIALOGUE_TRAINER_ROW_MOODS = "Moods";
    public static final String DIALOGUE_TRAINER_ROW_REGARD = "Regard";
    public static final String DIALOGUE_TRAINER_FORMAT_NUMBER = "%.2f";
    public static final String DIALOGUE_TRAINER_ROW_RELATION = "Relation";
    public static final String DIALOGUE_TRAINER_TEXT_NO_TOPIC = "No Topic";
    public static final String DIALOGUE_TRAINER_TEXT_UNNAMED = "Unnamed being";

    // Dialogue Trainer Conversation Branch
    public static final String DIALOGUE_TRAINER_KEY_SEPARATOR = ":";

    // Dialogue Trainer Tag Branch
    public static final String[] DIALOGUE_TRAINER_UNOFFERED_TAGS = { DialogueSetting.DIALOGUE_TAG_FUNCTION };

    // Entry Points
    public static final int ENTRY_STATUS = 0;
    public static final int ENTRY_PLAY_ICON = 1;
    public static final int ENTRY_DETECT_ICON = 2;
    public static final int ENTRY_ROWS = 3;

    // Templates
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

    // Icons
    public static final String ICON_VERDICT_DEFAULT = "menus/dialoguetrainer/Verdict";

    // Rows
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

    // Layers
    public static final String LAYER_TITLE = TabSetting.TAB_TITLE_DIALOGUE_TRAINER;

    // Text
    public static final String TEXT_SECTION_ACCEPT = "Accept the answer";
    public static final String TEXT_SECTION_REJECT = "Turn it down";
    public static final String TEXT_SECTION_WORDS = "Swap words for tags";
    public static final String TEXT_LINE_PREFIX = "Line: ";
    public static final String TEXT_HINT_IDLE = "Pick a talk in the Palette to see its turns in the Layers tab";
    public static final String TEXT_HINT_TAGS =
            "Click a tag in the Palette, or drag it into the Preview, to type it into the line";
    public static final String TEXT_HINT_REWORDING = "To have it said better, type it in the Preview and press Enter";
    public static final String TEXT_HINT_TALKING = "Type in the Preview and press Enter; Stop ends the talk";
    public static final String TEXT_HINT_DETECTING =
            "Words the dictionary tags are asked about before each line is said";

    // Dialogue Trainer Context
    public static final FileMenuTableStruct FILE_MENU_DIALOGUE_TRAINER = new FileMenuTableStruct(
            "editor.bootstrap.editormenupipeline.editormenueventsmanager.menus.DialogueTrainerBranch")
            .with(FileMenuAction.SAVE, "save");

    // Dialogue Trainer Panel System
    public static final String DIALOGUE_TRAINER_MENU = "editor/DialogueTrainer/DialogueTrainer";

    // Dev Dialogue Trainer System
    public static final String DIALOGUE_TRAINER_STATUS_NO_PLAYER = "The Preview has no player in a world yet";
    public static final String DIALOGUE_TRAINER_STATUS_NO_ONE = "No one at peace is near the Preview's player";
    public static final String DIALOGUE_TRAINER_STATUS_TRAVELLING =
            "Nobody is near: going to the nearest town to find somebody";
    public static final long DIALOGUE_TRAINER_ARRIVAL_NANOS = 120_000_000_000L;
    public static final String DIALOGUE_TRAINER_STATUS_BUSY = "The Preview's player cannot talk right now";
}
