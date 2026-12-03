package editor.bootstrap.treeviewerpipeline.treeviewer;

public enum TreePlannerNode {

    /*
     * The generator a tree species grows by, as the Tree Planner draws it:
     * one node for each stage a tree passes through from its seed, each
     * owning the fields of the species file that shape that stage, in the
     * order the generator runs them, and the node whose stage it grows
     * from, which the planner's graph links it to.
     */

    TREE("Tree", null), // The form, which decides where limbs set out from the trunk and where the leaves gather,
                        // and the LOD seed its shared far tree grows from
    TRUNK("Trunk", TREE), // Its height, girth and taper, the flare at its foot and how it leans and wanders
    LIMBS("Limbs", TRUNK), // The limbs the trunk throws out: how many, where up the trunk, how long and at what angle
    TWIGS("Twigs", LIMBS), // The levels of branching below each limb and how each level shortens and spreads
    LEAVES("Leaves", TWIGS), // The leaf clusters at the tips: their size, squash, density and accents
    WOOD("Wood", TRUNK), // The bark's depth and the tool tier felling it takes
    GROWTH("Growth", TREE); // How long a tree takes to grow, how old wild trees stand and how often it seeds

    // Values
    public static final TreePlannerNode[] VALUES = values();

    public final String displayName;
    public final TreePlannerNode parent;

    TreePlannerNode(String displayName, TreePlannerNode parent) {
        this.displayName = displayName;
        this.parent = parent;
    }
}
