package application.bootstrap.historypipeline;

public final class HistorySetting {

    /*
     * Every constant of the history pipeline, grouped by class in the order the pipeline creates and runs its classes.
     */

    // History Builder
    public static final String HISTORY_KEY_HISTORIES = "histories";
    public static final String HISTORY_KEY_NAME = "name";
    public static final String HISTORY_KEY_RAISED_BY = "raised_by";
    public static final String HISTORY_KEY_AGE = "age";
    public static final String HISTORY_KEY_YEAR = "year";
    public static final String HISTORY_KEY_OBSCURITY_MIN = "obscurity_min";
    public static final String HISTORY_KEY_OBSCURITY_MAX = "obscurity_max";
    public static final String HISTORY_KEY_FACTS = "facts";
    public static final String HISTORY_KEY_ASPECTS = "aspects";
    public static final String HISTORY_KEY_DEPTH = "depth";
    public static final String HISTORY_KEY_TRUST = "trust";
    public static final String HISTORY_KEY_FACT = "fact";
    public static final String HISTORY_KEY_HALF = "half";
    public static final String HISTORY_KEY_HEARSAY = "hearsay";

    // History Told
    public static final String HISTORY_VALUE_AGO = "<ago>";
    public static final int HISTORY_AGO_ROUNDED_YEARS = 100;

    // History Obscurity
    public static final long HISTORY_OBSCURITY_SALT = 0x50E3A97C1F6B8D24L;

    // History Minds
    public static final String HISTORY_INTELLECT_ATTRIBUTE = "understanding";
    public static final long HISTORY_INTELLECT_SALT = 0x0B72F5C9D81E6A34L;
    public static final int HISTORY_INTELLECT_DRAWS = 3;
    public static final float HISTORY_INTELLECT_TRADE = 0.5f;
    public static final float HISTORY_STRAY = 0.2f;
    public static final float HISTORY_REACH_SPAN = 1f + HISTORY_STRAY;
    public static final float HISTORY_FADE_PER_YEAR = 0.0002f;
    public static final float[] HISTORY_SHORTFALLS = {0f, 0.24f, 0.1f, 0f};
}
