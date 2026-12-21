package editor.runtime.treeplanner;

import editor.bootstrap.charactereditorpipeline.charactereditor.CharacterViewRowSource;
import editor.bootstrap.charactereditorpipeline.charactereditor.CharacterViewRowStruct;
import editor.bootstrap.charactereditorpipeline.charactereditor.CharacterViewTemplateStruct;
import editor.bootstrap.filemenupipeline.filemenu.FileMenuProvider;
import editor.bootstrap.filemenupipeline.filemenu.FileMenuTableStruct;
import editor.bootstrap.filemenupipeline.filemenumanager.FileMenuSourceSystem;
import editor.bootstrap.propertiespipeline.properties.PaletteRowSource;
import editor.bootstrap.propertiespipeline.properties.PropertiesProvider;
import editor.bootstrap.propertiespipeline.propertiesmanager.PropertiesSourceSystem;
import editor.bootstrap.propertiespipeline.util.PaletteContent;
import editor.bootstrap.propertiespipeline.util.PropertiesContent;
import editor.bootstrap.toolpipeline.tool.NodeGraphSource;
import editor.bootstrap.toolpipeline.tool.NodeGraphStruct;
import editor.bootstrap.toolpipeline.tool.ToolActionProvider;
import editor.bootstrap.toolpipeline.tool.ToolCanvasProvider;
import editor.bootstrap.toolpipeline.toolmanager.NodeGraphSystem;
import editor.bootstrap.toolpipeline.toolmanager.ToolCanvasSystem;
import editor.bootstrap.toolpipeline.util.ToolCanvas;
import editor.bootstrap.treeviewerpipeline.TreeViewerSetting;
import editor.bootstrap.treeviewerpipeline.treeviewer.TreePlannerNode;
import editor.bootstrap.treeviewerpipeline.treeviewermanager.TreeViewerManager;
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

    // Internal \\

    @Override
    protected void create() {

        create(NodeGraphSystem.class);
        create(ToolCanvasSystem.class);
        create(PropertiesSourceSystem.class);
        create(FileMenuSourceSystem.class);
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
        return TreeViewerSetting.TREE_PLANNER_PROPERTIES_TITLE;
    }

    @Override
    public void buildRows(ObjectArrayList<CharacterViewRowStruct> rows) {
        treeViewerManager.buildFieldRows(rows);
    }

    @Override
    public CharacterViewTemplateStruct getRowTemplates() {
        return TreeViewerSetting.TREE_PLANNER_ROW_TEMPLATES;
    }

    @Override
    public void stepRow(String key, int steps) {
        treeViewerManager.stepField(key, steps);
    }

    // Palette \\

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
        return TreeViewerSetting.TREE_PLANNER_ROW_TEMPLATES;
    }

    @Override
    public void stepPaletteRow(String key, int steps) {
    }

    // Graph \\

    @Override
    public int getGraphRevision() {
        return treeViewerManager.getRevision();
    }

    @Override
    public void buildGraph(NodeGraphStruct nodeGraphStruct) {
        treeViewerManager.buildPlannerGraph(nodeGraphStruct);
    }

    @Override
    public void pickGraphNode(String nodeKey) {
        treeViewerManager.selectNode(TreePlannerNode.valueOf(nodeKey));
    }

    @Override
    public String getGraphStatus() {
        return treeViewerManager.getPlannerStatus();
    }

    // File Menu \\

    @Override
    public FileMenuTableStruct getFileMenuTable() {
        return TreeViewerSetting.FILE_MENU_TREES;
    }
}
