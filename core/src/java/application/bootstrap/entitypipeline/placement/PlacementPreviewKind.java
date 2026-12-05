package application.bootstrap.entitypipeline.placement;

public enum PlacementPreviewKind {

    /*
     * What an entity's activate or primary action would do where it aims,
     * as its preview shows it: nothing, a block or block piece laid in a cell
     * (framed green or red), a block a held tool breaks (framed black), or an
     * item set down (its ghost, green or red).
     */

    NONE,
    PLACE,
    BREAK,
    ITEM
}
