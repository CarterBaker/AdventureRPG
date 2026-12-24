package application.bootstrap.worldpipeline.block;

public enum BlockSide {

    /*
     * Which finish a face of a two-sided block shows: the finish laid on the
     * side facing away from what it encloses, or the one lining the side
     * facing into it. A sided block kind names one of the two for each of its
     * six faces, as its block stands unturned.
     */

    OUTSIDE,
    INSIDE
}
