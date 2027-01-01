package editor.bootstrap.settlementplannerpipeline.settlementplannermanager;

import application.bootstrap.mappipeline.MapSetting;
import application.bootstrap.mappipeline.mapmanager.MapManager;
import application.bootstrap.worldpipeline.WorldSetting;
import application.bootstrap.worldpipeline.architecturemanager.ArchitectureManager;
import application.bootstrap.worldpipeline.constructmanager.ConstructManager;
import application.bootstrap.worldpipeline.layout.LayoutDraftStruct;
import application.bootstrap.worldpipeline.layout.LayoutPlanStruct;
import application.bootstrap.worldpipeline.layoutmanager.LayoutManager;
import application.bootstrap.worldpipeline.settlementmanager.SettlementManager;
import application.bootstrap.worldpipeline.util.WorldWrapUtility;
import application.bootstrap.worldpipeline.world.WorldHandle;
import application.bootstrap.worldpipeline.world.WorldPlacementKind;
import application.bootstrap.worldpipeline.world.WorldPlacementStruct;
import application.kernel.threadpipeline.thread.ThreadHandle;
import engine.root.BranchPackage;

class SettlementPreviewBranch extends BranchPackage {

    /*
     * Shows a design that does not stand yet on every map, exactly as it
     * would stand where it is carried over the World Editor. A request plans
     * it on the WorldMap pool, a settlement through the same path generation
     * plans a hand placement by and a construct as a layout of its one lot,
     * and once the plan is back on the main thread it is handed to MapManager
     * as the preview layout, which redraws only the tiles it reaches. Only
     * one plan runs at a time and a newer request supersedes it, so a burst
     * of changes plans once more at most. A design already standing in the
     * world, the placement being edited, is planned for its summary alone and
     * never shown twice. The finished plan is counted for the planner's
     * summary: its buildings, its roads and whether it is walled.
     */

    // Internal
    private ThreadHandle threadHandle;
    private MapManager mapManager;
    private SettlementManager settlementManager;
    private ConstructManager constructManager;
    private LayoutManager layoutManager;
    private ArchitectureManager architectureManager;
    private SettlementPlannerManager settlementPlannerManager;

    // Request
    private WorldHandle requestedWorldHandle;
    private WorldPlacementStruct requestedWorldPlacementStruct;
    private boolean requestedShowing;
    private int requestRevision;
    private boolean pending;
    private boolean planning;
    private int planningRevision;
    private WorldHandle planningWorldHandle;
    private boolean planningShowing;

    // Result
    private LayoutPlanStruct plannedLayoutPlanStruct;
    private volatile boolean finished;

    // Summary
    private boolean summarized;
    private int lotCount;
    private int pathCount;
    private boolean walled;

    // Internal \\

    @Override
    protected void get() {

        this.threadHandle = getThreadHandleFromThreadName(MapSetting.MAP_THREAD_NAME);
        this.mapManager = get(MapManager.class);
        this.settlementManager = get(SettlementManager.class);
        this.constructManager = get(ConstructManager.class);
        this.layoutManager = get(LayoutManager.class);
        this.architectureManager = get(ArchitectureManager.class);
        this.settlementPlannerManager = get(SettlementPlannerManager.class);
    }

    // Request \\

    void request(WorldHandle worldHandle, WorldPlacementStruct worldPlacementStruct, boolean showing) {

        this.requestedWorldHandle = worldHandle;
        this.requestedWorldPlacementStruct = worldPlacementStruct;
        this.requestedShowing = showing;
        this.requestRevision++;
        this.pending = true;
        this.summarized = false;

        if (!showing)
            mapManager.setPreviewLayout(null, null);
    }

    void clear() {

        this.requestedWorldPlacementStruct = null;
        this.requestRevision++;
        this.pending = false;
        this.summarized = false;

        mapManager.setPreviewLayout(null, null);
    }

    // Update \\

    @Override
    protected void update() {

        if (planning && finished)
            publish();

        if (pending && !planning && threadHandle.hasCapacity())
            submit();
    }

    private void submit() {

        WorldHandle worldHandle = requestedWorldHandle;
        WorldPlacementStruct worldPlacementStruct = requestedWorldPlacementStruct;

        this.pending = false;
        this.planning = true;
        this.finished = false;
        this.planningRevision = requestRevision;
        this.planningWorldHandle = worldHandle;
        this.planningShowing = requestedShowing;

        executeAsync(threadHandle, () -> {
            try {
                plannedLayoutPlanStruct = plan(worldHandle, worldPlacementStruct);
            } finally {
                finished = true;
            }
        });
    }

    private void publish() {

        LayoutPlanStruct layoutPlanStruct = plannedLayoutPlanStruct;

        this.planning = false;
        this.plannedLayoutPlanStruct = null;

        if (planningRevision != requestRevision || layoutPlanStruct == null)
            return;

        if (planningShowing)
            mapManager.setPreviewLayout(planningWorldHandle, layoutPlanStruct);

        summarize(layoutPlanStruct);
        settlementPlannerManager.notifyChanged();
    }

    // Worker \\

    private LayoutPlanStruct plan(WorldHandle worldHandle, WorldPlacementStruct worldPlacementStruct) {
        return worldPlacementStruct.getKind() == WorldPlacementKind.SETTLEMENT
                ? settlementManager.planPlacement(worldHandle, worldPlacementStruct).getLayout()
                : planConstruct(worldHandle, worldPlacementStruct);
    }

    private LayoutPlanStruct planConstruct(WorldHandle worldHandle, WorldPlacementStruct worldPlacementStruct) {

        long anchorX = WorldWrapUtility.wrapBlockX(worldHandle, worldPlacementStruct.getWorldX());
        long anchorZ = WorldWrapUtility.wrapBlockZ(worldHandle, worldPlacementStruct.getWorldZ());
        LayoutDraftStruct layoutDraftStruct = new LayoutDraftStruct(
                WorldSetting.LAYOUT_PLAN_KEY_NONE,
                worldHandle,
                anchorX + WorldSetting.BLOCK_CENTER_OFFSET,
                anchorZ + WorldSetting.BLOCK_CENTER_OFFSET,
                null,
                worldPlacementStruct.hasArchitecture()
                        ? architectureManager.getArchitectureHandleFromArchitectureName(
                                worldPlacementStruct.getArchitectureName())
                        : null);
        int ground = layoutManager.probeGround(worldHandle, anchorX, anchorZ);

        layoutManager.placeLotAt(
                layoutDraftStruct,
                constructManager.getConstructHandleFromConstructName(worldPlacementStruct.getName()),
                worldPlacementStruct.getQuarterTurns(),
                anchorX,
                anchorZ,
                ground == WorldSetting.LAYOUT_GROUND_FLOODED ? WorldSetting.TERRAIN_SEA_LEVEL_BLOCKS : ground);

        return layoutManager.seal(layoutDraftStruct);
    }

    // Summary \\

    private void summarize(LayoutPlanStruct layoutPlanStruct) {

        this.summarized = true;
        this.lotCount = layoutPlanStruct.getLots().length;
        this.pathCount = layoutPlanStruct.getPaths().length;
        this.walled = layoutPlanStruct.getWalls().length > 0;
    }

    boolean isSummarized() {
        return summarized;
    }

    boolean isPlanning() {
        return pending || planning;
    }

    int getLotCount() {
        return lotCount;
    }

    int getPathCount() {
        return pathCount;
    }

    boolean isWalled() {
        return walled;
    }
}
