package editor.bootstrap.languagetrainerpipeline;

public class LanguageTrainerSetting {

    /*
     * Every constant the language trainer pipeline owns: its managers and branches first, then its panel.
     */

    // Talk Loader
    public static final String TALK_PATH = "talks";

    // Talk Builder
    public static final String TALK_KEY_TALKS = "talks";
    public static final String TALK_KEY_TEACH = "teach";
    public static final String TALK_KEY_CARD = "card";
    public static final String TALK_KEY_TURNS = "turns";
    public static final String TALK_KEY_HEARD = "heard";
    public static final String TALK_KEY_MEANS = "means";
    public static final String TALK_KEY_SAID = "said";
    public static final String TALK_KEY_STATE = "state";
    public static final String TALK_KEY_DOING = "doing";
    public static final String TALK_KEY_KNOWN = "known";
    public static final String TALK_KEY_LINE = "line";

    // Language Trainer Manager
    public static final String LANGUAGE_TRAINER_STATUS_IDLE = "Ready to train";
    public static final String LANGUAGE_TRAINER_STATUS_GATHERING = "Reading the training talks";
    public static final String LANGUAGE_TRAINER_STATUS_STOPPED = "Training stopped, nothing was changed";
    public static final String LANGUAGE_TRAINER_STATUS_FORGOTTEN = "The language model is back as it came";
    public static final String LANGUAGE_TRAINER_STATUS_NOTHING_TO_TEACH =
            "Nothing to teach yet: accept an answer in the Dialogue Trainer, or mark a training talk Teach";
    public static final String LANGUAGE_TRAINER_FORMAT_LEARNED =
            "Trained: what it was taught now comes to it %.0f%% of the time, %.0f%% before";
    public static final float LANGUAGE_TRAINER_PERCENT = 100f;
    public static final String LANGUAGE_TRAINER_FORMAT_LEARNING_BEGUN = "Training: starting on %d talks";
    public static final String LANGUAGE_TRAINER_FORMAT_LEARNING =
            "Training: %d of %d talks gone through, about %d min left";
    public static final long LANGUAGE_TRAINER_NANOS_PER_MINUTE = 60_000_000_000L;

    // Language Trainer Panel System
    public static final String LANGUAGE_TRAINER_MENU = "editor/LanguageTrainer/LanguageTrainer";
    public static final int ENTRY_STATUS = 0;
    public static final int ENTRY_TRAIN_LABEL = 1;
    public static final int ENTRY_ROWS = 2;
    public static final String TEMPLATE_SECTION_ROW = "editor/DialogueTrainer/dialogue_trainer_section_row";
    public static final String TEMPLATE_TEXT_LINE = "editor/DialogueTrainer/dialogue_trainer_text_line";
    public static final String ELEMENT_SECTION_LABEL = "dialogue_trainer_section_label";
    public static final String ELEMENT_LINE_LABEL = "dialogue_trainer_line_label";
    public static final String TEXT_HINT_TRAINING =
            "Train teaches the talks below and every training talk marked Teach, in minutes";
    public static final String TEXT_HINT_FORGETTING = "Forget puts the language model back as it came";
    public static final String TEXT_HINT_TALKS =
            "The talks it was made from are under Talks in the Hierarchy, to read or change";
    public static final String TEXT_FORMAT_SECTION_TALKS = "Talks from the Dialogue Trainer: %d";
    public static final String TEXT_HINT_NO_TALKS = "None yet: talk to people with Play in the Dialogue Trainer";
    public static final String TEXT_FORMAT_TALK = "%s: %d answers, from \"%s\"";
    public static final int TALK_LINES_MAX = 24;
    public static final String TEXT_FORMAT_MORE_TALKS = "And %d more";
}
