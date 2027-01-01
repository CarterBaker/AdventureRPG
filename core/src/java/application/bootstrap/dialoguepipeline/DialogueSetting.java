package application.bootstrap.dialoguepipeline;

import application.bootstrap.dialoguepipeline.dialogue.DialogueMatter;

public class DialogueSetting {

    /*
     * Every constant the dialogue pipeline owns: lines, moods, traits, quick replies, the dialogue models and the
     * dialogue trainer's commands, verdicts and text.
     */

    // Mood Builder
    public static final float DIALOGUE_MOOD_HALF_LIFE_SECONDS = 600f;
    public static final String DIALOGUE_MOOD_CALM = "calm";
    public static final String DIALOGUE_TEXT_NONE = "";
    public static final String MOOD_KEY_MOODS = "moods";
    public static final String MOOD_KEY_NAME = "name";
    public static final String MOOD_KEY_HALF_LIFE_SECONDS = "half_life_seconds";
    public static final String MOOD_KEY_DISPLAY_NAME = "display_name";
    public static final String MOOD_KEY_DESCRIPTION = "description";

    // Dialogue Feature Utility
    public static final int DIALOGUE_HASH_MULTIPLIER = 0x9E3779B1;
    public static final int DIALOGUE_HASH_MIX_FIRST = 0x85EBCA6B;
    public static final int DIALOGUE_HASH_MIX_SECOND = 0xC2B2AE35;
    public static final int DIALOGUE_HASH_SHIFT_OUTER = 16;
    public static final int DIALOGUE_HASH_SHIFT_INNER = 13;

    // Trait Builder
    public static final float DIALOGUE_TRAIT_SCALE_DEFAULT = 1f;
    public static final String TRAIT_KEY_TRAITS = "traits";
    public static final String TRAIT_KEY_NAME = "name";
    public static final String TRAIT_KEY_OPPOSITE = "opposite";
    public static final String TRAIT_KEY_MOODS = "moods";
    public static final String TRAIT_KEY_AFFINITY_GAIN = "affinity_gain";
    public static final String TRAIT_KEY_AFFINITY_LOSS = "affinity_loss";
    public static final String TRAIT_KEY_SOCIABILITY = "sociability";
    public static final String TRAIT_KEY_DISPLAY_NAME = "display_name";
    public static final String TRAIT_KEY_DESCRIPTION = "description";
    public static final String TRAIT_KEY_WORDLESS = "wordless";
    public static final String TRAIT_KEY_MATURE = "mature";

    // Relation Builder
    public static final String DIALOGUE_RELATION_STRANGER = "stranger";
    public static final String RELATION_KEY_RELATIONS = "relations";
    public static final String RELATION_KEY_NAME = "name";
    public static final String RELATION_KEY_BOND = "bond";
    public static final String RELATION_KEY_DISPLAY_NAME = "display_name";
    public static final String RELATION_KEY_DESCRIPTION = "description";
    public static final String RELATION_KEY_INVERSE = "inverse";

    // Word Manager
    public static final int DIALOGUE_FUZZY_FORM_MIN_LENGTH = 5;
    public static final int DIALOGUE_FUZZY_MIN_LENGTH = 4;

    // Dialogue Arpg Utility
    public static final float DIALOGUE_LINE_WEIGHT_DEFAULT = 1f;
    public static final char DIALOGUE_LINE_PHRASE_OPEN = '{';
    public static final String DIALOGUE_PHRASE_TOPIC = "topic";
    public static final char DIALOGUE_LINE_WORD_OPEN = '[';
    public static final String DIALOGUE_LINE_OPENINGS = "{[<";
    public static final String DIALOGUE_LINE_CLOSINGS = "}]>";
    public static final String DIALOGUE_TAG_SEPARATOR = " +";
    public static final String DIALOGUE_WORD_JOINERS = "'-";
    public static final String DIALOGUE_KEY_WHEN = "when";
    public static final String DIALOGUE_KEY_TRAITS = "traits";
    public static final String DIALOGUE_KEY_AFFINITY_MIN = "affinity_min";
    public static final String DIALOGUE_KEY_AFFINITY_MAX = "affinity_max";
    public static final String DIALOGUE_KEY_NOT_TRAITS = "not_traits";
    public static final String DIALOGUE_KEY_MOODS = "moods";
    public static final String DIALOGUE_KEY_PROFESSIONS = "professions";
    public static final String DIALOGUE_KEY_CLASSES = "classes";
    public static final String DIALOGUE_KEY_SPEAKER_CLASSES = "speaker_classes";
    public static final String DIALOGUE_KEY_RELATIONS = "relations";
    public static final String DIALOGUE_KEY_TOPIC = "topic";
    public static final String DIALOGUE_KEY_MATTERS = "matters";
    public static final String DIALOGUE_KEY_NOT_MATTERS = "not_matters";
    public static final String DIALOGUE_KEY_LINES = "lines";
    public static final String DIALOGUE_KEY_WEIGHT = "weight";
    public static final String DIALOGUE_KEY_TEXT = "text";
    public static final String DIALOGUE_KEY_LESSONS = "lessons";
    public static final String DIALOGUE_KEY_TALK = "talk";
    public static final String DIALOGUE_KEY_TURN = "turn";
    public static final String DIALOGUE_KEY_BEING = "being";
    public static final String DIALOGUE_KEY_HEARD = "heard";
    public static final String DIALOGUE_KEY_INTENT = "intent";
    public static final String DIALOGUE_KEY_AFFINITY = "affinity";
    public static final String DIALOGUE_KEY_MORALITY = "morality";
    public static final String DIALOGUE_KEY_RELATION = "relation";
    public static final String DIALOGUE_KEY_PROFESSION = "profession";
    public static final String DIALOGUE_KEY_REPLY = "reply";
    public static final String DIALOGUE_KEY_SAID = "said";
    public static final String DIALOGUE_KEY_WORDS = "words";
    public static final String DIALOGUE_KEY_VERDICT = "verdict";
    public static final String DIALOGUE_KEY_UNDERSTANDING = "understanding";
    public static final String DIALOGUE_KEY_RESPONSE = "response";
    public static final String DIALOGUE_KEY_WORDING = "wording";
    public static final String DIALOGUE_KEY_BETTER = "better";

    // Intent Manager
    public static final String DIALOGUE_INTENT_CONFUSED = "confused";
    public static final String DIALOGUE_INTENT_NOTICED = "noticed";
    public static final String DIALOGUE_INTENT_CHAT = "chat";
    public static final String DIALOGUE_INTENT_OVERHEARD = "overheard";
    public static final String DIALOGUE_INTENT_OVERHEARD_PRIVATE = "overheard_private";
    public static final String DIALOGUE_INTENT_APPRAISED = "appraised";
    public static final String DIALOGUE_INTENT_STRUCK = "struck";
    public static final String DIALOGUE_INTENT_CAUGHT = "caught";
    public static final String DIALOGUE_INTENT_CHARGED = "charged";
    public static final String DIALOGUE_INTENT_WITNESSED = "witnessed";
    public static final String DIALOGUE_INTENT_CORNERED = "cornered";
    public static final String DIALOGUE_INTENT_REPORTED = "reported";
    public static final String DIALOGUE_INTENT_FOUND_BODY = "found_body";
    public static final String DIALOGUE_INTENT_EXAMINED = "examined";

    // Quick Reply Manager
    public static final String QUICK_REPLY_OCCASION_OPENING = "opening";
    public static final String QUICK_REPLY_OCCASION_ANY = "any";
    public static final String QUICK_REPLY_OWN_PREFIX = "own_";
    public static final int QUICK_REPLY_LENGTH_MAX = 32;

    // Quick Reply Builder
    public static final char DIALOGUE_LINE_VALUE_OPEN = '<';
    public static final String QUICK_REPLY_KEY_QUICK_REPLIES = "quick_replies";
    public static final String QUICK_REPLY_KEY_NAME = "name";
    public static final String QUICK_REPLY_KEY_TEXT = "text";
    public static final String QUICK_REPLY_KEY_AFTER = "after";
    public static final String QUICK_REPLY_KEY_WEIGHT = "weight";
    public static final String QUICK_REPLY_KEY_TOPICS = "topics";

    // Dialogue Text Utility
    public static final char DIALOGUE_SENTENCE_CLOSE = '.';
    public static final String DIALOGUE_VOWELS = "aeiou";
    public static final char DIALOGUE_LINE_VALUE_CLOSE = '>';
    public static final String DIALOGUE_MARKS = ",.!?;:";
    public static final String DIALOGUE_SENTENCE_ENDS = ".!?";
    public static final int DIALOGUE_ARTICLE_LONG_LETTERS = 2;

    // Dialogue Manager
    public static final int DIALOGUE_UNDERSTANDING_BUCKETS = 1 << 14;
    public static final int DIALOGUE_RESPONSE_BUCKETS = 1 << 11;
    public static final int DIALOGUE_WORDING_BUCKETS = 1 << 15;
    public static final String DIALOGUE_LESSON_FILE = "Lessons";

    // Dialogue Exchange Instance
    public static final long DIALOGUE_ROLL_SEED = 0x9E3779B97F4A7C15L;
    public static final int DIALOGUE_HEARD_FEATURE_CAPACITY = 512;
    public static final int DIALOGUE_RESPONSE_FEATURE_CAPACITY = 64;
    public static final long DIALOGUE_ROLL_MULTIPLIER = 0x2545F4914F6CDD1DL;
    public static final float DIALOGUE_ROLL_SCALE = 1f / (1 << 24);
    public static final float DIALOGUE_TONE_BAND = 0.2f;
    public static final int DIALOGUE_ROLL_SHIFT_FIRST = 12;
    public static final int DIALOGUE_ROLL_SHIFT_SECOND = 25;
    public static final int DIALOGUE_ROLL_SHIFT_THIRD = 27;
    public static final int DIALOGUE_ROLL_OUTPUT_SHIFT = 40;

    // Dialogue Offer Struct
    public static final int QUICK_REPLY_OFFERED = 6;

    // Dialogue Weight Struct
    public static final float DIALOGUE_WEIGHT_MAX = 8f;

    // Dialogue Understand Branch
    public static final float DIALOGUE_CONFIDENCE_MIN = 0.3f;
    public static final float DIALOGUE_OVERRULE_SHARE = 0.9f;
    public static final float DIALOGUE_OVERRULED_SHARE_MAX = 0.6f;
    public static final float DIALOGUE_UNPLACED_SHARE = 0.7f;
    public static final float DIALOGUE_GRAVE_SHARE_MIN = 0.35f;
    public static final String DIALOGUE_TAG_NAME = "name";
    public static final String DIALOGUE_TAG_NOUN = "noun";
    public static final String DIALOGUE_TAG_FUNCTION = "function";
    public static final int DIALOGUE_SALT_BIAS = 0x27D4EB2F;
    public static final int DIALOGUE_SALT_UNKNOWN = 0x0FC19DC6;
    public static final int DIALOGUE_SALT_FIRST = 0x297A2D39;
    public static final int DIALOGUE_SALT_PAIR = 0x71374491;
    public static final int DIALOGUE_SALT_TONE = 0x243185BE;
    public static final char DIALOGUE_HEARD_TAG_OPEN = '{';
    public static final char DIALOGUE_HEARD_TAG_CLOSE = '}';
    public static final int DIALOGUE_SALT_TAG = 0x12835B01;
    public static final int DIALOGUE_SALT_WORD = 0x240CA1CC;
    public static final String DIALOGUE_SENTENCE_MARKS = "?!";
    public static final int DIALOGUE_SALT_MARK = 0x1F83D9AB;

    // Dialogue Standing Branch
    public static final String[] DIALOGUE_STANDING_NEGATIONS = {
            "not", "no", "never", "don't", "dont", "won't", "wont", "can't", "cant", "cannot", "nothing", "isn't",
            "aren't", "didn't" };
    public static final float DIALOGUE_STANDING_SHARE_MIN = 0.6f;
    public static final float DIALOGUE_STANDING_OPPOSED_SCALE = 0.7f;

    // Dialogue Respond Branch
    public static final float DIALOGUE_TONE_AFFINITY = 1f;
    public static final int DIALOGUE_SALT_TRAIT = 0x72BE5D74;
    public static final int DIALOGUE_SALT_MOOD = 0x5BE0CD19;
    public static final int DIALOGUE_SALT_AFFINITY = 0x1B873593;
    public static final int DIALOGUE_SALT_MORALITY = 0x428A2F98;
    public static final int DIALOGUE_SALT_RELATION = 0x59F111F1;
    public static final int DIALOGUE_SALT_PROFESSION = 0x3956C25B;
    public static final int DIALOGUE_SALT_TOPIC = 0x550C7DC3;
    public static final int DIALOGUE_SALT_INTENT = 0x3C6EF372;
    public static final float DIALOGUE_RESPONSE_TEMPERATURE = 0.7f;

    // Dialogue Profile Struct
    public static final int DIALOGUE_TRAIT_MAX = 8;
    public static final float DIALOGUE_MOOD_THRESHOLD = 0.25f;
    public static final float[] DIALOGUE_AFFINITY_BANDS = { -50f, -15f, 15f, 50f };
    public static final float DIALOGUE_MORALITY_BAND = 0.3f;

    // Dialogue Wording Branch
    public static final int DIALOGUE_WORDING_CANDIDATES = 4;
    public static final int DIALOGUE_WORDING_FEATURE_CAPACITY = 256;
    public static final float DIALOGUE_WORDING_TEMPERATURE = 0.5f;
    public static final float DIALOGUE_REPEAT_PENALTY = 4f;
    public static final int DIALOGUE_EXPANSION_DEPTH_MAX = 8;
    public static final int DIALOGUE_SALT_LINE = 0x510E527F;
    public static final int DIALOGUE_SALT_DRAW = 0x2C1B3C6D;
    public static final String DIALOGUE_PHRASE_NICKNAME = "nickname";
    public static final int DIALOGUE_SALT_BIGRAM = 0x165667B1;
    public static final int DIALOGUE_WORDING_LINE_FEATURES = 3;
    public static final int DIALOGUE_WORDING_DRAW_FEATURES = 2;

    // Dialogue Learn Branch
    public static final int DIALOGUE_UNDERSTANDING_PASSES = 30;
    public static final int DIALOGUE_UNDERSTANDING_STEPS = 4;
    public static final float DIALOGUE_UNDERSTANDING_RATE = 2f;
    public static final float DIALOGUE_RESPONSE_RATE = 0.5f;
    public static final float DIALOGUE_WORDING_RATE = 0.5f;

    // Dialogue Being Branch
    public static final long DIALOGUE_TRAIT_INHERIT_SALT = 0x550C7DC3D5FFB4E2L;
    public static final float DIALOGUE_TRAIT_INHERIT_CHANCE = 0.5f;
    public static final int DIALOGUE_TRAIT_DRAW_TRIES = 4;
    public static final long DIALOGUE_TRAIT_SALT = 0x6A09E667F3BCC908L;
    public static final long DIALOGUE_NAME_SALT = 0xBB67AE8584CAA73BL;
    public static final String DIALOGUE_SPEAKER_NAME_DEFAULT = "traveller";
    public static final String DIALOGUE_TITLE_SEPARATOR = " ";
    public static final long DIALOGUE_NICKNAME_SALT = 0x243185BE4EE4B28CL;
    public static final float DIALOGUE_MET_AFFINITY = 2.5f;

    // Dialogue Voice Branch
    public static final String DIALOGUE_LANGUAGE = "Village";
    public static final String DIALOGUE_CARD_OPENING = "You are ";
    public static final String DIALOGUE_CARD_SEPARATOR = ", ";
    public static final String DIALOGUE_CARD_TRADE = ", a ";
    public static final String DIALOGUE_CARD_CHILD = "child";
    public static final String DIALOGUE_CARD_TRADELESS = "villager";
    public static final String DIALOGUE_BRIEF_OPENING = "[";
    public static final String DIALOGUE_BRIEF_CLOSING = "]";
    public static final String DIALOGUE_BRIEF_KNOWN = "\nKnown: ";
    public static final String DIALOGUE_BRIEF_TOLD = "\nSay: ";
    public static final DialogueMatter[] DIALOGUE_MOMENT_MATTERS = {
            DialogueMatter.HURT, DialogueMatter.ARMED, DialogueMatter.BLEEDING, DialogueMatter.DEATH,
            DialogueMatter.RAINING, DialogueMatter.SNOWING, DialogueMatter.FOGGY, DialogueMatter.WINDY,
            DialogueMatter.COLD, DialogueMatter.HOT
    };
    public static final String[] DIALOGUE_MOMENT_NAMES = {
            "you are hurt", "they are armed", "they are bleeding", "somebody lies dead here",
            "raining", "snowing", "foggy", "windy",
            "cold", "hot"
    };
    public static final String[] DIALOGUE_SITUATION_NAMES = {
            "hurt", "you hold a weapon", "you are bleeding", "somebody lies dead here",
            "raining", "snowing", "foggy", "windy",
            "cold", "hot"
    };
    public static final String DIALOGUE_REGARD_MATE = "mate";
    public static final String DIALOGUE_REGARD_ENEMY = "enemy";
    public static final String DIALOGUE_REGARD_FRIEND = "friend";
    public static final String DIALOGUE_REGARD_KNOWN = "known";
    public static final String DIALOGUE_REGARD_STRANGER = "stranger";
    public static final float DIALOGUE_REGARD_ENEMY_MAX = -25f;
    public static final float DIALOGUE_REGARD_FRIEND_MIN = 30f;
    public static final String[] DIALOGUE_DIRECTION_WORDS = {
            "north", "south", "east", "west", "north-east", "north-west", "south-east", "south-west"
    };
    public static final String[] DIALOGUE_DENIAL_WORDS = {
            "no", "not", "never", "nothing", "nobody", "none", "nor", "cannot", "rather"
    };
    public static final float DIALOGUE_SPEECH_SHARE_MIN = 0.75f;

    // Dialogue Offer Branch
    public static final int QUICK_REPLY_SALT = 0x6C44198C;
    public static final float QUICK_REPLY_STANDING_FIT = 100f;
    public static final float QUICK_REPLY_OCCASION_FIT = 2f;
    public static final float QUICK_REPLY_TOPIC_FIT = 2f;
    public static final float QUICK_REPLY_SHUFFLE = 0.6f;
    public static final int QUICK_REPLY_SHUFFLE_SHIFT = 8;

    // Trainer Talk System
    public static final int DIALOGUE_HEARD_MAX_LENGTH = 160;
    public static final String TRAINER_COMMAND_PREFIX = "/";
    public static final String TRAINER_COMMAND_BETTER = "better";
    public static final String TRAINER_COMMAND_HELP = "help";
    public static final String TRAINER_COMMAND_INTENTS = "intents";
    public static final String TRAINER_COMMAND_MEANT = "meant";
    public static final String TRAINER_COMMAND_QUIT = "quit";
    public static final String TRAINER_COMMAND_REPLIES = "replies";
    public static final String TRAINER_COMMAND_RESET = "reset";
    public static final String TRAINER_COMMAND_SAVE = "save";
    public static final String TRAINER_COMMAND_SCENARIO = "scenario";
    public static final String TRAINER_COMMAND_SCENARIOS = "scenarios";
    public static final String TRAINER_COMMAND_UNDO = "undo";
    public static final String TRAINER_COMMAND_VERDICTS = "verdicts";
    public static final String TRAINER_COMMAND_WHY = "why";
    public static final String TRAINER_VERDICT_BETTER = "better";
    public static final String TRAINER_VERDICT_MEANT = "meant";
    public static final float TRAINER_VERDICT_WORTH_FULL = 1f;
    public static final float TRAINER_VERDICT_WORTH_NONE = 0f;
    public static final String TRAINER_TEXT_HELP = """
            Dialogue trainer. Type what you would say and press Enter; the being answers.
            Judge the last answer with a verdict, and it is learned at once:
              /verdicts            list the verdicts (/good, /nonsense, /off_topic ...)
              /meant <intent>      the last sentence meant this intent
              /better <reply>      the last answer should have been this reply
              /why                 how the last turn was understood and chosen
              /undo                take the last lesson back
            Practise against different beings:
              /scenarios           list the scenarios
              /scenario <name>     start a talk with one
              /reset               start the same talk over
            /intents and /replies list the names, /save writes the lessons, /quit saves and leaves.
            """;
    public static final String TRAINER_TEXT_ENTRY_FORMAT = "  %-24s %s%n";
    public static final String TRAINER_TEXT_FORGOTTEN = "The last lesson was taken back.";
    public static final String TRAINER_TEXT_LEARNED_FORMAT = "Learned (%s). %d lessons.%n";
    public static final String TRAINER_TEXT_NOTHING_TO_FORGET = "There is no lesson of this session to take back.";
    public static final String TRAINER_TEXT_NOTHING_TO_JUDGE = "Say something first; there is no answer to judge yet.";
    public static final String TRAINER_TEXT_PROMPT = "> ";
    public static final String TRAINER_TEXT_SAID_FORMAT = "%s%n";
    public static final String TRAINER_TEXT_SAID_NOTHING = "(no answer)";
    public static final String TRAINER_TEXT_SAVE_FAILED = "The lessons could not be written; see the log.";
    public static final String TRAINER_TEXT_SAVED_FORMAT = "Saved %d lessons.%n";
    public static final String TRAINER_TEXT_SCENARIO_FORMAT = "Talking with: %s. %s%n";
    public static final String TRAINER_TEXT_TURN_FORMAT =
            "  [heard as %s, %.0f%% sure | reply %s | regard %+.1f to %.1f | %s]%n";
    public static final String TRAINER_TEXT_UNKNOWN_FORMAT = "Unknown %s: %s%n";
    public static final String TRAINER_TEXT_UNKNOWN_COMMAND = "command or verdict";
    public static final String TRAINER_TEXT_UNKNOWN_INTENT = "intent";
    public static final String TRAINER_TEXT_UNKNOWN_REPLY = "reply";
    public static final String TRAINER_TEXT_UNKNOWN_SCENARIO = "scenario";
    public static final String TRAINER_TEXT_WHY_FORMAT = "  %-24s %3.0f%%%n";
    public static final float TRAINER_PERCENT = 100f;

    // Verdict Builder
    public static final String VERDICT_KEY_VERDICTS = "verdicts";
    public static final String VERDICT_KEY_NAME = "name";
    public static final String VERDICT_KEY_UNDERSTANDING = "understanding";
    public static final String VERDICT_KEY_RESPONSE = "response";
    public static final String VERDICT_KEY_WORDING = "wording";
    public static final String VERDICT_KEY_DISPLAY_NAME = "display_name";
    public static final String VERDICT_KEY_DESCRIPTION = "description";
    public static final String VERDICT_KEY_ICON = "icon";
    public static final String VERDICT_KEY_REJECTS = "rejects";

    // Intent Builder
    public static final String INTENT_KEY_INTENTS = "intents";
    public static final String INTENT_KEY_NAME = "name";
    public static final String INTENT_KEY_EXAMPLES = "examples";
    public static final String INTENT_KEY_REPLIES = "replies";
    public static final String INTENT_KEY_AFFINITY = "affinity";
    public static final String INTENT_KEY_EVENT = "event";
    public static final String INTENT_KEY_NAMING = "naming";
    public static final String INTENT_KEY_SIGNS = "signs";
    public static final String INTENT_KEY_DESCRIPTION = "description";
    public static final String INTENT_KEY_MOODS = "moods";
    public static final String INTENT_KEY_DEED = "deed";

    // Scenario Builder
    public static final String SCENARIO_KEY_SCENARIOS = "scenarios";
    public static final String SCENARIO_KEY_NAME = "name";
    public static final String SCENARIO_KEY_PROFESSION = "profession";
    public static final String SCENARIO_KEY_RELATION = "relation";
    public static final String SCENARIO_KEY_TRAITS = "traits";
    public static final String SCENARIO_KEY_DISPLAY_NAME = "display_name";
    public static final String SCENARIO_KEY_DESCRIPTION = "description";
    public static final String SCENARIO_KEY_LISTENER = "listener";
    public static final String SCENARIO_KEY_MOODS = "moods";
    public static final String SCENARIO_KEY_AFFINITY = "affinity";
    public static final String SCENARIO_KEY_MORALITY = "morality";
    public static final String SCENARIO_KEY_SPEAKER = "speaker";

    // Reply Builder
    public static final String REPLY_KEY_REPLIES = "replies";
    public static final String REPLY_KEY_NAME = "name";
    public static final String REPLY_KEY_AFFINITY = "affinity";
    public static final String REPLY_KEY_DESCRIPTION = "description";
    public static final String REPLY_KEY_MOODS = "moods";
    public static final String REPLY_KEY_VOICE = "voice";
    public static final String REPLY_KEY_ACTION = "action";
    public static final String REPLY_KEY_LEANS = "leans";
    public static final String REPLY_KEY_WEIGHT = "weight";
    public static final String REPLY_KEY_TRAITS = "traits";
    public static final String REPLY_KEY_RELATIONS = "relations";
    public static final String REPLY_KEY_MORALITY = "morality";
    public static final String REPLY_KEY_TONE = "tone";

    // Topic Builder
    public static final String TOPIC_KEY_TOPICS = "topics";
    public static final String TOPIC_KEY_NAME = "name";
    public static final String TOPIC_KEY_WORDS = "words";
    public static final String TOPIC_KEY_DISPLAY_NAME = "display_name";
    public static final String TOPIC_KEY_PRIVATE = "private";

    // Lesson Struct
    public static final String LESSON_KEY_TALK = "talk";
    public static final String LESSON_KEY_TURN = "turn";
    public static final String LESSON_KEY_TOPIC = "topic";
    public static final String LESSON_KEY_BEING = "being";
    public static final String LESSON_KEY_HEARD = "heard";
    public static final String LESSON_KEY_INTENT = "intent";
    public static final String LESSON_KEY_TRAITS = "traits";
    public static final String LESSON_KEY_MOODS = "moods";
    public static final String LESSON_KEY_AFFINITY = "affinity";
    public static final String LESSON_KEY_MORALITY = "morality";
    public static final String LESSON_KEY_RELATION = "relation";
    public static final String LESSON_KEY_PROFESSION = "profession";
    public static final String LESSON_KEY_MATTERS = "matters";
    public static final String LESSON_KEY_REPLY = "reply";
    public static final String LESSON_KEY_SAID = "said";
    public static final String LESSON_KEY_LINES = "lines";
    public static final String LESSON_KEY_WORDS = "words";
    public static final String LESSON_KEY_CARD = "card";
    public static final String LESSON_KEY_BRIEF = "brief";
    public static final String LESSON_KEY_SPOKEN = "spoken";
    public static final String LESSON_KEY_VERDICT = "verdict";
    public static final String LESSON_KEY_UNDERSTANDING = "understanding";
    public static final String LESSON_KEY_RESPONSE = "response";
    public static final String LESSON_KEY_WORDING = "wording";
    public static final String LESSON_KEY_BETTER = "better";

    // Phrase Builder
    public static final String PHRASE_KEY_PHRASES = "phrases";
    public static final String PHRASE_KEY_NAME = "name";

    // Word Builder
    public static final String WORD_KEY_WORDS = "words";
    public static final String WORD_KEY_NAME = "name";
    public static final String WORD_KEY_FORMS = "forms";
    public static final String WORD_KEY_TAGS = "tags";
    public static final String WORD_KEY_TONE = "tone";
    public static final String WORD_KEY_NUMBER = "number";
    public static final int WORD_NUMBER_NONE = 0;
}
