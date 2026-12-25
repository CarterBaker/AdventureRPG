package editor.bootstrap.animationtreeeditorpipeline.animationtreeeditormanager;

import application.bootstrap.entitypipeline.animationtree.AnimationLayerStruct;
import application.bootstrap.entitypipeline.animationtree.AnimationNodeStruct;
import application.bootstrap.entitypipeline.animationtree.AnimationParameter;
import application.bootstrap.entitypipeline.animationtree.AnimationTreeHandle;
import application.bootstrap.entitypipeline.entity.EntityAction;
import application.bootstrap.entitypipeline.entity.EntityData;
import application.bootstrap.entitypipeline.entity.EntityState;
import application.bootstrap.entitypipeline.entitymanager.EntityManager;
import application.bootstrap.entitypipeline.race.RaceData;
import editor.bootstrap.animationeditorpipeline.AnimationEditorSetting;
import editor.bootstrap.animationtreeeditorpipeline.AnimationTreeEditorSetting;
import editor.bootstrap.animationtreeeditorpipeline.animationtreeeditor.AnimationTreeEditorView;
import editor.bootstrap.animationtreeeditorpipeline.treedocument.TreeDocumentInstance;
import editor.bootstrap.charactereditorpipeline.CharacterEditorSetting;
import editor.bootstrap.charactereditorpipeline.charactereditor.CharacterViewRowStruct;
import editor.bootstrap.charactereditorpipeline.util.CharacterViewUtility;
import editor.bootstrap.infopipeline.InfoSetting;
import editor.bootstrap.infopipeline.infoentry.InfoEntryStruct;
import editor.bootstrap.infopipeline.infomanager.InfoManager;
import editor.bootstrap.layerspipeline.layers.LayerNodeStruct;
import editor.bootstrap.tabpipeline.editormessagemanager.EditorMessageManager;
import editor.bootstrap.toolpipeline.tool.NodeGraphStruct;
import editor.runtime.EditorSetting;
import engine.root.EngineSetting;
import engine.root.ManagerPackage;
import engine.util.arpg.ArpgArrayStruct;
import engine.util.arpg.ArpgObjectStruct;
import engine.util.arpg.ArpgUtility;
import engine.util.io.FileUtility;
import it.unimi.dsi.fastutil.objects.Object2ObjectOpenHashMap;
import it.unimi.dsi.fastutil.objects.ObjectArrayList;

public class AnimationTreeEditorManager extends ManagerPackage {

    /*
     * Owns the animation tree editor's shared state — the open trees, the
     * active one, the panel view, the selected layer and node, the character
     * the tree plays on, and the simulation that drives it: the movement
     * state, every animation parameter, and an action played once to its
     * end. Trees are ARPG entries owned by InfoManager: selecting one there
     * opens it here, every edit goes back through it, and every change to an
     * open tree, made here or in the Info Panel, rebuilds its preview live.
     * An entity picked opens the tree its race moves by and plays on it.
     * Edits, previews, panel values, panel rows and the graph of the layer
     * picked each live in their own branch.
     */

    // Internal
    private InfoManager infoManager;
    private EntityManager entityManager;
    private AnimationTreeEditBranch animationTreeEditBranch;
    private AnimationTreePreviewBranch animationTreePreviewBranch;
    private AnimationTreePropertyBranch animationTreePropertyBranch;
    private AnimationTreeRowBranch animationTreeRowBranch;
    private AnimationTreeGraphBranch animationTreeGraphBranch;
    private EditorMessageManager editorMessageManager;

    // Palette
    private Object2ObjectOpenHashMap<String, TreeDocumentInstance> treeName2TreeDocument;

    // Active
    private TreeDocumentInstance activeTreeDocumentInstance;
    private AnimationTreeEditorView view;
    private int selectedLayerIndex;
    private String selectedNodeName;
    private String characterName;

    // Simulation
    private EntityState movementState;
    private float[] parameters;
    private EntityAction chosenAction;
    private EntityAction playingAction;
    private float actionPhase;
    private float actionDuration;
    private int actionSequence;

    // Status
    private String statusMessage;
    private int revision;

    // Scratch
    private StringBuilder statusStringBuilder;

    // Internal \\

    @Override
    protected void create() {

        // Internal
        this.animationTreeEditBranch = create(AnimationTreeEditBranch.class);
        this.animationTreePreviewBranch = create(AnimationTreePreviewBranch.class);
        this.animationTreePropertyBranch = create(AnimationTreePropertyBranch.class);
        this.animationTreeRowBranch = create(AnimationTreeRowBranch.class);
        this.animationTreeGraphBranch = create(AnimationTreeGraphBranch.class);

        // Palette
        this.treeName2TreeDocument = new Object2ObjectOpenHashMap<>();

        // Active
        this.view = AnimationTreeEditorView.LAYER;

        // Simulation
        this.movementState = EntityState.IDLE;
        this.parameters = new float[AnimationParameter.VALUES.length];
        this.chosenAction = EntityAction.ATTACK;
        this.playingAction = EntityAction.NONE;

        // Scratch
        this.statusStringBuilder = new StringBuilder();
    }

    @Override
    protected void get() {

        this.infoManager = get(InfoManager.class);
        this.entityManager = get(EntityManager.class);
        this.editorMessageManager = get(EditorMessageManager.class);
    }

    @Override
    protected void awake() {

        infoManager.addSelectionListener(InfoSetting.INFO_SCHEMA_ANIMATION_TREES, this::openEntry);
        infoManager.addChangeListener(InfoSetting.INFO_SCHEMA_ANIMATION_TREES, this::refreshEntry);
        infoManager.addDeleteListener(InfoSetting.INFO_SCHEMA_ANIMATION_TREES, this::closeEntry);
    }

    // Update \\

    @Override
    protected void update() {

        if (playingAction == EntityAction.NONE)
            return;

        actionPhase += internal.getDeltaTime() / actionDuration;

        if (actionPhase < 1f)
            return;

        this.playingAction = EntityAction.NONE;
        this.actionPhase = 0f;
        notifyChanged();
    }

    // Trees \\

    private void openEntry(InfoEntryStruct infoEntryStruct) {

        TreeDocumentInstance treeDocumentInstance = treeName2TreeDocument.get(infoEntryStruct.getEntryName());

        if (treeDocumentInstance == null) {
            treeDocumentInstance = create(TreeDocumentInstance.class);
            treeDocumentInstance.constructor(infoEntryStruct.getEntryName());
            treeName2TreeDocument.put(infoEntryStruct.getEntryName(), treeDocumentInstance);
            animationTreePreviewBranch.rebuild(treeDocumentInstance, infoEntryStruct.getArpg());
        }

        if (treeDocumentInstance != activeTreeDocumentInstance)
            activate(treeDocumentInstance);
    }

    private void refreshEntry(InfoEntryStruct infoEntryStruct) {

        TreeDocumentInstance treeDocumentInstance = treeName2TreeDocument.get(infoEntryStruct.getEntryName());

        if (treeDocumentInstance == null)
            return;

        animationTreePreviewBranch.rebuild(treeDocumentInstance, infoEntryStruct.getArpg());

        if (treeDocumentInstance == activeTreeDocumentInstance)
            resolveSelection();

        notifyChanged();
    }

    private void closeEntry(InfoEntryStruct infoEntryStruct) {

        TreeDocumentInstance treeDocumentInstance = treeName2TreeDocument.remove(infoEntryStruct.getEntryName());

        if (treeDocumentInstance != null && treeDocumentInstance == activeTreeDocumentInstance)
            activate(null);
    }

    private void activate(TreeDocumentInstance treeDocumentInstance) {

        this.activeTreeDocumentInstance = treeDocumentInstance;
        this.selectedLayerIndex = 0;
        this.selectedNodeName = null;
        this.playingAction = EntityAction.NONE;
        this.statusMessage = null;

        if (treeDocumentInstance != null)
            resolveSelection();

        notifyChanged();
    }

    private void resolveSelection() {

        int layerCount = getLayerCount();

        if (selectedLayerIndex >= layerCount)
            this.selectedLayerIndex = Math.max(0, layerCount - 1);

        ObjectArrayList<String> nodeNames = getNodeNames();

        if (!nodeNames.contains(selectedNodeName))
            this.selectedNodeName = nodeNames.isEmpty() ? null : nodeNames.get(0);

        ObjectArrayList<String> characterNames = getCharacterNames();

        if (!characterNames.contains(characterName))
            this.characterName = characterNames.isEmpty() ? null : characterNames.get(0);
    }

    public void createTree(String localName) {

        if (!isTreeNameAvailable(localName))
            return;

        String rigName = activeTreeDocumentInstance != null
                ? ArpgUtility.getString(
                        getTreeArpg(),
                        AnimationTreeEditorSetting.ANIMATION_TREE_EDITOR_FIELD_RIG,
                        AnimationEditorSetting.ANIMATION_EDITOR_DEFAULT_RIG)
                : AnimationEditorSetting.ANIMATION_EDITOR_DEFAULT_RIG;

        infoManager.createDocument(InfoSetting.INFO_SCHEMA_ANIMATION_TREES, toSiblingName(localName), root -> {

            ArpgObjectStruct baseLayer = new ArpgObjectStruct();

            baseLayer.addProperty(
                    AnimationTreeEditorSetting.ANIMATION_TREE_EDITOR_FIELD_NAME,
                    AnimationTreeEditorSetting.ANIMATION_TREE_EDITOR_BASE_LAYER);
            baseLayer.add(AnimationTreeEditorSetting.ANIMATION_TREE_EDITOR_FIELD_NODES, new ArpgObjectStruct());

            ArpgArrayStruct layers = new ArpgArrayStruct();

            layers.add(baseLayer);

            root.addProperty(AnimationTreeEditorSetting.ANIMATION_TREE_EDITOR_FIELD_RIG, rigName);
            root.add(AnimationTreeEditorSetting.ANIMATION_TREE_EDITOR_FIELD_LAYERS, layers);
        });
        setStatusMessage(AnimationTreeEditorSetting.ANIMATION_TREE_EDITOR_MESSAGE_CREATED + localName);
    }

    public void saveActiveTree() {

        if (activeTreeDocumentInstance == null)
            return;

        setStatusMessage(
                infoManager.saveDocument(
                        InfoSetting.INFO_SCHEMA_ANIMATION_TREES, activeTreeDocumentInstance.getTreeName())
                        ? AnimationTreeEditorSetting.ANIMATION_TREE_EDITOR_MESSAGE_SAVED
                                + activeTreeDocumentInstance.getTreeName()
                        : infoManager.getRefusal());
    }

    public void revertActiveTree() {

        if (activeTreeDocumentInstance == null)
            return;

        infoManager.revertDocument(InfoSetting.INFO_SCHEMA_ANIMATION_TREES, activeTreeDocumentInstance.getTreeName());
        setStatusMessage(
                AnimationTreeEditorSetting.ANIMATION_TREE_EDITOR_MESSAGE_REVERTED
                        + activeTreeDocumentInstance.getTreeName());
    }

    public void deleteActiveTree() {

        if (activeTreeDocumentInstance == null)
            return;

        String treeName = activeTreeDocumentInstance.getTreeName();

        setStatusMessage(infoManager.deleteDocument(InfoSetting.INFO_SCHEMA_ANIMATION_TREES, treeName)
                ? AnimationTreeEditorSetting.ANIMATION_TREE_EDITOR_MESSAGE_DELETED + treeName
                : infoManager.getRefusal());
    }

    public boolean isTreeNameAvailable(String localName) {
        return FileUtility.isValidFileName(localName, EditorSetting.NAME_INPUT_MAX_LENGTH)
                && !infoManager.hasDocument(InfoSetting.INFO_SCHEMA_ANIMATION_TREES, toSiblingName(localName));
    }

    public boolean isActiveTreeName(String localName) {
        return activeTreeDocumentInstance != null
                && toLocalName(activeTreeDocumentInstance.getTreeName()).equals(localName);
    }

    public String getActiveLocalName() {
        return activeTreeDocumentInstance != null ? toLocalName(activeTreeDocumentInstance.getTreeName()) : "";
    }

    private String toSiblingName(String localName) {

        if (activeTreeDocumentInstance == null)
            return localName;

        String treeName = activeTreeDocumentInstance.getTreeName();
        int separator = treeName.lastIndexOf(InfoSetting.INFO_FOLDER_SEPARATOR);

        return separator == EngineSetting.INDEX_NOT_FOUND
                ? localName
                : treeName.substring(0, separator + InfoSetting.INFO_FOLDER_SEPARATOR.length()) + localName;
    }

    private String toLocalName(String treeName) {
        return treeName.substring(treeName.lastIndexOf(InfoSetting.INFO_FOLDER_SEPARATOR) + 1);
    }

    // Layers and Nodes \\

    public boolean isLayerNameValid(String layerName) {
        return activeTreeDocumentInstance != null
                && FileUtility.isValidFileName(layerName, EditorSetting.NAME_INPUT_MAX_LENGTH);
    }

    public void addLayer(String layerName) {

        if (!isLayerNameValid(layerName))
            return;

        animationTreeEditBranch.addLayer(activeTreeDocumentInstance, layerName);
        selectLayer(getLayerCount() - 1);
    }

    public void renameSelectedLayer(String layerName) {
        if (isLayerNameValid(layerName) && selectedLayerIndex < getLayerCount())
            animationTreeEditBranch.renameLayer(activeTreeDocumentInstance, selectedLayerIndex, layerName);
    }

    public String getSelectedLayerName() {

        ArpgObjectStruct layer = animationTreePropertyBranch.getLayerArpg();

        return layer != null
                ? ArpgUtility.getString(layer, AnimationTreeEditorSetting.ANIMATION_TREE_EDITOR_FIELD_NAME, "")
                : "";
    }

    public boolean isNodeNameAvailable(String nodeName) {
        return activeTreeDocumentInstance != null
                && selectedLayerIndex < getLayerCount()
                && FileUtility.isValidFileName(nodeName, EditorSetting.NAME_INPUT_MAX_LENGTH)
                && !getNodeNames().contains(nodeName);
    }

    public void addNode(String nodeName) {

        if (!isNodeNameAvailable(nodeName))
            return;

        ObjectArrayList<String> clipNames = getClipNames();

        animationTreeEditBranch.addNode(
                activeTreeDocumentInstance,
                selectedLayerIndex,
                nodeName,
                clipNames.isEmpty() ? "" : clipNames.get(0));
        selectNode(nodeName);
    }

    public void renameSelectedNode(String nodeName) {

        if (selectedNodeName == null || !isNodeNameAvailable(nodeName))
            return;

        String previous = selectedNodeName;

        this.selectedNodeName = nodeName;
        animationTreeEditBranch.renameNode(activeTreeDocumentInstance, selectedLayerIndex, previous, nodeName);
    }

    public String getSelectedNodeName() {
        return selectedNodeName;
    }

    // Views \\

    public void setView(AnimationTreeEditorView view) {

        this.view = view;
        notifyChanged();
    }

    // Selection \\

    void selectLayer(int layerIndex) {

        this.selectedLayerIndex = layerIndex;
        this.selectedNodeName = null;
        resolveSelection();
        notifyChanged();
    }

    void selectNode(String nodeName) {

        this.selectedNodeName = nodeName;
        notifyChanged();
    }

    // Simulation \\

    void setMovementState(EntityState movementState) {

        this.movementState = movementState;
        notifyChanged();
    }

    void setParameter(AnimationParameter parameter, float value) {

        parameters[parameter.ordinal()] = value;
        notifyChanged();
    }

    void chooseAction(EntityAction action) {

        this.chosenAction = action;
        notifyChanged();
    }

    void playAction() {

        float duration = resolveActionDuration(chosenAction);

        if (duration <= 0f) {
            setStatusMessage(
                    AnimationTreeEditorSetting.ANIMATION_TREE_EDITOR_MESSAGE_NO_ACTION
                            + ArpgUtility.toEnumName(chosenAction));
            return;
        }

        this.playingAction = chosenAction;
        this.actionPhase = 0f;
        this.actionDuration = duration;
        this.actionSequence++;
        notifyChanged();
    }

    private float resolveActionDuration(EntityAction action) {

        if (activeTreeDocumentInstance == null || !activeTreeDocumentInstance.hasPreviewTree())
            return 0f;

        AnimationTreeHandle animationTreeHandle = activeTreeDocumentInstance.getPreviewTree();

        for (int i = 0; i < animationTreeHandle.getLayerCount(); i++) {

            AnimationLayerStruct animationLayerStruct = animationTreeHandle.getLayer(i);

            if (!animationLayerStruct.hasActionNode(action.ordinal()))
                continue;

            AnimationNodeStruct animationNodeStruct =
                    animationLayerStruct.getNode(animationLayerStruct.getActionNode(action.ordinal()));
            return animationNodeStruct.getClip(0).getDuration() / animationNodeStruct.getRate();
        }

        return 0f;
    }

    // Character \\

    public ObjectArrayList<String> getCharacterNames() {
        return activeTreeDocumentInstance != null && activeTreeDocumentInstance.hasRig()
                ? entityManager.getTemplateNamesForRig(activeTreeDocumentInstance.getRigHandle())
                : new ObjectArrayList<>();
    }

    void cycleCharacter(int direction) {

        ObjectArrayList<String> characterNames = getCharacterNames();

        if (characterNames.isEmpty())
            return;

        int current = Math.max(0, characterNames.indexOf(characterName));

        this.characterName = characterNames.get(Math.floorMod(current + direction, characterNames.size()));
        notifyChanged();
    }

    // Entities \\

    public ObjectArrayList<String> getEntityNames() {

        ObjectArrayList<String> entityNames = entityManager.getTemplateNames();

        entityNames.removeIf(entityName -> resolveEntityTree(entityName) == null);

        return entityNames;
    }

    void pickEntity(String entityName) {

        String treeName = resolveEntityTree(entityName);

        if (treeName == null)
            return;

        this.characterName = entityName;
        infoManager.selectEntry(InfoSetting.INFO_SCHEMA_ANIMATION_TREES, treeName, treeName);
        notifyChanged();
    }

    private String resolveEntityTree(String entityName) {

        EntityData entityData = entityManager.getEntityHandleFromTemplateName(entityName).getEntityData();
        RaceData raceData = entityData.getRaceData();

        if (raceData.getRigHandle() == null || raceData.getGenderCount() == 0)
            return null;

        return raceData.getGender(raceData.getDefaultGenderID()).getAnimationTreeHandle().getTreeName();
    }

    ObjectArrayList<String> getClipNames() {

        ObjectArrayList<String> clipNames = new ObjectArrayList<>();
        String rigName =
                ArpgUtility.getString(getTreeArpg(), AnimationTreeEditorSetting.ANIMATION_TREE_EDITOR_FIELD_RIG, "");
        ObjectArrayList<InfoEntryStruct> clips = infoManager.getEntries(InfoSetting.INFO_SCHEMA_ANIMATIONS);

        for (int i = 0; i < clips.size(); i++)
            if (rigName.equals(ArpgUtility.getString(
                    clips.get(i).getArpg(), AnimationEditorSetting.ANIMATION_EDITOR_FIELD_RIG, "")))
                clipNames.add(clips.get(i).getEntryName());

        clipNames.sort(String.CASE_INSENSITIVE_ORDER);

        return clipNames;
    }

    // Panel \\

    public void select(String key) {
        if (CharacterViewUtility.getKeyName(key).equals(AnimationTreeEditorSetting.ANIMATION_TREE_EDITOR_KEY_ENTITY))
            pickEntity(CharacterViewUtility.getKeyArgument(key));
        else if (activeTreeDocumentInstance != null)
            animationTreePropertyBranch.select(key);
    }

    public void step(String key, int direction) {
        if (activeTreeDocumentInstance != null)
            animationTreePropertyBranch.step(activeTreeDocumentInstance, key, direction);
    }

    public void cycle(String key, int direction) {
        if (activeTreeDocumentInstance != null)
            animationTreePropertyBranch.cycle(activeTreeDocumentInstance, key, direction);
    }

    public void act(String key) {
        if (activeTreeDocumentInstance != null)
            animationTreePropertyBranch.act(activeTreeDocumentInstance, key);
    }

    public String getValueText(String key) {
        return activeTreeDocumentInstance != null ? animationTreePropertyBranch.getValueText(key) : "";
    }

    public boolean isValueValid(String key, String text) {
        return activeTreeDocumentInstance != null && animationTreePropertyBranch.isValueValid(key, text);
    }

    public void setValue(String key, String text) {
        if (isValueValid(key, text))
            animationTreePropertyBranch.setValue(activeTreeDocumentInstance, key, text);
    }

    public void buildSimulationRows(ObjectArrayList<CharacterViewRowStruct> rows) {
        if (activeTreeDocumentInstance != null)
            animationTreeRowBranch.buildSimulationRows(rows);
    }

    public void buildEntityRows(ObjectArrayList<CharacterViewRowStruct> rows) {
        animationTreeRowBranch.buildEntityRows(rows);
    }

    public void buildPropertyRows(ObjectArrayList<CharacterViewRowStruct> rows) {
        if (activeTreeDocumentInstance != null)
            animationTreeRowBranch.buildPropertyRows(activeTreeDocumentInstance, rows);
    }

    // Layers \\

    public void buildLayers(ObjectArrayList<LayerNodeStruct> roots) {
        if (activeTreeDocumentInstance != null)
            animationTreeRowBranch.buildLayers(roots);
    }

    // Graph \\

    public void buildGraph(NodeGraphStruct nodeGraphStruct) {
        if (activeTreeDocumentInstance != null)
            animationTreeGraphBranch.buildGraph(nodeGraphStruct);
    }

    public void pickGraphNode(String nodeKey) {
        if (activeTreeDocumentInstance != null)
            animationTreeGraphBranch.pickNode(nodeKey);
    }

    // Status \\

    void notifyChanged() {
        revision++;
    }

    void setStatusMessage(String statusMessage) {

        this.statusMessage = statusMessage;
        editorMessageManager.report(statusMessage);
        notifyChanged();
    }

    // Accessible \\

    public TreeDocumentInstance getActiveDocument() {
        return activeTreeDocumentInstance;
    }

    public boolean hasActiveDocument() {
        return activeTreeDocumentInstance != null;
    }

    ArpgObjectStruct getTreeArpg() {

        InfoEntryStruct infoEntryStruct = infoManager.findEntry(
                InfoSetting.INFO_SCHEMA_ANIMATION_TREES,
                activeTreeDocumentInstance.getTreeName(),
                activeTreeDocumentInstance.getTreeName());

        return infoEntryStruct != null ? infoEntryStruct.getArpg() : null;
    }

    int getLayerCount() {
        return animationTreePropertyBranch.getLayerCount();
    }

    ObjectArrayList<String> getNodeNames() {
        return animationTreePropertyBranch.getNodeNames();
    }

    public AnimationTreeEditorView getView() {
        return view;
    }

    public int getSelectedLayerIndex() {
        return selectedLayerIndex;
    }

    public String getCharacterName() {
        return characterName;
    }

    public EntityState getMovementState() {
        return movementState;
    }

    public float getParameter(AnimationParameter parameter) {
        return parameters[parameter.ordinal()];
    }

    public EntityAction getChosenAction() {
        return chosenAction;
    }

    public EntityAction getPlayingAction() {
        return playingAction;
    }

    public float getActionPhase() {
        return actionPhase;
    }

    public int getActionSequence() {
        return actionSequence;
    }

    public int getRevision() {
        return revision;
    }

    public String getStatusText() {

        statusStringBuilder.setLength(0);

        if (activeTreeDocumentInstance == null)
            statusStringBuilder.append(AnimationTreeEditorSetting.ANIMATION_TREE_EDITOR_STATUS_NO_TREE);
        else
            appendDocumentStatus(statusStringBuilder);

        if (statusMessage != null)
            statusStringBuilder.append(CharacterEditorSetting.CHARACTER_VIEW_STATUS_SEPARATOR).append(statusMessage);

        return statusStringBuilder.toString();
    }

    private void appendDocumentStatus(StringBuilder statusStringBuilder) {

        statusStringBuilder.append(activeTreeDocumentInstance.getTreeName());

        if (infoManager.isDocumentDirty(
                InfoSetting.INFO_SCHEMA_ANIMATION_TREES, activeTreeDocumentInstance.getTreeName()))
            statusStringBuilder.append(CharacterEditorSetting.CHARACTER_VIEW_DIRTY_MARKER);

        statusStringBuilder.append(CharacterEditorSetting.CHARACTER_VIEW_STATUS_SEPARATOR).append(view.getLabel());
        statusStringBuilder.append(
                CharacterEditorSetting.CHARACTER_VIEW_STATUS_SEPARATOR).append(ArpgUtility.toEnumName(movementState));

        if (playingAction != EntityAction.NONE)
            statusStringBuilder.append(
                    CharacterEditorSetting.CHARACTER_VIEW_STATUS_SEPARATOR).append(
                    ArpgUtility.toEnumName(playingAction));

        if (!activeTreeDocumentInstance.hasRig())
            statusStringBuilder.append(CharacterEditorSetting.CHARACTER_VIEW_STATUS_SEPARATOR)
                    .append(AnimationTreeEditorSetting.ANIMATION_TREE_EDITOR_STATUS_NO_RIG);
        else if (characterName == null)
            statusStringBuilder.append(CharacterEditorSetting.CHARACTER_VIEW_STATUS_SEPARATOR)
                    .append(AnimationTreeEditorSetting.ANIMATION_TREE_EDITOR_STATUS_NO_CHARACTER);

        if (activeTreeDocumentInstance.hasPreviewError())
            statusStringBuilder.append(CharacterEditorSetting.CHARACTER_VIEW_STATUS_SEPARATOR)
                    .append(CharacterEditorSetting.CHARACTER_VIEW_MESSAGE_PREVIEW_REFUSED)
                    .append(activeTreeDocumentInstance.getPreviewError());
    }
}
