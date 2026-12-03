package editor.runtime.nodegraph;

import engine.root.StructPackage;
import it.unimi.dsi.fastutil.booleans.BooleanArrayList;
import it.unimi.dsi.fastutil.ints.IntArrayList;
import it.unimi.dsi.fastutil.objects.ObjectArrayList;

public class NodeGraphStruct extends StructPackage {

    /*
     * The graph a NodeGraphSource hands its view: every node, by its key and
     * title, with the lines its card lists beneath the title, and the links
     * joining one node to another. A node is marked picked when it is the one
     * whose values the Properties tab shows, framing when it stands for the
     * whole graph (where it starts, what it ends in) rather than a step of
     * it, and trailing when it belongs after every other column, as an
     * output node does. The view lays the nodes out itself from the links,
     * so a source only says what joins what. Cleared and filled again on
     * every revision, keeping its storage.
     */

    // Nodes
    private final ObjectArrayList<String> keys;
    private final ObjectArrayList<String> titles;
    private final BooleanArrayList picked;
    private final BooleanArrayList framing;
    private final BooleanArrayList trailing;
    private final IntArrayList lineStarts;
    private final ObjectArrayList<String> lines;

    // Links
    private final IntArrayList linkFrom;
    private final IntArrayList linkTo;

    // Constructor \\

    public NodeGraphStruct() {

        // Nodes
        this.keys = new ObjectArrayList<>();
        this.titles = new ObjectArrayList<>();
        this.picked = new BooleanArrayList();
        this.framing = new BooleanArrayList();
        this.trailing = new BooleanArrayList();
        this.lineStarts = new IntArrayList();
        this.lines = new ObjectArrayList<>();

        // Links
        this.linkFrom = new IntArrayList();
        this.linkTo = new IntArrayList();
    }

    // Management \\

    public void clear() {
        keys.clear();
        titles.clear();
        picked.clear();
        framing.clear();
        trailing.clear();
        lineStarts.clear();
        lines.clear();
        linkFrom.clear();
        linkTo.clear();
    }

    // A node, its index the one its lines and links name
    public int addNode(String key, String title, boolean nodePicked) {

        keys.add(key);
        titles.add(title);
        picked.add(nodePicked);
        framing.add(false);
        trailing.add(false);
        lineStarts.add(lines.size());

        return keys.size() - 1;
    }

    public void markFraming(int node) {
        framing.set(node, true);
    }

    public void markTrailing(int node) {
        trailing.set(node, true);
    }

    // A line on the card of the node added last
    public void addLine(String line) {
        lines.add(line);
    }

    public void addLink(int fromNode, int toNode) {
        linkFrom.add(fromNode);
        linkTo.add(toNode);
    }

    // Utility \\

    public int findNode(String key) {
        return keys.indexOf(key);
    }

    // True when a link runs from the one node to the other
    public boolean hasLink(int fromNode, int toNode) {

        for (int i = 0; i < linkFrom.size(); i++)
            if (linkFrom.getInt(i) == fromNode && linkTo.getInt(i) == toNode)
                return true;

        return false;
    }

    // Accessible \\

    public int getNodeCount() {
        return keys.size();
    }

    public String getKey(int node) {
        return keys.get(node);
    }

    public String getTitle(int node) {
        return titles.get(node);
    }

    public boolean isPicked(int node) {
        return picked.getBoolean(node);
    }

    public boolean isFraming(int node) {
        return framing.getBoolean(node);
    }

    public boolean isTrailing(int node) {
        return trailing.getBoolean(node);
    }

    public int getLineCount(int node) {
        int end = node + 1 < lineStarts.size() ? lineStarts.getInt(node + 1) : lines.size();
        return end - lineStarts.getInt(node);
    }

    public String getLine(int node, int line) {
        return lines.get(lineStarts.getInt(node) + line);
    }

    public int getLinkCount() {
        return linkFrom.size();
    }

    public int getLinkFrom(int link) {
        return linkFrom.getInt(link);
    }

    public int getLinkTo(int link) {
        return linkTo.getInt(link);
    }
}
