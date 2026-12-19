package application.bootstrap.worldpipeline.tree;

public enum TreeFallState {

    /*
     * Where a felled piece of tree is in its fall. Its geometry is built away
     * from the main thread first, while the tree still stands whole on
     * screen, and the stump it leaves is drawn after it; then it falls, lies still for a moment where it landed, and
     * breaks into the logs and seeds it drops.
     */

    BUILDING,
    WAITING,
    FALLING,
    RESTING,
    DONE
}
