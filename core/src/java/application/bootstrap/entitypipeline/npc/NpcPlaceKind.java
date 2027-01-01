package application.bootstrap.entitypipeline.npc;

public enum NpcPlaceKind {

    /*
     * What a place people live at is. HOME holds a household and any it takes in, INN lets its rooms to those who left
     * their own homes, COMMONS is where those without a roof gather, HALL lodges the students of a school, CLASS is a
     * room a teacher of the school teaches in, and SITE is any other construct a plan stands, somewhere beings may
     * work. Nobody lives at a CLASS or a SITE.
     */

    HOME,
    INN,
    COMMONS,
    HALL,
    CLASS,
    SITE;

    // Values
    public static final NpcPlaceKind[] VALUES = values();

    // Accessible \\

    public boolean isLivedAt() {
        return this != CLASS && this != SITE;
    }
}
