package application.bootstrap.entitypipeline.npcmanager;

import application.bootstrap.entitypipeline.EntitySetting;
import application.bootstrap.entitypipeline.entity.EntityInstance;
import application.bootstrap.entitypipeline.npc.NpcMind;
import application.bootstrap.entitypipeline.npc.NpcTableStruct;
import application.bootstrap.savepipeline.savemanager.SaveManager;
import application.bootstrap.savepipeline.util.ChunkEditCellUtility;
import application.bootstrap.worldpipeline.WorldSetting;
import application.bootstrap.worldpipeline.blockmanager.BlockPlacementSystem;
import application.bootstrap.worldpipeline.chunk.ChunkData;
import application.bootstrap.worldpipeline.chunk.ChunkInstance;
import application.bootstrap.worldpipeline.layout.LayoutPlacement;
import application.bootstrap.worldpipeline.layout.LayoutPlanStruct;
import application.bootstrap.worldpipeline.layout.LayoutVisitStruct;
import application.bootstrap.worldpipeline.settlementmanager.SettlementManager;
import application.bootstrap.worldpipeline.world.GlobeFrameStruct;
import application.bootstrap.worldpipeline.world.SurfacePointStruct;
import application.bootstrap.worldpipeline.world.WorldHandle;
import application.bootstrap.worldpipeline.worldstreammanager.WorldStreamManager;
import engine.root.BranchPackage;
import engine.root.EngineSetting;
import engine.util.mathematics.extras.Coordinate2Long;
import engine.util.mathematics.extras.Coordinate3Int;
import it.unimi.dsi.fastutil.ints.IntArrayList;
import it.unimi.dsi.fastutil.objects.ObjectArrayList;

class NpcRepairBranch extends BranchPackage {

    /*
     * The mending mind of an NPC for NpcManager. Villagers know how their village was built: every so often a calm
     * resident whose home stands in a building of a village looks over the loaded chunks within its reach of home, each
     * at its own time so a village never looks all at once, for cells the world's saves keep changed since generation
     * that lie in a building of that same village, which only what a player set going leaves behind (a storm's damage
     * is mended by its own formula), and takes the first as its work. It walks there along the way NpcSteerBranch
     * finds, faces the cell once near enough, works at it a while and gives it back as generation stood it through
     * BlockPlacementSystem, then looks again at once, so a village is mended cell by cell for as long as damage is left
     * in reach. A walk that runs too long is given up. Structures players stood and the world's own placements are
     * never mended: only a village's buildings are its villagers' to keep, and none of those a player owns. Like every
     * mind, it only writes what the NPC wants into its input.
     */

    // Internal
    private NpcTableStruct npcTableStruct;
    private WorldStreamManager worldStreamManager;
    private SettlementManager settlementManager;
    private SaveManager saveManager;
    private BlockPlacementSystem blockPlacementSystem;
    private NpcSteerBranch npcSteerBranch;
    private NpcLifeBranch npcLifeBranch;

    // Scratch
    private SurfacePointStruct surfacePointStruct;
    private LayoutVisitStruct layoutVisitStruct;
    private ObjectArrayList<LayoutPlanStruct> layouts;
    private IntArrayList cells;

    // Internal \\

    @Override
    protected void create() {

        // Scratch
        this.surfacePointStruct = new SurfacePointStruct();
        this.layoutVisitStruct = new LayoutVisitStruct();
        this.layouts = new ObjectArrayList<>();
        this.cells = new IntArrayList();
    }

    @Override
    protected void get() {

        this.npcTableStruct = get(NpcManager.class).getResidents();
        this.worldStreamManager = get(WorldStreamManager.class);
        this.settlementManager = get(SettlementManager.class);
        this.saveManager = get(SaveManager.class);
        this.blockPlacementSystem = get(BlockPlacementSystem.class);
        this.npcSteerBranch = get(NpcSteerBranch.class);
        this.npcLifeBranch = get(NpcLifeBranch.class);
    }

    // Seek \\

    boolean seek(int resident, float deltaTime) {

        npcTableStruct.advanceSeek(resident, deltaTime);

        if (npcTableStruct.getSeekSeconds(resident) > 0f)
            return false;

        npcTableStruct.setSeekSeconds(resident, EntitySetting.NPC_REPAIR_SEEK_SECONDS * (1f + npcLifeBranch.drawAt(
                npcTableStruct.getEntityInstance(resident).getConductHandle().getIdentity(),
                EntitySetting.NPC_REPAIR_SEEK_SALT,
                npcLifeBranch.resolveWindow(EntitySetting.NPC_REPAIR_SEEK_SECONDS))));

        LayoutPlanStruct layoutPlanStruct = resolveVillage(resident);

        if (layoutPlanStruct == null)
            return false;

        long homeChunk = npcTableStruct.getHomeChunkCoordinate(resident);
        int homeChunkX = Coordinate2Long.unpackX(homeChunk);
        int homeChunkZ = Coordinate2Long.unpackY(homeChunk);
        int reachChunks = (int) Math.ceil(EntitySetting.NPC_REPAIR_REACH_BLOCKS / EngineSetting.CHUNK_SIZE);

        for (int dz = -reachChunks; dz <= reachChunks; dz++)
            for (int dx = -reachChunks; dx <= reachChunks; dx++)
                if (seekChunk(resident, layoutPlanStruct, Coordinate2Long.pack(homeChunkX + dx, homeChunkZ + dz)))
                    return true;

        return false;
    }

    private LayoutPlanStruct resolveVillage(int resident) {

        long homeChunk = npcTableStruct.getHomeChunkCoordinate(resident);
        ChunkInstance chunkInstance = worldStreamManager.getChunkInstance(homeChunk);

        if (chunkInstance == null)
            return null;

        WorldHandle worldHandle = npcTableStruct.getEntityInstance(resident).getWorldHandle();
        GlobeFrameStruct globeFrameStruct = chunkInstance.getFrame();
        float reach = EntitySetting.NPC_REPAIR_REACH_BLOCKS;

        surfacePointStruct.setHome(worldHandle, homeChunk, globeFrameStruct.getCanonicalCoordinate(),
                globeFrameStruct.getTurns());
        surfacePointStruct.resolve(
                toChartX(homeChunk, npcTableStruct.getHomeX(resident)),
                toChartZ(homeChunk, npcTableStruct.getHomeZ(resident)));

        double homeX = surfacePointStruct.getCanonicalX();
        double homeZ = surfacePointStruct.getCanonicalZ();

        settlementManager.collectLayouts(
                worldHandle, homeX - reach, homeZ - reach, homeX + reach, homeZ + reach, layouts);
        settlementManager.findLot(worldHandle, layouts, homeX, npcTableStruct.getHomeY(resident), homeZ,
                layoutVisitStruct);

        return layoutVisitStruct.isFound() && layoutVisitStruct.getLayoutHandle().getPlacement() == LayoutPlacement.FREE
                ? layoutVisitStruct.getPlan() : null;
    }

    private boolean seekChunk(int resident, LayoutPlanStruct layoutPlanStruct, long chunkCoordinate) {

        ChunkInstance chunkInstance = worldStreamManager.getChunkInstance(chunkCoordinate);

        if (chunkInstance == null || !chunkInstance.getChunkDataSyncContainer().hasData(ChunkData.GENERATION_DATA))
            return false;

        saveManager.collectRestorable(chunkInstance, cells);

        WorldHandle worldHandle = npcTableStruct.getEntityInstance(resident).getWorldHandle();
        long homeChunk = npcTableStruct.getHomeChunkCoordinate(resident);
        double homeChartX = toChartX(homeChunk, npcTableStruct.getHomeX(resident));
        double homeChartZ = toChartZ(homeChunk, npcTableStruct.getHomeZ(resident));
        float reach = EntitySetting.NPC_REPAIR_REACH_BLOCKS;

        for (int i = 0; i < cells.size(); i++) {

            int cell = cells.getInt(i);
            double chartX = toChartX(
                    chunkCoordinate, ChunkEditCellUtility.getX(cell) + WorldSetting.BLOCK_CENTER_OFFSET);
            double chartZ = toChartZ(
                    chunkCoordinate, ChunkEditCellUtility.getZ(cell) + WorldSetting.BLOCK_CENTER_OFFSET);
            double offsetX = chartX - homeChartX;
            double offsetZ = chartZ - homeChartZ;

            if (offsetX * offsetX + offsetZ * offsetZ > reach * reach)
                continue;

            surfacePointStruct.resolve(chartX, chartZ);
            settlementManager.findLot(
                    worldHandle,
                    layouts,
                    surfacePointStruct.getCanonicalX(),
                    ChunkEditCellUtility.getY(cell) + WorldSetting.BLOCK_CENTER_OFFSET,
                    surfacePointStruct.getCanonicalZ(),
                    layoutVisitStruct);

            if (!layoutVisitStruct.isFound() || layoutVisitStruct.getPlan() != layoutPlanStruct
                    || saveManager.isPlaceOwned(worldHandle, layoutVisitStruct.getHomeIdentity()))
                continue;

            npcTableStruct.setMind(resident, NpcMind.REPAIR);
            npcTableStruct.beginRepair(resident, chunkCoordinate, cell);
            return true;
        }

        return false;
    }

    // Repair \\

    void repair(int resident, float deltaTime) {

        EntityInstance entityInstance = npcTableStruct.getEntityInstance(resident);

        if (npcTableStruct.isTalking(resident)) {
            npcSteerBranch.face(entityInstance, npcTableStruct.getTalker(resident));
            return;
        }

        long chunkCoordinate = npcTableStruct.getRepairChunkCoordinate(resident);
        int cell = npcTableStruct.getRepairCell(resident);
        float x = (float) (ChunkEditCellUtility.getX(cell) + WorldSetting.BLOCK_CENTER_OFFSET);
        float y = ChunkEditCellUtility.getY(cell);
        float z = (float) (ChunkEditCellUtility.getZ(cell) + WorldSetting.BLOCK_CENTER_OFFSET);

        if (npcTableStruct.getRepairSeconds(resident) == 0f) {

            npcTableStruct.advanceWalk(resident, deltaTime);

            if (npcTableStruct.getWalkSeconds(resident) > EntitySetting.NPC_REPAIR_WALK_MAX_SECONDS) {
                finish(resident, EntitySetting.NPC_REPAIR_SEEK_SECONDS);
                return;
            }

            if (npcSteerBranch.steer(
                    resident, chunkCoordinate, x, y, z, EntitySetting.NPC_REPAIR_ARRIVE_BLOCKS, deltaTime)) {
                entityInstance.getEntityInputHandle().setWalk(true);
                return;
            }
        }

        npcSteerBranch.face(entityInstance, chunkCoordinate, x, y, z);
        npcTableStruct.advanceRepair(resident, deltaTime);

        if (npcTableStruct.getRepairSeconds(resident) < EntitySetting.NPC_REPAIR_WORK_SECONDS)
            return;

        ChunkInstance chunkInstance = worldStreamManager.getChunkInstance(chunkCoordinate);

        if (chunkInstance != null)
            blockPlacementSystem.restoreCell(
                    chunkInstance,
                    ChunkEditCellUtility.getY(cell) / EngineSetting.CHUNK_SIZE,
                    Coordinate3Int.pack(
                            ChunkEditCellUtility.getX(cell),
                            ChunkEditCellUtility.getY(cell) % EngineSetting.CHUNK_SIZE,
                            ChunkEditCellUtility.getZ(cell)));

        finish(resident, 0f);
    }

    private void finish(int resident, float seekSeconds) {

        npcTableStruct.setMind(resident, NpcMind.CALM);
        npcTableStruct.setSeekSeconds(resident, seekSeconds);
    }

    // Chart \\

    private static double toChartX(long chunkCoordinate, double localX) {
        return (double) Coordinate2Long.unpackX(chunkCoordinate) * EngineSetting.CHUNK_SIZE + localX;
    }

    private static double toChartZ(long chunkCoordinate, double localZ) {
        return (double) Coordinate2Long.unpackY(chunkCoordinate) * EngineSetting.CHUNK_SIZE + localZ;
    }
}
