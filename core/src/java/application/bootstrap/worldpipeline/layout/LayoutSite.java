package application.bootstrap.worldpipeline.layout;

public enum LayoutSite {

    /*
     * Where a layout's centre construct looks for its ground among the spots
     * around the site: the very middle, the highest ground, a hillside well
     * above the middle yet below the crest, the water's edge, or the dry
     * ground farthest out. Every rule but the middle weighs the same ring of
     * spots, so each finds its place by its own score alone.
     */

    MIDDLE,
    HIGH_GROUND,
    HILLSIDE,
    WATERSIDE,
    EDGE
}
