package application.bootstrap.questpipeline;

public final class QuestSetting {

    /*
     * Every constant of the quest pipeline, grouped by class in the order the pipeline creates and runs its classes.
     */

    // Need Loader
    public static final String NEED_KEY_NEEDS = "needs";
    public static final String NEED_KEY_NAME = "name";

    // Need Builder
    public static final String NEED_KEY_SOURCE = "source";
    public static final String NEED_KEY_CHANCE = "chance";
    public static final String NEED_KEY_DAYS = "days";
    public static final String NEED_KEY_REACH_BLOCKS = "reach_blocks";
    public static final String NEED_KEY_PAY = "pay";
    public static final String NEED_KEY_WORTH_SHARE = "worth_share";
    public static final String NEED_KEY_REGARD = "regard";
    public static final String NEED_KEY_REGARD_MIN = "regard_min";
    public static final String NEED_KEY_SUBJECT_CALLED = "subject_called";
    public static final String NEED_KEY_THINGS = "things";
    public static final String NEED_KEY_CALLED = "called";
    public static final String NEED_KEY_ITEM = "item";
    public static final float NEED_DEFAULT_REGARD_MIN = -20f;
    public static final String NEED_DEFAULT_SUBJECT_CALLED = "";

    // Landmark Loader
    public static final String LANDMARK_KEY_LANDMARKS = "landmarks";
    public static final String LANDMARK_KEY_NAME = "name";

    // Landmark Builder
    public static final String LANDMARK_KEY_CALLED = "called";
    public static final String LANDMARK_KEY_ASKED = "asked";
    public static final String LANDMARK_KEY_CONSTRUCTS = "constructs";

    // Quest Manager
    public static final float QUEST_GIFT_REGARD_SCALE = 2f;
    public static final double QUEST_RECALLED_DAYS = 1.0;
    public static final double QUEST_FORGOTTEN_DAYS = 30.0;
    public static final int QUEST_CLOSED_MAX = 40;
    public static final double QUEST_DAY_NEVER = Double.POSITIVE_INFINITY;
}
