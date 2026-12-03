package editor.runtime.treeplanner;

import editor.bootstrap.filemenupipeline.filemenu.FileMenuProvider;
import editor.bootstrap.filemenupipeline.filemenu.FileMenuTableStruct;
import editor.bootstrap.propertiespipeline.properties.PaletteRowSource;
import editor.bootstrap.propertiespipeline.properties.PropertiesProvider;
import editor.bootstrap.propertiespipeline.util.PaletteContent;
import editor.bootstrap.propertiespipeline.util.PropertiesContent;
import editor.bootstrap.toolpipeline.tool.ToolActionProvider;
import editor.bootstrap.toolpipeline.tool.ToolCanvasProvider;
import editor.bootstrap.toolpipeline.util.ToolCanvas;
import editor.bootstrap.treeviewerpipeline.treeviewer.TreePlannerNode;
import editor.bootstrap.treeviewerpipeline.treeviewer.TreePlannerParameter;
import editor.bootstrap.treeviewerpipeline.treeviewermanager.TreeViewerManager;
import editor.runtime.EditorSetting;
import editor.runtime.characterview.panel.CharacterViewRowSource;
import editor.runtime.characterview.panel.CharacterViewRowStruct;
import editor.runtime.characterview.panel.CharacterViewTemplateStruct;
import editor.runtime.filemenusource.FileMenuSourceSystem;
import editor.runtime.nodegraph.NodeGraphSource;
import editor.runtime.nodegraph.NodeGraphStruct;
import editor.runtime.nodegraph.NodeGraphSystem;
import editor.runtime.propertiessource.PropertiesSourceSystem;
import editor.runtime.toolcanvas.ToolCanvasSystem;
import engine.root.ContextPackage;
import it.unimi.dsi.fastutil.objects.ObjectArrayList;

public class TreePlannerContext extends ContextPackage
        implements ToolCanvasProvider, ToolActionProvider, PropertiesProvider, CharacterViewRowSource,
        PaletteRowSource, FileMenuProvider, NodeGraphSource {

    /*
     * Editor tab for building trees, the way the Biome Planner is for biomes:
     * the generator a species grows by, drawn in the shared node graph from
     * its form through its trunk, limbs and twigs to its leaves, its wood
     * branching from the trunk and its growth from the form, every card
     * listing the values of the species open, so the graph shows how the
     * tree is made. The species is picked in the Palette tab, which lists
     * every tree, or in the Hierarchy; a node clicked opens its
     * fields, LOD seed among the Tree node's, in the Properties tab, each
     * with a slider and a typed value, live in every window. The Tools tab's
     * Preview actions grow the preview from a new seed or to another age, the
     * Tree Viewer shows it at every LOD, and the File menu makes, saves and
     * reverts species. All state lives in TreeViewerManager; this tab only
     * shows it.
     */

    // Internal
    private TreeViewerManager treeViewerManager;
    private NodeGraphSystem nodeGraphSystem;
    private ToolCanvasSystem toolCanvasSystem;
    private PropertiesSourceSystem propertiesSourceSystem;
    private FileMenuSourceSystem fileMenuSourceSystem;

    // Internal \\

    @Override
    protected void create() {
        this.nodeGraphSystem = create(NodeGraphSystem.class);
        this.toolCanvasSystem = create(ToolCanvasSystem.class);
        this.propertiesSourceSystem = create(PropertiesSourceSystem.class);
        this.fileMenuSourceSystem = create(FileMenuSourceSystem.class);
    }

    @Override
    protected void get() {
        this.treeViewerManager = get(TreeViewerManager.class);
    }

    @Override
    protected void awake() {
        getWindow().setCaptureEligible(false);
    }

    // Tools \\

    @Override
    public ToolCanvas getToolCanvas() {
        return ToolCanvas.TREE;
    }

    @Override
    public void runToolAction(String actionKey) {
        treeViewerManager.act(actionKey);
    }

    // Properties \\

    // The fields of the node picked in the graph
    @Override
    public PropertiesContent getPropertiesContent() {
        return PropertiesContent.ROWS;
    }

    @Override
    public int getRowRevision() {
        return treeViewerManager.getRevision();
    }

    @Override
    public String getRowTitle() {
        return TreePlannerSetting.PROPERTIES_TITLE;
    }

    @Override
    public void buildRows(ObjectArrayList<CharacterViewRowStruct> rows) {
        treeViewerManager.buildFieldRows(rows);
    }

    @Override
    public CharacterViewTemplateStruct getRowTemplates() {
        return TreePlannerSetting.ROW_TEMPLATES;
    }

    @Override
    public void stepRow(String key, int steps) {
        treeViewerManager.stepField(key, steps);
    }

    // Palette \\

    // Every tree species, to pick the one worked on
    @Override
    public PaletteContent getPaletteContent() {
        return PaletteContent.ROWS;
    }

    @Override
    public int getPaletteRevision() {
        return treeViewerManager.getRevision();
    }

    @Override
    public void buildPaletteRows(ObjectArrayList<CharacterViewRowStruct> rows) {
        treeViewerManager.buildTreeRows(rows);
    }

    @Override
    public CharacterViewTemplateStruct getPaletteTemplates() {
        return TreePlannerSetting.ROW_TEMPLATES;
    }

    // The tree list holds no numbers to step
    @Override
    public void stepPaletteRow(String key, int steps) {
    }

    // Graph \\

    @Override
    public int getGraphRevision() {
        return treeViewerManager.getRevision();
    }

    // Every stage of the generator, linked to the stage it grows from, each listing the open species' values
    @Override
    public void buildGraph(NodeGraphStruct graph) {

        for (TreePlannerNode node : TreePlannerNode.VALUES) {

            graph.addNode(node.name(), node.displayName, node == treeViewerManager.getNode());

            if (treeViewerManager.getTreeName() != null)
                addParameterLines(graph, node);
        }

        graph.markFraming(TreePlannerNode.TREE.ordinal());

        for (TreePlannerNode node : TreePlannerNode.VALUES)
            if (node.parent != null)
                graph.addLink(node.parent.ordinal(), node.ordinal());
    }

    private void addParameterLines(NodeGraphStruct graph, TreePlannerNode node) {
        for (TreePlannerParameter parameter : TreePlannerParameter.VALUES)
            if (parameter.node == node)
                graph.addLine(parameter.label + TreePlannerSetting.NODE_LINE_SEPARATOR
                        + treeViewerManager.formatValue(parameter));
    }

    @Override
    public void pickGraphNode(String nodeKey) {
        treeViewerManager.selectNode(TreePlannerNode.valueOf(nodeKey));
    }

    // The species, the preview's age and seed and the last message
    @Override
    public String getGraphStatus() {

        String treeName = treeViewerManager.getTreeName();

        if (treeName == null)
            return TreePlannerSetting.STATUS_NONE;

        StringBuilder text = new StringBuilder(treeName)
                .append(TreePlannerSetting.STATUS_SEPARATOR)
                .append(TreePlannerSetting.STATUS_AGE)
                .append(Math.round(treeViewerManager.getAge() * TreePlannerSetting.STATUS_PERCENT))
                .append(TreePlannerSetting.STATUS_PERCENT_SIGN)
                .append(TreePlannerSetting.STATUS_SEPARATOR)
                .append(TreePlannerSetting.STATUS_SEED)
                .append(treeViewerManager.getSeed());

        if (treeViewerManager.getStatusMessage() != null)
            text.append(TreePlannerSetting.STATUS_SEPARATOR).append(treeViewerManager.getStatusMessage());

        return text.toString();
    }

    // File Menu \\

    @Override
    public FileMenuTableStruct getFileMenuTable() {
        return EditorSetting.FILE_MENU_TREES;
    }
}
