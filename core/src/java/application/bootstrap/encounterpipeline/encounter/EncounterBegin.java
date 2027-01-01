package application.bootstrap.encounterpipeline.encounter;

public enum EncounterBegin {

    /*
     * How an encounter begins. MEETING has the being come to the player, or call out to it, on its own account, TALK
     * has it come up as the player begins to talk with the being, and FOLLOWING never begins by itself: another
     * encounter leads into it.
     */

    MEETING,
    TALK,
    FOLLOWING
}
