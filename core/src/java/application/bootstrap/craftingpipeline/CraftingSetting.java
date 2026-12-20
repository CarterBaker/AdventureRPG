package application.bootstrap.craftingpipeline;

public class CraftingSetting {

    /*
     * Every constant the crafting pipeline owns: recipe keys, requirements and discovery.
     */

    // Recipe Builder
    public static final String RECIPE_KEY_STATION = "station";
    public static final String RECIPE_KEY_DISPLAY_NAME = "display_name";
    public static final String RECIPE_KEY_SECTION = "section";
    public static final String RECIPE_KEY_UNLOCKS = "unlocks";

    // Recipes
    public static final String RECIPE_SECTION_NONE = "";

    // Requirements
    public static final String REQUIREMENT_FORMAT_DEED = "%s  x%d";
    public static final String REQUIREMENT_FORMAT_DISCOVERED = "Discovered %s";
    public static final String REQUIREMENT_FORMAT_DISCOVERED_COUNT = "Discovered %s  x%d";
    public static final String REQUIREMENT_FORMAT_LEVEL = "Level %d";
    public static final String REQUIREMENT_FORMAT_MORALITY_MAX = "Morality %d or less";
    public static final String REQUIREMENT_FORMAT_MORALITY_MIN = "Morality %d or more";
    public static final String REQUIREMENT_FORMAT_MORALITY_RANGE = "Morality %d to %d";
    public static final String REQUIREMENT_FORMAT_PROFESSION = "Unlocked %s";
    public static final String REQUIREMENT_FORMAT_PROFICIENCY = "%s %d";
    public static final String REQUIREMENT_SEPARATOR = ", ";
    public static final String REQUIREMENT_TEXT_GRANTED = "Granted in the world";
    public static final String REQUIREMENT_TEXT_OR = " or ";
    public static final float NPC_TRADE_GROWTH_PER_LEVEL = 0.05f;

    // Discovery
    public static final int DISCOVERY_DEFAULT_COUNT = 1;
    public static final String DISCOVERY_PREFIX_CONSTRUCT = "construct/";
    public static final String DISCOVERY_PREFIX_LAYOUT = "layout/";
    public static final char DISCOVERY_SEPARATOR = '/';
}
