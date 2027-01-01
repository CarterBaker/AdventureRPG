package application.bootstrap.lorepipeline;

public final class LoreSetting {

    /*
     * Every constant of the lore pipeline, grouped by class in the order the pipeline creates and runs its classes.
     */

    // Aspect Builder
    public static final String ASPECT_KEY_ASPECTS = "aspects";
    public static final String ASPECT_KEY_NAME = "name";
    public static final String ASPECT_KEY_RAISED_BY = "raised_by";

    // Lore Builder
    public static final String LORE_KEY_LORES = "lores";
    public static final String LORE_KEY_NAME = "name";
    public static final String LORE_KEY_RAISED_BY = "raised_by";
    public static final String LORE_KEY_PROFESSIONS = "professions";
    public static final String LORE_KEY_CRIME = "crime";
    public static final String LORE_KEY_FACTS = "facts";
    public static final String LORE_KEY_ASPECT = "aspect";
    public static final String LORE_KEY_FACT = "fact";

    // Aspects
    public static final String LORE_ASPECT_WHAT = "what";
    public static final String LORE_ASPECT_MAKE = "make";
    public static final String LORE_ASPECT_WORTH = "worth";
    public static final String LORE_ASPECT_FIND = "find";
    public static final String LORE_ASPECT_USE = "use";
    public static final String LORE_ASPECT_DANGER = "danger";
    public static final String LORE_ASPECT_HOW = "how";

    // Phrases
    public static final int LORE_TEXT_MAX_WORDS = 96;
    public static final int LORE_PHRASE_MAX_WORDS = 5;
    public static final int LORE_CARRIED_MAX_WORDS = 2;
    public static final char LORE_PLURAL_ENDING = 's';
    public static final String[] LORE_CARRYING_WORDS = {
            "it", "its", "that", "one", "them", "em", "those", "these", "they"};

    // Subjects
    public static final int LORE_SOURCE_WRITTEN = 0;
    public static final int LORE_SOURCE_ITEMS = 1;
    public static final int LORE_SOURCE_PROFESSIONS = 2;
    public static final int LORE_SOURCE_WORLDS = 3;
    public static final int LORE_SOURCE_HISTORY = 4;
    public static final int LORE_SOURCE_COUNT = 5;
    public static final long LORE_SUBJECT_NONE = -1L;
    public static final int LORE_SUBJECT_SOURCE_SHIFT = 32;

    // Told Facts
    public static final char LORE_FACT_SEPARATOR = ' ';
    public static final char LORE_FACT_CLOSE = '.';
    public static final String LORE_LIST_SEPARATOR = ", ";
    public static final String LORE_LIST_LAST = " and ";
    public static final String LORE_DESCRIPTION_OPENING = ": ";

    // Told Names
    public static final String LORE_VOWELS = "aeiou";
    public static final String LORE_ARTICLE = "a ";
    public static final String LORE_ARTICLE_VOWEL = "an ";
    public static final String LORE_PLURAL_LONG_LETTERS = "xh";
    public static final String LORE_PLURAL_LONG = "es";
    public static final char LORE_PLURAL_TURNED_LETTER = 'y';
    public static final String LORE_PLURAL_TURNED = "ies";
    public static final int LORE_PLURAL_TURNED_MIN_LETTERS = 2;
    public static final String[] LORE_UNCOUNTED_WORDS = {
            "flour", "charcoal", "cloth", "leather", "glass", "thread", "tallow", "gunpowder", "silicon", "resin",
            "water", "timber", "sand", "clay", "wool", "dye", "sugar", "rope"};

    // Told Items
    public static final String LORE_ITEM_MADE_OF = " is made of ";
    public static final String LORE_ITEM_MADE_AT = ", at the ";
    public static final String LORE_ITEM_TRADE = "Making it is ";
    public static final String LORE_ITEM_TRADE_KNOWN_BY = " work, and ";
    public static final String LORE_ITEM_TRADE_KNOWS = " would know how.";
    public static final String LORE_ITEM_TRADE_ALONE = " work.";
    public static final String LORE_ITEM_WORTH = "It is worth about ";
    public static final String LORE_ITEM_WORTH_COIN = " silver.";
    public static final String LORE_ITEM_SOLD_AT = "It is sold at the ";
    public static final String LORE_ITEM_USED_FOR = "It is used for making ";
    public static final int LORE_ITEM_LISTED_MAX = 3;

    // Told Crimes
    public static final String LORE_CRIME_CHARGE = "For ";
    public static final String LORE_CRIME_FINE = " the fine is ";
    public static final String LORE_CRIME_COIN = " silver";
    public static final String LORE_CRIME_WORTH = " and the worth of what was taken";
    public static final String LORE_CRIME_REMEMBERED = "It is remembered for ";
    public static final String LORE_CRIME_DAYS = " days.";

    // Told Worlds
    public static final String LORE_WORLD_KNOWN_AS = "space";
    public static final String LORE_WORLD_BREATHER_SPECIES = "Human";
    public static final String LORE_WORLD_ROUND = " is a world that goes round the ";
    public static final String LORE_WORLD_MOON = " is a moon of ";
    public static final String LORE_WORLD_MOON_HERE = "this world";
    public static final String LORE_WORLD_HAS = " and has ";
    public static final String LORE_WORLD_MOONS = " moon";
    public static final String LORE_WORLD_MOONS_MORE = " among them";
    public static final int LORE_WORLD_MOONS_LISTED_MAX = 4;
    public static final String LORE_WORLD_AIRLESS = "There is no air a person can breathe.";
    public static final String LORE_WORLD_WARMTH = "It is ";
    public static final String LORE_WORLD_CHOKING = " there, and there is no air a person can breathe.";
    public static final String LORE_WORLD_BREATHABLE = " there, and there is air a person can breathe.";
    public static final float[] LORE_WORLD_WARMTH_KELVIN = {200f, 262f, 305f, 340f, 600f};
    public static final String[] LORE_WORLD_WARMTH_NAMES = {
            "killing cold", "bitterly cold", "mild", "hot", "burning hot", "hot enough to melt lead"};
    public static final String LORE_WORLD_PULL = "You would weigh ";
    public static final float LORE_WORLD_PULL_PARTS = 100f;
    public static final String LORE_WORLD_PULL_SHARE = " parts in 100 of what you weigh here.";
}
