package application.bootstrap.lawpipeline;

import engine.root.EngineSetting;

public class LawSetting {

    /*
     * Every constant the law pipeline owns: the keys of crime files, the crimes the engine itself charges, how news of
     * one travels and what paying or defying it means.
     */

    // Crime Loader
    public static final String CRIME_KEY_CRIMES = "crimes";
    public static final String CRIME_KEY_NAME = "name";

    // Crime Builder
    public static final String CRIME_KEY_CHARGE = "charge";
    public static final String CRIME_KEY_FINE = "fine";
    public static final String CRIME_KEY_WORTH_SHARE = "worth_share";
    public static final String CRIME_KEY_REACH_BLOCKS = "reach_blocks";
    public static final String CRIME_KEY_REMEMBERED_DAYS = "remembered_days";
    public static final String CRIME_KEY_REGARD = "regard";

    // Crime Manager
    public static final String CRIME_THEFT = "theft";
    public static final String CRIME_ASSAULT = "assault";
    public static final String CRIME_MURDER = "murder";

    // Law Watch Branch
    public static final float LAW_WATCH_SECONDS = 0.5f;

    // Law News Branch
    public static final double LAW_PLACE_BLOCKS = 256.0;
    public static final double LAW_NEWS_BLOCKS_PER_DAY = 1500.0;
    public static final float LAW_NEWS_UNHEARD = -1f;
    public static final long LAW_OUTFIT_NONE = 0L;
    public static final double LAW_MISSED_DAYS_MIN = 0.3;
    public static final double LAW_MISSED_DAYS_SPAN = 1.2;
    public static final long LAW_MISSED_SALT = 0x71374491428A2F98L;
    public static final int LAW_RAID_KILLINGS = 5;

    // Law Fine Branch
    public static final float LAW_BANISHED_FINE_SCALE = 2f;
    public static final float LAW_BELIEF_BASE = 0.25f;
    public static final float LAW_BELIEF_SKILL_SHARE = 0.45f;
    public static final float LAW_BELIEF_REGARD_SHARE = 0.3f;
    public static final String LAW_BELIEF_TRADE = "diplomacy";
    public static final long LAW_BELIEF_SALT = 0x34E90C6CB5C0FBCFL;

    // Visits
    public static final long LAW_PLACE_NONE = EngineSetting.REGISTRY_RESERVED_ID;
}
