package application.bootstrap.rankpipeline.holding;

import application.bootstrap.rankpipeline.RankSetting;

public enum LandVerdict {

    /*
     * Whether a being may take a piece of ground for its own, and what is said of it: FREE when it may, UNRULED when
     * nobody rules there to keep it, BUILT when a settlement or a road stands on it or too near, and HELD when some of
     * it belongs to somebody.
     */

    FREE(RankSetting.HOLDING_TEXT_FREE),
    UNRULED(RankSetting.HOLDING_TEXT_UNRULED),
    BUILT(RankSetting.HOLDING_TEXT_BUILT),
    HELD(RankSetting.HOLDING_TEXT_HELD);

    // Text
    private final String text;

    // Constructor \\

    LandVerdict(String text) {
        this.text = text;
    }

    // Accessible \\

    public String getText() {
        return text;
    }
}
