package application.bootstrap.entitypipeline.npc;

public enum NpcMind {

    /*
     * What an NPC is minded to do, settled each frame by its perception. CALM keeps to its day, FIGHT closes on its foe
     * and fights it, FLEE runs from it, RETURN walks back to where its day has it once a fight is over or given up,
     * heeding nothing on the way but a fresh blow, REPAIR walks to a broken cell of a building of its village and mends
     * it, REPORT runs to tell somebody what it saw done, and INSPECT goes to a body it was told of to see what became
     * of them. A calm or mending NPC is at peace, and will talk.
     */

    CALM,
    FIGHT,
    FLEE,
    RETURN,
    REPAIR,
    REPORT,
    INSPECT;

    // Values
    public static final NpcMind[] VALUES = values();

    // Accessible \\

    public boolean isPeaceful() {
        return this == CALM || this == REPAIR;
    }
}
