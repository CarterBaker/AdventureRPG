package editor.bootstrap.layoutplannerpipeline.layoutplannermanager;

import java.util.Objects;

import application.bootstrap.worldpipeline.WorldSetting;
import application.bootstrap.worldpipeline.architecture.ArchitectureHandle;
import application.bootstrap.worldpipeline.construct.ConstructType;
import application.bootstrap.worldpipeline.constructmanager.ConstructManager;
import application.bootstrap.worldpipeline.layout.LayoutPart;
import application.bootstrap.worldpipeline.layout.LayoutRoadKind;
import application.bootstrap.worldpipeline.world.WorldPlacementKind;
import application.bootstrap.worldpipeline.world.WorldPlacementStruct;
import application.bootstrap.worldpipeline.worldmanager.WorldManager;
import editor.bootstrap.charactereditorpipeline.charactereditor.CharacterViewRowStruct;
import editor.bootstrap.infopipeline.InfoSetting;
import editor.bootstrap.infopipeline.infoentry.InfoEntryStruct;
import editor.bootstrap.infopipeline.infomanager.InfoManager;
import editor.bootstrap.layerspipeline.layers.LayerNodeStruct;
import editor.bootstrap.layoutplannerpipeline.LayoutPlannerSetting;
import editor.bootstrap.layoutplannerpipeline.layoutplanner.LayoutPlannerLayer;
import editor.bootstrap.layoutplannerpipeline.layoutplanner.LayoutPlannerNode;
import editor.bootstrap.layoutplannerpipeline.layoutplanner.LayoutPlannerParameter;
import editor.bootstrap.layoutplannerpipeline.layoutplanner.LayoutPlannerRole;
import editor.bootstrap.propertiespipeline.util.PaletteRowUtility;
import editor.bootstrap.propertiespipeline.util.PlannerFieldUtility;
import editor.bootstrap.settlementplannerpipeline.SettlementPlannerSetting;
import editor.bootstrap.tabpipeline.editormessagemanager.EditorMessageManager;
import editor.bootstrap.worldeditorpipeline.worldeditormanager.WorldEditorManager;
import engine.root.EngineSetting;
import engine.root.ManagerPackage;
import engine.root.UtilityPackage.InternalException;
import engine.util.arpg.ArpgArrayStruct;
import engine.util.arpg.ArpgObjectStruct;
import engine.util.arpg.ArpgUtility;
import it.unimi.dsi.fastutil.objects.ObjectArrayList;

public class LayoutPlannerManager extends ManagerPackage {

    /*
     * Owns the Layout Planner's shared state: the layout designed, the one
     * the Hierarchy and the Palette tab pick, the node of it picked in the
     * Layers tab and for a Step node which step, which layers the preview
     * hides, the kind of road the Roads
     * node edits, and how the preview is planned: the architecture it is
     * built in, empty for the one the ground under it picks, the numbered
     * variant it is planned from and the site it stands at, among the places
     * the world names. The Layers tab lists the layout as nodes, Layout the
     * root and under it Ground, Roads and every step it is planned through,
     * each labelled with what its fields say and each step's eye hiding the
     * layer its part lays; the Properties tab holds the fields of the node
     * picked, each with a slider and a typed value, edited through
     * PlannerFieldUtility in the layout's entry, in the step picked among its
     * steps, or, for the Roads node, in the road construct the preview's
     * architecture draws for the kind picked, a step showing only what its
     * part reads, and its roles, each stepped round every tag a construct of
     * the type its part draws carries. Every
     * road and partial construct edited, here, in the Connections tab or in
     * the Info Panel, is rebuilt live, saved or not, and the active world
     * restreams with it. The Tools tab's Preview actions plan the next
     * variant or site, and the File menu makes layouts and saves and reverts
     * whatever the node picked edits.
     */

    // Internal
    private InfoManager infoManager;
    private ConstructManager constructManager;
    private WorldManager worldManager;
    private WorldEditorManager worldEditorManager;
    private EditorMessageManager editorMessageManager;

    // Choice
    private String layoutName;
    private LayoutPlannerNode node;
    private int stepIndex;
    private boolean[] hidden;
    private LayoutRoadKind roadKind;

    // Preview
    private String architectureName;
    private ArchitectureHandle plannedArchitectureHandle;
    private int layout;
    private int site;

    // Status
    private String statusMessage;
    private int revision;

    // Internal \\

    @Override
    protected void create() {

        // Choice
        this.node = LayoutPlannerNode.LAYOUT;
        this.stepIndex = EngineSetting.INDEX_NOT_FOUND;
        this.hidden = new boolean[LayoutPlannerLayer.values().length];
        this.roadKind = LayoutRoadKind.STREET;

        // Preview
        this.architectureName = "";
        this.layout = SettlementPlannerSetting.SETTLEMENT_PLANNER_LAYOUT_DEFAULT;

        // Status
        this.statusMessage = "";
    }

    @Override
    protected void get() {

        this.infoManager = get(InfoManager.class);
        this.constructManager = get(ConstructManager.class);
        this.worldManager = get(WorldManager.class);
        this.worldEditorManager = get(WorldEditorManager.class);
        this.editorMessageManager = get(EditorMessageManager.class);
    }

    @Override
    protected void awake() {

        infoManager.addSelectionListener(
                InfoSetting.INFO_SCHEMA_LAYOUTS, entry -> applySelection(entry.getEntryName()));
        infoManager.addChangeListener(InfoSetting.INFO_SCHEMA_LAYOUTS, this::applyChange);
        infoManager.addChangeListener(InfoSetting.INFO_SCHEMA_CONSTRUCTS, this::rebuildLaid);
    }

    // Selection \\

    public void selectLayout(String selectedName) {

        infoManager.selectEntry(InfoSetting.INFO_SCHEMA_LAYOUTS, selectedName, selectedName);
        applySelection(selectedName);
    }

    private void applySelection(String selectedName) {

        if (Objects.equals(selectedName, layoutName))
            return;

        this.layoutName = selectedName;
        settleNode();
        notifyChanged();
    }

    private void applyChange(InfoEntryStruct infoEntryStruct) {

        if (!infoEntryStruct.getEntryName().equals(layoutName))
            return;

        settleNode();
        notifyChanged();
    }

    private void settleNode() {

        if (node != LayoutPlannerNode.STEP || findStepPart(stepIndex) != null)
            return;

        this.node = LayoutPlannerNode.LAYOUT;
        this.stepIndex = EngineSetting.INDEX_NOT_FOUND;
    }

    public boolean focusLayout() {

        if (layoutName == null) {
            setStatusMessage(LayoutPlannerSetting.LAYOUT_PLANNER_MESSAGE_NONE);
            return false;
        }

        infoManager.selectEntry(InfoSetting.INFO_SCHEMA_LAYOUTS, layoutName, layoutName);

        return true;
    }

    // Roads \\

    private void rebuildLaid(InfoEntryStruct infoEntryStruct) {

        String constructName = infoEntryStruct.getEntryName();

        if (!constructManager.hasConstruct(constructName)
                || constructManager.getConstructHandleFromConstructName(constructName).getType()
                        == ConstructType.SIMPLE)
            return;

        try {
            constructManager.rebuildConstruct(constructName, infoEntryStruct.getArpg());
        } catch (InternalException e) {
            errorLog(e.getMessage());
            setStatusMessage(LayoutPlannerSetting.LAYOUT_PLANNER_MESSAGE_ROAD_REFUSED + e.getMessage());
            return;
        }

        worldEditorManager.restreamWorld(worldManager.getActiveWorld());

        setStatusMessage(LayoutPlannerSetting.LAYOUT_PLANNER_MESSAGE_ROAD_LIVE + constructName);
    }

    private String resolveRoadName() {
        return constructManager.resolveRoad(roadKind, plannedArchitectureHandle).getConstructName();
    }

    private void stepRoadKind(int steps) {

        LayoutRoadKind[] kinds = LayoutRoadKind.values();

        this.roadKind = kinds[Math.floorMod(roadKind.ordinal() + steps, kinds.length)];
        notifyChanged();
    }

    private LayoutRoadKind findRoadKind(String text) {

        LayoutRoadKind[] kinds = LayoutRoadKind.values();

        for (int i = 0; i < kinds.length; i++)
            if (kinds[i].getTag().equalsIgnoreCase(text.strip()))
                return kinds[i];

        return null;
    }

    private String describeRoadKind() {
        return roadKind.getTag() + LayoutPlannerSetting.LAYOUT_PLANNER_LABEL_SEPARATOR + resolveRoadName();
    }

    public void setPlannedArchitecture(ArchitectureHandle plannedArchitectureHandle) {
        this.plannedArchitectureHandle = plannedArchitectureHandle;
    }

    // Fields Target \\

    private String resolveSchema(LayoutPlannerNode edited) {
        return edited.editsRoad ? InfoSetting.INFO_SCHEMA_CONSTRUCTS : InfoSetting.INFO_SCHEMA_LAYOUTS;
    }

    private String resolveEntryName(LayoutPlannerNode edited) {
        return edited.editsRoad ? resolveRoadName() : layoutName;
    }

    // Layers \\

    public void buildLayers(ObjectArrayList<LayerNodeStruct> roots) {

        LayerNodeStruct rootLayerNodeStruct = new LayerNodeStruct(
                LayoutPlannerNode.LAYOUT.name(), describeNode(LayoutPlannerNode.LAYOUT, EngineSetting.INDEX_NOT_FOUND),
                true, false, true);

        if (node == LayoutPlannerNode.LAYOUT)
            rootLayerNodeStruct.markChosen();

        rootLayerNodeStruct.addChild(buildFixedLayer(LayoutPlannerNode.GROUND));
        rootLayerNodeStruct.addChild(buildFixedLayer(LayoutPlannerNode.ROADS));

        for (int i = 0; i < countSteps(); i++) {

            LayoutPart part = findStepPart(i);

            if (part == null)
                continue;

            rootLayerNodeStruct.addChild(new LayerNodeStruct(
                    LayoutPlannerSetting.LAYOUT_PLANNER_STEP_KEY_PREFIX + i,
                    describeNode(LayoutPlannerNode.STEP, i),
                    node == LayoutPlannerNode.STEP && stepIndex == i, true,
                    !hidden[LayoutPlannerLayer.of(part).ordinal()]));
        }

        roots.add(rootLayerNodeStruct);
    }

    private LayerNodeStruct buildFixedLayer(LayoutPlannerNode fixed) {
        return new LayerNodeStruct(fixed.name(), describeNode(fixed, EngineSetting.INDEX_NOT_FOUND), node == fixed,
                false, true);
    }

    public void selectLayer(String layerKey) {

        boolean step = layerKey.startsWith(LayoutPlannerSetting.LAYOUT_PLANNER_STEP_KEY_PREFIX);
        LayoutPlannerNode selected = step ? LayoutPlannerNode.STEP : LayoutPlannerNode.valueOf(layerKey);
        int selectedStep = step ? toStepIndex(layerKey) : EngineSetting.INDEX_NOT_FOUND;

        if (selected == node && selectedStep == stepIndex)
            return;

        this.node = selected;
        this.stepIndex = selectedStep;
        notifyChanged();
    }

    public void toggleLayerShown(String layerKey) {

        if (!layerKey.startsWith(LayoutPlannerSetting.LAYOUT_PLANNER_STEP_KEY_PREFIX))
            return;

        LayoutPart part = findStepPart(toStepIndex(layerKey));

        if (part == null)
            return;

        int layer = LayoutPlannerLayer.of(part).ordinal();

        hidden[layer] = !hidden[layer];
        notifyChanged();
    }

    private int toStepIndex(String layerKey) {
        return Integer.parseInt(layerKey.substring(LayoutPlannerSetting.LAYOUT_PLANNER_STEP_KEY_PREFIX.length()));
    }

    private String describeNode(LayoutPlannerNode described, int step) {

        LayoutPart part = described == LayoutPlannerNode.STEP ? findStepPart(step) : null;
        StringBuilder labelStringBuilder = new StringBuilder(described.displayName);

        if (part != null)
            labelStringBuilder.append(LayoutPlannerSetting.LAYOUT_PLANNER_STEP_NUMBER_SEPARATOR).append(step + 1)
                    .append(LayoutPlannerSetting.LAYOUT_PLANNER_LABEL_SEPARATOR)
                    .append(ArpgUtility.toEnumName(part));

        if (layoutName == null)
            return labelStringBuilder.toString();

        LayoutPlannerParameter[] parameters = LayoutPlannerParameter.values();
        int shown = 0;

        for (int i = 0; i < parameters.length && shown < LayoutPlannerSetting.LAYOUT_PLANNER_SUMMARY_PARAMETERS; i++) {

            if (!shows(parameters[i], described, part))
                continue;

            labelStringBuilder.append(shown == 0
                    ? LayoutPlannerSetting.LAYOUT_PLANNER_LABEL_SEPARATOR
                    : LayoutPlannerSetting.LAYOUT_PLANNER_VALUE_SEPARATOR)
                    .append(formatValue(parameters[i], described == LayoutPlannerNode.STEP ? step
                            : EngineSetting.INDEX_NOT_FOUND));
            shown++;
        }

        return labelStringBuilder.toString();
    }

    private boolean shows(LayoutPlannerParameter parameter, LayoutPlannerNode shownNode, LayoutPart part) {
        return parameter.node == shownNode && (shownNode != LayoutPlannerNode.STEP || part != null
                && (parameter.key.equals(WorldSetting.LAYOUT_KEY_ODDS) || part.readsKey(parameter.key)));
    }

    // Steps \\

    private int countSteps() {

        InfoEntryStruct infoEntryStruct = findEntry();

        return infoEntryStruct != null && ArpgUtility.hasArray(infoEntryStruct.getArpg(), WorldSetting.LAYOUT_KEY_STEPS)
                ? infoEntryStruct.getArpg().getAsArray(WorldSetting.LAYOUT_KEY_STEPS).size()
                : 0;
    }

    private ArpgObjectStruct findStep(int step) {

        if (step < 0 || step >= countSteps())
            return null;

        return findEntry().getArpg().getAsArray(WorldSetting.LAYOUT_KEY_STEPS).get(step).getAsObject();
    }

    private LayoutPart findStepPart(int step) {

        ArpgObjectStruct stepArpg = findStep(step);
        String partName = stepArpg != null ? ArpgUtility.getString(stepArpg, WorldSetting.LAYOUT_KEY_PART, "") : "";

        for (LayoutPart part : LayoutPart.VALUES)
            if (part.name().equalsIgnoreCase(partName))
                return part;

        return null;
    }

    private int resolveElement(LayoutPlannerParameter parameter) {
        return parameter.node == LayoutPlannerNode.STEP ? stepIndex : EngineSetting.INDEX_NOT_FOUND;
    }

    // Palette \\

    public void buildPaletteRows(ObjectArrayList<CharacterViewRowStruct> rows) {

        rows.add(CharacterViewRowStruct.header(LayoutPlannerSetting.LAYOUT_PLANNER_PALETTE_LAYOUTS));
        PaletteRowUtility.addEntryRows(
                infoManager, rows, InfoSetting.INFO_SCHEMA_LAYOUTS, LayoutPlannerSetting.LAYOUT_PLANNER_ROW_LAYOUT,
                layoutName);

        rows.add(CharacterViewRowStruct.header(LayoutPlannerSetting.LAYOUT_PLANNER_PALETTE_ARCHITECTURES));
        rows.add(
                CharacterViewRowStruct.item(
                        LayoutPlannerSetting.LAYOUT_PLANNER_ROW_ARCHITECTURE,
                        LayoutPlannerSetting.LAYOUT_PLANNER_LABEL_BY_BIOME, architectureName.isEmpty()));
        PaletteRowUtility.addEntryRows(
                infoManager, rows, InfoSetting.INFO_SCHEMA_ARCHITECTURES,
                LayoutPlannerSetting.LAYOUT_PLANNER_ROW_ARCHITECTURE, architectureName);
    }

    public void choosePaletteRow(String rowKey) {

        if (rowKey.startsWith(LayoutPlannerSetting.LAYOUT_PLANNER_ROW_LAYOUT)) {
            selectLayout(rowKey.substring(LayoutPlannerSetting.LAYOUT_PLANNER_ROW_LAYOUT.length()));
            return;
        }

        this.architectureName = rowKey.substring(LayoutPlannerSetting.LAYOUT_PLANNER_ROW_ARCHITECTURE.length());
        notifyChanged();
    }

    // Fields \\

    public void buildFieldRows(ObjectArrayList<CharacterViewRowStruct> rows) {

        rows.add(CharacterViewRowStruct.header(node.displayName + LayoutPlannerSetting.LAYOUT_PLANNER_FIELDS_SUFFIX));

        if (layoutName == null)
            return;

        if (node.editsRoad)
            rows.add(
                    CharacterViewRowStruct.choice(
                            LayoutPlannerSetting.LAYOUT_PLANNER_KEY_ROAD_KIND,
                            LayoutPlannerSetting.LAYOUT_PLANNER_LABEL_ROAD_KIND, describeRoadKind()));

        String schemaName = resolveSchema(node);
        String entryName = resolveEntryName(node);
        LayoutPart part = node == LayoutPlannerNode.STEP ? findStepPart(stepIndex) : null;
        LayoutPlannerParameter[] parameters = LayoutPlannerParameter.values();

        for (int i = 0; i < parameters.length; i++) {

            if (!shows(parameters[i], node, part))
                continue;

            rows.add(PlannerFieldUtility.toRow(infoManager, schemaName, entryName, parameters[i],
                    resolveElement(parameters[i])));
        }

        if (part == null)
            return;

        LayoutPlannerRole[] roles = LayoutPlannerRole.values();

        for (int i = 0; i < roles.length; i++)
            if (part.readsKey(roles[i].key))
                rows.add(CharacterViewRowStruct.choice(roles[i].name(), roles[i].label, describeRole(roles[i])));
    }

    public void stepField(String key, int steps) {

        if (isRoadKind(key)) {
            stepRoadKind(steps);
            return;
        }

        if (isRole(key)) {
            stepRole(LayoutPlannerRole.valueOf(key), steps);
            return;
        }

        LayoutPlannerParameter parameter = LayoutPlannerParameter.valueOf(key);

        if (!PlannerFieldUtility.step(
                infoManager, resolveSchema(parameter.node), resolveEntryName(parameter.node), parameter,
                resolveElement(parameter), steps)) {
            setStatusMessage(LayoutPlannerSetting.LAYOUT_PLANNER_MESSAGE_NONE);
            return;
        }

        setStatusMessage(
                LayoutPlannerSetting.LAYOUT_PLANNER_MESSAGE_SET + parameter.label + " " + formatValue(parameter));
    }

    public String getFieldText(String key) {

        if (isRoadKind(key))
            return roadKind.getTag();

        return isRole(key)
                ? readRole(LayoutPlannerRole.valueOf(key))
                : formatValue(LayoutPlannerParameter.valueOf(key));
    }

    public boolean isFieldValid(String key, String text) {

        if (isRoadKind(key))
            return findRoadKind(text) != null;

        return isRole(key)
                ? isRoleValid(LayoutPlannerRole.valueOf(key), text.strip())
                : LayoutPlannerParameter.valueOf(key).choices == null && PlannerFieldUtility.parse(text) != null;
    }

    public void setField(String key, String text) {

        if (isRoadKind(key)) {
            this.roadKind = findRoadKind(text);
            notifyChanged();
            return;
        }

        if (isRole(key)) {
            writeRole(LayoutPlannerRole.valueOf(key), text.strip());
            return;
        }

        LayoutPlannerParameter parameter = LayoutPlannerParameter.valueOf(key);
        Float value = PlannerFieldUtility.parse(text);

        if (value == null)
            return;

        if (!PlannerFieldUtility.set(
                infoManager, resolveSchema(parameter.node), resolveEntryName(parameter.node), parameter,
                resolveElement(parameter), value)) {
            setStatusMessage(LayoutPlannerSetting.LAYOUT_PLANNER_MESSAGE_NONE);
            return;
        }

        setStatusMessage(
                LayoutPlannerSetting.LAYOUT_PLANNER_MESSAGE_SET + parameter.label + " " + formatValue(parameter));
    }

    private String formatValue(LayoutPlannerParameter parameter) {
        return formatValue(parameter, resolveElement(parameter));
    }

    private String formatValue(LayoutPlannerParameter parameter, int element) {
        return PlannerFieldUtility.format(
                infoManager, resolveSchema(parameter.node), resolveEntryName(parameter.node), parameter, element);
    }

    private boolean isRoadKind(String key) {
        return key.equals(LayoutPlannerSetting.LAYOUT_PLANNER_KEY_ROAD_KIND);
    }

    // Roles \\

    private boolean isRole(String key) {
        return key.startsWith(LayoutPlannerSetting.LAYOUT_PLANNER_ROLE_KEY_PREFIX);
    }

    private String readRole(LayoutPlannerRole role) {

        ArpgObjectStruct stepArpg = findStep(stepIndex);

        return stepArpg != null ? ArpgUtility.getString(stepArpg, role.key, "") : "";
    }

    private String describeRole(LayoutPlannerRole role) {

        String roleName = readRole(role);

        return roleName.isEmpty() ? LayoutPlannerSetting.LAYOUT_PLANNER_LABEL_NO_ROLE : roleName;
    }

    private boolean isRoleValid(LayoutPlannerRole role, String roleName) {
        return gatherRoles(role).contains(roleName);
    }

    private void stepRole(LayoutPlannerRole role, int steps) {

        ObjectArrayList<String> roleNames = gatherRoles(role);

        if (roleNames.isEmpty())
            return;

        int current = Math.max(0, roleNames.indexOf(readRole(role)));

        writeRole(role, roleNames.get(Math.floorMod(current + steps, roleNames.size())));
    }

    private void writeRole(LayoutPlannerRole role, String roleName) {

        int step = stepIndex;

        if (findStep(step) == null) {
            setStatusMessage(LayoutPlannerSetting.LAYOUT_PLANNER_MESSAGE_NONE);
            return;
        }

        infoManager.editEntry(
                InfoSetting.INFO_SCHEMA_LAYOUTS, layoutName, layoutName,
                layoutArpg -> layoutArpg.getAsArray(WorldSetting.LAYOUT_KEY_STEPS).get(step).getAsObject()
                        .addProperty(role.key, roleName));
        setStatusMessage(LayoutPlannerSetting.LAYOUT_PLANNER_MESSAGE_SET + role.label + " " + roleName);
    }

    private ObjectArrayList<String> gatherRoles(LayoutPlannerRole role) {

        ObjectArrayList<String> roleNames = new ObjectArrayList<>();
        ObjectArrayList<InfoEntryStruct> constructs = infoManager.getEntries(InfoSetting.INFO_SCHEMA_CONSTRUCTS);
        LayoutPart part = findStepPart(stepIndex);

        if (part == null)
            return roleNames;

        for (int i = 0; i < constructs.size(); i++) {

            ArpgObjectStruct constructArpg = constructs.get(i).getArpg();

            if (ConstructType.read(constructArpg) != part.getDrawnType()
                    || !ArpgUtility.hasArray(constructArpg, WorldSetting.CONSTRUCT_KEY_TAGS))
                continue;

            ArpgArrayStruct tagsArpg = constructArpg.getAsArray(WorldSetting.CONSTRUCT_KEY_TAGS);

            for (int t = 0; t < tagsArpg.size(); t++) {

                String roleName = tagsArpg.get(t).getAsString();

                if (!roleNames.contains(roleName))
                    roleNames.add(roleName);
            }
        }

        roleNames.sort(null);

        return roleNames;
    }

    private InfoEntryStruct findEntry() {

        if (layoutName == null || !infoManager.hasDocument(InfoSetting.INFO_SCHEMA_LAYOUTS, layoutName))
            return null;

        return infoManager.findEntry(InfoSetting.INFO_SCHEMA_LAYOUTS, layoutName, layoutName);
    }

    // Actions \\

    public void act(String actionKey) {

        if (actionKey.equals(LayoutPlannerSetting.LAYOUT_PLANNER_KEY_NEXT_LAYOUT))
            this.layout++;
        else if (actionKey.equals(LayoutPlannerSetting.LAYOUT_PLANNER_KEY_NEXT_SITE))
            this.site++;
        else
            return;

        notifyChanged();
    }

    public WorldPlacementStruct resolvePlacement(ObjectArrayList<WorldPlacementStruct> sites) {

        WorldPlacementStruct standingWorldPlacementStruct =
                sites.isEmpty() ? null : sites.get(Math.floorMod(site, sites.size()));

        return new WorldPlacementStruct(
                WorldPlacementKind.SETTLEMENT, layoutName, architectureName, layout,
                standingWorldPlacementStruct != null ? standingWorldPlacementStruct.getWorldX() : 0L,
                standingWorldPlacementStruct != null ? standingWorldPlacementStruct.getWorldZ() : 0L, 0);
    }

    // File \\

    public void save() {

        if (!focusLayout())
            return;

        String entryName = resolveEntryName(node);
        String message = infoManager.saveDocument(resolveSchema(node), entryName)
                ? LayoutPlannerSetting.LAYOUT_PLANNER_MESSAGE_SAVED
                : LayoutPlannerSetting.LAYOUT_PLANNER_MESSAGE_SAVE_FAILED;

        setStatusMessage(message + entryName);
    }

    public void revert() {

        if (!focusLayout())
            return;

        String entryName = resolveEntryName(node);

        infoManager.revertDocument(resolveSchema(node), entryName);
        setStatusMessage(LayoutPlannerSetting.LAYOUT_PLANNER_MESSAGE_REVERTED + entryName);
    }

    // Status \\

    public void setStatusMessage(String message) {

        this.statusMessage = message;
        editorMessageManager.report(message);
        notifyChanged();
    }

    private void notifyChanged() {
        this.revision++;
    }

    // Accessible \\

    public String getLayoutName() {
        return layoutName;
    }

    public boolean isHidden(LayoutPlannerLayer hiddenLayer) {
        return hidden[hiddenLayer.ordinal()];
    }

    public String getArchitectureName() {
        return architectureName;
    }

    public int getLayout() {
        return layout;
    }

    public String getStatusMessage() {
        return statusMessage;
    }

    public int getRevision() {
        return revision;
    }
}
