package application.bootstrap.worldpipeline.layout;

public enum LayoutSurfaceKind {

    /*
     * What a layout shows at a point seen from afar: nothing, a passage
     * cut open into the land, which sinks it, a road laid on the land, which
     * only recolors it, or something standing above the land, a construct, a
     * wall or a bridge's deck, which rises over it.
     */

    NONE,
    SUNKEN,
    GROUND,
    RAISED;

    // Accessible \\

    public boolean isColored() {
        return this == GROUND || this == RAISED;
    }
}
