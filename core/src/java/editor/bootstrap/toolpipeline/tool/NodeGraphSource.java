package editor.bootstrap.toolpipeline.tool;

public interface NodeGraphSource {

    /*
     * A window that shows what it edits as a graph of nodes joined by links,
     * as a node editor does: the Tree Planner's generator and the Blend
     * Tree's layer. Its NodeGraphSystem asks it for the graph again whenever
     * the revision moves, hands a card's click back by the node's key, and
     * shows the status beneath the graph. A node's key is the source's own
     * stable name for it, never an index.
     */

    int getGraphRevision();

    void buildGraph(NodeGraphStruct nodeGraphStruct);

    void pickGraphNode(String nodeKey);

    String getGraphStatus();
}
