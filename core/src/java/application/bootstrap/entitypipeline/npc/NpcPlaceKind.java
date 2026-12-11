package application.bootstrap.entitypipeline.npc;

public enum NpcPlaceKind {

    /*
     * What a place people live at is. HOME holds a household and any it takes
     * in, INN lets its rooms to those who left their own homes, COMMONS is
     * where those without a roof gather, and SITE is any other construct a
     * plan stands, somewhere beings may work.
     */

    HOME,
    INN,
    COMMONS,
    SITE;

    // Values
    public static final NpcPlaceKind[] VALUES = values();
}
