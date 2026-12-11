package application.bootstrap.worldpipeline.settlementmanager;

import application.bootstrap.entitypipeline.entity.EntityInstance;
import application.bootstrap.worldpipeline.architecture.ArchitectureHandle;
import application.bootstrap.worldpipeline.architecturemanager.ArchitectureManager;
import application.bootstrap.worldpipeline.layout.LayoutHandle;
import application.bootstrap.worldpipeline.layout.LayoutKind;
import application.bootstrap.worldpipeline.layout.LayoutPlanStruct;
import application.bootstrap.worldpipeline.layout.LayoutVisitStruct;
import application.bootstrap.worldpipeline.layoutmanager.LayoutManager;
import application.bootstrap.worldpipeline.settlement.SettlementPlanStruct;
import application.bootstrap.worldpipeline.subchunk.SubChunkInstance;
import application.bootstrap.worldpipeline.util.SurfacePointStruct;
import application.bootstrap.worldpipeline.util.WorldWrapUtility;
import application.bootstrap.worldpipeline.world.GlobeFrameStruct;
import application.bootstrap.worldpipeline.world.WorldHandle;
import application.bootstrap.worldpipeline.world.WorldPlacementStruct;
import engine.root.EngineSetting;
import engine.root.ManagerPackage;
import engine.util.arpg.ArpgObjectStruct;
import engine.util.mathematics.extras.Coordinate2Long;
import engine.util.mathematics.extras.WeightedTableUtility;
import it.unimi.dsi.fastutil.floats.FloatArrayList;
import it.unimi.dsi.fastutil.objects.ObjectArrayList;
import it.unimi.dsi.fastutil.shorts.Short2ObjectOpenHashMap;

public class SettlementManager extends ManagerPackage {

    /*
     * World generation's single entry point for settlements, the places a
     * village layout stands up, the dungeons a world places by hand, and the
     * roads between them. The world is divided into settlement cells; each
     * holds at most one settlement, placed by hand or grown where its biome
     * allows an architecture, and neighbouring settlements are joined by
     * roads east and south. Sites, plans and roads are settled lazily and
     * cached, so a chunk lays, distant terrain draws, and trees and
     * self-placing constructs keep off exactly the same layouts. Each
     * architecture's weighted table of the village layouts it grows is
     * published in awake(), before any chunk generates. A layout edited live
     * is rebuilt through LayoutManager, the tables are rebuilt, and the
     * revision rises so every cell is settled again. The editor may plan any
     * hand placement afresh, uncached, to preview it before or after it
     * stands. On a globe the cells are every cube face's own, a chunk asks
     * for what reaches the place it truly stands, and each layout is laid
     * into it through the transform from the chunk's chart into the layout's
     * frame. The game asks which lot a being stands in, so walking into a
     * construct discovers it.
     */

    // Internal
    private ArchitectureManager architectureManager;
    private LayoutManager layoutManager;
    private SettlementSiteBranch settlementSiteBranch;
    private SettlementPlanBranch settlementPlanBranch;
    private SettlementCollectBranch settlementCollectBranch;
    private SettlementVisitBranch settlementVisitBranch;
    private SettlementWorksBranch settlementWorksBranch;
    private SettlementStampAsyncContainer stampContainer;

    // Draw — per architecture, the village layouts it grows and their running weight totals, replaced whole on a
    // rebuild
    private volatile Short2ObjectOpenHashMap<SettlementDrawStruct> architectureID2Draw;

    // Live Edit
    private volatile int revision;

    // Base \\

    @Override
    protected void create() {

        // Internal
        this.stampContainer = create(SettlementStampAsyncContainer.class);

        // Draw
        this.architectureID2Draw = new Short2ObjectOpenHashMap<>();

        this.settlementSiteBranch = create(SettlementSiteBranch.class);
        create(SettlementTrailBranch.class);
        this.settlementPlanBranch = create(SettlementPlanBranch.class);
        create(SettlementDungeonBranch.class);
        create(SettlementLinkBranch.class);
        create(SettlementCacheBranch.class);
        this.settlementCollectBranch = create(SettlementCollectBranch.class);
        this.settlementVisitBranch = create(SettlementVisitBranch.class);
        this.settlementWorksBranch = create(SettlementWorksBranch.class);
    }

    @Override
    protected void get() {
        this.architectureManager = get(ArchitectureManager.class);
        this.layoutManager = get(LayoutManager.class);
    }

    @Override
    protected void awake() {
        buildDrawTables();
    }

    // Management \\

    // Each architecture's village layouts, in name order, with weights above zero, ready to draw from, published at
    // once
    private void buildDrawTables() {

        ObjectArrayList<ArchitectureHandle> architectures = architectureManager.getArchitectureHandles();
        ObjectArrayList<LayoutHandle> layoutHandles = layoutManager.getLayoutHandles();
        Short2ObjectOpenHashMap<SettlementDrawStruct> draws = new Short2ObjectOpenHashMap<>();

        for (int i = 0; i < architectures.size(); i++) {

            ArchitectureHandle architectureHandle = architectures.get(i);
            ObjectArrayList<LayoutHandle> built = new ObjectArrayList<>();
            FloatArrayList weights = new FloatArrayList();

            for (int j = 0; j < layoutHandles.size(); j++) {

                LayoutHandle layoutHandle = layoutHandles.get(j);

                if (layoutHandle.getKind() != LayoutKind.VILLAGE || layoutHandle.getWeight() <= 0f
                        || !architectureHandle.buildsLayout(layoutHandle.getLayoutID()))
                    continue;

                built.add(layoutHandle);
                weights.add(layoutHandle.getWeight());
            }

            if (built.isEmpty())
                continue;

            draws.put(architectureHandle.getArchitectureID(), new SettlementDrawStruct(
                    built.toArray(new LayoutHandle[0]),
                    WeightedTableUtility.buildCumulative(weights, architectureHandle.getArchitectureName())));
        }

        this.architectureID2Draw = draws;
    }

    // Draw \

    // The village layout an architecture grows for a roll from 0 up to 1, null when it grows none on its own
    LayoutHandle drawLayout(ArchitectureHandle architectureHandle, float roll) {

        SettlementDrawStruct draw = architectureID2Draw.get(architectureHandle.getArchitectureID());

        if (draw == null)
            return null;

        return draw.getLayouts()[WeightedTableUtility.pick(draw.getCumulativeWeights(), roll)];
    }

    // Live Edit \

    // A layout edited live, every settlement settled from it again; throws a catchable InternalException, leaving
    // the layout as it was, when the edit cannot go live
    public synchronized void rebuildLayout(String layoutName, ArpgObjectStruct layoutArpg) {

        layoutManager.rebuildLayout(layoutName, layoutArpg);
        buildDrawTables();
        revision++;
    }

    // Raised by every live edit, so whatever was settled from the old layouts is settled again
    public int getRevision() {
        return revision;
    }

    // Generation \\

    // Worker — every settlement and road between settlements reaching a freshly generated chunk, laid into it, and
    // every settlement's quarry pit dug into it as far as its tally has taken it
    public void generateSettlements(
            WorldHandle worldHandle,
            long chunkCoordinate,
            GlobeFrameStruct frame,
            SubChunkInstance[] subChunks) {

        SettlementStampAsyncContainer scratch = stampContainer.getInstance();
        SurfacePointStruct home = scratch.home;
        double half = EngineSetting.CHUNK_SIZE * 0.5;
        double centerX = (double) Coordinate2Long.unpackX(chunkCoordinate) * EngineSetting.CHUNK_SIZE + half;
        double centerZ = (double) Coordinate2Long.unpackY(chunkCoordinate) * EngineSetting.CHUNK_SIZE + half;

        home.setHome(worldHandle, chunkCoordinate, frame.getCanonicalCoordinate(), frame.getTurns());
        home.resolve(centerX, centerZ);

        ObjectArrayList<LayoutPlanStruct> layouts = settlementCollectBranch.collectAround(
                worldHandle, home.getCanonicalX(), home.getCanonicalZ(), half);

        for (int i = 0; i < layouts.size(); i++) {

            LayoutPlanStruct layout = layouts.get(i);

            scratch.chunkToLayout.setChartToFrame(
                    home, centerX, centerZ, layout.getReferenceX(), layout.getReferenceZ());
            layoutManager.stampLayout(worldHandle, chunkCoordinate, subChunks, layout, scratch.chunkToLayout);
        }

        settlementWorksBranch.dig(worldHandle, chunkCoordinate, frame, subChunks);
    }

    // Works \\

    // Any thread — the settlement whose building holds a world point, which mends it, SETTLEMENT_NONE when none does
    public long findMender(WorldHandle worldHandle, double worldX, double worldY, double worldZ) {
        return settlementWorksBranch.findMender(worldHandle, worldX, worldY, worldZ);
    }

    // Any thread — true when a world column lies in a settlement's wood lot, cleared of its trees
    public boolean isFelled(WorldHandle worldHandle, double worldX, double worldZ) {
        return settlementWorksBranch.isFelled(worldHandle, worldX, worldZ);
    }

    // Any thread — true when a settlement or road claims ground within a margin of a world column
    public boolean isClaimed(WorldHandle worldHandle, double worldX, double worldZ, double marginBlocks) {
        return layoutManager.isClaimed(
                worldHandle,
                settlementCollectBranch.collectAround(worldHandle, worldX, worldZ, marginBlocks),
                worldX, worldZ, marginBlocks);
    }

    // Any thread — every settlement and road reaching a rectangle of world blocks
    public void collectLayouts(
            WorldHandle worldHandle,
            double minX,
            double minZ,
            double maxX,
            double maxZ,
            ObjectArrayList<LayoutPlanStruct> out) {
        settlementCollectBranch.collect(worldHandle, minX, minZ, maxX, maxZ, out);
    }

    // Any thread — the settlement or road lot whose construct holds a world point, among layouts already collected
    // about it, written to out
    public void findLot(
            WorldHandle worldHandle,
            ObjectArrayList<LayoutPlanStruct> layouts,
            double worldX,
            double worldY,
            double worldZ,
            LayoutVisitStruct out) {
        layoutManager.findVisit(worldHandle, layouts, worldX, worldY, worldZ, out);
    }

    // Main thread — the settlement or road lot whose construct a being stands in, written to out
    public void findVisit(EntityInstance entity, LayoutVisitStruct out) {
        settlementVisitBranch.findVisit(entity, out);
    }

    // Editor \\

    // Any thread — the settlement a hand placement stands up, planned afresh wherever it is and never cached
    public SettlementPlanStruct planPlacement(WorldHandle worldHandle, WorldPlacementStruct placement) {
        return settlementPlanBranch.plan(
                worldHandle, settlementSiteBranch.resolvePlacementSite(worldHandle, placement));
    }

    // The settlement placed by hand in the settlement cell a world column falls in, null when none is
    public WorldPlacementStruct findPlacedSettlement(WorldHandle worldHandle, long worldX, long worldZ) {
        return settlementSiteBranch.findPlacedSettlement(
                worldHandle,
                settlementSiteBranch.resolveCell(WorldWrapUtility.wrapBlockX(worldHandle, worldX)),
                settlementSiteBranch.resolveCell(WorldWrapUtility.wrapBlockZ(worldHandle, worldZ)));
    }
}
