package application.bootstrap.craftingpipeline.work;

public enum WorkKind {

    /*
     * What work at a station is for: MAKE makes a thing by its recipe, MEND puts a worn thing right again for a share
     * of what its recipe takes, and PART takes a thing apart for a share of it back.
     */

    MAKE,
    MEND,
    PART
}
