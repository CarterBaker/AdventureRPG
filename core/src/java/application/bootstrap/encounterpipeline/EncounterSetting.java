package application.bootstrap.encounterpipeline;

public class EncounterSetting {

    /*
     * Every constant the encounter pipeline owns: the keys of encounter files, how a being goes about one, how they are
     * drawn and spaced, and the names data calls the facts and effects declared here by.
     */

    // Encounter Builder
    public static final String ENCOUNTER_KEY_BEGINS = "begins";
    public static final String ENCOUNTER_KEY_CHANCE = "chance";
    public static final String ENCOUNTER_KEY_DAYS = "days";
    public static final String ENCOUNTER_KEY_REST_DAYS = "rest_days";
    public static final String ENCOUNTER_KEY_OPENING = "opening";
    public static final String ENCOUNTER_KEY_REMEMBERED_DAYS = "remembered_days";
    public static final String ENCOUNTER_KEY_RANK = "rank";
    public static final String ENCOUNTER_KEY_URGENT = "urgent";
    public static final String ENCOUNTER_KEY_LEANS = "leans";
    public static final String ENCOUNTER_KEY_REACH_BLOCKS = "reach_blocks";
    public static final String ENCOUNTER_KEY_APPROACH = "approach";
    public static final String ENCOUNTER_KEY_PATIENCE_SECONDS = "patience_seconds";
    public static final String ENCOUNTER_KEY_IGNORED = "ignored";
    public static final String ENCOUNTER_KEY_WHO = "who";
    public static final String ENCOUNTER_KEY_NPCS = "npcs";
    public static final String ENCOUNTER_KEY_NOT_NPCS = "not_npcs";
    public static final String ENCOUNTER_KEY_PROFESSIONS = "professions";
    public static final String ENCOUNTER_KEY_AGE = "age";
    public static final String ENCOUNTER_KEY_FACTS = "facts";
    public static final String ENCOUNTER_KEY_FACT = "fact";
    public static final String ENCOUNTER_KEY_OF = "of";
    public static final String ENCOUNTER_KEY_IS = "is";
    public static final String ENCOUNTER_KEY_MIN = "min";
    public static final String ENCOUNTER_KEY_MAX = "max";
    public static final String ENCOUNTER_KEY_EFFECTS = "effects";
    public static final String ENCOUNTER_KEY_EFFECT = "effect";
    public static final String ENCOUNTER_KEY_AMOUNT = "amount";
    public static final String ENCOUNTER_KEY_ANSWERS = "answers";
    public static final String ENCOUNTER_KEY_NAME = "name";
    public static final String ENCOUNTER_KEY_SAYS = "says";
    public static final String ENCOUNTER_KEY_INTENTS = "intents";
    public static final String ENCOUNTER_KEY_ENDS = "ends";
    public static final String ENCOUNTER_KEY_STAYS = "stays";
    public static final String ENCOUNTER_KEY_NEXT = "next";
    public static final String ENCOUNTER_NONE = "";
    public static final String ENCOUNTER_REPLY_SEPARATOR = "/";
    public static final float ENCOUNTER_REACH_BLOCKS = 12f;
    public static final float ENCOUNTER_PATIENCE_SECONDS = 25f;
    public static final float ENCOUNTER_FACT_SO_MIN = 0.5f;
    public static final float ENCOUNTER_FACT_NOT_SO_MAX = 0.49f;

    // Encounter Draw Branch
    public static final long ENCOUNTER_PHASE_SALT = 0x3C6EF372FE94F82BL;
    public static final long ENCOUNTER_DRAW_SALT = 0x510E527FADE682D1L;
    public static final long ENCOUNTER_WINDOW_MIX = 0x9E3779B97F4A7C15L;

    // Encounter Meeting Branch
    public static final float ENCOUNTER_COMING_SECONDS = 20f;
    public static final double ENCOUNTER_QUIET_SECONDS = 150.0;

    // Encounter Memory Branch
    public static final double ENCOUNTER_NEVER_DAYS = -1.0;
    public static final int ENCOUNTER_ANSWER_SHIFT = 8;
    public static final int ENCOUNTER_ANSWER_MASK = (1 << ENCOUNTER_ANSWER_SHIFT) - 1;

    // Person Fact Branch
    public static final String FACT_REGARD = "regard";
    public static final String FACT_OPINION = "opinion";
    public static final String FACT_TRAIT = "trait";
    public static final String FACT_MOOD = "mood";
    public static final String FACT_RELATION = "relation";
    public static final String FACT_LEVEL = "level";
    public static final String FACT_AGE_YEARS = "age_years";
    public static final String FACT_BEING_HEALTH = "being_health";
    public static final String FACT_BEING_MORALITY = "being_morality";
    public static final String FACT_HAS_MATE = "has_mate";
    public static final String FACT_MOURNED_DAYS = "mourned_days";
    public static final String FACT_ROLE = "role";
    public static final String FACT_HAS_HOME = "has_home";
    public static final String FACT_ROAMING = "roaming";
    public static final String FACT_SAME_GENDER = "same_gender";

    // Player Fact Branch
    public static final String FACT_PLAYER_LEVEL = "player_level";
    public static final String FACT_LEVEL_LEAD = "level_lead";
    public static final String FACT_PLAYER_HEALTH = "player_health";
    public static final String FACT_PLAYER_MORALITY = "player_morality";
    public static final String FACT_PLAYER_PROFESSION = "player_profession";
    public static final String FACT_PLAYER_WAS = "player_was";
    public static final String FACT_TRADE_SKILL = "trade_skill";
    public static final String FACT_DEEDS = "deeds";
    public static final String FACT_WEARS = "wears";
    public static final String FACT_HOLDS = "holds";
    public static final String FACT_WORN_WORTH = "worn_worth";

    // Purse Fact Branch
    public static final String FACT_MONEY = "money";
    public static final String FACT_CARRIES = "carries";
    public static final String FACT_STOLEN_GOODS = "stolen_goods";

    // Law Fact Branch
    public static final String FACT_CHARGED = "charged";
    public static final String FACT_FINE = "fine";
    public static final String FACT_BANISHED = "banished";
    public static final String FACT_WRONGED = "wronged";

    // Moment Fact Branch
    public static final String FACT_HOUR = "hour";
    public static final String FACT_MATTER = "matter";
    public static final String FACT_IN_SETTLEMENT = "in_settlement";
    public static final String FACT_OTHERS_NEAR = "others_near";
    public static final float FACT_NEAR_BLOCKS = 12f;
    public static final double FACT_DAY_HOURS = 24.0;

    // Encounter Fact Branch
    public static final String FACT_DAYS_SINCE = "days_since";
    public static final String FACT_ANSWERED = "answered";
    public static final String FACT_ANSWERED_MATE = "answered_mate";
    public static final String FACT_ANSWERED_OTHERS = "answered_others";

    // Regard Effect Branch
    public static final String EFFECT_REGARD = "regard";
    public static final String EFFECT_MOOD = "mood";
    public static final String EFFECT_DEED = "deed";
    public static final String EFFECT_GIVE_NAME = "give_name";
    public static final String EFFECT_LEARN_NAME = "learn_name";
    public static final String EFFECT_WOUND = "wound";
    public static final String EFFECT_HEAL = "heal";

    // Purse Effect Branch
    public static final String EFFECT_PAY_PLAYER = "pay_player";
    public static final String EFFECT_TAKE_MONEY = "take_money";
    public static final String EFFECT_TAKE_MONEY_SHARE = "take_money_share";
    public static final String EFFECT_GIVE_ITEM = "give_item";
    public static final String EFFECT_TAKE_ITEM = "take_item";
    public static final String EFFECT_SEIZE = "seize";

    // Law Effect Branch
    public static final String EFFECT_CHARGE = "charge";
    public static final String EFFECT_SUSPECT = "suspect";
    public static final String EFFECT_ATONE = "atone";
    public static final String EFFECT_DISMISS = "dismiss";
    public static final String EFFECT_DEFY = "defy";

    // Action Effect Branch
    public static final String EFFECT_ATTACK = "attack";
    public static final String EFFECT_FLEE = "flee";
}
