package application.bootstrap.itempipeline.tooltype;

public enum MaterialSource {

    /*
     * Where a settlement gets what a block needing a tool of a type is made
     * of when it mends one it has no rubble of. QUARRY digs it out of the
     * pit the settlement works nearby, WOODLOT fells it from the stand of
     * trees it cuts nearby, and BOUGHT buys it in, kept as coin spent.
     */

    QUARRY,
    WOODLOT,
    BOUGHT;

    // Values
    public static final MaterialSource[] VALUES = values();
}
