package application.bootstrap.worldpipeline.construct;

public enum ConstructDrawingRole {

    /*
     * What an octant of a drawn construct is built as, each named by its key
     * in the drawing's "materials", which says the block, and the
     * architecture slot it is laid in. A block holding octants of several
     * roles is built as the one listed first: a wall standing on a floor
     * carries the wall down through the floor, a window set in a wall stays
     * glass. A wall with rooms on both sides is a partition, built in its
     * own material when the drawing names one. A role's code is its ordinal
     * plus one, zero standing for none.
     */

    WINDOW("window"),
    WALL("wall"),
    PARTITION("partition"),
    BEAM("beam"),
    STAIR("stair"),
    ROOF("roof"),
    FLOOR("floor");

    // Values
    public static final ConstructDrawingRole[] VALUES = values();

    // Identity
    private final String key;

    // Constructor \\

    ConstructDrawingRole(String key) {

        // Identity
        this.key = key;
    }

    // Accessible \\

    public String getKey() {
        return key;
    }

    public int getCode() {
        return ordinal() + 1;
    }

    public static ConstructDrawingRole fromCode(int code) {
        return VALUES[code - 1];
    }
}
