package editor.runtime.animationtreegraph;

import editor.bootstrap.animationtreeeditorpipeline.animationtreeeditormanager.AnimationTreeEditorManager;
import editor.bootstrap.filemenupipeline.filemenu.FileMenuProvider;
import editor.bootstrap.filemenupipeline.filemenu.FileMenuTableStruct;
import editor.bootstrap.layerspipeline.layers.LayerNodeStruct;
import editor.bootstrap.layerspipeline.layers.LayersProvider;
import editor.bootstrap.propertiespipeline.properties.PaletteRowSource;
import editor.bootstrap.propertiespipeline.properties.PropertiesProvider;
import editor.bootstrap.propertiespipeline.util.PaletteContent;
import editor.bootstrap.propertiespipeline.util.PropertiesContent;
import editor.runtime.EditorSetting;
import editor.runtime.animationtreeeditor.AnimationTreeEditorSetting;
import editor.runtime.characterview.panel.CharacterViewRowSource;
import editor.runtime.characterview.panel.CharacterViewRowStruct;
import editor.runtime.characterview.panel.CharacterViewTemplateStruct;
import editor.runtime.filemenusource.FileMenuSourceSystem;
import editor.runtime.layerssource.LayersSourceSystem;
import editor.runtime.nodegraph.NodeGraphSource;
import editor.runtime.nodegraph.NodeGraphStruct;
import editor.runtime.nodegraph.NodeGraphSystem;
import editor.runtime.propertiessource.PropertiesSourceSystem;
import engine.root.ContextPackage;
import it.unimi.dsi.fastutil.objects.ObjectArrayList;

public class AnimationTreeGraphContext extends ContextPackage
        implements NodeGraphSource, LayersProvider, PaletteRowSource, PropertiesProvider, CharacterViewRowSource,
        FileMenuProvider {

    /*
     * Editor tab for building animation trees as a game engine's animator
     * builds them: the layer picked drawn in the shared node graph as a state
     * machine, from its Entry through the nodes it plays and the cross-fades
     * joining them to its Output and Bone Mask. The Palette tab lists every
     * entity whose race moves by a tree, one picked opening its tree and
     * playing it in the Blend Preview; the Layers tab lists the tree's
     * layers, topmost first, each holding its nodes; a card clicked or a
     * layer picked opens its values in the Properties tab. All state lives in
     * AnimationTreeEditorManager, shared with the Blend Preview, and every
     * edit in InfoManager; this tab only shows it.
     */

    // Internal
    private AnimationTreeEditorManager animationTreeEditorManager;
    private NodeGraphSystem nodeGraphSystem;
    private LayersSourceSystem layersSourceSystem;
    private PropertiesSourceSystem propertiesSourceSystem;
    private FileMenuSourceSystem fileMenuSourceSystem;

    // Internal \\

    @Override
    protected void create() {
        this.nodeGraphSystem = create(NodeGraphSystem.class);
        this.layersSourceSystem = create(LayersSourceSystem.class);
        this.propertiesSourceSystem = create(PropertiesSourceSystem.class);
        this.fileMenuSourceSystem = create(FileMenuSourceSystem.class);
    }

    @Override
    protected void get() {
        this.animationTreeEditorManager = get(AnimationTreeEditorManager.class);
    }

    @Override
    protected void awake() {
        getWindow().setCaptureEligible(false);
    }

    // Graph \\

    @Override
    public int getGraphRevision() {
        return animationTreeEditorManager.getRevision();
    }

    @Override
    public void buildGraph(NodeGraphStruct graph) {
        animationTreeEditorManager.buildGraph(graph);
    }

    @Override
    public void pickGraphNode(String nodeKey) {
        animationTreeEditorManager.pickGraphNode(nodeKey);
    }

    @Override
    public String getGraphStatus() {
        return animationTreeEditorManager.getStatusText();
    }

    // Layers \\

    @Override
    public int getLayerRevision() {
        return animationTreeEditorManager.getRevision();
    }

    @Override
    public String getLayerTitle() {
        return EditorSetting.TAB_TITLE_ANIMATION_TREE_GRAPH;
    }

    @Override
    public void buildLayers(ObjectArrayList<LayerNodeStruct> roots) {
        animationTreeEditorManager.buildLayers(roots);
    }

    @Override
    public void selectLayer(String layerKey) {
        animationTreeEditorManager.select(layerKey);
    }

    // Every layer always plays
    @Override
    public void toggleLayerVisible(String layerKey) {
    }

    // Layers are added and removed from the Output card's rows in the Properties tab
    @Override
    public String getAddLayerKey() {
        return "";
    }

    @Override
    public String getRemoveLayerKey() {
        return "";
    }

    // Rows \\

    @Override
    public int getRowRevision() {
        return animationTreeEditorManager.getRevision();
    }

    @Override
    public String getRowTitle() {
        return AnimationTreeEditorSetting.PROPERTIES_TITLE;
    }

    // The values of the card or layer picked
    @Override
    public void buildRows(ObjectArrayList<CharacterViewRowStruct> rows) {
        animationTreeEditorManager.buildPropertyRows(rows);
    }

    @Override
    public CharacterViewTemplateStruct getRowTemplates() {
        return AnimationTreeEditorSetting.ROW_TEMPLATES;
    }

    @Override
    public void stepRow(String key, int steps) {
        animationTreeEditorManager.step(key, steps);
    }

    // Palette \\

    // Every entity whose race moves by a tree, to open its tree
    @Override
    public PaletteContent getPaletteContent() {
        return PaletteContent.ROWS;
    }

    @Override
    public int getPaletteRevision() {
        return animationTreeEditorManager.getRevision();
    }

    @Override
    public void buildPaletteRows(ObjectArrayList<CharacterViewRowStruct> rows) {
        animationTreeEditorManager.buildEntityRows(rows);
    }

    @Override
    public CharacterViewTemplateStruct getPaletteTemplates() {
        return AnimationTreeEditorSetting.ROW_TEMPLATES;
    }

    @Override
    public void stepPaletteRow(String key, int steps) {
        animationTreeEditorManager.step(key, steps);
    }

    // Properties \\

    @Override
    public PropertiesContent getPropertiesContent() {
        return PropertiesContent.ROWS;
    }

    // File Menu \\

    @Override
    public FileMenuTableStruct getFileMenuTable() {
        return EditorSetting.FILE_MENU_ANIMATION_TREE;
    }
}
