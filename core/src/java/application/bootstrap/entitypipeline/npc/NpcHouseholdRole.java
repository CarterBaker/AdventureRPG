package application.bootstrap.entitypipeline.npc;

public enum NpcHouseholdRole {

    /*
     * The place a resident holds in the home it lives in. HOLDER holds a
     * spot of its own, set by hand in a construct, with no household about
     * it. In a household, HEAD and MATE are the couple who keep the home now,
     * ELDER one of the couple who kept it before them, CHILD a child of the
     * couple keeping it, and KIN a grown brother or sister of the head who
     * has not yet left home.
     */

    HOLDER,
    HEAD,
    MATE,
    ELDER,
    CHILD,
    KIN;

    // Values
    public static final NpcHouseholdRole[] VALUES = values();
}
