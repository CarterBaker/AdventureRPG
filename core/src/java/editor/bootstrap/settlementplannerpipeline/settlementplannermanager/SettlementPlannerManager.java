package editor.bootstrap.settlementplannerpipeline.settlementplannermanager;

import java.util.concurrent.ThreadLocalRandom;

import application.bootstrap.worldpipeline.WorldSetting;
import application.bootstrap.worldpipeline.world.WorldHandle;
import application.bootstrap.worldpipeline.world.WorldPlacementKind;
import application.bootstrap.worldpipeline.world.WorldPlacementStruct;
import application.bootstrap.worldpipeline.worldmanager.WorldManager;
import application.kernel.windowpipeline.window.WindowInstance;
import editor.bootstrap.infopipeline.InfoSetting;
import editor.bootstrap.settlementplannerpipeline.SettlementPlannerSetting;
import editor.bootstrap.settlementplannerpipeline.settlementplanner.SettlementPlannerArchitectureStruct;
import editor.bootstrap.settlementplannerpipeline.settlementplanner.SettlementPlannerEntryStruct;
import editor.bootstrap.tabpipeline.editormessagemanager.EditorMessageManager;
import editor.bootstrap.tabpipeline.tabmanager.TabManager;
import editor.bootstrap.worldeditorpipeline.worldeditor.WorldEditorMode;
import editor.bootstrap.worldeditorpipeline.worldeditormanager.WorldEditorManager;
import editor.runtime.hierarchy.HierarchyContext;
import engine.root.EngineSetting;
import engine.root.ManagerPackage;
import it.unimi.dsi.fastutil.objects.ObjectArrayList;

public class SettlementPlannerManager extends ManagerPackage {

    /*
     * Owns the settlement planner's shared design, chosen the way a brush is:
     * which village layout or construct it stands up, the architecture a
     * settlement is built in, the numbered layout it is planned from and the
     * quarter turns a construct takes. The World Editor stands the design
     * wherever its Place tool clicks or the design is dragged from the
     * planner and dropped, previewed on every map through
     * SettlementPreviewBranch while it is carried over the canvas. A placed,
     * selected or picked placement is edited from then on: every change to
     * its architecture, layout or turns, and every move to exact coordinates,
     * is applied to it live through the World Editor, so the world, its maps
     * and its preview terrain follow at once. Every placement in the world
     * image pixel last selected, or in the edited placement's own, is listed
     * to pick from. Choosing another settlement or construct, or Deselect,
     * lets the placement go. Layout edits from the Info Panel go live
     * through SettlementLiveBranch, and the catalogue of what can be designed
     * is kept by SettlementCatalogueBranch.
     */

    // Internal
    private WorldManager worldManager;
    private WorldEditorManager worldEditorManager;
    private SettlementCatalogueBranch settlementCatalogueBranch;
    private SettlementPreviewBranch settlementPreviewBranch;
    private SettlementLiveBranch settlementLiveBranch;
    private SettlementPlannerRowBranch settlementPlannerRowBranch;
    private EditorMessageManager editorMessageManager;
    private TabManager tabManager;

    // Design
    private int entryIndex;
    private int architectureIndex;
    private int layout;
    private int quarterTurns;

    // World
    private WorldHandle worldHandle;
    private WorldPlacementStruct editedWorldPlacementStruct;
    private int shownPlacementRevision;

    // Here
    private ObjectArrayList<WorldPlacementStruct> placementsHere;
    private boolean hasHere;
    private int herePixelX;
    private int herePixelY;

    // Drag
    private boolean dragging;
    private WindowInstance dragWindowInstance;
    private boolean dropShown;
    private int dropPixelX;
    private int dropPixelY;

    // Status
    private String statusMessage;
    private int revision;
    private int rowRevision;

    // Scratch
    private StringBuilder statusStringBuilder;

    // Internal \\

    @Override
    protected void create() {

        // Internal
        this.settlementCatalogueBranch = create(SettlementCatalogueBranch.class);
        this.settlementPreviewBranch = create(SettlementPreviewBranch.class);
        this.settlementLiveBranch = create(SettlementLiveBranch.class);
        this.settlementPlannerRowBranch = create(SettlementPlannerRowBranch.class);

        // Design
        this.layout = SettlementPlannerSetting.SETTLEMENT_PLANNER_LAYOUT_DEFAULT;

        // World
        this.shownPlacementRevision = EngineSetting.INDEX_NOT_FOUND;

        // Here
        this.placementsHere = new ObjectArrayList<>();

        // Scratch
        this.statusStringBuilder = new StringBuilder();
    }

    @Override
    protected void get() {

        this.worldManager = get(WorldManager.class);
        this.worldEditorManager = get(WorldEditorManager.class);
        this.editorMessageManager = get(EditorMessageManager.class);
        this.tabManager = get(TabManager.class);
    }

    // Update \\

    @Override
    protected void update() {

        syncWorld();
        syncPlacements();
    }

    private void syncWorld() {

        WorldHandle openWorldHandle = worldEditorManager.getOpenWorldHandle();

        if (openWorldHandle == worldHandle)
            return;

        this.worldHandle = openWorldHandle;
        this.editedWorldPlacementStruct = null;
        this.hasHere = false;
        placementsHere.clear();
        settlementCatalogueBranch.gatherArchitectures(getSelectedEntry());
        rowRevision++;
        requestSummary();
    }

    private void syncPlacements() {

        int placementRevision = worldManager.getPlacementRevision();

        if (placementRevision == shownPlacementRevision)
            return;

        this.shownPlacementRevision = placementRevision;

        if (editedWorldPlacementStruct != null && !stands(editedWorldPlacementStruct))
            detach();

        refreshHere();
    }

    private boolean stands(WorldPlacementStruct worldPlacementStruct) {

        WorldPlacementStruct[] placements = worldManager.getPlacements(worldHandle);

        for (int i = 0; i < placements.length; i++)
            if (placements[i] == worldPlacementStruct)
                return true;

        return false;
    }

    // Actions \\

    public void runAction(String actionKey, WindowInstance windowInstance) {
        switch (actionKey) {
            case SettlementPlannerSetting.SETTLEMENT_PLANNER_ACTION_PREVIOUS -> cycleEntry(-1);
            case SettlementPlannerSetting.SETTLEMENT_PLANNER_ACTION_NEXT -> cycleEntry(1);
            case SettlementPlannerSetting.SETTLEMENT_PLANNER_ACTION_RANDOM_LAYOUT -> randomLayout();
            case SettlementPlannerSetting.SETTLEMENT_PLANNER_ACTION_TURN -> turn(1);
            case SettlementPlannerSetting.SETTLEMENT_PLANNER_ACTION_EDIT_TYPE -> editType(windowInstance);
            case SettlementPlannerSetting.SETTLEMENT_PLANNER_ACTION_DESELECT -> detach();
            case SettlementPlannerSetting.SETTLEMENT_PLANNER_ACTION_REMOVE -> removeEditedPlacement();
            default -> throwException("The settlement planner has no action \"" + actionKey + "\"");
        }
    }

    // Catalogue \\

    public void selectEntry(int index) {

        ObjectArrayList<SettlementPlannerEntryStruct> entries = settlementCatalogueBranch.getEntries();

        if (index < 0 || index >= entries.size())
            return;

        letGo();
        worldEditorManager.showPlacements();

        this.entryIndex = index;
        this.architectureIndex = 0;
        settlementCatalogueBranch.gatherArchitectures(entries.get(index));
        rowRevision++;

        if (!settlementCatalogueBranch.isBuildable(entries.get(index)))
            setStatusMessage(
                    SettlementPlannerSetting.SETTLEMENT_PLANNER_MESSAGE_UNBUILDABLE
                            + entries.get(index).getDisplayName());

        requestSummary();
    }

    void selectEntryByName(WorldPlacementKind kind, String name) {

        int index = settlementCatalogueBranch.indexOfEntry(kind, name);

        worldEditorManager.showPlacements();

        if (index != EngineSetting.INDEX_NOT_FOUND && index != entryIndex)
            selectEntry(index);
    }

    public void cycleEntry(int step) {

        int size = settlementCatalogueBranch.getEntries().size();

        if (size > 0)
            selectEntry(Math.floorMod(entryIndex + step, size));
    }

    void refreshCatalogue() {

        settlementCatalogueBranch.refreshEntries();
        settlementCatalogueBranch.gatherArchitectures(getSelectedEntry());
        rowRevision++;
        requestSummary();
    }

    // Architecture \\

    public void selectArchitecture(int index) {

        if (index < 0 || index >= settlementCatalogueBranch.getArchitectures().size())
            return;

        this.architectureIndex = index;
        rowRevision++;
        applyDesign();
    }

    public void cycleArchitecture(int step) {

        int size = settlementCatalogueBranch.getArchitectures().size();

        if (size == 0) {
            setStatusMessage(SettlementPlannerSetting.SETTLEMENT_PLANNER_MESSAGE_NO_ARCHITECTURE);
            return;
        }

        selectArchitecture(Math.floorMod(architectureIndex + step, size));
    }

    // Layout \\

    public void stepLayout(int step) {

        if (!isDesigningSettlement()) {
            setStatusMessage(SettlementPlannerSetting.SETTLEMENT_PLANNER_MESSAGE_NO_LAYOUT);
            return;
        }

        applyLayout(layout + step);
    }

    boolean isLayoutValid(String text) {
        try {
            Integer.parseInt(text.trim());
            return isDesigningSettlement();
        } catch (NumberFormatException e) {
            return false;
        }
    }

    void setLayout(String text) {
        if (isLayoutValid(text))
            applyLayout(Integer.parseInt(text.trim()));
    }

    private void applyLayout(int layout) {

        this.layout = Math.clamp(
                layout, WorldSetting.WORLD_PLACEMENT_LAYOUT_CELL, WorldSetting.WORLD_PLACEMENT_LAYOUT_MAX);
        applyDesign();
    }

    public void randomLayout() {

        if (!isDesigningSettlement()) {
            setStatusMessage(SettlementPlannerSetting.SETTLEMENT_PLANNER_MESSAGE_NO_LAYOUT);
            return;
        }

        this.layout = ThreadLocalRandom.current().nextInt(
                WorldSetting.WORLD_PLACEMENT_LAYOUT_CELL + 1, WorldSetting.WORLD_PLACEMENT_LAYOUT_MAX + 1);
        applyDesign();
    }

    public void turn(int steps) {

        SettlementPlannerEntryStruct settlementPlannerEntryStruct = getSelectedEntry();

        if (settlementPlannerEntryStruct == null || settlementPlannerEntryStruct.isSettlement()) {
            setStatusMessage(SettlementPlannerSetting.SETTLEMENT_PLANNER_MESSAGE_NO_TURN);
            return;
        }

        this.quarterTurns = Math.floorMod(quarterTurns + steps, WorldSetting.CONSTRUCT_QUARTER_TURN_COUNT);
        applyDesign();
    }

    public void editType(WindowInstance windowInstance) {

        SettlementPlannerEntryStruct settlementPlannerEntryStruct = getSelectedEntry();

        if (settlementPlannerEntryStruct == null)
            return;

        settlementLiveBranch.selectInHierarchy(
                settlementPlannerEntryStruct.isSettlement()
                        ? InfoSetting.INFO_SCHEMA_LAYOUTS
                        : InfoSetting.INFO_SCHEMA_CONSTRUCTS,
                settlementPlannerEntryStruct.getName());
        tabManager.showTab(HierarchyContext.class, windowInstance.getGLWindow());
    }

    // Selection \\

    public void detach() {
        if (letGo())
            requestSummary();
    }

    private boolean letGo() {

        if (editedWorldPlacementStruct == null)
            return false;

        this.editedWorldPlacementStruct = null;
        rowRevision++;
        setStatusMessage(SettlementPlannerSetting.SETTLEMENT_PLANNER_MESSAGE_RELEASED);

        return true;
    }

    public void editPlacement(WorldPlacementStruct worldPlacementStruct) {

        if (!loadDesign(worldPlacementStruct)) {
            setStatusMessage(
                    SettlementPlannerSetting.SETTLEMENT_PLANNER_MESSAGE_UNKNOWN + worldPlacementStruct.getName());
            return;
        }

        this.editedWorldPlacementStruct = worldPlacementStruct;
        this.hasHere = true;
        refreshHere();
        setStatusMessage(
                SettlementPlannerSetting.SETTLEMENT_PLANNER_MESSAGE_EDITING + getSelectedEntry().getDisplayName());
        requestSummary();
    }

    private boolean loadDesign(WorldPlacementStruct worldPlacementStruct) {

        int index =
                settlementCatalogueBranch.indexOfEntry(worldPlacementStruct.getKind(), worldPlacementStruct.getName());

        if (index == EngineSetting.INDEX_NOT_FOUND)
            return false;

        this.entryIndex = index;
        settlementCatalogueBranch.gatherArchitectures(getSelectedEntry());
        this.architectureIndex = Math.max(0, settlementCatalogueBranch.indexOfArchitecture(
                worldPlacementStruct.getArchitectureName()));
        this.layout = worldPlacementStruct.getLayout();
        this.quarterTurns = worldPlacementStruct.getQuarterTurns();
        rowRevision++;

        return true;
    }

    public void selectPlacedHere(int index) {
        if (index >= 0 && index < placementsHere.size())
            editPlacement(placementsHere.get(index));
    }

    private void refreshHere() {

        if (!hasHere)
            return;

        if (editedWorldPlacementStruct != null) {
            this.herePixelX = worldEditorManager.toPixelX(editedWorldPlacementStruct);
            this.herePixelY = worldEditorManager.toPixelY(editedWorldPlacementStruct);
        }

        worldEditorManager.collectPlacementsInPixel(
                WorldEditorMode.SETTLEMENTS, herePixelX, herePixelY, placementsHere);
        rowRevision++;
    }

    // Placement \\

    public String moveEditedPlacement(long worldX, long worldZ) {

        if (editedWorldPlacementStruct == null)
            return SettlementPlannerSetting.SETTLEMENT_PLANNER_MESSAGE_NOTHING_EDITED;

        return applyDesignAt(worldX, worldZ);
    }

    boolean isCoordinateValid(String text) {

        if (editedWorldPlacementStruct == null)
            return false;

        try {
            Long.parseLong(text.trim());
            return true;
        } catch (NumberFormatException e) {
            return false;
        }
    }

    void setEditedX(String text) {
        if (isCoordinateValid(text))
            reportMove(moveEditedPlacement(Long.parseLong(text.trim()), editedWorldPlacementStruct.getWorldZ()));
    }

    void setEditedZ(String text) {
        if (isCoordinateValid(text))
            reportMove(moveEditedPlacement(editedWorldPlacementStruct.getWorldX(), Long.parseLong(text.trim())));
    }

    void stepEdited(int stepsX, int stepsZ) {
        if (editedWorldPlacementStruct != null)
            reportMove(moveEditedPlacement(
                    editedWorldPlacementStruct.getWorldX() + stepsX,
                    editedWorldPlacementStruct.getWorldZ() + stepsZ));
    }

    private void reportMove(String refusal) {
        setStatusMessage(refusal != null ? refusal : SettlementPlannerSetting.SETTLEMENT_PLANNER_MESSAGE_MOVED);
    }

    String formatEditedX() {
        return editedWorldPlacementStruct != null ? Long.toString(editedWorldPlacementStruct.getWorldX()) : "";
    }

    String formatEditedZ() {
        return editedWorldPlacementStruct != null ? Long.toString(editedWorldPlacementStruct.getWorldZ()) : "";
    }

    public void removeEditedPlacement() {

        if (!requireEditedPlacement())
            return;

        WorldPlacementStruct removedWorldPlacementStruct = editedWorldPlacementStruct;
        String refusal = worldEditorManager.removePlacement(removedWorldPlacementStruct);

        if (refusal != null) {
            setStatusMessage(refusal);
            return;
        }

        this.editedWorldPlacementStruct = null;
        setStatusMessage(
                SettlementPlannerSetting.SETTLEMENT_PLANNER_MESSAGE_REMOVED + removedWorldPlacementStruct.getName());
        requestSummary();
    }

    private boolean requireEditedPlacement() {

        if (editedWorldPlacementStruct != null)
            return true;

        setStatusMessage(SettlementPlannerSetting.SETTLEMENT_PLANNER_MESSAGE_NOTHING_EDITED);

        return false;
    }

    // Drag \\

    public void beginDrag(int index, WindowInstance windowInstance) {

        if (dragging)
            return;

        selectEntry(index);

        this.dragging = true;
        this.dragWindowInstance = windowInstance;
        this.dropShown = false;
    }

    public void hoverDrop(int pixelX, int pixelY, long worldX, long worldZ) {

        if (!dragging || worldHandle == null || dropShown && pixelX == dropPixelX && pixelY == dropPixelY)
            return;

        WorldPlacementStruct designWorldPlacementStruct = createPlacement(worldX, worldZ);

        if (designWorldPlacementStruct == null)
            return;

        this.dropShown = true;
        this.dropPixelX = pixelX;
        this.dropPixelY = pixelY;
        settlementPreviewBranch.request(worldHandle, designWorldPlacementStruct, true);
    }

    public void endDrag() {

        if (!dragging)
            return;

        this.dragging = false;
        this.dragWindowInstance = null;

        if (!dropShown)
            return;

        this.dropShown = false;
        requestSummary();
    }

    public boolean isDragging() {
        return dragging;
    }

    public WindowInstance getDragWindow() {
        return dragWindowInstance;
    }

    // Design \\

    public WorldPlacementStruct createPlacement(long worldX, long worldZ) {

        SettlementPlannerEntryStruct settlementPlannerEntryStruct = getSelectedEntry();

        if (settlementPlannerEntryStruct == null
                || !settlementCatalogueBranch.isBuildable(settlementPlannerEntryStruct))
            return null;

        boolean settlement = settlementPlannerEntryStruct.isSettlement();

        return new WorldPlacementStruct(
                settlementPlannerEntryStruct.getKind(),
                settlementPlannerEntryStruct.getName(),
                settlement ? settlementCatalogueBranch.getArchitectures().get(architectureIndex).getArchitectureName()
                        : "",
                settlement ? layout : WorldSetting.WORLD_PLACEMENT_LAYOUT_CELL,
                worldX,
                worldZ,
                settlement ? 0 : quarterTurns);
    }

    private void applyDesign() {

        if (editedWorldPlacementStruct == null) {
            notifyChanged();
            return;
        }

        String refusal = applyDesignAt(editedWorldPlacementStruct.getWorldX(), editedWorldPlacementStruct.getWorldZ());

        if (refusal == null)
            return;

        loadDesign(editedWorldPlacementStruct);
        setStatusMessage(refusal);
    }

    private String applyDesignAt(long worldX, long worldZ) {

        WorldPlacementStruct designWorldPlacementStruct = createPlacement(worldX, worldZ);
        String refusal = designWorldPlacementStruct != null
                ? worldEditorManager.replacePlacement(editedWorldPlacementStruct, designWorldPlacementStruct)
                : SettlementPlannerSetting.SETTLEMENT_PLANNER_MESSAGE_NOT_APPLIED;

        if (refusal == null)
            this.editedWorldPlacementStruct = designWorldPlacementStruct;

        requestSummary();

        return refusal;
    }

    private void requestSummary() {

        notifyChanged();

        if (worldHandle == null)
            return;

        if (editedWorldPlacementStruct == null) {
            settlementPreviewBranch.clear();
            return;
        }

        settlementPreviewBranch.request(worldHandle, editedWorldPlacementStruct, false);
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

    public String getStatusText() {

        statusStringBuilder.setLength(0);
        statusStringBuilder.append(describeDesign());

        if (statusMessage != null)
            statusStringBuilder.append(
                    SettlementPlannerSetting.SETTLEMENT_PLANNER_STATUS_SEPARATOR).append(statusMessage);

        return statusStringBuilder.toString();
    }

    public String describeDesign() {

        SettlementPlannerEntryStruct settlementPlannerEntryStruct = getSelectedEntry();

        if (settlementPlannerEntryStruct == null)
            return SettlementPlannerSetting.SETTLEMENT_PLANNER_STATUS_NOTHING;

        return settlementPlannerEntryStruct.getDisplayName()
                + SettlementPlannerSetting.SETTLEMENT_PLANNER_STATUS_SEPARATOR + describeValues();
    }

    private String describeValues() {

        SettlementPlannerEntryStruct settlementPlannerEntryStruct = getSelectedEntry();

        if (settlementPlannerEntryStruct == null)
            return SettlementPlannerSetting.SETTLEMENT_PLANNER_STATUS_NOTHING;

        if (!settlementPlannerEntryStruct.isSettlement())
            return SettlementPlannerSetting.SETTLEMENT_PLANNER_STATUS_TURNS + quarterTurns;

        StringBuilder valuesStringBuilder = new StringBuilder(describeArchitecture())
                .append(SettlementPlannerSetting.SETTLEMENT_PLANNER_STATUS_SEPARATOR);

        return layout == WorldSetting.WORLD_PLACEMENT_LAYOUT_CELL
                ? valuesStringBuilder.append(SettlementPlannerSetting.SETTLEMENT_PLANNER_STATUS_CELL_LAYOUT).toString()
                : valuesStringBuilder.append(
                        SettlementPlannerSetting.SETTLEMENT_PLANNER_STATUS_LAYOUT).append(layout).toString();
    }

    String describeArchitecture() {

        ObjectArrayList<SettlementPlannerArchitectureStruct> architectures =
                settlementCatalogueBranch.getArchitectures();

        return architectureIndex < architectures.size()
                ? architectures.get(architectureIndex).getDisplayName()
                : SettlementPlannerSetting.SETTLEMENT_PLANNER_STATUS_NO_ARCHITECTURE;
    }

    public String describePlacement(WorldPlacementStruct worldPlacementStruct) {

        int index =
                settlementCatalogueBranch.indexOfEntry(worldPlacementStruct.getKind(), worldPlacementStruct.getName());
        String name = index != EngineSetting.INDEX_NOT_FOUND
                ? settlementCatalogueBranch.getEntries().get(index).getDisplayName()
                : worldPlacementStruct.getName();

        return name + SettlementPlannerSetting.SETTLEMENT_PLANNER_STATUS_COLUMN_X + worldPlacementStruct.getWorldX()
                + SettlementPlannerSetting.SETTLEMENT_PLANNER_STATUS_Z + worldPlacementStruct.getWorldZ();
    }

    String describePlan() {

        if (settlementPreviewBranch.isPlanning() || !settlementPreviewBranch.isSummarized())
            return SettlementPlannerSetting.SETTLEMENT_PLANNER_STATUS_PLANNING;

        String plan = SettlementPlannerSetting.SETTLEMENT_PLANNER_STATUS_BUILDINGS
                + settlementPreviewBranch.getLotCount()
                + SettlementPlannerSetting.SETTLEMENT_PLANNER_STATUS_ROADS
                + settlementPreviewBranch.getPathCount();

        return settlementPreviewBranch.isWalled()
                ? plan + SettlementPlannerSetting.SETTLEMENT_PLANNER_STATUS_WALLED
                : plan;
    }

    // Accessible \\

    public SettlementPlannerRowBranch getRows() {
        return settlementPlannerRowBranch;
    }

    public boolean isEditing() {
        return editedWorldPlacementStruct != null;
    }

    int getLayout() {
        return layout;
    }

    int getQuarterTurns() {
        return quarterTurns;
    }

    public ObjectArrayList<SettlementPlannerEntryStruct> getEntries() {
        return settlementCatalogueBranch.getEntries();
    }

    public SettlementPlannerEntryStruct getSelectedEntry() {

        ObjectArrayList<SettlementPlannerEntryStruct> entries = settlementCatalogueBranch.getEntries();

        return entries.isEmpty() ? null : entries.get(entryIndex);
    }

    public int getEntryIndex() {
        return entryIndex;
    }

    public ObjectArrayList<SettlementPlannerArchitectureStruct> getArchitectures() {
        return settlementCatalogueBranch.getArchitectures();
    }

    public int getArchitectureIndex() {
        return architectureIndex;
    }

    public ObjectArrayList<WorldPlacementStruct> getPlacementsHere() {
        return placementsHere;
    }

    public boolean isDesigningSettlement() {

        SettlementPlannerEntryStruct settlementPlannerEntryStruct = getSelectedEntry();

        return settlementPlannerEntryStruct != null && settlementPlannerEntryStruct.isSettlement();
    }

    public int getFootprintRadiusBlocks() {

        SettlementPlannerEntryStruct settlementPlannerEntryStruct = getSelectedEntry();

        return settlementPlannerEntryStruct != null
                ? settlementCatalogueBranch.resolveRadiusBlocks(settlementPlannerEntryStruct)
                : 0;
    }

    public boolean isEdited(WorldPlacementStruct worldPlacementStruct) {
        return worldPlacementStruct == editedWorldPlacementStruct;
    }

    public WorldHandle getWorldHandle() {
        return worldHandle;
    }

    public int getRevision() {
        return revision;
    }

    public int getRowRevision() {
        return rowRevision;
    }
}
