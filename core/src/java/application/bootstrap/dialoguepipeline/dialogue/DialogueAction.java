package application.bootstrap.dialoguepipeline.dialogue;

public enum DialogueAction {

    /*
     * What a reply does in the world besides being said, named by a reply's "action". NONE only speaks, LEAVE ends the
     * talk, ATTACK turns the one replying on whoever spoke, FLEE sends it running from them, RENAME has it call
     * whoever spoke by the name they gave, and INTRODUCE gives them its own. The rest settle the trade between the
     * two: BROWSE opens the keeper's list of goods, PAY takes what the speaker owes, HAGGLE brings the price talked
     * over to the keeper's next word, ACCEPT buys what the speaker set down, and REFUSE leaves it theirs. ATONE takes
     * the fine for what the speaker did, DISMISS lets a suspicion go, and DEFY banishes a speaker that will not pay.
     * ASK has the speaker write down what it was asked for, RECEIVE takes what it brought for what was promised,
     * RECEIVE_GIFT takes it as a gift, and MISS strikes out what somebody else has seen to. RAISE raises the speaker
     * to the rank talked of, SELL_SHOP sells it the keeper's shop, and HAND_TAKINGS hands over what its shop or its
     * land brought in. BRIBE pays a witness to keep quiet, and HUSH has one keep quiet out of fear. ENCOUNTER carries
     * out what the answer it replies to comes to in the encounter the two are in. ENROL pays for the rest of a term
     * and takes the speaker into the class.
     */

    NONE,
    LEAVE,
    ATTACK,
    FLEE,
    RENAME,
    INTRODUCE,
    BROWSE,
    PAY,
    HAGGLE,
    ACCEPT,
    REFUSE,
    ATONE,
    DISMISS,
    DEFY,
    ASK,
    RECEIVE,
    RECEIVE_GIFT,
    MISS,
    RAISE,
    SELL_SHOP,
    HAND_TAKINGS,
    BRIBE,
    HUSH,
    ENCOUNTER,
    ENROL;

    // Values
    public static final DialogueAction[] VALUES = values();
}
