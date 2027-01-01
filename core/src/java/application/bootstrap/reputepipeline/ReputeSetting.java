package application.bootstrap.reputepipeline;

public class ReputeSetting {

    /*
     * Every constant the repute pipeline owns: the keys of guise files, how word of a player travels, how a face is
     * known and a guise believed, who is worth a poster and what one shows, and the names encounters call its facts and
     * effects by.
     */

    // Guise Builder
    public static final String GUISE_KEY_WORN = "worn";
    public static final String GUISE_KEY_TRUST = "trust";
    public static final String GUISE_KEY_IMPOSTOR_CHANCE = "impostor_chance";
    public static final String GUISE_KEY_PROFESSION = "profession";
    public static final String GUISE_KEY_RIGHTFUL = "rightful";
    public static final String GUISE_KEY_CRIME = "crime";
    public static final String GUISE_KEY_IMPOSTORS = "impostors";
    public static final String GUISE_KEY_OUTFIT = "outfit";

    // Repute Renown Branch
    public static final double RENOWN_PLACE_BLOCKS = 256.0;
    public static final double RENOWN_DAYS = 180.0;
    public static final float RENOWN_HALF_KNOWN = 40f;
    public static final float RENOWN_REACH_BLOCKS = 800f;
    public static final float RENOWN_REACH_SCALE = 120f;

    // Repute Look Branch
    public static final float LOOK_COVERED_MIN = 0.45f;
    public static final long LOOK_OUTFIT_NONE = 0L;
    public static final long LOOK_OUTFIT_SEED = 0xCBF29CE484222325L;

    // Repute Face Branch
    public static final float FACE_POSTER_KNOWN = 0.75f;
    public static final float FACE_COVER_SHARE = 0.92f;
    public static final float FACE_FAMILIAR_AFFINITY = 25f;
    public static final long FACE_SALT = 0x1F83D9ABFB41BD6BL;
    public static final long GUISE_SALT = 0x5BE0CD19137E2179L;
    public static final float GUISE_DOUBT_SCALE = 0.45f;
    public static final int GUISE_DOUBT_LEVEL = 4;

    // Repute Bounty Branch
    public static final int BOUNTY_FINE_MIN = 120;
    public static final String POSTER_HAIR_COLOR = "hair";
    public static final String[] POSTER_FACES = { "man", "woman" };
    public static final String POSTER_COVERED = "covered";
    public static final String POSTER_BARE = "bare";
    public static final float[] POSTER_HAIR_LIGHTS = { 0.22f, 0.5f };
    public static final String[] POSTER_HAIRS = { "dark", "brown", "fair" };
    public static final int[] POSTER_SUM_SILVERS = { 250, 800 };
    public static final String[] POSTER_SUMS = { "small", "fair", "great" };

    // Repute Manager
    public static final long GUISE_IMPOSTOR_SALT = 0xA54FF53A5F1D36F1L;

    // Repute Fact Branch
    public static final String FACT_FAME = "fame";
    public static final String FACT_KNOWN = "known";
    public static final String FACT_NAME_TOLD = "name_told";
    public static final String FACT_FACE_HIDDEN = "face_hidden";
    public static final String FACT_GUISE = "guise";
    public static final String FACT_GUISE_RIGHTFUL = "guise_rightful";
    public static final String FACT_GUISE_BELIEVED = "guise_believed";
    public static final String FACT_BEING_GUISE = "being_guise";
    public static final String FACT_BOUNTY = "bounty";
    public static final String FACT_BOUNTY_DUE = "bounty_due";
    public static final String FACT_BEING_WANTED = "being_wanted";

    // Repute Effect Branch
    public static final String EFFECT_SPREAD_WORD = "spread_word";
    public static final String EFFECT_CHARGE_GUISE = "charge_guise";
    public static final String EFFECT_PAY_BOUNTY = "pay_bounty";
    public static final String EFFECT_UNMASK = "unmask";
}
