package application.bootstrap.worldpipeline.construct;

public enum ConstructSurfaceType {

    /*
     * Which kind of ground a construct's anchor column must stand on, judged
     * by the same per-column flooding decision terrain generation makes, or
     * the floor of a dry cave below the ground, found down the anchor column
     * exactly as caves are carved.
     */

    LAND,
    UNDERWATER,
    ANY,
    CAVE
}
