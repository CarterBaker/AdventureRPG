package application.bootstrap.entitypipeline.npc;

public enum NpcJourneyStage {

    /*
     * How far the way of a resident's leg is laid, a stretch at a time and in this order: to where it sets back the
     * thing it had, to where it takes up the next, to where it is going, and laid all the way there.
     */

    PUT,
    TAKE,
    GOAL,
    LAID
}
