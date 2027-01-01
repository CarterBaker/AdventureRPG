package application.bootstrap.rankpipeline;

public class RankSetting {

    /*
     * Every constant the rank pipeline owns: the keys of rank files, and what a shop or a piece of land asks of whoever
     * buys it and brings in.
     */

    // Rank Loader
    public static final String RANK_KEY_RANKS = "ranks";
    public static final String RANK_KEY_NAME = "name";

    // Rank Builder
    public static final String RANK_KEY_CALLED = "called";
    public static final String RANK_KEY_ASKED = "asked";
    public static final String RANK_KEY_DEED = "deed";
    public static final String RANK_KEY_PROFESSION = "profession";
    public static final String RANK_KEY_EACH = "each";
    public static final String RANK_KEY_REGARD_MIN = "regard_min";
    public static final String RANK_KEY_TRUST = "trust";
    public static final String RANK_KEY_TESTS = "tests";
    public static final String RANK_KEY_WANTING = "wanting";

    // Land Verdict
    public static final String HOLDING_TEXT_FREE = "%s: make this ground yours.";
    public static final String HOLDING_TEXT_UNRULED = "Nobody rules this ground. The paper means nothing here.";
    public static final String HOLDING_TEXT_BUILT = "Too near somebody's house or road.";
    public static final String HOLDING_TEXT_HELD = "Some of this ground is already owned.";

    // Holding Manager
    public static final float HOLDING_REGARD_MIN = 30f;
    public static final double HOLDING_YIELD_SHARE = 0.015;
    public static final float HOLDING_PLENTY_BASE = 0.5f;
    public static final double HOLDING_YIELD_DAYS_MAX = 30.0;
}
