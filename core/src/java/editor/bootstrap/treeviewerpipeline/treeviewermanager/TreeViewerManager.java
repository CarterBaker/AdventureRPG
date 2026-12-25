package editor.bootstrap.treeviewerpipeline.treeviewermanager;

import java.util.Objects;

import application.bootstrap.worldpipeline.tree.TreeHandle;
import application.bootstrap.worldpipeline.tree.TreeImpostorStruct;
import application.bootstrap.worldpipeline.treemanager.TreeManager;
import editor.bootstrap.charactereditorpipeline.charactereditor.CharacterViewRowStruct;
import editor.bootstrap.infopipeline.InfoSetting;
import editor.bootstrap.infopipeline.infoentry.InfoEntryStruct;
import editor.bootstrap.infopipeline.infomanager.InfoManager;
import editor.bootstrap.propertiespipeline.util.PlannerFieldUtility;
import editor.bootstrap.tabpipeline.editormessagemanager.EditorMessageManager;
import editor.bootstrap.toolpipeline.tool.NodeGraphStruct;
import editor.bootstrap.treeviewerpipeline.TreeViewerSetting;
import editor.bootstrap.treeviewerpipeline.treeviewer.TreePlannerNode;
import editor.bootstrap.treeviewerpipeline.treeviewer.TreePlannerParameter;
import editor.bootstrap.treeviewerpipeline.treeviewer.TreePreviewLayerStruct;
import engine.root.EngineSetting;
import engine.root.ManagerPackage;
import it.unimi.dsi.fastutil.objects.ObjectArrayList;

public class TreeViewerManager extends ManagerPackage {

    /*
     * Owns what the Tree Planner and Tree Viewer work on: the species picked
     * in the Palette tab or the Hierarchy, the two always following each
     * other, the node of its generator picked in the planner's graph, whose
     * fields the Properties tab edits through PlannerFieldUtility live in every
     * window, and the seed and age the preview grows its tree from, which the
     * Tools tab's Preview actions step. Any change to the species, its seed,
     * its age, its impostor or the shared tree LOD setting has
     * TreePreviewBranch build the preview again on the next frame, once the
     * species itself has been rebuilt. New, Duplicate, Save and Revert act on the species' file.
     */

    // Internal
    private InfoManager infoManager;
    private TreeManager treeManager;
    private TreePreviewBranch treePreviewBranch;
    private EditorMessageManager editorMessageManager;

    // Selection
    private String treeName;
    private TreePlannerNode node;

    // Catalogue
    private ObjectArrayList<String> treeNames;
    private int shownInfoRevision;

    // Preview
    private long seed;
    private float age;
    private int sharedLevel;
    private TreeImpostorStruct shownTreeImpostorStruct;
    private boolean previewStale;

    // Status
    private String statusMessage;
    private int revision;

    // Internal \\

    @Override
    protected void create() {

        // Internal
        this.treePreviewBranch = create(TreePreviewBranch.class);

        // Selection
        this.node = TreePlannerNode.TREE;

        // Catalogue
        this.treeNames = new ObjectArrayList<>();
        this.shownInfoRevision = EngineSetting.INDEX_NOT_FOUND;

        // Preview
        this.seed = TreeViewerSetting.TREE_VIEWER_FIRST_SEED;
        this.age = TreeViewerSetting.TREE_VIEWER_AGE_DEFAULT;
    }

    @Override
    protected void get() {

        this.infoManager = get(InfoManager.class);
        this.treeManager = get(TreeManager.class);
        this.editorMessageManager = get(EditorMessageManager.class);
    }

    @Override
    protected void awake() {

        this.sharedLevel = internal.settings.treeSharedLevel;

        infoManager.addSelectionListener(
                InfoSetting.INFO_SCHEMA_TREES, entry -> applySelection(entry.getEntryName()));
        infoManager.addChangeListener(InfoSetting.INFO_SCHEMA_TREES, entry -> applyChange(entry.getEntryName()));
        infoManager.addDeleteListener(InfoSetting.INFO_SCHEMA_TREES, entry -> applyDelete(entry.getEntryName()));
    }

    // Update \\

    @Override
    protected void update() {

        if (infoManager.getRevision() != shownInfoRevision) {
            shownInfoRevision = infoManager.getRevision();
            refreshCatalogue();
        }

        TreeHandle treeHandle = treeName != null ? treeManager.findTreeHandle(treeName) : null;
        TreeImpostorStruct treeImpostorStruct = treeHandle != null ? treeHandle.getImpostor() : null;

        if (treeImpostorStruct != shownTreeImpostorStruct) {
            shownTreeImpostorStruct = treeImpostorStruct;
            previewStale = true;
            notifyChanged();
        }

        if (internal.settings.treeSharedLevel != sharedLevel) {
            sharedLevel = internal.settings.treeSharedLevel;
            previewStale = true;
            notifyChanged();
        }

        if (previewStale) {
            previewStale = false;
            treePreviewBranch.request(treeName, seed, age, sharedLevel);
        }

        treePreviewBranch.refresh();
    }

    // Catalogue \\

    private void refreshCatalogue() {

        ObjectArrayList<InfoEntryStruct> entries = infoManager.getEntries(InfoSetting.INFO_SCHEMA_TREES);
        ObjectArrayList<String> names = new ObjectArrayList<>(entries.size());

        for (int i = 0; i < entries.size(); i++)
            names.add(entries.get(i).getEntryName());

        names.sort(null);

        if (names.equals(treeNames))
            return;

        treeNames = names;
        notifyChanged();
    }

    public void buildTreeRows(ObjectArrayList<CharacterViewRowStruct> rows) {

        rows.add(CharacterViewRowStruct.header(TreeViewerSetting.TREE_PLANNER_PALETTE_HEADER));

        for (int i = 0; i < treeNames.size(); i++) {

            String name = treeNames.get(i);

            rows.add(CharacterViewRowStruct.item(name, name, name.equals(treeName)));
        }
    }

    // Selection \\

    public void selectTree(String selectedName) {

        infoManager.selectEntry(InfoSetting.INFO_SCHEMA_TREES, selectedName, selectedName);
        applySelection(selectedName);
    }

    public void selectNode(TreePlannerNode selectedNode) {

        this.node = selectedNode;
        notifyChanged();
    }

    private void applySelection(String selectedName) {

        if (Objects.equals(selectedName, treeName))
            return;

        this.treeName = selectedName;
        this.previewStale = true;
        notifyChanged();
    }

    private void applyChange(String changedName) {

        if (!Objects.equals(changedName, treeName))
            return;

        this.previewStale = true;
        notifyChanged();
    }

    private void applyDelete(String deletedName) {

        if (!Objects.equals(deletedName, treeName))
            return;

        this.treeName = null;
        this.previewStale = true;
        notifyChanged();
    }

    public boolean focusTree() {

        if (treeName == null) {
            setStatusMessage(TreeViewerSetting.TREE_VIEWER_MESSAGE_NO_TREE);
            return false;
        }

        infoManager.selectEntry(InfoSetting.INFO_SCHEMA_TREES, treeName, treeName);

        return true;
    }

    // Fields \\

    public void buildFieldRows(ObjectArrayList<CharacterViewRowStruct> rows) {

        rows.add(CharacterViewRowStruct.header(node.displayName + TreeViewerSetting.TREE_PLANNER_FIELDS_SUFFIX));

        if (treeName == null)
            return;

        TreePlannerParameter[] parameters = TreePlannerParameter.values();

        for (int i = 0; i < parameters.length; i++) {

            TreePlannerParameter parameter = parameters[i];

            if (parameter.node != node)
                continue;

            rows.add(PlannerFieldUtility.toRow(infoManager, InfoSetting.INFO_SCHEMA_TREES, treeName, parameter,
                    EngineSetting.INDEX_NOT_FOUND));
        }
    }

    public void stepField(String key, int steps) {

        TreePlannerParameter parameter = TreePlannerParameter.valueOf(key);

        if (!PlannerFieldUtility.step(infoManager, InfoSetting.INFO_SCHEMA_TREES, treeName, parameter,
                EngineSetting.INDEX_NOT_FOUND, steps)) {
            setStatusMessage(TreeViewerSetting.TREE_VIEWER_MESSAGE_NO_TREE);
            return;
        }

        setStatusMessage(TreeViewerSetting.TREE_VIEWER_MESSAGE_SET + parameter.label + " " + formatValue(parameter));
    }

    public String getFieldText(String key) {
        return formatValue(TreePlannerParameter.valueOf(key));
    }

    public boolean isFieldValid(String key, String text) {
        return TreePlannerParameter.valueOf(key).choices == null && PlannerFieldUtility.parse(text) != null;
    }

    public void setField(String key, String text) {

        TreePlannerParameter parameter = TreePlannerParameter.valueOf(key);
        Float value = PlannerFieldUtility.parse(text);

        if (value == null)
            return;

        if (!PlannerFieldUtility.set(infoManager, InfoSetting.INFO_SCHEMA_TREES, treeName, parameter,
                EngineSetting.INDEX_NOT_FOUND, value)) {
            setStatusMessage(TreeViewerSetting.TREE_VIEWER_MESSAGE_NO_TREE);
            return;
        }

        setStatusMessage(TreeViewerSetting.TREE_VIEWER_MESSAGE_SET + parameter.label + " " + formatValue(parameter));
    }

    public String formatValue(TreePlannerParameter parameter) {
        return PlannerFieldUtility.format(infoManager, InfoSetting.INFO_SCHEMA_TREES, treeName, parameter,
                EngineSetting.INDEX_NOT_FOUND);
    }

    // Actions \\

    public void act(String actionKey) {
        switch (actionKey) {
            case TreeViewerSetting.TREE_VIEWER_KEY_RESEED -> reseed();
            case TreeViewerSetting.TREE_VIEWER_KEY_YOUNGER -> stepAge(TreeViewerSetting.TREE_VIEWER_STEP_DOWN);
            case TreeViewerSetting.TREE_VIEWER_KEY_OLDER -> stepAge(TreeViewerSetting.TREE_VIEWER_STEP_UP);
            default -> {
            }
        }
    }

    private void reseed() {

        seed++;
        previewStale = true;
        setStatusMessage(TreeViewerSetting.TREE_VIEWER_MESSAGE_RESEEDED);
    }

    private void stepAge(int direction) {

        age = Math.clamp(
                age + TreeViewerSetting.TREE_VIEWER_AGE_STEP * direction,
                TreeViewerSetting.TREE_VIEWER_AGE_MIN,
                TreeViewerSetting.TREE_VIEWER_AGE_DEFAULT);
        previewStale = true;
        setStatusMessage(TreeViewerSetting.TREE_VIEWER_MESSAGE_AGED);
    }

    // File \\

    public void save() {

        if (!hasTree()) {
            setStatusMessage(TreeViewerSetting.TREE_VIEWER_MESSAGE_NO_TREE);
            return;
        }

        String message = infoManager.saveDocument(InfoSetting.INFO_SCHEMA_TREES, treeName)
                ? TreeViewerSetting.TREE_VIEWER_MESSAGE_SAVED
                : TreeViewerSetting.TREE_VIEWER_MESSAGE_SAVE_FAILED;

        setStatusMessage(message + treeName);
    }

    public void revert() {

        if (!hasTree()) {
            setStatusMessage(TreeViewerSetting.TREE_VIEWER_MESSAGE_NO_TREE);
            return;
        }

        infoManager.revertDocument(InfoSetting.INFO_SCHEMA_TREES, treeName);
        previewStale = true;
        setStatusMessage(TreeViewerSetting.TREE_VIEWER_MESSAGE_REVERTED + treeName);
    }

    private boolean hasTree() {
        return treeName != null && infoManager.hasDocument(InfoSetting.INFO_SCHEMA_TREES, treeName);
    }

    // Status \\

    private void notifyChanged() {
        revision++;
    }

    private void setStatusMessage(String statusMessage) {

        this.statusMessage = statusMessage;
        editorMessageManager.report(statusMessage);
        notifyChanged();
    }

    // Preview \\

    public TreePreviewLayerStruct getPreviewLayer(int layer) {
        return treePreviewBranch.getLayer(layer);
    }

    public boolean isPreviewImpostorLayer(int layer) {
        return treePreviewBranch.isImpostorLayer(layer);
    }

    public float[] getPreviewImpostorInstance(int layer) {
        return treePreviewBranch.getImpostorInstance(layer);
    }

    public float getPreviewHeight() {
        return treePreviewBranch.getHeight();
    }

    public int getPreviewRevision() {
        return treePreviewBranch.getRevision();
    }

    // Graph \\

    private void addParameterLines(NodeGraphStruct nodeGraphStruct, TreePlannerNode node) {
        for (TreePlannerParameter parameter : TreePlannerParameter.VALUES)
            if (parameter.node == node)
                nodeGraphStruct.addLine(parameter.label + TreeViewerSetting.TREE_PLANNER_NODE_LINE_SEPARATOR
                        + formatValue(parameter));
    }

    // Accessible \\

    public String getTreeName() {
        return treeName;
    }

    public TreePlannerNode getNode() {
        return node;
    }

    public long getSeed() {
        return seed;
    }

    public float getAge() {
        return age;
    }

    public int getSharedLevel() {
        return sharedLevel;
    }

    public String getStatusMessage() {
        return statusMessage;
    }

    public int getRevision() {
        return revision;
    }

    public String getPlannerStatus() {

        String treeName = getTreeName();

        if (treeName == null)
            return TreeViewerSetting.TREE_PLANNER_STATUS_NONE;

        StringBuilder stringBuilder = new StringBuilder(treeName)
                .append(TreeViewerSetting.TREE_PLANNER_STATUS_SEPARATOR)
                .append(TreeViewerSetting.TREE_PLANNER_STATUS_AGE)
                .append(Math.round(getAge() * TreeViewerSetting.TREE_PLANNER_STATUS_PERCENT))
                .append(TreeViewerSetting.TREE_PLANNER_STATUS_PERCENT_SIGN)
                .append(TreeViewerSetting.TREE_PLANNER_STATUS_SEPARATOR)
                .append(TreeViewerSetting.TREE_PLANNER_STATUS_SEED)
                .append(getSeed());

        if (getStatusMessage() != null)
            stringBuilder.append(TreeViewerSetting.TREE_PLANNER_STATUS_SEPARATOR).append(
            getStatusMessage());

        return stringBuilder.toString();
    }

    public void buildPlannerGraph(NodeGraphStruct nodeGraphStruct) {

        for (TreePlannerNode node : TreePlannerNode.VALUES) {

            nodeGraphStruct.addNode(node.name(), node.displayName, node == getNode());

            if (getTreeName() != null)
                addParameterLines(nodeGraphStruct, node);
        }

        nodeGraphStruct.markFraming(TreePlannerNode.TREE.ordinal());

        for (TreePlannerNode node : TreePlannerNode.VALUES)
            if (node.parent != null)
                nodeGraphStruct.addLink(node.parent.ordinal(), node.ordinal());
    }
}
