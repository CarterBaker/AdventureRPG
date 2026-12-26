package application.bootstrap.vehiclepipeline.vehicle;

public enum VehiclePartControl {

    /*
     * What the activate binding does to a vehicle part an entity faces within reach. STEER takes or leaves the helm,
     * HOIST sets or takes in the sails of a yard, MOOR drops or weighs the anchor, and OPEN opens or shuts a door,
     * hatch, lid, ramp or portcullis, and CHART turns the view of the navigation table or
     * sets a course from it. NONE parts are only walked on, climbed or looked at.
     */

    NONE,
    STEER,
    HOIST,
    MOOR,
    OPEN,
    CHART;

    // Values
    public static final VehiclePartControl[] VALUES = values();
}
