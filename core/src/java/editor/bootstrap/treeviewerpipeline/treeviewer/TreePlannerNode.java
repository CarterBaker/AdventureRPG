package editor.bootstrap.treeviewerpipeline.treeviewer;

public enum TreePlannerNode {

    /*
     * The generator a tree species grows by, as the Tree Planner draws it:
     * one node for each stage a tree passes through from its seed, each
     * owning the fields of the species file that shape that stage, in the
     * order the generator runs them, and the node whose stage it grows
     * from, which the planner's graph links it to.
     */

    TREE("Tree", null),
    TRUNK("Trunk", TREE),
    LIMBS("Limbs", TRUNK),
    TWIGS("Twigs", LIMBS),
    LEAVES("Leaves", TWIGS),
    WOOD("Wood", TRUNK),
    GROWTH("Growth", TREE);

    // Values
    public static final TreePlannerNode[] VALUES = values();

    // Display
    public final String displayName;
    public final TreePlannerNode parent;

    TreePlannerNode(String displayName, TreePlannerNode parent) {

        this.displayName = displayName;
        this.parent = parent;
    }
}
