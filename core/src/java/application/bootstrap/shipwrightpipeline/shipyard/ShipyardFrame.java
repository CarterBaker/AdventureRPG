package application.bootstrap.shipwrightpipeline.shipyard;

public enum ShipyardFrame {

    /*
     * Which bones of a hull a stage of building puts up, worked out from the hull's own planking and named in lower
     * case by shipyard data: none, for a stage of ordinary parts; the spine, along the middle from end to end; or the
     * ribs, one after another across it.
     */

    NONE,
    SPINE,
    RIBS;

    // Accessible \\

    public boolean isDrawn() {
        return this != NONE;
    }
}
