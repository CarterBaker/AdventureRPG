package editor.bootstrap.layoutplannerpipeline.layoutplannermanager;

import java.util.Objects;

import application.bootstrap.worldpipeline.WorldSetting;
import application.bootstrap.worldpipeline.architecture.ArchitectureHandle;
import application.bootstrap.worldpipeline.construct.ConstructType;
import application.bootstrap.worldpipeline.constructmanager.ConstructManager;
import application.bootstrap.worldpipeline.layout.LayoutKind;
import application.bootstrap.worldpipeline.layout.LayoutRoadKind;
import application.bootstrap.worldpipeline.world.WorldHandle;
import application.bootstrap.worldpipeline.world.WorldPlacementKind;
import application.bootstrap.worldpipeline.world.WorldPlacementStruct;
import application.bootstrap.worldpipeline.worldmanager.WorldManager;
import editor.bootstrap.charactereditorpipeline.charactereditor.CharacterViewRowStruct;
import editor.bootstrap.infopipeline.InfoSetting;
import editor.bootstrap.infopipeline.infoentry.InfoEntryStruct;
import editor.bootstrap.infopipeline.infomanager.InfoManager;
import editor.bootstrap.layerspipeline.layers.LayerNodeStruct;
import editor.bootstrap.layoutplannerpipeline.LayoutPlannerSetting;
import editor.bootstrap.layoutplannerpipeline.layoutplanner.LayoutPlannerNode;
import editor.bootstrap.layoutplannerpipeline.layoutplanner.LayoutPlannerParameter;
import editor.bootstrap.layoutplannerpipeline.layoutplanner.LayoutPlannerRole;
import editor.bootstrap.propertiespipeline.util.PaletteRowUtility;
import editor.bootstrap.propertiespipeline.util.PlannerFieldUtility;
import editor.bootstrap.settlementplannerpipeline.SettlementPlannerSetting;
import editor.bootstrap.worldeditorpipeline.worldeditormanager.WorldEditorManager;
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
     * Layers tab, which nodes the preview hides, the kind of road the Roads
     * node edits, and how the preview is planned: the architecture it is
     * built in, empty for the one the ground under it picks, the numbered
     * variant it is planned from and the site it stands at, among the places
     * the world names. The Layers tab lists the layout as nodes, Layout the
     * root and under it the stages its kind is planned through, each labelled
     * with what its fields say; the Properties tab holds the fields of the
     * node picked, each with a slider and a typed value, edited through
     * PlannerFieldUtility in the layout's entry or, for the Roads node, in
     * the road construct the preview's architecture draws for the kind
     * picked, and its roles, each stepped round every tag a construct of the
     * type it draws carries, a dungeon's end and cap also round none. Every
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

    // Choice
    private String layoutName;
    private LayoutPlannerNode node;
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
        this.hidden = new boolean[LayoutPlannerNode.values().length];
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
        if (!node.shapes(resolveKind()))
            this.node = LayoutPlannerNode.LAYOUT;
    }

    private LayoutKind resolveKind() {

        InfoEntryStruct infoEntryStruct = findEntry();

        return infoEntryStruct != null ? LayoutKind.read(infoEntryStruct.getArpg()) : LayoutKind.VILLAGE;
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

        WorldHandle activeWorldHandle = worldManager.getActiveWorld();

        if (activeWorldHandle != null)
            worldEditorManager.restreamWorld(activeWorldHandle);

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

        LayoutPlannerNode[] nodes = LayoutPlannerNode.values();
        LayoutKind kind = resolveKind();
        LayerNodeStruct rootLayerNodeStruct = new LayerNodeStruct(
                nodes[0].name(), describeNode(nodes[0]), true, false, true);

        if (node == nodes[0])
            rootLayerNodeStruct.markChosen();

        for (int i = 1; i < nodes.length; i++)
            if (nodes[i].shapes(kind))
                rootLayerNodeStruct.addChild(new LayerNodeStruct(
                        nodes[i].name(), describeNode(nodes[i]), nodes[i] == node,
                        nodes[i].hideable, !hidden[i]));

        roots.add(rootLayerNodeStruct);
    }

    public void selectLayer(String layerKey) {

        LayoutPlannerNode selected = LayoutPlannerNode.valueOf(layerKey);

        if (selected == node)
            return;

        this.node = selected;
        notifyChanged();
    }

    public void toggleLayerShown(String layerKey) {

        LayoutPlannerNode toggled = LayoutPlannerNode.valueOf(layerKey);

        if (!toggled.hideable)
            return;

        hidden[toggled.ordinal()] = !hidden[toggled.ordinal()];
        notifyChanged();
    }

    private String describeNode(LayoutPlannerNode described) {

        StringBuilder labelStringBuilder = new StringBuilder(described.displayName);

        if (layoutName == null)
            return labelStringBuilder.toString();

        LayoutPlannerParameter[] parameters = LayoutPlannerParameter.values();
        int shown = 0;

        for (int i = 0; i < parameters.length && shown < LayoutPlannerSetting.LAYOUT_PLANNER_SUMMARY_PARAMETERS; i++) {

            if (parameters[i].node != described)
                continue;

            labelStringBuilder.append(shown == 0
                    ? LayoutPlannerSetting.LAYOUT_PLANNER_LABEL_SEPARATOR
                    : LayoutPlannerSetting.LAYOUT_PLANNER_VALUE_SEPARATOR).append(formatValue(parameters[i]));
            shown++;
        }

        return labelStringBuilder.toString();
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
        LayoutPlannerParameter[] parameters = LayoutPlannerParameter.values();

        for (int i = 0; i < parameters.length; i++) {

            if (parameters[i].node != node)
                continue;

            rows.add(PlannerFieldUtility.toRow(infoManager, schemaName, entryName, parameters[i]));
        }

        LayoutPlannerRole[] roles = LayoutPlannerRole.values();

        for (int i = 0; i < roles.length; i++)
            if (roles[i].node == node)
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
                infoManager, resolveSchema(parameter.node), resolveEntryName(parameter.node), parameter, steps)) {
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
                infoManager, resolveSchema(parameter.node), resolveEntryName(parameter.node), parameter, value)) {
            setStatusMessage(LayoutPlannerSetting.LAYOUT_PLANNER_MESSAGE_NONE);
            return;
        }

        setStatusMessage(
                LayoutPlannerSetting.LAYOUT_PLANNER_MESSAGE_SET + parameter.label + " " + formatValue(parameter));
    }

    private String formatValue(LayoutPlannerParameter parameter) {
        return PlannerFieldUtility.format(
                infoManager, resolveSchema(parameter.node), resolveEntryName(parameter.node), parameter);
    }

    private boolean isRoadKind(String key) {
        return key.equals(LayoutPlannerSetting.LAYOUT_PLANNER_KEY_ROAD_KIND);
    }

    // Roles \\

    private boolean isRole(String key) {
        return key.startsWith(LayoutPlannerSetting.LAYOUT_PLANNER_ROLE_KEY_PREFIX);
    }

    private String readRole(LayoutPlannerRole role) {

        InfoEntryStruct infoEntryStruct = findEntry();

        if (infoEntryStruct == null)
            return "";

        ArpgObjectStruct holder =
                role.group.isEmpty()
                        ? infoEntryStruct.getArpg()
                        : ArpgUtility.hasObject(infoEntryStruct.getArpg(), role.group)
                        ? infoEntryStruct.getArpg().getAsObject(role.group)
                        : null;

        return holder != null ? ArpgUtility.getString(holder, role.key, "") : "";
    }

    private String describeRole(LayoutPlannerRole role) {

        String roleName = readRole(role);

        return roleName.isEmpty() ? LayoutPlannerSetting.LAYOUT_PLANNER_LABEL_NO_ROLE : roleName;
    }

    private boolean isRoleValid(LayoutPlannerRole role, String roleName) {
        return role.optional && roleName.isEmpty() || gatherRoles(role).contains(roleName);
    }

    private void stepRole(LayoutPlannerRole role, int steps) {

        ObjectArrayList<String> roleNames = gatherRoles(role);

        if (roleNames.isEmpty())
            return;

        int current = Math.max(0, roleNames.indexOf(readRole(role)));

        writeRole(role, roleNames.get(Math.floorMod(current + steps, roleNames.size())));
    }

    private void writeRole(LayoutPlannerRole role, String roleName) {

        if (findEntry() == null) {
            setStatusMessage(LayoutPlannerSetting.LAYOUT_PLANNER_MESSAGE_NONE);
            return;
        }

        infoManager.editEntry(
                InfoSetting.INFO_SCHEMA_LAYOUTS, layoutName, layoutName, layoutArpg -> {
                    if (roleName.isEmpty())
                        resolveGroup(layoutArpg, role.group).remove(role.key);
                    else
                        resolveGroup(layoutArpg, role.group).addProperty(role.key, roleName);
                });
        setStatusMessage(LayoutPlannerSetting.LAYOUT_PLANNER_MESSAGE_SET + role.label + " " + roleName);
    }

    private ArpgObjectStruct resolveGroup(ArpgObjectStruct layoutArpg, String group) {

        if (group.isEmpty())
            return layoutArpg;

        if (!ArpgUtility.hasObject(layoutArpg, group))
            layoutArpg.add(group, new ArpgObjectStruct());

        return layoutArpg.getAsObject(group);
    }

    private ObjectArrayList<String> gatherRoles(LayoutPlannerRole role) {

        ObjectArrayList<String> roleNames = new ObjectArrayList<>();
        ObjectArrayList<InfoEntryStruct> constructs = infoManager.getEntries(InfoSetting.INFO_SCHEMA_CONSTRUCTS);

        for (int i = 0; i < constructs.size(); i++) {

            ArpgObjectStruct constructArpg = constructs.get(i).getArpg();

            if (ConstructType.read(constructArpg) != role.type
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

        if (role.optional)
            roleNames.add(0, "");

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
        notifyChanged();
    }

    private void notifyChanged() {
        this.revision++;
    }

    // Accessible \\

    public String getLayoutName() {
        return layoutName;
    }

    public boolean isHidden(LayoutPlannerNode hiddenNode) {
        return hidden[hiddenNode.ordinal()] && hiddenNode.shapes(resolveKind());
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
