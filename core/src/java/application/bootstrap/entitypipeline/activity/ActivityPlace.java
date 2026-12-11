package application.bootstrap.entitypipeline.activity;

public enum ActivityPlace {

    /*
     * Where an activity is kept. HOME is a spot of the place a being lives at,
     * drawn by its identity, BED the spot it sleeps at there, PARENTS_BED the
     * spot one of the two who bore it sleeps at, ABOUT a point drawn about
     * where it lives within its wander reach, WORK the workplace its identity
     * draws among those within reach that its NPC works at, INN an inn
     * within reach and COMMONS a commons within reach, each drawn the same.
     */

    HOME,
    BED,
    PARENTS_BED,
    ABOUT,
    WORK,
    INN,
    COMMONS;

    // Values
    public static final ActivityPlace[] VALUES = values();
}
