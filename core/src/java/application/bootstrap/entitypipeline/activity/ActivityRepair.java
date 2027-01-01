package application.bootstrap.entitypipeline.activity;

public enum ActivityRepair {

    /*
     * Which stage of mending a building an activity is kept for, in the order
     * a day of it runs. HIRE is whoever lives there going to ask a hand for
     * help, COLLECT the pieces that came down being picked up about it, GATHER
     * the material it is made of being fetched, and MEND the blocks being set
     * back one after another. NONE is every activity that is no part of it.
     */

    NONE,
    HIRE,
    COLLECT,
    GATHER,
    MEND;

    // Values
    public static final ActivityRepair[] VALUES = values();
}
