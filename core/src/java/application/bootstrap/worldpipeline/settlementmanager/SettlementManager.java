package application.bootstrap.worldpipeline.settlementmanager;

import application.bootstrap.entitypipeline.entity.EntityInstance;
import application.bootstrap.worldpipeline.WorldSetting;
import application.bootstrap.worldpipeline.architecture.ArchitectureHandle;
import application.bootstrap.worldpipeline.architecturemanager.ArchitectureManager;
import application.bootstrap.worldpipeline.layout.LayoutHandle;
import application.bootstrap.worldpipeline.layout.LayoutPlacement;
import application.bootstrap.worldpipeline.layout.LayoutPlanStruct;
import application.bootstrap.worldpipeline.layout.LayoutVisitStruct;
import application.bootstrap.worldpipeline.layoutmanager.LayoutManager;
import application.bootstrap.worldpipeline.settlement.SettlementPlanStruct;
import application.bootstrap.worldpipeline.subchunk.SubChunkInstance;
import application.bootstrap.worldpipeline.util.WorldWrapUtility;
import application.bootstrap.worldpipeline.world.GlobeFrameStruct;
import application.bootstrap.worldpipeline.world.SurfacePointStruct;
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
     * World generation's single entry point for settlements, the places a village layout stands up, the dungeons a
     * world places by hand, and the roads between them. The world is divided into settlement cells; each holds at most
     * one settlement, placed by hand or grown where its biome allows an architecture, and neighbouring settlements are
     * joined by roads east and south. Sites, plans and roads are settled lazily and cached, so a chunk lays, distant
     * terrain draws, and trees and self-placing constructs keep off exactly the same layouts. Each architecture's
     * weighted tables of the village layouts it grows, one for every strength of seat asked for, are published in
     * awake(), before any chunk generates. A layout edited live is rebuilt through LayoutManager, the tables are
     * rebuilt, and the revision rises so every cell is settled again. The editor may plan any hand placement afresh,
     * uncached, to preview it before or after it stands. On a globe the cells are every cube face's own, a chunk asks
     * for what reaches the place it truly stands, and each layout is laid into it through the transform from the
     * chunk's chart into the layout's frame. The game asks which lot a being stands in, so walking into a construct
     * discovers it, and which town each road out of a town leads to, so people are found on the roads between; the
     * editor asks for the nearest town, to go where people are.
     */

    // Internal
    private ArchitectureManager architectureManager;
    private LayoutManager layoutManager;
    private SettlementSiteBranch settlementSiteBranch;
    private SettlementSeatBranch settlementSeatBranch;
    private SettlementPlanBranch settlementPlanBranch;
    private SettlementCollectBranch settlementCollectBranch;
    private SettlementVisitBranch settlementVisitBranch;
    private SettlementWorksBranch settlementWorksBranch;
    private SettlementTravelBranch settlementTravelBranch;
    private SettlementStampAsyncContainer stampContainer;

    // Draw
    private volatile Short2ObjectOpenHashMap<SettlementDrawStruct>[] leastSeat2ArchitectureID2Draw;

    // Live Edit
    private volatile int revision;

    // Internal \\

    @Override
    protected void create() {

        // Internal
        this.stampContainer = create(SettlementStampAsyncContainer.class);

        this.settlementSiteBranch = create(SettlementSiteBranch.class);
        this.settlementSeatBranch = create(SettlementSeatBranch.class);
        create(SettlementTrailBranch.class);
        create(SettlementCenterBranch.class);
        create(SettlementRingBranch.class);
        create(SettlementSpokesBranch.class);
        create(SettlementAxisBranch.class);
        create(SettlementGridBranch.class);
        create(SettlementLanesBranch.class);
        create(SettlementApproachBranch.class);
        create(SettlementWallBranch.class);
        create(SettlementOverpassBranch.class);
        create(SettlementLotsBranch.class);
        create(SettlementDungeonBranch.class);
        create(SettlementDungeonStartBranch.class);
        create(SettlementDungeonPassageBranch.class);
        create(SettlementDungeonGrowBranch.class);
        create(SettlementDungeonEndBranch.class);
        create(SettlementDungeonCapBranch.class);
        create(SettlementDungeonLotsBranch.class);
        this.settlementPlanBranch = create(SettlementPlanBranch.class);
        create(SettlementLinkBranch.class);
        create(SettlementCacheBranch.class);
        this.settlementCollectBranch = create(SettlementCollectBranch.class);
        this.settlementVisitBranch = create(SettlementVisitBranch.class);
        this.settlementWorksBranch = create(SettlementWorksBranch.class);
        this.settlementTravelBranch = create(SettlementTravelBranch.class);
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

    @SuppressWarnings("unchecked")
    private void buildDrawTables() {

        Short2ObjectOpenHashMap<SettlementDrawStruct>[] draws =
                new Short2ObjectOpenHashMap[WorldSetting.SETTLEMENT_SEAT_OF_POWER + 1];

        for (int leastSeat = 0; leastSeat < draws.length; leastSeat++)
            draws[leastSeat] = buildDrawTable(leastSeat);

        this.leastSeat2ArchitectureID2Draw = draws;
    }

    private Short2ObjectOpenHashMap<SettlementDrawStruct> buildDrawTable(int leastSeat) {

        ObjectArrayList<ArchitectureHandle> architectures = architectureManager.getArchitectureHandles();
        ObjectArrayList<LayoutHandle> layoutHandles = layoutManager.getLayoutHandles();
        Short2ObjectOpenHashMap<SettlementDrawStruct> architectureID2Draw = new Short2ObjectOpenHashMap<>();

        for (int i = 0; i < architectures.size(); i++) {

            ArchitectureHandle architectureHandle = architectures.get(i);
            ObjectArrayList<LayoutHandle> built = new ObjectArrayList<>();
            FloatArrayList weights = new FloatArrayList();

            for (int j = 0; j < layoutHandles.size(); j++) {

                LayoutHandle layoutHandle = layoutHandles.get(j);

                if (layoutHandle.getPlacement() != LayoutPlacement.FREE || layoutHandle.getWeight() <= 0f
                        || layoutHandle.getSeat() < leastSeat
                        || !architectureHandle.buildsLayout(layoutHandle.getLayoutID()))
                    continue;

                built.add(layoutHandle);
                weights.add(layoutHandle.getWeight());
            }

            if (built.isEmpty())
                continue;

            architectureID2Draw.put(architectureHandle.getArchitectureID(), new SettlementDrawStruct(
                    built.toArray(new LayoutHandle[0]),
                    WeightedTableUtility.buildCumulative(weights, architectureHandle.getArchitectureName())));
        }

        return architectureID2Draw;
    }

    // Draw \\

    LayoutHandle drawLayout(ArchitectureHandle architectureHandle, int leastSeat, float roll) {

        SettlementDrawStruct settlementDrawStruct =
                leastSeat2ArchitectureID2Draw[leastSeat].get(architectureHandle.getArchitectureID());

        if (settlementDrawStruct == null)
            return null;

        return settlementDrawStruct.getLayouts()[WeightedTableUtility.pick(settlementDrawStruct.getCumulativeWeights(),
                roll)];
    }

    // Live Edit \\

    public synchronized void rebuildLayout(String layoutName, ArpgObjectStruct layoutArpg) {

        layoutManager.rebuildLayout(layoutName, layoutArpg);
        buildDrawTables();
        revision++;
    }

    public int getRevision() {
        return revision;
    }

    // Generation \\

    public void generateSettlements(
            WorldHandle worldHandle,
            long chunkCoordinate,
            GlobeFrameStruct globeFrameStruct,
            SubChunkInstance[] subChunks) {

        SettlementStampAsyncContainer scratch = stampContainer.getInstance();
        SurfacePointStruct surfacePointStruct = scratch.surfacePointStruct;
        double half = EngineSetting.CHUNK_SIZE * EngineSetting.HALF_DOUBLE;
        double centerX = (double) Coordinate2Long.unpackX(chunkCoordinate) * EngineSetting.CHUNK_SIZE + half;
        double centerZ = (double) Coordinate2Long.unpackY(chunkCoordinate) * EngineSetting.CHUNK_SIZE + half;

        surfacePointStruct.setHome(worldHandle, chunkCoordinate, globeFrameStruct.getCanonicalCoordinate(),
                globeFrameStruct.getTurns());
        surfacePointStruct.resolve(centerX, centerZ);

        ObjectArrayList<LayoutPlanStruct> layouts = settlementCollectBranch.collectAround(
                worldHandle, surfacePointStruct.getCanonicalX(), surfacePointStruct.getCanonicalZ(), half);

        layoutManager.levelYards(chunkCoordinate, subChunks, layouts, surfacePointStruct);

        for (int i = 0; i < layouts.size(); i++) {

            LayoutPlanStruct layoutPlanStruct = layouts.get(i);

            scratch.frameTransformStruct.setChartToFrame(
                    surfacePointStruct, centerX, centerZ, layoutPlanStruct.getReferenceX(),
                    layoutPlanStruct.getReferenceZ());
            layoutManager.stampLayout(worldHandle, chunkCoordinate, subChunks, layoutPlanStruct,
                    scratch.frameTransformStruct);
        }

        settlementWorksBranch.dig(worldHandle, chunkCoordinate, globeFrameStruct, subChunks);
    }

    // Works \\

    public long findMender(WorldHandle worldHandle, double worldX, double worldY, double worldZ) {
        return settlementWorksBranch.findMender(worldHandle, worldX, worldY, worldZ);
    }

    public long findSettlement(WorldHandle worldHandle, double worldX, double worldY, double worldZ) {
        return settlementWorksBranch.findSettlement(worldHandle, worldX, worldY, worldZ);
    }

    public boolean isClaimedOrFelled(WorldHandle worldHandle, double worldX, double worldZ, double marginBlocks) {

        ObjectArrayList<LayoutPlanStruct> plans = settlementCollectBranch.collectAround(
                worldHandle, worldX, worldZ, Math.max(marginBlocks, WorldSetting.SETTLEMENT_WORKS_REACH_BLOCKS));

        return layoutManager.isClaimed(worldHandle, plans, worldX, worldZ, marginBlocks)
                || settlementWorksBranch.isFelled(worldHandle, plans, worldX, worldZ);
    }

    public boolean isClaimed(WorldHandle worldHandle, double worldX, double worldZ, double marginBlocks) {
        return layoutManager.isClaimed(
                worldHandle,
                settlementCollectBranch.collectAround(worldHandle, worldX, worldZ, marginBlocks),
                worldX, worldZ, marginBlocks);
    }

    public void collectLayouts(
            WorldHandle worldHandle,
            double minX,
            double minZ,
            double maxX,
            double maxZ,
            ObjectArrayList<LayoutPlanStruct> out) {
        settlementCollectBranch.collect(worldHandle, minX, minZ, maxX, maxZ, out);
    }

    public void findLot(
            WorldHandle worldHandle,
            ObjectArrayList<LayoutPlanStruct> layouts,
            double worldX,
            double worldY,
            double worldZ,
            LayoutVisitStruct layoutVisitStruct) {
        layoutManager.findVisit(worldHandle, layouts, worldX, worldY, worldZ, layoutVisitStruct);
    }

    public void findVisit(EntityInstance entityInstance, LayoutVisitStruct layoutVisitStruct) {
        settlementVisitBranch.findVisit(entityInstance, layoutVisitStruct);
    }

    public LayoutPlanStruct findTown(WorldHandle worldHandle, double worldX, double worldY, double worldZ) {
        return layoutManager.findTown(
                worldHandle, settlementCollectBranch.collectTownsAt(worldHandle, worldX, worldZ), worldX, worldY,
                worldZ);
    }

    // Travel \\

    public long findTownCell(LayoutPlanStruct layoutPlanStruct) {
        return Coordinate2Long.pack(
                settlementSiteBranch.resolveCell((long) layoutPlanStruct.getReferenceX()),
                settlementSiteBranch.resolveCell((long) layoutPlanStruct.getReferenceZ()));
    }

    public LayoutPlanStruct getTown(WorldHandle worldHandle, long cell) {
        return settlementTravelBranch.getTown(worldHandle, cell);
    }

    public LayoutPlanStruct findNearestTown(WorldHandle worldHandle, long worldX, long worldZ) {
        return settlementTravelBranch.findNearestTown(
                worldHandle, Coordinate2Long.pack(
                        settlementSiteBranch.resolveCell(worldX), settlementSiteBranch.resolveCell(worldZ)));
    }

    public long getSeatCell(WorldHandle worldHandle, long provinceID) {
        return settlementSeatBranch.getSeatCell(worldHandle, provinceID);
    }

    public long findNextTown(WorldHandle worldHandle, long cell, int side) {
        return settlementTravelBranch.findNextTown(worldHandle, cell, side);
    }

    public LayoutPlanStruct getRoad(WorldHandle worldHandle, long cell, int side) {
        return settlementTravelBranch.getRoad(worldHandle, cell, side);
    }

    // Editor \\

    public SettlementPlanStruct planPlacement(WorldHandle worldHandle, WorldPlacementStruct worldPlacementStruct) {
        return settlementPlanBranch.plan(
                worldHandle, settlementSiteBranch.resolvePlacementSite(worldHandle, worldPlacementStruct));
    }

    public WorldPlacementStruct findPlacedSettlement(WorldHandle worldHandle, long worldX, long worldZ) {
        return settlementSiteBranch.findPlacedSettlement(
                worldHandle,
                settlementSiteBranch.resolveCell(WorldWrapUtility.wrapBlockX(worldHandle, worldX)),
                settlementSiteBranch.resolveCell(WorldWrapUtility.wrapBlockZ(worldHandle, worldZ)));
    }
}
