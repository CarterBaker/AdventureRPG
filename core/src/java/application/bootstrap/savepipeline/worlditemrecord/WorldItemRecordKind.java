package application.bootstrap.savepipeline.worlditemrecord;

public enum WorldItemRecordKind {

    /*
     * What the world's saves keep of one item a player changed. TAKEN is an
     * item generation stands that a player took, never stood again; CHANGED
     * is an item generation or a household stands whose real item a player
     * opened, its state kept and laid back over it; PLACED is an item set
     * down in play, kept whole until the day it is taken by someone, by
     * formula.
     */

    TAKEN,
    CHANGED,
    PLACED;

    // Values
    public static final WorldItemRecordKind[] VALUES = values();
}
