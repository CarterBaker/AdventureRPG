package application.bootstrap.entitypipeline.npc;

public enum NpcHouseholdRole {

    /*
     * The place a resident holds in the home it lives in. HOLDER holds a
     * spot of its own, set by hand in a construct, with no household about
     * it. In a household, HEAD and MATE are the couple who keep the home now,
     * ELDER one of the couple who kept it before them, CHILD a child of the
     * couple keeping it, and KIN a grown brother or sister of the head who
     * has not yet left home. One who left the home it was born in lives
     * where its living takes it: a LODGER with another family, a GUEST in an
     * inn's room, a VAGRANT at a commons without a roof of its own, a
     * SQUATTER in a home standing empty, or a STUDENT at a school. A VISITOR lives elsewhere and is
     * staying a few nights on a trip. A ROAMER keeps to no place at all: it is
     * wherever the living it roams has its way take it, or on the road between
     * two places on a trip.
     */

    HOLDER,
    HEAD,
    MATE,
    ELDER,
    CHILD,
    KIN,
    LODGER,
    GUEST,
    VAGRANT,
    SQUATTER,
    STUDENT,
    VISITOR,
    ROAMER;

    // Values
    public static final NpcHouseholdRole[] VALUES = values();
}
