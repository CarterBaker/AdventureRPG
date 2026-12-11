package application.bootstrap.worldpipeline.worlditem;

public enum WorldItemOrigin {

    /*
     * How an item came to stand in the world, which decides what the world's
     * saves keep of it. GENERATED was stood by generation, as a construct
     * furnishes, and is derived again on every load: only a player taking it
     * or changing what it holds is kept. PLACED was set down in play and is
     * kept whole until the formulas say someone took it. DERIVED was stood
     * for a household, as its ledger keeps it: only what a player changed in
     * what it holds is kept.
     */

    GENERATED,
    PLACED,
    DERIVED;

    // Values
    public static final WorldItemOrigin[] VALUES = values();
}
