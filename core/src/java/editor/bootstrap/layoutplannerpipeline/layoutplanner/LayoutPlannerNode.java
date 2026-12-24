package editor.bootstrap.layoutplannerpipeline.layoutplanner;

public enum LayoutPlannerNode {

    /*
     * A layout as the Layout Planner shows it in the Layers tab: the layout
     * itself, the root, and under it its Ground (the heights and slope it may
     * stand on), its Roads (the road construct each kind of road is drawn as,
     * whose fields are that construct's rather than the layout's own file)
     * and one Step node for each step it is planned through, in order, owning
     * the settings that step's part reads.
     */

    LAYOUT("Layout", false),
    GROUND("Ground", false),
    ROADS("Roads", true),
    STEP("Step", false);

    // Display
    public final String displayName;
    public final boolean editsRoad;

    // Constructor \\

    LayoutPlannerNode(String displayName, boolean editsRoad) {

        this.displayName = displayName;
        this.editsRoad = editsRoad;
    }
}
