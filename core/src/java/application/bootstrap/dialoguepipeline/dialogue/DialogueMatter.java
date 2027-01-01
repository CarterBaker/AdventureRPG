package application.bootstrap.dialoguepipeline.dialogue;

public enum DialogueMatter {

    /*
     * The business that may stand between the two in a talk, which a condition may ask for under "matters" and rule out
     * under "not_matters". TRADE holds when the one replying keeps a shop that is open, CLOSED when it is shut. BILL
     * holds when the speaker carries goods of the shop it has not paid for, and SHORT when it has not the money to.
     * OFFER holds when the speaker set something down that the keeper would buy, UNWANTED when it would not, and YIELDS
     * when the keeper may still be moved on whichever price is being talked over, and STOLEN when what was set down is
     * known to have been stolen. CHARGED holds when the one replying may take a fine for what the speaker is known to
     * have done, DOUBTED when that is only suspected, BELIEVED when the speaker could talk it away, PENNILESS when it
     * cannot pay, and BANISHED when it refused to; WANTED holds when the one replying knows but has no say in it.
     * ROBBED, MENACED, LACKING, CRAVING and MESSAGE hold when the one replying is in need of something, by what the
     * need is. With one of them ASKED holds when it has asked the speaker already, READY when the speaker has what it
     * asked for or did what it asked, and SEEN_TO when somebody else has; AWAITED holds when the speaker was told to
     * bring the one replying word. KNOWN_WAY holds when the one replying knows the way to what the speaker just named.
     * RAISABLE holds when the one replying has a rank to give that the speaker has yet to be raised to, PROVEN when the
     * speaker has all it asks, and RAISED when it was given already. RULED holds when somebody rules where the two
     * stand and RULER when it is the one replying, SWORN when a kingdom holds that ground and CAPITAL when its crown
     * sits there, TAKEN when that ground changed hands lately, THRIVING when times there are good and STRUGGLING when
     * they are hard, and TOWN when the two stand in a town that has a name. FOR_SALE holds when the keeper would sell
     * the speaker its shop, DEAR when the speaker has not the money for it, OWNED when the shop, or land under the
     * ruler replying, is the speaker's already, and TAKINGS when something of its takings is waiting to be handed over.
     * WITNESS holds when the one replying saw the speaker do something it means to tell, BRIBABLE when it would keep
     * quiet for money and COWED when it would out of fear. YOUNG holds when the one replying is a child, ANSWERED when
     * it has said something in this talk already, MET when it has an opinion of the speaker to know it by, and NAMED
     * when it has given the speaker its name. The rest are of the moment: BUSY when the one replying has something in
     * hand, HURT when it is badly hurt, ARMED when the speaker has a weapon in hand and BLEEDING when the speaker
     * bleeds, DEATH when somebody lies dead before them, and RAINING, SNOWING, FOGGY, WINDY, COLD and HOT as the
     * weather is. KNOWS holds when the speaker asked about something of the world that the one replying knows of,
     * PARTLY when it knows of it but not what was asked, UNTAUGHT when it knows nothing of what was asked about,
     * HALF_KNOWN when it only half remembers, HEARSAY when it has only heard talk of it, and GUARDED when it knows but
     * would not tell the speaker. TEACHES holds when the one replying teaches a class, and with it PROVEN when the
     * speaker knows all that is taught there, OWNED when the speaker is enrolled and DEAR when it cannot pay.
     */

    TRADE,
    CLOSED,
    BILL,
    SHORT,
    OFFER,
    UNWANTED,
    YIELDS,
    STOLEN,
    CHARGED,
    DOUBTED,
    BELIEVED,
    PENNILESS,
    BANISHED,
    WANTED,
    ROBBED,
    MENACED,
    LACKING,
    CRAVING,
    MESSAGE,
    ASKED,
    READY,
    SEEN_TO,
    AWAITED,
    KNOWN_WAY,
    RAISABLE,
    PROVEN,
    RAISED,
    RULED,
    RULER,
    SWORN,
    CAPITAL,
    TAKEN,
    THRIVING,
    STRUGGLING,
    TOWN,
    FOR_SALE,
    DEAR,
    OWNED,
    TAKINGS,
    WITNESS,
    BRIBABLE,
    COWED,
    YOUNG,
    ANSWERED,
    MET,
    NAMED,
    BUSY,
    HURT,
    ARMED,
    BLEEDING,
    DEATH,
    RAINING,
    SNOWING,
    FOGGY,
    WINDY,
    COLD,
    HOT,
    KNOWS,
    PARTLY,
    UNTAUGHT,
    HALF_KNOWN,
    HEARSAY,
    GUARDED,
    TEACHES;

    // Values
    public static final DialogueMatter[] VALUES = values();

    // Accessible \\

    public long toMask() {
        return 1L << ordinal();
    }
}
