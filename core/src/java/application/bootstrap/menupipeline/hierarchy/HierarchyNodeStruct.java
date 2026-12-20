package application.bootstrap.menupipeline.hierarchy;

import engine.root.StructPackage;
import it.unimi.dsi.fastutil.objects.ObjectArrayList;

public class HierarchyNodeStruct extends StructPackage {

    /*
     * One entry in a hierarchy tree. The node key is the provider's identity for the entry, handed back on click and
     * used to remember expansion, so it must stay stable across rebuilds. Every node starts collapsed; panels only
     * remember the nodes a user has expanded. A node a provider marks as holding a problem is drawn in the danger
     * color.
     */

    // Identity
    private final String nodeKey;
    private final String label;

    // State
    private final boolean selected;
    private boolean problem;

    // Tree
    private final ObjectArrayList<HierarchyNodeStruct> children;

    // Constructor \\

    public HierarchyNodeStruct(String nodeKey, String label, boolean selected) {

        // Identity
        this.nodeKey = nodeKey;
        this.label = label;

        // State
        this.selected = selected;

        // Tree
        this.children = new ObjectArrayList<>();
    }

    // Tree \\

    public void addChild(HierarchyNodeStruct childHierarchyNodeStruct) {
        children.add(childHierarchyNodeStruct);
    }

    public void markProblem() {
        this.problem = true;
    }

    // Accessible \\

    public String getNodeKey() {
        return nodeKey;
    }

    public String getLabel() {
        return label;
    }

    public boolean isSelected() {
        return selected;
    }

    public boolean hasProblem() {
        return problem;
    }

    public ObjectArrayList<HierarchyNodeStruct> getChildren() {
        return children;
    }

    public boolean hasChildren() {
        return !children.isEmpty();
    }
}
