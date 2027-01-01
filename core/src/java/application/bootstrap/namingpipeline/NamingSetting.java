package application.bootstrap.namingpipeline;

public class NamingSetting {

    /*
     * Every constant the naming pipeline owns: the key and the marks of naming files, the rule a name is drawn from,
     * and how a seed is stepped from one draw to the next.
     */

    // Naming Builder
    public static final String NAMING_KEY_RULES = "rules";
    public static final char NAMING_WORD_OPEN = '<';
    public static final char NAMING_WORD_CLOSE = '>';

    // Naming Manager
    public static final String NAMING_RULE_NAME = "name";
    public static final long NAMING_SEED_STEP = 0x9E3779B97F4A7C15L;

    // Naming Draw
    public static final int NAMING_TEXT_CAPACITY = 48;
}
