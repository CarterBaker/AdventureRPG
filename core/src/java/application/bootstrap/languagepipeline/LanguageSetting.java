package application.bootstrap.languagepipeline;

public class LanguageSetting {

    /*
     * Every constant the language pipeline owns: the language file's keys, the layout of a model's weights, the tokens
     * a sentence is cut into, the memory of a conversation and how the next word is drawn.
     */

    // Language Loader
    public static final String LANGUAGE_PATH = "languages";

    // Language Builder
    public static final String LANGUAGE_KEY_LAYERS = "layers";
    public static final String LANGUAGE_KEY_WIDTH = "width";
    public static final String LANGUAGE_KEY_HIDDEN_WIDTH = "hidden_width";
    public static final String LANGUAGE_KEY_HEADS = "heads";
    public static final String LANGUAGE_KEY_KEY_HEADS = "key_heads";
    public static final String LANGUAGE_KEY_NORM_EPSILON = "norm_epsilon";
    public static final String LANGUAGE_KEY_ROTATION_BASE = "rotation_base";
    public static final String LANGUAGE_KEY_TOKEN_LENGTHS = "token_lengths";
    public static final String LANGUAGE_KEY_TOKEN_BYTES = "token_bytes";
    public static final String LANGUAGE_KEY_MERGES = "merges";
    public static final String LANGUAGE_KEY_FIRST_MERGED = "first_merged";
    public static final String LANGUAGE_KEY_TURN_OPEN = "turn_open";
    public static final String LANGUAGE_KEY_TURN_CLOSE = "turn_close";
    public static final String LANGUAGE_KEY_WEIGHTS = "weights";
    public static final int LANGUAGE_PANEL_ROWS = 16;
    public static final int LANGUAGE_GROUP_WIDTH = 32;
    public static final int LANGUAGE_PANEL_BLOCK_BYTES = 288;
    public static final int LANGUAGE_LAYER_TENSORS = 9;
    public static final int LANGUAGE_TENSOR_QUERY = 1;
    public static final int LANGUAGE_TENSOR_KEY = 2;
    public static final int LANGUAGE_TENSOR_VALUE = 3;
    public static final int LANGUAGE_TENSOR_ATTENTION_OUTPUT = 4;
    public static final int LANGUAGE_TENSOR_GATE = 6;
    public static final int LANGUAGE_TENSOR_UP = 7;
    public static final int LANGUAGE_TENSOR_DOWN = 8;
    public static final int LANGUAGE_CLOSING_TENSORS = 2;
    public static final int LANGUAGE_BYTE_VALUES = 256;
    public static final int LANGUAGE_BYTE_MASK = 0xFF;
    public static final int LANGUAGE_MERGE_TOKENS = 2;
    public static final int LANGUAGE_MERGE_SHIFT = 32;
    public static final long LANGUAGE_MERGE_MASK = 0xFFFFFFFFL;
    public static final int LANGUAGE_ROTATION_AXES = 2;
    public static final char LANGUAGE_SAYABLE_FIRST = ' ';
    public static final char LANGUAGE_SAYABLE_LAST = '~';

    // Language Token Branch
    public static final int LANGUAGE_PIECE_BYTES_MAX = 1024;
    public static final String[] LANGUAGE_CONTRACTIONS = { "'s", "'t", "'re", "'ve", "'m", "'ll", "'d" };
    public static final String LANGUAGE_LINE_BREAK = "\n";
    public static final String LANGUAGE_ROLE_SYSTEM = "system\n";
    public static final String LANGUAGE_ROLE_USER = "user\n";
    public static final String LANGUAGE_ROLE_ASSISTANT = "assistant\n";

    // Language Talk Instance
    public static final int LANGUAGE_CONTEXT_TOKENS = 640;
    public static final int LANGUAGE_SPEECH_LETTERS_MAX = 210;

    // Language Adapter Struct
    public static final int LANGUAGE_ADAPTER_RANK = 8;
    public static final float LANGUAGE_ADAPTER_SPREAD = 0.02f;
    public static final int[] LANGUAGE_ADAPTED_TENSORS = {
            LANGUAGE_TENSOR_QUERY,
            LANGUAGE_TENSOR_KEY,
            LANGUAGE_TENSOR_VALUE,
            LANGUAGE_TENSOR_ATTENTION_OUTPUT,
            LANGUAGE_TENSOR_GATE,
            LANGUAGE_TENSOR_UP,
            LANGUAGE_TENSOR_DOWN };

    // Language Learning Instance
    public static final int LANGUAGE_TAUGHT_LAYERS = 4;
    public static final int LANGUAGE_KEPT_TOKENS_MAX = 65536;

    // Language Learner Instance
    public static final int LANGUAGE_LESSON_TOKENS_MAX = 512;
    public static final int LANGUAGE_TARGET_NONE = -1;

    // Language Think Branch
    public static final String LANGUAGE_THREAD_NAME = "Language";
    public static final int LANGUAGE_PASS_TOKENS = 32;
    public static final int LANGUAGE_TURN_TOKENS_RESERVED = 288;
    public static final int LANGUAGE_REPLY_TOKENS_MAX = 64;
    public static final float LANGUAGE_TEMPERATURE = 0.1f;
    public static final float LANGUAGE_SPREAD_DEPTH = 12f;
    public static final float LANGUAGE_SHARE_MIN = 0.1f;
    public static final float LANGUAGE_REPEAT_COST = 0.6f;
    public static final int LANGUAGE_PHRASE_TOKENS = 3;
    public static final float LANGUAGE_PHRASE_COST = 6f;
    public static final int LANGUAGE_ROLL_SHIFT_FIRST = 12;
    public static final int LANGUAGE_ROLL_SHIFT_SECOND = 25;
    public static final int LANGUAGE_ROLL_SHIFT_THIRD = 27;
    public static final long LANGUAGE_ROLL_MULTIPLIER = 0x2545F4914F6CDD1DL;
    public static final int LANGUAGE_ROLL_OUTPUT_SHIFT = 40;
    public static final float LANGUAGE_ROLL_SCALE = 0x1p-24f;
    public static final String LANGUAGE_SENTENCE_ENDS = ".!?";

    // Language Taught Branch
    public static final String LANGUAGE_TAUGHT_PATH = "taught";
    public static final String LANGUAGE_KEY_TAUGHT_BESIDE = "beside";
    public static final String LANGUAGE_KEY_TAUGHT_WEIGHTS = "weights";

    // Language Learn Branch
    public static final String LANGUAGE_LEARNING_THREAD_NAME = "LanguageLearning";
    public static final int LANGUAGE_LEARNERS = 4;
    public static final int LANGUAGE_STEP_TALKS = LANGUAGE_LEARNERS;
    public static final int LANGUAGE_LESSON_ROUNDS = 8;
    public static final int LANGUAGE_REHEARSED_TALKS_MIN = 36;
    public static final int LANGUAGE_REHEARSED_TURNS = 2;
    public static final long LANGUAGE_COURSE_SEED = 1L;
    public static final float LANGUAGE_LEARN_RATE = 0.001f;
    public static final int LANGUAGE_WARM_STEPS = 8;
    public static final float LANGUAGE_AVERAGE_KEEP = 0.9f;
    public static final float LANGUAGE_SQUARE_AVERAGE_KEEP = 0.99f;
    public static final float LANGUAGE_LEARN_EPSILON = 1e-8f;
    public static final float LANGUAGE_GRADIENT_LENGTH_MAX = 1f;
}
